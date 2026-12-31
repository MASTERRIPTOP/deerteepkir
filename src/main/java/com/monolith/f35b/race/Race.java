package com.monolith.f35b.race;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.War;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Races through rings in the air. A track is a row of rings, each looked through in one direction; the clock runs from the first to the last. Three tracks are made for every
 * world round its spawn, the staff may lay more. Whoever flies alone flies against the best time, and sees the one who made it as a light that flies ahead of him; several can
 * start together, with a stake. The server alone looks who has gone through what: it knows where every machine is twenty times a second and reckons the moment between two ticks.
 */
public final class Race {
    private Race() { }
    /** x, y, z of the middle, the way through it, and how wide it is from the middle. */
    public static final class Ring { public double x, y, z, dx, dy, dz, r = 15; }
    public static final class Mark { public String id = "", name = "", craft = ""; public long ms, at; public long[] split = new long[0]; }
    public static final class Track { public String id = "", name = "", by = ""; public boolean made; public List<Ring> rings = new ArrayList<>(); public List<Mark> best = new ArrayList<>(); /** How the best one flew: x, y, z every four ticks. */ public int[] way = new int[0]; public int flown;
        double length() { double l = 0; for (int i = 1; i < rings.size(); i++) { Ring a = rings.get(i - 1), b = rings.get(i); l += Math.sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y) + (a.z - b.z) * (a.z - b.z)); } return l; }
        Mark mine(String id) { for (Mark m : best) if (m.id.equals(id)) return m; return null; } }
    private static final class Book { int form = 1; List<Track> tracks = new ArrayList<>(); }
    private static Book book = new Book(); private static boolean dirty; private static MinecraftServer server;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    public static final int MOST = 60, KEPT = 50; private static final long FIRST = 2000, BETTER = 700, RECORD = 5000;

    /** One man on a track. */
    private static final class Run { Track t; int next; double start = -1; Entity ride; double px, py, pz; boolean known; long[] split; List<Integer> way = new ArrayList<>(); int beat, still; Meet meet; int place; }
    private static final Map<UUID, Run> RUNS = new HashMap<>();
    /** Several who start together. */
    private static final class Meet { int id; Track t; long stake, pot; UUID by; String name; Set<UUID> in = new HashSet<>(); int count = -1, done; double go; List<UUID> order = new ArrayList<>(); boolean on; long made = System.currentTimeMillis(); }
    private static final List<Meet> MEETS = new ArrayList<>(); private static int ids = 1; private static int tick;
    /** The one of the staff who lays a track just now. */
    private static final Map<UUID, Track> LAYS = new HashMap<>();

    // ------------------------------------------------------------------ what is kept
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_races.json"); }
    private static void load(MinecraftServer s) {
        server = s; book = new Book(); dirty = false; RUNS.clear(); MEETS.clear(); LAYS.clear(); try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.tracks != null) { b.tracks.removeIf(t -> t == null || t.rings == null || t.rings.size() < 2); for (Track t : b.tracks) { if (t.best == null) t.best = new ArrayList<>(); if (t.way == null) t.way = new int[0]; } book = b; } } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_races.json: " + e); }
    }
    private static void save() { if (!dirty || server == null) return; try { Files.writeString(file(), GSON.toJson(book), StandardCharsets.UTF_8); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_races.json: " + e); } }

    // ------------------------------------------------------------------ the three that every world has
    private static double ground(ServerLevel l, double x, double z) { int a = (int) Math.floor(x), b = (int) Math.floor(z); if (l.hasChunk(a >> 4, b >> 4)) return Math.max(l.getSeaLevel(), l.getHeight(Heightmap.Types.MOTION_BLOCKING, a, b)); return Math.max(l.getSeaLevel(), l.getChunkSource().getGenerator().getBaseHeight(a, b, Heightmap.Types.WORLD_SURFACE_WG, l, l.getChunkSource().randomState())); }
    /** A round of rings about a place that never comes nearer to the land than it should, nor climbs steeper than a machine likes. */
    public static Track lay(ServerLevel l, String id, String name, double cx, double cz, int n, double wide, double wave, double high, double r, long seed) {
        Random q = new Random(seed); double p1 = q.nextDouble() * 6.28, p2 = q.nextDouble() * 6.28; double[] x = new double[n], y = new double[n], z = new double[n]; Track t = new Track(); t.id = id; t.name = name; t.made = true;
        for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n, d = wide * (1 + wave * (0.6 * Math.sin(3 * a + p1) + 0.4 * Math.sin(5 * a + p2))); x[i] = cx + Math.cos(a) * d; z[i] = cz + Math.sin(a) * d; }
        for (int i = 0; i < n; i++) { double g = -1e9; int k = (i + 1) % n; for (int s = 0; s <= 6; s++) { double f = s / 6.0; g = Math.max(g, ground(l, x[i] + (x[k] - x[i]) * f, z[i] + (z[k] - z[i]) * f)); int b = (i + n - 1) % n; g = Math.max(g, ground(l, x[i] + (x[b] - x[i]) * f * 0.5, z[i] + (z[b] - z[i]) * f * 0.5)); } y[i] = g + high * (0.75 + q.nextDouble() * 0.9); }
        for (int round = 0; round < 40; round++) for (int i = 0; i < n; i++) { int k = (i + 1) % n; double far = Math.hypot(x[k] - x[i], z[k] - z[i]) * 0.24; if (y[i] < y[k] - far) y[i] = y[k] - far; if (y[k] < y[i] - far) y[k] = y[i] - far; }
        double top = l.getMaxY() + 40; for (int i = 0; i < n; i++) { int b = (i + n - 1) % n, k = (i + 1) % n; Ring o = new Ring(); o.x = x[i]; o.y = Math.min(top, y[i]); o.z = z[i]; o.r = r; way(o, x[k] - x[b], (y[k] - y[b]) * 0.8, z[k] - z[b]); t.rings.add(o); }
        Ring f = t.rings.get(0), e = new Ring(); e.x = f.x; e.y = f.y; e.z = f.z; e.dx = f.dx; e.dy = f.dy; e.dz = f.dz; e.r = f.r; t.rings.add(e); return t;                      // where it began it ends
    }
    private static void way(Ring o, double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); if (l < 1e-6) { o.dz = 1; return; } o.dx = x / l; o.dy = y / l; o.dz = z / l; }
    private static void three() {
        if (book.tracks.stream().anyMatch(t -> t.made)) return; ServerLevel l = server.overworld(); var at = l.getRespawnData().pos(); long seed = 4711;
        try { book.tracks.add(0, lay(l, "sprint", "Спринт", at.getX(), at.getZ(), 9, 430, 0.10, 46, 17, seed)); book.tracks.add(1, lay(l, "slalom", "Слалом", at.getX(), at.getZ(), 20, 560, 0.30, 40, 15, seed + 1)); book.tracks.add(2, lay(l, "grand", "Большой круг", at.getX(), at.getZ(), 26, 1500, 0.22, 60, 19, seed + 2)); dirty = true; System.out.println("[monolith_f35b] races: three tracks are laid round " + at.getX() + " " + at.getZ()); }
        catch (RuntimeException e) { System.err.println("[monolith_f35b] races: no tracks for this world: " + e); }
    }

    // ------------------------------------------------------------------ what is told
    private static CompoundTag brief(Track t, String me) {
        CompoundTag c = new CompoundTag(); c.putString("id", t.id); c.putString("n", t.name); c.putString("by", t.by); c.putInt("len", (int) t.length()); c.putInt("flown", t.flown); int[] r = new int[t.rings.size() * 3]; for (int i = 0; i < t.rings.size(); i++) { Ring o = t.rings.get(i); r[i * 3] = (int) Math.round(o.x); r[i * 3 + 1] = (int) Math.round(o.y); r[i * 3 + 2] = (int) Math.round(o.z); } c.putIntArray("r", r);
        ListTag b = new ListTag(); for (int i = 0; i < Math.min(5, t.best.size()); i++) { Mark m = t.best.get(i); CompoundTag q = new CompoundTag(); q.putString("n", m.name); q.putLong("ms", m.ms); q.putString("c", m.craft); b.add(q); } c.put("best", b); Mark m = t.mine(me); if (m != null) { c.putLong("my", m.ms); c.putInt("rank", t.best.indexOf(m) + 1); } return c;
    }
    private static void all(ServerPlayer p) {
        three(); CompoundTag c = new CompoundTag(); ListTag l = new ListTag(); for (Track t : book.tracks) l.add(brief(t, p.getStringUUID())); c.put("tracks", l); ListTag q = new ListTag(); for (Meet m : MEETS) { CompoundTag o = new CompoundTag(); o.putInt("id", m.id); o.putString("t", m.t.id); o.putString("n", m.name); o.putLong("s", m.stake); o.putLong("pot", m.pot); o.putInt("men", m.in.size()); o.putBoolean("in", m.in.contains(p.getUUID())); o.putBoolean("by", m.by.equals(p.getUUID())); o.putBoolean("on", m.on || m.count >= 0); q.add(o); } c.put("meets", q);
        Run r = RUNS.get(p.getUUID()); c.putString("run", r == null ? "" : r.t.id); OsServer.tell(p, "race.all", c);
    }
    private static void everyone() { for (ServerPlayer p : server.getPlayerList().getPlayers()) all(p); }
    private static void chat(String s) { for (ServerPlayer p : server.getPlayerList().getPlayers()) p.sendSystemMessage(Component.literal(s).withColor(0xF0B04A)); System.out.println("[monolith_f35b] race: " + s); }
    static String time(long ms) { return ms / 60000 + ":" + String.format(Locale.ROOT, "%02d.%03d", ms / 1000 % 60, ms % 1000); }
    private static Track track(String id) { for (Track t : book.tracks) if (t.id.equals(id)) return t; return null; }

    /** Everything a player's game needs to draw a track: the rings as they stand, the best time with its parts, and how it was flown. */
    private static void show(ServerPlayer p, Run r) {
        CompoundTag c = new CompoundTag(); c.putString("id", r.t.id); c.putString("n", r.t.name); int n = r.t.rings.size(); int[] a = new int[n * 7]; for (int i = 0; i < n; i++) { Ring o = r.t.rings.get(i); a[i * 7] = (int) Math.round(o.x * 16); a[i * 7 + 1] = (int) Math.round(o.y * 16); a[i * 7 + 2] = (int) Math.round(o.z * 16); a[i * 7 + 3] = (int) Math.round(o.dx * 10000); a[i * 7 + 4] = (int) Math.round(o.dy * 10000); a[i * 7 + 5] = (int) Math.round(o.dz * 10000); a[i * 7 + 6] = (int) Math.round(o.r * 16); } c.putIntArray("r", a);
        if (!r.t.best.isEmpty()) { Mark m = r.t.best.get(0); c.putString("bn", m.name); c.putLong("bms", m.ms); c.putLongArray("bs", m.split); c.putIntArray("bw", r.t.way); } Mark m = r.t.mine(p.getStringUUID()); if (m != null) c.putLong("my", m.ms); c.putInt("next", r.next); c.putBoolean("meet", r.meet != null); OsServer.tell(p, "race.go", c);
    }
    private static void beat(ServerPlayer p, Run r, long ms, double late) { CompoundTag c = new CompoundTag(); c.putInt("next", r.next); c.putLong("ms", ms); c.putDouble("late", late); if (r.meet != null) { c.putInt("place", placeOf(r)); c.putInt("men", r.meet.in.size()); } OsServer.tell(p, "race.beat", c); }
    private static int placeOf(Run r) { int k = 1 + r.meet.done; for (UUID u : r.meet.in) { Run o = RUNS.get(u); if (o == null || o == r || o.meet != r.meet) continue; if (o.next > r.next || o.next == r.next && left(o) < left(r)) k++; } return k; }
    private static double left(Run r) { Ring o = r.t.rings.get(Math.min(r.next, r.t.rings.size() - 1)); return (o.x - r.px) * (o.x - r.px) + (o.y - r.py) * (o.y - r.py) + (o.z - r.pz) * (o.z - r.pz); }

    // ------------------------------------------------------------------ what is asked
    public static void hear(ServerPlayer p, String op, CompoundTag t) {
        if (server == null) return; Track k = track(t.getStringOr("t", ""));
        switch (op) {
            case "all" -> all(p);
            case "fly" -> { if (k == null) return; String no = fit(p); if (no != null) { OsServer.note(p, no, no); return; } out(p.getUUID(), false); Run r = new Run(); r.t = k; r.split = new long[k.rings.size()]; RUNS.put(p.getUUID(), r); show(p, r); Ring o = k.rings.get(0); lead(p, o, "Старт: " + k.name); OsServer.note(p, "Лети в первое кольцо, время пойдёт с него", "Fly through the first ring, the clock starts there"); all(p); }
            case "stop" -> { out(p.getUUID(), true); all(p); }
            case "way" -> { if (k != null) lead(p, k.rings.get(0), "Старт: " + k.name); }
            case "call" -> call(p, k, Math.max(0, Math.min(1_000_000, t.getLongOr("s", 0))));
            case "join" -> join(p, meet(t.getIntOr("id", 0)));
            case "leave" -> { Meet m = meet(t.getIntOr("id", 0)); if (m != null && !m.on && m.count < 0 && m.in.remove(p.getUUID())) { back(p, m); if (m.by.equals(p.getUUID()) || m.in.isEmpty()) end(m, true); everyone(); } }
            case "go" -> { Meet m = meet(t.getIntOr("id", 0)); if (m == null || !m.by.equals(p.getUUID()) || m.on || m.count >= 0) return; go(p, m); }
            case "wipe" -> { if (k == null || !Staff.commander(p)) return; if (t.getBooleanOr("times", false)) { k.best.clear(); k.way = new int[0]; k.flown = 0; OsServer.note(p, "Рекорды трассы стёрты", "The times are wiped"); } else if (!k.made) { book.tracks.remove(k); OsServer.note(p, "Трасса убрана", "The track is gone"); } dirty = true; everyone(); }
            default -> { }
        }
    }
    private static void lead(ServerPlayer p, Ring o, String n) { CompoundTag c = new CompoundTag(); c.putInt("x", (int) o.x); c.putInt("y", (int) o.y); c.putInt("z", (int) o.z); c.putString("n", n); OsServer.tell(p, "lead", c); }
    private static Entity craft(ServerPlayer p) { Entity e = p.getVehicle(); return e != null && (e instanceof AircraftEntity || e instanceof HeliEntity) && e.getControllingPassenger() == p ? e : null; }
    private static String fit(ServerPlayer p) { return p.level().dimension() != Level.OVERWORLD ? "Гонки только в обычном мире" : craft(p) == null ? "Сядь за штурвал самолёта или вертолёта" : null; }
    private static Meet meet(int id) { for (Meet m : MEETS) if (m.id == id) return m; return null; }
    private static Meet of(UUID u) { for (Meet m : MEETS) if (m.in.contains(u)) return m; return null; }
    private static void back(ServerPlayer p, Meet m) { if (m.stake > 0) { War.give(p, m.stake); m.pot -= m.stake; } }
    private static void call(ServerPlayer p, Track k, long stake) {
        if (k == null || of(p.getUUID()) != null) return; if (stake > 0 && !War.pay(p, stake)) { OsServer.note(p, "Не хватает денег на взнос", "Not enough for the stake"); return; }
        Meet m = new Meet(); m.id = ids++; m.t = k; m.stake = stake; m.pot = stake; m.by = p.getUUID(); m.name = p.getGameProfile().name(); m.in.add(p.getUUID()); MEETS.add(m); chat(m.name + " зовёт в гонку «" + k.name + "»" + (stake > 0 ? ", взнос " + stake + " кр" : ", без взноса") + ". КПК, «Гонки»"); everyone();
    }
    private static void join(ServerPlayer p, Meet m) {
        if (m == null || m.on || m.count >= 0 || of(p.getUUID()) != null) return; if (m.stake > 0 && !War.pay(p, m.stake)) { OsServer.note(p, "Не хватает денег на взнос", "Not enough for the stake"); return; }
        m.in.add(p.getUUID()); m.pot += m.stake; lead(p, m.t.rings.get(0), "Старт: " + m.t.name); for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q != null) OsServer.note(q, p.getGameProfile().name() + " в заезде, вас " + m.in.size(), p.getGameProfile().name() + " joins, you are " + m.in.size()); } everyone();
    }
    private static void go(ServerPlayer p, Meet m) {
        Ring o = m.t.rings.get(0); List<String> no = new ArrayList<>(); for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q == null) continue; if (craft(q) == null) no.add(q.getGameProfile().name() + ": не за штурвалом"); else if (q.distanceToSqr(o.x, o.y, o.z) > 900 * 900) no.add(q.getGameProfile().name() + ": далеко от старта"); }
        if (!no.isEmpty()) { OsServer.note(p, String.join(", ", no), String.join(", ", no)); return; } m.count = 200; for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q == null) continue; out(u, false); Run r = new Run(); r.t = m.t; r.meet = m; r.split = new long[m.t.rings.size()]; RUNS.put(u, r); show(q, r); OsServer.note(q, "Старт через 10 секунд, держись у первого кольца", "Ten seconds to the start, stay near the first ring"); } everyone();
    }
    /** Ends a meeting: the stakes go back, or what is left of it is told. */
    private static void end(Meet m, boolean pay) { MEETS.remove(m); if (pay) for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q != null) back(q, m); } }
    private static void out(UUID u, boolean say) { Run r = RUNS.remove(u); if (r == null) return; ServerPlayer p = server.getPlayerList().getPlayer(u); if (p != null) { CompoundTag c = new CompoundTag(); c.putBoolean("end", true); c.putInt("next", 0); OsServer.tell(p, "race.beat", c); if (say) OsServer.note(p, "Гонка прервана", "The race is off"); } if (r.meet != null) { r.meet.in.remove(u); close(r.meet); } }
    private static void close(Meet m) { if (!m.on || !MEETS.contains(m)) { if (m.in.isEmpty()) MEETS.remove(m); return; } for (UUID u : m.in) { Run r = RUNS.get(u); if (r != null && r.meet == m) return; } MEETS.remove(m); }

    // ------------------------------------------------------------------ twenty times a second
    private static void tick() {
        tick++; if (tick % 200 == 0) save(); if (tick % 100 == 0) MEETS.removeIf(m -> { if (m.on || m.count >= 0 || System.currentTimeMillis() - m.made < 20 * 60_000) return false; for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q != null) back(q, m); } return true; });
        for (Meet m : List.copyOf(MEETS)) if (m.count >= 0) {
            if (m.count % 20 == 0 && m.count <= 100) for (UUID u : m.in) { ServerPlayer q = server.getPlayerList().getPlayer(u); if (q == null) continue; CompoundTag c = new CompoundTag(); c.putInt("count", m.count / 20); OsServer.tell(q, "race.beat", c); }
            if (m.count-- == 0) { m.on = true; m.go = tick; for (UUID u : m.in) { Run r = RUNS.get(u); ServerPlayer q = server.getPlayerList().getPlayer(u); if (r != null && q != null) { r.start = tick; beat(q, r, 0, 0); } } }
        }
        for (Iterator<Map.Entry<UUID, Run>> it = new ArrayList<>(RUNS.entrySet()).iterator(); it.hasNext(); ) {
            var e = it.next(); Run r = e.getValue(); ServerPlayer p = server.getPlayerList().getPlayer(e.getKey()); if (p == null) { out(e.getKey(), false); continue; } Entity c = craft(p); if (c == null || r.ride != null && c != r.ride) { if (r.ride != null && r.start >= 0 || r.still++ > 600) { out(e.getKey(), true); continue; } continue; }
            r.ride = c; double x = c.getX(), y = c.getY() + c.getBbHeight() * 0.35, z = c.getZ(); boolean was = r.known; double ax = r.px, ay = r.py, az = r.pz; r.px = x; r.py = y; r.pz = z; r.known = true; if (!was) continue; double step = (x - ax) * (x - ax) + (y - ay) * (y - ay) + (z - az) * (z - az); if (step > 90 * 90) continue;                       // he was carried somewhere else
            if (r.start >= 0 && r.beat++ % 4 == 0 && r.way.size() < 3 * 5000) { r.way.add((int) Math.round(x * 4)); r.way.add((int) Math.round(y * 4)); r.way.add((int) Math.round(z * 4)); }
            if (r.start >= 0 && tick - r.start > 20 * 60 * 20) { out(e.getKey(), true); continue; } if (r.meet != null && !r.meet.on) continue;
            Ring o = r.t.rings.get(r.next); double s0 = (ax - o.x) * o.dx + (ay - o.y) * o.dy + (az - o.z) * o.dz, s1 = (x - o.x) * o.dx + (y - o.y) * o.dy + (z - o.z) * o.dz; if (s0 >= 0 || s1 < 0) continue; double f = s0 / (s0 - s1), hx = ax + (x - ax) * f - o.x, hy = ay + (y - ay) * f - o.y, hz = az + (z - az) * f - o.z, off = Math.sqrt(hx * hx + hy * hy + hz * hz);
            if (off > o.r + 1.5) { if (off < o.r * 5) { CompoundTag q = new CompoundTag(); q.putBoolean("miss", true); q.putInt("next", r.next); OsServer.tell(p, "race.beat", q); } continue; }
            double at = tick - 1 + f; if (r.next == 0 && r.meet == null) { r.start = at; r.way.clear(); r.beat = 0; } long ms = Math.round((at - r.start) * 50); r.split[r.next] = ms; r.next++; if (r.next >= r.t.rings.size()) { finish(p, r, ms, c); continue; } beat(p, r, ms, tick - at);
        }
    }
    private static void finish(ServerPlayer p, Run r, long ms, Entity craft) {
        RUNS.remove(p.getUUID()); Track t = r.t; String id = p.getStringUUID(), name = p.getGameProfile().name(); t.flown++; Mark was = t.mine(id), top = t.best.isEmpty() ? null : t.best.get(0); boolean record = top == null || ms < top.ms, better = was == null || ms < was.ms; long old = was == null ? 0 : was.ms; int[] split = null;
        if (better) { Mark m = new Mark(); m.id = id; m.name = name; m.ms = ms; m.at = System.currentTimeMillis(); m.split = r.split.clone(); m.craft = BuiltInRegistries.ENTITY_TYPE.getKey(craft.getType()).getPath(); if (was != null) t.best.remove(was); t.best.add(m); t.best.sort(Comparator.comparingLong(q -> q.ms)); while (t.best.size() > KEPT) t.best.remove(t.best.size() - 1); if (record) { t.way = r.way.stream().mapToInt(i -> i).toArray(); } }
        dirty = true; long money = 0; if (was == null) money += FIRST; else if (better && ms < old * 0.99) money += BETTER; if (record && top != null && !top.id.equals(id)) money += RECORD; if (money > 0) War.reward(p, money, money / 50, "гонка «" + t.name + "»");
        CompoundTag c = new CompoundTag(); c.putInt("next", t.rings.size()); c.putLong("ms", ms); c.putBoolean("done", true); c.putBoolean("record", record); c.putLong("was", record && top != null ? top.ms : old); c.putInt("rank", t.mine(id) == null ? 0 : t.best.indexOf(t.mine(id)) + 1);
        if (r.meet != null) { Meet m = r.meet; m.done++; m.order.add(p.getUUID()); c.putInt("place", m.done); c.putInt("men", Math.max(m.in.size(), m.done)); int men = m.in.size(); double[] part = men <= 2 ? new double[]{1} : new double[]{0.7, 0.2, 0.1}; if (m.pot > 0 && m.done <= part.length) { long win = Math.round(m.pot * part[m.done - 1]); if (win > 0) War.reward(p, win, 40, m.done + " место, «" + t.name + "»"); } chat("Гонка «" + t.name + "»: " + name + ", " + m.done + " место, " + time(ms)); }
        OsServer.tell(p, "race.beat", c); if (record) chat("Рекорд трассы «" + t.name + "»: " + name + ", " + time(ms) + (top == null ? "" : ". Было " + time(top.ms) + " у " + top.name)); if (r.meet != null) close(r.meet); everyone();
    }

    // ------------------------------------------------------------------ tracks of one's own
    private static int say(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendSuccess(() -> Component.literal(s), false); return 1; }
    private static boolean may(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || Staff.commander(p); }
    private static Track named(String s) { for (Track t : book.tracks) if (t.name.equalsIgnoreCase(s) || t.id.equalsIgnoreCase(s)) return t; return null; }
    private static String keep(Track t, String by) { if (t.rings.size() < 3) return "Нужно хотя бы три кольца"; for (int i = 0; i < t.rings.size(); i++) { Ring b = t.rings.get(Math.max(0, i - 1)), k = t.rings.get(Math.min(t.rings.size() - 1, i + 1)), o = t.rings.get(i); way(o, k.x - b.x, (k.y - b.y) * 0.8, k.z - b.z); } t.by = by; t.id = "t" + Long.toString(System.currentTimeMillis(), 36); book.tracks.add(t); dirty = true; save(); everyone(); return "Трасса «" + t.name + "» готова: колец " + t.rings.size() + ", " + (int) t.length() + " м"; }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(Race::load); ServerLifecycleEvents.BEFORE_SAVE.register((s, f, g) -> save()); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; RUNS.clear(); MEETS.clear(); LAYS.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null) try { tick(); } catch (RuntimeException e) { if (tick % 100 == 0) System.err.println("[monolith_f35b] race: " + e); } });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("monolith").then(literal("race").requires(Race::may)
                .executes(c -> { three(); StringBuilder b = new StringBuilder("Трассы:"); for (Track t : book.tracks) b.append("\n• ").append(t.name).append(", колец ").append(t.rings.size()).append(", ").append((int) t.length()).append(" м, старт ").append((int) t.rings.get(0).x).append(' ').append((int) t.rings.get(0).y).append(' ').append((int) t.rings.get(0).z).append(t.best.isEmpty() ? "" : ", рекорд " + time(t.best.get(0).ms) + " " + t.best.get(0).name); return say(c, b.toString()); })
                .then(literal("new").then(argument("name", StringArgumentType.greedyString()).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); String n = StringArgumentType.getString(c, "name").strip(); if (n.length() > 24) n = n.substring(0, 24); if (named(n) != null) return say(c, "Такая трасса уже есть"); Track t = new Track(); t.name = n; LAYS.put(p.getUUID(), t); return say(c, "Ставь кольца по порядку: лети и набирай /monolith race ring там, где кольцо. В конце /monolith race save"); })))
                .then(literal("ring").executes(c -> ring(c, 15)).then(argument("radius", IntegerArgumentType.integer(5, 40)).executes(c -> ring(c, IntegerArgumentType.getInteger(c, "radius")))))
                .then(literal("undo").executes(c -> { Track t = LAYS.get(c.getSource().getPlayerOrException().getUUID()); if (t == null || t.rings.isEmpty()) return say(c, "Нечего убирать"); t.rings.remove(t.rings.size() - 1); return say(c, "Осталось колец: " + t.rings.size()); }))
                .then(literal("save").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Track t = LAYS.get(p.getUUID()); if (t == null) return say(c, "Сначала /monolith race new Название"); String r = keep(t, p.getGameProfile().name()); if (book.tracks.contains(t)) LAYS.remove(p.getUUID()); return say(c, r); }))
                .then(literal("auto").then(argument("rings", IntegerArgumentType.integer(4, MOST - 1)).then(argument("radius", IntegerArgumentType.integer(100, 4000)).then(argument("name", StringArgumentType.greedyString()).executes(c -> { String n = StringArgumentType.getString(c, "name").strip(); if (named(n) != null) return say(c, "Такая трасса уже есть"); var at = c.getSource().getPosition(); int k = IntegerArgumentType.getInteger(c, "rings"), r = IntegerArgumentType.getInteger(c, "radius"); Track t = lay(server.overworld(), "", n.length() > 24 ? n.substring(0, 24) : n, at.x, at.z, k, r, 0.22, 48, 16, System.nanoTime()); t.made = false; t.id = "t" + Long.toString(System.currentTimeMillis(), 36); t.by = c.getSource().getTextName(); book.tracks.add(t); dirty = true; save(); everyone(); return say(c, "Трасса «" + t.name + "» готова: колец " + t.rings.size() + ", " + (int) t.length() + " м"); })))))
                .then(literal("delete").then(argument("name", StringArgumentType.greedyString()).executes(c -> { Track t = named(StringArgumentType.getString(c, "name").strip()); if (t == null) return say(c, "Нет такой трассы"); book.tracks.remove(t); dirty = true; save(); everyone(); return say(c, "Убрал: " + t.name); })))
                .then(literal("again").executes(c -> { book.tracks.removeIf(t -> t.made); three(); save(); everyone(); return say(c, "Три обычные трассы проложены заново у точки спавна"); })))));
    }
    private static int ring(CommandContext<CommandSourceStack> c, int r) throws com.mojang.brigadier.exceptions.CommandSyntaxException { ServerPlayer p = c.getSource().getPlayerOrException(); Track t = LAYS.get(p.getUUID()); if (t == null) return say(c, "Сначала /monolith race new Название"); if (t.rings.size() >= MOST) return say(c, "Больше " + MOST + " колец нельзя"); Entity e = p.getRootVehicle(); Ring o = new Ring(); o.x = e.getX(); o.y = e.getY() + e.getBbHeight() * 0.35; o.z = e.getZ(); o.r = r; t.rings.add(o); return say(c, "Кольцо " + t.rings.size() + " стоит"); }
    /** For the trials. */
    public static String told(UUID u) { Run r = RUNS.get(u); return r == null ? "none" : r.t.id + " next " + r.next + " of " + r.t.rings.size() + (r.start < 0 ? " waiting" : " running " + Math.round((tick - r.start) * 50) + " ms"); }
    public static List<Track> tracks() { three(); return book.tracks; }
}
