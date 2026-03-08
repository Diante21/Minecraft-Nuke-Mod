package net.cozy.nukemod.textures;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;


// Custom particle class for the radiation effect. Extends TextureSheetParticle for sprite support.
public class RadiationParticle extends TextureSheetParticle {

    protected RadiationParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
        super(level, x, y, z, xd, yd, zd);

        this.xd = xd; // Horizontal velocity movement in the X direction
        this.yd = yd; // Vertical velocity movement in the Y direction
        this.zd = zd; // Forward/back velocity movement in the Z direction

        this.lifetime = 40; // 20 ticks = 1 second
        this.gravity = 0.0f; // No gravity so the particle doesn't fall
        this.quadSize *= 0.5f; // Size of the particle
    }

    /**
     * Called by the provider to assign the particle sprite from the registered SpriteSet.
     */
    public void selectSprite(SpriteSet sprites) {
        // TextureSheetParticle has an exposed helper that takes a SpriteSet in this mapping.
        this.setSpriteFromAge(sprites);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 240; // Full brightness (glow-like)
    }

    @Override
    public void tick() {
        super.tick();
        this.xd *= 0.95;
        this.yd += 0.002;
        this.zd *= 0.95;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }


    // In this workspace the Particle API is still showing the obfuscated method name.
    // Use the translucent particle sheet render type.

}
