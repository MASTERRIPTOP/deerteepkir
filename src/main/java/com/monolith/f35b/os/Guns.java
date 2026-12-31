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
    private static final class Call { UUID gun; Remote.Mission m; int ticks, /* one after the other when many fire at once */ wait; boolean quiet; }
    /** So many fire at one press, so many can be tied to one computer; how far apart the points of a spread salvo lie. */
    public static final int MOST = 20, TIED = 40;
    public static final double STEP = 20;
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
        if (old != null && old.getStringOr("who", "").equals(me)) { OsServer.note(p, "Уже привязано к твоему КПК. Открой «Удар»", "Already tied to your computer. Open Strike"); tell(p, -1); return; }
        if (manned(e, p)) { OsServer.note(p, "В технике экипаж, привязать нельзя", "There is a crew inside"); return; }
        if (old != null) { ServerPlayer o = server.getPlayerList().getPlayer(UUID.fromString(old.getStringOr("who", me))); if (o != null) OsServer.note(o, "Связь потеряна: твою установку перепривязали", "Link lost: somebody has tied your launcher to himself"); }
        int n = 0; for (CompoundTag c : LINKS.values()) if (c.getStringOr("who", "").equals(me)) n++;
        if (n >= TIED) { OsServer.note(p, "Привязано уже " + TIED + " установок, отвяжи лишние", TIED + " launchers are tied already"); return; }
        tie(e, me); int more = 1;
        // with the sneak key held the whole battery around it comes along
        if (p.isShiftKeyDown()) for (Entity q : e.level().getEntities(e, e.getBoundingBox().inflate(64, 24, 64), q -> q instanceof Remote r && r.remote() && !q.isRemoved() && !LINKS.containsKey(q.getUUID()) && !manned(q, p))) { if (n + more >= TIED) break; tie(q, me); more++; }
        OsServer.touch();
        if (more > 1) OsServer.note(p, "Привязано установок: " + more + ". Отметь в «Ударе» до " + MOST + " и жми «Пуск»", more + " launchers tied. Tick up to " + MOST + " in Strike and press Fire");
        else OsServer.note(p, "Привязано! Открой в КПК «Удар» и ткни по карте", "Tied! Open Strike on the computer and tap the map");
        e.level().playSound(null, e.blockPosition(), MonolithF35B.SND_OS_OPEN, net.minecraft.sounds.SoundSource.PLAYERS, 0.8f, 1.3f); tell(p, -1);
    }
    private static void tie(Entity e, String me) { CompoundTag c = new CompoundTag(); c.putString("who", me); c.putString("id", e.getStringUUID()); c.putString("type", type(e)); where(c, e); LINKS.put(e.getUUID(), c); SEEN.put(e.getUUID(), e); }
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
            case "volley" -> {
                int x = t.getIntOr("x", 0), z = t.getIntOr("z", 0), n = Math.max(1, Math.min(Remote.PACK, t.getIntOr("n", Remote.PACK))); if (Math.abs((long) x) > 29_000_000 || Math.abs((long) z) > 29_000_000) return true;
                List<UUID> all = many(t); boolean area = t.getBooleanOr("area", false); int away = 0; Map<String, int[]> why = new LinkedHashMap<>(); Map<String, String> en = new java.util.HashMap<>();
                for (UUID id : all) {
                    if (!may(p, id) || CALLS.stream().anyMatch(q -> q.gun.equals(id))) continue;
                    double r = area ? STEP * Math.sqrt(away) : 0, a = away * 2.39996;                                // a sunflower: every next one a step further out
                    Remote.Mission m = new Remote.Mission(p.getUUID(), x + (int) Math.round(Math.cos(a) * r), z + (int) Math.round(Math.sin(a) * r), n, 0); Entity e = find(id);
                    String[] no = e == null ? LINKS.containsKey(id) ? null : new String[]{"Нет на месте", "Gone"} : refuse(e, m);
                    if (no != null) { why.computeIfAbsent(no[0], k -> new int[1])[0]++; en.put(no[0], no[1]); continue; }
                    Call q = new Call(); q.gun = id; q.m = m; q.wait = away * 6; q.quiet = true; CALLS.add(q); away++;
                }
                StringBuilder a = new StringBuilder("Пуск: " + away + " из " + all.size()), b = new StringBuilder("Fire: " + away + " of " + all.size()); why.forEach((k, v) -> { a.append(". ").append(k).append(": ").append(v[0]); b.append(". ").append(en.get(k)).append(": ").append(v[0]); });
                OsServer.note(p, a.toString(), b.toString()); tell(p, -1);
            }
            case "holdall" -> { int off = 0; for (UUID id : many(t)) { if (!may(p, id)) continue; if (CALLS.removeIf(q -> q.gun.equals(id))) off++; else if (find(id) instanceof Remote r && r.mission() != null) { r.mission(null); off++; } } if (off > 0) OsServer.note(p, "Отбой: " + off, "Cancelled: " + off); tell(p, -1); }
            case "hold" -> { UUID id = uuid(t); if (id == null || !may(p, id)) return true; CALLS.removeIf(q -> q.gun.equals(id)); if (find(id) instanceof Remote r && r.mission() != null) { r.mission(null); OsServer.note(p, "Отбой", "Cancelled"); } tell(p, -1); }
            case "untie" -> { UUID id = uuid(t); CompoundTag c = id == null ? null : LINKS.get(id); if (c != null && c.getStringOr("who", "").equals(p.getStringUUID())) { LINKS.remove(id); OsServer.touch(); } tell(p, -1); }
            default -> { return false; }
        }
        return true;
    }
    /** Those that were ticked, each once and no more than may fire together. */
    private static List<UUID> many(CompoundTag t) {
        ListTag l = t.getListOrEmpty("ids"); java.util.LinkedHashSet<UUID> s = new java.util.LinkedHashSet<>();
        for (int i = 0; i < l.size() && s.size() < MOST; i++) try { s.add(UUID.fromString(l.getStringOr(i, ""))); } catch (IllegalArgumentException e) { }
        return List.copyOf(s);
    }
    private static UUID uuid(CompoundTag t) { try { return UUID.fromString(t.getStringOr("id", "")); } catch (IllegalArgumentException e) { return null; } }
    /** His own with the computer at hand, or a mortar he stands beside. */
    private static boolean may(ServerPlayer p, UUID id) {
        CompoundTag c = LINKS.get(id); if (c != null && c.getStringOr("who", "").equals(p.getStringUUID()) && OsServer.linked(p)) return true;
        return find(id) instanceof MortarEntity m && m.level() == p.level() && m.distanceToSqr(p) < 64;
    }
    private static void order(ServerPlayer p, Entity e, Remote.Mission m) {
        String[] no = refuse(e, m);
        if (no != null) { if (p != null) OsServer.note(p, no[0], no[1]); return; }
        ((Remote) e).mission(m); Remote.awake((ServerLevel) e.level(), e.getX(), e.getZ());
    }
    /** Why it cannot do that now, in both languages, or null. */
    private static String[] refuse(Entity e, Remote.Mission m) {
        Remote r = (Remote) e; double d = Math.hypot(m.x + 0.5 - e.getX(), m.z + 0.5 - e.getZ());
        String ru = null, en = null;
        if (r.mission() != null) { ru = "Уже выполняет приказ"; en = "It is busy with an order"; }
        else if (manned(e, null)) { ru = "В технике экипаж, стреляет он"; en = "There is a crew inside, they do the shooting"; }
        else if (Jam.on(e) && !com.monolith.f35b.space.Orbit.linked("p:" + m.by)) { ru = "Помехи: установка не слышит планшет"; en = "Jamming: the launcher does not hear the tablet"; }
        else if (r.remoteReload() > 0) { ru = "Перезаряжается"; en = "Reloading"; } else if (r.remoteRounds() <= 0) { ru = "Нет снарядов: поднеси их к установке или поставь рядом ящик с боеприпасами"; en = "Out of shells: bring some to the launcher or set an ammunition crate beside it"; }
        else if (d < r.remoteMin()) { ru = "Слишком близко"; en = "Too close"; } else if (d > r.remoteMax()) { ru = "Не достанет"; en = "Out of reach"; }
        return ru == null ? null : new String[]{ru, en};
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
            t.putInt("eid", e.getId()); t.putInt("min", r.remoteMin()); t.putInt("max", r.remoteMax()); t.putInt("n", r.remoteRounds()); t.putInt("v", r.remoteVolley()); t.putInt("p", r.remotePack()); t.putFloat("rel", (float) r.remoteReload()); t.putInt("st", r.remoteStage()); t.putFloat("pr", r.remoteProgress());
            t.putFloat("t0", (float) r.remoteFlight(0)); t.putFloat("t1", (float) r.remoteFlight(1000)); t.putBoolean("driver", manned(e, null)); t.putBoolean("jam", Jam.on(e));
            if (r.mission() != null) { t.putInt("tx", r.mission().x); t.putInt("tz", r.mission().z); }
            if (e instanceof TruckEntity) t.putInt("w", ((TruckEntity) e).kind);
            for (String k : new String[]{"min", "max", "t0", "t1", "n", "v", "p"}) c.put(k, t.get(k).copy());          // known of it even while it sleeps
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
            if (q.wait > 0) { q.wait--; continue; }
            Entity e = find(q.gun); if (e != null) { if (e.tickCount > 5) { i.remove(); order(q.quiet ? null : p, e, q.m); } continue; }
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
