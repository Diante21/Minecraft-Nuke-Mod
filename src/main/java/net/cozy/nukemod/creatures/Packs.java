package net.cozy.nukemod.creatures;

import net.cozy.nukemod.nn.zombies.SmartZombieSpawning;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ForgeEventFactory;

/** Spawns the rest of a group around the first one, and keeps groups from piling up. */
public final class Packs {

    /** Marks a mob that belongs to a group already, so it doesn't bring a group of its own. */
    public static final class Member implements SpawnGroupData {
    }

    private Packs() {
    }

    public static boolean isLeader(MobSpawnType reason, SpawnGroupData data) {
        return (reason == MobSpawnType.NATURAL || reason == MobSpawnType.STRUCTURE)
                && !(data instanceof Member || data instanceof SmartZombieSpawning.PackMember);
    }

    /** True if no other mob of this kind is within the given distance. */
    public static boolean isSpaceFree(ServerLevelAccessor level, Class<? extends Mob> kind, BlockPos pos, int distance) {
        return level.getLevel().getEntitiesOfClass(kind, new AABB(pos).inflate(distance, 16, distance)).isEmpty();
    }

    public static <T extends Mob> void spawnAround(Mob leader, EntityType<T> type, int members,
                                                   ServerLevelAccessor level, DifficultyInstance difficulty) {
        RandomSource random = level.getRandom();
        for (int attempt = 0; attempt < members * 8 && members > 0; attempt++) {
            BlockPos pos = findGround(level, type, leader.blockPosition()
                    .offset(Mth.nextInt(random, -5, 5), 0, Mth.nextInt(random, -5, 5)));
            if (pos == null) continue;

            T member = type.create(level.getLevel());
            if (member == null) return;
            member.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (!level.noCollision(member)) continue;

            ForgeEventFactory.onFinalizeSpawn(member, level, difficulty, MobSpawnType.NATURAL, new Member(), null);
            level.addFreshEntityWithPassengers(member);
            members--;
        }
    }

    private static BlockPos findGround(ServerLevelAccessor accessor, EntityType<?> type, BlockPos start) {
        ServerLevel level = accessor.getLevel();
        for (int offset : new int[]{0, 1, -1, 2, -2, 3, -3}) {
            BlockPos pos = start.above(offset);
            if (level.isLoaded(pos) && NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, pos, type)) {
                return pos;
            }
        }
        return null;
    }
}
