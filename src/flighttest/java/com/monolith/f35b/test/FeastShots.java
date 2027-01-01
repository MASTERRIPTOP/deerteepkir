package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.test.SkyScript.Act;
import com.monolith.f35b.test.SkyScript.Moment;

import static com.monolith.f35b.test.FeastSet.CLOCK;
import static com.monolith.f35b.test.FeastSet.HILL;
import static com.monolith.f35b.test.FeastSet.TALL;
import static com.monolith.f35b.test.FeastSet.TREE;
import static com.monolith.f35b.test.FeastSet.YARD;
import static com.monolith.f35b.test.SkyScript.cl;
import static com.monolith.f35b.test.SkyScript.ease;
import static com.monolith.f35b.test.SkyScript.hand;
import static com.monolith.f35b.test.SkyScript.jolt;
import static com.monolith.f35b.test.SkyScript.lerp;
import static com.monolith.f35b.test.SkyScript.lie;
import static com.monolith.f35b.test.SkyScript.mix;
import static com.monolith.f35b.test.SkyScript.odd;
import static com.monolith.f35b.test.SkyScript.see;
import static com.monolith.f35b.test.SkyScript.step;
import static com.monolith.f35b.test.SkyScript.v;

/** "After the fifth glass": what becomes of a New Year's night in a yard of soldiers, glass by glass, and where one wakes up. Cut on the beats of its song. */
final class FeastShots {
    private final SkyScript f; private final boolean up;
    FeastShots(SkyScript f) { this.f = f; up = f.up; }
    static final V3 SEA = v(8000, -60.11, 0), AIR = v(-4000, 250, 0);
    static final int WHITE = 0xFFFFFF, RED = 0xC8202C, GOLD = 0xF2B632, GREEN = 0x1E7A3A, STEEL = 0x2A2C31, WOOD = 0x8A5A33, DARK = 0x4A2F1C, SNOW = 0xF4F8FF, AMBER = 0xFFB45A;
    static final int[] BULB = {0xFF4040, 0xFFC83C, 0x4CE07A, 0x4C9CFF, 0xFF6AD5};
    /** Table and bench above the ground. */
    static final double T = .78, B = .32;
    private static V3 y(double x, double up, double z) { return YARD.add(v(x, up, z)); }
    private static Quat turn(double heading) { return lie(heading, 0, 0); }
    /** A hop: up and down once between nought and one. */
    private static double hop(double t) { return t <= 0 || t >= 1 ? 0 : 4 * t * (1 - t); }
    /** What every beat does: a blow that dies away until the next. */
    private static double beat(double b) { double t = b - Math.floor(b); return Math.exp(-t * 5); }
    private static double sway(double b) { return Math.sin(Math.PI * b); }

    // ================================================================== things
    /** A little glass on a foot, four sided as everything here; full: how much is in it. */
    static void glass(Ink i, V3 at, Quat q, double k, double full) {
        i.home(); i.on(Ink.PLAIN, at, false); i.push(); i.move(at).turn(q).size(k); int c = 0xDCEBF4, e = 0xFFFFFF;
        i.box(-.045, 0, -.045, .045, .014, .045, c); i.box(-.012, .014, -.012, .012, .07, .012, c);
        i.box(-.05, .07, -.05, .05, .084, .05, c); for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) i.box(s * .05 - .007, .084, t * .05 - .007, s * .05 + .007, .2, t * .05 + .007, e);
        for (int s = -1; s <= 1; s += 2) { i.box(-.05, .190, s * .05 - .007, .05, .204, s * .05 + .007, e); i.box(s * .05 - .007, .190, -.05, s * .05 + .007, .204, .05, e); }
        if (full > .02) i.box(-.042, .084, -.042, .042, .084 + .09 * full, .042, 0xC01830); i.pop();
    }
    static void bottle(Ink i, V3 at, Quat q) {
        i.home(); i.on(Ink.PLAIN, at, false); i.push(); i.move(at).turn(q); i.box(-.065, 0, -.065, .065, .25, .065, 0x24633A); i.box(-.045, .25, -.045, .045, .29, .045, 0x24633A); i.box(-.024, .29, -.024, .024, .40, .024, 0x2F7A48); i.box(-.03, .385, -.03, .03, .43, .03, RED);
        i.on("film/label", at, false); double w = .067; i.box(-w, .05, -w, w, .20, w, WHITE, new double[][]{{0, 0, 1, 1}, {0, 0, 1, 1}, null, null, {0, 0, 1, 1}, {0, 0, 1, 1}}); i.pop();
    }
    private static void fruit(Ink i, double x, double z, double hop, int n) { int k = 0; for (int l = 0; l < n; l++) for (int a = 0; a < n - l; a++) for (int c = 0; c < n - l; c++) { double j = hop * (.03 + .09 * odd(k++, n)) * (1 + l), s = .052, X = x + (a - (n - l - 1) / 2.0) * .112, Z = z + (c - (n - l - 1) / 2.0) * .112, Y = T + l * .098 + j; i.box(X - s, Y, Z - s, X + s, Y + .1, Z + s, 0xF58A1E); i.box(X - .014, Y + .1, Z - .014, X + .014, Y + .115, Z + .014, GREEN); } }
    /** The table with all that stands on it; hop: how high it all jumps; gone: seconds since a wind has swept it. */
    static void table(Ink i, double hop, double gone, double time) {
        i.home(); i.on(Ink.PLAIN, y(0, 1, 0), false); i.push(); i.move(YARD); for (double x = -7.4; x <= 7.5; x += 3.7) for (int s = -1; s <= 1; s += 2) i.box(x - .07, 0, s * .55 - .07, x + .07, T - .08, s * .55 + .07, DARK); i.box(-8, T - .08, -.8, 8, T - .02, .8, WOOD);
        for (int s = -1; s <= 1; s += 2) { i.box(-8, B - .07, s * 1.45 - .2, 8, B, s * 1.45 + .2, WOOD); for (double x = -7; x <= 7; x += 3.5) i.box(x - .06, 0, s * 1.45 - .12, x + .06, B - .07, s * 1.45 + .12, DARK); }
        i.on("film/cloth", y(0, 1, 0), false); for (int k = -8; k < 8; k++) { i.quad(v(k, T, -.84), v(k + 1, T, -.84), v(k + 1, T, .84), v(k, T, .84), 0, 0, .6, 1, v(0, 1, 0), WHITE); for (int s = -1; s <= 1; s += 2) i.quad(v(k, T, s * .84), v(k + 1, T, s * .84), v(k + 1, T - .34, s * .86), v(k, T - .34, s * .86), .6, 0, 1, 1, v(0, 0, s), WHITE); }
        for (int s = -1; s <= 1; s += 2) i.quad(v(s * 8.01, T, -.84), v(s * 8.01, T, .84), v(s * 8.03, T - .34, .84), v(s * 8.03, T - .34, -.84), .6, 0, 1, 1, v(s, 0, 0), WHITE); i.pop();
        double[] lay = {-7.1, -5.9, -4.6, -3.3, -2.2, 2.2, 3.3, 4.6, 5.9, 7.1};
        for (int n = 0; n < lay.length; n++) {
            double x = lay[n], z = .12 * Math.sin(n * 2.1), h = hop * (.05 + .06 * odd(n, 5)), g = Math.max(0, gone - .03 * n); V3 w = v(x + g * (-6 - 5 * odd(n, 1)), T + h + g * (4 + 3 * odd(n, 2)) - 5 * g * g, z + g * (odd(n, 3) - .5) * 6); if (gone > 0 && w.y < -.5) continue;
            i.on(Ink.PLAIN, YARD.add(w), false); i.push(); i.move(YARD).move(w).turn(1, .3 * n, .5, g * 420 * (odd(n, 4) - .3));
            switch (n % 5) {
                case 0 -> { i.box(-.26, 0, -.26, .26, .03, .26, WHITE); i.box(-.21, .03, -.21, .21, .17, .21, 0x6B3F22); i.box(-.22, .15, -.22, .22, .21, .22, 0xFFF6EE); for (int c = 0; c < 5; c++) { double a = c * 1.2566; i.box(Math.cos(a) * .15 - .02, .21, Math.sin(a) * .15 - .02, Math.cos(a) * .15 + .02, .25, Math.sin(a) * .15 + .02, RED); } }
                case 1, 3 -> { i.lathe(new double[]{0, .015, .15}, new double[]{.10, .15, .27}, 8, new int[]{WHITE, 0xE9EDF2}); i.on("film/salad", YARD.add(w), false); i.quad(v(-.2, .145, -.2), v(.2, .145, -.2), v(.2, .145, .2), v(-.2, .145, .2), 0, 0, 1, 1, v(0, 1, 0), WHITE); i.box(-.12, .145, -.12, .12, .19, .12, WHITE, new double[][]{{0, 0, .5, .2}, {0, 0, .5, .2}, {0, 0, 1, 1}, null, {0, 0, .5, .2}, {0, 0, .5, .2}}); }
                case 2 -> { i.box(-.34, 0, -.2, .34, .03, .2, WHITE); i.box(-.24, .03, -.11, .2, .16, .11, 0xA85A24); i.box(.2, .07, -.035, .33, .12, .035, 0xF3E6CF); i.box(-.16, .16, -.07, .1, .18, .07, 0x8A4319); }
                default -> { for (int c = -1; c <= 1; c++) { i.box(c * .16 - .03, 0, -.03, c * .16 + .03, .16 + .05 * (1 - Math.abs(c)), .03, c == 0 ? RED : WHITE); } }
            }
            i.pop(); if (n % 5 == 4 && gone <= 0) for (int c = -1; c <= 1; c++) { V3 q = YARD.add(w).add(v(c * .16, .2 + .05 * (1 - Math.abs(c)), 0)); i.home(); i.on(Ink.PLAIN, q, true); double fl = .03 + .008 * Math.sin(time * 23 + c * 2 + n); i.box(q.x - .011, q.y - .03, q.z - .011, q.x + .011, q.y - .03 + fl * 2, q.z + .011, 0xFFD070); }
        }
        if (gone <= 0) { i.home(); i.on(Ink.PLAIN, y(0, 1, 0), false); i.push(); i.move(YARD); fruit(i, -1.55, .38, hop, 3); fruit(i, 1.6, .36, hop, 3); fruit(i, -5.2, -.3, hop, 2); fruit(i, 5.3, -.3, hop, 2); i.pop(); for (int s = -1; s <= 1; s += 2) { bottle(i, y(s * 3.9, T + hop * .05, .3), turn(20 * s)); } }
    }
    /** Lights on cords over the table, and the presents under the tree. */
    static void lights(Moment m, double time, double b) {
        Ink i = m.ink; V3[] n = {y(-11, 7.0, -4), y(11, 7.0, -4), y(11, 7.0, 9), y(-11, 7.0, 9)}; int[][] e = {{0, 1}, {3, 2}, {0, 2}, {1, 3}, {0, 3}, {1, 2}}; int c = 0;
        for (int[] k : e) { V3 was = n[k[0]]; int S = 22; for (int s = 1; s <= S; s++) { V3 p = Ink.hang(n[k[0]], n[k[1]], s / (double) S, k[0] + k[1] == 2 || k[0] + k[1] == 4 ? 1.9 : 1.1); i.on(Ink.PLAIN, p, false); i.string(was, p, .03, 0x20261E); was = p; if (s < S) { int rgb = BULB[c++ % BULB.length]; boolean on = (Math.floorMod((int) Math.floor(b), 2) == 0) == (c % 2 == 0); i.home(); i.on(Ink.PLAIN, p, true); i.push(); i.move(p); i.box(-.05, -.16, -.05, .05, -.03, .05, on ? rgb : Prev(rgb, .55)); i.pop(); m.glow(p.add(v(0, -.1, 0)), on ? .42 : .24, rgb, on ? .5 : .25); } } }
        star(m, TREE.add(v(0, TALL + 1.1, 0)), 1.9, time * 30, 1);
        int[][] wrap = {{RED, GOLD}, {0x2456B0, WHITE}, {GREEN, RED}, {0x6A2A9A, GOLD}, {WHITE, RED}, {GOLD, GREEN}};
        for (int k = 0; k < 16; k++) { double a = k * .3927 + .2 * odd(k, 1), r = 12.3 + .9 * odd(k, 2), w = .35 + .35 * odd(k, 3), h = .3 + .4 * odd(k, 4); V3 p = TREE.add(v(Math.cos(a) * r, 0, Math.sin(a) * r)); int[] q = wrap[k % wrap.length]; i.home(); i.on(Ink.PLAIN, p.add(v(0, .4, 0)), false); i.push(); i.move(p).turn(0, 1, 0, k * 47); present(i, w, h, q[0], q[1]); i.pop(); }
    }
    static int Prev(int c, double k) { return (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k); }
    static void present(Ink i, double w, double h, int a, int b) { i.box(-w, 0, -w, w, h * 2, w, a); double t = w * .16, e = .012; i.box(-w - e, 0, -t, w + e, h * 2 + e, t, b); i.box(-t, 0, -w - e, t, h * 2 + e, w + e, b); i.box(-w * .4, h * 2, -t * .8, w * .4, h * 2 + w * .28, t * .8, b); }
    /** A star of gold with five points, thick in the middle, and the light about it. */
    static void star(Moment m, V3 at, double r, double turn, double light) {
        Ink i = m.ink; i.home(); i.on(Ink.PLAIN, at, true); i.push(); i.move(at).turn(0, 1, 0, turn); V3[] p = new V3[10]; for (int k = 0; k < 10; k++) { double a = Math.PI / 2 + k * Math.PI / 5, d = k % 2 == 0 ? r : r * .42; p[k] = v(Math.cos(a) * d, Math.sin(a) * d, 0); }
        for (int k = 0; k < 10; k++) for (int s = -1; s <= 1; s += 2) { V3 n = v(Math.cos(Math.PI / 2 + (k + .5) * Math.PI / 5), Math.sin(Math.PI / 2 + (k + .5) * Math.PI / 5), s * 1.6).norm(); i.quad(v(0, 0, s * r * .24), p[k], p[(k + 1) % 10], p[(k + 1) % 10], n, k % 2 == 0 ? 0xFFD447 : 0xFFB21C); } i.pop();
        m.glow(at, r * 3.6, 0xFFB040, .62 * light);
    }
    /** The hands of the tower's clock: minutes before (less than nought) or after midnight. */
    static void clock(Moment m, double min) {
        Ink i = m.ink; V3 c = v(CLOCK.x + .5, FeastSet.FACE - 59.5, CLOCK.z + 8.06); i.home(); i.on(Ink.PLAIN, c, true); i.push(); i.move(c); for (int k = 0; k < 12; k++) { i.push().turn(0, 0, 1, -30 * k); double w = k % 3 == 0 ? .22 : .1; i.box(-w, 3.5, 0, w, 4.5, .08, STEEL); i.pop(); }
        i.push().turn(0, 0, 1, -min * .5); i.box(-.3, -.7, .1, .3, 2.5, .2, STEEL); i.pop(); i.push().turn(0, 0, 1, -min * 6); i.box(-.19, -.9, .22, .19, 3.9, .32, STEEL); i.pop(); i.box(-.4, -.4, .1, .4, .4, .4, GOLD); i.pop();
    }
    /** Flakes about the eye; each has its own place in a box that goes along with him. */
    static void snow(Moment m, double time, int n, double windX) {
        Ink i = m.ink; i.home(); i.on(Ink.PLAIN, m.eye, false); double W = 26, H = 16; V3 r = m.look.right(), u = m.look.up(), fw = m.look.forward().neg();
        for (int k = 0; k < n; k++) { double x = odd(k, 1) * W + windX * time + .5 * Math.sin(time * 1.3 + k), y = odd(k, 2) * H - time * (1.1 + .9 * odd(k, 3)), z = odd(k, 4) * W + .5 * Math.cos(time * 1.1 + k * 2); V3 p = v(near(x, m.eye.x, W), near(y, m.eye.y, H), near(z, m.eye.z, W)); double far = p.sub(m.eye).len(); if (far < .8) continue; double s = (.012 + .016 * odd(k, 5)) * (.35 + .65 * cl((far - .8) / 2.5));          // near the eye they melt, or one of them is a white square as large as a hand
            V3 a = r.mul(s), c = u.mul(s); i.quad(p.sub(a).add(c), p.add(a).add(c), p.add(a).sub(c), p.sub(a).sub(c), fw, SNOW); }
    }
    private static double near(double a, double eye, double w) { return a + w * Math.rint((eye - a) / w); }

    // ================================================================== people
    static final String[] MEN = {"friend_0", "friend_1", "friend_2", "friend_3", "friend_4", "friend_5"};
    static Doll rip() { Doll d = new Doll("rip"); d.eyes = "rip_eyes"; return d; }
    /** His friend has brought his own clothes along. */
    static volatile boolean own;
    static Doll mate() { Doll d = new Doll(own ? "film/mate" : "film/sculk"); if (own) { d.slim = true; d.eyes = "film/mate_eyes"; } return d; }
    static Doll man(int i) { return new Doll(MEN[Math.floorMod(i, MEN.length)]); }
    /** On a bench, his feet on the ground. */
    static Doll seat(Doll d, V3 at, double heading) { d.at(at, heading); d.hip = 12 - (B + .11) / (.9375 / 16); d.leg(true, 84, 5, 0, 74); d.leg(false, 84, 5, 0, 74); return d; }
    /** The dance on bent knees: on every beat another leg flies out. b: beats, high: how deep he sits. */
    static Doll squat(Doll d, V3 at, double heading, double b) {
        d.at(at, heading); double t = b - Math.floor(b); boolean right = Math.floorMod((int) Math.floor(b), 2) == 0; double j = Math.sin(Math.PI * t); d.hip = 5.9 - 1.7 * j; d.lean = -4 + 3 * j;
        double kick = Math.pow(Math.sin(Math.PI * cl(t * 1.08)), .7); for (int s = 0; s < 2; s++) { boolean r = s == 0; if (r == right) d.leg(r, lerp(58, 84, kick), 6, 6, lerp(112, 4, kick)); else { double H = (12 - d.hip) / 12, a = Math.toDegrees(Math.acos(Math.min(1, H))); d.leg(r, a, 10, 14, 2 * a); } }
        d.arm(true, 74, 10, -34, 96, 30); d.arm(false, 66, 10, -34, 96, 30); d.headPitch = 4 + 5 * j; d.headYaw = 6 * Math.sin(Math.PI * b); d.p = at.add(v(0, .05 * j, 0)); return d;
    }
    /** Hands up and from foot to foot. */
    static Doll jump(Doll d, V3 at, double heading, double b) {
        d.at(at, heading); double t = b - Math.floor(b), j = hop(t); d.p = at.add(v(0, .28 * j, 0)); double s = sway(b); d.side = 8 * s; d.hip = 1.6 * (1 - j); double k = d.hip * 9; d.leg(true, k, 3 + 6 * j, 0, 2 * k); d.leg(false, k, 3 + 6 * j, 0, 2 * k); d.arm(true, 168 + 10 * s, 18, 0, 14 + 20 * j, 0); d.arm(false, 168 - 10 * s, 18, 0, 14 + 20 * j, 0); d.headPitch = 12 * j; d.headRoll = 7 * s; return d;
    }
    static void ink(Moment m, Doll d) { d.draw(m.ink); }
    /** A glass in a hand: it stands upright unless he tips it. */
    static void holds(Moment m, Doll d, boolean right, double full, double tip) { V3 p = right ? d.palmR : d.palmL; Quat q = d.q.mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(tip))); glass(m.ink, p.add(q.rot(v(0, -.05, -.02))), q, 1.25, full); }
    /** The men along the north side and at both ends, merry. */
    private void guests(Moment m, double b, boolean stand) { double[] x = {-6.9, -5.5, -4.1, -2.7, 2.7, 4.1, 5.5, 6.9}; for (int i = 0; i < x.length; i++) { Doll d = seat(man(i), y(x[i], 0, -1.42), 180); double s = Math.sin(b * Math.PI / 2 + i * 1.7); d.lean = 6 + 5 * s; d.side = 5 * Math.sin(b * Math.PI / 2 + i); d.headYaw = (x[i] < 0 ? -1 : 1) * (18 + 20 * odd(i, 2)) + 8 * s; d.headPitch = 6 * s; d.arm(true, 46 + 8 * s, 8, -10, 62, 0); d.arm(false, 30 + 30 * odd(i, 7), 6, -14, 70, 0); ink(m, d); holds(m, d, true, 1, 0); } }
    private void yard(Moment m, double time, double b) { m.ground = false; m.clouds = false; m.hour = 18000; lights(m, time, b); m.flat = YARD.y; }

    // ================================================================== the film
    private double at(String n) { return f.start(f.index(n)); }
    void write() {
        // ------------------------------------------------ the first: everything is as it should be
        f.take("star", 5, "yard", (s, b, m) -> {
            yard(m, s, b); table(m.ink, 0, 0, s); guests(m, b, false); heroes(m, b, 0); clock(m, -1); double t = ease(Math.pow(b / 5, 1.25));
            V3 a = TREE.add(v(7.5, TALL + 2.6, 10)), c = y(4.5, 20, 21), e = y(up ? .6 : -3.4, 1.75, up ? 7.6 : 5.6), eye = bend(a, c, e, t), to = mix(TREE.add(v(0, TALL + .9, 0)), y(0, 1.25, -1.2), ease(cl((t - .12) / .7))); see(m, eye, to, 5 * Math.sin(Math.PI * t), f.lens(lerp(58, 46, t), lerp(74, 66, t))); hand(m, s, .12); snow(m, s + 3, 900, .6);
        });
        f.take("feast", 5, "yard", (s, b, m) -> {
            double w = s + 2.2; yard(m, w, b + 5); table(m.ink, 0, 0, w); guests(m, b + 5, false); clock(m, -1); Doll[] h = heroes(m, b, 1); double t = ease(b / 5.2);
            V3 eye = y(lerp(up ? -4.6 : -6.2, up ? -1.0 : -1.55, t), lerp(1.16, 1.42, t), lerp(.92, up ? 1.9 : 1.55, t)), to = y(lerp(-2.6, .05, t), lerp(1.0, 1.28, t), -1.5); see(m, eye, to, 0, f.lens(44, 60)); hand(m, s, .16); snow(m, w + 3, 800, .6);
        });
        f.take("midnight", 2, "yard", (s, b, m) -> { double w = s + 4.3; yard(m, w, b); double t = b < 1 ? -1 : lerp(-1, 0, 1 - Math.exp(-(b - 1) * 9) * Math.cos((b - 1) * 22)); clock(m, t); V3 c = v(CLOCK.x + .5, FeastSet.FACE - 59.5, CLOCK.z + 8); see(m, c.add(v(-7 + s, -7.5, 19 - 2.4 * s)), c.add(v(0, .6, 0)), 4, f.lens(40, 52)); jolt(m, b < 1 ? -1 : (b - 1) * SkyScript.BEAT, .7); snow(m, w + 3, 800, .6); });
        f.take("first", 4, "yard", (s, b, m) -> {
            double w = s + 5.1; yard(m, w, b); table(m.ink, 0, 0, w); guests(m, b, false); clock(m, 0); heroes(m, b, 2); if (b > 3) { double a = b - 3; m.glow(y(0, 1.50, -.95), .5 * (1 - a) + .1, 0xFFF0C8, .8 * (1 - a)); }
            see(m, y(.0, up ? 1.42 : 1.34, up ? 2.75 : 1.5).add(v(0, 0, -.12 * b)), y(0, up ? 1.46 : 1.28, -1.4), 0, f.lens(41, 56)); hand(m, s, .12); if (b > 3) jolt(m, (b - 3) * SkyScript.BEAT, .35); snow(m, w + 3, 800, .6);
        });
        // ------------------------------------------------ the second: the men get up on the table
        f.take("slam", 4, "yard", (s, b, m) -> {
            double w = s + 6.9, h = Math.exp(-b * 3.4) * 2.2 + (b > 2 ? Math.exp(-(b - 2) * 4) * 2.6 : 0); yard(m, w, b); table(m.ink, h, 0, w); clock(m, 0); heroes(m, b, 3);
            for (int i = 0; i < 8; i++) { double x = new double[]{-6.9, -5.5, -4.1, -2.7, 2.7, 4.1, 5.5, 6.9}[i], t = cl((b - .55 - .05 * i) / (1.45 - .05 * i)); V3 a = y(x, 0, -1.42), c = y(x, T, .02); if (b >= 2) { ink(m, squat(man(i), c, 180, b - 2 + 0)); continue; }
                Doll d = seat(man(i), a, 180); if (t > 0) { double k = ease(Math.min(1, t * 3)); d.hip = lerp(d.hip, 1, k) ; d.p = a.add(v(0, 0, 0)).add(c.sub(a).mul(t)).add(v(0, .95 * hop(t), 0)); d.leg(true, lerp(84, 62, k), 5, 0, lerp(74, 96, k)); d.leg(false, lerp(84, 50, k), 5, 0, lerp(74, 96, k)); d.arm(true, lerp(46, 165, k), 16, 0, 20, 0); d.arm(false, lerp(46, 165, k), 16, 0, 20, 0); d.headPitch = 14 * k; } else { d.arm(true, 62 - 30 * cl(b * 4), 6, -6, 40, 0); d.lean = 10; } ink(m, d); }
            see(m, y(up ? -.5 : -2.2, up ? 1.75 : 1.55, up ? 11.2 : 5.2).add(v(.35 * b, .05 * b, up ? -.18 * b : 0)), y(0, up ? 3.1 : 1.55, -1), 0, f.lens(50, 58)); hand(m, s, .2); jolt(m, s, 1.1); if (b > 2) jolt(m, (b - 2) * SkyScript.BEAT, 1.2); snow(m, w + 3, 800, .6);
        });
        f.take("boots", 6, "yard", (s, b, m) -> {
            double w = s + 8.6; yard(m, w, b); table(m.ink, .9 * beat(b), 0, w); clock(m, 0); heroes(m, b, 4); double[] x = ROW; for (int i = 0; i < x.length; i++) ink(m, squat(man(i), y(x[i], T, .02), 180, b + (i % 2)));
            double t = ease(b / 6); see(m, y(lerp(-5.4, 4.2, t), T + .30, up ? 2.15 : 1.75), y(lerp(-3.1, 2.3, t), T + .55, -.3), lerp(-7, 7, t), f.lens(62, 80)); hand(m, s, .3); jolt(m, (b - Math.floor(b)) * SkyScript.BEAT, .35); snow(m, w + 3, 700, .6);
        });
        f.take("sing", 6, "yard", (s, b, m) -> {
            double w = s + 11.1; yard(m, w, b); table(m.ink, .8 * beat(b), 0, w); clock(m, 1); heroes(m, b, 5); for (int i = 0; i < ROW.length; i++) if (Math.abs(ROW[i]) > 1.2) ink(m, squat(man(i), y(ROW[i], T, .02), 180, b + (i % 2)));
            Doll d = squat(man(3), y(up ? 1.12 : 1.34, T, -.52), 268, b); ink(m, d); see(m, y(-.1, 1.28, up ? 1.35 : 1.0), y(.02, 1.33, -1.45), 3 * sway(b / 2), f.lens(50, 64)); hand(m, s, .2); jolt(m, (b - Math.floor(b)) * SkyScript.BEAT, .25); snow(m, w + 3, 700, .6);
        });
        // ------------------------------------------------ the third: a tank takes the tree for a walk
        f.take("slide", 4, "yard", 1, (s, b, m) -> { ring(m, s, b, s * 1.0); V3 t = road(s); see(m, TREE.add(v(up ? 19.5 : 20.6, .7, 10.6)), mix(t, TREE.add(v(17.5, 0, 4)), .18).add(v(0, 1.6, 0)), 6, f.lens(50, 72)); hand(m, s, .3); jolt(m, s - .75, .9); snow(m, s + 20, 700, 1.5); }, this::spray);
        f.take("ride", 6, "yard", 1, (s, b, m) -> { double w = s + 4 * SkyScript.BEAT; ring(m, w, b + 4, w); V3 t = road(w), o = t.sub(TREE); double a = Math.atan2(o.z, o.x) + lerp(.62, .30, b / 6), r = up ? 23.4 : 22.6; see(m, TREE.add(v(Math.cos(a) * r, lerp(2.3, 3.3, b / 6), Math.sin(a) * r)), t.add(v(0, 2.3, 0)), -6, f.lens(46, 62)); hand(m, s, .28); snow(m, s + 24, 700, 1.5); }, (s, b, x) -> spray(s + 4 * SkyScript.BEAT, b + 4, x));
        f.take("scoop", 6, "yard", 1, (s, b, m) -> { double w = s + 10 * SkyScript.BEAT; ring(m, w, b + 10, w); V3 t = road(w); V3 p = SMALL; V3 o = p.sub(TREE).norm(), g = v(-o.z, 0, o.x); double k = ease((b - 1.3) / 1.6); V3 to = road(w + .62), side = to.sub(TREE).norm(); see(m, mix(p.add(o.mul(3.2)).add(g.mul(6.2)).add(v(0, 1.25, 0)), to.add(side.mul(up ? 6.4 : 5.8)).add(v(0, 1.9, 0)), k), b < HIT ? mix(t, p, .55).add(v(0, 1.7, 0)) : mix(mix(t, p, .55), t, ease((b - HIT) / .8)).add(v(0, lerp(1.7, 2.6, ease((b - HIT) / .8)), 0)), 4, f.lens(50, 68)); hand(m, s, .3); jolt(m, (b - HIT) * SkyScript.BEAT, 1.3); snow(m, s + 28, 800, 1.5); }, (s, b, x) -> spray(s + 10 * SkyScript.BEAT, b + 10, x));
        // ------------------------------------------------ the fourth: the aircraft drop in
        f.take("nose", 5, "yard", 1, (s, b, m) -> { toast(m, s, b); see(m, y(up ? .02 : .35, 1.5, up ? 5.2 : 4.1).add(v(-.05 * b, 0, -.06 * b)), y(up ? .02 : .36, 1.60, .3), 0, f.lens(36, 62)); hand(m, s, .2); jolt(m, (b - 3) * SkyScript.BEAT, .5); snow(m, s + 32, 700, -1.2); }, null);
        f.take("cobra", 4, "yard", 1, (s, b, m) -> { double w = s + 5 * SkyScript.BEAT; toast(m, w, b + 5); see(m, y(up ? -4.5 : -8.5, 1.1, up ? 10.5 : 9.0), y(lerp(1.5, 2.5, b / 4), lerp(2.6, up ? 11.5 : 8.5, ease(b / 2.4)), -.5), 0, f.lens(62, 82)); hand(m, s, .35); jolt(m, s, 1.0); jolt(m, (b - 2) * SkyScript.BEAT, 1.3); snow(m, s + 35, 900, -9 * ease(b / 2)); }, (s, b, x) -> blast(s + 5 * SkyScript.BEAT, b + 5, x));
        f.take("bus", 7, "yard", 1, (s, b, m) -> { bus(m, s, b); V3 c = busAt(s); see(m, c.add(v(up ? -4.5 : -9, lerp(-2.6, 1.6, ease(b / 6)), up ? 15 : lerp(17, 12.5, ease(b / 6))).add(v(1.5 * s, 0, 0))), c.add(v(.4, lerp(up ? 6.2 : 5.2, 2.2, ease(b / 5)), 0)), -4, f.lens(56, 74)); hand(m, s, .2); snow(m, s + 38, 900, -3); }, null);
        // ------------------------------------------------ the fifth
        f.take("fifth", 4, "yard", 1, (s, b, m) -> { double w = s + 48; yard(m, w, 0); table(m.ink, 0, 0, w); clock(m, 4); last(m, b); see(m, y(.05 - .02 * b, up ? 1.16 : 1.10, up ? 1.75 : .72), y(.01, up ? 1.20 : 1.05, -1.0), 0, f.lens(31, 48)); hand(m, s, .1); snow(m, w, 700, .3); }, null);
        f.take("drinks", 6, "yard", 1, (s, b, m) -> { double w = s + 50, k = ease(b / 6); yard(m, w, 0); clock(m, 4); Doll d = sip(m, b); double near = lerp(1.75, .95, k); V3 e = y(0, 1.5, -1.2 + near).sub(d.face).norm().mul(.10); if (b > 3.6) { double a = cl((b - 3.6) / .6); for (int i = -1; i <= 1; i += 2) { V3 o = d.face.add(d.gaze.rot(v(.117 * i, .055, 0))).add(e); m.glow(o, .20 * a, 0xFF1830, 1.1 * a); m.glow(o, .52 * a, 0xFF1020, .55 * a); } } see(m, y(0, 1.37, -1.2 + near), y(0, 1.44, -1.3), 6 * Math.sin(k * 3), f.lens(lerp(30, 62, k), lerp(44, 78, k))); hand(m, s, .15 + .5 * k); snow(m, w, 700, .3); }, null);
        f.take("swim", 6, "yard", .8, (s, b, m) -> {
            double w = s + 54, k = b / 6, q = ease(k); yard(m, w, b * 2); table(m.ink, .4 * Math.abs(Math.sin(b * 3)), 0, w); clock(m, 4 + b * b * 40); for (int i = 0; i < ROW.length; i++) ink(m, squat(man(i), y(ROW[i], T, .02), 0, b + i % 2)); Doll d = mate(); d.at(y(.75, 0, 1.25), 250); d.arm(true, 96, 10, -30 + 26 * Math.sin(b * 4), 20, 0); d.headRoll = 12 * Math.sin(b * 2); ink(m, d);
            V3 e = y(.25 * Math.sin(b * 1.7), 1.55 + .1 * Math.sin(b * 2.3), 3.1); double a = Math.toRadians(8 + 22 * Math.sin(b * 1.1)); see(m, e, e.add(v(Math.sin(a) * 9, lerp(.3, 5.5, q) + Math.sin(b * 1.9), -Math.cos(a) * 9)), 16 * Math.sin(b * 1.3) + 360 * Math.pow(k, 3.2), f.lens(lerp(64, 104, q), lerp(80, 112, q))); snow(m, w, 900, 2 * Math.sin(b));
        }, null);
        // ------------------------------------------------ and then
        f.take("drop", 4, "air", 1, this::drop, null);
        f.take("troika", 4, "air", 1, this::troika, null);
        f.take("maestro", 5, "yard", 1, this::maestro, this::launch);
        f.take("sledge", 4, "hill", 1, this::sledge, null);
        f.take("bomber", 4, "air", 1, this::bomber, null);
        f.take("rocket", 4, "air", 1, this::rocket, null);
        f.take("round", 4, "yard", 1, this::round, null);
        f.take("snowman", 3, "yard", 1, this::fall, null);
        // ------------------------------------------------ the morning
        f.take("dark", 6, "feastsea", 1, (s, b, m) -> morning(m, s, b, 0), null);
        f.take("alive", 6, "feastsea", 1, (s, b, m) -> morning(m, s + 6 * SkyScript.BEAT, b + 6, 1), null);
        f.take("where", 12, "feastsea", 1, (s, b, m) -> morning(m, s + 12 * SkyScript.BEAT, b + 12, 2), null);
        f.take("sixth", 14, "feastsea", 1, (s, b, m) -> morning(m, s + 24 * SkyScript.BEAT, b + 24, 3), null);
        f.take("links", 26, "feastsea", 1, this::encore, null);
    }
    static final double[] ROW = {-6.6, -4.9, -3.2, -1.5, 1.5, 3.2, 4.9, 6.6};
    private static V3 bend(V3 a, V3 b, V3 c, double t) { return a.mul((1 - t) * (1 - t)).add(b.mul(2 * t * (1 - t))).add(c.mul(t * t)); }

    // ------------------------------------------------------------------ the two of them
    /** what: 0 they talk, 1 he pours, 2 they drink to each other, 3 the glasses come down, 4 they clap along, 5 they sing arm in arm. */
    private Doll[] heroes(Moment m, double b, int what) {
        Doll r = seat(rip(), y(-.62, 0, -1.42), 180), k = seat(mate(), y(.62, 0, -1.42), 180); double s = Math.sin(b * Math.PI / 2); r.headYaw = -26; k.headYaw = 26; r.lean = 5; k.lean = 6; V3 gr = y(-.34, T, -.52), gk = y(.34, T, -.52); double fr = 1, fk = 1; boolean inR = false, inK = false; double tr = 0, tk = 0;
        switch (what) {
            case 0 -> { k.arm(true, 50 + 14 * s, 10, -10, 50, 0); r.arm(false, 40, 8, -10, 70, 0); k.headPitch = 5 * s; }
            case 1 -> { double p = ease(b / 1.2) * (1 - ease((b - 4.1) / .9)); boolean second = b > 2.6; V3 over = mix(y(-.30, T + .46, -.66), mix(gr, gk, second ? ease((b - 2.4) / .5) : 0).add(v(-.16, .42, -.02)), p); r.handR = null; r.handL = over.add(v(-.02, -.04, -.03)); r.headYaw = -14; r.headPitch = -16; Quat q = turn(90).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(-112 * p * (b > 2.3 && b < 2.9 ? .6 : 1)))); bottle(m.ink, over.add(q.rot(v(0, -.12, 0))), q); fr = cl((b - .9) / 1.3); fk = cl((b - 2.9) / 1.2);
                if (p > .6 && (fr > 0 && fr < 1 || fk > 0 && fk < 1)) { V3 g = fk > 0 ? gk : gr, top = over.add(q.rot(v(0, .31, 0))); m.ink.on(Ink.PLAIN, g, false); m.ink.string(top, v(g.x, g.y + .14, g.z), .022, 0xC01830); } k.headPitch = -14; k.headYaw = 20; k.arm(true, 44, 6, -8, 66, 0); }
            case 2 -> { double up = ease(b / 1.6), meet = ease((b - 1.7) / 1.3), away = ease((b - 3.25) / .75); V3 a = mix(mix(y(-.42, 1.02, -.80), y(-.36, 1.42, -.92), up), y(-.085, 1.40, -.95), meet), c = mix(mix(y(.42, 1.02, -.80), y(.36, 1.42, -.92), up), y(.085, 1.40, -.95), meet); a = mix(a, y(-.50, 1.36, -1.16), away); c = mix(c, y(.50, 1.36, -1.16), away); r.handL = a; k.handR = c; inR = inK = true; tr = tk = -50 * ease((b - 3.5) / .5) * 0; r.headPitch = 3; k.headPitch = 3; r.headYaw = lerp(-30, -18, meet); k.headYaw = lerp(30, 18, meet); r.lean = k.lean = 8 * meet; }
            case 3 -> { double d = cl(b / .35); r.handL = mix(y(-.44, 1.3, -.9), gr.add(v(0, .1, -.02)), d); k.handR = mix(y(.44, 1.3, -.9), gk.add(v(0, .1, -.02)), d); inR = inK = true; fr = fk = 0; r.lean = k.lean = 12 * (1 - cl(b - .4)); r.headPitch = k.headPitch = 16 * ease((b - .8) / .8); r.headYaw = 20 * ease((b - .8) / .8); k.headYaw = -20 * ease((b - .8) / .8); }
            case 4 -> { double c = Math.abs(Math.cos(Math.PI * b)); for (Doll d : new Doll[]{r, k}) { d.arm(true, 72, 0, -8 - 16 * (1 - c), 40, 0); d.arm(false, 72, 0, -8 - 16 * (1 - c), 40, 0); d.headPitch = 8 * beat(b); d.side = 4 * sway(b); d.headYaw = 0; } fr = fk = 0; }
            case 5 -> { double w = sway(b / 2); for (Doll d : new Doll[]{r, k}) { d.side = 11 * w; d.headRoll = 9 * w; d.headPitch = 10 + 5 * sway(b); d.headYaw = 0; d.lean = 2; } r.handR = null; r.p = y(-.42, 0, -1.42); k.p = y(.42, 0, -1.42); V3 o = v(.20 * w, 0, 0); r.arm(true, 0, 0, 0, 0, 0); r.handL = null; k.handR = null; inR = inK = true; r.arm(true, 92, 74, 0, 10, 0); k.arm(false, 92, 74, 0, 10, 0); r.handR = y(-1.02, 1.28 + .10 * sway(b), -1.05).add(o); k.handL = y(1.02, 1.28 + .10 * sway(b + 1), -1.05).add(o); r.handL = y(.30, 1.12, -1.60).add(o); k.handR = y(-.30, 1.12, -1.62).add(o);
                double duck = hop((b - 3.6) / 1.1); k.hip += 4 * duck; fr = fk = 1; ink(m, r); ink(m, k); holds(m, r, true, 1, 8 * w); holds(m, k, false, 1, 8 * w); return new Doll[]{r, k}; }
            default -> { }
        }
        ink(m, r); ink(m, k); if (inR) holds(m, r, false, fr, tr); else glass(m.ink, gr, turn(0), 1.25, fr); if (inK) holds(m, k, true, fk, tk); else glass(m.ink, gk, turn(0), 1.25, fk); if (what != 1) bottle(m.ink, y(-.05, T, -.28), turn(0)); return new Doll[]{r, k};
    }

    // ------------------------------------------------------------------ the tank
    /** Where it slides along the ring round the tree, and how fast; the small tree it runs over. */
    private static final double R = 17.5, V = 17, A0 = -.84; private static double turned(double s) { return A0 + s * V / R; }
    private static V3 road(double s) { double a = turned(s); return TREE.add(v(Math.cos(a) * R, 0, Math.sin(a) * R)); }
    /** The beat of the last of its three shots on which it takes the tree along. */
    private static final double HIT = 1.55; private static final double HITS = (10 + HIT) * 60 / 140; static final V3 SMALL = road(HITS).add(road(HITS).sub(TREE).norm().mul(.1));
    private void ring(Moment m, double w, double b, double time) {
        yard(m, time + 20, b); table(m.ink, .8 * beat(b), 0, time); clock(m, 2); for (int i = 0; i < ROW.length; i++) ink(m, squat(man(i), y(ROW[i], T, .02), 180, b + (i % 2)));
        double a = Math.toDegrees(turned(w)), head = a + 180 - 38; V3 p = road(w); Quat q = lie(head, 1.2 * Math.sin(w * 9), 2.5); double tur = Math.toRadians(-w * 250); Act t = m.stand("tank", "t90m", p, q).ch(4, tur).ch(5, .10).ch(8, w * 22).ch(9, w * 22).ch(6, 0).ch(7, 0); t.v[0] = 0;   /* no smoke of its own: at night it hides the tank */
        Quat qt = q.mul(Quat.axisAngle(v(0, 1, 0), tur)); V3 top = p.add(q.rot(v(0, 2.24, -.2))); boolean has = w > HITS; double since = w - HITS;
        // he stands on the roof as on a quay; the other one flies out on the end of the gun
        Doll r = rip(); r.p = top.add(qt.rot(v(.55, 0, .35))); r.q = turn(head + 90).mul(Quat.axisAngle(v(0, 0, 1), Math.toRadians(5 * Math.sin(w * 6)))); r.hip = 1.2; r.leg(true, 11, 9, 0, 22); r.leg(false, 11, 9, 0, 22); r.arm(true, 150 + 9 * Math.sin(w * 7), 20, 0, 24, 0); r.arm(false, 20, 34 + 14 * Math.sin(w * 5), 0, 30, 0); r.headYaw = 12 * Math.sin(w * 3); r.headPitch = 6; ink(m, r); holds(m, r, true, 1, 10 * Math.sin(w * 7));
        Quat gun = qt.mul(Quat.axisAngle(v(1, 0, 0), .10)); V3 end = p.add(q.rot(v(0, 1.4, -.2))).add(qt.rot(v(0, .4, -.95))).add(gun.rot(v(0, .10, -4.85))); Doll k = mate(); V3 out = qt.rot(v(.95, .12 + .1 * Math.sin(w * 8), -.55)).norm(); k.q = SkyScript.frame(gun.rot(v(-1, 0, 0)).cross(out.neg()).norm(), out.neg()); k.q = SkyScript.frame(v(0, -1, 0).add(out.mul(.1)), out.neg()); k.p = end.sub(k.q.rot(v(0, 1.72, 0))).add(v(0, .02, 0)); k.handR = end.add(gun.rot(v(0, .03, .16))); k.handL = end.add(gun.rot(v(0, .03, -.16))); k.leg(true, 10 + 16 * Math.sin(w * 13), 6, 0, 20); k.leg(false, 10 - 16 * Math.sin(w * 13), 6, 0, 20); k.headPitch = -50; ink(m, k);
        if (!has) spruce(m, SMALL, turn(0), 1, time, b); else { double j = Math.exp(-since * 3.2) * Math.abs(Math.cos(since * 9)); V3 c = top.add(qt.rot(v(-.35, .1 + 1.5 * j, .55))); spruce(m, c, qt.mul(lie(0, 9 * Math.sin(since * 9) * Math.exp(-since * 2), 7 * Math.cos(since * 8) * Math.exp(-since * 2))), 1, time, b); }
        for (int i = 0; i < 26; i++) { double g = (i + odd(i, 3)) * .045; V3 o = road(w - g).add(v((odd(i, 1) - .5) * 3, .5 + g * 1.9 + odd(i, 5) * .6, (odd(i, 2) - .5) * 3)).add(road(w).sub(TREE).norm().mul(1.5 + g * 3)); m.puff(o, 1.1 + g * 2.2, .34 * (1 - g / 1.25)); }
        for (int i = 0; i < 420; i++) { double g = (i + odd(i, 11)) / 420 * 1.05, sd = odd(i, 12) < .7 ? 1 : -1; V3 at = road(w - g), o = at.sub(TREE).norm(), al = v(-o.z, 0, o.x), vel = o.mul(sd * (2.5 + 6.5 * odd(i, 13)) + 2).add(al.mul(1 + 5 * odd(i, 14))).add(v(0, 2.2 + 5.2 * odd(i, 15), 0)); V3 q2 = at.add(o.mul(sd * 1.5)).add(al.mul((odd(i, 16) - .5) * 4)).add(vel.mul(g)).add(v(0, .15 - 4.9 * g * g, 0)); if (q2.y > YARD.y + .02) m.flake(q2, .018 + .075 * Math.pow(odd(i, 17), 2.2), SNOW); }
        if (has) for (int i = 0; i < 150; i++) { double g = since; if (g > 1.4) break; double an = odd(i, 21) * 6.283, d = 1.5 + 5.5 * odd(i, 22); V3 q2 = SMALL.add(v(Math.cos(an) * (.5 + d * g), .4 + 2 * odd(i, 23) + (2 + 4 * odd(i, 24)) * g - 4.9 * g * g, Math.sin(an) * (.5 + d * g))).add(road(w).sub(road(HITS)).mul(.35 * odd(i, 25))); if (q2.y > YARD.y + .02) m.flake(q2, .02 + .05 * odd(i, 26), i % 3 == 0 ? SNOW : i % 3 == 1 ? 0x2E7A44 : 0x1D5A30); }
    }
    /** A tree of a man and a half, with balls on it. */
    static void spruce(Moment m, V3 at, Quat q, double k, double time, double b) {
        Ink i = m.ink; i.home(); i.on(Ink.PLAIN, at.add(v(0, 1.2, 0)), false); i.push(); i.move(at).turn(q).size(k); i.box(-.1, 0, -.1, .1, .5, .1, DARK); double[] w = {.95, .78, .6, .4, .2}; for (int l = 0; l < 5; l++) { double h = .38 + l * .46; i.box(-w[l], h, -w[l], w[l], h + .26, w[l], l % 2 == 0 ? 0x1D5A30 : 0x236B39); i.box(-w[l] * .72, h + .26, -w[l] * .72, w[l] * .72, h + .46, w[l] * .72, 0x184B28); i.box(-w[l], h + .26, -w[l], w[l], h + .29, w[l], SNOW); }
        java.util.List<double[]> balls = new java.util.ArrayList<>(); for (int l = 0; l < 4; l++) for (int c = 0; c < 6; c++) { double a = c * 1.047 + l, d = w[l] + .03; double x = Math.max(-d, Math.min(d, Math.cos(a) * d * 1.5)), z = Math.max(-d, Math.min(d, Math.sin(a) * d * 1.5)); balls.add(new double[]{x, .44 + l * .46, z, BULB[(l + c) % 5]}); }
        for (double[] o : balls) { i.box(o[0] - .07, o[1], o[2] - .07, o[0] + .07, o[1] + .14, o[2] + .07, (int) o[3]); } V3[] at2 = balls.stream().map(o -> i.out(v(o[0], o[1] + .07, o[2]))).toArray(V3[]::new); V3 tip = i.out(v(0, 2.85, 0)); i.pop(); for (int n = 0; n < at2.length; n++) if ((n + (int) Math.floor(b)) % 2 == 0) m.glow(at2[n], .3 * k, (int) balls.get(n)[3], .5); star(m, tip, .26 * k, time * 60, .5);
    }
    /** The snow it throws up is drawn with the picture (see ring): nothing that the game scatters by chance, so a shot may be cut in two between machines. */
    private void spray(double s, double b, SkyScript.Fx x) { }

    // ------------------------------------------------------------------ the aircraft that drinks with them
    private static V3 tip(double w) { double b = w / SkyScript.BEAT, come = ease(b / 3); return v(lerp(7.5, -.16, come), lerp(3.2, 1.84, come), lerp(-.5, .74, come)); }
    private void toast(Moment m, double w, double b) {
        yard(m, w + 30, b); double gone = (b - 7) * SkyScript.BEAT; table(m.ink, 0, Math.max(0, gone), w); clock(m, 3); double wind = ease((b - 5.6) / 1.2), pull = ease((b - 5.2) / 1.6), go = Math.max(0, b - 6.6);
        // its nose comes down to his glass; then it stands up on its tail over the yard
        V3 n = tip(w).add(v(0, .05 * Math.sin(w * 2.6), 0)); double nose = lerp(-5 + 3.5 * hop((b - 3) / .9), 98, pull), cg = 2.0; Quat q = lie(270, nose, 4 * Math.sin(w * 1.7) * (1 - pull)); Act a = m.act("su57", "su57"); V3 held = YARD.add(n).sub(q.rot(v(.01, 1.8 - cg, -11.75))), tail = y(9.5 - 1.0 * pull, 9.5 + 3.2 * go * go + .2 * Math.sin(w * 3), .1); a.p = mix(held, tail, pull); a.q = q; a.v[SkyScript.GEAR] = 0; a.v[SkyScript.ENGINE] = 1; a.v[SkyScript.N1] = 1; a.v[SkyScript.AB] = pull > .15 ? 1 : 0; a.v[SkyScript.LEF] = .8 * pull; a.v[SkyScript.ELEV] = -.8 * pull; a.v[SkyScript.NOZZLE] = pull;
        Doll r = rip(); r.at(y(-.70, 0, 1.06), 84); double give = ease((b - 1.0) / 1.9); r.arm(true, 12, 10, 0, 20, 0); V3 up2 = y(-.27, 1.60, .76); r.handL = mix(y(-.34, 1.08, .84), up2, give).add(v(0, .05 * hop((b - 3) / .8), 0)); r.headPitch = lerp(6, 62 * pull, pull) + 4; r.headYaw = 6; r.lean = -9 * wind; if (b > 5) r.handL = mix(up2, y(-.50, 2.0, .9), ease((b - 5) / 1)); ink(m, r); holds(m, r, false, 1, 0); if (b > 3 && b < 4) m.glow(y(-.20, 1.84, .76), .42 * (4 - b), 0xFFF2D0, .9 * (4 - b));
        Doll k = mate(); k.at(y(-1.75, 0, 1.0), 88); k.headYaw = -8; k.headPitch = 10 + 45 * pull; k.lean = -14 * wind; double u = ease((b - .5) / .8); k.arm(true, lerp(6, 140, u * (1 - wind)) + 60 * wind, 14, 0, 110 * u * (1 - wind) + 20, 0); k.arm(false, 70 * wind, 20, 0, 30, 0); ink(m, k);
        double[] x = {-6.9, -5.5, -4.1, -2.7, 2.7, 4.1, 5.5, 6.9}; for (int i = 0; i < x.length; i++) { Doll d = seat(man(i), y(x[i], 0, -1.42), 180); d.headYaw = x[i] > 2 ? 10 : -50; d.headPitch = 26 + 20 * pull; d.lean = -4 - 12 * wind; d.arm(true, 60 + 100 * wind, 20, 0, 50, 0); d.arm(false, 60 + 100 * wind, 20, 0, 50, 0); ink(m, d); }
        if (pull > .2) for (int i = 0; i < 30; i++) { double g = (i + odd(i, 1)) / 30.0, t = (w * 1.9 + g) % 1, an = odd(i, 2) * 6.283, d = 1 + t * 9; m.puff(y(9.0 + Math.cos(an) * d, .4 + t * 2.4, Math.sin(an) * d), 1.2 + 3 * t, .34 * pull * (1 - t)); }
        if (pull > .2) for (int i = 0; i < 520; i++) { double t = (w * (1.1 + .7 * odd(i, 31)) + odd(i, 32)) % 1, an = odd(i, 33) * 6.283, d = 1.2 + t * (9 + 9 * odd(i, 34)); m.flake(y(8.8 + Math.cos(an) * d, .1 + 3.4 * odd(i, 35) * t * (1.6 - t), Math.sin(an) * d), (.018 + .06 * odd(i, 36)) * pull, SNOW); }
    }
    private void blast(double s, double b, SkyScript.Fx x) { if (b > 6) x.many("dust", 10, y(8.8, .4, 0), 2.2, v(-.2, .12, 0), .28); }

    // ------------------------------------------------------------------ the bus on a rope
    private static V3 busAt(double s) { return v(YARD.x - 30 + 15 * s, -60 + 24 + .8 * Math.sin(s * 1.4), 14 - 1.5 * s); }
    private void bus(Moment m, double s, double b) {
        yard(m, s + 36, b); table(m.ink, .5 * beat(b), 0, s); clock(m, 4); double swing = 9 * Math.sin(s * 2.1); V3 p = busAt(s); Quat q = lie(97, 7 + 4 * Math.sin(s * 1.9), swing); V3 h = p.add(v(1.4, 11.5, 0)); Act a = m.stand("mi26", "mi26", h.add(v(0, -1, 0)), lie(95, -9, 3 * Math.sin(s))); a.ch(4, 1).ch(5, 1).ch(6, .7).ch(7, 0); m.stand("bus", "marshrut", p.add(q.rot(v(0, 0, 0))), q).ch(29, 1).ch(7, s * 3);
        V3 hook = h.add(v(0, -.6, 0)); for (int i = 0; i < 4; i++) { m.ink.on(Ink.PLAIN, p, false); m.ink.string(hook, p.add(q.rot(v(i % 2 == 0 ? -1.1 : 1.1, 3.05, i < 2 ? -3.6 : 3.4))), .07, 0x1A1A1C); }
        for (int i = 0; i < 10; i++) { double side = i % 2 == 0 ? -.72 : .72; V3 at = v(side, .74, -2.9 + (i / 2) * 1.35); Doll d = jump(man(i + 2), p.add(q.rot(at)), 0, b + i * .5); d.q = q.mul(turn(side < 0 ? -62 : 62)); d.k = .86; d.p = p.add(q.rot(at.add(v(0, .12 * hop((b + i * .5) - Math.floor(b + i * .5)), 0)))); d.arm(true, 120 + 30 * sway(b + i), 20, 0, 40, 0); d.arm(false, 120 - 30 * sway(b + i), 20, 0, 40, 0); ink(m, d); }
        // on its roof the one without whom there is no New Year
        Doll g = frost(); g.q = q.mul(turn(55)); g.p = p.add(q.rot(v(.1, 3.06, -.6))); g.hip = 12 - 2.6; g.leg(true, 82, 14, 0, 60); g.leg(false, 82, 14, 0, 60); double th = (b * .5) % 1; g.arm(true, lerp(190, 60, ease(th * 1.6)), 20, 10, 30, 0); g.arm(false, 30, 20, 0, 50, 0); g.headPitch = 8; ink(m, g); sack(m.ink, p.add(q.rot(v(.9, 3.06, .8))), q);
        for (int i = 0; i < 9; i++) { double t = s - (i * 2 - 4 + .6) * SkyScript.BEAT; if (t < 0) continue; V3 from = busAt(s - t).add(v(-.4, 5.0, 1.2)), w = from.add(v((-2 + 4 * odd(i, 1)) * t + 8 * t * .4, 3.2 * t - 6.5 * t * t, (3 + 3 * odd(i, 2)) * t)); if (w.y < -60) continue; m.ink.home(); m.ink.on(Ink.PLAIN, w, false); m.ink.push(); m.ink.move(w).turn(1, .5, .3, t * 300); present(m.ink, .26, .22, new int[]{RED, GREEN, 0x2456B0, GOLD}[i % 4], i % 2 == 0 ? GOLD : WHITE); m.ink.pop(); }
    }
    static Doll frost() { return new Doll("film/frost"); }
    static void sack(Ink i, V3 at, Quat q) { i.home(); i.on(Ink.PLAIN, at, false); i.push(); i.move(at).turn(q); i.box(-.5, 0, -.45, .5, .8, .45, 0xA31E28); i.box(-.38, .8, -.34, .38, 1.02, .34, 0xA31E28); i.box(-.2, 1.02, -.18, .2, 1.2, .18, 0xC22A34); i.box(-.22, .99, -.2, .22, 1.05, .2, GOLD); i.box(-.28, .9, -.1, .02, 1.25, .16, 0x2456B0); i.pop(); }

    // ------------------------------------------------------------------ the fifth glass
    /** The glass stands there; a hand covers it; another takes that hand away. */
    private void last(Moment m, double b) {
        V3 g = y(.02, T, -.78); Doll r = seat(rip(), y(-.46, 0, -1.34), 180), k = seat(mate(), y(.50, 0, -1.34), 180); r.lean = k.lean = 17; r.headYaw = -12; r.headPitch = -14; k.headYaw = 22; k.headPitch = -10; double c = ease((b - .5) / .5) * (1 - ease((b - 2.35) / .7)); k.handR = mix(y(.46, 1.0, -.86), g.add(v(.02, .34, -.02)), c); double t = ease((b - 1.7) / .55), lift = ease((b - 2.35) / .7), take = ease((b - 3.1) / .5);
        r.handL = mix(mix(y(-.42, .98, -.88), g.add(v(-.02, .41, -.03)), t), mix(g.add(v(.30, .46, -.06)), g.add(v(-.02, .13, -.03)), take), lift); k.headYaw = 22 + 9 * Math.sin(b * 5) * c; ink(m, r); ink(m, k); glass(m.ink, g, turn(0), 1.45, 1);
    }
    private Doll sip(Moment m, double b) {
        Doll r = rip(); r.at(y(0, 0, -1.42), 180); r.hip = 2; double u = ease(b / 1.9), d = ease((b - 2.9) / .8), tip = ease((b - 1.7) / .7) * (1 - d); r.headPitch = lerp(-4, 26, tip) - 6 * d; r.lean = -5 * tip + 5 * d; V3 low = y(-.22, 1.10, -.92), mouth = y(-.07, 1.43, -1.04); r.handL = mix(mix(low, mouth, u), y(-.42, .95, -.95), d); ink(m, r); holds(m, r, false, 1 - ease((b - 1.9) / .8), 74 * tip); return r;
    }

    // ------------------------------------------------------------------ and then
    private void over(Moment m, long hour) { m.hour = hour; m.ground = false; m.flat = null; }
    /** A canopy of twelve gores, and the cords down to four corners. */
    static void chute(Ink i, V3 top, Quat q, double r, int a, int b, V3[] down) {
        int S = 12, L = 5; i.home(); i.on(Ink.PLAIN, top, false); i.push(); i.move(top).turn(q); for (int s = 0; s < S; s++) for (int l = 0; l < L; l++) { double p0 = Math.toRadians(6 + 76 * l / (double) L), p1 = Math.toRadians(6 + 76 * (l + 1) / (double) L), a0 = s * 2 * Math.PI / S, a1 = (s + 1) * 2 * Math.PI / S; V3 w = ball(r, p0, a0), x = ball(r, p0, a1), c = ball(r, p1, a1), d = ball(r, p1, a0); i.quad(w, x, c, d, ball(1, (p0 + p1) / 2, (a0 + a1) / 2), s % 2 == 0 ? a : b); } V3[] hem = new V3[S]; for (int s = 0; s < S; s++) hem[s] = i.out(ball(r, Math.toRadians(82), s * 2 * Math.PI / S)); i.pop(); for (int s = 0; s < S; s++) i.string(hem[s], down[s % down.length], .05, 0xD8DCE0);
    }
    private static V3 ball(double r, double p, double a) { return v(Math.sin(p) * Math.cos(a) * r, Math.cos(p) * r * .8, Math.sin(p) * Math.sin(a) * r); }
    private void drop(double s, double b, Moment m) {
        over(m, 12150); V3 o = AIR.add(v(0, 60 - 7 * s, 0)); String[] id = {"t90m", "tiger1", "m1a2", "leopard2a7", "t14", "is3", "ft17", "kv2"};
        for (int i = 0; i < id.length; i++) { V3 p = i == 0 ? o : o.add(v(-34 + 74 * odd(i, 1), 16 - 46 * odd(i, 2) + (i % 2) * 8, -26 - 74 * odd(i, 3))); double w = Math.sin(s * 1.6 + i) * 8; Quat q = lie(200 + 40 * i, 3 * Math.sin(s * 1.3 + i), w); m.stand("t" + i, id[i], p, q).ch(4, .6 * Math.sin(s * 2 + i)); V3 top = p.add(q.rot(v(0, 10.4, 0))); V3[] c = {p.add(q.rot(v(-1.2, 1.5, -2))), p.add(q.rot(v(1.2, 1.5, -2))), p.add(q.rot(v(1.2, 1.5, 2))), p.add(q.rot(v(-1.2, 1.5, 2)))}; int[][] col = {{RED, WHITE}, {GOLD, WHITE}, {GREEN, WHITE}, {0x2456B0, WHITE}}; chute(m.ink, top, q, 4.6, col[i % 4][0], col[i % 4][1], c);
            V3 was = null; for (int k = 0; k <= 16; k++) { double a = k * Math.PI / 8; V3 g = p.add(q.rot(v(Math.cos(a) * 1.95, 1.25 - .25 * Math.abs(Math.sin(a * 4)), Math.sin(a) * 3.4))); if (was != null) { m.ink.on(Ink.PLAIN, g, false); m.ink.string(was, g, .05, GREEN); } was = g; int rgb = BULB[k % 5]; m.ink.home(); m.ink.on(Ink.PLAIN, g, true); m.ink.box(g.x - .09, g.y - .09, g.z - .09, g.x + .09, g.y + .09, g.z + .09, rgb); m.glow(g, .6, rgb, (k + (int) b) % 2 == 0 ? .6 : .2); } if (i == 0) riders(m, p, q, b); }
        Act a = m.act("an124", "an124"); a.p = AIR.add(v(34 - 22 * s, 92, -74)); a.q = lie(262, 3, 0); a.v[SkyScript.BAY] = 1; a.v[SkyScript.GEAR] = 0; double in = ease(b / 4); see(m, o.add(v(lerp(up ? -3.5 : -7.5, up ? -2.2 : -4.6, in), lerp(3.4, 4.0, in), lerp(up ? 15 : 12, up ? 11 : 8.2, in))), o.add(v(lerp(up ? .8 : 2.6, up ? .4 : 1.4, in), lerp(up ? 6.2 : 4.8, up ? 4.9 : 3.5, in), 0)), -6, f.lens(60, 78)); hand(m, s, .4);
    }
    /** Both on the tank that comes down: the one with his glass, the other with his arms spread. */
    private void riders(Moment m, V3 p, Quat q, double b) { Doll r = rip(); r.q = q.mul(turn(200)); r.p = p.add(q.rot(v(-.5, 2.22, .3))); r.arm(true, 158 + 8 * sway(b), 16, 0, 20, 0); r.headPitch = 6; ink(m, r); holds(m, r, true, 1, 6 * sway(b)); Doll k = mate(); k.q = q.mul(turn(170)); k.p = p.add(q.rot(v(.6, 2.28, .2))); k.arm(true, 6, 96 + 9 * sway(b), 0, 0, 0); k.arm(false, 6, 96 - 9 * sway(b), 0, 0, 0); k.headPitch = 10; ink(m, k); }

    /** Three in harness before a sledge. */
    private void troika(double s, double b, Moment m) {
        over(m, 12500); V3 o = AIR.add(v(-62 * s, 30, 0)); V3[] hitch = new V3[3]; for (int i = -1; i <= 1; i++) { double ga = 1.1 * Math.sin(Math.PI * (b + (i + 1) * .33)); V3 p = o.add(v(-27 + Math.abs(i) * 4.5, 3.4 + .7 * ga, i * 11.6)); Act a = m.act("m" + i, "mig29"); a.p = p; a.q = lie(270 + i * 5, 3 + 3.5 * Math.cos(Math.PI * (b + (i + 1) * .33)), i * 5); a.v[SkyScript.AB] = 1; a.v[SkyScript.GEAR] = 0; hitch[i + 1] = a.at(0, -.35, -9.2); bow(m, a, b); }
        V3 p = o.add(v(0, .25 * Math.sin(Math.PI * b), 0)); Quat q = lie(270, 3 * Math.sin(Math.PI * b), 4 * Math.sin(Math.PI * b / 2)); sledge(m.ink, p, q); Doll g = frost(); g.q = q; g.p = p.add(q.rot(v(0, 1.08, -.15))); g.hip = 1; g.leg(true, 20, 8, 0, 30); g.leg(false, -6, 8, 0, 8); g.lean = 9; g.arm(true, 160 + 24 * sway(b * 2), 14, 0, 30, 0); g.arm(false, 82, 6, -6, 24, 0); g.headPitch = 5; ink(m, g);
        for (int i = 0; i < 3; i++) { m.ink.on(Ink.PLAIN, p, false); m.ink.string(hitch[i], p.add(q.rot(v((1 - i) * .75, .95, -2.3))), .09, GOLD); m.ink.string(hitch[i].add(v(0, .3, 0)), i == 1 ? g.palmL : p.add(q.rot(v((1 - i) * .5, 1.5, -2.0))), .045, 0x5A2A18); for (int k = 1; k < 9; k++) { V3 c = mix(hitch[i], p.add(q.rot(v((1 - i) * .75, .95, -2.3))), k / 9.0); m.glow(c, .8, BULB[(k + i) % 5], (k + (int) b) % 2 == 0 ? .7 : .3); } }
        Doll r = rip(); r.q = q.mul(turn(24)); r.p = p.add(q.rot(v(-.58, 1.0, .95))); r.hip = 7; r.leg(true, 84, 6, 0, 70); r.leg(false, 84, 6, 0, 70); r.arm(true, 150 + 8 * sway(b), 24, 0, 14, 0); r.arm(false, 20, 10, 0, 40, 0); ink(m, r); holds(m, r, true, 1, 0); Doll k = mate(); k.q = q.mul(turn(-20)); k.p = p.add(q.rot(v(.58, 1.0, .95))); k.hip = 7; k.leg(true, 84, 6, 0, 70); k.leg(false, 84, 6, 0, 70); k.arm(true, 20, 10, 0, 30, 0); k.arm(false, 160 - 10 * sway(b), 24, 0, 14, 0); k.headPitch = 8; ink(m, k); sack(m.ink, p.add(q.rot(v(0, 1.0, 1.75))), q);
        m.glow(AIR.add(v(-400, 190, 260)), 1, 0xFFFFFF, .01); double fl = ease(b / 4.2); see(m, p.add(bend(v(-52, 6.5, 7), v(-30, 15, 12), v(up ? -5.5 : -6.5, 3.9, up ? 8.0 : 6.6), fl)), p.add(mix(v(-24, 3.2, 0), v(-1.2, 1.9, 0), fl)), lerp(-9, 5, fl), f.lens(54, 74)); hand(m, s, .4);
    }
    /** The bow with bells over the one in the middle. */
    private static void bow(Moment m, Act a, double b) { Ink i = m.ink; if (!a.key.equals("m0")) return; V3 was = null; for (int k = 0; k <= 10; k++) { double t = Math.PI * k / 10; V3 p = a.at(Math.cos(t) * 1.7, Math.sin(t) * 2.3 + .2, 4.6); if (was != null) { i.on(Ink.PLAIN, p, false); i.string(was, p, .24, k % 2 == 0 ? RED : GOLD); } was = p; } }
    static void sledge(Ink i, V3 p, Quat q) {
        i.home(); i.on(Ink.PLAIN, p.add(v(0, 1, 0)), false); i.push(); i.move(p).turn(q); for (int s = -1; s <= 1; s += 2) { i.box(s * .95 - .05, .0, -2.3, s * .95 + .05, .1, 2.3, GOLD); i.box(s * .95 - .05, .1, -2.65, s * .95 + .05, .42, -2.3, GOLD); i.box(s * .95 - .05, .4, -2.75, s * .95 + .05, .55, -2.45, GOLD); for (double z = -1.6; z <= 1.7; z += 1.1) i.box(s * .95 - .04, .1, z - .05, s * .95 + .04, .55, z + .05, GOLD); i.box(s * 1.08 - .06, .55, -1.7, s * 1.08 + .06, 1.25, 2.1, RED); i.box(s * 1.08 - .08, 1.25, -1.75, s * 1.08 + .08, 1.35, 2.2, GOLD); }
        i.box(-1.08, .55, -1.9, 1.08, .66, 2.1, 0x8E1620); i.box(-1.08, .55, -2.1, 1.08, 1.45, -1.9, RED); i.box(-1.12, 1.45, -2.2, 1.12, 1.55, -1.85, GOLD); i.box(-1.08, .55, 2.05, 1.08, 1.75, 2.25, RED); i.box(-1.12, 1.75, 2.0, 1.12, 1.85, 2.3, GOLD); i.box(-1.0, .66, .7, 1.0, 1.02, 1.4, 0x7A3B22); i.box(-1.0, 1.02, .7, 1.0, 1.08, 1.4, 0xC22A34); i.pop();
    }

    // ------------------------------------------------------------------ the concert
    private static final double[] SHOT = {.5, 1, 1.5, 2}; private static V3 rig(int i) { return y(-20 - 8.5 * i, 0, -51 + 1.5 * i); }
    private void maestro(double s, double b, Moment m) {
        yard(m, s + 60, b); clock(m, 9); for (int i = 0; i < 4; i++) m.stand("s" + i, "s400", rig(i), turn(20)).ch(8, Math.toRadians(90)).ch(12, 1).ch(17, b > SHOT[i] ? 2 : 4);
        V3 o = y(up ? -1.2 : -2.4, 0, 15); m.ink.home(); m.ink.on(Ink.PLAIN, o.add(v(0, 1, 0)), false); m.ink.push(); m.ink.move(o); m.ink.box(-.8, 0, -.8, .8, .5, .8, WOOD); m.ink.pop(); Doll r = rip(); r.at(o.add(v(0, .5, 0)), -24); double w = Math.sin(Math.PI * 2 * b); r.arm(true, 125 + 42 * w, 30 + 10 * Math.cos(Math.PI * 2 * b), 0, 30 - 18 * w, 0); r.arm(false, 125 - 42 * w, 30 - 10 * Math.cos(Math.PI * 2 * b), 0, 30 + 18 * w, 0); r.side = 5 * sway(b); r.lean = -3 + 4 * w; r.headPitch = 12 + 14 * ease((b - 2) / 1); ink(m, r); V3 h = r.palmR; m.ink.home(); m.ink.on(Ink.PLAIN, h, false); m.ink.string(h, h.add(r.gripR.rot(v(0, -.1, -.5))), .025, WHITE);
        for (int i = 0; i < 4; i++) { double t = (b - SHOT[i]) * SkyScript.BEAT; if (t < 0) continue; V3 p = flight(i, t); double burst = t - .62; if (burst < 0) { m.flash(p, .9); m.glow(p, 7, 0xFFB060, .7); V3[] way = new V3[12]; for (int k = 0; k < 12; k++) way[k] = flight(i, Math.max(0, t - k * .03)); m.flares.add(way); } for (int k = 0; k < 10; k++) { double g = t - .08 * k; if (g < 0 || g > 1.6) continue; m.puff(flight(i, Math.min(.62, .08 * k)).add(v(0, -1, 0)), 1.6 + 2.2 * g, .34 * (1 - g / 1.6)); } }
        fire(m, b, 1.0);
        double k = ease((b - 1.6) / 1.7); see(m, y(up ? 1.6 : 2.4, lerp(1.2, .75, k), up ? 21.5 : 20.8), mix(y(up ? -6 : -7, up ? 5 : 3.4, -4), y(up ? -26 : -27, up ? 37 : 31, -55), k), 3, f.lens(58, 78)); hand(m, s, .2); for (double q : SHOT) jolt(m, (b - q) * SkyScript.BEAT, .5); snow(m, s + 60, 500, .6);
    }
    private static V3 flight(int i, double t) { double k = Math.min(1, t / .62); return rig(i).add(v((i - 1.5) * 5 * k * k, 6 + 64 * k * k * .7 + 20 * k, 10 * k)); }
    private void launch(double s, double b, SkyScript.Fx x) { for (int i = 0; i < 4; i++) { double t = (b - SHOT[i]) * SkyScript.BEAT; if (t > 0 && t < .3) { x.many("haze", 6, rig(i).add(v(0, .8, 0)), 1.5, v(0, .04, 0), .12); x.many("flame", 8, rig(i).add(v(0, 1.2, 0)), .7, v(0, .05, 0), .1); } } }
    /** The sky: flowers of fire, and then the number of the year. */
    private void fire(Moment m, double b, double k) {
        for (int i = 0; i < 4; i++) { double t = (b - SHOT[i]) * SkyScript.BEAT - .62; if (t < 0) continue; flower(m, flight(i, .62), 15, BULB[i], t, 110); }
        for (int i = 0; i < 9; i++) { double t = (b - 2.9 - .22 * i) * SkyScript.BEAT; if (t < 0) continue; flower(m, y(-74 + 78 * odd(i, 1), 32 + 36 * odd(i, 2), -88 - 20 * odd(i, 3)), 11 + 6 * odd(i, 4), BULB[(i + 2) % 5], t, 80); }
        String[][] d = {{"###", "..#", "###", "#..", "###"}, {"###", "#.#", "#.#", "#.#", "###"}, {"###", "..#", "###", "#..", "###"}, {"###", "..#", "..#", "..#", "..#"}}; double t = (b - 3.1) * SkyScript.BEAT; if (t > 0) { double grow = 1 - Math.exp(-t * 7), w = up ? 2.2 : 3.1; for (int n = 0; n < 4; n++) for (int y = 0; y < 5; y++) for (int x = 0; x < 3; x++) if (d[n][y].charAt(x) == '#') for (int q = 0; q < 4; q++) { V3 c = y(up ? -33 : -45, up ? 50 : 42, -70), p = c.add(v((n * 4 - 7.5 + x + .25 + .5 * (q % 2)) * w * grow, ((2 - y) + .25 - .5 * (q / 2)) * w * grow - .8 * t * t, 0)); double fl = .75 + .25 * Math.sin(t * 40 + n * 7 + x * 3 + q); m.glow(p, 2.3 * w / 3, 0xFFA81E, fl); m.glow(p, .85 * w / 3, 0xFFF0B8, fl); if (x == 1 && y == 2 && q == 0 || n == 3 && x == 2 && y == 2 && q == 0) m.glow(c.add(v((n * 4 - 6) * w * grow, -.8 * t * t, -1)), 8 * w / 3, 0xFF8A14, .42 * cl(t * 4)); } }
    }
    /** So much nearer to white. */
    private static int pale(int c, double k) { int o = 0; for (int i = 16; i >= 0; i -= 8) { int q = c >> i & 255; o |= (int) Math.round(q + (255 - q) * cl(k)) << i; } return o; }
    static void flower(Moment m, V3 c, double r, int rgb, double t, int n) {
        if (t > 1.9) return; double g = 1 - Math.exp(-t * 4.2), fade = cl(1.25 - t / 1.5); int hot = pale(rgb, .75 - t * .9); if (t < .14) m.glow(c, r * 1.6, 0xFFFFFF, 1 - t / .14);
        for (int i = 0; i < n; i++) { double y = 1 - 2 * (i + .5) / n, a = i * 2.39996, q = Math.sqrt(1 - y * y), fl = .75 + .25 * Math.sin(t * 50 + i * 3); V3 w = v(Math.cos(a) * q, y, Math.sin(a) * q); for (int k = 0; k < 4; k++) { double h = Math.max(0, g - .065 * k); V3 p = c.add(w.mul(r * h)).add(v(0, -3.2 * t * t, 0)); m.glow(p, 1.35 - .22 * k, rgb, fade * fl * (1 - .22 * k)); if (k == 0) m.glow(p, .62, hot, fade * fl); } }
        m.glow(c, r * 2.1, rgb, .36 * fade * (1 - g * .35));
    }

    // ------------------------------------------------------------------ the largest sledge there is
    private void sledge(double s, double b, Moment m) {
        m.hour = 1250; m.ground = false; double x = HILL.x + 92 + 50 * s; double st = FeastSet.STEEP; V3 p = v(x, FeastSet.slope(x) - 2.2, 0); Quat q = lie(90, -st + 1.2 * Math.sin(s * 3), 2.2 * Math.sin(s * 2.3)); m.stand("ship", "admiral", p.add(q.rot(v(0, .5, 0))), q).ch(4, 1);
        for (int i = 0; i < 24; i++) { int row = i / 8, c = i % 8; V3 at = v(-10.5 + c * 2.7, row == 0 ? 15.45 : 13.24, -69 + (row == 0 ? 0 : 6 + row * 9)); Doll d = jump(man(i), p.add(v(0, .5, 0)).add(q.rot(at)), 90, b + i * .25); d.q = q.mul(lie(0, 0, 0)); d.p = p.add(v(0, .5, 0)).add(q.rot(at.add(v(0, .3 * hop(b + i * .25 - Math.floor(b + i * .25)), 0)))); ink(m, d); }
        Doll r = rip(); r.q = q; r.p = p.add(v(0, .5, 0)).add(q.rot(v(0, 15.6, -75.5))); r.arm(true, 6, 98, 0, 0, 0); r.arm(false, 6, 98, 0, 0, 0); r.lean = 6; r.headPitch = 8; ink(m, r); Doll k = mate(); k.q = q; k.p = p.add(v(0, .5, 0)).add(q.rot(v(0, 15.6, -74.6))); k.arm(true, 92, 40, 0, 0, 0); k.arm(false, 92, 40, 0, 0, 0); ink(m, k);
        for (int i = 0; i < 150; i++) { double g = (i + odd(i, 1)) / 150 * 1.25, sd = i % 2 == 0 ? 1 : -1, d0 = 50 * odd(i, 4), gx = x + 74 - d0 - 30 * g; V3 w = v(gx, FeastSet.slope(gx) + 1 + 13 * g - 7 * g * g + 2 * odd(i, 2), sd * (12 * (1 - Math.exp(-d0 / 17)) + 1 + 15 * g + 3 * odd(i, 3))); m.puff(w, 3.4 + 6.5 * g, .40 * (1 - g / 1.3)); }
        double bow = x + 76; for (int i = 0; i < 3000; i++) { double g = Math.pow((i + odd(i, 41)) / 3000, .9) * 1.7, sd = i % 2 == 0 ? 1 : -1, d0 = 62 * Math.pow(odd(i, 42), 1.7), gx = bow - d0 - 27 * g, beam = 12.8 * (1 - Math.exp(-d0 / 17)), up0 = 6 + 15 * odd(i, 43), side = 6 + 17 * odd(i, 44); V3 w = v(gx, FeastSet.slope(gx) + .3 + up0 * g - 8.6 * g * g, sd * (beam + .4 + side * g)); if (w.y > FeastSet.slope(gx)) m.flake(w, .07 + .55 * Math.pow(odd(i, 45), 2.6), SNOW); }
        double ex = HILL.x + 240 + 10 * s, ez = up ? 27 : 29; V3 e = v(ex, FeastSet.slope(ex) + lerp(7, 21, ease(b / 3.4)), ez); see(m, e, p.add(q.rot(v(2, lerp(14, 16.2, ease(b / 3)), lerp(-60, -71, ease(b / 3))))), 7, f.lens(58, 76)); hand(m, s, .7); jolt(m, (b - Math.floor(b)) * SkyScript.BEAT, .3); snow(m, s + 80, 900, -12);
    }

    // ------------------------------------------------------------------ on the back of the white one
    private void bomber(double s, double b, Moment m) {
        over(m, 12420); Act a = m.act("tu160", "tu160"); a.p = AIR.add(v(-95 * s, 24 + 1.2 * Math.sin(s * 2), 0)); a.q = lie(270, 3 + Math.sin(s * 2.2), 5 * Math.sin(s * 1.5)); a.v[SkyScript.AB] = 1; a.v[SkyScript.GEAR] = 0; double cg = a.cg;
        for (int i = 0; i < 9; i++) { double z = -15 + i * 2.35; V3 at = v(0, 6.17 - cg + (i == 0 ? .04 : 0), z); Doll d = i == 4 ? rip() : i == 5 ? mate() : man(i); squat(d, a.p, 0, b + i % 2); double j = d.p.y - a.p.y; d.q = a.q.mul(turn(90)); d.p = a.p.add(a.q.rot(at.add(v(0, j, 0)))); ink(m, d); if (i == 4) { } }
        see(m, a.p.add(v(up ? -17 : -19, 7.0, up ? -12 : -9.5).add(v(-5 * s + 3, .9 * s, -1.5 * s))), a.p.add(v(up ? -2 : -3, 4.7, 0)), -6, f.lens(50, 70)); hand(m, s, .5);
    }

    // ------------------------------------------------------------------ higher still
    private void rocket(double s, double b, Moment m) {
        over(m, 420); V3 p = AIR.add(v(0, -30 + 40 * s + 34 * s * s, 0)); Quat q = Quat.axisAngle(v(0, 1, 0), s * .5).mul(Quat.axisAngle(v(1, 0, 0), .05 * Math.sin(s * 3))); m.stand("rocket", "mesh:rocket", p, q); V3 top = p.add(q.rot(v(0, 30.0, 0)));
        Doll r = rip(); r.q = q.mul(turn(140)); r.p = top.add(q.rot(v(0, -.62, 0))); r.hip = 2; r.headYaw = 0; r.headPitch = 16; r.leg(true, 60, 42, 0, 60); r.leg(false, 60, 42, 0, 60); r.arm(true, 152 + 16 * sway(b * 2), 20 + 12 * sway(b * 2), 0, 20, 0); r.arm(false, 60, 12, 0, 40, 0); ink(m, r); holds(m, r, false, 1, 0);
        for (int e = 0; e < 5; e++) { V3 n = p.add(q.rot(v(e == 0 ? 0 : 2.1 * Math.cos(e * Math.PI / 2), 0, e == 0 ? 0 : 2.1 * Math.sin(e * Math.PI / 2)))); for (int k = 0; k < 9; k++) { double g = k / 9.0; m.glow(n.add(q.rot(v(0, -.6 - 13 * g, 0))), 1.1 + 2.1 * g, k < 3 ? 0xFFF2C8 : 0xFF9A3C, .85 * (1 - g * .8)); } } for (int i = 0; i < 60; i++) { double g = (i + odd(i, 1)) / 60 * 1.5; V3 w = p.add(v((odd(i, 2) - .5) * (3 + 12 * g), -14 - 46 * g, (odd(i, 3) - .5) * (3 + 12 * g))); m.puff(w, 4 + 8 * g, .5 * (1 - g / 1.6)); }
        see(m, top.add(v(up ? 1.5 : 2.3, lerp(2.9, 3.8, b / 4), up ? 3.0 : 2.7)), top.add(v(lerp(-.1, -.5, b / 4), lerp(-.2, -2.6, ease(b / 3)), lerp(0, -.6, b / 4))), 9, f.lens(66, 80)); hand(m, s, 1.1);
    }

    // ------------------------------------------------------------------ everybody round the tree
    private void round(double s, double b, Moment m) {
        yard(m, s + 90, b); table(m.ink, .8 * beat(b), 0, s); clock(m, 20); double a = s * .55; for (int ring = 0; ring < 2; ring++) { int n = ring == 0 ? 22 : 30; double r = ring == 0 ? 13.6 : 20.6, w = ring == 0 ? a : -a * .8; for (int i = 0; i < n; i++) { double t = w + i * 2 * Math.PI / n; V3 p = TREE.add(v(Math.cos(t) * r, 0, Math.sin(t) * r)); Doll d = ring == 0 && i == 5 ? rip() : ring == 0 && i == 6 ? mate() : ring == 0 && i == 7 ? frost() : man(i + ring); jump(d, p, 0, b + i % 2); double h = Math.toDegrees(t) + 270; d.q = turn(h); d.arm(true, 20, 74, 0, 0, 0); d.arm(false, 20, 74, 0, 0, 0); d.leg(true, 26 * sway(b + i), 4, 0, 20); d.leg(false, -26 * sway(b + i), 4, 0, 20); ink(m, d); } }
        String[] id = {"t90m", "m1a2", "leopard2a7", "t14", "merkava4", "challenger3", "k2", "type10", "leclerc", "tiger1", "is3", "maus"}; for (int i = 0; i < 12; i++) { double t = a * .5 + i * Math.PI / 6; V3 p = TREE.add(v(Math.cos(t) * 31, .28 * hop((b + i * .5) % 1), Math.sin(t) * 31)); if (p.z > YARD.z - 1 && Math.abs(p.x - YARD.x) < 12) p = p.add(v(0, 0, 0)); double bob = 3.4 * Math.sin(Math.PI * 2 * (b + i * .5)); m.stand("t" + i, id[i], p, lie(Math.toDegrees(t) + 90 + 90, bob, 0)).ch(4, .7 * sway(b + i)).ch(5, .15 + .15 * sway(b * 2)); }
        double k = ease(b / 4), e = s * .5 + 1.2, rr = lerp(up ? 30 : 27, up ? 46 : 44, k); see(m, TREE.add(v(Math.cos(e) * rr, lerp(9, up ? 64 : 47, k), Math.sin(e) * rr)), TREE.add(v(0, lerp(7, 4, k), 0)), 6 * Math.sin(k * 3), f.lens(60, 70)); hand(m, s, .25); for (int i = 0; i < 6; i++) { double t = s + .5 - i * .25; if (t > 0) flower(m, TREE.add(v(-40 + 80 * odd(i, 7), 52 + 14 * odd(i, 8), -34 - 30 * odd(i, 9))), 12, BULB[i % 5], t, 70); } snow(m, s + 90, 700, .6);
    }
    /** He falls into the snow on his back and stays there. */
    private void fall(double s, double b, Moment m) {
        yard(m, s + 99, b); clock(m, 30); double t = cl(b / 1.3), k = t * t, sink = cl((b - 1.3) / .4); V3 at = y(-3.4, 0, 12.5); Doll r = rip(); double ang = -90 * k; r.q = turn(0).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(90 * k))); r.p = at.add(v(0, .10 * k, 0)); double fl = b > 1.5 ? 26 * Math.sin((b - 1.5) * 4) * Math.exp(-(b - 1.5) * .5) : 0; r.arm(true, 4, lerp(96, 92, t) + fl, 0, 0, 0); r.arm(false, 4, lerp(96, 92, t) + fl, 0, 0, 0); r.leg(true, 2, 10 + fl * .5, 0, 0); r.leg(false, 2, 10 + fl * .5, 0, 0); r.headPitch = 4; if (b > 2.5) r.eyes = null; Doll q = b > 2.5 ? shut(r) : r; ink(m, q);
        if (b > 1.2) for (int i = 0; i < 34; i++) { double g = (b - 1.2) * SkyScript.BEAT, a = i * .52, d = 1 + 2.6 * g * (1 + odd(i, 1)); m.puff(at.add(v(Math.cos(a) * d, .2 + 2.0 * g - 1.9 * g * g + .3 * odd(i, 2), .9 + Math.sin(a) * d)), .5 + 1.2 * g, .36 * cl(1 - g / .9)); }
        if (b > 1.2) for (int i = 0; i < 260; i++) { double g = (b - 1.2) * SkyScript.BEAT, a = odd(i, 51) * 6.283, sp = .8 + 3.2 * odd(i, 52); V3 q2 = at.add(v(Math.cos(a) * (.35 + sp * g), .1 + (1.6 + 2.8 * odd(i, 53)) * g - 4.9 * g * g, .9 + Math.sin(a) * (.7 + sp * g))); if (q2.y > YARD.y + .02) m.flake(q2, .012 + .035 * odd(i, 54), SNOW); }
        double c = ease(b / 3); see(m, at.add(v(.1, lerp(3.1, 5.6, c), lerp(1.4, .92, c))), at.add(v(0, 0, .9)), lerp(-10, 34, c), f.lens(50, 66)); jolt(m, (b - 1.3) * SkyScript.BEAT, 1.2); snow(m, s + 99, 500, .3);
    }
    /** Biscuits with bits of chocolate in them, on a plate: what the dark side has to offer. */
    static void plate(Ink i, V3 p, Quat q) {
        i.home(); i.on(Ink.PLAIN, p, false); i.push(); i.move(p).turn(q); i.box(-.20, 0, -.20, .20, .025, .20, 0xF2F4FA); i.box(-.23, .02, -.23, .23, .035, .23, 0xDDE2EE);
        double[][] c = {{-.10, .035, -.08, 0}, {.10, .035, -.07, 1}, {0, .035, .10, 2}, {-.02, .08, .0, 3}}; for (double[] b : c) { i.push(); i.move(v(b[0], b[1], b[2])).turn(0, 1, 0, 25 * b[3]); i.box(-.085, 0, -.085, .085, .04, .085, 0xB9783A); i.box(-.06, .004, -.10, .06, .036, .10, 0xB9783A); i.box(-.10, .004, -.06, .10, .036, .06, 0xB9783A); for (int k = 0; k < 4; k++) { double x = (k % 2 == 0 ? -.04 : .035) + .01 * k, z = (k < 2 ? -.045 : .04); i.box(x - .014, .034, z - .014, x + .014, .05, z + .014, 0x4A2A14); } i.pop(); }
        i.pop();
    }
    private static Doll shut(Doll r) { Doll d = new Doll("rip_shut"); d.p = r.p; d.q = r.q; d.hip = r.hip; d.headPitch = r.headPitch; System.arraycopy(r.armR, 0, d.armR, 0, 5); System.arraycopy(r.armL, 0, d.armL, 0, 5); System.arraycopy(r.legR, 0, d.legR, 0, 5); System.arraycopy(r.legL, 0, d.legL, 0, 5); return d; }

    // ------------------------------------------------------------------ the morning after
    static final double DECK = 13.2;
    /** part: 0 from inside with the lid shut and then lifted, 1 his friend looks in, 2 where that is, 3 one more? */
    private void morning(Moment m, double s, double b, int part) {
        m.hour = 1300; m.flat = SEA.y; m.ground = true; V3 ship = SEA.add(v(7 * s, 0, 0)); Act a = m.stand("ship", "admiral", ship, lie(90, .5 * Math.sin(s * .8), .8 * Math.sin(s * .6))); a.ch(4, 1).ch(7, 7).ch(26, 1); java.util.function.Function<V3, V3> on = w -> ship.add(a.q.rot(w)); V3 car = v(-6.5, DECK, -18); Quat qc = a.q.mul(turn(180)); V3 c = on.apply(car); java.util.function.Function<V3, V3> by = w -> c.add(qc.rot(w));
        double lid = part == 0 ? .035 : part == 1 ? lerp(.035, 1, ease((b - 6.1) / 1.3)) : part == 3 ? 1 - ease((b - 34.3) / .45) : 1; m.stand("taxi", "taxi", c, qc).ch(28, lid).ch(42, -1);
        // he in there, across and with his knees up, a garland about him
        Doll r = b < 13.4 ? new Doll("rip_shut") : rip(); double wake = ease((b - 13.6) / 2.2), sit = part == 3 ? 1 : 0; r.k = .74; Quat flat = qc.mul(turn(90)).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(90))); r.q = flat; r.p = by.apply(v(.20, .585, 1.80)).sub(flat.rot(v(0, 12 * .9375 / 16 * r.k, 0))); r.lean = 34 * wake + 14 * sit; r.headPitch = -26 * wake - 6 * sit; r.headYaw = part == 3 ? -34 : 18 * wake * Math.sin(b * .8); r.leg(true, 88, 6, 0, 112); r.leg(false, 74, 10, 0, 104); r.arm(true, 34, 16, 0, 64, 0); r.arm(false, 20, 30, 0, 50, 0);
        if (part == 3) { double down = ease((b - 33.55) / .75), grip = ease((b - 33.5) / .4), shut = ease((b - 34.3) / .45), no = ease((b - 28.9) / .5) * (1 - ease((b - 33.0) / .6)); r.headYaw += 15 * no * Math.sin(b * 4.4); r.headPitch -= 5 * no; r.lean += 5 * no; r.lean *= 1 - down; r.headPitch *= 1 - down; r.headYaw *= 1 - down; if (grip > 0 && shut < .97) r.handL = mix(by.apply(v(.05, .80, 1.95)), by.apply(v(.02, lerp(1.46, .86, shut), lerp(1.90, 1.98, shut))), grip); }                  // he wants no more of it, and pulls the lid down himself
        if (part >= 2) ink(m, r);
        if (part >= 2) { V3 was = null; for (int k = 0; k <= 18; k++) { double t = k / 18.0; V3 g = by.apply(v(-.54 + 1.08 * t, .76 + .07 * Math.sin(t * 13) + (t > .2 && t < .6 ? .06 : 0), 1.86 + .17 * Math.sin(t * 17))); if (was != null) { m.ink.on(Ink.PLAIN, g, false); m.ink.string(was, g, .02, GREEN); } was = g; m.ink.home(); m.ink.on(Ink.PLAIN, g, true); m.ink.box(g.x - .024, g.y - .024, g.z - .024, g.x + .024, g.y + .024, g.z + .024, BULB[k % 5]); if ((k + (int) (b * .7)) % 2 == 0) m.glow(g, .13, BULB[k % 5], .5); } for (int k = 0; k < 4; k++) { V3 g = by.apply(v(.50 - .11 * (k % 2), .455 + .09 * (k / 2), 2.02 - .1 * (k % 2))); m.ink.home(); m.ink.on(Ink.PLAIN, g, false); m.ink.box(g.x - .05, g.y, g.z - .05, g.x + .05, g.y + .1, g.z + .05, 0xF58A1E); } }
        // his friend, who has slept no better
        Doll k = mate(); if (part <= 1) { k.q = qc; k.p = by.apply(v(.16, 0, 2.92)); k.lean = 40; k.headPitch = 14; k.headRoll = 9 + 3 * Math.sin(b); k.headYaw = 6; k.handL = by.apply(v(-.34, 1.36, 2.46)); k.arm(true, 30, 10, 0, 30, 0); } else { k.q = qc.mul(turn(-78)); k.p = by.apply(v(up ? 1.42 : 1.48, 0, up ? 2.02 : 1.22)); k.lean = 8; k.headPitch = -16; k.headYaw = 4 * Math.sin(b); k.arm(true, 14, 10, 0, 30, 0); k.arm(false, 20, 8, 0, 30, 0); }
        if (part == 3) { double show = ease((b - 25.7) / 1.1), slam = ease((b - 34.0) / .5), well = ease((b - 35.5) / .7); double kz = up ? 0 : -.62; k.handL = mix(mix(by.apply(v(1.10, .92, 2.20 + kz)), by.apply(v(up ? .72 : .92, up ? 1.34 : 1.44, 2.30 + kz)), show), by.apply(v(1.06, 1.05, 2.35 + kz)), slam); k.handL = mix(k.handL, by.apply(v(1.02, 1.30, 2.42 + kz)), well); k.handR = mix(mix(by.apply(v(1.12, 1.0, 1.85 + kz)), by.apply(v(.80, 1.22, 1.95 + kz)), slam), by.apply(v(1.30, 1.06, 1.62 + kz)), well); k.headPitch = -10 + 6 * well; k.headRoll = 8 * show * (1 - well); k.headYaw += 74 * well; } ink(m, k); if (part == 3) { V3 h = k.palmL; bottle(m.ink, h.add(v(0, -.14, 0)), qc.mul(turn(180))); }
        // and all the others, as the night has left them
        if (part >= 2) { for (int i = 0; i < 9; i++) { Doll d = man(i); d.q = a.q.mul(turn(i % 2 == 0 ? 4 : -3)).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(90))); d.p = on.apply(v(-3.2 + i * 1.15, DECK + .13, -25 + .25 * (i % 3))); d.arm(true, 20, 8, 0, 60, 0); d.arm(false, i % 3 == 0 ? 170 : 12, 10, 0, 20, 0); d.leg(true, 8, 6, 0, 14); ink(m, d); }
            Quat qt = a.q.mul(turn(-130)); V3 t = on.apply(v(3.5, DECK, -36)); m.stand("tank", "t90m", t, qt).ch(4, .6).ch(5, -.06); spruce(m, t.add(qt.rot(v(0, 2.2, 0))), qt.mul(lie(0, 9, 7)), 1.15, s, b * .5); m.stand("bus", "marshrut", on.apply(v(-5, DECK, 8)), a.q.mul(turn(62))); m.stand("mi26", "mi26", on.apply(v(-2, DECK, 42)), a.q.mul(turn(160))).ch(4, 0).ch(7, 1); Act j = m.act("su57", "su57"); j.parked(); j.p = on.apply(v(-3, DECK + 2.0, -52)); j.q = a.q.mul(turn(24)); j.v[SkyScript.ENGINE] = 0;
            V3 sl = on.apply(v(5.2, DECK, -12)); Quat qs = a.q.mul(turn(40)); sledge(m.ink, sl, qs); Doll g = frost(); g.q = qs.mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(78))); g.p = sl.add(qs.rot(v(0, .82, -1.5))); g.arm(true, 10, 70, 0, 0, 0); g.arm(false, 20, 20, 0, 60, 0); ink(m, g); sack(m.ink, sl.add(qs.rot(v(1.7, 0, .6))), qs); m.stand("maus", "maus", on.apply(v(4, DECK, 16)), a.q.mul(turn(200))); }
        if (part == 0) { see(m, by.apply(v(0, .80, 1.52)), by.apply(v(.25 * Math.sin(s), .74, 2.6)), 2 * Math.sin(s * 1.5), f.lens(60, 76)); }
        else if (part == 1) { double t = ease((b - 7) / 4); V3 e = by.apply(v(up ? -.26 : -.20, .70, 1.62)); see(m, e, e.add(qc.rot(v(up ? lerp(.22, .46, t) : lerp(.05, .22, t), lerp(.28, up ? .66 : .74, t), .95))), 9 - 6 * t, f.lens(66, 92)); hand(m, s, .3); }
        else if (part == 2) { double t = ease((b - 15.5) / 8.3); V3 e = mix(by.apply(v(up ? 2.5 : 2.05, up ? 2.05 : 1.92, up ? 6.1 : 3.55)), by.apply(v(up ? -14 : -24, up ? 40 : 27, up ? 46 : 40)), t), to = mix(by.apply(v(up ? .66 : .10, up ? 1.05 : .98, 1.85)), by.apply(v(0, 0, up ? -2 : 4)), t); see(m, e, to, 0, f.lens(lerp(42, 54, t), lerp(60, 72, t))); hand(m, s, .2 * (1 - t) + .04); }
        else { see(m, by.apply(v(up ? 2.55 : 2.7, up ? 1.90 : 1.80, up ? 5.7 : 3.42)), by.apply(v(up ? .66 : .38, up ? 1.02 : 1.08, up ? 1.85 : 1.74)), 0, f.lens(39, 58)); hand(m, s, .2); jolt(m, (b - 34.75) * SkyScript.BEAT, 1.4); }
    }
    /** The lid flies up again, and there he stands with a glass in his hand: who would say no. Everybody dances on the deck; above them there is room to write where all this is. */
    private void encore(double s, double b, Moment m) {
        double w = s + 31 * SkyScript.BEAT; m.hour = 1300; m.flat = SEA.y; m.ground = true; V3 ship = SEA.add(v(7 * w, 0, 0)); Act a = m.stand("ship", "admiral", ship, lie(90, .5 * Math.sin(w * .8), .8 * Math.sin(w * .6))); a.ch(4, 1).ch(7, 7).ch(26, 1); java.util.function.Function<V3, V3> on = x -> ship.add(a.q.rot(x)); Quat qc = a.q.mul(turn(180)); V3 c = on.apply(v(-6.5, DECK, -18)); java.util.function.Function<V3, V3> by = x -> c.add(qc.rot(x)); Quat here = qc.mul(turn(180));
        boolean still = b >= 12; double calm = ease((b - 12.7) / 1.2), ask = ease((b - 13.2) / .8) * (1 - ease((b - 17.6) / .6)), dish = ease((b - 18.3) / .8), look = ease((b - 19.9) / .35), joy = ease((b - 21.6) / .35), idle = b * .9; double d = Math.min(b, 12), glad = joy * hop(Math.max(0, b - 21.7) % 1) * (b < 25.7 ? 1 : 0), bob = still ? 0 : hop(d - Math.floor(d)), lid = 1 - Math.exp(-b * 9) * Math.cos(b * 14); m.stand("taxi", "taxi", c.add(v(0, .05 * bob, 0)), qc.mul(lie(0, 1.6 * bob, 0))).ch(28, Math.min(1.06, lid)).ch(42, -1);
        // the two of them
        Doll r = rip(); double up1 = SkyScript.out(b / .7); jump(r, by.apply(v(-.04, .50, 1.86)), 0, d); r.q = here; r.p = by.apply(v(-.04, .50 + .20 * bob, 1.86)); r.hip = lerp(9, r.hip, up1); r.arm(true, 166 + 8 * sway(d), 20, 0, 14, 0); r.arm(false, still ? 166 : 120 + 40 * sway(d), 26, 0, 30, 0);
        if (still) { r.p = r.p.add(v(0, .16 * glad, 0)); double low = calm * (1 - joy); r.arm(true, lerp(166 + 8 * sway(12), 62, low), lerp(20, 8, low), 0, lerp(14, 50, low), 0); r.arm(false, lerp(166, 16, low), lerp(26, 10, low), 0, lerp(30, 24, low), 0); r.headYaw = (b < 21.6 ? 44 : 44 * (1 - ease((b - 21.6) / .4))) * ease((b - 13.4) / .7); r.headPitch = -14 * look * (1 - joy) + 2 * Math.sin(idle); r.headRoll = 6 * (1 - calm) * sway(12) + 5 * ask; }
        ink(m, r); holds(m, r, true, 1, still ? 8 * sway(12) * (1 - calm) : 8 * sway(d));
        V3 was = null; for (int k = 0; k <= 12; k++) { double t = k / 12.0, an = t * Math.PI * 2.6; V3 g = r.p.add(r.q.rot(v(.33 * Math.cos(an), .78 + .52 * t, .25 * Math.sin(an)))); if (was != null) { m.ink.on(Ink.PLAIN, g, false); m.ink.string(was, g, .022, GREEN); } was = g; m.ink.home(); m.ink.on(Ink.PLAIN, g, true); m.ink.box(g.x - .026, g.y - .026, g.z - .026, g.x + .026, g.y + .026, g.z + .026, BULB[k % 5]); }
        Doll k = mate(); jump(k, by.apply(v(1.62, 0, 2.25)), 0, d + 1); k.q = here; k.p = by.apply(v(1.62, .24 * bob, 2.25)); k.arm(true, 168, 18, 0, 10, 0); k.arm(false, still ? 168 : 110 + 46 * sway(d), 22, 0, 30, 0);
        if (still) { k.p = k.p.add(v(0, .10 * glad, 0)); k.arm(true, lerp(168, 18, calm), lerp(18, 10, calm), 0, lerp(10, 20, calm), 0); double wave = ask * (18 * Math.sin(b * 2.6)); k.arm(false, lerp(lerp(168, 10, calm), 74 + wave, ask), lerp(22, 12, calm) + 16 * ask, 24 * ask, lerp(30, 20, calm) + 22 * ask, 0); k.headPitch = 2 * Math.sin(idle * 1.3) - 8 * dish * (1 - look); k.headRoll = 7 * ask; k.headYaw = 10 * ask; if (dish > 0) { V3 hold = by.apply(v(1.24, lerp(.95, 1.16, dish), 2.25 + .58 * dish)); k.handL = mix(k.p.add(k.q.rot(v(-.36, .85, 0))), hold, dish); } }
        ink(m, k); if (dish > .05) plate(m.ink, k.palmL.add(v(0, .05, 0)), here); bottle(m.ink, k.palmR.add(v(0, -.12, 0)), here);
        // everybody else
        double[][] at = {{-1.75, 2.1}, {3.05, 1.5}, {-3.05, 1.5}, {4.35, 1.1}, {-4.35, 1.1}, {5.7, .7}, {-5.7, .7}, {7.1, .3}, {-7.1, .3}, {8.5, -.1}, {-8.5, -.1}}; for (int i = 0; i < at.length; i++) { V3 p = by.apply(v(at[i][0], 0, at[i][1])); Doll o = still ? jump(man(i), p, 0, 12 + .5) : squat(man(i), p, 0, d + i % 2); V3 rise = o.p.sub(p); o.q = here; o.p = p.add(rise); if (still) { o.p = p; o.hip = 0; o.leg(true, 2, 8, 0, 0); o.leg(false, 2, 8, 0, 0); double low = ease((b - 12.7 - .05 * i) / 1.1) * (1 - ease((b - 21.7 - .04 * i) / .35)); o.p = p.add(v(0, .22 * joy * hop(Math.max(0, b - 21.8 - .04 * i) % 1), 0)); o.arm(true, lerp(168, 5, low), lerp(22, 5, low), 0, lerp(8, 12, low), 0); o.arm(false, lerp(168, 5, low), lerp(22, 5, low), 0, lerp(8, 12, low), 0); double to = at[i][0] < 1.62 ? 1 : -1; o.headYaw = to * (58 * look * (1 - .8 * joy)) + 3 * Math.sin(idle + i); o.headPitch = 2 * Math.sin(idle * 1.2 + i * 2) * low; } ink(m, o); }
        V3 sl = by.apply(v(-5.4, 0, -4.6)); Quat qs = qc.mul(turn(158)); sledge(m.ink, sl, qs); Doll g = frost(); jump(g, sl, 0, d); g.q = here; g.p = sl.add(qs.rot(v(0, 1.08, .9))).add(v(0, .24 * bob + .2 * glad, 0)); if (still) { double low = calm * (1 - joy); g.arm(true, lerp(168, 20, low), lerp(18, 8, low), 0, lerp(14, 30, low), 0); g.arm(false, lerp(168, 20, low), lerp(18, 8, low), 0, lerp(14, 30, low), 0); g.headYaw = 50 * look * (1 - joy); } ink(m, g);
        Quat qt = qc.mul(turn(196)).mul(lie(0, 2.6 * Math.sin(Math.PI * 2 * d), 0)); V3 t = by.apply(v(6.2, .10 * bob, -6.5)); m.stand("tank", "t90m", t, qt).ch(4, still ? 0 : .5 * sway(d)).ch(5, .12 + .1 * bob); spruce(m, t.add(qt.rot(v(0, 2.2, 0))), qt.mul(lie(0, 6 * sway(d), 0)), 1.15, w, b);
        m.stand("bus", "marshrut", on.apply(v(-5, DECK, 8)), a.q.mul(turn(62))); m.stand("mi26", "mi26", on.apply(v(-2, DECK, 42)), a.q.mul(turn(160))).ch(4, 1).ch(5, 1).ch(7, 1); Act j = m.act("su57", "su57"); j.parked(); j.p = on.apply(v(-3, DECK + 2.0, -52)); j.q = a.q.mul(turn(24)); j.v[SkyScript.ENGINE] = 0;
        double z = ease(b / 15), near = ease((b - 13.6) / 5.2); V3 eye = by.apply(v(lerp(-.8, up ? -1.2 : -3.0, z), lerp(1.35, up ? 2.6 : 2.3, z), lerp(up ? 9.0 : 7.6, up ? 13.5 : 11.5, z))), to = by.apply(v(.2, lerp(up ? 3.1 : 2.45, up ? 4.5 : 3.5, z), 0));          // back from them while they dance, and close again to hear what is said
        see(m, mix(eye, by.apply(v(up ? .78 : .95, up ? 1.95 : 1.75, up ? 6.9 : 5.9)), near), mix(to, by.apply(v(up ? .80 : .86, up ? 1.98 : 2.32, 1.6)), near), 1.5 * sway(b / 4) * (1 - near), f.lens(52, 62)); hand(m, w, .15); if (!still) jolt(m, (b - Math.floor(b)) * SkyScript.BEAT, .22); else jolt(m, (b - 12) * SkyScript.BEAT, .9);
    }
}
