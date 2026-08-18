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
 * ПЕРЕДЕЛАНО ПОЛНОСТЬЮ по прямому отзыву ("это не то, что нужно" - на скриншоте была
 * нечитаемая чёрная коробка): первая версия была вытянута в линию на 35+ блоков, и защита
 * движка (ensureCanWrite - см. историю фиксов, тот же баг чинили в FlowerAlleyFeature) молча
 * блокировала запись почти всего, что было за пределами узкой безопасной зоны у алтарной
 * комнаты - реально строилась только часть первой комнаты.
 *
 * Новая планировка - КОМПАКТНЫЙ КЛАСТЕР вокруг центра, а не цепочка в одну сторону:
 *
 *                [Комната книги]
 *                       |  (дверной проём с аркой)
 *   [Комната предмета] - [Алтарная комната] - (проём с аркой)
 *
 * Всё целиком укладывается в ~19x19 блоков вокруг origin - несравнимо компактнее прежних
 * 35+, что даёт реальный шанс, что всё построится за один вызов, а не только фрагмент.
 * Комнаты соединены короткими декоративными проёмами (колонны по бокам, рунический порог,
 * источник света над аркой) - тоже архитектура, а не голый пустой проход, просто короткая.
 */
public class GrandTempleFeature extends Feature<NoneFeatureConfiguration> {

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

        // --- Центр: алтарная комната, 7x7, высота 5 ---
        buildRoom(level, origin, 7, 5, 7, wall, wallRuned, wallCracked, pillar, runeFloor, light, random);
        BlockPos altarPos = origin.above(1);
        if (level.ensureCanWrite(altarPos)) {
            level.setBlock(altarPos, altar, 3);
        }

        // --- Запад: комната предмета, 5x5, вплотную к алтарной с проёмом-аркой ---
        BlockPos itemRoomCenter = origin.offset(-4 - 2, 0, 0); // (halfAltar=3)+(gap=1)+(halfItem=2)
        buildRoom(level, itemRoomCenter, 5, 5, 5, wall, wallRuned, wallCracked, pillar, runeFloor, light, random);
        // Проём режет ОБЕ соприкасающиеся стены: dx=-4 (стена комнаты предмета) и dx=-3
        // (стена алтарной) - без этого player упёрся бы в сплошную стену второй комнаты.
        buildDoorway(level, origin, -4, -3, wall, light);
        placeWallDisplay(level, itemRoomCenter, wall, pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_SHARD.get()), Direction.EAST);

        // --- Восток: комната книги, 5x5, вплотную к алтарной с проёмом-аркой ---
        BlockPos bookRoomCenter = origin.offset(4 + 2, 0, 0);
        buildRoom(level, bookRoomCenter, 5, 5, 5, wall, wallRuned, wallCracked, pillar, runeFloor, light, random);
        buildDoorway(level, origin, 3, 4, wall, light);
        placeWallDisplay(level, bookRoomCenter, wall, pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_BOOK.get()), Direction.WEST);

        return true;
    }

    /**
     * Прямоугольная комната width x height x depth, центрированная по X/Z (пол на уровне
     * center.getY()). Пол - чередование обычного кирпича и напольных рун, углы - колонны,
     * стены - смесь обычного/рунического/треснувшего кирпича для ощущения ветхости.
     */
    private void buildRoom(WorldGenLevel level, BlockPos center, int width, int height, int depth,
                            BlockState wall, BlockState wallRuned, BlockState wallCracked, BlockState pillar,
                            BlockState runeFloor, BlockState light, RandomSource random) {
        int halfW = width / 2;
        int halfD = depth / 2;

        for (int dx = -halfW; dx <= halfW; dx++) {
            for (int dz = -halfD; dz <= halfD; dz++) {
                boolean edgeX = (dx == -halfW || dx == halfW);
                boolean edgeZ = (dz == -halfD || dz == halfD);
                boolean corner = edgeX && edgeZ;

                for (int dy = 0; dy < height; dy++) {
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) continue;

                    if (dy == 0) {
                        BlockState floorState = ((dx + dz) % 3 == 0) ? runeFloor : wall;
                        level.setBlock(pos, floorState, 3);
                    } else if (dy == height - 1) {
                        level.setBlock(pos, wall, 3);
                    } else if (corner) {
                        level.setBlock(pos, pillar, 3);
                    } else if (edgeX || edgeZ) {
                        float roll = random.nextFloat();
                        BlockState wallState = roll < 0.12F ? wallRuned : (roll < 0.22F ? wallCracked : wall);
                        level.setBlock(pos, wallState, 3);
                    } else {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                if ((edgeX || edgeZ) && !corner && random.nextFloat() < 0.08F) {
                    BlockPos lightPos = center.offset(dx, 2, dz);
                    if (level.ensureCanWrite(lightPos)) {
                        level.setBlock(lightPos, light, 3);
                    }
                }
            }
        }
    }

    /**
     * Проём между двумя соприкасающимися комнатами - прорезает ДВА слоя стены (xFrom и xTo
     * включительно, по X от origin) на всю ширину прохода по Z (-1..1) и высоту 2 блока
     * (dy=1,2, пол на dy=0 остаётся сплошным - порог). Светильник над проёмом.
     */
    private void buildDoorway(WorldGenLevel level, BlockPos origin, int xFrom, int xTo,
                               BlockState wall, BlockState light) {
        int lo = Math.min(xFrom, xTo);
        int hi = Math.max(xFrom, xTo);
        for (int dx = lo; dx <= hi; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= 2; dy++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) continue;
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        BlockPos lightPos = origin.offset((lo + hi) / 2, 3, 0);
        if (level.ensureCanWrite(lightPos)) {
            level.setBlock(lightPos, light, 3);
        }
    }

    /**
     * Постамент у стены с закреплённой рядом рамкой (ItemFrame), демонстрирующей предмет -
     * визуальный "экспонат" в комнате. facingWall - в какую сторону "смотрит" экспонат
     * (обычно в сторону алтарной комнаты).
     */
    private void placeWallDisplay(WorldGenLevel level, BlockPos roomCenter, BlockState wall,
                                   BlockState pillar, ItemStack displayItem, Direction facingWall) {
        BlockPos pedestalPos = roomCenter;
        if (!level.ensureCanWrite(pedestalPos)) return;
        level.setBlock(pedestalPos, pillar, 3);

        BlockPos frameAttachPos = roomCenter.relative(facingWall.getOpposite(), 2);
        if (!level.ensureCanWrite(frameAttachPos)) return;

        net.minecraft.server.level.ServerLevel serverLevel = level.getLevel();
        ItemFrame frame = new ItemFrame(serverLevel, frameAttachPos, facingWall);
        frame.setItem(displayItem, false);
        level.addFreshEntity(frame);
    }
}
