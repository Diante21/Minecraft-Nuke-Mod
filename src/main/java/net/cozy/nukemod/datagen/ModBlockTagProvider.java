package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.cozy.nukemod.wasteland.plants.WastelandPlants;
import net.cozy.nukemod.wasteland.caves.IrradiatedCaves;
import net.cozy.nukemod.wasteland.regions.RegionBlocks;
import net.cozy.nukemod.reactor.ReactorTypes;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.tags.BlockTags;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;




// This class is responsible for generating block tags for our mod's blocks
public class ModBlockTagProvider extends BlockTagsProvider {

    public ModBlockTagProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> provider, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, provider, NukeMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(UraniumBlocks.URANIUM_BLOCK.get())
                .add(UraniumBlocks.URANIUM_BRICK_BLOCK.get())
                .add(UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get());

        WastelandMaterials.BLOCKS.getEntries().stream().filter(block -> block != WastelandMaterials.ASH)
                .forEach(block -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(block.get()));
        tag(BlockTags.MINEABLE_WITH_SHOVEL).add(WastelandMaterials.ASH.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ReactorTypes.REACTOR.get());
        tag(BlockTags.MINEABLE_WITH_SHOVEL).add(RegionBlocks.GLASSED_SAND.get(), RegionBlocks.TOXIC_SLUDGE.get(), RegionBlocks.CHARRED_SOIL.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(RegionBlocks.WASTE_BARREL.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(RegionBlocks.CHARRED_LOG.get(), RegionBlocks.CHARRED_WOOD.get(),
                RegionBlocks.SMOLDERING_LOG.get(), RegionBlocks.CHARRED_FENCE.get());
        tag(BlockTags.LOGS).add(RegionBlocks.CHARRED_LOG.get(), RegionBlocks.CHARRED_WOOD.get(), RegionBlocks.SMOLDERING_LOG.get());
        tag(BlockTags.CROPS).add(WastelandPlants.RAZORGRAIN_CROP.get(), WastelandPlants.TATO_CROP.get());
        tag(BlockTags.MAINTAINS_FARMLAND).add(WastelandPlants.RAZORGRAIN_CROP.get(), WastelandPlants.TATO_CROP.get(), WastelandPlants.MUTFRUIT_BUSH.get());
        tag(BlockTags.SWORD_EFFICIENT).add(WastelandPlants.MUTFRUIT_BUSH.get(), WastelandPlants.GLOWING_MUSHROOM.get());
        tag(BlockTags.MINEABLE_WITH_AXE).add(WastelandPlants.MUSHROOM_CAP.get(), WastelandPlants.MUSHROOM_STEM.get());
        tag(BlockTags.MUSHROOM_GROW_BLOCK).add(RegionBlocks.TOXIC_SLUDGE.get(), IrradiatedCaves.STONE.get(), IrradiatedCaves.DEEPSLATE.get());
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(IrradiatedCaves.STONE.get(), IrradiatedCaves.DEEPSLATE.get(),
                IrradiatedCaves.CRYSTAL.get(), IrradiatedCaves.CRYSTAL_BLOCK.get());
        tag(BlockTags.WOODEN_FENCES).add(RegionBlocks.CHARRED_FENCE.get());
        tag(BlockTags.NEEDS_IRON_TOOL)
                .add(ReactorTypes.REACTOR.get())
                .add(IrradiatedCaves.CRYSTAL.get())
                .add(IrradiatedCaves.CRYSTAL_BLOCK.get())
                .add(WastelandMaterials.LEAD_ORE.get())
                .add(WastelandMaterials.DEEPSLATE_LEAD_ORE.get())
                .add(WastelandMaterials.LEAD_BLOCK.get())
                .add(WastelandMaterials.TRINITITE.get());

        tag(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(UraniumBlocks.URANIUM_BLOCK.get())
                .add(UraniumBlocks.URANIUM_BRICK_BLOCK.get())
                .add(UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get());
    }
}
