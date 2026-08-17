package net.sylvariamod.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.sylvariamod.bloodmoon.BloodMoonManager;
import net.sylvariamod.curse.CurseLevel;
import net.sylvariamod.curse.CurseManager;
import net.sylvariamod.network.DeathZoneSyncPacket;
import net.sylvariamod.network.ModNetworking;

import java.util.List;

/**
 * Замена TempleZoneServerHandler. Полностью авторитетная серверная логика зоны храма:
 *
 *  1) для каждого игрока ищет ближайший алтарь и считает intensity/inZone;
 *  2) прогоняет через CurseManager (собственное проклятие, не ванильные MobEffects);
 *  3) проверяет условие кровавой луны через BloodMoonManager;
 *  4) шлёт игроку DeathZoneSyncPacket, но ТОЛЬКО когда что-то реально изменилось - это
 *     сильно снижает трафик и, что важнее для клиента, даёт ему редкие "опорные точки" для
 *     плавной интерполяции вместо потока данных 20 раз/сек.
 *
 * Клиент (TempleZoneClientHandler) теперь вообще не ищет алтарь и не знает о TempleUtil -
 * разделение SERVER LOGIC / CLIENT VISUAL строгое: сервер ничего не читает с клиента,
 * клиент ничего не считает сам, кроме сглаживания уже полученного числа.
 */
public class DeathZoneManager {

    private static int tickCounter = 0;

    // На каждого игрока - последнее отправленное состояние, чтобы не слать пакет каждый тик.
    private static final java.util.Map<java.util.UUID, DeathZoneSyncPacket> LAST_SENT = new java.util.HashMap<>();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickCounter++;

        // Бисекцией (build 20/21) подтверждено, что DeathZoneManager НЕ был причиной
        // зависаний генерации чанков в Sylvaria - виновником оказался AltarSpawnGuard (см.
        // подробности там). Частота здесь снижена раньше "на всякий случай" по логу "Can't
        // keep up" - оставляем сниженной, это не вредит (клиентское сглаживание в
        // ClientDeathZoneState всё равно даёт плавный визуал даже при 2 обновлениях/сек).
        if (tickCounter % 10 != 0) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;

        for (ServerLevel level : server.getAllLevels()) {
            // Оптимизация заодно с фиксом зависания в AltarSpawnGuard: алтари Sylvaria
            // существуют только в её собственном измерении, поэтому во всех остальных
            // (в первую очередь оверворлд) незачем гонять поиск алтаря для каждого игрока.
            if (level.dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) continue;

            boolean severeCurseInLevel = false;

            for (ServerPlayer player : level.players()) {
                if (player.isSpectator()) continue;

                BlockPos altar = TempleUtil.findNearestAltar(level, player.blockPosition());
                boolean inZone = false;
                float intensity = 0.0F;

                if (altar != null) {
                    double dist = TempleUtil.distanceTo(altar, player.getX(), player.getY(), player.getZ());
                    if (dist <= TempleUtil.EFFECT_RADIUS) {
                        inZone = true;
                        double progress = 1.0D - dist / TempleUtil.EFFECT_RADIUS;
                        progress = Math.max(0.0D, Math.min(1.0D, progress));
                        intensity = (float) (progress * progress);
                    }
                }

                CurseLevel curseLevel = CurseManager.tick(player, inZone, tickCounter);
                if (inZone) {
                    rechargeCursedShard(player);
                }
                if (curseLevel.isMax()) severeCurseInLevel = true;

                sendIfChanged(player, inZone, intensity, curseLevel);
            }

            boolean bloodMoonActive = BloodMoonManager.tick(level.dimension(), severeCurseInLevel);
            // Луна - состояние на всё измерение, но пакет персональный (проще для клиента:
            // один payload на игрока, без отдельного канала под "глобальные" данные).
            // Если inZone-состояние игрока не поменялось, но луна включилась/выключилась,
            // это тоже должно долететь - поэтому пересобираем и сверяем полностью в sendIfChanged.
            for (ServerPlayer player : level.players()) {
                DeathZoneSyncPacket last = LAST_SENT.get(player.getUUID());
                if (last != null && last.bloodMoonActive() != bloodMoonActive) {
                    DeathZoneSyncPacket updated = new DeathZoneSyncPacket(
                            last.inZone(), last.intensity(), last.curseLevel(), bloodMoonActive);
                    LAST_SENT.put(player.getUUID(), updated);
                    ModNetworking.sendToPlayer(player, updated);
                }
            }
        }

        // Убийство животных у алтаря - та же частота, что и раньше (раз в секунду), оставлено
        // как отдельная лёгкая проверка, не завязанная на per-player рассылку выше.
        if (tickCounter % 20 == 0) {
            for (ServerLevel level : server.getAllLevels()) {
                if (level.dimension() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL) continue;
                killAnimalsNearAltars(level);
            }
        }
    }

    private static void sendIfChanged(ServerPlayer player, boolean inZone, float intensity, CurseLevel curseLevel) {
        boolean bloodMoon = BloodMoonManager.isActive(player.level().dimension());
        DeathZoneSyncPacket packet = new DeathZoneSyncPacket(inZone, intensity, curseLevel.ordinal(), bloodMoon);
        DeathZoneSyncPacket last = LAST_SENT.get(player.getUUID());

        boolean changed = last == null
                || last.inZone() != packet.inZone()
                || Math.abs(last.intensity() - packet.intensity()) > 0.01F
                || last.curseLevel() != packet.curseLevel()
                || last.bloodMoonActive() != packet.bloodMoonActive();

        if (changed) {
            LAST_SENT.put(player.getUUID(), packet);
            ModNetworking.sendToPlayer(player, packet);
        }
    }

    // Чистим карты состояния при выходе игрока, чтобы не копить утечку памяти на серверах
    // с высокой ротацией игроков (LAST_SENT/CurseManager иначе растут бесконечно).
    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SENT.remove(player.getUUID());
            CurseManager.remove(player.getUUID());
        }
    }

    /**
     * Побочный эффект оптимизации выше (пропуск не-Sylvaria измерений в onServerTick): если
     * игрок телепортируется из Sylvaria обратно, например, в оверворлд с активным
     * проклятием/туманом/кровавой луной, обычный тик больше не будет его сканировать - и
     * клиент так и останется с "залипшим" визуалом, потому что новых пакетов ему просто
     * неоткуда взяться. Явно сбрасываем состояние в момент смены измерения на любое, кроме
     * Sylvaria - дешёвая проверка раз на телепорт, а не каждый тик.
     */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != net.sylvariamod.dimension.ModDimensions.SYLVARIA_LEVEL
                && event.getEntity() instanceof ServerPlayer player) {
            LAST_SENT.remove(player.getUUID());
            CurseManager.remove(player.getUUID());
            ModNetworking.sendToPlayer(player, new DeathZoneSyncPacket(false, 0.0F, 0, false));
        }
    }

    /**
     * ИСПРАВЛЕНО (баг: "проклятие активируется без алтаря после смерти"): смерть и
     * возрождение - это ОТДЕЛЬНЫЙ от портального перехода механизм, PlayerChangedDimensionEvent
     * выше на него не срабатывает вообще. Из-за этого состояние проклятия (накопленное время в
     * зоне в CurseManager) и последний отправленный пакет (LAST_SENT, включая bloodMoonActive)
     * "застревали" на игроке после смерти в Sylvaria и продолжали действовать после
     * возрождения где угодно - именно это и проявлялось как "проклятие само включается" и
     * "кровавая луна видна в оверворлде". Полный сброс состояния на любое возрождение
     * (независимо от того, в каком измерении игрок возродился) - смерть должна ОБНУЛЯТЬ
     * прогресс проклятия, а не переносить его дальше.
     */
    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SENT.remove(player.getUUID());
            CurseManager.remove(player.getUUID());
            ModNetworking.sendToPlayer(player, new DeathZoneSyncPacket(false, 0.0F, 0, false));
        }
    }

    /**
     * ДОБАВЛЕНО (новый предмет - Осколок Проклятого Алтаря): пока игрок в зоне действия
     * алтаря, предмет медленно перезаряжается - 1 заряд каждые 5 секунд непрерывного
     * нахождения в зоне. Переиспользует УЖЕ вычисленный inZone из основного цикла тика -
     * никакого дополнительного сканирования блоков не требуется (важно после долгой истории
     * фиксов производительности в этом же файле/AltarSpawnGuard).
     */
    private static void rechargeCursedShard(ServerPlayer player) {
        if (tickCounter % 100 != 0) return; // раз в 5 секунд (среди уже отфильтрованных вызовов)

        rechargeIfHolding(player.getMainHandItem());
        rechargeIfHolding(player.getOffhandItem());
    }

    private static void rechargeIfHolding(net.minecraft.world.item.ItemStack stack) {
        if (!stack.is(net.sylvariamod.item.ModItems.SYLVARIA_CURSED_SHARD.get())) return;
        int charges = net.sylvariamod.item.SylvariaCursedShardItem.getCharges(stack);
        if (charges < net.sylvariamod.item.SylvariaCursedShardItem.MAX_CHARGES) {
            net.sylvariamod.item.SylvariaCursedShardItem.setCharges(stack, charges + 1);
        }
    }

    private static void killAnimalsNearAltars(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            BlockPos altar = TempleUtil.findNearestAltar(level, player.blockPosition());
            if (altar == null) continue;

            double r = TempleUtil.EFFECT_RADIUS;
            AABB box = new AABB(altar).inflate(r);
            List<Animal> animals = level.getEntitiesOfClass(Animal.class, box,
                    a -> TempleUtil.distanceTo(altar, a.getX(), a.getY(), a.getZ()) <= r);
            for (Animal animal : animals) {
                animal.hurt(level.damageSources().magic(), Float.MAX_VALUE);
            }
        }
    }
}
