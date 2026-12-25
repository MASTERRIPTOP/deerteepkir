package com.monolith.f35b.client;

import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Seats;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Getting in, getting out and changing places. The eye travels to the seat through the door instead of jumping there,
 * the body of whoever climbs in is seen on its way, and the doors of every crewed machine swing towards what the server says.
 */
public final class Entry {
    public static final int IN = 1, OUT = 2, OVER = 3;
    private static Entity ride;
    private static int seat = -1, ticks, kind;
    /** Where the camera was drawn last, and the journey in progress: from there, past the sill, over so many ticks. */
    private static Vec3 last, from, via;
    private static float began, length, lean;
    /** Where the hull was touched to get in. */
    private static Vec3 hand;
    private static int handAt = -999;

    /** Everybody in sight: where his eyes were while he was on foot, what he rides, and since when. */
    private record Walk(Vec3 eye, int ride, int since) { }
    private static final java.util.Map<Integer, Walk> WALK = new java.util.HashMap<>();
    private static final int BODY = 11;

    private Entry() { }

    /** How far the body of somebody who has just boarded still is from his seat, in the frame of the vehicle; null once he sits. */
    public static org.joml.Vector3f body(Entity p, org.joml.Quaternionf q, float pt) {
        Walk w = WALK.get(p.getId());
        if (w == null || w.ride == 0 || w.eye == null) return null;
        float t = (ticks + pt - w.since) / BODY;
        if (t >= 1 || t < 0) return null;
        float k = 1 - t * t * (3 - 2 * t);
        Vec3 d = w.eye.subtract(p.getEyePosition(pt));
        if (d.lengthSqr() > 64) return null;
        return new org.joml.Vector3f((float) d.x, (float) d.y - 0.25f * (float) Math.sin(Math.PI * t), (float) d.z).mul(k).rotate(new org.joml.Quaternionf(q).conjugate());
    }

    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(Entry::tick); }

    /** Seat of somebody in any machine of the mod, or -1. */
    public static int seatOf(Entity v, Entity p) {
        return v instanceof Seats.Host h ? h.seats().of(p) : v instanceof PickupEntity c ? c.seatOf(p) : -1;
    }
    /** The hand was laid on a hull to get in. */
    static void touched(Vec3 where) { hand = where; handAt = ticks; }
    /** What the eye is doing right now: 0 nothing, or IN, OUT, OVER; and how far along it is. */
    public static int kind() { return from == null ? 0 : kind; }
    public static float done(float pt) { return from == null ? 1 : Math.max(0, Math.min(1, (ticks + pt - began) / length)); }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { ride = null; seat = -1; from = null; last = null; WALK.clear(); return; }
        if (mc.isPaused()) return;
        ticks++;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof Seats.Host h) h.seats().swing();
        if (ticks % 200 == 0) WALK.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (var pl : mc.level.players()) {
            Entity r = pl.getVehicle();
            Walk w = WALK.get(pl.getId());
            if (!(r instanceof MonolithVehicle)) WALK.put(pl.getId(), new Walk(pl.getEyePosition(), 0, ticks));
            else if (w == null || w.ride != r.getId()) WALK.put(pl.getId(), new Walk(w == null || w.ride != 0 ? null : w.eye, r.getId(), ticks));
        }
        Entity v = mc.player.getVehicle();
        if (!(v instanceof MonolithVehicle)) v = null;
        int s = v == null ? -1 : seatOf(v, mc.player);
        if (v != ride) start(mc, ride == null ? IN : v == null ? OUT : OVER);
        else if (v != null && s >= 0 && seat >= 0 && s != seat) start(mc, OVER);
        if (v != ride) seat = -1;
        ride = v;
        if (s >= 0) seat = s;
    }

    private static void start(Minecraft mc, int what) {
        from = null;
        if (last == null) return;
        Vec3 to = mc.player.getEyePosition();
        double d = last.distanceTo(to);
        if (d > 16 || d < 0.08) return;
        from = last; kind = what; began = ticks; via = null;
        length = (float) Math.max(what == OVER ? 6 : 8, Math.min(18, 6 + d * 2.4));
        // in through the place where the hand was: the sill is lower than a standing man's eyes
        if (what == IN && hand != null && ticks - handAt < 80) {
            Vec3 mid = from.lerp(to, 0.5);
            if (hand.distanceTo(mid) < 2.2) via = hand.lerp(mid, 0.45).add(0, -0.12, 0);
        }
        var left = new org.joml.Vector3f(-1, 0, 0).rotate(mc.gameRenderer.getMainCamera().rotation());
        double side = (to.x - from.x) * left.x() + (to.z - from.z) * left.z();
        lean = (float) (Math.signum(side) * Math.min(1, Math.abs(side)) * (what == OVER ? 0.035 : 0.055));
    }

    /** Called for every picture with the place the game would put the camera; answers with the place on the journey, or null. */
    public static Vec3 eye(Vec3 cur, float pt) {
        Vec3 out = null;
        if (from != null) {
            float t = (ticks + pt - began) / length;
            if (t >= 1 || t < 0) from = null;
            else {
                float k = t * t * (3 - 2 * t);
                Vec3 mid = via != null ? via : from.lerp(cur, 0.5).add(0, kind == OUT ? 0.10 : kind == OVER ? -0.16 : -0.22, 0);
                double a = (1 - k) * (1 - k), b = 2 * k * (1 - k), c = k * k;
                out = new Vec3(a * from.x + b * mid.x + c * cur.x, a * from.y + b * mid.y + c * cur.y, a * from.z + b * mid.z + c * cur.z);
            }
        }
        last = out != null ? out : cur;
        return out;
    }
    /** The head leans into the door on the way. */
    public static float roll(float pt) {
        if (from == null) return 0;
        float t = Math.max(0, Math.min(1, (ticks + pt - began) / length));
        return lean * (float) Math.sin(Math.PI * t);
    }
}
