package net.cozy.nukemod.launch;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CraneEntity;
import net.cozy.nukemod.labs.KeySwitchBlock;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.labs.Nation;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import javax.annotation.Nullable;

/** Silas Crane's desk opens up into this once he is dead. It needs both launch keys, and a warhead for each missile. */
public class LaunchConsoleBlock extends HorizontalDirectionalBlock {

    // --- Tune these to taste ---
    static final int RANGE = 10000;     // blocks
    static final int FLIGHT_SECONDS = 30;

    private static final int DESK = 6;  // how far apart the two key switches can be
    private static final double REACH = 8;

    public LaunchConsoleBlock() {
        super(BlockBehaviour.Properties.of().strength(5, 1200).sound(SoundType.METAL).lightLevel(state -> 6));
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LaunchScreen.open(pos));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ---------------------------------------------------------------- how it appears

    /** Opens the desk near this spot, if both of its keys are turned and its owner is gone. */
    public static boolean appear(ServerLevel level, BlockPos near) {
        BlockPos[] found = new BlockPos[2];
        for (BlockPos pos : BlockPos.betweenClosed(near.offset(-DESK, -1, -DESK), near.offset(DESK, 1, DESK))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof LaunchConsoleBlock) return false;
            if (state.getBlock() instanceof KeySwitchBlock key && state.getValue(KeySwitchBlock.POWERED)) {
                found[key.nation() == Nation.AURELIA ? 0 : 1] = pos.immutable();
            }
        }
        if (found[0] == null || found[1] == null) return false;
        if (!level.getEntitiesOfClass(CraneEntity.class, new AABB(near).inflate(64), CraneEntity::isAlive).isEmpty()) return false;

        BlockPos middle = new BlockPos((found[0].getX() + found[1].getX()) / 2, found[0].getY(), (found[0].getZ() + found[1].getZ()) / 2);
        BlockState there = level.getBlockState(middle);
        if (there.canBeReplaced() || there.is(BlockTags.PLANKS)) {
            level.setBlock(middle, LabItems.LAUNCH_CONSOLE.get().defaultBlockState()
                    .setValue(FACING, level.getBlockState(found[0]).getValue(FACING)), Block.UPDATE_ALL);
        } else {
            popResource(level, middle.above(), new ItemStack(LabItems.LAUNCH_CONSOLE.get()));
        }
        level.playSound(null, middle, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5f, 0.6f);
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(middle.getCenter()) < 64 * 64) player.sendSystemMessage(
                    Component.translatable("message.nukemod.launch.console").withStyle(ChatFormatting.GOLD));
        }
        return true;
    }

    // ---------------------------------------------------------------- launching

    static boolean hasKeys(Player player) {
        return player.isCreative() || player.getInventory().countItem(LabItems.launchKeyOf(Nation.AURELIA)) > 0
                && player.getInventory().countItem(LabItems.launchKeyOf(Nation.KORVATH)) > 0;
    }

    static boolean hasWarhead(Player player) {
        return player.isCreative() || player.getInventory().countItem(LabItems.WARHEAD.get()) > 0;
    }

    /** Why this player can't fire at this spot from here, as the end of a translation key, or null if they can. */
    @Nullable
    static String problem(Player player, BlockPos console, int x, int z) {
        Level level = player.level();
        if (level.dimensionType().hasCeiling()) return "no_sky";
        if (!hasKeys(player)) return "no_keys";
        if (!hasWarhead(player)) return "no_warhead";
        if (Math.hypot(x - console.getX(), z - console.getZ()) > RANGE || !level.getWorldBorder().isWithinBounds(x, z)) return "too_far";
        return null;
    }

    // The player pressed the button. Never trust the client: check everything again.
    static void launch(ServerPlayer player, BlockPos console, int x, int z) {
        ServerLevel level = player.serverLevel();
        if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(console.getCenter()) > REACH * REACH) return;
        if (!level.isLoaded(console) || !(level.getBlockState(console).getBlock() instanceof LaunchConsoleBlock)) return;
        String problem = Config.launchEnabled ? problem(player, console, x, z) : "disabled";
        if (problem != null) {
            player.displayClientMessage(Component.translatable("gui.nukemod.launch." + problem, RANGE).withStyle(ChatFormatting.RED), true);
            return;
        }
        if (!player.isCreative()) spend(player, LabItems.WARHEAD.get());
        level.playSound(null, console, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 1, 0.5f);
        NuclearMissile.takeOff(level, console);
        Strikes.get(level).launch(level, x, z, FLIGHT_SECONDS * 20, player);
        Advancement advancement = level.getServer().getAdvancements().getAdvancement(new ResourceLocation(NukeMod.MOD_ID, "war/launch"));
        if (advancement != null) player.getAdvancements().award(advancement, "launched");
    }

    private static void spend(Player player, Item item) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(item)) continue;
            stack.shrink(1);
            return;
        }
    }
}
