package net.cozy.nukemod.radiation;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import java.util.List;
import javax.annotation.Nullable;

/** Taken like food or a drink, even when you aren't hungry. */
public abstract class Medicine extends Item {
    private final UseAnim animation;
    private final int useTicks;

    protected Medicine(Properties properties, UseAnim animation, int useTicks) {
        super(properties);
        this.animation = animation;
        this.useTicks = useTicks;
    }

    protected abstract void apply(ServerPlayer player);

    protected ItemStack leftover() {
        return ItemStack.EMPTY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            apply(player);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        if (entity instanceof Player player && player.getAbilities().instabuild) return stack;

        stack.shrink(1);
        ItemStack leftover = leftover();
        if (stack.isEmpty()) return leftover;
        if (!leftover.isEmpty() && entity instanceof Player player && !player.getInventory().add(leftover)) {
            player.drop(leftover, false);
        }
        return stack;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return animation;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return useTicks;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".tooltip").withStyle(ChatFormatting.GRAY));
    }
}
