package net.cozy.nukemod.wasteland.plants;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Spreads like other mushrooms, but in any light. Bone meal can turn it into a giant one. */
public class GlowingMushroomBlock extends MushroomBlock {

    public GlowingMushroomBlock(Properties properties) {
        super(properties, ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(NukeMod.MOD_ID, "giant_glowing_mushroom")));
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return mayPlaceOn(level.getBlockState(pos.below()), level, pos.below());
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) != 0) return;
        level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.5,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.5, 0);
    }
}
