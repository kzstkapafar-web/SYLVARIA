package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.item.ModItems;

/**
 * Большой храмовый комплекс - по запросу пользователя (файл "храм.txt").
 *
 * ПЕРЕДЕЛАНО ВО ВТОРОЙ РАЗ по отзыву: "не прямоугольная коробка, а ступенчатая пирамида
 * (как египетские) с входом, коридорами и двумя комнатами".
 *
 * Форма - ступенчатая пирамида (террасами - геометрически надёжнее строить циклами, чем
 * гладкий 45-градусный скат, и так же однозначно читается как "древняя пирамида-храм").
 * Основание 19x19, высота 11, сужается на 1 блок с каждой стороны каждые 2 уровня.
 *
 * Раскладка по X на уровне нижних террас (везде между "карвед"-зонами оставлена СПЛОШНАЯ
 * стена толщиной ровно 1 блок, которая и прорезается для дверных проёмов - без пересечений
 * границ между зонами, как было в первой версии):
 *
 *   [Ниша осколка: -7..-5] [стена: -4] [Алтарная комната: -3..3] [стена: 4] [Ниша книги: 5..7]
 *
 * Вход - прямой коридор с южной грани (dz от алтарной стены наружу за пределы пирамиды).
 */
public class GrandTempleFeature extends Feature<NoneFeatureConfiguration> {

    private static final int BASE_HALF = 9;   // основание 19x19
    private static final int HEIGHT = 11;
    private static final int STEP_EVERY = 2;

    public GrandTempleFeature(com.mojang.serialization.Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();

        if (!level.getBlockState(origin.below()).isSolid() && !level.getBlockState(origin).isSolid()) {
            return false;
        }

        BlockState wall = ModBlocks.SYLVARIA_DARK_BRICKS.get().defaultBlockState();
        BlockState wallRuned = ModBlocks.SYLVARIA_DARK_BRICKS_RUNED.get().defaultBlockState();
        BlockState wallCracked = ModBlocks.SYLVARIA_TEMPLE_STONE_CRACKED.get().defaultBlockState();
        BlockState pillar = ModBlocks.SYLVARIA_TEMPLE_PILLAR.get().defaultBlockState();
        BlockState runeFloor = ModBlocks.SYLVARIA_RUNE_FLOOR.get().defaultBlockState();
        BlockState light = ModBlocks.SYLVARIA_GLOW_CRYSTAL.get().defaultBlockState();
        BlockState altar = ModBlocks.SYLVARIA_ALTAR.get().defaultBlockState();

        // 1. Сплошная ступенчатая масса пирамиды.
        buildSteppedPyramid(level, origin, wall, wallRuned, wallCracked, pillar, random);

        // 2. Алтарная комната: dx -3..3, dz -3..3, пол dy=1, воздух dy=2..4.
        carveRoom(level, origin, -3, 3, -3, 3, 1, 4, runeFloor, wall, light, random);
        BlockPos altarPos = origin.offset(0, 2, 0);
        if (level.ensureCanWrite(altarPos)) {
            level.setBlock(altarPos, altar, 3);
        }

        // 3. Ниша осколка (запад): dx -7..-5 - между ней и алтарной ровно 1 блок стены (dx=-4).
        carveRoom(level, origin, -7, -5, -2, 2, 1, 4, runeFloor, wall, light, random);
        carveSingleWallDoorway(level, origin, -4, -1, 1, 2, 3);
        placeDisplay(level, origin.offset(-6, 1, 0), pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_SHARD.get()), Direction.EAST);

        // 4. Ниша книги (восток): dx 5..7, стена dx=4.
        carveRoom(level, origin, 5, 7, -2, 2, 1, 4, runeFloor, wall, light, random);
        carveSingleWallDoorway(level, origin, 4, -1, 1, 2, 3);
        placeDisplay(level, origin.offset(6, 1, 0), pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_BOOK.get()), Direction.WEST);

        // 5. Вход: коридор с южной стены алтарной комнаты (dz=4) наружу за пределы пирамиды.
        carveCorridor(level, origin, -1, 1, 4, 11, 1, 3, wall, light);

        return true;
    }

    /**
     * Сплошная ступенчатая масса - на каждом уровне высоты вычисляется сужающаяся
     * "полутолщина" и весь квадрат этого размера заполняется камнем. Внешнее кольцо каждой
     * террасы - редкие рунические/треснувшие вставки, на углах новых террас - колонны.
     */
    private void buildSteppedPyramid(WorldGenLevel level, BlockPos origin, BlockState wall,
                                      BlockState wallRuned, BlockState wallCracked, BlockState pillar,
                                      RandomSource random) {
        for (int dy = 0; dy < HEIGHT; dy++) {
            int tier = dy / STEP_EVERY;
            int half = Math.max(1, BASE_HALF - tier);

            for (int dx = -half; dx <= half; dx++) {
                for (int dz = -half; dz <= half; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) continue;

                    boolean edge = (Math.abs(dx) == half || Math.abs(dz) == half);
                    boolean corner = (Math.abs(dx) == half && Math.abs(dz) == half);

                    BlockState state;
                    if (corner && dy % STEP_EVERY == 0) {
                        state = pillar;
                    } else if (edge) {
                        float roll = random.nextFloat();
                        state = roll < 0.10F ? wallRuned : (roll < 0.20F ? wallCracked : wall);
                    } else {
                        state = wall;
                    }
                    level.setBlock(pos, state, 3);
                }
            }
        }
    }

    /** Вырезает комнату внутри массы: пол на floorY, воздух с floorY+1 по airToY включительно. */
    private void carveRoom(WorldGenLevel level, BlockPos origin, int xFrom, int xTo, int zFrom, int zTo,
                            int floorY, int airToY, BlockState runeFloor, BlockState wall, BlockState light,
                            RandomSource random) {
        for (int dx = xFrom; dx <= xTo; dx++) {
            for (int dz = zFrom; dz <= zTo; dz++) {
                BlockPos floorPos = origin.offset(dx, floorY, dz);
                if (level.ensureCanWrite(floorPos)) {
                    boolean rune = ((dx + dz) % 3 == 0);
                    level.setBlock(floorPos, rune ? runeFloor : wall, 3);
                }
                for (int dy = floorY + 1; dy <= airToY; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (level.ensureCanWrite(pos)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        BlockPos lightPos = origin.offset((xFrom + xTo) / 2, airToY, (zFrom + zTo) / 2);
        if (level.ensureCanWrite(lightPos)) {
            level.setBlock(lightPos, light, 3);
        }
    }

    /**
     * Прорезает ОДНУ колонну стены (толщиной 1 блок, на координате wallX) между двумя уже
     * вырезанными комнатами - именно поэтому раскладка выше специально оставляет ровно 1
     * блок зазора между зонами, без пересечений границ.
     */
    private void carveSingleWallDoorway(WorldGenLevel level, BlockPos origin, int wallX,
                                         int zFrom, int zTo, int yFrom, int yTo) {
        for (int dz = zFrom; dz <= zTo; dz++) {
            for (int dy = yFrom; dy <= yTo; dy++) {
                BlockPos pos = origin.offset(wallX, dy, dz);
                if (level.ensureCanWrite(pos)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
    }

    /** Входной коридор - от алтарной стены наружу за пределы пирамиды, с явным полом. */
    private void carveCorridor(WorldGenLevel level, BlockPos origin, int xFrom, int xTo,
                                int zFrom, int zTo, int floorY, int airToY, BlockState wall, BlockState light) {
        for (int dx = xFrom; dx <= xTo; dx++) {
            for (int dz = zFrom; dz <= zTo; dz++) {
                BlockPos floorPos = origin.offset(dx, floorY, dz);
                if (level.ensureCanWrite(floorPos)) {
                    level.setBlock(floorPos, wall, 3);
                }
                for (int dy = floorY + 1; dy <= airToY; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (level.ensureCanWrite(pos)) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
                if (dz % 3 == 0) {
                    BlockPos lightPos = origin.offset(dx, airToY, dz);
                    if (level.ensureCanWrite(lightPos)) {
                        level.setBlock(lightPos, light, 3);
                    }
                }
            }
        }
    }

    /**
     * Постамент с рамкой (ItemFrame) рядом, демонстрирующей предмет. ВАЖНО: рамка должна
     * крепиться к настоящей ТВЁРДОЙ стене ниши, а не к воздуху внутри неё - постамент стоит
     * в центре ниши, а стена находится в 2 блоках от него (1 блок - ещё воздух внутри ниши,
     * 2 блока - уже сплошная стена пирамиды), поэтому смещение именно на 2, не на 1.
     */
    private void placeDisplay(WorldGenLevel level, BlockPos pedestalPos, BlockState pillar,
                               ItemStack displayItem, Direction facing) {
        if (!level.ensureCanWrite(pedestalPos)) return;
        level.setBlock(pedestalPos, pillar, 3);

        BlockPos frameAttachPos = pedestalPos.relative(facing.getOpposite(), 2).above(1);
        if (!level.ensureCanWrite(frameAttachPos)) return;

        net.minecraft.server.level.ServerLevel serverLevel = level.getLevel();
        ItemFrame frame = new ItemFrame(serverLevel, frameAttachPos, facing);
        frame.setItem(displayItem, false);
        level.addFreshEntity(frame);
    }
}
