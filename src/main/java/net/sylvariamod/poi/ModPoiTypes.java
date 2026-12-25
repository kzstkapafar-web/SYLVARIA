package net.sylvariamod.poi;

import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.ModBlocks;

import java.util.Set;

/** Алтарь как точка интереса: игра сама ведёт индекс, сканировать блоки не нужно. */
public final class ModPoiTypes {
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(ForgeRegistries.POI_TYPES, SylvariaMod.MODID);

    public static final RegistryObject<PoiType> ALTAR = POI_TYPES.register("altar",
            () -> new PoiType(Set.copyOf(ModBlocks.SYLVARIA_ALTAR.get().getStateDefinition().getPossibleStates()), 0, 1));

    private ModPoiTypes() {
    }
}
