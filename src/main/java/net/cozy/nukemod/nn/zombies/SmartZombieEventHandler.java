package net.cozy.nukemod.nn.zombies;

import net.cozy.nukemod.NukeMod;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.entity.living.MobSpawnEvent;

@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SmartZombieEventHandler {

    @SubscribeEvent
    public static void onEntitySpawn(MobSpawnEvent.FinalizeSpawn event) {
        Mob original = event.getEntity();

        // Only replace plain zombies. Husks, drowned, zombie villagers etc. are left alone.
        if (original.getType() != EntityType.ZOMBIE) return;

        // Leave "/summon minecraft:zombie" alone so a vanilla zombie can still be created on purpose
        if (event.getSpawnType() == MobSpawnType.COMMAND) return;

        ServerLevelAccessor level = event.getLevel();

        SmartZombieEntity smart = new SmartZombieEntity(level.getLevel());
        smart.moveTo(event.getX(), event.getY(), event.getZ(), original.getYRot(), original.getXRot());

        // Give the smart zombie the usual spawn setup (random armor, baby chance, etc.)
        // Vanilla zombies already spawn in groups, so these must not each bring a pack as well.
        SpawnGroupData groupData = event.getSpawnType() == MobSpawnType.NATURAL
                ? new SmartZombieSpawning.PackMember(level.getRandom())
                : event.getSpawnData();
        ForgeEventFactory.onFinalizeSpawn(smart, level, event.getDifficulty(), event.getSpawnType(),
                groupData, event.getSpawnTag());

        // Skip the vanilla zombie's setup and stop it from entering the world
        event.setCanceled(true);
        event.setSpawnCancelled(true);

        level.addFreshEntityWithPassengers(smart);

        NukeMod.LOGGER.debug("A Smart Zombie has spawned at {}", smart.blockPosition());
    }
}
