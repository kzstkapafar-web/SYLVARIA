package net.sylvariamod.portal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaPortalBlock;
import net.sylvariamod.dimension.ModDimensions;

import java.util.Comparator;
import java.util.List;

/** Что появляется на другой стороне: существующий портал рядом или новый на поверхности. */
public final class SylvariaTeleporter {

    private static final int REUSE_RADIUS = 32;
    private static final int PADDING = 4;
    private static final int MAX_SEARCH_RADIUS = 128;
    private static final int RING_STEP = 12;
    private static final int POINTS_PER_RING = 16;
    private static final int FLAGS = 2 | 16; // без обновления соседей

    private SylvariaTeleporter() {
    }

    public static Vec3 resolve(ServerLevel level, BlockPos source, Direction.Axis axis, int width, int height) {
        PortalRegistrySavedData registry = PortalRegistrySavedData.get(level);

        List<PortalRegistrySavedData.Entry> nearby = registry.portals().stream()
                .filter(e -> horizontalDistSq(e.pos(), source) <= (long) REUSE_RADIUS * REUSE_RADIUS)
                .sorted(Comparator.comparingLong(e -> horizontalDistSq(e.pos(), source)))
                .toList();
        for (PortalRegistrySavedData.Entry entry : nearby) {
            level.getChunk(entry.pos());
            if (level.getBlockState(entry.pos()).getBlock() instanceof SylvariaPortalBlock) {
                SylvariaPortalShape.Shape real = SylvariaPortalShape.measureIgnited(level, entry.pos());
                if (real != null) {
                    return standPos(real.interior(), real.axis(), real.width());
                }
            }
            registry.remove(entry);
        }

        BlockPos anchor = findSpot(level, registry, source, width, height);
        build(level, anchor, axis, width, height);
        registry.add(anchor, axis, width, height);
        return standPos(anchor, axis, width);
    }

    private static long horizontalDistSq(BlockPos a, BlockPos b) {
        long dx = a.getX() - b.getX();
        long dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    private static Vec3 standPos(BlockPos interior, Direction.Axis axis, int width) {
        double along = width / 2.0D;
        return axis == Direction.Axis.X
                ? new Vec3(interior.getX() + along, interior.getY(), interior.getZ() + 0.5D)
                : new Vec3(interior.getX() + 0.5D, interior.getY(), interior.getZ() + along);
    }

    private static BlockPos surfacePos(ServerLevel level, int x, int z) {
        // без этого getHeight в незагруженном чанке возвращает дно мира
        level.getChunk(x >> 4, z >> 4);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, y - 1, z);
        while (pos.getY() > level.getMinBuildHeight() + 8 && isVegetation(level.getBlockState(pos))) {
            pos.move(Direction.DOWN);
        }
        y = pos.getY() + 1;
        if (y <= level.getMinBuildHeight() + 8) {
            y = 80;
        }
        return new BlockPos(x, Math.min(y, level.getMaxBuildHeight() - 30), z);
    }

    private static boolean isVegetation(BlockState state) {
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        return state.isAir() || state.canBeReplaced() || state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)
                || state.is(ModBlocks.SYLVARIA_MUSHROOM_CAP.get()) || state.is(ModBlocks.SYLVARIA_MUSHROOM_STEM.get());
    }

    private static BlockPos findSpot(ServerLevel level, PortalRegistrySavedData registry, BlockPos source,
                                     int width, int height) {
        if (isFree(registry, source.getX(), source.getZ(), width, height)) {
            return surfacePos(level, source.getX(), source.getZ());
        }
        for (int radius = RING_STEP; radius <= MAX_SEARCH_RADIUS; radius += RING_STEP) {
            for (int i = 0; i < POINTS_PER_RING; i++) {
                double angle = Math.PI * 2 * i / POINTS_PER_RING;
                int x = source.getX() + (int) Math.round(Math.cos(angle) * radius);
                int z = source.getZ() + (int) Math.round(Math.sin(angle) * radius);
                if (isFree(registry, x, z, width, height)) {
                    return surfacePos(level, x, z);
                }
            }
        }
        return surfacePos(level, source.getX(), source.getZ()).above(height + 6);
    }

    private static boolean isFree(PortalRegistrySavedData registry, int x, int z, int width, int height) {
        int span = Math.max(width, height) + PADDING * 2;
        for (PortalRegistrySavedData.Entry e : registry.portals()) {
            if (Math.abs(e.pos().getX() - x) < span && Math.abs(e.pos().getZ() - z) < span) {
                return false;
            }
        }
        return true;
    }

    /** anchor - нижний левый блок проёма. */
    private static void build(ServerLevel level, BlockPos anchor, Direction.Axis axis, int width, int height) {
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        Direction front = axis == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        BlockState ground = (level.dimension() == ModDimensions.SYLVARIA_LEVEL
                ? ModBlocks.SYLVARIA_GRASS_BLOCK.get() : Blocks.GRASS_BLOCK).defaultBlockState();

        for (int w = -2; w <= width + 1; w++) {
            for (int d = -3; d <= 3; d++) {
                BlockPos column = anchor.relative(side, w).relative(front, d);
                for (int h = 0; h <= height + 1; h++) {
                    BlockPos p = column.above(h);
                    if (!level.getBlockState(p).is(Blocks.BEDROCK)) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
                    }
                }
                BlockPos floor = column.below();
                if (!level.getBlockState(floor).isSolid()) {
                    level.setBlock(floor, ground, FLAGS);
                }
            }
        }

        BlockState frame = ModBlocks.PORTAL_FRAME.get().defaultBlockState();
        BlockState portal = ModBlocks.SYLVARIA_PORTAL.get().defaultBlockState().setValue(SylvariaPortalBlock.AXIS, axis);
        for (int w = -1; w <= width; w++) {
            for (int h = -1; h <= height; h++) {
                boolean border = w == -1 || w == width || h == -1 || h == height;
                level.setBlock(anchor.relative(side, w).above(h), border ? frame : portal, FLAGS);
            }
        }
    }
}
