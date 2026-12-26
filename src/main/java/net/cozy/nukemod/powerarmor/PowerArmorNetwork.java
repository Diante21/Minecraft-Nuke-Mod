package net.cozy.nukemod.powerarmor;

import net.cozy.nukemod.NukeMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Tells the server that a player wants to climb out. */
public final class PowerArmorNetwork {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MOD_ID, "power_armor"), () -> VERSION, VERSION::equals, VERSION::equals);

    private PowerArmorNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(ClimbOutPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClimbOutPacket::write).decoder(ClimbOutPacket::read).consumerMainThread(ClimbOutPacket::handle).add();
    }

    static void climbOut() {
        CHANNEL.sendToServer(new ClimbOutPacket());
    }

    record ClimbOutPacket() {
        void write(FriendlyByteBuf buffer) {
        }

        static ClimbOutPacket read(FriendlyByteBuf buffer) {
            return new ClimbOutPacket();
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player != null) PowerArmorSuit.climbOut(player);
            context.get().setPacketHandled(true);
        }
    }
}
