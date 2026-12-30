package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.FlightModel;
import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.V3;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import com.monolith.f35b.mixin.LevelThingsAt;
import com.monolith.f35b.mixin.ThingsAt;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The world of the map is a ring both ways: whoever goes past its edge is put to the same place on the other side, one lap away, where the land is the same. For
 * somebody at the controls that has to be nothing at all. So such a jump is told from every other: it moves places and nothing else, not speed, not the way things
 * lie, not what is known of the way so far; words said on one side and heard on the other are taken for what they mean; and everything that belongs together goes at
 * once, the machine, those who sit in it, those who walk about in its hold, what is chained down there, what stands on the deck and what hangs on the rope.
 */
public final class Lap {
    public static final int SIZE = 16384;
    /** The other side of a jump is known to somebody who hears of it late by so many metres. */
    private static final double SLACK = 160;

    /** This place on the side where {@code ref} is. */
    public static double near(double v, double ref) { double d = v - ref; return Math.abs(d) > SIZE / 2.0 ? v - SIZE * Math.rint(d / SIZE) : v; }
    public static V3 near(Entity e, double x, double y, double z) { return new V3(near(x, e.getX()), y, near(z, e.getZ())); }

    /** Whether this world repeats itself: the one the map makes does. */
    public static boolean ring(ServerLevel l) { return l.getChunkSource().getGenerator().getClass().getName().equals("com.monolith.world.LoopGenerator"); }
    /** Where somebody who goes on to there comes out. */
    public static double home(ServerLevel l, double v) { return Math.abs(v) > SIZE / 2.0 + 24 && ring(l) ? v - Math.signum(v) * SIZE : v; }

    /** The lap between two places, null if it is any other way. */
    public static V3 of(double fx, double fy, double fz, double tx, double ty, double tz) {
        double nx = Math.rint((tx - fx) / SIZE), nz = Math.rint((tz - fz) / SIZE);
        if (nx == 0 && nz == 0 || Math.abs(nx) > 1 || Math.abs(nz) > 1) return null;
        return Math.abs(tx - fx - nx * SIZE) > SLACK || Math.abs(tz - fz - nz * SIZE) > SLACK || Math.abs(ty - fy) > SLACK ? null : new V3(nx * SIZE, 0, nz * SIZE);
    }
    public static V3 of(V3 a, V3 b) { return of(a.x, a.y, a.z, b.x, b.y, b.z); }
    public static V3 of(Entity e, Vec3 to) { return of(e.getX(), e.getY(), e.getZ(), to.x, to.y, to.z); }

    /** Everything about it goes one lap on: where it is, where it was a tick ago, what it remembers of its way, and whoever sits in it. */
    public static void shift(Entity e, V3 d) { put(e, d, true); }
    /** Only the picture: the way it is shown on is on the other side already. */
    static void place(Entity e, V3 d) { put(e, d, false); }
    private static void put(Entity e, V3 d, boolean way) {
        double xo = e.xo, zo = e.zo, xOld = e.xOld, zOld = e.zOld;
        e.setPos(e.getX() + d.x, e.getY(), e.getZ() + d.z);
        e.xo = xo + d.x; e.zo = zo + d.z; e.xOld = xOld + d.x; e.zOld = zOld + d.z;
        if (e instanceof Heavy h) h.solid().lap(d, way);
        for (Entity p : e.getPassengers()) put(p, d, way);
    }
    /** A whole machine with all that is in it, on the screen of somebody who is in it. */
    public static void whole(Heavy h, V3 d) { shift(h.self(), d); LashEntity.lap(h.self(), d); Matter.lap(h, d); }
    static void hold(HeliModel.State s, V3 d) { s.holdX += d.x; s.holdZ += d.z; }

    // ================================================================== this player's own side
    private static volatile long crossed;
    /** This player has just gone over: the land ahead has been the same for the whole way and is only on its way to him again. */
    public static boolean fresh() { return System.nanoTime() - crossed < 5_000_000_000L; }
    public static void cross() { crossed = System.nanoTime(); }

    // ================================================================== the server: who goes along
    /** Whoever went over together keeps seeing each other, although the land they have come to has not been sent yet. */
    private record Company(int until, Set<Integer> things) { }
    private static final Map<UUID, Company> WITH = new HashMap<>();
    private static List<Entity> aboard = List.of();
    private static boolean going;

    /** A machine is about to be put somewhere else. @return the lap, or null */
    public static V3 leave(Heavy h, Vec3 to) {
        Entity e = h.self();
        V3 d = of(e, to);
        if (d == null || !(e.level() instanceof ServerLevel)) return null;
        List<Entity> l = new ArrayList<>(Matter.aboard(h));
        for (Heavy o : Solid.all(e.level())) if (o != h && !o.self().isPassenger() && of(e, o.self().position()) == null && (o.solid().on(e) || h.solid().tied(o))) l.add(o.self());
        aboard = l;
        return d;
    }
    /** It is there: the rest follows in the same moment. */
    public static void arrive(Heavy h, V3 d) {
        List<Entity> l = aboard; aboard = List.of();
        Entity e = h.self();
        h.solid().lap(d, true);
        boolean first = !going; going = true;
        try {
            for (Entity o : l) if (!o.isRemoved() && of(e, o.position()) != null) o.teleportTo((ServerLevel) e.level(), o.getX() + d.x, o.getY(), o.getZ() + d.z, Relative.union(Relative.DELTA, Relative.ROTATION), 0, 0, false);
        } finally { if (first) going = false; }
        Set<Integer> things = new HashSet<>(); things.add(e.getId()); for (Entity o : l) things.add(o.getId());
        Set<ServerPlayer> who = new HashSet<>(); men(e, who); for (Entity o : l) men(o, who);
        LashEntity.freight(e, things, who);
        int now = ((ServerLevel) e.level()).getServer().getTickCount();
        WITH.values().removeIf(c -> c.until < now);
        for (ServerPlayer p : who) { Company c = WITH.get(p.getUUID()); if (c != null) things.addAll(c.things); WITH.put(p.getUUID(), new Company(now + 80, things)); }
    }
    static void men(Entity e, Set<ServerPlayer> to) { if (e instanceof ServerPlayer p) to.add(p); for (Entity r : e.getIndirectPassengers()) if (r instanceof ServerPlayer p) to.add(p); }

    /** Somebody on foot in a machine that is still on this side: he waits for it. */
    public static boolean waits(ServerPlayer p, Vec3 to) { return !going && of(p, to) != null && Matter.in(p); }

    /** Whether it stays in this player's sight whatever has become of the land under it. */
    public static boolean keeps(ServerPlayer p, Entity e) {
        if (p.isPassenger() && p.getRootVehicle() == e.getRootVehicle()) return true;
        Company c = WITH.isEmpty() ? null : WITH.get(p.getUUID());
        if (c != null && c.until >= p.level().getServer().getTickCount() && c.things.contains(e.getId())) return true;
        Heavy h = machine(p);
        return h != null && h == machine(e);
    }
    /** The machine somebody or something is in: at the controls, on a seat, on foot in the hold, chained down there, or in something that is chained down there. */
    public static Heavy machine(Entity e) {
        if (e instanceof LashEntity a) return a.carrier();
        if (e.getRootVehicle() instanceof Heavy h) return h.solid().lashed() && h.solid().lash() != null && h.solid().lash().carrier() != null ? h.solid().lash().carrier() : h;
        return Matter.machine(e);
    }
    private static final Map<UUID, double[]> LATE = new HashMap<>();
    /** He has gone over on foot, or in a machine he walks about in: his first words from there may come from a good way on, seventy metres in all, and many at once. */
    public static boolean late(ServerPlayer p, double far) {
        double[] t = LATE.isEmpty() ? null : LATE.get(p.getUUID());
        if (t == null) return false;
        if (t[0] < p.level().getServer().getTickCount()) { LATE.remove(p.getUUID()); return false; }
        if (far > t[1]) return false;
        if (far > 5) t[1] -= far;
        return true;
    }

    // ================================================================== the server: nothing falls asleep under a player
    /**
     * What stands on land that is not there yet is taken out of the game until it is, and then it is a new thing to everybody, without speed: a plane would stop in the
     * air and fall. So a machine with a player in it stays in the game whatever has become of the land. The game asks for this at every step from one piece of land to the
     * next and counts on it that nothing changes in between: so it is only ever set where it makes no difference, and where it is taken back it is made good at once.
     */
    private static final Set<Entity> AWAKE = Collections.newSetFromMap(new IdentityHashMap<>());
    public static boolean awake(Entity e) { return !AWAKE.isEmpty() && AWAKE.contains(e); }
    private static void add(Entity e, Set<Entity> to) { to.add(e); for (Entity r : e.getIndirectPassengers()) if (!(r instanceof Player)) to.add(r); }
    private static void watch(MinecraftServer s) {
        Set<Entity> want = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            Heavy h = machine(p);
            if (h != null && !want.contains(h.self())) { add(h.self(), want); for (Entity e : LashEntity.freight(h.self())) add(e, want); }
        }
        for (Iterator<Entity> i = AWAKE.iterator(); i.hasNext(); ) {
            Entity e = i.next();
            if (!e.isRemoved() && want.contains(e)) continue;
            i.remove();
            if (e.isRemoved() || !(e.level() instanceof ServerLevel l)) continue;
            ThingsAt t = (ThingsAt) ((LevelThingsAt) l).monolith$things(); Visibility v = t.monolith$land().get(e.chunkPosition().toLong());
            if (!v.isTicking()) t.monolith$rest(e);
            if (!v.isAccessible()) t.monolith$hide(e);
        }
        for (Entity e : want) if (!e.isRemoved() && !AWAKE.contains(e) && e.level() instanceof ServerLevel l && ((LevelThingsAt) l).monolith$things().canPositionTick(e.chunkPosition())) AWAKE.add(e);
    }

    // ================================================================== the server: the land over there is ready before he comes
    private static final TicketType OVER = Registry.register(BuiltInRegistries.TICKET_TYPE, MonolithF35B.id("over"), new TicketType(60L, TicketType.FLAG_LOADING));
    // ================================================================== the server: the land a shell comes to
    private static final TicketType WAY = Registry.register(BuiltInRegistries.TICKET_TYPE, MonolithF35B.id("way"), new TicketType(60L, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION));
    /**
     * Things are to happen there for a while, although no player is near.
     * @param fetch land that nobody has with him is sent for; otherwise only what somebody can see is woken
     * @return false: there is no land like that, or nobody sees it
     */
    static boolean wake(ServerLevel l, Vec3 at, boolean fetch) {
        if (!l.isInWorldBounds(net.minecraft.core.BlockPos.containing(at.x, 0, at.z)) || ring(l) && Math.max(Math.abs(at.x), Math.abs(at.z)) > SIZE / 2.0 + 200) return false;
        if (fetch) { Strikes.ticket(l, at.x, at.z, 3); return true; }
        double far = l.getServer().getPlayerList().getViewDistance() * 16 + 8; boolean seen = false; for (ServerPlayer p : l.players()) if (Math.abs(p.getX() - at.x) < far && Math.abs(p.getZ() - at.z) < far) { seen = true; break; }
        if (seen) l.getChunkSource().addTicketWithRadius(WAY, new ChunkPos(Mth.floor(at.x) >> 4, Mth.floor(at.z) >> 4), 2); return seen;
    }

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Lap::tick);
        ServerTickEvents.END_SERVER_TICK.register(Lap::watch);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { AWAKE.clear(); WITH.clear(); LATE.clear(); KNOWN.clear(); });
    }
    /** How fast something really goes over the land, blocks a second. */
    private static V3 pace(ServerPlayer p) {
        Entity e = p.getRootVehicle();
        if (e instanceof AircraftEntity a) return a.st.vel.mul(FlightModel.worldScale(a.st.vel.len()));
        if (e instanceof Heavy h) return h.rigid().speed3();
        Vec3 v = p.getKnownMovement(); return new V3(v.x * 20, v.y * 20, v.z * 20);
    }
    private static void tick(MinecraftServer s) {
        if (s.getTickCount() % 10 != 4) return;
        for (ServerLevel l : s.getAllLevels()) {
            if (l.players().isEmpty() || !ring(l)) continue;
            for (ServerPlayer p : l.players()) {
                double x = p.getX(), z = p.getZ(), far = SIZE / 2.0 + 24;
                V3 v = pace(p);
                double t = Math.min(over(x, v.x, far), over(z, v.z, far));
                if (t > 6) continue;
                double nx = x + v.x * (t + 0.5), nz = z + v.z * (t + 0.5); if (Math.abs(nx) > far - 40) nx -= Math.signum(nx) * SIZE; if (Math.abs(nz) > far - 40) nz -= Math.signum(nz) * SIZE;
                int r = Math.min(s.getPlayerList().getViewDistance(), Math.max(2, p.requestedViewDistance())) + 1;
                l.getChunkSource().addTicketWithRadius(OVER, new ChunkPos(Mth.floor(nx) >> 4, Mth.floor(nz) >> 4), r);
            }
        }
    }
    /** Seconds until the edge is passed that way. */
    private static double over(double at, double v, double far) { return Math.abs(at) > far - 40 ? 0 : Math.abs(v) < 0.5 ? 99 : (Math.signum(v) * far - at) / v; }

    // ================================================================== the server: which land first
    private record Known(int until, LongOpenHashSet land) { }
    private static final Map<UUID, Known> KNOWN = new HashMap<>();
    /** He goes over: the land he has been sent is the land over there as well, so that can wait. */
    public static void knows(ServerPlayer p, Vec3 to) {
        V3 d = of(p, to);
        if (d == null || p.connection == null) return;
        int sx = (int) d.x >> 4, sz = (int) d.z >> 4, now = p.level().getServer().getTickCount();
        LongOpenHashSet l = new LongOpenHashSet();
        p.getChunkTrackingView().forEach(c -> { if (!p.connection.chunkSender.isPending(c.toLong())) l.add(ChunkPos.asLong(c.x + sx, c.z + sz)); });
        KNOWN.values().removeIf(k -> k.until < now); KNOWN.put(p.getUUID(), new Known(now + 400, l));
        LATE.put(p.getUUID(), new double[]{now + 50, 70});
    }
    /** The next {@code n} pieces of land for him out of those that wait, or null when the game's own order will do: what lies before somebody fast comes first, what he knows already last. */
    public static List<Long> first(ServerPlayer p, ChunkPos at, LongSet all, int n) {
        Known k = KNOWN.isEmpty() ? null : KNOWN.get(p.getUUID());
        if (k != null && k.until < p.level().getServer().getTickCount()) { KNOWN.remove(p.getUUID()); k = null; }
        Entity e = p.getRootVehicle(); double vx, vz;
        if (e instanceof Heavy h) { V3 v = h.rigid().speed3(); vx = v.x; vz = v.z; } else { Vec3 v = p.getKnownMovement(); vx = v.x * 20; vz = v.z * 20; }
        double sp = Math.hypot(vx, vz);
        if (k == null && sp < 16 || n < 1) return null;
        final double ux = sp < 1 ? 0 : vx / sp, uz = sp < 1 ? 0 : vz / sp, lean = Math.min(0.75, sp / 60); final LongOpenHashSet had = k == null ? null : k.land;
        return all.longStream().boxed().collect(com.google.common.collect.Comparators.least(n, java.util.Comparator.comparingDouble((Long c) -> {
            double x = ChunkPos.getX(c) - at.x, z = ChunkPos.getZ(c) - at.z, r = Math.sqrt(x * x + z * z);
            return r * r * (r < 2 ? 0.2 : 1 - lean * (x * ux + z * uz) / r) + (had != null && had.contains(c.longValue()) ? 1e6 : 0);
        })));
    }

    private Lap() { }
}
