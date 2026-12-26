package net.cozy.nukemod.guide;

import net.cozy.nukemod.NukeMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Tells the server that a player talks to a guide, who stands too far away for an ordinary click. */
public final class GuideNetwork {

    static final double REACH = 12;

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MOD_ID, "guide"), () -> VERSION, VERSION::equals, VERSION::equals);

    private GuideNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(TalkPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TalkPacket::write).decoder(TalkPacket::read).consumerMainThread(TalkPacket::handle).add();
    }

    static void talkTo(WastelandGuide guide) {
        CHANNEL.sendToServer(new TalkPacket(guide.getId()));
    }

    record TalkPacket(int guide) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeVarInt(guide);
        }

        static TalkPacket read(FriendlyByteBuf buffer) {
            return new TalkPacket(buffer.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player != null && !player.isSpectator() && player.level().getEntity(guide) instanceof WastelandGuide target
                    && target.distanceTo(player) < REACH + 3) {
                GuideTalk.answer(player, target);
            }
            context.get().setPacketHandled(true);
        }
    }
}
