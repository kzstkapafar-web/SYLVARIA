package net.sylvariamod.block;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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

    // ---------- гигантские грибы и кристаллы
    public static final RegistryObject<Block> SYLVARIA_MUSHROOM_CAP = block("sylvaria_mushroom_cap",
            () -> new Block(props(MapColor.COLOR_MAGENTA, SoundType.WART_BLOCK).strength(0.6F).lightLevel(s -> 10)));
    public static final RegistryObject<Block> SYLVARIA_MUSHROOM_STEM = block("sylvaria_mushroom_stem",
            () -> new FlammablePillarBlock(props(MapColor.WOOL, SoundType.STEM).strength(1.0F)));
    public static final RegistryObject<Block> SYLVARIA_CRYSTAL_BLOCK = block("sylvaria_crystal_block",
            () -> new Block(props(MapColor.COLOR_CYAN, SoundType.AMETHYST).strength(1.5F)
                    .requiresCorrectToolForDrops().lightLevel(s -> 12)));

    // ---------- флора
    public static final RegistryObject<Block> SYLVARIA_GLOW_MUSHROOM =
            plant("sylvaria_glow_mushroom", Block.box(2, 0, 2, 14, 10, 14), 7, true, SoundType.FUNGUS);
    public static final RegistryObject<Block> SYLVARIA_GLOW_MUSHROOM_BIG =
            plant("sylvaria_glow_mushroom_big", Block.box(2, 0, 2, 14, 16, 14), 9, true, SoundType.FUNGUS);
    public static final RegistryObject<Block> SYLVARIA_GLOW_MUSHROOM_SMALL =
            plant("sylvaria_glow_mushroom_small", Block.box(5, 0, 5, 11, 7, 11), 5, false, SoundType.FUNGUS);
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
