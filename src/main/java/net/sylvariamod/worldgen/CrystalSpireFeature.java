package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/** Друза наклонных кристальных шпилей с мелкими кристаллами вокруг. */
public class CrystalSpireFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolid()) return false;

        BlockState crystal = ModBlocks.SYLVARIA_CRYSTAL_BLOCK.get().defaultBlockState();
        int spires = 3 + random.nextInt(4);
        for (int i = 0; i < spires; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double tilt = i == 0 ? 0.1 : 0.3 + random.nextDouble() * 0.5;
            int length = i == 0 ? 8 + random.nextInt(6) : 4 + random.nextInt(5);
            for (int step = -2; step < length; step++) {
                double out = step * tilt;
                BlockPos center = origin.offset((int) Math.round(Math.cos(angle) * out), step,
                        (int) Math.round(Math.sin(angle) * out));
                put(level, center, crystal);
                if (step < length / 2) {
                    put(level, center.east(), crystal);
                    put(level, center.south(), crystal);
                    if (i == 0) {
                        put(level, center.west(), crystal);
                        put(level, center.north(), crystal);
                    }
                }
            }
        }

        BlockState shard = ModBlocks.SYLVARIA_GLOW_CRYSTAL.get().defaultBlockState();
        for (int i = 0; i < 24; i++) {
            int x = origin.getX() + random.nextInt(11) - 5;
            int z = origin.getZ() + random.nextInt(11) - 5;
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (level.getBlockState(p).isAir() && shard.canSurvive(level, p)) {
                put(level, p, shard);
            }
        }
        return true;
    }
}
