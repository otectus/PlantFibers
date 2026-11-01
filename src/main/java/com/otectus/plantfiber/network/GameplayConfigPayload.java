package com.otectus.plantfiber.network;

import com.otectus.plantfiber.PlantFiberMod;
import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server-to-client: the server's complete, authoritative gameplay config. Sent during the configuration
 * phase of every login and again to every player after a runtime config reload. There is deliberately
 * no client-to-server counterpart: a client's own file never overrides the server.
 */
public record GameplayConfigPayload(GameplayConfigSnapshot snapshot) implements CustomPacketPayload {
    public static final Type<GameplayConfigPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(PlantFiberMod.MODID, "gameplay_config"));

    public static final StreamCodec<ByteBuf, GameplayConfigPayload> STREAM_CODEC =
            GameplayConfigSnapshot.STREAM_CODEC.map(GameplayConfigPayload::new, GameplayConfigPayload::snapshot);

    @Override
    public Type<GameplayConfigPayload> type() {
        return TYPE;
    }

    /** Runs on the client's main thread (the registrar's default), in both the configuration and play phases. */
    static void handleOnClient(GameplayConfigPayload payload, IPayloadContext context) {
        EffectivePlantFiberConfig.acceptRemote(payload.snapshot(), context.connection());
    }
}
