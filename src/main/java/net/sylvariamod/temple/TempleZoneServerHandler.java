package net.sylvariamod.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.List;

/**
 * "Сила храма давит на тебя" - реальные игровые эффекты (эффекты зелий на игрока, мгновенная
 * смерть животных рядом с алтарём). Работает только на сервере (в том числе на встроенном
 * сервере одиночной игры) - это geймплейная логика, она должна быть авторитетной, а не
 * клиентской. Класс регистрируется ЯВНО из SylvariaMod (см. конструктор мода) через
 * MinecraftForge.EVENT_BUS.register(...), а не через @Mod.EventBusSubscriber - при работе над
 * частицами биома аннотация на Forge-шине один раз молча не сработала, поэтому теперь везде
 * используем явную регистрацию для надёжности. Сама аннотация @SubscribeEvent на методе
 * всё равно обязательна - она нужна шине, чтобы найти нужные методы через рефлексию.
 */
public class TempleZoneServerHandler {

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tickCounter++;

        // Эффекты на игрока - раз в 10 тиков (полсекунды) достаточно плавно для зелий.
        if (tickCounter % 10 == 0) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                for (ServerLevel level : server.getAllLevels()) {
                    for (ServerPlayer player : level.players()) {
                        if (player.isSpectator()) continue;

                        BlockPos altar = TempleUtil.findNearestAltar(level, player.blockPosition());
                        if (altar == null) continue;

                        double dist = TempleUtil.distanceTo(altar, player.getX(), player.getY(), player.getZ());
                        if (dist <= TempleUtil.EFFECT_RADIUS) {
                            applyOppressiveEffects(player, dist);
                        }
                    }
                }
            }
        }

        // Убийство животных в радиусе - реже (раз в секунду), не требует такой же частоты.
        if (tickCounter % 20 == 0) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null) {
                for (ServerLevel level : server.getAllLevels()) {
                    killAnimalsNearAltars(level);
                }
            }
        }
    }

    private static void applyOppressiveEffects(ServerPlayer player, double dist) {
        // "Темнеет в глазах" - ванильный эффект Darkness (тот самый, что даёт страж).
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 25, 0, true, false));

        // "Давит сила храма" - слабость, сильнее у самого алтаря, чем на границе зоны.
        int amplifier = dist < TempleUtil.EFFECT_RADIUS / 2.0 ? 1 : 0;
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 25, amplifier, true, false));
    }

    private static void killAnimalsNearAltars(ServerLevel level) {
        // Сканируем не весь мир, а только вокруг игроков, которые сейчас рядом с каким-то
        // алтарём - животные интересны только там, где вообще есть кому это увидеть.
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
