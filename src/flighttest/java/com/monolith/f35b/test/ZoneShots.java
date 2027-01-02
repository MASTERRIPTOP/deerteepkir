package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.test.SkyScript.Act;
import com.monolith.f35b.test.SkyScript.Moment;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.test.MonoShots.blast;
import static com.monolith.f35b.test.MonoShots.dust;
import static com.monolith.f35b.test.MonoShots.lamps;
import static com.monolith.f35b.test.MonoShots.land;
import static com.monolith.f35b.test.MonoShots.shade;
import static com.monolith.f35b.test.SkyScript.cl;
import static com.monolith.f35b.test.SkyScript.ease;
import static com.monolith.f35b.test.SkyScript.hand;
import static com.monolith.f35b.test.SkyScript.jolt;
import static com.monolith.f35b.test.SkyScript.lerp;
import static com.monolith.f35b.test.SkyScript.lie;
import static com.monolith.f35b.test.SkyScript.mix;
import static com.monolith.f35b.test.SkyScript.odd;
import static com.monolith.f35b.test.SkyScript.see;
import static com.monolith.f35b.test.SkyScript.v;

/** "The fourth block": a man alone at night before a dead station, a voice in his radio, the stone in the hall of the reactor; he lays his hand on it, and everything that was dead here gets up. Two songs: a quiet one under what he says, for 25.6 seconds, then 143 beats a minute. */
final class ZoneShots {
    private final SkyScript f; private final boolean up;
    ZoneShots(SkyScript f) { this.f = f; up = f.up; }
    static final double BPM = 143.0; private static final double B = 60 / BPM;
    static final int RED = 0xFF2412, CORE = 0xFFC08A, LAMP = 0xFFF0D0, COLD = 0xB4CDFF, FIRE = 0xFF8A3C, WHITE = 0xFFFFFF;
    /** A place by the road, and one in the hall. */
    static V3 c(double x, double up, double z) { return ZoneSet.C.add(v(x, up, z)); }
    static V3 h(double x, double up, double z) { return ZoneSet.HALL.add(v(x, up, z)); }
    private static Quat turn(double heading) { return lie(heading, 0, 0); }

    // ================================================================== the light
    private void plain(Moment m) { m.ground = false; m.clouds = false; m.flat = ZoneSet.C.y; }
    /** Rain in the night, a little light low in the north, as if something glowed behind the station. */
    private void night(Moment m) { plain(m); m.hour = 13650; m.rain = 1; m.fogFrom = 60; m.fogTo = 1100; m.fogRgb = 0x2C3A40; m.fogSky = .35; for (int i = 0; i < 9; i++) m.glow(c(-130 + 34 * i, 10 + 9 * (i % 3), -262), 105, i % 3 == 1 ? 0x9FC4B4 : 0x7FA0A8, .34); }
    /** The sky has caught fire. */
    private void storm(Moment m, double s) { plain(m); m.hour = 12780; m.fogFrom = 26; m.fogTo = 520; m.fogRgb = 0x8A2A14; m.fogSky = .62; for (int i = 0; i < 9; i++) { double a = i * .7 + .05 * s, r = 300 + 40 * odd(i, 1); m.glow(c(Math.cos(a) * r, 110 + 60 * odd(i, 2), -60 + Math.sin(a) * r), 120, i % 2 == 0 ? 0xFF3A18 : 0xFF6A2A, .10 + .05 * Math.sin(s * 3 + i * 2)); } }
    private void dawn(Moment m) { plain(m); m.hour = 23250; m.fogFrom = 8; m.fogTo = 250; m.fogRgb = 0x9DA3A4; m.fogSky = .75; }
    /** The lamps on the cage of the stack: red, slowly. */
    private static void beacons(Moment m, double s, double k) { double on = k * (.35 + .65 * Math.pow(.5 + .5 * Math.sin(s * 3.4), 2)); for (int y = 36; y <= 96; y += 15) { double a = Math.round(10 - (y - 36) * .055); for (int i = -1; i <= 1; i += 2) { V3 q = c(46 + i * a + .5, y - .5, -128 + a + .9), d = m.eye.sub(q); m.glow(q, .5 + .006 * d.len(), 0xFF2A18, 1.1 * on); m.glow(q, 2.4 + .03 * d.len(), 0xFF2A18, .35 * on); } } }
    /** A bolt out of the clouds: e seconds ago. */
    private static void bolt(Moment m, V3 top, V3 foot, double e, int seed, int rgb) {
        if (e != 1e9) return;                                          // threads so far off are dark under this shader: the bolts are drawn over the finished picture, at the places named here
        double k = e < .05 ? 1 : e < .11 ? .25 : e < .17 ? 1 : Math.exp(-(e - .17) * 14); Ink i = m.ink; i.home(); i.on(Ink.PLAIN, mix(top, foot, .5), true); int n = 22; boolean burns = k > .4; V3 p = top; V3[] way = new V3[n + 1]; way[0] = top;
        for (int j = 1; j <= n; j++) { double t = j / (double) n, w = top.sub(foot).len() * .045 * Math.sin(Math.PI * Math.min(1, t * 1.1)); way[j] = mix(top, foot, t).add(v((odd(seed, j) - .5) * 2 * w, (odd(seed, j + 40) - .5) * w, (odd(seed, j + 80) - .5) * 2 * w)); }
        double far = m.eye.sub(foot).len(); for (int j = 0; j < n; j++) { if (burns) strand(i, way[j], way[j + 1], .0035 * far * (1 - .4 * j / n), shade(mixed(rgb), 1), m.eye); m.glow(way[j], .030 * far, rgb, .30 * k); if (burns && odd(seed, j + 120) > .66) { V3 q = way[j], d = way[j + 1].sub(way[j]); for (int u = 0; u < 4; u++) { V3 z = q.add(d.mul(.7)).add(v((odd(seed * 7 + j, u) - .5) * d.len() * 1.6, 0, (odd(seed * 7 + j, u + 9) - .5) * d.len() * 1.6)); strand(i, q, z, .0016 * far, shade(rgb, 1), m.eye); q = z; } } }
        m.glow(top, .5 * far, rgb, .30 * k); m.glow(foot, .10 * far, rgb, .6 * k);
    }
    private static int mixed(int rgb) { int r = (rgb >> 16 & 255) + 255 >> 1, g = (rgb >> 8 & 255) + 255 >> 1, b = (rgb & 255) + 255 >> 1; return r << 16 | g << 8 | b; }
    /** A flat thread that turns its broad side to the eye. */
    private static void strand(Ink i, V3 a, V3 b, double w, int rgb, V3 eye) { V3 n = b.sub(a).cross(eye.sub(a)); if (n.len() < 1e-6) return; n = n.norm().mul(w); i.quad(a.add(n), b.add(n), b.sub(n), a.sub(n), eye.sub(a).norm(), rgb); }

    // ================================================================== the stone in the hall
    private static final int ROWS = (int) ZoneSet.STONE; private static final List<double[][]> VEINS = new ArrayList<>();
    private static double plane(int row) { return Math.floor(ZoneSet.half(row) - .5) + 1; }
    static {
        for (int side = 0; side < 4; side++) for (int n = 0; n < 4; n++) {
            double[] x = new double[ROWS + 1], w = new double[ROWS + 1]; double at = (n - 1.5) * 1.25 + (odd(side, n) - .5) * .5, go = 0; int from = n % 2 == 0 ? 0 : 3 + (int) (7 * odd(side * 7, n)), to = ROWS - 4 - (int) (8 * odd(side + 3, n * 3));
            for (int y = 0; y <= ROWS; y++) { int j = side * 1000 + n * 100 + y; go = go * .6 + (odd(j, 1) - .5) * .62 - at * .03; at += go; double most = plane(Math.min(ROWS - 1, y)) * .62 - .25; at = Math.max(-most, Math.min(most, at)); x[y] = at; w[y] = y < from || y > to ? 0 : .075 + .075 * odd(j, 4); }
            VEINS.add(new double[][]{{side}, x, w});
        }
    }
    /** A place on one of its four sides: to the right as one looks at it, up, out. */
    private static V3 wall(int side, double x, double up, double out) { return switch (side) { case 0 -> h(x, 1 + up, out); case 1 -> h(out, 1 + up, -x); case 2 -> h(-x, 1 + up, -out); default -> h(-out, 1 + up, x); }; }
    private static V3 away(int side) { return switch (side) { case 0 -> v(0, 0, 1); case 1 -> v(1, 0, 0); case 2 -> v(0, 0, -1); default -> v(-1, 0, 0); }; }
    /** k: how high its veins burn, none at nought, all of them at one. */
    static void stone(Moment m, double k, double pulse, double time) {
        if (k <= 0) return; Ink i = m.ink; double high = k * (ROWS + 4); i.home(); i.on(Ink.PLAIN, h(0, 9, 6), true);
        for (double[][] q : VEINS) { int side = (int) q[0][0]; V3 o = away(side); for (int r = 0; r < ROWS; r++) {
            double w0 = q[2][r], w1 = q[2][r + 1]; if (w0 <= 0 || w1 <= 0 || r > high) continue; double d = plane(r) + .03, close = wall(side, q[1][r], r + .5, d).sub(m.eye).len(); if (close < 3.2) continue; double front = cl(1 - (high - r) / 4), g = .8 + .45 * pulse * Math.exp(-Math.pow((r - time * 17 % (ROWS + 10)) / 4, 2)) + .3 * pulse + .15 * Math.sin(time * 3 + r * .5);
            i.quad(wall(side, q[1][r] - w0, r, d), wall(side, q[1][r] + w0, r, d), wall(side, q[1][r + 1] + w1, r + 1, d), wall(side, q[1][r + 1] - w1, r + 1, d), o, shade(RED, g)); i.quad(wall(side, q[1][r] - w0 * .34, r, d + .008), wall(side, q[1][r] + w0 * .34, r, d + .008), wall(side, q[1][r + 1] + w1 * .34, r + 1, d + .008), wall(side, q[1][r + 1] - w1 * .34, r + 1, d + .008), o, shade(CORE, g * (.7 + .6 * front)));
            if (r % 2 == 0) { V3 p = wall(side, q[1][r], r + .5, d + .15); if (p.sub(m.eye).dot(o) < 0) m.glow(p, .55, RED, .34 * g); }
        } }
        for (int s = 0; s < 4; s++) { m.glow(h(0, 1 + Math.min(high, ROWS) * .5, 0).add(away(s).mul(5)), 6.5, RED, .16 * cl(k * 2) * (.8 + .5 * pulse)); for (int y = 3; y < 24; y += 7) if (y < high) m.light(wall(s, 0, y, plane(y) + 1.5), 13); }
    }
    /** From the palm it runs into the stone. */
    private static void spread(Moment m, V3 o, double k) {
        if (k <= 0) return; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o.add(v(0, 0, 1)), true); for (int n = 0; n < 12; n++) { double a = n * 2 * Math.PI / 12 + .5 * odd(n, 1), x = Math.cos(a) * .08, y = Math.sin(a) * .08; int S = 16; for (int j = 0; j < S * k; j++) { double b = a + (odd(n, j + 20) - .5) * 1.7, l = .09 + .09 * odd(n, j + 5), X = x + Math.cos(b) * l, Y = y + Math.sin(b) * l, w = .016 * (1 - j / (S + 4.0)), nx = -Math.sin(b) * w, ny = Math.cos(b) * w, g = 1.1 * cl(1.5 - (S * k - j) / 22);
            for (int q = 0; q < 2; q++) { double e = q == 0 ? 1 : .4; i.quad(o.add(v(x + nx * e, y + ny * e, .004 * q)), o.add(v(X + nx * e, Y + ny * e, .004 * q)), o.add(v(X - nx * e, Y - ny * e, .004 * q)), o.add(v(x - nx * e, y - ny * e, .004 * q)), v(0, 0, 1), shade(q == 0 ? RED : CORE, g)); } x = X; y = Y; a = b * .6 + a * .4; } }
    }
    /** Small flames over the candles, and the light they lay about them. */
    private static void candles(Moment m, double s, double k) { for (int n = 0; n < 64; n++) { double a = odd(n, 1) * 2 * Math.PI, r = n < 22 ? 6.3 + 1.2 * odd(n, 2) : 15.6 + 1.1 * odd(n, 2); double x = Math.cos(a) * r, z = Math.sin(a) * r; if (Math.abs(x) < 2.4 && z > 0) continue; double w = k * (.8 + .2 * Math.sin(s * 11 + n * 2.3)); m.glow(h(x, (r < 15 ? 1 : 0) + .62, z), .95, 0xFF9A48, .30 * w); } }
    /** Light low over the two rings of them, out of nowhere. */
    private static void crowdlight(Moment m) { for (int n = 0; n < 20; n++) { double a = (n + .5) * 2 * Math.PI / 20 + Math.PI / 2; V3 q = h(Math.cos(a) * 21, 3.4, Math.sin(a) * 21); m.light(v(Math.floor(q.x) + .5, q.y, Math.floor(q.z) + .5), 11); } }
    /** What falls through the hole in the roof: a shaft of pale light with dust in it. */
    private static void shaft(Moment m, double s, double k, int rgb) { for (int j = 0; j < 80; j++) { double t = j / 79.0; m.glow(mix(h(7, 46, -9), h(1.5, 1, 2), t), 3.6 + 1.8 * t, rgb, .017 * k * (1 - .35 * t)); } for (int j = 0; j < 46; j++) { double t = (odd(j, 1) + s * (.012 + .02 * odd(j, 4))) % 1; V3 q = mix(h(7, 46, -9), h(1.5, 1, 2), t).add(v(Math.sin(s * .5 + j) * 2.6 + (odd(j, 2) - .5) * 4, 0, Math.cos(s * .4 + j) * 2.2 + (odd(j, 3) - .5) * 4)); m.glow(q, .05, rgb, .55 * k); } }

    // ================================================================== people
    private static Doll rip() { return FeastShots.rip(); }
    private static Doll run(Doll d, V3 at, double heading, double n) {
        double p = Math.sin(Math.PI * n), c = Math.cos(Math.PI * n); d.at(at.add(v(0, .07 * Math.abs(c), 0)), heading); d.leg(true, 12 + 52 * p, 2, 0, 18 + 74 * Math.max(0, c)); d.leg(false, 12 - 52 * p, 2, 0, 18 + 74 * Math.max(0, -c)); d.arm(true, 4 - 54 * p, 8, 6, 82, 0); d.arm(false, 4 + 54 * p, 8, 6, 82, 0); d.hip = .2 + 1.0 * Math.abs(p); d.lean = 14; d.twist = -11 * p; d.headPitch = 9; return d;
    }
    private static Doll man() { Doll d = new Doll("film/zealot"); d.eyes = "film/zealot_eyes"; return d; }
    /** They kneel in two rings about the stone; risen: none at nought, all on their feet at one. */
    private static void faithful(Moment m, double s, double risen, double lit, double near) {
        int id = 0; for (int r = 0; r < 2; r++) { int n = r == 0 ? 18 : 25; double R = r == 0 ? 18.6 : 23.4; for (int i = 0; i < n; i++, id++) {
            double a = (i + .5 * r) * 2 * Math.PI / n + Math.PI / 2 + Math.PI / n; V3 p = h(Math.cos(a) * R, 0, Math.sin(a) * R); if (Math.abs(p.x - ZoneSet.HALL.x) < 2.6 && p.z > ZoneSet.HALL.z || p.sub(m.eye).len() < near) continue;
            Doll d = man(); double k = ease(cl(risen * 1.5 - .5 * odd(id, 3))), q = 1 - k; d.at(p, Math.toDegrees(Math.atan2(-Math.cos(a), Math.sin(a)))); d.hip = 5.3 * q; d.leg(true, 78 * q, 4, 0, 84 * q); d.leg(false, -6 * q, 4, 0, 88 * q); d.headPitch = -30 * q + 3 * k; d.lean = 15 * q; d.arm(true, 34 * q + 6 * k, 8 - 10 * q, 20 * q, 64 * q + 14 * k, 0); d.arm(false, 34 * q + 6 * k, 8 - 10 * q, 20 * q, 64 * q + 14 * k, 0); if (lit <= 0) d.eyes = null; d.draw(m.ink);
            if (lit > 0) { V3 e = m.eye.sub(d.face).norm().mul(.05); if (e.norm().dot(d.gaze.rot(v(0, 0, -1))) > .15) for (int w = -1; w <= 1; w += 2) { V3 o = d.face.add(d.gaze.rot(v(.117 * w, .004, 0))).add(e); m.glow(o, .05, RED, 1.0 * lit); m.glow(o, .24, RED, .5 * lit); } }
        } }
    }
    private static void eyes(Moment m, Doll d, double k) { if (k <= 0) return; V3 e = m.eye.sub(d.face).norm().mul(.06); double ahead = e.norm().dot(d.gaze.rot(v(0, 0, -1))); if (ahead < .1) return; k *= cl(ahead * 2.2); for (int s = -1; s <= 1; s += 2) { V3 o = d.face.add(d.gaze.rot(v(.088 * s, .004, 0))).add(e); m.glow(o, .050, 0xFF1830, 1.1 * k); m.glow(o, .20, 0xFF1830, .42 * k); } }
    /** A lamp in his left hand: a patch of light on the ground before him. */
    private static void torch(Moment m, Doll d, double k) { V3 o = d.palmL == null ? d.p.add(v(0, 1, 0)) : d.palmL, w = d.q.rot(v(.10, -.16, -1)).norm(); m.glow(o.add(w.mul(.2)), .10, LAMP, 1.1 * k); for (int j = 1; j < 9; j++) m.glow(o.add(w.mul(.7 * j)), .22 + .16 * j, LAMP, .11 * k * (1 - j / 10.0)); for (int j = 2; j < 7; j++) { V3 q = o.add(w.mul(1.4 * j)); m.light(v(q.x, Math.max(ZoneSet.C.y + .6, q.y), q.z), 13 - j); } }
    /** The lamps along the road: on: how many pairs of them burn, counted from the station down to us. */
    private static void posts(Moment m, double on, double s) {
        int k = 0; for (int z = -80; z <= 140; z += 22, k++) for (int q = -1; q <= 1; q += 2) { int a = (z + 22 * q) / 22; double e = on - k; if (e < 0 || Math.abs(z - 58) < 6 || FeastSet.h(a, q, 97) > .86 || q > 0 && z == 96 || FeastSet.h(a, q + 3, 97) > .84) continue;
            double w = e < .25 ? 1.3 : e < .45 ? .2 : e < .7 ? 1 : .88 + .12 * Math.sin(s * 23 + z + q * 5) * Math.sin(s * 7 + z); V3 o = c(6 * q + .5, 9.0, z + .5); double d = o.sub(m.eye).len(); m.glow(o, .75 + .012 * d, LAMP, 1.9 * w); m.glow(o, 3.4 + .04 * d, LAMP, .80 * w); for (int j = 1; j < 9; j++) m.glow(o.add(v(-.1 * q * j, -1.02 * j, 0)), .9 + .30 * j, LAMP, .15 * w * (1 - j / 11.0)); if (w > .5) { m.light(c(6 * q + .5, 9.5, z + .5), 100); m.light(c(5 * q + .5, 1.5, z + .5), 15); m.light(c(6 * q + .5, 7.5, z + .5), 15); } }
    }
    /** And the station itself: rows of windows that come alight from below. on: how many rows. */
    private static void windows(Moment m, double on) { int[][] row = {{5, -83}, {13, -88}, {21, -93}, {30, -98}}; for (int r = 0; r < 4; r++) for (int x = -28; x <= 28; x += 4) if (on - r > odd(r, x + 40) * .9 && odd(r, x + 90) > .22) { V3 o = c(x + .5, row[r][0] + .5, row[r][1] + .5); m.light(o, 100); double d = o.sub(m.eye).len(); m.glow(o, 1.0 + .004 * d, 0xFF7A4A, .6); m.glow(o, 4 + .012 * d, RED, .18); } }
    /** What he speaks into. */
    private static void radio(Moment m, Doll d, double on) { Ink i = m.ink; V3 o = d.palmR; i.home(); i.on(Ink.PLAIN, o, false); i.push(); i.move(o).turn(d.gripR); i.box(-.045, -.10, -.03, .045, .11, .03, 0x23282B); i.box(-.032, .02, -.034, .032, .075, -.03, 0x3A4A3E); i.box(.018, .11, -.008, .034, .36, .008, 0x15181A); i.pop(); i.on(Ink.PLAIN, o, true); i.push(); i.move(o).turn(d.gripR); i.box(-.030, .088, -.036, -.014, .102, -.031, shade(0x40FF60, .4 + .9 * on)); i.pop(); m.glow(i.out(v(0, 0, 0)), .01, 0x40FF60, 0); m.glow(o.add(v(0, .1, 0)), .16, 0x40FF60, .35 * on); }

    // ================================================================== what hangs in the air
    /** The old machine on its arm of iron; gone: how far it has torn itself away. */
    private static final V3 PERCH = ZoneSet.C.add(v(48.9, 16.0, 91.5)); private static final Quat LEAN = lie(292, 21, 14);
    private static Act perched(Moment m) { Act a = m.act("dead", "su25"); a.p = PERCH; a.q = LEAN; a.v[SkyScript.ENGINE] = 0; a.v[SkyScript.N1] = 0; a.v[SkyScript.FAN] = 0; return a; }
    private static void lights(Moment m, Act a, double s, double k) { double far = a.p.sub(m.eye).len(), w = (.10 + .0045 * far) * 1.0; m.glow(a.at(-7.1, .1, -1.2), w, 0xFF3020, 1.1 * k); m.glow(a.at(-7.1, .1, -1.2), w * 5, 0xFF3020, .35 * k); m.glow(a.at(7.1, .1, -1.2), w, 0x30FF70, 1.1 * k); m.glow(a.at(7.1, .1, -1.2), w * 5, 0x30FF70, .30 * k); double b = Math.pow(Math.max(0, Math.sin(s * 5.2)), 6); m.glow(a.at(0, 3.4, -7.0), w * 1.3, WHITE, 1.2 * b * k); m.glow(a.at(0, 3.4, -7.0), w * 9, COLD, .4 * b * k); }
    /** The pillar that stands out of the roof into the sky. k: how strong it is. */
    private static void pillar(Moment m, double s, double k) {
        if (k <= 0) return; V3 o = ZoneSet.HOLE; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o.add(v(0, 40, 0)), true); double w = (1.5 + .35 * Math.sin(s * 31)) * k; for (int q = 0; q < 2; q++) strand(i, o, o.add(v(0, 620, 0)), q == 0 ? w : w * .45, q == 0 ? shade(0xFF5030, k) : shade(0xFFE8D0, k), m.eye.add(v(0, q * .001, 0)));
        for (int j = 0; j < 30; j++) { double y = 4 + 13 * j; m.glow(o.add(v(0, y, 0)), 7 + .06 * y, RED, .20 * k * (.85 + .3 * Math.sin(s * 17 + j))); } m.glow(o, 14, 0xFFB080, .50 * k); m.glow(o, 40, RED, .22 * k);
for (int j = 0; j < 9; j++) m.glow(o.add(v(0, 330 + 24 * j, 0)), 120 + 30 * j, 0xFF5A30, .10 * k);
    }
    /** A half round of pressed air about a place: only its rim is to be seen. */
    private static void dome(Moment m, V3 o, double R, double k, int rgb) {
        V3 d = m.eye.sub(o); double L = d.len(); if (k <= 0 || L <= R * 1.02) return; V3 n = d.mul(1 / L); double a = R * R / L, r = Math.sqrt(Math.max(0, R * R - a * a)); V3 mid = o.add(n.mul(a)), x = n.cross(v(0, 1, 0)).norm(), y = x.cross(n).norm(); int N = 340;
        for (int j = 0; j < N; j++) { double t = 2 * Math.PI * j / N; V3 p = mid.add(x.mul(Math.cos(t) * r)).add(y.mul(Math.sin(t) * r)); if (p.y < ZoneSet.C.y) continue; m.glow(p, R * .060, rgb, .085 * k); m.glow(p, R * .020, WHITE, .17 * k); }
        for (int j = 0; j < 90; j++) { double t = 2 * Math.PI * j / 90; V3 p = v(o.x + Math.cos(t) * R, ZoneSet.C.y + 2 + R * .012, o.z + Math.sin(t) * R); m.puff(p, 3 + R * .05, .30 * k); }
    }
    /** The ball of fire over the land, its stalk, and what runs out along the ground. e: seconds since. */
    private static void mushroom(Moment m, V3 o, double e, double k) {
        if (e < 0) return; double g = Math.exp(-e * .75), R = 50 * (1 - Math.exp(-e * 2.4)) + 7.5 * e, H = 38 + 30 * e; V3 q = o.add(v(0, H, 0)); m.glow(q, R * 2.1, 0xFFF0D8, 1.5 * k * Math.exp(-e * 2.6)); m.glow(q, R * 5, 0xFF9A50, .55 * k * (.35 + .65 * g));
        for (int j = 0; j < 260; j++) { double a = odd(j, 1) * 2 * Math.PI + .25 * e, b = odd(j, 2) * 2 * Math.PI - 1.4 * e, rr = R * (.56 + .46 * Math.cos(b)), y = R * .44 * Math.sin(b) * (1 - .25 * Math.cos(b)); V3 w = q.add(v(Math.cos(a) * rr, y, Math.sin(a) * rr)); double hot = .25 + .75 * g + .30 * Math.sin(b + 2.2) - .35 * odd(j, 3); hot(m, w, R * (.20 + .13 * odd(j, 4)), hot); }
        for (int j = 0; j < 120; j++) { double t = odd(j, 5), a = odd(j, 6) * 2 * Math.PI + 1.2 * t, r = (8 + 20 * Math.pow(1 - t, 2.4) + 5 * Math.pow(t, 3)) * (.35 + .65 * odd(j, 7)) * cl(e * 1.6); hot(m, o.add(v(Math.cos(a) * r, H * t, Math.sin(a) * r)), 7 + 7 * (1 - t) + 3 * odd(j, 12), .05 + .8 * g + .35 * t - .4 * odd(j, 13)); }
        for (int j = 0; j < 130; j++) { double a = odd(j, 8) * 2 * Math.PI, r = (26 + 150 * odd(j, 9)) * (1 - Math.exp(-e * 1.4)); m.smoke(o.add(v(Math.cos(a) * r, 3 + 10 * odd(j, 10), Math.sin(a) * r)), 9 + 10 * odd(j, 11), .85 * k * cl(e * 1.5), odd(j, 14) > .5 ? 0x5A2C20 : 0x2E1510); }
    }
    /** A cloud of it: white, yellow, orange, and what has burnt out is soot. */
    private static void hot(Moment m, V3 p, double r, double k) { if (k > .78) m.blaze(p, r, .95, 0xFFF2CC); else if (k > .58) m.blaze(p, r, .95, 0xFFC468); else if (k > .38) m.blaze(p, r, .95, 0xFF7E2E); else if (k > .20) m.blaze(p, r, .95, 0xB83A14); else m.smoke(p, r, .95, k > 0 ? 0x6A2A1C : 0x38180F); }
    /** Smoke that lies over the ground. */
    private static void mist(Moment m, double x, double z, double wide, int n, double thick, double s, int seed) { for (int j = 0; j < n; j++) m.smoke(c(x + (odd(seed, j) - .5) * wide + 1.3 * s, .7 + 1.6 * odd(seed, j + 50), z + (odd(seed, j + 100) - .5) * wide), 3.2 + 4.2 * odd(seed, j + 150), 3.2 * thick * (.6 + .6 * odd(seed, j + 200)), m.hour == 23250 ? 0xC8C8C6 : 0x9FB2BC); }
    /** Sparks that the wind carries. */
    private static void embers(Moment m, V3 o, double wide, int n, double s, double k) { for (int j = 0; j < n; j++) { double t = (odd(j, 31) + s * (.10 + .16 * odd(j, 32))) % 1; V3 q = o.add(v((odd(j, 33) - .5) * wide + 3.5 * Math.sin(s * 1.3 + j), 9 * t - .5, (odd(j, 34) - .5) * wide + 2 * Math.cos(s * 1.1 + j))); m.glow(q, .035 + .05 * odd(j, 35), j % 3 == 0 ? 0xFFC070 : 0xFF6A28, 1.1 * k * (1 - t)); } }

    /** Much of it has to know where the eye is, and that stands only at its end: so every moment is told twice, and the second time it knows. */
    private void take(String name, double beats, String set, SkyScript.Shot shot) { f.take(name, beats, set, (s, b, m) -> { Moment first = new Moment(); shot.at(s, b, first); m.eye = first.eye; m.look = first.look; m.fov = first.fov; shot.at(s, b, m); }); }
    // ================================================================== the film
    void write() {
        // ------------------------------------------------ one man, one road
        take("road", 2.55 / B, "zone", (s, b, m) -> {
            night(m); double t = s / 2.55; see(m, c(up ? lerp(1.5, 1.2, t) : lerp(2.3, 1.9, t), lerp(.42, .62, t), lerp(131.5, 129.6, t)), c(up ? .6 : .2, up ? 17 : 11.5, 20), 0, f.lens(54, 76)); hand(m, s, .16);
            Doll d = MonoShots.walk(rip(), c(up ? .5 : .2, 0, 126.4 - 1.35 * s), 0, s * 1.75, .9); d.arm(false, 24, 6, 0, 22, 0); d.draw(m.ink); torch(m, d, .9); beacons(m, s, 1); Act w = m.stand("old", "brdm2", c(-10.2, .1, 108), lie(152, 2, 9)); w.ch(4, 1.2); m.stand("bus", "baton", c(9.6, .05, 99), lie(196, -2, -6));
            mist(m, 0, 84, 60, 26, .11, s, 3); bolt(m, c(-96, 190, -190), c(-80, 30, -210), s - .95, 5, COLD);
        });
        // ------------------------------------------------ one that will not fly again, and one that does
        take("plane", 3.05 / B, "zone", (s, b, m) -> {
            night(m); double t = s / 3.05; see(m, c(lerp(31.6, 32.4, t), lerp(.9, 1.05, t), 113), c(up ? 45.5 : 48.5, up ? 16.6 : 14.6, 88), -2, f.lens(47, 66)); hand(m, s, .10); Act a = perched(m);
            Act l = m.act("live", "su25"); l.p = c(lerp(up ? 27 : 19, up ? 68 : 80, t), up ? 27.5 : 24.6, up ? 72 : 74).add(v(0, .25 * Math.sin(s * 1.2), 0)); l.q = lie(91, 2.5, -3 + 2 * Math.sin(s * .8)); l.v[SkyScript.N1] = .7; lights(m, l, s, 1); for (int k = -1; k <= 1; k += 2) m.glow(l.at(k * .95, -.1, -5.2), .8, 0xFFB070, .30);
            m.glow(c(70, 30, 10), 90, 0x8FB0B4, .20); mist(m, 48, 84, 46, 22, .10, s, 5); bolt(m, c(96, 150, -60), c(88, 26, -40), s - .02, 9, COLD); bolt(m, c(10, 170, -60), c(18, 26, -40), s - 2.0, 12, COLD);
        });
        // ------------------------------------------------ how far he still has to go
        take("way", 1.89 / B, "zone", (s, b, m) -> {
            night(m); double t = s / 1.89; see(m, c(lerp(-13, -11.5, t), lerp(25, 21.5, t), lerp(151, 143, t)), c(up ? 3 : 8, up ? 20 : 9, -40), 1, f.lens(50, 72)); hand(m, s, .12); Doll d = MonoShots.walk(rip(), c(.2, 0, 104 - 1.35 * s), 0, s * 1.75, .9); d.draw(m.ink); torch(m, d, 1.5); beacons(m, s, 1); perched(m);
            mist(m, 0, 60, 90, 34, .13, s, 3); bolt(m, c(78, 230, -230), c(70, 30, -190), s - .55, 15, COLD); bolt(m, c(-120, 210, -260), c(-128, 40, -240), s - .80, 17, COLD);
        });
        // ------------------------------------------------ is there anybody alive?
        take("radio", 3.26 / B, "zone", (s, b, m) -> {
            night(m); double t = s / 3.26; Doll d = rip(); d.at(c(0, 0, 84), 352); double k = ease(cl((s + .25) / .55)), say = Math.sin(s * 13) * Math.sin(s * 4.1); d.handR = d.p.add(d.q.rot(mix(v(.34, .86, -.18), v(.09, 1.43, -.30), k))); d.headYaw = 16 - 7 * ease(cl((s - 1.4) / .7)); d.headPitch = -5 + 1.6 * say + 4 * ease(cl((s - 1.35) / .4)); d.arm(false, 6, 5, 0, 12, 0); d.draw(m.ink); radio(m, d, 1);
            see(m, c(lerp(-1.34, -1.02, t), lerp(1.50, 1.54, t), lerp(82.8, 83.1, t)), d.face.add(v(.02, up ? -.07 : -.02, 0)), 2, f.lens(40, 58)); hand(m, s, .10); eyes(m, d, .8); perched(m); mist(m, 26, 90, 40, 12, .09, s, 7); m.glow(c(60, 22, 60), 60, 0x8FB0B4, .20);
        });
        // ------------------------------------------------ nobody; and then the lamps come on, which have been dark for forty years
        take("call", 5.45 / B, "zone", (s, b, m) -> {
            night(m); double far = ease(cl((s - 2.3) / 3.1)), wake = s - 2.72; Doll d = rip(); d.at(c(0, 0, 84), 0); double k = 1 - ease(cl((s - 2.3) / .5)); d.handR = d.p.add(d.q.rot(mix(v(.36, .84, -.20), v(.09, 1.43, -.30), k))); d.headYaw = -6 * k; d.headPitch = -3 - 5 * ease(cl((wake - .3) / .8)); d.arm(false, 6, 5, 0, 12, 0); d.draw(m.ink); radio(m, d, wake > .55 && wake < 2.5 ? .5 + .5 * Math.sin(s * 40) : wake < -.35 ? 1 : 0);
            see(m, c(lerp(.95, 1.5, far), lerp(1.78, 3.5, far), lerp(86.0, 89.6, far)), c(lerp(1.5, 2.5, far), up ? 11 : 6.4, 20), 0, f.lens(lerp(44, 50, far), lerp(64, 72, far))); hand(m, s, .12); posts(m, wake / .30, s); windows(m, (wake - .9) / .35); beacons(m, s, 1); double in = ease(cl((wake - 1.3) / 1.2)); m.glow(ZoneSet.HOLE, 26, RED, .55 * in * (.85 + .15 * Math.sin(s * 7))); m.glow(ZoneSet.HOLE.add(v(0, 10, 0)), 60, RED, .20 * in);
            mist(m, 0, 40, 60, 26, .11, s, 3); bolt(m, c(-70, 210, -230), c(-78, 30, -200), s - 1.62, 27, COLD);
        });
        take("who", 1.10 / B, "zone", (s, b, m) -> {
            night(m); double t = s / 1.10; Doll d = rip(); d.at(c(0, 0, 84), 0); d.handR = d.p.add(d.q.rot(v(.36, .84, -.20))); d.headPitch = -6 - 3 * ease(t); d.headYaw = 5 - 9 * ease(cl((s - .2) / .5)); d.arm(false, 6, 5, 0, 12, 0); d.draw(m.ink); see(m, c(lerp(.50, .42, t), lerp(1.44, 1.47, t), lerp(82.55, 82.75, t)), d.face.add(v(0, up ? -.03 : .03, 0)), -2, f.lens(38, 56)); hand(m, s, .12); eyes(m, d, .9 + .5 * cl((s - .15) * 5)); posts(m, 20, s); mist(m, 0, 100, 30, 12, .10, s, 7); m.glow(c(0, 9, 74), 6, LAMP, .16);
        });
        // ------------------------------------------------ who: a hall under the block, and nobody there knows him
        take("stone", 3.6 / B, "hall", (s, b, m) -> {
            inside(m); double t = ease(s / 3.6), up_ = Math.pow(cl((s - .9) / 2.5), 1.4); see(m, h(lerp(-1.9, .5, t), lerp(.95, 2.1, t), lerp(28.6, 21.4, t)), h(0, lerp(5.5, up ? 13 : 10.5, t), 0), lerp(-3, 0, t), f.lens(60, 80)); hand(m, s, .10 + .25 * up_); faithful(m, s, 0, cl((s - 1.7) * 3), 1.7); candles(m, s, 1); crowdlight(m); shaft(m, s, 1, COLD); stone(m, .035 + 1.1 * up_, .3 + .7 * up_, s); m.glow(h(0, 12, 6), 22, RED, .30 * up_); embers(m, h(0, 1, 14), 20, (int) (50 * up_), s, 1);
        });
        // ------------------------------------------------ he has heard enough
        take("flee", 3.9 / B, "zone", (s, b, m) -> {
            night(m); double go = s - 1.55, run = Math.max(0, go), z = 84 - .55 * ease(cl(s / 1.1)) + 5.6 * Math.max(0, run - .12) + .9 * run, turn = 180 * ease(cl((s - 1.15) / .42)); Doll d = rip();
            if (go < 0) { MonoShots.walk(d, c(0, 0, z), turn, -s * 1.6, .7 * (1 - cl((s - 1.0) * 3))); d.headPitch = -7 + 9 * cl((s - .7) * 3); d.lean = -4 * cl(s * 2) * (1 - cl((s - 1.1) * 3)); } else run(d, c(.25 * Math.sin(run * 2), 0, z), 180, run * 3.1); d.draw(m.ink); eyes(m, d, .8); if (run > 0) for (int j = 0; j < 14; j++) { double e = (run * 3.1 + odd(j, 1)) % 1, q = z - .5 - 1.6 * e; m.puff(c((odd(j, 2) - .5) * .9, .1 + .6 * e * (1 - e), q), .10 + .25 * e, .35 * (1 - e)); }
            double red = Math.pow(cl((s - 2.2) / 1.7), 2); posts(m, s > 3.0 ? 11 - (s - 3.0) * 13 : 20, s); windows(m, 9); beacons(m, s, 1); m.glow(ZoneSet.HOLE, 26 + 60 * red, RED, .55 + 1.1 * red); m.glow(ZoneSet.HOLE.add(v(0, 14, 0)), 70 + 90 * red, 0xFF5A30, .22 + .7 * red); mist(m, 0, 60, 60, 20, .10, s, 3); bolt(m, c(70, 210, -230), c(64, 30, -200), s - 2.35, 29, 0xFFB0A0);
            see(m, c(lerp(1.15, .95, cl(s / 3.9)), lerp(1.50, 1.12, ease(cl(run / 1.5))), 95.2), c(lerp(.1, .3, cl(run)), lerp(1.55, up ? 2.6 : 2.0, ease(cl(run / 1.2))), 84), 0, f.lens(40, 60)); hand(m, s, .14 + .3 * cl(run * 2)); jolt(m, s - 3.35, 1.2);
        });
        // ------------------------------------------------ the blow: it goes up to the sky and over the land
        take("beam", 4, "zone", (s, b, m) -> {
            storm(m, s); double t = s / (4 * B); see(m, c(lerp(-66, -58, t), lerp(15, 18, t), lerp(34, 26, t)), c(up ? 14 : 20, up ? 62 : 46, -124), -2, f.lens(64, 88)); hand(m, s, .35); jolt(m, s, 3.0); jolt(m, s - .84, 1.3); pillar(m, s, Math.min(1, s * 14) * (1 + .6 * Math.exp(-s * 4))); double R = 8 + 190 * (1 - Math.exp(-s * 1.15)); dome(m, ZoneSet.HOLE.add(v(0, -20, 0)), R, 1.2 * cl(1.5 - s), 0xFFB080);
            m.glow(ZoneSet.HOLE, 150 * Math.exp(-s * 5) + 20, 0xFFF4E4, 1.6 * Math.exp(-s * 5)); beacons(m, s, 1); embers(m, c(-58, 14, 20), 26, 40, s, 1); bolt(m, c(-120, 230, -250), c(-130, 40, -238), s - .5, 21, 0xFFB0A0); bolt(m, c(150, 230, -190), c(170, 22, -90), s - 1.0, 23, 0xFFB0A0);
        });
        take("wave", 4, "zone", (s, b, m) -> {
            storm(m, s); double T = 4 * B; { Doll d = run(rip(), c(-.9 + .2 * Math.sin(s * 3), 0, 1.5 + 7.4 * s), 180, s * 3.2); d.draw(m.ink); eyes(m, d, .8); } see(m, c(up ? .8 : 2.4, .85, 16), c(0, up ? 12 : 7.5, -60), 0, f.lens(62, 84)); hand(m, s, .35); double front = -96 + 112 * Math.pow(s / (T * .92), 1.25); pillar(m, s + 2, 1); beacons(m, s, 1); jolt(m, s, .8); jolt(m, s - T * .86, 4);
            double tall = 6 + 17 * cl((front + 96) / 60); for (int j = 0; j < 330; j++) { double x = (odd(j, 1) - .5) * 190, up_ = Math.pow(odd(j, 3), 1.3), lag = 7 * odd(j, 2) + Math.abs(x) * .06 + 5 * up_ * up_; m.smoke(c(x, .8 + tall * up_ * (.75 + .25 * Math.sin(x * .11 + s * 3)), front - lag), 3.6 + 5.5 * odd(j, 4), .95, odd(j, 5) > .80 ? 0xA8563A : odd(j, 5) > .55 ? 0x6A3020 : up_ > .6 ? 0x8A4630 : 0x1C0D0A); }
            for (int j = 0; j < 150; j++) { double x = (odd(j, 11) - .5) * 170, y = .6 + 9 * odd(j, 12) * odd(j, 13); m.blaze(c(x, y + 1.2 * Math.sin(s * 9 + j), front - .6 - 2.5 * odd(j, 14)), 1.5 + 2.6 * odd(j, 15), .80, odd(j, 16) > .7 ? 0xFFC468 : odd(j, 16) > .35 ? 0xFF7E2E : 0xC8401A); } for (int j = 0; j < 46; j++) { double x = (odd(j, 11) - .5) * 110; m.glow(c(x, 1.5 + 8 * odd(j, 12), front - 2.5), 7, 0xFF7A3A, .14); } double in = cl((front - 8) / 7); if (in > 0) for (int j = 0; j < 26; j++) m.smoke(m.eye.add(v((odd(j, 51) - .5) * 9, (odd(j, 52) - .4) * 5, -2.6 - 4 * odd(j, 53))), 2.6 + 1.5 * odd(j, 54), .95 * in, 0x2A1410);
            for (int j = 0; j < 80; j++) { double z0 = -70 + 84 * odd(j, 21), e = s - T * .92 * Math.pow((z0 + 96) / 112, .8); double x0 = (odd(j, 22) - .5) * 24; if (e < 0) continue; V3 p = c(x0 + (odd(j, 23) - .5) * 9 * e, .2 + (5 + 7 * odd(j, 24)) * e - 7 * e * e, z0 + (26 + 20 * odd(j, 25)) * e); if (p.y < ZoneSet.C.y) continue; chunk(m, p, .06 + .22 * odd(j, 26) * odd(j, 28), e * (4 + 6 * odd(j, 27)), j, 0x55504A); }
            String[] id = {"tigr", "btr82", "bizon"}; double[][] at = {{-9.4, -14, 24}, {10.0, -34, 200}, {-10.6, -52, 160}}; for (int j = 0; j < 3; j++) { double e = s - T * .92 * Math.pow((at[j][1] + 96) / 112, .8), k = e < 0 ? 0 : e; Act a = m.stand("wr" + j, id[j], c(at[j][0], Math.max(0, 5 * k - 6 * k * k), at[j][1] + 9 * k), lie(at[j][2] + 60 * k, 40 * k, (j % 2 == 0 ? 50 : -60) * k)); }
        });
        take("rise", 2, "hall", (s, b, m) -> {
            inside(m); m.fogRgb = 0x3A0E08; double t = s / (2 * B); see(m, h(lerp(-3.6, -3.1, t), lerp(1.55, 1.95, t), lerp(12.6, 13.0, t)), h(up ? .8 : 1.6, up ? 2.0 : 1.35, 23), -2, f.lens(50, 70)); faithful(m, s, cl((s - .03) / .46), cl((s - .10) * 9), 1.5); candles(m, s, 1); crowdlight(m); m.glow(h(0, 7, 44), 15, 0xFF5A30, .55); m.glow(h(0, 3, 37), 7, RED, .25); m.glow(h(-9, 4, 8), 12, RED, .30); m.glow(h(9, 4, 8), 12, RED, .30); for (int j = 0; j < 7; j++) m.light(h(-9 + 3 * j + .5, 2.4, 13.5), 14); hand(m, s, .3); jolt(m, s, 1.5); embers(m, h(0, 1, 16), 22, 60, s, 1);
        });
        // ------------------------------------------------ everything that was dead here
        take("gate", 4, "zone", this::gate);
        take("horns", 4, "zone", this::horns);
        take("street", 4, "zone", this::street);
        take("lance", 4, "zone", this::lance);
        take("spire", 4, "zone", this::spire);
        take("alive", 6, "zone", this::alive);      // the drums hold their breath for two beats, and then it goes
        take("belly", 4, "zone", this::belly);
        take("muzzle", 4, "zone", this::muzzle);
        take("rain", 2, "zone", this::hail);
        take("noon", 10, "zone", this::noon);
        // ------------------------------------------------ and quiet: a hut by the gate, and he under its window
        take("hide", 7.0 / B, "zone", this::hide);
        take("skulk", 5.5 / B, "zone", this::skulk);
        take("links", 12, "zone", this::ring);
    }
    private void inside(Moment m) { m.ground = false; m.clouds = false; m.flat = ZoneSet.HALL.y; m.hour = 13600; m.fogFrom = 6; m.fogTo = 130; m.fogRgb = 0x141C20; m.fogSky = .5; }
    /** A piece of something, turning. */
    private static void chunk(Moment m, V3 p, double size, double turn, int seed, int rgb) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p, false); i.push(); i.move(p).turn(odd(seed, 41), 1, odd(seed, 42), turn * 57).turn(1, 0, 0, turn * 91); double a = size * (.5 + odd(seed, 43)), b = size * (.4 + .6 * odd(seed, 44)); i.box(-a, -b, -size, a, b, size, shade(rgb, .7 + .5 * odd(seed, 45))); i.pop(); }
    private static void ashes(Moment m, double s, int n) { V3 o = m.eye, fw = m.look.forward(); for (int j = 0; j < n; j++) { double r = 1 + 26 * odd(j, 61), a = (odd(j, 62) - .5) * 1.5, y = ((odd(j, 63) * 12 - s * (.5 + .5 * odd(j, 64))) % 12 + 12) % 12 - 4; V3 d = v(fw.x * Math.cos(a) - fw.z * Math.sin(a), 0, fw.x * Math.sin(a) + fw.z * Math.cos(a)).norm(); m.flake(o.add(d.mul(r)).add(v(.5 * Math.sin(s * .9 + j), y + r * .35, .4 * Math.cos(s * .7 + j))), .010 + .016 * odd(j, 65), odd(j, 66) > .5 ? 0xC9C6C0 : 0x8E8B87); } }

    /** Through the gate that nobody has opened for forty years. */
    private void gate(double s, double b, Moment m) {
        storm(m, s + 3); double hit = .34, V = 17, z = 27.5 + V * s; see(m, c(up ? 4.6 : 6.3, lerp(.75, 1.0, s), up ? 60 : 57), c(-.6, up ? 4.2 : 2.9, 30), -3, f.lens(52, 62)); pillar(m, s + 4, 1); beacons(m, s, 1); double e = s - hit;
        Act a = land(m, "gt", "t90m", c(0, .03 * Math.sin(s * 40), z), 180, V * s); a.ch(4, .18 * Math.sin(s * 2)).ch(5, .04).ch(29, 1); lamps(m, a, 1); dust(m, a, V, .4, 1); for (int j = 0; j < 4; j++) { Act q = land(m, "gf" + j, List.of("t72b3", "bmp3", "t80bvm", "terminator").get(j), c(j % 2 == 0 ? -1.2 : 1.4, 0, z - 13 - 11.5 * j), 180, V * s + j); lamps(m, q, .9); dust(m, q, V, .35, j + 3); }
        for (int q = -1; q <= 1; q += 2) { Ink i = m.ink; double k = Math.max(0, e); V3 o = c(q * 8.4, 0, 36.5); i.home(); i.on(Ink.PLAIN, c(q * 4, 2, 37), false); i.push(); if (k > 0) { i.move(o.add(v(-q * 3.4 * Math.min(1, k * 2.2), 7.5 * k - 6.4 * k * k, 15 * k))).turn(0, 1, 0, q * 130 * k).turn(1, 0, 0, 210 * k).turn(0, 0, 1, q * 90 * k); } else i.move(o); double x0 = q > 0 ? -8.3 : 0, x1 = q > 0 ? 0 : 8.3; int rim = 0x49524A, leaf = 0x5B6A5C;
            i.box(x0, .25, -.07, x1, .45, .07, rim); i.box(x0, 4.3, -.07, x1, 4.5, .07, rim); i.box(x0, 2.3, -.07, x1, 2.5, .07, rim); for (int j = 0; j <= 4; j++) { double x = lerp(x0, x1, j / 4.0); i.box(x - .08, .25, -.08, x + .08, 4.5, .08, rim); } for (int j = 0; j < 16; j++) { double x = lerp(x0, x1, (j + .5) / 16); i.box(x - .2, .45, -.03, x + .2, 2.3, .03, shade(leaf, .7 + .5 * odd(j, q + 5))); if (odd(j, q + 9) > .25) i.box(x - .2, 2.5, -.03, x + .2, 4.3, .03, shade(leaf, .6 + .5 * odd(j, q + 7))); } i.pop(); }
        if (e > 0) { for (int j = 0; j < 90; j++) { double w = (odd(j, 71) - .5) * 15; V3 p = c(w + (odd(j, 72) - .5) * 9 * e, .5 + 3.5 * odd(j, 73) + (4 + 7 * odd(j, 74)) * e - 9 * e * e, 37 + (9 + 19 * odd(j, 75)) * e); if (p.y > ZoneSet.C.y) chunk(m, p, .03 + .17 * odd(j, 76) * odd(j, 70), e * 9, j, 0x5B6A5C); } for (int j = 0; j < 40; j++) { double l = .2 + .5 * odd(j, 77); if (e < l) m.glow(c((odd(j, 78) - .5) * 9 * (1 + 2 * e), .6 + 3 * odd(j, 79) + 4 * e - 5 * e * e, 37 + 21 * odd(j, 80) * e), .07, 0xFFC070, 1.2 * (1 - e / l)); } for (int j = 0; j < 18; j++) m.smoke(c((odd(j, 81) - .5) * 16, .6 + 2 * odd(j, 82) + e, 36 + 9 * e * odd(j, 83)), 1.6 + 3.5 * e, .80 * Math.exp(-e * .8), 0x6A3A2C); }
        embers(m, c(2, 0, 48), 24, 40, s, 1); hand(m, s, .4); jolt(m, e, 3.4); jolt(m, s, .8);
    }
    /** From behind the long house, one after another, and all they carry goes off at once. */
    private void horns(double s, double b, Moment m) {
        storm(m, s + 6); pillar(m, s + 7, 1); beacons(m, s, 1); V3 eye = c(104, up ? 3.4 : 2.6, -38); String[] id = {"ka52", "mi28", "ka52", "mi24"}; double go = s - .86;
        for (int i = 0; i < 4; i++) { double k = ease(cl((s - .07 * i) / .95)), x = 88 + 14 * i, y = lerp(13, 28.5 + 3.2 * (i % 2), k); Act a = m.stand("hh" + i, id[i], c(x, y, -88 + 9 * Math.max(0, s - .7) - 3 * (i % 2)), lie(184 + 5 * (i - 1.5), -4 - 9 * ease(cl((s - .6) / .35)), 4 * Math.sin(s * 2 + i))); a.ch(4, 1).ch(5, 1).ch(7, 0); V3 q = a.p.add(a.q.rot(v(0, 1.0, -5))); m.glow(q, .5, LAMP, 1); m.glow(q, 2.6, LAMP, .35);
            if (go > 0) for (int j = 0; j < 12; j++) { double t = go - .055 * j - .03 * i; if (t < 0) continue; double d = 26 * t + 130 * t * t; V3 from = a.p.add(a.q.rot(v((j % 2 == 0 ? -1 : 1) * 2.3, .5, -1.5))), w = a.q.rot(v((odd(i, j) - .5) * .06, -.055 + (odd(i, j + 20) - .5) * .04, -1)).norm(); rocket(m, from, w, d, .24 + .0015 * d, i * 31 + j); } if (go > 0 && go < .8) for (int q2 = -1; q2 <= 1; q2 += 2) m.glow(a.p.add(a.q.rot(v(q2 * 2.3, .5, -2.2))), 1.5, 0xFFB060, .8 * (.6 + .4 * Math.sin(s * 90 + i))); }
        for (int j = 0; j < 30; j++) m.puff(c(74 + 70 * odd(j, 1), 20.5 + 3 * odd(j, 2), -76 + 7 * odd(j, 3) + 7 * s), 2 + 3 * odd(j, 4), .20 * cl(s * 2)); see(m, eye, c(109, up ? 31 : 28, -90), 3, f.lens(50, 74)); hand(m, s, .4); jolt(m, s, .8); for (int j = 0; j < 5; j++) jolt(m, go - .11 * j, .9);
    }
    private static void rocket(Moment m, V3 from, V3 w, double d, double r, int seed) {
        V3 p = from.add(w.mul(d)); if (p.y < ZoneSet.C.y) return; m.glow(p, r * 1.2, 0xFFF6E2, 1); for (int k = 1; k < 15; k++) m.glow(p.sub(w.mul(r * .55 * k)), r * (1.25 - .06 * k), k < 6 ? 0xFFD08A : FIRE, .55 - .032 * k); m.glow(p, r * 4.2, 0xFF9040, .30);
        int n = 9; double l = Math.min(d, 150); V3[] t = new V3[n]; for (int k = 0; k < n; k++) { double u = l * k / (n - 1.0); t[k] = p.sub(w.mul(r * 5 + u)).add(v((odd(seed, k) - .5) * .018 * u, .012 * u + (odd(seed, k + 9) - .5) * .014 * u, 0)); } m.trail(.30, .8 + .020 * l, .58, t);
        for (int k = 0; k < 9; k++) { double u = r * 7 + l * .9 * (k + odd(seed, k + 20)) / 9; m.smoke(p.sub(w.mul(u)).add(v((odd(seed, k + 30) - .5) * .05 * u, .01 * u, (odd(seed, k + 40) - .5) * .05 * u)), .45 + .030 * u, .62 * (1 - .5 * u / (l + 1)), 0xC89A8A); }
    }
    /** Down the street of a town nobody lives in. */
    private void street(double s, double b, Moment m) {
        storm(m, s + 9); String[] id = {"tigr", "bizon", "kaban", "btr82", "vihr", "tayfun", "buk"}; double V = 25; for (int i = 0; i < 7; i++) { double x = -187 - 10.5 * i + V * s + (i == 0 ? 2 : 0), z = 40 + (i % 2 == 0 ? -2.2 : 2.4) + .5 * Math.sin(s * 3 + i); Act a = land(m, "st" + i, id[i], c(x, .02 * Math.sin(s * 37 + i), z), 90 + 2.2 * Math.sin(s * 3 + i), V * s + i); a.ch(29, 1).ch(4, 0); lamps(m, a, 1); dust(m, a, V, .36, i); }
        for (int j = 0; j < 26; j++) { double t = (odd(j, 1) + s * .55) % 1; m.puff(c(-215 + 70 * odd(j, 2), .5 + 1.4 * t, 34 + 12 * odd(j, 3)), 1.2 + 2 * t, .16 * (1 - t)); } see(m, c(-152.5 + 1.5 * s, .62, up ? 42.6 : 44.2), c(-181, up ? 8.5 : 5.4, 25), 4, f.lens(60, 82)); hand(m, s, .5); jolt(m, s, 1); for (int i = 0; i < 5; i++) jolt(m, s - (35.5 + 10.5 * i) / V, .7); embers(m, c(-160, 0, 38), 30, 46, s, 1); bolt(m, c(-190, 200, -120), c(-196, 30, -40), s - .6, 31, 0xFFB0A0); m.glow(c(-190, 60, -160), 90, 0xFF5020, .20);
    }
    /** One of the great ones leaves its tube. */
    private void lance(double s, double b, Moment m) {
        storm(m, s + 12); pillar(m, s + 13, 1); beacons(m, s, 1); Act a = land(m, "lc", "s400", c(-40, 0, -52), 20, 0); a.ch(8, Math.toRadians(88)).ch(12, 1).ch(13, 1); V3 o = a.p.add(a.q.rot(v(.9, 9.5, 5.2))); double e = s - .30, d = e < 0 ? -2.5 : 12 * e + 62 * e * e; V3 w = v(.03, 1, .05).norm(), p = o.add(w.mul(Math.max(0, d)));
        if (e > 0) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p, false); i.push(); i.move(p); i.lathe(new double[]{0, .15, 5.6, 7.4}, new double[]{.20, .26, .26, .02}, 10, new int[]{0x2C2C2C, 0xD8D6CC, 0xE6E4DA}); for (int q = 0; q < 4; q++) { i.push(); i.turn(0, 1, 0, 90 * q + 45); i.box(.2, .1, -.03, .75, 1.0, .03, 0x9A988E); i.pop(); } i.pop(); m.glow(p, 1.5, 0xFFF6E2, 1.2); for (int j = 1; j < 10; j++) m.glow(p.sub(w.mul(1.1 * j)), 1.5 - .1 * j, j < 4 ? 0xFFDC98 : FIRE, 1 - .08 * j); m.glow(p, 13, 0xFF9040, .5); m.light(a.p.add(v(0, 6.5, 0)), 15); m.light(a.p.add(v(3, 1.5, 4)), 15);
            for (int j = 0; j < 46; j++) { double u = odd(j, 1) * Math.max(0, d); V3 q = o.add(w.mul(u)); double old = e - u / Math.max(1, d) * e; m.smoke(q.add(v((odd(j, 2) - .5) * (1 + 4 * old), -.5 * old, (odd(j, 3) - .5) * (1 + 4 * old))), 1.3 + 3.2 * old, .85, odd(j, 7) > .5 ? 0xD8B0A0 : 0xA87868); } for (int j = 0; j < 40; j++) { double t = 2 * Math.PI * odd(j, 4), r = (4 + 22 * odd(j, 5)) * (1 - Math.exp(-e * 2.4)); m.smoke(a.p.add(v(Math.cos(t) * r, .6 + 2.5 * odd(j, 6), Math.sin(t) * r)), 2.4 + 3.5 * (1 - Math.exp(-e * 2)), .85, odd(j, 8) > .5 ? 0xC89888 : 0x8A5848); } }
        land(m, "lb", "s400", c(-54, 0, -66), 20, 0).ch(8, Math.toRadians(88)).ch(12, 1).ch(13, 1); land(m, "la", "pantsir", c(-21, 0, -56), 62, 0).ch(5, .7); double k = ease(cl(e / 1.1)); see(m, c(-29, 1.15, up ? -29 : -31), mix(c(-41, up ? 9 : 6.2, -56), c(-41, up ? 44 : 34, -58), k), -3, f.lens(54, 78)); hand(m, s, .4); jolt(m, e, 2.6); jolt(m, s, .6); embers(m, c(-32, 0, -36), 20, 36, s, 1);
    }
    /** Round the stack and up into the fire. */
    private void spire(double s, double b, Moment m) {
        storm(m, s + 15); pillar(m, s + 16, 1); beacons(m, s, 1); SkyScript.Way w = t -> { double a = Math.toRadians(150 - 255 * t), R = 24 + 5 * t; return c(46 + Math.cos(a) * R, 52 + 34 * t + 12 * t * t, -128 + Math.sin(a) * R); }; Act a = m.act("sp", "su57"); SkyScript.glide(a, w, s, .30, 5); a.v[SkyScript.AB] = 1; a.wet(6.4, 1); V3 tail = a.at(0, 0, -10); m.glow(tail, 3.4, FIRE, .6);
        Act q = m.act("sq", "su35"); SkyScript.glide(q, t -> w.at(t - .27).add(v(0, -3, 0)), s, .30, 5); q.v[SkyScript.AB] = 1; q.wet(6.4, .8); V3 p = w.at(s); see(m, c(86, up ? 62 : 70, -84), mix(c(46, 70, -126), p, .55), 5, f.lens(58, 80)); hand(m, s, .35); jolt(m, s, .9); jolt(m, s - .62, 1.6); bolt(m, c(-10, 260, -220), c(8, 60, -190), s - 1.05, 37, 0xFFB0A0);
    }
    /** So low over the road that the wires sing. */
    private void belly(double s, double b, Moment m) {
        storm(m, s + 18); pillar(m, s + 19, 1); beacons(m, s, 1); double z = -66 + 122 * s; Act a = m.act("bl", "tu160"); a.p = c(1.5, 31 - 3 * s, z); a.q = lie(180, 3, 3 * Math.sin(s * 2)); a.v[SkyScript.AB] = 1; a.v[SkyScript.FLAPS] = .3; a.wet(20, .8); lights(m, a, s, 0); for (int k = -1; k <= 1; k += 2) for (int j = 0; j < 2; j++) m.glow(a.at(k * (4.6 + 2 * j), -2, -23), 3.4, FIRE, .55);
        V3 eye = c(up ? 0 : 1.6, .9, 92); see(m, eye, mix(c(0, 25, -20), c(1.5, 42, 99), ease(cl((s - .50) / 1.15))), 0, f.lens(72, 96)); hand(m, s, .35); jolt(m, s - 1.25, 2.6); for (int i = 0; i < 4; i++) { Act q = land(m, "br" + i, List.of("t14", "bmp3", "t15", "msta").get(i), c(i % 2 == 0 ? -2.6 : 2.8, 0, 62 - 13 * (i / 2) + 13 * s), 180, 13 * s + i); lamps(m, q, 1); dust(m, q, 13, .3, i); }
        for (int j = 0; j < 34; j++) m.puff(c((odd(j, 1) - .5) * 26, .5 + 4 * odd(j, 2) * cl(s - .8), 74 + 32 * odd(j, 3) + 8 * s), 1.2 + 3 * odd(j, 4) * cl(s - .6), .26 * cl(s * 2 - 1.4)); embers(m, c(0, 0, 86), 20, 40, s, 1);
    }
    /** He looks into it, and it goes off. */
    private void muzzle(double s, double b, Moment m) {
        storm(m, s + 21); pillar(m, s + 22, 1); beacons(m, s, 1); double at = .42, e = s - at, k = e < 0 ? 0 : Math.exp(-e * 5) * Math.min(1, e * 50 + .2); Act a = land(m, "mz", "t14", c(-1.5, 0, -34 - .8 * k), 176, 0); a.q = lie(176, 1.8 * k, 0); a.ch(4, lerp(-.5, .035, ease(cl(s / .36)))).ch(5, .015).ch(30, k).ch(29, 1); lamps(m, a, 1); V3 mouth = a.p.add(a.q.rot(v(0, 2.19, -6.5))), w = a.q.rot(v(.035, .012, -1)).norm();
        for (int i = 0; i < 5; i++) { Act q = land(m, "mw" + i, List.of("t90m", "t80bvm", "t72b3", "terminator", "t15").get(i), c(-18 + 8.5 * i + (i > 1 ? 8 : 0), 0, -48 - 3 * (i % 2)), 178, 0); lamps(m, q, .9); }
        if (e > 0 && e < .30) blast(m, mouth, w, 3.1, 1.5 * Math.pow(1 - e / .30, 1.2)); if (e > 0) { double d = 46 * e; V3 p = mouth.add(w.mul(d)); if (d < 30) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p, false); i.push(); i.move(p).turn(SkyScript.frame(w, v(0, 1, 0))); i.turn(0, 0, 1, e * 1500); i.turn(1, 0, 0, -90); i.lathe(new double[]{-.3, .05, .32, .62}, new double[]{.055, .0625, .0625, .005}, 12, new int[]{0x8A6A30, 0x3A3A3A, 0x7A7A78}); i.pop(); m.glow(p, .35, 0xFFC080, .7); for (int j = 1; j < 9; j++) m.puff(p.sub(w.mul(.9 * j)), .10 + .10 * j, .30); }
            for (int j = 0; j < 26; j++) { double l = .25 + .6 * odd(j, 2), r = (1 - Math.exp(-2 * e)) / 2; if (e > l) continue; V3 q = mouth.add(w.mul((18 + 40 * odd(j, 3)) * r)).add(v((odd(j, 4) - .5) * 17 * r, (9 * odd(j, 5) - 1) * r, 0)); m.glow(q, .07, 0xFFC070, 1.3 * (1 - e / l)); } for (int j = 0; j < 22; j++) { double an = (j + odd(j, 9)) * 2 * Math.PI / 22, r = 3.2 + 7 * Math.sqrt(e); m.puff(c(-1.5 + Math.cos(an) * r, .35 + .9 * e, -28 + Math.sin(an) * r), 1.2 + 3 * Math.sqrt(e), .40 * Math.exp(-e)); } for (int j = 0; j < 9; j++) { double u = e * (1.3 + .5 * j); m.puff(mouth.add(w.mul(3.2 * Math.sqrt(u) + j * .6)).add(v((odd(j, 7) - .5) * 2, (odd(j, 8) - .3) * 2, 0)), 1.3 + 2.8 * Math.sqrt(e), .45 * Math.exp(-e * 1.2)); } }
        see(m, c(up ? .2 : 1.7, lerp(1.50, 1.62, s / 1.68), -22.6 + .5 * s), c(-1.25, up ? 2.5 : 2.2, -31), -2, f.lens(50, 70)); hand(m, s, .3); jolt(m, e, 4); embers(m, c(0, 0, -20), 16, 30, s, 1);
    }
    /** Two batteries at once. */
    private void hail(double s, double b, Moment m) {
        storm(m, s + 24); pillar(m, s + 25, 1); String[] id = {"tos", "smerch", "grad", "uragan", "tos"}; for (int i = 0; i < 5; i++) { Act a = land(m, "ha" + i, id[i], c(-34 + 10 * i, 0, -66 + 1.5 * (i % 2)), 200, 0); a.ch(8, Math.toRadians(32)).ch(12, 1); V3 from = a.p.add(a.q.rot(v(0, 3.4, -1.0))), dir = a.q.rot(v(0, .50, -.866)).norm(); for (int k = 0; k < 14; k++) { double t = s + .55 - .03 * i - .10 * k; if (t < 0) continue; double d = 30 * t + 92 * t * t; if (d < 460) rocket(m, from.add(v((k % 3 - 1) * .5, (k % 2) * .5, 0)), dir.add(v((odd(i, k) - .5) * .03, (odd(i, k + 30) - .5) * .03, 0)).norm(), d, .30 + .0022 * d, i * 31 + k); } blast(m, from.sub(dir.mul(1.9)), dir.mul(-1), 1.1, .65 + .3 * Math.sin(s * 70 + i)); for (int k = 0; k < 6; k++) m.puff(a.p.add(a.q.rot(v((odd(i, k) - .5) * 7, .8 + 1.5 * odd(i, k + 4), 4 + 6 * odd(i, k + 2)))), 2.4 + 2 * s, .36); }
        see(m, c(up ? -6 : -2, 2.0, -44), c(-14, up ? 15 : 11.5, -72), 3, f.lens(68, 88)); hand(m, s, .4); jolt(m, s, 2); jolt(m, s - .4, 1.4);
    }
    /** The one on the plinth has heard it as well. */
    private void alive(double s, double b, Moment m) {
        storm(m, s + 27); double off = 2.0 * B, e = s - off, T = 6 * B; double shake = b < 2.0 ? .010 * cl(b * 2) + .05 * cl((b - .8) / 1.1) : 0; Act a = perched(m); V3 j = v(Math.sin(s * 71) * shake, Math.sin(s * 83 + 1) * shake, Math.sin(s * 64 + 2) * shake); double fire = cl((b - .4) / 1.4); a.v[SkyScript.ENGINE] = 1; a.v[SkyScript.N1] = fire;
        double k = Math.max(0, e), dist = 5 * k + 17 * k * k; V3 fw = LEAN.forward(); a.p = PERCH.add(j).add(fw.mul(dist)).add(v(0, 1.6 * k * k, 0)); a.q = lie(292 + 46 * ease(cl(k / 1.5)), 21 + 9 * cl(k * 1.6) - 9 * cl(k - .9), 14 + 22 * ease(cl(k / 1.1)) + 1.5 * Math.sin(s * 53) * shake * 20); for (int q = -1; q <= 1; q += 2) { V3 t = a.at(q * .95, -.1, -5.3); m.glow(t, .5 + .5 * fire, 0xFFF0D0, 1.1 * fire); m.glow(t, 2.2 + fire, FIRE, .75 * fire); for (int i = 1; i < 6; i++) m.glow(a.at(q * .95, -.1, -5.3 - .8 * i * fire), .62 - .07 * i, i < 3 ? 0xFFC880 : FIRE, .8 * fire); } lights(m, a, s, cl((b - .5) * 2));
        // light runs up the arm and into it
        Ink i = m.ink; double rise = cl(b / 1.5); i.home(); i.on(Ink.PLAIN, c(44, 8, 95), true); for (int n = 0; n < 7; n++) for (int y = 0; y < 12; y++) { if (y / 12.0 > rise) break; double o0 = y * .28, o1 = (y + 1) * .28, x0 = 45.1 + 1.8 * odd(n, y) + Math.round(o0), x1 = 45.1 + 1.8 * odd(n, y + 1) + Math.round(o1); double z = 93.04; i.quad(c(x0 - .06, 2 + y, z), c(x0 + .06, 2 + y, z), c(x1 + .06, 3 + y, z), c(x1 - .06, 3 + y, z), v(0, 0, 1), shade(n % 2 == 0 ? RED : CORE, 1)); } m.glow(c(46, 2 + 12 * rise, 93.4), 2.6, RED, .7 * cl(1.6 - Math.max(0, e) * 2)); m.glow(c(46, 7, 94), 7, RED, .22);
        if (e > 0) { for (int n = 0; n < 60; n++) { double l = e * (1 + odd(n, 91) * .4); V3 p = PERCH.add(v(-1.5 + (odd(n, 92) - .5) * (2 + 15 * l), -2.4 + (1 + 8 * odd(n, 93)) * l - 9 * l * l, (odd(n, 94) - .5) * (2 + 13 * l) + 4 * l)); if (p.y > ZoneSet.C.y + .1) chunk(m, p, .07 + .26 * odd(n, 95), l * 7, n, 0x8C8A84); } for (int n = 0; n < 34; n++) { double an = odd(n, 96) * 2 * Math.PI, r = 1 + 6 * Math.sqrt(e) * odd(n, 97); m.smoke(PERCH.add(v(Math.cos(an) * r, -2.5 - 2 * e * odd(n, 98), Math.sin(an) * r)), 1 + 3 * Math.sqrt(e), .80 * Math.exp(-e * 1.1), odd(n, 99) > .5 ? 0x8A5A4C : 0x4A2A22); } m.glow(PERCH.add(v(0, -2.2, 0)), 7, 0xFFC080, 1.1 * Math.exp(-e * 7)); }
        // his brother is there before him
        double u = Math.max(0, s - .95); Act l = m.act("live", "su25"); double go = -52 + 58 * u; l.p = c(66 + go * .55 - 14 * u, 27 + 7 * u, 70 - go * .18 - 6 * u); l.q = lie(296 + 14 * u, 9, 24 + 8 * Math.sin(u * 2)); l.on = s > .9; if (l.on) { lights(m, l, s, 1); for (int q = -1; q <= 1; q += 2) { m.glow(l.at(q * .95, -.1, -5.4), 1.7, FIRE, .8); m.glow(l.at(q * .95, -.1, -5.4), .5, 0xFFF0D0, 1); } }
        see(m, c(lerp(31.6, 33.2, s / T), lerp(.9, 1.2, s / T), 113), mix(c(up ? 45.5 : 47.5, up ? 15.4 : 13.6, 88), mix(a.p, l.p, .35), .62 * ease(cl((e - .15) / 1.1))), -2, f.lens(47, 66) + 9 * ease(cl(e / 1.0))); hand(m, s, .12 + 2 * shake); jolt(m, e, 3.6); pillar(m, s + 28, 1); embers(m, c(40, 0, 100), 26, 60, s, 1); mist(m, 48, 84, 40, 14, .10, s, 5);
    }
    /** He runs, and behind him it is noon. */
    private void noon(double s, double b, Moment m) {
        storm(m, s + 31); double hit = 2.0 * B, e = s - hit, T = 10 * B, t = s / T, blow = e - 2.05, z = 24 + 5.6 * s + (blow > 0 ? 7 * blow : 0), fall = cl(blow / .55); V3 o = c(-10, 0, -214); double gust = cl(blow * 6);
        Doll d = run(rip(), c(.5 * Math.sin(s * 1.1), blow > 0 ? .55 * Math.sin(Math.PI * cl(blow / .8)) : 0, z), 180 + 8 * Math.sin(s * 1.3), s * 3.1); if (e > .05 && e < 1.15) d.headYaw = 62 * Math.sin(Math.PI * cl((e - .05) / 1.1)); d.lean = 14 + 58 * ease(fall); if (fall > 0) { d.arm(true, lerp(4, 128, fall), 22, 6, lerp(82, 26, fall), 0); d.arm(false, lerp(4, 112, fall), 26, 6, lerp(82, 34, fall), 0); d.headPitch = 9 + 34 * fall; } d.draw(m.ink);
        if (e < 0) { pillar(m, s + 32, 1 + 1.2 * s); } else { m.glow(o.add(v(0, 40, 0)), 560, 0xFFF6EA, 1.7 * Math.exp(-e * 2.1)); mushroom(m, o, e, 1); dome(m, o.add(v(0, 10, 0)), 20 + 112 * e, 1.15 * cl(2.4 - e), 0xFFD8B0); }
        double R = 20 + 112 * e, near = z + 214 - R; if (e > 1.0 && near < 90) for (int n = 0; n < 150; n++) { double x = (odd(n, 1) - .5) * 100; m.smoke(c(x, .3 + 11 * odd(n, 2) * odd(n, 3), z - 3 - Math.max(-10, near) - 7 * odd(n, 4)), 2.5 + 4 * odd(n, 5), .85, odd(n, 15) > .6 ? 0x8A4A34 : 0x3A1C14); }
        if (gust > 0) for (int n = 0; n < 70; n++) { double g = blow - .2 * odd(n, 6); if (g < 0) continue; chunk(m, c((odd(n, 7) - .5) * 10 + (odd(n, 8) - .5) * 6 * g, .3 + 2.6 * odd(n, 9) + 2 * g, z - 8 + 34 * g), .03 + .10 * odd(n, 10), g * 9, n, 0x4A443E); }
        double back = lerp(2.5, 5.2, ease(t)); see(m, c(lerp(.5, 1.25, t), lerp(1.45, 1.05, t), z + back), c(lerp(.1, -.5, t), lerp(1.55, up ? 5.4 : 3.3, ease(t)), z - 6), lerp(0, -3, t), f.lens(lerp(46, 58, t), lerp(64, 80, t))); eyes(m, d, .8 + .4 * gust); hand(m, s, .30 + .5 * gust); jolt(m, e, 1.6); jolt(m, blow, 5); embers(m, c(0, 0, z), 14, 50, s, 1); beacons(m, s, e < 1 ? 1 : 0);
    }
    /** What is seen of the sky from the hut is still red; within it is dark. */
    private void den(Moment m, double s) { storm(m, s + 40); pillar(m, s + 41, 1); m.light(c(14.5, 3.5, 40.5), 7); for (int j = 0; j < 26; j++) m.smoke(c(3 - 12 * odd(j, 1), .6 + 1.6 * odd(j, 2), 30 + 22 * odd(j, 3) + .5 * s), 2.5 + 3 * odd(j, 4), .30, 0x8A4A3A); }
    /** He sits under the window, his back to the wall. low: how far he has slid down. */
    private static Doll crouched(double low) { Doll d = rip(); d.at(c(12.24 + .46 * low, 0, 41.0), 90); d.hip = 9.8 + 1.0 * low; d.leg(true, 112 - 20 * low, 6, 0, 80 - 30 * low); d.leg(false, 104 - 20 * low, 8, 0, 72 - 30 * low); d.lean = -3 - 33 * low; d.headPitch = -2 + 26 * low; d.arm(true, 30, 10, 20, 62, 0); d.arm(false, 30, 10, 20, 62, 0); return d; }
    /** One of them at the window, or going by. */
    private static Doll guard(V3 p, double heading, double steps, double k) { Doll d = MonoShots.walk(man(), p, heading, steps, k); d.arm(true, 46, 6, 14, 42, 0); return d; }
    private static void lenses(Moment m, Doll d, double k) { V3 e = m.eye.sub(d.face).norm().mul(.05); if (e.norm().dot(d.gaze.rot(v(0, 0, -1))) < .1) return; for (int w = -1; w <= 1; w += 2) { V3 o = d.face.add(d.gaze.rot(v(.117 * w, .004, 0))).add(e); m.glow(o, .055, RED, 1.2 * k); m.glow(o, .26, RED, .6 * k); } }
    /** The light in his hand, from here to there. */
    private static void beam(Moment m, V3 from, V3 to, double k) { V3 w = to.sub(from); double l = w.len(); m.glow(from, .11, 0xFFFFFF, 1.5 * k); m.glow(from, .55, LAMP, .8 * k); for (double t = .012; t < 1; ) { double r = .05 + .08 * l * t, st = Math.max(.006, .42 * r / l); m.glow(from.add(w.mul(t)), r, LAMP, .085 * k * (1 - .5 * t) * Math.min(1, st * 26)); t += st; } m.glow(to, .8, LAMP, .30 * k); m.light(v(to.x, Math.max(ZoneSet.C.y + .5, to.y), to.z), 15); }
    private void hide(double s, double b, Moment m) {
        den(m, s); double come = ease(cl((s - .1) / .75)), gone = ease(cl((s - 3.35) / .9)), low = ease(cl((s - .35) / .45)) - .75 * ease(cl((s - 5.3) / .9)), sweep = Math.sin((s - .8) * 1.9);
        Doll d = crouched(low); d.headYaw = 10 * Math.sin(s * 1.7) * (1 - low) - 24 * ease(cl((s - 4.4) / .4)) * (1 - ease(cl((s - 5.1) / .4))); if (s > 4.4) d.headPitch += 20 * ease(cl((s - 4.4) / .4)) * (1 - ease(cl((s - 5.2) / .5))); d.draw(m.ink);
        V3 at = mix(mix(c(9.3, 0, 36.6), c(10.33, 0, 40.6), come), c(7.2, 0, 46.5), gone); Doll g = guard(at, lerp(lerp(160, 90, come), 190, ease(cl((s - 3.2) / .5))), s * 1.8, Math.max(1 - come, cl((s - 3.3) * 3))); g.lean = 17 * come * (1 - gone); g.headYaw = 30 * sweep * come * (1 - gone); g.headPitch = -14 * come * (1 - gone); g.draw(m.ink); if (s > .25 && s < 3.6) beam(m, g.palmR.add(g.q.rot(v(0, .05, -.15))), mix(c(13.4, .5, 39.4 + .2), c(14.6, .9, 42.2), .5 + .5 * sweep), cl((s - .25) * 5) * (1 - cl((s - 3.35) * 5)));
        Doll q = guard(c(4.6, 0, 35.2 + 1.5 * s), 176, s * 1.7 + .5, .9); q.draw(m.ink); beam(m, q.palmR, c(3.4 + 1.5 * Math.sin(s * 1.3), .2, 41 + 1.5 * s), .6); Doll r = guard(c(1.2, 0, 31.5 + 1.5 * s), 183, s * 1.7, .9); r.draw(m.ink);
        see(m, c(lerp(15.72, 15.5, s / 7), lerp(1.36, 1.28, s / 7), 41.5), c(11.6, up ? 1.50 : lerp(1.50, 1.30, ease(cl((s - 4.4) / 1.2))), 40.95), 0, f.lens(41, 62)); hand(m, s, .07); eyes(m, d, .35 + .35 * (1 - low)); lenses(m, g, 1); lenses(m, q, .9); lenses(m, r, .9);
    }
    /** He calls his friend, as loud as he can. */
    private void skulk(double s, double b, Moment m) {
        den(m, s + 7); double k = ease(cl((s + .2) / .4)), say = Math.sin(s * 15) * Math.sin(s * 5.3), turn = ease(cl((s - 4.95) / .35)); Doll d = crouched(.06); d.handR = d.p.add(d.q.rot(mix(v(.36, .55, -.35), v(.19, .84 + .015 * say, -.36), k * (1 - turn)))); d.headPitch = -3 + 3.5 * say * (1 - turn) + 12 * turn; d.headYaw = -7 + 5 * Math.sin(s * 2.1) + 58 * turn; d.lean = -2 + 2.5 * say; d.draw(m.ink); radio(m, d, 1);
        double[][] who = {{1.15, 10.35, 40.35, .05}, {2.35, 10.45, 41.55, -.03}, {3.15, 9.6, 40.95, .10}, {3.65, 9.0, 40.1, .02}, {4.05, 9.1, 41.9, .06}, {4.3, 8.2, 41.0, .12}, {4.5, 8.0, 39.7, 0}, {4.65, 7.9, 42.3, .08}}; for (int j = 0; j < who.length; j++) { double in = ease(cl((s - who[j][0]) / .42)); if (in <= 0) continue; Doll g = guard(c(who[j][1], -1.05 * (1 - in) + who[j][3], who[j][2]), 90 + 6 * (41 - who[j][2]), 0, 0); g.lean = j < 2 ? 15 * in : 4; g.headPitch = j < 2 ? -18 * in : -6; g.headYaw = (41 - who[j][2]) * -9; g.arm(true, 5, 6, 0, 12, 0); g.draw(m.ink); lenses(m, g, in); }
        see(m, c(lerp(14.75, 14.45, s / 5.5), lerp(1.02, 1.10, s / 5.5), lerp(41.75, 41.6, s / 5.5)), c(11.9, lerp(1.20, 1.34, ease(cl((s - 1) / 3))) + (up ? .10 : 0), 40.95), 2, f.lens(43, 62)); hand(m, s, .10); eyes(m, d, .8);
    }
    /** And from above it is seen how many they are. */
    private void ring(double s, double b, Moment m) {
        storm(m, s + 50); pillar(m, s + 51, 1); beacons(m, s, 1); double t = ease(cl(b / 13)); V3 o = c(13.5, 0, 40.5); int id = 0; double[] rad = {5.0, 7.0, 9.4, 12.2}; int[] many = {16, 24, 30, 36};
        for (int r = 0; r < rad.length; r++) for (int j = 0; j < many[r]; j++, id++) { double a = (j + .5 * (r % 2)) * 2 * Math.PI / many[r] + .10 * (odd(id, 1) - .5), R = rad[r] + .7 * (odd(id, 2) - .5), x = Math.cos(a) * R, z = Math.sin(a) * R; V3 p = o.add(v(x, 0, z)); if (p.sub(m.eye).len() < 7 || p.z < ZoneSet.C.z + 37.6 && p.z > ZoneSet.C.z + 34.6 && Math.abs(p.x - ZoneSet.C.x) > 7.5) continue; Doll d = man(); d.at(p, Math.toDegrees(Math.atan2(-x, z))); d.headPitch = 2; d.arm(true, 4 + 42 * (id % 3 == 0 ? 1 : 0), 6, 0, 14, 0); d.arm(false, 4, 6, 0, 12, 0); d.draw(m.ink); lenses(m, d, 1); if (id % 3 == 0) { V3 w = o.sub(p).norm(); m.glow(d.palmR, .16, 0xFFFFFF, 1.2); m.glow(d.palmR, .7, LAMP, .5); for (double q = .10; q < 3; ) { double wide = .07 + .17 * q; m.glow(d.palmR.add(w.mul(q)), wide, LAMP, .16 * Math.min(1, wide / .5) * (1 - .28 * q)); q += .45 * wide; } } }
        String[] id2 = {"t90m", "t14", "bmp3", "terminator", "pantsir", "btr82", "t72b3", "tigr"}; double[][] at = {{-3, 52, 62}, {-7, 41, 88}, {0, 25, 140}, {12, 20, 183}, {27, 25, 222}, {33, 38, 268}, {3, 62, 35}, {31, 50, 300}}; for (int j = 0; j < id2.length; j++) { Act a = land(m, "rg" + j, id2[j], c(at[j][0], 0, at[j][1]), at[j][2], 0); a.ch(29, 1).ch(4, 0).ch(5, -.02); lamps(m, a, 1); }
        for (int j = 0; j < 2; j++) { V3 p = c(j == 0 ? -4 : 30, 15 + .5 * Math.sin(s * 1.3 + j), j == 0 ? 28 : 22); Act a = m.stand("rh" + j, j == 0 ? "ka52" : "mi28", p, lie(j == 0 ? 126 : 222, -5, 2 * Math.sin(s + j))); a.ch(4, 1).ch(5, 1); V3 q = p.add(a.q.rot(v(0, .7, -4.6))), to = c(13.5 + 1.2 * Math.sin(s * .9 + j * 2), 5, 40.5); m.glow(q, .8, 0xFFFFFF, 1.3); m.glow(q, 3.2, LAMP, .5); for (int n = 1; n < 40; n++) m.glow(mix(q, to, n / 40.0), .3 + 1.9 * n / 40.0, LAMP, .050); m.glow(to, 3.2, LAMP, .45); } m.light(c(11.5, 6.5, 38.5), 15); m.light(c(15.5, 6.5, 42.5), 15);
        see(m, c(lerp(20, up ? 24 : 25, t), lerp(7.5, up ? 21 : 17.5, t), lerp(56, up ? 58.5 : 59, t)), up ? c(13.5, lerp(3.0, 7.0, t), 39) : c(lerp(16.5, 18.4, t), lerp(2.5, 3.4, t), lerp(39.5, 38, t)), 0, f.lens(50 + 6 * t, 66)); hand(m, s, .10); jolt(m, s, 1.6); embers(m, c(16, 0, 50), 30, 60, s, 1); mist(m, 12, 40, 34, 20, .10, s, 5);
    }
}
