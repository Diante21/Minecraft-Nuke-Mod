package net.cozy.nukemod.materials;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

public class WastelandArmorItem extends ArmorItem {

    private final ArmorSet set;

    public WastelandArmorItem(ArmorSet set, Type type) {
        this(set, type, new Item.Properties());
    }

    protected WastelandArmorItem(ArmorSet set, Type type, Properties properties) {
        super(set, type, properties);
        this.set = set;
    }

    /** The share of outside radiation that this entity's armor blocks, from 0 to 1. */
    public static float shielding(LivingEntity wearer) {
        float total = 0;
        for (ItemStack stack : wearer.getArmorSlots()) {
            if (stack.getItem() instanceof WastelandArmorItem armor) total += armor.set.shielding;
        }
        return Math.min(1, total);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (set.shielding > 0) {
            tooltip.add(Component.translatable("tooltip.nukemod.shielding", Math.round(set.shielding * 100)).withStyle(ChatFormatting.GREEN));
        }
        if (set == ArmorSet.URANIUM || set == ArmorSet.PLUTONIUM) {
            tooltip.add(Component.translatable("tooltip.nukemod.lead_lined").withStyle(ChatFormatting.GRAY));
        }
    }
}
