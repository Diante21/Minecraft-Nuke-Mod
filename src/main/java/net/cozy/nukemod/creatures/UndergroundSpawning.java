package net.cozy.nukemod.creatures;

import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ServerLevelAccessor;

/** The spawn rule of creatures that live below ground: caves, tunnels and cellars. */
final class UndergroundSpawning {

    // The irradiated caves glow, so there only bright light, such as a torch close by, keeps them away
    private static final int GLOW = 9;

    private UndergroundSpawning() {
    }

    /** Below maxY, out of the sky's sight, and with no others of its kind within the spacing. */
    static <T extends Mob> SpawnPlacements.SpawnPredicate<T> rule(Class<T> kind, int maxY, int spacing) {
        return (type, level, reason, pos, random) -> canSpawn(kind, maxY, spacing, type, level, reason, pos, random);
    }

    private static <T extends Mob> boolean canSpawn(Class<T> kind, int maxY, int spacing, EntityType<T> type, ServerLevelAccessor level,
                                                    MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !Mob.checkMobSpawnRules(type, level, reason, pos, random)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        if (pos.getY() > maxY || level.canSeeSky(pos)) return false;
        boolean dark = Monster.isDarkEnoughToSpawn(level, pos, random)
                || level.getBrightness(LightLayer.BLOCK, pos) <= GLOW && IrradiatedCaves.isIn(level.getLevel(), pos);
        return dark && Packs.isSpaceFree(level, kind, pos, spacing);
    }
}
