package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/**
 * Наземный ярус целого чанка. Растения растут пятнами (плавный шум по координатам),
 * между пятнами остаются поляны; под кронами - опад и папоротники, на свету - трава и цветы.
 */
public class GroundCoverFeature extends SylvariaFeature {

    public enum Theme { ANCIENT, MOON, MARSH, CRYSTAL, WITHERED }

    private final Theme theme;

    public GroundCoverFeature(Theme theme) {
        this.theme = theme;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        int startX = context.origin().getX() & ~15;
        int startZ = context.origin().getZ() & ~15;
        long seed = level.getSeed();

        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                BlockState below = level.getBlockState(pos.below());
                if (!level.getFluidState(pos.below()).isEmpty()) {
                    if (theme == Theme.MARSH && level.getBlockState(pos).isAir() && random.nextInt(9) == 0) {
                        level.setBlock(pos, ModBlocks.SYLVARIA_LILY.get().defaultBlockState(), 2);
                    }
                    continue;
                }
                if (!level.getBlockState(pos).isAir()) continue;
                // на полублоке растение висело бы в воздухе
                if (below.getBlock() instanceof net.minecraft.world.level.block.SlabBlock) continue;
                boolean soil = below.is(BlockTags.DIRT);
                boolean rock = below.is(BlockTags.BASE_STONE_OVERWORLD);
                if (!soil && !rock) continue;

                double patch = noise(seed, x, z, 9);
                double detail = noise(seed ^ 0x5F3759DFL, x, z, 4);
                boolean shade = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) > pos.getY() + 2;
                float roll = random.nextFloat();

                if (rock) {
                    if (roll < 0.05F) set(level, pos, ModBlocks.SYLVARIA_PEBBLES.get());
                    else if (theme == Theme.CRYSTAL && roll < 0.08F && detail > 0.55) {
                        set(level, pos, ModBlocks.SYLVARIA_GLOW_CRYSTAL.get());
                    }
                    continue;
                }
                switch (theme) {
                    case ANCIENT -> {
                        if (shade) {
                            if (roll < 0.22F && patch > 0.5) set(level, pos, ModBlocks.SYLVARIA_FERN.get());
                            else if (roll < 0.45F) set(level, pos, ModBlocks.SYLVARIA_LEAF_LITTER.get());
                        } else if (patch > 0.55) {
                            if (roll < 0.5F) set(level, pos, ModBlocks.SYLVARIA_SHORT_GRASS.get());
                            else if (roll < 0.56F && detail > 0.6) set(level, pos, ModBlocks.SYLVARIA_FLOWER_STAR.get());
                            else if (roll < 0.57F) tall(level, pos, ModBlocks.SYLVARIA_TALL_BLOOM.get());
                        } else if (patch < 0.3 && roll < 0.4F) {
                            set(level, pos, ModBlocks.SYLVARIA_MOSS_CARPET.get());
                        } else if (roll < 0.12F) set(level, pos, ModBlocks.SYLVARIA_SHORT_GRASS.get());
                    }
                    case MOON -> {
                        if (shade && roll < 0.55F) set(level, pos, ModBlocks.SYLVARIA_PETAL_CARPET.get());
                        else if (patch > 0.58 && roll < 0.45F) {
                            set(level, pos, detail > 0.5 ? ModBlocks.SYLVARIA_FLOWER_BELL.get() : ModBlocks.SYLVARIA_FLOWER_STAR.get());
                        } else if (roll < 0.3F) set(level, pos, ModBlocks.SYLVARIA_SHORT_GRASS.get());
                        else if (roll > 0.985F) tall(level, pos, ModBlocks.SYLVARIA_TALL_BLOOM.get());
                    }
                    case MARSH -> {
                        if (nearWater(level, pos) && roll < 0.35F) tall(level, pos, ModBlocks.SYLVARIA_REEDS.get());
                        else if (patch > 0.5 && roll < 0.35F) set(level, pos, ModBlocks.SYLVARIA_FERN.get());
                        else if (patch < 0.35 && roll < 0.5F) set(level, pos, ModBlocks.SYLVARIA_MOSS_CARPET.get());
                        else if (roll < 0.25F) set(level, pos, ModBlocks.SYLVARIA_SHORT_GRASS.get());
                        else if (roll > 0.99F) set(level, pos, ModBlocks.SYLVARIA_FLOWER_CLUSTER.get());
                    }
                    case CRYSTAL -> {
                        if (patch > 0.55 && roll < 0.35F) set(level, pos, ModBlocks.SYLVARIA_SHORT_GRASS.get());
                        else if (detail > 0.7 && roll < 0.15F) set(level, pos, ModBlocks.SYLVARIA_GLOW_CRYSTAL.get());
                        else if (roll > 0.985F) set(level, pos, ModBlocks.SYLVARIA_FLOWER_CLUSTER.get());
                        else if (roll > 0.96F) set(level, pos, ModBlocks.SYLVARIA_PEBBLES.get());
                    }
                    case WITHERED -> {
                        if (roll < 0.03F) set(level, pos, ModBlocks.SYLVARIA_PEBBLES.get());
                        else if (patch > 0.68 && roll < 0.18F) set(level, pos, ModBlocks.SYLVARIA_FLOWER_SPIKY.get());
                        else if (patch < 0.25 && roll < 0.1F) set(level, pos, Blocks.DEAD_BUSH);
                    }
                }
            }
        }
        return true;
    }

    private static void set(WorldGenLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        if (state.canSurvive(level, pos)) level.setBlock(pos, state, 2);
    }

    private static void tall(WorldGenLevel level, BlockPos pos, Block block) {
        BlockState state = block.defaultBlockState();
        if (!level.getBlockState(pos.above()).isAir() || !state.canSurvive(level, pos)) return;
        level.setBlock(pos, state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.LOWER), 2);
        level.setBlock(pos.above(), state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER), 2);
    }

    private static boolean nearWater(WorldGenLevel level, BlockPos pos) {
        for (int d = -2; d <= 2; d++) {
            if (!level.getFluidState(pos.offset(d, -1, 0)).isEmpty()
                    || !level.getFluidState(pos.offset(0, -1, d)).isEmpty()) return true;
        }
        return false;
    }

    /** Плавный шум 0..1, одинаковый по обе стороны границ чанков. */
    private static double noise(long seed, int x, int z, int scale) {
        int ix = Math.floorDiv(x, scale);
        int iz = Math.floorDiv(z, scale);
        double fx = (double) Math.floorMod(x, scale) / scale;
        double fz = (double) Math.floorMod(z, scale) / scale;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(seed, ix, iz) + (hash(seed, ix + 1, iz) - hash(seed, ix, iz)) * fx;
        double b = hash(seed, ix, iz + 1) + (hash(seed, ix + 1, iz + 1) - hash(seed, ix, iz + 1)) * fx;
        return a + (b - a) * fz;
    }

    private static double hash(long seed, int x, int z) {
        long h = seed + x * 341873128712L + z * 132897987541L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 1023) / 1023.0;
    }
}
