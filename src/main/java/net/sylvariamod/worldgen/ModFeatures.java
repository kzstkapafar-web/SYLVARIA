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

    // Подвесной светящийся стручок - сканирует уже сгенерированную листву и с шансом
    // вешает sylvaria_glow_pod на её нижнюю грань. См. HangingPodFeature.
    // Имя "hanging_pod" должно совпадать с "type" в
    // data/sylvaria/worldgen/configured_feature/sylvaria_glow_pod_hanging.json.
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> HANGING_POD =
            FEATURES.register("hanging_pod", () -> new HangingPodFeature(NoneFeatureConfiguration.CODEC));

    // ДОБАВЛЕНО по запросу "храм.txt" - большой процедурный храмовый комплекс (алтарная
    // комната + 2 коридора + 2 комнаты). См. GrandTempleFeature для деталей архитектурного
    // решения (почему процедурно, а не NBT-схемой).
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> GRAND_TEMPLE =
            FEATURES.register("grand_temple", () -> new GrandTempleFeature(NoneFeatureConfiguration.CODEC));
}
