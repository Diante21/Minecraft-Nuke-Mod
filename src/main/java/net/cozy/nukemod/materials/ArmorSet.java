package net.cozy.nukemod.materials;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.Locale;
import java.util.function.Supplier;

public enum ArmorSet implements ArmorMaterial {
    // --- Tune these to taste ---
    // durability, armor points (helmet, chestplate, leggings, boots), toughness, enchantability,
    // share of radiation each piece blocks, sound, repaired with

    /** Weak armor, but a full suit blocks 80% of radiation. */
    HAZMAT(10, new int[]{1, 3, 2, 1}, 0, 10, 0.2f, SoundEvents.ARMOR_EQUIP_LEATHER, () -> WastelandMaterials.LEAD_INGOT.get()),
    /** A little weaker than chainmail. */
    SCRAP(12, new int[]{2, 5, 3, 1}, 0, 8, 0, SoundEvents.ARMOR_EQUIP_CHAIN, () -> WastelandMaterials.SCRAP_METAL.get()),
    /** As strong as diamond, with the protection of a hazmat suit. */
    TRINITITE(35, new int[]{3, 8, 6, 3}, 2, 15, 0.2f, SoundEvents.ARMOR_EQUIP_DIAMOND, () -> WastelandMaterials.TRINITITE_SHARD.get()),
    /** Between iron and diamond. The lead in it blocks 60% of radiation, and that of the uranium itself. */
    URANIUM(24, new int[]{3, 7, 6, 2}, 1, 12, 0.15f, SoundEvents.ARMOR_EQUIP_IRON, () -> UraniumItems.URANIUM_INGOT.get()),
    /** About as strong as netherite, and it blocks 88% of radiation. */
    PLUTONIUM(37, new int[]{3, 8, 6, 3}, 3, 15, 0.22f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> PlutoniumItems.PLUTONIUM_INGOT.get()),
    /** The strongest there is. What it does with power is in PowerArmor. */
    POWER(50, new int[]{4, 9, 7, 4}, 4, 1, 0.24f, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> WastelandMaterials.SCRAP_METAL.get());

    private static final int[] BASE_DURABILITY = {11, 16, 15, 13};

    private final int durability;
    private final int[] defense;
    private final float toughness;
    private final int enchantmentValue;
    final float shielding;
    private final SoundEvent sound;
    private final Supplier<Item> repairItem;

    ArmorSet(int durability, int[] defense, float toughness, int enchantmentValue, float shielding, SoundEvent sound, Supplier<Item> repairItem) {
        this.durability = durability;
        this.defense = defense;
        this.toughness = toughness;
        this.enchantmentValue = enchantmentValue;
        this.shielding = shielding;
        this.sound = sound;
        this.repairItem = repairItem;
    }

    // ArmorItem.Type is in the same order as the arrays: helmet, chestplate, leggings, boots
    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return BASE_DURABILITY[type.ordinal()] * durability;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense[type.ordinal()];
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return sound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(repairItem.get());
    }

    // Also where the texture is: textures/models/armor/<name>_layer_1.png
    @Override
    public String getName() {
        return NukeMod.MOD_ID + ":" + name().toLowerCase(Locale.ROOT);
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return 0;
    }
}
