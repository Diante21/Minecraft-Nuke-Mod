package net.cozy.nukemod.creatures;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.nn.zombies.SmartZombieSpawning;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.GameEventTags;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.VanillaGameEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * A ghoul that lost its eyes in the dark. It hunts by sound: footsteps, digging and fighting give a
 * player away, while sneaking or standing still doesn't. A thrown snowball or a shot arrow lures it off.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public class CaveGhoulEntity extends SmartZombieEntity {

    // --- Tune these to taste ---
    private static final double HEARS_WALKING = 10; // blocks
    private static final double HEARS_REST = 20;    // running, digging, fighting, arrows landing
    private static final double HEARS_THROWING = 4;  // or drawing a bow, so that a lure works
    private static final double FEELS = 1.7;        // notices anyone this close, however quiet
    private static final int MEMORY = 50;           // ticks of silence before it loses its prey
    private static final int SEARCH_TIME = 200;     // ticks it spends looking where it last heard something
    private static final int PACK_MIN = 1;          // besides the first
    private static final int PACK_MAX = 3;

    private int lastHeard;
    @Nullable
    private Vec3 noise; // where to look

    public CaveGhoulEntity(EntityType<? extends CaveGhoulEntity> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SmartZombieEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.ATTACK_DAMAGE, 5);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof LookAtPlayerGoal);
        targetSelector.removeAllGoals(goal -> goal instanceof NearestAttackableTargetGoal);
        goalSelector.addGoal(3, new SearchGoal());
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @SubscribeEvent
    public static void onNoise(VanillaGameEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity cause = event.getCause();
        Player player = cause instanceof Player walker ? walker
                : cause instanceof Projectile shot && shot.getOwner() instanceof Player shooter ? shooter : null;
        GameEvent noise = event.getVanillaEvent();
        if (player == null || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) || !noise.is(GameEventTags.VIBRATIONS)) return;
        if (cause.isSteppingCarefully() && noise.is(GameEventTags.IGNORE_VIBRATIONS_SNEAKING)) return;

        double range = noise == GameEvent.PROJECTILE_SHOOT || noise == GameEvent.ITEM_INTERACT_START || noise == GameEvent.ITEM_INTERACT_FINISH
                ? HEARS_THROWING : noise == GameEvent.STEP && !player.isSprinting() ? HEARS_WALKING : HEARS_REST;
        Vec3 from = event.getEventPosition();
        for (CaveGhoulEntity ghoul : level.getEntitiesOfClass(CaveGhoulEntity.class, new AABB(from, from).inflate(range))) {
            if (ghoul.position().distanceTo(from) <= range) ghoul.hear(cause == player ? player : null, from);
        }
    }

    // A player it hears is prey. Anything else is just a place to go and look.
    private void hear(@Nullable Player player, Vec3 from) {
        if (player != null && (getTarget() == null || getTarget() == player)) {
            if (getTarget() == null) {
                playSound(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, 1.2f, 0.5f);
                setTarget(player);
            }
            lastHeard = tickCount;
        } else if (getTarget() == null) {
            lastHeard = tickCount;
        } else {
            return;
        }
        noise = from;
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (target != null) lastHeard = tickCount;
    }

    @Override
    protected void customServerAiStep() {
        if (getTarget() instanceof Player prey) {
            boolean lost = tickCount - lastHeard > MEMORY && distanceTo(prey) > FEELS;
            if (lost || !prey.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(prey)) {
                setTarget(null);
                getNavigation().stop();
                lastHeard = tickCount;
            }
        } else if (getTarget() == null && tickCount % 5 == 0) {
            Player close = level().getNearestPlayer(getX(), getY(), getZ(), FEELS, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
            if (close != null) hear(close, close.position());
        }
        super.customServerAiStep();
    }

    /** Goes to where the last noise came from. */
    private class SearchGoal extends Goal {

        SearchGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return noise != null && getTarget() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse() && tickCount - lastHeard < SEARCH_TIME && noise.distanceTo(position()) > 1.5;
        }

        @Override
        public void tick() {
            if (noise != null && (getNavigation().isDone() || tickCount % 20 == 0)) getNavigation().moveTo(noise.x, noise.y, noise.z, 1.2);
        }

        @Override
        public void stop() {
            if (getTarget() == null) noise = null;
            getNavigation().stop();
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, new SmartZombieSpawning.PackMember(random), tag);
        if (Packs.isLeader(reason, group)) {
            Packs.spawnAround(this, CreatureTypes.CAVE_GHOUL.get(), Mth.nextInt(random, PACK_MIN, PACK_MAX), level, difficulty);
        }
        return result;
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return getType().getDefaultLootTable();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ZOMBIE_VILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ZOMBIE_VILLAGER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.6f + random.nextFloat() * 0.15f;
    }
}
