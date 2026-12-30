package com.monolith.f35b.army;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The machines of a base on their round. Its tanks and fighting vehicles, with its own men at the levers and a commander in the hatch, drive about it one behind another on a
 * way as wide as they are. Met with fire they shut the hatches, stop to shoot, and move on before somebody has taken their measure. For whatever stands in the way they wait,
 * and then they go round the other way.
 */
public final class Mounted {
    public static final int MOST = 3;
    /** Metres in a second on the round, and how far apart they keep. */
    private static final double PACE = 3.8, GAP = 17;
    private static final Set<Mounted> ALL = ConcurrentHashMap.newKeySet();

    public final GarrisonEntity base;
    private boolean on; private Beat.Way way; private Survey survey, land, wide; private CompletableFuture<Object[]> job; private int again, tried, round, dir = 1;
    private final List<Rider> riders = new ArrayList<>();

    public Mounted(GarrisonEntity g) { base = g; }

    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(l -> { if (ALL.isEmpty()) return; for (Mounted m : ALL) if (m.base.level() == l) try { if (m.base.isRemoved()) { m.halt(); ALL.remove(m); } else m.tick(l); } catch (RuntimeException e) { System.err.println("[monolith_f35b] a mounted patrol at " + m.base.blockPosition() + ": " + e); m.halt(); m.way = null; m.again = 1200; } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (Mounted m : ALL) m.halt(); ALL.clear(); });
    }

    public boolean on() { return on; }
    /** From the menu, from the map or from the disk. */
    public void order(boolean ride) { if (on == ride) return; on = ride; if (!on) { halt(); ALL.remove(this); } }
    /** The base is there and has machines on the round: from now on they are looked after. */
    public void enlist() { if (on) ALL.add(this); }
    /** Everybody stops where he is. */
    private void halt() { for (Rider r : riders) r.leave(); riders.clear(); }

    public Beat.Way way() { return way; }
    public int riding() { return riders.size(); }
    public int dir() { return dir; }
    /** How far along the way each of them is. */
    public double[] places() { return riders.stream().filter(r -> r.lead == null && r.run == null).mapToDouble(r -> r.at).toArray(); }

    // ------------------------------------------------------------------ the way
    private void plan(ServerLevel l) {
        if (again > 0) { again--; return; }
        if (job != null) {
            if (!job.isDone()) return; Object[] o; try { o = job.join(); } catch (RuntimeException e) { o = null; } job = null;
            if (o == null || o[0] == null) { again = tried++ < 2 ? 20 : 20 * 300; return; } way = (Beat.Way) o[0]; land = (Survey) o[1]; wide = (Survey) o[2]; tried = 0; return;
        }
        BlockPos o = base.blockPosition(); if (!Company.watched(l, o, 170)) { again = 40; return; }
        round = Math.min(92, base.radius() + 24 + new int[]{0, 14, -12}[tried % 3]);
        if (survey == null) { int r = round + 26; survey = new Survey(o.getX() - r, o.getZ() - r, o.getX() + r, o.getZ() + r); }
        if (!Company.read(l, survey, o)) { again = 5; return; }
        Survey s = survey; survey = null; int r = round; job = CompletableFuture.supplyAsync(() -> { s.clean(); Survey w = s.wide(); w.clean(); return new Object[]{Beat.round(w, o.getX(), o.getY(), o.getZ(), r), s, w}; });
    }

    // ------------------------------------------------------------------ the patrol
    private void tick(ServerLevel l) {
        if (!on) { halt(); ALL.remove(this); return; } if (way == null) { plan(l); return; }
        for (int i = riders.size() - 1; i >= 0; i--) if (!riders.get(i).fit(l)) { riders.get(i).leave(); riders.remove(i); }
        if (l.getGameTime() % 40 == Math.floorMod(base.getId(), 40) && riders.size() < most()) enrol(l);
        for (Rider r : riders) r.look(l);
    }
    /** As many as find room on it one behind another. */
    private int most() { return Math.max(1, Math.min(MOST, (int) ((way.shuttle ? way.length / 2 : way.length) / (GAP * 1.7)))); }
    private boolean mine(Entity e) { return e instanceof SoldierEntity s && base.getUUID().equals(s.home); }
    /** A machine of the base with one of its men at the levers: he gets his orders. */
    private void enrol(ServerLevel l) {
        double far = round + 34;
        for (TankEntity t : l.getEntitiesOfClass(TankEntity.class, new AABB(base.blockPosition()).inflate(far, 40, far), t -> t.isAlive() && t.helm == null && !t.anchored() && !t.rails && t.spec().vMax > 1.5 && mine(t.getControllingPassenger()) && !t.solid().roped() && !t.solid().lashed())) {
            riders.add(new Rider(t)); return;                                   // one at a time, so that they come out one behind another
        }
    }
    /** They all turn about: what stands there does not move. */
    private void about() { dir = -dir; for (Rider r : riders) { r.waits = r.idle = r.tries = 0; r.back = 0; } }

    // ------------------------------------------------------------------ one machine
    private final class Rider implements TankEntity.Helm {
        final TankEntity t; double at; private List<double[]> lead; private CompletableFuture<List<int[]>> run; private int leg, waits, idle, tries, flips, back, hot, rest, side = 1, still, keeps; private double push, mark; private boolean astray; private Entity ahead; private double free = 99;
        private final double[] o = new double[7], p = new double[7]; private final double phase = Math.random() * 100;

        Rider(TankEntity t) {
            this.t = t; t.helm = this; V3 a = t.st.pos; at = mark = nearest(a); way.at(at, o); if (Math.hypot(o[0] - a.x, o[2] - a.z) >= 5) find(0);
        }
        /** Where on the round the place nearest to him is. A way that goes there and back is one lane for machines: they all go there, turn about and all come back. */
        private double nearest(V3 a) { double s = way.nearest(a.x, a.z); return way.shuttle && s > way.length / 2 ? way.length - s : s; }
        /** A way from here to the round, so many blocks further on. */
        private void find(double on) {
            way.at(at + dir * on, o); int[] from = near(t.st.pos), to = near(new V3(o[0], o[1], o[2])); lead = null; if (from == null || to == null) { rest = 20 * 60; return; }
            run = CompletableFuture.supplyAsync(() -> Beat.walk(wide, from, to, 34, 40000));
        }
        /** The nearest place where a machine fits, straight from here. */
        private int[] near(V3 a) {
            int x = (int) Math.floor(a.x), z = (int) Math.floor(a.z), y0 = (int) Math.floor(a.y); int[] best = null; double bd = 1e9;
            for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) { int y = wide.at(x + dx, z + dz, y0); double d = Math.hypot(dx, dz); if (y == Beat.Ground.NONE || Math.abs(y - a.y) > 3 + d || d >= bd || !line(x, z, x + dx, z + dz)) continue; bd = d; best = new int[]{x + dx, y, z + dz}; }
            return best;
        }
        private boolean line(int x0, int z0, int x1, int z1) { int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)); int h = Beat.Ground.NONE; for (int i = 0; i <= n; i++) { int y = land.at(x0 + Math.round((x1 - x0) * i / (float) Math.max(1, n)), z0 + Math.round((z1 - z0) * i / (float) Math.max(1, n)), 0); if (y == Beat.Ground.NONE || h != Beat.Ground.NONE && Math.abs(y - h) > 1) return false; h = y; } return true; }

        boolean fit(ServerLevel l) { return t.isAlive() && !t.isRemoved() && t.level() == l && mine(t.getControllingPassenger()); }
        void leave() { if (t.helm == this) t.helm = null; t.in.drive = t.in.turn = 0; t.in.brake = true; }

        /** Now and then: what is before the bow, and is there a man in the hatch. */
        void look(ServerLevel l) {
            if ((t.tickCount + t.getId()) % 4 == 0) {
                V3 f = t.st.q.forward(), a = t.st.pos; double h = Math.max(1e-3, Math.hypot(f.x, f.z)), fx = f.x / h, fz = f.z / h, v = Math.abs(t.st.vel.x * fx + t.st.vel.z * fz), reach = 5.2 + 2.2 + v * 1.1; ahead = null; free = 99;
                for (Entity e : l.getEntities(t, new AABB(a.x, a.y - 1.5, a.z, a.x, a.y + 3, a.z).inflate(reach + 4, 0, reach + 4), e -> e.isAlive() && e.getRootVehicle() != t && (e instanceof MonolithVehicle || e instanceof LivingEntity && !(e.getVehicle() instanceof MonolithVehicle)))) {
                    double dx = e.getX() - a.x, dz = e.getZ() - a.z, lon = dx * fx + dz * fz, lat = Math.abs(dx * fz - dz * fx); boolean big = e instanceof MonolithVehicle; double wide = big ? 2.1 + Math.min(4, e.getBbWidth() / 2) : 2.4, deep = big ? Math.min(6, e.getBbWidth() / 2 + 1.4) : 0.6;
                    if (lon > 0 && lat < wide && lon - deep < free) { free = lon - deep; ahead = e; }
                }
                if (free > reach) ahead = null;
            }
            if ((t.tickCount + t.getId()) % 100 == 0) { if (t.solid().fuel.left() < 0.5) t.solid().fuel.set(1); mate(l); }                // the base sees to the tanks being full
        }
        /** Somebody to stand in the hatch and keep his eyes open. */
        private void mate(ServerLevel l) {
            Seats s = t.seats(); int c = s.seat(Seats.COMMANDER); if (c < 0 || t.getPassengers().size() > 1 || !l.isPositionEntityTicking(t.blockPosition())) return;
            SoldierEntity m = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.TRIGGERED); if (m == null) return; m.home = base.getUUID(); m.side = base.side(); m.role = SoldierEntity.RIFLE; m.setPos(t.getX(), t.getY() + 1, t.getZ()); l.addFreshEntity(m); if (!m.startRiding(t, true, true)) { m.discard(); return; } s.post(m, c);
        }

        @Override public V3 view(TankEntity t) {                                                  // nobody to shoot at: the gun goes slowly from side to side
            if (rest > 0) return null; V3 f = t.st.q.forward(); double a = Math.sin((t.tickCount + phase * 40) * 0.011) * 0.75, c = Math.cos(a), s = Math.sin(a); return new V3(f.x * c + f.z * s, 0.02, f.z * c - f.x * s);
        }
        @Override public boolean steer(TankEntity t, Entity prey) {
            var in = t.in; V3 f3 = t.st.q.forward(), a = t.st.pos; double h = Math.max(1e-3, Math.hypot(f3.x, f3.z)), fx = f3.x / h, fz = f3.z / h, v = t.st.vel.x * fx + t.st.vel.z * fz;
            if (prey != null) { hot++; still = 0; } else if (hot > 0 && ++still > 100) hot = still = 0;                      // keeps its head down for some seconds after the last shot
            in.brake = true; in.drive = in.turn = 0; if (rest > 0) { rest--; return hot == 0; }
            if (run != null) { if (!run.isDone()) return true; List<int[]> w; try { w = run.join(); } catch (RuntimeException e) { w = null; } run = null; if (w == null) { rest = 20 * 60; return true; } lead = new ArrayList<>(); for (int[] q : w) lead.add(new double[]{q[0] + 0.5, q[2] + 0.5}); leg = 0; }

            // where to, and how fast
            double want = PACE, tx, tz;
            if (lead != null) {
                while (leg < lead.size() - 1 && Math.hypot(lead.get(leg)[0] - a.x, lead.get(leg)[1] - a.z) < 4.8) leg++; tx = lead.get(leg)[0]; tz = lead.get(leg)[1]; want = 2.6;
                if (leg == lead.size() - 1 && Math.hypot(tx - a.x, tz - a.z) < 6) { lead = null; at = mark = nearest(a); }
            } else {
                double best = 1e18, s = at; for (double d = -5; d <= 13; d += 0.5) { way.at(at + d * dir, o); double q = (o[0] - a.x) * (o[0] - a.x) + (o[2] - a.z) * (o[2] - a.z) + Math.abs(d) * 0.02; if (q < best) { best = q; s = at + d * dir; } } at = way.shuttle ? Math.max(0, Math.min(way.length / 2, s)) : ((s % way.length) + way.length) % way.length;
                if (way.shuttle && (dir > 0 ? at > way.length / 2 - 9 : at < 9)) { about(); return hot == 0; }
                way.at(at + dir * (4.6 + 0.6 * Math.abs(v)), o); tx = o[0]; tz = o[2]; way.at(at + dir * 14, p); double bend = Math.abs(Math.atan2(o[3] * p[4] - o[4] * p[3], o[3] * p[3] + o[4] * p[4])); want -= Math.min(1.7, bend * 1.6);
                // one behind another; of two that come to the same place from both sides the elder goes first, and nobody waits for ever
                double room = want; for (Rider r : riders) if (r != this && r.lead == null && r.run == null) { double gap = (((r.at - at) * dir) % way.length + way.length) % way.length; if (gap < GAP && (gap > 4 || r.t.getId() < t.getId())) room = Math.min(room, Math.max(0, (gap - 10) * 0.5)); }
                if (room < 0.05) keeps++; else if (keeps > 0 && keeps < 200) keeps = 0; if (keeps > 200) { if (++keeps > 300) keeps = 0; } else want = room;
                if (Math.abs(((at - mark) * dir % way.length + way.length) % way.length) > 24 && ((at - mark) * dir % way.length + way.length) % way.length < way.length / 2) { mark = at; tries = flips = 0; }
            }
            double dx = tx - a.x, dz = tz - a.z, e = Math.atan2(fz * dx - fx * dz, fx * dx + fz * dz), ae = Math.abs(e); boolean wheels = t.spec().wheeled;

            if (hot > 0 && prey != null && hot % 250 < 165) { in.turn = 0; push = 0; return false; }                      // stands and shoots, and then goes somewhere else
            boolean there = ahead != null && ae < 0.6;                                                                          // what stands before the bow is of no account while he is turning away from it
            if (there) { waits++; if (waits > (ahead instanceof MonolithVehicle ? 110 : 220) && lead == null) { about(); return hot == 0; } want = free < 2.2 ? 0 : Math.min(want, free * 0.5); if (waits > 500) { rest = 300; waits = 0; } } else waits = 0;

            // out of where it is caught
            if (back > 0) { back--; in.brake = false; in.drive = -0.75; in.turn = (wheels ? -1 : 1) * side * 0.7; return hot == 0; }
            if (want > 0.8 && Math.abs(v) < 0.3 && Math.abs(t.st.omega.y) < 0.12) idle++; else if (idle > 0) idle--;
            if (idle > 50) { idle = 0; push = 0; back = 34 + 8 * tries; side = e > 0 ? 1 : -1; tries++; astray = tries > 1; if (tries > 4) { tries = 0; astray = false; if (lead != null || ++flips > 1) { flips = 0; rest = 20 * 60; } else about(); } return hot == 0; }
            if (astray) { astray = false; find(9); return hot == 0; }                                                              // not the same way into the same wall once more

            if (want <= 0.05) { push = 0; return hot == 0; }
            if (!wheels && (ae > 0.9 || ahead != null && !there)) { in.brake = false; in.turn = Math.signum(e); push = 0; return hot == 0; }                       // tracks: turns on the spot
            if (wheels && (ae > 1.25 || ahead != null && !there)) { boolean fore = (t.tickCount + t.getId()) % 90 < 48 && (ahead == null || free > 3); in.brake = false; in.drive = fore ? 0.35 : -0.35; in.turn = fore ? Math.signum(e) : -Math.signum(e); if (Math.abs(v) > 2.4) in.drive = 0; push = 0; return hot == 0; }   // wheels: to and fro
            want *= Math.max(0.35, 1 - 0.8 * Math.max(0, ae - 0.15)); double err = want - v; push = Math.max(0, Math.min(0.9, push + err * 0.012));
            in.brake = v > want + 1.8; in.drive = in.brake ? 0 : Math.max(0, Math.min(1, err * 0.35 + push)); in.turn = Math.max(-1, Math.min(1, e * (wheels ? 2.2 : 1.9))); return hot == 0;
        }
    }
}
