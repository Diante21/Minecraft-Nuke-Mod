package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SmartZombieEventHandler {

    @SubscribeEvent
    public static void onEntitySpawn(MobSpawnEvent.FinalizeSpawn event) {
        if (event.getEntity() instanceof Zombie && !(event.getEntity() instanceof SmartZombieEntity)) {
            // Replace the default zombie with our smart zombie
            Level level = event.getEntity().level();

            SmartZombieEntity smart = new SmartZombieEntity(level);
            smart.moveTo(event.getX(), event.getY(), event.getZ(), event.getEntity().getYRot(), event.getEntity().getXRot());
            level.addFreshEntity(smart);

            // Cancel the vanilla zombie spawn and add our smart zombie to the world
            event.setResult(Event.Result.DENY);

            NukeMod.LOGGER.info("A Smart Zombie has spawned at {}", event.getEntity().blockPosition());
        }

    }



}
