package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.storm.RadStorm;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.cozy.nukemod.creatures.GlowingOneEntity;
import net.cozy.nukemod.entities.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Where and how smart zombies spawn naturally. Which biomes, and how often compared to other
 * monsters, is set in data/nukemod/forge/biome_modifier/smart_zombie_spawns.json.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SmartZombieSpawning {

    // --- Tune these to taste ---
    private static final int PACK_MIN = 3;
    private static final int PACK_MAX = 6;
    private static final int DAY_PACK_SPACING = 48;   // blocks kept free of other smart zombies, by day
    private static final int DARK_PACK_SPACING = 32;  // same, at night and in caves
    private static final int STORM_PACK_SPACING = 24; // same, outside in a rad storm
    private static final int DAY_RARITY = 3;          // 1 in N daytime attempts is allowed
    private static final int GLOWING_ONE_RARITY = 10; // 1 in N packs has a Glowing One

    private SmartZombieSpawning() {
    }

    /** Marks a zombie that already belongs to a group, so it doesn't bring a pack of its own. */
    public static class PackMember extends Zombie.ZombieGroupData {
        public PackMember(RandomSource random) {
            super(Zombie.getSpawnAsBabyOdds(random), true);
        }
    }

    @SubscribeEvent
    public static void onRegisterPlacements(SpawnPlacementRegisterEvent event) {
        event.register(ModEntities.SMART_ZOMBIE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SmartZombieSpawning::canSpawn,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static boolean canSpawn(EntityType<SmartZombieEntity> type, ServerLevelAccessor level,
                                    MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL
                || !Monster.checkMobSpawnRules(type, level, reason, pos, random)) {
            return false;
        }
        if (reason != MobSpawnType.NATURAL) return true;

        // Torches and other light sources still keep them away
        if (level.getBrightness(LightLayer.BLOCK, pos) > 0) return false;

        int spacing;
        if (RadStorm.isRaging(level.getLevel()) && level.canSeeSky(pos)) {
            spacing = STORM_PACK_SPACING;
        } else if (Monster.isDarkEnoughToSpawn(level, pos, random)) {
            spacing = DARK_PACK_SPACING;
        } else if (level.getLevel().isDay() && level.canSeeSky(pos) && random.nextInt(DAY_RARITY) == 0) {
            spacing = DAY_PACK_SPACING;
        } else {
            return false;
        }

        // Keep packs apart so they don't flood the world
        return level.getLevel().getEntitiesOfClass(SmartZombieEntity.class,
                new AABB(pos).inflate(spacing, 16, spacing)).isEmpty();
    }

    /** Spawns the rest of the pack around its leader. */
    static void spawnPack(SmartZombieEntity leader, ServerLevelAccessor level, DifficultyInstance difficulty) {
        RandomSource random = level.getRandom();
        int members = Mth.nextInt(random, PACK_MIN, PACK_MAX) - 1;
        boolean glowingOne = random.nextInt(GLOWING_ONE_RARITY) == 0;

        for (int attempt = 0; attempt < 40 && members > 0; attempt++) {
            BlockPos pos = findGround(level, leader.blockPosition()
                    .offset(Mth.nextInt(random, -6, 6), 0, Mth.nextInt(random, -6, 6)));
            if (pos == null) continue;

            SmartZombieEntity member = glowingOne
                    ? new GlowingOneEntity(CreatureTypes.GLOWING_ONE.get(), level.getLevel())
                    : new SmartZombieEntity(level.getLevel());
            member.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360, 0);
            if (!level.getEntitiesOfClass(SmartZombieEntity.class, member.getBoundingBox()).isEmpty()) continue;

            ForgeEventFactory.onFinalizeSpawn(member, level, difficulty, MobSpawnType.NATURAL,
                    new PackMember(random), null);
            level.addFreshEntityWithPassengers(member);
            members--;
            glowingOne = false;
        }
    }

    // Look a few blocks up and down for somewhere to stand
    private static BlockPos findGround(ServerLevelAccessor accessor, BlockPos start) {
        ServerLevel level = accessor.getLevel();
        EntityType<SmartZombieEntity> type = ModEntities.SMART_ZOMBIE.get();

        for (int offset : new int[]{0, 1, -1, 2, -2, 3, -3}) {
            BlockPos pos = start.above(offset);
            if (level.isLoaded(pos)
                    && NaturalSpawner.isSpawnPositionOk(SpawnPlacements.Type.ON_GROUND, level, pos, type)
                    && level.noCollision(type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5))) {
                return pos;
            }
        }
        return null;
    }
}
