package net.sylvariamod.item;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.sylvariamod.SylvariaMod;

/**
 * Реестр самостоятельных предметов (не BlockItem) - отдельно от ModBlocks.ITEMS, где лежат
 * только item-формы блоков. Начато с Осколка Проклятого Алтаря (см. SylvariaCursedShardItem).
 */
public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SylvariaMod.MODID);

    public static final RegistryObject<Item> SYLVARIA_CURSED_SHARD = ITEMS.register("sylvaria_cursed_shard",
            () -> new SylvariaCursedShardItem(new Item.Properties().stacksTo(1)));

    // ДОБАВЛЕНО по запросу "храм.txt" - проклятая книга с лором, открывает свой GUI.
    public static final RegistryObject<Item> SYLVARIA_CURSED_BOOK = ITEMS.register("sylvaria_cursed_book",
            () -> new SylvariaCursedBookItem(new Item.Properties().stacksTo(1)));
}
