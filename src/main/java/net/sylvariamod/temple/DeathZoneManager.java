package net.sylvariamod.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import net.sylvariamod.block.SylvariaPortalBlock;
import net.sylvariamod.bloodmoon.BloodMoonManager;
import net.sylvariamod.curse.CurseLevel;
import net.sylvariamod.curse.CurseManager;
import net.sylvariamod.dimension.ModDimensions;
import net.sylvariamod.item.CurseMarkManager;
import net.sylvariamod.item.ModItems;
import net.sylvariamod.item.SylvariaCursedShardItem;
import net.sylvariamod.network.DeathZoneSyncPacket;
import net.sylvariamod.network.ModNetworking;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Серверная логика зоны алтаря: проклятие, кровавая луна, синхронизация с клиентом. */
public class DeathZoneManager {

    private static final int INTERVAL = 10;
    private static int tickCounter = 0;
    private static final Map<UUID, DeathZoneSyncPacket> LAST_SENT = new HashMap<>();

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (++tickCounter % INTERVAL != 0) return;

        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerLevel level = server.getLevel(ModDimensions.SYLVARIA_LEVEL);
        if (level == null) return;

        boolean severe = false;
        Map<ServerPlayer, DeathZoneSyncPacket> packets = new HashMap<>();

        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !player.isAlive()) continue;

            BlockPos altar = TempleUtil.findNearestAltar(level, player.blockPosition(), TempleUtil.EFFECT_RADIUS + 2);
            boolean inZone = false;
            float intensity = 0.0F;
            if (altar != null) {
                double dist = TempleUtil.distanceTo(altar, player.getX(), player.getY(), player.getZ());
                if (dist <= TempleUtil.EFFECT_RADIUS) {
                    inZone = true;
                    double progress = Math.max(0.0D, Math.min(1.0D, 1.0D - dist / TempleUtil.EFFECT_RADIUS));
                    intensity = (float) (progress * progress);
                }
                if (tickCounter % 20 == 0) {
                    killWildAnimals(level, altar);
                }
            }

            CurseLevel curse = CurseManager.tick(player, inZone, tickCounter, INTERVAL);
            if (inZone && tickCounter % 100 == 0) {
                recharge(player.getMainHandItem());
                recharge(player.getOffhandItem());
            }
            severe |= curse.isMax();
            packets.put(player, new DeathZoneSyncPacket(inZone, intensity, curse.ordinal(), false));
        }

        boolean bloodMoon = BloodMoonManager.tick(level.dimension(), severe, INTERVAL);
        packets.forEach((player, p) -> sendIfChanged(player,
                new DeathZoneSyncPacket(p.inZone(), p.intensity(), p.curseLevel(), bloodMoon)));
    }

    private static void sendIfChanged(ServerPlayer player, DeathZoneSyncPacket packet) {
        DeathZoneSyncPacket last = LAST_SENT.get(player.getUUID());
        if (last == null || last.inZone() != packet.inZone()
                || Math.abs(last.intensity() - packet.intensity()) > 0.01F
                || last.curseLevel() != packet.curseLevel()
                || last.bloodMoonActive() != packet.bloodMoonActive()) {
            LAST_SENT.put(player.getUUID(), packet);
            ModNetworking.sendToPlayer(player, packet);
        }
    }

    private static void recharge(ItemStack stack) {
        if (!stack.is(ModItems.SYLVARIA_CURSED_SHARD.get())) return;
        int charges = SylvariaCursedShardItem.getCharges(stack);
        if (charges < SylvariaCursedShardItem.MAX_CHARGES) {
            SylvariaCursedShardItem.setCharges(stack, charges + 1);
        }
    }

    /** Алтарь забирает только диких животных: питомцев, именованных и на поводке не трогает. */
    private static void killWildAnimals(ServerLevel level, BlockPos altar) {
        double r = TempleUtil.EFFECT_RADIUS;
        for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(altar).inflate(r),
                a -> TempleUtil.distanceTo(altar, a.getX(), a.getY(), a.getZ()) <= r)) {
            boolean owned = animal.hasCustomName() || animal.isLeashed()
                    || animal instanceof TamableAnimal tame && tame.isTame()
                    || animal instanceof AbstractHorse horse && horse.isTamed();
            if (!owned) {
                animal.hurt(level.damageSources().magic(), Float.MAX_VALUE);
            }
        }
    }

    private static void reset(ServerPlayer player) {
        LAST_SENT.remove(player.getUUID());
        CurseManager.reset(player);
        ModNetworking.sendToPlayer(player, new DeathZoneSyncPacket(false, 0.0F, 0, false));
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != ModDimensions.SYLVARIA_LEVEL && event.getEntity() instanceof ServerPlayer player) {
            reset(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            reset(player);
        }
    }

    /** Статическое состояние не должно переезжать в другой мир той же игровой сессии. */
    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        tickCounter = 0;
        LAST_SENT.clear();
        BloodMoonManager.clear();
        CurseMarkManager.clear();
        SylvariaPortalBlock.clearState();
    }
}
