package net.cozy.nukemod.wasteland.storm;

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

/** Tells players about the storm, so their sky can show it. */
public final class StormNetwork {

    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NukeMod.MOD_ID, "storm"), () -> VERSION, VERSION::equals, VERSION::equals);

    private StormNetwork() {
    }

    public static void register() {
        CHANNEL.messageBuilder(StormPacket.class, 0)
                .encoder(StormPacket::write)
                .decoder(StormPacket::read)
                .consumerMainThread(StormPacket::handle)
                .add();
    }

    static void sync(ServerPlayer player, RadStorm storm) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new StormPacket(storm.phase(), storm.ticksLeft()));
    }

    record StormPacket(RadStorm.Phase phase, int ticksLeft) {
        void write(FriendlyByteBuf buffer) {
            buffer.writeEnum(phase);
            buffer.writeVarInt(ticksLeft);
        }

        static StormPacket read(FriendlyByteBuf buffer) {
            return new StormPacket(buffer.readEnum(RadStorm.Phase.class), buffer.readVarInt());
        }

        void handle(Supplier<NetworkEvent.Context> context) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> StormClient.receive(phase, ticksLeft));
            context.get().setPacketHandled(true);
        }
    }
}
