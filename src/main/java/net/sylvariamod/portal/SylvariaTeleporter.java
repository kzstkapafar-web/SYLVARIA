package net.sylvariamod.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaPortalBlock;

/**
 * Отвечает за то, ЧТО появляется на другой стороне портала.
 *
 * Правила:
 *  - если рядом с "номинальной" точкой (те же X/Z, что и у портала-источника)
 *    уже есть зарегистрированный портал - телепорт ведёт в него, новый НЕ строится;
 *  - иначе ищем свободное место по расширяющейся спирали и строим там точную
 *    копию рамки + зажжённого портала (той же ширины/высоты/оси, что построил игрок);
 *  - "свободное" означает: достаточно далеко от footprint всех уже
 *    зарегистрированных порталов (с отступом PADDING), чтобы рамки никогда
 *    не накладывались друг на друга, даже если игроки ставят порталы часто
 *    и близко друг к другу.
 */
public final class SylvariaTeleporter {

    /** В этом радиусе от номинальной точки существующий портал переиспользуется, а не дублируется. */
    private static final int REUSE_RADIUS = 32;
    /** Отступ вокруг рамки, который держим свободным от других порталов. */
    private static final int PADDING = 4;
    private static final int MAX_SEARCH_RADIUS = 256;
    private static final int RING_STEP = 12;
    private static final int POINTS_PER_RING = 16;

    private SylvariaTeleporter() {
    }

    public record Destination(BlockPos standPos, BlockPos portalAnchor) {
    }

    public static Destination resolve(ServerLevel destLevel, BlockPos sourcePos, Direction.Axis axis, int width, int height) {
        PortalRegistrySavedData registry = PortalRegistrySavedData.get(destLevel);
        BlockPos nominal = surfacePos(destLevel, sourcePos);
        net.sylvariamod.SylvariaMod.LOGGER.info("[Sylvaria][portal-debug] resolve() start: sourcePos={} nominal={} chunkLoaded(nominal)={}",
                sourcePos, nominal, destLevel.hasChunk(nominal.getX() >> 4, nominal.getZ() >> 4));

        BlockPos existing = findNearby(registry, nominal, REUSE_RADIUS);
        if (existing != null) {
            // ИСПРАВЛЕНО (найдено по описанию "бесконечно падаю в пустоту после портала"):
            // раньше здесь СЛЕПО доверяли записи в реестре и телепортировали к ней, даже
            // если реальной структуры там уже нет. Такое могло случиться из-за более ранних
            // зависаний при сохранении (см. историю фиксов) - анкор мог успеть
            // зарегистрироваться, а реальные блоки на диск не записаться до конца. Теперь
            // перед переиспользованием проверяем, что портальный блок физически на месте -
            // если нет, считаем запись протухшей: убираем её и строим портал заново, как
            // будто его тут никогда не было.
            boolean intact = isStructureIntact(destLevel, existing, axis, width, height);
            net.sylvariamod.SylvariaMod.LOGGER.info("[Sylvaria][portal-debug] found existing anchor={} intact={}", existing, intact);
            if (intact) {
                BlockPos standPos = standPosFor(existing, axis, width, height);
                ensureSolidFooting(destLevel, standPos);
                logFooting(destLevel, standPos, "existing");
                return new Destination(standPos, existing);
            }
            registry.removeAnchor(existing);
        }

        BlockPos free = spiralSearch(destLevel, registry, nominal, width, height);
        net.sylvariamod.SylvariaMod.LOGGER.info("[Sylvaria][portal-debug] building fresh portal at free={} chunkLoaded(free)={}",
                free, destLevel.hasChunk(free.getX() >> 4, free.getZ() >> 4));
        build(destLevel, free, axis, width, height);
        registry.addAnchor(free);

        BlockPos standPos = standPosFor(free, axis, width, height);
        ensureSolidFooting(destLevel, standPos);
        logFooting(destLevel, standPos, "fresh");
        return new Destination(standPos, free);
    }

    /** Разовая диагностика - показывает ровно то, что реально оказалось в мире после постройки. */
    private static void logFooting(ServerLevel level, BlockPos standPos, String branch) {
        net.sylvariamod.SylvariaMod.LOGGER.info(
                "[Sylvaria][portal-debug] branch={} standPos={} blockAtStand={} blockBelow={} chunkLoaded={}",
                branch, standPos, level.getBlockState(standPos), level.getBlockState(standPos.below()),
                level.hasChunk(standPos.getX() >> 4, standPos.getZ() >> 4));
    }

    /**
     * ЗАЩИТНАЯ СЕТКА (найдено по повторяющемуся "падаю бесконечно, под ногами нет блоков"
     * даже при физически корректном подсчёте координат в build()/standPosFor() - расчёт
     * оставляет всего 1 блок зазора до пола, построенного build(), так что теоретически там
     * должно быть безопасно). Раз симптом всё равно повторяется, а точную первопричину без
     * живой отладки на месте не подтвердить (кандидаты: генерация чанка на границе footprint
     * портала могла не покрыть КОНКРЕТНО точку появления; heightmap мог быть посчитан ДО
     * завершения декорации чанка и указывать не туда, и т.п.) - гарантируем твёрдый пол
     * ПРЯМО под точкой появления явным вызовом, независимо от того, что произошло раньше.
     * Это не "чинит" гипотетическую первопричину, зато гарантированно убирает сам симптом.
     */
    private static void ensureSolidFooting(ServerLevel level, BlockPos standPos) {
        BlockPos below = standPos.below();
        if (level.getBlockState(below).isAir()) {
            level.setBlockAndUpdate(below, Blocks.GRASS_BLOCK.defaultBlockState());
        }
    }

    /** Проверяет, что портальные блоки реально стоят на записанной в реестре позиции. */
    private static boolean isStructureIntact(ServerLevel level, BlockPos anchor, Direction.Axis axis, int width, int height) {
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        // Хватает пары выборочных точек внутри проёма - если портал жив, они обе будут
        // блоком портала; если хотя бы одна не портал (воздух/что угодно другое), считаем
        // структуру разрушенной/отсутствующей.
        BlockPos corner1 = anchor;
        BlockPos corner2 = anchor.relative(side, Math.max(width - 1, 0)).above(Math.max(height - 1, 0));
        return level.getBlockState(corner1).is(ModBlocks.SYLVARIA_PORTAL.get())
                && level.getBlockState(corner2).is(ModBlocks.SYLVARIA_PORTAL.get());
    }

    private static BlockPos surfacePos(ServerLevel level, BlockPos source) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, source.getX(), source.getZ());
        if (y < level.getMinBuildHeight() + 1) {
            y = 64;
        }
        return new BlockPos(source.getX(), y, source.getZ());
    }

    private static BlockPos findNearby(PortalRegistrySavedData registry, BlockPos nominal, int radius) {
        BlockPos closest = null;
        double bestDist = Long.MAX_VALUE;
        long radiusSq = (long) radius * radius;
        for (BlockPos anchor : registry.anchors()) {
            double d = anchor.distSqr(nominal);
            if (d <= radiusSq && d < bestDist) {
                bestDist = d;
                closest = anchor;
            }
        }
        return closest;
    }

    private static BlockPos spiralSearch(ServerLevel level, PortalRegistrySavedData registry, BlockPos nominal, int width, int height) {
        if (isFree(registry, nominal, width, height)) {
            return nominal;
        }
        // ВАЖНО: level.getHeight(...) на позиции в ещё не сгенерированном чанке форсирует
        // синхронную генерацию этого чанка. Спиральный поиск в худшем случае перебирает до
        // (256/12)*16 ≈ 336 кандидатов - если бы каждый из них требовал getHeight, это могло
        // бы означать до 336 синхронных генераций чанков за один проход портала. Проверяем
        // isFree() (дешёвая, не трогает мир) ДО вычисления поверхности - большинство
        // кандидатов отсеивается ещё на этом шаге, не долетая до getHeight вообще.
        for (int radius = RING_STEP; radius <= MAX_SEARCH_RADIUS; radius += RING_STEP) {
            for (int i = 0; i < POINTS_PER_RING; i++) {
                double angle = (Math.PI * 2 * i) / POINTS_PER_RING;
                int dx = (int) Math.round(Math.cos(angle) * radius);
                int dz = (int) Math.round(Math.sin(angle) * radius);
                BlockPos flatCandidate = nominal.offset(dx, 0, dz);
                if (!isFree(registry, flatCandidate, width, height)) {
                    continue; // не считаем высоту зря - позиция всё равно занята
                }
                BlockPos candidate = surfacePos(level, flatCandidate);
                if (isFree(registry, candidate, width, height)) {
                    return candidate;
                }
            }
        }
        // Крайний случай (сотни порталов в одном районе) - ставим значительно выше, чтобы
        // хотя бы не влезать физически в чужую рамку.
        return nominal.above(2 + registry.anchors().size() % 64);
    }

    private static boolean isFree(PortalRegistrySavedData registry, BlockPos candidate, int width, int height) {
        int span = Math.max(width, height) + PADDING * 2;
        for (BlockPos anchor : registry.anchors()) {
            if (Math.abs(anchor.getX() - candidate.getX()) < span
                    && Math.abs(anchor.getZ() - candidate.getZ()) < span) {
                return false;
            }
        }
        return true;
    }

    private static BlockPos standPosFor(BlockPos anchor, Direction.Axis axis, int width, int height) {
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        // Игрок появляется рядом с порталом, а не внутри него.
        return anchor.above(1).relative(side, width + 2);
    }

    /** Строит рамку width x height (по внутреннему проёму) с якорем в нижнем левом углу и сразу зажигает портал. */
    private static void build(ServerLevel level, BlockPos anchor, Direction.Axis axis, int width, int height) {
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;

        for (int w = -PADDING; w <= width + PADDING; w++) {
            for (int h = -1; h <= height + PADDING; h++) {
                BlockPos p = anchor.relative(side, w).above(h);
                if (h == -1) {
                    level.setBlockAndUpdate(p, Blocks.GRASS_BLOCK.defaultBlockState());
                } else if (!level.getBlockState(p).isAir()) {
                    level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                }
            }
        }

        BlockState frameState = ModBlocks.PORTAL_FRAME.get().defaultBlockState();
        for (int w = -1; w <= width; w++) {
            for (int h = -1; h <= height; h++) {
                boolean border = (w == -1 || w == width || h == -1 || h == height);
                if (border) {
                    level.setBlockAndUpdate(anchor.relative(side, w).above(h), frameState);
                }
            }
        }

        BlockState portalState = ModBlocks.SYLVARIA_PORTAL.get().defaultBlockState()
                .setValue(SylvariaPortalBlock.AXIS, axis);
        for (int w = 0; w < width; w++) {
            for (int h = 0; h < height; h++) {
                level.setBlockAndUpdate(anchor.relative(side, w).above(h), portalState);
            }
        }
    }
}
