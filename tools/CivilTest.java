import com.monolith.f35b.physics.*;
import com.monolith.f35b.physics.DroneModel.*;
import java.util.*;
/** The peaceful drones without the game: copter handling, field rows, patrol circle, parachute. */
public class CivilTest {
    public static void main(String[] a) {
        double dt = .0125;
        for (Spec k : new Spec[]{DroneModel.QUAD, DroneModel.AGRO}) {
            State s = new State(); s.hover = true; s.pos = new V3(0, k.startY(), 0); s.armed = true; double t = 0;
            while (s.age < 1.2) { DroneModel.hover(k, s, V3.ZERO, 0, dt); t += dt; }
            System.out.printf("%s up after %.1f s at %.1f m%n", k.id(), t, s.pos.y);
            for (int i = 0; i < 400; i++) DroneModel.hover(k, s, new V3(0, 0, -k.vMax()), 0, dt);
            System.out.printf("   ahead %.1f m/s, nose %s (down when y<0), bank %.0f%n", s.speed, s.q().forward(), Math.toDegrees(s.bank));
            V3 p = s.pos; for (t = 0; s.speed > .2; t += dt) DroneModel.hover(k, s, V3.ZERO, 0, dt); System.out.printf("   stops in %.1f m, %.1f s%n", s.pos.sub(p).len(), t);
            for (int i = 0; i < 400; i++) DroneModel.hover(k, s, new V3(-k.vMax(), 0, 0), 0, dt); System.out.printf("   to the left: bank %.0f, left wing %s (y<0 is low)%n", Math.toDegrees(s.bank), s.q().rot(new V3(-1, 0, 0)));
            double[][] way = {{30, -60}, {-40, -20}, {10, 15}}; s.pos = new V3(0, 10, 0); s.drift = V3.ZERO; t = 0; for (double[] w : way) { double t0 = t; while (Math.hypot(w[0] - s.pos.x, w[1] - s.pos.z) > .8 && t < 300) { V3 v = DroneModel.glide(k, s, w[0], w[1], 0, 0, 12, k.vMax() * .9); DroneModel.hover(k, s, v, Math.atan2(-v.x, -v.z), dt); t += dt; } System.out.printf("   point %.0f %.0f in %.1f s, height %.1f%n", w[0], w[1], t - t0, s.pos.y); }
            for (t = 0; s.pos.y > k.startY() && t < 60; t += dt) DroneModel.hover(k, s, DroneModel.settle(s, 10, 15, k.startY()), 0, dt); System.out.printf("   lands in %.1f s at %.1f m/s, %.2f m off%n", t, -s.drift.y, Math.hypot(s.pos.x - 10, s.pos.z - 15));
        }
        Random r = new Random(4); int bad = 0, most = 0; double worst = 1;
        for (int n = 0; n < 400; n++) {
            Set<Long> bed = new HashSet<>(); List<int[]> cells = new ArrayList<>(); int w = 1 + r.nextInt(50), h = 1 + r.nextInt(50), ox = r.nextInt(200) - 100, oz = r.nextInt(200) - 100; boolean round = r.nextInt(3) == 0;
            for (int x = 0; x < w; x++) for (int z = 0; z < h; z++) if (x % 9 != 4 && (!round || Math.hypot((x + .5) / w * 2 - 1, (z + .5) / h * 2 - 1) <= 1)) cells.add(new int[]{ox + x, oz + z});
            if (cells.isEmpty()) continue;
            int[] p = Field.plan(cells, r.nextInt(300) - 150, r.nextInt(300) - 150, 120); most = Math.max(most, p.length / 2); int hit = 0;
            for (int[] c : cells) { boolean ok = false; for (int i = 0; i + 3 < p.length && !ok; i += 2) { double lx = Math.min(p[i], p[i + 2]) - 3, hx = Math.max(p[i], p[i + 2]) + 3, lz = Math.min(p[i + 1], p[i + 3]) - 3, hz = Math.max(p[i + 1], p[i + 3]) + 3; ok = (p[i] == p[i + 2] || p[i + 1] == p[i + 3]) && c[0] >= lx && c[0] <= hx && c[1] >= lz && c[1] <= hz; } if (ok) hit++; }
            worst = Math.min(worst, hit / (double) cells.size()); if (hit < cells.size()) bad++;
        }
        System.out.printf("fields: %d of 400 not covered whole, worst %.3f, most points %d%n", bad, worst, most);
        System.out.println("example " + Arrays.toString(Field.plan(rect(-10, 10, -20, -5), 0, 0, 120)));
        Spec k = DroneModel.ORLAN; State s = new State(); s.pos = new V3(0, k.startY(), k.startZ()); s.dir = new V3(0, Math.sin(k.pitch()), -Math.cos(k.pitch())); s.armed = true; double low = 9, lo = 1e9, hi = 0;
        for (int i = 0; i < 80 * 120; i++) { V3 v = DroneModel.circle(s, 200, -200, 80, DroneModel.clampClimb(60 - s.pos.y)); DroneModel.step(k, s, v, .6, dt); if (s.phase == DroneModel.FLY && s.age < 5) low = Math.min(low, s.pos.y); if (i > 80 * 60) { double d = Math.hypot(s.pos.x - 200, s.pos.z + 200); lo = Math.min(lo, d); hi = Math.max(hi, d); } }
        System.out.printf("orlan: lowest after launch %.1f, circles at %.0f to %.0f m, height %.0f, speed %.0f%n", low, lo, hi, s.pos.y, s.speed);
        s.phase = DroneModel.CHUTE; V3 p = s.pos; double t = 0; while (s.pos.y > 0) { DroneModel.step(k, s, null, 0, dt); t += dt; } System.out.printf("orlan: under the parachute %.0f s, drift %.0f m%n", t, Math.hypot(s.pos.x - p.x, s.pos.z - p.z));
    }
    static List<int[]> rect(int x0, int x1, int z0, int z1) { List<int[]> l = new ArrayList<>(); for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) l.add(new int[]{x, z}); return l; }
}
