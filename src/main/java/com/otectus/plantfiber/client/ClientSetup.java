package com.otectus.plantfiber.client;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.registry.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Client-only registration. The bed and rope cutout layers come from {@code "render_type"} in their
 * block models, so no render layer is assigned in code.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.ROPE_KNOT.get(), RopeKnotRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(RopeKnotModel.LAYER, RopeKnotModel::createLayer);
    }
}
