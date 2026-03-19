package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.item.UraniumItems;
import net.minecraft.world.entity.EntityType;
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

    @Override
    public void tick(){
        super.tick();

        if (tickCount % 20 == 0) { // Update behavior every second (20 ticks)
           updateBehavior();
        }

        applyBehavior();
    }


    // Update the zombie's behavior based on the neural network's prediction
    private void updateBehavior() {
        Player player = level().getNearestPlayer(this, 20);
        if (player == null) return;

        // Build input vectors for the neural network
        double weapon = getWeaponCode(player);
        double distance = this.distanceTo(player);
        double zombieHp = getHealth();
        double plaayerHp = player.getHealth();
        double playerSprinting = player.isSprinting() ? 1 : 0;

        currentBehavior = BRAIN.predict(weapon, distance, zombieHp, plaayerHp, playerSprinting);
    }

    private void applyBehavior() {
        Player player = level().getNearestPlayer(this, 20);
        if (player == null) return;

        switch (currentBehavior) {

            case RETREAT -> {
                // Move directly away from the player
                Vec3 away = position().subtract(player.position()).normalize();
                setDeltaMovement(away.x * 0.3, getDeltaMovement().y, away.z * 0.3);
            }

            case CHARGE -> {
                // Sprint straight at the player
                getNavigation().moveTo(player, 1.4);
            }

            case CIRCLE_STRAFE -> {
                // Orbit around the player at current distance
                Vec3 toPlayer = player.position().subtract(position());
                Vec3 strafe   = new Vec3(-toPlayer.z, 0, toPlayer.x).normalize();
                setDeltaMovement(strafe.x * 0.25, getDeltaMovement().y, strafe.z * 0.25);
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
