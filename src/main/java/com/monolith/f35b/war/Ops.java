package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.WarlordEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.os.Words;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Operations: a squad, a plan on the map and a camp in the wild that is there for this one fight. RAID: blow up its store and get away. HEIST: drive off in the machine that stands
 * under its net and bring it home. HUNT: the man in the tent. HOLD: a hill of one's own, wave after wave. The camp is built when the squad comes near and taken away when all is over.
 */
public final class Ops {
    private Ops() { }
    public static final int RAID = 0, HEIST = 1, HUNT = 2, HOLD = 3, KINDS = 4;
    /** The squad comes together; it is on its way; it is there; the work is done and it gets away, or brings home what it took; over. */
    public static final int GATHER = 0, ROAD = 1, FIGHT = 2, OUT = 3, OVER = 4;
    public static final class Op {
        public int id, kind, grade, stage, turn, x, y, z, ox, oy, oz, fx, fz, need, have, deaths, money, xp, wave; public boolean won, rich, built; public long made, till, over;
        public String name = "", lead = "", prize = "", flag = "", target = "", chief = "", /** Whose chapter of the story it is. */ tale = ""; public int[] main = {}, side = {}; public Map<String, String> men = new LinkedHashMap<>(); public List<int[]> blocks = new ArrayList<>(), dump = new ArrayList<>();
        transient int fuse = -1, plant, next, cook = -1, alone, gone; transient String planter = ""; transient Entity thing; transient Set<UUID> foes = new HashSet<>(); transient Map<String, Long> away = new HashMap<>(); transient int from = -1;
    }
    private static final class Book { int form = 1, next = 1; List<Op> offers = new ArrayList<>(), going = new ArrayList<>(), litter = new ArrayList<>(); Map<String, Long> prize = new HashMap<>(); Map<String, int[]> day = new HashMap<>(); }
    private static Book book = new Book(); private static boolean dirty; private static MinecraftServer server; private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create(); private static final Random RND = new Random();
    public static final String TAG = "ml_op"; private static final int AT_ONCE = 4, MOST = 8, FAR = 110;
    private static final String[] NAMES = {"Гроза", "Рубеж", "Клинок", "Северный ветер", "Молот", "Буран", "Сапфир", "Гранит", "Вихрь", "Полынь", "Кречет", "Тайфун", "Заслон", "Полночь", "Искра", "Волчья тропа", "Сталь", "Чёрный лёд", "Горизонт", "Рысь"};
    private static final int[][] MONEY = {{1500, 3000, 5500}, {1200, 2400, 4000}, {1800, 3600, 6500}, {2000, 4000, 7500}}; private static final int[] GUARD = {7, 11, 15}, MINUTES = {18, 22, 26};
    private static final String[][] PRIZE = {{"btr4", "shakal", "tur"}, {"t90m", "m1a2", "leopard2a7", "merkava4", "m2a3"}, {"terminator", "t14", "kf51", "pantsir", "challenger3"}}, GUARDS = {{}, {"m2a3", "btr4"}, {"t90m", "leopard2a7", "m1a2"}};
    /** For the trials: how much faster its clocks run. */
    public static volatile int quick = 1;

    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_ops.json"); }
    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; book = new Book(); dirty = false; try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.going != null && b.litter != null && b.offers != null) book = b; } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_ops.json: " + e); } book.offers.clear(); book.litter.addAll(book.going); book.going.clear(); });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, f, g) -> save()); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null) tick(s.getTickCount()); });
        ServerLivingEntityEvents.AFTER_DEATH.register((who, src) -> { if (server == null) return; if (who instanceof ServerPlayer p) { Op o = of(p); if (o != null && o.stage > GATHER && o.stage < OVER) { o.deaths++; dirty = true; } } else for (Op o : book.going) if (o.kind == HUNT && (o.stage == FIGHT || o.stage == ROAD) && who.getStringUUID().equals(o.target)) struck(o, src.getEntity() instanceof ServerPlayer p ? p : null); });
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || !(p instanceof ServerPlayer q) || server == null) return InteractionResult.PASS; Op o = of(q); if (o == null || o.kind != RAID || o.stage != FIGHT || o.fuse >= 0) return InteractionResult.PASS; BlockPos b = hit.getBlockPos();
            for (int[] d : o.dump) if (d[0] == b.getX() && d[1] == b.getY() && d[2] == b.getZ()) { if (o.planter.isEmpty()) { o.planter = q.getStringUUID(); o.plant = 0; l.playSound(null, b, SoundEvents.ARMOR_EQUIP_CHAIN.value(), SoundSource.PLAYERS, 1f, 0.7f); } return InteractionResult.SUCCESS; } return InteractionResult.PASS;
        });
    }
    private static void save() { if (!dirty || server == null) return; try { Path f = file(), t = f.resolveSibling(f.getFileName() + ".new"); Files.writeString(t, GSON.toJson(book), StandardCharsets.UTF_8); Files.move(t, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_ops.json: " + e); } }

    // ------------------------------------------------------------------ who is in what
    private static ServerPlayer man(String id) { UUID u = OsServer.uuid(id); return u == null || server == null ? null : server.getPlayerList().getPlayer(u); }
    private static List<ServerPlayer> squad(Op o) { List<ServerPlayer> l = new ArrayList<>(); for (String id : o.men.keySet()) { ServerPlayer p = man(id); if (p != null) l.add(p); } return l; }
    public static Op of(ServerPlayer p) { for (Op o : book.going) if (o.stage < OVER && o.men.containsKey(p.getStringUUID())) return o; return null; }
    private static ServerLevel world() { return server.overworld(); }
    private static void say(Op o, String ru, String en) { for (ServerPlayer p : squad(o)) OsServer.note(p, ru, en); }
    private static void card(Op o, String ru, String en, String ru2, String en2, int colour) { for (ServerPlayer p : squad(o)) War.card(p, ru, en, ru2, en2, colour); }
    private static void chat(String s) { server.getPlayerList().broadcastSystemMessage(Component.literal(s).withColor(0x7FD6A8), false); }
    private static void way(Op o, int x, int y, int z, String ru, String en) { for (ServerPlayer p : squad(o)) { CompoundTag t = new CompoundTag(); t.putInt("x", x); t.putInt("y", y); t.putInt("z", z); t.putString("ru", ru); t.putString("en", en); OsServer.tell(p, "ops.way", t); } }
    private static double far(ServerPlayer p, double x, double z) { return p.level() == world() ? Math.hypot(p.getX() - x - 0.5, p.getZ() - z - 0.5) : 1e9; }
    private static boolean up(ServerPlayer p) { return p.isAlive() && !p.isSpectator(); }

    // ------------------------------------------------------------------ the board
    private static Op offer(int kind) { Op o = new Op(); o.id = book.next++; o.kind = kind; o.grade = 1 + RND.nextInt(3); String n; do n = NAMES[RND.nextInt(NAMES.length)]; while (used(n)); o.name = n; o.money = MONEY[kind][o.grade - 1]; o.xp = o.money / 12; if (kind == HEIST) o.prize = PRIZE[o.grade - 1][RND.nextInt(PRIZE[o.grade - 1].length)]; o.made = War.now(); return o; }
    private static boolean used(String n) { for (Op q : book.offers) if (q.name.equals(n)) return true; for (Op q : book.going) if (q.name.equals(n)) return true; return false; }
    private static void board() { long now = War.now(); book.offers.removeIf(o -> now - o.made > 40 * 60_000L); for (int k = 0; k < KINDS; k++) { int q = k; if (book.offers.stream().noneMatch(o -> o.kind == q)) { book.offers.add(offer(k)); dirty = true; } } book.offers.sort((a, b) -> a.kind - b.kind); }
    private static CompoundTag brief(Op o) { CompoundTag c = new CompoundTag(); c.putInt("id", o.id); c.putInt("kind", o.kind); c.putInt("grade", o.grade); c.putString("n", o.name); c.putInt("money", o.money); c.putInt("xp", o.xp); c.putString("prize", o.prize); c.putInt("guard", o.kind == HOLD ? 3 + o.grade : GUARD[o.grade - 1]); c.putInt("stage", o.stage); c.putInt("men", o.men.size()); c.putString("lead", o.men.getOrDefault(o.lead, "")); return c; }
    private static void list(ServerPlayer p) {
        board(); CompoundTag t = new CompoundTag(); ListTag a = new ListTag(), g = new ListTag(); for (Op o : book.offers) a.add(brief(o)); Op mine = of(p); for (Op o : book.going) if (o.stage < OVER && o != mine) g.add(brief(o)); t.put("offers", a); t.put("going", g); t.putInt("today", today(p.getStringUUID(), false)); t.putBoolean("keeps", keeps(p.getStringUUID()));
        if (mine != null) { CompoundTag c = brief(mine); boolean plan = true; c.putInt("x", mine.x); c.putInt("y", mine.y); c.putInt("z", mine.z); c.putInt("ox", mine.ox); c.putInt("oz", mine.oz); c.putInt("fx", mine.fx); c.putInt("fz", mine.fz); c.putIntArray("main", mine.main); c.putIntArray("side", mine.side); c.putInt("need", mine.need); c.putInt("have", mine.have); c.putLong("left", mine.till == 0 ? 0 : mine.till - War.now()); c.putInt("deaths", mine.deaths); c.putInt("lives", lives(mine)); c.putBoolean("boss", mine.lead.equals(p.getStringUUID())); c.putInt("wave", mine.wave); c.putInt("fuse", mine.fuse); c.putInt("from", mine.from); c.putBoolean("near", mine.built && plan);
            ListTag m = new ListTag(); for (var e : mine.men.entrySet()) { CompoundTag q = new CompoundTag(); ServerPlayer s = man(e.getKey()); q.putString("n", e.getValue()); q.putBoolean("on", s != null); q.putBoolean("lead", e.getKey().equals(mine.lead)); if (s != null) { q.putInt("x", s.getBlockX()); q.putInt("z", s.getBlockZ()); q.putFloat("r", s.getYRot()); q.putBoolean("up", up(s)); q.putFloat("hp", s.getHealth() / Math.max(1, s.getMaxHealth())); } m.add(q); } c.put("squad", m); t.put("mine", c); }
        OsServer.tell(p, "ops", t);
    }
    private static int lives(Op o) { return 3 + 2 * o.men.size(); }
    private static void all() { for (ServerPlayer p : server.getPlayerList().getPlayers()) if (of(p) != null) list(p); }
    private static int today(String id, boolean one) { long d = War.now() / 86_400_000L; int[] q = book.day.get(id); if (q == null || q.length < 2 || q[0] != (int) d) q = new int[]{(int) d, 0}; if (one) { q[1]++; book.day.put(id, q); dirty = true; } return q[1]; }
    private static boolean keeps(String id) { return War.now() - book.prize.getOrDefault(id, 0L) > 20 * 3_600_000L; }

    public static void hear(ServerPlayer p, CompoundTag t) {
        if (server == null) return; int id = t.getIntOr("id", 0); Op mine = of(p);
        switch (t.getStringOr("op", "")) {
            case "take" -> { board(); Op o = null; for (Op q : book.offers) if (q.id == id) o = q; if (o == null) { OsServer.note(p, "Эту операцию уже взяли", "Somebody has taken it already"); } else if (mine != null) OsServer.note(p, "Ты уже в отряде", "You are in a squad already"); else if (p.level() != world() || Arena.here(p.level())) OsServer.note(p, "Только в обычном мире", "In the overworld only"); else if (book.going.stream().filter(q -> q.stage < OVER).count() >= AT_ONCE) OsServer.note(p, "Сейчас идут " + AT_ONCE + " операции, вступи в чужую или подожди", AT_ONCE + " operations are under way, join one or wait"); else take(p, o); }
            case "join" -> { Op o = null; for (Op q : book.going) if (q.id == id && q.stage < OUT) o = q; if (o == null || mine != null) { OsServer.note(p, mine != null ? "Ты уже в отряде" : "Туда уже не вступить", mine != null ? "You are in a squad already" : "Too late to join"); } else if (o.men.size() >= MOST) OsServer.note(p, "Отряд полон", "The squad is full"); else { o.men.put(p.getStringUUID(), p.getGameProfile().name()); dirty = true; say(o, p.getGameProfile().name() + " в отряде", p.getGameProfile().name() + " has joined"); if (o.stage > GATHER) lead(o); } }
            case "leave" -> { if (mine != null) leave(mine, p.getStringUUID()); }
            case "go" -> { if (mine != null && mine.stage == GATHER && mine.lead.equals(p.getStringUUID())) go(mine); }
            case "stop" -> { if (mine != null && mine.lead.equals(p.getStringUUID())) lose(mine, "командир отменил операцию", "called off by its leader"); }
            default -> { }
        }
        list(p); all();
    }
    private static void leave(Op o, String id) { String n = o.men.remove(id); dirty = true; if (o.men.isEmpty()) { lose(o, "отряд разошёлся", "the squad is gone"); return; } if (o.lead.equals(id)) { o.lead = o.men.keySet().iterator().next(); say(o, "Командир теперь " + o.men.get(o.lead), o.men.get(o.lead) + " leads now"); } else say(o, n + " покинул отряд", n + " has left"); }
    private static void take(ServerPlayer p, Op o) {
        if (!plan(o, p.getX(), p.getZ())) { OsServer.note(p, "Рядом нет подходящего места. Отойди подальше от воды и городов", "No fit place near here. Go away from water and towns"); return; }
        book.offers.remove(o); o.made = War.now(); o.lead = p.getStringUUID(); o.men.put(o.lead, p.getGameProfile().name()); o.rich = today(o.lead, false) < 4; o.stage = GATHER; book.going.add(o); dirty = true; chat("Операция «" + o.name + "»: " + p.getGameProfile().name() + " собирает отряд. КПК, «Операции»");
    }
    /** A chapter of the story: a camp of its own, and he is on his way to it at once. Others can join him. */
    static boolean story(ServerPlayer p, int kind, int grade, String name, String arg) {
        Op o = offer(kind); o.grade = grade; o.money = MONEY[kind][grade - 1]; o.xp = o.money / 12; o.name = name; o.tale = p.getStringUUID(); if (kind == HEIST && !arg.isEmpty()) o.prize = arg; if (kind == HUNT) o.chief = arg; if (!plan(o, p.getX(), p.getZ())) return false;
        o.made = War.now(); o.lead = o.tale; o.men.put(o.lead, p.getGameProfile().name()); o.rich = true; book.going.add(o); go(o); list(p); return true;
    }
    static void quit(ServerPlayer p) { Op o = of(p); if (o == null) return; if (o.tale.equals(p.getStringUUID())) lose(o, "глава отложена", "the chapter is put off"); else leave(o, p.getStringUUID()); list(p); }
    private static void go(Op o) { o.stage = ROAD; o.till = War.now() + MINUTES[o.grade - 1] * 60_000L; dirty = true; card(o, "ОПЕРАЦИЯ «" + o.name.toUpperCase(java.util.Locale.ROOT) + "»", "OPERATION " + o.name.toUpperCase(java.util.Locale.ROOT), "На дорогу и работу " + MINUTES[o.grade - 1] + " минут", MINUTES[o.grade - 1] + " minutes for all of it", 0x7FD6A8); lead(o); }
    private static void lead(Op o) { if (o.stage == OUT && o.kind == HEIST) way(o, o.ox, o.oy, o.oz, "Сдать технику", "Hand it over"); else if (o.stage == OUT) way(o, o.ox, o.oy, o.oz, "Отход", "Way out"); else way(o, o.x, o.y, o.z, "Операция «" + o.name + "»", "Operation " + o.name); }

    // ------------------------------------------------------------------ the plan
    /** Dry, nearly level land as the world is made, away from towns and the edge of the map. */
    private static boolean level(ServerLevel l, int x, int z, int r) {
        int half = Boss.half(l); if (half > 0 && Math.max(Math.abs(x), Math.abs(z)) > half - 200 || Boss.built(x, z) || !Boss.open(l, x, z)) return false; int a = 1 << 20, b = -a; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) { int[] h = Boss.floors(l, x + i * r, z + j * r); if (h[0] != h[1]) return false; a = Math.min(a, h[0]); b = Math.max(b, h[0]); } return b - a <= 6;
    }
    static int[] find(ServerLevel l, double cx, double cz, double near, double far, double way, double wide, int r, int tries) { for (int i = 0; i < tries; i++) { double a = way + (RND.nextDouble() - 0.5) * wide, d = near + RND.nextDouble() * (far - near); int x = (int) Math.round(cx + Math.cos(a) * d), z = (int) Math.round(cz + Math.sin(a) * d); if (level(l, x, z, r)) return new int[]{x, z}; } return null; }
    /** The same, and when there is nothing near, further and further out: nobody is sent away because he stands by the sea. */
    static int[] wide(ServerLevel l, double cx, double cz, double near, double far, int r) { for (int k = 0; k < 6; k++) { int[] at = find(l, cx, cz, near + k * 170, far + k * 260, 0, Math.PI * 2, r, k == 0 ? 60 : 70); if (at != null) return at; } return null; }
    private static boolean plan(Op o, double px, double pz) {
        ServerLevel l = world(); double near = 230 + 90 * o.grade; int[] at = wide(l, px, pz, near, near + 190, 16); if (at == null) return false; o.x = at[0]; o.z = at[1]; o.y = Boss.height(l, o.x, o.z); o.fx = (int) px; o.fz = (int) pz;
        double back = Math.atan2(pz - o.z, px - o.x); int[] out = find(l, o.x, o.z, 210, 330, back + (RND.nextBoolean() ? 0.9 : -0.9), 1.1, 7, 40); if (out == null) out = new int[]{(int) (o.x + Math.cos(back) * 230), (int) (o.z + Math.sin(back) * 230)}; o.ox = out[0]; o.oz = out[1]; o.oy = Boss.height(l, o.ox, o.oz);
        double dx = px - o.x, dz = pz - o.z; o.turn = Math.abs(dz) >= Math.abs(dx) ? dz >= 0 ? 0 : 2 : dx >= 0 ? 1 : 3; int[] gate = at(o, 0, 19), hole = at(o, -19, 0);
        o.main = new int[]{o.fx, o.fz, (int) (o.fx * 0.45 + gate[0] * 0.55 + dz * 0.05), (int) (o.fz * 0.45 + gate[1] * 0.55 - dx * 0.05), gate[0], gate[1]}; int[] far = at(o, -95, 40); o.side = new int[]{o.fx, o.fz, (int) (o.fx * 0.5 + far[0] * 0.5), (int) (o.fz * 0.5 + far[1] * 0.5), far[0], far[1], at(o, -70, 4)[0], at(o, -70, 4)[1], hole[0], hole[1]}; return true;
    }
    /** From right of and behind the flag to the world; the gate is behind it, toward where the squad comes from. */
    private static int[] at(Op o, int u, int v) { return switch (o.turn) { case 0 -> new int[]{o.x + u, o.z + v}; case 1 -> new int[]{o.x + v, o.z - u}; case 2 -> new int[]{o.x - u, o.z - v}; default -> new int[]{o.x - v, o.z + u}; }; }
    private static float yaw(Op o) { return switch (o.turn) { case 0 -> 0; case 1 -> -90; case 2 -> 180; default -> 90; }; }
    private static Direction gate(Op o) { return switch (o.turn) { case 0 -> Direction.SOUTH; case 1 -> Direction.EAST; case 2 -> Direction.NORTH; default -> Direction.WEST; }; }

    // ------------------------------------------------------------------ the camp
    private static int top(ServerLevel l, int[] q) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q[0], q[1]); }
    private static BlockState of(String id) { Block b = Army.BLOCKS.get(id); return b == null ? Blocks.SANDSTONE.defaultBlockState() : b.defaultBlockState(); }
    private static BlockState of(String id, Direction d) { BlockState s = of(id); return s.hasProperty(Army.FACING) ? s.setValue(Army.FACING, d) : s; }
    private static BlockPos set(ServerLevel l, Op o, int u, int v, int y, BlockState s) {
        int[] q = at(o, u, v); BlockPos p = new BlockPos(q[0], y, q[1]); BlockState was = l.getBlockState(p); if (!was.canBeReplaced() || !was.getFluidState().isEmpty()) return null; l.setBlock(p, s, 3); o.blocks.add(new int[]{p.getX(), p.getY(), p.getZ(), Block.getId(l.getBlockState(p))}); return p;
    }
    private static void on(ServerLevel l, Op o, int u, int v, int high, BlockState s) { int y = top(l, at(o, u, v)); for (int i = 0; i < high; i++) set(l, o, u, v, y + i, s); }
    /** Whether all the land of the camp is there. */
    private static boolean there(ServerLevel l, Op o) { for (int a = -24; a <= 24; a += 8) for (int b = -24; b <= 24; b += 8) if (!l.hasChunk(o.x + a >> 4, o.z + b >> 4)) return false; return true; }
    private static final Set<Block> WILD = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.SAND, Blocks.RED_SAND, Blocks.GRAVEL, Blocks.STONE, Blocks.SNOW_BLOCK, Blocks.SNOW, Blocks.TERRACOTTA, Blocks.MUD, Blocks.MOSS_BLOCK, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE, Blocks.SANDSTONE, Blocks.ROOTED_DIRT, Blocks.CLAY, Blocks.PACKED_ICE, Blocks.CALCITE, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.POWDER_SNOW, Blocks.OAK_LOG, Blocks.SPRUCE_LOG, Blocks.BIRCH_LOG, Blocks.ACACIA_LOG, Blocks.DARK_OAK_LOG, Blocks.JUNGLE_LOG);
    /** Somebody has built there since the world was made. */
    private static boolean lived(ServerLevel l, Op o) { int n = 0; for (int u = -18; u <= 18; u += 2) for (int v = -18; v <= 18; v += 2) { int[] q = at(o, u, v); BlockPos p = new BlockPos(q[0], top(l, q) - 1, q[1]); BlockState s = l.getBlockState(p); if (!WILD.contains(s.getBlock()) && s.getFluidState().isEmpty()) n++; } return n > 12; }

    private static void build(ServerLevel l, Op o) {
        o.built = true; o.y = top(l, new int[]{o.x, o.z}); Direction g = gate(o); boolean hold = o.kind == HOLD; dirty = true;
        if (hold) { hill(l, o, g); return; }
        // the ring: earth-filled baskets at the corners and the gates, wire between them
        for (int i = -15; i <= 15; i++) for (int s = 0; s < 4; s++) {
            int k = Math.abs(i); int[] q = s == 0 ? new int[]{i, 15} : s == 1 ? new int[]{i, -15} : s == 2 ? new int[]{-15, i} : new int[]{15, i}; boolean open = s == 0 ? k <= 3 : s == 2 && k <= 1; if (open) continue; if (s >= 2 && k == 15) continue;
            if (k >= 12 || s == 0 && k <= 5 || s == 2 && k <= 3) on(l, o, q[0], q[1], 2, of("hesco")); else on(l, o, q[0], q[1], 1, of("barbed_coil", s < 2 ? g : g.getClockWise()));
        }
        for (int i : new int[]{5, 7, 9, 11}) { on(l, o, i, 18, 1, of("dragon_teeth")); on(l, o, -i, 18, 1, of("dragon_teeth")); } for (int i : new int[]{-9, -5, 6, 10}) { on(l, o, 18, i, 1, of("hedgehog")); on(l, o, i, -18, 1, of("hedgehog")); }
        for (int s = -1; s <= 1; s += 2) { for (int k = 0; k < 3; k++) on(l, o, s * (6 + k), 11, 1, of("sandbags_olive")); on(l, o, s * 6, 12, 1, of("sandbags_olive")); on(l, o, s * 9, 12, 1, of("sandbags_olive")); }
        tent(l, o, -12, -12, 8, 6); shed(l, o, g); store(l, o);
        for (int[] q : new int[][]{{-4, 12}, {4, 12}, {-12, 4}, {12, -12}, {0, -8}}) { int y = top(l, at(o, q[0], q[1])); for (int i = 0; i < 3; i++) set(l, o, q[0], q[1], y + i, Blocks.SPRUCE_FENCE.defaultBlockState()); set(l, o, q[0], q[1], y + 3, Blocks.LANTERN.defaultBlockState()); }
        on(l, o, -6, 5, 1, Blocks.CAMPFIRE.defaultBlockState()); for (int[] q : new int[][]{{-8, 5}, {-6, 7}, {-4, 5}}) on(l, o, q[0], q[1], 1, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, q[1] == 5 ? g.getAxis() : g.getClockWise().getAxis())); on(l, o, 0, -11, 1, of("generator", g)); for (int i = 0; i < 3; i++) on(l, o, 1 + i, -11, 1, of(i == 1 ? "drum_rust" : "drum_olive"));
        GarrisonEntity f = GarrisonEntity.camp(l, new BlockPos(o.x, o.y, o.z), yaw(o), GUARD[o.grade - 1], 18, o.kind != HEIST, o.grade == 1 ? "easy" : o.grade == 2 ? "normal" : "hard"); if (f != null) { f.addTag(TAG); o.flag = f.getStringUUID(); }
        if (o.kind != HEIST && GUARDS[o.grade - 1].length > 0) { String[] c = GUARDS[o.grade - 1]; Entity e = machine(l, o, c[RND.nextInt(c.length)], 9, -5); if (e != null) { e.addTag(TAG); o.thing = e; } }
        if (o.kind == HEIST) { Entity e = machine(l, o, o.prize, 9, -5); if (e != null) { e.addTag(TAG); o.thing = e; o.target = e.getStringUUID(); } }
        if (o.kind == HUNT && f != null) { int[] q = at(o, -8, -9); SoldierEntity s = f.chief(l, new BlockPos(q[0], tent, q[1]), o.chief.isEmpty() ? o.chief = CHIEFS[RND.nextInt(CHIEFS.length)] : o.chief, o.grade); if (s != null) o.target = s.getStringUUID(); }
        count(l, o); o.need = o.have;
    }
    private static final String[] CHIEFS = {"Полковник Крюк", "Майор Штиль", "Комбат Сокол", "Полковник Мрак", "Майор Рубин", "Комбат Гранит"};
    private static int tent;
    private static void tent(ServerLevel l, Op o, int u0, int v0, int w, int d) {
        int y = l.getMinY(); for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) y = Math.max(y, top(l, at(o, u0 + u, v0 + v))); tent = y; BlockState c = of("canvas_olive"); int door = w / 2;
        for (int u = 0; u < w; u++) for (int v = 0; v < d; v++) {
            boolean edge = u == 0 || v == 0 || u == w - 1 || v == d - 1; int low = top(l, at(o, u0 + u, v0 + v)); for (int k = low; k < y; k++) set(l, o, u0 + u, v0 + v, k, edge ? c : of("duckboard")); if (edge && !(v == d - 1 && (u == door || u == door - 1))) for (int k = 0; k < 2; k++) set(l, o, u0 + u, v0 + v, y + k, c);
            set(l, o, u0 + u, v0 + v, y + 2 + Math.min(v, d - 1 - v), v == 0 || v == d - 1 ? of("canvas_olive_slab") : c); if (!edge && Math.min(v, d - 1 - v) >= 2 && (u == 1 || u == w - 2)) set(l, o, u0 + u, v0 + v, y + 3, c);
        }
        Direction g = gate(o); BlockPos t = set(l, o, u0 + 2, v0 + 1, y, of("map_table", g)); set(l, o, u0 + 1, v0 + 1, y, of("laptop", g)); set(l, o, u0 + w - 2, v0 + 1, y, of("radar_station", g)); set(l, o, u0 + w - 2, v0 + d - 2, y, of("med_crate", g)); BlockPos b = set(l, o, u0 + 1, v0 + d - 2, y, of("ammo_crate", g)); set(l, o, u0 + door, v0 + 2, y + 3, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true)); if (o.rich) { goods(l, b); }
    }
    private static void goods(ServerLevel l, BlockPos b) { if (b != null && l.getBlockEntity(b) instanceof RandomizableContainerBlockEntity c) c.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, MonolithF35B.id("chests/rounds")), RND.nextLong()); }
    /** Four posts and a net over the machine. */
    private static void shed(ServerLevel l, Op o, Direction g) {
        int y = l.getMinY(); for (int u = 5; u <= 13; u += 4) for (int v = -11; v <= 1; v += 4) y = Math.max(y, top(l, at(o, u, v))); y += 5;
        for (int u : new int[]{5, 13}) for (int v : new int[]{-11, 1}) for (int k = top(l, at(o, u, v)); k < y; k++) set(l, o, u, v, k, Blocks.SPRUCE_FENCE.defaultBlockState()); for (int u = 5; u <= 13; u++) for (int v = -11; v <= 1; v++) if ((u * 7 + v * 13 & 15) != 3) set(l, o, u, v, y, of("camo_net_forest"));
    }
    /** What is to be blown up: crates in stacks, red drums beside them. */
    private static void store(ServerLevel l, Op o) {
        int h = o.kind == RAID ? 2 : 1; Direction g = gate(o); for (int u = 7; u <= (o.kind == RAID ? 11 : 8); u++) for (int v = 5; v <= 7; v++) { int y = top(l, at(o, u, v)); for (int k = 0; k < h - ((u * 5 + v) % 4 == 0 && h > 1 ? 1 : 0); k++) { BlockPos p = set(l, o, u, v, y + k, of((u + v) % 3 == 0 ? "shell_rack" : "ammo_crate", g)); if (p != null && o.kind == RAID) o.dump.add(new int[]{p.getX(), p.getY(), p.getZ()}); } }
        for (int[] q : new int[][]{{6, 9}, {7, 9}, {12, 8}}) on(l, o, q[0], q[1], 1, of("drum_red"));
    }
    /** The hill the squad holds: a ring of sandbags, crates and a mast with a lamp. */
    private static void hill(ServerLevel l, Op o, Direction g) {
        for (int i = -6; i <= 6; i++) for (int s = 0; s < 4; s++) { if (Math.abs(i) <= 1) continue; int[] q = s == 0 ? new int[]{i, 6} : s == 1 ? new int[]{i, -6} : s == 2 ? new int[]{-6, i} : new int[]{6, i}; if (s >= 2 && Math.abs(i) == 6) continue; on(l, o, q[0], q[1], Math.abs(i) >= 5 ? 2 : 1, of("sandbags_olive")); }
        for (int i : new int[]{-10, -6, 6, 10}) { on(l, o, i, 12, 1, of("hedgehog")); on(l, o, i, -12, 1, of("hedgehog")); on(l, o, 12, i, 1, of("hedgehog")); on(l, o, -12, i, 1, of("hedgehog")); } int y = top(l, new int[]{o.x, o.z}); for (int i = 0; i < 8; i++) set(l, o, 0, 0, y + i, Blocks.SPRUCE_FENCE.defaultBlockState()); set(l, o, 0, 0, y + 8, Blocks.LANTERN.defaultBlockState());
        for (int k = 0; k < 2; k++) { int y2 = top(l, at(o, 3 + k, 3)); BlockPos b = set(l, o, 3 + k, 3, y2, of("ammo_crate", g)); if (o.rich) goods(l, b); } on(l, o, -3, 3, 1, of("med_crate", g)); on(l, o, -3, -3, 1, of("map_table", g)); shield(l, o);
    }
    private static void shield(ServerLevel l, Op o) { for (int s = -1; s <= 1; s += 2) for (int k = -1; k <= 1; k++) on(l, o, s * 3 + k, 0, 1, of("jersey_barrier", Direction.NORTH)); }
    private static Entity machine(ServerLevel l, Op o, String id, int u, int v) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(l, EntitySpawnReason.TRIGGERED)).orElse(null); if (!(e instanceof Heavy h)) return null; int y = l.getMinY(); for (int a = -2; a <= 2; a += 2) for (int b = -4; b <= 4; b += 2) y = Math.max(y, l.getHeight(Heightmap.Types.WORLD_SURFACE, at(o, u + a, v + b)[0], at(o, u + a, v + b)[1])); int ground = l.getMinY(); for (int a = -2; a <= 2; a += 2) for (int b = -4; b <= 4; b += 2) { int[] q = at(o, u + a, v + b); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(q[0], y, q[1]); while (p.getY() > l.getMinY() && (l.getBlockState(p).canBeReplaced() || l.getBlockState(p).getCollisionShape(l, p).isEmpty())) p.move(0, -1, 0); ground = Math.max(ground, p.getY() + 1); }
        int[] q = at(o, u, v); double at = ground + Breakup.height(e) + 0.1; float yaw = yaw(o); e.setPos(q[0] + 0.5, at, q[1] + 0.5); e.setYRot(yaw); h.rigid().pos = new V3(q[0] + 0.5, at, q[1] + 0.5); h.rigid().q = Quat.fromYawPitchRoll(yaw, 0, 0); h.rigid().vel = V3.ZERO; l.addFreshEntity(e); return e;
    }

    // ------------------------------------------------------------------ the course of it
    private static void tick(int tick) {
        for (Op o : new ArrayList<>(book.going)) { if (o.stage == FIGHT && o.kind == RAID) charge(o); if (o.cook >= 0) cook(o); }
        if (tick % 20 != 7) return; for (Op o : new ArrayList<>(book.going)) second(o); if (!book.litter.isEmpty()) for (Op o : new ArrayList<>(book.litter)) if (there(world(), o)) { sweep(world(), o); book.litter.remove(o); dirty = true; } if (!book.going.isEmpty() && tick % 40 == 7) all();
    }
    private static void second(Op o) {
        long now = War.now(); ServerLevel l = world(); if (o.stage == OVER) { boolean near = false; for (ServerPlayer p : l.players()) if (far(p, o.x, o.z) < 70) near = true; if (now - o.over > (near ? 5 * 60_000L : 60_000L) / quick) { if (!o.built || there(l, o)) { if (o.built) sweep(l, o); } else book.litter.add(o); book.going.remove(o); dirty = true; } return; }
        for (String id : new ArrayList<>(o.men.keySet())) if (man(id) != null) o.away.remove(id); else if (now - o.away.computeIfAbsent(id, k -> now) > 3 * 60_000L) { o.away.remove(id); leave(o, id); if (o.stage == OVER) return; }
        if (o.stage == GATHER) { if (now - o.made > 15 * 60_000L) lose(o, "отряд не выступил", "the squad never set out"); return; } if (now > o.till) { lose(o, "время вышло", "out of time"); return; } if (o.deaths >= lives(o)) { lose(o, "слишком большие потери", "too many losses"); return; }
        List<ServerPlayer> men = squad(o); double near = 1e9; for (ServerPlayer p : men) if (up(p)) near = Math.min(near, far(p, o.x, o.z));
        // what they came for can be done from afar as well, with a rifle, a shell or a missile, before anybody has set foot in the camp
        if ((o.stage == ROAD || o.stage == FIGHT) && o.built && done(l, o)) { struck(o, null); return; }
        if (o.stage == ROAD) {
            if (!o.built && near < 165 && there(l, o)) { for (int i = 0; i < 3 && lived(l, o); i++) { int[] q = find(l, o.x, o.z, 60, 150, 0, Math.PI * 2, 16, 24); if (q == null) break; int dx = q[0] - o.x, dz = q[1] - o.z; o.x = q[0]; o.z = q[1]; o.y = Boss.height(l, o.x, o.z); for (int[] w : new int[][]{o.main, o.side}) { w[w.length - 2] += dx; w[w.length - 1] += dz; } say(o, "Разведка: лагерь сместился, план обновлён", "Scouts: the camp has moved, the plan is changed"); lead(o); if (!there(l, o)) return; } build(l, o); }
            if (o.built && near < 75) { o.stage = FIGHT; dirty = true; if (o.kind == HOLD) { o.next = 25; card(o, "ДЕРЖАТЬ ВЫСОТУ", "HOLD THE HILL", waves(o) + " волн. Не уходи дальше 30 метров от мачты", waves(o) + " waves. Stay within 30 metres of the mast", 0xF0B04A); } else card(o, o.kind == RAID ? "СКЛАД ВПЕРЕДИ" : o.kind == HEIST ? "ТЕХНИКА ПОД СЕТЬЮ" : "ЦЕЛЬ В ПАЛАТКЕ", o.kind == RAID ? "THE STORE IS AHEAD" : o.kind == HEIST ? "THE MACHINE IS UNDER THE NET" : "THE TARGET IS IN THE TENT", task(o, true), task(o, false), 0xF0B04A); }
            return;
        }
        if (!o.built) return; if (o.kind != HOLD && there(l, o)) count(l, o);
        if (o.stage == FIGHT) switch (o.kind) {
            case RAID -> { if (o.fuse < 0 && there(l, o)) { int left = 0; for (int[] d : o.dump) if (!l.getBlockState(new BlockPos(d[0], d[1], d[2])).isAir()) left++; if (left * 3 < o.dump.size()) { o.cook = 0; struck(o, null); } } }
            case HEIST -> { Entity e = thing(l, o); if (e != null && e.isRemoved() && e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) { lose(o, "техника уничтожена", "the machine is destroyed"); return; } if (e != null && e.getControllingPassenger() instanceof ServerPlayer p && o.men.containsKey(p.getStringUUID())) struck(o, p); }
            case HUNT -> { }
            default -> hold(l, o, men);
        }
        else if (o.stage == OUT) {
            if (o.kind == HEIST) { Entity e = thing(l, o); if (e == null) return; if (e.isRemoved() && e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) { lose(o, "техника уничтожена", "the machine is destroyed"); return; } if (Math.hypot(e.getX() - o.ox, e.getZ() - o.oz) < 20 && e instanceof Heavy h && h.rigid().vel.len() < 4) win(o, e.getControllingPassenger() instanceof ServerPlayer p ? p : null, e); }
            else { boolean out = !men.isEmpty(), some = false; for (ServerPlayer p : men) if (up(p)) { some = true; if (far(p, o.x, o.z) < FAR) out = false; } if (some && (out || now - o.over > 150_000L / quick)) win(o, null, null); }
        }
    }
    /** The man of the hunt is dead, or the store is in ruins, whoever has done it and from wherever. */
    private static boolean done(ServerLevel l, Op o) {
        if (o.fuse >= 0 || o.cook >= 0 || !there(l, o) || !l.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(new BlockPos(o.x, o.y, o.z)))) { o.gone = 0; return false; }
        if (o.kind == HUNT && !o.target.isEmpty()) { UUID u = OsServer.uuid(o.target); Entity e = u == null ? null : l.getEntity(u); if (e != null && e.isAlive()) { o.gone = 0; return false; } return ++o.gone >= 5; }
        if (o.kind == RAID && !o.dump.isEmpty()) { int left = 0; for (int[] d : o.dump) if (!l.getBlockState(new BlockPos(d[0], d[1], d[2])).isAir()) left++; if (left * 3 >= o.dump.size()) { o.gone = 0; return false; } if (++o.gone < 2) return false; o.cook = 0; return true; } return false;
    }
    /** The man in the tent is taken alive: half as much again for him. */
    static void alive(SoldierEntity s, ServerPlayer by) { if (server != null) for (Op o : book.going) if (o.kind == HUNT && (o.stage == FIGHT || o.stage == ROAD) && s.getStringUUID().equals(o.target)) { o.money += o.money / 2; War.card(by, "ВЗЯТ ЖИВЫМ", "TAKEN ALIVE", "Награда отряда в полтора раза больше", "The squad earns half as much again", 0x4CD08C); struck(o, by); return; } }
    static String task(Op o, boolean ru) { return switch (o.kind) { case RAID -> ru ? "Нажми на ящики склада и держись рядом: заряд ставится три секунды" : "Click the crates of the store and stay: the charge takes three seconds"; case HEIST -> ru ? "Сядь за управление и уходи по отметке" : "Take the controls and follow the mark"; case HUNT -> ru ? o.chief + ". Сними его и уходи" : "Take him out and get away"; default -> ""; }; }
    private static Entity thing(ServerLevel l, Op o) { if (o.thing == null || o.thing.isRemoved()) { UUID u = OsServer.uuid(o.target); Entity e = u == null ? null : l.getEntity(u); if (e != null) o.thing = e; } return o.thing; }
    private static void count(ServerLevel l, Op o) { UUID f = OsServer.uuid(o.flag); if (f == null) return; o.have = l.getEntitiesOfClass(SoldierEntity.class, box(o, 90), s -> s.isAlive() && f.equals(s.home) && !s.getStringUUID().equals(o.target)).size(); }
    private static AABB box(Op o, double r) { return new AABB(o.x - r, o.y - 40, o.z - r, o.x + r, o.y + 60, o.z + r); }
    /** What the squad came for is done; now it gets away. */
    private static void struck(Op o, ServerPlayer by) {
        o.stage = OUT; o.over = War.now(); dirty = true; String who = by == null ? "" : by.getGameProfile().name() + ": "; if (o.kind == HEIST) card(o, "УГНАЛИ!", "IT IS OURS!", who + "веди на отметку, " + Words.name("entity.monolith_f35b." + o.prize, true), who + "bring it to the mark", 0x4CD08C); else card(o, o.kind == RAID ? "СКЛАД УНИЧТОЖЕН" : "ЦЕЛЬ СНЯТА", o.kind == RAID ? "THE STORE IS GONE" : "THE TARGET IS DOWN", "Уходите дальше " + FAR + " метров", "Get more than " + FAR + " metres away", 0x4CD08C); lead(o);
    }

    // ------------------------------------------------------------------ the charge
    private static void charge(Op o) {
        ServerLevel l = world(); if (o.dump.isEmpty()) return; int[] m = o.dump.get(o.dump.size() / 2); double x = m[0] + 0.5, y = m[1] + 0.8, z = m[2] + 0.5;
        if (o.fuse < 0) {
            if (o.planter.isEmpty()) return; ServerPlayer p = man(o.planter); if (p == null || !up(p) || p.distanceToSqr(x, y, z) > 36 || p.isPassenger()) { if (p != null) OsServer.note(p, "Заряд не заложен: держись у ящиков", "The charge is not set: stay by the crates"); o.planter = ""; return; } o.plant++;
            if (o.plant % 10 == 1) { l.playSound(null, p.blockPosition(), SoundEvents.TRIPWIRE_CLICK_ON, SoundSource.PLAYERS, 0.8f, 1.4f); p.swing(InteractionHand.MAIN_HAND, true); } if (o.plant % 4 == 0) { int k = o.plant * 10 / 60; p.displayClientMessage(Component.literal("Закладываю заряд  " + "■".repeat(k) + "□".repeat(10 - k)).withColor(0xF0B04A), true); }
            if (o.plant >= 60) { o.fuse = 240; o.planter = ""; card(o, "ЗАРЯД СТОИТ", "THE CHARGE IS SET", "12 секунд. Назад!", "12 seconds. Get back!", 0xE8605A); l.playSound(null, BlockPos.containing(x, y, z), SoundEvents.TRIPWIRE_ATTACH, SoundSource.BLOCKS, 1.5f, 0.8f); } return;
        }
        if (o.fuse % (o.fuse > 80 ? 20 : o.fuse > 30 ? 8 : 4) == 0) l.playSound(null, BlockPos.containing(x, y, z), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 2f, o.fuse > 80 ? 1.4f : 1.8f);
        if (--o.fuse < 0) { o.fuse = -1; o.cook = 0; struck(o, null); }
    }
    /** The store goes up, one blast after the other. */
    private static void cook(Op o) {
        ServerLevel l = world(); int[] when = {0, 9, 16, 24, 35, 49}; int k = -1; for (int i = 0; i < when.length; i++) if (when[i] == o.cook) k = i; if (o.cook++ > 60) { o.cook = -1; return; } if (k < 0 || o.dump.isEmpty()) return; int n = o.dump.size(); int[] d = o.dump.get(k * (n - 1) / Math.max(1, when.length - 1)); double x = d[0] + 0.5, y = d[1] + 0.6, z = d[2] + 0.5;
        for (int[] q : o.dump) if (k == 0 || Math.abs(q[0] - d[0]) + Math.abs(q[2] - d[2]) < 5) { BlockPos p = new BlockPos(q[0], q[1], q[2]); if (!l.getBlockState(p).isAir() && Army.BLOCKS.containsValue(l.getBlockState(p).getBlock())) { l.removeBlockEntity(p); l.setBlock(p, Blocks.AIR.defaultBlockState(), 2); } }
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(x, y, z) < 700 * 700) ServerPlayNetworking.send(p, new ModNetwork.Blast(x + (k % 3 - 1) * 1.6, y + 0.4 * k, z + (k % 2) * 1.5, k == 0 ? 3 : 4)); l.explode(null, x, y, z, k == 0 ? 6f : 3.5f, false, Level.ExplosionInteraction.NONE);
    }

    // ------------------------------------------------------------------ the hill
    static int waves(Op o) { return 3 + o.grade; }
    private static final String[] RU = {"с востока", "с юго-востока", "с юга", "с юго-запада", "с запада", "с северо-запада", "с севера", "с северо-востока"}, EN = {"from the east", "from the south-east", "from the south", "from the south-west", "from the west", "from the north-west", "from the north", "from the north-east"};
    private static void hold(ServerLevel l, Op o, List<ServerPlayer> men) {
        int in = 0; for (ServerPlayer p : men) if (up(p) && far(p, o.x, o.z) < 32) in++; if (in == 0) { if (++o.alone % 15 == 1) say(o, "На высоте никого: " + (75 - o.alone) + " секунд, и она потеряна", "Nobody on the hill: " + (75 - o.alone) + " seconds and it is lost"); if (o.alone > 75) { lose(o, "высота потеряна", "the hill is lost"); return; } } else o.alone = 0;
        Vec3 to = new Vec3(o.x + 0.5, o.y, o.z + 0.5); int left = 0; for (UUID u : new ArrayList<>(o.foes)) { Entity e = l.getEntity(u); if (!(e instanceof SoldierEntity s) || !s.isAlive()) { if (e != null || there(l, o)) o.foes.remove(u); continue; } left++; s.send(to); } o.have = left; o.need = o.wave;
        o.next -= quick; if (o.wave >= waves(o)) { if (left <= 1) win(o, null, null); return; } if (o.next > 0 && (left > 0 || o.wave == 0 || o.next > 45)) return;
        o.wave++; o.next = 75; int n = Math.min(12, 2 + o.grade * 2 + Math.min(4, men.size()) + o.wave / 2), made = 0; o.from = RND.nextInt(8); double a = o.from * Math.PI / 4;
        for (int i = 0; i < n * 3 && made < n; i++) { double b = a + (RND.nextDouble() - 0.5) * 0.9, r = 52 + RND.nextDouble() * 16; Vec3 v = WarlordEntity.ground(l, (int) Math.round(o.x + Math.cos(b) * r), (int) Math.round(o.z + Math.sin(b) * r), 4); if (v == null) continue; SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.TRIGGERED); if (s == null) break; s.side = Sides.ENEMY; s.role = made % 6 == 2 ? SoldierEntity.MG : made % 6 == 4 ? SoldierEntity.MEDIC : o.grade == 3 && made == 0 ? SoldierEntity.HEAVY : o.grade > 1 && made == 5 ? SoldierEntity.TANK_HUNTER : SoldierEntity.RIFLE; s.setPos(v.x, v.y, v.z); s.setYRot((float) Math.toDegrees(b) + 90); s.addTag(TAG); l.addFreshEntity(s); o.foes.add(s.getUUID()); made++; }
        o.have = left + made; card(o, "ВОЛНА " + o.wave + " ИЗ " + waves(o), "WAVE " + o.wave + " OF " + waves(o), made + " человек, идут " + RU[o.from], made + " men, " + EN[o.from], 0xE8605A); for (ServerPlayer p : men) l.playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.HOSTILE, 60f, 1f);
    }

    // ------------------------------------------------------------------ the end
    private static void win(Op o, ServerPlayer driver, Entity e) {
        o.won = true; end(o); String kept = ""; if (o.kind == HEIST && e != null) { e.removeTag(TAG); ServerPlayer p = !o.tale.isEmpty() && man(o.tale) != null ? man(o.tale) : driver != null ? driver : man(o.lead); if (p != null && (!o.tale.isEmpty() || keeps(p.getStringUUID()))) { if (o.tale.isEmpty()) book.prize.put(p.getStringUUID(), War.now()); kept = p.getGameProfile().name(); OsServer.note(p, "Техника твоя: " + Words.name("entity.monolith_f35b." + o.prize, true), "It is yours: " + Words.name("entity.monolith_f35b." + o.prize, false)); } else { e.ejectPassengers(); e.discard(); o.money = o.money * 8 / 5; say(o, "Технику забрал штаб: одну в сутки можно оставить себе. Денег больше", "Headquarters takes it: one in a day is yours to keep. The pay is higher"); } }
        List<String> names = new ArrayList<>(); for (ServerPlayer p : squad(o)) { if (p.getStringUUID().equals(o.tale)) { names.add(p.getGameProfile().name()); continue; } int k = today(p.getStringUUID(), true), f = k > 5 ? 2 : 1; Side.did(p, "op", "", 1); Jobs.pay(p, o.money / f); Jobs.xp(p, o.xp / f); War.card(p, "ОПЕРАЦИЯ ВЫПОЛНЕНА", "OPERATION DONE", "+" + War.num(o.money / f) + " кр, +" + o.xp / f + " опыта", "+" + War.num(o.money / f) + " cr, +" + o.xp / f + " xp", 0x4CD08C); names.add(p.getGameProfile().name()); }
        chat("Операция «" + o.name + "» выполнена: " + String.join(", ", names) + (kept.isEmpty() ? "" : ". " + kept + " оставляет себе " + Words.name("entity.monolith_f35b." + o.prize, true))); if (!o.tale.isEmpty()) Story.op(o.tale, true);
    }
    private static void lose(Op o, String ru, String en) { card(o, "ОПЕРАЦИЯ СОРВАНА", "OPERATION FAILED", ru, en, 0xE8605A); end(o); if (o.kind == HEIST && o.thing != null && !o.thing.isRemoved()) { o.thing.ejectPassengers(); o.thing.discard(); } if (!o.tale.isEmpty()) Story.op(o.tale, false); }
    private static void end(Op o) { all(); for (ServerPlayer p : squad(o)) { CompoundTag t = new CompoundTag(); t.putBoolean("end", true); OsServer.tell(p, "ops.way", t); } o.stage = OVER; o.over = War.now(); if (o.kind == HOLD) for (UUID u : o.foes) { Entity e = world().getEntity(u); if (e != null) e.discard(); } dirty = true; for (ServerPlayer p : squad(o)) list(p); }
    /** Everything of the camp that still stands where it was put goes, and so does everybody who belonged to it. */
    private static void sweep(ServerLevel l, Op o) {
        for (int i = o.blocks.size() - 1; i >= 0; i--) { int[] b = o.blocks.get(i); BlockPos p = new BlockPos(b[0], b[1], b[2]); BlockState s = l.getBlockState(p); if (s.isAir() || s.getBlock() != Block.stateById(b[3]).getBlock()) continue; if (l.getBlockEntity(p) instanceof net.minecraft.world.Container c) c.clearContent(); l.setBlock(p, Blocks.AIR.defaultBlockState(), 2 | 16); }
        UUID f = OsServer.uuid(o.flag); for (Entity e : l.getEntities((Entity) null, box(o, 110), e -> e.getTags().contains(TAG) || e instanceof SoldierEntity s && f != null && f.equals(s.home))) if (!(e instanceof net.minecraft.world.entity.player.Player)) { e.ejectPassengers(); e.discard(); } o.blocks.clear();
    }
    /** For the trials: it is done, whatever it was. */
    public static void finish(ServerPlayer p) { Op o = of(p); if (o != null) win(o, p, o.thing); }
    /** For the trials. */
    public static List<Op> going() { return book.going; }
    public static List<Op> offers() { board(); return book.offers; }
    public static void near(Op o, int x, int z) { int dx = x - o.x, dz = z - o.z; o.x = x; o.z = z; o.y = Boss.height(world(), x, z); o.ox += dx; o.oz += dz; for (int[] w : new int[][]{o.main, o.side}) for (int i = 2; i + 1 < w.length; i += 2) { w[i] += dx; w[i + 1] += dz; } }
}
