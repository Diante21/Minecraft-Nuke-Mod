package net.cozy.nukemod.item.custom.UraniumItemTiers;

import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

public enum TieredItemTiers implements Tier {

    // Define the URANIUM tier with appropriate values
    URANIUM(4, 2500, 9.5f, 4.0f, 20,
            () -> Ingredient.of(UraniumItems.URANIUM_INGOT.get(), Items.DIAMOND)),

    // A step up from uranium: +2 damage, faster digging and longer lasting
    PLUTONIUM(4, 3500, 11.0f, 6.0f, 22,
            () -> Ingredient.of(PlutoniumItems.PLUTONIUM_INGOT.get()));



    private final int level;
    private final int uses;
    private final float speed;
    private final float attackDamageBonus;
    private final int enchantmentValue;
    private final java.util.function.Supplier<Ingredient> repairIngredient;

    TieredItemTiers(int level, int uses, float speed, float attackDamageBonus,
                    int enchantmentValue, java.util.function.Supplier<Ingredient> repairIngredient) {
        this.level = level;
        this.uses = uses;
        this.speed = speed;
        this.attackDamageBonus = attackDamageBonus;
        this.enchantmentValue = enchantmentValue;
        this.repairIngredient = repairIngredient;
    }

    @Override
    public int getUses() {
        return uses;
    }

    @Override
    public float getSpeed() {
        return speed;
    }

    @Override
    public float getAttackDamageBonus() {
        return attackDamageBonus;
    }

    @Override
    public int getLevel() {
        return level;
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairIngredient.get();
    }
}

