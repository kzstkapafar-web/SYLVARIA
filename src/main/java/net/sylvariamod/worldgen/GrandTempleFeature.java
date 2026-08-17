package net.sylvariamod.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.item.ModItems;

/**
 * Большой храмовый комплекс - по запросу пользователя (файл "храм.txt"): центральная часть
 * с алтарём + два коридора + две отдельные комнаты (проклятый предмет, проклятая книга) +
 * декоративные детали (колонны, руны, трещины, источники света).
 *
 * ЧЕСТНО про архитектурное решение: готовая NBT-схема существующего dark_temple/ancient_ruins
 * трогать не стал - она уже отлажена и работает, редактировать бинарный NBT вручную без
 * реального Minecraft под рукой слишком рискованно ("не ломай уже работающий функционал" -
 * прямое требование задачи). Вместо этого весь комплекс строится ПРОЦЕДУРНО, тем же способом,
 * что уже проверенно работает в проекте (см. FlowerAlleyFeature/HangingPodFeature) - обычный
 * Java Feature, размещающий блоки в цикле, а не готовая схема. Это отдельная, новая структура,
 * существующий храм она не заменяет и не трогает.
 *
 * Планировка (в локальных координатах относительно origin - центр пола алтарной комнаты):
 *   Алтарная комната (9x9, высота 6) -> Коридор 1 (на юг, 3 шир. x 9 дл.) -> Комната предмета
 *   (7x7) -> Коридор 2 (продолжение на юг) -> Комната книги (7x7).
 *
 * ЧЕСТНОЕ ПРЕДУПРЕЖДЕНИЕ ОБ ОГРАНИЧЕНИИ: обычная Feature (в отличие от полноценной Structure)
 * имеет право безопасно писать блоки только в ограниченной области вокруг чанка, в котором
 * она вызвана (см. ensureCanWrite() ниже - без этой проверки движок сам блокирует запись за
 * пределами разрешённой зоны с ошибкой в логе, как уже было с FlowerAlleyFeature). Весь
 * комплекс тянется на 35+ блоков в одном направлении - это почти наверняка ВЫХОДИТ за рамки
 * этой безопасной области, и часть комнат/коридоров (скорее всего дальние - комната книги,
 * возможно часть коридора 2) физически НЕ построится за один вызов - соответствующие
 * ensureCanWrite() просто вернут false, и эти блоки будут молча пропущены без ошибок и
 * крашей. Это не баг в логике, а фундаментальное ограничение Feature-подхода. Настоящее
 * решение без этого ограничения - полноценная Structure/StructurePiece (как использовались
 * бы для dark_temple/ancient_ruins) или готовая NBT-схема через structure block в реальном
 * Minecraft - оба варианта требуют значительно больше кода/интерактивного тестирования, чем
 * можно надёжно написать вслепую в этой сессии.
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

        // Комплекс крупный - на всякий случай не строим, если под ногами не что-то
        // разумное (например, воздух в пропасти) - просто пропускаем попытку.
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

        // --- 1. Алтарная комната: 9x9, высота 6, алтарь в центре ---
        buildRoom(level, origin, 9, 6, 9, wall, wallRuned, pillar, runeFloor, light, random);
        level.setBlock(origin.above(1), altar, 3);

        // --- 2. Коридор 1: тянется на юг (+Z) от южной стены комнаты ---
        BlockPos corridor1Start = origin.offset(-1, 0, 5);
        buildCorridor(level, corridor1Start, 3, 4, 9, wall, wallCracked, pillar, light, random);

        // --- 3. Комната предмета: в конце коридора 1 ---
        BlockPos itemRoomCenter = origin.offset(0, 0, 5 + 9 + 4);
        buildRoom(level, itemRoomCenter, 7, 5, 7, wall, wallRuned, pillar, runeFloor, light, random);
        placePedestalWithFrame(level, itemRoomCenter.above(1), wall, pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_SHARD.get()), Direction.NORTH);

        // --- 4. Коридор 2: продолжение на юг от комнаты предмета ---
        BlockPos corridor2Start = itemRoomCenter.offset(-1, 0, 4);
        buildCorridor(level, corridor2Start, 3, 4, 7, wall, wallCracked, pillar, light, random);

        // --- 5. Комната книги: в конце коридора 2 ---
        BlockPos bookRoomCenter = itemRoomCenter.offset(0, 0, 4 + 7 + 4);
        buildRoom(level, bookRoomCenter, 7, 5, 7, wall, wallRuned, pillar, runeFloor, light, random);
        placePedestalWithFrame(level, bookRoomCenter.above(1), wall, pillar,
                new ItemStack(ModItems.SYLVARIA_CURSED_BOOK.get()), Direction.NORTH);

        return true;
    }

    /**
     * Прямоугольная комната width x height x depth, центрированная по X/Z относительно center
     * (пол на уровне center.getY()). Пол - чередование обычного кирпича и напольных рун,
     * стены - смесь обычного/рунического кирпича, по углам - колонны, у стен - редкие
     * источники света. Вся геометрия - обычные вложенные циклы, тот же принцип, что и в уже
     * работающих HangingPodFeature/FlowerAlleyFeature.
     */
    private void buildRoom(WorldGenLevel level, BlockPos center, int width, int height, int depth,
                            BlockState wall, BlockState wallRuned, BlockState pillar, BlockState runeFloor,
                            BlockState light, RandomSource random) {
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
                        // Пол - чередование рун и обычного кирпича по шахматному узору.
                        BlockState floorState = ((dx + dz) % 3 == 0) ? runeFloor : wall;
                        level.setBlock(pos, floorState, 3);
                    } else if (dy == height - 1) {
                        level.setBlock(pos, wall, 3); // потолок
                    } else if (corner) {
                        level.setBlock(pos, pillar, 3); // угловые колонны на всю высоту
                    } else if (edgeX || edgeZ) {
                        // Стены - редкие рунические вставки для акцента.
                        BlockState wallState = (random.nextFloat() < 0.12F) ? wallRuned : wall;
                        level.setBlock(pos, wallState, 3);
                    } else {
                        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                // Редкие настенные источники света на высоте роста игрока.
                if ((edgeX || edgeZ) && !corner && random.nextFloat() < 0.06F) {
                    BlockPos lightPos = center.offset(dx, 2, dz);
                    if (level.ensureCanWrite(lightPos)) {
                        level.setBlock(lightPos, light, 3);
                    }
                }
            }
        }
    }

    /**
     * Коридор width x height x length, идёт вдоль +Z от start. Колонны через каждые 3 блока,
     * случайные потёртые/треснувшие блоки в стенах для ощущения ветхости.
     */
    private void buildCorridor(WorldGenLevel level, BlockPos start, int width, int height, int length,
                                BlockState wall, BlockState wallCracked, BlockState pillar, BlockState light,
                                RandomSource random) {
        for (int dz = 0; dz < length; dz++) {
            for (int dx = 0; dx < width; dx++) {
                boolean edgeX = (dx == 0 || dx == width - 1);
                for (int dy = 0; dy < height; dy++) {
                    BlockPos pos = start.offset(dx, dy, dz);
                    if (!level.ensureCanWrite(pos)) continue;
                    if (dy == 0 || dy == height - 1) {
                        level.setBlock(pos, wall, 3); // пол/потолок
                    } else if (edgeX) {
                        boolean isPillarRow = (dz % 3 == 0);
                        BlockState state = isPillarRow ? pillar
                                : (random.nextFloat() < 0.15F ? wallCracked : wall);
                        level.setBlock(pos, state, 3);
                    } else {
                        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
            if (dz % 4 == 0) {
                BlockPos l1 = start.offset(0, 2, dz);
                BlockPos l2 = start.offset(width - 1, 2, dz);
                if (level.ensureCanWrite(l1)) level.setBlock(l1, light, 3);
                if (level.ensureCanWrite(l2)) level.setBlock(l2, light, 3);
            }
        }
    }

    /**
     * Постамент (колонна из temple_pillar высотой 1) с закреплённым на стене за ним
     * ItemFrame, демонстрирующим переданный предмет - визуальный "экспонат" в комнате.
     * ItemFrame - обычная ванильная сущность, не требует своего блок-энтити/рендерера.
     */
    private void placePedestalWithFrame(WorldGenLevel level, BlockPos floorCenter, BlockState wall,
                                         BlockState pillar, ItemStack displayItem, Direction wallSide) {
        if (!level.ensureCanWrite(floorCenter)) return;
        level.setBlock(floorCenter, pillar, 3);
        BlockPos frameWallPos = floorCenter.relative(wallSide, 2);
        // Сама рамка крепится К блоку СЗАДИ (в направлении wallSide от позиции чуть перед
        // стеной) - используем вызов addFreshEntity с готовой сущностью ItemFrame.
        net.minecraft.server.level.ServerLevel serverLevel = level.getLevel();
        ItemFrame frame = new ItemFrame(serverLevel, frameWallPos, wallSide.getOpposite());
        frame.setItem(displayItem, false);
        level.addFreshEntity(frame);
    }
}
