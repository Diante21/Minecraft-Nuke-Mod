package net.cozy.nukemod.guide;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.creatures.CreatureTypes;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Makes sure every player has exactly one guide nearby, in any dimension and after dying.
 * /guide dismiss sends him away, /guide call brings him back. Neither needs cheats.
 */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
public final class Guides {

    private static final int ARRIVES_AFTER = 60; // ticks after joining, so that his greeting isn't missed
    private static final String TAG = "NukeModGuide";
    private static final String DISMISSED = "Dismissed";

    private static final Map<UUID, WastelandGuide> GUIDES = new HashMap<>();

    private Guides() {
    }

    /** What the guide remembers about a player. Survives death. */
    static CompoundTag memory(Player player) {
        CompoundTag all = player.getPersistentData();
        if (!all.contains(Player.PERSISTED_NBT_TAG)) all.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag kept = all.getCompound(Player.PERSISTED_NBT_TAG);
        if (!kept.contains(TAG)) kept.put(TAG, new CompoundTag());
        return kept.getCompound(TAG);
    }

    /** Makes this the player's guide, in place of any other. */
    static void adopt(ServerPlayer player, WastelandGuide guide) {
        WastelandGuide old = GUIDES.put(player.getUUID(), guide);
        if (old != null && old != guide) old.discard();
        guide.setOwner(player);
        memory(player).remove(DISMISSED);
    }

    private static void dismiss(ServerPlayer player) {
        memory(player).putBoolean(DISMISSED, true);
        WastelandGuide guide = GUIDES.remove(player.getUUID());
        if (guide != null) guide.discard();
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.side != LogicalSide.SERVER || event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player) || player.tickCount < ARRIVES_AFTER || player.tickCount % 10 != 0) return;
        WastelandGuide guide = GUIDES.get(player.getUUID());
        if (!Config.guideEnabled) {
            if (guide != null) GUIDES.remove(player.getUUID()).discard();
            return;
        }
        if (!player.isAlive() || player.isSpectator() || memory(player).getBoolean(DISMISSED)) return;
        if (guide == null || guide.isRemoved() || guide.level() != player.level() || guide.getOwner() != player) {
            guide = arrive(player);
        }
        if (guide != null) GuideTalk.watch(player, guide);
    }

    private static WastelandGuide arrive(ServerPlayer player) {
        WastelandGuide guide = CreatureTypes.GUIDE.get().create(player.serverLevel());
        if (guide == null) return null;
        Vec3 spot = WastelandGuide.findSpot(player.serverLevel(), player, guide);
        if (spot == null) return null; // no room, try again soon
        Vec3 toPlayer = player.position().subtract(spot);
        float yaw = (float) Math.toDegrees(Math.atan2(-toPlayer.x, toPlayer.z));
        guide.moveTo(spot.x, spot.y, spot.z, yaw, 0);
        guide.yBodyRot = guide.yHeadRot = yaw;
        adopt(player, guide);
        player.serverLevel().addFreshEntity(guide);
        return guide;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GUIDES.clear();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("guide")
                .then(Commands.literal("dismiss").executes(context -> {
                    dismiss(context.getSource().getPlayerOrException());
                    context.getSource().sendSuccess(() -> Component.translatable("commands.nukemod.guide.dismiss"), false);
                    return 1;
                }))
                .then(Commands.literal("call").executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    memory(player).remove(DISMISSED);
                    if (!Config.guideEnabled || arrive(player) == null) {
                        context.getSource().sendFailure(Component.translatable("commands.nukemod.guide.no_room"));
                        return 0;
                    }
                    context.getSource().sendSuccess(() -> Component.translatable("commands.nukemod.guide.call"), false);
                    return 1;
                })));
    }
}
