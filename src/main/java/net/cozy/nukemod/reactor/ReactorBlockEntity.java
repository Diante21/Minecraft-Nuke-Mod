package net.cozy.nukemod.reactor;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.item.PlutoniumItems;
import net.cozy.nukemod.item.UraniumItems;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import javax.annotation.Nullable;

/**
 * Each batch uses its uranium and graphite up front, then needs water until it is done. It only
 * starts up with water, but then goes on for as long as it has fuel, so running out of water heats
 * it up until it melts down. A redstone signal stops it after the current batch.
 */
public class ReactorBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    // --- Tune these to taste ---
    static final int URANIUM_PER_BATCH = 4;
    static final int GRAPHITE_PER_BATCH = 1;
    static final int BATCH_TICKS = 60 * 20;
    static final int BUCKET = 60 * 20;          // how many ticks a bucket of water lasts
    static final int MAX_WATER = 4 * BUCKET;
    static final int MELTDOWN_TICKS = 30 * 20;  // how long it lasts without water
    private static final int MELTDOWN_RADIUS = 9;
    private static final int ALARM_RANGE = 32;

    static final int URANIUM = 0, GRAPHITE = 1, WATER = 2, OUTPUT = 3, SLOTS = 4;
    static final int DATA_PROGRESS = 0, DATA_WATER = 1, DATA_HEAT = 2, DATA_RUNNING = 3, DATA_POWERED = 4, DATA_COUNT = 5;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int progress;
    private int water;
    private int heat;
    private boolean running;
    private boolean powered;

    // What the open screen needs to know
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_WATER -> water;
                case DATA_HEAT -> heat;
                case DATA_RUNNING -> running ? 1 : 0;
                default -> powered ? 1 : 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ReactorBlockEntity(BlockPos pos, BlockState state) {
        super(ReactorTypes.BLOCK_ENTITY.get(), pos, state);
    }

    // ---------------------------------------------------------------- running

    static void tick(Level level, BlockPos pos, BlockState state, ReactorBlockEntity reactor) {
        reactor.tick((ServerLevel) level, pos, state);
    }

    private void tick(ServerLevel level, BlockPos pos, BlockState state) {
        int oldSignal = comparatorSignal();
        if (items.get(WATER).is(Items.WATER_BUCKET) && addBucket()) items.set(WATER, new ItemStack(Items.BUCKET));

        powered = level.hasNeighborSignal(pos);
        if (!running && water > 0) startBatch();

        boolean dry = running && water == 0;
        if (dry) {
            if (heat % 20 == 0) alarm(level, pos);
            heat++;
            if (heat >= MELTDOWN_TICKS) {
                if (Config.reactorMeltdown) {
                    NuclearBlast.detonate(level, pos, MELTDOWN_RADIUS);
                    return;
                }
                // Meltdowns are turned off, so only the batch is lost
                running = false;
                progress = 0;
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2, 0.6f);
            }
        } else {
            heat = Math.max(0, heat - 2);
            if (running) {
                water--;
                if (++progress >= BATCH_TICKS) finish();
            }
        }

        BlockState newState = state.setValue(ReactorBlock.LIT, running).setValue(ReactorBlock.OVERHEATING, running && heat > 0);
        if (newState != state) level.setBlock(pos, newState, Block.UPDATE_ALL);
        if (running || heat > 0) setChanged(level, pos, newState);
        if (comparatorSignal() != oldSignal) level.updateNeighbourForOutputSignal(pos, newState.getBlock());
    }

    private void startBatch() {
        progress = 0;
        running = !powered
                && items.get(URANIUM).getCount() >= URANIUM_PER_BATCH
                && items.get(GRAPHITE).getCount() >= GRAPHITE_PER_BATCH
                && items.get(OUTPUT).getCount() < getMaxStackSize();
        if (running) {
            items.get(URANIUM).shrink(URANIUM_PER_BATCH);
            items.get(GRAPHITE).shrink(GRAPHITE_PER_BATCH);
        }
    }

    private void finish() {
        ItemStack output = items.get(OUTPUT);
        if (output.isEmpty()) {
            items.set(OUTPUT, new ItemStack(PlutoniumItems.RAW_PLUTONIUM.get()));
        } else {
            output.grow(1);
        }
        // A chain reaction: it carries on with the next batch even if the water is gone
        startBatch();
    }

    private void alarm(ServerLevel level, BlockPos pos) {
        int secondsLeft = (MELTDOWN_TICKS - heat) / 20;
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 3, secondsLeft % 2 == 0 ? 0.7f : 1);
        Component warning = Component.translatable(Config.reactorMeltdown ? "message.nukemod.reactor.meltdown"
                : "message.nukemod.reactor.overheating", secondsLeft).withStyle(ChatFormatting.RED, ChatFormatting.BOLD);
        for (Player player : level.getEntitiesOfClass(Player.class, new AABB(pos).inflate(ALARM_RANGE))) {
            player.displayClientMessage(warning, true);
        }
    }

    /** Pours in one bucket of water, if it fits. */
    boolean addBucket() {
        if (water + BUCKET > MAX_WATER) return false;
        water += BUCKET;
        setChanged();
        return true;
    }

    int comparatorSignal() {
        return water == 0 ? 0 : 1 + water * 14 / MAX_WATER;
    }

    // ---------------------------------------------------------------- saving

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        progress = tag.getInt("Progress");
        water = Mth.clamp(tag.getInt("Water"), 0, MAX_WATER);
        heat = tag.getInt("Heat");
        running = tag.getBoolean("Running");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Progress", progress);
        tag.putInt("Water", water);
        tag.putInt("Heat", heat);
        tag.putBoolean("Running", running);
    }

    // ---------------------------------------------------------------- contents

    static boolean fits(int slot, ItemStack stack) {
        return switch (slot) {
            case URANIUM -> stack.is(UraniumItems.URANIUM_INGOT.get());
            case GRAPHITE -> stack.is(WastelandMaterials.GRAPHITE.get());
            case WATER -> stack.is(Items.WATER_BUCKET);
            default -> false;
        };
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return fits(slot, stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? new int[]{OUTPUT, WATER} : new int[]{URANIUM, GRAPHITE, WATER};
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && fits(slot, stack) && (slot != WATER || items.get(WATER).isEmpty());
    }

    // Hoppers underneath take the plutonium and empty buckets
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && (slot == OUTPUT || stack.is(Items.BUCKET));
    }

    private LazyOptional<? extends IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return handlers[side == Direction.DOWN ? 1 : 0].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<?> handler : handlers) handler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) setChanged();
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.nukemod.breeder_reactor");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new ReactorMenu(id, inventory, this, data);
    }
}
