package net.sylvariamod.worldgen;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;

/**
 * Сканирует объём вокруг точки размещения в поисках уже сгенерированной листвы Sylvaria
 * (деревья к этому моменту уже стоят - в biome.json эта фича добавлена ПОСЛЕ
 * "sylvaria:sylvaria_tree" в том же шаге генерации, а фичи одного шага выполняются по
 * порядку списка) и с шансом вешает sylvaria_glow_pod на нижнюю грань подходящих листьев.
 * Ни один встроенный тип JSON-фичи не умеет "прицепиться к потолку из конкретного блока" -
 * та же причина, по которой FlowerAlleyFeature тоже написан на Java, а не как random_patch.
 */
public class HangingPodFeature extends Feature<NoneFeatureConfiguration> {

    private static final int RADIUS_XZ = 6;
    private static final int ABOVE_SURFACE = 16; // высота сканирования над локальной поверхностью
    private static final float CHANCE = 0.16F;   // шанс на каждый подходящий лист

    public HangingPodFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        boolean placedAny = false;

        for (int dx = -RADIUS_XZ; dx <= RADIUS_XZ; dx++) {
            for (int dz = -RADIUS_XZ; dz <= RADIUS_XZ; dz++) {
                int x = origin.getX() + dx;
                int z = origin.getZ() + dz;
                // Локальная высота поверхности в этой колонке - надёжнее на неровном рельефе,
                // чем фиксированное окно от Y самой origin-точки.
                int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                int fromY = surfaceY - 1;
                int toY = surfaceY + ABOVE_SURFACE;

                for (int y = fromY; y <= toY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.is(ModBlocks.SYLVARIA_LEAVES.get())) continue;

                    BlockPos below = pos.below();
                    if (!level.getBlockState(below).isAir()) continue;
                    if (random.nextFloat() > CHANCE) continue;
                    if (!level.ensureCanWrite(below)) continue;

                    level.setBlock(below, ModBlocks.SYLVARIA_GLOW_POD.get().defaultBlockState(), 2);
                    placedAny = true;
                }
            }
        }
        return placedAny;
    }
}
