package com.otectus.plantfiber.event;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Freezes the recipe-load view at the start of every server resource reload (world load, server start
 * and {@code /reload}). The event fires before the recipe and advancement listeners run, so every
 * {@code plantfiber:config} condition in one reload evaluates against a single config generation.
 */
@Mod.EventBusSubscriber(modid = PlantFiberMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RecipeConfigEvents {
    private RecipeConfigEvents() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onServerResourceReload(AddReloadListenerEvent event) {
        EffectivePlantFiberConfig.beginRecipeLoad();
    }
}
