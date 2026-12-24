package net.cozy.nukemod.block.custom;

import net.cozy.nukemod.sounds.ModSounds;
import net.cozy.nukemod.textures.NukeModParticles;
import net.cozy.nukemod.util.RadiationHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class RadioactiveBlock extends Block {

    public RadioactiveBlock(Properties properties) {
        super(properties);
    }

    private static final int RADIATION_RADIUS = 5;
    private static final int RADIATION_INTERVAL = 40; // ticks

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        super.stepOn(level, pos, state, entity);

        // Effects should be applied server-side only.
        if (level.isClientSide()) {
            return;
        }

        // Players near this block take in rads through net.cozy.nukemod.radiation.Radiation.
        // Other mobs still get mild sickness from standing on it.
        if (entity instanceof Player) {
            return;
        }
        RadiationHelper.irradiateFromBlock(
                level,
                pos,
                entity,
                RADIATION_INTERVAL,
                RADIATION_RADIUS,
                0,  // nausea seconds (0 to disable)
                5,  // weakness seconds
                5   // hunger seconds
        );
    }

    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, InteractionHand interactionHand, BlockHitResult hitResult) {
        // Keep this for future right-click behavior.
        // Sound is handled client-side in animateTick only.
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // animateTick is client-side, but we'll be explicit.
        if (!level.isClientSide()) {
            return;
        }

        // Particles
        if (random.nextFloat() < 0.1f) { // 10% chance to emit a radiation particle each tick
            double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5);
            double y = pos.getY() + 1.0;
            double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5);
            level.addParticle(NukeModParticles.RADIATION.get(), x, y, z, 0.0, 0.02, 0.0);
        }

        // Ambient sound (client-only)
        // Throttle with a random chance so it doesn't spam every tick.
        if (random.nextFloat() < 0.02f) { // ~2% chance per tick per loaded block
            level.playLocalSound(
                    pos.getX() + 0.5,
                    pos.getY() + 0.5,
                    pos.getZ() + 0.5,
                    ModSounds.GEIGER_TICK.get(),
                    SoundSource.BLOCKS,
                    0.35f,
                    0.9f + (random.nextFloat() * 0.2f),
                    false
            );
        }

        super.animateTick(state, level, pos, random);
    }
}
