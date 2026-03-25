// Copyright (c) 2024 Cozy Studios, All Rights Reserved

package net.cozy.nukemod.sounds;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, NukeMod.MOD_ID);

    public static final RegistryObject<SoundEvent> GEIGER_TICK =
        SOUND_EVENTS.register("geiger_tick",
                () -> SoundEvent.createVariableRangeEvent(
                        ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, "geiger_tick")));

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
