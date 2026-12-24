package net.cozy.nukemod.wasteland.storm;

import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** What a storm does to the land around each player: lightning and a dusting of ash. */
final class StormEffects {

    // --- Tune these to taste ---
    private static final int LIGHTNING_RARITY = 120;     // 1 in N ticks for each player, so every 6 seconds or so
    private static final int REAL_LIGHTNING_RARITY = 4;  // 1 in N bolts does damage and starts fires, the others are for show
    private static final int LIGHTNING_MIN = 24;         // blocks from the player
    private static final int LIGHTNING_MAX = 90;
    private static final int ROD_RANGE = 128;
    private static final int ASH_RANGE = 48;

    private StormEffects() {
    }

    static void tick(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            if (level.random.nextInt(LIGHTNING_RARITY) == 0) strike(level, player);
            dropAsh(level, player);
        }
    }

    private static void strike(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.random;
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = Mth.nextDouble(random, LIGHTNING_MIN, LIGHTNING_MAX);
        BlockPos column = BlockPos.containing(player.getX() + Math.cos(angle) * distance, 0, player.getZ() + Math.sin(angle) * distance);
        if (!level.isLoaded(column)) return;
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);

        // Lightning rods attract it, like ordinary lightning
        BlockPos target = level.getPoiManager().findClosest(type -> type.is(PoiTypes.LIGHTNING_ROD),
                rod -> rod.getY() == level.getHeight(Heightmap.Types.WORLD_SURFACE, rod.getX(), rod.getZ()) - 1,
                ground, ROD_RANGE, PoiManager.Occupancy.ANY).map(BlockPos::above).orElse(ground);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) return;
        bolt.moveTo(Vec3.atBottomCenterOf(target));
        bolt.setVisualOnly(random.nextInt(REAL_LIGHTNING_RARITY) != 0);
        level.addFreshEntity(bolt);
    }

    // One flake per tick covers about half the ground by the end
    private static void dropAsh(ServerLevel level, ServerPlayer player) {
        RandomSource random = level.random;
        BlockPos column = player.blockPosition().offset(Mth.nextInt(random, -ASH_RANGE, ASH_RANGE), 0, Mth.nextInt(random, -ASH_RANGE, ASH_RANGE));
        if (!level.isLoaded(column)) return;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column);
        BlockState ash = WastelandMaterials.ASH.get().defaultBlockState();
        if (level.isEmptyBlock(pos) && ash.canSurvive(level, pos)) level.setBlockAndUpdate(pos, ash);
    }
}
