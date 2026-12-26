import com.monolith.f35b.physics.*;
import java.util.*;

/** Shared laws on a bench: no game, no blocks. Fails loudly when something physical is off. */
public class PhysTest {
    static final class Box implements Body {
        V3 p, v = V3.ZERO, w = V3.ZERO; Quat q = Quat.ID; final Shape s;
        Box(double mass, double hx, double hy, double hz, double air, double leak, V3 at) {
            p = at;
            s = Shape.of(mass, new V3(mass * (hy * hy + hz * hz) / 3, mass * (hx * hx + hz * hz) / 3, mass * (hx * hx + hy * hy) / 3), air, leak, -hx, -hy, -hz, hx, hy, hz);
        }
        public V3 cog() { return p; } public V3 speed3() { return v; } public V3 spin() { return w; } public Quat pose3() { return q; } public Shape shape() { return s; }
        public void put(V3 a, V3 b, V3 c) { p = a; v = b; w = c; }
        void free(double dt, boolean gravity) { if (gravity) v = v.add(new V3(0, -9.81 * dt, 0)); p = p.add(v.mul(dt)); q = q.mul(Quat.fromOmega(w, dt)).normalize(); }
        double ke() { return s.mass() * v.lenSq() / 2 + (s.inertia().x * w.x * w.x + s.inertia().y * w.y * w.y + s.inertia().z * w.z * w.z) / 2; }
    }
    static Box tank(V3 p) { return new Box(46500, 1.7, 1.0, 3.4, 33, 0.1, p); }
    static Box car(V3 p) { return new Box(2100, 0.95, 0.8, 2.6, 6, 0.05, p); }
    static TankModel.Ground flat = (x, z) -> 0;
    static int bad = 0;
    static void check(String what, boolean ok, Object... v) { System.out.println((ok ? "ok   " : "FAIL ") + what + " " + Arrays.toString(v)); if (!ok) bad++; }
    static double r(double x) { return Math.round(x * 100) / 100.0; }

    public static void main(String[] a) {
        double dt = 0.0125;
        { // head-on, equal
            Box x = car(new V3(0, 5, 0)), y = car(new V3(0.3, 5, -12)); x.v = new V3(0, 0, -10); y.v = new V3(0, 0, 10);
            double e = x.ke() + y.ke(); V3 m = x.v.add(y.v); double most = 0;
            for (int i = 0; i < 200; i++) { x.free(dt, false); y.free(dt, false); var h = Dynamics.collide(x, y, true, true); if (h != null) most = Math.max(most, h.closing()); }
            check("head-on: momentum kept, energy lost", x.v.add(y.v).sub(m).len() < 1e-6 && x.ke() + y.ke() < e * 0.4 && most > 15, r(x.v.z), r(y.v.z), "spin", r(x.w.y), "closing", r(most));
        }
        { // tank rams a car from the side
            Box t = tank(new V3(0, 1, 0)), c = car(new V3(0, 0.8, -9)); c.q = Quat.axisAngle(new V3(0, 1, 0), Math.PI / 2); t.v = new V3(0, 0, -12);
            for (int i = 0; i < 80; i++) { t.free(dt, false); c.free(dt, false); Dynamics.collide(t, c, true, true); }
            check("tank throws the car, hardly slows", c.v.z < -11 && t.v.z < -11, r(t.v.z), r(c.v.z));
        }
        { // both halves computed apart give the same as together
            Box t = tank(new V3(0, 1, 0)), c = car(new V3(0.5, 1, -5.8)); t.v = new V3(0, 0, -12);
            Box t2 = tank(t.p), c2 = car(c.p); t2.v = t.v;
            Dynamics.collide(t, c, true, true); Dynamics.collide(t2, c2, true, false); Box t3 = tank(new V3(0, 1, 0)); t3.v = new V3(0, 0, -12); Dynamics.collide(c2, t3, true, false);
            check("two sides agree", t.v.sub(t2.v).len() < 0.02 && c.v.sub(c2.v).len() < 0.02 && c.w.sub(c2.w).len() < 0.02, c.v, c2.v);
        }
        for (Box b : List.of(tank(new V3(0, 3, 0)), car(new V3(0, 3, 0)))) { // dropped on the roof, on the side
            for (double roll : new double[]{180, 95, 20}) {
                b.p = new V3(0, 3, 0); b.v = V3.ZERO; b.w = new V3(0.3, 0, 0.4); b.q = Quat.axisAngle(new V3(0, 0, 1), Math.toRadians(roll));
                for (int i = 0; i < 80 * 8; i++) { b.free(dt, true); Dynamics.lie(b, flat, true, 0.6, dt); }
                double low = 1e9; for (int i = 0; i < 8; i++) low = Math.min(low, b.p.add(b.q.rot(new V3((i & 1) == 0 ? b.s.boxes()[0][0] : b.s.boxes()[0][3], (i & 2) == 0 ? b.s.boxes()[0][1] : b.s.boxes()[0][4], (i & 4) == 0 ? b.s.boxes()[0][2] : b.s.boxes()[0][5]))).y);
                V3 at = b.p; for (int i = 0; i < 160; i++) { b.free(dt, true); Dynamics.lie(b, flat, true, 0.6, dt); }
                check("lies still after a fall, roll " + roll, b.v.len() < 0.25 && b.w.len() < 0.15 && Math.abs(low) < 0.12 && b.p.sub(at).len() < 0.05, "up", r(b.q.up().y), "low", r(low), "v", r(b.v.len()), "w", r(b.w.len()), "creep", r(b.p.sub(at).len()));
            }
            b.p = new V3(0, b.s.boxes()[0][4], 0); b.v = V3.ZERO; b.w = V3.ZERO; b.q = Quat.axisAngle(new V3(0, 0, 1), Math.PI);
            double t = 0; for (; t < 12 && b.q.up().y < 0.9; t += dt) { b.free(dt, true); Dynamics.lie(b, flat, true, 0.6, dt); Dynamics.upright(b, dt); }
            check("turned back on its wheels", t < 8, r(t), "s");
        }
        { // water
            TankModel.Ground sea = new TankModel.Ground() { public double y(double x, double z) { return -30; } public double water(double x, double z) { return 0; } };
            for (Box b : List.of(car(new V3(0, 2, 0)), tank(new V3(0, 2, 0)), new Box(15000, 1.22, 1.2, 3.5, 22, 0.04, new V3(0, 2, 0)))) {
                double flood = 0, t = 0, y5 = 0, drown = -1;
                for (; t < 120; t += dt) { b.free(dt, true); flood = Dynamics.swim(b, sea, V3.ZERO, flood, dt)[1]; Dynamics.lie(b, sea, true, 0.6, dt); if (Math.abs(t - 5) < dt / 2) y5 = b.p.y; if (drown < 0 && b.p.y < -3) drown = t; }
                boolean floats = b.s.air() * 1000 > b.s.mass();
                check("water, " + (int) b.s.mass() + " kg", (floats ? y5 > -1.5 && drown > 8 : drown > 0 && drown < 9) && b.p.y < -25, "after 5 s", r(y5), "under at", r(drown), "end", r(b.p.y));
            }
        }
        { // blast
            for (double p : new double[]{0.53, 1, 4}) for (double d : new double[]{3, 8, 16}) {
                Box c = car(new V3(d, 0.8, 0)), t = tank(new V3(d, 1, 0));
                for (Box b : List.of(c, t)) { V3[] j = Dynamics.blast(b, V3.ZERO, p); if (j != null) Dynamics.impulse(b, j[0], j[1]); }
                System.out.println("     blast " + p + " at " + d + " m: car " + r(c.v.len()) + " m/s spin " + r(c.w.len()) + ", tank " + r(t.v.len()) + " spin " + r(t.w.len()));
            }
            Box c = car(new V3(3, 0.8, 0)); V3[] j = Dynamics.blast(c, V3.ZERO, 1); Dynamics.impulse(c, j[0], j[1]); check("a bomb throws a car", c.v.y > 3 && c.w.len() > 0.8 && c.v.x > 3, c.v, c.w);
        }
        { // rope: tank tows a car, helicopter lifts one
            Box t = tank(new V3(0, 1, 0)), c = car(new V3(0, 0.8, 9)); double most = 0;
            for (int i = 0; i < 80 * 10; i++) {
                t.v = new V3(0, 0, Math.max(-8, t.v.z - 2 * dt)); t.free(dt, false); c.free(dt, true); Dynamics.lie(c, flat, true, 0.05, dt);
                V3 hb = c.p.add(c.q.rot(new V3(0, -0.2, -2.6))), ha = t.p.add(new V3(0, 0, 3.4));
                most = Math.max(most, Dynamics.rope(c, new V3(0, -0.2, -2.6), ha, t.v, 5, 2100, dt)); Dynamics.rope(t, new V3(0, 0, 3.4), hb, c.v, 5, 2100, dt);
            }
            double gap = t.p.z + 3.4 - (c.p.z - 2.6);
            check("towing", c.v.z < -7 && Math.abs(gap) < 6 && Math.abs(gap) > 4, "car", r(c.v.z), "rope", r(gap), "peak kN", r(most / 1000));
            Box h = new Box(9500, 1.2, 1.5, 6, 20, 0.1, new V3(0, 20, 0)); Box l = car(new V3(0, 12, 0)); double lo = 1e9, hi = -1e9;
            for (int i = 0; i < 80 * 12; i++) {
                h.v = new V3(0, 1, 0); h.w = V3.ZERO; h.free(dt, false); l.free(dt, true); l.w = l.w.mul(1 - dt);
                Dynamics.rope(l, new V3(0, 0.8, 0), h.p.add(new V3(0, -1.5, 0)), h.v, 6, 2100, dt);
                if (i > 480) { double g = h.p.y - 1.5 - l.p.y - 0.8; lo = Math.min(lo, g); hi = Math.max(hi, g); }
            }
            check("sling load hangs", lo > 5.8 && hi < 6.6, r(lo), r(hi));
        }
        { // wind
            double most = 0, sum = 0; int n = 0; V3 prev = null; double jump = 0;
            for (double t = 0; t < 900; t += 0.05) { V3 w = Dynamics.wind(t, new V3(100 + t * 60, 110, 5), 0); most = Math.max(most, w.len()); sum += w.len(); n++; if (prev != null) jump = Math.max(jump, w.sub(prev).len()); prev = w; }
            check("wind on a fair day", most < 9 && sum / n > 1 && jump < 0.8, "mean", r(sum / n), "gust", r(most), "step", r(jump));
            most = 0; for (double t = 0; t < 900; t += 0.05) most = Math.max(most, Dynamics.wind(t, new V3(100, 110, 5), 2).len());
            check("wind in a thunderstorm", most > 14 && most < 32, r(most));
        }
        System.out.println(bad == 0 ? "ALL PASSED" : bad + " FAILED");
        if (bad > 0) System.exit(1);
    }
}
