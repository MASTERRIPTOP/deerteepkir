package com.monolith.f35b.entity;

import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** Vehicles knocked out by an electromagnetic pulse. Both sides keep their own list: the driver's client runs the engine, the server the weapons. */
public final class Jam {
    private static final Map<Integer, Long> SERVER = new HashMap<>(), CLIENT = new HashMap<>();

    public static void init() { ServerLifecycleEvents.SERVER_STOPPED.register(s -> SERVER.clear()); }
    public static void clearClient() { CLIENT.clear(); }

    /** Ticks until the electronics are back, 0 when nothing is wrong. */
    public static int left(Entity e) {
        Long t = (e.level().isClientSide() ? CLIENT : SERVER).get(e.getId());
        return t == null ? 0 : (int) Math.max(0, t - e.level().getGameTime());
    }
    public static boolean on(Entity e) { return left(e) > 0; }

    public static void hit(ServerLevel l, Entity e, int ticks) {
        SERVER.values().removeIf(t -> t < l.getGameTime() - 100);
        SERVER.put(e.getId(), l.getGameTime() + ticks);
        for (var p : l.players()) if (p.distanceToSqr(e) < 400 * 400) ServerPlayNetworking.send(p, new ModNetwork.Jammed(e.getId(), ticks));
    }
    public static void hitClient(int id, long until) { CLIENT.put(id, until); }

    private Jam() { }
}
