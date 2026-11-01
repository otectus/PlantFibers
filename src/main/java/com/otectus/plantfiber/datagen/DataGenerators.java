package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.PlantFiberMod;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Generates every data file under {@code src/generated/resources}: recipes and their unlocks, tags, block
 * loot tables and the global loot modifier. Assets (blockstates, models, textures, lang) stay hand-authored
 * in {@code src/main/resources}.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void gatherData(GatherDataEvent event) {
        DataGenerator generator = event.getGenerator();
        PackOutput output = generator.getPackOutput();
        CompletableFuture<HolderLookup.Provider> registries = event.getLookupProvider();
        ExistingFileHelper existingFiles = event.getExistingFileHelper();
        boolean server = event.includeServer();

        generator.addProvider(server, new ModRecipeProvider(output, registries));
        BlockTagsProvider blockTags = generator.addProvider(server, new ModBlockTagsProvider(output, registries, existingFiles));
        generator.addProvider(server, new ModItemTagsProvider(output, registries, blockTags.contentsGetter(), existingFiles));
        generator.addProvider(server, new LootTableProvider(output, Set.of(),
                List.of(new LootTableProvider.SubProviderEntry(ModBlockLootSubProvider::new, LootContextParamSets.BLOCK)),
                registries));
        generator.addProvider(server, new ModGlobalLootModifierProvider(output, registries));
    }
}
