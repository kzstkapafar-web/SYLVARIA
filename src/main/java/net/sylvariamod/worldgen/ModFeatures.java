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
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ANCIENT_TREE =
            FEATURES.register("ancient_tree", () -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.ANCIENT));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MOON_TREE =
            FEATURES.register("moon_tree", () -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.MOON));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WILLOW_TREE =
            FEATURES.register("willow_tree", () -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.WILLOW));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WITHERED_TREE =
            FEATURES.register("withered_tree", () -> new SylvariaTreeFeature(SylvariaTreeFeature.Kind.WITHERED));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ANCIENT_COVER =
            FEATURES.register("ancient_cover", () -> new GroundCoverFeature(GroundCoverFeature.Theme.ANCIENT));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MOON_COVER =
            FEATURES.register("moon_cover", () -> new GroundCoverFeature(GroundCoverFeature.Theme.MOON));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> MARSH_COVER =
            FEATURES.register("marsh_cover", () -> new GroundCoverFeature(GroundCoverFeature.Theme.MARSH));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRYSTAL_COVER =
            FEATURES.register("crystal_cover", () -> new GroundCoverFeature(GroundCoverFeature.Theme.CRYSTAL));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> WITHERED_COVER =
            FEATURES.register("withered_cover", () -> new GroundCoverFeature(GroundCoverFeature.Theme.WITHERED));
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> CRYSTAL_CLUSTER =
            FEATURES.register("crystal_cluster", () -> new CrystalClusterFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> BOULDER =
            FEATURES.register("boulder", () -> new BoulderFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SMOOTH_SLOPE =
            FEATURES.register("smooth_slope", () -> new SmoothSlopeFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FALLEN_LOG =
            FEATURES.register("fallen_log", () -> new FallenLogFeature());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> ORANGE_TREE =
            FEATURES.register("orange_tree", () -> new OrangeTreeFeature());
}
