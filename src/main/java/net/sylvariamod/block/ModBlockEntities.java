package net.sylvariamod.block;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.entity.SylvariaGlowMushroomBlockEntity;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SylvariaMod.MODID);

    // Один и тот же BlockEntityType обслуживает все варианты светящейся флоры (грибы всех трёх
    // размеров + кристалл + подвесной стручок) - сама BlockEntity ничего не хранит, это просто
    // хук для рендера эмиссивного оверлея, и рендерер (SylvariaGlowMushroomRenderer) уже
    // вычисляет путь к эмиссивной модели из ID самого блока, так что для кристалла и стручка НЕ
    // нужно ни отдельного BlockEntityType, ни отдельной регистрации рендерера - добавили блок в
    // список валидных блоков, и всё заработало само.
    //
    // ИСПРАВЛЕНО: SYLVARIA_GLOW_POD (SylvariaHangingGrowthBlock extends SylvariaGlowMushroomBlock,
    // то есть BaseEntityBlock) отсутствовал в этом списке, хотя его newBlockEntity() (унаследован
    // от родителя) всегда создаёт SylvariaGlowMushroomBlockEntity именно этого типа. Без записи
    // здесь BlockEntityType.isValid(state) для стручка возвращает false, из-за чего движок при
    // (пере)загрузке чанка считает блок-энтити "несовместимой" и удаляет её - в итоге эмиссивный
    // оверлей стручка (см. SylvariaGlowMushroomRenderer) никогда не рендерился.
    public static final RegistryObject<BlockEntityType<SylvariaGlowMushroomBlockEntity>> SYLVARIA_GLOW_MUSHROOM =
            BLOCK_ENTITIES.register("sylvaria_glow_mushroom", () -> BlockEntityType.Builder.of(
                    SylvariaGlowMushroomBlockEntity::new,
                    ModBlocks.SYLVARIA_GLOW_MUSHROOM.get(),
                    ModBlocks.SYLVARIA_GLOW_MUSHROOM_BIG.get(),
                    ModBlocks.SYLVARIA_GLOW_MUSHROOM_SMALL.get(),
                    ModBlocks.SYLVARIA_GLOW_CRYSTAL.get(),
                    ModBlocks.SYLVARIA_GLOW_POD.get()
            ).build(null));
}
