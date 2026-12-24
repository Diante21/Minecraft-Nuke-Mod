package net.cozy.nukemod.radiation;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.cozy.nukemod.NukeMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.function.BiConsumer;

/**
 * /radiation get [player], /radiation set &lt;players&gt; &lt;rads&gt;, /radiation add &lt;players&gt; &lt;rads&gt;.
 * Needs cheats, like other game-changing commands.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class RadiationCommand {

    private RadiationCommand() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("radiation")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("get")
                        .executes(context -> get(context, context.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(context -> get(context, EntityArgument.getPlayer(context, "player")))))
                .then(change("set", Radiation::setDose))
                .then(change("add", Radiation::addDose)));
    }

    private static int get(CommandContext<CommandSourceStack> context, ServerPlayer player) {
        int rads = Math.round(Radiation.getDose(player));
        context.getSource().sendSuccess(() -> Component.translatable("commands.nukemod.radiation.get",
                player.getDisplayName(), rads), false);
        return rads;
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> change(
            String name, BiConsumer<ServerPlayer, Float> action) {
        return Commands.literal(name).then(Commands.argument("players", EntityArgument.players())
                .then(Commands.argument("rads", FloatArgumentType.floatArg(-Radiation.MAX_DOSE, Radiation.MAX_DOSE))
                        .executes(context -> {
                            Collection<ServerPlayer> players = EntityArgument.getPlayers(context, "players");
                            float rads = FloatArgumentType.getFloat(context, "rads");
                            for (ServerPlayer player : players) action.accept(player, rads);
                            context.getSource().sendSuccess(() -> Component.translatable(
                                    "commands.nukemod.radiation." + name, players.size()), true);
                            return players.size();
                        })));
    }
}
