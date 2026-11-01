package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.registry.ModItems;
import com.otectus.plantfiber.registry.ModTags;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

public class ModItemTagsProvider extends ItemTagsProvider {
    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider,
                               CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper existingFileHelper) {
        super(output, lookupProvider, blockTags, PlantFiberMod.MODID, existingFileHelper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // The six plants a bandage can be made from, with 1.20.3's short_grass rename.
        tag(ModTags.BANDAGE_PLANTS).add(
                Items.SHORT_GRASS,
                Items.TALL_GRASS,
                Items.FERN,
                Items.LARGE_FERN,
                Items.VINE,
                Items.KELP);

        // Material tags. Raw fiber is never tagged as string, wool, a crop or finished rope.
        tag(ModTags.FIBERS).add(ModItems.PLANT_FIBER.get());
        tag(ModTags.REINFORCED_FIBERS).add(ModItems.REINFORCED_FIBERS.get());

        // 1.21 enchantment eligibility is data driven: the slot tags feed minecraft:enchantable/*
        // (armor, the per-slot enchantments, durability, equippable curses), restoring what the Forge
        // edition got from being an ArmorItem.
        tag(ItemTags.HEAD_ARMOR).add(ModItems.GRASS_HELMET.get());
        tag(ItemTags.CHEST_ARMOR).add(ModItems.GRASS_CHESTPLATE.get());
        tag(ItemTags.LEG_ARMOR).add(ModItems.GRASS_LEGGINGS.get());
        tag(ItemTags.FOOT_ARMOR).add(ModItems.GRASS_BOOTS.get());

        // In 1.21.1 the slot tags would also make the set trimmable, which the Forge edition never was.
        // NeoForge's tag removal keeps trims out of this port.
        tag(ItemTags.TRIMMABLE_ARMOR).remove(
                ModItems.GRASS_HELMET.getKey(),
                ModItems.GRASS_CHESTPLATE.getKey(),
                ModItems.GRASS_LEGGINGS.getKey(),
                ModItems.GRASS_BOOTS.getKey());
    }
}
