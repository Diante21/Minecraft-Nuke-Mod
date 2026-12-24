package net.cozy.nukemod.reactor.client;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.reactor.ReactorMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public class ReactorScreen extends AbstractContainerScreen<ReactorMenu> {

    private static final ResourceLocation TEXTURE = new ResourceLocation(NukeMod.MOD_ID, "textures/gui/breeder_reactor.png");

    public ReactorScreen(ReactorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(8, 17, 16, 32, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("gui.nukemod.reactor.water",
                    String.format("%.1f", menu.waterBuckets())), mouseX, mouseY);
        } else if (isHovering(152, 17, 14, 52, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("gui.nukemod.reactor.heat",
                    Math.round(menu.heat() * 100)), mouseX, mouseY);
        }
    }

    // The filled-in gauges are to the right of the background in the texture
    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int water = Mth.ceil(menu.water() * 32);
        graphics.blit(TEXTURE, leftPos + 8, topPos + 17 + 32 - water, 176, 32 - water, 16, water);
        int heat = Mth.ceil(menu.heat() * 52);
        graphics.blit(TEXTURE, leftPos + 152, topPos + 17 + 52 - heat, 192, 52 - heat, 14, heat);
        graphics.blit(TEXTURE, leftPos + 76, topPos + 35, 176, 64, Math.round(menu.progress() * 24), 16);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = Component.translatable("gui.nukemod.reactor." + menu.status());
        graphics.drawString(font, status, 106 - font.width(status) / 2, 60, menu.isOverheating() ? 0xD02010 : 0x404040, false);
    }
}
