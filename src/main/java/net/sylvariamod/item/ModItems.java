package net.sylvariamod.item;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Items;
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

    /** Всё снаряжение по порядку - для творческой вкладки. */
    public static final java.util.List<RegistryObject<Item>> GEAR = new java.util.ArrayList<>();

    public static final RegistryObject<Item> SYLVARIA_CURSED_SHARD = ITEMS.register("sylvaria_cursed_shard",
            () -> new SylvariaCursedShardItem(new Item.Properties().stacksTo(1)));

    // ДОБАВЛЕНО по запросу "храм.txt" - проклятая книга с лором, открывает свой GUI.
    public static final RegistryObject<Item> SYLVARIA_CURSED_BOOK = ITEMS.register("sylvaria_cursed_book",
            () -> new SylvariaCursedBookItem(new Item.Properties().stacksTo(1)));
    // ---------- апельсины
    public static final RegistryObject<Item> ORANGE = ITEMS.register("orange",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
                    .nutrition(4).saturationModifier(0.3F).build()))); // как у яблока

    public static final RegistryObject<Item> ORANGE_JUICE = ITEMS.register("orange_juice",
            () -> new OrangeJuiceItem(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder()
                    .nutrition(0).saturationModifier(0.0F).alwaysEdible()
                    .effect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 1), 1.0F) // скорость II, 5 секунд
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .build())));

    public static final RegistryObject<Item> ROYAL_ORANGE = ITEMS.register("royal_orange",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    // ================= материалы и снаряжение
    private static RegistryObject<Item> register(String name, java.util.function.Supplier<Item> supplier) {
        RegistryObject<Item> item = ITEMS.register(name, supplier);
        GEAR.add(item);
        return item;
    }

    public static final RegistryObject<Item> RAW_UMBRITE = register("raw_umbrite",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> UMBRITE_INGOT = register("umbrite_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> RAW_MOONSILVER = register("raw_moonsilver",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MOONSILVER_INGOT = register("moonsilver_ingot",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SANGUINE_CRYSTAL = register("sanguine_crystal",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CURSED_INGOT = register("cursed_ingot",
            () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> UMBRITE_SWORD = register("umbrite_sword",
            () -> new SwordItem(GearMaterials.UMBRITE, new Item.Properties()
                    .attributes(SwordItem.createAttributes(GearMaterials.UMBRITE, 3, -2.4F))));
    public static final RegistryObject<Item> UMBRITE_PICKAXE = register("umbrite_pickaxe",
            () -> new PickaxeItem(GearMaterials.UMBRITE, new Item.Properties()
                    .attributes(PickaxeItem.createAttributes(GearMaterials.UMBRITE, 1.0F, -2.8F))));
    public static final RegistryObject<Item> UMBRITE_AXE = register("umbrite_axe",
            () -> new AxeItem(GearMaterials.UMBRITE, new Item.Properties()
                    .attributes(AxeItem.createAttributes(GearMaterials.UMBRITE, 5.5F, -3.1F))));
    public static final RegistryObject<Item> UMBRITE_SHOVEL = register("umbrite_shovel",
            () -> new ShovelItem(GearMaterials.UMBRITE, new Item.Properties()
                    .attributes(ShovelItem.createAttributes(GearMaterials.UMBRITE, 1.5F, -3.0F))));
    public static final RegistryObject<Item> UMBRITE_HOE = register("umbrite_hoe",
            () -> new HoeItem(GearMaterials.UMBRITE, new Item.Properties()
                    .attributes(HoeItem.createAttributes(GearMaterials.UMBRITE, -2.0F, -1.0F))));
    public static final RegistryObject<Item> UMBRITE_HELMET = register("umbrite_helmet",
            () -> new SylvariaArmorItem("umbrite", GearMaterials.UMBRITE_ARMOR, ArmorItem.Type.HELMET, new Item.Properties()
                    .durability(ArmorItem.Type.HELMET.getDurability(22))));
    public static final RegistryObject<Item> UMBRITE_CHESTPLATE = register("umbrite_chestplate",
            () -> new SylvariaArmorItem("umbrite", GearMaterials.UMBRITE_ARMOR, ArmorItem.Type.CHESTPLATE, new Item.Properties()
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(22))));
    public static final RegistryObject<Item> UMBRITE_LEGGINGS = register("umbrite_leggings",
            () -> new SylvariaArmorItem("umbrite", GearMaterials.UMBRITE_ARMOR, ArmorItem.Type.LEGGINGS, new Item.Properties()
                    .durability(ArmorItem.Type.LEGGINGS.getDurability(22))));
    public static final RegistryObject<Item> UMBRITE_BOOTS = register("umbrite_boots",
            () -> new SylvariaArmorItem("umbrite", GearMaterials.UMBRITE_ARMOR, ArmorItem.Type.BOOTS, new Item.Properties()
                    .durability(ArmorItem.Type.BOOTS.getDurability(22))));
    public static final RegistryObject<Item> CURSED_SWORD = register("cursed_sword",
            () -> new CursedSwordItem(GearMaterials.CURSED, new Item.Properties().fireResistant()
                    .attributes(SwordItem.createAttributes(GearMaterials.CURSED, 3, -2.4F))));
    public static final RegistryObject<Item> CURSED_PICKAXE = register("cursed_pickaxe",
            () -> new CursedPickaxeItem(GearMaterials.CURSED, new Item.Properties().fireResistant()
                    .attributes(PickaxeItem.createAttributes(GearMaterials.CURSED, 1.0F, -2.8F))));
    public static final RegistryObject<Item> CURSED_AXE = register("cursed_axe",
            () -> new CursedAxeItem(GearMaterials.CURSED, new Item.Properties().fireResistant()
                    .attributes(AxeItem.createAttributes(GearMaterials.CURSED, 5.5F, -3.1F))));
    public static final RegistryObject<Item> CURSED_SHOVEL = register("cursed_shovel",
            () -> new ShovelItem(GearMaterials.CURSED, new Item.Properties().fireResistant()
                    .attributes(ShovelItem.createAttributes(GearMaterials.CURSED, 1.5F, -3.0F))));
    public static final RegistryObject<Item> CURSED_HOE = register("cursed_hoe",
            () -> new HoeItem(GearMaterials.CURSED, new Item.Properties().fireResistant()
                    .attributes(HoeItem.createAttributes(GearMaterials.CURSED, -2.0F, -1.0F))));
    public static final RegistryObject<Item> CURSED_HELMET = register("cursed_helmet",
            () -> new SylvariaArmorItem("cursed", GearMaterials.CURSED_ARMOR, ArmorItem.Type.HELMET, new Item.Properties().fireResistant()
                    .durability(ArmorItem.Type.HELMET.getDurability(35))));
    public static final RegistryObject<Item> CURSED_CHESTPLATE = register("cursed_chestplate",
            () -> new SylvariaArmorItem("cursed", GearMaterials.CURSED_ARMOR, ArmorItem.Type.CHESTPLATE, new Item.Properties().fireResistant()
                    .durability(ArmorItem.Type.CHESTPLATE.getDurability(35))));
    public static final RegistryObject<Item> CURSED_LEGGINGS = register("cursed_leggings",
            () -> new SylvariaArmorItem("cursed", GearMaterials.CURSED_ARMOR, ArmorItem.Type.LEGGINGS, new Item.Properties().fireResistant()
                    .durability(ArmorItem.Type.LEGGINGS.getDurability(35))));
    public static final RegistryObject<Item> CURSED_BOOTS = register("cursed_boots",
            () -> new SylvariaArmorItem("cursed", GearMaterials.CURSED_ARMOR, ArmorItem.Type.BOOTS, new Item.Properties().fireResistant()
                    .durability(ArmorItem.Type.BOOTS.getDurability(35))));
    public static final RegistryObject<Item> CURSED_SCYTHE = register("cursed_scythe",
            () -> new CursedScytheItem(GearMaterials.CURSED, new Item.Properties().fireResistant().rarity(Rarity.RARE)
                    .attributes(SwordItem.createAttributes(GearMaterials.CURSED, 5, -3.0F))));
    public static final RegistryObject<Item> MOON_CHARM = register("moon_charm",
            () -> new TooltipItem("moon_charm", new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BLOOD_CHALICE = register("blood_chalice",
            () -> new BloodChaliceItem(new Item.Properties().durability(32).rarity(Rarity.RARE)));
    public static final RegistryObject<Item> SHADOW_ORB = register("shadow_orb",
            () -> new ShadowOrbItem(new Item.Properties().durability(64).rarity(Rarity.RARE)));
}
