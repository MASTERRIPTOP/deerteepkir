package com.monolith.f35b.entity;

import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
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
        if (WITH.isEmpty()) return false;
        Company c = WITH.get(p.getUUID());
        return c != null && c.until >= p.level().getServer().getTickCount() && c.things.contains(e.getId());
    }
    /** He went over on foot with a machine a moment ago: his own word about where he is comes from a little farther on. */
    public static boolean went(ServerPlayer p) { Company c = WITH.get(p.getUUID()); return c != null && c.until >= p.level().getServer().getTickCount(); }

    private Lap() { }
}
