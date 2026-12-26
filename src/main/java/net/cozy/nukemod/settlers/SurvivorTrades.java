package net.cozy.nukemod.settlers;

import net.cozy.nukemod.creatures.animals.RadFoods;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.radiation.RadiationItems;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** What the traders sell and buy. Scrap metal is the money. */
final class SurvivorTrades {

    private SurvivorTrades() {
    }

    static void fill(MerchantOffers offers, Survivor.Role role, RandomSource random) {
        List<MerchantOffer> sometimes = new ArrayList<>(); // each trader has two of these
        switch (role) {
            case COOK -> {
                offers.add(sell(3, new ItemStack(Items.BREAD, 4), 8));
                offers.add(sell(3, new ItemStack(Items.BAKED_POTATO, 6), 8));
                offers.add(sell(6, new ItemStack(Items.COOKED_BEEF, 3), 6));
                offers.add(buy(RadFoods.RAD_BEEF.get(), 4, 3, 8));
                offers.add(buy(Items.WHEAT, 12, 3, 8));
                sometimes.add(sell(5, new ItemStack(Items.COOKED_CHICKEN, 4), 6));
                sometimes.add(sell(5, new ItemStack(Items.PUMPKIN_PIE, 3), 6));
                sometimes.add(sell(4, new ItemStack(Items.MUSHROOM_STEW), 6));
                sometimes.add(sell(10, new ItemStack(Items.GOLDEN_CARROT, 3), 4));
                sometimes.add(buy(Items.EGG, 6, 3, 6));
                sometimes.add(buy(WastelandPlants.TATO.get(), 12, 3, 8));
                sometimes.add(buy(WastelandPlants.RAZORGRAIN.get(), 12, 3, 8));
                sometimes.add(sell(4, new ItemStack(WastelandPlants.MUTFRUIT.get(), 6), 6));
                sometimes.add(sell(6, new ItemStack(RadFoods.WASTELAND_STEW.get()), 4));
            }
            case DOCTOR -> {
                offers.add(sell(8, new ItemStack(RadiationItems.RADAWAY.get()), 5));
                offers.add(sell(6, new ItemStack(RadiationItems.RAD_X.get()), 5));
                offers.add(sell(7, potion(Potions.HEALING), 4));
                offers.add(buy(WastelandMaterials.TRINITITE_SHARD.get(), 3, 4, 6));
                offers.add(buy(Items.GLOWSTONE_DUST, 4, 3, 6));
                sometimes.add(sell(12, potion(Potions.REGENERATION), 3));
                sometimes.add(buy(WastelandPlants.MUSHROOM.get(), 8, 3, 8));
                sometimes.add(sell(24, new ItemStack(WastelandMaterials.HAZMAT_HELMET.get()), 1));
                sometimes.add(sell(24, new ItemStack(WastelandMaterials.HAZMAT_BOOTS.get()), 1));
                sometimes.add(sell(20, new ItemStack(Items.GOLDEN_APPLE), 2));
                sometimes.add(sell(3, new ItemStack(Items.MILK_BUCKET), 4));
            }
            case ARMS_DEALER -> {
                offers.add(sell(4, new ItemStack(Items.ARROW, 16), 10));
                offers.add(sell(9, new ItemStack(WastelandMaterials.TRINITITE_ARROW.get(), 8), 5));
                offers.add(sell(10, new ItemStack(Items.BOW), 2));
                offers.add(sell(9, new ItemStack(Items.SHIELD), 2));
                offers.add(buy(Items.GUNPOWDER, 3, 4, 8));
                sometimes.add(sell(14, new ItemStack(LabItems.ENERGY_CELL.get(), 8), 3));
                sometimes.add(sell(16, new ItemStack(Items.IRON_SWORD), 2));
                sometimes.add(sell(16, new ItemStack(Items.CROSSBOW), 2));
                sometimes.add(sell(34, strongBow(), 1));
                sometimes.add(sell(14, new ItemStack(Items.TNT, 2), 3));
                sometimes.add(sell(20, new ItemStack(Items.IRON_CHESTPLATE), 1));
            }
            case SCAVENGER -> {
                offers.add(buy(Items.IRON_INGOT, 1, 3, 12));
                offers.add(buy(Items.GOLD_INGOT, 1, 5, 8));
                offers.add(buy(UraniumItems.URANIUM_INGOT.get(), 1, 6, 8));
                offers.add(buy(Items.ROTTEN_FLESH, 12, 2, 8));
                offers.add(sell(4, new ItemStack(Items.TORCH, 12), 8));
                offers.add(sell(6, new ItemStack(WastelandMaterials.LEAD_INGOT.get(), 2), 6));
                offers.add(sell(32, new ItemStack(LabItems.TRACKER.get()), 1));
                sometimes.add(sell(6, new ItemStack(Items.COMPASS), 2));
                sometimes.add(sell(5, new ItemStack(Items.REDSTONE, 6), 5));
                sometimes.add(sell(30, new ItemStack(Items.DIAMOND), 2));
                sometimes.add(sell(12, new ItemStack(Items.LANTERN, 4), 3));
                sometimes.add(buy(Items.LEATHER, 3, 3, 8));
                sometimes.add(buy(Items.COAL, 8, 3, 8));
            }
            default -> {
                return;
            }
        }
        for (int i = 0; i < 2; i++) offers.add(sometimes.remove(random.nextInt(sometimes.size())));
    }

    private static MerchantOffer sell(int scrap, ItemStack goods, int stock) {
        return new MerchantOffer(new ItemStack(WastelandMaterials.SCRAP_METAL.get(), scrap), goods, stock, 0, 0);
    }

    private static MerchantOffer buy(ItemLike goods, int count, int scrap, int stock) {
        Item item = goods.asItem();
        return new MerchantOffer(new ItemStack(item, count), new ItemStack(WastelandMaterials.SCRAP_METAL.get(), scrap), stock, 0, 0);
    }

    private static ItemStack potion(Potion potion) {
        return PotionUtils.setPotion(new ItemStack(Items.POTION), potion);
    }

    private static ItemStack strongBow() {
        ItemStack bow = new ItemStack(Items.BOW);
        EnchantmentHelper.setEnchantments(Map.of(Enchantments.POWER_ARROWS, 2, Enchantments.UNBREAKING, 2), bow);
        return bow;
    }
}
