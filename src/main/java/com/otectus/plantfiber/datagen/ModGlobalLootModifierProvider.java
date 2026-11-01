package com.otectus.plantfiber.datagen;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.loot.PlantFiberLootModifier;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;

/**
 * {@code plantfiber:plant_fiber_from_vegetation} and its entry in NeoForge's additive global list. The
 * modifier keeps an empty loot-condition array; eligibility is decided in code from the vegetation tag.
 */
public class ModGlobalLootModifierProvider extends GlobalLootModifierProvider {
    public ModGlobalLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, PlantFiberMod.MODID);
    }

    @Override
    protected void start() {
        add("plant_fiber_from_vegetation", new PlantFiberLootModifier(new LootItemCondition[0]));
    }
}
