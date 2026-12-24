package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Древнее дерево: ствол 2x2 с корнями, ветвями и многоярусной кроной (16-25 блоков). */
public class GiantTreeFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!onSoil(level, origin)) return false;

        int height = 16 + random.nextInt(10);
        BlockState log = ModBlocks.SYLVARIA_LOG.get().defaultBlockState();
        Set<BlockPos> logs = new HashSet<>();
        Set<BlockPos> leaves = new LinkedHashSet<>();

        // ствол
        for (int y = 0; y < height; y++) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    BlockPos p = origin.offset(dx, y, dz);
                    if (put(level, p, log)) logs.add(p);
                    if (y == 0) rootDown(level, p, log, 4);
                }
            }
        }

        // корни
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            BlockPos base = origin.offset(dir.getStepX() > 0 ? 1 : 0, 0, dir.getStepZ() > 0 ? 1 : 0);
            int length = 2 + random.nextInt(3);
            for (int i = 1; i <= length; i++) {
                BlockPos p = base.relative(dir, i).above(Math.max(0, 2 - i));
                if (put(level, p, log.setValue(RotatedPillarBlock.AXIS, dir.getAxis()))) logs.add(p);
                rootDown(level, p, log, 4);
            }
        }

        // ветви с клубами листвы
        int branches = 4 + random.nextInt(3);
        double start = random.nextDouble() * Math.PI * 2;
        for (int b = 0; b < branches; b++) {
            double angle = start + b * Math.PI * 2 / branches + (random.nextDouble() - 0.5) * 0.5;
            int fromY = height / 2 + random.nextInt(height / 2 - 2);
            int length = 4 + random.nextInt(4);
            BlockPos end = origin.above(fromY);
            Direction.Axis axis = Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle))
                    ? Direction.Axis.X : Direction.Axis.Z;
            for (int i = 1; i <= length; i++) {
                end = origin.offset((int) Math.round(Math.cos(angle) * i), fromY + i / 2,
                        (int) Math.round(Math.sin(angle) * i));
                if (put(level, end, log.setValue(RotatedPillarBlock.AXIS, axis))) logs.add(end);
            }
            blob(leaves, end.above(), 3 + random.nextInt(2), 2, random);
        }

        // вершина
        blob(leaves, origin.above(height), 5, 3, random);
        blob(leaves, origin.above(height + 2), 3, 2, random);

        placeLeaves(level, logs, leaves);
        return !logs.isEmpty();
    }

    private static void blob(Set<BlockPos> out, BlockPos center, int radius, int halfHeight, RandomSource random) {
        for (int x = -radius; x <= radius; x++) {
            for (int y = -halfHeight; y <= halfHeight; y++) {
                for (int z = -radius; z <= radius; z++) {
                    double d = (double) (x * x + z * z) / (radius * radius + 0.5)
                            + (double) (y * y) / (halfHeight * halfHeight + 0.5);
                    if (d <= 1.0 && (d < 0.7 || random.nextFloat() < 0.6F)) {
                        out.add(center.offset(x, y, z));
                    }
                }
            }
        }
    }

    /**
     * Ставит листву волнами от брёвен и проставляет честный distance (1..6): крона не опадает
     * сразу после генерации, но нормально опадает, если срубить дерево.
     */
    private static void placeLeaves(WorldGenLevel level, Set<BlockPos> logs, Set<BlockPos> leaves) {
        BlockState leaf = ModBlocks.SYLVARIA_LEAVES.get().defaultBlockState();
        List<BlockPos> frontier = new ArrayList<>(logs);
        for (int distance = 1; distance <= 6 && !frontier.isEmpty(); distance++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos from : frontier) {
                for (Direction dir : Direction.values()) {
                    BlockPos p = from.relative(dir);
                    if (leaves.remove(p) && level.ensureCanWrite(p) && level.getBlockState(p).isAir()) {
                        level.setBlock(p, leaf.setValue(LeavesBlock.DISTANCE, distance), 2);
                        next.add(p);
                    }
                }
            }
            frontier = next;
        }
    }
}
