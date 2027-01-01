package net.sylvariamod.demon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;

/** Собственные звуки демона (синтезируются tools/sounds.py). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, SylvariaMod.MODID);

    public static final RegistryObject<SoundEvent> TRANSFORM = sound("transform");
    public static final RegistryObject<SoundEvent> REVERT = sound("revert");
    public static final RegistryObject<SoundEvent> ROAR = sound("roar");
    public static final RegistryObject<SoundEvent> FLAP = sound("flap");
    public static final RegistryObject<SoundEvent> DASH = sound("dash");
    public static final RegistryObject<SoundEvent> SPIKES = sound("spikes");
    public static final RegistryObject<SoundEvent> STEP = sound("step");
    public static final RegistryObject<SoundEvent> HEARTBEAT = sound("heartbeat");
    public static final RegistryObject<SoundEvent> CLAW = sound("claw");

    private ModSounds() {
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(SylvariaMod.MODID, "demon." + name);
        return SOUNDS.register("demon." + name, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
