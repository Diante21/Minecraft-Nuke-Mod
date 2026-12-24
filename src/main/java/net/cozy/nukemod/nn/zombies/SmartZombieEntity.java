// A custom zombie entity that uses a neural network to decide whether to charge, retreat, or circle strafe around the player.

package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.wasteland.storm.RadStorm;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.entities.ModEntities;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.UUID;

public class SmartZombieEntity extends Zombie {

    private static final ZombieBrainNet BRAIN = new ZombieBrainNet();
    private ZombieBrainNet.Behavior currentBehavior = ZombieBrainNet.Behavior.CHARGE;

    private static final int ATTACK_INTERVAL = 20; // ticks between hits, same as vanilla
    private static final int DECISION_INTERVAL = 5; // ticks between decisions, same as in training
    private int attackCooldown = 0;

    private static final AttributeModifier STORM_SENSES = new AttributeModifier(
            UUID.fromString("8f1c2b7e-3d64-4a58-9b0e-5c7a1d2e6f30"), "Rad storm senses", 1, AttributeModifier.Operation.MULTIPLY_BASE);
    private static final AttributeModifier STORM_SPEED = new AttributeModifier(
            UUID.fromString("2a9d4e61-7b3f-4c85-8e12-f06b5d3c9a47"), "Rad storm speed", 0.15, AttributeModifier.Operation.MULTIPLY_BASE);

    public SmartZombieEntity(EntityType<? extends SmartZombieEntity> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public SmartZombieEntity(Level level) {
        super(ModEntities.SMART_ZOMBIE.get(), level);
    }



    @Override
    protected void registerGoals() {
        // Intentionally skip super.registerGoals() so the default ZombieAttackGoal
        // and MeleeAttackGoal don't fight against our custom movement logic.
        // We keep only the built-in look/float goals by calling them explicitly.
        this.goalSelector.removeAllGoals(goal -> true);
        this.targetSelector.removeAllGoals(goal -> true);

        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 20.0f));

        // Wander around while there is nobody to fight. With a target, the brain controls movement.
        this.goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.0) {
            @Override
            public boolean canUse() {
                return getTarget() == null && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return getTarget() == null && super.canContinueToUse();
            }
        });

        // Keeping vanilla targeting so its still finds players.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers()); // hurting one angers the whole pack
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            // The range is normally fixed when the goal is made, but storms change it
            @Override
            protected void findTarget() {
                targetConditions.range(getFollowDistance());
                super.findTarget();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Survivor.class, true)); // players come first
    }

    // Sunlight doesn't burn them
    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    // Monsters normally refuse to spawn in bright places. SmartZombieSpawning decides that instead.
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    // A naturally spawned smart zombie brings a pack with it
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        boolean leader = reason == MobSpawnType.NATURAL && !(groupData instanceof SmartZombieSpawning.PackMember);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, groupData, tag);
        if (leader) {
            SmartZombieSpawning.spawnPack(this, level, difficulty);
        }
        return result;
    }

    // Smart zombies drop the same loot as vanilla zombies
    @Override
    protected ResourceLocation getDefaultLootTable() {
        return EntityType.ZOMBIE.getDefaultLootTable();
    }

    // Runs on the server only, so the client never makes its own (conflicting) decisions
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();

        if (attackCooldown > 0) attackCooldown--;

        if (tickCount % 20 == 0) feelStorm();

        LivingEntity target = getTarget();
        setAggressive(target != null);
        if (target == null) return;

        if (tickCount % DECISION_INTERVAL == 0) {
            updateBehavior(target);
        }

        // Reissue navigation every tick so the zombie keeps moving relative to the target
        applyBehavior(target);
        tryAttack(target);
    }

    // Rad storms make them bolder: they notice players from twice as far and run faster
    private void feelStorm() {
        boolean storm = RadStorm.isRaging(level());
        setModifier(Attributes.FOLLOW_RANGE, STORM_SENSES, storm);
        setModifier(Attributes.MOVEMENT_SPEED, STORM_SPEED, storm);
    }

    private void setModifier(Attribute attribute, AttributeModifier modifier, boolean active) {
        AttributeInstance instance = getAttribute(attribute);
        if (instance == null || instance.hasModifier(modifier) == active) return;
        if (active) instance.addTransientModifier(modifier);
        else instance.removeModifier(modifier);
    }

    // Update the zombie's behavior based on the neural network's prediction
    private void updateBehavior(LivingEntity target) {
        // The network was only trained on players, so just charge anything else (e.g. iron golems)
        if (!(target instanceof Player player)) {
            currentBehavior = ZombieBrainNet.Behavior.CHARGE;
            return;
        }

        double[] features = getFeatures(player);
        currentBehavior = BRAIN.predict(features);
        // Nor do they back off in a storm
        if (currentBehavior == ZombieBrainNet.Behavior.RETREAT && RadStorm.isRaging(level())) {
            currentBehavior = ZombieBrainNet.Behavior.CHARGE;
        }

        NukeMod.LOGGER.debug("[SmartZombie] features={} -> {}", Arrays.toString(features), currentBehavior);
    }

    // What the zombie "sees". Order and scaling must match FightSim.observe() in train_zombie_rl.py
    private double[] getFeatures(Player player) {
        double[] features = new double[ZombieBrainNet.INPUTS];

        // One slot per weapon type: 0 = fist/other, 1 = sword, 2 = bow, 3 = axe/tool
        features[getWeaponCode(player)] = 1;

        Vec3 toZombie = position().subtract(player.position()).multiply(1, 0, 1).normalize();
        Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
        boolean drawingBow = player.isUsingItem() && player.getUseItem().getItem() instanceof ProjectileWeaponItem;

        features[4] = Math.min(this.distanceTo(player) / 16, 1.5);
        features[5] = getHealth() / getMaxHealth();
        features[6] = player.getHealth() / player.getMaxHealth();
        features[7] = player.isSprinting() ? 1 : 0;
        features[8] = player.getAttackStrengthScale(0);      // how charged the player's next hit is
        features[9] = drawingBow ? 1 : 0;
        features[10] = look.dot(toZombie) >= 0 ? 1 : -1;     // is the player facing the zombie?
        features[11] = attackCooldown / (double) ATTACK_INTERVAL;
        return features;
    }

    // Move the zombie according to the current behavior
    private void applyBehavior(LivingEntity target) {
        switch (currentBehavior) {

            case RETREAT -> {
                // Navigate to a point 8 blocks directly behind the zombie (away from the target)
                Vec3 away = position().subtract(target.position()).normalize().scale(8);
                Vec3 retreatTarget = position().add(away);
                getNavigation().moveTo(retreatTarget.x, retreatTarget.y, retreatTarget.z, 1.4);
            }

            case CHARGE -> getNavigation().moveTo(target, 1.4);

            case CIRCLE_STRAFE -> {
                // Weave diagonally towards the target (harder to hit), then circle once close.
                // Must match the strafe move in train_zombie_rl.py
                Vec3 toTarget = target.position().subtract(position()).multiply(1, 0, 1).normalize();
                Vec3 side = new Vec3(-toTarget.z, 0, toTarget.x);
                Vec3 direction = distanceTo(target) > 1.3
                        ? side.scale(0.75).add(toTarget.scale(0.66))
                        : side;
                Vec3 strafeTarget = position().add(direction.scale(4));
                getNavigation().moveTo(strafeTarget.x, strafeTarget.y, strafeTarget.z, 1.4);
            }
        }
    }

    // Hit the target when it is in reach. This replaces the vanilla ZombieAttackGoal,
    // which we skip because it would also take over movement.
    private void tryAttack(LivingEntity target) {
        if (currentBehavior == ZombieBrainNet.Behavior.RETREAT || attackCooldown > 0) return;

        if (isWithinMeleeAttackRange(target) && getSensing().hasLineOfSight(target)) {
            attackCooldown = ATTACK_INTERVAL;
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(target);
        }
    }

    // Simple encoding of player's weapon type for the neural network
    private int getWeaponCode(Player player) {
        Item held = player.getMainHandItem().getItem();

        if (held instanceof SwordItem) return 1;
        if (held instanceof BowItem || held instanceof CrossbowItem) return 2;
        if (held instanceof PickaxeItem || held instanceof AxeItem || held instanceof ShovelItem) return 3;

        return 0; // Other weapons
    }


}
