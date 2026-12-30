package net.sylvariamod.block.entity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.ModBlocks;

public final class OrangeBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> TYPES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SylvariaMod.MODID);

    public static final RegistryObject<BlockEntityType<OrangeSignBlockEntity>> SIGN = TYPES.register("orange_sign",
            () -> BlockEntityType.Builder.of(OrangeSignBlockEntity::new,
                    ModBlocks.SYLVARIA_ORANGE_SIGN.get(), ModBlocks.SYLVARIA_ORANGE_WALL_SIGN.get()).build(null));

    private OrangeBlockEntities() {
    }
}
