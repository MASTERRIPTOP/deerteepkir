package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.MortarEntity;
import com.monolith.f35b.entity.Remote;
import com.monolith.f35b.entity.TruckEntity;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** Launchers and mortars tied to pocket computers. Whoever touches a launcher with his computer last is its master; the order then reaches it from anywhere. */
public final class Guns {
    /** Launcher to what is known about it: "who", "type", last place. */
    static final Map<UUID, CompoundTag> LINKS = new LinkedHashMap<>();
    private static final Map<UUID, Entity> SEEN = new WeakHashMap<>();
    /** Orders for launchers that are still asleep in unloaded land. */
    private static final class Call { UUID gun; Remote.Mission m; int ticks; }
    private static final List<Call> CALLS = new ArrayList<>();
    private static final Map<ServerPlayer, Integer> TOUCHED = new WeakHashMap<>();
    static MinecraftServer server;

    static void init() {
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (!p.getItemInHand(hand).is(OsBlocks.PDA) || !(e instanceof Remote r) || !r.remote() || p.isSpectator() || p.isPassenger()) return InteractionResult.PASS;
            if (p instanceof ServerPlayer sp && TOUCHED.getOrDefault(sp, -99) + 10 < sp.tickCount) { TOUCHED.put(sp, sp.tickCount); link(sp, e); }
            return InteractionResult.SUCCESS;
        });
    }
    static void clear() { LINKS.clear(); SEEN.clear(); CALLS.clear(); }

    /** A driver at the wheel or an operator at the launcher's desk: the machine is in somebody's hands, the tablet waits. */
    static boolean manned(Entity e, Entity but) {
        if (e.getControllingPassenger() != null && e.getControllingPassenger() != but) return true;
        if (!(e instanceof com.monolith.f35b.entity.Seats.Host h)) return false;
        Entity op = h.seats().remote(com.monolith.f35b.entity.Seats.GUNNER);
        return op != null && op != but;
    }

    private static void link(ServerPlayer p, Entity e) {
        CompoundTag old = LINKS.get(e.getUUID()); String me = p.getStringUUID();
        if (old != null && old.getStringOr("who", "").equals(me)) { OsServer.note(p, "Уже привязано к твоему КПК. Открой «Удар»", "Already tied to your computer. Open Strike"); return; }
        if (manned(e, p)) { OsServer.note(p, "В технике экипаж, привязать нельзя", "There is a crew inside"); return; }
        if (old != null) { ServerPlayer o = server.getPlayerList().getPlayer(UUID.fromString(old.getStringOr("who", me))); if (o != null) OsServer.note(o, "Связь потеряна: твою установку перепривязали", "Link lost: somebody has tied your launcher to himself"); }
        int n = 0; for (CompoundTag c : LINKS.values()) if (c.getStringOr("who", "").equals(me)) n++;
        if (n >= 24) { OsServer.note(p, "Привязано уже 24 установки, отвяжи лишние", "24 launchers are tied already"); return; }
        CompoundTag c = new CompoundTag(); c.putString("who", me); c.putString("id", e.getStringUUID()); c.putString("type", type(e)); where(c, e); LINKS.put(e.getUUID(), c); SEEN.put(e.getUUID(), e); OsServer.touch();
        OsServer.note(p, "Привязано! Открой в КПК «Удар» и ткни по карте", "Tied! Open Strike on the computer and tap the map");
        e.level().playSound(null, e.blockPosition(), MonolithF35B.SND_OS_OPEN, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.3f); tell(p, -1);
    }
    private static String type(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }
    private static void where(CompoundTag c, Entity e) { c.putInt("x", e.getBlockX()); c.putInt("y", e.getBlockY()); c.putInt("z", e.getBlockZ()); c.putString("d", e.level().dimension().identifier().toString()); }
    /** The thing is no more. */
    public static void gone(Entity e) { if (LINKS.remove(e.getUUID()) != null) OsServer.touch(); }

    private static Entity find(UUID id) {
        Entity e = SEEN.get(id); if (e != null && !e.isRemoved()) return e;
        for (ServerLevel l : server.getAllLevels()) { e = l.getEntity(id); if (e != null) { SEEN.put(id, e); return e; } }
        return null;
    }
    private static ServerLevel level(String d) { for (ServerLevel l : server.getAllLevels()) if (l.dimension().identifier().toString().equals(d)) return l; return null; }

    // ------------------------------------------------------------------ the pocket computer asks
    /** @return whether this was for us */
    static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        switch (op) {
            case "guns" -> tell(p, t.getIntOr("near", -1));
            case "fire" -> {
                UUID id = uuid(t); if (id == null || !may(p, id)) return true;
                int x = t.getIntOr("x", 0), z = t.getIntOr("z", 0), n = Math.max(1, Math.min(40, t.getIntOr("n", 1))), k = t.getIntOr("k", 0); if (Math.abs((long) x) > 29_000_000 || Math.abs((long) z) > 29_000_000) return true;
                for (Call q : CALLS) if (q.gun.equals(id)) return true;
                Remote.Mission m = new Remote.Mission(p.getUUID(), x, z, n, k == MortarEntity.SMOKE ? k : 0); Entity e = find(id);
                if (e != null) order(p, e, m); else { CompoundTag c = LINKS.get(id); if (c == null) return true; Call q = new Call(); q.gun = id; q.m = m; CALLS.add(q); }
                tell(p, e == null ? -1 : e.getId());
            }
            case "hold" -> { UUID id = uuid(t); if (id == null || !may(p, id)) return true; CALLS.removeIf(q -> q.gun.equals(id)); if (find(id) instanceof Remote r && r.mission() != null) { r.mission(null); OsServer.note(p, "Отбой", "Cancelled"); } tell(p, -1); }
            case "untie" -> { UUID id = uuid(t); CompoundTag c = id == null ? null : LINKS.get(id); if (c != null && c.getStringOr("who", "").equals(p.getStringUUID())) { LINKS.remove(id); OsServer.touch(); } tell(p, -1); }
            default -> { return false; }
        }
        return true;
    }
    private static UUID uuid(CompoundTag t) { try { return UUID.fromString(t.getStringOr("id", "")); } catch (IllegalArgumentException e) { return null; } }
    /** His own with the computer at hand, or a mortar he stands beside. */
    private static boolean may(ServerPlayer p, UUID id) {
        CompoundTag c = LINKS.get(id); if (c != null && c.getStringOr("who", "").equals(p.getStringUUID()) && OsServer.linked(p)) return true;
        return find(id) instanceof MortarEntity m && m.level() == p.level() && m.distanceToSqr(p) < 64;
    }
    private static void order(ServerPlayer p, Entity e, Remote.Mission m) {
        Remote r = (Remote) e; double d = Math.hypot(m.x + 0.5 - e.getX(), m.z + 0.5 - e.getZ());
        String ru = null, en = null;
        if (r.mission() != null) { ru = "Уже выполняет приказ"; en = "It is busy with an order"; }
        else if (manned(e, null)) { ru = "В технике экипаж, стреляет он"; en = "There is a crew inside, they do the shooting"; }
        else if (Jam.on(e)) { ru = "Помехи: установка не слышит планшет"; en = "Jamming: the launcher does not hear the tablet"; }
        else if (r.remoteReload() > 0 || r.remoteRounds() <= 0) { ru = "Перезаряжается"; en = "Reloading"; }
        else if (d < r.remoteMin()) { ru = "Слишком близко"; en = "Too close"; } else if (d > r.remoteMax()) { ru = "Не достанет"; en = "Out of reach"; }
        if (ru != null) { if (p != null) OsServer.note(p, ru, en); return; }
        r.mission(m); Remote.awake((ServerLevel) e.level(), e.getX(), e.getZ());
    }

    // ------------------------------------------------------------------ and is told
    private static void tell(ServerPlayer p, int near) {
        ListTag l = new ListTag(); String me = p.getStringUUID(); Entity by = near < 0 ? null : p.level().getEntity(near);
        if (OsServer.linked(p)) for (var x : LINKS.entrySet()) if (x.getValue().getStringOr("who", "").equals(me)) { Entity e = find(x.getKey()); if (e != null) where(x.getValue(), e); l.add(show(x.getKey(), x.getValue(), e)); }
        if (by instanceof MortarEntity m && m.distanceToSqr(p) < 64 && (!LINKS.containsKey(m.getUUID()) || !LINKS.get(m.getUUID()).getStringOr("who", "").equals(me) || !OsServer.linked(p))) { CompoundTag c = new CompoundTag(); c.putString("id", m.getStringUUID()); c.putString("type", type(m)); where(c, m); c = show(m.getUUID(), c, m); c.putBoolean("here", true); l.add(c); }
        CompoundTag t = new CompoundTag(); t.put("list", l); OsServer.tell(p, "guns", t);
    }
    private static CompoundTag show(UUID id, CompoundTag c, Entity e) {
        CompoundTag t = c.copy(); boolean call = false; for (Call q : CALLS) if (q.gun.equals(id)) call = true; t.putBoolean("call", call); t.putBoolean("up", e != null);
        if (e instanceof Remote r) {
            t.putInt("eid", e.getId()); t.putInt("min", r.remoteMin()); t.putInt("max", r.remoteMax()); t.putInt("n", r.remoteRounds()); t.putFloat("rel", (float) r.remoteReload()); t.putInt("st", r.remoteStage()); t.putFloat("pr", r.remoteProgress());
            t.putFloat("t0", (float) r.remoteFlight(0)); t.putFloat("t1", (float) r.remoteFlight(1000)); t.putBoolean("driver", manned(e, null)); t.putBoolean("jam", Jam.on(e));
            if (r.mission() != null) { t.putInt("tx", r.mission().x); t.putInt("tz", r.mission().z); }
            if (e instanceof TruckEntity) t.putInt("w", ((TruckEntity) e).kind);
            for (String k : new String[]{"min", "max", "t0", "t1"}) c.put(k, t.get(k).copy());
        }
        return t;
    }
    /** The first round has left. */
    public static void away(ServerLevel l, Entity e, Remote.Mission m) {
        ServerPlayer p = l.getServer().getPlayerList().getPlayer(m.by); if (p == null) return;
        CompoundTag t = new CompoundTag(); t.putString("type", type(e)); t.putInt("x", m.x); t.putInt("z", m.z); t.putString("d", l.dimension().identifier().toString()); t.putFloat("s", (float) ((Remote) e).remoteFlight(Math.hypot(m.x + 0.5 - e.getX(), m.z + 0.5 - e.getZ()))); OsServer.tell(p, "shot", t);
    }
    public static void failed(ServerLevel l, Entity e, Remote.Mission m, String ru, String en) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(m.by); if (p != null) OsServer.note(p, ru, en); }

    static void tick() {
        for (Iterator<Call> i = CALLS.iterator(); i.hasNext(); ) {
            Call q = i.next(); CompoundTag c = LINKS.get(q.gun); ServerPlayer p = server.getPlayerList().getPlayer(q.m.by); if (c == null) { i.remove(); continue; }
            Entity e = find(q.gun); if (e != null) { if (e.tickCount > 5) { i.remove(); order(p, e, q.m); } continue; }
            ServerLevel l = level(c.getStringOr("d", "")); if (l != null && q.ticks % 40 == 0) Remote.awake(l, c.getIntOr("x", 0), c.getIntOr("z", 0));
            if (++q.ticks > 300) { i.remove(); LINKS.remove(q.gun); OsServer.touch(); if (p != null) OsServer.note(p, "Установка не отвечает: её больше нет на месте", "No answer: the launcher is not there any more"); }
        }
        if (server.getTickCount() % 100 == 0) for (Iterator<Map.Entry<UUID, CompoundTag>> i = LINKS.entrySet().iterator(); i.hasNext(); ) {
            var x = i.next(); Entity e = SEEN.get(x.getKey()); if (e == null) continue;
            if (e.isRemoved() && e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) { ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(x.getValue().getStringOr("who", ""))); if (p != null) { CompoundTag t = new CompoundTag(); t.putString("name", x.getValue().getStringOr("type", "")); OsServer.tell(p, "lost", t); } i.remove(); SEEN.remove(x.getKey()); OsServer.touch(); } else if (!e.isRemoved()) where(x.getValue(), e);
        }
    }
    private Guns() { }
}
