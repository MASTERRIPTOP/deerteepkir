package com.monolith.f35b.war;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Solid;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Clearable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;

/**
 * What weapons have done to the land, and how it is made good. Every block that a shell, a rocket, a charge or a beam has taken is remembered as it was; the staff puts all of it back with one
 * word, and the bare land closes by itself some time after the last shot. What somebody has built there since stays; a chest comes back empty, for what was in it lies about already.
 */
public final class Heal {
    private Heal() { }
    private static final int MOST = 300_000, LEAVES = 6000; public static final int NEAR = 100;
    /** One block: what stood there, what the blast left, what it had to say for itself, when. */
    private static final class Scar { final BlockState was; BlockState left; final CompoundTag box; long when; boolean all, soon; Scar(BlockState w, BlockState l, CompoundTag b, long t) { was = w; left = l; box = b; when = t; } }
    /** All of one world, by chunks: land that nobody has loaded costs one question and not ten thousand. */
    private static final class Land {
        final LinkedHashMap<Long, Map<Long, Scar>> chunks = new LinkedHashMap<>(); int n; long wood = -1, fresh = -1; boolean dirty; final List<Job> jobs = new ArrayList<>();
        private static long home(long k) { return ChunkPos.asLong(BlockPos.getX(k) >> 4, BlockPos.getZ(k) >> 4); }
        Scar get(long k) { Map<Long, Scar> m = chunks.get(home(k)); return m == null ? null : m.get(k); }
        void put(long k, Scar s) { if (chunks.computeIfAbsent(home(k), c -> new LinkedHashMap<>()).put(k, s) == null) n++; dirty = true; if (n > MOST) { var i = chunks.values().iterator(); Map<Long, Scar> m = i.next(); n -= m.size(); i.remove(); } }
        void remove(long k) { long h = home(k); Map<Long, Scar> m = chunks.get(h); if (m == null || m.remove(k) == null) return; n--; dirty = true; if (m.isEmpty()) chunks.remove(h); }
    }
    private static final class Job { final List<Long> todo; int at, done; final int pace; List<AABB> bodies = List.of(); Job(List<Long> l, int pace) { todo = l; this.pace = pace; } }
    private static final Map<ServerLevel, Land> LANDS = new WeakHashMap<>();
    private static int depth; private static boolean young;

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { LANDS.clear(); depth = 0; for (ServerLevel l : s.getAllLevels()) read(l); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (ServerLevel l : s.getAllLevels()) write(l, true); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { LANDS.clear(); depth = 0; });
        ServerTickEvents.END_SERVER_TICK.register(Heal::tick);
    }
    private static Land of(ServerLevel l) { return LANDS.computeIfAbsent(l, k -> new Land()); }

    // ------------------------------------------------------------------ what is remembered
    /** A weapon is at work from here on, until it is shut again. Only the thread of the server says so. */
    public static void open() { depth++; }
    public static void shut() { if (depth > 0) depth--; }
    public static boolean asked() { return depth > 0 || young; }
    /** The chunk is about to put another block there. */
    public static void before(ServerLevel l, LevelChunk c, BlockPos p, BlockState now) {
        if (!l.getServer().isSameThread() || Arena.here(l)) return; BlockState was = c.getBlockState(p); if (was == now) return; Land w = of(l); long k = p.asLong(), t = l.getGameTime(); Scar s = w.get(k);
        if (depth > 0) {
            if (s != null && (s.left == was || soft(was))) { if (s.was == now) w.remove(k); else { s.left = now; s.when = t; } w.dirty = true; w.fresh = t; return; }
            if (was.isAir() || was.getBlock() instanceof BaseFireBlock) return; CompoundTag box = null;
            if (was.hasBlockEntity()) { BlockEntity b = c.getBlockEntity(p); if (b != null && plain(b)) box = b.saveWithFullMetadata(l.registryAccess()); }
            put(w, k, new Scar(was, now, box, t)); w.fresh = t; if (was.is(BlockTags.LOGS)) w.wood = t; return;
        }
        // and what comes of it afterwards: sand that has lost its footing, leaves without their tree
        if (!now.isAir() || s != null || t - w.fresh > LEAVES) return; boolean falls = was.getBlock() instanceof FallingBlock && t - w.fresh < 1200 && w.get(p.below().asLong()) != null, withers = was.is(BlockTags.LEAVES) && w.wood >= 0 && t - w.wood < LEAVES && near(w, p);
        if (falls || withers) put(w, k, new Scar(was, now, null, t));
    }
    /** What it had to say for itself is kept: the words of a sign, the picture of a panel. What lay in it is not, for the blast has thrown that about already. */
    private static boolean plain(BlockEntity b) { return !(b instanceof Clearable) && (!b.getClass().getName().startsWith("com.monolith.") || b instanceof com.monolith.f35b.os.Walls.Panel || b instanceof com.monolith.f35b.block.Searchlight.Head); }
    private static boolean near(Land w, BlockPos p) { for (int y = -4; y <= 2; y++) for (int x = -3; x <= 3; x++) for (int z = -3; z <= 3; z++) { Scar s = w.get(BlockPos.asLong(p.getX() + x, p.getY() + y, p.getZ() + z)); if (s != null && s.was.is(BlockTags.LOGS)) return true; } return false; }
    private static void put(Land w, long k, Scar s) { w.put(k, s); young = true; }
    private static boolean soft(BlockState s) { return s.isAir() || s.canBeReplaced() || s.getBlock() instanceof BaseFireBlock || s.is(Blocks.MAGMA_BLOCK); }
    /** Bare land and what grows on it, as opposed to what somebody has built. */
    private static boolean wild(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.SAND) || s.is(BlockTags.BASE_STONE_OVERWORLD) || s.is(BlockTags.BASE_STONE_NETHER) || s.is(BlockTags.TERRACOTTA) || s.is(BlockTags.SNOW) || s.is(BlockTags.ICE) || s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS) || s.is(BlockTags.SAPLINGS) || s.canBeReplaced() || ore(s)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SANDSTONE) || s.is(Blocks.RED_SANDSTONE) || s.is(Blocks.CALCITE) || s.is(Blocks.DRIPSTONE_BLOCK) || s.is(Blocks.MOSS_BLOCK) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.BAMBOO) || s.is(Blocks.PUMPKIN) || s.is(Blocks.MELON) || s.is(Blocks.DIRT_PATH);
    }
    private static boolean ore(BlockState s) { return s.is(BlockTags.GOLD_ORES) || s.is(BlockTags.IRON_ORES) || s.is(BlockTags.DIAMOND_ORES) || s.is(BlockTags.REDSTONE_ORES) || s.is(BlockTags.LAPIS_ORES) || s.is(BlockTags.COAL_ORES) || s.is(BlockTags.EMERALD_ORES) || s.is(BlockTags.COPPER_ORES) || net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().endsWith("_ore"); }

    // ------------------------------------------------------------------ and made good
    private static void tick(MinecraftServer s) {
        int min = Conf.main.heal_minutes; boolean any = false; depth = 0;
        for (ServerLevel l : s.getAllLevels()) {
            Land w = LANDS.get(l); if (w == null) continue; long t = l.getGameTime(); any |= t - w.fresh <= LEAVES && w.fresh >= 0;
            if (!w.jobs.isEmpty()) { Job j = w.jobs.get(0); if (work(l, w, j)) w.jobs.remove(0); }
            else if (t % 40 == 7 && w.n > 0) {
                List<Long> due = new ArrayList<>();
                for (var c : w.chunks.entrySet()) {
                    if (due.size() >= 3000) break; if (!l.hasChunk(ChunkPos.getX(c.getKey()), ChunkPos.getZ(c.getKey()))) continue;
                    for (var e : c.getValue().entrySet()) { Scar q = e.getValue(); if (q.all || q.soon || min > 0 && t - q.when > min * 1200L && (Conf.main.heal_buildings || wild(q.was))) due.add(e.getKey()); }
                }
                if (!due.isEmpty()) { due.sort(Comparator.comparingInt(BlockPos::getY)); w.jobs.add(new Job(due, 48)); }
            }
            if (t % 6000 == 211 && w.dirty) write(l, false);
        }
        young = any;
    }
    /** One tick of it. True when there is nothing more to do. */
    private static boolean work(ServerLevel l, Land w, Job j) {
        if (j.at % (j.pace * 5) == 0) { List<AABB> b = new ArrayList<>(); AABB room = null; for (int i = j.at; i < Math.min(j.todo.size(), j.at + j.pace * 5); i++) { BlockPos p = BlockPos.of(j.todo.get(i)); AABB a = new AABB(p); room = room == null ? a : room.minmax(a); } if (room != null) { for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, room.inflate(2))) b.add(e.getBoundingBox().inflate(.1)); for (Heavy h : Solid.all(l)) if (h.self().getBoundingBox().inflate(3).intersects(room)) b.add(h.self().getBoundingBox().inflate(.5)); } j.bodies = b; }
        int n = 0; BlockPos last = null;
        for (; n < j.pace && j.at < j.todo.size(); n++, j.at++) { long k = j.todo.get(j.at); Scar s = w.get(k); if (s == null) continue; BlockPos p = BlockPos.of(k); if (mend(l, w, k, p, s, j.bodies)) { j.done++; last = p; if (n % 12 == 0) l.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER, p.getX() + .5, p.getY() + 1, p.getZ() + .5, 2, .4, .3, .4, 0); } }
        if (last != null && l.getGameTime() % 6 == 0) l.playSound(null, last, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, .5f, .8f + l.random.nextFloat() * .3f);
        return j.at >= j.todo.size();
    }
    private static boolean mend(ServerLevel l, Land w, long k, BlockPos p, Scar s, List<AABB> bodies) {
        if (!l.isLoaded(p)) return false; BlockState now = l.getBlockState(p);
        if (now != s.left && !soft(now) && !(now.getBlock() instanceof FallingBlock)) { w.remove(k); return false; }                        // somebody has built here since
        AABB a = new AABB(p); if (!s.was.canBeReplaced()) for (AABB b : bodies) if (b.intersects(a)) { s.soon = true; return false; }                     // not into a man or a machine: as soon as they are gone
        BlockState to = s.was; if (to.getBlock() instanceof TntBlock) to = Blocks.AIR.defaultBlockState(); else if (!s.all && ore(to)) to = (p.getY() < 0 ? Blocks.DEEPSLATE : Blocks.STONE).defaultBlockState();      // or the ore would grow back for whoever shells it again
        w.remove(k); l.setBlock(p, to, 2 | 16 | 32);
        if (to.is(BlockTags.LOGS) || to.is(BlockTags.LEAVES)) for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) { BlockPos q = p.relative(d); BlockState n = l.getBlockState(q); if (n.is(BlockTags.LEAVES)) l.scheduleTick(q, n.getBlock(), 1); }      // they have their tree again, and are told so, or they would wither
        if (s.box != null && to.hasBlockEntity()) try { BlockEntity b = BlockEntity.loadStatic(p, to, s.box, l.registryAccess()); if (b != null) { l.setBlockEntity(b); l.sendBlockUpdated(p, to, to, 2); } } catch (RuntimeException e) { System.err.println("[monolith_f35b] heal: " + p + ": " + e); }
        return true;
    }
    /** Everything within so many blocks, at once. What is told to whoever asked. */
    static String near(ServerLevel l, Vec3 at, int far) { int n = ask(l, at, far, Long.MIN_VALUE); return n == 0 ? "в " + far + " блоках от тебя чинить нечего" : "возвращаю землю: блоков " + n + later(l, n); }
    /** All there is in this world: what nobody has near him closes when somebody comes. */
    static String all(ServerLevel l) { int n = ask(l, Vec3.ZERO, 0, Long.MIN_VALUE); return n == 0 ? "в этом мире всё цело" : "возвращаю весь мир: блоков " + n + later(l, n); }
    /** What has been torn up since a moment, wherever it is. */
    static String since(ServerLevel l, long time) { int n = ask(l, Vec3.ZERO, 0, time); return n == 0 ? "Земля цела" : "Возвращаю землю: блоков " + n + later(l, n); }
    private static String later(ServerLevel l, int n) { Land w = of(l); int now = w.jobs.isEmpty() ? 0 : w.jobs.get(0).todo.size(); return now < n ? ", из них " + (n - now) + " далеко: закроются, когда туда придут" : ", это " + Math.max(1, now / w.jobs.get(0).pace / 20) + " с"; }
    /** Marks them, and begins with what is loaded. */
    private static int ask(ServerLevel l, Vec3 at, int far, long since) {
        Land w = of(l); List<Long> due = new ArrayList<>(); int n = 0;
        for (var c : w.chunks.entrySet()) { boolean here = l.hasChunk(ChunkPos.getX(c.getKey()), ChunkPos.getZ(c.getKey())); for (var e : c.getValue().entrySet()) { long k = e.getKey(); double x = BlockPos.getX(k) + .5 - at.x, z = BlockPos.getZ(k) + .5 - at.z; if (far > 0 && x * x + z * z > (double) far * far || e.getValue().when < since) continue; e.getValue().all = true; n++; if (here) due.add(k); } }
        w.jobs.clear(); due.sort(Comparator.comparingInt(BlockPos::getY)); if (!due.isEmpty()) w.jobs.add(new Job(due, Math.max(200, due.size() / 200))); return n;
    }
    static String status(MinecraftServer s) { int n = 0; for (ServerLevel l : s.getAllLevels()) { Land w = LANDS.get(l); if (w != null) n += w.n; } return "разбито блоков: " + n + ". Земля заживает " + (Conf.main.heal_minutes > 0 ? "сама через " + Conf.main.heal_minutes + " мин, постройки " + (Conf.main.heal_buildings ? "тоже" : "только по команде") : "только по команде"); }
    public static int scars(ServerLevel l) { Land w = LANDS.get(l); return w == null ? 0 : w.n; }
    /** For the trials: as if so many minutes had gone by. */
    public static void age(ServerLevel l, int minutes) { Land w = LANDS.get(l); if (w != null) for (var m : w.chunks.values()) for (Scar s : m.values()) s.when -= minutes * 1200L; }
    /** For the trials: as after a restart of the server. */
    public static void again(ServerLevel l) { Land w = of(l); w.dirty = true; write(l, true); LANDS.remove(l); read(l); }
    public static boolean busy(ServerLevel l) { Land w = LANDS.get(l); return w != null && !w.jobs.isEmpty(); }

    // ------------------------------------------------------------------ over a restart
    private static Path file(ServerLevel l) { return l.getServer().getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("scars").resolve(l.dimension().identifier().toString().replace(':', '_').replace('/', '_') + ".dat"); }
    private static void write(ServerLevel l, boolean now) {
        Land w = LANDS.get(l); if (w == null || !w.dirty) return; w.dirty = false; Path f = file(l); Map<BlockState, Integer> no = new HashMap<>(); ListTag kinds = new ListTag(); int n = w.n, i = 0; long[] pos = new long[n]; int[] was = new int[n], left = new int[n], age = new int[n]; ListTag boxes = new ListTag(); long t = l.getGameTime();
        for (var m : w.chunks.values()) for (var e : m.entrySet()) { Scar s = e.getValue(); pos[i] = e.getKey(); was[i] = no(no, kinds, s.was); left[i] = no(no, kinds, s.left); age[i] = s.all ? -1 : (int) Math.max(0, Math.min(1 << 30, t - s.when)); if (s.box != null) { CompoundTag b = s.box.copy(); b.putInt("monolith_scar", i); boxes.add(b); } i++; }
        CompoundTag o = new CompoundTag(); o.put("kinds", kinds); o.putLongArray("pos", pos); o.putIntArray("was", was); o.putIntArray("left", left); o.putIntArray("age", age); o.put("boxes", boxes);
        Runnable r = () -> { try { Files.createDirectories(f.getParent()); Path q = f.resolveSibling(f.getFileName() + ".new"); NbtIo.writeCompressed(o, q); Files.move(q, f, StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] heal: " + e); } };
        if (now) r.run(); else CompletableFuture.runAsync(r);
    }
    private static int no(Map<BlockState, Integer> no, ListTag kinds, BlockState s) { Integer i = no.get(s); if (i == null) { no.put(s, i = kinds.size()); kinds.add(NbtUtils.writeBlockState(s)); } return i; }
    private static void read(ServerLevel l) {
        Path f = file(l); if (!Files.isRegularFile(f)) return;
        try {
            CompoundTag o = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap()); var look = l.registryAccess().lookupOrThrow(Registries.BLOCK); List<BlockState> kinds = new ArrayList<>(); for (var k : o.getListOrEmpty("kinds")) kinds.add(k instanceof CompoundTag c ? NbtUtils.readBlockState(look, c) : Blocks.AIR.defaultBlockState());
            long[] pos = o.getLongArray("pos").orElse(new long[0]); int[] was = o.getIntArray("was").orElse(new int[0]), left = o.getIntArray("left").orElse(new int[0]), age = o.getIntArray("age").orElse(new int[0]); Map<Integer, CompoundTag> boxes = new HashMap<>(); for (var b : o.getListOrEmpty("boxes")) if (b instanceof CompoundTag c) { boxes.put(c.getIntOr("monolith_scar", -1), c); c.remove("monolith_scar"); }
            Land w = of(l); long t = l.getGameTime(); for (int i = 0; i < pos.length; i++) { Scar s = new Scar(kinds.get(was[i]), kinds.get(left[i]), boxes.get(i), t - Math.max(0, age[i])); s.all = age[i] < 0; if (!s.was.isAir()) w.put(pos[i], s); } w.dirty = false;
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] heal: " + f + " cannot be read: " + e); }
    }
}
