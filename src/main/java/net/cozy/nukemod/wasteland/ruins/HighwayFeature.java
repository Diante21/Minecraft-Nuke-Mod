package net.cozy.nukemod.wasteland.ruins;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;

import java.util.List;

/**
 * Runs once per chunk and builds whatever part of a highway belongs there. Highways are far longer
 * than Minecraft allows a structure to be, which is why they are a feature.
 */
public class HighwayFeature extends Feature<NoneFeatureConfiguration> {

    public HighwayFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        HighwayNetwork network = HighwayNetwork.get(level.getLevel());
        if (network == null) return false;

        ChunkPos chunk = new ChunkPos(context.origin());
        List<Highway> highways = network.around(chunk).stream()
                .filter(highway -> highway.stationsNear(chunk.getMinBlockX(), chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(), chunk.getMaxBlockZ(), 18) != null).toList();
        if (highways.isEmpty()) return false;

        BoundingBox box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
        List<StructurePiece> pieces = buildings(level, chunk, box);
        List<BoundingBox> buildings = pieces.stream().filter(piece -> !(piece instanceof SettlementPathPiece || piece instanceof UndergroundPiece))
                .map(StructurePiece::getBoundingBox).toList();
        for (Highway highway : highways) new HighwayBuilder(highway, level, box, buildings).build();
        for (StructurePiece piece : pieces) {
            if (piece instanceof SettlementPathPiece path) path.buildSign(level, box);
        }
        return true;
    }

    // Everything that already stands in this chunk, such as city lots and village houses
    private static List<StructurePiece> buildings(WorldGenLevel level, ChunkPos chunk, BoundingBox box) {
        if (!(level instanceof WorldGenRegion region)) return List.of(); // placed by hand with a command
        StructureManager structures = level.getLevel().structureManager().forWorldGenRegion(region);
        return structures.startsForStructure(chunk, structure -> structure.step() == GenerationStep.Decoration.SURFACE_STRUCTURES)
                .stream().flatMap(start -> start.getPieces().stream())
                .filter(piece -> box.intersects(piece.getBoundingBox())).toList();
    }
}
