package com.monolith.f35b.physics;

import java.util.HashMap;
import java.util.Map;

/**
 * The boot of every car: where a hand opens it, where what is in it lies to be seen, whether somebody fits in himself and what he sees through the gap.
 * Metres in the frame of the model: x to the right, y above the ground, z behind the middle. The lids themselves are cut by tools/gen_boot.py.
 */
public final class Boots {
    /**
     * @param front  under the bonnet: the engine is behind
     * @param half   a hand counts this far from the middle, between the heights low and high, from the edge on outward
     * @param open   nothing covers it: what lies there is seen all the time
     * @param load   floors: x0, x1, y, z0, z1; the first is filled first
     * @param man    x, y of the floor, z of the middle of a man who lies in it, his size, 1: along the car, 0: across; null: nobody fits
     * @param eye    height and z of the gap he looks out of
     */
    public record Boot(boolean front, double half, double low, double high, double edge, boolean open, double[][] load, double[] man, double[] eye) {
        public boolean touched(V3 at) { return Math.abs(at.x) <= half && at.y >= low && at.y <= high && (front ? at.z <= edge : at.z >= edge); }
        /** With the lid up the hand goes in over the edge before it meets anything: that is the boot as well, and not the seat behind its wall. */
        public boolean reached(V3 eye, V3 at) { if (touched(at)) return true; double d = at.z - eye.z, s = Math.abs(d) < 1e-6 ? -1 : (edge - eye.z) / d; return s > 0 && s < 1 && touched(new V3(eye.x + (at.x - eye.x) * s, eye.y + (at.y - eye.y) * s, edge)); }
        /** Which way out of it is. */
        public int out() { return front ? -1 : 1; }
    }
    private static final Map<String, Boot> ALL = new HashMap<>();
    public static Boot of(String id) { return ALL.get(id); }
    public static java.util.Set<String> ids() { return ALL.keySet(); }

    private static double[] f(double... v) { return v; }
    private static void put(String id, boolean front, double half, double low, double high, double edge, boolean open, double[] man, double[] eye, double[]... load) { ALL.put(id, new Boot(front, half, low, high, edge, open, load, man, eye)); }
    static {
        for (String s : new String[]{"vega", "taxi", "patrol"}) put(s, false, .74, .62, 1.30, 1.66, false, f(0, .455, 1.62, .72, 0), f(.90, 2.02), f(-.50, .50, .455, 1.24, 1.98));
        put("bizon", false, .78, .78, 1.45, 1.68, false, f(0, .475, 1.74, .72, 0), f(.93, 2.30), f(-.52, .52, .475, 1.26, 2.22));
        put("vihr", true, .62, .36, .92, -.90, false, null, null, f(-.34, .34, .265, -1.84, -1.06));
        put("lyagushka", true, .46, .60, 1.32, -.70, false, null, null, f(-.33, .33, .435, -1.50, -.84));
        put("muha", false, .44, .84, 1.34, .74, false, null, null, f(-.29, .29, .915, .88, 1.08));
        put("taiga", false, .82, .48, 1.96, 1.92, false, f(0, .635, 1.62, .80, 0), f(1.22, 1.92), f(-.46, .46, .635, 1.32, 1.94));
        put("baton", false, .80, .52, 1.26, 1.94, false, f(0, .695, 1.02, .88, 1), f(1.40, 1.96), f(-.38, .38, .695, 1.30, 1.94));
        put("v9", false, .96, .78, 1.38, 2.70, true, null, null, f(-.64, .64, .865, 2.28, 2.78), f(-.64, .64, .865, 1.40, 2.20));
        put("shakal", false, .92, .78, 1.34, 2.50, true, null, null, f(.44, .72, .855, 1.36, 2.52), f(-.72, -.44, .855, 1.36, 2.52));
        put("shershen", false, .92, .80, 1.36, 2.44, true, null, null, f(.50, .74, .885, 1.30, 2.48), f(-.74, -.50, .885, 1.30, 2.48));
        put("rys", false, .82, .52, 1.12, 1.54, true, null, null, f(-.48, .48, .615, 1.12, 1.62));
        put("bars", false, .84, .82, 1.44, 2.24, false, f(0, .975, 1.94, .70, 0), f(1.17, 2.34), f(-.58, .58, .975, 1.62, 2.30));
        put("humvee", false, .64, .52, 1.44, 2.10, false, null, null, f(-.40, .40, .705, 1.60, 2.20));
        put("vol", false, 1.12, 1.02, 1.84, 2.66, true, null, null, f(-.78, .78, 1.19, 2.42, 2.78), f(-.48, .48, 1.19, .10, 2.30));
        put("tur", false, 1.18, 1.16, 2.00, 3.40, true, null, null, f(-.88, .88, 1.33, 3.12, 3.52), f(-.52, .52, 1.33, .80, 3.00));
        put("kaban", false, .78, .72, 1.52, 2.42, false, f(0, .855, 1.52, .88, 1), f(1.52, 2.44), f(-.48, .48, .855, 2.05, 2.48), f(-.28, .28, .855, .90, 1.95));
        put("tigr", false, .82, .58, 1.36, 2.30, false, f(0, .775, 1.70, .88, 1), f(1.42, 2.50), f(-.48, .48, .775, 2.16, 2.52), f(-.26, .26, .775, 1.20, 2.06));
        put("mamont", false, .78, 1.18, 2.06, 2.90, false, f(0, 1.375, 2.00, .88, 1), f(2.05, 2.94), f(-.48, .48, 1.375, 2.60, 2.98), f(-.24, .24, 1.375, 1.20, 2.50));
        put("utes", false, 1.02, 1.26, 2.12, 3.56, false, f(0, 1.455, 2.62, .88, 1), f(2.12, 3.60), f(-.70, .70, 1.455, 2.60, 3.62), f(-.36, .36, 1.455, .50, 2.40));
        put("tayfun", false, .96, 1.32, 2.06, 3.70, false, f(0, 1.335, 2.80, .88, 1), f(2.05, 3.74), f(-.70, .70, 1.335, 2.84, 3.70), f(-.36, .36, 1.335, .80, 2.70));
        put("maxxpro", false, .78, 1.46, 2.16, 2.80, false, f(0, 1.475, 1.92, .88, 1), f(2.15, 2.84), f(-.42, .42, 1.475, 2.48, 2.86), f(-.24, .24, 1.475, 1.20, 2.40));
        put("strazh", false, 1.04, .86, 1.58, 3.38, false, f(0, 1.045, 2.50, .88, 1), f(1.56, 3.40), f(-.70, .70, 1.045, 2.94, 3.46), f(-.32, .32, 1.045, 1.20, 2.84));
        put("sanitar", false, .92, .86, 1.66, 2.66, false, f(0, 1.155, 1.80, .88, 1), f(1.66, 2.68), f(-.50, .50, 1.155, 2.14, 2.70), f(-.28, .28, 1.155, .80, 2.05));
        put("kuznets", false, .84, 1.26, 2.68, 3.56, false, f(0, 1.375, 1.90, .92, 1), f(1.95, 3.60), f(-.78, .78, 1.375, 2.20, 3.56));
        put("titan", false, 1.28, 1.46, 2.68, 4.46, false, f(0, 1.615, 3.00, .92, 1), f(2.12, 4.50), f(-.92, .92, 1.615, 3.30, 4.46));
        put("dalny", false, 1.32, 1.12, 3.98, 4.44, false, f(0, 1.325, 2.60, .92, 1), f(2.30, 4.48), f(-.98, .98, 1.325, 3.00, 4.42));
        put("pozharka", false, .80, .98, 2.24, 3.60, false, null, null, f(-.54, .54, 1.115, 2.84, 3.64));
    }
    /** How high things may be piled under a low roof or a low lid; elsewhere there is room for three blocks. */
    private static final Map<String, Double> LOW = Map.ofEntries(Map.entry("vega", .62), Map.entry("taxi", .62), Map.entry("patrol", .62), Map.entry("bizon", .62), Map.entry("vihr", .5), Map.entry("lyagushka", .5), Map.entry("muha", .3), Map.entry("bars", .38), Map.entry("humvee", .5), Map.entry("taiga", .7));
    public static double tall(String id) { return LOW.getOrDefault(id, 1.0); }
    private Boots() { }

    /** Places for n things on the floors: x, y, z, the size they are drawn at. The same n gives the same places. */
    public static double[][] places(Boot b, int n) {
        double[][] o = new double[n][]; int i = 0;
        for (int layer = 0; i < n && layer < 4; layer++) for (double[] f : b.load) {
            double w = f[1] - f[0], d = f[4] - f[3]; int nx = Math.max(1, (int) Math.round(w / .42)), nz = Math.max(1, (int) Math.round(d / .42)); double k = Math.min(1, Math.max(.5, Math.min(w / nx, d / nz) / .40));
            for (int c = 0; c < nx * nz && i < n; c++) {                                                          // from the edge inward, from the middle to the sides
                int r = c / nx, m = c % nx, side = (m + 1) / 2 * (m % 2 == 0 ? 1 : -1); double x = nx % 2 == 1 ? side : (m / 2 + .5) * (m % 2 == 0 ? 1 : -1), z = b.front ? f[3] + d * (r + .5) / nz : f[4] - d * (r + .5) / nz;
                o[i++] = new double[]{(f[0] + f[1]) / 2 + x * w / nx, f[2] + layer * .17 * k, z, k};
            }
        }
        while (i < n) { o[i] = o[i - 1]; i++; }
        return o;
    }
}
