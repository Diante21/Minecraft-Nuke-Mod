package net.cozy.nukemod.radiation;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.powerarmor.PowerArmorClient;
import net.cozy.nukemod.sounds.ModSounds;
import net.cozy.nukemod.wasteland.storm.StormClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The radiation meter in the top-left corner, and the Geiger counter that clicks faster the more
 * radiation you are taking in.
 */
public final class RadiationHud {

    private static final ResourceLocation ICON = new ResourceLocation(NukeMod.MOD_ID, "textures/gui/radiation.png");
    private static final int X = 6;
    private static final int Y = 6;
    private static final int BAR_WIDTH = 101;
    private static final int[] STAGE_COLORS = {0xFF5FD03A, 0xFFD6D02A, 0xFFE8962A, 0xFFE0502A, 0xFFC0182A};

    private static float dose;
    private static float rate;
    private static float shownDose;

    private RadiationHud() {
    }

    static void receive(float newDose, float newRate) {
        dose = newDose;
        rate = newRate;
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Registration {
        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("radiation", RadiationHud::render);
        }
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
    public static final class Ticks {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player == null || minecraft.isPaused()) return;

            shownDose += (dose - shownDose) * 0.15f;
            // The Geiger counter
            float clicks = Math.max(rate, StormClient.geiger());
            if (clicks > 0.05f && player.getRandom().nextFloat() < Math.min(0.85f, 0.03f + clicks * 0.035f)) {
                player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), ModSounds.GEIGER_TICK.get(),
                        SoundSource.PLAYERS, 0.25f, 0.85f + player.getRandom().nextFloat() * 0.3f, false);
            }
        }
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.options.hideGui || !gui.shouldDrawSurvivalElements()
                || minecraft.options.renderDebug) {
            return;
        }
        Font font = minecraft.font;
        int stage = Radiation.getStage(dose);

        // Title line: icon, dose and how fast it is changing
        graphics.blit(ICON, X, Y, 0, 0, 9, 9, 9, 9);
        graphics.drawString(font, Component.translatable("hud.nukemod.rads", Math.round(shownDose)), X + 12, Y + 1, 0xFFFFFF);
        String change = rate > 0 ? String.format("+%.1f/s", rate) : dose > 0 ? "-0.1/s" : "";
        int changeColor = rate > 0 ? (rate >= 5 ? 0xFF5544 : 0xFFDD55) : 0x77DD77;
        graphics.drawString(font, change, X + 12 + BAR_WIDTH - 10 - font.width(change), Y + 1, changeColor);

        // The bar, with a mark at each stage
        int barY = Y + 12;
        int filled = Math.round(Mth.clamp(shownDose / Radiation.MAX_DOSE, 0, 1) * (BAR_WIDTH - 2));
        int color = STAGE_COLORS[stage];
        if (rate > 0 && (player.tickCount / 5) % 2 == 0) color = brighten(color);
        graphics.fill(X, barY, X + BAR_WIDTH, barY + 6, 0xC0101010);
        graphics.fill(X + 1, barY + 1, X + 1 + filled, barY + 5, color);
        for (int mark = 1; mark < 5; mark++) {
            int markX = X + 1 + (BAR_WIDTH - 2) * mark / 5;
            graphics.fill(markX, barY + 1, markX + 1, barY + 5, 0x80000000);
        }

        // Sickness and protection
        int lineY = barY + 9;
        if (stage > 0) {
            graphics.drawString(font, Component.translatable("hud.nukemod.stage." + stage), X, lineY, STAGE_COLORS[stage]);
            lineY += 10;
        }
        MobEffectInstance radX = player.getEffect(RadiationItems.RAD_RESISTANCE.get());
        if (radX != null) {
            int seconds = radX.getDuration() / 20;
            graphics.drawString(font, Component.translatable("hud.nukemod.rad_x", seconds / 60, String.format("%02d", seconds % 60)),
                    X, lineY, 0xE8A23A);
            lineY += 10;
        }
        Component power = PowerArmorClient.status(player);
        if (power != null) {
            graphics.drawString(font, power, X, lineY, 0xFFFFFF);
            lineY += 10;
        }
        Component storm = StormClient.status(player);
        if (storm != null) graphics.drawString(font, storm, X, lineY, 0xFFFFFF);
    }

    private static int brighten(int color) {
        int r = Math.min(255, ((color >> 16) & 0xFF) + 50);
        int g = Math.min(255, ((color >> 8) & 0xFF) + 50);
        int b = Math.min(255, (color & 0xFF) + 50);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
