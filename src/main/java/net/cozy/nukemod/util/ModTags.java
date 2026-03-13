package net.cozy.nukemod.util;

import net.cozy.nukemod.NukeMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public class ModTags {

    public static class Blocks {
        public static final TagKey<Block> RADIOACTIVE_BLOCKs = createBlockTag("radioactive_blocks");

        private static TagKey<Block> createBlockTag(String name) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, name));
        }
    }

    public static class Items {
        public static final TagKey<Item> RADIOACTIVE_ITEMS = createItemTag("radioactive_items");

        private static TagKey<Item> createItemTag(String name) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(NukeMod.MOD_ID, name));
        }
    }
}
