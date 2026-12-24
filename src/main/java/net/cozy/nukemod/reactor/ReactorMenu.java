package net.cozy.nukemod.reactor;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static net.cozy.nukemod.reactor.ReactorBlockEntity.*;

public class ReactorMenu extends AbstractContainerMenu {

    private static final int INVENTORY_END = SLOTS + 36;

    private final Container reactor;
    private final ContainerData data;

    // On the client, where the real contents arrive from the server
    ReactorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SLOTS), new SimpleContainerData(DATA_COUNT));
    }

    ReactorMenu(int id, Inventory inventory, Container reactor, ContainerData data) {
        super(ReactorTypes.MENU.get(), id);
        this.reactor = reactor;
        this.data = data;

        addSlot(new ReactorSlot(URANIUM, 44, 17));
        addSlot(new ReactorSlot(GRAPHITE, 44, 53));
        addSlot(new ReactorSlot(WATER, 8, 53));
        addSlot(new ReactorSlot(OUTPUT, 116, 35));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + row * 9 + column, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(data);
    }

    private class ReactorSlot extends Slot {
        ReactorSlot(int slot, int x, int y) {
            super(reactor, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return fits(getContainerSlot(), stack);
        }
    }

    // Shift-clicking
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        boolean moved = index < SLOTS
                ? moveItemStackTo(stack, SLOTS, INVENTORY_END, true)
                : moveItemStackTo(stack, 0, OUTPUT, false);
        if (!moved) return ItemStack.EMPTY;

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return reactor.stillValid(player);
    }

    // ---------------------------------------------------------------- for the screen

    /** From 0 to 1. */
    public float progress() {
        return data.get(DATA_PROGRESS) / (float) BATCH_TICKS;
    }

    public float water() {
        return data.get(DATA_WATER) / (float) MAX_WATER;
    }

    public float waterBuckets() {
        return data.get(DATA_WATER) / (float) BUCKET;
    }

    public float heat() {
        return data.get(DATA_HEAT) / (float) MELTDOWN_TICKS;
    }

    public boolean isOverheating() {
        return data.get(DATA_RUNNING) != 0 && data.get(DATA_WATER) == 0;
    }

    /** What it is doing, or what it is waiting for. */
    public String status() {
        if (isOverheating()) return "no_water";
        if (data.get(DATA_RUNNING) != 0) return "running";
        if (data.get(DATA_POWERED) != 0) return "redstone";
        if (reactor.getItem(URANIUM).getCount() < URANIUM_PER_BATCH) return "needs_uranium";
        if (reactor.getItem(GRAPHITE).getCount() < GRAPHITE_PER_BATCH) return "needs_graphite";
        if (data.get(DATA_WATER) == 0) return "needs_water";
        return "full";
    }
}
