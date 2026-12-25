package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * Who sits where in a vehicle, and who may do what. The first to board drives, the second lays the gun, the third commands;
 * an empty place is covered by the man below it, so one player alone still has the whole machine.
 * The server decides, everybody sees it.
 */
public final class Seats {
    public static final int DRIVER = 0, GUNNER = 1, COMMANDER = 2, LOADER = 3, RIDER = 4, MATE = 5;
    /** What a station holds down; the weapon it has chosen sits above these bits. */
    public static final int FIRE = 1, SECOND = 2, SIGHT = 4, THIRD = 8, RAW = 16, LIVE = 128;
    /** Stations that look somewhere by themselves: the gunner's, the commander's, and a second gunner's where there is one. */
    public static final int GUN = 0, CUPOLA = 1, AFT = 2, STATIONS = 3;

    public interface Host extends MonolithVehicle {
        Seats seats();
        /** What every seat is for, in the order in which they fill up. The same for every vehicle of a kind. */
        int[] roles();
        /** The driver may not let go of the controls right now. */
        default boolean busy() { return false; }
        /** Somebody without controls wants out; the server lets him if the vehicle is slow enough. */
        default void stepOut(Player p) { }
        /** What the place is called on the screen: the end of a translation key. */
        default String seatName(int seat) { return Seats.name(seats().role(seat)); }
        /** Where the head of whoever sits in this place is, in the world. The hand on the hull is measured against it. */
        V3 place(int seat);
        /** How deep the door, hatch or canopy of this machine sounds. */
        default float doorPitch() { return 1f; }
    }

    /** What a vehicle class sets aside for its crew: who sits where, what every station holds down, where it looks. */
    public record Sync(EntityDataAccessor<Integer>[] who, EntityDataAccessor<Integer>[] bits, EntityDataAccessor<Float>[] aim, EntityDataAccessor<Integer> doors) { }

    private final Entity e;
    private final Sync sync;
    private final int max;
    /** Server: for how many more ticks the way into a place stands open. Client: how far it stands open, now and a tick ago. */
    private final int[] hold;
    private final float[] door, doorOld;

    /** Call once per vehicle class, after its own data. */
    @SuppressWarnings("unchecked")
    public static Sync ids(Class<? extends Entity> c, int seats) {
        EntityDataAccessor<Integer>[] who = new EntityDataAccessor[seats], bits = new EntityDataAccessor[STATIONS];
        EntityDataAccessor<Float>[] aim = new EntityDataAccessor[STATIONS * 3];
        for (int i = 0; i < seats; i++) who[i] = SynchedEntityData.defineId(c, EntityDataSerializers.INT);
        for (int i = 0; i < STATIONS; i++) bits[i] = SynchedEntityData.defineId(c, EntityDataSerializers.INT);
        for (int i = 0; i < aim.length; i++) aim[i] = SynchedEntityData.defineId(c, EntityDataSerializers.FLOAT);
        return new Sync(who, bits, aim, SynchedEntityData.defineId(c, EntityDataSerializers.INT));
    }

    /** The vehicle is still being built when its data is defined, so this cannot be a method of the object. */
    public static void define(SynchedEntityData.Builder b, Sync sync) {
        for (var a : sync.who) b.define(a, -1);
        for (var a : sync.bits) b.define(a, 0);
        for (var a : sync.aim) b.define(a, 0f);
        b.define(sync.doors, 0);
    }

    public Seats(Entity e, Sync sync) {
        this.e = e; this.sync = sync; this.max = sync.who.length;
        hold = new int[max]; door = new float[max]; doorOld = new float[max];
    }

    // ------------------------------------------------------------------ the way in
    /** Server: the place somebody pointed at before he climbed in. Forgotten once used, or after a few seconds. */
    private static final java.util.Map<java.util.UUID, long[]> WISH = new java.util.HashMap<>();
    public static void wish(Player p, Entity vehicle, int seat) {
        if (seat < 0) WISH.remove(p.getUUID()); else WISH.put(p.getUUID(), new long[]{vehicle.getId(), seat, vehicle.level().getGameTime()});
    }
    /** The same without taking it away: who boards by another door need not wait for the driver's. */
    public static int peek(Entity vehicle, Entity p) {
        long[] w = WISH.get(p.getUUID());
        return w != null && w[0] == vehicle.getId() && vehicle.level().getGameTime() - w[2] < 120 ? (int) w[1] : -1;
    }
    public static int wished(Entity vehicle, Entity p) {
        long[] w = WISH.remove(p.getUUID());
        return w != null && w[0] == vehicle.getId() && vehicle.level().getGameTime() - w[2] < 120 ? (int) w[1] : -1;
    }
    /** Server: the door, hatch or canopy of this place stays open for a while. */
    public void open(int seat, int ticks) { if (seat >= 0 && seat < max) hold[seat] = Math.max(hold[seat], ticks); }
    /** Client, once a tick: doors swing towards what the server says. */
    public void swing() {
        int m = e.getEntityData().get(sync.doors);
        for (int i = 0; i < max; i++) { doorOld[i] = door[i]; door[i] = Math.max(0f, Math.min(1f, door[i] + ((m >> i & 1) != 0 ? 0.15f : -0.11f))); }
    }
    /** How far the way into a place stands open, 0 to 1. */
    public float door(int seat, float pt) { return seat < 0 || seat >= max ? 0 : doorOld[seat] + (door[seat] - doorOld[seat]) * pt; }
    /** The widest open of the places on one side of the cab: 0 the driver's, 1 everybody else's. */
    public float doorSide(int side, float pt) {
        float f = 0;
        for (int i = side == 0 ? 0 : 1, n = side == 0 ? 1 : count(); i < n; i++) f = Math.max(f, door(i, pt));
        return f;
    }
    public boolean opening(int seat) { return seat >= 0 && seat < max && (e.getEntityData().get(sync.doors) >> seat & 1) != 0; }

    private int[] roles() { return ((Host) e).roles(); }
    private int id(int seat) { return e.getEntityData().get(sync.who[seat]); }
    private void set(int seat, int id) { if (id(seat) != id) e.getEntityData().set(sync.who[seat], id); }
    private float at(int station, int axis) { return e.getEntityData().get(sync.aim[station * 3 + axis]); }

    public int count() { return Math.min(max, roles().length); }
    public int role(int seat) { return seat < 0 || seat >= count() ? -1 : roles()[seat]; }
    /** Seat of this passenger, or -1. */
    public int of(Entity p) {
        if (p != null) for (int i = 0, n = count(); i < n; i++) if (id(i) == p.getId()) return i;
        return -1;
    }
    public int roleOf(Entity p) { return role(of(p)); }
    public Entity in(int seat) {
        if (seat < 0 || seat >= count()) return null;
        int id = id(seat);
        if (id >= 0) for (Entity p : e.getPassengers()) if (p.getId() == id) return p;
        return null;
    }
    /** First seat of this kind, or -1. */
    public int seat(int role) {
        int[] r = roles();
        for (int i = 0, n = count(); i < n; i++) if (r[i] == role) return i;
        return -1;
    }
    public boolean has(int role) { return seat(role) >= 0; }
    public Entity at(int role) { return in(seat(role)); }

    /** Who does the work of this place right now: its own man, or whoever covers for the empty chair. */
    public Entity acts(int role) {
        Entity own = at(role);
        if (role == DRIVER || role == LOADER || role == RIDER || own instanceof Player) return own;
        return role == COMMANDER || role == MATE ? acts(GUNNER) : at(DRIVER);
    }
    /** The same, but only if it is somebody other than the driver: his word then comes over the wire. */
    public Player remote(int role) { return acts(role) instanceof Player p && p != at(DRIVER) ? p : null; }
    public boolean crewed() { for (int i = 0, n = count(); i < n; i++) if (roles()[i] != RIDER && in(i) instanceof Player) return true; return false; }

    // ------------------------------------------------------------------ stations
    private static int role(int station, boolean unused) { return station == GUN ? GUNNER : station == CUPOLA ? COMMANDER : MATE; }
    public static int station(int role) { return role == GUNNER ? GUN : role == COMMANDER ? CUPOLA : role == MATE ? AFT : -1; }
    /** The spot under the crosshair of whoever works the station. */
    public V3 aim(int station) { return new V3(at(station, 0), at(station, 1), at(station, 2)); }
    public net.minecraft.world.phys.Vec3 spot(int station) { return new net.minecraft.world.phys.Vec3(at(station, 0), at(station, 1), at(station, 2)); }
    public int bits(int station) { return e.getEntityData().get(sync.bits[station]); }
    public boolean held(int station, int bit) { return (bits(station) & bit) != 0; }
    public int chosen(int station) { return bits(station) >> 8; }

    /** Which way the man at a station points, as seen from the vehicle; null while he keeps his hands off. He sends a spot far out along his line. */
    public V3 dir(int station) {
        if (!held(station, LIVE)) return null;
        V3 s = aim(station), d = new V3(s.x - e.getX(), s.y - e.getY(), s.z - e.getZ());
        return d.lenSq() < 1 ? null : d.norm();
    }
    /** Driver, the man at the weapons, and whoever else fits in. */
    public static int[] simple(int n, boolean armed) {
        int[] r = new int[Math.max(1, n)];
        for (int i = 0; i < r.length; i++) r[i] = i == 0 ? DRIVER : i == 1 && armed ? GUNNER : RIDER;
        return r;
    }

    /** Server: a crew member reports where he looks and what he holds down. */
    public void report(Player p, int station, double x, double y, double z, int bits) {
        if (station < 0 || station >= STATIONS || remote(role(station, true)) != p) return;
        if (!Double.isFinite(x + y + z) || e.distanceToSqr(x, y, z) > 40000.0 * 40000.0) return;
        var d = e.getEntityData();
        d.set(sync.aim[station * 3], (float) x); d.set(sync.aim[station * 3 + 1], (float) y); d.set(sync.aim[station * 3 + 2], (float) z);
        d.set(sync.bits[station], bits & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ taking places (server)
    /** First empty place from here on, round and round; the benches in the back count as one stop. */
    private int free(int from, boolean offBench) {
        for (int k = 0, n = count(); k < n; k++) {
            int i = Math.floorMod(from + k, n);
            if (in(i) == null && !(offBench && roles()[i] == RIDER)) return i;
        }
        return -1;
    }

    public boolean full() { return e.getPassengers().size() >= count(); }

    /** Somebody has climbed in. */
    public void board(Entity p) {
        if (e.level().isClientSide() || of(p) >= 0) return;
        int f = -1, n = count();
        if (p instanceof Player) {
            int w = wished(e, p);
            if (w >= 0 && w < n) {
                Entity o = in(w);
                if (o == null) f = w;
                else if (!(o instanceof Player)) { for (int i = 0; i < n; i++) if (i != w && in(i) == null) { set(i, o.getId()); f = w; break; } }      // a soldier makes room
            }
            for (int i = 0; i < n && f < 0; i++) if (in(i) == null) f = i;
        }
        else {                                                   // soldiers ride; alone in a fighting vehicle one of them takes the controls
            for (int i = 0; i < n && f < 0; i++) if (roles()[i] == RIDER && in(i) == null) f = i;
            for (int i = 0; i < n && f < 0; i++) if (in(i) == null) f = i;
        }
        if (f >= 0) { set(f, p.getId()); if (p instanceof Player) open(f, 26); }
    }
    /** A soldier is put at the controls, wherever he sat. */
    public void post(Entity p, int seat) { if (!e.level().isClientSide() && seat >= 0 && seat < count() && in(seat) == null) { left(p); set(seat, p.getId()); } }

    public void left(Entity p) {
        if (e.level().isClientSide()) return;
        int s = of(p);
        if (s < 0) return;
        set(s, -1);
        if (p instanceof Player) open(s, 24);
        hush();
    }

    /** To the next free place. */
    public boolean next(Player p) {
        int s = of(p);
        if (s < 0 || e.level().isClientSide()) return false;
        if (roles()[s] == DRIVER && ((Host) e).busy()) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_moving"), true); return false; }
        int f = free(s + 1, roles()[s] == RIDER);
        if (f < 0 || f == s) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_none"), true); return false; }
        set(s, -1); set(f, p.getId());
        hush();
        return true;
    }

    /** Straight to a place that is free. */
    public boolean to(Player p, int seat) {
        int s = of(p);
        if (s < 0 || seat == s || seat < 0 || seat >= count() || e.level().isClientSide()) return false;
        if (roles()[s] == DRIVER && ((Host) e).busy()) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_moving"), true); return false; }
        Entity o = in(seat);
        if (o instanceof Player) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.seat_taken"), true); return false; }
        set(s, -1);
        if (o != null) set(s, o.getId());                           // changes places with a soldier
        set(seat, p.getId());
        hush();
        return true;
    }

    /** Nobody at a station any more: the triggers are let go. */
    private void hush() {
        for (int st = 0; st < STATIONS; st++) if (remote(role(st, true)) == null && bits(st) != 0) e.getEntityData().set(sync.bits[st], 0);
    }

    /** Every tick on the server: forget whoever has gone, seat whoever came in by another door. */
    public void sweep() {
        if (e.level().isClientSide()) return;
        // the fallen do not hold a seat: for a second a body would keep everybody else out of a machine that has room
        for (Entity p : java.util.List.copyOf(e.getPassengers())) if (p instanceof net.minecraft.world.entity.LivingEntity l && l.isDeadOrDying()) p.stopRiding();
        for (int i = 0; i < max; i++) {
            int id = id(i);
            if (id < 0) continue;
            boolean here = i < count();
            if (here) { here = false; for (Entity p : e.getPassengers()) if (p.getId() == id) { here = true; break; } }
            if (!here) set(i, -1);
        }
        for (Entity p : e.getPassengers()) if (of(p) < 0) board(p);
        hush();
        int m = 0;
        for (int i = 0; i < max; i++) if (hold[i] > 0) { hold[i]--; m |= 1 << i; }
        int was = e.getEntityData().get(sync.doors);
        if (was != m) {
            e.getEntityData().set(sync.doors, m);
            float pitch = ((Host) e).doorPitch();
            if ((m & ~was) != 0) e.playSound(com.monolith.f35b.MonolithF35B.SND_CAR_DOOR, 0.55f, 1.25f * pitch);
            if ((was & ~m) != 0) e.playSound(com.monolith.f35b.MonolithF35B.SND_CAR_DOOR, 0.75f, 0.95f * pitch);
        }
    }

    /** Name of a place, for the list on the screen. */
    public static String name(int role) {
        return role == DRIVER ? "driver" : role == GUNNER ? "gunner" : role == COMMANDER ? "commander" : role == LOADER ? "loader" : role == MATE ? "mate" : "rider";
    }
}
