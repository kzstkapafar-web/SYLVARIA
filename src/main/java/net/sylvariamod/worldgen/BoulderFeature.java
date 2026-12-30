package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/** Замшелые валуны неровной формы с плитами по краям. */
public class BoulderFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolid()) return false;

        int count = 1 + random.nextInt(3);
        for (int i = 0; i < count; i++) {
            BlockPos center = origin.offset(random.nextInt(5) - 2, -1, random.nextInt(5) - 2);
            double rx = 1.2 + random.nextDouble() * (i == 0 ? 1.8 : 0.8);
            double ry = 0.9 + random.nextDouble() * (i == 0 ? 1.4 : 0.5);
            double rz = 1.2 + random.nextDouble() * (i == 0 ? 1.8 : 0.8);
            for (int x = -3; x <= 3; x++) {
                for (int y = -2; y <= 3; y++) {
                    for (int z = -3; z <= 3; z++) {
                        double d = x * x / (rx * rx) + y * y / (ry * ry) + z * z / (rz * rz)
                                + (random.nextDouble() - 0.5) * 0.35;
                        BlockPos p = center.offset(x, y, z);
                        if (d <= 1.0) {
                            boolean moss = y > 0 && random.nextFloat() < 0.6F;
                            put(level, p, (moss ? ModBlocks.SYLVARIA_MOSSY_MOONSTONE : ModBlocks.SYLVARIA_MOONSTONE)
                                    .get().defaultBlockState());
                        } else if (d <= 1.4 && y >= 0 && level.getBlockState(p.below()).isSolid() && random.nextInt(3) == 0) {
                            put(level, p, ModBlocks.SYLVARIA_MOONSTONE_SLAB.get().defaultBlockState());
                        }
                    }
                }
            }
        }
        return true;
    }
}
