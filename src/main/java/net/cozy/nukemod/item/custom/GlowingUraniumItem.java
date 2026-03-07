package net.cozy.nukemod.item.custom;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraftforge.common.property.Properties;

public class GlowingUraniumItem extends Item {

    public GlowingUraniumItem(Properties pProperties) {
        super(pProperties);
    }


    @Override
    public InteractionResult useOn(UseOnContext pContext) {
        // You can add custom behavior here when the item is used on a block
        return super.useOn(pContext);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true; // This makes the item always have the enchanted "glint" effect
    }


}
