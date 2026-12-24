package net.sylvariamod.event;

import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.sylvariamod.client.particle.SylvariaHazeParticle;
import net.sylvariamod.client.particle.SylvariaMistParticle;
import net.sylvariamod.client.renderer.BloodMoonSkyRenderer;
import net.sylvariamod.client.state.ClientFrameTicker;
import net.sylvariamod.particle.ModParticles;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.sylvariamod.SylvariaMod;

@Mod.EventBusSubscriber(modid = SylvariaMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientSetup {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        // явная регистрация: автообнаружение через аннотации здесь оказалось ненадёжным
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.register(net.sylvariamod.client.particle.SylvariaHazeSpawner.class);
        bus.register(net.sylvariamod.temple.TempleZoneClientHandler.class);
        bus.register(ClientFrameTicker.class);
        bus.register(BloodMoonSkyRenderer.class);
    }

    @SubscribeEvent
    public static void registerParticleFactories(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.SYLVARIA_HAZE.get(), SylvariaHazeParticle.Provider::new);
        event.registerSpriteSet(ModParticles.SYLVARIA_MIST.get(), SylvariaMistParticle.Provider::new);
    }
}
