package net.cozy.nukemod.wasteland;

import com.mojang.blaze3d.shaders.FogShape;
import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.Region;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/**
 * The parts of the wasteland look that biomes can't do: glowing water, haze, and leaves
 * whose color Minecraft hardcodes. Green rain and rusty clouds are plain textures in
 * assets/minecraft/textures. Nothing here changes gameplay.
 */
public final class WastelandClient {

    private static final int DEAD_GRASS = 0x8F7A48;
    private static final int DEAD_LEAVES = 0x80592B;
    private static final int DEAD_SPRUCE = 0x5E4426;
    private static final int DEAD_BIRCH = 0x9A7136;

    private static final float HAZE_START = 0.35f; // fraction of the view distance where the haze begins
    private static final float SWAMP_VIEW = 0.55f; // how much of the view distance is left in a toxic swamp
    private static final float FOREST_VIEW = 0.75f; // and in the smoke of a burned forest

    private static final float CAVE_VIEW = 0.45f; // and in the irradiated caves

    private static float view = 1;

    private WastelandClient() {
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class ModEvents {

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                makeGlow(Blocks.WATER);
                makeGlow(Blocks.BUBBLE_COLUMN);
            });
        }

        // Draw a block at full brightness, even in the dark. This is only visual: it gives off no
        // real light, so monsters can still spawn nearby. "f_60606_" is BlockStateBase.emissiveRendering.
        private static void makeGlow(Block block) {
            BlockBehaviour.StatePredicate always = (state, level, pos) -> true;
            try {
                for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                    ObfuscationReflectionHelper.setPrivateValue(
                            BlockBehaviour.BlockStateBase.class, state, always, "f_60606_");
                }
            } catch (RuntimeException e) {
                NukeMod.LOGGER.error("Could not make {} glow", block, e);
            }
        }

        // Spruce and birch leaves ignore the biome's foliage color
        @SubscribeEvent
        public static void onBlockColors(RegisterColorHandlersEvent.Block event) {
            event.register((state, level, pos, tint) -> DEAD_SPRUCE, Blocks.SPRUCE_LEAVES);
            event.register((state, level, pos, tint) -> DEAD_BIRCH, Blocks.BIRCH_LEAVES);
        }

        // Make the items match the blocks
        @SubscribeEvent
        public static void onItemColors(RegisterColorHandlersEvent.Item event) {
            event.register((stack, tint) -> DEAD_GRASS,
                    Blocks.GRASS_BLOCK, Blocks.GRASS, Blocks.FERN, Blocks.TALL_GRASS, Blocks.LARGE_FERN);
            event.register((stack, tint) -> DEAD_LEAVES, Blocks.OAK_LEAVES, Blocks.JUNGLE_LEAVES,
                    Blocks.ACACIA_LEAVES, Blocks.DARK_OAK_LEAVES, Blocks.MANGROVE_LEAVES, Blocks.VINE);
            event.register((stack, tint) -> DEAD_SPRUCE, Blocks.SPRUCE_LEAVES);
            event.register((stack, tint) -> DEAD_BIRCH, Blocks.BIRCH_LEAVES);
        }
    }

    @Mod.EventBusSubscriber(modid = NukeMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
    public static final class ForgeEvents {

        // Dusty haze in the Overworld
        @SubscribeEvent
        public static void onRenderFog(ViewportEvent.RenderFog event) {
            if (event.getMode() != FogRenderer.FogMode.FOG_TERRAIN || event.getType() != FogType.NONE) return;

            var viewer = event.getCamera().getEntity();
            if (viewer.level().dimension() != Level.OVERWORLD) return;
            if (viewer instanceof LivingEntity living
                    && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return;

            Holder<Biome> biome = viewer.level().getBiome(viewer.blockPosition());
            Region region = Region.of(biome);
            float goal = biome.is(IrradiatedCaves.BIOME) ? CAVE_VIEW : region == Region.TOXIC_SWAMP ? SWAMP_VIEW : region == Region.BURNED_FOREST ? FOREST_VIEW : 1;
            view = Mth.lerp(Math.min(1, Minecraft.getInstance().getDeltaFrameTime() * 0.04f), view, goal);
            event.setFarPlaneDistance(event.getFarPlaneDistance() * view);
            event.setNearPlaneDistance(event.getFarPlaneDistance() * HAZE_START * view);
            event.setFogShape(FogShape.CYLINDER);
            event.setCanceled(true); // tells Forge to use the values set here
        }
    }
}
