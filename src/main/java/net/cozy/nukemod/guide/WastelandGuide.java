package net.cozy.nukemod.guide;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * The guide who meets every player and follows them around. Nothing can hurt him: weapons pass right
 * through and creatures ignore him. He is never saved with the world; {@link Guides} brings him back.
 */
public class WastelandGuide extends PathfinderMob {

    // --- Tune these to taste, in blocks ---
    static final double MIN_DISTANCE = 3;             // he is never closer than this
    private static final double COMFORT_DISTANCE = 4.5; // starts to step back
    private static final double FOLLOW_DISTANCE = 8;
    private static final double LOST_DISTANCE = 20;   // catches up at once
    private static final int STUCK_TICKS = 60;

    @Nullable
    private ServerPlayer owner;
    private int behind;

    public WastelandGuide(EntityType<? extends WastelandGuide> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (getNavigation() instanceof GroundPathNavigation ground) ground.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        goalSelector.addGoal(2, new StepBackGoal());
        goalSelector.addGoal(3, new FollowGoal());
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 12, 0.1f));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    void setOwner(ServerPlayer player) {
        owner = player;
    }

    @Nullable
    ServerPlayer getOwner() {
        return owner;
    }

    // ---------------------------------------------------------------- keeping the right distance

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (owner == null) {
            // Summoned, or from an egg
            if (level().getNearestPlayer(this, 64) instanceof ServerPlayer player) Guides.adopt(player, this);
            else discard();
        }
        if (owner == null || isRemoved()) return;
        if (owner.isRemoved() || owner.hasDisconnected() || owner.level() != level()) {
            discard(); // Guides makes a new one where the player is now
            return;
        }

        double distance = distanceTo(owner);
        behind = distance > FOLLOW_DISTANCE + 1 && getNavigation().isDone() ? behind + 1 : 0;
        boolean tooClose = distance < MIN_DISTANCE;
        if ((tooClose || distance > LOST_DISTANCE || behind > STUCK_TICKS) && !moveNextToOwner() && tooClose) {
            discard(); // no room here, so he waits until there is
        }
    }

    private boolean moveNextToOwner() {
        Vec3 spot = findSpot((ServerLevel) level(), owner, this);
        if (spot == null) return false;
        behind = 0;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        fallDistance = 0;
        moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
        return true;
    }

    /** A free place to stand near a player but not too close, in front of them if possible. Null if there is none. */
    @Nullable
    static Vec3 findSpot(ServerLevel level, ServerPlayer player, WastelandGuide guide) {
        Vec3 hidden = null;
        for (int radius = 5; radius <= 8; radius++) {
            for (int i = 0; i < 16; i++) {
                // 0, 1, -1, 2, -2... so that places in front of the player come first
                double angle = Math.toRadians(player.getYRot() + (i % 2 == 0 ? -1 : 1) * (i + 1) / 2 * 22.5);
                int x = net.minecraft.util.Mth.floor(player.getX() - Math.sin(angle) * radius);
                int z = net.minecraft.util.Mth.floor(player.getZ() + Math.cos(angle) * radius);
                for (int dy : new int[]{0, 1, -1, 2, -2, 3, -3, 4, -4}) {
                    BlockPos pos = new BlockPos(x, player.getBlockY() + dy, z);
                    Vec3 spot = Vec3.atBottomCenterOf(pos);
                    if (spot.distanceTo(player.position()) < COMFORT_DISTANCE - 0.5 || !canStand(level, guide, pos, spot)) continue;
                    guide.setPos(spot);
                    if (player.hasLineOfSight(guide)) return spot;
                    if (hidden == null) hidden = spot;
                }
            }
        }
        return hidden;
    }

    private static boolean canStand(ServerLevel level, WastelandGuide guide, BlockPos pos, Vec3 spot) {
        if (!level.isLoaded(pos) || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) return false;
        AABB box = guide.getType().getDimensions().makeBoundingBox(spot);
        return level.noCollision(guide, box) && !level.containsAnyLiquid(box);
    }

    private class StepBackGoal extends Goal {
        StepBackGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return owner != null && distanceTo(owner) < COMFORT_DISTANCE;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!getNavigation().isDone() && tickCount % 10 != 0) return;
            Vec3 away = DefaultRandomPos.getPosAway(WastelandGuide.this, 7, 3, owner.position());
            if (away != null && away.distanceTo(owner.position()) > distanceTo(owner)) {
                getNavigation().moveTo(away.x, away.y, away.z, 1.4);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    private class FollowGoal extends Goal {
        FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return owner != null && distanceTo(owner) > FOLLOW_DISTANCE;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null && distanceTo(owner) > COMFORT_DISTANCE + 1.5 && !getNavigation().isDone();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            follow();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(owner, 10, getMaxHeadXRot());
            if (tickCount % 10 == 0) follow();
        }

        private void follow() {
            getNavigation().moveTo(owner, distanceTo(owner) > 12 ? 1.4 : 1.1);
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    // ---------------------------------------------------------------- nothing can hurt him

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }

    @Override
    public void kill() {
    }

    @Override
    protected void onBelowWorld() {
        if (owner == null || !moveNextToOwner()) discard();
    }

    // Weapons, arrows and crosshairs go straight through. Talking to him works in GuideClient
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return false;
    }

    @Override
    public boolean ignoreExplosion() {
        return true;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed(Player player) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean shouldShowName() {
        return true;
    }
}
