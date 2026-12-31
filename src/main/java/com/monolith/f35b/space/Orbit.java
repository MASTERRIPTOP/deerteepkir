package com.monolith.f35b.space;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.AirPostEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * What flies over the world after a launch. «Око» photographs any place and shows who is there, «Связь» keeps the drones and launchers of its country free of jamming,
 * «Молот» carries six rods of tungsten. A satellite lives for a week, or until somebody's S-500 finds it.
 */
public final class Orbit {
    public static final long LIFE = 7L * 24 * 3600 * 1000;
    public static final int RODS = 6, LOOK = 60, FALL = 600;
    /** Half of the square a photograph shows, in chunks. */
    public static final int SHOT = 6;
    public static final class Sat { public String id, kind, who, by; public long from, till, used; public int rods, no; }
    private static final class Book { List<Sat> sats = new ArrayList<>(); int count; }
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Book book = new Book(); private static MinecraftServer server; private static boolean dirty;
    private static final class Look { ServerPlayer p; ServerLevel l; int x, z; long at; String id; }
    private static final class Hunt { String id; UUID by; long at; }
    private static final List<Look> LOOKS = new ArrayList<>(); private static final List<Hunt> HUNTS = new ArrayList<>();
    private Orbit() { }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; load(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); LOOKS.clear(); HUNTS.clear(); Cosmodrome.clear(); book = new Book(); server = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { Cosmodrome.tick(s); tick(s); });
    }
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_orbit.json"); }
    private static void load() { try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.sats != null) book = b; } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_orbit.json: " + e); } }
    private static void save() { if (!dirty || server == null) return; try { Path f = file(), t = f.resolveSibling("monolith_orbit.json.new"); Files.writeString(t, GSON.toJson(book), StandardCharsets.UTF_8); Files.move(t, f, StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_orbit.json: " + e); } }

    // ------------------------------------------------------------------ words
    static String title(String kind) { return switch (kind) { case "eye" -> "спутник «Око»"; case "link" -> "спутник «Связь»"; default -> "спутник «Молот»"; }; }
    static String titleEn(String kind) { return switch (kind) { case "eye" -> "the satellite Eye"; case "link" -> "the satellite Link"; default -> "the satellite Hammer"; }; }
    /** The country, or the man when he has none. */
    static String whose(UUID who, String name) { String n = who == null ? "" : War.landOf(who.toString()); return n.isEmpty() ? name : War.nameOf(n); }
    static void tellAll(MinecraftServer s, String ru, String en) { for (ServerPlayer p : s.getPlayerList().getPlayers()) p.sendSystemMessage(Component.literal(p.clientInformation().language().startsWith("en") ? en : ru)); }

    // ------------------------------------------------------------------ who has what
    public static List<Sat> all() { return book.sats; }
    public static void add(MinecraftServer s, UUID who, String by, String kind) {
        Sat q = new Sat(); q.id = UUID.randomUUID().toString().substring(0, 8); q.kind = kind; q.who = who == null ? "" : who.toString(); q.by = by; q.from = System.currentTimeMillis(); q.till = q.from + LIFE; q.rods = kind.equals("rod") ? RODS : 0; q.no = ++book.count; book.sats.add(q); dirty = true; save();
        tellAll(s, "§6[Космос] §aНа орбите " + title(kind) + "-" + q.no + ", страна: " + whose(who, by) + "§f. Управление: КПК, «Космос»", "§6[Space] §aIn orbit: " + titleEn(kind) + "-" + q.no + " of " + whose(who, by) + "§f. Controls: the pocket computer, Space");
    }
    private static boolean ours(Sat q, UUID who) { if (q.who.isEmpty()) return true; try { return War.friends(UUID.fromString(q.who), who); } catch (IllegalArgumentException e) { return false; } }
    /** Whether the drones and launchers of this side hear their satellite through any jamming. */
    public static boolean linked(String side) {
        if (side == null || !side.startsWith("p:")) return false; boolean any = false; for (Sat q : book.sats) any |= q.kind.equals("link"); if (!any) return false;
        try { UUID who = UUID.fromString(side.substring(2)); for (Sat q : book.sats) if (q.kind.equals("link") && !q.who.isEmpty() && ours(q, who)) return true; } catch (IllegalArgumentException e) { return false; } return false;
    }
    private static Sat find(String id) { for (Sat q : book.sats) if (q.id.equals(id)) return q; return null; }

    // ------------------------------------------------------------------ the pocket computer asks
    /** @return whether this was for us */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("orbit.")) return false; int x = t.getIntOr("x", 0), z = t.getIntOr("z", 0); if (Math.abs((long) x) > 29_000_000 || Math.abs((long) z) > 29_000_000) return true; Sat q = find(t.getStringOr("id", "")); long now = System.currentTimeMillis();
        switch (op.substring(6)) {
            case "look" -> {
                if (q == null || !q.kind.equals("eye") || !ours(q, p.getUUID())) return true; long wait = q.used + LOOK * 1000L - now; if (wait > 0 && !p.hasInfiniteMaterials()) { OsServer.note(p, "«Око» выйдет на снимок через " + (wait / 1000 + 1) + " с", "The Eye is over the place in " + (wait / 1000 + 1) + " s"); break; }
                q.used = now; dirty = true; Look l = new Look(); l.p = p; l.l = p.level(); l.x = x; l.z = z; l.at = l.l.getGameTime() + 60; l.id = q.id; LOOKS.add(l); Strikes.ticket(l.l, x, z); for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) Strikes.ticket(l.l, x + a * 48, z + b * 48);
            }
            case "rod" -> {
                if (q == null || !q.kind.equals("rod") || !ours(q, p.getUUID())) return true; long wait = q.used + FALL * 1000L - now; if (q.rods <= 0) { OsServer.note(p, "Стрелы кончились", "No rods are left"); break; }
                if (wait > 0 && !p.hasInfiniteMaterials()) { OsServer.note(p, "«Молот» над целью через " + (wait / 60000 + 1) + " мин", "The Hammer is over the target in " + (wait / 60000 + 1) + " min"); break; }
                ServerLevel l = p.level(); l.getChunk(x >> 4, z >> 4); int y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z); if (War.safe(l, new BlockPos(x, y, z))) { OsServer.note(p, "Это мирная зона, «Молот» туда не бьёт", "That is a peaceful zone, the Hammer does not strike there"); break; }
                q.used = now; q.rods--; dirty = true; Strikes.nemesis(l, p, new Vec3(x + 0.5, y, z + 0.5)); OsServer.note(p, "Стрела пошла. Осталось: " + q.rods, "The rod is on its way. Left: " + q.rods);
            }
            case "kill" -> {
                if (q == null || ours(q, p.getUUID())) return true; for (Hunt h : HUNTS) if (h.id.equals(q.id)) return true; RigEntity r = hunter(p); if (r == null) { OsServer.note(p, "Нужна поднятая С-500 с ракетой не дальше 64 блоков", "A raised and loaded S-500 within 64 blocks is needed"); break; }
                if (!r.atSky()) break; Hunt h = new Hunt(); h.id = q.id; h.by = p.getUUID(); h.at = p.level().getGameTime() + 240; HUNTS.add(h); OsServer.note(p, "Ракета ушла к спутнику, ждём 12 с", "The missile is on its way to the satellite, 12 s to wait");
            }
            default -> { }
        }
        tell(p); return true;
    }
    private static RigEntity hunter(ServerPlayer p) { for (RigEntity r : p.level().getEntitiesOfClass(RigEntity.class, new AABB(p.position(), p.position()).inflate(64), r -> r.spec.id.equals("s500") && r.skyReady())) { String s = r.side(); if (s == null || s.equals(Sides.player(p)) || r.getPassengers().isEmpty()) return r; } return null; }

    private static void tell(ServerPlayer p) {
        ListTag l = new ListTag(); long now = System.currentTimeMillis();
        for (Sat q : book.sats) { CompoundTag c = new CompoundTag(); boolean mine = ours(q, p.getUUID()); c.putString("id", q.id); c.putString("k", q.kind); c.putInt("no", q.no); c.putBoolean("mine", mine); c.putString("who", whose(q.who.isEmpty() ? null : UUID.fromString(q.who), q.by)); c.putInt("h", (int) ((q.till - now) / 3600000)); c.putInt("rods", q.rods); long wait = q.used + (q.kind.equals("rod") ? FALL : LOOK) * 1000L - now; c.putInt("wait", p.hasInfiniteMaterials() ? 0 : (int) Math.max(0, wait / 1000)); boolean hunted = false; for (Hunt h : HUNTS) hunted |= h.id.equals(q.id); c.putBoolean("hunted", hunted); l.add(c); }
        CompoundTag t = new CompoundTag(); t.put("sats", l); t.putBoolean("s500", hunter(p) != null); OsServer.tell(p, "orbit", t);
    }

    // ------------------------------------------------------------------ time
    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 200 == 0) { long now = System.currentTimeMillis(); if (book.sats.removeIf(q -> { if (q.till > now) return false; tellAll(s, "§6[Космос] §fСгорел в атмосфере " + title(q.kind) + "-" + q.no, "§6[Space] §fBurnt up in the air: " + titleEn(q.kind) + "-" + q.no); return true; })) dirty = true; save(); }
        for (Iterator<Look> i = LOOKS.iterator(); i.hasNext(); ) { Look q = i.next(); if (q.p.hasDisconnected() || q.p.level() != q.l) { i.remove(); continue; } if (q.l.getGameTime() < q.at) continue; i.remove(); photograph(q); }
        for (Iterator<Hunt> i = HUNTS.iterator(); i.hasNext(); ) {
            Hunt h = i.next(); ServerPlayer p = s.getPlayerList().getPlayer(h.by); if ((p == null ? s.overworld() : p.level()).getGameTime() < h.at) continue; i.remove(); Sat q = find(h.id); if (q == null) continue;
            if (s.overworld().random.nextFloat() < 0.75f) { book.sats.remove(q); dirty = true; save(); tellAll(s, "§6[Космос] §cС-500 сбила " + title(q.kind) + "-" + q.no + "§f, страна: " + whose(q.who.isEmpty() ? null : UUID.fromString(q.who), q.by), "§6[Space] §cAn S-500 has shot down " + titleEn(q.kind) + "-" + q.no + "§f of " + whose(q.who.isEmpty() ? null : UUID.fromString(q.who), q.by)); }
            else if (p != null) OsServer.note(p, "Промах: спутник ушёл", "A miss: the satellite got away");
        }
    }
    /** The land as it is now, and who is on it. */
    private static void photograph(Look q) {
        CompoundTag t = new CompoundTag(); ListTag land = new ListTag(), who = new ListTag(); int cx = q.x >> 4, cz = q.z >> 4; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int low = q.l.getMinY();
        for (int a = cx - SHOT; a < cx + SHOT; a++) for (int b = cz - SHOT; b < cz + SHOT; b++) {
            var c = q.l.getChunkSource().getChunkNow(a, b); if (c == null) continue; int[] v = new int[256];
            for (int i = 0; i < 256; i++) {
                int x = (a << 4) + (i & 15), z = (b << 4) + (i >> 4), y = c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), col = 0; for (int d = 0; col == 0 && d < 26 && y - d >= low; d++) col = c.getBlockState(p.set(x, y - d, z)).getMapColor(q.l, p).col;
                int up = (i >> 4) == 0 ? y : c.getHeight(Heightmap.Types.WORLD_SURFACE, x, z - 1); double k = 0.80 + Math.max(-0.22, Math.min(0.20, (y - up) * 0.09)); v[i] = 0xFF000000 | (int) ((col >> 16 & 255) * k) << 16 | (int) ((col >> 8 & 255) * k) << 8 | (int) ((col & 255) * k);
            }
            CompoundTag e = new CompoundTag(); e.putInt("x", a); e.putInt("z", b); e.putIntArray("c", v); land.add(e);
        }
        double r = SHOT * 16; String me = Sides.player(q.p);
        for (Entity e : q.l.getEntities((Entity) null, new AABB(q.x - r, low, q.z - r, q.x + r, q.l.getMaxY() + 200, q.z + r), e -> e instanceof MonolithVehicle || e instanceof Player s && !s.isSpectator() && !s.isPassenger() || e instanceof SoldierEntity || e instanceof GarrisonEntity || e instanceof AirPostEntity || e instanceof RocketEntity)) {
            if (who.size() >= 120) break; if (Sides.hidden(e)) continue; CompoundTag c = new CompoundTag(); c.putInt("x", e.getBlockX()); c.putInt("z", e.getBlockZ()); String side = Sides.of(e); boolean own = me.equals(side) || side != null && side.startsWith("p:") && friends(q.p, side);
            c.putInt("s", own ? 1 : side == null ? 0 : 2); c.putString("t", net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); c.putInt("g", e instanceof Player ? 0 : e instanceof SoldierEntity || e instanceof GarrisonEntity ? 1 : e instanceof AircraftEntity || e instanceof HeliEntity || e instanceof DroneEntity ? 3 : e instanceof ShipEntity ? 4 : 2); if (e instanceof Player s && own) c.putString("n", s.getGameProfile().name()); who.add(c);
        }
        t.put("land", land); t.put("who", who); t.putInt("x", q.x); t.putInt("z", q.z); OsServer.tell(q.p, "orbit.shot", t); tell(q.p);
    }
    private static boolean friends(ServerPlayer p, String side) { try { return War.friends(p.getUUID(), UUID.fromString(side.substring(2))); } catch (IllegalArgumentException e) { return false; } }
}
