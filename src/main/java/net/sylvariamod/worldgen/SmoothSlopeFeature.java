package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/** Смягчает ступенчатые склоны: у каждого уступа в один блок кладёт плиту. */
public class SmoothSlopeFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int startX = context.origin().getX() & ~15;
        int startZ = context.origin().getZ() & ~15;

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                BlockPos pos = new BlockPos(x, y, z);
                BlockState below = level.getBlockState(pos.below());
                Block slab;
                if (below.is(ModBlocks.SYLVARIA_GRASS_BLOCK.get())) slab = ModBlocks.SYLVARIA_GRASS_SLAB.get();
                else if (below.is(ModBlocks.SYLVARIA_MOONSTONE.get())) slab = ModBlocks.SYLVARIA_MOONSTONE_SLAB.get();
                else continue;
                if (!level.getBlockState(pos).isAir()) continue;
                for (Direction dir : Direction.Plane.HORIZONTAL) {
                    BlockPos side = pos.relative(dir);
                    // сосед выше ровно на блок
                    if (level.ensureCanWrite(side)
                            && level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, side.getX(), side.getZ()) == y + 1) {
                        level.setBlock(pos, slab.defaultBlockState(), 2);
                        break;
                    }
                }
            }
        }
        return true;
    }
}
