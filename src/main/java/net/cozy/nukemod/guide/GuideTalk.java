package net.cozy.nukemod.guide;

import net.cozy.nukemod.radiation.Radiation;
import net.cozy.nukemod.settlers.Survivor;
import net.cozy.nukemod.wasteland.storm.RadStorm;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** What the guide says. The lines are in en_us.json, under dialog.nukemod.guide. */
final class GuideTalk {

    private static final int TIPS = 18;              // in the order a new player needs them, then from the start again
    private static final int DIRECTIONS_EVERY = 5;   // every so many tips he points to the nearest city instead
    private static final int LINES = 144;             // everything else he has to say. Change this when you add lines
    private static final int LINE_STEP = 55;          // mixes them up. All of them come by once if it shares no divisor with LINES
    private static final int PAUSE = 10;             // ticks between two answers

    private GuideTalk() {
    }

    /** He greets a new player, and speaks up by himself the first time something new happens to them. */
    static void watch(ServerPlayer player, WastelandGuide guide) {
        CompoundTag memory = Guides.memory(player);
        if (!memory.getBoolean("Met")) {
            memory.putBoolean("Met", true);
            say(player, guide, Component.translatable("dialog.nukemod.guide.hello.1", player.getDisplayName()));
            say(player, guide, Component.translatable("dialog.nukemod.guide.hello.2"));
            return;
        }
        String advice = advice(player);
        if (advice == null || memory.getBoolean("Told_" + advice)) return;
        memory.putBoolean("Told_" + advice, true);
        say(player, guide, Component.translatable("dialog.nukemod.guide.now." + advice));
    }

    /** The player asked for a tip. What is going on right now comes first, but he doesn't repeat himself. */
    static void answer(ServerPlayer player, WastelandGuide guide) {
        CompoundTag memory = Guides.memory(player);
        long now = player.level().getGameTime();
        if (Math.abs(now - memory.getLong("AnsweredAt")) < PAUSE) return;
        memory.putLong("AnsweredAt", now);
        guide.playSound(SoundEvents.VILLAGER_AMBIENT, 0.6f, 0.8f);
        guide.getLookControl().setLookAt(player);

        String advice = advice(player);
        if (advice != null && !advice.equals(memory.getString("LastAdvice"))) {
            memory.putString("LastAdvice", advice);
            say(player, guide, Component.translatable("dialog.nukemod.guide.now." + advice));
            return;
        }
        if (advice == null) memory.remove("LastAdvice");

        int asked = memory.getInt("Asked");
        memory.putInt("Asked", asked + 1);
        if (asked % DIRECTIONS_EVERY == DIRECTIONS_EVERY - 1 && player.level().dimension() == Level.OVERWORLD) {
            Survivor.findDirections(player.serverLevel(), player.blockPosition(), line -> say(player, guide, line));
            return;
        }
        // Tips and other lines take turns. Once the player has heard all the tips, those become rare
        if (asked % (memory.getBoolean("HeardTips") ? 6 : 2) != 0) {
            int line = memory.contains("Line") ? memory.getInt("Line") : player.getRandom().nextInt(LINES);
            memory.putInt("Line", (line + LINE_STEP) % LINES);
            say(player, guide, Component.translatable("dialog.nukemod.guide.line." + (line % LINES + 1)));
            return;
        }
        int tip = memory.getInt("Tip");
        memory.putInt("Tip", (tip + 1) % TIPS);
        if (tip + 1 >= TIPS) memory.putBoolean("HeardTips", true);
        say(player, guide, Component.translatable("dialog.nukemod.guide.tip." + (tip % TIPS + 1)));
    }

    @Nullable
    private static String advice(ServerPlayer player) {
        if (player.isCreative()) return null;
        Level level = player.level();
        if (RadStorm.isRaging(level) && RadStorm.isOutside(player)) return "storm";
        if (Radiation.getDose(player) >= Radiation.STAGE_SIZE) return "radiation";
        if (player.getHealth() <= player.getMaxHealth() * 0.35f) return "hurt";
        if (player.getFoodData().getFoodLevel() <= 8) return "hungry";
        if (level.dimension() == Level.OVERWORLD && level.isNight()) return "night";
        return null;
    }

    private static void say(ServerPlayer player, WastelandGuide guide, Component line) {
        player.displayClientMessage(Component.translatable("chat.type.text",
                guide.getDisplayName().copy().withStyle(ChatFormatting.GOLD), line), false);
    }
}
