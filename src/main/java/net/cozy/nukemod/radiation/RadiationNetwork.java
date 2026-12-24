package net.cozy.nukemod.radiation;

import net.cozy.nukemod.NukeMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** Sends each player their own dose, so their screen can show it. */
public final class RadiationNetwork {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MOD_ID, "radiation"), () -> VERSION, VERSION::equals, VERSION::equals);

    private RadiationNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(DosePacket.class, 0)
                .encoder(DosePacket::write)
                .decoder(DosePacket::read)
                .consumerMainThread(DosePacket::handle)
                .add();
    }

    static void sync(ServerPlayer player, float dose, float rate) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DosePacket(dose, rate));
    }

    record DosePacket(float dose, float rate) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeFloat(dose);
            buffer.writeFloat(rate);
        }

        static DosePacket read(FriendlyByteBuf buffer) {
            return new DosePacket(buffer.readFloat(), buffer.readFloat());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RadiationHud.receive(dose, rate));
            context.get().setPacketHandled(true);
        }
    }
}
