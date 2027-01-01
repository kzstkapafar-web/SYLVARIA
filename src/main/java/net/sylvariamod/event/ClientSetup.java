package net.sylvariamod.event;

import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.sylvariamod.block.ModBlocks;
import net.sylvariamod.client.particle.SylvariaAmbientParticle;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.sylvariamod.client.particle.SylvariaHazeParticle;
import net.sylvariamod.client.particle.SylvariaMistParticle;
import net.sylvariamod.client.state.ClientFrameTicker;
import net.sylvariamod.particle.ModParticles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.sylvariamod.SylvariaMod;

@Mod.EventBusSubscriber(modid = SylvariaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    private static final int DEFAULT_GRASS = 0x3FA37A;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.client.renderer.Sheets.addWoodType(net.sylvariamod.block.OrangeWood.TYPE));
        // явная регистрация: автообнаружение через аннотации здесь оказалось ненадёжным
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.register(net.sylvariamod.client.particle.SylvariaHazeSpawner.class);
        bus.register(net.sylvariamod.temple.TempleZoneClientHandler.class);
        bus.register(ClientFrameTicker.class);
        bus.register(net.sylvariamod.client.demon.DemonKeys.class);
        bus.register(net.sylvariamod.client.demon.DemonRenderer.class);
        bus.register(net.sylvariamod.client.renderer.SylvariaSkyRenderer.class);
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SYLVARIA_HAZE.get(), SylvariaHazeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SYLVARIA_MIST.get(), SylvariaMistParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FAIRY.get(), net.sylvariamod.client.particle.SylvariaFairyParticle.Provider::new);
        event.registerSpriteSet(ModParticles.FAIRY_DUST.get(),
                net.sylvariamod.client.particle.SylvariaFairyParticle.Dust.Provider::new);
        event.registerSpriteSet(ModParticles.DEMON_EMBER.get(), sprites ->
                new net.sylvariamod.client.demon.DemonParticle.Provider(sprites, net.sylvariamod.client.demon.DemonParticle.Kind.EMBER));
        event.registerSpriteSet(ModParticles.DEMON_ASH.get(), sprites ->
                new net.sylvariamod.client.demon.DemonParticle.Provider(sprites, net.sylvariamod.client.demon.DemonParticle.Kind.ASH));
        event.registerSpriteSet(ModParticles.DEMON_RUNE.get(), sprites ->
                new net.sylvariamod.client.demon.DemonParticle.Provider(sprites, net.sylvariamod.client.demon.DemonParticle.Kind.RUNE));
        event.registerSpriteSet(ModParticles.DEMON_SPIKE.get(), sprites ->
                new net.sylvariamod.client.demon.DemonParticle.Provider(sprites, net.sylvariamod.client.demon.DemonParticle.Kind.SPIKE));
        event.registerSpriteSet(ModParticles.PETAL.get(),
                sprites -> new SylvariaAmbientParticle.Provider(sprites, SylvariaAmbientParticle.Kind.PETAL));
        event.registerSpriteSet(ModParticles.LEAF.get(),
                sprites -> new SylvariaAmbientParticle.Provider(sprites, SylvariaAmbientParticle.Kind.LEAF));
        event.registerSpriteSet(ModParticles.GLINT.get(),
                sprites -> new SylvariaAmbientParticle.Provider(sprites, SylvariaAmbientParticle.Kind.GLINT));
        event.registerSpriteSet(ModParticles.ASH.get(),
                sprites -> new SylvariaAmbientParticle.Provider(sprites, SylvariaAmbientParticle.Kind.ASH));
        event.registerSpriteSet(ModParticles.WISP.get(),
                sprites -> new SylvariaAmbientParticle.Provider(sprites, SylvariaAmbientParticle.Kind.WISP));
    }

    // трава красится цветом биома: переходы между биомами получаются плавными
    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level != null && pos != null
                        ? BiomeColors.getAverageGrassColor(level, pos) : DEFAULT_GRASS,
                ModBlocks.SYLVARIA_GRASS_BLOCK.get(), ModBlocks.SYLVARIA_GRASS_SLAB.get(),
                ModBlocks.SYLVARIA_SHORT_GRASS.get(), ModBlocks.SYLVARIA_FERN.get(),
                ModBlocks.SYLVARIA_MOSS_CARPET.get());
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> DEFAULT_GRASS,
                ModBlocks.SYLVARIA_GRASS_BLOCK.get(), ModBlocks.SYLVARIA_GRASS_SLAB.get(),
                ModBlocks.SYLVARIA_SHORT_GRASS.get(), ModBlocks.SYLVARIA_FERN.get(),
                ModBlocks.SYLVARIA_MOSS_CARPET.get());
    }

    // темница: ни неба, ни облаков, только холодный мрак
    @SubscribeEvent
    public static void registerPrisonEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "prison"),
                new DimensionSpecialEffects(Float.NaN, false, DimensionSpecialEffects.SkyType.NONE, false, false) {
                    @Override
                    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
                        return new Vec3(0.015, 0.022, 0.045);
                    }

                    @Override
                    public boolean isFoggyAt(int x, int z) {
                        return false;
                    }
                });
    }

    // без облаков: небо рисует SylvariaSkyRenderer
    @SubscribeEvent
    public static void registerEffects(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "sylvaria"),
                new DimensionSpecialEffects(Float.NaN, true, DimensionSpecialEffects.SkyType.NORMAL, false, false) {
                    @Override
                    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
                        return color;
                    }

                    @Override
                    public boolean isFoggyAt(int x, int z) {
                        return false;
                    }
                });
    }

    @SubscribeEvent
    public static void registerSignRenderer(net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(net.sylvariamod.block.entity.OrangeBlockEntities.SIGN.get(),
                net.minecraft.client.renderer.blockentity.SignRenderer::new);
    }

    @SubscribeEvent
    public static void registerKeys(net.minecraftforge.client.event.RegisterKeyMappingsEvent event) {
        for (net.minecraft.client.KeyMapping key : net.sylvariamod.client.demon.DemonKeys.KEYS) {
            event.register(key);
        }
    }
}
