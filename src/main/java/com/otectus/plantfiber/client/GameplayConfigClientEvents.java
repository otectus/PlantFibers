package com.otectus.plantfiber.client;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/**
 * Drops the joined server's snapshot whenever the client leaves a world or starts a new connection, so
 * local single-player settings resume. The remote view also lapses on its own when its connection
 * closes (see {@link EffectivePlantFiberConfig}), which covers a failed login as well.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID, value = Dist.CLIENT)
public final class GameplayConfigClientEvents {
    private GameplayConfigClientEvents() {
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        EffectivePlantFiberConfig.clearRemote();
    }
}
