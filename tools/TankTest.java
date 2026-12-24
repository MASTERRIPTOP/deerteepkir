import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.TankModel.*;
/** Drives the tank model without the game. */
public class TankTest {
    static final boolean M2 = Boolean.getBoolean("m2"); static State s; static Input c; static Ground g; static double t, maxP;
    static void reset(Ground gr, double x, double z) { g = gr; s = new State(System.getProperty("fleet") != null ? Fleet.of(System.getProperty("fleet")).spec : M2 ? TankModel.M2A3 : Boolean.getBoolean("prigovor") ? TankModel.PRIGOVOR : Boolean.getBoolean("raskol") ? TankModel.RASKOL : Boolean.getBoolean("cent") ? TankModel.CENTURION : Boolean.getBoolean("jagd") ? TankModel.JAGDTIGER : Boolean.getBoolean("fv") ? TankModel.FV4005 : Boolean.getBoolean("sprut") ? TankModel.SPRUT : TankModel.T90M); s.pos = new V3(x, gr.y(x, z) + s.sp.cg, z); s.engine = 1; c = new Input(); c.engineOn = true; t = 0; run(1); }
    static void run(double sec) { maxP = 0; for (double e = t + sec; t < e; t += .0125) { TankModel.step(s, c, .0125, g); maxP = Math.max(maxP, Math.abs(pitch())); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static double pitch() { return Math.toDegrees(Math.asin(s.q.forward().y)); }
    static void p(String w) { System.out.printf("%-34s pos %.2f %.2f %.2f v %.1f km/h pitch %.1f bank %.1f gear %d rpm %.2f load %.2f maxPitch %.1f%n", w, s.pos.x, s.pos.y, s.pos.z, s.forwardSpeed() * 3.6, pitch(), s.q.bankDeg(), s.gear + 1, s.rpm, s.load, maxP); }
    public static void main(String[] a) {
        Ground flat = (x, z) -> 0;
        reset(flat, 0, 0); p("parked"); run(10); p("parked +10 s");
        c.drive = 1; double t0 = t; while (s.forwardSpeed() < 50 / 3.6 && t < 60) run(.05); System.out.printf("0-50 km/h %.1f s%n", t - t0); run(10); p("flat out");
        c.turn = 1; run(4); System.out.printf("turn at speed %.0f deg/s%n", Math.toDegrees(s.omega.y)); p("turning"); c.turn = 0; run(1);
        c.drive = 0; c.brake = true; double z0 = s.pos.z, x0 = s.pos.x, v0 = s.forwardSpeed() * 3.6; t0 = t; while (Math.abs(s.forwardSpeed()) > .1) run(.05); System.out.printf("braking from %.0f: %.1f m %.1f s, dive %.1f%n", v0, Math.hypot(s.pos.z - z0, s.pos.x - x0), t - t0, maxP); run(1); p("stopped");
        c.brake = false; c.turn = 1; run(3); System.out.printf("pivot %.0f deg/s%n", Math.toDegrees(s.omega.y)); c.turn = 0; run(2); p("after pivot"); c.drive = -1; run(5); p("reverse");
        reset((x, z) -> z < -10 ? 1 : 0, 0, 0); c.drive = 1; run(6); p("one block up"); run(3); p("  later");
        reset((x, z) -> z < -10 ? -1 : 0, 0, 0); c.drive = 1; run(6); p("one block down");
        reset((x, z) -> z > -6 ? 0 : Math.min(8, Math.floor((-z - 6) / 2) + 1), 0, 0); c.drive = 1; run(14); p("stairs 1 in 2");
        c.drive = 0; reset((x, z) -> z > -6 ? 0 : Math.min(20, Math.floor((-z - 6) / 3) + 1), 0, 0); c.drive = 1; run(6); c.drive = 0; run(3); p("stopped on 1 in 3"); double hz = s.pos.z; run(10); System.out.printf("   creep %.3f m%n", s.pos.z - hz);
        reset((x, z) -> z < -10 ? 3 : 0, 0, 0); c.drive = 1; run(8); p("into a wall");
        reset((x, z) -> z < -10 && x > 0 ? 3 : 0, 0, 0); c.drive = 1; run(5); c.turn = 1; run(6); p("off the wall");
        reset(flat, 0, 0); c.aim = new V3(1, 0, 0); t0 = t; while (TankModel.bore(s).x < .9999 && t < 9) run(.05); System.out.printf("turret 90 deg in %.1f s%n", t - t0);
        TankModel.fire(s); run(1.5); System.out.printf("shot over the side: bank %.2f%n", s.q.bankDeg()); double mb = 0; TankModel.fire(s); for (int i = 0; i < 40; i++) { run(.0125); mb = Math.max(mb, Math.abs(s.q.bankDeg())); } System.out.printf("  max rock sideways %.2f%n", mb);
        c.aim = new V3(0, 0, -1); run(5); TankModel.fire(s); run(1.5); System.out.printf("shot forward rocks %.2f deg, moved %.2f m%n", maxP, s.pos.z); run(3);
        reset((x, z) -> (Math.floorMod((int) Math.floor(z / 3), 2) == 0 ? 0 : .5), 0, 0); c.aim = new V3(0, 0, -1); c.drive = .45; run(3); double e = 0, em = 0; int n = 0; for (int i = 0; i < 800; i++) { run(.0125); double d = Math.toDegrees(Math.acos(Math.min(1, -TankModel.bore(s).z))); e += d; em = Math.max(em, d); n++; } p("bumps"); System.out.printf("stabiliser error mean %.2f max %.2f deg%n", e / n, em);
        java.util.Random r = new java.util.Random(4); reset((x, z) -> Math.floorMod((int) Math.floor(x) * 31 + (int) Math.floor(z) * 17, 5) / 2.0, 0, 0); for (int i = 0; i < 600; i++) { c.drive = r.nextInt(3) - 1; c.turn = r.nextInt(3) - 1; c.brake = r.nextInt(6) == 0; if (i % 20 == 0) TankModel.fire(s); run(.2); } p("random on rubble");
    }
}
