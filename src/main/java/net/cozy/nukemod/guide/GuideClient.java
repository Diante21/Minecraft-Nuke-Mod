package net.cozy.nukemod.guide;

import net.cozy.nukemod.NukeMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/** Right-clicking the guide works from a distance, because he never comes close. */
@Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, value = Dist.CLIENT)
public final class GuideClient {

    private GuideClient() {
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        WastelandGuide guide = lookingAt();
        if (guide == null) return;
        if (event.getHand() == InteractionHand.MAIN_HAND) GuideNetwork.talkTo(guide);
        event.setSwingHand(false);
        event.setCanceled(true);
    }

    @Nullable
    private static WastelandGuide lookingAt() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null || minecraft.player.isSpectator()) return null;
        Vec3 eye = minecraft.player.getEyePosition();
        Vec3 look = minecraft.player.getViewVector(1);
        // Whatever is in the way comes first
        HitResult wall = minecraft.player.pick(GuideNetwork.REACH, 1, false);
        double best = wall.getType() == HitResult.Type.MISS ? GuideNetwork.REACH : wall.getLocation().distanceTo(eye);
        if (minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.ENTITY) {
            best = Math.min(best, minecraft.hitResult.getLocation().distanceTo(eye));
        }
        Vec3 end = eye.add(look.scale(best));
        WastelandGuide found = null;
        for (WastelandGuide guide : minecraft.level.getEntitiesOfClass(WastelandGuide.class, new AABB(eye, end).inflate(1))) {
            Vec3 hit = guide.getBoundingBox().inflate(0.15).clip(eye, end).orElse(null);
            if (hit != null && hit.distanceTo(eye) < best) {
                best = hit.distanceTo(eye);
                found = guide;
            }
        }
        return found;
    }
}
