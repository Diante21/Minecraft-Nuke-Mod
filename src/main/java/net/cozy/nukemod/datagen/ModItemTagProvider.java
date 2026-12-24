package net.cozy.nukemod.datagen;

import net.cozy.nukemod.NukeMod;
import net.cozy.nukemod.util.ModTags;
import net.cozy.nukemod.materials.WastelandMaterials;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends ItemTagsProvider {


    public ModItemTagProvider(PackOutput pOutput, CompletableFuture<HolderLookup.Provider> pLookupProvider,
                              CompletableFuture<TagLookup<Block>> pBlockTags, @Nullable ExistingFileHelper existingFileHelper) {
        super(pOutput, pLookupProvider, pBlockTags, NukeMod.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider pProvider) {
     tag(ItemTags.ARROWS).add(WastelandMaterials.TRINITITE_ARROW.get());

     // Need to Create radioactive items to add them to the radioactive items tag
        /*
                tag(ModTags.Items.RADIOACTIVE_ITEMS)

          */




    }
}

