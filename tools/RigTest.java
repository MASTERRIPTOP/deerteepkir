import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.Rig.*;
/** Drives the big launchers without the game. */
public class RigTest {
    static Spec k; static State s; static Input c; static TankModel.Ground g; static double t, mp, mb;
    static void reset(TankModel.Ground gr) { g = gr; s = new State(); s.pos = new V3(0, gr.y(0, 0) + k.cg, 0); s.engine = 1; c = new Input(); c.engineOn = true; t = 0; run(1); }
    static void run(double d) { mp = mb = 0; for (double e = t + d; t < e; t += .0125) { Rig.step(k, s, c, .0125, g); mp = Math.max(mp, Math.abs(Math.toDegrees(Math.asin(s.q.forward().y)))); mb = Math.max(mb, Math.abs(s.q.bankDeg())); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static void p(String n) { System.out.printf("%-16s pos %.2f %.2f %.2f v %.1f km/h pitch %.1f bank %.1f gear %d load %.2f max %.0f/%.0f%n", n, s.pos.x, s.pos.y, s.pos.z, s.forwardSpeed() * 3.6, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(), s.gear + 1, s.load, mp, mb); }
    public static void main(String[] a) {
        for (Spec x : new Spec[]{Rig.TOPOL, Rig.PANTSIR, Rig.TOS, Rig.S400, Rig.GEPARD, Rig.DOME, Rig.KRASUKHA, Rig.FUCHS, Rig.SMERCH, Rig.PATRIOT, Rig.KLYATVA}) {
            k = x; System.out.println("==== " + k.id); TankModel.Ground flat = (u, z) -> 0; double far = -k.front - 9;
            reset(flat); p("parked"); c.drive = 1; double t0 = t; while (s.forwardSpeed() < 40 / 3.6 && t < 60) run(.05); System.out.printf("  0-40 %.1f s%n", t - t0); run(25); p("flat out");
            c.turn = 1; run(4); p("turn at speed"); c.turn = 0; run(2); c.drive = 0; c.brake = true; V3 q = s.pos; double v0 = s.forwardSpeed() * 3.6; while (s.vel.len() > .2 && t < 200) run(.05); System.out.printf("  braked from %.0f in %.0f m%n", v0, s.pos.sub(q).len());
            reset(flat); c.drive = .5; c.turn = 1; run(6); double mn = 1e9, mx = -1e9; for (int i = 0; i < 4000; i++) { run(.0125); mn = Math.min(mn, s.pos.x); mx = Math.max(mx, s.pos.x); } p("full lock"); System.out.printf("  turning circle %.0f m%n", mx - mn);
            reset((u, z) -> z < far ? 1 : 0); c.drive = 1; run(9); p("one block up"); reset((u, z) -> z < far ? -1 : 0); c.drive = 1; run(9); p("one block down");
            reset((u, z) -> z > far ? 0 : Math.min(9, Math.floor((-z + far) / 3) + 1)); c.drive = 1; run(9); c.drive = 0; run(4); p("1 in 3 slope"); double z0 = s.pos.z; run(8); System.out.printf("  creep %.3f%n", s.pos.z - z0);
            reset((u, z) -> z < far ? 3 : 0); c.drive = 1; run(9); p("wall");
            reset(flat);
            if (k.erects) { c.raise = true; t0 = t; while (!s.aligned && t < 90) run(.05); System.out.printf("  up in %.1f s dir %s tail %s%n", t - t0, Rig.dir(k, s), Rig.onMount(k, s, k.tubes[0])); c.raise = false; t0 = t; while (s.jack > 0 && t < 200) run(.05); System.out.printf("  stowed in %.1f s%n", t - t0); }
            else { c.aim = new V3(1, .8, 1).norm(); t0 = t; while (!s.aligned && t < 60) run(.05); V3 d = Rig.dir(k, s); System.out.printf("  laid in %.1f s off %.2f deg%n", t - t0, Math.toDegrees(Math.acos(Math.min(1, d.dot(c.aim))))); for (int i = 0; i < 24; i++) { Rig.kick(k, s, 9e3); run(.25); } p("ripple"); }
            java.util.Random r = new java.util.Random(4); reset((u, z) -> Math.floorMod((int) Math.floor(u) * 31 + (int) Math.floor(z) * 17, 5) / 2.0); for (int i = 0; i < 300; i++) { c.drive = r.nextInt(3) - 1; c.turn = r.nextInt(3) - 1; run(.3); } p("rubble");
        }
        V3 to = new V3(300, 5, 0), d = Rig.arc(V3.ZERO, to, 80, 9.81); double T = 300 / (80 * d.x); System.out.printf("arc y at target %.2f, flight %.1f s%n", 80 * d.y * T - .5 * 9.81 * T * T, T);
    }
}
