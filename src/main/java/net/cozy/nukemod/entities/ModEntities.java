package net.cozy.nukemod.entities;

import net.cozy.nukemod.nn.zombies.SmartZombieEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;


@Mod.EventBusSubscriber(modid = net.cozy.nukemod.NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
        DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, net.cozy.nukemod.NukeMod.MOD_ID);

    public static final RegistryObject<EntityType<SmartZombieEntity>> SMART_ZOMBIE =
            ENTITY_TYPES.register("smart_zombie",
                    () -> EntityType.Builder
                            .<SmartZombieEntity>of(SmartZombieEntity::new, MobCategory.MONSTER)
                            .sized(0.6f, 1.95f)
                            .build("smart_zombie"));


    public static void register(IEventBus eventBus) {
        ENTITY_TYPES.register(eventBus);
    }
}
