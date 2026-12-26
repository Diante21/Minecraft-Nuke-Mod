package net.cozy.nukemod.launch;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Takes the order from the console, and shows the explosion to everyone who can see it. */
public final class LaunchNetwork {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MOD_ID, "launch"), () -> VERSION, VERSION::equals, VERSION::equals);

    private LaunchNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(OrderPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OrderPacket::write).decoder(OrderPacket::read).consumerMainThread(OrderPacket::handle).add();
        CHANNEL.messageBuilder(BlastPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BlastPacket::write).decoder(BlastPacket::read).consumerMainThread(BlastPacket::handle).add();
    }

    static void launch(BlockPos console, int x, int z) {
        CHANNEL.sendToServer(new OrderPacket(console, x, z));
    }

    static void showBlast(ServerPlayer player, BlockPos center, int radius) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BlastPacket(center, radius));
    }

    record OrderPacket(BlockPos console, int x, int z) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(console);
            buffer.writeVarInt(x);
            buffer.writeVarInt(z);
        }

        static OrderPacket read(FriendlyByteBuf buffer) {
            return new OrderPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            ServerPlayer player = context.get().getSender();
            if (player != null) LaunchConsoleBlock.launch(player, console, x, z);
            context.get().setPacketHandled(true);
        }
    }

    record BlastPacket(BlockPos center, int radius) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeBlockPos(center);
            buffer.writeVarInt(radius);
        }

        static BlastPacket read(FriendlyByteBuf buffer) {
            return new BlastPacket(buffer.readBlockPos(), buffer.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LaunchClient.explode(center, radius));
            context.get().setPacketHandled(true);
        }
    }
}
