import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.DroneModel.*;
/** Second wave of drones without the game: hits, circles, and landings from every side. */
public class UavTest {
    public static void main(String[] a) {
        java.util.Random rnd = new java.util.Random(3);
        for (int n = 4; n < DroneModel.ALL.length; n++) {
            Spec k = DroneModel.ALL[n];
            State s = new State(); s.pos = new V3(0, k.startY(), k.startZ()); s.dir = new V3(0, Math.sin(k.pitch()), -Math.cos(k.pitch())); s.armed = true; double t = 0;
            while (s.phase == DroneModel.RAIL) { DroneModel.step(k, s, null, 1, .0125); t += .0125; }
            System.out.printf("%-12s off after %.1f s, %.0f m, at %.0f m/s", k.id(), t, Math.abs(s.pos.z), s.speed);
            V3 target = new V3(300, 0, -900); double low = 99, best = 1e9;
            if (!k.plane()) {
                while (s.pos.y > 0 && t < 200) { DroneModel.step(k, s, DroneModel.route(k, s, target, 0, 0, k.cruise(), true), 1, .0125); t += .0125; if (s.age < 6) low = Math.min(low, s.pos.y); best = Math.min(best, target.sub(s.pos).len()); }
                System.out.printf(", low %.1f, miss %.1f m after %.0f s at %.0f m/s", low, best, t, s.speed);
                int bad = 0; double worst = 0;
                for (int j = 0; j < 300; j++) { s.phase = DroneModel.FLY; s.age = 9; s.pos = new V3(0, 15 + rnd.nextDouble() * 60, 0); double an = rnd.nextDouble() * 6.28; s.dir = new V3(Math.cos(an), 0, Math.sin(an)); s.speed = k.vMax(); V3 g = new V3(rnd.nextGaussian() * 120, 0, rnd.nextGaussian() * 120), v = k.seeker() ? new V3(rnd.nextGaussian() * 7, 0, rnd.nextGaussian() * 7) : V3.ZERO; double m = 1e9, tt = 0; while (s.pos.y > 0 && tt < 90) { g = g.add(v.mul(.0125)); double lead = Math.min(4, g.sub(s.pos).len() / s.speed); DroneModel.step(k, s, DroneModel.dive(k, s, g.add(v.mul(lead))), 1, .0125); tt += .0125; m = Math.min(m, g.sub(s.pos).len()); } worst = Math.max(worst, m); if (m > 3) bad++; }
                System.out.printf("; %s: %d of 300 over 3 m, worst %.1f%n", k.seeker() ? "moving vehicles" : "spots", bad, worst);
            } else System.out.println();
            s.pos = new V3(300, 80, 0); s.dir = new V3(0, 0, -1); s.phase = DroneModel.FLY; s.age = 9; s.speed = k.vMax(); double lo = 1e9, hi = 0;
            for (int i = 0; i < 9600; i++) { DroneModel.step(k, s, DroneModel.orbit(s, 0, 0, k.circle(), DroneModel.climb(s, 80)), 0.8, .0125); if (i > 4800) { double d = Math.hypot(s.pos.x, s.pos.z); lo = Math.min(lo, d); hi = Math.max(hi, d); } }
            System.out.printf("             circle of %.0f: %.0f..%.0f m, height %.0f%n", k.circle(), lo, hi, s.pos.y);
            if (!k.plane()) continue;
            double off = 0, along0 = 1e9, along1 = -1e9, sink = 0, head = 0, time = 0;
            for (int j = 0; j < 200; j++) {
                double an = rnd.nextDouble() * 6.28, r = rnd.nextDouble() * 1500; s.pos = new V3(Math.cos(an) * r, 40 + rnd.nextDouble() * 200, Math.sin(an) * r); an = rnd.nextDouble() * 6.28; s.dir = new V3(Math.cos(an), 0, Math.sin(an)); s.speed = k.vMax(); s.phase = DroneModel.FLY; s.age = 9; s.bank = 0; int st = 0; t = 0;
                V3 home = new V3(0, k.startY(), 0), ahead = new V3(0, 0, -1);
                while (s.phase == DroneModel.FLY && t < 400) {
                    double rr = k.vMax() * 0.6 / k.turn(), far = st == 0 ? rr * 4 + 150 : rr * 1.6 + 150; V3 p = home.sub(ahead.mul(far)); if (st < 2 && DroneModel.passed(k, s, p.x, p.z)) st++;
                    DroneModel.step(k, s, DroneModel.landing(k, s, home, ahead, st, 60), st == 2 ? 0 : 0.6, .0125); t += .0125;
                    if (s.pos.y <= k.startY()) { if (st < 2) { System.out.println("CRASH stage " + st); break; } s.phase = DroneModel.ROLL; sink = Math.min(sink, s.speed * s.dir.y); head = Math.max(head, Math.toDegrees(Math.acos(Math.min(1, -s.dir.z / Math.hypot(s.dir.x, s.dir.z))))); }
                }
                if (s.phase != DroneModel.ROLL) { System.out.println("never landed"); continue; }
                while (s.phase == DroneModel.ROLL) DroneModel.step(k, s, null, 0, .0125);
                off = Math.max(off, Math.abs(s.pos.x)); along0 = Math.min(along0, -s.pos.z); along1 = Math.max(along1, -s.pos.z); time = Math.max(time, t);
            }
            System.out.printf("             200 landings: off the line %.1f, stops %.0f..%.0f m from the start, sink %.1f, heading off %.1f deg, up to %.0f s%n", off, along0, along1, sink, head, time);
        }
    }
}
