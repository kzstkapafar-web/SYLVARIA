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

    /**
     * ДИАГНОСТИЧЕСКИЙ РУБИЛЬНИК (временный, для чистого эксперимента): если true, весь код
     * зоны храма (DeathZoneManager, AltarSpawnGuard, TempleZoneClientHandler на клиенте)
     * полностью отключается - findNearestAltar всегда мгновенно возвращает null, ничего не
     * сканируя. Нужно однозначно ответить на вопрос "чанки не грузятся из-за моего кода или
     * это было всегда, независимо от него" - без этого мы просто продолжим гадать вслепую.
     * После эксперимента вернуть обратно в false.
     */
    public static final boolean DISABLED_FOR_DEBUGGING = true;

    // Радиус реального воздействия зоны храма (блоков). Единственное число, которым
    // управляется вся зона - меняешь его здесь, и меняется и урон/эффекты, и синхронизация,
    // и (через AltarSpawnGuard) радиус запрета спавна.
    public static final int EFFECT_RADIUS = 10;

    // Немного шире эффекта, чтобы не терять храм у самой границы радиуса при поиске.
    private static final int SEARCH_RADIUS = 12;

    // ОПТИМИЗАЦИЯ (по логу "Can't keep up! ... 54 ticks behind" сразу после входа в
    // Sylvaria): вертикальный радиус скана раньше был равен горизонтальному (SEARCH_RADIUS),
    // то есть куб 25x25x25 = до 15625 обращений к блокам за один вызов, когда чанки вокруг
    // уже загружены (а они загружены - именно там стоит игрок). Алтарь - наземная
    // конструкция, ему не нужно искать так далеко по высоте: уменьшаем вертикальный радиус
    // отдельно от горизонтального, это почти вдвое сокращает объём сканирования без потери
    // корректности для реального сценария (алтарь на разумной высоте от игрока).
    private static final int VERTICAL_SEARCH_RADIUS = 6;

    // Радиус, в котором запрещён обычный ванильный спавн мобов (см. AltarSpawnGuard).
    // Чуть шире EFFECT_RADIUS - площадка перед алтарём не должна становиться ареной.
    public static final int NO_SPAWN_RADIUS = 14;

    /**
     * ИСПРАВЛЕНО (найдено по логу зависания на "Подготовка области возрождения"): раньше
     * этот метод сканировал блоки БЕЗ проверки, загружен ли чанк. AltarSpawnGuard вызывает
     * findNearestAltar на КАЖДОЕ появление сущности в мире (EntityJoinLevelEvent) - в том
     * числе во время генерации спавн-зоны, когда чанк вокруг только что созданной сущности
     * ещё может быть не сгенерирован. level.getBlockState(...) на незагруженной позиции
     * способен синхронно запустить генерацию этого чанка - а поскольку сам вызов происходит
     * ИЗНУТРИ уже идущей генерации мира, это реентрантный вызов в генератор чанков, который
     * к этому не готов - и приводит к зависанию/дедлоку ровно в той точке, что видна в логе.
     *
     * Теперь чанк каждой колонки (x,z) проверяется на загруженность ОДИН раз перед тем, как
     * сканировать 25 блоков по Y в ней - если чанк не загружен, колонка просто пропускается
     * (трактуется как "алтаря здесь нет"), вместо того чтобы форсировать его загрузку.
     */
    public static BlockPos findNearestAltar(LevelAccessor level, BlockPos center) {
        if (DISABLED_FOR_DEBUGGING) return null;

        BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();
        BlockPos nearest = null;
        long bestDistSq = Long.MAX_VALUE;
        int cx = center.getX(), cy = center.getY(), cz = center.getZ();

        for (int dx = -SEARCH_RADIUS; dx <= SEARCH_RADIUS; dx++) {
            for (int dz = -SEARCH_RADIUS; dz <= SEARCH_RADIUS; dz++) {
                int x = cx + dx, z = cz + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    continue; // не форсируем загрузку/генерацию чанка - просто пропускаем
                }
                for (int dy = -VERTICAL_SEARCH_RADIUS; dy <= VERTICAL_SEARCH_RADIUS; dy++) {
                    int y = cy + dy;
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
