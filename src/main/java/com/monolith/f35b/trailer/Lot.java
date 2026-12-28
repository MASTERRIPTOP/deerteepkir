package com.monolith.f35b.trailer;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * Where everything of the studio stands, in numbers only: both sides of the game read them, the one to build and to drive, the other to film.
 * The whole of it lies within 112 blocks of the middle, north to the top: the wall with its gate along the northern edge, the pass to the east,
 * the wood with its clearing to the west, the base of the others in the south-east. Whoever watches hangs over the middle and never moves,
 * so nothing has to be loaded between two shots.
 */
public final class Lot {
    /** Half the side of the lot, and the layers that are kept in mind: from so many under the feet to so many over them. */
    public static final int HALF = 112, LOW = -12, HIGH = 78;
    /** Where the one who watches hangs. */
    public static final V3 SEAT = new V3(0.5, 90, 0.5);

    // ------------------------------------------------------------------ the wall, along the northern edge
    public static final int WALL_Z0 = -101, WALL_Z1 = -99, WALL_TOP = 8, GATE = 7, TOWER_IN = 9, TOWER_OUT = 15, TOWER_TOP = 13;
    /** The pavement the general walks on, and the middle of the road the column takes. */
    public static final double WALK_Z = -95.5, ROAD_Z = -88.0;
    public static final int WALK_Z0 = -98, WALK_Z1 = -94, ROAD_Z0 = -93, ROAD_Z1 = -84;

    // ------------------------------------------------------------------ the wood and its clearing, to the west
    public static final double GLADE_X = -62, GLADE_Z = -8, GLADE_RX = 40, GLADE_RZ = 34;
    public static boolean glade(double x, double z) { double a = (x - GLADE_X) / GLADE_RX, b = (z - GLADE_Z) / GLADE_RZ; return a * a + b * b < 1; }
    public static boolean wood(double x, double z) { return x > -110 && x < -17 && z > -66 && z < 48 && !glade(x, z) && Math.abs(x - GLADE_X) > 4.5 - (z > GLADE_Z - GLADE_RZ ? 100 : 0); }

    // ------------------------------------------------------------------ the base of the others, in the south-east
    public static final int BASE_X0 = 34, BASE_X1 = 110, BASE_Z0 = 38, BASE_Z1 = 110;
    public static final V3 BASE = new V3(72, 0, 74);

    // ------------------------------------------------------------------ the pass, to the east
    public static final int PASS_X0 = 17, PASS_X1 = 111, PASS_Z0 = -76, PASS_Z1 = 30;
    /** A road with a height: a line of points half a metre apart, each knowing how far along it lies. */
    public static final class Way {
        public final double[] x, y, z; public final double step, length;
        Way(List<double[]> p, double step) { int n = p.size(); x = new double[n]; y = new double[n]; z = new double[n]; for (int i = 0; i < n; i++) { x[i] = p.get(i)[0]; y[i] = p.get(i)[1]; z[i] = p.get(i)[2]; } this.step = step; length = (n - 1) * step; }
        /** The place so many metres along; before the first point and after the last it goes straight on. */
        public V3 at(double s) {
            int n = x.length; double f = s / step; int i = (int) Math.floor(f); if (i < 0) i = 0; if (i > n - 2) i = n - 2; double t = f - i;
            return new V3(x[i] + (x[i + 1] - x[i]) * t, y[i] + (y[i + 1] - y[i]) * t, z[i] + (z[i + 1] - z[i]) * t);
        }
        /** Which way it runs there, over a length of four metres so that a long vehicle turns evenly. */
        public V3 along(double s) { return at(s + 2).sub(at(s - 2)).norm(); }
        /** How a vehicle stands on it there: nose along the road, as steep as the road is. */
        public Quat pose(double s) { V3 d = along(s); return Quat.fromYawPitchRoll(-Math.toDegrees(Math.atan2(d.x, d.z)), -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, d.y)))), 0); }
    }
    private static void line(List<double[]> p, double x0, double z0, double x1, double z1, double step) { double l = Math.hypot(x1 - x0, z1 - z0); int n = Math.max(1, (int) Math.round(l / step)); for (int i = p.isEmpty() ? 0 : 1; i <= n; i++) p.add(new double[]{x0 + (x1 - x0) * i / n, 0, z0 + (z1 - z0) * i / n}); }
    /** Half a circle round a middle, from one bearing to another, in degrees: 0 east, 90 south. */
    private static void arc(List<double[]> p, double cx, double cz, double r, double a0, double a1, double step) { double l = Math.abs(Math.toRadians(a1 - a0)) * r; int n = Math.max(2, (int) Math.round(l / step)); for (int i = 1; i <= n; i++) { double a = Math.toRadians(a0 + (a1 - a0) * i / n); p.add(new double[]{cx + Math.cos(a) * r, 0, cz + Math.sin(a) * r}); } }
    /** Evenly spaced again after lines and arcs have been strung together, and climbing evenly from the first height to the last. */
    private static Way way(List<double[]> raw, double y0, double y1) {
        double step = 0.5; List<double[]> out = new ArrayList<>(); double[] d = new double[raw.size()];
        for (int i = 1; i < raw.size(); i++) d[i] = d[i - 1] + Math.hypot(raw.get(i)[0] - raw.get(i - 1)[0], raw.get(i)[2] - raw.get(i - 1)[2]);
        double all = d[d.length - 1]; int j = 1;
        for (double s = 0; s <= all + 1e-9; s += step) { while (j < d.length - 1 && d[j] < s) j++; double t = d[j] == d[j - 1] ? 0 : (s - d[j - 1]) / (d[j] - d[j - 1]); out.add(new double[]{raw.get(j - 1)[0] + (raw.get(j)[0] - raw.get(j - 1)[0]) * t, y0 + (y1 - y0) * s / all, raw.get(j - 1)[2] + (raw.get(j)[2] - raw.get(j - 1)[2]) * t}); }
        return new Way(out, step);
    }

    /** Past the wall, from the east end to the west end, level. */
    public static final Way ROAD;
    /** Up the pass: four stretches across the slope and three hairpins between them, eight metres up for every hundred along. */
    public static final Way PASS;
    /** From the road into the clearing. */
    public static final Way TRACK;
    public static final double PASS_TOP = 24.5;
    static {
        List<double[]> p = new ArrayList<>(); line(p, 126, ROAD_Z, -126, ROAD_Z, 0.5); ROAD = way(p, 0, 0);
        p = new ArrayList<>();
        line(p, 28, 26, 28, 10, 0.5); line(p, 28, 10, 32, -44, 0.5);                    // the first stretch, northwards
        arc(p, 42, -44, 10, 180, 360, 0.5); line(p, 52, -44, 52, 8, 0.5);                // round the northern end and south again
        arc(p, 62, 8, 10, 180, 0, 0.5); line(p, 72, 8, 72, -44, 0.5);                    // round the southern end
        arc(p, 82, -44, 10, 180, 360, 0.5); line(p, 92, -44, 92, 6, 0.5);                // and the northern one again
        arc(p, 104, 6, 12, 180, 90, 0.5); line(p, 104, 18, 124, 18, 0.5);                // away over the top, eastwards
        PASS = way(p, 0, PASS_TOP);
        p = new ArrayList<>(); line(p, GLADE_X, -84, GLADE_X, GLADE_Z - GLADE_RZ + 4, 0.5); TRACK = way(p, 0, 0);
    }
    /** The slope the pass climbs, before any road was cut into it: nothing in the west, a hill of some twenty-five metres in the east. */
    public static double slope(double x, double z) {
        double h = 0.30 * (x - 24); if (h < 0) h = 0; if (h > 27) h = 27;
        double edge = Math.min(Math.min(z - PASS_Z0, PASS_Z1 - z), PASS_X1 - x) / 10.0; if (edge < 1) h *= Math.max(0, edge) * Math.max(0, edge) * (3 - 2 * Math.max(0, edge));   // down to the plain at its three outer sides
        return h + 0.9 * Math.sin(x * 0.31 + z * 0.17) * Math.sin(z * 0.23 - x * 0.11) * Math.min(1, h / 3);
    }
    /** How far a place is from the middle of the pass road, and how high the road is at its nearest point. */
    public static double[] nearPass(double x, double z) {
        double best = 1e18; int at = 0; Way w = PASS;
        for (int i = 0; i < w.x.length; i += 2) { double dx = w.x[i] - x, dz = w.z[i] - z, d = dx * dx + dz * dz; if (d < best) { best = d; at = i; } }
        return new double[]{Math.sqrt(best), w.y[at], at * w.step};
    }
    public static final double ROAD_HALF = 4.6, BANK = 7.5;
    /** The ground of the pass as it is built: the road keeps its own height, and the hill comes to meet it over a few metres on either side. */
    public static double hill(double x, double z) {
        if (x < PASS_X0 || x > PASS_X1 || z < PASS_Z0 || z > PASS_Z1) return 0;
        double h = slope(x, z); double[] n = nearPass(x, z);
        if (n[0] <= ROAD_HALF) return n[1];
        if (n[0] < ROAD_HALF + BANK) { double t = (n[0] - ROAD_HALF) / BANK; t = t * t * (3 - 2 * t); return n[1] + (h - n[1]) * t; }
        return h;
    }

    // ------------------------------------------------------------------ the column
    /** Kinds of the thirteen, first to last, as the game knows them; how long each is; how high its middle stands over the road. */
    public static final String[] UNITS = {"t90m", "t90m", "iskander", "topol", "topol", "topol", "grad", "grad", "grad", "katyusha", "patriot", "t90m", "t90m"};
    public static final String[] NAMES_RU = {"Т-90М", "Т-90М", "Искандер", "Тополь", "Тополь", "Тополь", "Град", "Град", "Град", "Катюша", "Патриот", "Т-90М", "Т-90М"};
    public static final String[] NAMES_EN = {"T-90M", "T-90M", "Iskander", "Topol", "Topol", "Topol", "Grad", "Grad", "Grad", "Katyusha", "Patriot", "T-90M", "T-90M"};
    public static final double GAP = 7;
    /**
     * The clearing has its own two directions: towards the base, and across. Whatever fires stands so that nothing of ours is in front of it:
     * rockets in the first row, the big missiles that go straight up behind them, the flying bombs on the left wing, the air defence on the right.
     */
    public static final V3 FIRE = new V3(BASE.x - GLADE_X, 0, BASE.z - GLADE_Z).norm(), ACROSS = new V3(-FIRE.z, 0, FIRE.x);
    public static V3 stand(double along, double across, double y) { return new V3(GLADE_X + FIRE.x * along + ACROSS.x * across, y, GLADE_Z + FIRE.z * along + ACROSS.z * across); }
    /** Which way the fire goes, in degrees as the game counts them (0 south, 90 west). */
    public static final double FIRE_YAW = -Math.toDegrees(Math.atan2(FIRE.x, FIRE.z));
    /** Where every one of the thirteen stands in the clearing: towards the base, across; the last two look back into the wood. */
    public static final double[][] STANDS = {{27, -15}, {24, 21}, {4, -11}, {-9, -3}, {-9, 6}, {-9, 15}, {20, -9}, {20, -1}, {20, 7}, {20, 15}, {8, 24}, {-28, -10}, {-28, 10}};
    public static boolean rearGuard(int unit) { return unit >= 11; }
    /** The ramps of the flying bombs, on the left wing. */
    public static final double[][] RAMPS = {{2, -20}, {2, -23}, {2, -26}, {2, -29}};

    private Lot() { }
}
