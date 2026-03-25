// This class is responsible for registering the renderer for the Smart Zombie entity.
// It uses the vanilla ZombieRenderer, so the Smart Zombie will look identical to a regular zombie in terms of visuals.

package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.entities.ModEntities;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ZombieClientEventHandler {

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Reuse the vanilla zombie renderer — your zombie looks identical visually
        event.registerEntityRenderer(ModEntities.SMART_ZOMBIE.get(), ZombieRenderer::new);
    }
}
