package net.cozy.nukemod.labs;

import net.cozy.nukemod.radiation.Medicine;
import net.cozy.nukemod.radiation.Radiation;
import net.cozy.nukemod.radiation.RadiationItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.UseAnim;

import java.util.function.Consumer;

/** The few doses of the countries' projects that work the way they were meant to. */
final class Serum extends Medicine {

    // --- Tune these to taste ---
    private static final int LAZARUS_SECONDS = 600; // without taking in any rads
    private static final int GOLIATH_SECONDS = 180;

    private final Consumer<ServerPlayer> effect;

    private Serum(Consumer<ServerPlayer> effect) {
        super(new Item.Properties().stacksTo(4).rarity(Rarity.RARE), UseAnim.DRINK, 32);
        this.effect = effect;
    }

    static Serum lazarus() {
        return new Serum(player -> {
            Radiation.setDose(player, 0);
            give(player, RadiationItems.RAD_RESISTANCE.get(), LAZARUS_SECONDS, 1);
            give(player, MobEffects.REGENERATION, 30, 1);
        });
    }

    static Serum goliath() {
        return new Serum(player -> {
            give(player, MobEffects.DAMAGE_BOOST, GOLIATH_SECONDS, 1);
            give(player, MobEffects.DAMAGE_RESISTANCE, GOLIATH_SECONDS, 0);
            give(player, MobEffects.ABSORPTION, GOLIATH_SECONDS, 2);
        });
    }

    private static void give(ServerPlayer player, MobEffect effect, int seconds, int level) {
        player.addEffect(new MobEffectInstance(effect, seconds * 20, level));
    }

    @Override
    protected void apply(ServerPlayer player) {
        effect.accept(player);
    }

    @Override
    protected ItemStack leftover() {
        return new ItemStack(Items.GLASS_BOTTLE);
    }
}
