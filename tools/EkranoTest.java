import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.EkranoModel.*;
/** Sails and flies the Lun without the game. */
public class EkranoTest {
    static State s; static Input c; static World w; static double t, hi, lo;
    static World sea = new World() { public double surface(double x, double z) { return 0; } public boolean water(double x, double z) { return true; } public double ground(double x, double z) { return -20; } };
    static void reset(World g) { w = g; s = new State(); s.pos = new V3(0, EkranoModel.CG - 2.4, 0); c = new Input(); t = 0; }
    static void run(double d) { hi = -1e9; lo = 1e9; for (double e = t + d; t < e; t += .0125) { EkranoModel.step(s, c, .0125, w); hi = Math.max(hi, s.height); lo = Math.min(lo, s.height); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static void p(String n) { System.out.printf("%-20s t %.0f x %.0f z %.0f height %.2f (%.1f..%.1f) v %.0f km/h vs %.1f pitch %.1f roll %.1f hdg %.0f thr %.2f blow %.2f wet %.2f spray %.2f crash %.2f%n", n, t, s.pos.x, s.pos.z, s.height, lo, hi, s.speed() * 3.6, s.vel.y, Math.toDegrees(s.pitch), Math.toDegrees(s.roll), Math.toDegrees(s.yaw), s.throttle, s.blow, s.wet, s.spray, s.crash); }
    static void cruise() { reset(sea); c.engineOn = true; run(8); c.throttle = 1; run(40); c.throttle = 0; }
    public static void main(String[] a) {
        reset(sea); run(20); p("afloat"); c.engineOn = true; run(8); c.throttle = 1; run(3);
        for (int i = 0; i < 8; i++) { run(4); p("run"); } c.throttle = 0; run(20); p("cruise");
        c.turn = 1; run(10); p("turn left"); System.out.printf("  radius %.0f m%n", s.speed() / Math.abs(s.yawRate)); c.turn = 0; run(25); p("straight");
        c.climb = 1; run(5); p("jump 5 s"); run(10); p("jump 15 s"); run(20); p("jump 35 s"); c.climb = 0; run(12); p("back on the cushion");
        c.throttle = -1; run(3); c.throttle = 0; double z = s.pos.z, t0 = t; while (s.speed() > 1 && t < 900) { c.brake = true; run(.1); } p("stopped"); System.out.printf("  in %.0f s, %.0f m%n", t - t0, Math.abs(s.pos.z - z));
        c.brake = false; run(15); p("rocking");
        World isle = new World() { double h(double z1) { double d = -z1 - 3200; return d > 0 && d < 300 ? 14 : 0; } public double surface(double x, double z1) { return h(z1); } public boolean water(double x, double z1) { return h(z1) == 0; } public double ground(double x, double z1) { double h = h(z1); return h > 0 ? h : -20; } };
        cruise(); w = isle; System.out.printf("before the island z %.0f%n", s.pos.z); double low = 99; while (s.pos.z > -3700 && t < 400) { run(.05); low = Math.min(low, s.height); } p("over an island"); System.out.printf("  lowest %.1f%n", low);
        World cliff = new World() { public double surface(double x, double z1) { return z1 < -2600 ? 90 : 0; } public boolean water(double x, double z1) { return z1 >= -2600; } public double ground(double x, double z1) { return z1 < -2600 ? 90 : -20; } };
        cruise(); w = cliff; run(20); p("into a cliff");
        cruise(); s.sink = .001; for (int i = 0; i < 5; i++) { for (int k = 0; k < 20; k++) { s.sink = Math.min(1, s.sink + .1 / 14); run(.1); } p("sinking"); }
        World land = new World() { public double surface(double x, double z1) { return 0; } public boolean water(double x, double z1) { return false; } public double ground(double x, double z1) { return 0; } };
        cruise(); w = land; run(6); p("over flat land"); c.throttle = -1; run(40); p("stopped on land");
        java.util.Random r = new java.util.Random(3); cruise(); for (int i = 0; i < 400; i++) { c.throttle = r.nextInt(3) - 1; c.turn = r.nextInt(3) - 1; c.climb = r.nextInt(3) - 1; run(.4); } p("random");
    }
}
