package net.cozy.nukemod.materials;

import net.cozy.nukemod.radiation.RadiationItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/** An arrow that irradiates what it hits. */
public class TrinititeArrowItem extends ArrowItem {

    private static final int SECONDS = 5;
    private static final int DAMAGE = 2; // per second

    public TrinititeArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack stack, LivingEntity shooter) {
        Arrow arrow = new Arrow(level, shooter) {
            @Override
            protected ItemStack getPickupItem() {
                return new ItemStack(TrinititeArrowItem.this);
            }
        };
        arrow.addEffect(new MobEffectInstance(RadiationItems.IRRADIATED.get(), SECONDS * 20, DAMAGE - 1));
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.nukemod.irradiates", DAMAGE, SECONDS).withStyle(ChatFormatting.GREEN));
    }
}
