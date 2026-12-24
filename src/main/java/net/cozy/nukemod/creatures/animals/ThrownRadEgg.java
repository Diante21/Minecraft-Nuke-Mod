package net.cozy.nukemod.creatures.animals;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** Like a thrown egg, but now and then a mutant chick hatches from it. */
public class ThrownRadEgg extends ThrowableItemProjectile {

    private static final int HATCH_RARITY = 8; // 1 in N eggs hatches, the same as normal eggs

    public ThrownRadEgg(EntityType<? extends ThrownRadEgg> type, Level level) {
        super(type, level);
    }

    public ThrownRadEgg(Level level, LivingEntity thrower) {
        super(MutantAnimals.THROWN_RAD_EGG.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return RadFoods.RAD_EGG.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 0);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide) return;
        if (random.nextInt(HATCH_RARITY) == 0) {
            MutantChicken chick = MutantAnimals.CHICKEN.get().create(level());
            if (chick != null) {
                chick.setAge(-24000);
                chick.moveTo(getX(), getY(), getZ(), getYRot(), 0);
                level().addFreshEntity(chick);
            }
        }
        level().broadcastEntityEvent(this, (byte) 3);
        discard();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id != 3) return;
        for (int i = 0; i < 8; i++) {
            level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                    (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08);
        }
    }
}
