package net.cozy.nukemod.launch;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.labs.LabItems;
import net.cozy.nukemod.textures.NukeModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** What an explosion looks and sounds like: a white flash, a mushroom cloud, and then the shock wave. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
public final class LaunchClient {

    private static final int CLOUD_TICKS = 160;      // how long it keeps growing
    private static final double SOUND_SPEED = 17;    // blocks per tick, as in real life
    private static final int FLASH_TICKS = 50, SHAKE_TICKS = 70;
    private static final double VISIBLE = 900;       // the flash fades out by this distance

    private static final class Cloud {
        final Vec3 at;
        final int radius;
        int age;

        Cloud(Vec3 at, int radius) {
            this.at = at;
            this.radius = radius;
        }
    }

    private static final List<Cloud> CLOUDS = new ArrayList<>();
    private static SpriteSet sprites;
    private static int flashTicks, shakeTicks;
    private static float flash, shake; // how strong they were at first

    private LaunchClient() {
    }

    static double dangerRadius() {
        return BigBlast.dangerRadius(Config.launchRadius);
    }

    static void explode(BlockPos center, int radius) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        Cloud cloud = new Cloud(Vec3.atCenterOf(center), radius);
        CLOUDS.add(cloud);
        flash = (float) Mth.clamp(1.15 - minecraft.player.position().distanceTo(cloud.at) / VISIBLE, 0, 1);
        flashTicks = FLASH_TICKS;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || minecraft.isPaused()) return;
        if (flashTicks > 0) flashTicks--;
        if (shakeTicks > 0) shakeTicks--;
        if (minecraft.level == null || minecraft.player == null) return;
        for (Cloud cloud : List.copyOf(CLOUDS)) {
            double distance = minecraft.player.position().distanceTo(cloud.at);
            if (cloud.age == (int) (distance / SOUND_SPEED)) bang(minecraft, cloud, distance);
            if (cloud.age < CLOUD_TICKS && sprites != null) grow(minecraft.level, cloud);
            if (++cloud.age > CLOUD_TICKS && cloud.age > distance / SOUND_SPEED + 1) CLOUDS.remove(cloud);
        }
    }

    private static void bang(Minecraft minecraft, Cloud cloud, double distance) {
        float loud = (float) Mth.clamp(1.3 - distance / 1500, 0.2, 1);
        // Right next to the ears, because sounds don't carry this far by themselves
        for (float pitch : new float[]{0.5f, 0.6f}) minecraft.player.playNotifySound(SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, loud, pitch);
        minecraft.player.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, loud, 0.5f);
        shake = (float) Mth.clamp(1.2 - distance / (cloud.radius * 14.0), 0, 1);
        shakeTicks = SHAKE_TICKS;
    }

    // A ring of dust along the ground, a stem that climbs, and a cap that rolls out at the top
    private static void grow(ClientLevel level, Cloud cloud) {
        RandomSource random = level.random;
        double r = cloud.radius, age = cloud.age, height = r * 2.6 * Math.min(1, age / 90);
        if (age < 30) for (int i = 0; i < 14; i++) {
            double turn = random.nextDouble() * Mth.TWO_PI;
            puff(level, cloud, turn, r * 0.3, 2, 1.1 * r / 32, 0.02, r * 0.16, 100);
        }
        for (int i = 0; i < 6; i++) { // the stem
            double y = random.nextDouble() * height;
            puff(level, cloud, random.nextDouble() * Mth.TWO_PI, r * (0.12 + 0.2 * Math.max(0, 1 - y / (r * 0.6))) * random.nextDouble() + r * 0.05, y, 0, 0.12, r * 0.15, 200);
        }
        double open = r * (0.25 + 0.85 * Math.min(1, age / 110));
        if (age > 8) for (int i = 0; i < 14; i++) { // the cap
            double up = random.nextDouble();
            puff(level, cloud, random.nextDouble() * Mth.TWO_PI, open * Math.sqrt(random.nextDouble()) * (1 - up * 0.5), height + r * 0.6 * up, 0.05, 0.1, r * 0.22, 220);
        }
    }

    private static void puff(ClientLevel level, Cloud cloud, double turn, double out, double up, double speed, double rise, double size, int lifetime) {
        double x = Math.cos(turn), z = Math.sin(turn);
        Minecraft.getInstance().particleEngine.add(new MushroomSmoke(level, cloud.at.x + x * out, cloud.at.y + up, cloud.at.z + z * out,
                x * speed, rise, z * speed, (float) (size * (0.75 + level.random.nextDouble() * 0.5)), lifetime + level.random.nextInt(60), sprites));
    }

    // Both respect the setting for distortion effects
    private static float effects() {
        return Minecraft.getInstance().options.screenEffectScale().get().floatValue();
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTicks <= 0) return;
        double time = shakeTicks - event.getPartialTick();
        float strength = shake * effects() * (float) (time / SHAKE_TICKS);
        event.setRoll(event.getRoll() + strength * 4 * (float) Math.sin(time * 1.9));
        event.setPitch(event.getPitch() + strength * 2.5f * (float) Math.sin(time * 2.7));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        CLOUDS.clear();
        flashTicks = shakeTicks = 0;
    }

    private static void renderFlash(ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height) {
        if (flashTicks <= 0) return;
        float left = (flashTicks - partialTick) / FLASH_TICKS;
        int alpha = (int) (255 * Mth.clamp(flash * (0.3f + 0.7f * effects()) * left * Mth.sqrt(Math.max(0, left)) * 1.2f, 0, 1));
        if (alpha > 3) graphics.fill(0, 0, width, height, alpha << 24 | 0xFFF8E0);
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Registration {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(LabItems.MISSILE.get(), MissileRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
            event.registerAboveAll("nuclear_flash", LaunchClient::renderFlash);
        }

        @SubscribeEvent
        public static void onRegisterParticles(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(NukeModParticles.MUSHROOM_SMOKE.get(), set -> {
                sprites = set;
                return (type, level, x, y, z, xd, yd, zd) -> new MushroomSmoke(level, x, y, z, xd, yd, zd, 3, 100, set);
            });
        }
    }
}
