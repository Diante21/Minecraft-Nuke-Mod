package net.cozy.nukemod.creatures;

import net.cozy.nukemod.labs.ArcRifle;
import net.cozy.nukemod.labs.MiniNuke;
import net.cozy.nukemod.labs.Nation;
import net.cozy.nukemod.launch.LaunchConsoleBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Silas Crane sold shelters to both countries, then started their war to fill them. Now he wants to rule what
 * is left, from inside a golden suit of armor. The fight has three parts: he shoots, throws small bombs and
 * stomps; then he hides behind a shield until his guards are gone; and at last he gets fast and angry.
 */
public class CraneEntity extends Monster {

    // --- Tune these to taste ---
    private static final double HEALTH = 400;
    private static final float MOST_DAMAGE = 40;          // that a single hit can do to him
    private static final float SHOT_DAMAGE = 5;
    private static final float ACCURACY = 0.5f;
    private static final int BURST = 5;                   // shots in a row
    private static final int BURST_PAUSE = 45;            // ticks from one burst to the next
    private static final float STOMP_DAMAGE = 12;
    private static final double STOMP_RANGE = 5;
    private static final int[] SPECIAL_PAUSE = {120, 90, 60}; // ticks between bombs or stomps, for each part of the fight
    private static final int WARNING = 18;                // ticks from winding up to the bomb or stomp
    private static final int GUARDS = 3;
    private static final float SHIELD = 0.15f;            // how much of the damage gets through it
    private static final int SHIELD_SECONDS = 60;         // at the longest
    private static final double HOME_RANGE = 26;
    private static final int GIVE_UP = 200;               // ticks without an enemy before he starts to heal

    private static final String GUARD_TAG = "CraneGuard";

    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);
    private BlockPos home = BlockPos.ZERO;
    private int part;        // of the fight, from 0
    private int shield;      // ticks left
    private int burst;       // shots left
    private int special = SPECIAL_PAUSE[0];
    private boolean stomping;
    private int idle;

    public CraneEntity(EntityType<? extends CraneEntity> type, Level level) {
        super(type, level);
        xpReward = 500;
        setMaxUpStep(1);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.ARMOR, 10)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 40);
    }

    /** He comes to see who is at his desk. */
    public static void arrive(ServerLevel level, BlockPos pos) {
        CraneEntity crane = CreatureTypes.CRANE.get().create(level);
        if (crane == null) return;
        crane.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        crane.home = pos;
        level.addFreshEntity(crane);
        level.sendParticles(ParticleTypes.CLOUD, crane.getX(), crane.getY() + 1, crane.getZ(), 60, 0.6, 1, 0.6, 0.05);
        crane.playSound(SoundEvents.WITHER_SPAWN, 1, 1.3f);
        crane.say("arrive");
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new FightGoal());
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, false));
    }

    // ---------------------------------------------------------------- the fight

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (home.equals(BlockPos.ZERO)) home = blockPosition(); // from a spawn egg
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(shield > 0 ? BossEvent.BossBarColor.WHITE : part == 2 ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.YELLOW);

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) {
            rest();
            return;
        }
        idle = 0;
        stayHome(target);
        updateShield(level);
        if (burst > 0 && tickCount % 4 == 0) shoot(level, target);

        special--;
        if (special == WARNING) {
            stomping = distanceTo(target) < STOMP_RANGE;
            playSound(stomping ? SoundEvents.IRON_GOLEM_REPAIR : SoundEvents.CROSSBOW_LOADING_START, 1.5f, 0.6f);
        }
        if (special <= WARNING) level.sendParticles(Nation.CRANEWELL.dust(1.4f), getX(), getY() + (stomping ? 0.3 : 2.6), getZ(), 6, 0.6, 0.1, 0.6, 0);
        if (special <= 0) {
            if (stomping) stomp(level);
            else throwBombs(level, target);
            special = SPECIAL_PAUSE[part];
        }
    }

    private void rest() {
        burst = 0;
        if (++idle < GIVE_UP) return;
        if (idle % 20 == 0) heal(5);
        if (idle % 40 == 0 && blockPosition().distSqr(home) > 9) getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 1);
    }

    // Whoever lures him down the stairs finds that he has his own way back
    private void stayHome(LivingEntity target) {
        if (getY() > home.getY() - 3 && blockPosition().closerThan(home, HOME_RANGE)) return;
        teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        getNavigation().stop();
        playSound(SoundEvents.PISTON_EXTEND, 1.5f, 0.5f);
        if (target.getY() < home.getY() - 3) setTarget(null);
    }

    // Keeps walking around his enemy, now closer and now farther away, and fires as he goes
    private class FightGoal extends Goal {
        private int pause = BURST_PAUSE / 2;

        FightGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive();
        }

        @Override
        public void start() {
            setAggressive(true);
        }

        @Override
        public void stop() {
            setAggressive(false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            if (getNavigation().isDone() || tickCount % 60 == 0) {
                double angle = Math.atan2(getZ() - target.getZ(), getX() - target.getX()) + (random.nextDouble() - 0.5) * 2.4;
                double away = hasLineOfSight(target) ? 3 + random.nextInt(7) : 1;
                getNavigation().moveTo(target.getX() + Math.cos(angle) * away, target.getY(), target.getZ() + Math.sin(angle) * away, 1);
            }
            if (--pause > 0 || !hasLineOfSight(target)) return;
            pause = BURST_PAUSE;
            burst = part == 2 ? BURST + 3 : BURST;
        }
    }

    private void shoot(ServerLevel level, LivingEntity target) {
        burst--;
        if (!hasLineOfSight(target)) return;
        Vec3 forward = Vec3.directionFromRotation(0, yHeadRot);
        Vec3 muzzle = position().add(forward.scale(1.2)).add(forward.cross(new Vec3(0, 1, 0)).scale(0.8)).add(0, 1.5, 0);
        Vec3 aim = target.getBoundingBox().getCenter();
        boolean hits = random.nextFloat() < ACCURACY;
        if (!hits) aim = aim.add(random.nextGaussian(), 0.5 + random.nextFloat(), random.nextGaussian());
        ArcRifle.draw(level, muzzle, aim, Nation.CRANEWELL.dust(0.8f), 0);
        playSound(SoundEvents.FIREWORK_ROCKET_BLAST, 1.2f, 1.2f);
        if (hits) target.hurt(damageSources().mobAttack(this), SHOT_DAMAGE);
    }

    // They fall where the target is now, so it helps to keep moving
    private void throwBombs(ServerLevel level, LivingEntity target) {
        int bombs = part == 0 ? 1 : part + 1;
        for (int i = 0; i < bombs; i++) {
            MiniNuke bomb = new MiniNuke(level, this);
            double dx = target.getX() - getX(), dz = target.getZ() - getZ(), flat = Math.hypot(dx, dz);
            bomb.setPos(getX(), getY() + 2.9, getZ());
            bomb.shoot(dx, target.getY() + 0.5 - bomb.getY() + flat * 0.25, dz, 0.95f, 2 + i * 5);
            level.addFreshEntity(bomb);
        }
        playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.5f, 0.5f);
    }

    private void stomp(ServerLevel level) {
        for (int i = 0; i < 48; i++) {
            double angle = i * Mth.TWO_PI / 48;
            for (double r = 1.5; r <= STOMP_RANGE; r += 1.2) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, getX() + Math.cos(angle) * r, getY() + 0.1, getZ() + Math.sin(angle) * r, 1, 0, 0.05, 0, 0.01);
            }
        }
        playSound(SoundEvents.GENERIC_EXPLODE, 1.2f, 0.7f);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STOMP_RANGE, 1, STOMP_RANGE), this::isEnemy)) {
            if (distanceTo(near) > STOMP_RANGE) continue;
            near.hurt(damageSources().mobAttack(this), STOMP_DAMAGE);
            near.push((near.getX() - getX()) * 0.25, 0.55, (near.getZ() - getZ()) * 0.25);
            near.hurtMarked = true;
        }
    }

    private boolean isEnemy(LivingEntity entity) {
        return entity != this && !entity.getTags().contains(GUARD_TAG);
    }

    private void updateShield(ServerLevel level) {
        if (shield <= 0) return;
        shield--;
        if (shield % 10 == 0 && level.getEntitiesOfClass(SentryBotEntity.class, getBoundingBox().inflate(48), CraneEntity::isGuard).isEmpty()) shield = 0;
        if (shield == 0) {
            playSound(SoundEvents.GLASS_BREAK, 2, 0.6f);
            say("shield_down");
            return;
        }
        double angle = tickCount * 0.35;
        for (int i = 0; i < 3; i++) {
            level.sendParticles(ParticleTypes.END_ROD, getX() + Math.cos(angle + i * 2.1) * 1.4, getY() + 0.3 + tickCount % 25 * 0.1, getZ() + Math.sin(angle + i * 2.1) * 1.4, 1, 0, 0, 0, 0);
        }
    }

    private static boolean isGuard(SentryBotEntity bot) {
        return bot.isAlive() && bot.getTags().contains(GUARD_TAG);
    }

    private void callGuards(ServerLevel level) {
        for (int i = 0; i < GUARDS; i++) {
            SentryBotEntity bot = CreatureTypes.SENTRY_BOT.get().create(level);
            if (bot == null) return;
            bot.setNation(Nation.CRANEWELL);
            bot.addTag(GUARD_TAG);
            for (int attempt = 0; attempt < 30; attempt++) {
                bot.moveTo(getX() + random.nextInt(15) - 7, getY(), getZ() + random.nextInt(15) - 7, getYRot(), 0);
                if (level.noCollision(bot) && !level.getBlockState(bot.blockPosition().below()).isAir() && hasLineOfSight(bot)) break;
                bot.moveTo(getX(), getY(), getZ(), getYRot(), 0); // beside him, if there is no room
            }
            bot.finalizeSpawn(level, level.getCurrentDifficultyAt(bot.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            bot.setTarget(getTarget());
            level.addFreshEntity(bot);
            level.sendParticles(ParticleTypes.CLOUD, bot.getX(), bot.getY() + 1, bot.getZ(), 20, 0.4, 0.6, 0.4, 0.03);
        }
        shield = SHIELD_SECONDS * 20;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (source.getEntity() == this || source.getEntity() instanceof SentryBotEntity) return false;
        if (shield > 0) {
            playSound(SoundEvents.AMETHYST_BLOCK_HIT, 1.5f, 0.6f);
            amount *= SHIELD;
        }
        boolean hurt = super.hurt(source, Math.min(amount, MOST_DAMAGE));
        if (hurt && isAlive() && level() instanceof ServerLevel level && getHealth() < getMaxHealth() * (2 - part) / 3) {
            part++;
            special = 40;
            if (part == 1) callGuards(level);
            applyPart();
            say(part == 1 ? "guards" : "angry");
            playSound(SoundEvents.RAVAGER_ROAR, 1.5f, 1.2f);
        }
        return hurt;
    }

    private void applyPart() {
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(part == 2 ? 0.34 : 0.26);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        if (victim instanceof Player) say("won");
        return super.killedEntity(level, victim);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level) || !isDeadOrDying()) return;
        say("die");
        for (SentryBotEntity bot : level.getEntitiesOfClass(SentryBotEntity.class, getBoundingBox().inflate(48), CraneEntity::isGuard)) bot.kill();
        level.getServer().getPlayerList().broadcastSystemMessage(Component.translatable("message.nukemod.crane_dead").withStyle(ChatFormatting.GOLD), false);
        LaunchConsoleBlock.appear(level, home);
    }

    private void say(String line) {
        if (!(level() instanceof ServerLevel level)) return;
        Component text = Component.translatable("chat.type.text", getDisplayName(), Component.translatable("dialog.nukemod.crane." + line));
        for (ServerPlayer player : level.players()) if (player.distanceTo(this) < 48) player.sendSystemMessage(text);
    }

    // ---------------------------------------------------------------- boss bar and saving

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("Home", NbtUtils.writeBlockPos(home));
        tag.putInt("Part", part);
        tag.putInt("Shield", shield);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = NbtUtils.readBlockPos(tag.getCompound("Home"));
        part = Mth.clamp(tag.getInt("Part"), 0, 2);
        shield = tag.getInt("Shield");
        applyPart();
        bar.setName(getDisplayName());
    }

    // ---------------------------------------------------------------- details

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect().isBeneficial(); // the suit keeps everything else out
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.8f + random.nextFloat() * 0.1f;
    }
}
