import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.TruckModel.*;
/** Drives the HIMARS model without the game. */
public class TruckTest {
    static State s; static Input c; static TankModel.Ground g; static double t, mp, mb;
    static void reset(TankModel.Ground gr) { g = gr; s = new State(); s.pos = new V3(0, gr.y(0, 0) + TruckModel.CG, 0); s.engine = 1; c = new Input(); c.engineOn = true; t = 0; run(1); }
    static void run(double d) { mp = mb = 0; for (double e = t + d; t < e; t += .0125) { TruckModel.step(s, c, .0125, g); mp = Math.max(mp, Math.abs(Math.toDegrees(Math.asin(s.q.forward().y)))); mb = Math.max(mb, Math.abs(s.q.bankDeg())); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static void p(String n) { System.out.printf("%-20s pos %.2f %.2f %.2f v %.1f km/h pitch %.1f bank %.1f hdg %.0f gear %d load %.2f max %.0f/%.0f%n", n, s.pos.x, s.pos.y, s.pos.z, s.forwardSpeed() * 3.6, Math.toDegrees(Math.asin(s.q.forward().y)), s.q.bankDeg(), Math.toDegrees(Math.atan2(-s.q.forward().x, -s.q.forward().z)), s.gear + 1, s.load, mp, mb); }
    public static void main(String[] a) {
        TankModel.Ground flat = (x, z) -> 0;
        reset(flat); p("parked"); c.drive = 1; double t0 = t; while (s.forwardSpeed() < 60 / 3.6 && t < 60) run(.05); System.out.printf("  0-60 %.1f s%n", t - t0); run(25); p("flat out");
        c.turn = 1; run(4); p("turn at speed"); c.turn = 0; run(2); p("straight"); c.drive = 0; c.brake = true; V3 q = s.pos; double v0 = s.forwardSpeed() * 3.6; while (s.vel.len() > .2) run(.05); System.out.printf("  braked from %.0f in %.0f m%n", v0, s.pos.sub(q).len()); c.brake = false;
        reset(flat); c.drive = .5; c.turn = 1; run(4); double mn = 1e9, mx = -1e9; for (int i = 0; i < 900; i++) { run(.0125); mn = Math.min(mn, s.pos.x); mx = Math.max(mx, s.pos.x); } p("full lock"); System.out.printf("  turning circle %.0f m%n", mx - mn);
        reset((x, z) -> z < -12 ? 1 : 0); c.drive = 1; run(6); p("one block up"); reset((x, z) -> z < -12 ? -1 : 0); c.drive = 1; run(6); p("one block down");
        reset((x, z) -> z > -6 ? 0 : Math.min(9, Math.floor((-z - 6) / 3) + 1)); c.drive = 1; run(7); c.drive = 0; run(3); p("on a 1 in 3 slope"); double z0 = s.pos.z; run(8); System.out.printf("  creep %.3f%n", s.pos.z - z0);
        reset((x, z) -> z < -12 ? 3 : 0); c.drive = 1; run(6); p("wall");
        reset(flat); c.target = new V3(1, 0, 0); t0 = t; while (!s.aligned && t < 60) run(.05); System.out.printf("launcher up in %.1f s, dir %s az %.0f%n", t - t0, TruckModel.podDir(s), Math.toDegrees(s.az)); for (int i = 0; i < 3; i++) { TruckModel.kick(s, 14e3); run(.8); } p("ripple"); c.target = null; t0 = t; while (s.el > .001 && t < 90) run(.05); System.out.printf("stowed in %.1f s%n", t - t0);
        java.util.Random r = new java.util.Random(4); reset((x, z) -> Math.floorMod((int) Math.floor(x) * 31 + (int) Math.floor(z) * 17, 5) / 2.0); for (int i = 0; i < 500; i++) { c.drive = r.nextInt(3) - 1; c.turn = r.nextInt(3) - 1; run(.3); } p("random on rubble");
    }
}
