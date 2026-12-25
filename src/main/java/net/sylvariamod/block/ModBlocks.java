package net.sylvariamod.block;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterlilyBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;

import java.util.Optional;
import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, SylvariaMod.MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SylvariaMod.MODID);

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> result = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        return result;
    }

    private static BlockBehaviour.Properties props(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound);
    }

    private static BlockBehaviour.Properties temple() {
        return props(MapColor.COLOR_BLACK, SoundType.DEEPSLATE_BRICKS).strength(4.0F, 6.0F).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties flora(MapColor color, SoundType sound, int light) {
        return props(color, sound).noCollission().noOcclusion().instabreak()
                .lightLevel(state -> light).pushReaction(PushReaction.DESTROY);
    }

    private static RegistryObject<Block> plant(String name, VoxelShape shape, int light, boolean haze, SoundType sound) {
        return block(name, () -> new SylvariaFloraBlock(flora(MapColor.COLOR_PURPLE, sound, light), shape, haze));
    }

    public static final RegistryObject<Block> PORTAL_FRAME = block("portal_frame",
            () -> new SylvariaFrameBlock(props(MapColor.COLOR_GREEN, SoundType.DEEPSLATE_BRICKS)
                    .strength(30.0F, 1200.0F).requiresCorrectToolForDrops().lightLevel(s -> 3)));

    public static final RegistryObject<Block> SYLVARIA_PORTAL = block("sylvaria_portal",
            () -> new SylvariaPortalBlock(props(MapColor.COLOR_GREEN, SoundType.GLASS)
                    .noCollission().noOcclusion().strength(-1.0F).lightLevel(s -> 11)
                    .pushReaction(PushReaction.BLOCK).noLootTable()));

    // ---------- древесина и почва
    public static final RegistryObject<Block> SYLVARIA_LOG = block("sylvaria_log",
            () -> new SylvariaLogBlock(props(MapColor.COLOR_PURPLE, SoundType.WOOD).strength(2.0F).ignitedByLava()));
    public static final RegistryObject<Block> SYLVARIA_STRIPPED_LOG = block("sylvaria_stripped_log",
            () -> new FlammablePillarBlock(props(MapColor.COLOR_PURPLE, SoundType.WOOD).strength(2.0F).ignitedByLava()));
    public static final RegistryObject<Block> SYLVARIA_PLANKS = block("sylvaria_planks",
            () -> new FlammableBlock(props(MapColor.COLOR_PURPLE, SoundType.WOOD).strength(2.0F, 3.0F).ignitedByLava(), 20, 5));
    public static final RegistryObject<Block> SYLVARIA_LEAVES = block("sylvaria_leaves",
            () -> new SylvariaLeavesBlock(props(MapColor.COLOR_PURPLE, SoundType.GRASS)
                    .strength(0.2F).randomTicks().noOcclusion().lightLevel(s -> 6)
                    .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> SYLVARIA_SOIL = block("sylvaria_soil",
            () -> new Block(props(MapColor.TERRACOTTA_PURPLE, SoundType.ROOTED_DIRT).strength(0.5F)));
    public static final RegistryObject<Block> SYLVARIA_GRASS_BLOCK = block("sylvaria_grass_block",
            () -> new Block(props(MapColor.WARPED_NYLIUM, SoundType.MOSS).strength(0.6F)));
    public static final RegistryObject<Block> SYLVARIA_SAPLING = block("sylvaria_sapling",
            () -> new SaplingBlock(new TreeGrower("sylvaria", Optional.empty(),
                    Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,
                            ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "sylvaria_tree"))),
                    Optional.empty()),
                    flora(MapColor.COLOR_PURPLE, SoundType.GRASS, 4).randomTicks()));

    // ---------- кристаллы
    public static final RegistryObject<Block> SYLVARIA_CRYSTAL_BLOCK = block("sylvaria_crystal_block",
            () -> new Block(props(MapColor.COLOR_CYAN, SoundType.AMETHYST).strength(1.5F)
                    .requiresCorrectToolForDrops().lightLevel(s -> 12)));

    // ---------- флора
    public static final RegistryObject<Block> SYLVARIA_GLOW_CRYSTAL =
            plant("sylvaria_glow_crystal", Block.box(3, 0, 3, 13, 15, 13), 9, true, SoundType.AMETHYST_CLUSTER);
    public static final RegistryObject<Block> SYLVARIA_FLOWER_STAR =
            plant("sylvaria_flower_star", Block.box(3, 0, 3, 13, 14, 13), 7, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_FLOWER_BELL =
            plant("sylvaria_flower_bell", Block.box(3, 0, 3, 13, 15, 13), 7, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_FLOWER_SPIKY =
            plant("sylvaria_flower_spiky", Block.box(3, 0, 3, 13, 13, 13), 7, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_FLOWER_CLUSTER =
            plant("sylvaria_flower_cluster", Block.box(3, 0, 3, 13, 15, 13), 7, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_GLOW_POD = block("sylvaria_glow_pod",
            () -> new SylvariaHangingPodBlock(flora(MapColor.COLOR_PURPLE, SoundType.GRASS, 10)));

    // ================= Сильвария 3.0: природные формы
    private static RegistryObject<Block> pillar(String name, MapColor color) {
        return block(name, () -> new FlammablePillarBlock(props(color, SoundType.WOOD).strength(2.0F).ignitedByLava()));
    }

    private static RegistryObject<Block> branch(String name, MapColor color) {
        return block(name, () -> new SylvariaBranchBlock(props(color, SoundType.WOOD).strength(1.0F)
                .noOcclusion().ignitedByLava()));
    }

    private static RegistryObject<Block> leafBlock(String name, MapColor color, int light) {
        return block(name, () -> new SylvariaLeavesBlock(props(color, SoundType.CHERRY_LEAVES)
                .strength(0.2F).randomTicks().noOcclusion().lightLevel(s -> light)
                .isValidSpawn((s, l, p, t) -> false).isSuffocating((s, l, p) -> false)
                .isViewBlocking((s, l, p) -> false).ignitedByLava().pushReaction(PushReaction.DESTROY)));
    }

    private static BlockBehaviour.Properties stone() {
        return props(MapColor.COLOR_GRAY, SoundType.STONE).strength(1.5F, 6.0F).requiresCorrectToolForDrops();
    }

    private static RegistryObject<Block> carpet(String name, MapColor color, SoundType sound) {
        return block(name, () -> new CarpetBlock(props(color, sound).strength(0.1F).noOcclusion()
                .pushReaction(PushReaction.DESTROY)) {
        });
    }

    private static RegistryObject<Block> tall(String name, int light) {
        return block(name, () -> new DoublePlantBlock(flora(MapColor.PLANT, SoundType.GRASS, light)) {
        });
    }

    public static final RegistryObject<Block> SYLVARIA_WOOD = pillar("sylvaria_wood", MapColor.COLOR_PURPLE);
    public static final RegistryObject<Block> SYLVARIA_MOON_LOG = pillar("sylvaria_moon_log", MapColor.QUARTZ);
    public static final RegistryObject<Block> SYLVARIA_WITHERED_LOG = pillar("sylvaria_withered_log", MapColor.COLOR_BLACK);
    public static final RegistryObject<Block> SYLVARIA_BRANCH = branch("sylvaria_branch", MapColor.COLOR_PURPLE);
    public static final RegistryObject<Block> SYLVARIA_MOON_BRANCH = branch("sylvaria_moon_branch", MapColor.QUARTZ);
    public static final RegistryObject<Block> SYLVARIA_WITHERED_BRANCH = branch("sylvaria_withered_branch", MapColor.COLOR_BLACK);
    public static final RegistryObject<Block> SYLVARIA_BLOSSOM_LEAVES = leafBlock("sylvaria_blossom_leaves", MapColor.COLOR_PINK, 9);
    public static final RegistryObject<Block> SYLVARIA_MARSH_LEAVES = leafBlock("sylvaria_marsh_leaves", MapColor.COLOR_CYAN, 4);
    public static final RegistryObject<Block> SYLVARIA_WILLOW_STRAND = block("sylvaria_willow_strand",
            () -> new SylvariaStrandBlock(flora(MapColor.COLOR_CYAN, SoundType.GRASS, 5)));

    public static final RegistryObject<Block> SYLVARIA_GRASS_SLAB = block("sylvaria_grass_slab",
            () -> new SlabBlock(props(MapColor.WARPED_NYLIUM, SoundType.MOSS).strength(0.6F)) {
            });
    public static final RegistryObject<Block> SYLVARIA_ASH = block("sylvaria_ash",
            () -> new Block(props(MapColor.COLOR_GRAY, SoundType.SOUL_SOIL).strength(0.5F)));
    public static final RegistryObject<Block> SYLVARIA_MIRE = block("sylvaria_mire",
            () -> new Block(props(MapColor.TERRACOTTA_BLACK, SoundType.MUD).strength(0.5F)));

    public static final RegistryObject<Block> SYLVARIA_MOONSTONE = block("sylvaria_moonstone", () -> new Block(stone()));
    public static final RegistryObject<Block> SYLVARIA_MOSSY_MOONSTONE = block("sylvaria_mossy_moonstone", () -> new Block(stone()));
    public static final RegistryObject<Block> SYLVARIA_MOONSTONE_SLAB = block("sylvaria_moonstone_slab",
            () -> new SlabBlock(stone()) {
            });
    public static final RegistryObject<Block> SYLVARIA_MOONSTONE_STAIRS = block("sylvaria_moonstone_stairs",
            () -> new StairBlock(SYLVARIA_MOONSTONE.get().defaultBlockState(), stone()) {
            });
    public static final RegistryObject<Block> SYLVARIA_MOONSTONE_WALL = block("sylvaria_moonstone_wall",
            () -> new WallBlock(stone().forceSolidOn()) {
            });

    public static final RegistryObject<Block> SYLVARIA_MOSS_CARPET = carpet("sylvaria_moss_carpet", MapColor.WARPED_NYLIUM, SoundType.MOSS_CARPET);
    public static final RegistryObject<Block> SYLVARIA_PETAL_CARPET = carpet("sylvaria_petal_carpet", MapColor.COLOR_PINK, SoundType.PINK_PETALS);
    public static final RegistryObject<Block> SYLVARIA_LEAF_LITTER = carpet("sylvaria_leaf_litter", MapColor.COLOR_PURPLE, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_SHORT_GRASS =
            plant("sylvaria_short_grass", Block.box(2, 0, 2, 14, 12, 14), 0, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_FERN =
            plant("sylvaria_fern", Block.box(2, 0, 2, 14, 13, 14), 0, false, SoundType.GRASS);
    public static final RegistryObject<Block> SYLVARIA_PEBBLES =
            plant("sylvaria_pebbles", Block.box(2, 0, 2, 14, 3, 14), 0, false, SoundType.STONE);
    public static final RegistryObject<Block> SYLVARIA_REEDS = tall("sylvaria_reeds", 3);
    public static final RegistryObject<Block> SYLVARIA_TALL_BLOOM = tall("sylvaria_tall_bloom", 11);
    public static final RegistryObject<Block> SYLVARIA_LILY = block("sylvaria_lily",
            () -> new WaterlilyBlock(flora(MapColor.PLANT, SoundType.LILY_PAD, 8)) {
            });
    public static final RegistryObject<Block> SYLVARIA_CRYSTAL_SPIKE = block("sylvaria_crystal_spike",
            () -> new SylvariaSpikeBlock(props(MapColor.COLOR_CYAN, SoundType.AMETHYST_CLUSTER)
                    .strength(1.0F).noOcclusion().lightLevel(s -> 11)));
    public static final RegistryObject<Block> SYLVARIA_VIOLET_SPIKE = block("sylvaria_violet_spike",
            () -> new SylvariaSpikeBlock(props(MapColor.COLOR_MAGENTA, SoundType.AMETHYST_CLUSTER)
                    .strength(1.0F).noOcclusion().lightLevel(s -> 11)));

    // ---------- храм
    public static final RegistryObject<Block> SYLVARIA_ALTAR = block("sylvaria_altar",
            () -> new SylvariaAltarBlock(props(MapColor.COLOR_BLACK, SoundType.DEEPSLATE)
                    .strength(30.0F, 1200.0F).requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 9)));
    public static final RegistryObject<Block> SYLVARIA_DARK_BRICKS = block("sylvaria_dark_bricks",
            () -> new Block(temple()));
    public static final RegistryObject<Block> SYLVARIA_DARK_BRICKS_RUNED = block("sylvaria_dark_bricks_runed",
            () -> new Block(temple().lightLevel(s -> 5)));
    public static final RegistryObject<Block> SYLVARIA_TEMPLE_PILLAR = block("sylvaria_temple_pillar",
            () -> new net.minecraft.world.level.block.RotatedPillarBlock(temple()));
    public static final RegistryObject<Block> SYLVARIA_TEMPLE_STONE_CRACKED = block("sylvaria_temple_stone_cracked",
            () -> new Block(temple()));
    public static final RegistryObject<Block> SYLVARIA_RUNE_FLOOR = block("sylvaria_rune_floor",
            () -> new Block(temple().lightLevel(s -> 8)));
}
