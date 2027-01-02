package com.monolith.f35b.client.act;

import java.util.HashMap;
import java.util.Map;

/**
 * What two hands do with a thing: numbers only, no game. Everything is told for a right-handed man in the space of his eyes, in blocks: x to the right, y up, z towards him. A hand is where its
 * knuckles are and where its forearm comes from; the thing lies in one of the fists, or stands by itself between them. The same numbers, seen from the shoulders, pose his body for the others.
 */
public final class Handwork {
    private Handwork() { }
    public enum Kind {
        WRAP, BELT, SPLINT, KIT, JAB, DRIP, PLATE, SEW, CELL, LUGS, DRIVER, PUMP, MEND, PRY, DOUSE, WHEEL, PANE, HOSE, FIDDLE, PIN, EAT, SPOON, DRINK, SIP, SWEEP,
        /** What is done at one stroke: so many ticks from the moment his arm moves. */
        THROW(12), PRESS(16), CUFF(14), STICK(14), POUR(26), KEY(14), ZAP(10), SPADE(14), PROBE(24), CHUTE(12), PUTON(16);
        public final int stroke; Kind() { this(0); } Kind(int n) { stroke = n; }
    }
    /** What the thing does while it is worked with: bandage, medkit, and so on. */
    private static final Map<String, Kind> USED = new HashMap<>(), STROKE = new HashMap<>();
    private static void used(Kind k, String... id) { for (String s : id) USED.put(s, k); }
    private static void stroke(Kind k, String... id) { for (String s : id) STROKE.put(s, k); }
    static {
        used(Kind.WRAP, "bandage"); used(Kind.BELT, "tourniquet"); used(Kind.SPLINT, "splint"); used(Kind.KIT, "medkit", "medbag"); used(Kind.JAB, "syringe_pain", "syringe_adrenaline", "syringe_stim", "syringe_clot", "inj_heal", "inj_adren", "inj_guard", "inj_cure", "inj_fire", "inj_night", "inj_lungs", "inj_light"); used(Kind.DRIP, "saline");
        used(Kind.PLATE, "plate_br1", "plate_br2", "plate_br3", "plate_br4", "plate_br5", "plate_br6", "plate_special"); used(Kind.SEW, "plate_kit"); used(Kind.CELL, "exo_cell"); used(Kind.LUGS, "wheel_wrench"); used(Kind.DRIVER, "impact_wrench"); used(Kind.PUMP, "tyre_kit"); used(Kind.MEND, "repair_kit"); used(Kind.PRY, "crowbar"); used(Kind.DOUSE, "extinguisher");
        used(Kind.WHEEL, "tyre_road", "tyre_mud", "tyre_winter", "tyre_army"); used(Kind.PANE, "car_glass"); used(Kind.HOSE, "fuel_hose"); used(Kind.FIDDLE, "car_alarm"); used(Kind.PIN, "grenade_frag", "grenade_smoke", "grenade_flash"); used(Kind.SPOON, "kasha", "salad", "borscht"); used(Kind.SIP, "hot_tea", "herbal_tea", "tea_brew"); used(Kind.CHUTE, "parachute");
        stroke(Kind.PRESS, "detonator", "terminal", "line", "nemesis"); stroke(Kind.CUFF, "handcuffs", "zip_tie", "hood"); stroke(Kind.STICK, "c4"); stroke(Kind.POUR, "can_empty", "can_oil", "can_gasoline", "can_diesel", "can_kerosene"); stroke(Kind.KEY, "cuff_key", "car_alarm"); stroke(Kind.ZAP, "taser"); stroke(Kind.PROBE, "oil_probe"); stroke(Kind.CELL, "exo_cell");
        stroke(Kind.PUTON, "headlamp", "aqualung", "exo_scout", "exo_assault", "exo_heavy", "exo_engineer", "mod_auto", "mod_filter", "mod_thermal", "mod_shield", "mod_jump", "mod_magnet", "mod_medic", "mod_repair", "mod_battery");
    }
    public static Kind used(String id) { return USED.get(id); }
    public static Kind stroke(String id) { return STROKE.get(id); }
    public static boolean known(String id) { return USED.containsKey(id) || STROKE.containsKey(id); }

    /** One moment. */
    public static final class Hands {
        /** The knuckles and where the forearm comes from; the turn round it, in degrees. */
        public final double[] rf = new double[3], re = new double[3], lf = new double[3], le = new double[3]; public double rr, lr; public boolean right, left;
        /** 0 the thing is not there, 1 in the right fist, 2 in the left, 3 by itself at {@code at}. How it is turned (round x, then y, then z of the hand, or of the eyes), and how large. */
        public int item; public final double[] at = new double[3], turn = new double[3]; public double size = 1;
        /** How much of the left forearm is wrapped, from {@code wrapA} to {@code wrapB} blocks behind the knuckles, and with what colour. */
        public double wrapA, wrapB; public int wrap;
        /** A line from the thing to a place: a drip, a hose. */
        public double[] hose, from; public int hoseColour;
        /** A second thing: 1 a wrench, 2 a spoon, 3 a needle in the right hand; 4 the horn of an extinguisher, 5 the end of a hose, both where the line ends. */
        public int prop;
        /** A shovel by itself: the end of its handle, and the edge of its blade. */
        public double[] pole;
        /** The body: how far it leans, how much the head goes down and aside, how far he goes down on a knee (0 to 1). */
        public double lean, down, aside, knee, twist;
        /** Where the right fist is for those who look at him, when before his own eyes it is held up into the picture: the ring of a detector goes along the ground. */
        public double[] seen;
        Hands r(double x, double y, double z, double ex, double ey, double ez, double roll) { rf[0] = x; rf[1] = y; rf[2] = z; re[0] = ex; re[1] = ey; re[2] = ez; rr = roll; right = true; return this; }
        Hands l(double x, double y, double z, double ex, double ey, double ez, double roll) { lf[0] = x; lf[1] = y; lf[2] = z; le[0] = ex; le[1] = ey; le[2] = ez; lr = roll; left = true; return this; }
        Hands in(int where, double x, double y, double z) { item = where; turn[0] = x; turn[1] = y; turn[2] = z; return this; }
        Hands free(double x, double y, double z, double tx, double ty, double tz, double k) { item = 3; at[0] = x; at[1] = y; at[2] = z; turn[0] = tx; turn[1] = ty; turn[2] = tz; size = k; return this; }
        /** By itself, its long way (up in its model) from one place to another; {@code foot}: which sixteenth of it is at the first. */
        Hands stick(double[] a, double[] b, double foot, double k, double spin) { double x = b[0] - a[0], y = b[1] - a[1], z = b[2] - a[2], l = Math.sqrt(x * x + y * y + z * z); x /= l; y /= l; z /= l; double off = (8 - foot) / 16 * k; return free(a[0] + x * off, a[1] + y * off, a[2] + z * off, Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, y)))), Math.toDegrees(Math.atan2(x, z)), 0, k); }
        Hands line(double[] a, double[] b, int colour) { from = a; hose = b; hoseColour = colour; return this; }
        Hands body(double lean, double down, double aside) { this.lean = lean; this.down = down; this.aside = aside; return this; }
        /** The whole scene, higher and farther off. */
        private void stage(double y, double z) { shift(y); rf[2] += z; re[2] += z; lf[2] += z; le[2] += z; if (item == 3) at[2] += z; if (hose != null) { hose[2] += z; from[2] += z; } if (pole != null) { pole[2] += z; pole[5] += z; } }
        private void shift(double y) { rf[1] += y; re[1] += y; lf[1] += y; le[1] += y; if (item == 3) at[1] += y; if (hose != null) { hose[1] += y; from[1] += y; } if (pole != null) { pole[1] += y; pole[4] += y; } }
    }

    private static double c(double v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    /** From 0 to 1 while v goes from a to b, softly. */
    static double s(double v, double a, double b) { double k = c((v - a) / (b - a)); return k * k * (3 - 2 * k); }
    private static double mix(double a, double b, double k) { return a + (b - a) * k; }
    private static double sin(double v) { return Math.sin(v); }
    private static double cos(double v) { return Math.cos(v); }
    /** There and back again: 0, 1 at the middle, 0. */
    private static double bump(double v, double a, double b) { double k = c((v - a) / (b - a)); return sin(k * Math.PI); }
    private static double[] norm(double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); return new double[]{x / l, y / l, z / l}; }

    /** The left forearm across the eyes, to be bandaged; returns the way it points. */
    private static double[] arm(Hands h, double x, double y, double z) { h.l(x, y, z, x - 0.66, y - 0.50, z + 0.36, 0); return norm(0.66, 0.50, -0.36); }
    /** The right fist round the left forearm: so far behind its knuckles, at that angle and distance. */
    private static void round(Hands h, double[] d, double back, double angle, double far, double roll) {
        double[] a = norm(d[1] * 0.35 - d[2], d[2] * 0 - d[0] * 0.35, d[0] - 0); double k = a[0] * d[0] + a[1] * d[1] + a[2] * d[2]; double[] u = norm(a[0] - k * d[0], a[1] - k * d[1], a[2] - k * d[2]); double[] v = {d[1] * u[2] - d[2] * u[1], d[2] * u[0] - d[0] * u[2], d[0] * u[1] - d[1] * u[0]};
        double x = h.lf[0] - d[0] * back + (u[0] * cos(angle) + v[0] * sin(angle)) * far, y = h.lf[1] - d[1] * back + (u[1] * cos(angle) + v[1] * sin(angle)) * far, z = h.lf[2] - d[2] * back + (u[2] * cos(angle) + v[2] * sin(angle)) * far; h.r(x + 0.05, y + 0.02, z + 0.03, 0.58, -0.62, -0.18, roll);
    }

    /** What the hands do {@code t} ticks after they have begun with something that takes {@code all} ticks, or goes on for ever when that is 0 or very much. {@code walk}: how fast he goes, 0 to 1. */
    public static Hands at(Kind kind, double t, double all, double walk) { Hands h = play(kind, t, all, walk); h.stage(UP, -0.42); return h; }
    /** The scene stands this much higher than its numbers say; what is before one stays free to be looked at. */
    static final double UP = 0.02;
    private static Hands play(Kind kind, double t, double all, double walk) {
        Hands h = new Hands(); boolean ends = kind.stroke > 0 || all > 0 && all < 2000; if (kind.stroke > 0) all = kind.stroke; double p = ends ? c(t / all) : 0, w = t * 0.05;                        // p how much is done, w seconds
        switch (kind) {
            case WRAP -> { double[] d = arm(h, 0.06, -0.17, -0.80); double pull = s(p, 0.86, 0.95); round(h, d, 0.20 + 0.20 * p, -t * 0.62, 0.17 + 0.14 * pull, 20 * sin(t * 0.62)); h.in(1, 0, 0, 90); h.wrapA = 0.16; h.wrapB = 0.16 + 0.24 * c(p * 1.08); h.wrap = 0xEFEADC; h.body(0.05, 0.42, -0.22); }
            case BELT -> { double[] d = arm(h, 0.08, -0.17, -0.80); if (p < 0.34) round(h, d, 0.40, -p / 0.34 * 6.8, 0.18, 0); else { double q = s(p, 0.34, 0.42), tw = sin((p - 0.34) * 34); round(h, d, 0.40, -6.8 - 0.15 * tw, mix(0.18, 0.13, q) + 0.012 * sin(t * 2.6), 62 * tw); } h.in(p < 0.34 ? 1 : 0, 0, 0, 0); h.wrapA = 0.345; h.wrapB = 0.345 + 0.075 * s(p, 0.10, 0.34); h.wrap = 0x25272B; h.body(0.05, 0.42, -0.26); }
            case SPLINT -> { double[] d = arm(h, 0.08, -0.15, -0.82); double q = p < 0.35 ? s(p, 0, 0.35) : 1, tie = p < 0.35 ? 0 : (p - 0.35) * 26; round(h, d, p < 0.35 ? mix(0.10, 0.28, q) : p < 0.68 ? 0.17 : 0.40, p < 0.35 ? 0.4 : -tie, 0.16, 0); if (p < 0.35) h.in(1, 90, 0, 0); else { h.free(h.lf[0] - d[0] * 0.28 + 0.02, h.lf[1] - d[1] * 0.28 + 0.13, h.lf[2] - d[2] * 0.28 + 0.03, 20, -28, -52, 0.38); } h.body(0.05, 0.42, -0.24); }
            case KIT -> {                                                                               // the case stands open before him; the right hand goes into it and to the wound, again and again
                double k = (t % 24) / 24, in = 1 - s(k, 0.22, 0.42) + s(k, 0.80, 1), rub = bump(k, 0.42, 0.80), sh = 0.006 * sin(w * 5); h.l(-0.36 + sh, -0.24, -0.80, -0.74, -0.80, -0.30, -10); h.free(-0.12 + sh, -0.27, -0.88, 20, 14, 0, 0.60);
                h.r(mix(0.22, -0.02, in) + 0.03 * sin(t * 1.3) * rub, mix(-0.40, -0.12, in) - 0.05 * bump(k, 0.05, 0.25) + 0.02 * cos(t * 1.3) * rub, mix(-0.42, -0.80, in), 0.62, -0.66, -0.10, 20 * in); h.body(0.16, 0.46, -0.1);
            }
            case JAB -> {
                double[] d = arm(h, 0.02, -0.19, -0.82); double near = s(p, 0.08, 0.28), jab = s(p, 0.30, 0.36) - s(p, 0.84, 0.90), off = s(p, 0.90, 1); double[] tip = {h.lf[0] - d[0] * 0.32, h.lf[1] - d[1] * 0.32 + 0.10, h.lf[2] - d[2] * 0.32 + 0.06}, v = norm(0.52, 0.80, 0.22); double far = 0.60 - 0.09 * jab + 0.12 * (1 - near) + 0.2 * off;
                double[] f = {tip[0] + v[0] * far + 0.16 * (1 - near), tip[1] + v[1] * far - 0.10 * (1 - near) + 0.003 * sin(t * 2.2) * jab, tip[2] + v[2] * far}; h.r(f[0], f[1], f[2], f[0] + 0.52, f[1] - 0.62, f[2] + 0.44, 20); h.stick(f, new double[]{f[0] - v[0], f[1] - v[1], f[2] - v[2]}, 1.5, 0.56, 0); h.body(0.03, 0.40, -0.25);
            }
            case DRIP -> { double up = s(p, 0, 0.14), sw = 0.012 * sin(w * 2.2), y = mix(-0.34, 0.20, up); h.r(0.34 + sw, y, -0.84, 0.66, y - 0.72, -0.34, 0); h.l(-0.16, -0.27, -0.78, -0.62, -0.80, -0.36, 160); h.free(0.20 + sw * 1.6, y - 0.19, -0.86, 0, 10, 5 * sin(w * 2.2), 0.56); h.line(new double[]{0.20 + sw * 1.2, y - 0.47, -0.86}, new double[]{-0.24, -0.24, -0.70}, 0xCFE4EE); h.body(0, 0.18, -0.2); }
            case PLATE -> {
                double sl = s(p, 0.30, 0.66), x = 0.012 * sin(t * 0.9) * (1 - sl), y = mix(-0.20, -0.62, sl), z = mix(-0.80, -0.56, sl); double pat = p > 0.72 ? Math.abs(sin((p - 0.72) / 0.28 * Math.PI * 2)) : 0; boolean after = p > 0.72;
                if (!after) { h.r(0.21 + x, y - 0.03, z + 0.05, 0.60, -0.74, -0.12, 0); h.l(-0.21 + x, y - 0.03, z + 0.05, -0.60, -0.74, -0.12, 0); h.free(x, y, z, mix(-16, 34, sl), 0, 0, 0.62); } else { h.r(0.07, -0.36 - 0.06 * pat, -0.50 + 0.05 * pat, 0.60, -0.66, -0.10, 0); }
                h.body(0.02, 0.36 * (after ? 1.2 : 1), 0);
            }
            case SEW -> { double q = t * 0.42, sh = 0.004 * sin(w * 4); h.l(-0.33 + sh, -0.24, -0.80, -0.70, -0.80, -0.30, 0); h.free(-0.08 + sh, -0.28, -0.88, 26, 12, 0, 0.56); h.r(0.06 + 0.10 * Math.max(0, sin(q)), -0.16 + 0.13 * Math.max(0, sin(q)), -0.80 + 0.05 * cos(q), 0.60, -0.62, -0.16, 30 * sin(q)); h.prop = 3; h.body(0.06, 0.44, -0.1); }
            case CELL -> { double back = s(p, 0.18, 0.52), out = s(p, 0.72, 1); h.r(mix(0.18, 0.60, back), mix(-0.20, -0.62, back) + 0.03 * bump(p, 0.52, 0.66), mix(-0.76, -0.24, back), 0.62, -0.92, mix(-0.12, 0.30, back), 0); h.in(out > 0.05 ? 0 : 1, 0, 0, 0); h.body(-0.03, 0.12, 0.5 * back); h.twist = 0.25 * back; }
            case LUGS -> {                                                                              // the cross on the nut: a pull round, a breath, the next
                double k = (t % 16) / 16, pull = s(k, 0.05, 0.62), a = Math.toRadians(-62 * pull + 40), cx = 0.0, cy = -0.12, cz = -1.02, r = 0.40, x = cos(a) * r, y = sin(a) * r; h.r(cx + x, cy + y, cz + 0.12, 0.62, -0.56, -0.16, 0); h.l(cx - x, cy - y, cz + 0.12, -0.62, -0.70, -0.16, 0); h.free(cx, cy, cz, 0, 0, Math.toDegrees(a) + 45, 0.56); h.body(0.22 + 0.05 * pull, 0.22, 0); h.knee = 0.7;
            }
            case DRIVER -> { double j = t % 13 > 1 && t % 13 < 9 ? 1 : 0; h.r(0.15 + 0.006 * sin(t * 5.1) * j, -0.20 + 0.007 * cos(t * 6.3) * j, -0.80 + 0.012 * j, 0.54, -0.76, -0.18, 6 * sin(t * 4.7) * j); h.l(-0.05, -0.28, -0.88, -0.56, -0.80, -0.24, 0); h.in(1, 0, 6, 0); h.body(0.16, 0.2, 0); h.knee = 0.7; }
            case PUMP -> { double q = 0.5 - 0.5 * cos(t * 2 * Math.PI / 14), y = -0.06 - 0.20 * q; h.r(0.12, y, -0.88, 0.50, y - 0.60, -0.24, 0); h.l(-0.12, y, -0.88, -0.50, y - 0.60, -0.24, 0); h.free(0, y - 0.36, -0.93, 6, 0, 0, 0.70); h.body(0.18 + 0.22 * q, 0.3, 0); }
            case MEND -> { double k = (t % 22) / 22, a = s(k, 0.05, 0.40) * 40 - s(k, 0.5, 0.9) * 40; h.l(-0.27, -0.34, -0.78, -0.62, -0.84, -0.28, 0); h.r(0.15 + 0.05 * sin(Math.toRadians(a) * 2), -0.13 + 0.05 * cos(Math.toRadians(a) * 2) - 0.05, -0.94, 0.56, -0.68, -0.20, a - 16); h.in(2, 0, 20, 0); h.prop = 1; h.body(0.14, 0.24, 0.05); h.knee = 0.5; }
            case PRY -> { double k = (t % 16) / 16, pull = s(k, 0.05, 0.45) - s(k, 0.55, 0.95), j = 0.006 * sin(t * 2.4) * pull; double[] at = {0.36, mix(-0.26, -0.44, pull) + j, mix(-0.70, -0.62, pull)}, hook = {-0.30, 0.02, -1.26}; h.r(at[0], at[1], at[2], 0.72, at[1] - 0.52, -0.06, 0); h.l(mix(at[0], hook[0], 0.42), mix(at[1], hook[1], 0.42) - 0.05, mix(at[2], hook[2], 0.42) + 0.04, -0.46, -0.74, -0.16, 0); h.stick(at, hook, -9, 0.56, 0); h.body(0.12 - 0.22 * pull, 0.2, 0); h.knee = 0.25; }
            case DOUSE -> { double sw = sin(w * 3.4); h.r(0.26, -0.18, -0.80, 0.62, -0.76, -0.16, 0); h.free(0.24, -0.36, -0.90, 6, 24, -6, 0.60); h.l(-0.14 + 0.13 * sw, -0.16 + 0.004 * sin(t * 4), -0.94, -0.58, -0.72, -0.24, 0); h.line(new double[]{0.25, -0.12, -0.92}, new double[]{-0.13 + 0.13 * sw, -0.15, -1.00}, 0x202226); h.prop = 4; h.body(0.06, 0.1, 0.16 * sw); h.twist = 0.18 * sw; }
            case WHEEL -> { double q = all > 0 && ends ? p : (t % 60) / 60, tr = 14 * sin(t * 0.30) * (1 - s(q, 0.7, 1)), z = -1.06 - 0.12 * s(q, 0, 0.5); h.r(0.34, -0.16 + 0.004 * tr, z + 0.18, 0.66, -0.68, -0.16, -10); h.l(-0.34, -0.16 - 0.004 * tr, z + 0.18, -0.66, -0.68, -0.16, 10); h.free(0, -0.15, z, 0, 0, tr, 0.56); h.body(0.18, 0.24, 0); h.knee = 0.85; }
            case PANE -> { double q = s(t, 0, 24); h.r(0.30, -0.10 + 0.01 * sin(t * 0.5), -0.92 - 0.10 * q, 0.62, -0.68, -0.16, 0); h.l(-0.30, -0.10 - 0.01 * sin(t * 0.5), -0.92 - 0.10 * q, -0.62, -0.68, -0.16, 0); h.free(0, -0.05, -1.06 - 0.12 * q, 2 * sin(t * 0.35), 0, 0, 0.70); h.body(0.1, 0.06, 0); }
            case HOSE -> { double q = sin(t * 0.55); h.l(-0.26, -0.26 + 0.01 * q, -0.84, -0.62, -0.80, -0.28, 0); h.free(-0.14, -0.20 + 0.01 * q, -0.92, 0, 62, 0, 0.46); h.r(0.17, -0.13 - 0.02 * q, -1.00 - 0.03 * q, 0.58, -0.66, -0.20, 0); h.line(new double[]{-0.10, -0.33 + 0.01 * q, -0.92}, new double[]{0.17, -0.11 - 0.02 * q, -1.06 - 0.03 * q}, 0x26272A); h.prop = 5; h.body(0.16, 0.24, 0); h.knee = 0.4; }
            case FIDDLE -> { h.r(0.13 + 0.02 * sin(t * 0.7), -0.17 + 0.014 * cos(t * 0.9), -0.86, 0.56, -0.70, -0.18, 14 * sin(t * 0.7)); h.l(-0.10 - 0.014 * sin(t * 0.8), -0.20, -0.84, -0.56, -0.74, -0.16, -10); h.free(0.02, -0.09 + 0.006 * sin(t * 0.7), -0.84, 0, 8 * sin(t * 0.5), 0, 0.42); h.body(0.12, 0.3, 0); }
            case PIN -> {                                                                               // the ring goes, then he waits with it by his ear
                double grab = s(t, 0, 5), pull = s(t, 6, 11), up = s(t, 11, 19); h.r(mix(0.20, 0.50, up), mix(-0.20, 0.10, up) + 0.006 * sin(w * 9) * up, mix(-0.78, -0.50, up), mix(0.58, 0.80, up), -0.70, mix(-0.18, 0.22, up), 0); double lx = mix(-0.40, 0.08, grab), ly = mix(-0.60, -0.08, grab); if (up < 0.9) h.l(mix(lx, -0.40, pull), mix(ly, -0.24, pull), mix(-0.78, -0.62, pull) + 0.02, -0.64, -0.72, -0.16, 30); else h.l(-0.20, -0.18, -0.96, -0.60, -0.62, -0.20, 0); h.in(1, 0, 0, 0); h.body(-0.05 * up, 0.12 * (1 - up), 0); h.twist = -0.35 * up; }
            case THROW -> { double f = s(t, 0, 4.5), dn = s(t, 5, 12); h.r(mix(0.50, -0.02, f), mix(0.14, 0.02, f) - 0.60 * dn, mix(-0.46, -1.02, f) + 0.30 * dn, mix(0.80, 0.52, f), mix(-0.50, -0.50, f), mix(0.24, -0.20, f), 0); h.l(-0.30, -0.24 - 0.5 * dn, -0.80 + 0.2 * f, -0.62, -0.72, -0.16, 0); h.item = 0; h.body(0.16 * f * (1 - dn), 0, 0); h.twist = mix(-0.35, 0.35, f) * (1 - dn); return h; }
            case EAT -> { double in = s(t, 0, 6), b = bump(t % 7, 1, 5) * in; h.r(mix(0.36, 0.13, in), mix(-0.46, -0.21, in) + 0.03 * b, mix(-0.70, -0.52, in) + 0.05 * b, 0.62, -0.72, -0.24, 26 * in); h.in(1, 0, 90, 24 * in); h.body(0, 0.1 + 0.06 * b, 0); }
            case SPOON -> { double k = (t % 16) / 16, up = s(k, 0.18, 0.46) - s(k, 0.66, 0.96); h.l(-0.12, -0.33, -0.72, -0.60, -0.86, -0.28, 0); h.r(mix(0.03, 0.10, up), mix(-0.22, -0.13, up) - 0.05 * bump(k, 0, 0.18), mix(-0.74, -0.46, up), 0.62, -0.60, -0.14, -20 + 30 * up); h.in(2, 0, 0, 0); h.prop = 2; h.body(0.04, 0.32 - 0.2 * up, 0); }
            case DRINK, SIP -> { double in = s(t, 0, 7), tip = (kind == Kind.SIP ? 0.55 + 0.45 * bump(t % 18, 2, 15) : 0.4 + 0.6 * p) * in, x = mix(0.30, 0.03, in), y = mix(-0.46, -0.17, in) + 0.03 * tip, z = mix(-0.76, -0.60, in); h.r(x + 0.10, y - 0.05, z - 0.08, 0.66, -0.66, -0.30, 0); h.free(x, y, z, 68 * tip, -8, 0, 0.42); h.body(-0.04 * in, -0.34 * tip, 0); }
            case SWEEP -> { double sw = sin(w * (1.9 + 2.2 * walk)) * (0.45 + 0.55 * walk), x = 0.13 * sw; double yaw = 30 - 11 * sw, out = Math.toRadians(yaw); h.r(0.54 + x * 0.45, -0.44, -0.70, 0.86, -1.15, 0.05, 0); h.free(0.57 + x * 0.45 - 0.2213 * sin(out), -0.93, -0.631 - 0.2213 * cos(out), 36, yaw, 0, 0.70); h.seen = new double[]{0.272 + 0.11 * sw, -0.6725, -0.746}; h.body(0.12, 0.36, 0.14 * sw); h.twist = 0.12 * sw; return h; }
            case PRESS -> { double in = s(t, 0, 4) - s(t, 12, 16), push = bump(t, 5, 9); h.r(mix(0.40, 0.13, in), mix(-0.50, -0.20, in) - 0.012 * push, -0.70, 0.60, -0.80, -0.22, -8); h.l(mix(-0.50, -0.02, in) + 0.03 * push, mix(-0.60, -0.17, in), mix(-0.70, -0.66, in) + 0.02 * push, -0.58, -0.74, -0.16, 40); h.in(1, 0, 0, 0); h.body(0, 0.3 * in, 0); return h; }
            case CUFF -> { double in = s(t, 0, 4), sn = s(t, 5, 7), out = s(t, 9, 14); h.r(mix(0.36, 0.20, in) - 0.05 * sn, mix(-0.40, -0.20, in) - 0.4 * out, mix(-0.72, -0.96, in), 0.60, -0.72, -0.18, -30 * sn); h.l(mix(-0.36, -0.20, in) + 0.05 * sn, mix(-0.40, -0.20, in) - 0.4 * out, mix(-0.72, -0.96, in), -0.60, -0.72, -0.18, 30 * sn); h.free(0, mix(-0.36, -0.08, in) - 0.4 * out, mix(-0.70, -0.94, in), 0, 30 * sn, 0, 0.52); h.body(0.08, 0.18, 0); return h; }
            case STICK -> { double f = s(t, 0, 4) - s(t, 9, 14), pr = bump(t, 4, 9); h.r(mix(0.30, 0.17, f), mix(-0.36, -0.20, f), mix(-0.70, -1.00, f) - 0.04 * pr, 0.60, -0.70, -0.16, 0); h.l(mix(-0.34, -0.17, f), mix(-0.44, -0.22, f), mix(-0.70, -1.00, f) - 0.04 * pr, -0.60, -0.72, -0.16, 0); h.free(0, mix(-0.32, -0.08, f), mix(-0.78, -1.02, f) - 0.04 * pr, 72 * f, 0, 0, 0.52); if (t > 9) h.item = 0; h.body(0.12 * f, 0.1, 0); return h; }
            case POUR -> { double in = s(t, 0, 6) - s(t, 21, 26), tl = s(t, 4, 10) - s(t, 19, 24); h.r(mix(0.36, 0.30, in), mix(-0.46, -0.10, in), -0.96, 0.66, -0.66, -0.26, 0); h.l(mix(-0.36, -0.10, in), mix(-0.60, -0.32, in), -1.00, -0.62, -0.82, -0.32, 0); h.free(mix(0.30, 0.08, in), mix(-0.62, -0.16, in), -0.88, 6 * sin(t * 0.8) * tl, 14, 78 * tl, 0.52); h.body(0.12, 0.22, -0.1); return h; }
            case KEY -> { double in = s(t, 0, 4) - s(t, 10, 14), k = bump(t, 5, 8); h.r(mix(0.40, 0.18, in), mix(-0.46, -0.16, in), -0.80 - 0.03 * k, 0.60, -0.74, -0.20, 0); h.free(mix(0.36, 0.13, in), mix(-0.34, -0.05, in), -0.84 - 0.03 * k, 8, 16, 0, 0.36); h.body(0, 0.06, 0); return h; }
            case ZAP -> { double k = Math.exp(-t * 0.5) * (t < 0.2 ? 0 : 1); h.r(0.13, -0.17 + 0.03 * k, -0.86 + 0.07 * k, 0.52, -0.66, -0.12, 0); h.l(-0.03, -0.24 + 0.03 * k, -0.82 + 0.06 * k, -0.54, -0.72, -0.16, 0); h.in(1, 8 * k, 0, 0); h.body(-0.02 * k, 0, 0); return h; }
            case SPADE -> { double dn = s(t, 1, 5) - s(t, 8, 14), ax = 0.36, ay = mix(-0.50, -0.42, dn), az = -0.34, bx = -0.03, by = mix(0.02, -0.16, dn), bz = mix(-1.20, -1.38, dn); h.pole = new double[]{ax, ay, az, bx, by, bz}; h.r(mix(ax, bx, 0.10), mix(ay, by, 0.10), mix(az, bz, 0.10), 0.74, -0.98, 0.16, 0); h.l(mix(ax, bx, 0.44) - 0.03, mix(ay, by, 0.44) - 0.03, mix(az, bz, 0.44), -0.46, -0.98, -0.02, 0); h.item = 0; h.body(0.18 + 0.22 * dn, 0.34, 0); return h; }
            case PROBE -> { double dn = s(t, 2, 9) - s(t, 17, 24), y = mix(-0.14, -0.30, dn); h.r(0.17, y, -0.82, 0.58, y - 0.62, -0.20, 0); h.l(-0.17, y, -0.82, -0.58, y - 0.62, -0.20, 0); h.free(0, y + 0.02, -0.88, -14, 180, 0, 0.55); h.body(0.10 + 0.16 * dn, 0.36, 0); return h; }
            case CHUTE -> { double f = s(t, 0, 4), pull = s(t, 5, 8), dn = s(t, 9, 12); h.r(mix(0.36, 0.08, f) + 0.34 * pull, mix(-0.46, -0.30, f) + 0.08 * pull - 0.5 * dn, mix(-0.60, -0.48, f) - 0.18 * pull, 0.62, -0.70, -0.12, 0); h.item = 0; h.body(0, 0.2 * (1 - pull), 0); return h; }
            case PUTON -> { double up = s(t, 0, 8), dn = s(t, 11, 16); h.r(mix(0.26, 0.24, up), mix(-0.36, 0.16, up) - 0.6 * dn, mix(-0.74, -0.40, up), 0.72, -0.60, -0.10, 0); h.l(mix(-0.26, -0.24, up), mix(-0.36, 0.16, up) - 0.6 * dn, mix(-0.74, -0.40, up), -0.72, -0.60, -0.10, 0); h.free(0, mix(-0.30, 0.34, up), mix(-0.80, -0.44, up), 20 * up, 180, 0, 0.6); if (up > 0.96) h.item = 0; h.body(0, 0.12 * up, 0); return h; }
        }
        double in = s(t, 0, 5), out = ends ? 1 - s(t, all - 3, all) : 1; h.shift(-0.62 * (1 - in * out)); double k = in * out; h.lean *= k; h.down *= k; h.aside *= k; h.knee *= s(t, 0, 8) * out; h.twist *= k; return h;
    }
}
