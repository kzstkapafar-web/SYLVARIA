package net.sylvariamod.spawn;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.temple.TempleUtil;

/**
 * История прошлых фиксов (сеть/потоки) сокращена - см. git-историю. Итоговая, ПОДТВЕРЖДЁННАЯ
 * бисекцией (build 20/21) причина многодневного "чанки не грузятся в Sylvaria": этот хендлер
 * срабатывает на КАЖДЫЙ спавн моба, включая мобов, которых генератор чанков подсаживает при
 * заселении новой, только что сгенерированной территории - это ЧАСТЬ самой генерации чанка,
 * а не редкое случайное событие. Пока игрок исследует Sylvaria, открывая много новых чанков
 * подряд, это даёт всплеск из десятков дорогих сканирований (TempleUtil.findNearestAltar)
 * почти одновременно - и этот всплеск конкурирует за ЕДИНСТВЕННЫЙ серверный поток с самой
 * генерацией чанков (в singleplayer/интегрированном сервере генерация и тик мира идут в одном
 * потоке). Проверка isSameThread() из более раннего фикса не помогла, потому что эти спавны
 * ДЕЙСТВИТЕЛЬНО происходят на главном потоке - проблема была не в потокобезопасности, а в
 * банальной суммарной стоимости множества сканирований подряд.
 *
 * Фикс: бюджет сканирований НА ТИК. Не важно, сколько мобов заспавнилось разом - за один тик
 * выполняется не больше MAX_SCANS_PER_TICK полных сканов. Остальные мобы в этом тике просто
 * не проверяются (спавн разрешается без проверки) - это редкий, не критичный побочный эффект
 * (иногда моб может заспавниться прямо у алтаря во время массовой генерации новой территории),
 * зато он гарантированно ограничивает худший случай стоимости этого хендлера константой,
 * независимо от того, сколько чанков сгенерировалось за один тик во время исследования.
 */
public class AltarSpawnGuard {

    private static final int MAX_SCANS_PER_TICK = 2;

    private static int scansThisTick = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        scansThisTick = 0; // сброс бюджета в начале каждого тика
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (!(event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        if (!serverLevel.getServer().isSameThread()) return;
        if (event.getLevel().dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) return;
        if (event.loadedFromDisk()) return; // не наш случай - это не новый спавн

        Entity entity = event.getEntity();
        if (!(entity instanceof Monster) && !(entity instanceof Animal)) return;

        if (scansThisTick >= MAX_SCANS_PER_TICK) {
            return; // бюджет этого тика исчерпан - пропускаем проверку, спавн разрешён
        }
        scansThisTick++;

        BlockPos pos = entity.blockPosition();
        BlockPos altar = TempleUtil.findNearestAltar(serverLevel, pos);
        if (altar == null) return;

        double dist = TempleUtil.distanceTo(altar, entity.getX(), entity.getY(), entity.getZ());
        if (dist <= TempleUtil.NO_SPAWN_RADIUS) {
            event.setCanceled(true);
        }
    }
}
