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

    // Кастомная фича без готового ванильного аналога - "аллея" цветов вдоль случайной
    // виляющей линии. Ни один встроенный JSON-тип фичи (random_patch и т.п.) не умеет
    // размещать блоки вдоль траектории, поэтому пишем свой Feature-класс на Java.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> FLOWER_ALLEY =
            FEATURES.register("flower_alley", () -> new FlowerAlleyFeature(NoneFeatureConfiguration.CODEC));
}
