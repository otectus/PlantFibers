package com.otectus.plantfiber.event;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.network.GameplayConfigNetwork;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Keeps the local view of {@link EffectivePlantFiberConfig} in step with this installation's config file. */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class ConfigSnapshotEvents {
    private ConfigSnapshotEvents() {
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        if (isOwnCommonConfig(event.getConfig())) {
            EffectivePlantFiberConfig.refreshLocalFromSpec();
        }
    }

    /**
     * A reload publishes one complete replacement snapshot, then re-sends it to every connected player on
     * the server thread. Recipe conditions are not re-evaluated here: they follow the next datapack
     * reload ({@code /reload}) or server start, because a config-file reload is not a resource reload.
     */
    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        if (!isOwnCommonConfig(event.getConfig())) {
            return;
        }
        EffectivePlantFiberConfig.refreshLocalFromSpec();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            server.execute(() -> GameplayConfigNetwork.sendToAll(server));
        }
    }

    private static boolean isOwnCommonConfig(ModConfig config) {
        return PlantFiberMod.MODID.equals(config.getModId()) && config.getType() == ModConfig.Type.COMMON;
    }
}
