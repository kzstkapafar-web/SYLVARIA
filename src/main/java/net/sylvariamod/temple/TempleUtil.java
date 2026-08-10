package net.sylvariamod.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.sylvariamod.block.ModBlocks;

/**
 * Общая логика поиска ближайшего алтаря - используется и на сервере (эффекты/убийство
 * животных), и на клиенте (визуал: туман/небо/луна), поэтому вынесена отдельно, без
 * привязки к Dist. LevelAccessor подходит и для ServerLevel, и для ClientLevel.
 */
public class TempleUtil {

    // Радиус реального воздействия зоны храма (блоков). Единственное число, которым
    // управляется вся зона - меняешь его здесь, и меняется и урон/эффекты, и синхронизация,
    // и (через AltarSpawnGuard) радиус запрета спавна.
    public static final int EFFECT_RADIUS = 10;

    // Немного шире эффекта, чтобы не терять храм у самой границы радиуса при поиске.
    private static final int SEARCH_RADIUS = 12;

    // Радиус, в котором запрещён обычный ванильный спавн мобов (см. AltarSpawnGuard).
    // Чуть шире EFFECT_RADIUS - площадка перед алтарём не должна становиться ареной.
    public static final int NO_SPAWN_RADIUS = 14;

    public static BlockPos findNearestAltar(LevelAccessor level, BlockPos center) {
        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        long bestDistSq = Long.MAX_VALUE;
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                for (int dy = -SEARCH_RADIUS; dy <= SEARCH_RADIUS; dy++) {
                    int x = cx + dx, y = cy + dy, z = cz + dz;
                    mutable.set(x, y, z);
                    if (level.getBlockState(mutable).is(ModBlocks.SYLVARIA_ALTAR.get())) {
                        long d2 = (long) dx * dx + (long) dy * dy + (long) dz * dz;
                        if (d2 < bestDistSq) {
                            bestDistSq = d2;
                            nearest = mutable.immutable();
                        }
                    }
                }
            }
        }
        return nearest;
    }

    public static double distanceTo(BlockPos altar, double x, double y, double z) {
        double dx = altar.getX() + 0.5D - x;
        double dy = altar.getY() + 0.5D - y;
        double dz = altar.getZ() + 0.5D - z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
