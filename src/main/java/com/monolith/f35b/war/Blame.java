package com.monolith.f35b.war;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Who, with what and from where. Every round remembers the way it came; when it lands the machines and people near by remember the round.
 * If one of them is gone soon after, that round is to blame: the victim is shown how it flew, the gunner gets the credit.
 * Server thread only.
 */
public final class Blame {
    /** @param mount type of the vehicle that fired, "" for a man  @param weapon number of the round, -1 for a drone, -2 for a hand weapon */
    public record Hit(ServerLevel level, Vec3 at, long time, UUID who, String name, int weapon, String item, String mount, UUID mountId, Vec3 from, List<Vec3> way) { }
    private static final Map<Entity, List<Vec3>> WAYS = new WeakHashMap<>();
    private static final Map<Entity, Hit> LAST = new WeakHashMap<>();
    /** The last man at the controls of a machine and when that was. */
    private record Crew(UUID who, String name, boolean soldier, long time) { }
    private static final Map<Entity, Crew> CREWS = new WeakHashMap<>();
    private static final Map<String, Long> PAIRS = new HashMap<>();
    private static final int POINTS = 160;

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) died(p, src.getEntity()); });
    }
    static void clear() { WAYS.clear(); LAST.clear(); FELLED.clear(); CREWS.clear(); PAIRS.clear(); }

    // ------------------------------------------------------------------ on the way
    /** Every tick of something that flies at somebody. */
    public static void fly(Entity e) {
        if (e.level().isClientSide()) return;
        List<Vec3> w = WAYS.computeIfAbsent(e, k -> new ArrayList<>());
        if (w.size() >= POINTS) w.remove(1);                                    // the muzzle stays, the middle is forgotten
        w.add(e.position());
    }
    /** @param bullet hurts only what it hits  @param weapon number of the round */
    public static void land(Entity round, Entity vehicle, Entity gunner, Vec3 at, Entity target, int weapon, boolean bullet) {
        if (!(round.level() instanceof ServerLevel l)) return;
        Entity by = gunner != null ? gunner : vehicle == null ? null : vehicle.getControllingPassenger();
        if (by == null && vehicle == null) return;
        List<Vec3> w = new ArrayList<>(WAYS.getOrDefault(round, List.of())); w.add(at);
        Hit h = new Hit(l, at, l.getGameTime(), by instanceof ServerPlayer ? by.getUUID() : null, by instanceof ServerPlayer p ? p.getGameProfile().name() : "", weapon, "",
                vehicle instanceof Heavy ? type(vehicle) : "", vehicle instanceof Heavy ? vehicle.getUUID() : null, w.get(0), w);
        if (target != null && target != vehicle) mark(target, h, by);
        if (bullet) return;
        for (Entity e : l.getEntities(round, new AABB(at, at).inflate(9), e -> e instanceof Heavy || e instanceof ServerPlayer)) if (e != vehicle && e != target) mark(e, h, by);
    }
    /** A charge that was put in place and set off from afar: there is no flight to follow, only the line from the man with the button. */
    public static void plant(Entity charge, ServerPlayer by, Vec3 from, Vec3 at, Entity target, String item) {
        if (by == null || !(charge.level() instanceof ServerLevel l)) return;
        Vec3 a = from == null ? by.getEyePosition() : from;
        Hit h = new Hit(l, at, l.getGameTime(), by.getUUID(), by.getGameProfile().name(), -2, item, "", null, a, List.of(a, at));
        if (target != null) mark(target, h, by);
        for (Entity e : l.getEntities(charge, new AABB(at, at).inflate(9), e -> e instanceof Heavy || e instanceof ServerPlayer)) if (e != target) mark(e, h, by);
    }
    private static void mark(Entity e, Hit h, Entity by) {
        if (e == by) return;
        LAST.put(e, h);
        for (Entity p : e.getPassengers()) if (p != by) LAST.put(p, h);
    }

    /** Once in a while: who sits in what. */
    static void watch() {
        for (ServerPlayer p : War.players()) if (p.getRootVehicle() instanceof Heavy h) {
            Entity e = h.self(); if (e.getControllingPassenger() == p) CREWS.put(e, new Crew(p.getUUID(), p.getGameProfile().name(), false, e.level().getGameTime()));
        }
        if (PAIRS.size() > 500) PAIRS.values().removeIf(t -> War.now() - t > 600_000);
    }
    private static Crew crew(Entity e) {
        for (Entity p : e.getPassengers()) {
            if (p instanceof ServerPlayer s) return new Crew(s.getUUID(), s.getGameProfile().name(), false, e.level().getGameTime());
            if (p instanceof SoldierEntity) return new Crew(null, "", true, e.level().getGameTime());
        }
        return CREWS.get(e);
    }
    /** Whose it was, for the wreck. Null when nobody has ever driven it. */
    public static String[] keeper(Entity e) { Crew c = crew(e); return c == null || c.who == null ? null : new String[]{c.who.toString(), c.name}; }

    // ------------------------------------------------------------------ the end of it
    /** A machine has just come apart. */
    public static void wrecked(Entity e) {
        if (!(e.level() instanceof ServerLevel l)) return;
        Hit h = LAST.get(e); if (h != null && l.getGameTime() - h.time > 600) h = null;                // thirty seconds: long enough for a burning aircraft to come down
        if (h != null) for (Entity p : e.getPassengers()) if (p instanceof ServerPlayer) LAST.put(p, new Hit(h.level, h.at, l.getGameTime(), h.who, h.name, h.weapon, h.item, h.mount, h.mountId, h.from, h.way));
        Arena.lost(e, h);
        if (h == null || h.who == null || Arena.here(l)) return;
        ServerPlayer k = l.getServer().getPlayerList().getPlayer(h.who); Crew c = crew(e);
        if (k == null || c == null || l.getGameTime() - c.time > 1200 || h.who.equals(c.who) || c.who != null && War.friends(h.who, c.who)) return;        // empty, one's own or a friend's: no glory in that
        String pair = h.who + ">" + (c.who == null ? "npc" : c.who); long was = PAIRS.getOrDefault(pair, 0L);
        if (c.who != null) { if (War.now() - was < 600_000) return; PAIRS.put(pair, War.now()); }
        int far = (int) h.from.distanceTo(h.at);
        Trophies.scored(k, h.mountId);
        Trophies.feat(k, group(e)); if (far >= 1000) Trophies.feat(k, "far");
        Jobs.xp(k, c.soldier ? 12 : 40); Jobs.pay(k, c.soldier ? 40 : 150);
        CompoundTag t = new CompoundTag(); t.putString("type", type(e)); t.putString("who", c.name); t.putInt("far", far); OsServer.tell(k, "kill", t);
    }
    static String group(Entity e) {
        return e instanceof com.monolith.f35b.entity.AircraftEntity || e instanceof com.monolith.f35b.entity.HeliEntity ? "air" : e instanceof com.monolith.f35b.entity.ShipEntity || e instanceof com.monolith.f35b.entity.LunEntity ? "sea" : "ground";
    }

    /** What felled a man who does not die at once but lies wounded: if nobody helps him, that round is to blame, however long it takes. */
    private static final Map<Entity, Hit> FELLED = new WeakHashMap<>();
    public static void fell(ServerPlayer p) { Hit h = LAST.get(p); if (h != null && h.level == p.level() && p.level().getGameTime() - h.time <= 100) FELLED.put(p, h); else FELLED.remove(p); }
    public static void rose(ServerPlayer p) { FELLED.remove(p); }
    private static void died(ServerPlayer p, Entity by) {
        Hit h = LAST.get(p), before = FELLED.remove(p); long now = p.level().getGameTime();
        if (h != null && (h.level != p.level() || now - h.time > 100)) h = null;
        if (h == null && before != null && before.level == p.level()) h = before;
        if (h == null && by instanceof LivingEntity b && by != p) h = hand(p, b);
        if (h != null) show(p, h);
    }
    /** A rifle, a sword, a creeper: there is no round to follow, only the line between the two. */
    private static Hit hand(ServerPlayer p, LivingEntity b) {
        Vec3 a = b.getEyePosition(), c = p.position().add(0, 1, 0);
        return new Hit(p.level(), c, p.level().getGameTime(), b instanceof ServerPlayer ? b.getUUID() : null, b.getDisplayName().getString(), -2, b.getMainHandItem().isEmpty() ? "" : b.getMainHandItem().getItem().getDescriptionId(), "", null, a, List.of(a, c));
    }
    static Hit last(Entity e) { Hit h = LAST.get(e); return h == null || e.level().getGameTime() - h.time > 200 ? null : h; }
    /** A man under fire may not slip away. */
    static boolean hot(ServerPlayer p) { Hit h = LAST.get(p); return h != null && h.level == p.level() && p.level().getGameTime() - h.time < 600; }

    /** Somebody leaves the server. His machine goes with him, as the game does it with a boat, but not out of a fight; and what is not his stays where it stands. */
    public static void leaves(ServerPlayer p) {
        if (!(p.getRootVehicle() instanceof Heavy h) || Arena.here(p.level())) return;
        Entity e = h.self(); UUID owner = e.getAttached(com.monolith.f35b.suit.Livery.OWNER);
        boolean his = e.getControllingPassenger() == p && (owner == null ? OsServer.keeps(p, e) : owner.equals(p.getUUID())), stands = e.getDeltaMovement().lengthSqr() < .02;
        if (hot(p) || !his && stands) p.stopRiding();
    }

    /** Sends the last seconds of the round to the one it was meant for. Points are sixteenths of a block from where it burst. */
    static void show(ServerPlayer p, Hit h) {
        List<Vec3> w = new ArrayList<>();
        for (int i = h.way.size() - 1; i >= 0; i--) { Vec3 v = h.way.get(i); if (v.distanceTo(h.at) > 140) { if (!w.isEmpty()) { Vec3 in = w.get(0); double d = in.distanceTo(v), k = Math.min(1, Math.max(0, (140 - in.distanceTo(h.at)) / Math.max(1, d))); w.add(0, in.lerp(v, k)); } break; } w.add(0, v); }
        int n = Math.min(48, w.size()); int[] q = new int[n * 3];
        for (int i = 0; i < n; i++) { Vec3 v = w.get(n < 2 ? 0 : i * (w.size() - 1) / (n - 1)).subtract(h.at); q[i * 3] = (int) Math.round(v.x * 16); q[i * 3 + 1] = (int) Math.round(v.y * 16); q[i * 3 + 2] = (int) Math.round(v.z * 16); }
        CompoundTag t = new CompoundTag(); t.putDouble("x", h.at.x); t.putDouble("y", h.at.y); t.putDouble("z", h.at.z); t.putIntArray("w", q);
        t.putString("who", h.name); t.putInt("k", h.weapon); t.putString("i", h.item); t.putString("m", h.mount); t.putInt("far", (int) h.from.distanceTo(h.at));
        ServerPlayer k = h.who == null ? null : p.level().getServer().getPlayerList().getPlayer(h.who); t.putFloat("hp", k == null ? -1 : k.getHealth());
        OsServer.tell(p, "replay", t);
    }
    static String type(Entity e) { return EntityType.getKey(e.getType()).getPath(); }
    private Blame() { }
}
