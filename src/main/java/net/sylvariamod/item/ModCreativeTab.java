package net.sylvariamod.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;
import net.sylvariamod.block.ModBlocks;

/**
 * ДОБАВЛЕНО по запросу "отдельная иконка/слот, чтобы можно было брать предметы из Sylvaria
 * в творческом режиме" - раньше у мода не было своей вкладки в инвентаре творческого режима,
 * все блоки/предметы были разбросаны по ванильным категориям (строительные блоки, ингредиенты
 * и т.д.) вперемешку с обычным контентом игры - неудобно искать. Теперь отдельная вкладка со
 * своей иконкой (Осколок Проклятого Алтаря - самый узнаваемый предмет мода), куда попадает
 * ВСЁ содержимое Sylvaria разом.
 */
public class ModCreativeTab {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, SylvariaMod.MODID);

    public static final RegistryObject<CreativeModeTab> SYLVARIA_TAB = TABS.register("sylvaria_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.sylvaria"))
                    .icon(() -> new ItemStack(ModItems.SYLVARIA_CURSED_SHARD.get()))
                    .displayItems((parameters, output) -> {
                        // Блоки
                        for (RegistryObject<net.minecraft.world.level.block.Block> block : ModBlocks.BLOCKS.getEntries()) {
                            // у плода, настенной таблички и портала своих предметов нет
                            if (block.get() != ModBlocks.SYLVARIA_PORTAL.get() && block.get().asItem() != net.minecraft.world.item.Items.AIR
                                    && block.get() != ModBlocks.SYLVARIA_ORANGE_WALL_SIGN.get()) {
                                output.accept(block.get());
                            }
                        }
                        // Самостоятельные предметы (не блок-итемы - те уже попадают через блоки выше)
                        output.accept(ModItems.SYLVARIA_CURSED_SHARD.get());
                        output.accept(ModItems.SYLVARIA_CURSED_BOOK.get());
                        output.accept(ModItems.ORANGE.get());
                        output.accept(ModItems.ORANGE_JUICE.get());
                        output.accept(ModItems.ROYAL_ORANGE.get());
                        ModItems.GEAR.forEach(item -> output.accept(item.get()));
                    })
                    .build());

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
