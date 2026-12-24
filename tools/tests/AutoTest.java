import com.monolith.f35b.physics.*;
import java.lang.reflect.Field;
/** Flies every aircraft by its autopilot over flat and hilly country without the game: take-off, points, circle, landing. */
public class AutoTest {
    static double hill(double x, double z, boolean flat) { return flat ? -60 : -60 + Math.max(0, 70 * Math.sin(x / 400) * Math.cos(z / 520)); }
    public static void main(String[] q) throws Exception {
        boolean say = q.length > 0;
        for (Field f : Airframe.class.getFields()) {
            if (f.getType() != Airframe.class || say && !f.getName().equals(q[0])) continue;
            Airframe a = (Airframe) f.get(null);
            for (int t = 0; t < 4; t++) fly(f.getName(), a, t, say);
        }
    }
    static void fly(String name, Airframe a, int test, boolean say) {
        boolean flat = test != 1;
        FlightModel.Ground g = new FlightModel.Ground() {
            public double surfaceY(double x, double z) { return Math.hypot(x, z) < 1500 ? -60 : hill(x, z, flat); }
        };
        FlightState s = new FlightState(); Controls c = new Controls(); AutoFlight ap = new AutoFlight();
        s.fuel = a.fuelMax; s.pos = new V3(0, -60 + a.gearLeft.z + a.wheelR, 0); s.q = Quat.ID;
        ap.height = test == 2 ? 80 : 130;
        ap.points.add(new double[]{0, -3000}); ap.points.add(new double[]{2500, -4500}); ap.points.add(new double[]{4000, -1000});
        if (test != 1) { ap.points.add(new double[]{test == 2 ? 900 : 0, test == 2 ? -1200 : 1600}); ap.points.add(new double[]{0, 200}); }
        if (test == 3) { ap.points.clear(); ap.points.add(new double[]{0, 200}); s.pos = new V3(0, 45, 3700); s.vel = new V3(0, 0, -125); s.engine = 1; s.n1 = 0.6; s.gear = 0; }
        ap.start(test == 1 ? AutoFlight.ROUTE : AutoFlight.LAND, s);
        double low = 1e9, t = 0, maxB = 0, dev = 0; int ph = -1; double off = -1; String log = "";
        for (int i = 0; i < 20 * 900 && ap.on(); i++) {
            ap.step(a, s, c, g, 0.05); c.canopyOpen = false; for (int k = 0; k < 4; k++) FlightModel.step(a, s, c, 0.0125, g); t += 0.05;
            double agl = s.pos.y - a.gearLeft.z - a.wheelR - g.surfaceY(s.pos.x, s.pos.z);
            if (off < 0 && agl > 3) off = -s.pos.z;
            if (ap.phase >= 3 && ap.phase <= 4 && t > 60) { low = Math.min(low, agl); if (ap.phase == 4) dev = Math.max(dev, Math.abs(ap.left(s.pos) - ap.loiter)); }
            maxB = Math.max(maxB, Math.abs(s.q.bankDeg()));
            if (ap.phase != ph) { ph = ap.phase; log += " " + ph + "@" + (int) t; }
            if (say && (i % 100 == 0 && ap.phase < 6 || ap.phase >= 6 && i % 8 == 0)) System.out.printf("t%4d ph%d leg%d x%6.0f z%6.0f agl%5.0f V%4.0f vs%6.1f bank%5.0f thr%.2f pit%5.2f ele%.2f alpha%.1f pitch%.1f cl%.1f%n", (int) t, ap.phase, ap.leg, s.pos.x, s.pos.z, agl, s.vel.len(), s.vel.y, s.q.bankDeg(), c.throttle, c.pitch, s.elevator, s.alphaDeg, Math.toDegrees(Math.asin(s.q.forward().y)), 0.0);
            if (s.damage > 0) { log += " DAMAGE@" + (int) t; break; }
        }
        System.out.printf("%-10s test%d %s off%4.0f low%5.0f bank%3.0f end(%.0f,%.0f) touchVs%.1f dmg%.2f dev%.0f V%.0f stall%.0f |%s%n", name, test, s.damage > 0 ? "CRASH" : ap.on() ? test == 1 ? "circles" : "STILL" : "landed", off, low, maxB, s.pos.x, s.pos.z, s.touchVs, s.damage, dev, s.vel.len(), AutoFlight.stall(a, s.fuel), log);
    }
}
