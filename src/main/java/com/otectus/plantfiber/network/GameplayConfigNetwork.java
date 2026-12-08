package com.otectus.plantfiber.network;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Play-phase channel carrying {@link GameplayConfigPacket}, registered from the mod constructor. */
public final class GameplayConfigNetwork {
    public static final String PROTOCOL_VERSION = "1";
    private static final ResourceLocation CHANNEL_NAME = new ResourceLocation(PlantFiberMod.MODID, "gameplay_config");
    private static final int SNAPSHOT_MESSAGE_ID = 0;

    private static SimpleChannel channel;

    private GameplayConfigNetwork() {
    }

    public static void register() {
        channel = NetworkRegistry.newSimpleChannel(CHANNEL_NAME, () -> PROTOCOL_VERSION,
                PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);
        channel.messageBuilder(GameplayConfigPacket.class, SNAPSHOT_MESSAGE_ID, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GameplayConfigPacket::encode)
                .decoder(GameplayConfigPacket::decode)
                .consumerMainThread(GameplayConfigPacket::handle)
                .add();
    }

    /** Send this server's own (local) view to one player; the local value is authoritative here. */
    public static void sendTo(ServerPlayer player) {
        if (channel == null) {
            return;
        }
        channel.send(PacketDistributor.PLAYER.with(() -> player),
                new GameplayConfigPacket(EffectivePlantFiberConfig.local()));
    }

    /** Re-send to every connected player; call on the server thread. */
    public static void sendToAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sendTo(player);
        }
    }
}
