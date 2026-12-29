package net.sylvariamod.particle;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;

/**
 * Лёгкая фиолетовая дымка в стиле Сильварии - фоновый амбиент по всему биому
 * (см. worldgen/biome/sylvaria_forest.json -> effects.particle) и погуще вокруг
 * светящихся грибов (см. SylvariaFloraBlock#animateTick).
 */
public class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SylvariaMod.MODID);

    public static final RegistryObject<SimpleParticleType> SYLVARIA_HAZE =
            PARTICLE_TYPES.register("sylvaria_haze", () -> new SimpleParticleType(false));

    // ДОБАВЛЕНО по запросу "хочу видимый дым/туман, витающий повсюду" - отдельная от искр
    // частица: крупная, полупрозрачная, медленная. Искры (SYLVARIA_HAZE) остаются как есть -
    // это разные визуальные эффекты, не заменяют друг друга.
    public static final RegistryObject<SimpleParticleType> SYLVARIA_MIST =
            PARTICLE_TYPES.register("sylvaria_mist", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> PETAL =
            PARTICLE_TYPES.register("sylvaria_petal", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> LEAF =
            PARTICLE_TYPES.register("sylvaria_leaf", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> GLINT =
            PARTICLE_TYPES.register("sylvaria_glint", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> ASH =
            PARTICLE_TYPES.register("sylvaria_ash", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> WISP =
            PARTICLE_TYPES.register("sylvaria_wisp", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> FAIRY =
            PARTICLE_TYPES.register("sylvaria_fairy", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> FAIRY_DUST =
            PARTICLE_TYPES.register("sylvaria_fairy_dust", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> DEMON_EMBER =
            PARTICLE_TYPES.register("sylvaria_demon_ember", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> DEMON_ASH =
            PARTICLE_TYPES.register("sylvaria_demon_ash", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> DEMON_RUNE =
            PARTICLE_TYPES.register("sylvaria_demon_rune", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> DEMON_SPIKE =
            PARTICLE_TYPES.register("sylvaria_demon_spike", () -> new SimpleParticleType(false));
}
