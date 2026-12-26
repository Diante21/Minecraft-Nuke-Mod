package net.cozy.nukemod.labs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Opens the iron door beside it for good, once someone shows it the right keycard. */
public class CardReaderBlock extends HorizontalDirectionalBlock {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    protected final Nation nation;

    public CardReaderBlock(Nation nation) {
        this(nation, BlockBehaviour.Properties.of().strength(6, 30));
    }

    protected CardReaderBlock(Nation nation, BlockBehaviour.Properties properties) {
        super(properties.sound(SoundType.METAL).lightLevel(state -> state.getValue(POWERED) ? 7 : 4));
        this.nation = nation;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    /** What it takes to turn this on. */
    protected Item key() {
        return LabItems.keycardOf(nation);
    }

    protected Component refusal() {
        return Component.translatable("message.nukemod.access_denied", nation.displayName());
    }

    /** Called once, after someone turned it on. */
    protected void onAccepted(ServerLevel level, BlockPos pos, BlockState state) {
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @SuppressWarnings("deprecation")
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(POWERED)) return InteractionResult.PASS;
        boolean accepted = player.getItemInHand(hand).is(key());
        if (!accepted && hand == InteractionHand.MAIN_HAND && player.getOffhandItem().is(key())) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.playSound(null, pos, accepted ? SoundEvents.NOTE_BLOCK_CHIME.value() : SoundEvents.NOTE_BLOCK_BASS.value(),
                    SoundSource.BLOCKS, 1, accepted ? 1.4f : 0.6f);
            player.displayClientMessage(accepted
                    ? Component.translatable("message.nukemod.access_granted").withStyle(ChatFormatting.GREEN)
                    : refusal().copy().withStyle(ChatFormatting.RED), true);
            if (accepted) {
                level.setBlock(pos, state.setValue(POWERED, true), Block.UPDATE_ALL);
                onAccepted((ServerLevel) level, pos, state);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @SuppressWarnings("deprecation")
    @Override
    public boolean isSignalSource(BlockState state) {
        return true;
    }

    @SuppressWarnings("deprecation")
    @Override
    public int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return state.getValue(POWERED) ? 15 : 0;
    }
}
