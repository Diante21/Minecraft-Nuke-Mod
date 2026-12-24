package net.cozy.nukemod.creatures;

import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/**
 * Wasteland raiders: gangs of 3 to 5 that hang around ruined cities, even by day. Most carry bows;
 * a few charge in with an axe. They attack players, and fight ghouls and other wildlife too.
 */
public class WastelandRaider extends Monster implements RangedAttackMob {

    // --- Tune these to taste ---
    private static final int GANG_MIN = 3;
    private static final int GANG_MAX = 5;
    private static final float AXE_CHANCE = 0.25f;
    private static final int GANG_SPACING = 40;  // blocks kept free of other raiders
    private static final int DAY_RARITY = 3;     // 1 in N daytime attempts is allowed
    public static final int VARIANTS = 3;        // outfits, see textures/entity/raider_*.png

    private static final EntityDataAccessor<Integer> VARIANT =
            SynchedEntityData.defineId(WastelandRaider.class, EntityDataSerializers.INT);

    private final RangedBowAttackGoal<WastelandRaider> bowGoal = new RangedBowAttackGoal<>(this, 1.0, 20, 18);
    private final MeleeAttackGoal meleeGoal = new MeleeAttackGoal(this, 1.2, false);

    public WastelandRaider(EntityType<? extends WastelandRaider> type, Level level) {
        super(type, level);
        xpReward = 8;
        reassessWeaponGoal();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(VARIANT, 0);
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new OpenDoorGoal(this, false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, WastelandRaider.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Survivor.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SmartZombieEntity.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, MutantHoundEntity.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SuperMutantEntity.class, true));
    }

    // The bow or melee attack, depending on what it holds
    private void reassessWeaponGoal() {
        if (level() == null || level().isClientSide) return;
        goalSelector.removeGoal(bowGoal);
        goalSelector.removeGoal(meleeGoal);
        if (getMainHandItem().getItem() instanceof BowItem) {
            bowGoal.setMinAttackInterval(level().getDifficulty() == Difficulty.HARD ? 20 : 35);
            goalSelector.addGoal(4, bowGoal);
        } else {
            goalSelector.addGoal(4, meleeGoal);
        }
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        super.setItemSlot(slot, stack);
        if (!level().isClientSide) reassessWeaponGoal();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(VARIANT, tag.getInt("Variant"));
        reassessWeaponGoal();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", getVariant());
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData data, @Nullable CompoundTag tag) {
        boolean leader = Packs.isLeader(reason, data);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
        RandomSource random = level.getRandom();
        entityData.set(VARIANT, random.nextInt(VARIANTS));
        equip(random);
        if (leader) {
            Packs.spawnAround(this, CreatureTypes.RAIDER.get(), GANG_MIN - 1 + random.nextInt(GANG_MAX - GANG_MIN + 1),
                    level, difficulty);
        }
        return result;
    }

    private void equip(RandomSource random) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(random.nextFloat() < AXE_CHANCE ? Items.IRON_AXE : Items.BOW));
        if (random.nextFloat() < 0.6f) {
            ItemStack jacket = new ItemStack(Items.LEATHER_CHESTPLATE);
            ((DyeableLeatherItem) Items.LEATHER_CHESTPLATE).setColor(jacket, new int[]{0x3B2A1E, 0x1E1E1E, 0x4A4A2A}[random.nextInt(3)]);
            setItemSlot(EquipmentSlot.CHEST, jacket);
        }
        if (random.nextFloat() < 0.2f) setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        for (EquipmentSlot slot : EquipmentSlot.values()) setDropChance(slot, 0.04f);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        // Done in equip instead
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        shootArrow(this, target, power, 0);
    }

    /** Shoots what the shooter's bow holds, with more damage than usual if asked. */
    static void shootArrow(Monster shooter, LivingEntity target, float power, double extraDamage) {
        ItemStack bow = shooter.getMainHandItem();
        AbstractArrow arrow = ProjectileUtil.getMobArrow(shooter, shooter.getProjectile(bow), power);
        if (bow.getItem() instanceof BowItem bowItem) arrow = bowItem.customArrow(arrow);
        arrow.setBaseDamage(arrow.getBaseDamage() + extraDamage);
        double dx = target.getX() - shooter.getX();
        double dy = target.getY(1 / 3.0) - arrow.getY();
        double dz = target.getZ() - shooter.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + distance * 0.2, dz, 1.6f, 14 - shooter.level().getDifficulty().getId() * 4);
        shooter.playSound(SoundEvents.SKELETON_SHOOT, 1.0f, 1.0f / (shooter.getRandom().nextFloat() * 0.4f + 0.8f));
        shooter.level().addFreshEntity(arrow);
    }

    @Override
    public boolean canFireProjectileWeapon(net.minecraft.world.item.ProjectileWeaponItem weapon) {
        return weapon instanceof BowItem;
    }

    /** Only listed in city spawns. By day too, but rarely, and gangs keep their distance. */
    public static boolean canSpawn(EntityType<WastelandRaider> type, ServerLevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !checkMobSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        if (reason != MobSpawnType.NATURAL) return true;
        if (level.getBrightness(LightLayer.BLOCK, pos) > 0) return false;
        if (!isDarkEnoughToSpawn(level, pos, random) && random.nextInt(DAY_RARITY) != 0) return false;
        return Packs.isSpaceFree(level, WastelandRaider.class, pos, GANG_SPACING);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }
}
