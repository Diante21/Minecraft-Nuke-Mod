package net.cozy.nukemod.wasteland.regions;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Supplier;

/** What the regions are made of. */
public final class RegionBlocks {

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, NukeMod.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, NukeMod.MOD_ID);

    public static final RegistryObject<Block> GLASSED_SAND = block("glassed_sand", () -> new Block(of(MapColor.SAND, 0.8f, SoundType.GLASS)));
    /** Slows down whoever walks on it, and is a little radioactive. */
    public static final RegistryObject<Block> TOXIC_SLUDGE = block("toxic_sludge",
            () -> new Block(of(MapColor.COLOR_LIGHT_GREEN, 0.6f, SoundType.MUD).speedFactor(0.55f).lightLevel(state -> 4)));
    public static final RegistryObject<Block> WASTE_BARREL = block("waste_barrel",
            () -> new RotatedPillarBlock(of(MapColor.COLOR_YELLOW, 1.5f, SoundType.COPPER)));
    public static final RegistryObject<Block> CHARRED_SOIL = block("charred_soil", () -> new Block(of(MapColor.COLOR_BLACK, 0.5f, SoundType.ROOTED_DIRT)));

    // DeadTreeFeature finds the last two by the name of the first
    public static final RegistryObject<Block> CHARRED_LOG = block("charred_log", () -> new RotatedPillarBlock(of(MapColor.COLOR_BLACK, 1.5f, SoundType.WOOD)));
    public static final RegistryObject<Block> CHARRED_WOOD = block("charred_wood", () -> new RotatedPillarBlock(of(MapColor.COLOR_BLACK, 1.5f, SoundType.WOOD)));
    public static final RegistryObject<Block> CHARRED_FENCE = block("charred_fence", () -> new FenceBlock(of(MapColor.COLOR_BLACK, 1.5f, SoundType.WOOD)));
    public static final RegistryObject<Block> SMOLDERING_LOG = block("smoldering_log",
            () -> new SmolderingLogBlock(of(MapColor.COLOR_ORANGE, 1.5f, SoundType.WOOD).lightLevel(state -> 8)));

    private RegionBlocks() {
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
        ITEMS.register(eventBus);
        eventBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == WastelandMaterials.TAB.getKey()) ITEMS.getEntries().forEach(event::accept);
        });
    }

    private static BlockBehaviour.Properties of(MapColor color, float strength, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(strength).sound(sound);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> block) {
        RegistryObject<Block> registered = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }

    private static class SmolderingLogBlock extends RotatedPillarBlock {
        SmolderingLogBlock(Properties properties) {
            super(properties);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!level.getBlockState(pos.above()).isAir()) return;
            double x = pos.getX() + random.nextDouble(), z = pos.getZ() + random.nextDouble();
            level.addParticle(ParticleTypes.SMOKE, x, pos.getY() + 1.05, z, 0, 0.03, 0);
            if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, pos.getY() + 1.1, z, 0, 0.04, 0);
            if (random.nextInt(6) == 0) level.addParticle(ParticleTypes.SMALL_FLAME, x, pos.getY() + 1.02, z, 0, 0.005, 0);
        }
    }
}
