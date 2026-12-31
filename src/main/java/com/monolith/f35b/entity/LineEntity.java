package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The assembly line. A console, a belt laid of blocks behind it and robot arms on feet of their own beside the belt.
 * What is ordered stands on the belt at once, full size, as a picture made of light; it is welded solid from the floor up as fast as its parts come
 * and the arms work. The clock of the world keeps the time, so the work goes on while nobody is near. When it is done it leaves over the end of the belt:
 * what drives and what flies stands on the ground there, what floats goes down the slip into the water that has to be there.
 * Everything with an engine is built here, from a quad bike to an aircraft carrier; the belt is as long as the hull and lies as far from the console as the hull is wide.
 */
public class LineEntity extends FactoryEntity {
    public static final int IDLE = 0, BUILDS = 1, WAITS = 2, ROLLS = 3, SHORT = 4, ARMLESS = 5, BLOCKED = 6, DRY = 7;
    /** The belt runs sideways behind the console: five blocks behind it to begin with, farther for what is wide. It is looked for from NEAR to DEEP. */
    public static final int BACK = 5, NEAR = 3, DEEP = 40;
    /** Arms that count for the pace, feet that are kept in mind, how far from the belt a foot may stand, how far the belt is followed to either side. */
    public static final int MAX_ARMS = 8, MAX_FEET = 24, REACH_ARM = 20, FAR = 126;
    /** How much larger than in the shop an arm of the line is when it stands near the belt, and how high the belt lies. */
    public static final float ARM = 2.6f, DECK = 0.25f;
    /** The kinds of machines that are built here: all that drives, flies and floats. */
    public static final Set<String> BUILT = Set.of("tanks", "guns", "cars", "jets", "helis", "navy");
    /** Whether the small shop still builds them too. Read from config/monolith_line.txt. */
    public static volatile boolean shopToo;
    private static final Map<String, Integer> SLOWER = new ConcurrentHashMap<>(Map.of("tanks", 225, "guns", 225, "cars", 50, "jets", 180, "helis", 180, "navy", 200));
    /** For the tests: how many ticks a build takes for somebody who builds without parts. */
    public static volatile int quick = 400;
    /** For the server's owner and for the tests: how many times longer than in the shop this kind takes. */
    public static void slower(String tab, int times) { SLOWER.put(tab, Math.max(1, times)); }

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BELT = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ARMS = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.STRING);
    /** How high over the floor of the console the middle of a ship lies when it has taken the water; 999: it stays on dry land. */
    private static final EntityDataAccessor<Float> SINK = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.FLOAT);
    private static final Map<String, float[]> HULL = new ConcurrentHashMap<>();
    private static final float[] NOTHING = {2.5f, 2.5f, 1.5f};

    /** The clock of the world when the line was last looked after. */
    private long last;
    /** What drives off the belt now, for whom, and how long it still takes. */
    private String rolling = "";
    private UUID rollFor;
    private int roll, count;
    private double spare;

    // what the client shows
    public float rolled, prevRolled, half = 1.8f, length = 6f;
    private int crewAt = -1;
    private String crewFor = "";
    private String armsRead = "";
    private float[][] armsAt = new float[0][];

    public LineEntity(EntityType<? extends LineEntity> type, Level level) { super(type, level); }

    /** Once, when the mod starts: the numbers of the server's owner, written out the first time so that he finds them. */
    public static void config() {
        try {
            Path p = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_line.txt");
            if (!Files.exists(p)) Files.write(p, List.of("# MONOLITH assembly line", "# how many times longer than in the small shop a machine takes on the line with four arms (tanks: 40 s x 225 = 2.5 h)", "tanks=225", "guns=225", "cars=50", "jets=180", "helis=180", "navy=200",
                    "# true: the small shop goes on building what drives, flies and floats", "shop_vehicles=false"), StandardCharsets.UTF_8);
            Set<String> said = new java.util.HashSet<>();
            for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                int e = line.indexOf('=');
                if (e < 1 || line.startsWith("#")) continue;
                String k = line.substring(0, e).trim(), v = line.substring(e + 1).trim();
                said.add(k);
                if (k.equals("shop_vehicles") || k.equals("shop_ground")) shopToo = v.equalsIgnoreCase("true");
                else if (BUILT.contains(k)) SLOWER.put(k, Math.max(1, Math.min(2000, Integer.parseInt(v))));
            }
            List<String> more = new java.util.ArrayList<>();                                 // a file of an older build does not know what the line has learnt to build since
            for (String k : new String[]{"tanks", "guns", "cars", "jets", "helis", "navy"}) if (!said.contains(k)) more.add(k + "=" + SLOWER.get(k));
            if (!more.isEmpty()) { more.add(0, ""); Files.write(p, more, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND); }
        } catch (Exception e) { System.err.println("[monolith] monolith_line.txt: " + e); }
    }

    @Override protected AABB makeBoundingBox(Vec3 p) { return new AABB(p.x - 0.5, p.y, p.z - 0.5, p.x + 0.5, p.y + 1.6, p.z + 0.5); }
    @Override public boolean makes(Workshop.Recipe r) { return BUILT.contains(r.tab()); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 320.0 * 320.0; }                   // a hull on the slip is seen from afar
    @Override public boolean credit() { return true; }
    @Override public int ticks(Workshop.Recipe r, boolean free) { return free ? quick : Math.max(200, r.seconds() * 20 * SLOWER.getOrDefault(r.tab(), 225)); }
    @Override boolean toils() { return entityData.get(MODE) == BUILDS; }
    @Override Item kit() { return MonolithF35B.LINE_ITEM; }

    // ------------------------------------------------------------- what is built of blocks
    public int mode() { return entityData.get(MODE); }
    /** One bit for whether there is a belt, then how far it runs to the left and to the right of the place behind the console, then how far behind the console it lies. */
    public int beltBits() { return entityData.get(BELT); }
    public static int back(int bits) { int b = bits >> 24 & 127; return b == 0 ? BACK : b; }
    public int back() { return back(entityData.get(BELT)); }
    /** How many blocks of belt lie in one row through the place behind the console. */
    public int belt() { int b = entityData.get(BELT); return (b & 1) == 0 ? 0 : (b >> 8 & 255) + (b >> 16 & 255) + 1; }
    /** The middle of the belt, where the work stands, in the frame of the console. */
    public float mid() { int b = entityData.get(BELT); return ((b >> 16 & 255) - (b >> 8 & 255)) / 2f; }
    /** Where the feet of the arms stand, in the frame of the console. */
    public float[][] arms() {
        String s = entityData.get(ARMS);
        if (!s.equals(armsRead)) {
            String[] w = s.isEmpty() ? new String[0] : s.split(";");
            float[][] a = new float[w.length][];
            for (int i = 0; i < w.length; i++) { int c = w[i].indexOf(','); a[i] = new float[]{Integer.parseInt(w[i].substring(0, c)), Integer.parseInt(w[i].substring(c + 1))}; }
            armsAt = a; armsRead = s;
        }
        return armsAt;
    }
    /** 1: it is there, 0: it is not, -1: that part of the world is not loaded and nobody knows. */
    private int is(int x, int z, Block what) {
        Vec3 v = out(x, 0.1, z);
        int bx = Mth.floor(v.x), bz = Mth.floor(v.z);
        if (what == null) return 0;
        if (!level().hasChunk(bx >> 4, bz >> 4)) return -1;
        return level().getBlockState(new BlockPos(bx, Mth.floor(v.y), bz)).getBlock() == what ? 1 : 0;
    }
    /** Counts the belt and, every other time, looks for the feet of the arms. What lies where the world is not loaded stays as it was known. */
    private void scan(boolean feet) {
        Block belt = Army.BLOCKS.get("line_belt"), foot = Army.BLOCKS.get("line_arm");
        int old = entityData.get(BELT), l = 0, r = 0, k, back = 0;
        for (int b = NEAR; b <= DEEP && back == 0; b++) { k = is(0, -b, belt); if (k < 0) return; if (k == 1) back = b; }      // the first row straight behind the console is the belt
        if (back != 0) {
            while (l < FAR && (k = is(-l - 1, -back, belt)) != 0) { if (k < 0) { l = Math.max(l, old >> 8 & 255); break; } l++; }
            while (r < FAR && (k = is(r + 1, -back, belt)) != 0) { if (k < 0) { r = Math.max(r, old >> 16 & 255); break; } r++; }
        }
        entityData.set(BELT, back != 0 ? 1 | l << 8 | r << 16 | back << 24 : 0);
        if (!feet) return;
        StringBuilder b = new StringBuilder();
        int n = 0;
        boolean dark = false;
        if (back != 0) all: for (int x = -l - 1; x <= r + 1; x++) for (int z = -back - REACH_ARM; z <= -back + REACH_ARM; z++) {
            if (Math.abs(z + back) < 2 || x == 0 && z == 0) continue;
            k = is(x, z, foot);
            if (k < 0) { dark = true; break all; }
            if (k == 1) { b.append(x).append(',').append(z).append(';'); if (++n >= MAX_FEET) break all; }
        }
        if (!dark) entityData.set(ARMS, b.toString());
    }
    /**
     * Aircraft and ships do not grow from the floor: sections of them hang under a crane that runs along the belt, come down one after another, the tail first, and are joined
     * where they meet. Into how many a hull is cut; nought for whatever is welded from the floor up.
     */
    public static int parts(Level l, String id) { hull(l, id); return PARTS.getOrDefault(id, 0); }
    private static final Map<String, Integer> PARTS = new ConcurrentHashMap<>();
    /** The share of a section's time in which it comes down; the rest of it is welding. */
    public static final float DOWN = 0.55f;
    /** The place of a joint along the belt, in the frame of the console: nought is the tail. */
    public static float joint(float mid, float[] h, int parts, int k) { return stand(mid, h) - h[1] + (h[0] + h[1]) * k / Math.max(1, parts); }
    /** Which section is being worked on, and how far that has come. */
    public static int section(float done, int parts) { return Math.min(parts - 1, (int) (Math.max(0, done) * parts)); }
    public static float share(float done, int parts) { return Mth.clamp(done * parts - section(done, parts), 0, 1); }
    /** How far ahead of its own middle the nose of this hull reaches, how far behind the tail, and half the width of the body that the arms work on.
     *  Barrels, aerials, wings and whatever else the picture has may hang over. */
    public static float[] hull(Level l, String id) {
        if (id == null || id.isEmpty()) return NOTHING;
        float[] f = HULL.get(id);
        if (f == null) {
            Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(l, EntitySpawnReason.LOAD)).orElse(null);
            double front = 2.5, back = 2.5, wide = 1.5;
            if (e != null) try {
                front = back = wide = Math.max(1, Math.max(e.getBoundingBox().getXsize(), e.getBoundingBox().getZsize()) / 2);
                if (e instanceof ShipEntity s) { front = -s.spec().nose; back = s.spec().tail; wide = s.spec().half; }
                else if (e instanceof Heavy h && h.hullShape() != null && h.hullShape().boxes().length > 0) {
                    double a = 0, b = 0, w = 0, any = 1e9;
                    for (double[] q : h.hullShape().boxes()) {
                        a = Math.max(a, -q[2]); b = Math.max(b, q[5]);
                        double half = Math.max(Math.abs(q[0]), Math.abs(q[3]));
                        any = Math.min(any, half);
                        if (q[3] - q[0] <= q[5] - q[2]) w = Math.max(w, half);                  // what is wider than long is a wing: the arms work on the body
                    }
                    if (a + b > 1) { front = Math.max(0.3, a); back = Math.max(0.3, b); wide = w > 0 ? w : any; }
                }
            } catch (RuntimeException x) { front = Math.max(front, 2.5); back = Math.max(back, 2.5); }
            f = new float[]{(float) front, (float) back, (float) Math.max(0.4, wide)}; double all = front + back;
            PARTS.put(id, e instanceof ShipEntity || e instanceof LunEntity ? Mth.clamp((int) Math.round(all / 7), 5, 14) : e instanceof AircraftEntity ? Mth.clamp((int) Math.round(all / 3.4), 5, 9) : e instanceof HeliEntity ? 4 : 0);
            HULL.put(id, f);
        }
        return f;
    }
    /** How many blocks of belt it wants: the length of its hull and half a block to spare at either end. */
    public static int cells(Level l, String id) { float[] h = hull(l, id); return Math.max(5, Mth.ceil(h[0] + h[1]) + 1); }
    /** Where its own middle stands while it is built, in the frame of the console: the hull lies evenly on the belt. */
    public static float stand(float mid, float[] h) { return mid + (h[1] - h[0]) / 2; }
    /** Where its middle stands when it has left the belt, in the frame of the console: the tail is clear of the last block. */
    public static float exit(int bits, float[] h) { return (bits >> 16 & 255) + 1.5f + h[1]; }
    /** How long the way off the belt takes: a walking pace, eight seconds at least and a minute at most. */
    public static int rolling(int bits, float[] h) { return Mth.clamp((int) ((((bits >> 8 & 255) + (bits >> 16 & 255)) / 2f + 1.5f + (h[0] + h[1]) / 2) / 1.4f * 20), 160, 1200); }
    /** How near to the belt and how far from it a foot may stand so that its arm works on this hull: beside the flank, not under it and not out of reach. */
    public static int[] beside(float[] h) { return new int[]{Mth.ceil(Math.max(2, h[2] + 0.5f)), Mth.floor(h[2] + 4.2f)}; }
    /** How far behind the console the belt has to lie so that this hull stays clear of it. */
    public static int deep(float[] h) { return Math.max(NEAR, Mth.ceil(h[2] + 1.5f)); }
    /** How large the arm on a foot is. Near the belt it is what a tank needs; far from it, where only ships are that wide, it grows into a crane. */
    public static float size(float fz, int back) { float d = Math.abs(fz + back); return ARM * (d <= 6 ? 1 : 1 + (d - 6) * 0.22f); }
    /** Whether an arm on this foot reaches the flank of this hull. */
    public static boolean reaches(float fx, float fz, float mid, int back, float[] h) {
        float d = Math.abs(fz + back);
        int[] may = beside(h);
        return d >= may[0] && d <= may[1] && Math.abs(fx - mid) <= (h[0] + h[1]) / 2 + 3;
    }
    /** How many arms work on what carries this name. */
    public int crew(String id) {
        String key = id + '|' + entityData.get(ARMS) + '|' + entityData.get(BELT);
        if (!key.equals(crewFor)) {
            float[] h = hull(level(), id);
            float mid = mid();
            int n = 0, back = back();
            for (float[] a : arms()) if (reaches(a[0], a[1], mid, back, h)) n++;
            crewAt = Math.min(MAX_ARMS, n); crewFor = key;
        }
        return crewAt;
    }
    /** Four arms are the measure; every arm is a quarter of the pace, eight work twice as fast. */
    public static double pace(int arms) { return Math.max(0, Math.min(MAX_ARMS, arms)) / 4.0; }
    /** How much of what stands on the belt is welded, 0 to 1. */
    public float progress() { return !rolling.isEmpty() ? 1 : jobs.isEmpty() ? 0 : 1 - jobs.get(0).left / (float) Math.max(1, jobs.get(0).total); }

    // -------------------------------------------------------------------- orders
    @Override
    void order(ServerPlayer p, String id, int times, List<Container> from) {
        Workshop.Recipe r = Workshop.ALL.get(id);
        if (r == null || !makes(r) || jobs.size() >= QUEUE) return;
        scan(true);
        int need = cells(level(), id), have = belt();
        if (have < need) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.short", need, have), false); return; }
        if (back() < deep(hull(level(), id))) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.wide", deep(hull(level(), id)), back()), false); return; }
        if (crew(id) == 0) { p.displayClientMessage(armless(id), false); return; }
        boolean free = p.hasInfiniteMaterials();
        Job j = new Job();
        j.id = id; j.times = 1; j.owner = p.getUUID();
        j.total = j.left = ticks(r, free);
        if (!free) j.owed.putAll(r.cost());
        jobs.add(j);
        if (jobs.size() == 1) feed(j, from);
        show();
        level().playSound(null, blockPosition(), net.minecraft.sounds.SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6f, 0.7f);
    }
    /** Why nobody welds: there are no arms at all, or none of them stands where it reaches this hull. */
    private Component armless(String id) {
        int[] may = beside(hull(level(), id));
        return arms().length == 0 ? Component.translatable("gui.monolith_f35b.line.arms") : Component.translatable("gui.monolith_f35b.line.reach", may[0], may[1]);
    }
    /** Takes what is owed and is there. Parts only: the shop makes them, the line puts them together. */
    private void feed(Job j, List<Container> from) {
        if (j.owed.isEmpty()) return;
        Map<Item, Integer> have = Workshop.count(from), give = new LinkedHashMap<>();
        j.owed.forEach((item, n) -> { int g = Math.min(n, have.getOrDefault(item, 0)); if (g > 0) give.put(item, g); });
        if (give.isEmpty()) return;
        Workshop.take(from, give);
        give.forEach((item, g) -> { j.paid.merge(item, g, Integer::sum); if (j.owed.merge(item, -g, Integer::sum) <= 0) j.owed.remove(item); });
    }
    /** Whoever comes to the console hands over what he carries. */
    @Override
    void picture(ServerPlayer p, List<Container> from) {
        if (!jobs.isEmpty() && jobs.get(0).may(p)) feed(jobs.get(0), from);
        super.picture(p, from);
    }
    @Override
    void pack(ServerLevel sl, Player p) {
        if (!rolling.isEmpty()) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.factory.taken"), true); return; }
        super.pack(sl, p);
    }
    @Override
    void show() {
        if (rolling.isEmpty()) { super.show(); return; }
        entityData.set(WORK, rolling); entityData.set(TOTAL, 1); entityData.set(LEFT, 0);
    }

    // ---------------------------------------------------------------------- work
    private static int units(Map<Item, Integer> m) { int n = 0; for (int v : m.values()) n += v; return n; }
    private void mode(int m) { if (entityData.get(MODE) != m) entityData.set(MODE, m); }

    @Override
    void work(ServerLevel sl) {
        long now = sl.getGameTime();
        long dt = last == 0 ? 1 : Math.max(0, Math.min(now - last, 20L * 3600 * 48));
        last = now;
        boolean second = count++ % 20 == 0;
        if (second) scan((count / 20 & 1) == 1 || arms().length == 0);
        if (!rolling.isEmpty()) {                                                        // it leaves the belt; if there is no room or no water it waits at the end of it
            if (roll > 0) roll -= (int) Math.max(1, dt);
            if (roll <= 0 && (roll == 0 || count % 60 == 1)) { roll = -1; leave(sl); if (!rolling.isEmpty()) tell(null); }
            else if (second) tell(null);
            return;
        }
        if (jobs.isEmpty()) { mode(IDLE); if (second) tell(null); return; }
        Job j = jobs.get(0);
        Workshop.Recipe r = Workshop.ALL.get(j.id);
        if (r == null) { jobs.remove(0); show(); return; }
        if (second && !j.owed.isEmpty()) feed(j, stores(null));
        int arms = crew(j.id);
        if (belt() < cells(sl, j.id) || back() < deep(hull(sl, j.id))) { mode(SHORT); if (second) tell(j); return; }
        if (arms == 0) { mode(ARMLESS); if (second) tell(j); return; }
        int floor = j.owed.isEmpty() ? 0 : (int) Math.ceil(j.total * (double) units(j.owed) / Math.max(1, units(r.cost())));   // nothing is welded before its part has come
        spare += dt * pace(arms);
        int step = (int) spare;
        spare -= step;
        if (j.left > floor) j.left = Math.max(floor, j.left - step); else spare = 0;
        mode(j.left > floor || j.left <= 0 ? BUILDS : WAITS);
        if (second) { entityData.set(LEFT, j.left); tell(j); }
        if (j.left <= 0 && j.owed.isEmpty()) {
            jobs.remove(0);
            rolling = j.id; rollFor = j.owner; roll = rolling(entityData.get(BELT), hull(sl, j.id));
            entityData.set(SINK, sink(sl, j.id));
            mode(ROLLS); show(); tell(null);
            sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_FACTORY_DONE, SoundSource.BLOCKS, 1.4f, 0.9f);
        }
    }

    private static Entity born(ServerLevel sl, String id) { return BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(sl, EntitySpawnReason.SPAWN_ITEM_USE)).orElse(null); }
    private Vec3 past(ServerLevel sl, String id) { return out(exit(entityData.get(BELT), hull(sl, id)), 0, -back()); }
    /** How high over the floor of the console the middle of what was built lies once it floats past the end of the belt; 999 if it does not float or there is no water there. */
    private float sink(ServerLevel sl, String id) {
        Vec3 at = past(sl, id);
        if (!sl.hasChunk(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4)) return 999f;
        Entity e = born(sl, id);
        if (e instanceof ShipEntity s) { s.setPos(at.x, getY(), at.z); return s.water(at.x, at.z) ? (float) (s.surface(at.x, at.z) - getY()) : 999f; }
        if (e instanceof LunEntity u) { u.setPos(at.x, getY(), at.z); return u.water(at.x, at.z) ? (float) (sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z)) - 0.11 - 2.2 + com.monolith.f35b.physics.EkranoModel.CG - getY()) : 999f; }
        return 999f;
    }
    /** What the water has to be like, for whoever reads the sign: metres of length, metres of depth. */
    private int[] water = {0, 0};
    /** The water for a hull that is to float past the end of the belt, asked for as the ship's own papers ask: the height at which it is set down, or nothing if there is too little of it.
     *  Where the world is not loaded nobody knows; if that is most of the place, the hull waits on the slip. */
    public static Double afloat(ServerLevel sl, Entity e, double y, Vec3 at, Vec3 nose, int[] water) {
        int good = 0, n = 0, known = 0;
        if (e instanceof ShipEntity s) {
            var k = s.spec();
            s.setPos(at.x, y, at.z);
            double top = s.surface(at.x, at.z), deep = k.type == com.monolith.f35b.physics.Ship.SUB ? k.keel + 0.5 : k.keel * 0.8;
            boolean air = k.type == com.monolith.f35b.physics.Ship.CUSHION;
            for (int i = -4; i <= 4; i++) for (int w = -1; w <= 1; w++) {
                n++;
                double along = i / 4.0 * k.length() / 2, px = at.x + nose.x * along - nose.z * w * k.half * 0.8, pz = at.z + nose.z * along + nose.x * w * k.half * 0.8;
                if (!sl.hasChunk(Mth.floor(px) >> 4, Mth.floor(pz) >> 4)) { good++; continue; }              // what is not loaded is taken to be like the middle
                known++;
                if (Math.abs(s.surface(px, pz) - top) < (air ? 1.6 : 1) && (air || s.water(px, pz) && s.surface(px, pz) - s.ground(px, pz) > deep)) good++;
            }
            water[0] = (int) Math.ceil(k.length()); water[1] = (int) Math.ceil(deep);
            if (known * 2 < n) return Double.NaN;
            return good < n * 0.85 ? null : top;
        }
        if (e instanceof LunEntity u) {
            double top = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(at.x), Mth.floor(at.z));
            u.setPos(at.x, top + com.monolith.f35b.physics.EkranoModel.CG, at.z);
            for (int i = -4; i <= 4; i++) for (int w = -2; w <= 2; w++) {
                n++;
                double px = at.x + nose.x * i * 9 - nose.z * w * 5, pz = at.z + nose.z * i * 9 + nose.x * w * 5;
                if (!sl.hasChunk(Mth.floor(px) >> 4, Mth.floor(pz) >> 4)) { good++; continue; }
                known++;
                if (u.water(px, pz) && u.surface(px, pz) - u.ground(px, pz) > 2.2 && Math.abs(u.surface(px, pz) - top) < 1) good++;
            }
            water[0] = 75; water[1] = 3;
            if (known * 2 < n) return Double.NaN;
            return good < n * 0.9 ? null : top - 0.11 - 2.2 + com.monolith.f35b.physics.EkranoModel.CG;
        }
        return null;
    }

    /** The finished machine itself, past the end of the belt, nose away from it: on the ground, or in the water if it floats. */
    private void leave(ServerLevel sl) {
        String id = rolling;
        Workshop.Recipe r = Workshop.ALL.get(id);
        Vec3 at = past(sl, id), nose = out(1, 0, 0).subtract(out(0, 0, 0));
        if (!sl.hasChunk(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4)) return;               // nobody is there to see it: it waits at the end of the belt
        float yaw = (float) Math.toDegrees(Math.atan2(-nose.x, nose.z));
        Entity e;
        if (r != null && r.item() instanceof com.monolith.f35b.item.AircraftItem || r != null && r.item() instanceof com.monolith.f35b.item.HeliItem) {
            if (!room(sl, at, id)) { mode(BLOCKED); return; }
            e = r.item() instanceof com.monolith.f35b.item.AircraftItem a ? a.put(sl, null, at.x, at.y, at.z) : ((com.monolith.f35b.item.HeliItem) r.item()).put(sl, null, at.x, at.y, at.z);
            if (e instanceof Heavy h && h.rigid() != null) h.rigid().q = Quat.fromYawPitchRoll(yaw, 0, 0);
            if (e instanceof AircraftEntity j) j.writeSynced();
        } else {
            e = born(sl, id);
            if (e instanceof ShipEntity || e instanceof LunEntity) {
                Double top = afloat(sl, e, getY(), at, nose, water);
                if (top == null) { entityData.set(SINK, 999f); mode(DRY); return; }
                if (top.isNaN()) return;
                if (e instanceof ShipEntity s) { s.face(Math.PI - Math.toRadians(yaw)); s.setPos(at.x, top, at.z); s.st.pos = new V3(at.x, top, at.z); }
                else if (e instanceof LunEntity u) { u.face(Math.PI - Math.toRadians(yaw)); u.setPos(at.x, top, at.z); u.st.pos = new V3(u.getX(), u.getY(), u.getZ()); }
            } else if (e != null) {
                if (!room(sl, at, id)) { mode(BLOCKED); return; }
                e.setPos(at.x, at.y + lift(e), at.z);
                if (e instanceof Heavy h && h.rigid() != null) { h.rigid().pos = new V3(e.getX(), e.getY(), e.getZ()); h.rigid().q = Quat.fromYawPitchRoll(yaw, 0, 0); }
                e.setYRot(yaw);
            }
            if (e != null) sl.addFreshEntity(e);
        }
        ServerPlayer p = rollFor == null ? null : sl.getServer().getPlayerList().getPlayer(rollFor);
        if (e != null) {
            com.monolith.f35b.suit.Livery.place(e, p);
            if (p != null) p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.done", e.getName()), false);
            sl.playSound(null, at.x, at.y + 1, at.z, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 0.7f);
        }
        rolling = ""; rollFor = null;
        entityData.set(SINK, 999f);
        mode(jobs.isEmpty() ? IDLE : BUILDS);
        show();
    }
    /** Whether the place past the end of the belt is free for what stands on the ground. */
    private boolean room(ServerLevel sl, Vec3 at, String id) {
        double half = Math.min(3, Math.max(1, hull(sl, id)[2]));
        return sl.noCollision(new AABB(at.x - half, at.y + 0.35, at.z - half, at.x + half, at.y + 2.2, at.z + half));
    }
    /** How high above the ground its middle rides when it stands. */
    private static double lift(Entity e) {
        if (e instanceof TankEntity t) return t.spec().cg;
        if (e instanceof TruckEntity) return com.monolith.f35b.physics.TruckModel.CG;
        try { Object s = e.getClass().getField("spec").get(e); return ((Number) s.getClass().getField("cg").get(s)).doubleValue(); } catch (ReflectiveOperationException | RuntimeException x) { return 0.2; }
    }

    private static String clock(long ticks) { long s = (ticks + 19) / 20; return s / 3600 + ":" + (s / 60 % 60 < 10 ? "0" : "") + s / 60 % 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }
    /** The line says over the console how it stands. */
    private void tell(Job j) {
        int m = entityData.get(MODE);
        Workshop.Recipe r = Workshop.ALL.get(j != null ? j.id : rolling);
        Component what = r == null ? Component.empty() : new ItemStack(r.item()).getHoverName();
        Component c;
        if (m == ROLLS) c = Component.translatable("gui.monolith_f35b.line.out", what);
        else if (m == BLOCKED) c = Component.translatable("gui.monolith_f35b.line.blocked", what);
        else if (m == DRY) c = Component.translatable("gui.monolith_f35b.line.dry", what, water[0], water[1]);
        else if (j == null || r == null) c = Component.translatable("gui.monolith_f35b.line.idle", belt(), arms().length);
        else if (m == SHORT) c = belt() < cells(level(), j.id) ? Component.translatable("gui.monolith_f35b.line.short", cells(level(), j.id), belt()) : Component.translatable("gui.monolith_f35b.line.wide", deep(hull(level(), j.id)), back());
        else if (m == ARMLESS) c = armless(j.id);
        else if (m == WAITS) {
            MutableComponent l = Component.empty();
            int k = 0;
            for (var e : j.owed.entrySet()) { if (k++ > 0) l.append(", "); l.append(new ItemStack(e.getKey()).getHoverName()).append(" ×" + e.getValue()); }
            c = Component.translatable("gui.monolith_f35b.line.wait", what, l);
        } else c = Component.translatable("gui.monolith_f35b.line.work", what, (int) (100 - 100L * j.left / Math.max(1, j.total)), clock((long) (j.left / Math.max(0.01, pace(crew(j.id))))));
        setCustomName(c);
        setCustomNameVisible(true);
    }

    // -------------------------------------------------------------------- client
    @Override
    void look() {
        super.look();
        prevRolled = rolled;
        int m = entityData.get(MODE);
        rolled = !shown.isEmpty() && (m == ROLLS || m == BLOCKED || m == DRY) ? Math.min(1, rolled + 1f / rolling(entityData.get(BELT), hull(level(), shown))) : 0;
        if (rolled == 0) prevRolled = 0;
    }
    /** How high the seam is that the arms weld, over the floor that the console stands on. */
    public float seam() { return DECK + Math.max(0.25f, height * done); }
    /** Where the torch of an arm points, in the frame of the console: at the flank that the arm stands by, on the seam, wandering along it; no farther than the arm is long. */
    public static float[] tip(int i, float ax, float az, float clock, float mid, int back, float[] h, float seam) { return tip(i, ax, az, clock, mid, back, h, seam, Float.NaN); }
    /** @param joint where two sections meet along the belt: there all of them weld, up and down the flank; no number: along the seam as before */
    public static float[] tip(int i, float ax, float az, float clock, float mid, int back, float[] h, float seam, float joint) {
        float size = size(az, back), shoulder = 1 + 0.38f * size, side = az > -back ? 1 : -1, reach = Math.max(1.2f, (h[0] + h[1]) / 2 - 0.3f);
        float x = Mth.clamp(ax + 0.5f * size * (float) Math.sin(clock * 1.1f + i * 2.1f), mid - reach, mid + reach), y = seam + 0.12f * (float) Math.sin(clock * 2.3f + i); if (!Float.isNaN(joint)) { x = joint + 0.25f * (float) Math.sin(clock * 1.1f + i * 2.1f); y = DECK + Math.max(0.3f, seam - DECK) * (0.5f + 0.42f * (float) Math.sin(clock * 0.8f + i * 1.9f)); }
        float z = -back + side * Math.max(0.35f, h[2] - 0.1f);
        float dx = x - ax, dy = y - shoulder, dz = z - az, flat = (float) Math.hypot(dx, dz);
        float r = flat / size - 0.213f, v = dy / size + 0.149f, d = (float) Math.hypot(r, v);        // as the two links and the bent wrist of the arm see it
        if (d > 1.34f) {
            r *= 1.34f / d; v *= 1.34f / d;
            float k = flat < 1e-3f ? 0 : Math.max(0, r + 0.213f) * size / flat;
            dx *= k; dz *= k; dy = (v - 0.149f) * size;
        }
        return new float[]{ax + dx, shoulder + dy, az + dz};
    }
    /** How high over the floor of the console the middle of a ship lies once it floats; 999 on dry land. */
    public float sunk() { return entityData.get(SINK); }
    @Override
    void sparks() {
        if (shown.isEmpty()) return;
        float[][] a = arms();
        float[] h = hull(level(), shown);
        float mid = mid();
        int back = back(), parts = parts(level(), shown); float at = parts == 0 ? Float.NaN : joint(mid, h, parts, section(done, parts)); if (parts > 0 && share(done, parts) < DOWN) return;       // it still hangs on the crane
        for (int i = 0; i < a.length; i++) {
            if ((int) (clock * 1.3f + i * 1.7f) % 3 == 0 || !reaches(a[i][0], a[i][1], mid, back, h)) continue;
            float[] t = parts == 0 ? tip(i, a[i][0], a[i][1], clock, mid, back, h, seam()) : tip(i, a[i][0], a[i][1], clock, mid, back, h, DECK + height, at); if (parts > 0 && Math.abs(t[0] - at) > 1.3f) continue;
            Vec3 v = out(t[0], t[1], t[2]);
            float big = size(a[i][1], back) / ARM;                                               // a crane throws more sparks, and farther
            for (int k = 0; k < 1 + Math.round(big); k++) level().addParticle(Fx.ELECTRIC_SPARK, v.x, v.y, v.z, random.nextGaussian() * 0.14 * big, (0.05 + random.nextFloat() * 0.14) * big, random.nextGaussian() * 0.14 * big);
            if (random.nextInt(20) == 0) level().addParticle(Fx.WHITE_SMOKE, v.x, v.y, v.z, 0, 0.03, 0);
        }
    }

    // ---------------------------------------------------------------------- save
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MODE, IDLE); b.define(BELT, 0); b.define(ARMS, ""); b.define(SINK, 999f); }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putString("line_clock", Long.toString(last));
        o.putString("line_rolling", rolling);
        o.putInt("line_roll", roll);
        o.putString("line_for", rollFor == null ? "" : rollFor.toString());
        o.putInt("line_belt", entityData.get(BELT));
        o.putString("line_arms", entityData.get(ARMS));
        o.putString("line_sink", Float.toString(entityData.get(SINK)));
        o.putInt("line_owed", jobs.size());
        for (int i = 0; i < jobs.size(); i++) {
            StringBuilder b = new StringBuilder();
            jobs.get(i).owed.forEach((item, n) -> b.append(BuiltInRegistries.ITEM.getKey(item)).append('=').append(n).append(' '));
            o.putString("line_owed" + i, b.toString().trim());
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput n) {
        super.readAdditionalSaveData(n);
        try { last = Long.parseLong(n.getStringOr("line_clock", "0")); } catch (NumberFormatException e) { last = 0; }
        rolling = n.getStringOr("line_rolling", "");
        roll = n.getIntOr("line_roll", 0);
        try { String w = n.getStringOr("line_for", ""); rollFor = w.isEmpty() ? null : UUID.fromString(w); } catch (IllegalArgumentException e) { rollFor = null; }
        entityData.set(BELT, n.getIntOr("line_belt", 0));
        entityData.set(ARMS, n.getStringOr("line_arms", ""));
        try { entityData.set(SINK, Float.parseFloat(n.getStringOr("line_sink", "999"))); } catch (NumberFormatException e) { entityData.set(SINK, 999f); }
        if (!rolling.isEmpty()) entityData.set(MODE, ROLLS);
        for (int i = 0, k = Math.min(jobs.size(), n.getIntOr("line_owed", 0)); i < k; i++) try {
            Job j = jobs.get(i);
            for (String w : n.getStringOr("line_owed" + i, "").split(" ")) {
                int e = w.indexOf('=');
                if (e < 1) continue;
                int c = Integer.parseInt(w.substring(e + 1));
                BuiltInRegistries.ITEM.getOptional(Identifier.parse(w.substring(0, e))).ifPresent(item -> j.owed.put(item, c));
            }
        } catch (RuntimeException ignored) { }
        show();
    }
}
