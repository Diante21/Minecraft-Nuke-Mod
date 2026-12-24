package net.cozy.nukemod.creatures;

import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.settlers.Survivor;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/**
 * Huge, green and hostile to everyone. Squads of 3 to 5 roam the surface with axes and bows, and
 * sometimes one of them carries a bomb.
 */
public class SuperMutantEntity extends Monster implements RangedAttackMob {

    // --- Tune these to taste ---
    private static final int SQUAD_MIN = 2; // besides the first
    private static final int SQUAD_MAX = 4;
    private static final float BOW_CHANCE = 0.4f;
    private static final float BOMBER_CHANCE = 0.35f;   // for a squad to have one
    private static final int SQUAD_SPACING = 72;        // blocks kept free of other mutants
    private static final int SETTLEMENT_DISTANCE = 64;  // and of survivors
    private static final double ARROW_DAMAGE = 1;       // on top of a raider's

    private final RangedBowAttackGoal<SuperMutantEntity> bowGoal = new RangedBowAttackGoal<>(this, 1.0, 40, 18);
    private final MeleeAttackGoal meleeGoal = new MeleeAttackGoal(this, 1.2, true);

    public SuperMutantEntity(EntityType<? extends SuperMutantEntity> type, Level level) {
        super(type, level);
        xpReward = 15;
        setMaxUpStep(1);
        reassessWeaponGoal();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 44)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 3)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.ARMOR, 4)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SuperMutantEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Survivor.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WastelandRaider.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, SmartZombieEntity.class, true));
    }

    /** Whether it fights with what it holds. The bomber doesn't. */
    protected boolean isArmed() {
        return true;
    }

    // The bow or melee attack, depending on what it holds
    private void reassessWeaponGoal() {
        if (level() == null || level().isClientSide || bowGoal == null || !isArmed()) return;
        goalSelector.removeGoal(bowGoal);
        goalSelector.removeGoal(meleeGoal);
        goalSelector.addGoal(4, getMainHandItem().getItem() instanceof BowItem ? bowGoal : meleeGoal);
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {
        super.setItemSlot(slot, stack);
        reassessWeaponGoal();
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        reassessWeaponGoal();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        boolean leader = Packs.isLeader(reason, group);
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, group, tag);
        equip(level.getRandom());
        if (leader) bringSquad(level, difficulty);
        return result;
    }

    protected void equip(RandomSource random) {
        setItemSlot(EquipmentSlot.MAINHAND, random.nextFloat() < BOW_CHANCE ? new ItemStack(Items.BOW)
                : new ItemStack(random.nextBoolean() ? WastelandMaterials.SCRAP_AXE.get() : WastelandMaterials.SCRAP_MACHETE.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0.05f);
    }

    protected void bringSquad(ServerLevelAccessor level, DifficultyInstance difficulty) {
        Packs.spawnAround(this, CreatureTypes.SUPER_MUTANT.get(), Mth.nextInt(random, SQUAD_MIN, SQUAD_MAX), level, difficulty);
        if (random.nextFloat() < BOMBER_CHANCE) Packs.spawnAround(this, CreatureTypes.MUTANT_BOMBER.get(), 1, level, difficulty);
    }

    @Override
    protected void populateDefaultEquipmentSlots(RandomSource random, DifficultyInstance difficulty) {
        // Done in equip instead
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        WastelandRaider.shootArrow(this, target, power, ARROW_DAMAGE);
    }

    @Override
    public boolean canFireProjectileWeapon(ProjectileWeaponItem weapon) {
        return weapon instanceof BowItem;
    }

    /** Out in the open, by day too, but not on a settlement's doorstep. */
    static <T extends SuperMutantEntity> boolean canSpawn(EntityType<T> type, ServerLevelAccessor level, MobSpawnType reason,
                                                          BlockPos pos, RandomSource random) {
        return RegionSpawning.canSpawn(SuperMutantEntity.class, SQUAD_SPACING, type, level, reason, pos, random)
                && (reason != MobSpawnType.NATURAL || Packs.isSpaceFree(level, Survivor.class, pos, SETTLEMENT_DISTANCE));
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0; // light doesn't bother it
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VINDICATOR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.5f + random.nextFloat() * 0.15f;
    }
}
