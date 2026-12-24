package net.cozy.nukemod.wasteland.storm;

import net.cozy.nukemod.NukeMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.BiConsumer;

/** /radstorm warn, /radstorm start, /radstorm stop and /radstorm when. Needs cheats. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class StormCommand {

    private StormCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("radstorm")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("warn").executes(context -> change(context.getSource(), "warn", RadStorm::warn)))
                .then(Commands.literal("start").executes(context -> change(context.getSource(), "start", RadStorm::start)))
                .then(Commands.literal("stop").executes(context -> change(context.getSource(), "stop", RadStorm::stop)))
                .then(Commands.literal("when").executes(context -> when(context.getSource()))));
    }

    private static int change(CommandSourceStack source, String name, BiConsumer<RadStorm, ServerLevel> action) {
        ServerLevel level = source.getServer().overworld();
        action.accept(RadStorm.get(level), level);
        source.sendSuccess(() -> Component.translatable("commands.nukemod.storm." + name), true);
        return 1;
    }

    private static int when(CommandSourceStack source) {
        RadStorm storm = RadStorm.get(source.getLevel());
        int minutes = Math.max(1, Math.round(storm.ticksLeft() / 1200f));
        source.sendSuccess(() -> Component.translatable("commands.nukemod.storm.when."
                + storm.phase().name().toLowerCase(java.util.Locale.ROOT), minutes), false);
        return minutes;
    }
}
