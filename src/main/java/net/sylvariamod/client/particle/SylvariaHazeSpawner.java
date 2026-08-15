package net.sylvariamod.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.particle.ModParticles;

/**
 * Летающие в воздухе частицы-мотыльки/искры по всему биому - спавнятся сами вместо
 * ванильного "ambient particle" биома (тот механизм не проверяет рельеф и давал "всплытие
 * из-под земли/воды", см. историю правок). Раньше частицы жались строго к земле (0.05-0.35
 * блока над поверхностью) - теперь свободно раскиданы по высоте (0.3-7 блоков над землёй),
 * то есть реально летают в воздухе леса, а не стелятся туманом по грунту.
 *
 * ВАЖНО: класс регистрируется ЯВНО из ClientSetup.onClientSetup (MinecraftForge.EVENT_BUS
 * .register(SylvariaHazeSpawner.class)), а не через @Mod.EventBusSubscriber. Триггер - тоже
 * не TickEvent (несколько версий подряд с разной логикой проверки биома/измерения не давали
 * вообще никакого эффекта - похоже, TickEvent.ClientTickEvent в этой сборке Forge просто не
 * долетал до слушателя). Вместо него - RenderLevelStageEvent: он жёстко привязан к отрисовке
 * кадра, а раз игра вообще что-то рисует на экране, это событие гарантированно происходит.
 * ИСПРАВЛЕНО: раньше здесь было отладочное логирование "на всякий случай" (печать полной
 * сводки раз в 200 кадров - счётчики спавнов/отклонений) - оставленное со времён отладки
 * самого первого варианта спавнера. Проблема: событие AFTER_PARTICLES срабатывает КАЖДЫЙ
 * рендер-кадр, и при высоком FPS это выливалось в несколько INFO-строк в лог КАЖДУЮ секунду
 * непрерывно, пока игрок в измерении Sylvaria - реальный лог показывал больше 1000 таких
 * строк за пару минут игры. Это не баг геймплея, но заметная лишняя нагрузка на рендер-поток
 * (форматирование строки + запись в лог на каждый 200-й кадр) и раздувание latest.log,
 * который потом сложно читать при поиске реальных проблем. Отладочная печать убрана целиком -
 * сама логика спавна частиц (проверка чанка/воздуха/жидкости) не менялась.
 */
public class SylvariaHazeSpawner {

    // Радиус в блоках вокруг игрока, где может появиться частица.
    private static final int RADIUS = 28;
    // RenderLevelStageEvent летит ~60 раз/сек (за кадром), а не ~20 раз/сек как тик - поэтому
    // попыток на срабатывание меньше, чтобы итоговая плотность частиц осталась комфортной.
    private static final int ATTEMPTS_PER_FRAME = 3;

    // Диапазон высоты НАД землёй, где частицы летают - не жмутся к земле, а заполняют
    // весь подлесок/пространство между стволами.
    private static final double MIN_HEIGHT_ABOVE_GROUND = 0.3D;
    private static final double MAX_HEIGHT_ABOVE_GROUND = 7.0D;

    // ДОБАВЛЕНО по запросу "хочу видимый дым, витающий повсюду" - отдельный, более плотный и
    // близкий к игроку слой тумана (SylvariaMistParticle), стелется низко над землёй, в
    // отличие от искр (SYLVARIA_HAZE), которые летают по всей высоте леса.
    private static final int MIST_RADIUS = 14;
    private static final int MIST_ATTEMPTS_PER_FRAME = 4;
    private static final double MIST_MIN_HEIGHT = 0.1D;
    private static final double MIST_MAX_HEIGHT = 1.8D;

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        ClientLevel level = mc.level;
        if (player == null || level == null) return;

        BlockPos playerPos = player.blockPosition();
        if (!isSylvariaDimension(level)) return;

        var random = level.random;
        for (int i = 0; i < ATTEMPTS_PER_FRAME; i++) {
            if (random.nextFloat() > 0.5F) continue;

            int dx = random.nextInt(RADIUS * 2) - RADIUS;
            int dz = random.nextInt(RADIUS * 2) - RADIUS;
            int x = playerPos.getX() + dx;
            int z = playerPos.getZ() + dz;

            // Пропускаем незагруженные чанки вместо того, чтобы запрашивать по ним высоту -
            // getHeight на негенерированном чанке отдаёт мусорное значение.
            if (!level.hasChunk(x >> 4, z >> 4)) {
                continue;
            }

            // MOTION_BLOCKING_NO_LEAVES игнорирует листву - это высота именно земли/травы,
            // а не верхушки дерева, от неё и откладываем высоту полёта частицы.
            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

            double heightAboveGround = MIN_HEIGHT_ABOVE_GROUND
                    + random.nextDouble() * (MAX_HEIGHT_ABOVE_GROUND - MIN_HEIGHT_ABOVE_GROUND);
            double px = x + 0.5D + (random.nextDouble() - 0.5D) * 0.8D;
            double py = surfaceY + heightAboveGround;
            double pz = z + 0.5D + (random.nextDouble() - 0.5D) * 0.8D;

            BlockPos target = BlockPos.containing(px, py, pz);
            BlockState targetState = level.getBlockState(target);
            FluidState targetFluid = level.getFluidState(target);

            // Не спавним прямо внутри блока (ствол/листва/земля) или в воде - иначе частицу
            // не видно вовсе или она "выныривает" из твёрдого объекта.
            if (!targetState.isAir()) {
                continue;
            }
            if (!targetFluid.isEmpty()) {
                continue;
            }

            level.addParticle(ModParticles.SYLVARIA_HAZE.get(), px, py, pz, 0.0D, 0.0D, 0.0D);
        }

        spawnMist(level, playerPos, random);
    }

    /** Плотный низкий слой тумана - см. пояснение у констант MIST_* выше. */
    private static void spawnMist(ClientLevel level, BlockPos playerPos, net.minecraft.util.RandomSource random) {
        for (int i = 0; i < MIST_ATTEMPTS_PER_FRAME; i++) {
            if (random.nextFloat() > 0.6F) continue;

            int dx = random.nextInt(MIST_RADIUS * 2) - MIST_RADIUS;
            int dz = random.nextInt(MIST_RADIUS * 2) - MIST_RADIUS;
            int x = playerPos.getX() + dx;
            int z = playerPos.getZ() + dz;

            if (!level.hasChunk(x >> 4, z >> 4)) continue;

            int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            double heightAboveGround = MIST_MIN_HEIGHT + random.nextDouble() * (MIST_MAX_HEIGHT - MIST_MIN_HEIGHT);
            double px = x + 0.5D + (random.nextDouble() - 0.5D) * 1.5D;
            double py = surfaceY + heightAboveGround;
            double pz = z + 0.5D + (random.nextDouble() - 0.5D) * 1.5D;

            BlockPos target = BlockPos.containing(px, py, pz);
            if (!level.getBlockState(target).isAir()) continue;
            if (!level.getFluidState(target).isEmpty()) continue;

            level.addParticle(ModParticles.SYLVARIA_MIST.get(), px, py, pz, 0.0D, 0.0D, 0.0D);
        }
    }

    // Проверяем ИЗМЕРЕНИЕ, а не биом через Holder.unwrapKey() - тот способ ненадёжен (может
    // не резолвиться на границах чанков/при биом-бленде и просто возвращать false молча,
    // из-за чего фоновый рой не спавнился нигде, а искры были видны только у грибов через
    // Block#animateTick, который от биома вообще не зависит). Весь dimension sylvaria - это
    // один фиксированный биом (см. ModDimensions/worldgen), так что достаточно проверить
    // ключ измерения - он не зависит от блендинга и всегда резолвится однозначно.
    private static boolean isSylvariaDimension(ClientLevel level) {
        return level.dimension().location().getNamespace().equals(SylvariaMod.MODID);
    }
}
