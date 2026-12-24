package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/** Гигантский светящийся гриб: изогнутая ножка, куполообразная шляпка и свисающие стручки. */
public class GiantMushroomFeature extends SylvariaFeature {

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!onSoil(level, origin)) return false;

        int height = 7 + random.nextInt(9);
        int radius = 3 + random.nextInt(4);
        int lean = random.nextInt(4);
        double angle = random.nextDouble() * Math.PI * 2;
        boolean thick = height > 11;
        BlockState stem = ModBlocks.SYLVARIA_MUSHROOM_STEM.get().defaultBlockState();
        BlockState cap = ModBlocks.SYLVARIA_MUSHROOM_CAP.get().defaultBlockState();

        BlockPos top = origin;
        for (int y = 0; y < height; y++) {
            double bend = 1 - Math.cos((double) y / height * Math.PI / 2);
            top = origin.offset((int) Math.round(Math.cos(angle) * lean * bend), y,
                    (int) Math.round(Math.sin(angle) * lean * bend));
            put(level, top, stem);
            if (thick) {
                put(level, top.east(), stem);
                put(level, top.south(), stem);
                put(level, top.offset(1, 0, 1), stem);
            }
            if (y == 0) rootDown(level, top, stem, 3);
        }

        int capHeight = Math.max(2, radius * 2 / 3);
        for (int y = 0; y <= capHeight; y++) {
            double outer = radius * Math.sqrt(1 - Math.pow((double) y / (capHeight + 1), 2));
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    // полый купол: тонкая стенка и сплошная макушка
                    if (d <= outer + 0.4 && (d >= outer - 1.4 || y == capHeight)) {
                        put(level, top.offset(x, y + 1, z), cap);
                    }
                }
            }
        }
        // свисающий край
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= radius + 0.4 && d > radius - 0.8) {
                    BlockPos rim = top.offset(x, 0, z);
                    if (put(level, rim, cap) && random.nextInt(5) == 0) {
                        put(level, rim.below(), ModBlocks.SYLVARIA_GLOW_POD.get().defaultBlockState());
                    }
                }
            }
        }
        return true;
    }
}
