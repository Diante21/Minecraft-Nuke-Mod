package net.cozy.nukemod.item;

import net.cozy.nukemod.materials.ArmorSet;
import net.cozy.nukemod.materials.WastelandArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.custom.UraniumItemTiers.TieredItemTiers;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class PlutoniumItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);


    // Not found in the world: the breeder reactor makes raw plutonium from uranium, and smelting that makes this
    public static final RegistryObject<Item> PLUTONIUM_INGOT = ITEMS.register("plutonium_ingot",
            () -> new Item(new Item.Properties()));


    public static final RegistryObject<Item> RAW_PLUTONIUM = ITEMS.register("raw_plutonium",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> PLUTONIUM_SWORD = ITEMS.register("plutonium_sword",
            () -> new SwordItem(TieredItemTiers.PLUTONIUM, 3, -2.4f, new Item.Properties()));

    public static final RegistryObject<Item> PLUTONIUM_AXE = ITEMS.register("plutonium_axe",
            () -> new AxeItem(TieredItemTiers.PLUTONIUM, 5.0f, -3.0f, new Item.Properties()));

    public static final RegistryObject<Item> PLUTONIUM_SHOVEL = ITEMS.register("plutonium_shovel",
            () -> new ShovelItem(TieredItemTiers.PLUTONIUM, 1.5f, -3.0f, new Item.Properties()));

    // Lined with lead, so that it protects from radiation instead of giving it off
    public static final RegistryObject<Item> PLUTONIUM_HELMET = ITEMS.register("plutonium_helmet",
            () -> new WastelandArmorItem(ArmorSet.PLUTONIUM, ArmorItem.Type.HELMET));

    public static final RegistryObject<Item> PLUTONIUM_CHESTPLATE = ITEMS.register("plutonium_chestplate",
            () -> new WastelandArmorItem(ArmorSet.PLUTONIUM, ArmorItem.Type.CHESTPLATE));

    public static final RegistryObject<Item> PLUTONIUM_LEGGINGS = ITEMS.register("plutonium_leggings",
            () -> new WastelandArmorItem(ArmorSet.PLUTONIUM, ArmorItem.Type.LEGGINGS));

    public static final RegistryObject<Item> PLUTONIUM_BOOTS = ITEMS.register("plutonium_boots",
            () -> new WastelandArmorItem(ArmorSet.PLUTONIUM, ArmorItem.Type.BOOTS));

    public static void register(IEventBus eventBus){
        ITEMS.register(eventBus);
    }

}
