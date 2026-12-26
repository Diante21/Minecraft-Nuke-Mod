package net.cozy.nukemod.launch;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.util.Mth;

/** One huge puff of a mushroom cloud. It glows at first, and turns to dark smoke. */
final class MushroomSmoke extends TextureSheetParticle {

    private final float size;

    MushroomSmoke(ClientLevel level, double x, double y, double z, double xd, double yd, double zd, float size, int lifetime, SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.size = size;
        this.lifetime = lifetime;
        hasPhysics = false;
        friction = 0.96f;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        pickSprite(sprites);
        color();
    }

    @Override
    public void tick() {
        super.tick();
        color();
    }

    private void color() {
        float t = Mth.clamp(age / 70f, 0, 1), gray = 0.2f + (float) ((x * 0.37 + z * 0.61) % 1 * 0.05);
        setColor(Mth.lerp(t, 1, gray + 0.05f), Mth.lerp(t, 0.72f, gray), Mth.lerp(t * 1.2f > 1 ? 1 : t * 1.2f, 0.3f, gray - 0.03f));
        alpha = Mth.clamp((lifetime - age) / 60f, 0, 1) * 0.95f;
    }

    @Override
    public float getQuadSize(float partialTick) {
        return size * Mth.clamp((age + partialTick) / 12f, 0.2f, 1) * (1 + (age + partialTick) / lifetime * 0.5f);
    }

    @Override
    protected int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public boolean shouldCull() {
        return false;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
