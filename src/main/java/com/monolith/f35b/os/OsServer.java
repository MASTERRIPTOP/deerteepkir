package com.monolith.f35b.os;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.oil.Fuel;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** The network behind the computers and the pocket ones: messages, marks, who drives what, the news and the files of the stations. */
public final class OsServer {
    public static final int KEEP = 80, TEXT = 240, CHUNK = 32000, PICTURE = 28000;
    /** A photograph that comes up piece by piece may be this large: sixteen hundred points across, and everything on it can be made out. */
    public static final int BIG = 420_000;
    /** So much may lie in the folder of the pictures; past it large ones are no longer taken, small ones still are. */
    private static final long ROOM = 400L << 20;
    private static MinecraftServer server;
    private static boolean dirty;
    /** Channel to its last messages: "all", "f:145.5", "d:one:other". */
    private static final Map<String, ArrayDeque<CompoundTag>> CHAT = new LinkedHashMap<>();
    /** Marks of a player by his id, or of a frequency by "f:145.5". */
    private static final Map<String, List<CompoundTag>> MARKS = new HashMap<>();
    private static final Map<UUID, CompoundTag> MEN = new HashMap<>();
    static final Map<UUID, LinkedHashMap<UUID, CompoundTag>> FLEET = new HashMap<>();
    private static final List<CompoundTag> NEWS = new ArrayList<>(), ADS = new ArrayList<>(), CAMS = new ArrayList<>();
    static final Map<UUID, Entity> SEEN = new WeakHashMap<>();
    private static long next = 1;
    private static volatile List<Media.Station> stations = Media.built();
    private static volatile boolean scanning;
    private static final Map<ServerPlayer, Long> SPOKE = new WeakHashMap<>(), NEAR = new WeakHashMap<>();
    private record Want(ServerPlayer to, String hash, long at) { }
    private static final ArrayDeque<Want> WANTS = new ArrayDeque<>();
    /** A photograph on its way up: one at a time for each player. */
    private static final class Up { int id, got; byte[] d; long at; }
    private static final Map<ServerPlayer, Up> UPS = new WeakHashMap<>();
    /** What a player has just brought up and may now put into a message. */
    private static final Map<ServerPlayer, ArrayDeque<String>> OWN = new WeakHashMap<>();
    /** Who was off the network when something was said to him: he gets all of it the moment he is on it again. */
    private static final java.util.Set<UUID> MISSED = new java.util.HashSet<>();
    private static long kept = -1;

    public static void init() {
        PayloadTypeRegistry.playC2S().register(Wire.Ask.TYPE, Wire.Ask.CODEC);
        PayloadTypeRegistry.playS2C().register(Wire.Tell.TYPE, Wire.Tell.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Wire.Ask.TYPE, (p, ctx) -> { try { hear(ctx.player(), p.op(), p.t()); } catch (IOException e) { System.err.println("[monolith_f35b] os: " + e); } catch (java.nio.file.InvalidPathException e) { note(ctx.player(), "Сервер не понимает такое имя файла, назови латиницей", "The server cannot take this file name, use Latin letters"); } });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = Guns.server = s; load(); Shelf.load(); Tube.load(); rescan(null); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); Shelf.save(); Tube.save(); clear(); server = Guns.server = null; });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> { man(h.player).putString("name", h.player.getGameProfile().name()); tell(h.player, "stations", Media.write(stations)); Tube.hello(h.player); });
        ServerTickEvents.END_SERVER_TICK.register(OsServer::tick);
        Guns.init(); Walls.init(); Voice.init(); Bridge.init();
        // MONOLITH: War takes every line of the chat and hands it out itself, so nobody after it hears that it was said: the bridge listens before the others
        var chat = net.fabricmc.fabric.api.message.v1.ServerMessageEvents.ALLOW_CHAT_MESSAGE; var first = com.monolith.f35b.MonolithF35B.id("first");
        chat.addPhaseOrdering(first, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
        chat.register(first, (m, who, kind) -> { if (server != null) Bridge.game(who, m.signedContent()); return true; });
        net.fabricmc.fabric.api.message.v1.ServerMessageEvents.CHAT_MESSAGE.register((m, who, kind) -> { if (server != null) Talk.game(server, m.signedContent(), who); });
    }
    private static void clear() { Plans.clear(); Shelf.clear(); Tube.clear(); CHAT.clear(); MARKS.clear(); MEN.clear(); FLEET.clear(); NEWS.clear(); ADS.clear(); CAMS.clear(); SEEN.clear(); WANTS.clear(); UPS.clear(); OWN.clear(); Clips.clear(); MISSED.clear(); FETCHING.clear(); FILMING.clear(); kept = -1; GATES.clear(); Guns.clear(); Art.clear(); next = 1; }

    // ------------------------------------------------------------------ small things
    public static void tell(ServerPlayer p, String op, CompoundTag t) { if (ServerPlayNetworking.canSend(p, Wire.Tell.TYPE)) ServerPlayNetworking.send(p, new Wire.Tell(op, t)); }
    /** One place that is marked on everybody's map, or none: name null. */
    public static void beacon(String name, int x, int y, int z, int colour) {
        MARKS.remove("*"); if (name != null) { CompoundTag m = new CompoundTag(); m.putLong("id", next++); m.putInt("x", x); m.putInt("y", y); m.putInt("z", z); m.putInt("c", colour); m.putString("n", name); m.putString("d", server == null ? "minecraft:overworld" : server.overworld().dimension().identifier().toString()); m.putString("by", "MONOLITH"); m.putBoolean("all", true); MARKS.put("*", new ArrayList<>(List.of(m))); }
        dirty = true; for (ServerPlayer p : players()) live(p);
    }
    public static void note(ServerPlayer p, String ru, String en) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); tell(p, "note", t); }
    private static CompoundTag man(ServerPlayer p) { return man(p.getUUID()); }
    private static CompoundTag man(UUID id) { return MEN.computeIfAbsent(id, k -> new CompoundTag()); }
    static String freq(ServerPlayer p) { return man(p).getStringOr("freq", ""); }
    private static String dim(Entity e) { return e.level().dimension().identifier().toString(); }
    static void touch() { dirty = true; }
    static boolean sameFreq(String who, ServerPlayer p) { UUID o = uuid(who); String f = freq(p); return o != null && !f.isEmpty() && man(o).getStringOr("freq", "").equals(f); }
    public static String clean(String s, int most) { s = s.replaceAll("[\\p{Cntrl}§]", " ").strip(); return s.length() > most ? s.substring(0, most) : s; }
    private static String dm(UUID a, UUID b) { return a.compareTo(b) < 0 ? "d:" + a + ":" + b : "d:" + b + ":" + a; }
    private static ListTag list(Iterable<CompoundTag> l) { ListTag t = new ListTag(); for (CompoundTag c : l) t.add(c.copy()); return t; }
    static MinecraftServer server() { return server; }
    static void dirty() { dirty = true; }
    public static UUID uuid(String s) { try { return UUID.fromString(s); } catch (IllegalArgumentException e) { return null; } }
    public static UUID id(String s) { return s == null ? null : uuid(s); }
    private static List<ServerPlayer> players() { return server == null ? List.of() : server.getPlayerList().getPlayers(); }

    /** On the network: a pocket computer in the bag or a desk within reach. */
    public static boolean linked(ServerPlayer p) { return pocket(p) || desk(p); }
    private static boolean pocket(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(OsBlocks.PDA)) return true; return false; }
    /** A computer or a laptop stands within reach. */
    public static boolean desk(ServerPlayer p) {
        long now = p.level().getGameTime(), till = NEAR.getOrDefault(p, 0L);
        if (now < till) return true;
        BlockPos at = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-6, -3, -6), at.offset(6, 4, 6))) if (p.level().getBlockState(q).getBlock() instanceof OsBlocks.Desk) { NEAR.put(p, now + 60); return true; }
        return false;
    }

    // ------------------------------------------------------------------ what is asked
    /** What the computer of a man with tied hands still does by itself: it listens. */
    private static final java.util.Set<String> TIED = java.util.Set.of("get", "stations", "voice", "hello", "poll", "tongue", "read", "scene.done", "season");
    private static void hear(ServerPlayer p, String op, CompoundTag t) throws IOException {
        if (server == null || com.monolith.f35b.act.Captive.bound(p) && !TIED.contains(op)) return;
        if (op.equals("get")) { want(p, t.getStringOr("h", ""), t.getLongOr("o", 0)); return; }
        if (op.equals("stations")) { rescan(p); return; }
        if (op.equals("cast")) { OsBlocks.Caster.order(p, t); return; }
        if (op.equals("tube")) { Tube.hear(p, t); return; }
        if (op.equals("scene.done")) { com.monolith.f35b.relic.Scenes.done(p); return; }
        if (op.equals("panel")) { Walls.Panel.order(p, t); return; }
        if (op.equals("code")) { Walls.Panel.code(p, t); return; }
        if (op.equals("voice")) { Voice.deaf(p, t.getBooleanOr("deaf", false)); return; }
        if (op.equals("art")) { Art.hear(p, t, art()); return; }
        if (op.equals("stance")) { com.monolith.f35b.act.Stance.hear(p, t.getIntOr("kind", 0)); return; }
        if (op.equals("climb")) {                                                    // he has taken hold of an edge: the others see and hear it, and it costs him breath
            if (com.monolith.f35b.act.Acts.start(p, com.monolith.f35b.act.Acts.of("climb"), true)) { p.causeFoodExhaustion(0.25f); p.level().playSound(null, p.getX(), p.getY(), p.getZ(), net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_LEATHER.value(), net.minecraft.sounds.SoundSource.PLAYERS, 0.55f, 0.75f); }
            return;
        }
        if (Plans.hear(p, op, t) || com.monolith.f35b.space.Orbit.hear(p, op, t) || Guns.hear(p, op, t) || com.monolith.f35b.suit.Exos.hear(p, op, t) || com.monolith.f35b.suit.Style.hear(p, op, t) || com.monolith.f35b.suit.OwnSkin.hear(p, op, t) || com.monolith.f35b.life.Life.hear(p, op, t) || Stereo.hear(p, op, t) || com.monolith.f35b.tech.Tech.hear(p, op, t) || com.monolith.f35b.kit.Kit.hear(p, op, t)) return;
        // a camera on a tripod is looked through and filmed from with bare hands too: its owner needs no pocket computer for that
        if (op.equals("cams")) { CompoundTag r = new CompoundTag(); r.put("cams", cams(p)); tell(p, "cams", r); return; }
        if (op.equals("film")) { filming(p, t.getBooleanOr("on", false), t.getLongOr("cam", 0)); return; }
        if (op.equals("race")) { com.monolith.f35b.race.Race.hear(p, t.getStringOr("op", ""), t); return; }
        if (op.equals("show")) { com.monolith.f35b.show.AirShow.hear(p, t); return; }                          // a pilot has the key of it without a pocket computer
        if (op.equals("mines")) { com.monolith.f35b.block.Mines.found(p, new BlockPos(t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0))); return; }                          // and a sapper needs nothing but his detector
        if (op.startsWith("shop.")) { com.monolith.f35b.war.Shops.hear(p, op.substring(5), t); return; }                          // money and a trader are all it takes
        if (op.startsWith("hi.")) { com.monolith.f35b.war.Greet.hear(p, op.substring(3)); return; }
        if (op.equals("shelf")) { Shelf.hear(p, op, t); return; }                          // the knobs of a screen in the world show what lies on the shelf, to bare hands too
        if (!linked(p) && !(op.startsWith("w.") && com.monolith.f35b.war.Greet.open(p))) return;
        if (com.monolith.f35b.war.Story.hear(p, op, t)) return;
        if (op.equals("season")) { com.monolith.f35b.relic.Season.hear(p); return; }
        if (op.startsWith("npc.")) { com.monolith.f35b.war.Npc.hear(p, op.substring(4), t); return; }
        if (op.startsWith("w.")) { com.monolith.f35b.war.War.hear(p, op.substring(2), t); return; }
        if (op.equals("link")) { Bridge.order(p, t); return; }
        if (op.equals("auction")) { Auction.hear(p, t); return; }
        if (op.equals("ops")) { com.monolith.f35b.war.Ops.hear(p, t); return; }
        if (Bazaar.hear(p, op, t) || Shelf.hear(p, op, t)) return;
        CompoundTag me = man(p);
        switch (op) {
            case "hello" -> { me.putString("name", p.getGameProfile().name()); hello(p); live(p); }
            case "poll" -> live(p);
            case "tongue" -> { me.putBoolean("own", !t.getBooleanOr("on", true)); dirty = true; hello(p); }
            case "say" -> say(p, t);
            case "pic" -> picture(p, t);
            case "clip" -> Clips.up(p, t);
            case "file" -> file(p, t);
            case "read" -> {
                String ch = t.getStringOr("ch", ""); long at = Math.min(t.getLongOr("t", 0), System.currentTimeMillis()); if (ch.isEmpty() || ch.length() > 90 || at <= 0) return;
                CompoundTag r = me.getCompoundOrEmpty("read"); if (at <= r.getLongOr(ch, 0)) return;
                if (r.keySet().size() > 300) { r = new CompoundTag(); r.putLong("*", System.currentTimeMillis()); }          // too many talks to remember each: everything so far counts as read
                r.putLong(ch, at); me.put("read", r); dirty = true;
            }
            case "freq" -> {
                String f = t.getStringOr("f", "").replace(',', '.').replaceAll("[^0-9.]", "");
                if (!f.isEmpty() && !f.matches("\\d{1,3}(\\.\\d{1,3})?")) { note(p, "Частота такая: 145.5", "A frequency looks like 145.5"); return; }
                if (!f.isEmpty()) { f = new java.math.BigDecimal(f).stripTrailingZeros().toPlainString(); if (f.equals("0")) f = ""; }                      // 146 and 146.0 are one wave
                me.putString("freq", f); dirty = true; hello(p); live(p);
            }
            case "share" -> { me.putBoolean("hide", !t.getBooleanOr("on", true)); dirty = true; }
            case "mark" -> {
                String f = freq(p); boolean all = t.getBooleanOr("all", false) && !f.isEmpty();
                List<CompoundTag> l = MARKS.computeIfAbsent(all ? "f:" + f : p.getStringUUID(), k -> new ArrayList<>());
                CompoundTag m = new CompoundTag(); m.putLong("id", next++); m.putInt("x", t.getIntOr("x", 0)); m.putInt("y", t.getIntOr("y", 64)); m.putInt("z", t.getIntOr("z", 0)); m.putInt("c", Math.floorMod(t.getIntOr("c", 0), 8));
                m.putString("n", clean(t.getStringOr("n", ""), 32)); m.putString("d", dim(p)); m.putString("by", p.getGameProfile().name()); m.putBoolean("all", all);
                l.add(m); while (l.size() > 64) l.remove(0);
                dirty = true;
                if (all) { for (ServerPlayer o : mates(f)) { live(o); if (o != p) note(o, m.getStringOr("by", "") + " ставит метку: " + m.getStringOr("n", ""), m.getStringOr("by", "") + " marks: " + m.getStringOr("n", "")); } } else live(p);
            }
            case "unmark" -> {
                long id = t.getLongOr("id", 0); String f = freq(p);
                for (String k : new String[]{p.getStringUUID(), "f:" + f}) if (MARKS.containsKey(k) && MARKS.get(k).removeIf(m -> m.getLongOr("id", 0) == id)) dirty = true;
                if (f.isEmpty()) live(p); else for (ServerPlayer o : mates(f)) live(o);
            }
            case "sos" -> {
                CompoundTag s = new CompoundTag(); String f = freq(p);
                s.putString("ch", f.isEmpty() ? "all" : "f"); s.putString("text", "SOS  " + p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ()); s.putBoolean("sos", true); say(p, s);
                if (!f.isEmpty()) { CompoundTag m = new CompoundTag(); m.putInt("x", p.getBlockX()); m.putInt("y", p.getBlockY()); m.putInt("z", p.getBlockZ()); m.putInt("c", 1); m.putString("n", "SOS " + p.getGameProfile().name()); m.putBoolean("all", true); hear(p, "mark", m); }
            }
            case "news" -> { if (!Staff.commander(p)) return; CompoundTag n = new CompoundTag(); n.putLong("id", next++); n.putString("title", clean(t.getStringOr("title", ""), 60)); n.putString("text", clean(t.getStringOr("text", ""), 600)); n.putString("by", p.getGameProfile().name()); n.putLong("time", System.currentTimeMillis()); if (n.getStringOr("title", "").isEmpty()) return; NEWS.add(0, n); while (NEWS.size() > 30) NEWS.remove(NEWS.size() - 1); dirty = true; Talk.both(server, n, () -> { dirty = true; for (ServerPlayer o : players()) if (linked(o)) board(o); }, "title", "text"); for (ServerPlayer o : players()) if (linked(o)) { board(o); if (o != p) note(o, "Новости: " + n.getStringOr("title", ""), "News: " + n.getStringOr("title", "")); } }
            case "ad" -> { String s = clean(t.getStringOr("text", ""), 160); ADS.removeIf(a -> a.getStringOr("who", "").equals(p.getStringUUID())); if (!s.isEmpty()) { CompoundTag n = new CompoundTag(); n.putLong("id", next++); n.putString("text", s); n.putString("by", p.getGameProfile().name()); n.putString("who", p.getStringUUID()); n.putLong("time", System.currentTimeMillis()); ADS.add(0, n); Talk.both(server, n, () -> { dirty = true; for (ServerPlayer o : players()) if (linked(o)) board(o); }, "text"); while (ADS.size() > 100) ADS.remove(ADS.size() - 1); } dirty = true; for (ServerPlayer o : players()) if (linked(o)) board(o); }
            case "wipe" -> { if (!Staff.commander(p)) return; long id = t.getLongOr("id", 0); NEWS.removeIf(n -> n.getLongOr("id", 0) == id); ADS.removeIf(n -> n.getLongOr("id", 0) == id); for (var q : CHAT.values()) q.removeIf(n -> n.getLongOr("id", 0) == id); dirty = true; for (ServerPlayer o : players()) if (linked(o)) hello(o); }
            case "lock", "honk" -> {
                UUID id = uuid(t.getStringOr("id", "")); var f = FLEET.get(p.getUUID()); CompoundTag c = f == null || id == null ? null : f.get(id); if (c == null || c.contains("thief") && !c.getBooleanOr("lent", false)) return;
                Entity e = SEEN.get(id); if (e == null || e.isRemoved()) { e = null; for (ServerLevel l : server.getAllLevels()) if (e == null) e = l.getEntity(id); }
                if (e == null) { note(p, "Нет связи: техника далеко и спит", "No link: it is far away and asleep"); return; }
                if (op.equals("honk")) com.monolith.f35b.garage.Keys.honk(e); else if (com.monolith.f35b.garage.Keys.set(p, e, Math.floorMod(t.getIntOr("m", 0), 3))) c.putInt("lk", com.monolith.f35b.garage.Keys.of(e).mode()); live(p);
            }
            case "forget" -> { UUID id = uuid(t.getStringOr("id", "")); var f = FLEET.get(p.getUUID()); if (f != null && id != null && f.remove(id) != null) { dirty = true; live(p); } }
            case "cam" -> { for (CompoundTag c : CAMS) if (c.getLongOr("id", 0) == t.getLongOr("id", 0) && c.getStringOr("who", "").equals(p.getStringUUID())) { c.putString("n", clean(t.getStringOr("n", ""), 24)); dirty = true; } live(p); }
            case "cam.turn" -> { CompoundTag c = eye(p, t.getLongOr("id", 0)); float y = t.getFloatOr("yaw", 0), q = t.getFloatOr("pitch", 0); if (c != null && Float.isFinite(y + q)) { c.putFloat("ay", net.minecraft.util.Mth.wrapDegrees(y)); c.putFloat("ap", net.minecraft.util.Mth.clamp(q, -60, 75)); dirty = true; } }
            case "cam.light" -> { CompoundTag c = eye(p, t.getLongOr("id", 0)); float y = t.getFloatOr("yaw", 0), q = t.getFloatOr("pitch", 0); if (c == null || !Float.isFinite(y + q) || !(p.level() instanceof ServerLevel l)) return; double a = Math.toRadians(c.getBooleanOr("t", false) ? y : c.getFloatOr("r", 0)); boolean on = t.getBooleanOr("on", false), first = t.getBooleanOr("first", false);
                int n = com.monolith.f35b.block.Searchlight.lead(l, new net.minecraft.world.phys.Vec3(c.getIntOr("x", 0) + 0.5 - Math.sin(a) * 0.42, c.getIntOr("y", 0) + (c.getBooleanOr("t", false) ? 1.53 : 0.62), c.getIntOr("z", 0) + 0.5 + Math.cos(a) * 0.42), net.minecraft.world.phys.Vec3.directionFromRotation(net.minecraft.util.Mth.clamp(q, -89, 89), y), on, first);
                if (first) note(p, n == 0 ? "Рядом с камерой нет прожекторов: поставь не дальше " + com.monolith.f35b.block.Searchlight.NEAR + " блоков" : on ? "Прожекторов за камерой: " + n : "Свет погашен", n == 0 ? "No searchlight near this camera: put one within " + com.monolith.f35b.block.Searchlight.NEAR + " blocks" : on ? "Searchlights that follow: " + n : "Lights out"); }
            case "alarm" -> { for (CompoundTag c : CAMS) if (c.getLongOr("id", 0) == t.getLongOr("id", 0) && c.getStringOr("who", "").equals(p.getStringUUID())) { c.putBoolean("al", t.getBooleanOr("on", false)); dirty = true; } live(p); }
            case "door" -> {
                for (CompoundTag c : GATES) if (c.getLongOr("pos", 0) == t.getLongOr("pos", 0) && c.getStringOr("d", "").equals(t.getStringOr("d", "")) && mayGate(p, c)) {
                    ServerLevel l = null; for (ServerLevel q : server.getAllLevels()) if (q.dimension().identifier().toString().equals(c.getStringOr("d", ""))) l = q; if (l == null) continue;
                    BlockPos at = BlockPos.of(c.getLongOr("pos", 0)); l.getChunk(at); Walls.swing(l, at, t.getBooleanOr("open", true), false); gates(l, at); break;
                }
                live(p);
            }
            case "up" -> upload(p, t);
            case "del" -> {
                if (!Staff.commander(p)) return; String h = t.getStringOr("h", "");
                for (Media.Station s : stations) for (Media.Track k : s.tracks()) if (k.file() != null && k.hash().equals(h)) Files.deleteIfExists(k.file());
                rescan(null);
            }
            default -> { }
        }
    }

    // ------------------------------------------------------------------ messages
    private static CompoundTag called(ServerPlayer o) { CompoundTag c = new CompoundTag(); c.putString("n", o.getGameProfile().name()); return c; }
    /** Whether the two talk on one frequency, also while the other one is away. */
    public static boolean mates(ServerPlayer p, String id) { String f = freq(p); UUID u = uuid(id); CompoundTag c = u == null || f.isEmpty() ? null : MEN.get(u); return c != null && f.equals(c.getStringOr("freq", "")); }
    static List<ServerPlayer> mates(String f) { List<ServerPlayer> l = new ArrayList<>(); if (!f.isEmpty()) for (ServerPlayer o : players()) if (freq(o).equals(f)) l.add(o); return l; }
    /** The same as writing it in the pocket computer: "c" is the country's own channel. */
    public static void speak(ServerPlayer p, String ch, String text) { CompoundTag t = new CompoundTag(); t.putString("ch", ch); t.putString("text", text); try { say(p, t); } catch (IOException e) { System.err.println("[monolith_f35b] a word could not be kept: " + e); } }
    private static void say(ServerPlayer p, CompoundTag t) throws IOException {
        long now = System.currentTimeMillis();
        if (now - SPOKE.getOrDefault(p, 0L) < 600) { note(p, "Не так быстро", "Not so fast"); return; }
        String ch = t.getStringOr("ch", "all"), text = clean(t.getStringOr("text", ""), TEXT);
        byte[] pic = t.getByteArray("pic").orElse(new byte[0]); String big = t.getStringOr("pich", "");
        if (!big.isEmpty()) {                                                                             // brought up piece by piece just now, and named by its sum
            var own = OWN.get(p); Path f = big.matches("[0-9a-f]{40}") ? pictures().resolve(big) : null;
            if (own == null || !own.contains(big) || f == null || !Files.isRegularFile(f)) { note(p, "Фото не дошло до сервера, отправь ещё раз", "The photo did not reach the server, send it again"); return; }
            pic = Files.readAllBytes(f);
        }
        String sum = t.getStringOr("clip", ""); Clips.Held clip = sum.isEmpty() ? null : Clips.held(p, sum);                      // a voice, a song or a film brought up the same way
        if (!sum.isEmpty() && clip == null) { note(p, "Файл не дошёл до сервера, отправь ещё раз", "The file did not reach the server, send it again"); return; }
        String st = t.getStringOr("st", ""), re = t.getStringOr("re", ""); Pack.One own = st.isEmpty() ? null : Pack.all().get(st); CompoundTag old = re.isEmpty() ? null : moved(p, re); if (!st.isEmpty() && own == null) return;                    // a sticker of the mod, or one that was said here before
        if (!re.isEmpty() && old == null) { note(p, "Этой гифки на сервере уже нет", "The server does not keep this one any more"); return; }
        if (text.isEmpty() && pic.length == 0 && clip == null && own == null && old == null || pic.length > (big.isEmpty() ? PICTURE : BIG)) return;
        Bridge.Motion q = clip != null && clip.mv() != null ? new Bridge.Motion(clip.mv(), "f:" + clip.sum(), "") : null; if (old != null) try { Moving v = Moving.read(old.getStringOr("mv", "")); if (v == null) return; q = new Bridge.Motion(new Moving(Files.readAllBytes(pictures().resolve(re)), v.sticker(), v.soft(), v.cols(), v.n(), v.w(), v.h(), v.ms()), old.getStringOr("mr", ""), old.getStringOr("ms", "")); } catch (IOException e) { return; }
        SPOKE.put(p, now);
        List<ServerPlayer> to = new ArrayList<>(); CompoundTag m = new CompoundTag();
        if (ch.equals("f")) { String f = freq(p); if (f.isEmpty()) return; ch = "f:" + f; to = mates(f); }
        else if (ch.equals("c")) { String c = com.monolith.f35b.war.War.side(p); if (c.isEmpty()) return; ch = "c:" + c; to = com.monolith.f35b.war.War.citizens(c); }
        else if (ch.startsWith("d")) {
            UUID o = uuid(t.getStringOr("to", "")); if (o == null || o.equals(p.getUUID()) || !MEN.containsKey(o)) return;
            ch = dm(p.getUUID(), o); to.add(p); ServerPlayer he = server.getPlayerList().getPlayer(o); if (he != null) to.add(he);
            m.putString("to", o.toString()); m.putString("toname", man(o).getStringOr("name", "?"));
        } else { ch = "all"; to.addAll(players()); }
        if (pic.length > 0) {
            boolean jpg = pic.length > 4 && pic[0] == -1 && (pic[1] & 255) == 0xD8, png = pic.length > 4 && (pic[0] & 255) == 0x89 && pic[1] == 'P';
            if (!jpg && !png) return;
            keep(m, pic);
        }
        if (t.getBooleanOr("sos", false)) m.putBoolean("sos", true); m.putString("who", p.getStringUUID()); m.putString("by", p.getGameProfile().name()); m.putString("text", text); String from = text.startsWith("@p:") || t.getBooleanOr("sos", false) ? "" : Talk.lang(text);
        if (own != null) m.putString("st", st); if (q != null) { keep(m, q.m().sheet()); m.putString("mv", q.m().note()); m.putString("mr", q.ref()); m.putString("ms", q.sign()); } else if (clip != null) clip.into(m); boolean letter = ch.startsWith("d"); String other = m.getStringOr("to", "");
        if (letter) { String far = clip == null && own == null && q == null ? Bridge.letter(p.getStringUUID(), p.getGameProfile().name(), other, text, from, pic) : Bridge.far(other); if (!far.isEmpty()) m.putString("far", far); }
        spread(ch, m, from, to); byte[] shot = pic; String room = ch, lang = from;
        java.util.function.Consumer<Bridge.Out> go = f -> { if (letter) Bridge.letter(p.getStringUUID(), p.getGameProfile().name(), other, text, lang, shot, f); else Bridge.said(p, room, m, shot, f); };
        if (clip == null && own == null && q == null) Bridge.said(p, ch, m, pic);
        else if (Bridge.carries(ch, other)) { if (own != null) go.accept(Pack.out(st)); else if (q != null) Bridge.bring(q, go); else Clips.out(clip, go); }
        if (pic.length > 0 && ch.equals("all")) com.monolith.f35b.war.Jobs.did(p, "photo", "", 1);
    }
    private static void keep(CompoundTag m, byte[] pic) throws IOException { String h = Media.hash(pic); Path f = pictures().resolve(h); if (!Files.exists(f)) { Files.createDirectories(pictures()); Files.write(f, pic); } m.putString("pic", h); m.putInt("picn", pic.length); }
    /** A sticker or a GIF by the sum of its sheet, out of any talk this player reads. */
    private static CompoundTag moved(ServerPlayer p, String sum) { if (sum.matches("[0-9a-f]{40}") && Files.isRegularFile(pictures().resolve(sum))) for (var e : CHAT.entrySet()) if (reads(p, e.getKey())) for (CompoundTag m : e.getValue()) if (m.contains("mv") && m.getStringOr("pic", "").equals(sum)) return m; return null; }
    /** Keeps a message and gives it to those it is for. */
    private static void spread(String ch, CompoundTag m, String from, List<ServerPlayer> to) {
        m.putLong("id", next++); m.putString("ch", ch); m.putLong("time", System.currentTimeMillis()); if (!from.isEmpty()) m.putString("lang", from);
        var q = CHAT.remove(ch); if (q == null) q = new ArrayDeque<>(); CHAT.put(ch, q);                     // the freshest channel goes last
        q.addLast(m); while (q.size() > KEEP) q.removeFirst(); if (ch.equals("all")) Shelf.said(m);
        if (CHAT.size() > 400) for (Iterator<String> i = CHAT.keySet().iterator(); i.hasNext() && CHAT.size() > 400; ) if (!i.next().equals("all")) i.remove();
        dirty = true;
        for (ServerPlayer o : to) if (linked(o)) tell(o, "msg", shown(m)); else MISSED.add(o.getUUID());
        if (to.stream().anyMatch(o -> !Talk.tongue(o).equals(from))) translate(m, to);
    }
    private static CompoundTag strange(String via, String who, String by, String text, byte[] pic, Bridge.File file, Bridge.Motion q) { CompoundTag m = strange(via, who, by, text, q != null ? q.m().sheet() : pic, file); if (q != null) { m.putString("mv", q.m().note()); m.putString("mr", q.ref()); m.putString("ms", clean(q.sign(), 8)); } return m; }
    private static CompoundTag strange(String via, String who, String by, String text, byte[] pic, Bridge.File file) { CompoundTag m = strange(via, who, by, text, pic); if (file != null) { m.putString("fk", file.kind()); m.putString("fn", clean(file.name(), 96)); m.putLong("fs", file.size()); m.putInt("ft", file.secs()); m.putString("fr", file.ref()); } return m; }
    private static CompoundTag strange(String via, String who, String by, String text, byte[] pic) { CompoundTag m = new CompoundTag(); m.putString("via", via); m.putString("who", who); m.putString("by", by); m.putString("text", text); if (pic != null) try { keep(m, pic); } catch (IOException e) { System.err.println("[monolith_f35b] os: " + e); } return m; }
    /** A line for the common chat or that of a country from somebody in Discord or Telegram. @param quiet it stands in the ordinary chat already, so no card for it */
    static void outside(String ch, String via, String who, String by, String text, byte[] pic, Bridge.File file, Bridge.Motion q, boolean quiet) { CompoundTag m = strange(via, who, by, text, pic, file, q); if (quiet) m.putBoolean("quiet", true); spread(ch, m, Talk.lang(text), ch.equals("all") ? List.copyOf(players()) : com.monolith.f35b.war.War.citizens(ch.substring(2))); }
    /** What a player sent to the bot for himself: it lies in a talk he has with himself, "My files", whether he is in the game now or comes later. */
    static void own(String uuid, String by, String text, byte[] pic, String via, Bridge.File file, Bridge.Motion q) {
        UUID a = uuid(uuid); if (a == null || text.isEmpty() && pic == null && file == null && q == null) return; CompoundTag m = strange(via, uuid, by, text, pic, file, q); m.putString("to", uuid); m.putString("toname", by);
        ServerPlayer p = server.getPlayerList().getPlayer(a); spread(dm(a, a), m, Talk.lang(text), p == null ? List.of() : List.of(p));
    }

    // ------------------------------------------------------------------ songs and films that came with messages from outside
    /** Voices, songs and films out of a pocket computer: one piece of them, the largest song, the largest film a player sends. The owner may allow less, or none. */
    public static final int CLIP = 28000, CLIP_SONG = 16 << 20, CLIP_FILM = 24 << 20;
    /** Work with files beside the game. */
    static void beside(Runnable r) { FETCH.execute(r); }
    /** Who waits for which file, by the number of its message. */
    private static final Map<Long, java.util.Set<UUID>> FETCHING = new HashMap<>();
    private static final java.util.concurrent.ExecutorService FETCH = java.util.concurrent.Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "monolith-files"); t.setDaemon(true); return t; });
    static Path files() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("files"); }
    /** A message as players get it: where its file is fetched from stays here. */
    private static CompoundTag shown(CompoundTag m) { CompoundTag c = m.copy(); c.remove("fr"); c.remove("mr"); return c; }
    private static CompoundTag find(String ch, long id) { var q = CHAT.get(ch); if (q != null) for (CompoundTag m : q) if (m.getLongOr("id", 0) == id) return m; return null; }
    private static boolean reads(ServerPlayer p, String ch) { String f = freq(p); return ch.equals("all") || ch.equals("c:" + com.monolith.f35b.war.War.side(p)) || !f.isEmpty() && ch.equals("f:" + f) || ch.startsWith("d:") && ch.contains(p.getStringUUID()); }
    private static void filed(ServerPlayer p, String ch, long id, CompoundTag m, String wrong) {
        CompoundTag a = new CompoundTag(); a.putString("ch", ch); a.putLong("id", id);
        if (!wrong.isEmpty()) a.putString("e", wrong); else { a.putString("h", m.getStringOr("fh", "")); a.putString("n", m.getStringOr("fo", "")); a.putLong("z", m.getLongOr("fz", 0)); }
        tell(p, "file", a);
    }
    /**
     * Somebody pressed Download. The file is fetched from where it was sent, once; turned into what the game plays; kept by its sum and handed out
     * piece by piece like any song of the radio. Whoever asks later gets it at once.
     */
    private static void file(ServerPlayer p, CompoundTag t) {
        String ch = t.getStringOr("ch", ""); long id = t.getLongOr("id", 0); CompoundTag m = find(ch, id); if (m == null || !m.contains("fk") || !reads(p, ch)) return;
        String h = m.getStringOr("fh", ""); if (h.matches("[0-9a-f]{40}") && Files.isRegularFile(files().resolve(h))) { filed(p, ch, id, m, ""); return; }
        String ref = m.getStringOr("fr", ""), kind = m.getStringOr("fk", ""), name = m.getStringOr("fn", ""); if (ref.isEmpty()) { filed(p, ch, id, m, "gone"); return; }
        var w = FETCHING.get(id); if (w != null) { w.add(p.getUUID()); return; } if (FETCHING.size() >= 6) { filed(p, ch, id, m, "busy"); return; }
        w = new java.util.HashSet<>(); w.add(p.getUUID()); FETCHING.put(id, w); MinecraftServer s = server;
        FETCH.execute(() -> {
            byte[] data = null; String out = name, wrong = "";
            try { Fit.Made made = Fit.make(kind, name, Bridge.fetch(ref, 20L << 20)); data = made.data(); out = made.name(); }
            catch (Fit.No e) { wrong = e.why; }
            catch (IOException e) { String why = String.valueOf(e.getMessage()); wrong = List.of("big", "gone", "off").contains(why) ? why : "net"; }
            catch (InterruptedException e) { wrong = "net"; }
            catch (RuntimeException | LinkageError e) { wrong = "bad"; System.err.println("[monolith_f35b] file: " + e); }
            byte[] d = data; String o = out, why = wrong;
            s.execute(() -> {
                var who = FETCHING.remove(id); if (server != s || who == null) return; CompoundTag mm = find(ch, id); if (mm == null) return; String e = why;
                if (d != null) try { String sum = Media.hash(d); Files.createDirectories(files()); Path f = files().resolve(sum); if (!Files.isRegularFile(f)) Files.write(f, d); mm.putString("fh", sum); mm.putString("fo", o); mm.putLong("fz", d.length); dirty = true; System.out.println("[monolith_f35b] file: \"" + o + "\" is ready, " + d.length / 1024 + " KB"); }
                catch (IOException x) { e = "net"; System.err.println("[monolith_f35b] file: " + x); }
                for (UUID u : who) { ServerPlayer q = s.getPlayerList().getPlayer(u); if (q != null) filed(q, ch, id, mm, e); }
            });
        });
    }

    /** A letter from one player to another, written on a telephone. */
    static void letter(String from, String by, String to, String text, byte[] pic, String via) { letter(from, by, to, text, pic, via, null, null); }
    static void letter(String from, String by, String to, String text, byte[] pic, String via, Bridge.File file, Bridge.Motion q) {
        UUID a = uuid(from), b = uuid(to); if (a == null || b == null || a.equals(b) || text.isEmpty() && pic == null && file == null && q == null) return; if (text.startsWith("@p:")) text = "@ " + text.substring(1); String said = text, lang = Talk.lang(text), n = com.monolith.f35b.war.War.nameOfMan(to); CompoundTag m = strange(via, from, by, text, pic, file, q); m.putString("to", to); m.putString("toname", n); man(a).putString("name", by); if (!man(b).contains("name")) man(b).putString("name", n);
        String far = file == null && q == null ? Bridge.letter(from, by, to, text, lang, pic) : Bridge.far(to); if (q != null && !far.isEmpty()) Bridge.bring(q, f -> Bridge.letter(from, by, to, said, lang, null, f)); else if (file != null && !far.isEmpty()) Bridge.bring(file, f -> Bridge.letter(from, by, to, said, lang, pic, f)); if (!far.isEmpty()) m.putString("far", far); List<ServerPlayer> l = new ArrayList<>(); for (UUID u : new UUID[]{a, b}) { ServerPlayer p = server.getPlayerList().getPlayer(u); if (p != null) l.add(p); } spread(dm(a, b), m, lang, l);
    }
    static boolean translates(ServerPlayer p) { return !man(p).getBooleanOr("own", false); }
    /** Fetches the other language for a message and sends it after. */
    private static void translate(CompoundTag m, List<ServerPlayer> to) {
        String from = m.getStringOr("lang", ""); if (from.isEmpty() || m.contains("tr") || !com.monolith.f35b.war.Conf.main.translate) return; List<ServerPlayer> all = List.copyOf(to);
        Talk.later(server, m.getStringOr("text", ""), from, r -> { m.putString("tr", r); dirty = true; CompoundTag t = new CompoundTag(); t.putLong("id", m.getLongOr("id", 0)); t.putString("ch", m.getStringOr("ch", "")); t.putString("tr", r); for (ServerPlayer o : all) if (!o.hasDisconnected() && linked(o)) tell(o, "tr", t.copy()); });
    }
    /** The shelf has made ready what came with this message: whoever presses it in the talk has it at once as well. */
    static void ready(long id, String sum, String name, long size) { CompoundTag m = find("all", id); if (m == null || !m.getStringOr("fh", "").isEmpty()) return; m.putString("fh", sum); m.putString("fo", name); m.putLong("fz", size); dirty = true; }
    /** Something new lies in the folders of the radio. */
    static void fresh() { rescan(null); }
    private static Path pictures() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("pictures"); }

    /** Everything that does not change by itself. */
    private static void hello(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); String f = freq(p), me = p.getStringUUID();
        for (var e : CHAT.entrySet()) if (e.getKey().equals("all") || e.getKey().equals("c:" + com.monolith.f35b.war.War.side(p)) || !f.isEmpty() && e.getKey().equals("f:" + f) || e.getKey().startsWith("d:") && e.getKey().contains(me)) { int skip = e.getValue().size() - 40, left = e.getValue().size(); for (CompoundTag m : e.getValue()) { if (--skip < 0) l.add(shown(m)); if (left-- <= 12 && translates(p) && !Talk.tongue(p).equals(m.getStringOr("lang", Talk.tongue(p)))) translate(m, List.of(p)); } }
        CompoundTag man = man(p); if (!man.contains("read")) { CompoundTag r = new CompoundTag(); r.putLong("*", System.currentTimeMillis()); man.put("read", r); dirty = true; }          // what was said before he first came is no news to him
        t.put("read", man.getCompoundOrEmpty("read").copy()); ListTag away = man.getListOrEmpty("away"); if (!away.isEmpty()) { t.put("away", away.copy()); man.remove("away"); dirty = true; }
        MISSED.remove(p.getUUID());
        t.put("chat", l); t.putInt("clip", Clips.most()); t.putString("freq", f); t.putBoolean("hide", man(p).getBooleanOr("hide", false)); t.putBoolean("boss", Staff.commander(p)); t.putBoolean("own", !translates(p));
        tell(p, "hello", t); board(p);
    }
    private static void board(ServerPlayer p) { long old = System.currentTimeMillis() - 3 * 86_400_000L; ADS.removeIf(a -> a.getLongOr("time", 0) < old); CompoundTag t = new CompoundTag(); t.put("news", list(NEWS)); t.put("ads", list(ADS)); tell(p, "board", t); }

    /** The cameras a player may look through: his own and those of his frequency. */
    private static ListTag cams(ServerPlayer p) {
        ListTag cams = new ListTag(); String f = freq(p);
        for (CompoundTag c : CAMS) if (c.getStringOr("who", "").equals(p.getStringUUID()) || !f.isEmpty() && man(uuid(c.getStringOr("who", ""))).getStringOr("freq", "").equals(f)) cams.add(c.copy());
        return cams;
    }
    /** A mark the server itself sets: for a man, a frequency (f:), a country (n:) or everybody (*). */
    public static long mark(String key, int x, int y, int z, int colour, String name, String by) { CompoundTag m = new CompoundTag(); long id = next++; m.putLong("id", id); m.putInt("x", x); m.putInt("y", y); m.putInt("z", z); m.putInt("c", colour); m.putString("n", name); m.putString("d", "minecraft:overworld"); m.putString("by", by); m.putBoolean("all", true); MARKS.computeIfAbsent(key, k -> new ArrayList<>()).add(m); dirty = true; return id; }
    /** Where somebody has died: one mark of the kind at a time, his own and seen by him alone. */
    public static void grave(ServerPlayer p, int x, int y, int z, String world, String name) { List<CompoundTag> l = MARKS.computeIfAbsent(p.getStringUUID(), k -> new ArrayList<>()); l.removeIf(m -> m.getStringOr("n", "").startsWith("☠")); CompoundTag m = new CompoundTag(); m.putLong("id", next++); m.putInt("x", x); m.putInt("y", y); m.putInt("z", z); m.putInt("c", 1); m.putString("n", name); m.putString("d", world); l.add(m); dirty = true; live(p); }
    public static void unmark(String key, long id) { List<CompoundTag> l = MARKS.get(key); if (l != null && l.removeIf(m -> m.getLongOr("id", 0) == id)) dirty = true; }
    public static void freshen(ServerPlayer p) { if (linked(p)) live(p); }
    /** What moves: friends, vehicles, the sky. */
    static void live(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); ListTag men = new ListTag(), marks = new ListTag(), cams; String f = freq(p), dim = dim(p);
        for (ServerPlayer o : mates(f)) if (o != p && !man(o).getBooleanOr("hide", false) && !com.monolith.f35b.act.Unseen.of(o)) { CompoundTag c = new CompoundTag(); c.putString("n", o.getGameProfile().name()); c.putString("id", o.getStringUUID()); c.putInt("x", o.getBlockX()); c.putInt("y", o.getBlockY()); c.putInt("z", o.getBlockZ()); c.putFloat("r", o.getYRot()); c.putFloat("hp", o.getHealth() / o.getMaxHealth()); c.putString("d", dim(o)); men.add(c); }
        for (CompoundTag m : MARKS.getOrDefault(p.getStringUUID(), List.of())) marks.add(m.copy());
        if (!f.isEmpty()) for (CompoundTag m : MARKS.getOrDefault("f:" + f, List.of())) marks.add(m.copy());
        for (CompoundTag m : MARKS.getOrDefault("*", List.of())) marks.add(m.copy()); String land = com.monolith.f35b.war.War.side(p); if (!land.isEmpty()) for (CompoundTag m : MARKS.getOrDefault("n:" + land, List.of())) marks.add(m.copy());
        ListTag wave = new ListTag(), landwave = new ListTag(); for (ServerPlayer o : mates(f)) wave.add(called(o)); for (ServerPlayer o : com.monolith.f35b.war.War.citizens(com.monolith.f35b.war.War.side(p))) if (linked(o)) landwave.add(called(o)); t.put("wave", wave); t.put("landwave", landwave);
        cams = cams(p);
        ListTag doors = new ListTag(); for (CompoundTag c : GATES) if (mayGate(p, c)) { BlockPos at = BlockPos.of(c.getLongOr("pos", 0)); for (ServerLevel q : server.getAllLevels()) if (q.dimension().identifier().toString().equals(c.getStringOr("d", "")) && q.isLoaded(at) && q.getBlockState(at).getBlock() instanceof Walls.Gate) c.putBoolean("open", q.getBlockState(at).getValue(Walls.OPEN)); doors.add(c.copy()); } t.put("doors", doors);
        t.put("men", men); t.put("marks", marks); t.put("cams", cams); t.put("fleet", list(FLEET.getOrDefault(p.getUUID(), new LinkedHashMap<>()).values()));
        ServerLevel l = server.overworld(); var d = server.getWorldData().overworldData();
        t.putBoolean("rain", l.isRaining()); t.putBoolean("storm", l.isThundering()); t.putInt("raint", d.getRainTime()); t.putInt("stormt", d.getThunderTime()); t.putInt("cleart", d.getClearWeatherTime()); t.putFloat("ms", server.getAverageTickTimeNanos() / 1e6f); t.putString("dim", dim);
        tell(p, "live", t);
    }

    // ------------------------------------------------------------------ vehicles
    static double damage(Heavy h) {
        return switch (h.self()) {
            case TankEntity e -> e.damage; case TruckEntity e -> e.damage; case RigEntity e -> e.damage; case HeliEntity e -> e.damage; case ShipEntity e -> e.damage; case LunEntity e -> e.damage;
            case PickupEntity e -> e.vis[PickupEntity.DAMAGE]; case AircraftEntity e -> e.st.damage; default -> 0;
        };
    }
    /** He was the last at its wheel, and nobody has stolen it since. */
    public static boolean keeps(ServerPlayer p, Entity e) { var f = FLEET.get(p.getUUID()); CompoundTag c = f == null ? null : f.get(e.getUUID()); return c != null && !c.contains("thief"); }
    private static final Map<UUID, Long> CALLED = new HashMap<>();
    /** A man is down: whoever shares his frequency or his country hears of it on his pocket computer, and so does every ambulance that is not of his enemies. */
    public static void wounded(ServerPlayer p) {
        if (server == null || com.monolith.f35b.war.Arena.here(p.level())) return;
        String f = freq(p), land = com.monolith.f35b.war.War.side(p); long now = System.currentTimeMillis();
        for (ServerPlayer q : players()) {
            if (q == p || q.level() != p.level() || q.distanceToSqr(p) > 2000.0 * 2000 || com.monolith.f35b.life.Life.down(q)) continue;
            boolean doctor = q.getVehicle() != null && com.monolith.f35b.life.Evac.ambulance(q.getVehicle()) && !com.monolith.f35b.war.War.foes(p, q), friend = !f.isEmpty() && f.equals(freq(q)) || !land.isEmpty() && land.equals(com.monolith.f35b.war.War.side(q));
            if (!doctor && (!friend || !linked(q) || now - CALLED.getOrDefault(q.getUUID(), 0L) < 4000)) continue;            // in a big fight not every one of them
            CALLED.put(q.getUUID(), now); CompoundTag n = new CompoundTag(); n.putString("n", p.getGameProfile().name()); n.putInt("x", p.getBlockX()); n.putInt("y", p.getBlockY()); n.putInt("z", p.getBlockZ()); n.putBoolean("doc", doctor); tell(q, "wounded", n);
        }
    }
    /** The alarm of a machine goes off. */
    public static void burglar(String who, Entity e, Entity by) {
        if (server == null || uuid(who) == null) return; ServerPlayer o = server.getPlayerList().getPlayer(uuid(who)); String type = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), at = e.getBlockX() + " / " + e.getBlockZ(), k = "entity.monolith_f35b." + type;
        if (o != null) { CompoundTag n = new CompoundTag(); n.putString("name", type); n.putString("at", at); n.putString("by", by instanceof ServerPlayer q && o.distanceToSqr(q) < 48 * 48 ? q.getGameProfile().name() : ""); tell(o, "burglar", n); }
        else { CompoundTag n = new CompoundTag(); n.putString("name", type); n.putString("at", at); n.putString("by", by instanceof ServerPlayer q ? q.getGameProfile().name() : ""); later(uuid(who), "burglar", n); }
        if (o == null) Bridge.alarm(who, "Сигнализация! Кто-то лезет в твою технику: " + Words.name(k, true) + ", " + at, "Car alarm! Somebody is breaking into your " + Words.name(k, false) + ", " + at);
    }
    private static UUID owner(LinkedHashMap<UUID, CompoundTag> f) { for (var e : FLEET.entrySet()) if (e.getValue() == f) return e.getKey(); return new UUID(0, 0); }
    /** Who drives it now is its keeper; the one before hears about it. */
    private static void drivers() {
        long now = System.currentTimeMillis();
        for (ServerPlayer p : players()) {
            if (!(p.getRootVehicle() instanceof Heavy h) || com.monolith.f35b.war.Arena.here(p.level()) || h.self().getControllingPassenger() != p) continue;
            Entity e = h.self(); UUID id = e.getUUID();
            for (var f : FLEET.entrySet()) if (!f.getKey().equals(p.getUUID()) && f.getValue().get(id) instanceof CompoundTag c && !c.getStringOr("thief", "").equals(p.getStringUUID())) {
                c.putString("thief", p.getStringUUID()); c.putString("thiefn", p.getGameProfile().name()); c.putLong("gone", now);
                ServerPlayer o = server.getPlayerList().getPlayer(f.getKey()); boolean friend = o != null && !freq(o).isEmpty() && freq(o).equals(freq(p));
                c.putBoolean("lent", friend); if (o != null && !friend && linked(o)) { CompoundTag n = new CompoundTag(); n.putString("name", c.getStringOr("type", "")); n.putString("by", p.getGameProfile().name()); tell(o, "theft", n); }
                if (o == null && !friend) { CompoundTag n = new CompoundTag(); n.putString("name", c.getStringOr("type", "")); n.putString("by", p.getGameProfile().name()); later(f.getKey(), "theft", n); }
                if (o == null && !friend) { String k = "entity.monolith_f35b." + c.getStringOr("type", ""), w = p.getGameProfile().name(); Bridge.alarm(f.getKey().toString(), "Угон! " + w + " уезжает на твоей технике: " + Words.name(k, true), "Stolen! " + w + " drives off in your " + Words.name(k, false)); }
            }
            var mine = FLEET.computeIfAbsent(p.getUUID(), k -> new LinkedHashMap<>()); CompoundTag c = mine.get(id);
            if (c == null) { c = new CompoundTag(); c.putString("id", id.toString()); c.putString("type", BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath()); mine.put(id, c); while (mine.size() > 16) mine.remove(mine.keySet().iterator().next()); }
            c.remove("thief"); c.remove("thiefn"); c.remove("gone"); c.remove("lent"); SEEN.put(id, e); dirty = true;
        }
        for (var mine : FLEET.values()) for (var x : mine.entrySet()) {
            CompoundTag c = x.getValue(); if (c.getBooleanOr("dead", false)) continue;
            Entity e = SEEN.get(x.getKey());
            if (e == null || e.isRemoved()) {
                if (e != null && e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) { c.putBoolean("dead", true); SEEN.remove(x.getKey()); dirty = true; continue; }
                e = null; for (ServerLevel l : server.getAllLevels()) if (e == null) e = l.getEntity(x.getKey());
                if (e == null) { c.putInt("v", 0); continue; }
                SEEN.put(x.getKey(), e);
            }
            if (c.contains("gone") && !c.getBooleanOr("lent", false) && now - c.getLongOr("gone", 0) > 180_000) { if (!c.getBooleanOr("lost", false) && c.contains("thief")) { com.monolith.f35b.war.Trophies.stolen(c.getStringOr("thief", ""), x.getKey(), c.getStringOr("type", ""), owner(mine)); if (uuid(c.getStringOr("thief", "")) != null) com.monolith.f35b.garage.Keys.taken(e, uuid(c.getStringOr("thief", ""))); } c.putBoolean("lost", true); continue; }          // the thief has found the beacon
            c.putBoolean("lost", false);
            if (!(e instanceof Heavy h)) continue;
            int v = (int) Math.round(Math.hypot(e.getX() - c.getDoubleOr("px", e.getX()), e.getZ() - c.getDoubleOr("pz", e.getZ())) * 3.6);
            c.putDouble("px", e.getX()); c.putDouble("pz", e.getZ()); c.putInt("v", v); c.putInt("x", e.getBlockX()); c.putInt("y", e.getBlockY()); c.putInt("z", e.getBlockZ()); c.putFloat("r", e.getYRot()); c.putString("d", dim(e));
            c.putFloat("hp", (float) Math.max(0, Math.min(1, 1 - damage(h)))); c.putFloat("fuel", Fuel.kind(e) == Fuel.NONE ? -1 : (float) h.solid().fuel.left());
            var lock = com.monolith.f35b.garage.Keys.of(e); c.putInt("lk", lock.mode()); c.putBoolean("al", lock.alarm()); c.putInt("bad", com.monolith.f35b.entity.Wheels.bad(e)); c.putInt("win", com.monolith.f35b.entity.Glass.out(h));
        }
    }

    // ------------------------------------------------------------------ cameras
    /** A camera that he may look through, in the world he is in. */
    private static CompoundTag eye(ServerPlayer p, long id) { for (CompoundTag c : CAMS) if (c.getLongOr("id", 0) == id && c.getStringOr("d", "").equals(dim(p)) && (c.getStringOr("who", "").equals(p.getStringUUID()) || sameFreq(c.getStringOr("who", ""), p))) return c; return null; }
    static void camera(ServerPlayer who, BlockPos at, float yaw) { camera(who, at, yaw, false); }
    /** @param tripod it stands by itself at the height of a man's eyes and turns all the way round */
    static void camera(ServerPlayer who, BlockPos at, float yaw, boolean tripod) {
        CompoundTag c = new CompoundTag(); int n = 1; for (CompoundTag o : CAMS) if (o.getStringOr("who", "").equals(who.getStringUUID()) && o.getBooleanOr("t", false) == tripod) n++;
        if (tripod) c.putBoolean("t", true);
        c.putLong("id", next++); c.putString("who", who.getStringUUID()); c.putString("n", (tripod ? "Штатив " : "Камера ") + n); c.putInt("x", at.getX()); c.putInt("y", at.getY()); c.putInt("z", at.getZ()); c.putFloat("r", yaw); c.putString("d", dim(who)); CAMS.add(c); dirty = true;
        if (linked(who)) live(who);
    }
    /** Who films now, and out of which camera: 0 is the pocket computer in his own hands. */
    private static final Map<UUID, Long> FILMING = new HashMap<>();
    /** The player began to film or stopped. Others see it: he holds the pocket computer up before him, or a red lamp burns on his tripod. */
    private static void filming(ServerPlayer p, boolean on, long cam) {
        var film = com.monolith.f35b.act.Acts.of("film");
        if (on) { FILMING.put(p.getUUID(), cam); if (cam == 0 && film != null) com.monolith.f35b.act.Acts.start(p, film, true); }
        else if (FILMING.remove(p.getUUID()) != null && com.monolith.f35b.act.Acts.doing(p) == film) com.monolith.f35b.act.Acts.stop(p);
    }
    private static void films(MinecraftServer s) {
        var film = com.monolith.f35b.act.Acts.of("film");
        for (Iterator<Map.Entry<UUID, Long>> i = FILMING.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next(); ServerPlayer p = s.getPlayerList().getPlayer(e.getKey()); if (p == null || !p.isAlive()) { i.remove(); continue; }
            long cam = e.getValue();
            if (cam == 0) { if (film != null && tick % 40 == 0 && com.monolith.f35b.act.Acts.doing(p) == null) com.monolith.f35b.act.Acts.start(p, film, true); continue; }
            for (CompoundTag c : CAMS) if (c.getLongOr("id", 0) == cam && c.getStringOr("d", "").equals(dim(p))) {
                double a = Math.toRadians(c.getFloatOr("r", 0)), up = c.getBooleanOr("t", false) ? 1.78 : 0.86;
                ((ServerLevel) p.level()).sendParticles(new net.minecraft.core.particles.DustParticleOptions(0xFF2A14, 0.55f), c.getIntOr("x", 0) + 0.5 - Math.sin(a) * 0.08, c.getIntOr("y", 0) + up, c.getIntOr("z", 0) + 0.5 + Math.cos(a) * 0.08, 1, 0, 0, 0, 0);
            }
        }
    }
    static void noCamera(ServerLevel l, BlockPos at) { String d = l.dimension().identifier().toString(); if (CAMS.removeIf(c -> c.getIntOr("x", 0) == at.getX() && c.getIntOr("y", 0) == at.getY() && c.getIntOr("z", 0) == at.getZ() && c.getStringOr("d", "").equals(d))) dirty = true; }

    /** Doors by their lowest left plate. */
    private static final List<CompoundTag> GATES = new ArrayList<>();
    private static boolean mayGate(ServerPlayer p, CompoundTag c) { return c.getStringOr("who", "").equals(p.getStringUUID()) || c.getIntOr("lock", 0) == Walls.FREQ && sameFreq(c.getStringOr("who", ""), p); }
    /** Something about a door here has changed: look again which doors there are around it. */
    static void gates(net.minecraft.world.level.Level l, BlockPos at) {
        if (server == null || !(l instanceof ServerLevel sl)) return;
        sl.getServer().execute(() -> {
            if (server == null) return; String d = l.dimension().identifier().toString(); var roots = new java.util.HashSet<BlockPos>();
            GATES.removeIf(c -> { BlockPos q = BlockPos.of(c.getLongOr("pos", 0)); return c.getStringOr("d", "").equals(d) && q.closerThan(at, 24) && l.isLoaded(q); });
            for (BlockPos q : BlockPos.betweenClosed(at.offset(-Walls.WIDE, -Walls.HIGH, -Walls.WIDE), at.offset(Walls.WIDE, Walls.HIGH, Walls.WIDE))) if (l.isLoaded(q) && l.getBlockState(q).getBlock() instanceof Walls.Gate) roots.add(Walls.root(l, q.immutable(), l.getBlockState(q)));
            for (CompoundTag c : GATES) if (c.getStringOr("d", "").equals(d)) roots.remove(BlockPos.of(c.getLongOr("pos", 0)));
            for (BlockPos r : roots) if (l.getBlockEntity(r) instanceof Walls.Panel g) { CompoundTag c = new CompoundTag(); c.putLong("pos", r.asLong()); c.putInt("x", r.getX()); c.putInt("y", r.getY()); c.putInt("z", r.getZ()); c.putString("d", d); c.putString("n", g.set.getStringOr("name", "")); c.putString("who", g.set.getStringOr("who", "")); c.putString("by", g.set.getStringOr("whon", "")); c.putInt("lock", g.lock()); c.putBoolean("open", g.getBlockState().getValue(Walls.OPEN)); int[] n = Walls.size(l, r, g.getBlockState()); c.putString("size", n[0] + "×" + n[1]); GATES.add(c); }
            dirty = true;
        });
    }
    /** A stranger in front of a camera that watches. */
    private static final Map<Long, Long> RANG = new HashMap<>();
    private static void watch() {
        long now = System.currentTimeMillis();
        for (CompoundTag c : CAMS) {
            if (!c.getBooleanOr("al", false) || now - RANG.getOrDefault(c.getLongOr("id", 0), 0L) < 30_000) continue; UUID w = uuid(c.getStringOr("who", "")); ServerPlayer o = w == null ? null : server.getPlayerList().getPlayer(w); boolean away = o == null && w != null && Bridge.watched(w.toString()); if (away ? now - RANG.getOrDefault(c.getLongOr("id", 0), 0L) < 300_000 : o == null || !linked(o)) continue;
            double a = Math.toRadians(c.getFloatOr("r", 0)), fx = -Math.sin(a), fz = Math.cos(a), x = c.getIntOr("x", 0) + 0.5 + fx * 0.6, y = c.getIntOr("y", 0) + 0.6, z = c.getIntOr("z", 0) + 0.5 + fz * 0.6;
            for (ServerPlayer p : players()) {
                if (p == o || p.isSpectator() || p.isInvisible() || !dim(p).equals(c.getStringOr("d", "")) || sameFreq(w.toString(), p)) continue; double dx = p.getX() - x, dz = p.getZ() - z, d = Math.hypot(dx, dz); if (d > 18 || d > 1 && (dx * fx + dz * fz) / d < 0.45) continue;
                if (p.level().clip(new net.minecraft.world.level.ClipContext(new net.minecraft.world.phys.Vec3(x, y, z), p.getEyePosition(), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                RANG.put(c.getLongOr("id", 0), now); CompoundTag t = new CompoundTag(); t.putString("n", c.getStringOr("n", "")); t.putString("by", p.getGameProfile().name()); if (away) Bridge.alarm(w.toString(), "Перед камерой «" + c.getStringOr("n", "") + "» чужой: " + p.getGameProfile().name(), "A stranger before the camera " + c.getStringOr("n", "") + ": " + p.getGameProfile().name()); else tell(o, "moved", t); break;
            }
        }
    }
    private static Path art() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("art"); }

    // ------------------------------------------------------------------ nothing that was sent is lost
    /** Something one player must not miss: told at once when he is here, kept for him when he is not, and told the first time his computer is on the network again. */
    public static void later(UUID to, String op, CompoundTag t) {
        if (server == null || to == null) return; ServerPlayer p = server.getPlayerList().getPlayer(to);
        if (p != null) { tell(p, op, t); return; }
        CompoundTag a = new CompoundTag(); a.putString("op", op); a.put("t", t.copy()); a.putLong("time", System.currentTimeMillis());
        CompoundTag m = man(to); ListTag l = m.getListOrEmpty("away"); l.add(a); while (l.size() > 30) l.remove(0); m.put("away", l); dirty = true;
    }
    /** The same as a card with two lines, in both languages. */
    public static void later(UUID to, String ru, String en, String ru2, String en2, int colour) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); t.putString("ru2", ru2); t.putString("en2", en2); t.putInt("c", 0xFF000000 | colour); later(to, "card", t); }
    /** Those who had no computer on them when something was said: as soon as they have one, they get everything anew, and it counts what they have not read. */
    private static void again() {
        if (MISSED.isEmpty()) return;
        for (Iterator<UUID> i = MISSED.iterator(); i.hasNext(); ) { ServerPlayer p = server.getPlayerList().getPlayer(i.next()); if (p == null) i.remove(); else if (pocket(p)) { i.remove(); hello(p); } }          // at a desk the computer greets the server itself when it is opened
    }
    private static boolean full() {
        if (kept < 0) { long n = 0; if (Files.isDirectory(pictures())) try (var l = Files.list(pictures())) { for (Path f : l.toList()) n += Files.size(f); } catch (IOException e) { n = 0; } kept = n; }
        return kept > ROOM;
    }
    /** A photograph too large for one message comes up piece by piece, each piece answered; the message then names it by its sum. */
    private static void picture(ServerPlayer p, CompoundTag t) throws IOException {
        int id = t.getIntOr("id", 0), all = t.getIntOr("all", 0); long at = t.getLongOr("o", -1), now = System.currentTimeMillis(); byte[] d = t.getByteArray("d").orElse(new byte[0]);
        CompoundTag a = new CompoundTag(); a.putInt("id", id); Up u = UPS.get(p);
        if (at == 0) {
            if (all <= PICTURE || all > BIG || u != null && u.id != id && now - u.at < 1500 || full()) { a.putBoolean("no", true); tell(p, "pic", a); return; }
            u = new Up(); u.id = id; u.d = new byte[all]; UPS.put(p, u);
        }
        if (u == null || u.id != id || at != u.got || d.length == 0 || d.length > CHUNK || at + d.length > u.d.length) { UPS.remove(p); a.putBoolean("no", true); tell(p, "pic", a); return; }
        System.arraycopy(d, 0, u.d, u.got, d.length); u.got += d.length; u.at = now;
        if (u.got < u.d.length) { a.putLong("o", u.got); tell(p, "pic", a); return; }
        UPS.remove(p); byte[] pic = u.d; boolean jpg = (pic[0] & 255) == 0xFF && (pic[1] & 255) == 0xD8, png = (pic[0] & 255) == 0x89 && pic[1] == 'P';
        if (!jpg && !png) { a.putBoolean("no", true); tell(p, "pic", a); return; }
        String h = Media.hash(pic); Path f = pictures().resolve(h); if (!Files.exists(f)) { Files.createDirectories(pictures()); Files.write(f, pic); if (kept >= 0) kept += pic.length; }
        var own = OWN.computeIfAbsent(p, k -> new ArrayDeque<>()); own.remove(h); own.addLast(h); while (own.size() > 4) own.removeFirst();
        a.putString("h", h); tell(p, "pic", a);
    }

    // ------------------------------------------------------------------ files
    public static List<Media.Station> stations() { return stations; }
    /** Looks for new files beside the game, off its thread; the one who asks gets the list in any case, the others when something is new. */
    private static void rescan(ServerPlayer who) {
        if (who != null) tell(who, "stations", Media.write(stations));
        if (scanning || server == null) return;
        scanning = true; MinecraftServer s = server;
        Thread t = new Thread(() -> {
            try { var l = Media.scan(); s.execute(() -> { if (!l.equals(stations)) { stations = l; CompoundTag c = Media.write(l); for (ServerPlayer p : players()) tell(p, "stations", c); } }); } finally { scanning = false; }
        }, "monolith-stations"); t.setDaemon(true); t.start();
    }
    private static void want(ServerPlayer p, String h, long at) { int n = 0; for (Want w : WANTS) if (w.to == p) n++; if (n < 24 && h.matches("[0-9a-f]{40}") && at >= 0) WANTS.addLast(new Want(p, h, at)); }
    /** Not more than a megabyte and a half in a tick for everybody together, and to everybody in turn. */
    private static void serve() {
        for (int i = 0; i < 48 && !WANTS.isEmpty(); i++) {
            Want w = WANTS.pollFirst(); if (w.to.hasDisconnected()) continue;
            Path f = null; for (Media.Station s : stations) for (Media.Track k : s.tracks()) if (k.hash().equals(w.hash)) f = k.file();
            if (f == null) f = pictures().resolve(w.hash); if (!Files.exists(f)) f = art().resolve(w.hash); if (!Files.exists(f)) f = files().resolve(w.hash);
            CompoundTag t = new CompoundTag(); t.putString("h", w.hash); t.putLong("o", w.at);
            try (RandomAccessFile r = new RandomAccessFile(f.toFile(), "r")) {
                byte[] b = new byte[(int) Math.max(0, Math.min(CHUNK, r.length() - w.at))]; r.seek(w.at); r.readFully(b); t.putLong("n", r.length()); t.putByteArray("d", b);
            } catch (IOException e) { t.putLong("n", -1); }
            tell(w.to, "part", t);
        }
    }
    /** The commander sends a song or a film to the server from his own computer, piece by piece. */
    private static void upload(ServerPlayer p, CompoundTag t) throws IOException {
        if (!Staff.commander(p)) { note(p, "На сервер грузит только командир", "Only the commander uploads to the server"); return; }
        boolean tv = t.getBooleanOr("tv", false); String dir = safe(t.getStringOr("s", "")), name = safe(t.getStringOr("n", "")); long at = t.getLongOr("o", 0), all = t.getLongOr("all", 0); byte[] d = t.getByteArray("d").orElse(new byte[0]);
        if (!name.matches(tv ? Media.VIDEO : Media.SOUND) || all > Media.MOST || d.length > CHUNK || at < 0 || at + d.length > all) { note(p, "Такой файл не подходит", "This file will not do"); return; }
        Path root = tv ? Media.tv() : Media.radio(), folder = dir.isEmpty() ? root : Media.place(root, dir), tmp = Media.root().resolve(".upload-" + p.getStringUUID());
        Files.createDirectories(folder);
        try (RandomAccessFile r = new RandomAccessFile(tmp.toFile(), "rw")) { if (at == 0) r.setLength(0); if (r.length() != at) return; r.seek(at); r.write(d); }
        CompoundTag a = new CompoundTag(); a.putLong("o", at + d.length); a.putLong("all", all); a.putString("n", name);
        if (at + d.length >= all) { Files.move(tmp, Media.place(folder, name), StandardCopyOption.REPLACE_EXISTING); rescan(null); }
        tell(p, "up", a);
    }
    static String safe(String s) { s = s.replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]", " ").strip(); while (s.startsWith(".")) s = s.substring(1); return s.length() > 90 ? s.substring(s.length() - 90) : s; }

    // ------------------------------------------------------------------ every tick, and between two games
    private static int tick;
    private static void tick(MinecraftServer s) {
        if (server == null) return;
        serve();
        Guns.tick(); Plans.tick(server); Bridge.tick();
        if (++tick % 20 == 0) { drivers(); watch(); again(); Clips.tick(); Shelf.tick(); Tube.tick(); } if (tick % 10 == 0 && !FILMING.isEmpty()) films(s);
        if (tick % 1200 == 0) Talk.minute();
        if (tick % 1200 == 600) { Shelf.save(); Tube.save(); } if (tick % 6000 == 0) { if (dirty) save(); rescan(null); }
    }
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("os.dat"); }
    private static void save() {
        if (server == null) return;
        CompoundTag t = new CompoundTag(), chat = new CompoundTag(), marks = new CompoundTag(), men = new CompoundTag(), fleet = new CompoundTag();
        CHAT.forEach((k, v) -> chat.put(k, list(v))); MARKS.forEach((k, v) -> marks.put(k, list(v))); MEN.forEach((k, v) -> men.put(k.toString(), v.copy())); FLEET.forEach((k, v) -> fleet.put(k.toString(), list(v.values())));
        t.put("chat", chat); t.put("marks", marks); t.put("men", men); t.put("fleet", fleet); t.put("news", list(NEWS)); t.put("ads", list(ADS)); t.put("cams", list(CAMS)); t.put("gates", list(GATES)); t.put("guns", list(Guns.LINKS.values())); CompoundTag sent = new CompoundTag(); Art.SENT.forEach((k, v) -> sent.putInt(k.toString(), v)); t.put("sent", sent); t.putLong("next", next);
        try {
            Files.createDirectories(file().getParent()); Path tmp = file().resolveSibling("os.tmp"); NbtIo.writeCompressed(t, tmp); Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING); dirty = false;
            var used = new java.util.HashSet<String>(); for (var q : CHAT.values()) for (CompoundTag m : q) used.add(m.getStringOr("pic", ""));
            long old = System.currentTimeMillis() - 120_000, sum = 0;
            if (Files.isDirectory(pictures())) try (var l = Files.list(pictures())) { for (Path p : l.toList()) if (!used.contains(p.getFileName().toString()) && Files.getLastModifiedTime(p).toMillis() < old) Files.deleteIfExists(p); else sum += Files.size(p); }
            kept = sum;
            // files that came from outside: those of messages that are gone go, and the oldest ones when there is over a gigabyte of them; a message whose file went fetches it again
            if (Files.isDirectory(files())) {
                var live = new java.util.HashSet<String>(); var shelf = Shelf.kept(); shelf.addAll(Tube.kept()); live.addAll(shelf); for (var q : CHAT.values()) for (CompoundTag m : q) { live.add(m.getStringOr("fh", "")); String r = m.getStringOr("mr", ""); if (r.startsWith("f:")) live.add(r.substring(2)); }
                List<Path> all; try (var l = Files.list(files())) { all = new ArrayList<>(l.toList()); } long room = 0; List<Path> stay = new ArrayList<>();
                for (Path p : all) if (!live.contains(p.getFileName().toString()) && Files.getLastModifiedTime(p).toMillis() < old) Files.deleteIfExists(p); else if (!shelf.contains(p.getFileName().toString())) { stay.add(p); room += Files.size(p); }
                if (room > 1L << 30) { stay.sort(java.util.Comparator.comparingLong(p -> p.toFile().lastModified())); for (Path p : stay) { if (room <= 800L << 20) break; room -= Files.size(p); Files.deleteIfExists(p); } }
            }
        } catch (IOException e) { System.err.println("[monolith_f35b] os: " + e); }
    }
    private static void load() {
        clear(); if (!Files.isRegularFile(file())) return;
        try {
            CompoundTag t = NbtIo.readCompressed(file(), NbtAccounter.unlimitedHeap()); CompoundTag c = t.getCompoundOrEmpty("chat"), k = t.getCompoundOrEmpty("marks"), m = t.getCompoundOrEmpty("men"), f = t.getCompoundOrEmpty("fleet");
            for (String s : c.keySet()) CHAT.put(s, new ArrayDeque<>(back(c, s))); for (String s : k.keySet()) MARKS.put(s, back(k, s));
            for (String s : m.keySet()) if (uuid(s) != null) MEN.put(uuid(s), m.getCompoundOrEmpty(s));
            for (String s : f.keySet()) if (uuid(s) != null) { var l = new LinkedHashMap<UUID, CompoundTag>(); for (CompoundTag v : back(f, s)) if (uuid(v.getStringOr("id", "")) != null) l.put(uuid(v.getStringOr("id", "")), v); FLEET.put(uuid(s), l); }
            NEWS.addAll(back(t, "news")); ADS.addAll(back(t, "ads")); CAMS.addAll(back(t, "cams")); GATES.addAll(back(t, "gates")); for (CompoundTag g : back(t, "guns")) if (uuid(g.getStringOr("id", "")) != null && uuid(g.getStringOr("who", "")) != null) Guns.LINKS.put(uuid(g.getStringOr("id", "")), g); CompoundTag sent = t.getCompoundOrEmpty("sent"); for (String q : sent.keySet()) if (uuid(q) != null) Art.SENT.put(uuid(q), sent.getIntOr(q, 0)); next = Math.max(1, t.getLongOr("next", 1));
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] os: " + e); }
    }
    private static List<CompoundTag> back(CompoundTag t, String k) { ListTag l = t.getListOrEmpty(k); List<CompoundTag> o = new ArrayList<>(); for (int i = 0; i < l.size(); i++) o.add(l.getCompoundOrEmpty(i)); return o; }
    private OsServer() { }
}
