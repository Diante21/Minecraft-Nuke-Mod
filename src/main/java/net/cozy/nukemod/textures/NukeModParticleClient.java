package net.cozy.nukemod.textures;
import net.cozy.nukemod.NukeMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
/**
 * Client-only: bind particle types to their factories/providers.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NukeModParticleClient {
    private NukeModParticleClient() {
    }
    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(NukeModParticles.RADIATION.get(), RadiationParticleProvider::new);
    }
}
