package com.otectus.plantfiber.network;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import java.util.function.Consumer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ConfigurationTask;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Delivery of {@link GameplayConfigPayload}.
 *
 * <p>Protocol {@value #PROTOCOL_VERSION} describes the payload's wire format, not the mod release: bump it
 * only when {@link com.otectus.plantfiber.config.GameplayConfigSnapshot#STREAM_CODEC} changes. The payload
 * is required, so a client without a matching protocol is refused at login rather than played against
 * with the wrong values.
 */
@EventBusSubscriber(modid = PlantFiberMod.MODID)
public final class GameplayConfigNetwork {
    public static final String PROTOCOL_VERSION = "1";

    private GameplayConfigNetwork() {
    }

    @SubscribeEvent
    public static void registerPayloads(RegisterPayloadHandlersEvent event) {
        // Both phases: the configuration task delivers it before play starts, reloads re-send it in play.
        event.registrar(PROTOCOL_VERSION)
                .commonToClient(GameplayConfigPayload.TYPE, GameplayConfigPayload.STREAM_CODEC,
                        GameplayConfigPayload::handleOnClient);
    }

    /**
     * Send the snapshot during login's configuration phase, so the client holds the server's values
     * before it receives its inventory, the world or any interaction result.
     */
    @SubscribeEvent
    public static void registerConfigurationTasks(RegisterConfigurationTasksEvent event) {
        ServerConfigurationPacketListener listener = event.getListener();
        if (listener.hasChannel(GameplayConfigPayload.TYPE)) {
            event.register(new SendGameplayConfigTask(listener));
        }
    }

    /** Re-send this server's own (local) view to one player in the play phase. */
    public static void sendTo(ServerPlayer player) {
        if (player.connection.hasChannel(GameplayConfigPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new GameplayConfigPayload(EffectivePlantFiberConfig.local()));
        }
    }

    /** Re-send to every connected player; call on the server thread. */
    public static void sendToAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }

    record SendGameplayConfigTask(ServerConfigurationPacketListener listener) implements ICustomConfigurationTask {
        static final ConfigurationTask.Type TYPE =
                new ConfigurationTask.Type(ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, "gameplay_config"));

        @Override
        public void run(Consumer<CustomPacketPayload> sender) {
            sender.accept(new GameplayConfigPayload(EffectivePlantFiberConfig.local()));
            // The connection preserves order, so the payload is handled before the client leaves configuration.
            listener.finishCurrentTask(TYPE);
        }

        @Override
        public ConfigurationTask.Type type() {
            return TYPE;
        }
    }
}
