package net.cozy.nukemod.labs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** Korvath's prototype: throws small atomic bombs. Better not at your own feet. */
public class HammerfallLauncher extends GunItem {

    // --- Tune these to taste ---
    private static final int COOLDOWN = 50; // ticks between shots
    private static final float SPEED = 1.7f;

    HammerfallLauncher() {
        super(LabItems.MINI_NUKE, COOLDOWN);
    }

    @Override
    void fire(ServerLevel level, Player player) {
        MiniNuke bomb = new MiniNuke(level, player);
        bomb.shootFromRotation(player, player.getXRot(), player.getYRot(), -3, SPEED, 0.5f);
        level.addFreshEntity(bomb);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.2f, 0.5f);
        level.playSound(null, player.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1, 0.6f);
    }
}
