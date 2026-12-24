import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.GiantModel.*;
/** javac -d /tmp/g ../src/main/java/com/monolith/f35b/physics/*.java GiantTest.java && java -cp /tmp/g GiantTest */
public class GiantTest {
    static State s; static Input c; static double t; static int bad;
    static void run(double sec) { for (int i = 0; i < sec * 80; i++) { GiantModel.step(s, c, 0.0125, (x, z) -> 64); t += 0.0125; } }
    static void log(String w) { System.out.printf("%-26s t %5.0f  dist %5.0f  h %6.1f  v %4.0f km/h  vy %5.1f  pitch %5.1f bank %5.1f  thr %.2f stall %.2f crash %.3f%n", w, t, Math.hypot(s.pos.x, s.pos.z), s.height, s.speed() * 3.6, s.vel.y, Math.toDegrees(s.pitch), Math.toDegrees(s.roll), s.throttle, s.stall, s.crash); }
    static void ok(String w, boolean b) { System.out.println((b ? "  ok   " : "  FAIL ") + w); if (!b) bad++; }
    static void fly(double cargo) {
        s = new State(GiantModel.AN124); c = new Input(); s.cargo = cargo; s.pos = new V3(0, 64 + s.sp.cg, 0); t = 0;
        System.out.printf("%n== cargo %.0f t, stalls at %.0f km/h%n", cargo / 1000, GiantModel.lowest(s) * 3.6);
        run(5); log("standing"); ok("stands still and level", Math.abs(s.pos.y - 64 - s.sp.cg) < 0.3 && s.crash == 0 && s.vel.len() < 0.05);
        c.noseOpen = true; run(8); log("nose open, kneeling"); ok("nose open and kneeling", s.nose == 1 && s.pitch < -0.04); c.noseOpen = false; run(8);
        c.engineOn = true; run(8); c.throttle = 1; double z0 = s.pos.z; c.climb = 1; while (s.height < 3 && t < 200) run(0.1); double roll = Math.abs(s.pos.z - z0); log("airborne"); System.out.printf("  take-off run %.0f blocks%n", roll);
        ok("leaves the ground within 750 blocks", roll < 750 && s.crash == 0); c.gearDown = false; run(12); log("climbing"); ok("climbs", s.vel.y > 3); run(20); log("climbing");
        c.climb = 0; run(25); double h = s.height; log("level"); run(10); ok("holds its height", Math.abs(s.height - h) < 6); c.turn = 1; double y = s.yaw; run(12); log("turning left"); ok("turns", s.yaw - y > 0.2 && s.roll > 0.35); c.turn = 0; run(8); ok("levels out", Math.abs(s.roll) < 0.05);
        run(30); log("fast"); double vmax = s.speed(); ok("700..900 km/h", vmax * 3.6 > 600 && vmax * 3.6 < 950);
        c.throttle = -1; run(3); c.throttle = 0; c.climb = 0; while (s.speed() > GiantModel.lowest(s) * 1.35 && t < 900) run(0.5); c.climb = -1; c.brake = true; while (s.height > 260 && t < 1200) run(0.1); c.climb = 0; while (s.speed() > GiantModel.lowest(s) * 1.6 && t < 1300) run(0.1); c.brake = false; c.gearDown = true; run(7); c.climb = -1; log("approach");
        double keep = 1.28; while (!s.landed && t < 1800) { c.throttle = s.speed() < GiantModel.lowest(s) * keep ? 1 : -1; run(0.1); } log("touchdown"); ok("soft landing", s.crash < 0.02);
        double z1 = Math.hypot(s.pos.x, s.pos.z); c.climb = 0; c.throttle = -1; c.brake = true; V3 a = s.pos; run(40); log("stopped"); double r = s.pos.sub(a).len(); System.out.printf("  landing run %.0f blocks%n", r); ok("stops within 700", r < 700 && s.speed() < 1);
        ok("finite", s.finite());
    }
    public static void main(String[] a) {
        fly(0); fly(50e3); fly(150e3);
        s = new State(GiantModel.AN124); c = new Input(); s.pos = new V3(0, 400, 0); s.vel = new V3(0, 0, -120); s.gear = 0; c.gearDown = false; c.engineOn = true; s.engine = 1; t = 0; c.climb = 1; run(60); log("climb with idle engines"); ok("does not climb for ever without thrust", s.vel.y < 1);
        System.out.println(bad == 0 ? "ALL OK" : bad + " FAILED");
    }
}
