package net.cozy.nukemod.labs;

import net.cozy.nukemod.creatures.CraneEntity;
import net.cozy.nukemod.launch.LaunchConsoleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * There is one for each country's launch key on the desk at the top of Crane Tower. Once both are
 * turned, the owner of the desk shows up. After his death the desk opens into a launch console. It can't be broken, so that this happens once per tower.
 */
public class KeySwitchBlock extends CardReaderBlock {

    private static final int APART = 6; // blocks between the two switches, at most

    public KeySwitchBlock(Nation nation) {
        super(nation, BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable());
    }

    public Nation nation() {
        return nation;
    }

    // A desk whose owner is gone opens up if someone touches a turned key
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(POWERED) && level instanceof ServerLevel server && LaunchConsoleBlock.appear(server, pos)) return InteractionResult.CONSUME;
        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    protected Item key() {
        return LabItems.launchKeyOf(nation);
    }

    @Override
    protected Component refusal() {
        return Component.translatable("message.nukemod.needs_launch_key", nation.displayName());
    }

    @Override
    protected void onAccepted(ServerLevel level, BlockPos pos, BlockState state) {
        for (BlockPos other : BlockPos.betweenClosed(pos.offset(-APART, 0, -APART), pos.offset(APART, 0, APART))) {
            BlockState found = level.getBlockState(other);
            if (other.equals(pos) || !(found.getBlock() instanceof KeySwitchBlock second) || second.nation == nation || !found.getValue(POWERED)) continue;
            Direction behind = state.getValue(FACING).getOpposite();
            CraneEntity.arrive(level, new BlockPos((pos.getX() + other.getX()) / 2, pos.getY(), (pos.getZ() + other.getZ()) / 2).relative(behind, 2));
            return;
        }
    }
}
