package com.monolith.f35b.war;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Ten minutes of war that cost nothing: two teams, a tank for everybody, a field in a world of its own. What a man carries is written to disk
 * before he goes in and handed back when he comes out, so neither a crash nor a pulled plug can take it from him.
 */
public final class Arena {
    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION, MonolithF35B.id("arena"));
    /** What can be chosen for the fight. */
    public static final List<String> TANKS = List.of("t90m", "m1a2", "leopard2a7", "t14", "kf51");
    public static final int LEAST = 2, MOST = 10, FLOOR = -56, HALF_X = 60, HALF_Z = 105;
    private static final int GATHER = 15 * 20, LENGTH = 8 * 60 * 20, WAIT = 90;

    private static final class Fighter { UUID id; String name, tank; int team, kills, deaths, wait; UUID ride; boolean down; }
    private static final Map<UUID, String> QUEUE = new LinkedHashMap<>();
    private static final Map<UUID, Fighter> IN = new LinkedHashMap<>();
    private static final Map<ServerPlayer, Integer> BACK = new java.util.WeakHashMap<>();
    private static final int[] SCORE = new int[2];
    private static int gather, left, goal; private static boolean on;
    private static ServerBossEvent bar;

    public static boolean here(Level l) { return l != null && l.dimension() == WORLD; }
    private static ServerLevel world() { return War.server == null ? null : War.server.getLevel(WORLD); }
    /**
     * The world of the arena comes with the data of the mod, and a server puts it up when it starts. Some do not: they take their worlds from elsewhere
     * and never look at that data. There it is put up here, from the very same description, so the arena is there whatever the server.
     */
    private static void raise(MinecraftServer s) {
        if (s.getLevel(WORLD) != null) return;
        try (java.io.InputStream in = Arena.class.getResourceAsStream("/data/monolith_f35b/dimension/arena.json")) {
            var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            var stem = net.minecraft.world.level.dimension.LevelStem.CODEC.parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, s.registryAccess()), json).getOrThrow();
            var a = (com.monolith.f35b.mixin.WorldsMixin) s; var d = s.getWorldData();
            ServerLevel l = new ServerLevel(s, a.monolith$executor(), a.monolith$storage(), new net.minecraft.world.level.storage.DerivedLevelData(d, d.overworldData()), WORLD, stem, d.isDebugWorld(),
                    net.minecraft.world.level.biome.BiomeManager.obfuscateSeed(d.worldGenOptions().seed()), List.of(), false, s.overworld().getRandomSequences());
            a.monolith$levels().put(WORLD, l);
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            System.out.println("[monolith_f35b] arena: this server had not made its world, it is put up now");
        } catch (Exception e) { System.err.println("[monolith_f35b] arena: no world for it: " + e); }
    }
    static int least = LEAST;

    static void init() {
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> {
            if (!(e instanceof ServerPlayer p) || !here(p.level())) return true;
            p.setHealth(p.getMaxHealth()); Fighter f = IN.get(p.getUUID()); if (f != null) fell(p, f, Blame.last(p)); return false;           // nobody dies here, so nothing is dropped
        });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> { if (Files.exists(file(s, h.player.getUUID()))) BACK.put(h.player, 40); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(() -> { QUEUE.remove(h.player.getUUID()); Fighter f = IN.remove(h.player.getUUID()); if (f != null) { ride(f); if (bar != null) bar.removePlayer(h.player); } }));         // told from the thread of the line
        ServerLifecycleEvents.SERVER_STARTED.register(Arena::raise);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) if (IN.containsKey(p.getUUID())) home(p); reset(); });
    }
    private static void reset() { QUEUE.clear(); IN.clear(); on = false; gather = 0; if (bar != null) { bar.removeAllPlayers(); bar = null; } }

    // ------------------------------------------------------------------ asked for
    static void hear(ServerPlayer p, CompoundTag t) {
        switch (t.getStringOr("do", "")) {
            case "join" -> join(p, t.getStringOr("tank", TANKS.get(0)));
            case "leave" -> leave(p);
            default -> { }
        }
        write(p);
    }
    static void join(ServerPlayer p, String tank) {
        if (world() == null) { War.note(p, "Арены нет в этом мире", "There is no arena in this world"); return; }
        if (IN.containsKey(p.getUUID())) return;
        if (on) { War.note(p, "Бой уже идёт, ты в очереди на следующий", "A fight is on, you are in line for the next one"); }
        else if (!QUEUE.containsKey(p.getUUID())) War.note(p, "Ты в очереди на арену", "You are in line for the arena");
        QUEUE.put(p.getUUID(), TANKS.contains(tank) ? tank : TANKS.get(0)); tell();
    }
    static void leave(ServerPlayer p) { leave(p, false); }
    /** @param told he has asked for it himself and must get an answer, also when there is nothing to leave */
    static void leave(ServerPlayer p, boolean told) {
        boolean stood = QUEUE.remove(p.getUUID()) != null; if (stood) { War.note(p, "Ты вышел из очереди", "You have left the line"); tell(); }
        Fighter f = IN.remove(p.getUUID()); if (f == null) { if (told && !stood) War.note(p, "Ты не на арене", "You are not in the arena"); return; }
        ride(f); if (bar != null) bar.removePlayer(p); home(p); tell(); if (on && (team(0) == 0 || team(1) == 0)) end();
    }
    private static int team(int t) { int n = 0; for (Fighter f : IN.values()) if (f.team == t) n++; return n; }
    private static void tell() { for (UUID id : new ArrayList<>(QUEUE.keySet())) if (man(id) != null) write(man(id)); for (UUID id : new ArrayList<>(IN.keySet())) if (man(id) != null) write(man(id)); }
    private static ServerPlayer man(UUID id) { return War.server == null ? null : War.server.getPlayerList().getPlayer(id); }

    static void write(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); t.putInt("queue", QUEUE.size()); t.putInt("least", least); t.putInt("most", MOST); t.putBoolean("on", on); t.putInt("left", (on ? left : gather) / 20); t.putInt("goal", goal);
        t.putBoolean("in", QUEUE.containsKey(p.getUUID())); t.putBoolean("fight", IN.containsKey(p.getUUID())); t.putInt("a", SCORE[0]); t.putInt("b", SCORE[1]); t.putBoolean("ok", world() != null);
        ListTag l = new ListTag(); for (Fighter f : IN.values()) { CompoundTag c = new CompoundTag(); c.putString("n", f.name); c.putInt("t", f.team); c.putInt("k", f.kills); c.putInt("d", f.deaths); c.putString("v", f.tank); l.add(c); } t.put("men", l);
        CompoundTag w = new CompoundTag(); War.man(p).feats.forEach(w::putInt); t.putInt("wins", w.getIntOr("arena", 0)); OsServer.tell(p, "arena", t);
    }

    // ------------------------------------------------------------------ the clock, every tick
    static void tick() {
        if (War.server == null) return;
        for (var it = BACK.entrySet().iterator(); it.hasNext(); ) { var e = it.next(); if (e.getValue() > 0) { e.setValue(e.getValue() - 1); continue; } it.remove(); if (!e.getKey().isRemoved() && !IN.containsKey(e.getKey().getUUID())) home(e.getKey()); }
        if (on) { fight(); return; }
        QUEUE.keySet().removeIf(id -> man(id) == null);
        if (QUEUE.size() < least) { if (gather > 0) { gather = 0; tell(); } return; }
        if (gather == 0) { gather = GATHER; tell(); }
        if (gather % 100 == 0) for (UUID id : QUEUE.keySet()) War.note(man(id), "Арена: бой через " + gather / 20 + " с", "Arena: the fight starts in " + gather / 20 + " s");
        if (--gather == 0) start();
    }

    private static void start() {
        ServerLevel l = world(); if (l == null) { for (UUID id : QUEUE.keySet()) if (man(id) != null) War.note(man(id), "Арены на этом сервере нет: скажи админу", "There is no arena on this server: tell an admin"); QUEUE.clear(); return; }
        build(l); IN.clear(); SCORE[0] = SCORE[1] = 0; List<UUID> men = new ArrayList<>(QUEUE.keySet()); if (men.size() > MOST) men = new ArrayList<>(men.subList(0, MOST)); Collections.shuffle(men); int i = 0;
        for (UUID id : men) {
            ServerPlayer p = man(id); String tank = QUEUE.get(id);
            if (p == null || p.isDeadOrDying()) { QUEUE.remove(id); continue; }
            if (Blame.hot(p)) { War.note(p, "Из-под огня на арену нельзя, подожди 30 секунд", "Not from under fire: wait 30 seconds"); continue; }
            QUEUE.remove(id); p.stopRiding(); p.closeContainer();
            if (!keep(p)) { War.note(p, "Не удалось сохранить твои вещи, на арену не беру", "Your things could not be saved, so you stay here"); continue; }
            Fighter f = new Fighter(); f.id = id; f.name = p.getGameProfile().name(); f.tank = tank; f.team = i++ % 2; IN.put(id, f);
            p.getInventory().clearContent(); p.inventoryMenu.setCarried(ItemStack.EMPTY); p.removeAllEffects();
        }
        if (team(0) == 0 || team(1) == 0) { for (Fighter f : new ArrayList<>(IN.values())) { IN.remove(f.id); if (man(f.id) != null) home(man(f.id)); } tell(); return; }
        on = true; left = LENGTH; goal = 5 + IN.size();
        bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        for (Fighter f : IN.values()) { ServerPlayer p = man(f.id); bar.addPlayer(p); place(l, p, f); f.wait = 30; f.down = true; War.card(p, f.team == 0 ? "Арена: ты за КРАСНЫХ" : "Арена: ты за СИНИХ", f.team == 0 ? "Arena: you are RED" : "Arena: you are BLUE", "До " + goal + " побед или 8 минут", "First to " + goal + ", or 8 minutes", f.team == 0 ? 0xE8605A : 0x4C9DF0); }
        score(); tell();
    }
    private static double side(int team) { return team == 0 ? HALF_Z - 12 : -(HALF_Z - 12); }
    private static void place(ServerLevel l, ServerPlayer p, Fighter f) {
        int n = 0; for (Fighter o : IN.values()) { if (o == f) break; if (o.team == f.team) n++; }
        p.teleportTo(l, -32 + n * 16 + 0.5, FLOOR + 1, side(f.team) + 0.5, Set.of(), f.team == 0 ? 180 : 0, 0, true); p.setGameMode(GameType.SPECTATOR); p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.clearFire();
    }
    /** How long a new machine stands before its man is in it: his own game has to hear which way it faces first, or he drives it off the way all machines are born, nose to the north. */
    private static final int SOON = 8;
    /** A new machine at his end of the field, nose to the middle. */
    private static void bring(ServerLevel l, ServerPlayer p, Fighter f) {
        place(l, p, f); ride(f); EntityType<?> t = EntityType.byString(MonolithF35B.MODID + ":" + f.tank).orElse(null); Entity e = t == null ? null : t.create(l, EntitySpawnReason.TRIGGERED);
        if (!(e instanceof Heavy h)) return;
        for (Entity o : l.getEntities((Entity) null, p.getBoundingBox().inflate(7, 5, 7), o -> !(o instanceof Player))) o.discard();
        Rigid r = h.rigid(); r.pos = new V3(p.getX(), FLOOR + Breakup.height(e) + 0.15, p.getZ()); r.q = Quat.fromYawPitchRoll(f.team == 0 ? 180 : 0, 0, 0); r.vel = V3.ZERO; r.omega = V3.ZERO;
        e.setPos(r.pos.x, r.pos.y, r.pos.z); h.applyToEntity(); l.addFreshEntity(e); f.ride = e.getUUID();
    }
    /** Out of the clouds and into the seat. */
    private static void seat(ServerLevel l, ServerPlayer p, Fighter f) {
        Entity e = f.ride == null ? null : l.getEntity(f.ride);
        if (e == null || e.isRemoved()) { f.ride = null; f.wait = SOON + 1; return; }                // somebody was quicker than he: another one
        p.setGameMode(GameType.ADVENTURE); f.down = false; f.wait = 0; p.startRiding(e);
    }
    private static void ride(Fighter f) { ServerLevel l = world(); Entity e = l == null || f.ride == null ? null : l.getEntity(f.ride); f.ride = null; if (e != null) e.discard(); }

    private static void fight() {
        ServerLevel l = world(); if (l == null) { reset(); return; }
        for (Fighter f : new ArrayList<>(IN.values())) {
            ServerPlayer p = man(f.id); if (p == null) continue;
            if (!here(p.level())) { IN.remove(f.id); ride(f); bar.removePlayer(p); home(p); continue; }                                     // somebody has called him away
            if (f.down) { if (--f.wait == SOON) bring(l, p, f); else if (f.wait <= 0) seat(l, p, f); }
            else if (Math.abs(p.getX()) > HALF_X + 6 || Math.abs(p.getZ()) > HALF_Z + 6 || p.getY() < FLOOR - 8) { ride(f); fell(p, f, null); }
            else if (left % 20 == 0 && !p.isPassenger() && ++f.wait > 10) { ride(f); fell(p, f, null); } else if (p.isPassenger()) f.wait = 0;       // on foot there is nothing for him to do here
        }
        if (team(0) == 0 || team(1) == 0 || --left <= 0) { end(); return; }
        if (left % 20 == 0) score();
    }
    private static void score() {
        bar.setName(Component.literal("§cКРАСНЫЕ " + SCORE[0] + "§r  " + String.format("%d:%02d", left / 1200, left / 20 % 60) + "  §9" + SCORE[1] + " СИНИЕ")); bar.setProgress(Math.min(1, Math.max(SCORE[0], SCORE[1]) / (float) Math.max(1, goal)));
    }
    /** His machine is gone, or he is. */
    static void lost(Entity e, Blame.Hit h) {
        if (!on || !here(e.level())) return;
        for (Fighter f : new ArrayList<>(IN.values())) if (e.getUUID().equals(f.ride)) { ServerPlayer p = man(f.id); f.ride = null; if (p != null) fell(p, f, h); }
    }
    private static void fell(ServerPlayer p, Fighter f, Blame.Hit h) {
        if (f.down || !on) return;
        f.down = true; f.wait = WAIT; f.deaths++; SCORE[1 - f.team]++; p.stopRiding(); ride(f); p.setGameMode(GameType.SPECTATOR); p.setHealth(p.getMaxHealth());
        Fighter k = h == null || h.who() == null ? null : IN.get(h.who()); if (k != null && k.team != f.team) { k.kills++; ServerPlayer q = man(k.id); if (q != null) War.note(q, "Подбит: " + f.name, "Destroyed: " + f.name); }
        if (h != null) Blame.show(p, h); score(); tell(); if (SCORE[1 - f.team] >= goal) left = Math.min(left, 40);
    }

    private static void end() {
        on = false; int win = SCORE[0] == SCORE[1] ? -1 : SCORE[0] > SCORE[1] ? 0 : 1; List<Fighter> l = new ArrayList<>(IN.values()); IN.clear();
        if (bar != null) { bar.removeAllPlayers(); bar = null; }
        for (Fighter f : l) {
            ride(f); ServerPlayer p = man(f.id); if (p == null) continue; home(p); boolean won = f.team == win; War.Man m = War.man(p); long day = War.now() / 86_400_000L; if (m.arenaDay != day) { m.arenaDay = day; m.arenaToday = 0; }
            boolean paid = ++m.arenaToday <= 10 && SCORE[0] + SCORE[1] > 0; if (won) Trophies.feat(p, "arena"); if (paid) { Jobs.xp(p, (won ? 80 : 30) + f.kills * 10); Jobs.pay(p, (won ? 300 : 100) + f.kills * 40L); }
            War.card(p, win < 0 ? "Арена: ничья" : won ? "Арена: ПОБЕДА" : "Арена: поражение", win < 0 ? "Arena: a draw" : won ? "Arena: VICTORY" : "Arena: defeat", SCORE[0] + " : " + SCORE[1] + "   подбил " + f.kills + ", потерял " + f.deaths, SCORE[0] + " : " + SCORE[1] + "   " + f.kills + " destroyed, " + f.deaths + " lost", won ? 0x4CD08C : 0xF0B04A); write(p);
        }
        ServerLevel w = world(); if (w != null) { List<Entity> rest = new ArrayList<>(); for (Entity e : w.getAllEntities()) if (!(e instanceof Player)) rest.add(e); rest.forEach(Entity::discard); }
    }

    // ------------------------------------------------------------------ what he carried
    private static Path file(MinecraftServer s, UUID id) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("arena").resolve(id + ".dat"); }
    private static boolean keep(ServerPlayer p) {
        try {
            MinecraftServer s = War.server; Path f = file(s, p.getUUID()); if (Files.exists(f)) return false; var ops = s.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); var v = p.getInventory();
            for (int i = 0; i < v.getContainerSize(); i++) { ItemStack a = v.getItem(i); if (a.isEmpty()) continue; CompoundTag c = new CompoundTag(); c.putInt("s", i); c.put("i", ItemStack.CODEC.encodeStart(ops, a).getOrThrow()); l.add(c); }
            t.put("items", l); t.putString("dim", p.level().dimension().identifier().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ()); t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot());
            t.putFloat("hp", p.getHealth()); t.putInt("food", p.getFoodData().getFoodLevel()); t.putInt("mode", p.gameMode().getId());
            Files.createDirectories(f.getParent()); Path n = f.resolveSibling(f.getFileName() + ".new"); NbtIo.writeCompressed(t, n);
            if (NbtIo.readCompressed(n, NbtAccounter.unlimitedHeap()).getListOrEmpty("items").size() != l.size()) return false;                 // read back before anything is taken away
            Files.move(n, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); return true;
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] arena: " + p.getGameProfile().name() + " cannot be saved: " + e); return false; }
    }
    /** Back where he came from, with everything he had. */
    private static void home(ServerPlayer p) {
        MinecraftServer s = War.server; Path f = file(s, p.getUUID()); if (!Files.exists(f)) return;
        try {
            CompoundTag t = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()); var ops = s.registryAccess().createSerializationContext(NbtOps.INSTANCE); List<ItemStack> got = new ArrayList<>(); List<Integer> at = new ArrayList<>();
            for (var x : t.getListOrEmpty("items")) if (x instanceof CompoundTag c) { got.add(ItemStack.CODEC.parse(ops, c.get("i")).getOrThrow()); at.add(c.getIntOr("s", 0)); }
            ServerLevel l = null; for (ServerLevel o : s.getAllLevels()) if (o.dimension().identifier().equals(Identifier.parse(t.getStringOr("dim", "minecraft:overworld")))) l = o; if (l == null) l = s.overworld();
            Entity was = p.getVehicle(); p.stopRiding(); if (was != null && here(was.level())) was.discard();           // a man whose line was cut comes back in the tank he sat in: the game keeps a rider's mount with him
            p.teleportTo(l, t.getDoubleOr("x", 0), t.getDoubleOr("y", 80), t.getDoubleOr("z", 0), Set.of(), t.getFloatOr("yaw", 0), t.getFloatOr("pitch", 0), true);
            p.setGameMode(GameType.byId(t.getIntOr("mode", 0))); p.getInventory().clearContent(); for (int i = 0; i < got.size(); i++) p.getInventory().setItem(at.get(i), got.get(i));
            p.setHealth(Math.max(1, t.getFloatOr("hp", 20))); p.getFoodData().setFoodLevel(t.getIntOr("food", 20)); p.clearFire(); p.fallDistance = 0; p.inventoryMenu.broadcastChanges();
            s.getPlayerList().saveAll(); Files.delete(f);                                                                                    // only once his own file has it all again
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] arena: the things of " + p.getGameProfile().name() + " stay in " + f + ": " + e); War.note(p, "Вещи не вернулись, они целы на сервере: скажи админу", "Your things are safe on the server, but could not be handed back: tell an admin"); }
    }

    // ------------------------------------------------------------------ the field
    /** Ruins, containers and banks, the same for both sides. Built once; nothing in this world can be blown up. */
    static void build(ServerLevel l) {
        BlockPos sign = new BlockPos(0, FLOOR - 4, 0); if (l.getBlockState(sign).is(Blocks.GOLD_BLOCK)) return;
        BlockState wall = Blocks.GRAY_CONCRETE.defaultBlockState(), top = Blocks.YELLOW_CONCRETE.defaultBlockState();
        for (int x = -HALF_X; x <= HALF_X; x++) for (int s = -1; s <= 1; s += 2) edge(l, x, s * HALF_Z, wall, top);
        for (int z = -HALF_Z; z <= HALF_Z; z++) for (int s = -1; s <= 1; s += 2) edge(l, s * HALF_X, z, wall, top);
        Random r = new Random(1943); BlockState[] kind = {Blocks.STONE_BRICKS.defaultBlockState(), Blocks.BRICKS.defaultBlockState(), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.BLUE_TERRACOTTA.defaultBlockState(), Blocks.PACKED_MUD.defaultBlockState()};
        for (int gx = -3; gx <= 3; gx++) for (int gz = 0; gz < 5; gz++) {
            if (r.nextInt(5) == 0) continue; int k = r.nextInt(kind.length), w = 4 + r.nextInt(5), d = 3 + r.nextInt(5), h = k == 5 ? 2 : 3 + r.nextInt(4), x = gx * 16 + r.nextInt(5) - 2 - w / 2, z = 8 + gz * 16 + r.nextInt(5) - 2;
            box(l, x, z, w, d, h, kind[k], k < 2, r.nextLong()); box(l, -x - w + 1, -z - d + 1, w, d, h, kind[k == 3 ? 4 : k == 4 ? 3 : k], k < 2, r.nextLong());
        }
        box(l, -5, -3, 11, 7, 5, Blocks.POLISHED_DEEPSLATE.defaultBlockState(), false, 0); l.setBlock(sign, Blocks.GOLD_BLOCK.defaultBlockState(), 2);
    }
    private static void edge(ServerLevel l, int x, int z, BlockState wall, BlockState top) { for (int y = 0; y < 9; y++) l.setBlock(new BlockPos(x, FLOOR + y, z), y == 8 ? top : wall, 2); }
    /** @param ruin crumbled along the top */
    private static void box(ServerLevel l, int x0, int z0, int w, int d, int h, BlockState s, boolean ruin, long seed) {
        Random r = new Random(seed); for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) { int t = ruin ? Math.max(1, h - r.nextInt(3)) : h; for (int y = 0; y < t; y++) l.setBlock(new BlockPos(x0 + x, FLOOR + y, z0 + z), s, 2); }
    }

    // ------------------------------------------------------------------ for the test
    /** Time passes for the arena alone: a server that is being tried out does not wait. */
    public static void testTick(int n) { for (int i = 0; i < n; i++) tick(); }
    public static void testLeast(int n) { least = n; } public static boolean fighting() { return on; } public static int[] testScore() { return SCORE.clone(); }
    public static boolean waiting(ServerPlayer p) { return QUEUE.containsKey(p.getUUID()); } public static boolean kept(ServerPlayer p) { return Files.exists(file(War.server, p.getUUID())); }
    private Arena() { }
}
