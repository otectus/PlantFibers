package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.block.GrassBedBlock;
import com.otectus.plantfiber.registry.ModBlocks;
import java.util.List;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BedPart;

/** The three block loot tables: the fiber block and rope drop themselves; the bed drops from its head only. */
public class ModBlockLootSubProvider extends BlockLootSubProvider {
    public ModBlockLootSubProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(ModBlocks.GRASS_FIBER_BLOCK.get());
        dropSelf(ModBlocks.ROPE.get());
        // The head is the bed's single loot owner, so one bed drops whichever half is broken.
        add(ModBlocks.GRASS_BED.get(), block -> createSinglePropConditionTable(block, GrassBedBlock.PART, BedPart.HEAD));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return List.of(ModBlocks.GRASS_FIBER_BLOCK.get(), ModBlocks.GRASS_BED.get(), ModBlocks.ROPE.get());
    }
}
