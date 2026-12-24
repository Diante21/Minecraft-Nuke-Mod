package net.cozy.nukemod.wasteland.storm;

import com.mojang.blaze3d.shaders.FogShape;
import net.cozy.nukemod.NukeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** The look and sound of a rad storm: a dark green sky, thick haze, blowing ash and howling wind. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
public final class StormClient {

    // --- Tune these to taste ---
    private static final float WARNING_STRENGTH = 0.4f; // how much of the storm's look shows while it approaches
    private static final float RED = 0.30f, GREEN = 0.42f, BLUE = 0.10f;
    private static final float VIEW = 0.6f;             // how far you can see, compared to normal
    private static final int ASH_PER_TICK = 14;

    private static RadStorm.Phase phase = RadStorm.Phase.CALM;
    private static int ticksLeft;
    private static float strength; // 0 is calm and 1 is the middle of a storm
    private static float oldStrength;
    private static Wind wind;

    private StormClient() {
    }

    static void receive(RadStorm.Phase newPhase, int newTicksLeft) {
        phase = newPhase;
        ticksLeft = newTicksLeft;
    }

    private static boolean isHere(@Nullable Level level) {
        return level != null && level.dimension() == Level.OVERWORLD;
    }

    /** The Geiger counter also picks up a storm that is still on its way. */
    public static float geiger() {
        if (phase != RadStorm.Phase.WARNING || !isHere(Minecraft.getInstance().level)) return 0;
        return 0.3f + 2.5f * (1 - Mth.clamp(ticksLeft / (float) RadStorm.WARNING_TICKS, 0, 1));
    }

    /** A line for below the radiation bar, or null. */
    @Nullable
    public static Component status(LocalPlayer player) {
        if (phase == RadStorm.Phase.CALM || !isHere(player.level())) return null;
        if (phase == RadStorm.Phase.WARNING) {
            int seconds = ticksLeft / 20;
            return Component.translatable("hud.nukemod.storm.warning", seconds / 60, String.format("%02d", seconds % 60))
                    .withStyle(ChatFormatting.YELLOW);
        }
        return RadStorm.isOutside(player) ? Component.translatable("hud.nukemod.storm.outside").withStyle(ChatFormatting.RED)
                : Component.translatable("hud.nukemod.storm.sheltered").withStyle(ChatFormatting.GREEN);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        phase = RadStorm.Phase.CALM;
        strength = oldStrength = 0;
        wind = null;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null || minecraft.isPaused()) return;

        if (ticksLeft > 0) ticksLeft--;
        float goal = !isHere(minecraft.level) || phase == RadStorm.Phase.CALM ? 0 : phase == RadStorm.Phase.STORM ? 1 : WARNING_STRENGTH;
        oldStrength = strength;
        strength = Mth.approach(strength, goal, goal > strength ? 0.005f : 0.002f);
        if (strength == 0) return;

        blowAsh(minecraft.level, player);
        if (wind == null || wind.isStopped()) {
            wind = new Wind();
            minecraft.getSoundManager().play(wind);
        }
    }

    private static void blowAsh(ClientLevel level, LocalPlayer player) {
        RandomSource random = level.random;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < ASH_PER_TICK * strength; i++) {
            double x = player.getX() + Mth.nextDouble(random, -16, 16);
            double y = player.getEyeY() + Mth.nextDouble(random, -4, 12);
            double z = player.getZ() + Mth.nextDouble(random, -16, 16);
            if (!RadStorm.isOutside(level, pos.set(x, y, z))) continue;
            level.addParticle(i % 3 == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH, x, y, z, 0, 0, 0);
        }
    }

    // ---------------------------------------------------------------- sky

    private static float strength(double partialTick) {
        return isHere(Minecraft.getInstance().level) ? (float) Mth.lerp(partialTick, oldStrength, strength) : 0;
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float amount = strength(event.getPartialTick());
        if (amount == 0 || event.getCamera().getFluidInCamera() != FogType.NONE) return;
        ClientLevel level = Minecraft.getInstance().level;
        float day = Mth.clamp(Mth.cos(level.getTimeOfDay((float) event.getPartialTick()) * Mth.TWO_PI) * 2 + 0.5f, 0.12f, 1);
        float flash = level.getSkyFlashTime() > 0 ? 0.3f : 0; // lightning lights up the clouds
        event.setRed(Mth.lerp(amount, event.getRed(), RED * day + flash));
        event.setGreen(Mth.lerp(amount, event.getGreen(), GREEN * day + flash));
        event.setBlue(Mth.lerp(amount, event.getBlue(), BLUE * day + flash));
    }

    // After the everyday haze of the wasteland, which this makes thicker
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        float amount = strength(event.getPartialTick());
        if (amount == 0 || event.getType() != FogType.NONE) return;
        if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
            // The sky is a flat disc 16 blocks up, so this hides it behind the fog's color
            event.setNearPlaneDistance(0);
            event.setFarPlaneDistance(Mth.lerp(amount, Math.min(event.getFarPlaneDistance(), 100), 12));
        } else {
            event.setNearPlaneDistance(event.getNearPlaneDistance() * (1 - 0.85f * amount));
            event.setFarPlaneDistance(event.getFarPlaneDistance() * Mth.lerp(amount, 1, VIEW));
        }
        event.setFogShape(FogShape.CYLINDER);
        event.setCanceled(true); // tells Forge to use the values set here
    }

    // ---------------------------------------------------------------- wind

    private static final class Wind extends AbstractTickableSoundInstance {

        private Wind() {
            super(SoundEvents.ELYTRA_FLYING, SoundSource.WEATHER, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0;
            pitch = 0.6f;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player == null || strength == 0) {
                stop();
                return;
            }
            float gust = 0.75f + 0.25f * Mth.sin(player.tickCount * 0.05f) * Mth.sin(player.tickCount * 0.017f);
            float goal = strength * gust * (RadStorm.isOutside(player) ? 0.6f : 0.18f);
            volume = Mth.lerp(0.08f, volume, goal);
            pitch = 0.55f + 0.2f * gust;
        }
    }
}
