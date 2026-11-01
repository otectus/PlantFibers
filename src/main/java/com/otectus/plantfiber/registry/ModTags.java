package com.otectus.plantfiber.registry;

import com.otectus.plantfiber.PlantFiberMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final TagKey<Block> VEGETATION = block("vegetation");
    public static final TagKey<Item> BANDAGE_PLANTS = item("bandage_plants");

    public static final TagKey<Block> ROPE_ANCHOR_BLOCKS = block("rope_anchor_blocks");
    public static final TagKey<Block> ROPE_REPLACEABLE_BLOCKS = block("rope_replaceable_blocks");
    public static final TagKey<Block> ROPE_FENCE_ANCHORS = block("rope_fence_anchors");

    public static final TagKey<Item> FIBERS = item("fibers");
    public static final TagKey<Item> REINFORCED_FIBERS = item("reinforced_fibers");

    private ModTags() {
    }

    private static TagKey<Block> block(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, path));
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, path));
    }
}
