package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaSpikeBlock;

/** Друза: каменное гнездо и сужающиеся шпили разной высоты, самые высокие в середине. */
public class CrystalClusterFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getBlockState(origin.below()).isSolid()) return false;

        Block spike = random.nextInt(4) == 0 ? ModBlocks.SYLVARIA_VIOLET_SPIKE.get()
                : ModBlocks.SYLVARIA_CRYSTAL_SPIKE.get();
        int radius = 2 + random.nextInt(3);
        int peak = 3 + random.nextInt(radius * 2 + 2);

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z) / (radius + 0.5);
                if (d > 1) continue;
                int wx = origin.getX() + x;
                int wz = origin.getZ() + z;
                BlockPos ground = new BlockPos(wx, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, wx, wz), wz);
                if (Math.abs(ground.getY() - origin.getY()) > 3) continue;
                if (d < 0.65) {
                    put(level, ground, ModBlocks.SYLVARIA_MOONSTONE.get().defaultBlockState());
                    ground = ground.above();
                } else if (random.nextInt(3) == 0) {
                    put(level, ground, ModBlocks.SYLVARIA_MOONSTONE_SLAB.get().defaultBlockState());
                    continue;
                }
                if (random.nextFloat() > 0.75F - d * 0.45F) continue;
                int height = Math.max(1, (int) Math.round(peak * (1 - d * d) * (0.35 + random.nextDouble() * 0.65)));
                for (int y = 0; y < height; y++) {
                    int size = Math.min(2, height - 1 - y);
                    if (!put(level, ground.above(y), spike.defaultBlockState().setValue(SylvariaSpikeBlock.SIZE, size))) break;
                }
            }
        }
        return true;
    }
}
