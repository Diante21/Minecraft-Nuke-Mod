package net.cozy.nukemod.wasteland.storm;

import net.cozy.nukemod.Config;
import net.cozy.nukemod.NukeMod;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerSleepInBedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Every few days a radioactive storm crosses the Overworld. It announces itself a minute ahead, then
 * irradiates everyone without a roof over their head. It is saved with the world.
 */
public final class RadStorm extends SavedData {

    public enum Phase { CALM, WARNING, STORM }

    /** Rads per second for anyone outside. */
    public static final float RADS_PER_SECOND = 5;

    // --- Tune these to taste (20 ticks are a second) ---
    static final int WARNING_TICKS = 60 * 20;
    private static final int FALLOUT_TICKS = 25 * 20; // from a nuclear explosion to the storm
    private static final int SHORTEST = 3 * 60 * 20;
    private static final int LONGEST = 5 * 60 * 20;
    private static final int DAY = 24000;
    private static final int CLEAR_AFTERWARDS = DAY / 2; // no ordinary rain for this long after a storm

    private static final String NAME = NukeMod.MOD_ID + "_rad_storm";

    private Phase phase = Phase.CALM;
    private int ticksLeft; // until the next phase

    private RadStorm(RandomSource random) {
        ticksLeft = calmTicks(random);
    }

    private RadStorm(CompoundTag tag) {
        phase = Phase.values()[Mth.clamp(tag.getInt("Phase"), 0, Phase.values().length - 1)];
        ticksLeft = tag.getInt("TicksLeft");
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("Phase", phase.ordinal());
        tag.putInt("TicksLeft", ticksLeft);
        return tag;
    }

    static RadStorm get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(RadStorm::new, () -> new RadStorm(overworld.random), NAME);
    }

    // ---------------------------------------------------------------- questions

    /** True while a storm is raging in this level. Only for the server's levels. */
    public static boolean isRaging(Level level) {
        return level instanceof ServerLevel server && level.dimension() == Level.OVERWORLD && get(server).phase == Phase.STORM;
    }

    /** True if nothing is overhead. Unlike rain, this also counts in deserts and snow. Glass is a roof. */
    public static boolean isOutside(Level level, BlockPos pos) {
        return pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
    }

    public static boolean isOutside(Player player) {
        return isOutside(player.level(), BlockPos.containing(player.getEyePosition()));
    }

    Phase phase() {
        return phase;
    }

    int ticksLeft() {
        return ticksLeft;
    }

    // ---------------------------------------------------------------- phases

    private static int calmTicks(RandomSource random) {
        return Math.max(WARNING_TICKS, (int) (DAY * Config.stormDays * Mth.nextDouble(random, 0.6, 1.4)));
    }

    private void tick(ServerLevel level) {
        if (phase == Phase.CALM) {
            boolean waiting = Config.stormsEnabled && level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE);
            if (!waiting || level.players().isEmpty()) return;
        } else if (phase == Phase.STORM && !(level.getLevelData().isRaining() && level.getLevelData().isThundering())) {
            stop(level); // someone used /weather
            return;
        }

        setDirty();
        if (--ticksLeft <= 0) {
            switch (phase) {
                case CALM -> warn(level);
                case WARNING -> start(level);
                case STORM -> stop(level);
            }
        } else if (phase == Phase.STORM) {
            StormEffects.tick(level);
        }
    }

    /** A nuclear explosion in the Overworld soon brings a storm with it, unless storms are turned off. */
    public static void fallout(ServerLevel level) {
        RadStorm storm = get(level);
        if (level.dimension() == Level.OVERWORLD && Config.stormsEnabled && (storm.phase == Phase.CALM || storm.phase == Phase.WARNING && storm.ticksLeft > FALLOUT_TICKS)) {
            storm.change(level, Phase.WARNING, FALLOUT_TICKS, "message.nukemod.storm.fallout", ChatFormatting.YELLOW);
        }
    }

    void warn(ServerLevel level) {
        change(level, Phase.WARNING, WARNING_TICKS, "message.nukemod.storm.warning", ChatFormatting.YELLOW);
    }

    void start(ServerLevel level) {
        int length = Mth.nextInt(level.random, SHORTEST, LONGEST);
        level.setWeatherParameters(0, length + 200, true, true);
        change(level, Phase.STORM, length, "message.nukemod.storm.start", ChatFormatting.RED);
    }

    void stop(ServerLevel level) {
        if (phase == Phase.STORM) level.setWeatherParameters(CLEAR_AFTERWARDS, 0, false, false);
        change(level, Phase.CALM, calmTicks(level.random), phase == Phase.STORM ? "message.nukemod.storm.end" : null, ChatFormatting.GREEN);
    }

    private void change(ServerLevel level, Phase next, int ticks, String message, ChatFormatting color) {
        phase = next;
        ticksLeft = ticks;
        setDirty();
        for (ServerPlayer player : level.players()) {
            StormNetwork.sync(player, this);
            if (message != null) player.displayClientMessage(Component.translatable(message).withStyle(color), true);
        }
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID)
    public static final class Events {

        @SubscribeEvent
        public static void onLevelTick(TickEvent.LevelTickEvent event) {
            if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level
                    && level.dimension() == Level.OVERWORLD) {
                get(level).tick(level);
            }
        }

        @SubscribeEvent
        public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
            sync(event.getEntity());
        }

        @SubscribeEvent
        public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            sync(event.getEntity());
        }

        @SubscribeEvent
        public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
            sync(event.getEntity());
        }

        private static void sync(Player player) {
            if (player instanceof ServerPlayer serverPlayer) StormNetwork.sync(serverPlayer, get(serverPlayer.serverLevel()));
        }

        // Sleeping would skip the storm, as it clears the weather
        @SubscribeEvent
        public static void onSleep(PlayerSleepInBedEvent event) {
            Player player = event.getEntity();
            if (!isRaging(player.level())) return;
            event.setResult(Player.BedSleepingProblem.OTHER_PROBLEM);
            player.displayClientMessage(Component.translatable("message.nukemod.storm.no_sleep"), true);
        }
    }
}
