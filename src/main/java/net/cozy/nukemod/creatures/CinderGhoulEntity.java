package net.cozy.nukemod.creatures;

import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.cozy.nukemod.nn.zombies.SmartZombieSpawning;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;

/** A ghoul that never stopped burning. Fire can't hurt it, but its hits set you alight. */
public class CinderGhoulEntity extends SmartZombieEntity {

    // --- Tune these to taste ---
    private static final int BURN_SECONDS = 4;
    private static final int PACK_MIN = 1; // besides the first
    private static final int PACK_MAX = 3;

    public CinderGhoulEntity(EntityType<? extends CinderGhoulEntity> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SmartZombieEntity.createAttributes().add(Attributes.MAX_HEALTH, 22);
    }

    // Brings others like it, instead of the ghouls that the rest of its kind brings
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        @Nullable SpawnGroupData group, @Nullable CompoundTag tag) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, new SmartZombieSpawning.PackMember(random), tag);
        if (Packs.isLeader(reason, group)) {
            Packs.spawnAround(this, CreatureTypes.CINDER_GHOUL.get(), PACK_MIN + random.nextInt(PACK_MAX - PACK_MIN + 1), level, difficulty);
        }
        return result;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt) target.setSecondsOnFire(BURN_SECONDS);
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide || isInWaterOrRain()) return;
        if (random.nextFloat() < 0.4f) level().addParticle(ParticleTypes.SMOKE, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.03, 0);
        if (random.nextFloat() < 0.12f) level().addParticle(ParticleTypes.SMALL_FLAME, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0, 0.01, 0);
    }

    @Override
    public boolean isSensitiveToWater() {
        return false; // the rain put it out long ago, and it lit again
    }

    @Override
    protected ResourceLocation getDefaultLootTable() {
        return getType().getDefaultLootTable();
    }
}
