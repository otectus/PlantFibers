package com.otectus.plantfiber.dev;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import com.otectus.plantfiber.registry.ModItems;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Development-only probe for manual client checks: logs the logical client's effective gameplay view
 * each time it changes (joining a server, a server-side reload, disconnecting), with the maximum
 * durability a Grass Helmet shows under it. Lives in the {@code gameTest} source set, never packaged.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID, value = Dist.CLIENT)
public final class ClientConfigProbe {
    @Nullable
    private static GameplayConfigSnapshot last;

    private ClientConfigProbe() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (FMLEnvironment.production) {
            return;
        }
        GameplayConfigSnapshot current = EffectivePlantFiberConfig.client();
        if (current.equals(last)) {
            return;
        }
        last = current;
        String source = current == EffectivePlantFiberConfig.local() ? "local" : "server";
        PlantFiberMod.LOGGER.info("[dev probe] client gameplay view ({}): armorMultiplier={} helmetMax={} bandage={} rope={} dropChance={}",
                source, current.grassArmorDurabilityMultiplier(), new ItemStack(ModItems.GRASS_HELMET.get()).getMaxDamage(),
                current.enableBandage(), current.enableRope(), current.plantFiberDropChance());
    }
}
