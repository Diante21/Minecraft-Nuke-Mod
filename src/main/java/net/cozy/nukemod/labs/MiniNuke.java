package net.cozy.nukemod.labs;

import net.cozy.nukemod.creatures.CraneEntity;
import net.cozy.nukemod.radiation.RadiationItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

/** A bomb from the Hammerfall launcher, on its way. */
public class MiniNuke extends ThrowableItemProjectile {

    // --- Tune these to taste ---
    private static final float POWER = 4;             // TNT has 4 too
    private static final float CRANES_POWER = 2.5f;   // when Silas Crane throws it, and then it breaks no blocks
    private static final boolean BREAKS_BLOCKS = true;
    private static final double FALLOUT_RADIUS = 9;
    private static final int FALLOUT_SECONDS = 8;

    public MiniNuke(EntityType<? extends MiniNuke> type, Level level) {
        super(type, level);
    }

    public MiniNuke(Level level, LivingEntity shooter) {
        super(LabItems.MINI_NUKE_ENTITY.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return LabItems.MINI_NUKE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0, 0);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!(level() instanceof ServerLevel level)) return;
        discard();
        boolean cranes = getOwner() instanceof CraneEntity;
        level.explode(this, getX(), getY(), getZ(), cranes ? CRANES_POWER : POWER, BREAKS_BLOCKS && !cranes ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FALLOUT_RADIUS),
                entity -> entity.distanceToSqr(this) < FALLOUT_RADIUS * FALLOUT_RADIUS)) {
            if (near != getOwner() || near instanceof Player) near.addEffect(new MobEffectInstance(RadiationItems.IRRADIATED.get(), FALLOUT_SECONDS * 20, 1), getOwner());
        }
        cloud(level);
    }

    // A stem with a cap on it
    private void cloud(ServerLevel level) {
        for (int y = 0; y < 8; y++) level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + y * 0.8, getZ(), 6, 0.35, 0.2, 0.35, 0.01);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, getX(), getY() + 7, getZ(), 70, 1.6, 0.7, 1.6, 0.02);
        level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 6.5, getZ(), 50, 1.2, 0.4, 1.2, 0.03);
        level.sendParticles(ParticleTypes.FLASH, getX(), getY() + 1, getZ(), 1, 0, 0, 0, 0);
    }
}
