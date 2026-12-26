import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.Pickup.*;
/** Drives the pickups without the game. */
public class PickupTest {
    static Spec k; static State s; static Input c; static TankModel.Ground g; static double t, mp, mb, my;
    static void reset(TankModel.Ground gr) { g = gr; s = new State(); s.pos = new V3(0, gr.y(0, 0) + k.cg, 0); s.engine = 1; c = new Input(); c.engineOn = true; t = 0; run(1); }
    static void run(double d) { mp = mb = 0; my = -99; for (double e = t + d; t < e; t += .0125) { Pickup.step(k, s, c, .0125, g); mp = Math.max(mp, Math.abs(Math.toDegrees(Math.asin(s.q.forward().y)))); mb = Math.max(mb, Math.abs(s.q.bankDeg())); my = Math.max(my, s.pos.y); if (!s.finite()) throw new RuntimeException("NaN"); } }
    static void p(String n) { V3 f = s.q.forward(); double hd = Math.toDegrees(Math.atan2(-f.x, -f.z)), vd = Math.toDegrees(Math.atan2(-s.vel.x, -s.vel.z)); System.out.printf("%-18s pos %.2f %.2f %.2f v %.1f pitch %.1f bank %.1f hdg %.0f drift %.0f gear %d load %.2f skid %.1f max %.0f/%.0f top %.1f hit %.1f%n", n, s.pos.x, s.pos.y, s.pos.z, s.vel.len() * 3.6, Math.toDegrees(Math.asin(f.y)), s.q.bankDeg(), hd, s.vel.len() < 1 ? 0 : hd - vd, s.gear + 1, s.load, s.skid, mp, mb, my, s.hit); }
    public static void main(String[] a) {
        java.util.List<Spec> all = new java.util.ArrayList<>(java.util.List.of(Pickup.V9, Pickup.SHAKAL, Pickup.SHERSHEN)); all.addAll(java.util.List.of(Convoy.ALL));
        for (Spec q : all) {
            k = q; System.out.println("== " + k.id); TankModel.Ground flat = (x, z) -> 0;
            reset(flat); p("parked"); c.drive = 1; double t0 = t; while (s.forwardSpeed() < 100 / 3.6 && t < 60) run(.05); System.out.printf("  0-100 %.1f s%n", t - t0); run(40); p("flat out"); c.turn = 1; run(3); p("turn at speed"); c.turn = 0; run(2); p("straight");
            c.drive = -1; V3 o = s.pos; double v0 = s.forwardSpeed() * 3.6; while (s.forwardSpeed() > .5) run(.02); System.out.printf("  braked from %.0f in %.0f m%n", v0, s.pos.sub(o).len()); run(3); p("reverse");
            reset(flat); c.drive = 1; while (s.forwardSpeed() < 70 / 3.6) run(.05); c.turn = 1; c.brake = true; run(.8); p("handbrake"); c.brake = false; run(.7); p("caught"); c.turn = 0; run(1.5); p("after");
            reset(flat); c.drive = .4; c.turn = 1; run(3); double mn = 1e9, mx = -1e9; for (int i = 0; i < 1400; i++) { run(.0125); mn = Math.min(mn, s.pos.x); mx = Math.max(mx, s.pos.x); } System.out.printf("  circle %.0f m%n", mx - mn);
            reset((x, z) -> z < -12 ? 1 : 0); c.drive = 1; run(4); p("step up"); reset((x, z) -> z < -80 && z > -100 ? 1 : 0); c.drive = 1; run(3.2); p("before"); run(5); p("kerb at speed"); reset((x, z) -> z < -80 ? -4 : 0); c.drive = 1; run(9); p("off a cliff");
            reset((x, z) -> z > -6 ? 0 : Math.min(20, Math.floor((-z - 6) / 2) + 1)); c.drive = 1; run(5); p("1 in 2 stairs"); c.drive = 0; run(3); double z0 = s.pos.z; run(6); System.out.printf("  creep %.3f%n", s.pos.z - z0);
            reset((x, z) -> z < -50 ? 3 : 0); c.drive = 1; run(6); p("wall"); reset((x, z) -> x < -1.8 ? 3 : 0); c.drive = 1; c.turn = .4; run(4); p("along a wall");
            java.util.Random r = new java.util.Random(4); reset((x, z) -> Math.floorMod((int) Math.floor(x) * 31 + (int) Math.floor(z) * 17, 5) / 2.0); double wb = 0; for (int i = 0; i < 500; i++) { c.drive = r.nextInt(4) > 0 ? 1 : -1; c.turn = r.nextInt(3) - 1; run(.3); wb = Math.max(wb, mb); } p("rubble"); System.out.printf("  worst bank %.0f%n", wb);
            reset(flat); s.q = Quat.fromYawPitchRoll(0, 0, 80); run(4); p("on its side");
            for (double roll : new double[]{180, 95, 60, 30}) {                                    // the way Solid does it: hull on the ground, then the crew rocks it back
                reset(flat); s.shape = Shapes.pickup(k); s.pos = new V3(0, 3, 0); s.q = Quat.axisAngle(new V3(0, 0, 1), Math.toRadians(roll)); double high = 0, back = -1; c.engineOn = false;
                for (int i = 0; i < 80 * 25; i++) { Pickup.step(k, s, c, .0125, g); double up = s.q.up().y; if (up < .85) Dynamics.lie(s, g, up < .6, .55, .0125); if (i > 800 && up < .86) Dynamics.upright(s, .0125); else if (i > 800 && back < 0) back = (i - 800) / 80.0; if (i == 800) System.out.printf("  roll %.0f: up %.2f y %.2f v %.2f w %.2f", roll, up, s.pos.y, s.vel.len(), s.omega.len()); if (i > 80) high = Math.max(high, s.pos.y); }
                System.out.printf(" | highest %.1f, back in %.1f s, y %.2f v %.2f%n", high, back, s.pos.y - k.cg, s.vel.len());
            }
            if (k.draught > 0) { reset((x, z) -> z > -8 ? 0 : -6); c.water = -0.3; c.drive = 1; run(4); p("into the lake"); run(10); p("swimming"); c.turn = 1; run(4); p("turning"); reset((x, z) -> z > -8 ? 0 : z > -30 ? -6 : -0.8); c.water = -0.3; c.drive = 1; run(35); p("out again"); reset((x, z) -> z > -8 ? 0 : z > -30 ? -4 : 0); c.water = -0.1; c.drive = 1; run(25); p("steep bank"); c.water = -1e9; }
        }
    }
}
