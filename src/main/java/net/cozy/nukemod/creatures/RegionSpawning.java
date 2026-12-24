package net.cozy.nukemod.creatures;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ServerLevelAccessor;

/** The creatures of the regions are out by day too, but not in caves, where no region reaches. */
final class RegionSpawning {

    // --- Tune these to taste ---
    private static final int DAY_RARITY = 3; // 1 in N daytime attempts is allowed
    private static final int SPACING = 28;   // blocks kept free of others of its kind

    private RegionSpawning() {
    }

    static <T extends Mob> SpawnPlacements.SpawnPredicate<T> rule(Class<T> kind) {
        return (type, level, reason, pos, random) -> canSpawn(kind, SPACING, type, level, reason, pos, random);
    }

    /** On the surface, more often at night, and with no others of the kind within the spacing. */
    static <T extends Mob> boolean canSpawn(Class<? extends Mob> kind, int spacing, EntityType<T> type, ServerLevelAccessor level,
                                            MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        if (!level.canSeeSky(pos)) return false;
        if (!Monster.isDarkEnoughToSpawn(level, pos, random) && random.nextInt(DAY_RARITY) != 0) return false;
        return Packs.isSpaceFree(level, kind, pos, spacing);
    }
}
