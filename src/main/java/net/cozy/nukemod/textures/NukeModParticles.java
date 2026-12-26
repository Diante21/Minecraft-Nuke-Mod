package net.cozy.nukemod.textures;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Mod particle type registrations.
 */
public class NukeModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, NukeMod.MOD_ID);

    public static final RegistryObject<SimpleParticleType> RADIATION =
            PARTICLES.register("radiation", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> MUSHROOM_SMOKE =
            PARTICLES.register("mushroom_smoke", () -> new SimpleParticleType(true));

    public static void register(IEventBus eventBus) {
        PARTICLES.register(eventBus);
    }
}

