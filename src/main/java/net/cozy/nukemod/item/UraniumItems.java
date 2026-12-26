package net.cozy.nukemod.item;

import net.cozy.nukemod.materials.ArmorSet;
import net.cozy.nukemod.materials.WastelandArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.custom.ChiselItem;
import net.cozy.nukemod.item.custom.UraniumItemTiers.TieredItemTiers;
import net.cozy.nukemod.item.custom.UraniumSwordItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class UraniumItems {
    // Create a Deferred Register to hold Items. You can create one for each type of registry (Blocks, Items, Entities, etc.)
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    public static final RegistryObject<Item> URANIUM_INGOT = ITEMS.register("uranium_ingot",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> RAW_URANIUM = ITEMS.register("raw_uranium",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<Item> URANIUM_CHISEL = ITEMS.register("uranium_chisel",
            () -> new ChiselItem(new Item.Properties().durability(32)));

    public static final RegistryObject<Item> URANIUM_SWORD = ITEMS.register("uranium_sword",
            () -> new UraniumSwordItem(TieredItemTiers.URANIUM, 3, -2.4f, new Item.Properties()));

    public static final RegistryObject<Item> URANIUM_AXE = ITEMS.register("uranium_axe",
            () -> new AxeItem(TieredItemTiers.URANIUM, 5.0f, -3.0f, new Item.Properties()));

    public static final RegistryObject<Item> URANIUM_SHOVEL = ITEMS.register("uranium_shovel",
            () -> new ShovelItem(TieredItemTiers.URANIUM, 1.5f, -3.0f, new Item.Properties()));

    // Lined with lead, so that it protects from radiation instead of giving it off
    public static final RegistryObject<Item> URANIUM_HELMET = ITEMS.register("uranium_helmet",
            () -> new WastelandArmorItem(ArmorSet.URANIUM, ArmorItem.Type.HELMET));

    public static final RegistryObject<Item> URANIUM_CHESTPLATE = ITEMS.register("uranium_chestplate",
            () -> new WastelandArmorItem(ArmorSet.URANIUM, ArmorItem.Type.CHESTPLATE));

    public static final RegistryObject<Item> URANIUM_LEGGINGS = ITEMS.register("uranium_leggings",
            () -> new WastelandArmorItem(ArmorSet.URANIUM, ArmorItem.Type.LEGGINGS));

    public static final RegistryObject<Item> URANIUM_BOOTS = ITEMS.register("uranium_boots",
            () -> new WastelandArmorItem(ArmorSet.URANIUM, ArmorItem.Type.BOOTS));

    public static void register(IEventBus eventBus)
    {
        ITEMS.register(eventBus);
    }

}



