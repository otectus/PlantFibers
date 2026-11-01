package com.otectus.plantfiber.event;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Freezes the recipe-load view at the start of every server resource reload (world load, server start
 * and {@code /reload}). The event fires before the recipe and advancement listeners run, so every
 * {@code plantfiber:config} condition in one reload evaluates against a single config generation.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class RecipeConfigEvents {
    private RecipeConfigEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerResourceReload(AddReloadListenerEvent event) {
        EffectivePlantFiberConfig.beginRecipeLoad();
    }
}
