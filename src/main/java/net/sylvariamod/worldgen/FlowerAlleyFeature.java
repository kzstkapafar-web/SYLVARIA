package net.sylvariamod.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

import java.util.List;

/**
 * "Аллея" цветов - виляющая линия из вперемешку разных видов цветов, с просветами (не сплошной
 * ковёр). Редкая (вероятность появления регулируется снаружи, в placed_feature, через
 * rarity_filter). Ни один встроенный тип ванильной JSON-фичи не размещает блоки вдоль
 * траектории - это единственная причина, почему тут понадобился настоящий Java-класс, а не
 * очередной random_patch.
 */
public class FlowerAlleyFeature extends Feature<NoneFeatureConfiguration> {

    private static final int MIN_LENGTH = 8;
    private static final int MAX_LENGTH = 13;

    public FlowerAlleyFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    private static List<Block> flowers() {
        return List.of(
                ModBlocks.SYLVARIA_FLOWER_STAR.get(),
                ModBlocks.SYLVARIA_FLOWER_BELL.get(),
                ModBlocks.SYLVARIA_FLOWER_SPIKY.get(),
                ModBlocks.SYLVARIA_FLOWER_CLUSTER.get()
        );
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        List<Block> flowers = flowers();

        double angle = random.nextDouble() * Math.PI * 2.0D;
        double dirX = Math.cos(angle);
        double dirZ = Math.sin(angle);
        int length = MIN_LENGTH + random.nextInt(MAX_LENGTH - MIN_LENGTH + 1);
        int halfWidth = 1 + random.nextInt(2);

        boolean placedAny = false;

        for (int step = 0; step <= length; step++) {
            // Лёгкое синусоидальное виляние поперёк направления движения - живая тропинка,
            // а не идеально прямая линейка.
            double wobble = Math.sin(step * 0.45D) * 1.6D;
            double baseX = origin.getX() + dirX * step - dirZ * wobble;
            double baseZ = origin.getZ() + dirZ * step + dirX * wobble;

            for (int w = -halfWidth; w <= halfWidth; w++) {
                if (random.nextFloat() > 0.55F) continue; // просветы, не сплошной ковёр

                double px = baseX - dirZ * w + (random.nextDouble() - 0.5D);
                double pz = baseZ + dirX * w + (random.nextDouble() - 0.5D);
                int x = (int) Math.floor(px);
                int z = (int) Math.floor(pz);

                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                BlockPos pos = new BlockPos(x, y, z);

                if (!level.getBlockState(pos).isAir()) continue;
                if (!isValidGround(level.getBlockState(pos.below()))) continue;

                if (!level.ensureCanWrite(pos)) continue;

                Block flower = flowers.get(random.nextInt(flowers.size()));
                level.setBlock(pos, flower.defaultBlockState(), 2);
                placedAny = true;
            }
        }
        return placedAny;
    }

    private static boolean isValidGround(BlockState state) {
        return state.is(BlockTags.DIRT)
                || state.is(Blocks.PODZOL)
                || state.is(Blocks.MYCELIUM)
                || state.is(Blocks.MOSS_BLOCK)
                || state.is(Blocks.GRASS_BLOCK);
    }
}
