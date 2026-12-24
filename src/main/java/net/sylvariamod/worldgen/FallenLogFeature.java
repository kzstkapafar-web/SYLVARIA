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

/** Поваленный ствол, поросший светящимися грибами. */
public class FallenLogFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockState log = ModBlocks.SYLVARIA_LOG.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, dir.getAxis());

        boolean placed = false;
        int length = 4 + random.nextInt(5);
        for (int i = 0; i < length; i++) {
            BlockPos p = origin.relative(dir, i);
            // ствол обрывается на уступе или воде, а не висит в воздухе
            if (!level.getBlockState(p.below()).isSolid() || !level.getFluidState(p).isEmpty()
                    || !put(level, p, log)) {
                break;
            }
            placed = true;
            if (random.nextInt(3) == 0) {
                put(level, p.above(), ModBlocks.SYLVARIA_GLOW_MUSHROOM_SMALL.get().defaultBlockState());
            }
        }
        return placed;
    }
}
