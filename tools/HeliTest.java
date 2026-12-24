import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.HeliModel.*;
/** Flies a helicopter model without the game: java HeliTest [ka52|mi24|ah64|rah66]. */
public class HeliTest {
    static Spec K = HeliModel.KA52; static State s; static Input c; static World w; static double t, mxT;
    static World flat = new World() { public double ground(double x, double z) { return 0; } public boolean solid(double x, double y, double z) { return y < 0; } };
    static void reset(World g) { w = g; s = new State(); s.spec = K; s.pos = new V3(0, K.cg, 0); c = new Input(); t = 0; }
    static void run(double d) { mxT = 0; for (double e = t + d; t < e; t += .0125) { HeliModel.step(s, c, .0125, w); mxT = Math.max(mxT, Math.toDegrees(Math.acos(Math.min(1, s.q.up().y)))); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static void p(String n) { V3 f = s.q.forward(); System.out.printf("%-26s pos %.2f %.2f %.2f v %.1f vs %.1f pitch %.1f bank %.1f hdg %.0f rotor %.2f coll %.2f gnd %b crash %.2f maxtilt %.0f%n", n, s.pos.x, s.pos.y - K.cg, s.pos.z, Math.hypot(s.vel.x, s.vel.z), s.vel.y, Math.toDegrees(Math.asin(f.y)), s.q.bankDeg(), Math.toDegrees(s.heading()), s.rotor, s.collective, s.onGround, s.crash, mxT); }
    static void up() { reset(flat); c.engineOn = true; run(12); c.up = 1; run(5); c.up = 0; run(5); }
    public static void main(String[] a) {
        if (a.length > 0) for (Spec k : new Spec[]{HeliModel.KA52, HeliModel.MI24, HeliModel.AH64, HeliModel.RAH66, HeliModel.EC665, HeliModel.GROM, HeliModel.MI26}) if (k.id.equals(a[0])) K = k;
        System.out.println("== " + K.id);
        reset(flat); run(3); p("parked"); c.engineOn = true; run(12); p("rotors up"); c.up = 1; run(4); p("climb"); c.up = 0; run(4); p("hover");
        double x = s.pos.x, y = s.pos.y, z = s.pos.z; run(20); System.out.printf("  20 s hands off: drift %.3f, height %.3f%n", Math.hypot(s.pos.x - x, s.pos.z - z), s.pos.y - y);
        c.fwd = 1; double t0 = t; while (s.vel.len() < 55 && t < 200) run(.05); System.out.printf("  0-200 km/h %.1f s%n", t - t0); run(15); p("flat out"); System.out.printf("  %.0f km/h%n", s.vel.len() * 3.6);
        c.heading = Math.PI / 2; run(4); p("90 left at speed"); c.fwd = 0; t0 = t; x = s.pos.x; z = s.pos.z; while (Math.hypot(s.vel.x, s.vel.z) > 1) run(.05); System.out.printf("  stop in %.1f s, %.0f m%n", t - t0, Math.hypot(s.pos.x - x, s.pos.z - z)); run(4); p("stopped");
        c.up = -1; run(12); p("landing"); System.out.printf("  touch %.2f m/s x%d%n", s.touchVs, s.touches); c.up = 0; run(5); p("on the ground");
        up(); double dmin = 1e9, dmax = 0; for (int i = 0; i < 2400; i++) { double tx = 0, tz = -60; c.heading = Math.atan2(-(tx - s.pos.x), -(tz - s.pos.z)); c.side = 1; double d = Math.hypot(tx - s.pos.x, tz - s.pos.z); c.fwd = d > 62 ? .5 : 0; run(.0125); if (i > 800) { dmin = Math.min(dmin, d); dmax = Math.max(dmax, d); } } p("funnel"); System.out.printf("  circle %.0f..%.0f m%n", dmin, dmax);
        up(); c.up = 1; run(15); c.up = 0; run(3); p("high"); c.engineOn = false; run(3); p("engine out"); run(9); p("autorotation"); while (!s.onGround && t < 200) run(.05); System.out.printf("  arrived at %.1f m/s, crash %.2f%n", s.touchVs, s.crash);
        up(); c.up = 1; run(20); c.up = 0; c.fwd = 1; run(14); c.manual = true; c.fwd = -1; double p0 = 0, m = 0; t0 = t; boolean inv = false; while (t - t0 < 12) { run(.05); if (s.q.up().y < -.5) inv = true; if (inv && s.q.up().y > .95) break; } System.out.printf("loop: inverted %b, %.1f s, height %.0f, v %.0f%n", inv, t - t0, s.pos.y, s.vel.len()); c.manual = false; c.fwd = 0; run(8); p("recovered");
        c.manual = true; c.side = 1; t0 = t; double rolled = 0; while (rolled < 360 && t - t0 < 10) { run(.05); rolled += Math.abs(Math.toDegrees(s.omega.z)) * .05; } System.out.printf("roll %.1f s%n", t - t0); c.manual = false; c.side = 0; run(8); p("recovered");
        World wall = new World() { public double ground(double x1, double z1) { return 0; } public boolean solid(double x1, double y1, double z1) { return y1 < 0 || z1 < -40 && y1 < 60; } };
        up(); w = wall; c.fwd = 1; run(6); p("into a wall");
        if (K.tail != null) { up(); c.up = 1; run(10); c.up = 0; c.fwd = 1; run(20); s.tailOut = true; run(3); System.out.printf("tail gone at %.0f km/h: %.0f deg/s%n", s.vel.len() * 3.6, Math.toDegrees(s.omega.y)); c.fwd = 0; run(12); System.out.printf("  slowed down: %.0f deg/s%n", Math.toDegrees(s.omega.y)); c.engineOn = false; while (!s.onGround && t < 200) run(.05); run(3); System.out.printf("  engine off, down at %.1f m/s, spin %.0f, crash %.2f%n", s.touchVs, Math.toDegrees(s.omega.y), s.crash); }
        java.util.Random r = new java.util.Random(2); up(); c.up = 1; run(8); for (int i = 0; i < 500; i++) { c.fwd = r.nextInt(3) - 1; c.side = r.nextInt(3) - 1; c.up = r.nextInt(3) - 1; c.manual = r.nextInt(4) == 0; c.heading = r.nextDouble() * 6; run(.3); } p("random");
    }
}
