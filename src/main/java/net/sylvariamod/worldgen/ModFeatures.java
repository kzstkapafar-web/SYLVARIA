package net.sylvariamod.worldgen;

import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;

public class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, SylvariaMod.MODID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FLOWER_ALLEY =
            FEATURES.register("flower_alley", () -> new FlowerAlleyFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> HANGING_POD =
            FEATURES.register("hanging_pod", () -> new HangingPodFeature(NoneFeatureConfiguration.CODEC));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GRAND_TEMPLE =
            FEATURES.register("grand_temple", () -> new GrandTempleFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GIANT_TREE =
            FEATURES.register("giant_tree", () -> new GiantTreeFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GIANT_MUSHROOM =
            FEATURES.register("giant_mushroom", () -> new GiantMushroomFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRYSTAL_SPIRE =
            FEATURES.register("crystal_spire", () -> new CrystalSpireFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FALLEN_LOG =
            FEATURES.register("fallen_log", () -> new FallenLogFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DEAD_TREE =
            FEATURES.register("dead_tree", () -> new DeadTreeFeature());
}
