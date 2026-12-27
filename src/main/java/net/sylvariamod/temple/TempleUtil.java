package net.sylvariamod.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.sylvariamod.poi.ModPoiTypes;

public final class TempleUtil {

    /** Радиус воздействия алтаря (блоков). */
    public static final int EFFECT_RADIUS = 10;
    /** Радиус, в котором нет естественного спавна. */
    public static final int NO_SPAWN_RADIUS = 14;

    private TempleUtil() {
    }

    public static BlockPos findNearestAltar(ServerLevel level, BlockPos center, int radius) {
        return level.getPoiManager()
                .findClosest(holder -> holder.is(ModPoiTypes.ALTAR.getId()), center, radius, PoiManager.Occupancy.ANY)
                .orElse(null);
    }

    public static double distanceTo(BlockPos altar, double x, double y, double z) {
        double dx = altar.getX() + 0.5D - x;
        double dy = altar.getY() + 0.5D - y;
        double dz = altar.getZ() + 0.5D - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
