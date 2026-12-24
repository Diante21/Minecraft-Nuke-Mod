package net.cozy.nukemod.radiation;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Uranium and plutonium weapons irradiate whatever they hit, and slowly irradiate whoever holds them. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class RadioactiveWeapons {

    /** How radioactive a weapon is. */
    private enum Strength {
        // --- Tune these to taste ---
        // seconds of damage after a hit, damage per second, rads per second while held
        URANIUM(4, 1, 0.05f),
        PLUTONIUM(5, 2, 0.15f);

        final int seconds;
        final int damage;
        final float heldRads;

        Strength(int seconds, int damage, float heldRads) {
            this.seconds = seconds;
            this.damage = damage;
            this.heldRads = heldRads;
        }
    }

    // Players take rads instead of damage
    private static final float PLAYER_RADS = 5;

    private RadioactiveWeapons() {
    }

    @Nullable
    private static Strength strength(ItemStack stack) {
        Item item = stack.getItem();
        if (item == UraniumItems.URANIUM_SWORD.get() || item == UraniumItems.URANIUM_AXE.get()
                || item == UraniumItems.URANIUM_SHOVEL.get()) return Strength.URANIUM;
        if (item == PlutoniumItems.PLUTONIUM_SWORD.get() || item == PlutoniumItems.PLUTONIUM_AXE.get()
                || item == PlutoniumItems.PLUTONIUM_SHOVEL.get()) return Strength.PLUTONIUM;
        return null;
    }

    /** Rads per second from what the player is holding. Weapons that are put away are safe. */
    static float heldRads(Player player) {
        Strength main = strength(player.getMainHandItem());
        Strength off = strength(player.getOffhandItem());
        return (main == null ? 0 : main.heldRads) + (off == null ? 0 : off.heldRads);
    }

    /** Ghouls live off radiation, so it can't hurt them. */
    private static boolean isImmune(LivingEntity entity) {
        return entity instanceof SmartZombieEntity;
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (target.level().isClientSide || event.getAmount() <= 0 || isImmune(target)) return;
        if (!source.is(DamageTypes.PLAYER_ATTACK) && !source.is(DamageTypes.MOB_ATTACK)) return;
        if (!(source.getDirectEntity() instanceof LivingEntity attacker)) return;

        Strength strength = strength(attacker.getMainHandItem());
        if (strength == null) return;
        target.addEffect(new MobEffectInstance(RadiationItems.IRRADIATED.get(), strength.seconds * 20, strength.damage - 1), attacker);
    }

    /** Damage every second that ignores armor. */
    static class IrradiatedEffect extends MobEffect {
        IrradiatedEffect() {
            super(MobEffectCategory.HARMFUL, 0x9BE61E);
        }

        // Starts half a second after the hit
        @Override
        public boolean isDurationEffectTick(int duration, int amplifier) {
            return duration % 20 == 10;
        }

        @Override
        public void applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity.level().isClientSide || isImmune(entity)) return;
            if (entity instanceof ServerPlayer player) {
                Radiation.exposeOutside(player, PLAYER_RADS * (amplifier + 1));
                return;
            }
            // Mobs are briefly protected after being hurt. Leave that as it was, so this doesn't weaken the next real hit.
            int protectedFor = entity.invulnerableTime;
            entity.invulnerableTime = 0;
            entity.hurt(Radiation.damageSource(entity.level()), amplifier + 1);
            entity.invulnerableTime = protectedFor;
        }
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
    static final class Tooltips {
        @SubscribeEvent
        public static void onTooltip(ItemTooltipEvent event) {
            Strength strength = strength(event.getItemStack());
            if (strength == null) return;
            event.getToolTip().add(Component.translatable("tooltip.nukemod.irradiates",
                    strength.damage, strength.seconds).withStyle(ChatFormatting.GREEN));
            event.getToolTip().add(Component.translatable("tooltip.nukemod.held_rads",
                    Math.round(strength.heldRads * 60)).withStyle(ChatFormatting.GREEN));
        }
    }
}
