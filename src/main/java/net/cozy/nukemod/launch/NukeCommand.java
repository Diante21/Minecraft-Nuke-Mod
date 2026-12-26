package net.cozy.nukemod.launch;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.cozy.nukemod.NukeMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.ColumnPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** /nuke &lt;x&gt; &lt;z&gt; [seconds]: a missile without the console. Needs cheats. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class NukeCommand {

    private static final int SHORTEST = NuclearMissile.FALL_TICKS / 20 + 1;

    private NukeCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nuke")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("target", ColumnPosArgument.columnPos())
                        .executes(context -> launch(context.getSource(), ColumnPosArgument.getColumnPos(context, "target"), LaunchConsoleBlock.FLIGHT_SECONDS))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(SHORTEST, 3600))
                                .executes(context -> launch(context.getSource(), ColumnPosArgument.getColumnPos(context, "target"),
                                        IntegerArgumentType.getInteger(context, "seconds"))))));
    }

    private static int launch(CommandSourceStack source, ColumnPos target, int seconds) {
        if (source.getLevel().dimensionType().hasCeiling()) {
            source.sendFailure(Component.translatable("gui.nukemod.launch.no_sky"));
            return 0;
        }
        Strikes.get(source.getLevel()).launch(source.getLevel(), target.x(), target.z(), seconds * 20, source.getPlayer());
        return 1;
    }
}
