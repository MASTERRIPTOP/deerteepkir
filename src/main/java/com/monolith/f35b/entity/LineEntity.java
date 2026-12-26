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
 * and the arms work. The clock of the world keeps the time, so the work goes on while nobody is near. When it is done it drives off the end of the belt.
 */
public class LineEntity extends FactoryEntity {
    public static final int IDLE = 0, BUILDS = 1, WAITS = 2, ROLLS = 3, SHORT = 4, ARMLESS = 5, BLOCKED = 6;
    /** The belt runs sideways this far behind the console. */
    public static final int BACK = 5;
    public static final int ROLLING = 160, MAX_ARMS = 8, REACH_ARM = 4;
    /** How much larger than in the shop an arm of the line is. */
    public static final float ARM = 2.6f, DECK = 0.25f;
    /** The kinds of machines that are built here. */
    public static final Set<String> GROUND = Set.of("tanks", "guns", "cars");
    /** Whether the small shop still builds them too. Read from config/monolith_line.txt. */
    public static volatile boolean shopGround;
    private static final Map<String, Integer> SLOWER = new ConcurrentHashMap<>(Map.of("tanks", 225, "guns", 225, "cars", 50));
    /** For the server's owner and for the tests: how many times longer than in the shop this kind takes. */
    public static void slower(String tab, int times) { SLOWER.put(tab, Math.max(1, times)); }

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> BELT = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<String> ARMS = SynchedEntityData.defineId(LineEntity.class, EntityDataSerializers.STRING);
    private static final Map<String, Float> SPAN = new ConcurrentHashMap<>();

    /** The clock of the world when the line was last looked after. */
    private long last;
    /** What drives off the belt now, for whom, and how long it still takes. */
    private String rolling = "";
    private UUID rollFor;
    private int roll, count;
    private double spare;

    // what the client shows
    public float rolled, prevRolled, half = 1.8f, length = 6f;
    private String armsRead = "";
    private float[][] armsAt = new float[0][];

    public LineEntity(EntityType<? extends LineEntity> type, Level level) { super(type, level); }

    /** Once, when the mod starts: the numbers of the server's owner, written out the first time so that he finds them. */
    public static void config() {
        try {
            Path p = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_line.txt");
            if (!Files.exists(p)) Files.write(p, List.of("# MONOLITH assembly line", "# how many times longer than in the small shop a machine takes on the line (tanks: 40 s x 225 = 2.5 h)", "tanks=225", "guns=225", "cars=50",
                    "# true: the small shop goes on building the machines that drive", "shop_ground=false"), StandardCharsets.UTF_8);
            for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                int e = line.indexOf('=');
                if (e < 1 || line.startsWith("#")) continue;
                String k = line.substring(0, e).trim(), v = line.substring(e + 1).trim();
                if (k.equals("shop_ground")) shopGround = v.equalsIgnoreCase("true");
                else if (GROUND.contains(k)) SLOWER.put(k, Math.max(1, Math.min(2000, Integer.parseInt(v))));
            }
        } catch (Exception e) { System.err.println("[monolith] monolith_line.txt: " + e); }
    }

    @Override protected AABB makeBoundingBox(Vec3 p) { return new AABB(p.x - 0.5, p.y, p.z - 0.5, p.x + 0.5, p.y + 1.6, p.z + 0.5); }
    @Override public boolean makes(Workshop.Recipe r) { return GROUND.contains(r.tab()); }
    @Override public boolean credit() { return true; }
    @Override public int ticks(Workshop.Recipe r, boolean free) { return free ? 400 : Math.max(200, r.seconds() * 20 * SLOWER.getOrDefault(r.tab(), 225)); }
    @Override boolean toils() { return entityData.get(MODE) == BUILDS; }
    @Override Item kit() { return MonolithF35B.LINE_ITEM; }

    // ------------------------------------------------------------- what is built of blocks
    public int mode() { return entityData.get(MODE); }
    public int beltBits() { return entityData.get(BELT); }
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
    private boolean is(int x, int z, Block what) {
        Vec3 v = out(x, 0.1, z);
        int bx = Mth.floor(v.x), bz = Mth.floor(v.z);
        return what != null && level().hasChunk(bx >> 4, bz >> 4) && level().getBlockState(new BlockPos(bx, Mth.floor(v.y), bz)).getBlock() == what;
    }
    /** Counts the belt and looks for the arms. */
    private void scan() {
        Block belt = Army.BLOCKS.get("line_belt"), foot = Army.BLOCKS.get("line_arm");
        int l = 0, r = 0, n = 0;
        boolean has = is(0, -BACK, belt);
        if (has) { while (l < 48 && is(-l - 1, -BACK, belt)) l++; while (r < 48 && is(r + 1, -BACK, belt)) r++; }
        StringBuilder b = new StringBuilder();
        if (has) for (int x = -l - 1; x <= r + 1 && n < MAX_ARMS; x++) for (int z = -BACK - REACH_ARM; z <= -BACK + REACH_ARM && n < MAX_ARMS; z++) if (Math.abs(z + BACK) >= 2 && is(x, z, foot)) { b.append(x).append(',').append(z).append(';'); n++; }
        entityData.set(BELT, has ? 1 | l << 8 | r << 16 : 0);
        entityData.set(ARMS, b.toString());
    }
    /** How wide the thing is that carries this name; its nose and tail may hang over. */
    public static float span(Level l, String id) {
        Float f = SPAN.get(id);
        if (f == null) {
            Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(l, EntitySpawnReason.LOAD)).orElse(null);
            f = e == null ? 5f : (float) Math.max(e.getBoundingBox().getXsize(), e.getBoundingBox().getZsize());
            SPAN.put(id, f);
        }
        return f;
    }
    /** How many blocks of belt it wants. */
    public static int cells(Level l, String id) { return Math.max(5, Mth.ceil(span(l, id)) + 2); }
    /** Where it stands when it has driven off, in the frame of the console. */
    public static float exit(int bits, float span) { return (bits >> 16 & 255) + 1.5f + span / 2; }
    /** Four arms are the measure; every arm is a quarter of the pace, eight work twice as fast. */
    public static double pace(int arms) { return Math.max(0, Math.min(MAX_ARMS, arms)) / 4.0; }
    /** How much of what stands on the belt is welded, 0 to 1. */
    public float progress() { return !rolling.isEmpty() ? 1 : jobs.isEmpty() ? 0 : 1 - jobs.get(0).left / (float) Math.max(1, jobs.get(0).total); }

    // -------------------------------------------------------------------- orders
    @Override
    void order(ServerPlayer p, String id, int times, List<Container> from) {
        Workshop.Recipe r = Workshop.ALL.get(id);
        if (r == null || !makes(r) || jobs.size() >= QUEUE) return;
        scan();
        int need = cells(level(), id), have = belt();
        if (have < need) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.short", need, have), false); return; }
        if (arms().length == 0) { p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.arms"), false); return; }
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
        if (second) scan();
        if (!rolling.isEmpty()) {                                                        // it drives off; if the apron is taken it waits at the end of the belt
            if (roll > 0) roll -= (int) Math.max(1, dt);
            if (roll <= 0 && (second || roll == 0)) { roll = -1; leave(sl); }
            if (second && !rolling.isEmpty()) tell(null);
            return;
        }
        if (jobs.isEmpty()) { mode(IDLE); if (second) tell(null); return; }
        Job j = jobs.get(0);
        Workshop.Recipe r = Workshop.ALL.get(j.id);
        if (r == null) { jobs.remove(0); show(); return; }
        if (second && !j.owed.isEmpty()) feed(j, stores(null));
        int arms = arms().length;
        if (belt() < cells(sl, j.id)) { mode(SHORT); if (second) tell(j); return; }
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
            rolling = j.id; rollFor = j.owner; roll = ROLLING;
            mode(ROLLS); show(); tell(null);
            sl.playSound(null, getX(), getY() + 1, getZ(), MonolithF35B.SND_FACTORY_DONE, SoundSource.BLOCKS, 1.4f, 0.9f);
        }
    }

    /** The finished machine itself, at the end of the belt, nose away from it. */
    private void leave(ServerLevel sl) {
        String id = rolling;
        Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(sl, EntitySpawnReason.SPAWN_ITEM_USE)).orElse(null);
        if (e == null) { rolling = ""; show(); return; }
        Vec3 at = out(exit(entityData.get(BELT), span(sl, id)), 0, -BACK), nose = out(1, 0, 0).subtract(out(0, 0, 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-nose.x, nose.z));
        e.setPos(at.x, at.y + lift(e), at.z);
        e.setYRot(yaw);
        if (!sl.noCollision(e.getBoundingBox().deflate(0.25, 0.05, 0.25).move(0, 0.3, 0))) { mode(BLOCKED); return; }
        if (e instanceof Heavy h && h.rigid() != null) { h.rigid().pos = new V3(e.getX(), e.getY(), e.getZ()); h.rigid().q = Quat.fromYawPitchRoll(yaw, 0, 0); }
        sl.addFreshEntity(e);
        ServerPlayer p = rollFor == null ? null : sl.getServer().getPlayerList().getPlayer(rollFor);
        com.monolith.f35b.suit.Livery.place(e, p);
        if (p != null) p.displayClientMessage(Component.translatable("gui.monolith_f35b.line.done", e.getName()), false);
        sl.playSound(null, at.x, at.y + 1, at.z, net.minecraft.sounds.SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1f, 0.7f);
        rolling = ""; rollFor = null;
        mode(jobs.isEmpty() ? IDLE : BUILDS);
        show();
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
        else if (j == null || r == null) c = Component.translatable("gui.monolith_f35b.line.idle", belt(), arms().length);
        else if (m == SHORT) c = Component.translatable("gui.monolith_f35b.line.short", cells(level(), j.id), belt());
        else if (m == ARMLESS) c = Component.translatable("gui.monolith_f35b.line.arms");
        else if (m == WAITS) {
            MutableComponent l = Component.empty();
            int k = 0;
            for (var e : j.owed.entrySet()) { if (k++ > 0) l.append(", "); l.append(new ItemStack(e.getKey()).getHoverName()).append(" ×" + e.getValue()); }
            c = Component.translatable("gui.monolith_f35b.line.wait", what, l);
        } else c = Component.translatable("gui.monolith_f35b.line.work", what, (int) (100 - 100L * j.left / Math.max(1, j.total)), clock((long) (j.left / Math.max(0.01, pace(arms().length)))));
        setCustomName(c);
        setCustomNameVisible(true);
    }

    // -------------------------------------------------------------------- client
    @Override
    void look() {
        super.look();
        prevRolled = rolled;
        rolled = entityData.get(MODE) == ROLLS || entityData.get(MODE) == BLOCKED ? Math.min(1, rolled + 1f / ROLLING) : 0;
        if (rolled == 0) prevRolled = 0;
    }
    /** How high the seam is that the arms weld, over the floor that the console stands on. */
    public float seam() { return DECK + Math.max(0.25f, height * done); }
    /** Where the torch of an arm points, in the frame of the console: at the flank that the arm stands by, on the seam, wandering along it. */
    public static float[] tip(int i, float ax, float az, float clock, float mid, float half, float length, float seam) {
        float side = az > -BACK ? 1 : -1, reach = Math.max(1.2f, length / 2 - 0.3f);
        float x = Mth.clamp(ax + 1.3f * (float) Math.sin(clock * 1.1f + i * 2.1f), mid - reach, mid + reach);
        return new float[]{x, seam + 0.12f * (float) Math.sin(clock * 2.3f + i), -BACK + side * Math.max(0.35f, half - 0.12f)};
    }
    @Override
    void sparks() {
        float[][] a = arms();
        for (int i = 0; i < a.length; i++) {
            if ((int) (clock * 1.3f + i * 1.7f) % 3 == 0) continue;
            float[] t = tip(i, a[i][0], a[i][1], clock, mid(), half, length, seam());
            Vec3 v = out(t[0], t[1], t[2]);
            for (int k = 0; k < 2; k++) level().addParticle(Fx.ELECTRIC_SPARK, v.x, v.y, v.z, random.nextGaussian() * 0.14, 0.05 + random.nextFloat() * 0.14, random.nextGaussian() * 0.14);
            if (random.nextInt(20) == 0) level().addParticle(Fx.WHITE_SMOKE, v.x, v.y, v.z, 0, 0.03, 0);
        }
    }

    // ---------------------------------------------------------------------- save
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { super.defineSynchedData(b); b.define(MODE, IDLE); b.define(BELT, 0); b.define(ARMS, ""); }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putString("line_clock", Long.toString(last));
        o.putString("line_rolling", rolling);
        o.putInt("line_roll", roll);
        o.putString("line_for", rollFor == null ? "" : rollFor.toString());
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
