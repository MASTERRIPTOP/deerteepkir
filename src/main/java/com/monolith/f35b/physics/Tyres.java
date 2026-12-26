package com.monolith.f35b.physics;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The wheels of a machine: where they sit, what is fitted and what is left of it. The suspension asks here how low a wheel stands, how it rolls and how it holds.
 * A wheel that is as the works have sent it changes nothing. No game classes, so it can be tried out on its own.
 */
public final class Tyres {
    /** Nothing on the hub; for the road; for mud; with studs; with an insert that carries when the air is gone. */
    public static final int NONE = 0, ROAD = 1, MUD = 2, WINTER = 3, ARMY = 4, KINDS = 5;

    /** Metres to the right, behind the centre; radius, half width, radius of the rim. */
    public record Wheel(double x, double z, double r, double w, double rim) { }

    /** The wheels of one kind of machine, left and right of the first axle, left and right of the second and so on. */
    public static final class Set {
        public final String id;
        public final Wheel[] at;
        /** Which of them stands for each sprung corner of the physics. */
        public final int[] of;
        /** What the works fit; half the width of the hull. */
        public final int stock;
        public final double half;
        public final boolean bike;
        Set(String id, Wheel[] at, int[] of, int stock, double half, boolean bike) { this.id = id; this.at = at; this.of = of; this.stock = stock; this.half = half; this.bike = bike; }
        public boolean steers(int i) { return at[i].z < 0 && (at.length < 7 ? at[i].z < at[at.length - 1].z - 0.1 && i < 2 : i < 4); }
    }

    private static Map<String, Set> all;
    /** @return null for what has no tyres */
    public static synchronized Set of(String id) { if (all == null) all = load(); return all.get(id); }
    public static synchronized java.util.Collection<Set> all() { if (all == null) all = load(); return all.values(); }

    /** The table: name, half width in centimetres, rim as a share of the radius, what is fitted; written by tools/gen_tyres.py from the meshes. */
    private static Map<String, Set> load() {
        Map<String, double[]> t = new HashMap<>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(Tyres.class.getResourceAsStream("/data/monolith_f35b/tyres.txt"), StandardCharsets.UTF_8))) {
            for (String l; (l = in.readLine()) != null; ) { String[] p = l.trim().split("\\s+"); if (p.length == 4 && !l.startsWith("#")) t.put(p[0], new double[]{Double.parseDouble(p[1]) / 100, Double.parseDouble(p[2]), Integer.parseInt(p[3])}); }
        } catch (IOException | RuntimeException e) { throw new IllegalStateException("tyres.txt", e); }
        Map<String, Set> m = new java.util.LinkedHashMap<>();
        for (Pickup.Spec k : new Pickup.Spec[]{Pickup.V9, Pickup.SHAKAL, Pickup.SHERSHEN, Pickup.ANGEL_M}) car(m, t, k);
        for (Pickup.Spec k : Convoy.ALL) car(m, t, k);
        for (Rig.Spec k : new Rig.Spec[]{Rig.TOPOL, Rig.PANTSIR, Rig.S400, Rig.DOME, Rig.KRASUKHA, Rig.FUCHS}) rig(m, t, k);
        for (Rig.Spec k : Rig.BONUS) rig(m, t, k);
        put(m, t, "himars", TruckModel.WHEEL_X, TruckModel.WHEEL_R, TruckModel.AXLE, null, 1.2);
        put(m, t, "btr4", TankModel.BTR4.trackX, 0.60, new double[]{-2.55, -1.10, 0.95, 2.40}, TankModel.BTR4.wheelZ, 1.43);
        for (Fleet.Kind k : Fleet.ALL) if (k.spec.wheeled) put(m, t, k.id, k.spec.trackX, k.wheel, k.axles, k.spec.wheelZ, k.spec.hullHi.x);
        return m;
    }
    private static void rig(Map<String, Set> m, Map<String, double[]> t, Rig.Spec k) { if (!k.tracked) put(m, t, k.id, k.wheelX, k.wheelR, k.axle, null, k.half); }
    private static void car(Map<String, Set> m, Map<String, double[]> t, Pickup.Spec k) {
        if (k.tracked || k.snow) return;
        double[] q = t.get(k.id);
        if (q == null) return;
        if (k.hubs == null) { put(m, t, k.id, k.tx, k.R, k.axles, null, k.half); return; }
        Wheel[] at = new Wheel[k.hubs.length];
        for (int i = 0; i < at.length; i++) { double[] h = k.hubs[i]; double b = h.length > 3 ? h[3] : 1; at[i] = new Wheel(h[0], h[1], k.R * b, q[0] * b, k.R * b * q[1]); }
        int[] of = new int[k.axles.length * 2];                                          // two wheels in a row stand for four corners
        for (int i = 0; i < of.length; i++) {
            double x = i % 2 == 0 ? -k.tx : k.tx, best = 1e9;
            for (int j = 0; j < at.length; j++) if ((int) k.hubs[j][2] == i / 2 && Math.abs(at[j].x - x) < best) { best = Math.abs(at[j].x - x); of[i] = j; }
        }
        m.put(k.id, new Set(k.id, at, of, (int) q[2], k.half, k.bike));
    }
    /** @param sprung where the physics has its springs, six a side for what used to be a tank; null: at the wheels */
    private static void put(Map<String, Set> m, Map<String, double[]> t, String id, double x, double r, double[] axle, double[] sprung, double half) {
        double[] q = t.get(id);
        if (q == null) return;
        Wheel[] at = new Wheel[axle.length * 2];
        for (int i = 0; i < at.length; i++) at[i] = new Wheel(i % 2 == 0 ? -x : x, axle[i / 2], r, q[0], r * q[1]);
        int[] of = new int[sprung == null ? at.length : sprung.length * 2];
        for (int i = 0; i < of.length; i++) {
            if (sprung == null) { of[i] = i; continue; }
            int side = i < sprung.length ? 0 : 1; double z = sprung[i % sprung.length], best = 1e9;
            for (int a = 0; a < axle.length; a++) if (Math.abs(axle[a] - z) < best) { best = Math.abs(axle[a] - z); of[i] = a * 2 + side; }
        }
        m.put(id, new Set(id, at, of, (int) q[2], half, false));
    }

    // ================================================================== what is left of them
    public final Set set;
    public final int n;
    public final byte[] kind;
    /** Air and rubber, 1 as new .. 0 gone. */
    public final float[] air, rubber;
    /** The wheel that hangs on the jack, -1 none; how far the jack is up, 0..1. */
    public int jacked = -1;
    public float up;
    /** Something is not as the works have sent it. */
    public boolean changed;
    /** For the server: the share of its air a tyre loses in a second; where the wheels were when the road was looked at; when somebody last worked on the one on the jack; the bytes this was read from. */
    public final float[] leak;
    public final double[] px, pz;
    public boolean rolled;
    public int worked = -99;
    public Object raw;
    public boolean leaks() { for (int i = 0; i < n; i++) if (leak[i] > 0 && air[i] > 0) return true; return false; }

    public Tyres(Set set) { this.set = set; n = set.at.length; kind = new byte[n]; air = new float[n]; rubber = new float[n]; leak = new float[n]; px = new double[n]; pz = new double[n]; whole(); }
    public void whole() { java.util.Arrays.fill(kind, (byte) set.stock); java.util.Arrays.fill(air, 1); java.util.Arrays.fill(rubber, 1); java.util.Arrays.fill(leak, 0); jacked = -1; up = 0; changed = false; }
    /** After the arrays have been written. */
    public void look() { changed = jacked >= 0 && up > 0; for (int i = 0; i < n; i++) changed |= kind[i] != set.stock || air[i] < 0.995f || rubber[i] < 0.995f || leak[i] > 0; }

    /** Without the jack: by how much the hub stands lower than on a good tyre. */
    public double low(int i) {
        Wheel w = set.at[i];
        if (kind[i] == NONE) return w.r - w.rim * 0.55;                                  // on the brake drum
        if (rubber[i] <= 0) return w.r - w.rim;
        return (w.r - w.rim) * (kind[i] == ARMY ? 0.34 : 0.66) * (1 - air[i]);
    }
    /** The hub of a sprung corner is this much lower than usual. @param roll how far the wheel has turned, radians: a flat one thumps, a bare rim rattles */
    public double sink(int corner, double roll, double speed) {
        int i = set.of[corner];
        double s = low(i);
        if (kind[i] != NONE && speed > 0.5) {
            if (rubber[i] <= 0) s += 0.010 * Math.sin(roll * 5);
            else if (air[i] < 0.4) s += set.at[i].r * (kind[i] == ARMY ? 0.012 : 0.035) * (1 - air[i]) * Math.sin(roll);
        }
        if (i != jacked || up <= 0) return s;
        double t = up * up * (3 - 2 * up);
        return s * (1 - t) - (set.bike ? 0.05 : 0.10) * t;
    }

    /** Friction on hard ground, on soft ground, how much of the softness it feels. */
    private static final double[][] RUBBER = {{0.55, 0.55, 1.8}, {1.06, 0.93, 1.2}, {0.92, 1.12, 0.5}, {0.95, 1.05, 0.85}, {1, 1, 0.85}};
    /** Friction under a sprung corner. @param mu what the ground gives to any tyre @param soft how soft it is */
    public double hold(int corner, double mu, double soft) {
        int i = set.of[corner], k = kind[i], b = set.stock;
        double hard = Math.max(0, Math.min(1, (mu - 0.7) / 0.25)) * (soft < 0.02 ? 1 : 0.3), f = RUBBER[k][0] * hard + RUBBER[k][1] * (1 - hard), g = RUBBER[b][0] * hard + RUBBER[b][1] * (1 - hard);
        if (k == WINTER && b != WINTER) { if (mu < 0.25) mu = 0.55; else if (mu < 0.5 && soft < 0.1) mu = 0.80; }      // studs bite into ice and snow
        double left = k == NONE ? 1 : rubber[i] <= 0 ? 0.48 : 1 - (k == ARMY ? 0.12 : 0.30) * (1 - air[i]);
        return mu * f / g * left;
    }
    /** What holds the wheel back, as a share of its load: the softness of the ground and its own state. */
    public double drag(int corner, double soft, double speed) {
        int i = set.of[corner], k = kind[i];
        double own = k == NONE ? 0.5 : rubber[i] <= 0 ? 0.11 + 1.2 * soft : (k == ARMY ? 0.02 : 0.05) * (1 - air[i]);
        return soft * RUBBER[k][2] / RUBBER[set.stock][2] + own * (1 + Math.min(1.2, speed * 0.04));
    }
    private double bad(int i) { return kind[i] == NONE ? 2 : rubber[i] <= 0 ? 1 : (kind[i] == ARMY ? 0.24 : 0.6) * (1 - air[i]); }
    /** How much of the top speed is left. */
    public double top() { double b = 0; for (int i = 0; i < n; i++) b += bad(i); return 1 / (1 + 5.5 * b / n); }
    /** What a driver can hold on such wheels, m/s, however strong the engine is. */
    public double most() {
        double m = 1e9;
        for (int i = 0; i < n; i++) m = Math.min(m, kind[i] == NONE ? 5 : rubber[i] <= 0 ? 11.5 : air[i] < 0.12f ? kind[i] == ARMY ? 23 : 17 : air[i] < 0.5f && kind[i] != ARMY ? 30 : 1e9);
        return m;
    }
    /** A flat tyre pulls to its side: this much is added to the steering, radians, + left. */
    public double pull(double speed) {
        double b = 0;
        for (int i = 0; i < n; i++) if (Math.abs(set.at[i].x) > 0.15) b -= Math.signum(set.at[i].x) * bad(i) * (set.at[i].z < 0 ? 1 : 0.4);
        return Math.max(-0.05, Math.min(0.05, b * 0.022 * 4 / Math.max(4, n))) * Math.min(1, Math.abs(speed) / 5) * Math.signum(speed);
    }
    /** Fit to be driven at all as if nothing had happened. */
    public boolean fine(int i) { return kind[i] != NONE && air[i] > 0.6f && rubber[i] > 0; }
}
