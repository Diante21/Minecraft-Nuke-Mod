package net.cozy.nukemod.creatures.animals;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Swaps farm animals for mutant ones as the world spawns them: in the wild, in villages and in ruins.
 * Animals that are bred, hatched, summoned, or placed with a spawn egg are left alone.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class AnimalMutation {

    private static final int HERD_AREA = 5; // whether a herd is normal is decided per area of 2^N blocks
    private static final String SPARED = NukeMod.MOD_ID + ":spared";

    private AnimalMutation() {
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)
                || !(event.getEntity() instanceof Animal animal)) return;
        EntityType<? extends Animal> mutant = mutantOf(animal.getType());
        if (mutant == null || !isWild(animal.getSpawnType()) || animal.getPersistentData().getBoolean(SPARED)) return;

        if (isSpared(level, animal)) {
            // Remembered, so it doesn't mutate if it later goes through a portal
            animal.getPersistentData().putBoolean(SPARED, true);
            return;
        }
        Animal replacement = mutant.create(level);
        if (replacement == null) return;
        // The chunk may still be loading here, so nothing below may look at blocks
        replacement.copyPosition(animal);
        replacement.setYHeadRot(animal.getYHeadRot());
        replacement.setYBodyRot(animal.getYRot());
        replacement.setAge(animal.getAge());
        if (animal.isPersistenceRequired()) replacement.setPersistenceRequired();
        if (replacement instanceof MutantSheep sheep) sheep.setColor(MutantSheep.randomWool(sheep.getRandom()));
        event.setCanceled(true);
        level.addFreshEntity(replacement);
    }

    private static EntityType<? extends Animal> mutantOf(EntityType<?> type) {
        if (type == EntityType.COW) return MutantAnimals.COW.get();
        if (type == EntityType.SHEEP) return MutantAnimals.SHEEP.get();
        if (type == EntityType.PIG) return MutantAnimals.PIG.get();
        if (type == EntityType.CHICKEN) return MutantAnimals.CHICKEN.get();
        return null;
    }

    private static boolean isWild(MobSpawnType reason) {
        return reason == MobSpawnType.NATURAL || reason == MobSpawnType.CHUNK_GENERATION || reason == MobSpawnType.STRUCTURE;
    }

    // Decided by area rather than per animal, so the normal ones are found as a herd that can breed
    private static boolean isSpared(ServerLevel level, Animal animal) {
        BlockPos pos = animal.blockPosition();
        long area = BlockPos.asLong(pos.getX() >> HERD_AREA, 0, pos.getZ() >> HERD_AREA);
        long seed = level.getSeed() ^ area * 0x9E3779B97F4A7C15L ^ EntityType.getKey(animal.getType()).hashCode() * 0xC2B2AE3D27D4EB4FL;
        return RandomSource.create(seed).nextDouble() < Config.normalAnimalChance;
    }
}
