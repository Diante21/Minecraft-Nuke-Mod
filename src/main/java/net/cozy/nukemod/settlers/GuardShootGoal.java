package net.cozy.nukemod.settlers;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumSet;

/** Shoots at the target from the post. Guards on the ground go looking for a target that is out of sight. */
class GuardShootGoal extends Goal {

    // --- Tune these to taste ---
    private static final int INTERVAL = 30; // ticks between shots
    private static final int DRAW_TICKS = 18;
    private static final double RANGE = 32;
    private static final double DAMAGE = 3.5;
    private static final double PATROL_RANGE = 40;

    private final Survivor guard;
    private int cooldown;

    GuardShootGoal(Survivor guard) {
        this.guard = guard;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = guard.getTarget();
        return target != null && target.isAlive() && guard.distanceToSqr(target) < RANGE * RANGE;
    }

    @Override
    public void start() {
        guard.getNavigation().stop();
        guard.setAggressive(true);
        cooldown = INTERVAL / 2;
    }

    @Override
    public void stop() {
        guard.setAggressive(false);
        guard.stopUsingItem();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = guard.getTarget();
        if (target == null) return;
        guard.getLookControl().setLookAt(target, 30, 60);
        if (!guard.getSensing().hasLineOfSight(target)) {
            guard.stopUsingItem();
            cooldown = Math.max(cooldown, DRAW_TICKS);
            if (guard.patrols() && guard.tickCount % 10 == 0 && target.blockPosition().closerThan(guard.getRestrictCenter(), PATROL_RANGE)) {
                guard.getNavigation().moveTo(target, 0.7);
            }
            return;
        }
        guard.getNavigation().stop();
        cooldown--;
        if (cooldown <= DRAW_TICKS && !guard.isUsingItem()) {
            guard.startUsingItem(ProjectileUtil.getWeaponHoldingHand(guard, item -> item == Items.BOW));
        }
        if (cooldown > 0) return;
        guard.stopUsingItem();
        shoot(target);
        cooldown = INTERVAL;
    }

    private void shoot(LivingEntity target) {
        AbstractArrow arrow = ProjectileUtil.getMobArrow(guard, new ItemStack(Items.ARROW), 1);
        arrow.setBaseDamage(DAMAGE);
        double dx = target.getX() - guard.getX();
        double dy = target.getY(1 / 3.0) - arrow.getY();
        double dz = target.getZ() - guard.getZ();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.12, dz, 2, 2);
        guard.playSound(SoundEvents.ARROW_SHOOT, 1, 1 / (guard.getRandom().nextFloat() * 0.4f + 0.8f));
        guard.level().addFreshEntity(arrow);
    }
}
