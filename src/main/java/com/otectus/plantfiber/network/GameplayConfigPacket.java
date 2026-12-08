package com.otectus.plantfiber.network;

import com.otectus.plantfiber.config.EffectivePlantFiberConfig;
import com.otectus.plantfiber.config.GameplayConfigSnapshot;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;

/**
 * Server-to-client: the server's complete, authoritative gameplay config. Sent on player login and
 * again to every player after a runtime config reload. There is deliberately no client-to-server
 * counterpart: a client's own file never overrides the server.
 */
public record GameplayConfigPacket(GameplayConfigSnapshot snapshot) {
    public static void encode(GameplayConfigPacket message, FriendlyByteBuf buffer) {
        GameplayConfigSnapshot.write(buffer, message.snapshot());
    }

    public static GameplayConfigPacket decode(FriendlyByteBuf buffer) {
        return new GameplayConfigPacket(GameplayConfigSnapshot.read(buffer));
    }

    public static void handle(GameplayConfigPacket message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            if (ctx.getDirection() == NetworkDirection.PLAY_TO_CLIENT && ctx.getNetworkManager() != null) {
                EffectivePlantFiberConfig.acceptRemote(message.snapshot(), ctx.getNetworkManager());
            }
        });
        ctx.setPacketHandled(true);
    }
}
