// A custom zombie entity that uses a neural network to decide whether to charge, retreat, or circle strafe around the player.

package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.entities.ModEntities;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SmartZombieEntity extends Zombie {

    private static final ZombieBrainNet BRAIN = new ZombieBrainNet();
    private ZombieBrainNet.Behavior currentBehavior = ZombieBrainNet.Behavior.CHARGE;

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

        // Keeping vanilla targeting so its still finds players.
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();

        if (tickCount % 20 == 0) {
            NukeMod.LOGGER.info("[SmartZombie] tick={} pos={}/{}/{}", tickCount,
                    (int)getX(), (int)getY(), (int)getZ());
            updateBehavior();
        }

        // Reissue navigation every tick so the zombie keeps moving toward the target
        applyBehavior();
    }

    // Update the zombie's behavior based on the neural network's prediction
    private void updateBehavior() {
        Player player = level().getNearestPlayer(this, 20);
        if (player == null) {
            NukeMod.LOGGER.info("[SmartZombie] no player within 20 blocks");
            return;
        }

        // Build input vectors for the neural network
        double weapon = getWeaponCode(player);
        double distance = this.distanceTo(player);
        double zombieHp = getHealth();
        double plaayerHp = player.getHealth();
        double playerSprinting = player.isSprinting() ? 1 : 0;

        ZombieBrainNet.Behavior predicted = BRAIN.predict(weapon, distance, zombieHp, plaayerHp, playerSprinting);

        NukeMod.LOGGER.info("[SmartZombie] weapon={} dist={} zHP={} pHP={} sprint={} -> {}",
                weapon, String.format("%.1f", distance), zombieHp, plaayerHp, playerSprinting, predicted);

        currentBehavior = predicted;
    }

    private void applyBehavior() {
        Player player = level().getNearestPlayer(this, 20);
        if (player == null) return;

        switch (currentBehavior) {

            case RETREAT -> {
                // Navigate to a point 8 blocks directly behind the zombie (away from player)
                Vec3 away = position().subtract(player.position()).normalize().scale(8);
                Vec3 retreatTarget = position().add(away);
                getNavigation().moveTo(retreatTarget.x, retreatTarget.y, retreatTarget.z, 1.4);
            }

            case CHARGE -> getNavigation().moveTo(player, 1.4);

            case CIRCLE_STRAFE -> {
                // Navigate to a point perpendicular to the player, maintaining distance
                Vec3 toPlayer = player.position().subtract(position());
                Vec3 strafe = new Vec3(-toPlayer.z, 0, toPlayer.x).normalize().scale(4);
                Vec3 strafeTarget = position().add(strafe);
                getNavigation().moveTo(strafeTarget.x, strafeTarget.y, strafeTarget.z, 1.0);
            }
        }
    }

    // Simple encoding of player's weapon type for the neural network
    private double getWeaponCode(Player player) {
        Item held = player.getMainHandItem().getItem();

        if (held instanceof SwordItem) return 1;
        if (held instanceof BowItem || held instanceof CrossbowItem) return 2;
        if (held instanceof PickaxeItem || held instanceof AxeItem || held instanceof ShovelItem) return 3;

        return 0; // Other weapons
    }


}
