package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.oil.Oil;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/** Countries, the land they hold and the front between them. The map is a square of regions; a standard on a pole makes a region a country's own, and whoever stands at the enemy's standard long enough in the hours of war takes it. */
public final class War {
    public static final int FIELD = 0, STEEL = 1, OIL = 2, CITY = 3, PLANT = 4;
    public static final int NEUTRAL = 0, ALLY = 1, ENEMY = 2;
    public static final int CITIZEN = 0, OFFICER = 1, LEADER = 2;
    /** What goes on at a standard. */
    public static final int CALM = 0, RISING = 1, CONTESTED = 2, FALLING = 3;
    public static final int OPEN = 0, ASK = 1, SHUT = 2;
    public static final int[] COLOURS = {0xE8605A, 0x4C9DF0, 0x4CD08C, 0xF0B04A, 0xB07CF0, 0x50D8D8, 0xF07CB4, 0xC8D04C, 0xF08A3C, 0x7C8CF0, 0x3F9C6A, 0xB4483C, 0xD8C8A0, 0x8C6A4C, 0xA8B4BC, 0x2F6CB0};

    // ------------------------------------------------------------------ what is kept
    public static final class Man {
        public String name = "", nation = "", call = ""; public int role, xp, taken, jobsToday, took; public long money, seen, joined, jobDay, tookDay, skipped, saluted; public boolean plain; public Map<String, Long> kits = new HashMap<>(); public List<Jobs.Job> jobs = new ArrayList<>();
        public Map<String, Integer> feats = new HashMap<>(); public List<Trophies.Trophy> trophies = new ArrayList<>(); public long arenaDay; public int arenaToday;
        /** How many countries he has founded, how often the window of a newcomer has met him, whether he has been given a pocket computer; frags and deaths; the rank and the money that wait for him from the war mod that came before. */
        /** What he owns of the things that are traded, as he was last seen; what he has sold since the day began, in crowns of the usual price. */
        public Map<String, Integer> has; public Map<String, Double> sold = new HashMap<>(); public long soldDay;
        /** Errands beside the story: how far each has come; those whose reward has been taken. */
        public Map<String, Integer> side = new HashMap<>(); public List<String> sideDone = new ArrayList<>();
        public int founded, greeted, frags, deaths, heirRank; public boolean pocket; public long heirMoney;
    }
    public static final class Nation {
        public String id = "", name = "", tag = "", flag = "", banner = "", motto = "", leader = ""; public int color, tax = 5, join = ASK, taken, capital = -1; public long gold, born; public Set<String> asks = new HashSet<>(); public Map<String, Integer> store = new LinkedHashMap<>(); transient byte[] cloth;
        /** The election that is on, and when the last one ended: see Politics. */
        public Politics.Poll poll; public long polled;
        /** Raiders who were taken alive. */
        public List<Prison.Held> cells = new ArrayList<>();
        byte[] cloth() { if (cloth == null) { try { cloth = banner.isEmpty() ? new byte[0] : Base64.getDecoder().decode(banner); } catch (IllegalArgumentException e) { cloth = new byte[0]; } } return cloth; }
    }
    public static final class Region { public int cell; public String own = "", by = ""; public long at, shield, since; public float prog; transient int st, att, def; transient String why = ""; transient long rang; transient List<ServerPlayer> in = new ArrayList<>(); }
    public static final class Pact { public int state; public long at; public int offer = -1; public String from = ""; public List<Politics.Deal> deals = new ArrayList<>(); public Politics.Deal bid; }
    public static final class Event { public long time; public String ru = "", en = ""; }
    public static final class Hall { public int season; public long time; public List<String> nations = new ArrayList<>(), men = new ArrayList<>(); }
    static final class State {
        int season = 1; long started = System.currentTimeMillis(), nextId = 1; String window = "auto"; Map<String, Man> men = new HashMap<>(); Map<String, Nation> nations = new LinkedHashMap<>(); Map<Integer, Region> regions = new LinkedHashMap<>(); Map<String, Pact> pacts = new HashMap<>();
        List<Prison.Cache> caches = new ArrayList<>(); boolean heir;                                                                     // the war mod that came before has been taken over
        long bossNext, bossTill; int bossStage, bossX, bossZ;                             // the warlord, see Boss
        List<Event> log = new ArrayList<>(); List<Hall> hall = new ArrayList<>(); Map<String, Market.Shelf> market = new HashMap<>(); Market.Shock shock; long bonus;
    }
    static State st = new State();
    static MinecraftServer server;
    static boolean dirty;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static byte[] kinds = new byte[0];
    private static int tick;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; Conf.load(); load(); Donors.load(); kinds = null; Gate.hello(); OldWar.inherit(); });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, flush, force) -> save());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); st = new State(); server = null; Census.clear(); TOLD.clear(); WHERE.clear(); CLOTHS.clear(); Greet.forget(); });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> joined(h.player));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> Greet.left(h.player));
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null && Conf.main.enabled) tick(); });
        PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, be) -> !(p instanceof ServerPlayer q) || !(l instanceof ServerLevel sl) || (s.getBlock() instanceof Standard ? mayLower(q, sl, at) : mayBuild(q, sl, at, true)));
        PlayerBlockBreakEvents.AFTER.register((l, p, at, s, be) -> { if (p instanceof ServerPlayer q && !q.isCreative() && Oil.BLOCKS.containsValue(s.getBlock())) Jobs.did(q, "ore", "", 1); });
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (!(p instanceof ServerPlayer q) || !(l instanceof ServerLevel sl) || q.isSpectator()) return InteractionResult.PASS; var i = p.getItemInHand(hand).getItem(); BlockPos at = hit.getBlockPos(); var s = l.getBlockState(at);
            boolean puts = i instanceof BlockItem || i instanceof BucketItem || i instanceof FlintAndSteelItem, opens = s.getMenuProvider(l, at) != null;
            return i != com.monolith.f35b.block.Army.ITEMS.get("standard") && (puts && !mayBuild(q, sl, at.relative(hit.getDirection()), true) || opens && !mayBuild(q, sl, at, true)) ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((who, src) -> { if (who instanceof SoldierEntity e && e.raider() && src.getEntity() instanceof ServerPlayer p) { Jobs.did(p, "raid", "", 1); if (e.role == SoldierEntity.HEAVY) Side.did(p, "heavy", "", 1); } });
        ServerLivingEntityEvents.AFTER_DEATH.register((who, src) -> { if (server == null || !(who instanceof ServerPlayer p) || Arena.here(p.level())) return; man(p).deaths++; if (src.getEntity() instanceof ServerPlayer k && k != p) man(k).frags++; dirty = true; });
        Commands.init(); Heal.init(); Rollback.init(); Fallen.init(); Shops.init(); Blame.init(); Arena.init(); Pregen.init(); com.monolith.f35b.trailer.Trailer.init(); com.monolith.f35b.show.AirShow.init(); Story.init(); com.monolith.f35b.race.Race.init(); com.monolith.f35b.space.Orbit.init(); com.monolith.f35b.os.Auction.init(); Ops.init(); Prison.init(); com.monolith.f35b.block.Mines.init();
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server == null) return; Arena.tick(); if (s.getTickCount() % 20 == 7) Blame.watch(); if (s.getTickCount() % 10 == 3) Prison.second(); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> Blame.clear());
    }
    /** The same man, the same country or an ally of it. */
    public static boolean friends(UUID a, UUID b) { return a.equals(b) || relation(landOf(a.toString()), landOf(b.toString())) == ALLY; }

    // ------------------------------------------------------------------ small things
    static long now() { return System.currentTimeMillis(); }
    static List<ServerPlayer> players() { return server == null ? List.of() : server.getPlayerList().getPlayers(); }
    public static Man man(ServerPlayer p) { return man(p.getStringUUID(), p.getGameProfile().name()); }
    static Man man(String id, String name) { Man m = st.men.get(id); if (m == null) { m = new Man(); m.money = Conf.main.start_money; m.joined = now(); st.men.put(id, m); dirty = true; } if (name != null && !name.equals(m.name)) { m.name = name; dirty = true; } return m; }
    static String idOf(String name) { for (var e : st.men.entrySet()) if (e.getValue().name.equalsIgnoreCase(name)) return e.getKey(); return null; }
    static Nation nation(ServerPlayer p) { return st.nations.get(man(p).nation); }
    /** The flag a man's country bears and its colour in hexadecimal; null for a man of no country. */
    public static String[] colours(ServerPlayer p) { if (server == null) return null; Nation n = nation(p); return n == null ? null : new String[]{n.flag, String.format(java.util.Locale.ROOT, "%06X", COLOURS[Math.floorMod(n.color, COLOURS.length)] & 0xFFFFFF)}; }
    /** The country of a player, or "". */
    public static String side(ServerPlayer p) { return server == null ? "" : man(p).nation; }
    public static String tagOf(String nation) { Nation n = st.nations.get(nation); return n == null ? "?" : n.tag; }
    public static List<ServerPlayer> citizens(String nation) { List<ServerPlayer> l = new ArrayList<>(); if (!nation.isEmpty()) for (ServerPlayer p : players()) if (man(p).nation.equals(nation)) l.add(p); return l; }
    // for those who look in from outside
    public static String nameOf(String nation) { Nation n = st.nations.get(nation); return n == null ? "?" : n.name; }
    public static int role(ServerPlayer p) { return server == null ? CITIZEN : man(p).role; }
    /** The country of somebody who may be away, or "". */
    public static String landOf(String id) { Man m = st.men.get(id); return m == null ? "" : m.nation; }
    public static String nameOfMan(String id) { Man m = st.men.get(id); return m == null ? "?" : m.name; }
    public static String uuidOf(String name) { return idOf(name); }
    static void note(ServerPlayer p, String ru, String en) { OsServer.note(p, ru, en); }
    static void note(String nation, String ru, String en) { for (ServerPlayer p : citizens(nation)) note(p, ru, en); }
    static void card(ServerPlayer p, String ru, String en, String ru2, String en2, int colour) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); t.putString("ru2", ru2); t.putString("en2", en2); t.putInt("c", 0xFF000000 | colour); OsServer.tell(p, "card", t); }
    static void log(String ru, String en) { Event e = new Event(); e.time = now(); e.ru = ru; e.en = en; st.log.add(0, e); while (st.log.size() > 80) st.log.remove(st.log.size() - 1); dirty = true; com.monolith.f35b.os.Bridge.news(ru, en); com.monolith.f35b.os.Link.tell("ml:log", com.monolith.f35b.os.Link.NOBODY, ru); }
    static String num(long v) { return String.format(Locale.ROOT, "%,d", v).replace(',', ' '); }
    static ListTag strings(Iterable<String> l) { ListTag t = new ListTag(); for (String s : l) t.add(net.minecraft.nbt.StringTag.valueOf(s)); return t; }

    // ------------------------------------------------------------------ the map
    /** How many regions along one side. */
    public static int side() { return Math.min(128, 2 * Math.max(1, Mth.ceil(Conf.main.map_radius / (double) Conf.main.region_size))); }
    public static int cell(double x, double z) { int n = side(), a = Mth.floor((x - Conf.main.center_x) / Conf.main.region_size) + n / 2, b = Mth.floor((z - Conf.main.center_z) / Conf.main.region_size) + n / 2; return a < 0 || b < 0 || a >= n || b >= n ? -1 : b * n + a; }
    /** Letters from west to east, numbers from north to south. */
    public static String code(int cell, int n) { if (cell < 0) return "—"; int a = cell % n; return (a >= 26 ? "" + (char) ('A' + a / 26 - 1) : "") + (char) ('A' + a % 26) + "-" + (cell / n + 1); }
    static String code(int cell) { return code(cell, side()); }
    static int midX(int cell) { int n = side(); return Conf.main.center_x + (cell % n - n / 2) * Conf.main.region_size + Conf.main.region_size / 2; }
    static int midZ(int cell) { int n = side(); return Conf.main.center_z + (cell / n - n / 2) * Conf.main.region_size + Conf.main.region_size / 2; }
    /** What a region gives, for every world its own. */
    static byte[] kinds() {
        int n = side(); if (kinds != null && kinds.length == n * n) return kinds; long seed = server.overworld().getSeed(); byte[] k = new byte[n * n];
        for (int i = 0; i < k.length; i++) { long h = seed * 6364136223846793005L + i * 0x9E3779B97F4A7C15L; h ^= h >>> 31; h *= 0xBF58476D1CE4E5B9L; h ^= h >>> 29; int r = (int) Math.floorMod(h, 100L); k[i] = (byte) (r < 42 ? FIELD : r < 62 ? STEEL : r < 78 ? OIL : r < 86 ? CITY : PLANT); }
        return kinds = k;
    }
    static int kind(int cell) { byte[] k = kinds(); return cell < 0 || cell >= k.length ? FIELD : k[cell]; }
    static final String[] KIND = {"Поля", "Металл", "Нефть", "Город", "Завод"}, KINDS = {"Fields", "Metal", "Oil", "City", "Plant"};
    static Region region(int cell) { return st.regions.get(cell); }
    static String owner(int cell) { Region r = st.regions.get(cell); return r == null ? "" : r.own; }
    static int held(String nation) { int n = 0; for (Region r : st.regions.values()) if (r.own.equals(nation)) n++; return n; }
    static boolean borders(String nation, int cell) { int n = side(), a = cell % n, b = cell / n; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { if (i == 0 && j == 0 || a + i < 0 || b + j < 0 || a + i >= n || b + j >= n) continue; String o = owner((b + j) * n + a + i); if (!o.isEmpty() && (o.equals(nation) || relation(o, nation) == ALLY)) return true; } return false; }

    // ------------------------------------------------------------------ hours of war
    static ZoneId zone() { try { return ZoneId.of(Conf.main.time_zone); } catch (DateTimeException e) { return ZoneId.of("UTC"); } }
    private static int minutes(String s, int usual) { try { String[] w = s.split(":"); return Integer.parseInt(w[0].trim()) * 60 + (w.length > 1 ? Integer.parseInt(w[1].trim()) : 0); } catch (RuntimeException e) { return usual; } }
    /** In one's own world there is nobody to wake up, so it is always open there. */
    static boolean always() { return Conf.main.war_always || server != null && !server.isDedicatedServer() && server.isSingleplayer(); }
    static boolean open(long now) {
        if (st.window.equals("off")) return false; if (st.window.equals("on") || always()) return true; Conf.Main c = Conf.main; ZonedDateTime z = Instant.ofEpochMilli(now).atZone(zone()); int a = minutes(c.war_from, 1140), b = minutes(c.war_to, 1380), n = z.getHour() * 60 + z.getMinute(), d = z.getDayOfWeek().getValue();
        return a < b ? c.war_days.contains(d) && n >= a && n < b : c.war_days.contains(d) && n >= a || c.war_days.contains(d == 1 ? 7 : d - 1) && n < b;
    }
    private static long turn, turned;
    /** When the hours of war begin or end next; 0 when they never do. */
    static long turn() {
        long now = now(); if (always() || !st.window.equals("auto")) return 0; if (now < turn && now - turned < 60_000) return turn; turned = now; boolean o = open(now); long m = now / 60_000;
        for (int i = 1; i < 60 * 24 * 8; i++) if (open((m + i) * 60_000) != o) return turn = (m + i) * 60_000; return turn = 0;
    }

    // ------------------------------------------------------------------ who may do what on whose land
    private static final Map<ServerPlayer, Long> DENIED = new WeakHashMap<>();
    /** May he build and open things here? At war everything is allowed to the enemy while the hours of war last. */
    static boolean mayBuild(ServerPlayer p, ServerLevel l, BlockPos at, boolean say) {
        if (ward != null && ward.test(l, at)) return true;                       // nobody's place in somebody's region: its gates and its chests are for everybody, and what may be broken there the map says itself
        if (server == null || !Conf.main.enabled || !Conf.main.protect_land || l != server.overworld()) return true; String o = owner(cell(at.getX(), at.getZ())); if (o.isEmpty()) return true; String mine = man(p).nation;
        if (o.equals(mine) || relation(o, mine) == ALLY || Staff.commander(p) || fighting(o, mine) && open(now())) return true;
        if (say && now() - DENIED.getOrDefault(p, 0L) > 2500) { DENIED.put(p, now()); Nation n = st.nations.get(o); note(p, "Чужая земля: " + n.name, "Foreign land: " + n.name); } return false;
    }
    /** The same question from the machines of the engineers. */
    public static boolean mayPut(ServerPlayer p, ServerLevel l, BlockPos at) { return mayBuild(p, l, at, true); }
    public static void give(ServerPlayer p, long n) { if (server == null) return; man(p).money += n; dirty = true; mine(p); }
    /** The same for somebody who may be away. */
    public static void earn(String id, long n) { if (server == null) return; man(id, null).money += n; dirty = true; for (ServerPlayer p : players()) if (p.getStringUUID().equals(id)) mine(p); }
    /**
     * Places that belong to nobody and are still not to be taken to pieces, at any hour: the map of the world names its own here (the Citadel, the bunkers, the
     * catacombs), so that nobody shoots himself a way past their locks. No country has such a place for its own either. The map finds this field by its name.
     */
    public static java.util.function.BiPredicate<Level, BlockPos> ward;
    /** What is shot to pieces even there: panes, leaves, grass. A lever that moves a gate is not. */
    private static boolean brittle(Level l, BlockPos at) {
        var s = l.getBlockState(at); if (s.getBlock() instanceof net.minecraft.world.level.block.LeverBlock) return false;
        return s.isAir() || s.is(net.minecraft.tags.BlockTags.IMPERMEABLE) || s.is(net.minecraft.tags.BlockTags.LEAVES) || s.is(net.minecraft.world.level.block.Blocks.GLASS_PANE) || s.getBlock() instanceof net.minecraft.world.level.block.StainedGlassPaneBlock || s.getCollisionShape(l, at).isEmpty();
    }
    private static boolean shut(Level l) { return server != null && Conf.main.enabled && Conf.main.protect_land && !st.regions.isEmpty() && l == server.overworld() && !open(now()); }
    /** Is there any land at all that is guarded now? Asked first, because a blast has thousands of blocks. */
    public static boolean guards(Level l) { return ward != null && server != null && l == server.overworld() || shut(l); }
    /** Outside the hours of war a country's land cannot be blown to pieces. */
    public static boolean safe(Level l, BlockPos at) { return Arena.here(l) || l.getBlockState(at).getBlock() instanceof Standard || ward != null && ward.test(l, at) && !brittle(l, at) || shut(l) && !owner(cell(at.getX(), at.getZ())).isEmpty(); }

    // ------------------------------------------------------------------ peace and war
    private static String key(String a, String b) { return a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a; }
    static Pact pact(String a, String b) { return st.pacts.get(key(a, b)); } static Pact pactOf(String a, String b) { return st.pacts.computeIfAbsent(key(a, b), k -> new Pact()); }
    static int relation(String a, String b) { if (a.isEmpty() || b.isEmpty()) return NEUTRAL; if (a.equals(b)) return ALLY; Pact p = st.pacts.get(key(a, b)); return p == null ? NEUTRAL : p.state; }
    public static boolean foes(ServerPlayer a, ServerPlayer b) { return server != null && fighting(side(a), side(b)); }
    static boolean fighting(String a, String b) { if (a.isEmpty() || b.isEmpty() || a.equals(b)) return false; Pact p = st.pacts.get(key(a, b)); return p != null && p.state == ENEMY && now() >= p.at; }
    private static void talk(ServerPlayer p, String other, String what) {
        Man m = man(p); Nation a = st.nations.get(m.nation), b = st.nations.get(other); if (a == null || b == null || a == b) return; if (m.role != LEADER) { note(p, "Договоры подписывает только лидер", "Only the leader signs treaties"); return; }
        Pact q = st.pacts.computeIfAbsent(key(a.id, b.id), k -> new Pact());
        switch (what) {
            case "war" -> {
                if (q.state == ENEMY) return; long calm = Politics.truce(a.id, b.id); if (calm > 0) { note(p, "Перемирие ещё " + Politics.span(calm, true) + ". Войну объявить нельзя", "The truce holds for " + Politics.span(calm, false) + ". No war before that"); return; } boolean broken = q.state == ALLY; q.state = ENEMY; q.at = now() + Conf.main.war_delay_minutes * 60_000L; q.offer = -1;
                log(broken ? a.name + " рвёт союз и объявляет войну: " + b.name : a.name + " объявляет войну: " + b.name, a.name + (broken ? " breaks the alliance and declares war on " : " declares war on ") + b.name);
                com.monolith.f35b.os.Bridge.alarmLand(b.id, a.name + " объявляет нам войну. Начало через " + Conf.main.war_delay_minutes + " мин", a.name + " declares war on us. It begins in " + Conf.main.war_delay_minutes + " min");
                for (ServerPlayer o : citizens(b.id)) card(o, "ВОЙНА", "WAR", a.name + " объявляет войну. Начало через " + Conf.main.war_delay_minutes + " мин", a.name + " declares war. It begins in " + Conf.main.war_delay_minutes + " min", 0xE8605A);
                for (ServerPlayer o : citizens(a.id)) card(o, "ВОЙНА", "WAR", "Против: " + b.name + ". Начало через " + Conf.main.war_delay_minutes + " мин", "Against " + b.name + ". It begins in " + Conf.main.war_delay_minutes + " min", 0xE8605A);
            }
            case "peace", "ally" -> { int o = what.equals("ally") ? ALLY : NEUTRAL; if (o == q.state || o == ALLY && q.state == ENEMY) return; if (o == NEUTRAL && q.state == ALLY) { q.state = NEUTRAL; q.offer = -1; log(a.name + " выходит из союза с " + b.name, a.name + " leaves the alliance with " + b.name); break; } if (q.offer == o && !q.from.equals(a.id)) { agree(q, a, b); break; } q.offer = o; q.from = a.id; for (ServerPlayer x : citizens(b.id)) if (man(x).role == LEADER) card(x, "Предложение", "An offer", a.name + (o == ALLY ? " предлагает союз" : " предлагает мир"), a.name + (o == ALLY ? " offers an alliance" : " offers peace"), COLOURS[a.color]); note(p, "Предложение отправлено", "The offer is sent"); }
            case "yes" -> { if (q.offer >= 0 && !q.from.equals(a.id)) agree(q, a, b); }
            case "no" -> { if (q.offer >= 0) { q.offer = -1; note(b.id, a.name + ": без договора", a.name + ": no treaty"); } }
            default -> { }
        }
        dirty = true;
    }
    private static void agree(Pact q, Nation a, Nation b) { q.state = q.offer; q.offer = -1; q.at = 0; boolean u = q.state == ALLY; log(u ? "Союз: " + a.name + " и " + b.name : "Мир: " + a.name + " и " + b.name, (u ? "Alliance: " : "Peace: ") + a.name + " and " + b.name); for (String i : new String[]{a.id, b.id}) for (ServerPlayer p : citizens(i)) card(p, u ? "СОЮЗ" : "МИР", u ? "ALLIANCE" : "PEACE", a.name + " и " + b.name, a.name + " and " + b.name, 0x4CD08C); }

    // ------------------------------------------------------------------ countries
    private static void found(ServerPlayer p, CompoundTag t) {
        Man m = man(p); if (!m.nation.isEmpty()) return; if (!Conf.main.players_may_found && !Staff.commander(p)) { note(p, "На этом сервере страны создаёт командир", "On this server the commander makes the countries"); return; }
        String name = OsServer.clean(t.getStringOr("name", ""), 24), tag = OsServer.clean(t.getStringOr("tag", ""), 4).toUpperCase(Locale.ROOT); int c = Math.floorMod(t.getIntOr("color", 0), COLOURS.length);
        if (name.length() < 3 || !tag.matches("[\\p{L}\\p{N}]{2,4}")) { note(p, "Название от 3 букв, метка 2–4 буквы", "A name of 3 letters or more, a tag of 2 to 4"); return; }
        for (Nation n : st.nations.values()) if (n.name.equalsIgnoreCase(name) || n.tag.equalsIgnoreCase(tag)) { note(p, "Такая страна уже есть: " + n.name, "There is such a country: " + n.name); return; }
        if (st.nations.size() >= Conf.main.max_countries) { note(p, "Стран уже слишком много", "There are too many countries already"); return; }
        int price = price(m); if (m.money < price) { note(p, "Не хватает денег. Нужно " + num(price) + " кр", "Not enough money. It costs " + num(price) + " cr"); return; }
        m.money -= price; Set<Integer> used = new HashSet<>(); for (Nation n : st.nations.values()) used.add(n.color); for (int i = 0; i < COLOURS.length && used.contains(c); i++) c = (c + 1) % COLOURS.length;
        Nation n = new Nation(); n.id = "n" + st.nextId++; n.name = name; n.tag = tag; n.color = c; n.leader = p.getStringUUID(); n.born = now(); st.nations.put(n.id, n);
        String f = t.getStringOr("flag", ""); byte[] cloth = t.getByteArray("cloth").orElse(new byte[0]);
        if (cloth.length == Look.FLAG_BYTES && !p.getAttachedOrElse(Look.BARRED, false)) { n.flag = Look.CUSTOM; n.banner = Base64.getEncoder().encodeToString(cloth); wear(p, n); } else if (Look.FLAGS.contains(f)) { n.flag = f; wear(p, n); } else take(n, p);
        m.nation = n.id; m.role = LEADER; if (m.founded++ == 0) for (int i = Math.min(16, Conf.main.first_standards); i > 0; i--) p.getInventory().placeItemBackInInventory(new net.minecraft.world.item.ItemStack(com.monolith.f35b.block.Army.ITEMS.get("standard")));
        log("Появилась страна " + name, name + " is founded"); for (ServerPlayer o : players()) if (o != p) note(o, "Новая страна: " + name + " [" + tag + "]", "A new country: " + name + " [" + tag + "]"); changed();
    }
    /** What a country costs him: his first one is free, unless the owner of the server says otherwise. */
    static int price(Man m) { return m.founded == 0 && Conf.main.first_country_free ? 0 : Conf.main.found_price; }
    /** Whether so many of all who fight for any country are already in this one that it takes nobody else in. Whoever has not been here for two weeks does not count. */
    static boolean crowded(Nation n) {
        int k = Conf.main.crowd_percent, all = 0, its = 0; if (k <= 0) return false; long old = now() - 14 * 86_400_000L;
        for (Man m : st.men.values()) if (!m.nation.isEmpty() && m.seen > old) { all++; if (m.nation.equals(n.id)) its++; }
        return all >= Math.max(2, Conf.main.crowd_from) && (its + 1) * 100L > (long) k * (all + 1);
    }
    private static void full(ServerPlayer p, Nation n) { note(p, "В стране " + n.name + " уже половина сервера: новых она не берёт. Создай свою или выбери другую", "Half of the server is in " + n.name + " already: it takes nobody else. Found your own or choose another"); }
    /** The flag he wears becomes that of the country. */
    private static void take(Nation n, ServerPlayer p) { String f = p.getAttachedOrElse(Look.TYPE, Look.PLAIN).flag(); byte[] b = p.getAttached(Look.BANNER); n.cloth = null; if (f.equals(Look.CUSTOM) && b != null) { n.flag = f; n.banner = Base64.getEncoder().encodeToString(b); } else { n.flag = Look.FLAGS.contains(f) ? f : ""; n.banner = ""; } }
    /** And the flag of the country goes onto the sleeve of whoever joins it. */
    private static void wear(ServerPlayer p, Nation n) { if (n.flag.isEmpty()) return; Look l = p.getAttachedOrElse(Look.TYPE, Look.PLAIN); if (n.flag.equals(Look.CUSTOM)) { if (n.cloth().length != Look.FLAG_BYTES || p.getAttachedOrElse(Look.BARRED, false)) return; p.setAttached(Look.BANNER, n.cloth()); } p.setAttached(Look.TYPE, l.flag(n.flag)); }
    static void enter(String id, Nation n) {
        Man m = man(id, null); m.nation = n.id; m.role = CITIZEN; for (Nation o : st.nations.values()) o.asks.remove(id); ServerPlayer p = online(id); if (p != null) { wear(p, n); card(p, n.name, n.name, "Ты принят в страну", "You are a citizen now", COLOURS[n.color]); }
        note(n.id, m.name + " теперь с нами", m.name + " has joined us"); changed();
    }
    static ServerPlayer online(String id) { try { return server.getPlayerList().getPlayer(UUID.fromString(id)); } catch (IllegalArgumentException e) { return null; } }
    static void leave(String id, boolean kicked) {
        Man m = st.men.get(id); if (m == null) return; Nation n = st.nations.get(m.nation); m.nation = ""; m.role = CITIZEN; if (n == null) return; Politics.left(n, id); com.monolith.f35b.os.Bridge.quit(id, n.id); ServerPlayer p = online(id); if (p != null && kicked) note(p, "Тебя исключили: " + n.name, "You have been put out of " + n.name); note(n.id, m.name + (kicked ? " исключён" : " уходит из страны"), m.name + (kicked ? " is put out" : " leaves the country"));
        if (n.leader.equals(id)) { String next = null; Man best = null; for (var e : st.men.entrySet()) if (e.getValue().nation.equals(n.id) && (best == null || e.getValue().role > best.role || e.getValue().role == best.role && e.getValue().xp > best.xp)) { next = e.getKey(); best = e.getValue(); } if (next == null) end(n); else { n.leader = next; best.role = LEADER; log("У страны " + n.name + " новый лидер: " + best.name, best.name + " leads " + n.name + " now"); } }
        changed();
    }
    /** A country without people: its land is nobody's again. */
    static void end(Nation n) {
        com.monolith.f35b.os.Bridge.gone(n.id);
        st.nations.remove(n.id); for (Man m : st.men.values()) if (m.nation.equals(n.id)) { m.nation = ""; m.role = CITIZEN; } st.pacts.keySet().removeIf(k -> k.startsWith(n.id + "|") || k.endsWith("|" + n.id));
        for (Region r : List.copyOf(st.regions.values())) { if (r.by.equals(n.id) && !r.own.isEmpty()) { r.by = ""; r.prog = 0; } if (r.own.equals(n.id) || r.own.isEmpty() && r.by.equals(n.id)) { st.regions.remove(r.cell); show(r, true); } }
        log("Страны " + n.name + " больше нет", n.name + " is no more"); changed();
    }
    private static void citizens(ServerPlayer p, String op, CompoundTag t) {
        Man m = man(p); String me = p.getStringUUID(), id = t.getStringOr("id", ""); Nation n = st.nations.get(m.nation);
        switch (op) {
            case "join" -> { Nation o = st.nations.get(id); if (o == null || n != null) return; if (o.join == SHUT) { note(p, "Страна закрыта", "The country takes nobody"); return; } if (crowded(o)) { full(p, o); return; } if (o.join == OPEN) { enter(me, o); return; } if (o.asks.size() < 60 && o.asks.add(me)) { dirty = true; note(p, "Заявка отправлена: " + o.name, "You have asked to join " + o.name); for (ServerPlayer x : citizens(o.id)) if (man(x).role >= OFFICER) note(x, "Заявка в страну: " + m.name, m.name + " asks to join"); } }
            case "leave" -> { if (n != null) leave(me, false); }
            case "yes" -> { if (n != null && crowded(n)) { full(p, n); return; } if (n != null && m.role >= OFFICER && n.asks.remove(id) && st.men.containsKey(id) && st.men.get(id).nation.isEmpty()) enter(id, n); dirty = true; }
            case "no" -> { if (n != null && m.role >= OFFICER) { n.asks.remove(id); dirty = true; } }
            case "kick" -> { Man o = st.men.get(id); if (n != null && o != null && o.nation.equals(n.id) && m.role > o.role) leave(id, true); }
            case "role" -> { Man o = st.men.get(id); int r = t.getIntOr("r", 0); if (n == null || o == null || o == m || !o.nation.equals(n.id) || m.role != LEADER || r < 0 || r > LEADER) return; o.role = r; if (r == LEADER) { m.role = OFFICER; n.leader = id; log("У страны " + n.name + " новый лидер: " + o.name, o.name + " leads " + n.name + " now"); } ServerPlayer x = online(id); if (x != null) card(x, n.name, n.name, r == LEADER ? "Теперь ты лидер" : r == OFFICER ? "Теперь ты офицер" : "Теперь ты гражданин", r == LEADER ? "You lead it now" : r == OFFICER ? "You are an officer now" : "You are a citizen now", COLOURS[n.color]); changed(); }
            case "set" -> { if (n == null || m.role != LEADER) return; n.motto = OsServer.clean(t.getStringOr("motto", n.motto), 80); n.tax = Mth.clamp(t.getIntOr("tax", n.tax), 0, 30); n.join = Mth.clamp(t.getIntOr("join", n.join), 0, 2); changed(); }
            case "flag" -> { if (n == null || m.role != LEADER) return; take(n, p); for (ServerPlayer x : citizens(n.id)) if (x != p) wear(x, n); note(p, n.flag.isEmpty() ? "Сначала выбери флаг в «Мой боец»" : "Флаг страны обновлён", n.flag.isEmpty() ? "Choose a flag for your soldier first" : "The country has a new flag"); changed(); for (Region r : st.regions.values()) show(r, false); }
            case "capital" -> { int c = t.getIntOr("cell", -1); if (n != null && m.role == LEADER && owner(c).equals(n.id)) { n.capital = c; log("Столица страны " + n.name + ": " + code(c), "The capital of " + n.name + ": " + code(c)); changed(); } }
            case "put" -> { long v = t.getLongOr("n", 0); if (n == null || v <= 0 || v > m.money) return; m.money -= v; n.gold += v; dirty = true; }
            case "get" -> { long v = t.getLongOr("n", 0); if (n == null || v <= 0 || v > n.gold) return; if (m.role < OFFICER) { note(p, "Казной распоряжаются офицеры", "Officers handle the treasury"); return; } n.gold -= v; m.money += v; log(n.name + ": " + m.name + " берёт из казны " + num(v) + " кр", n.name + ": " + m.name + " takes " + num(v) + " cr from the treasury"); }
            case "take" -> store(p, n, m, t.getStringOr("item", ""), Mth.clamp(t.getIntOr("n", 1), 1, 64));
            default -> { }
        }
    }
    /** Goods of the country lie at its standards. */
    private static void store(ServerPlayer p, Nation n, Man m, String item, int many) {
        if (n == null || n.store.getOrDefault(item, 0) <= 0) return; if (m.role < OFFICER) { note(p, "Склад выдают офицеры", "Officers hand out the stores"); return; } boolean near = p.level() == server.overworld() && st.regions.values().stream().anyMatch(r -> r.own.equals(n.id) && r.at != 0 && BlockPos.of(r.at).closerToCenterThan(p.position(), 32));
        if (!near) { note(p, "Склад у штандарта. Подойди к любому своему", "The stores are at your standards. Go to any of them"); return; } int k = Math.min(many, n.store.get(item)), left = k; var it = Market.item(item); if (it == null) return;
        while (left > 0) { var s = new net.minecraft.world.item.ItemStack(it, Math.min(left, new net.minecraft.world.item.ItemStack(it).getMaxStackSize())); int c = s.getCount(); if (!p.getInventory().add(s)) { left -= c - s.getCount(); break; } left -= c; }
        if (k == left) { note(p, "Нет места в инвентаре", "No room in the bag"); return; } n.store.merge(item, left - k, Integer::sum); if (n.store.get(item) <= 0) n.store.remove(item); dirty = true;
    }

    // ------------------------------------------------------------------ standards
    /** Somebody puts a standard up; the reason why not, or null. */
    static String[] raise(ServerPlayer p, ServerLevel l, BlockPos at) {
        Man m = man(p); Nation n = st.nations.get(m.nation); if (!Conf.main.enabled) return new String[]{"На этом сервере нет войны стран", "There is no war of countries on this server"}; if (n == null) return new String[]{"Сначала вступи в страну", "Join a country first"}; if (l != server.overworld()) return new String[]{"Штандарт ставят только в обычном мире", "Standards stand in the overworld only"};
        int c = cell(at.getX(), at.getZ()); if (c < 0) return new String[]{"Это за краем карты стран", "This is beyond the map of the countries"}; Region r = region(c); if (r != null && (!r.own.isEmpty() || r.at != 0)) return new String[]{r.own.isEmpty() ? "Здесь уже поднимают штандарт" : "Область уже занята: " + st.nations.get(r.own).name, r.own.isEmpty() ? "A standard is going up here already" : "The region is taken: " + st.nations.get(r.own).name};
        if (!l.canSeeSky(at.above(2))) return new String[]{"Штандарт ставят под открытым небом", "A standard needs the open sky"}; if (Conf.main.adjacent_only && held(n.id) > 0 && !borders(n.id, c)) return new String[]{"Область должна граничить с твоей страной", "The region must border on your country"};
        r = new Region(); r.cell = c; r.at = at.asLong(); r.by = n.id; r.since = now(); st.regions.put(c, r); dirty = true; show(r, false); note(n.id, m.name + " поднимает штандарт: " + code(c), m.name + " raises the standard: " + code(c)); return null;
    }
    private static boolean mayLower(ServerPlayer p, ServerLevel l, BlockPos at) {
        Region r = region(cell(at.getX(), at.getZ())); if (r == null || r.at != at.asLong() || Staff.commander(p)) return true; Man m = man(p); if (r.own.isEmpty() || r.own.equals(m.nation) && m.role >= OFFICER) return true;
        note(p, r.own.equals(m.nation) ? "Свой штандарт снимает офицер" : "Штандарт не ломают. Встань рядом и держись", r.own.equals(m.nation) ? "Only an officer takes it down" : "A standard is not broken. Stand beside it and hold on"); return false;
    }
    /** The block is gone. */
    static void lowered(ServerLevel l, BlockPos at) {
        if (server == null || l != server.overworld()) return; int c = cell(at.getX(), at.getZ()); Region r = region(c); if (r == null || r.at != at.asLong()) return; st.regions.remove(c); dirty = true; Nation n = st.nations.get(r.own); if (n == null) return;
        if (n.capital == c) n.capital = capital(n); log(n.name + " оставляет область " + code(c), n.name + " gives up " + code(c)); changed();
    }
    private static int capital(Nation n) { for (Region r : st.regions.values()) if (r.own.equals(n.id)) return r.cell; return -1; }
    /** Tells the block what flies on it. */
    static void show(Region r, boolean none) { if (r.at == 0 || server == null) return; BlockPos at = BlockPos.of(r.at); ServerLevel l = server.overworld(); if (l.isLoaded(at) && l.getBlockEntity(at) instanceof Standard.Mast m) m.fly(none ? "" : r.own, none ? "" : r.by, none ? 0 : r.prog); }

    private static final Map<ServerPlayer, String> WHERE = new WeakHashMap<>();
    private static void front() {
        long now = now(); boolean open = open(now); for (Region r : st.regions.values()) r.in.clear();
        for (ServerPlayer p : players()) {
            int c = p.isSpectator() || !p.isAlive() || p.level() != server.overworld() ? -1 : cell(p.getX(), p.getZ()); Region r = c < 0 ? null : region(c); String o = c < 0 ? "-" : r == null ? "" : r.own, was = WHERE.put(p, o);
            if (was != null && !was.equals(o) && c >= 0 && !(was.equals("-") && o.isEmpty())) { CompoundTag t = new CompoundTag(); t.putString("c", code(c)); t.putString("o", o); t.putInt("k", kind(c)); t.putInt("r", relation(o, man(p).nation)); OsServer.tell(p, "enter", t); }
            if (r == null || r.at == 0) continue; BlockPos q = BlockPos.of(r.at); if (Math.hypot(p.getX() - q.getX() - 0.5, p.getZ() - q.getZ() - 0.5) <= Conf.main.capture_radius && Math.abs(p.getY() - q.getY()) < 40) r.in.add(p);
        }
        for (Region r : List.copyOf(st.regions.values())) if (!r.in.isEmpty() || r.prog > 0 || !r.by.isEmpty()) step(r, now, open);
    }
    private static void step(Region r, long now, boolean open) {
        Map<String, Integer> men = new HashMap<>(); for (ServerPlayer p : r.in) men.merge(man(p).nation, 1, Integer::sum); men.remove(""); float was = r.prog; r.why = ""; int st0 = r.st;
        if (r.own.isEmpty()) {                                                                    // a new standard on nobody's land
            if (!st.nations.containsKey(r.by)) { st.regions.remove(r.cell); return; } int mine = 0, others = 0; for (var e : men.entrySet()) if (relation(e.getKey(), r.by) == ALLY) mine += e.getValue(); else others += e.getValue(); r.att = mine; r.def = others;
            r.st = mine > 0 ? others > 0 ? CONTESTED : RISING : r.prog > 0 ? FALLING : CALM; if (r.st == RISING) r.prog += pace(mine) / (Conf.main.claim_minutes * 60f); if (r.st == FALLING) r.prog = Math.max(0, r.prog - 0.5f / (Conf.main.claim_minutes * 60f)); if (r.prog >= 1) won(r, now);
        } else {
            int def = 0; String best = ""; for (var e : men.entrySet()) if (relation(e.getKey(), r.own) == ALLY) def += e.getValue(); else if (fighting(e.getKey(), r.own) && (best.isEmpty() || e.getValue() > men.get(best))) best = e.getKey();
            if (!r.by.isEmpty() && men.containsKey(r.by) && fighting(r.by, r.own)) best = r.by; r.def = def; r.att = best.isEmpty() ? 0 : men.get(best);
            if (!best.isEmpty()) r.why = !open ? "hours" : now < r.shield ? "shield" : Conf.main.adjacent_only && held(best) > 0 && !borders(best, r.cell) ? "far" : ""; else if (r.in.stream().anyMatch(p -> !man(p).nation.isEmpty() && relation(man(p).nation, r.own) != ALLY)) r.why = "peace";
            boolean may = !best.isEmpty() && r.why.isEmpty(); if (may && r.prog <= 0 && def == 0) { r.by = best; if (now - r.rang > 60_000) { r.rang = now; alarm(r); } }
            r.st = may && r.by.equals(best) ? def > 0 ? CONTESTED : RISING : r.prog > 0 ? FALLING : CALM; if (r.st == RISING) r.prog += pace(r.att) / (Conf.main.capture_minutes * 60f); if (r.st == FALLING) r.prog = Math.max(0, r.prog - 0.5f / (Conf.main.capture_minutes * 60f));
            if (r.prog >= 1) won(r, now); else if (r.prog <= 0 && r.st != RISING) r.by = "";
            if (r.st == CONTESTED) for (ServerPlayer p : r.in) if (tick % 200 == 0 && !man(p).nation.isEmpty()) Jobs.xp(p, 2);
        }
        if (r.prog != was || r.st != st0) { dirty = true; show(r, false); }
        if (r.st != CALM || !r.why.isEmpty()) for (ServerPlayer p : r.in) { CompoundTag t = new CompoundTag(); t.putString("c", code(r.cell)); t.putString("o", r.own); t.putString("b", r.by); t.putFloat("p", r.prog); t.putInt("st", r.st); t.putString("why", r.why); t.putInt("a", r.att); t.putInt("d", r.def); float v = r.st == RISING ? pace(r.att) / ((r.own.isEmpty() ? Conf.main.claim_minutes : Conf.main.capture_minutes) * 60f) : 0; t.putInt("s", v > 0 ? Mth.ceil((1 - r.prog) / v) : -1); if (r.why.equals("shield")) t.putInt("s", (int) ((r.shield - now) / 1000)); OsServer.tell(p, "zone", t); }
    }
    /** Two are faster than one, but a crowd is not faster than three. */
    private static float pace(int men) { return men >= 3 ? 2 : men == 2 ? 1.5f : 1; }
    private static void alarm(Region r) {
        BlockPos q = BlockPos.of(r.at); Nation a = st.nations.get(r.by); log(a.name + " атакует область " + code(r.cell), a.name + " attacks " + code(r.cell)); server.overworld().playSound(null, q, SoundEvents.RAID_HORN.value(), SoundSource.BLOCKS, 40, 1);
        for (ServerPlayer p : citizens(r.own)) { CompoundTag t = new CompoundTag(); t.putString("c", code(r.cell)); t.putString("by", a.name); t.putInt("x", q.getX()); t.putInt("y", q.getY()); t.putInt("z", q.getZ()); OsServer.tell(p, "alarm", t); }
        com.monolith.f35b.os.Bridge.alarmLand(r.own, "Атакуют нашу область " + code(r.cell) + "! Нападает " + a.name + ". Штандарт: " + q.getX() + " / " + q.getY() + " / " + q.getZ(), "Our region " + code(r.cell) + " is under attack by " + a.name + ". The standard: " + q.getX() + " / " + q.getY() + " / " + q.getZ());
    }
    private static void won(Region r, long now) {
        String old = r.own; Nation a = st.nations.get(r.by), b = st.nations.get(old); boolean fresh = now - r.since > 30 * 60_000L || old.isEmpty(); r.own = r.by; r.by = ""; r.prog = 0; r.st = CALM; r.shield = now + Conf.main.shield_minutes * 60_000L; r.since = now; dirty = true; String c = code(r.cell);
        if (b == null) log(a.name + " занимает область " + c + " (" + KIND[kind(r.cell)] + ")", a.name + " claims " + c + " (" + KINDS[kind(r.cell)] + ")");
        else {
            a.taken++; log(a.name + " берёт область " + c + " у страны " + b.name, a.name + " takes " + c + " from " + b.name);
            if (b.capital == r.cell) { long loot = b.gold / 10; b.gold -= loot; a.gold += loot; b.capital = capital(b); log("Пала столица страны " + b.name + "! Трофеи: " + num(loot) + " кр", "The capital of " + b.name + " has fallen! Loot: " + num(loot) + " cr"); }
            com.monolith.f35b.os.Bridge.alarmLand(b.id, "Область " + c + " потеряна, её взяла страна " + a.name, "The region " + c + " is lost to " + a.name);
            for (ServerPlayer p : citizens(b.id)) card(p, "Область потеряна", "A region is lost", c + " · " + a.name, c + " · " + a.name, 0xE8605A);
        }
        if (a.capital < 0) a.capital = r.cell; for (ServerPlayer p : citizens(a.id)) card(p, "Область наша!", "The region is ours!", c + " · " + KIND[kind(r.cell)], c + " · " + KINDS[kind(r.cell)], COLOURS[a.color]);
        if (fresh) for (ServerPlayer p : r.in) if (relation(man(p).nation, a.id) == ALLY) { man(p).taken++; Jobs.xp(p, b == null ? 50 : 200); Jobs.pay(p, b == null ? 100 : 400); Jobs.did(p, "take", "", 1); }
        BlockPos q = BlockPos.of(r.at); for (int i = 0; i < 4; i++) Donors.rocket(server.overworld(), q.getX() + 0.5 + (i % 2 * 2 - 1) * 3, q.getY() + 2, q.getZ() + 0.5 + (i / 2 * 2 - 1) * 3, COLOURS[a.color], 0xFFFFFF); show(r, false); changed();
    }

    // ------------------------------------------------------------------ what the land gives
    private static final int[] GOLD = {40, 25, 25, 120, 30};
    private static final String[][] GOODS = {{"minecraft:bread", "4"}, {"part_steel", "2"}, {"can_diesel", "1", "can_gasoline", "1"}, {}, {"part_board", "1", "part_engine", "1"}};
    static void harvest() {
        for (Nation n : st.nations.values()) {
            int k = held(n.id); if (k == 0) continue; double f = Conf.main.income * (k > 10 ? 1 / (1 + 0.02 * (k - 10)) : 1), sum = 0;                              // a giant is harder to run
            for (Region r : st.regions.values()) if (r.own.equals(n.id) && r.st == CALM) { int q = kind(r.cell); sum += GOLD[q] * f * (n.capital == r.cell ? 2 : 1); String[] g = GOODS[q]; for (int i = 0; i + 1 < g.length; i += 2) n.store.merge(g[i], Integer.parseInt(g[i + 1]), (a, b) -> Math.min(640, a + b)); }
            n.gold += Math.round(sum);
        }
        dirty = true;
    }
    static int income(String nation) { double s = 0; Nation n = st.nations.get(nation); int k = held(nation); double f = Conf.main.income * (k > 10 ? 1 / (1 + 0.02 * (k - 10)) : 1); for (Region r : st.regions.values()) if (r.own.equals(nation)) s += GOLD[kind(r.cell)] * f * (n.capital == r.cell ? 2 : 1); return (int) Math.round(s); }

    // ------------------------------------------------------------------ every tick
    private static boolean wasOpen;
    private static void tick() {
        Census.tick(server); if (++tick % 20 != 0) return; front(); if (tick % 100 == 0) for (ServerPlayer p : players()) Side.look(p); Jobs.roads(); Boss.second(); if (told && tick % 40 == 0) { told = false; nations(); tags(); }
        if (tick % 1200 == 0) { Market.minute(); Donors.minute(); Politics.minute(); if (Conf.main.web_export) Web.write(); }
        if (tick % (1200 * Conf.main.pay_minutes) == 0) harvest();
        if (tick % 100 == 0) { boolean o = open(now()); if (o != wasOpen) { wasOpen = o; if (!always() && !st.nations.isEmpty()) { log(o ? "Окно войны открыто" : "Окно войны закрыто", o ? "The hours of war have begun" : "The hours of war are over"); for (ServerPlayer p : players()) card(p, o ? "ОКНО ВОЙНЫ ОТКРЫТО" : "Окно войны закрыто", o ? "THE HOURS OF WAR" : "The hours of war are over", o ? "Можно захватывать области врага" : "До следующего раза области не взять", o ? "Regions of the enemy can be taken" : "No regions can be taken until next time", o ? 0xE8605A : 0x4CD08C); } } }
    }
    /** Something everybody sees has changed. */
    static void changed() { dirty = told = true; }
    private static boolean told;

    // ------------------------------------------------------------------ what the clients are told
    private static final Map<ServerPlayer, Set<String>> CLOTHS = new WeakHashMap<>();
    private static final Set<ServerPlayer> TOLD = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static void joined(ServerPlayer p) {
        com.monolith.f35b.suit.OwnSkin.joined(p);
        if (server == null) server = p.level().getServer(); boolean first = !st.men.containsKey(p.getStringUUID()); Man m = man(p); m.seen = now(); if (first) com.monolith.f35b.os.Link.tell("ml:new", m.name, ""); Donors.joined(p); if (!m.nation.isEmpty() && !st.nations.containsKey(m.nation)) { m.nation = ""; m.role = CITIZEN; } OldWar.joined(p, m); if (Conf.main.enabled) { nations(p); tag(p); } mine(p);
    }
    /** For the window of a newcomer: the countries as they are now, and word of every change while it is open. */
    static void watch(ServerPlayer p) { TOLD.add(p); nations(p); mine(p); }
    // for the server's own mod, which knows the war mod before this one by name and pays its rewards through it
    public static int frags(String id) { Man m = st.men.get(id); return m == null ? 0 : m.frags; }
    public static int deaths(String id) { Man m = st.men.get(id); return m == null ? 0 : m.deaths; }
    public static long moneyOf(String id) { Man m = st.men.get(id); return m == null ? 0 : m.money; }
    public static int xpOf(String id) { Man m = st.men.get(id); return m == null ? 0 : m.xp; }
    public static List<String> men() { return List.copyOf(st.men.keySet()); }
    public static int levelAt(long xp) { return Jobs.level((int) Math.max(0, Math.min(Integer.MAX_VALUE, xp))); }
    public static void reward(ServerPlayer p, long money, long xp, String why) {
        if (server == null) return; man(p).money += money; dirty = true; Jobs.xp(p, (int) Math.max(0, Math.min(100_000, xp))); String s = "+" + num(money) + " кр" + (why.isEmpty() ? "" : ": " + why); note(p, s, "+" + num(money) + " cr" + (why.isEmpty() ? "" : ": " + why)); mine(p);
    }
    private static void nations() { for (ServerPlayer p : players()) nations(p); }
    private static void nations(ServerPlayer p) {
        ListTag l = new ListTag(); Map<String, Integer> men = new HashMap<>(), on = new HashMap<>(); for (Man m : st.men.values()) if (!m.nation.isEmpty()) men.merge(m.nation, 1, Integer::sum); for (ServerPlayer o : players()) on.merge(man(o).nation, 1, Integer::sum);
        for (Nation n : st.nations.values()) {
            CompoundTag t = new CompoundTag(); t.putString("id", n.id); t.putString("n", n.name); t.putString("t", n.tag); t.putInt("c", n.color); t.putString("f", n.flag); t.putString("m", n.motto); t.putInt("j", n.join); t.putInt("cap", n.capital); t.putInt("men", men.getOrDefault(n.id, 0)); t.putInt("on", on.getOrDefault(n.id, 0)); t.putInt("held", held(n.id)); t.putInt("taken", n.taken); t.putBoolean("full", crowded(n)); Man q = st.men.get(n.leader); t.putString("lead", q == null ? "?" : q.name); l.add(t);
            if (n.flag.equals(Look.CUSTOM) && n.cloth().length == Look.FLAG_BYTES && CLOTHS.computeIfAbsent(p, k -> new HashSet<>()).add(n.id + java.util.Arrays.hashCode(n.cloth()))) { CompoundTag c = new CompoundTag(); c.putString("id", n.id); c.putByteArray("d", n.cloth()); OsServer.tell(p, "cloth", c); }
        }
        CompoundTag t = new CompoundTag(); t.put("list", l); t.putString("me", man(p).nation); OsServer.tell(p, "nations", t);
    }
    /** The whole front, for the map. */
    private static void map(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); int n = side(); t.putInt("n", n); t.putInt("size", Conf.main.region_size); t.putInt("cx", Conf.main.center_x); t.putInt("cz", Conf.main.center_z); t.putByteArray("kinds", kinds()); ListTag l = new ListTag(); long now = now();
        for (Region r : st.regions.values()) { CompoundTag c = new CompoundTag(); c.putInt("c", r.cell); c.putString("o", r.own); c.putString("b", r.by); c.putFloat("p", r.prog); c.putInt("st", r.st); c.putLong("at", r.at); c.putInt("sh", (int) Math.max(0, (r.shield - now) / 1000)); l.add(c); } t.put("cells", l);
        ListTag log = new ListTag(); for (int i = 0; i < Math.min(40, st.log.size()); i++) { Event e = st.log.get(i); CompoundTag c = new CompoundTag(); c.putLong("time", e.time); c.putString("ru", e.ru); c.putString("en", e.en); log.add(c); } t.put("log", log);
        ListTag hall = new ListTag(); for (Hall h : st.hall) { CompoundTag c = new CompoundTag(); c.putInt("s", h.season); c.putLong("time", h.time); c.put("n", strings(h.nations)); c.put("m", strings(h.men)); hall.add(c); } t.put("hall", hall); t.put("best", strings(Seasons.men(5)));
        t.putBoolean("on", Conf.main.enabled); t.putBoolean("open", open(now)); t.putBoolean("always", always()); t.putLong("turn", turn()); t.putLong("now", now); t.putInt("season", st.season); t.putInt("found", Conf.main.found_price); t.putBoolean("may", Conf.main.players_may_found || Staff.commander(p)); t.putInt("capmin", Conf.main.capture_minutes); OsServer.tell(p, "front", t);
    }
    /** What concerns him alone, and the inside of his country. */
    public static int level(ServerPlayer p) { return server == null ? 1 : Jobs.level(man(p).xp); }
    public static String tier(ServerPlayer p) { if (server == null) return ""; Conf.Tier t = Donors.tier(p); return t == null ? "" : t.id; }
    /** Takes money, if there is enough. */
    public static boolean pay(ServerPlayer p, long n) { if (server == null) return false; Man m = man(p); if (m.money < n) return false; m.money -= n; dirty = true; mine(p); return true; }
    /** A name among comrades, shown behind the real one. */
    public static void callsign(ServerPlayer p, String s) { if (server == null) return; s = OsServer.clean(s, 14).replaceAll("[^\\p{L}\\p{N} _-]", "").strip(); if (!Conf.main.callsigns && !s.isEmpty()) { note(p, "Позывные на этом сервере выключены", "Callsigns are off on this server"); return; } man(p).call = s; dirty = true; tag(p); mine(p); }
    static void mine(ServerPlayer p) {
        Man m = man(p); CompoundTag t = new CompoundTag(); t.putString("nation", m.nation); t.putInt("role", m.role); t.putLong("money", m.money); t.putInt("found", price(m)); t.putBoolean("old", OldWar.there()); t.putString("call", m.call); Jobs.write(m, t); Donors.write(p, m, t); Nation n = st.nations.get(m.nation);
        if (n != null) {
            CompoundTag c = new CompoundTag(); c.putLong("gold", n.gold); c.putInt("tax", n.tax); c.putInt("in", income(n.id)); c.putInt("every", Conf.main.pay_minutes); ListTag men = new ListTag(), asks = new ListTag(), store = new ListTag(), pacts = new ListTag();
            List<Map.Entry<String, Man>> all = new ArrayList<>(); for (var e : st.men.entrySet()) if (e.getValue().nation.equals(n.id)) all.add(e); all.sort((a, b) -> a.getValue().role != b.getValue().role ? b.getValue().role - a.getValue().role : b.getValue().xp - a.getValue().xp);
            for (var e : all.subList(0, Math.min(120, all.size()))) { CompoundTag q = new CompoundTag(); q.putString("id", e.getKey()); q.putString("n", e.getValue().name); q.putInt("r", e.getValue().role); q.putInt("l", Jobs.level(e.getValue().xp)); q.putBoolean("on", online(e.getKey()) != null); men.add(q); }
            if (m.role >= OFFICER) for (String a : n.asks) { Man q = st.men.get(a); if (q == null) continue; CompoundTag x = new CompoundTag(); x.putString("id", a); x.putString("n", q.name); x.putInt("l", Jobs.level(q.xp)); asks.add(x); }
            n.store.forEach((k, v) -> { CompoundTag q = new CompoundTag(); q.putString("i", k); q.putInt("n", v); store.add(q); });
            for (Nation o : st.nations.values()) if (o != n) { Pact x = st.pacts.get(key(o.id, n.id)); if (x == null) continue; CompoundTag q = new CompoundTag(); q.putString("id", o.id); q.putInt("s", x.state); q.putLong("in", Math.max(0, x.at - now())); q.putInt("o", x.offer); q.putBoolean("our", x.from.equals(n.id)); Politics.write(x, n.id, q); pacts.add(q); }
            c.put("men", men); c.put("asks", asks); c.put("store", store); c.put("pacts", pacts); Politics.write(n, p.getStringUUID(), c); Prison.write(n, p, c); t.put("in", c);
        }
        OsServer.tell(p, "mine", t);
    }

    /** From the pocket computers and the desks. */
    public static void hear(ServerPlayer p, String op, CompoundTag t) {
        if (server == null) return;
        switch (op) {
            case "open" -> { switch (t.getStringOr("w", "")) { case "front" -> map(p); case "market" -> Market.write(p); default -> { } } if (TOLD.add(p)) nations(p); mine(p); }
            case "found" -> { found(p, t); nations(p); mine(p); }
            case "war", "peace", "ally" -> { talk(p, t.getStringOr("id", ""), op); mine(p); }
            case "accept" -> { talk(p, t.getStringOr("id", ""), "yes"); mine(p); } case "refuse" -> { talk(p, t.getStringOr("id", ""), "no"); mine(p); }
            case "sell", "buy", "pay" -> { Market.hear(p, op, t); mine(p); }
            case "job" -> { Jobs.hear(p, t); mine(p); } case "side" -> Side.take(p, t);
            case "kit", "promo", "salute", "paint", "plain" -> { Donors.hear(p, op, t); mine(p); }
            case "trophies" -> Trophies.write(p); case "arena" -> Arena.hear(p, t);
            case "duty" -> Duty.hear(p, t.getStringOr("q", ""));
            default -> { if (!Politics.hear(p, op, t) && !Prison.hear(p, op, t)) citizens(p, op, t); mine(p); }
        }
    }

    // ------------------------------------------------------------------ names over the heads
    /** The tag of the country and the star of a supporter before the name, by the ordinary teams of the game, so that everybody sees them, in the chat too. */
    static void tags() { for (ServerPlayer p : players()) tag(p); var b = server.getScoreboard(); for (var t : List.copyOf(b.getPlayerTeams())) if (t.getName().startsWith("mf_") && t.getPlayers().isEmpty()) b.removePlayerTeam(t); }
    static void tag(ServerPlayer p) {
        var b = server.getScoreboard(); String me = p.getScoreboardName(); var had = b.getPlayersTeam(me); if (had != null && !had.getName().startsWith("mf_")) return;                                    // somebody else's teams are left alone
        Man m = man(p); Nation n = st.nations.get(m.nation); Conf.Tier k = m.plain ? null : Donors.tier(p); if (k != null && !k.perks.contains("tag") && !k.perks.contains("color")) k = null; String call = Conf.main.callsigns ? m.call : ""; if (!Conf.main.name_tags || n == null && k == null && call.isEmpty()) { if (had != null) b.removePlayerFromTeam(me); return; }
        String id = "mf_" + (n == null ? "" : n.id) + "_" + (k == null ? "" : k.id) + (call.isEmpty() ? "" : "_" + call); var t = b.getPlayerTeam(id); if (t == null) t = b.addPlayerTeam(id); var pre = net.minecraft.network.chat.Component.empty();
        if (n != null) pre.append(net.minecraft.network.chat.Component.literal("[" + n.tag + "] ").withColor(COLOURS[n.color])); if (k != null && k.perks.contains("tag")) pre.append(net.minecraft.network.chat.Component.literal(k.star + " ").withColor(k.rgb() & 0xFFFFFF)); if (!pre.equals(t.getPlayerPrefix())) t.setPlayerPrefix(pre); var suf = call.isEmpty() ? net.minecraft.network.chat.Component.empty() : net.minecraft.network.chat.Component.literal(" «" + call + "»").withColor(0xB8C4BE); if (!suf.equals(t.getPlayerSuffix())) t.setPlayerSuffix(suf);
        var c = k != null && k.perks.contains("color") ? near(k.rgb()) : net.minecraft.ChatFormatting.WHITE; if (t.getColor() != c) t.setColor(c); if (t.isAllowFriendlyFire() != Conf.main.friendly_fire) t.setAllowFriendlyFire(Conf.main.friendly_fire); if (had != t) b.addPlayerToTeam(me, t);
    }
    /** Names over heads know sixteen colours only. */
    private static net.minecraft.ChatFormatting near(int rgb) { net.minecraft.ChatFormatting best = net.minecraft.ChatFormatting.WHITE; double d = 1e9; for (var f : net.minecraft.ChatFormatting.values()) { Integer c = f.getColor(); if (c == null || c == 0 || c == 0xFFFFFF) continue; double r = (c >> 16 & 255) - (rgb >> 16 & 255), g = (c >> 8 & 255) - (rgb >> 8 & 255), b = (c & 255) - (rgb & 255), q = r * r + g * g + b * b; if (q < d) { d = q; best = f; } } return best; }

    // ------------------------------------------------------------------ between two games
    static Path dir() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_os"); }
    static void save() {
        if (server == null || !dirty) return; Path f = dir().resolve("war.json");
        try { Files.createDirectories(dir()); Path tmp = f.resolveSibling("war.tmp"); Files.write(tmp, GSON.toJson(st).getBytes(StandardCharsets.UTF_8)); if (Files.isRegularFile(f)) Files.copy(f, f.resolveSibling("war.bak"), StandardCopyOption.REPLACE_EXISTING); Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (IOException e) { System.err.println("[monolith_f35b] war: " + e); }
    }
    private static void load() {
        st = new State(); dirty = false; for (String n : new String[]{"war.json", "war.bak"}) { Path f = dir().resolve(n); if (!Files.isRegularFile(f)) continue; try { State s = GSON.fromJson(Files.readString(f), State.class); if (s != null) { st = s; return; } } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] " + n + ": " + e); } }
    }
    private War() { }
}
