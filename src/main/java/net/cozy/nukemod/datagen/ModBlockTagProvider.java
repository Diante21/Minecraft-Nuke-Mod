package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.block.UraniumBlocks;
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

        tag(BlockTags.NEEDS_DIAMOND_TOOL)
                .add(UraniumBlocks.URANIUM_BLOCK.get())
                .add(UraniumBlocks.URANIUM_BRICK_BLOCK.get())
                .add(UraniumBlocks.RADIOACTIVE_URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_ORE.get())
                .add(UraniumBlocks.URANIUM_DEEPSLATE_ORE.get());
    }
}
