package net.cozy.nukemod.block.custom;

import net.cozy.nukemod.sounds.ModSounds;
import net.cozy.nukemod.textures.NukeModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Consumer;

public class RadioactiveBlock extends Block {

    public RadioactiveBlock(Properties properties) {
        super(properties);
    }

    private static final int RADIATION_DAMAGE = 1; // Amount of damage to apply to entities stepping on the block
    private static final int RADIATION_RADIUS = 5; // Radius around the block where radiation affects entities
    private static final int RADIATION_INTERVAL = 40; // Ticks between radiation damage applications (20 ticks = 1 second)


    @Override
    public void stepOn(Level pLevel, BlockPos pPos, BlockState pState, Entity pEntity) {
        // Keep this for future radiation/effects.
        // Sound is handled client-side in animateTick only.
    }

    @Override
    public InteractionResult useWithoutItem(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand p_60507_, BlockHitResult pHitResult) {
        // Keep this for future right-click behavior.
        // Sound is handled client-side in animateTick only.
        return InteractionResult.SUCCESS;
    }



    @Override
    public void animateTick(BlockState pState, Level pLevel, BlockPos pPos, RandomSource pRandom) {
        // animateTick is client-side, but we'll be explicit.
        if (!pLevel.isClientSide()) {
            return;
        }

        // Particles
        if (pRandom.nextFloat() < 0.1f) { // 10% chance to emit a radiation particle each tick
            double x = pPos.getX() + 0.5 + (pRandom.nextDouble() - 0.5);
            double y = pPos.getY() + 1.0;
            double z = pPos.getZ() + 0.5 + (pRandom.nextDouble() - 0.5);
            pLevel.addParticle(NukeModParticles.RADIATION.get(), x, y, z, 0.0, 0.02, 0.0);
        }

        // Ambient sound (client-only)
        // Throttle with a random chance so it doesn't spam every tick.
        if (pRandom.nextFloat() < 0.02f) { // ~2% chance per tick per loaded block
            pLevel.playLocalSound(
                    pPos.getX() + 0.5,
                    pPos.getY() + 0.5,
                    pPos.getZ() + 0.5,
                     ModSounds.GEIGER_TICK.get(),
                     SoundSource.BLOCKS,
                    0.6f,
                    0.9f + (pRandom.nextFloat() * 0.2f),
                    false
            );
        }

        super.animateTick(pState, pLevel, pPos, pRandom);
    }


    

}
