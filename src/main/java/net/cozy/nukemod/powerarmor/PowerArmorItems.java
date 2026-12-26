package net.cozy.nukemod.powerarmor;

import net.cozy.nukemod.NukeMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class PowerArmorItems {

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, NukeMod.MOD_ID);

    public static final RegistryObject<Item> HELMET = ITEMS.register("power_armor_helmet", () -> new PowerArmorItem(ArmorItem.Type.HELMET));
    public static final RegistryObject<Item> CHESTPLATE = ITEMS.register("power_armor_chestplate", () -> new PowerArmorItem(ArmorItem.Type.CHESTPLATE));
    public static final RegistryObject<Item> LEGGINGS = ITEMS.register("power_armor_leggings", () -> new PowerArmorItem(ArmorItem.Type.LEGGINGS));
    public static final RegistryObject<Item> BOOTS = ITEMS.register("power_armor_boots", () -> new PowerArmorItem(ArmorItem.Type.BOOTS));

    public static final RegistryObject<EntityType<PowerArmorSuit>> SUIT = ENTITIES.register("power_armor_suit",
            () -> EntityType.Builder.<PowerArmorSuit>of(PowerArmorSuit::new, MobCategory.MISC).sized(1, 2.2f)
                    .fireImmune().clientTrackingRange(8).updateInterval(3).build("power_armor_suit"));

    private PowerArmorItems() {
    }

    /** Call before the creative tabs are registered. */
    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
        ENTITIES.register(eventBus);
    }

    static Item piece(EquipmentSlot slot) {
        return (switch (slot) {
            case HEAD -> HELMET;
            case CHEST -> CHESTPLATE;
            case LEGS -> LEGGINGS;
            default -> BOOTS;
        }).get();
    }
}
