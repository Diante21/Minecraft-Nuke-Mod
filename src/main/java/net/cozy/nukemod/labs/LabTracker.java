package net.cozy.nukemod.labs;

import net.cozy.nukemod.wasteland.ruins.SecretLabs;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;

/**
 * Picks up the signal of the nearest secret lab that it hasn't led to yet. While it is held it shows
 * the way, and beeps faster the closer it gets. Sneaking switches to another signal: the other country's,
 * or those of the main labs and Crane Tower for players who found the keys to them.
 */
public class LabTracker extends Item {

    // --- Tune these to taste ---
    private static final int BEEP_RANGE = 250; // blocks
    private static final int SLOWEST_BEEP = 50, FASTEST_BEEP = 5; // ticks between beeps
    private static final int FOUND_DEPTH = 14; // blocks below the entrance

    private static final String SIGNAL = "Nation", TARGET = "Target", FOUND = "Found";
    // Clockwise, from straight ahead. The game's font has no good diagonal ones.
    private static final String[] ARROWS = {"\u2191", "\u2191\u2192", "\u2192", "\u2193\u2192", "\u2193", "\u2190\u2193", "\u2190", "\u2190\u2191"};

    LabTracker(Properties properties) {
        super(properties);
    }

    private static Signal signal(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return Signal.values()[tag == null ? 0 : Mth.clamp(tag.getInt(SIGNAL), 0, Signal.values().length - 1)];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level world, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(world instanceof ServerLevel level)) return InteractionResultHolder.success(stack);

        CompoundTag tag = stack.getOrCreateTag();
        if (player.isSecondaryUseActive()) tag.putInt(SIGNAL, signal(stack).next(player).ordinal());
        Signal signal = signal(stack);
        tag.remove(TARGET);
        player.displayClientMessage(Component.translatable("message.nukemod.tracker.searching", signal.displayName()), true);
        level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5f, 0.8f);
        player.getCooldowns().addCooldown(this, 30);
        SecretLabs.search(level, player.blockPosition(), signal, tag.getLongArray(FOUND), lab -> answer(player, stack, signal, lab));
        return InteractionResultHolder.consume(stack);
    }

    private static void answer(Player player, ItemStack stack, Signal signal, @Nullable BlockPos lab) {
        if (stack.isEmpty() || signal(stack) != signal || player.isRemoved()) return; // switched in the meantime
        if (lab == null) {
            player.displayClientMessage(Component.translatable("message.nukemod.tracker.none", signal.displayName()), true);
        } else {
            stack.getOrCreateTag().putLong(TARGET, lab.asLong());
            show(player, signal, lab);
        }
        player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.5f, lab == null ? 0.5f : 1.2f);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        CompoundTag tag = stack.getTag();
        if (!(entity instanceof ServerPlayer player) || tag == null || !tag.contains(TARGET)) return;
        if (!selected && player.getOffhandItem() != stack || level.dimension() != Level.OVERWORLD) return;

        BlockPos lab = BlockPos.of(tag.getLong(TARGET));
        double distance = Math.hypot(lab.getX() + 0.5 - player.getX(), lab.getZ() + 0.5 - player.getZ());
        Signal signal = signal(stack);
        // Labs are below the ground, but the tower isn't
        if (signal == Signal.CRANE_TOWER ? distance < 10 : distance < 24 && player.getY() < lab.getY() - FOUND_DEPTH) {
            long[] found = tag.getLongArray(FOUND);
            found = Arrays.copyOf(found, found.length + 1);
            found[found.length - 1] = lab.asLong();
            tag.put(FOUND, new LongArrayTag(found));
            tag.remove(TARGET);
            player.displayClientMessage(Component.translatable(signal.isSmallLab() ? "message.nukemod.tracker.found" : "message.nukemod.tracker.reached", signal.displayName()), true);
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
            return;
        }
        long time = level.getGameTime();
        if (time % 5 == 0) show(player, signal, lab);
        int pause = (int) Mth.clampedMap(distance, 0, BEEP_RANGE, FASTEST_BEEP, SLOWEST_BEEP);
        if (distance < BEEP_RANGE && time % pause == 0) player.playNotifySound(SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.PLAYERS, 0.25f, 1.6f);
    }

    private static void show(Player player, Signal signal, BlockPos lab) {
        double dx = lab.getX() + 0.5 - player.getX(), dz = lab.getZ() + 0.5 - player.getZ();
        int distance = (int) Math.hypot(dx, dz);
        if (distance < 4) {
            player.displayClientMessage(Component.translatable("message.nukemod.tracker.here", signal.displayName()), true);
            return;
        }
        double turn = Math.toDegrees(Math.atan2(-dx, dz)) - player.getYRot();
        String arrow = ARROWS[Math.floorMod(Math.round(turn / 45), 8)];
        player.displayClientMessage(Component.translatable("message.nukemod.tracker.signal", signal.displayName(),
                Component.literal(arrow).withStyle(ChatFormatting.BOLD, ChatFormatting.WHITE), distance), true);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.nukemod.lab_tracker.tooltip.signal", signal(stack).displayName()).withStyle(ChatFormatting.GRAY));
        for (int line = 1; line <= 3; line++) {
            tooltip.add(Component.translatable("item.nukemod.lab_tracker.tooltip." + line).withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
