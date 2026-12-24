package net.cozy.nukemod.wasteland.ruins;

import com.mojang.datafixers.util.Pair;
import net.cozy.nukemod.NukeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.MiscOverworldFeatures;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Starts new worlds at a street crossing in the middle of the nearest ruined city. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class CitySpawn {

    private static final ResourceKey<Structure> CITY =
            ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(NukeMod.MOD_ID, "ruined_city"));
    private static final int SEARCH_RADIUS = 30; // in steps of the spacing set in ruins.json

    private CitySpawn() {
    }

    @SubscribeEvent
    public static void onCreateSpawn(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;

        BlockPos spawn = findCrossing(level);
        if (spawn == null) return; // no cities here, for example in a superflat world

        event.getSettings().setSpawn(spawn, 0);
        // Players normally start up to 10 blocks away, which could be on top of a tower
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());

        // Cancelling skips the vanilla bonus chest, so place it here
        if (level.getServer().getWorldData().worldGenOptions().generateBonusChest()) {
            level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                    .getHolder(MiscOverworldFeatures.BONUS_CHEST)
                    .ifPresent(chest -> chest.value().place(level, level.getChunkSource().getGenerator(), level.random, spawn));
        }
        event.setCanceled(true);
    }

    private static BlockPos findCrossing(ServerLevel level) {
        Holder<Structure> city = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(CITY).orElse(null);
        if (city == null) return null;

        Pair<BlockPos, Holder<Structure>> found = level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(city), BlockPos.ZERO, SEARCH_RADIUS, false);
        if (found == null) return null;

        ChunkPos chunk = new ChunkPos(found.getFirst());
        StructureStart start = level.getChunk(chunk.x, chunk.z, ChunkStatus.STRUCTURE_STARTS).getStartForStructure(city.value());
        if (start == null) return null;

        BlockPos best = null;
        int bestScore = -1;
        for (StructurePiece piece : start.getPieces()) {
            if (!(piece instanceof RuinPiece crossing) || crossing.kind != RuinPiece.Kind.CROSSING) continue;
            int score = scoreView(start, crossing);
            if (score > bestScore) {
                bestScore = score;
                BlockPos center = crossing.getBoundingBox().getCenter();
                best = new BlockPos(center.getX(), crossing.getBoundingBox().minY() + 1, center.getZ());
            }
        }
        return best;
    }

    // Prefers tall buildings around the crossing, most of all to the south, where new players look
    private static int scoreView(StructureStart start, RuinPiece crossing) {
        BlockPos center = crossing.getBoundingBox().getCenter();
        int score = 0;
        for (StructurePiece piece : start.getPieces()) {
            if (!(piece instanceof RuinPiece lot) || lot.kind.ordinal() >= RuinPiece.Kind.ROAD_X.ordinal()) continue;
            BoundingBox box = lot.getBoundingBox();
            int dx = box.getCenter().getX() - center.getX();
            int dz = box.getCenter().getZ() - center.getZ();
            if (Math.abs(dx) > RuinsStructure.LOT || Math.abs(dz) > RuinsStructure.LOT * 2) continue;
            score += box.getYSpan() * (dz > 0 ? 3 : 1);
        }
        return score;
    }
}
