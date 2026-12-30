package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.block.SylvariaSpikeBlock;

/**
 * Ступенчатая пирамида 19x19 с алтарным залом и двумя сокровищницами.
 * origin - первый блок воздуха над землёй; пол храма лежит на уровне земли (y-1),
 * поэтому внутрь можно войти не прыгая.
 */
public class GrandTempleFeature extends SylvariaFeature {

    private static final int BASE_HALF = 9;
    private static final int HEIGHT = 11;
    private static final int MAX_SLOPE = 5;

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        // только на относительно ровном месте
        for (int x = -BASE_HALF; x <= BASE_HALF; x += BASE_HALF * 2) {
            for (int z = -BASE_HALF; z <= BASE_HALF; z += BASE_HALF * 2) {
                int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + x, origin.getZ() + z);
                if (Math.abs(y - origin.getY()) > MAX_SLOPE) return false;
            }
        }

        BlockState wall = ModBlocks.SYLVARIA_DARK_BRICKS.get().defaultBlockState();
        BlockState runed = ModBlocks.SYLVARIA_DARK_BRICKS_RUNED.get().defaultBlockState();
        BlockState cracked = ModBlocks.SYLVARIA_TEMPLE_STONE_CRACKED.get().defaultBlockState();
        BlockState pillar = ModBlocks.SYLVARIA_TEMPLE_PILLAR.get().defaultBlockState();
        BlockState runeFloor = ModBlocks.SYLVARIA_RUNE_FLOOR.get().defaultBlockState();
        BlockState light = runeFloor;
        BlockState spike = ModBlocks.SYLVARIA_VIOLET_SPIKE.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState moss = ModBlocks.SYLVARIA_MOSS_CARPET.get().defaultBlockState();

        // фундамент до твёрдой земли
        for (int x = -BASE_HALF; x <= BASE_HALF; x++) {
            for (int z = -BASE_HALF; z <= BASE_HALF; z++) {
                set(level, origin.offset(x, -1, z), wall);
                rootDown(level, origin.offset(x, -1, z), wall, 12);
            }
        }

        // ступенчатая масса
        for (int y = 0; y < HEIGHT; y++) {
            int half = BASE_HALF - (y + 1) / 2;
            for (int x = -half; x <= half; x++) {
                for (int z = -half; z <= half; z++) {
                    BlockState state = wall;
                    if (Math.abs(x) == half && Math.abs(z) == half) {
                        state = pillar;
                    } else if (Math.abs(x) == half || Math.abs(z) == half) {
                        float roll = random.nextFloat();
                        state = roll < 0.10F ? runed : roll < 0.22F ? cracked : wall;
                    }
                    set(level, origin.offset(x, y, z), state);
                }
            }
        }

        // на уступах: кристальные обелиски по углам и пятна мха
        for (int y = 1; y < HEIGHT; y += 2) {
            int half = BASE_HALF - y / 2;              // край ступени, на которой стоим
            int top = y + (y + 1 < HEIGHT ? 0 : 1);
            for (int x : new int[]{-half, half}) {
                for (int z : new int[]{-half, half}) {
                    set(level, origin.offset(x, top, z), spike.setValue(SylvariaSpikeBlock.SIZE, 1));
                    set(level, origin.offset(x, top + 1, z), spike);
                }
            }
            for (int i = -half + 1; i < half; i++) {
                if (random.nextInt(4) == 0) set(level, origin.offset(i, top, -half), moss);
                if (random.nextInt(4) == 0) set(level, origin.offset(-half, top, i), moss);
                if (random.nextInt(4) == 0) set(level, origin.offset(half, top, i), moss);
            }
        }

        // алтарный зал и сокровищницы
        room(level, origin, -3, 3, -3, 3, 3, runeFloor, wall);
        room(level, origin, -7, -5, -2, 2, 2, runeFloor, wall);
        room(level, origin, 5, 7, -2, 2, 2, runeFloor, wall);
        fill(level, origin, -4, -4, 0, 1, -1, 1, air);
        fill(level, origin, 4, 4, 0, 1, -1, 1, air);
        for (int x : new int[]{-3, 3}) {
            for (int z : new int[]{-3, 3}) {
                fill(level, origin, x, x, 0, 2, z, z, pillar);
                set(level, origin.offset(x, 3, z), light);
            }
        }
        set(level, origin.offset(-6, 3, 0), light);
        set(level, origin.offset(6, 3, 0), light);
        set(level, origin, ModBlocks.SYLVARIA_ALTAR.get().defaultBlockState());

        chest(level, random, origin.offset(-7, 0, 0), Direction.EAST, "temple_shard");
        chest(level, random, origin.offset(7, 0, 0), Direction.WEST, "temple_book");

        // вход с юга и портик
        for (int z = 4; z <= 13; z++) {
            for (int x = -1; x <= 1; x++) {
                set(level, origin.offset(x, -1, z), z % 3 == 0 ? runeFloor : wall);
                rootDown(level, origin.offset(x, -1, z), wall, 6);
                for (int y = 0; y <= 2; y++) {
                    set(level, origin.offset(x, y, z), air);
                }
            }
        }
        for (int x : new int[]{-2, 2}) {
            fill(level, origin, x, x, 0, 2, 11, 11, pillar);
            rootDown(level, origin.offset(x, 0, 11), wall, 8);
        }
        fill(level, origin, -2, 2, 3, 3, 11, 11, runed);
        return true;
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        if (level.ensureCanWrite(pos)) {
            level.setBlock(pos, state, 2);
        }
    }

    private static void fill(WorldGenLevel level, BlockPos origin, int x1, int x2, int y1, int y2,
                             int z1, int z2, BlockState state) {
        for (int x = x1; x <= x2; x++) {
            for (int y = y1; y <= y2; y++) {
                for (int z = z1; z <= z2; z++) {
                    set(level, origin.offset(x, y, z), state);
                }
            }
        }
    }

    private static void room(WorldGenLevel level, BlockPos origin, int x1, int x2, int z1, int z2, int top,
                             BlockState runeFloor, BlockState wall) {
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                set(level, origin.offset(x, -1, z), Math.floorMod(x + z, 3) == 0 ? runeFloor : wall);
            }
        }
        fill(level, origin, x1, x2, 0, top, z1, z2, Blocks.AIR.defaultBlockState());
    }

    private static void chest(WorldGenLevel level, RandomSource random, BlockPos pos, Direction facing, String loot) {
        if (!level.ensureCanWrite(pos)) return;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), 2);
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "chests/" + loot));
        RandomizableContainer.setBlockEntityLootTable(level, random, pos, key);
    }
}
