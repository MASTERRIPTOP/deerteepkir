package com.monolith.f35b.net;

import com.monolith.f35b.act.Captive;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What hands do: whatever a player asks of the server by this door is not heard while his are tied. No shot, no seat, no order and no switch gets past it. */
public final class Hands {
    public static <T extends CustomPacketPayload> void on(CustomPacketPayload.Type<T> type, ServerPlayNetworking.PlayPayloadHandler<T> h) {
        ServerPlayNetworking.registerGlobalReceiver(type, (p, ctx) -> { if (!Captive.bound(ctx.player())) h.receive(p, ctx); });
    }
    private Hands() { }
}
