package net.sylvariamod.spawn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.sylvariamod.dimension.ModDimensions;
import net.sylvariamod.temple.TempleUtil;

/**
 * Запрещает только ЕСТЕСТВЕННЫЙ спавн у алтаря. Яйца призыва, /summon, размножение,
 * переход через портал и генерация чанков не затрагиваются.
 */
public class AltarSpawnGuard {

    @SubscribeEvent
    public static void onSpawnCheck(MobSpawnEvent.SpawnPlacementCheck event) {
        if (event.getSpawnType() != MobSpawnType.NATURAL) return;
        ServerLevel level = event.getLevel().getLevel();
        if (level.dimension() != ModDimensions.SYLVARIA_LEVEL || !level.getServer().isSameThread()) return;
        if (TempleUtil.findNearestAltar(level, event.getPos(), TempleUtil.NO_SPAWN_RADIUS) != null) {
            event.setResult(Event.Result.DENY);
        }
    }
}
