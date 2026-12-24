package net.cozy.nukemod.wasteland.ruins;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cozy.nukemod.wasteland.WastelandWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * A grid of lots with streets between them. A city has tall buildings in the middle and houses
 * around them; a neighborhood is nearly all houses.
 */
public class RuinsStructure extends Structure {

    public enum Layout implements StringRepresentable {
        CITY, NEIGHBORHOOD;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<RuinsStructure> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance),
            StringRepresentable.fromEnum(Layout::values).fieldOf("layout").forGetter(structure -> structure.layout)
    ).apply(instance, RuinsStructure::new));

    static final int LOT = 22;
    static final int ROAD = 7;
    private static final int PITCH = LOT + ROAD;

    private static final int MAX_SLOPE = 8;          // lots further than this above or below street level are left out
    private static final int MAX_DIG = 18;           // hills inside town may be higher, they are dug away
    private static final float MIN_USABLE = 0.5f;    // give up if too much of the area is steep or under water

    private final Layout layout;

    public RuinsStructure(StructureSettings settings, Layout layout) {
        super(settings);
        this.layout = layout;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!mayFitBiome(context)) return Optional.empty();
        // 7 is the most that fits: Minecraft only looks for structures up to 8 chunks away
        int size = layout == Layout.CITY ? 6 + context.random().nextInt(2) : 3 + context.random().nextInt(2);
        int smallest = layout == Layout.CITY ? 5 : 3;
        for (; size >= smallest; size--) {
            Optional<GenerationStub> site = findSite(context, size);
            if (site.isPresent()) return site;
        }
        return Optional.empty();
    }

    // Minecraft checks the biome afterwards, but measuring the land is slow and this is not
    private static boolean mayFitBiome(GenerationContext context) {
        int x = QuartPos.fromBlock(context.chunkPos().getMiddleBlockX());
        int z = QuartPos.fromBlock(context.chunkPos().getMiddleBlockZ());
        int top = QuartPos.fromBlock(context.heightAccessor().getMaxBuildHeight());
        for (int y = QuartPos.fromBlock(context.chunkGenerator().getSeaLevel()); y <= top; y++) {
            if (context.validBiome().test(context.biomeSource().getNoiseBiome(x, y, z, context.randomState().sampler()))) return true;
        }
        return false;
    }

    private Optional<GenerationStub> findSite(GenerationContext context, int size) {
        int half = (size * PITCH + ROAD) / 2;
        int minX = context.chunkPos().getMiddleBlockX() - half;
        int minZ = context.chunkPos().getMiddleBlockZ() - half;

        int[][] heights = new int[size][size];
        int wet = 0;
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                heights[i][j] = LandmarkStructure.groundHeight(context, lotStart(minX, i) + LOT / 2, lotStart(minZ, j) + LOT / 2);
                if (heights[i][j] <= 0 && ++wet > size * size * (1 - MIN_USABLE)) return Optional.empty();
            }
        }

        // Street level is the middle of all dry heights
        int[] dry = Arrays.stream(heights).flatMapToInt(Arrays::stream).filter(height -> height > 0).sorted().toArray();
        if (dry.length < size * size * MIN_USABLE) return Optional.empty();
        int ground = Math.max(dry[dry.length / 2], context.chunkGenerator().getSeaLevel());

        boolean[][] used = new boolean[size][size];
        int count = 0;
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                used[i][j] = isLevel(heights[i][j], ground, i > 0 && j > 0 && i < size - 1 && j < size - 1);
                if (used[i][j]) count++;
            }
        }
        if (count < size * size * MIN_USABLE) return Optional.empty();

        // The corners have to fit too, or the edge of town hangs over a lake or cuts into a hill
        for (int i = 0; i <= size; i++) {
            for (int j = 0; j <= size; j++) {
                int corner = LandmarkStructure.groundHeight(context, minX + i * PITCH + ROAD / 2, minZ + j * PITCH + ROAD / 2);
                if (isLevel(corner, ground, i > 0 && j > 0 && i < size && j < size)) continue;
                for (int[] lot : new int[][]{{i - 1, j - 1}, {i, j - 1}, {i - 1, j}, {i, j}}) {
                    if (isUsed(used, lot[0], lot[1])) {
                        used[lot[0]][lot[1]] = false;
                        count--;
                    }
                }
            }
        }
        if (count < size * size * MIN_USABLE) return Optional.empty();

        BlockPos center = new BlockPos(minX + half, ground, minZ + half);
        return Optional.of(new GenerationStub(center, builder -> addPieces(builder, context.random(), used, minX, ground, minZ)));
    }

    private static boolean isLevel(int height, int ground, boolean inside) {
        return height > 0 && height >= ground - MAX_SLOPE && height <= ground + (inside ? MAX_DIG : MAX_SLOPE);
    }

    private static int lotStart(int min, int index) {
        return min + ROAD + index * PITCH;
    }

    private void addPieces(StructurePiecesBuilder builder, RandomSource random, boolean[][] used,
                           int minX, int ground, int minZ) {
        int size = used.length;
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                if (!used[i][j]) continue;
                double fromCenter = Math.max(Math.abs(i - (size - 1) / 2.0), Math.abs(j - (size - 1) / 2.0));
                RuinPiece.Kind kind = chooseKind(random, fromCenter);
                int floors = chooseFloors(random, kind, fromCenter);
                builder.addPiece(RuinPiece.lot(kind, floors, lotStart(minX, i), ground, lotStart(minZ, j), random));
            }
        }

        // Streets and crossings, wherever they touch at least one lot
        for (int i = 0; i <= size; i++) {
            for (int j = 0; j <= size; j++) {
                int x = minX + i * PITCH;
                int z = minZ + j * PITCH;
                boolean northWest = isUsed(used, i - 1, j - 1);
                boolean northEast = isUsed(used, i, j - 1);
                boolean southWest = isUsed(used, i - 1, j);
                boolean southEast = isUsed(used, i, j);

                if (northWest || northEast || southWest || southEast) {
                    builder.addPiece(RuinPiece.road(RuinPiece.Kind.CROSSING, x, ground, z, random));
                }
                if (northEast || southEast) {
                    builder.addPiece(RuinPiece.road(RuinPiece.Kind.ROAD_X, x + ROAD, ground, z, random));
                }
                if (southWest || southEast) {
                    builder.addPiece(RuinPiece.road(RuinPiece.Kind.ROAD_Z, x, ground, z + ROAD, random));
                }
            }
        }

        // Last, as they cut through the streets above them
        MetroPlan metro = new MetroPlan(builder, random, used, minX, ground, minZ);
        if (layout == Layout.CITY) metro.addPieces();
        new SewerPlan(builder, random, used, minX, ground, minZ, metro).addPieces();
    }

    private static boolean isUsed(boolean[][] used, int i, int j) {
        return i >= 0 && j >= 0 && i < used.length && j < used.length && used[i][j];
    }

    private RuinPiece.Kind chooseKind(RandomSource random, double fromCenter) {
        int roll = random.nextInt(100);
        if (layout == Layout.NEIGHBORHOOD || fromCenter > 2) {
            if (roll < 78) return RuinPiece.Kind.HOUSE;
            if (roll < 84) return RuinPiece.Kind.SHOP;
            if (roll < 89) return RuinPiece.Kind.GAS_STATION;
            if (roll < 95) return RuinPiece.Kind.PARK;
            return RuinPiece.Kind.CRATER;
        }
        if (fromCenter <= 1) {
            if (roll < 72) return RuinPiece.Kind.OFFICE;
            if (roll < 82) return RuinPiece.Kind.APARTMENTS;
            if (roll < 90) return RuinPiece.Kind.RUBBLE;
            return RuinPiece.Kind.PARK;
        }
        if (roll < 22) return RuinPiece.Kind.OFFICE;
        if (roll < 52) return RuinPiece.Kind.APARTMENTS;
        if (roll < 70) return RuinPiece.Kind.SHOP;
        if (roll < 80) return RuinPiece.Kind.PARKING;
        if (roll < 87) return RuinPiece.Kind.RUBBLE;
        if (roll < 94) return RuinPiece.Kind.CRATER;
        return RuinPiece.Kind.GAS_STATION;
    }

    private static int chooseFloors(RandomSource random, RuinPiece.Kind kind, double fromCenter) {
        return switch (kind) {
            case OFFICE -> fromCenter <= 1 ? 7 + random.nextInt(7) : 4 + random.nextInt(4);
            case APARTMENTS -> 3 + random.nextInt(3);
            case SHOP, HOUSE -> 1 + random.nextInt(2);
            default -> 1;
        };
    }

    @Override
    public StructureType<?> type() {
        return WastelandWorldgen.RUINS.get();
    }
}
