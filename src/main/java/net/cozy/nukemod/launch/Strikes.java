package net.cozy.nukemod.launch;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** The missiles on their way in one dimension, and the explosions still spreading. Saved with the world. */
public final class Strikes extends SavedData {

    private static final String NAME = NukeMod.MOD_ID + "_strikes";
    private static final int WARNED = 1000;  // blocks from the target within which players see the countdown
    private static final int SIREN = 400;    // and hear the siren
    private static final int TICKET_TICKS = 200;
    // Keeps the target loaded, even if nobody is there
    private static final TicketType<ChunkPos> TICKET = TicketType.create(NAME, Comparator.comparingLong(ChunkPos::toLong), TICKET_TICKS);

    private static final class Strike {
        final int x, z;
        int ticksLeft;
        @Nullable UUID owner;
        @Nullable BigBlast blast; // once it has gone off

        Strike(int x, int z, int ticksLeft) {
            this.x = x;
            this.z = z;
            this.ticksLeft = ticksLeft;
        }
    }

    private final List<Strike> strikes = new ArrayList<>();

    private Strikes() {
    }

    private Strikes(CompoundTag tag) {
        for (Tag each : tag.getList("Strikes", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) each;
            Strike strike = new Strike(saved.getInt("X"), saved.getInt("Z"), saved.getInt("TicksLeft"));
            if (saved.hasUUID("Owner")) strike.owner = saved.getUUID("Owner");
            if (saved.contains("Blast")) strike.blast = BigBlast.load(saved.getCompound("Blast"));
            strikes.add(strike);
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Strike strike : strikes) {
            CompoundTag saved = new CompoundTag();
            saved.putInt("X", strike.x);
            saved.putInt("Z", strike.z);
            saved.putInt("TicksLeft", strike.ticksLeft);
            if (strike.owner != null) saved.putUUID("Owner", strike.owner);
            if (strike.blast != null) saved.put("Blast", strike.blast.save());
            list.add(saved);
        }
        tag.put("Strikes", list);
        return tag;
    }

    static Strikes get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(Strikes::new, Strikes::new, NAME);
    }

    void launch(ServerLevel level, int x, int z, int ticks, @Nullable ServerPlayer owner) {
        Strike strike = new Strike(x, z, Math.max(NuclearMissile.FALL_TICKS + 20, ticks));
        if (owner != null) strike.owner = owner.getUUID();
        strikes.add(strike);
        setDirty();
        Component message = owner == null
                ? Component.translatable("message.nukemod.launch.unknown", x, z, strike.ticksLeft / 20)
                : Component.translatable("message.nukemod.launch.by", owner.getDisplayName(), x, z, strike.ticksLeft / 20);
        for (ServerPlayer player : level.players()) player.sendSystemMessage(message.copy().withStyle(ChatFormatting.RED));
    }

    private void tick(ServerLevel level) {
        if (strikes.isEmpty()) return;
        setDirty();
        for (Strike strike : List.copyOf(strikes)) {
            int reach = BigBlast.reach(Config.launchRadius);
            if (level.getGameTime() % (TICKET_TICKS / 4) == 0 || strike.ticksLeft == 1) {
                ChunkPos chunk = new ChunkPos(strike.x >> 4, strike.z >> 4);
                level.getChunkSource().addRegionTicket(TICKET, chunk, (reach >> 4) + 2, chunk);
            }
            if (strike.blast != null) {
                if (strike.blast.spread(level)) strikes.remove(strike);
                continue;
            }
            strike.ticksLeft--;
            if (strike.ticksLeft == NuclearMissile.FALL_TICKS) NuclearMissile.fall(level, strike.x, height(level, strike), strike.z);
            if (strike.ticksLeft <= 0) {
                ServerPlayer owner = strike.owner == null ? null : level.getServer().getPlayerList().getPlayer(strike.owner);
                strike.blast = BigBlast.detonate(level, strike.x, strike.z, Config.launchRadius, owner);
            } else {
                warn(level, strike);
            }
        }
    }

    private static int height(ServerLevel level, Strike strike) {
        level.getChunk(strike.x >> 4, strike.z >> 4); // so that it knows its height
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, strike.x, strike.z);
    }

    private static void warn(ServerLevel level, Strike strike) {
        double danger = BigBlast.dangerRadius(Config.launchRadius);
        for (ServerPlayer player : level.players()) {
            double distance = Math.hypot(player.getX() - strike.x, player.getZ() - strike.z);
            if (distance < SIREN && strike.ticksLeft % 3 == 0) {
                float pitch = 1 + 0.45f * Mth.sin(strike.ticksLeft * Mth.TWO_PI / 80); // howls up and down every four seconds
                player.playNotifySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.BLOCKS, (float) (1 - distance / SIREN * 0.8), pitch + 0.4f);
            }
            if (distance < WARNED && strike.ticksLeft % 10 == 0) {
                boolean run = distance < danger;
                player.displayClientMessage(Component.translatable(run ? "message.nukemod.launch.run" : "message.nukemod.launch.countdown",
                        Mth.ceil(strike.ticksLeft / 20f), (int) distance).withStyle(run ? ChatFormatting.RED : ChatFormatting.YELLOW), true);
            }
        }
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
    static final class Events {
        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) get(level).tick(level);
        }
    }
}
