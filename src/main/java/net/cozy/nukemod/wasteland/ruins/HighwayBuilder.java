package net.cozy.nukemod.wasteland.ruins;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/** Draws the part of a {@link Highway} that lies in one chunk. Positions are those in the world. */
class HighwayBuilder extends StructureCanvas {

    private static final ResourceLocation LOOT = new ResourceLocation(NukeMod.MOD_ID, "chests/highway_wreck");
    private static final int BANK = 10;             // how far the land beside the road is shaped
    private static final int DEEPEST_BANK = 24;
    private static final int LONGEST_PILLAR = 90;
    private static final int CLEARANCE = 6;         // free height in tunnels
    private static final int SIGN_DISTANCE = 7;
    private static final int POLE_DISTANCE = 10;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private final Highway road;
    private final List<BoundingBox> buildings;      // of villages and such, left standing
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

    HighwayBuilder(Highway road, WorldGenLevel level, BoundingBox chunk, List<BoundingBox> buildings) {
        super(level, chunk, road.seed, Rotation.NONE);
        this.road = road;
        this.buildings = buildings;
    }

    @Override
    BlockPos world(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    void build() {
        int[] stations = road.stationsNear(chunk.minX(), chunk.minZ(), chunk.maxX(), chunk.maxZ(), 18);
        if (stations == null) return;
        for (int x = chunk.minX(); x <= chunk.maxX(); x++) {
            for (int z = chunk.minZ(); z <= chunk.maxZ(); z++) column(x, z, stations[0], stations[1]);
        }
        for (Highway.Sign sign : road.signs) {
            if (sign.along() < stations[0] - 2 || sign.along() > stations[1] + 2) continue;
            if (sign.along() == Highway.GATE_SIGN || sign.along() == road.length - 1 - Highway.GATE_SIGN) gateSign(sign);
            else roadSign(sign);
        }
        for (int at = Highway.POLE_SPACING; at < road.length - Highway.POLE_SPACING; at += Highway.POLE_SPACING) {
            if (at >= stations[0] - 2 && at <= stations[1] + 2) pole(at);
        }
        for (int at : road.chests) {
            int x = road.blockX(at, 6.6), z = road.blockZ(at, 6.6);
            if (isFree(x, z, road.deck(at))) chest(x, top(x, z) + 1, z, Direction.NORTH, LOOT);
        }
    }

    // ---------------------------------------------------------------- road

    private void column(int x, int z, int first, int last) {
        int i = first;
        double nearest = Double.MAX_VALUE;
        for (int station = first; station < last; station++) {
            double dx = x - road.x(station), dz = z - road.z(station);
            double distance = dx * dx + dz * dz;
            if (distance < nearest) {
                nearest = distance;
                i = station;
            }
        }
        double dx = x - road.x(i), dz = z - road.z(i);
        double ahead = dx * road.alongX(i) + dz * road.alongZ(i);
        if (i == 0 && ahead < -0.5 || i == road.length - 1 && ahead > 0.5) return;
        double along = i + ahead;
        double right = dz * road.alongX(i) - dx * road.alongZ(i);
        double side = Math.abs(right);
        double half = road.halfWidth(along);
        if (side > half + BANK || !isFree(x, z, road.deck(i))) return;

        if (side <= half) {
            switch (road.mode(i)) {
                case LAND -> landRoad(x, z, i, side, half);
                case BRIDGE -> bridge(x, z, i, along, side, half);
                case TUNNEL -> tunnel(x, z, i, side, half);
            }
            traffic(x, z, i, along, right);
        } else if (road.mode(i) == Highway.Mode.LAND) {
            bank(x, z, i, side - half);
            traffic(x, z, i, along, right);
        } else if (road.mode(i) == Highway.Mode.TUNNEL && side <= half + 1) {
            seal(x, z, road.deck(i));
        }
    }

    private void landRoad(int x, int z, int i, double side, double half) {
        int deck = road.deck(i);
        clear(x, z, deck, top(x, z));
        for (int y = deck - 1; y > deck - DEEPEST_BANK && !isSolid(x, y, z); y--) put(x, y, z, Blocks.DIRT.defaultBlockState());
        pave(x, z, i, side, half, true);
    }

    private void bridge(int x, int z, int i, double along, double side, double half) {
        int deck = road.deck(i);
        for (int y = deck + 1; y <= deck + CLEARANCE; y++) put(x, y, z, AIR);
        boolean hole = side > 2.1 && side < half - 1 && isHole(x, 9, z, 0.2f);
        if (!hole) {
            pave(x, z, i, side, half, false);
            put(x, deck - 1, z, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        if (side > half - 1 && hash(x, 4, z) > 0.18f) put(x, deck + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());

        double fromPillar = Math.abs(along - Math.round(along / Highway.PILLAR_SPACING) * Highway.PILLAR_SPACING);
        if (fromPillar > 1 || side > half) return;
        put(x, deck - 2, z, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        if (side < 2 || side > 4) return;
        for (int y = deck - 3; y > deck - LONGEST_PILLAR && y > level.getMinBuildHeight(); y--) {
            if (isSolid(x, y, z)) break;
            put(x, y, z, worn(Blocks.LIGHT_GRAY_CONCRETE, x, y, z));
        }
    }

    private void tunnel(int x, int z, int i, double side, double half) {
        int deck = road.deck(i);
        boolean wall = side > half - 1;
        for (int y = deck + 1; y <= deck + CLEARANCE; y++) put(x, y, z, wall ? worn(Blocks.STONE_BRICKS, x, y, z) : AIR);
        boolean lamp = side < 0.5 && i % 14 == 0 && hash(i, 12, 0) < 0.6f;
        put(x, deck + CLEARANCE + 1, z, lamp ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : worn(Blocks.STONE_BRICKS, x, deck + CLEARANCE + 1, z));
        for (int y = deck - 1; y > deck - 4; y--) if (!isSolid(x, y, z)) put(x, y, z, Blocks.STONE.defaultBlockState());
        pave(x, z, i, side, half, false);
    }

    // Keeps water, lava and sand out of the tunnel
    private void seal(int x, int z, int deck) {
        for (int y = deck; y <= deck + CLEARANCE + 1; y++) {
            BlockState state = level.getBlockState(cursor.set(x, y, z));
            if (!state.getFluidState().isEmpty() || state.getBlock() instanceof FallingBlock) put(x, y, z, Blocks.STONE.defaultBlockState());
        }
    }

    // Cracked asphalt with a yellow line in the middle and white ones at the sides
    private void pave(int x, int z, int i, double side, double half, boolean cracks) {
        int deck = road.deck(i);
        boolean edge = side > half - 1;
        if (cracks && smooth(x, 70, z, 5) > (edge ? 0.6f : 0.75f)) {
            // Nothing grows on these
            put(x, deck, z, (hash(x, 72, z) < 0.6f ? Blocks.PACKED_MUD : Blocks.GRAVEL).defaultBlockState());
        } else if (edge) {
            put(x, deck, z, worn(cracks ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS, x, 0, z));
        } else {
            float roll = hash(x, 71, z);
            boolean middle = side < 0.55 && i % 7 < 4;
            boolean shoulder = side > half - 2 && side <= half - 1.1 && half > 5;
            Block block = roll < 0.06f ? Blocks.COBBLESTONE : roll < 0.13f ? Blocks.COBBLED_DEEPSLATE
                    : roll < 0.2f ? Blocks.CYAN_TERRACOTTA : middle ? Blocks.YELLOW_TERRACOTTA
                    : shoulder && roll < 0.65f ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_CONCRETE;
            put(x, deck, z, block.defaultBlockState());
        }
        if (isRaised(i)) {
            put(x, deck + 1, z, (edge ? Blocks.STONE_BRICK_SLAB : Blocks.COBBLED_DEEPSLATE_SLAB).defaultBlockState());
        } else if (hash(x, 901, z) < 0.012f) {
            put(x, deck + 1, z, Blocks.COBBLESTONE_SLAB.defaultBlockState());
        }
    }

    private boolean isRaised(int i) {
        return road.height(i) > road.deck(i);
    }

    // Cuts hills back to a slope and heaps up earth where the road is higher than the land
    private void bank(int x, int z, int i, double away) {
        int deck = road.deck(i);
        int top = top(x, z);
        int highest = deck + Mth.floor(away * 1.4);
        int lowest = deck - Mth.ceil(away);
        if (top > highest) {
            BlockState ground = level.getBlockState(cursor.set(x, top, z));
            clear(x, z, highest, top);
            if (isSolid(x, highest, z)) put(x, highest, z, ground.getFluidState().isEmpty() ? ground : Blocks.DIRT.defaultBlockState());
        } else if (top < lowest && away < 8) {
            Block cover = smooth(x, 5, z, 6) > 0.5f ? Blocks.COARSE_DIRT : Blocks.DIRT;
            put(x, lowest, z, cover.defaultBlockState());
            for (int y = lowest - 1; y > deck - DEEPEST_BANK && !isSolid(x, y, z); y--) put(x, y, z, Blocks.DIRT.defaultBlockState());
        }
    }

    private void clear(int x, int z, int above, int top) {
        int highest = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
        for (int y = above + 1; y <= Math.max(highest, above + 4); y++) {
            if (!level.getBlockState(cursor.set(x, y, z)).isAir()) put(x, y, z, AIR);
        }
    }

    // ---------------------------------------------------------------- wrecks

    private void traffic(int x, int z, int i, double along, double right) {
        for (Highway.Car car : road.cars) {
            double dx = along - car.along(), dz = right - car.right();
            if (Math.abs(dx) > 7 || Math.abs(dz) > 7) continue;
            double cos = Math.cos(car.turn()), sin = Math.sin(car.turn());
            double forward = Math.abs(dx * cos + dz * sin), across = Math.abs(dz * cos - dx * sin);
            if (across > 1.5 || forward > (car.bus() ? 5 : 3)) continue;

            int ground = Math.abs(right) <= road.halfWidth(along) ? road.deck(i) : top(x, z);
            Block paint = car.bus() ? Blocks.YELLOW_TERRACOTTA : CAR_COLORS[car.color()];
            Block body = hash(x, 82, z) < 0.18f ? WastelandMaterials.SCRAP_HEAP.get() : paint;
            boolean wheel = across > 0.6 && (car.bus() ? forward >= 3 && forward < 4 : forward >= 1.2 && forward < 2.2);
            put(x, ground + 1, z, (wheel ? Blocks.COAL_BLOCK : body).defaultBlockState());
            if (car.bus()) {
                if (hash(x, 81, z) < 0.8f) put(x, ground + 2, z, (across > 0.6 ? Blocks.GRAY_STAINED_GLASS : Blocks.AIR).defaultBlockState());
                if (hash(x, 83, z) < 0.85f) put(x, ground + 3, z, paint.defaultBlockState());
            } else if (forward < 1.6 && hash(x, 81, z) < 0.8f) {
                put(x, ground + 2, z, (across < 0.6 && forward < 0.8 ? paint : Blocks.GRAY_STAINED_GLASS).defaultBlockState());
            }
            return;
        }
    }

    // ---------------------------------------------------------------- signs and poles

    // Hangs over the road where it leaves town. The road is still in line with the streets there.
    private void gateSign(Highway.Sign sign) {
        int i = sign.along();
        int deck = road.deck(i);
        for (int right = -6; right <= 6; right++) {
            int x = road.blockX(i, right), z = road.blockZ(i, right);
            boolean post = Math.abs(right) == 6;
            if (post && isFree(x, z, deck)) {
                for (int y = deck + 6; y > deck - DEEPEST_BANK && !isBuried(x, y, z); y--) put(x, y, z, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
            }
            put(x, deck + 7, z, Blocks.POLISHED_DEEPSLATE.defaultBlockState());
            if (Math.abs(right) <= 3) {
                put(x, deck + 6, z, Blocks.GREEN_CONCRETE.defaultBlockState());
                put(x, deck + 5, z, Blocks.GREEN_CONCRETE.defaultBlockState());
            }
        }
        // One side is for people leaving, the other for those arriving
        Direction leaving = Direction.getNearest(road.alongX(i), 0, road.alongZ(i));
        if (!sign.forward()) leaving = leaving.getOpposite();
        HighwayNetwork.City here = sign.forward() ? road.from : road.to, there = sign.forward() ? road.to : road.from;
        bigText(i, deck + 5, leaving.getOpposite(), directions(there, road.length - i));
        Component[] welcome = welcome(here);
        bigText(i, deck + 5, leaving, new Component[]{Component.literal("Welcome to ").append(welcome[1]),
                welcome[2].copy().append("  ").append(welcome[3])});
    }

    // Letters far larger than a sign has, filling a board 7 wide and 2 high
    private void bigText(int i, int y, Direction facing, Component[] lines) {
        double x = road.blockX(i, 0) + 0.5 + facing.getStepX() * 0.52, z = road.blockZ(i, 0) + 0.5 + facing.getStepZ() * 0.52;

        // The arrow goes in front of the name
        Component text = lines.length == 2 ? lines[0].copy().append("\n").append(lines[1])
                : lines[0].copy().append(" ").append(lines[1]).append("\n").append(lines[2]);
        int longest = text.getString().lines().mapToInt(String::length).max().orElse(1);
        float scale = Math.min(3.2f, 42f / longest);

        bigText(BlockPos.containing(x, y, z), x, y + 1 - scale * 0.25, z, facing.toYRot(), text, scale, 0);
    }

    // On the right-hand side of the road, facing the traffic
    private void roadSign(Highway.Sign sign) {
        int i = sign.along();
        double right = sign.forward() ? SIGN_DISTANCE : -SIGN_DISTANCE;
        int x = road.blockX(i, right), z = road.blockZ(i, right);
        if (!chunk.isInside(new BlockPos(x, chunk.minY(), z)) || !isFree(x, z, road.deck(i))) return;
        int y = Math.max(top(x, z), road.deck(i) - 1);
        for (int below = y; !isSolid(x, below, z) && below > y - 6; below--) put(x, below, z, Blocks.DIRT.defaultBlockState());

        double facing = sign.forward() ? -1 : 1;
        int rotation = Mth.floor(Mth.atan2(-road.alongX(i) * facing, road.alongZ(i) * facing) * 8 / Math.PI + 0.5) & 15;
        put(x, y + 1, z, Blocks.POLISHED_DEEPSLATE_WALL.defaultBlockState());
        put(x, y + 2, z, Blocks.WARPED_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, rotation));
        HighwayNetwork.City there = sign.forward() ? road.to : road.from;
        write(x, y + 2, z, sign.welcome() ? welcome(there) : directions(there, sign.forward() ? road.length - i : i));
    }

    private static Component[] directions(HighwayNetwork.City city, int distance) {
        return new Component[]{Component.literal("\u2191"), Component.literal(city.name()).withStyle(ChatFormatting.BOLD),
                Component.literal(Math.max(10, Math.round(distance / 10f) * 10) + " m"), Component.empty()};
    }

    private Component[] welcome(HighwayNetwork.City city) {
        String people = String.format("%,d", 900 + Math.floorMod(city.chunk().toLong() * 7919 ^ city.name().hashCode(), 88000));
        return new Component[]{Component.literal("Welcome to"), Component.literal(city.name()).withStyle(ChatFormatting.BOLD),
                Component.literal("Pop. ").append(Component.literal(people).withStyle(ChatFormatting.STRIKETHROUGH)), Component.literal("0")};
    }

    // The chunk is not part of the world yet, so the text has to go in the way it does when a world is loaded
    private void write(int x, int y, int z, Component[] lines) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!chunk.isInside(pos) || !(level.getBlockEntity(pos) instanceof SignBlockEntity sign)) return;
        SignText text = new SignText(lines, lines, DyeColor.WHITE, true);
        CompoundTag tag = new CompoundTag();
        SignText.DIRECT_CODEC.encodeStart(NbtOps.INSTANCE, text).result().ifPresent(front -> tag.put("front_text", front));
        tag.putBoolean("is_waxed", true); // not for editing
        sign.load(tag);
    }

    // Old telephone poles. They show from far away where the road goes.
    private void pole(int at) {
        if (road.mode(at) != Highway.Mode.LAND || hash(at, 30, 0) < 0.22f) return;
        int x = road.blockX(at, -POLE_DISTANCE), z = road.blockZ(at, -POLE_DISTANCE);
        boolean snapped = hash(at, 31, 0) < 0.25f;
        int height = road.deck(at) + (snapped ? 3 : 8);
        if (chunk.isInside(new BlockPos(x, height, z)) && isFree(x, z, road.deck(at))) {
            for (int y = height; y > height - 30 && !isBuried(x, y, z); y--) put(x, y, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
        }
        if (snapped) return;
        for (double right = -POLE_DISTANCE - 2; right <= -POLE_DISTANCE + 2; right += 0.5) {
            int armX = road.blockX(at, right), armZ = road.blockZ(at, right);
            if ((armX != x || armZ != z) && !isBuried(armX, height - 1, armZ)) put(armX, height - 1, armZ, Blocks.SPRUCE_FENCE.defaultBlockState());
        }
    }

    // ---------------------------------------------------------------- tools

    // The top of the ground, ignoring trees and water
    private int top(int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        while (y > level.getMinBuildHeight() && !isSolid(x, y, z)) y--;
        return y;
    }

    private boolean isSolid(int x, int y, int z) {
        BlockState state = level.getBlockState(cursor.set(x, y, z));
        return !state.canBeReplaced() && state.getFluidState().isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)
                && !state.is(Blocks.SNOW);
    }

    private boolean isBuried(int x, int y, int z) {
        return !chunk.isInside(new BlockPos(x, y, z)) || isSolid(x, y, z);
    }

    // Bridges may pass over sunken ruins, and tunnels under a village
    private boolean isFree(int x, int z, int deck) {
        for (BoundingBox building : buildings) {
            if (building.intersects(x, z, x, z) && building.minY() <= deck + CLEARANCE + 1 && building.maxY() >= deck - 1) return false;
        }
        return chunk.isInside(new BlockPos(x, chunk.minY(), z));
    }
}
