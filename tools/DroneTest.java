import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.DroneModel.*;
/** Flies the drones without the game. */
public class DroneTest {
    public static void main(String[] a) {
        for (Spec k : new Spec[]{DroneModel.LIUTYI, DroneModel.KOSA, DroneModel.LIS, DroneModel.TU141}) {
            State s = new State(); s.pos = new V3(0, k.startY(), k.startZ()); s.dir = new V3(0, Math.sin(k.pitch()), -Math.cos(k.pitch())); s.armed = true;
            V3 target = new V3(300, 0, -900); double t = 0, low = 99, best = 1e9; 
            while (s.phase == DroneModel.RAIL) { DroneModel.step(k, s, null, 1, .0125); t += .0125; }
            System.out.printf("%s off the rail after %.1f s at %.0f m/s, q fwd %s dir %s%n", k.id(), t, s.speed, s.q().forward(), s.dir);
            while (s.pos.y > 0 && t < 200) { DroneModel.step(k, s, DroneModel.route(k, s, target, 0, 0, k.cruise(), true), 1, .0125); t += .0125; if (s.age < 6) low = Math.min(low, s.pos.y); best = Math.min(best, target.sub(s.pos).len()); }
            System.out.printf("   lowest after launch %.1f, hit %.1f m off after %.0f s at %.0f m/s bank %.0f%n", low, best, t, s.speed, Math.toDegrees(s.bank));
            double[][] way = {{400, -300}, {-200, -700}, {100, -1300}, {0, -1500}}; int leg = 0; s.pos = new V3(0, 5, 0); s.dir = new V3(0, 0, -1); s.age = 3; s.drift = null; t = 0; double hi = 0;
            while (s.pos.y > 0 && t < 200) { boolean end = leg == 3; if (!end && DroneModel.passed(k, s, way[leg][0], way[leg][1])) { leg++; continue; } DroneModel.step(k, s, DroneModel.route(k, s, new V3(way[leg][0], 0, way[leg][1]), 0, 0, 60, end), 1, .0125); t += .0125; hi = Math.max(hi, s.pos.y); }
            System.out.printf("   program of 4 points: leg %d, %.0f s, height %.0f, miss %.1f m%n", leg + 1, t, hi, new V3(0, 0, -1500).sub(s.pos).len());
            s.pos = new V3(0, 100, 0); s.dir = new V3(0, 0, -1); double x0 = 1e9, x1 = -1e9; for (int i = 0; i < 2400; i++) { V3 r = new V3(-s.dir.z, 0, s.dir.x); DroneModel.step(k, s, r, 1, .0125); if (i > 800) { x0 = Math.min(x0, s.pos.x); x1 = Math.max(x1, s.pos.x); } } System.out.printf("   turning circle %.0f m, bank right %.0f, q bank %.0f%n", x1 - x0, Math.toDegrees(s.bank), s.q().bankDeg());
            int bad = 0; double worst = 0; java.util.Random rnd = new java.util.Random(7); for (int j = 0; j < 300; j++) { s.phase = DroneModel.FLY; s.age = 9; s.pos = new V3(0, 15 + rnd.nextDouble() * 60, 0); double an = rnd.nextDouble() * 6.28; s.dir = new V3(Math.cos(an), 0, Math.sin(an)); s.speed = k.vMax(); V3 g = new V3(rnd.nextGaussian() * 120, 0, rnd.nextGaussian() * 120); double m = 1e9, tt = 0; while (s.pos.y > 0 && tt < 90) { DroneModel.step(k, s, DroneModel.dive(k, s, g), 1, .0125); tt += .0125; m = Math.min(m, g.sub(s.pos).len()); } worst = Math.max(worst, m); if (m > 4) bad++; } System.out.printf("   spot attacks from anywhere: %d of 300 miss by over 4 m, worst %.1f%n", bad, worst);
            if (k.hunter()) { s.pos = V3.ZERO; s.dir = new V3(0, 0, -1); s.speed = 40; V3 prey = new V3(150, 60, -200); V3 v = new V3(-40, 0, 0); best = 1e9; for (int i = 0; i < 1600; i++) { prey = prey.add(v.mul(.0125)); DroneModel.step(k, s, DroneModel.chase(s, prey, v), 1, .0125); best = Math.min(best, prey.sub(s.pos).len()); } System.out.printf("   intercept miss %.2f m%n", best); }
            if (k.chute()) { s.pos = new V3(0, 80, 0); s.phase = DroneModel.CHUTE; t = 0; while (s.pos.y > 0) { DroneModel.step(k, s, null, 0, .0125); t += .0125; } System.out.printf("   chute: down in %.1f s, sink %.1f, drift %.0f m%n", t, s.vel().y, Math.hypot(s.pos.x, s.pos.z)); }
        }
    }
}
