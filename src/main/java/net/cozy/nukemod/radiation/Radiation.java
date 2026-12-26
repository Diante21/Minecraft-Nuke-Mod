package net.cozy.nukemod.radiation;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.BogLurkerEntity;
import net.cozy.nukemod.creatures.GlowingOneEntity;
import net.cozy.nukemod.creatures.MutantHoundEntity;
import net.cozy.nukemod.creatures.RadroachEntity;
import net.cozy.nukemod.materials.WastelandArmorItem;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * Each player builds up a radiation dose, in rads, from 0 to {@link #MAX_DOSE}. The dose is saved
 * with the player and cleared when they die. Higher doses cost hearts and cause sickness; at
 * {@link #MAX_DOSE} the player dies.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class Radiation {

    public static final float MAX_DOSE = 1000;
    public static final int STAGE_SIZE = 200; // a new stage of sickness every 200 rads

    // --- Tune these to taste ---
    private static final float RECOVERY_PER_SECOND = 0.1f; // only while nothing is irradiating you
    private static final float WATER_BOTTLE = 25;
    private static final float ROTTEN_FLESH = 10;
    private static final float MILK = -20;
    // Rads from a bite or hit
    private static final float GHOUL_HIT = 6;
    private static final float GLOWING_ONE_HIT = 15;
    private static final float RADROACH_BITE = 2;
    private static final float HOUND_BITE = 3;
    // Hearts lost at stages 1 to 4
    private static final int[] HEALTH_LOSS = {0, 1, 3, 5, 7};

    public static final ResourceKey<DamageType> DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(NukeMod.MOD_ID, "radiation"));

    private static final String TAG = NukeMod.MOD_ID + ":rads";
    private static final String STAGE_TAG = NukeMod.MOD_ID + ":rad_stage";
    private static final UUID HEALTH_MODIFIER = UUID.fromString("5d0f6c9e-6a51-4c43-9a3e-2b1e8e3f7a11");
    private static final String[] STAGE_NAMES = {"none", "minor", "advanced", "critical", "deadly"};

    private Radiation() {
    }

    public static float getDose(Player player) {
        return player.getPersistentData().getFloat(TAG);
    }

    public static int getStage(float dose) {
        return Math.min(4, (int) (dose / STAGE_SIZE));
    }

    /** Sets the dose directly, for cures and commands. */
    public static void setDose(ServerPlayer player, float dose) {
        player.getPersistentData().putFloat(TAG, Math.max(0, Math.min(MAX_DOSE, dose)));
        update(player, 0);
    }

    /** Adds or removes rads directly, ignoring Rad-X. Negative amounts cure. */
    public static void addDose(ServerPlayer player, float rads) {
        setDose(player, getDose(player) + rads);
    }

    /** Irradiates the player from the inside, such as by eating. Rad-X helps, but a hazmat suit doesn't. */
    public static void expose(ServerPlayer player, float rads) {
        if (!isAffected(player)) return;
        addDose(player, rads * protection(player));
    }

    /** Irradiates the player from the outside, such as by a bite. Both Rad-X and a hazmat suit help. */
    public static void exposeOutside(ServerPlayer player, float rads) {
        expose(player, rads * (1 - WastelandArmorItem.shielding(player)));
    }

    /** Whether this block gives off radiation just by being there. */
    public static boolean isRadioactive(BlockState state) {
        return RadiationSources.isRadioactive(state);
    }

    static float protection(Player player) {
        float factor = (float) (double) Config.radiationRate;
        MobEffectInstance resistance = player.getEffect(RadiationItems.RAD_RESISTANCE.get());
        if (resistance != null) factor *= resistance.getAmplifier() > 0 ? 0 : 0.5f; // Rad-X halves it, the Lazarus Serum stops it
        return factor;
    }

    private static boolean isAffected(Player player) {
        return Config.radiationEnabled && !player.isCreative() && !player.isSpectator();
    }

    // ---------------------------------------------------------------- every second

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % 20 != 0 || !player.isAlive()) return;

        float rate = isAffected(player) ? RadiationSources.ratePerSecond(player) * protection(player)
                * (1 - WastelandArmorItem.shielding(player)) : 0;
        float dose = getDose(player);
        dose = rate > 0 ? dose + rate : dose - RECOVERY_PER_SECOND;
        player.getPersistentData().putFloat(TAG, Math.max(0, Math.min(MAX_DOSE, dose)));
        update(player, rate);
    }

    // Applies the dose to the player and tells their client
    private static void update(ServerPlayer player, float rate) {
        float dose = getDose(player);
        int stage = getStage(dose);
        CompoundTag data = player.getPersistentData();
        int oldStage = data.getInt(STAGE_TAG);

        if (stage != oldStage) {
            data.putInt(STAGE_TAG, stage);
            String key = stage > oldStage ? "stage." + STAGE_NAMES[stage] : stage == 0 ? "stage.cured" : "stage.easing";
            ChatFormatting color = stage > oldStage ? ChatFormatting.RED : ChatFormatting.GREEN;
            player.displayClientMessage(Component.translatable("message.nukemod.radiation." + key).withStyle(color), true);
        }

        applyHealthLoss(player, HEALTH_LOSS[stage]);
        if (stage >= 2) sicken(player, MobEffects.HUNGER, stage >= 4 ? 1 : 0);
        if (stage >= 3) sicken(player, MobEffects.WEAKNESS, 0);
        if (stage >= 4) {
            sicken(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
            if (player.getRandom().nextInt(25) == 0) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0, true, false, true));
            }
        }

        RadiationNetwork.sync(player, dose, rate);

        if (dose >= MAX_DOSE && isAffected(player)) {
            player.hurt(damageSource(player.level()), Float.MAX_VALUE);
        }
    }

    static DamageSource damageSource(Level level) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE));
    }

    private static void sicken(Player player, MobEffect effect, int level) {
        player.addEffect(new MobEffectInstance(effect, 60, level, true, false, true));
    }

    private static void applyHealthLoss(Player player, int hearts) {
        AttributeInstance maxHealth = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth == null) return;
        AttributeModifier current = maxHealth.getModifier(HEALTH_MODIFIER);
        double amount = -2.0 * hearts;
        if (current != null && current.getAmount() == amount) return;

        maxHealth.removeModifier(HEALTH_MODIFIER);
        if (hearts > 0) {
            maxHealth.addTransientModifier(new AttributeModifier(HEALTH_MODIFIER, "Radiation sickness", amount,
                    AttributeModifier.Operation.ADDITION));
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    // ---------------------------------------------------------------- one-off doses

    @SubscribeEvent
    public static void onFinishUsing(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ItemStack used = event.getItem();
        if (used.is(Items.POTION) && PotionUtils.getPotion(used) == Potions.WATER) {
            expose(player, WATER_BOTTLE);
        } else if (used.is(Items.ROTTEN_FLESH)) {
            expose(player, ROTTEN_FLESH);
        } else if (used.is(Items.MILK_BUCKET)) {
            addDose(player, MILK);
        }
    }

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        net.minecraft.world.entity.Entity attacker = event.getSource().getDirectEntity();
        if (attacker instanceof GlowingOneEntity) {
            exposeOutside(player, GLOWING_ONE_HIT);
        } else if (attacker instanceof SmartZombieEntity) {
            exposeOutside(player, GHOUL_HIT);
        } else if (attacker instanceof RadroachEntity || attacker instanceof net.cozy.nukemod.creatures.MoleRatEntity) {
            exposeOutside(player, RADROACH_BITE);
        } else if (attacker instanceof MutantHoundEntity || attacker instanceof BogLurkerEntity) {
            exposeOutside(player, HOUND_BITE);
        }
    }

    // ---------------------------------------------------------------- keeping the dose

    // Dying clears it, but going through an End portal also makes a new player
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            event.getEntity().getPersistentData().putFloat(TAG, getDose(event.getOriginal()));
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, 0);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) update(player, 0);
    }
}
