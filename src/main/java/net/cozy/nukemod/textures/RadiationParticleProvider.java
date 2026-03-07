package net.cozy.nukemod.textures;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

// Factory/provider class that creates instances of the RadiationParticle when requested by the client.
public class RadiationParticleProvider implements ParticleProvider<SimpleParticleType> {

    private final SpriteSet sprites;

    public RadiationParticleProvider(SpriteSet sprites) {
        this.sprites = sprites;
    }

    @Override
    public Particle createParticle(SimpleParticleType type, ClientLevel level,
                                   double x, double y, double z,
                                   double xd, double yd, double zd) {

        RadiationParticle particle = new RadiationParticle(level, x, y, z, xd, yd, zd);
        particle.selectSprite(this.sprites);
        return particle;
    }
}
