package com.monolith.f35b.client;

import com.monolith.f35b.entity.Follow;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.net.Tracks;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/** The words about where others drive, see net/Tracks. */
public final class TracksClient {
    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(Tracks.Track.TYPE, (p, ctx) -> {
            if (ctx.client().level != null && p.sane() && ctx.client().level.getEntity(p.id()) instanceof Follow.Seen s) s.follow().hear(p.stamp(), p.far(), p.x(), p.y(), p.z(), p.q());
        });
        ClientPlayNetworking.registerGlobalReceiver(Tracks.Put.TYPE, (p, ctx) -> {
            if (ctx.client().level == null || !(ctx.client().level.getEntity(p.id()) instanceof Heavy h) || !h.own()) return;
            h.self().setPos(p.x(), p.y(), p.z());
            h.rigid().pos = new V3(p.x(), p.y(), p.z()); h.rigid().vel = V3.ZERO; h.rigid().road.lost();
        });
    }
    private TracksClient() { }
}
