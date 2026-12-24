package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/** Голое высохшее дерево увядшей чащи. */
public class DeadTreeFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!onSoil(level, origin)) return false;

        BlockState log = ModBlocks.SYLVARIA_STRIPPED_LOG.get().defaultBlockState();
        int height = 5 + random.nextInt(7);
        for (int y = 0; y < height; y++) {
            put(level, origin.above(y), log);
        }
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            if (random.nextBoolean()) continue;
            BlockPos p = origin.above(2 + random.nextInt(height - 2));
            int length = 1 + random.nextInt(3);
            for (int i = 0; i < length; i++) {
                p = p.relative(dir);
                put(level, p, log.setValue(RotatedPillarBlock.AXIS, dir.getAxis()));
            }
            put(level, p.above(), log);
        }
        return true;
    }
}
