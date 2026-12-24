package net.cozy.nukemod.wasteland.caves;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** Caves the fallout seeped into. They are a biome of their own, deep under the wasteland. */
public final class IrradiatedCaves {

    public static final ResourceKey<Biome> BIOME = ResourceKey.create(Registries.BIOME, new ResourceLocation(NukeMod.MOD_ID, "irradiated_caves"));

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, NukeMod.MOD_ID);

    // The glow of their veins is only for show, so monsters still spawn on them
    public static final RegistryObject<Block> STONE = block("irradiated_stone", () -> new Block(rock(MapColor.STONE, 1.5f, SoundType.STONE)));
    public static final RegistryObject<Block> DEEPSLATE = block("irradiated_deepslate", () -> new Block(rock(MapColor.DEEPSLATE, 3, SoundType.DEEPSLATE)));

    public static final RegistryObject<Block> CRYSTAL_BLOCK = block("rad_crystal_block", () -> new Block(crystal().strength(1.5f).lightLevel(state -> 12)));
    public static final RegistryObject<Block> CRYSTAL = block("rad_crystal", () -> new RadCrystalBlock(crystal().strength(1).lightLevel(state -> 9)
            .noOcclusion().forceSolidOn().pushReaction(PushReaction.DESTROY)));
    /** Hang from the ceiling, like the glowing worms of real caves. */
    public static final RegistryObject<Block> GLOW_THREADS = block("glow_threads", () -> new GlowThreadsBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.COLOR_LIGHT_GREEN).noCollission().instabreak().sound(SoundType.CAVE_VINES).lightLevel(state -> 5)
            .emissiveRendering((state, level, pos) -> true).pushReaction(PushReaction.DESTROY)));

    public static final RegistryObject<Item> SHARD = ITEMS.register("rad_crystal_shard", () -> new Item(new Item.Properties()));

    static {
        FEATURES.register("irradiated_ground", CaveGroundFeature::new);
        FEATURES.register("rad_crystals", CrystalFeature::new);
        FEATURES.register("prospector_camp", ProspectorCampFeature::new);
    }

    private IrradiatedCaves() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        FEATURES.register(eventBus);
        eventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == WastelandMaterials.TAB.getKey()) ITEMS.getEntries().forEach(event::accept);
        });
    }

    public static boolean isIn(Level level, BlockPos pos) {
        return is(level.getBiome(pos));
    }

    static boolean is(Holder<Biome> biome) {
        return biome.is(BIOME);
    }

    private static BlockBehaviour.Properties rock(MapColor color, float strength, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength, 6).requiresCorrectToolForDrops().sound(sound);
    }

    private static BlockBehaviour.Properties crystal() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_GREEN).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)
                .emissiveRendering((state, level, pos) -> true);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> block) {
        RegistryObject<Block> registered = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }
}
