package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.test.SkyScript.Act;
import com.monolith.f35b.test.SkyScript.Moment;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.test.MonoSet.C;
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

/** "The Monolith and its machines": a stone wakes, calls, and everything that rolls, swims and flies comes and stands as its sign. Cut on the beats of its song, 160 a minute, from the 54th second of it. */
final class MonoShots {
    private final SkyScript f; private final boolean up;
    MonoShots(SkyScript f) { this.f = f; up = f.up; }
    static final V3 SEA = FeastShots.SEA;
    static final int RED = 0xFF2412, CORE = 0xFFC08A, LAMP = 0xFFF0D0, COLD = 0xA9C8FF, WHITE = 0xFFFFFF;
    /** The plinth stands so high above the ground. */
    static final double STEP = 2, DECK = 13.2;
    private static V3 y(double x, double up, double z) { return C.add(v(x, up, z)); }
    private static Quat turn(double heading) { return lie(heading, 0, 0); }
    private static double heading(double dx, double dz) { return Math.toDegrees(Math.atan2(dx, -dz)); }
    private static double beat(double b) { double t = b - Math.floor(b); return Math.exp(-t * 4.2); }
    private static int shade(int c, double k) { k = Math.max(0, k); return (int) Math.min(255, (c >> 16 & 255) * k) << 16 | (int) Math.min(255, (c >> 8 & 255) * k) << 8 | (int) Math.min(255, (c & 255) * k); }

    // ================================================================== the cast
    /** What a machine measures: where its hull begins and ends, half its width, its height. */
    record Kind(String id, char style, double front, double back, double half, double high) { double length() { return back - front; } }
    static final Map<String, Kind> ALL = new LinkedHashMap<>(); static final List<String> LAND = new ArrayList<>(), JETS = new ArrayList<>(), BLADES = new ArrayList<>(), HEAVY = new ArrayList<>();
    static {
        try (var in = MonoShots.class.getResourceAsStream("/mono_cast.txt")) {
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] q = l.trim().split(" "); if (q.length < 6) continue; Kind k = new Kind(q[0], q[1].charAt(0), Double.parseDouble(q[2]), Double.parseDouble(q[3]), Double.parseDouble(q[4]), Double.parseDouble(q[5])); ALL.put(k.id, k);
                if ("acwo".indexOf(k.style) >= 0 && k.length() < 13.5 && k.half > .8 && k.length() > 3.2) { LAND.add(k.id); if (k.style == 'a' && k.length() > 6) HEAVY.add(k.id); }
            }
        } catch (Exception e) { throw new IllegalStateException(e); }
        JETS.addAll(List.of("su57", "f35b", "f22", "su35", "f16", "rafale", "typhoon", "mig29", "gripen", "j20", "f15", "su47", "su34", "fantom", "mig31", "su25", "a10", "f18", "f14", "mig21", "f117", "su57", "f22", "f35b"));
        BLADES.addAll(List.of("ka52", "mi28", "ah64", "mi24", "ka50", "ah1z", "ec665", "uh60", "mi8", "grom", "rah66", "uh1", "ch47", "ka32"));
    }
    private static Kind kind(String id) { Kind k = ALL.get(id); return k == null ? new Kind(id, 'a', -4, 4, 1.8, 3) : k; }
    /** On the ground, so many metres along its way. */
    private static Act land(Moment m, String key, String id, V3 p, double heading, double gone) { Act a = m.stand(key, id, p, turn(heading)); a.gone = gone; return a; }
    /** Parked on its own wheels: p is the ground below it. */
    private static Act parked(Moment m, String key, String id, V3 p, double heading) { Act a = m.act(key, id); a.parked(); a.q = turn(heading); a.p = p.add(v(0, a.cg > 0 ? a.cg : 2.1, 0)); return a; }
    /** Its two lamps, once it is known where the eye is: k how bright. */
    private static void lamps(Moment m, Act a, double k) {
        if (k <= 0) return; Kind c = kind(a.id); double up = Math.min(1.15, c.high * .36);
        for (int s = -1; s <= 1; s += 2) { V3 q = a.p.add(a.q.rot(v(s * c.half * .66, up, c.front - .08))), d = m.eye.sub(q); double far = d.len(), on = Math.max(0, a.q.forward().dot(d.mul(1 / Math.max(.1, far)))), deep = -d.dot(m.look.forward()), e = k * cl((deep - .9) / 2.6); if (e <= 0) continue;
            double dark = m.hour > 12700 && m.hour < 23000 ? 1 : 0; m.glow(q, (.16 + .0016 * far) * (1 + .5 * dark), LAMP, 1.2 * e); m.glow(q, (.55 + .016 * far) * (.35 + .65 * on) * (1 + .55 * dark), LAMP, (.55 + .5 * dark) * e * (.12 + .88 * on * on)); }
    }
    /** Dust that it leaves behind. */
    private static void dust(Moment m, Act a, double speed, double thick, int seed) {
        Kind c = kind(a.id); for (int i = 0; i < 5; i++) { double age = .12 + i * .24 + .08 * odd(seed, i), side = (odd(seed, i + 9) - .5) * 2 * c.half; V3 p = a.p.add(a.q.rot(v(side, .25 + age * 1.3, c.back + speed * age))); m.puff(p, .7 + 1.9 * age, thick * (1.25 - age) * .8); }
    }

    // ================================================================== the stone
    /** The plane its blocks end at so high up, on any of its four sides; rows are counted from the plinth. */
    static double plane(int row) { return Math.floor(MonoSet.half(row) - .5) + 1; }
    private static final int ROWS = (int) MonoSet.HIGH; private static final List<double[][]> VEINS = new ArrayList<>();
    static {
        for (int side = 0; side < 4; side++) for (int n = 0; n < 5; n++) {
            double[] x = new double[ROWS + 1], w = new double[ROWS + 1]; double at = (n - 2) * 3.0 + (odd(side, n) - .5) * 1.4, go = 0; int from = n % 2 == 0 ? 0 : (int) (8 + 22 * odd(side * 7, n)), to = (int) (ROWS - 4 - 26 * odd(side + 3, n * 3));
            for (int y = 0; y <= ROWS; y++) { int j = side * 1000 + n * 100 + y; go = go * .72 + (odd(j, 1) - .5) * .85 - at * .012; if (odd(j, 2) > .9) go = (odd(j, 3) - .5) * 2.1; at += go; double most = plane(Math.min(ROWS - 1, y)) * .60 - .4; at = Math.max(-most, Math.min(most, at)); x[y] = at; w[y] = y < from || y > to || side == 0 && y < 3 && Math.abs(at) < 2.9 ? 0 : (.08 + .17 * odd(j, 4)) * (1.25 - .75 * y / ROWS) * Math.min(1, (to - y) / 9.0) * Math.min(1, .30 + y / 17.0); }
            VEINS.add(new double[][]{{side}, x, w});
        }
    }
    /** The light about the veins that run past the eye: only where one is close to them. */
    private static void veil(Moment m, double k, double near) {
        double high = k * (ROWS + 10); if (k <= 0) return; for (double[][] q : VEINS) { if (q[0][0] != 0) continue; for (int r = 0; r < 26; r++) { double w = q[2][r]; if (w <= 0 || r > high) continue; double front = cl(1 - (high - r) / 9); V3 p = wall(0, q[1][r], r + .5, plane(r) + .22); m.glow(p, .55 + 3.2 * w, RED, (.20 + .30 * front) * (.45 + .55 * near)); } }
    }
    private static V3 wall(int side, double x, double up, double out) { return switch (side) { case 0 -> y(x, STEP + up, out); case 1 -> y(out, STEP + up, -x); case 2 -> y(-x, STEP + up, -out); default -> y(-out, STEP + up, x); }; }
    private static V3 away(int side) { return switch (side) { case 0 -> v(0, 0, 1); case 1 -> v(1, 0, 0); case 2 -> v(0, 0, -1); default -> v(-1, 0, 0); }; }
    /** Its veins burn as high as k says, its sign as bright as `mark`; `pulse`: how the blows go through it. */
    static void stone(Moment m, double k, double mark, double pulse, double time) {
        Ink i = m.ink; double high = k * (ROWS + 10); if (k > 0) {
            i.home(); i.on(Ink.PLAIN, y(0, 40, 15), true); int n = 0;
            for (double[][] q : VEINS) { int side = (int) q[0][0]; n++; for (int r = 0; r < ROWS; r++) {
                double w0 = q[2][r], w1 = q[2][r + 1]; if (w0 <= 0 || w1 <= 0 || r > high) continue; double d = plane(r) + .035, front = cl(1 - (high - r) / 9), glow = (.72 + .5 * pulse * Math.exp(-Math.pow((r - (time * 46 % (ROWS + 30))) / 9, 2)) + .25 * pulse) * (.85 + .15 * Math.sin(time * 3 + r * .3 + n)) + .9 * front * (k < 1 ? 1 : 0);
                V3 o = away(side); i.quad(wall(side, q[1][r] - w0, r, d), wall(side, q[1][r] + w0, r, d), wall(side, q[1][r + 1] + w1, r + 1, d), wall(side, q[1][r + 1] - w1, r + 1, d), o, shade(RED, glow));
                i.quad(wall(side, q[1][r] - w0 * .34, r, d + .01), wall(side, q[1][r] + w0 * .34, r, d + .01), wall(side, q[1][r + 1] + w1 * .34, r + 1, d + .01), wall(side, q[1][r + 1] - w1 * .34, r + 1, d + .01), o, shade(CORE, glow * (.7 + .6 * front)));
            } }
        }
        if (k > .5) for (int side = 0; side < 4; side++) for (int h = 5; h < 60; h += 13) m.light(wall(side, 0, h, plane(h) + 2.5), 12);
        if (mark > 0) for (int side = 0; side < 4; side++) sign(m, side, mark * (.85 + .35 * pulse));
        if (k > 0) for (int s = 0; s < 4; s++) { V3 o = away(s); m.glow(y(0, STEP + Math.min(high, 60) * .5, 0).add(o.mul(13)), 17, RED, .10 * cl(k * 2) * (.8 + .5 * pulse)); if (mark > 0) m.glow(wall(s, 0, MARK, plane(MARK) + .8), 7.5, RED, .30 * mark * (.8 + .6 * pulse)); }
    }
    private static final int MARK = 32;
    /** The sign of the house, its point up. */
    private static void sign(Moment m, int side, double k) {
        Ink i = m.ink; double d = plane(MARK) + .06, R = 5.3, t = .36; i.home(); i.on(Ink.PLAIN, wall(side, 0, MARK, d + 1), true); V3 o = away(side); int c = shade(RED, k * 1.1), h = shade(CORE, k);
        for (int n = 0; n < 6; n++) { double a = Math.PI / 2 + n * Math.PI / 3, b = a + Math.PI / 3; for (int q = 0; q < 2; q++) { double r0 = q == 0 ? R : R - t * .7, r1 = q == 0 ? R - 2 * t : R - t * 1.3; i.quad(wall(side, Math.cos(a) * r0, MARK + Math.sin(a) * r0, d + q * .01), wall(side, Math.cos(b) * r0, MARK + Math.sin(b) * r0, d + q * .01), wall(side, Math.cos(b) * r1, MARK + Math.sin(b) * r1, d + q * .01), wall(side, Math.cos(a) * r1, MARK + Math.sin(a) * r1, d + q * .01), o, q == 0 ? c : h); } }
        double[][] p = {{-2.15, -2.35}, {-2.15, 2.35}, {0, -.65}, {2.15, 2.35}, {2.15, -2.35}}; for (int n = 0; n < 4; n++) for (int q = 0; q < 2; q++) bar(i, side, p[n], p[n + 1], q == 0 ? .38 : .12, d + .02 + q * .01 + n * .002, o, q == 0 ? c : h);
    }
    private static void bar(Ink i, int side, double[] a, double[] b, double w, double d, V3 o, int c) { double dx = b[0] - a[0], dy = b[1] - a[1], l = Math.hypot(dx, dy), nx = -dy / l * w, ny = dx / l * w, ex = dx / l * w, ey = dy / l * w; i.quad(wall(side, a[0] + nx - ex, MARK + a[1] + ny - ey, d), wall(side, b[0] + nx + ex, MARK + b[1] + ny + ey, d), wall(side, b[0] - nx + ex, MARK + b[1] - ny + ey, d), wall(side, a[0] - nx - ex, MARK + a[1] - ny - ey, d), o, c); }

    // ------------------------------------------------------------------ the lines on the ground
    /** Everything that lies nearer to the stone than R: six ways outward, the ring, the letter. */
    static void lines(Moment m, double R, double k, double pulse, double time) {
        if (R < 20 || k <= 0) return; wide = Math.max(1, (m.eye.y - C.y) / 62); Ink i = m.ink; i.home(); i.on(Ink.PLAIN, y(0, 3, 40), true);
        for (int n = 0; n < 6; n++) { double a = Math.PI / 3 * n - Math.PI / 2, c = Math.cos(a), s = Math.sin(a); double ray = k * cl(1.6 - (m.eye.y - C.y) / 90); if (ray > .02) for (double r = 20.4; r < MonoSet.SIGN - 9; r += 5) if (r < R) strip(i, c * r, s * r, c * Math.min(R, r + 5), s * Math.min(R, r + 5), .13, flow(R, r, ray, pulse, time)); }
        for (int n = 0; n < 6; n++) path(i, MonoSet.RING[n], MonoSet.RING[(n + 1) % 6], R, k, pulse, time); for (int n = 0; n < 4; n++) path(i, MonoSet.LETTER[n], MonoSet.LETTER[n + 1], R, k, pulse, time);
    }
    /** How much wider than it is a line is drawn, so that it does not vanish from far above. */
    private static double wide = 1;
    private static double flow(double R, double r, double k, double pulse, double time) { double front = Math.exp(-(R - r) / 9), run = Math.exp(-Math.pow(((r - time * 95) % 120 + 120) % 120 / 16, 2)); return k * (.62 + .35 * pulse + 1.5 * front + .55 * run); }
    private static void path(Ink i, double[] a, double[] b, double R, double k, double pulse, double time) {
        double l = Math.hypot(b[0] - a[0], b[1] - a[1]), dx = (b[0] - a[0]) / l, dz = (b[1] - a[1]) / l; int n = (int) Math.round(l / 6);
        for (int j = 0; j < n; j++) { double s = l * j / n, e = l * (j + 1) / n, x = a[0] + dx * s, z = a[1] + dz * s, r = Math.hypot(x, z); if (r > R) continue; double g = flow(R, r, k, pulse, time), X = a[0] + dx * e, Z = a[1] + dz * e; strip(i, x, z, X, Z, .16, g); for (int q = -1; q <= 1; q += 2) { double o = q * (MonoSet.ROAD - .55); strip(i, x - dz * o, z + dx * o, X - dz * o, Z + dx * o, .09, g * .8); } }
    }
    private static void strip(Ink i, double x0, double z0, double x1, double z1, double w, double g) {
        double l = Math.hypot(x1 - x0, z1 - z0); if (l < .01) return; double nx = -(z1 - z0) / l, nz = (x1 - x0) / l; V3 o = v(0, 1, 0);
        for (int q = 0; q < 2; q++) { double e = (q == 0 ? w : w * .36) * wide, h = .03 + q * .012 + (wide - 1) * .05; i.quad(y(x0 + nx * e, h, z0 + nz * e), y(x1 + nx * e, h, z1 + nz * e), y(x1 - nx * e, h, z1 - nz * e), y(x0 - nx * e, h, z0 - nz * e), o, q == 0 ? shade(RED, g) : shade(CORE, g)); }
    }

    // ================================================================== those who wait
    /** Rows round the stone, all looking at it. wave: how far its light has come, and who it has reached burns his lamps. a0..a1 degrees, the south is ninety. */
    private void host(Moment m, double wave, double a0, double a1, double near) {
        int id = 0; for (int k = 0; k < 6; k++) {
            double R = 68 + 17.5 * k, gap = 13.5; int n = (int) Math.floor(Math.toRadians(a1 - a0) * R / gap);
            for (int i = 0; i < n; i++, id++) {
                double a = Math.toRadians(a0 + (i + .5) * (a1 - a0) / n), x = Math.cos(a) * R, z = Math.sin(a) * R; boolean way = false; for (int q = 0; q < 6; q++) { double w = Math.PI / 3 * q - Math.PI / 2; if (Math.cos(a - w) > 0 && Math.abs(Math.sin(a - w)) * R < 6.5) way = true; } if (way) continue;
                V3 p = y(x, 0, z); if (p.sub(m.eye).len() < near) continue; Act c = land(m, "h" + id, LAND.get((id * 37 + k * 11) % LAND.size()), p, heading(-x, -z), 0); lamps(m, c, cl((wave - R) / 6) * (.85 + .15 * odd(id, 3)));
            }
        }
    }
    /** The hour between night and day: blue, with mist over the plain. */
    private void dusk(Moment m, long hour, double thick) { m.hour = hour; m.ground = false; m.clouds = false; m.flat = C.y; if (thick > 0) { m.fogFrom = 30; m.fogTo = 560 / thick; m.fogRgb = 0x1C2740; m.fogSky = .45; } }
    private void day(Moment m, long hour) { m.hour = hour; m.ground = false; m.clouds = false; m.flat = C.y; }

    /** From the palm it runs into the stone: branches that grow. */
    private static void spread(Moment m, V3 o, double k) {
        if (k <= 0) return; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o.add(v(0, 0, 1)), true); for (int n = 0; n < 11; n++) { double a = n * 2 * Math.PI / 11 + .5 * odd(n, 1), x = Math.cos(a) * .09, h = Math.sin(a) * .09; int S = 15; for (int j = 0; j < S * k; j++) { double b = a + (odd(n, j + 20) - .5) * 1.7, l = .10 + .09 * odd(n, j + 50), X = x + Math.cos(b) * l, H = h + Math.sin(b) * l, w = .017 * (1.2 - j / (double) S), nx = -Math.sin(b) * w, ny = Math.cos(b) * w; double g = 1.1 * (1 - .5 * j / S); if (o.y + h < C.y + STEP + .03) break;
            for (int q = 0; q < 2; q++) { double e = q == 0 ? 1 : .4; i.quad(o.add(v(x + nx * e, h + ny * e, .004 * q)), o.add(v(X + nx * e, H + ny * e, .004 * q)), o.add(v(X - nx * e, H - ny * e, .004 * q)), o.add(v(x - nx * e, h - ny * e, .004 * q)), v(0, 0, 1), shade(q == 0 ? RED : CORE, g)); } x = X; h = H; a = b * .6 + a * .4; } }
    }

    // ================================================================== people
    static Doll rip() { return FeastShots.rip(); }
    /** He walks: n steps taken. */
    static Doll walk(Doll d, V3 at, double heading, double n, double k) {
        d.at(at, heading); double p = Math.sin(Math.PI * n), c = Math.cos(Math.PI * n); d.leg(true, 29 * p * k, 2, 0, 5 + 34 * k * Math.max(0, c)); d.leg(false, -29 * p * k, 2, 0, 5 + 34 * k * Math.max(0, -c)); d.arm(true, -25 * p * k, 5, 0, 14, 0); d.arm(false, 25 * p * k, 5, 0, 14, 0); d.hip = .5 * Math.abs(p) * k; d.lean = 3 * k; d.twist = -5 * p * k; return d;
    }
    private static void ink(Moment m, Doll d) { d.draw(m.ink); }
    private static void eyes(Moment m, Doll d, double k, V3 eye) { if (k <= 0) return; V3 e = eye.sub(d.face).norm().mul(.06); for (int s = -1; s <= 1; s += 2) { V3 o = d.face.add(d.gaze.rot(v(.117 * s, .055, 0))).add(e); m.glow(o, .055, 0xFF1830, 1.2 * k); m.glow(o, .24, 0xFF1830, .55 * k); } }

    // ================================================================== the film
    void write() {
        // ------------------------------------------------ it sleeps
        f.take("void", 12, "mono", (s, b, m) -> {
            dusk(m, 18000, .8); double t = ease(s / 4.7) * .55 + s / 4.7 * .45; see(m, y(lerp(1.6, .5, t), lerp(.55, 1.15, t), lerp(132, 63, t)), y(0, lerp(25, 31, t), 0), 0, f.lens(56, 74)); host(m, 0, 20, 160, 9); hand(m, s, .12);
            stone(m, .0001, 0, 0, s); m.glow(y(0, 52, -150), 120, 0x7FA6FF, .30); m.glow(y(0, 46, -120), 54, 0xC9DBFF, .26);
        });
        f.take("walker", 8, "mono", (s, b, m) -> {
            dusk(m, 21300, .9); double z = 33.5 - 1.55 * s; see(m, y(up ? .9 : 1.7, .62, z + lerp(3.1, 2.5, s / 3)), y(up ? 0 : -.5, up ? 9.5 : 5.0, 0), 0, f.lens(70, 90)); hand(m, s, .25);
            Doll d = walk(rip(), y(0, 0, z), 0, s * 2.05, 1); ink(m, d); stone(m, .0001, 0, 0, s); host(m, 0, 190, 350, 9); m.glow(y(0, 46, -150), 105, 0x8FB4FF, .30);
        });
        f.take("eyes", 4, "mono", (s, b, m) -> {
            dusk(m, 20600, .9); Doll d = rip(); d.at(y(0, STEP, 13.6), 0); d.headPitch = -7 + 5 * ease(b / 2.5); double on = b < 1 ? 0 : .55 + .45 * Math.exp(-(b - 1) * 1.3); if (b < 1) d.eyes = null; V3 e = y(.20 - .05 * s, STEP + 1.60, 13.6 - lerp(.86, .68, s / 1.5)); ink(m, d); see(m, e, d.face.add(v(0, up ? -.06 : -.01, 0)), 0, f.lens(38, 56)); hand(m, s, .12); eyes(m, d, on, e); host(m, 0, 40, 140, 9); m.glow(y(0, 2.4, 12.1), 1.1, RED, .25 * on);
        });
        f.take("touch", 8, "mono", (s, b, m) -> {
            dusk(m, 14500, .9); double run = b < 2 ? 0 : Math.pow(cl((b - 2) / 5.0), 1.6), mark = cl((b - 6) / .5), out = ease(cl((b - 2.7) / 5.3)); Doll d = rip(); double wall = plane(0); V3 palm = y(.34, STEP + 1.44, wall + .05); d.at(y(-.06, STEP, wall + .74), 0); d.handR = palm.add(v(.02, -.30 * (1 - cl(b / 1.5)), .40 * Math.pow(1 - cl(b / 1.7), 2))); d.headPitch = 2 + 16 * out; d.headYaw = 10 * (1 - out); d.lean = 4;
            // from his left, close to the stone: his face before it, the palm on it behind; then away and up
            V3 a = y(up ? -1.30 : -1.42, STEP + 1.50, wall + (up ? .34 : .28)), c = y(-9, 6, wall + 20), e = y(up ? 0 : -8, up ? 22 : 19, up ? 64 : 58), eye = bend(a, c, e, out); see(m, eye, bend(y(.10, STEP + 1.47, wall + .46), y(0, 5.5, wall), y(0, up ? 39 : 37, 4), ease(cl((b - 3.3) / 4.4))), 3 * (1 - out), lerp(f.lens(54, 74), f.lens(60, 76), out)); hand(m, s, .2); jolt(m, (b - 2) * SkyScript.BEAT, .9); jolt(m, (b - 6) * SkyScript.BEAT, 1.1);
            ink(m, d); stone(m, b < 2 ? 0 : .03 + run, mark, b > 6 ? beat(b) : .2, s); spread(m, palm.add(v(0, 0, -.02)), cl((b - 1.9) / 1.6)); if (b > 1.9) { double g = Math.exp(-(b - 1.9) * .9); m.glow(palm.add(v(0, 0, .1)), .20 + .7 * g, CORE, .8 * g + .2); m.glow(palm.add(v(0, 0, .2)), 1.5, RED, .5 * g + .15); eyes(m, d, cl((b - 1.9) * 2), m.eye); } lines(m, b > 6 ? 20 + (b - 6) * 11 : 0, 1, beat(b), s); host(m, 0, 20, 160, 14); veil(m, b < 2 ? 0 : .03 + run, 1 - out);
        });
        f.take("wave", 4, "mono", (s, b, m) -> {
            dusk(m, 20600, .8); double R = 26 + 190 * Math.pow(b / 3.6, 1.3); see(m, y(up ? 5 : 9, lerp(11, 15, b / 4), 33), y(up ? -2 : -4, lerp(2, -1, b / 4), 104), lerp(-3, 1, b / 4), f.lens(56, 74)); hand(m, s, .25); host(m, R, 8, 172, 12); lines(m, R, 1.25, beat(b), s); ring(m, R, cl(1.3 - b / 4.4)); jolt(m, s, .8); m.glow(y(0, 3, 40), 30, RED, .05);
        });
        // ------------------------------------------------ and they wake, one on every second beat
        f.take("tank", 2, "mono", (s, b, m) -> {
            dusk(m, 20200, .8); V3 p = y(60, 0, 120); double on = b < .5 ? 0 : 1; see(m, p.add(v(up ? 1.2 : 2.2, .95, -(6.9 - 1.1 * s))), p.add(v(-.35, 1.45, 0)), -2, f.lens(56, 76)); Act a = land(m, "w0", "t14", p.add(v(.02 * Math.sin(s * 90) * on, .012 * Math.sin(s * 77) * on, 0)), 0, 0); a.ch(4, lerp(.85, .05, ease(b / 1.9))).ch(5, .03); lamps(m, a, on); hand(m, s, .2); jolt(m, (b - .5) * SkyScript.BEAT, .7);
            land(m, "w1", "t90m", p.add(v(-6.2, 0, 1.5)), 0, 0); land(m, "w2", "leopard2a7", p.add(v(6.4, 0, 2)), 0, 0); lamps(m, m.get("w1"), b < 1 ? 0 : 1); lamps(m, m.get("w2"), b < 1.5 ? 0 : 1); stone(m, 1, 1, beat(b), s);
        });
        f.take("jet", 2, "mono", (s, b, m) -> {
            dusk(m, 15000, .8); V3 p = y(-62, 0, 118); double on = b < .5 ? 0 : 1; Act a = parked(m, "w3", "su57", p, 40); a.v[SkyScript.CANOPY] = 1 - ease(b / 1.5); a.v[SkyScript.ENGINE] = 1; a.v[SkyScript.AB] = on * .8; see(m, a.at(up ? 4.2 : 6.0, -.35 + .3 * s, 15.5 - 2 * s), a.at(.2, .6, 3), 3, f.lens(48, 66)); hand(m, s, .2);
            for (int k = -1; k <= 1; k += 2) { m.glow(a.at(k * .9, -1.1, 6.6), .12, LAMP, 1.2 * on); m.glow(a.at(k * .9, -1.1, 6.6), .7, LAMP, .3 * on); } stone(m, 1, 1, beat(b), s);
        });
        f.take("blades", 2, "mono", (s, b, m) -> {
            dusk(m, 20600, .8); V3 p = y(66, 0, 96); Act a = land(m, "w4", "ka52", p, 330, 0); a.ch(4, .15 + .85 * ease(b / 2)).ch(5, 1); see(m, p.add(a.q.rot(v(up ? 1.6 : 2.6, .9, -8.8 + s))), p.add(v(0, up ? 3.3 : 2.9, 0)), 5, f.lens(58, 78)); hand(m, s, .25); m.glow(p.add(a.q.rot(v(0, 1.2, -5.6))), .2, LAMP, 1); m.glow(p.add(a.q.rot(v(0, 1.2, -5.6))), 1.3, LAMP, .6); stone(m, 1, 1, beat(b), s);
        });
        f.take("post", 2, "feastsea", (s, b, m) -> {          // the bridge of the carrier, its screens over the night
            Act a = carrier(m, s + 3, 20000); see(m, a.p.add(a.q.rot(v(up ? 14.0 : 13.7, 24.05, 3.2 - 2.4 * s))), a.p.add(a.q.rot(v(14.25, 23.45, -8))), -2, f.lens(64, 84)); hand(m, s, .3); jolt(m, s, .8);
        });
        f.take("edge", 2, "feastsea", (s, b, m) -> {
            m.hour = 20500; m.flat = SEA.y; V3 ship = SEA.add(v(0, 0, 0)); Act a = m.stand("ship", "admiral", ship, lie(0, 0, 0)); a.ch(4, 1).ch(7, 7).ch(26, 1); V3 o = ship; double go = b / 1.5; see(m, o.add(v(-11.2, DECK + 1.25, 66 - 9 * s)), o.add(v(-4, DECK + (up ? 9 : 4.5), -40)), 0, f.lens(58, 78)); hand(m, s, .2);
            for (int k = 0; k < 34; k++) { double z = 74 - 4.4 * k, on = cl((go * 40 - k) / 1.5); if (on <= 0) continue; for (int q = -1; q <= 1; q += 2) { V3 w = o.add(v(q < 0 ? (z < 12 ? -22.5 : -16) : 17.2, DECK + .12, z)); m.glow(w, .22, k % 4 == 0 ? 0xFFB050 : COLD, 1.1 * on); m.glow(w, 1.2, k % 4 == 0 ? 0xFFB050 : COLD, .45 * on); } }
        });
        f.take("street", 2, "mono", (s, b, m) -> {
            dusk(m, 20800, .8); String[] id = {"vega", "bizon", "vihr", "taiga", "tigr"}; V3 p = y(-64, 0, 92); see(m, p.add(v(-8.6 + 5.5 * s, .48, -3.5)), p.add(v(-2 + 5 * s, .78, 1.5)), 2, f.lens(50, 70)); for (int i = 0; i < 5; i++) { Act a = land(m, "s" + i, id[i], p.add(v(-5.6 + 2.9 * i, 0, 1.6 + .7 * (i % 2))), 340, 0); double on = b < .3 + .3 * i ? 0 : 1; a.ch(29, on); lamps(m, a, on); } hand(m, s, .25); stone(m, 1, 1, beat(b), s);
        });
        // ------------------------------------------------ they come
        f.take("roll", 8, "mono", 1, this::roll, null);
        f.take("rail", 4, "mono", 1, this::rail, null);
        f.take("lift", 4, "feastsea", 1, this::lift, null);
        f.take("throw", 4, "feastsea", 1, this::launch, null);
        f.take("swarm", 4, "mono", 1, this::swarm, null);
        f.take("hold", 4, "mono", 1, this::hold, null);
        f.take("whale", 4, "feastsea", 1, this::whale, null);
        f.take("giant", 4, "mono", 1, this::giant, null);
        f.take("pilot", 4, "mono", 1, this::pilot, null);
        f.take("rider", 4, "mono", 1, this::rider, null);
        f.take("drift", 4, "mono", 1, this::drift, null);
        f.take("tubes", 4, "mono", 1, this::tubes, null);
        f.take("line", 8, "mono", 1, this::line, null);
        f.take("hush", 4, "mono", 1, this::hush, null);
        // ------------------------------------------------ the blow
        f.take("volley", 8, "mono", 1, this::volley, null);
        f.take("salvo", 4, "mono", 1, this::salvo, null);
        f.take("dive", 4, "mono", 1, this::dive, null);
        f.take("leap", 4, "mono", .6, this::leap, null);
        f.take("cobra", 4, "mono", 1, this::cobra, null);
        f.take("fleet", 4, "feastsea", 1, this::fleet, null);
        f.take("boom", 4, "feastsea", 1, this::boom, null);
        f.take("ride", 4, "mono", 1, this::ride, null);
        f.take("veins", 4, "mono", 1, this::streams, null);
        f.take("sign", 24, "mono", 1, this::rise, null);
        f.take("links", 16, "mono", 1, this::rest, null);
    }
    static V3 bend(V3 a, V3 b, V3 c, double t) { return mix(mix(a, b, t), mix(b, c, t), t); }
    /** A ring of light that runs over the ground. */
    private static void ring(Moment m, double R, double k) {
        if (k <= 0) return; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, y(0, 3, 40), true); int n = 72; for (int q = 0; q < n; q++) { double a = q * 2 * Math.PI / n, b = (q + 1) * 2 * Math.PI / n; for (int l = 0; l < 2; l++) { double r0 = R - (l == 0 ? 1.0 : .35), r1 = R + (l == 0 ? .5 : .15), h = .06 + l * .01; i.quad(y(Math.cos(a) * r0, h, Math.sin(a) * r0), y(Math.cos(b) * r0, h, Math.sin(b) * r0), y(Math.cos(b) * r1, h, Math.sin(b) * r1), y(Math.cos(a) * r1, h, Math.sin(a) * r1), v(0, 1, 0), shade(l == 0 ? RED : CORE, 1.3 * k)); } }
    }

    // ------------------------------------------------------------------ out of the rising sun
    private void roll(double s, double b, Moment m) {
        day(m, 9900); m.fogFrom = 90; m.fogTo = 900; m.fogRgb = 0xE2C4A4; m.fogSky = .12; double V = 15.5; String[][] rows = {{"abramsx", "t90m", "leopard2a7", "t14", "k2", "challenger3", "leclerc", "merkava4"}, {"bmp3", "puma", "cv90", "terminator", "lynx", "kurganets", "btr82", "stryker"}, {"tigr", "buk", "pantsir", "msta", "pzh2000", "s400", "himars", "humvee"}, {"is3", "t34", "sherman", "tiger2", "maus", "kv2", "panther", "t35"}, {"kolos", "granit", "kaplya", "pozharka", "marshrut", "taran", "dalny", "zhuravl"}};
        V3 eye = y(66, lerp(.95, 1.25, s / 3), 0); see(m, eye, y(120, lerp(2.2, 3.4, s / 3), 0), 0, f.lens(50, 74));
        for (int r = 0; r < rows.length; r++) for (int i = 0; i < 8; i++) { double z = (i - 3.5) * 9.3, x = 104 + 15.5 * r + 2.2 * odd(r, i) + (Math.abs(i - 3.5) > 2 ? 3 : 0) - V * s; Act a = land(m, "r" + r + "_" + i, rows[r][i], y(x, .025 * Math.sin(s * 31 + i * 2 + r), z), 270 + 1.2 * Math.sin(s * 2 + i), V * s + i); a.ch(4, 0); if (a.p.x - C.x > 40) { lamps(m, a, .9); dust(m, a, V, .34, r * 8 + i); } }
        String[] j = {"su57", "f35b", "f22"}; for (int i = 0; i < 3; i++) { Act a = m.act("rj" + i, j[i]); a.p = y(66 + 165 * (1.95 - s) + (i == 0 ? 0 : 22), 24 + 3 * i, (i == 0 ? 0 : i == 1 ? -19 : 19)); a.q = lie(270, 1, 0); a.v[SkyScript.AB] = 1; a.wet(5, .5); }
        hand(m, s, .25); jolt(m, s, 1.0); jolt(m, s - 1.9, 1.5); jolt(m, s - 2.62, 1.2);
    }
    /** Along the road on the eastern side: one on every beat, and the eye runs against them. */
    private void rail(double s, double b, Moment m) {
        day(m, 2100); String[] id = {"t80bvm", "taxi", "s400", "kolos", "humvee", "t34", "marshrut", "pantsir", "granit"}; double x = MonoSet.RING[1][0], V = 19, gap = 13.6, cam = 38 + 17.5 * s;
        see(m, y(x + (up ? 8.4 : 7.2), 1.35, cam), y(x - 30, up ? 6.2 : 3.6, cam - 6), 1.5, f.lens(58, 78)); for (int i = 0; i < id.length; i++) { double z = 30 + gap * i - V * s; if (i == 2) z += 1.5; Act a = land(m, "a" + i, id[i], y(x - 2.5, 0, z), 0, V * s + i * 3); a.ch(29, 1); lamps(m, a, .8); dust(m, a, V, .25, i); }
        stone(m, 1, 1, beat(b), s); host2(m, s); hand(m, s, .4); jolt(m, s, .5);
    }
    /** Something in the distance that moves as well. */
    private void host2(Moment m, double s) { for (int i = 0; i < 12; i++) { double z = -70 + 13 * i - 12 * s; land(m, "b" + i, HEAVY.get((i * 7 + 3) % HEAVY.size()), y(-MonoSet.LETTER[4][0] * 0 + 66, 0, z), 0, 12 * s); } }

    // ------------------------------------------------------------------ on the sea
    private static Act carrier(Moment m, double s, long hour) { m.hour = hour; m.flat = SEA.y; m.ground = true; Act a = m.stand("ship", "admiral", SEA.add(v(0, 0, -7 * s)), lie(0, .4 * Math.sin(s * .8), .6 * Math.sin(s * .6))); a.ch(4, 1).ch(7, 7).ch(26, 1); return a; }
    /** Up out of the hangar into the morning, beside the wheels of a fighter. */
    private void lift(double s, double b, Moment m) {
        Act a = carrier(m, s, 9000); double k = 1 - ease(cl((s + .05) / 1.45)), yy = DECK - 8.2 * k; a.ch(28, k); Act j = m.act("lj", "gripen"); j.parked(); j.p = a.p.add(a.q.rot(v(12.2, yy + j.cg, -20))); j.q = a.q; j.v[SkyScript.CANOPY] = 0; j.v[SkyScript.ENGINE] = 1;
        V3 eye = a.p.add(a.q.rot(v(up ? 9.0 : 7.5, yy + .75, up ? -29.5 : -28.6))); see(m, eye, a.p.add(a.q.rot(v(12.6, yy + lerp(2.6, 3.6, s / 1.5), -18))), -3, f.lens(66, 86)); hand(m, s, .3); jolt(m, s, .6); jolt(m, s - 1.38, .9);
    }
    /** Thrown off the bow; the shield stands in the fire behind him. */
    private void launch(double s, double b, Moment m) {
        Act a = carrier(m, s + 9, 3000); a.ch(100, 1); double t = Math.max(0, s - .12), z = 9 - 31 * t * t - 9 * t; double yy = DECK + (z < -46 ? 4.6 * Math.pow((-46 - z) / 34, 2) : 0); double nose = z < -46 ? Math.toDegrees(Math.atan(2 * 4.6 * (-46 - z) / (34 * 34))) : 0; if (z < -79.5) yy = 17.8 + (-79.5 - z) * .12;
        Act j = m.act("tj", "f35b"); j.parked(); j.p = a.p.add(a.q.rot(v(5, yy + j.cg, z))); j.q = a.q.mul(lie(0, Math.min(nose, 14), 0)); j.v[SkyScript.AB] = 1; j.v[SkyScript.ENGINE] = 1; V3 tail = j.at(0, .2, -7.5); m.glow(tail, 3.2, 0xFFB060, .55); for (int i = 0; i < 9; i++) { double r = odd(i, 7); m.puff(a.p.add(a.q.rot(v(5 + (r - .5) * 7, DECK + .8 + 5 * r * cl(s * 2), 20 + 3 * r + 6 * odd(i, 5)))), 1.5 + 2.5 * cl(s), .25); }
        Act w = m.act("tk", "su57"); w.parked(); w.p = a.p.add(a.q.rot(v(-5, DECK + w.cg, 12))); w.q = a.q; w.v[SkyScript.AB] = .7;
        see(m, a.p.add(a.q.rot(v(up ? .2 : -1.6, DECK + 1.05, -25 - 8 * s))), a.p.add(a.q.rot(v(5.2, Math.max(DECK + 1.9, yy + 1.5), lerp(z, z - 5, .5)))), -2, f.lens(56, 78)); hand(m, s, .35); jolt(m, s - .1, 1.2);
    }
    /** Out of the deep with her nose up. */
    private void whale(double s, double b, Moment m) {
        m.hour = 3400; m.flat = SEA.y; m.ground = true; double k = s * .62; V3 o = SEA.add(v(300, 0, 0)); double go = 15 * k, nose = lerp(33, 17, ease(k)); Act a = m.stand("sub2", "varshavyanka", o.add(v(go * .8, -17 + 19 * ease(k * 1.02), 0)), lie(90, nose, 0)); a.ch(4, 1).ch(7, 10); see(m, o.add(v(46, 2.3, up ? 46 : 38)), o.add(v(20 + go * .8, 9.5 + 3 * k, 0)), 0, f.lens(50, 66)); hand(m, s, .2); jolt(m, s, .7); foam(m, s, o);
    }
    /** Where the water cuts her at this moment: how far along, how steep she stands, how deep her middle lies, how far that has come. */
    private static double[] cut(double s) { double k = s * .62, go = 12 * k, nose = Math.toRadians(lerp(33, 17, ease(k))), y = -17 + 19 * ease(k * 1.02), d = Math.max(-26, Math.min(33, -y / Math.sin(nose))); return new double[]{go + d * Math.cos(nose), nose, go}; }
    /** The water she throws up, every cloud of it by its own arc: the same picture whoever draws it. */
    private static void foam(Moment m, double s, V3 o) {
        for (int i = 0; i < 760; i++) {                                                             // up where she comes out
            double born = -.3 + 1.8 * odd(i, 11), t = s - born; if (t < 0 || t > 1.3) continue; double[] q = cut(Math.max(0, born)); int side = i % 2 == 0 ? 1 : -1; double y = .2 + (5.5 + 15 * Math.pow(odd(i, 13), 1.5)) * t - 9.5 * t * t; if (y < -.3) continue;
            m.puff(o.add(v(q[0] + 2.5 - 11 * odd(i, 12) + (4 + 5 * odd(i, 15)) * t, y, side * (2.4 + 1.8 * odd(i, 16) + (1.5 + 6 * odd(i, 14)) * t))), .6 + 2.0 * t, .55 * Math.pow(1 - t / 1.3, .7));
        }
        for (int i = 0; i < 300; i++) {                                                             // and off her sides, back into the sea
            double born = -.2 + 1.7 * odd(i, 21), t = s - born; if (t < 0 || t > .8) continue; double[] q = cut(Math.max(0, born)); double d = 27 * odd(i, 22), X = q[0] + d * Math.cos(q[1]); if (X > q[2] + 35 * Math.cos(q[1])) continue; double y = d * Math.sin(q[1]) + 1 - 1.2 * t - 7 * t * t; if (y < 0) continue;
            m.puff(o.add(v(X + 7 * t, y, (i % 2 == 0 ? 1 : -1) * (3.3 + 1.2 * t))), .3 + .9 * t, .30 * (1 - t / .8));
        }
        double[] q = cut(s); for (int i = 0; i < 90; i++) m.puff(o.add(v(q[0] + 4 - 26 * odd(i, 31), .15, (i % 2 == 0 ? 1 : -1) * (2.5 + 4.5 * odd(i, 32)))), 1.0 + 1.1 * odd(i, 33), .34);
    }
    /** Everything that swims. */
    private void fleet(double s, double b, Moment m) {
        Act a = carrier(m, s + 20, 2600); V3 o = a.p; String[] id = {"gorshkov", "karakurt", "karakurt", "zubr", "varshavyanka", "lazur", "raptor", "raptor", "raptor", "burlak", "rybak"}; double[][] at = {{-85, -45}, {75, -75}, {110, 30}, {-120, 40}, {55, 15}, {-60, 60}, {-34, -105}, {18, -125}, {42, -112}, {80, 85}, {-95, 105}};
        for (int i = 0; i < id.length; i++) { double lo = id[i].equals("zubr") ? .3 : 0; Act c = m.stand("f" + i, id[i], o.add(v(at[i][0], lo, at[i][1] - (i > 5 && i < 9 ? 9 * s : 0))), lie(Math.sin(i) * 2, 1.2 * Math.sin(s + i) + (i > 5 && i < 9 ? 4 : 0), 1.5 * Math.sin(s * .9 + i))); c.ch(4, 1).ch(7, 12).ch(26, 1); }
        String[] h = {"ka52", "mi28", "ah64"}; for (int i = 0; i < 3; i++) { Act c = m.stand("fh" + i, h[i], o.add(v(-22 + 26 * i, 42 + 4 * i, -150 + 60 * s + 12 * i)), lie(180, -9, 0)); c.ch(4, 1).ch(5, 1).ch(7, 0); }
        see(m, o.add(v(lerp(70, 28, s / 1.5), lerp(58, 44, s / 1.5), -235 + 42 * s)), o.add(v(-6, 8, 0)), -6 + 4 * s, f.lens(52, 76)); hand(m, s, .2); jolt(m, s, .6);
    }
    /** Three of them through the sound, past the bridge. */
    private void boom(double s, double b, Moment m) {
        Act a = carrier(m, s + 26, 2600); String[] id = {"su35", "fantom", "typhoon"}; double T = .62; for (int i = 0; i < 3; i++) { Act j = m.act("bj" + i, id[i]); double x = 330 * (T + .09 * i - s); j.p = a.p.add(v(-17 - 11 * i, DECK + 13 + 5 * i, -x)); j.q = lie(180, 1, i == 0 ? 0 : 12 * i); j.v[SkyScript.AB] = 1; j.wet(5, 1); j.cone = Math.exp(-Math.pow((s - T - .09 * i) / .20, 2)); }
        see(m, a.p.add(a.q.rot(v(9.0, 21.2, -3.5))), a.p.add(v(-17, DECK + 11, lerp(-62, 78, ease(cl((s - .18) / 1.05))))), 3, f.lens(66, 86)); hand(m, s, .3); jolt(m, s - T, 2.2); jolt(m, s - T - .18, 1.3);
    }

    // ------------------------------------------------------------------ in the air over the plain
    private void swarm(double s, double b, Moment m) {
        day(m, 2600); stone(m, 1, 1, beat(b), s); see(m, y(up ? 4 : 6, 15 + 2 * s, 128), y(0, up ? 31 : 27, 0), 0, f.lens(58, 78)); for (int i = 0; i < 12; i++) { double side = i % 2 == 0 ? 1 : -1, x = side * (13 + 9.5 * (i / 2) % 31), z = -38 + 17 * (i / 2) * .8 + 76 * s + 9 * odd(i, 2), h = 15 + 24 * odd(i, 3); Act a = m.stand("sw" + i, BLADES.get(i % BLADES.size()), y(x + side * 4 * s, h, z), lie(180 + side * 5, -13, side * 7)); a.ch(4, 1).ch(5, 1).ch(7, 0); lampsAir(m, a); }
        for (int i = 0; i < 14; i++) m.puff(y((odd(i, 1) - .5) * 90, 1 + 2 * odd(i, 2), 60 + 60 * odd(i, 3)), 3 + 3 * odd(i, 4), .16); hand(m, s, .3); jolt(m, s, .6);
    }
    private static void lampsAir(Moment m, Act a) { V3 q = a.p.add(a.q.rot(v(0, 1.0, -5))); double far = q.sub(m.eye).len(); if (q.sub(m.eye).dot(m.look.forward()) > 4) { m.glow(q, .2 + .002 * far, LAMP, .9); m.glow(q, 1 + .012 * far, LAMP, .28); } }
    /** The largest there is, over one's head. */
    private void giant(double s, double b, Moment m) {
        day(m, 2600); double z = -78 + 118 * s; Act a = m.act("big", "an225"); a.parked(); a.p = y(3, 25 - 3 * s, z); a.q = lie(180, 3.5, 0); a.v[SkyScript.GEAR] = 1; a.v[SkyScript.FLAPS] = 1; for (int i = 0; i < 10; i++) { Act c = land(m, "g" + i, HEAVY.get((i * 5 + 9) % HEAVY.size()), y(i % 2 == 0 ? -9 : 11, 0, 44 + 12.5 * (i / 2) - 12 * s), 0, 12 * s); dust(m, c, 12, .22, i); }
        stone(m, 1, 1, beat(b), s); V3 eye = y(up ? 0 : 1.5, 1.5, 74); see(m, eye, mix(y(0, 30, -10), y(3, 46, 78), ease(cl((s - .25) / 1.2))), 0, f.lens(74, 96)); hand(m, s, .3); jolt(m, s - .9, 1.6); for (int i = 0; i < 16; i++) m.puff(y((odd(i, 1) - .5) * 60, .8 + 3 * odd(i, 2) * s, 62 + 40 * odd(i, 3)), 1.5 + 3 * odd(i, 4), .2 * cl(s * 2 - .8));
    }
    /** He flies it himself. */
    private void pilot(double s, double b, Moment m) {
        day(m, 8600); SkyScript.Way w = t -> y(-34 + 9 * t + 7 * Math.sin(t * 1.3), 64 + 5 * t, 62 + 78 * t); Act a = m.act("pj", "su57"); SkyScript.glide(a, w, s, .5, 2); a.v[SkyScript.AB] = 1; a.wet(6, .8); Act r = m.act("rip", "rip"); r.in = "pj"; r.p = a.p; for (int i = 0; i < 2; i++) { Act c = m.act("pw" + i, i == 0 ? "f22" : "su47"); double q = i == 0 ? -1 : 1; SkyScript.glide(c, t -> w.at(t - .16).add(v(q * 17, q * 2.5, 0)), s, .5, 2); c.v[SkyScript.AB] = 1; c.wet(5, .6); }
        stone(m, 1, 1, beat(b), s); see(m, a.at(up ? .8 : 1.7, 2.1, 9.6 - .7 * s), a.at(-.1, 1.25, 4.6), 0, f.lens(46, 64)); m.look = m.look.mul(Quat.axisAngle(v(0, 0, 1), Math.toRadians(-4 + 6 * s))).normalize(); hand(m, s, .3);
    }
    private void dive(double s, double b, Moment m) {
        day(m, 2800); stone(m, 1, 1, beat(b), s); String[] id = {"su35", "rafale", "f16", "mig29", "f18"}; for (int i = 0; i < 5; i++) { int k = i; SkyScript.Way w = t -> y(-150 + 12 * k + 205 * (t - .10 * k), 92 - 74 * Math.sin(Math.min(1.5, Math.max(0, (t - .1 * k) * 1.02))) + 70 * Math.pow(Math.max(0, t - .1 * k - .85), 2) + 4 * k, 46 + 11 * k - 8 * t); Act a = m.act("dj" + i, id[i]); SkyScript.glide(a, w, s, .4, 0); a.v[SkyScript.AB] = 1; a.wet(5, 1); a.cone = .8 * Math.exp(-Math.pow((s - .9 - .1 * i) / .16, 2)); }
        for (int i = 0; i < 5; i++) for (int k = 0; k < 6; k++) { double t0 = .35 + .1 * i + .09 * k; if (s > t0) m.flare(y(-150 + 12 * i + 205 * (t0 - .1 * i), 92 - 74 * Math.sin(Math.min(1.5, (t0 - .1 * i) * 1.02)) + 4 * i, 46 + 11 * i), v(90, -8, (k % 2 == 0 ? 24 : -24)), s - t0); }
        see(m, y(30, 9, 116), y(lerp(-60, 62, ease(s / 1.35)), lerp(46, 26, ease(s / 1.1)), 44), lerp(-6, 8, s / 1.5), f.lens(56, 74)); hand(m, s, .3); jolt(m, s - .9, 1.9); jolt(m, s - 1.1, 1.4);
    }
    /** Upright on his tail before the stone. */
    private void cobra(double s, double b, Moment m) {
        day(m, 3200); stone(m, 1, 1, beat(b), s); double k = Math.sin(Math.PI * cl(s / 1.35)), x = -46 + 88 * s - 16 * s * s; Act a = m.act("cj", "su57"); a.p = y(x, 52 + 7 * k, 30); a.q = lie(90, 4 + 104 * Math.pow(k, 1.3), 0); a.v[SkyScript.AB] = 1; a.wet(6, 1); a.mist = 1 + k; for (int i = 0; i < 30; i++) { double t = i / 30.0; V3 p = a.at((odd(i, 1) - .5) * 9, 1 + 2 * odd(i, 2), 3 - 11 * t); m.puff(p, 1 + 1.6 * t, .22 * k); }
        see(m, y(up ? 18 : 24, 47, 66), y(x * .8, 54 + 4 * k, 26), -4, f.lens(52, 70)); hand(m, s, .25); jolt(m, s - .35, 1);
    }

    // ------------------------------------------------------------------ over the plain
    /** Out of the belly of the great air cushion, down her ramp, towards the stone. */
    private void hold(double s, double b, Moment m) {
        day(m, 2600); V3 p = y(0, .05, 118); Act z = m.stand("zub", "zubr", p, turn(0)); z.ch(4, 1).ch(21, 1); String[] id = {"t14", "bmp3", "t90m", "tigr", "bmp3"}; for (int i = 0; i < 5; i++) { double d = -19 + 12.5 * i - 12.5 * s, yy = 3.22; if (d < -25) { double t = cl((-25 - d) / 10.5); yy = 3.22 * (1 - t); } double nose = d < -25 && d > -35.5 ? -17 : 0; Act a = m.stand("z" + i, id[i], p.add(v(i % 2 == 0 ? -2.7 : 2.7, yy, d)), lie(0, nose, 0)); a.gone = 12.5 * s; a.ch(4, 0); lamps(m, a, .7); }
        stone(m, 1, 1, beat(b), s); see(m, p.add(v(up ? .4 : 1.2, 6.9 - .7 * s, 13.5 - 11 * s)), p.add(v(0, 5.4, -30)), 0, f.lens(66, 84)); hand(m, s, .3); jolt(m, s, .6);
    }
    /** On two wheels through the dust. */
    private void rider(double s, double b, Moment m) {
        day(m, 3300); double V = 27, z = -V * s; V3 p = y(MonoSet.LETTER[4][0] + 1.5, 0, 66 + z); double bank = 9 * Math.sin(s * 2.4 + .4), wheelie = 15 * Math.exp(-Math.pow((s - .95) / .32, 2)); Quat q = lie(2.5 * Math.cos(s * 2.4), wheelie, bank); Act a = m.stand("moto", "kometa", p.add(v(0, .28 * wheelie / 15, 0)), q); a.gone = V * s; a.ch(29, 1);
        Doll d = rip(); d.p = p.add(v(0, .28 * wheelie / 15, 0)).add(q.rot(v(0, .86 - 12 * .0586, .30))); d.q = q; d.hip = 0; d.lean = 38; d.headPitch = 30; d.handR = p.add(q.rot(v(.30, 1.16, -.46))); d.handL = p.add(q.rot(v(-.30, 1.16, -.46))); d.footR = p.add(q.rot(v(.20, .40, .42))); d.footL = p.add(q.rot(v(-.20, .40, .42))); ink(m, d); String[] id = {"enduro", "quad"};
        for (int i = 0; i < 6; i++) { String k = List.of("bizon", "vihr", "vega", "bars", "tigr", "skorpion").get(i); Act c = land(m, "ri" + i, k, p.add(v(i % 2 == 0 ? -4.6 : 4.4, 0, 9 + 6.5 * (i / 2) + 1.5 * Math.sin(s * 2 + i))), 1.5 * Math.sin(s * 3 + i), V * s); c.ch(29, 1); lamps(m, c, .9); dust(m, c, V, .32, i); }
        see(m, p.add(v(up ? 1.2 : 2.3, .62 + .25 * s, -3.6 - .5 * s)), p.add(v(-.1, .98, .5)), -5, f.lens(52, 74)); lamps(m, a, .8); eyes(m, d, 1, m.eye); hand(m, s, .5);
    }
    /** The fire at the mouth of a gun: a ball, a tongue along the barrel and two wings out of the brake. g: 1 when it is young, then down to nothing. */
    private static void blast(Moment m, V3 p, V3 dir, double size, double g) {
        V3 side = dir.cross(v(0, 1, 0)).norm(); m.glow(p.add(dir.mul(.5 * size)), size * (1.1 + .7 * g), 0xFFF2D0, g); for (int k = 1; k < 6; k++) m.glow(p.add(dir.mul(size * (.5 + .72 * k))), size * (1.35 - .19 * k), k < 3 ? 0xFFDC98 : 0xFF9A48, g * (1 - .15 * k));
        for (int q = -1; q < 2; q += 2) for (int k = 1; k < 3; k++) m.glow(p.add(side.mul(q * .8 * k * size)).add(dir.mul(-.12 * k * size)), size * (.95 - .22 * k), 0xFFC070, .85 * g); m.glow(p.add(dir.mul(size)), 3.2 * size * Math.min(1, g) + 1, 0xFFB45A, .34 * g);
    }
    /** A rocket on its way: a white head, a tongue of fire, and the smoke it leaves, from where it was let go up to here. */
    private static void rocket(Moment m, V3 from, V3 w, double d, double r, int seed) {
        V3 p = from.add(w.mul(d)); m.glow(p, r * 1.2, 0xFFF6E2, 1); for (int k = 1; k < 7; k++) m.glow(p.sub(w.mul(r * 1.3 * k)), r * (1.25 - .14 * k), k < 3 ? 0xFFD08A : 0xFF8A3C, .9 - .12 * k); m.glow(p, r * 4.2, 0xFF9040, .30);
        int n = 9; double long_ = Math.min(d, 150); V3[] t = new V3[n]; for (int k = 0; k < n; k++) { double u = long_ * k / (n - 1.0); t[k] = p.sub(w.mul(r * 5 + u)).add(v((odd(seed, k) - .5) * .018 * u, .012 * u + (odd(seed, k + 9) - .5) * .014 * u, 0)); } m.trail(.35, 1.0 + .022 * long_, .62, t);
    }
    /** Round the water sideways. */
    private void drift(double s, double b, Moment m) {
        day(m, 3600); stone(m, 1, 1, beat(b), s); String[] id = {"bizon", "taxi", "vihr", "patrol"}; for (int i = 0; i < 4; i++) { double R = 41.5 + 1.6 * (i % 2), an = Math.toRadians(62 - 34 * s + 13.5 * i), x = Math.cos(an) * R, z = Math.sin(an) * R, h = heading(Math.sin(an), -Math.cos(an)) - 36 - 4 * Math.sin(s * 5 + i); Act a = land(m, "d" + i, id[i], y(x, .02, z), h, 24 * s); a.ch(6, .5).ch(29, 1).ch(18, 1); lamps(m, a, .9);
            for (int k = 0; k < 15; k++) { double t = k * .085 + .02, bn = an + .60 * t + .012; for (int side = -1; side <= 1; side += 2) { V3 q = y(Math.cos(bn) * (R + 1.3 + .7 * side), .45 + 1.7 * t, Math.sin(bn) * (R + 1.3 + .7 * side)); m.puff(q.add(v(.8 * (odd(k, i + 9) - .5), 0, .8 * (odd(k, i) - .5))), .8 + 3.1 * t, .62 * (1.3 - t) / 1.3); } } }
        double an = Math.toRadians(62 - 34 * s), ca = an - lerp(.118, .098, s / 1.5); see(m, y(Math.cos(ca) * 39.1, .62, Math.sin(ca) * 39.1), y(Math.cos(an + .035) * 41.9, 1.0, Math.sin(an + .035) * 41.9), 5, f.lens(60, 80)); hand(m, s, .5); jolt(m, s, .8);
    }
    /** They lift their tubes, one on every beat. */
    private void tubes(double s, double b, Moment m) {
        day(m, 9300); stone(m, 1, 1, beat(b), s); String[] id = {"s400", "patriot", "s350", "s500", "thaad", "s400", "s350"}; for (int i = 0; i < id.length; i++) { Act a = land(m, "u" + i, id[i], y(-26 + 11.5 * i, 0, 84 - 1.5 * i), 12, 0); double t = cl((b - .1 - .55 * i) / 1.0); a.ch(8, Math.toRadians(88) * ease(t)).ch(12, 1).ch(13, t); if (t > 0) m.puff(a.p.add(v(0, .5, 4)), 2.4, .25 * Math.exp(-t * 2)); }
        see(m, y(lerp(-40, -33, s / 1.5), 1.35, lerp(101, 97, s / 1.5)), y(-2, up ? 13 : 9.5, 62), -2, f.lens(60, 82)); hand(m, s, .25); for (int i = 0; i < 4; i++) jolt(m, (b - i) * SkyScript.BEAT, .5);
    }
    /** All of them stand, and he before them. */
    private void line(double s, double b, Moment m) {
        day(m, 3300); stone(m, 1, 1, beat(b) * .7, s); double t = ease(b / 8); double a = Math.toRadians(lerp(118, 74, t)), R = lerp(66, 42, t); Doll d = rip(); d.at(y(0, 0, 38), 180); d.arm(true, 4, 9, 0, 10, 0); d.arm(false, 4, 9, 0, 10, 0);
        see(m, y(Math.cos(a) * R * .55, lerp(15, 2.1, t), 38 - Math.sin(a) * lerp(30, 6.2, t)), y(0, lerp(4, 2.4, t), lerp(95, 60, t)), 0, f.lens(56, 76)); host(m, 999, 8, 172, 10); for (int i = 0; i < 7; i++) { Act h = m.stand("lh" + i, BLADES.get(i), y(-72 + 24 * i, 27 + 5 * (i % 2), 128 - 5 * Math.abs(i - 3)), lie(0, -2, 0)); h.ch(4, 1).ch(5, 1).ch(7, 0); lampsAir(m, h); } ink(m, d); hand(m, s, .2);
        for (int i = 0; i < 26; i++) { double k = odd(i, 1) * Math.PI; m.puff(y(Math.cos(k) * (80 + 90 * odd(i, 2)), .8 + 1.5 * odd(i, 3), Math.sin(k) * (80 + 90 * odd(i, 2))), 4 + 4 * odd(i, 4), .18 * (1 - .6 * t)); }
    }
    /** Not a sound. His hand goes up; the fingers snap with the blow. */
    private void hush(double s, double b, Moment m) {
        day(m, 3300); stone(m, 1, .25, 0, s); Doll d = rip(); d.at(y(0, 0, 38), 180); double k = ease(b / 2.2), snap = cl((b - 3.3) / .35); d.handR = mix(y(-.42, .95, 38.4), y(-.34, 1.62 + .03 * snap, 38.48), k); d.headPitch = -6; V3 e = y(-.10 + .1 * s, 1.50, 38 + lerp(1.55, 1.20, s / 1.5)); ink(m, d); see(m, e, d.face.add(v(-.10, up ? -.12 : -.04, 0)), 0, f.lens(40, 60)); eyes(m, d, .5 + .5 * k, e); hand(m, s, .08); host(m, 999, 190, 350, 10);
    }

    // ------------------------------------------------------------------ the blow
    private static final String[] GUNS = {"t90m", "leopard2a7", "msta", "abramsx", "pzh2000", "t14", "challenger3", "koalitsiya", "k2", "fv4005", "leclerc", "kv2", "merkava4", "k9", "maus", "prigovor"};
    private void volley(double s, double b, Moment m) {
        day(m, 9800); double x0 = -66, gap = 9.2, z0 = 104; double[] shot = {0, 1.5}; see(m, y(lerp(-58, 42, ease(s / 3)), lerp(4.6, 3.1, s / 3), lerp(91, 88, s / 3)), y(lerp(-22, 78, ease(s / 3)), 2.2, 101), lerp(4, -3, s / 3), f.lens(58, 80));
        for (int i = 0; i < GUNS.length; i++) { double lag = .018 * (i % 4), e = 99; for (double t : shot) if (s >= t + lag) e = s - t - lag; double kick = e < 90 ? Math.exp(-e * 6) * Math.min(1, e * 60) : 0; Act a = land(m, "v" + i, GUNS[i], y(x0 + gap * i, 0, z0 + .5 * kick), 0, 0); a.q = lie(0, 1.6 * kick, 0); a.ch(4, 0).ch(5, .16).ch(30, kick); V3 muzzle = a.p.add(a.q.rot(v(0, 2.9, kind(GUNS[i]).front - 4.0)));
            V3 out = a.q.rot(v(0, 0, -1)); if (e < .26) blast(m, muzzle, out, 2.2 + .9 * odd(i, 1), 1.35 * Math.pow(1 - e / .26, 1.2)); if (e < .8) for (int k = 0; k < 14; k++) { double far = e * (1 - .45 * e), life = .25 + .55 * odd(i * 31 + k, 2); if (e > life) continue; V3 w = out.mul(16 + 34 * odd(i * 31 + k, 3)).add(v(17 * (odd(i * 31 + k, 4) - .5), 9 * odd(i * 31 + k, 5) + 1, 9 * (odd(i * 31 + k, 6) - .5))), q = muzzle.add(w.mul(far)).add(v(0, -6 * e * e, 0)); if (q.y < .1) continue; m.glow(q, .07 + .05 * odd(k, i), 0xFFC070, 1.2 * (1 - e / life)); m.glow(q, .30, 0xFF7A28, .45 * (1 - e / life)); } if (e < 2.4) for (int k = 0; k < 6; k++) { double u = e * (1.3 + .5 * k); m.puff(muzzle.add(v((odd(i, k) - .5) * (1.5 + 3 * e), (odd(i, k + 7) - .3) * (1 + 2 * e), -2.2 * Math.sqrt(u) * 2.2 - k * .7)), 1.3 + 3.0 * Math.sqrt(e) + .3 * k, .42 * Math.exp(-e * 1.4)); double ring = (k + odd(i, k)) * 1.05, wide = 2.2 + 5.5 * Math.sqrt(e); m.puff(muzzle.add(v(Math.cos(ring) * wide, -2.6 + .9 * e, -1.5 + Math.sin(ring) * wide)), .9 + 2.0 * Math.sqrt(e), .30 * Math.exp(-e * 1.7)); m.puff(a.p.add(v((odd(i, k + 3) - .5) * 7, .4 + 1.2 * e, -5 + (odd(i, k + 5) - .5) * 6)), 1 + 2.2 * Math.sqrt(e), .20 * Math.exp(-e * 1.9)); } }
        stone(m, 1, 1, beat(b), s); hand(m, s, .35); for (double t : shot) jolt(m, s - t, 2.6);
    }
    private void salvo(double s, double b, Moment m) {
        day(m, 2400); String[] id = {"grad", "smerch", "tos", "uragan", "m270", "katyusha", "himars"}; see(m, y(up ? 9 : 15, 2.1, 128), y(-3, up ? 17 : 13.5, 96), -3, f.lens(66, 86)); for (int i = 0; i < id.length; i++) { Act a = land(m, "q" + i, id[i], y(-33 + 9.6 * i, 0, 104 + 1.5 * (i % 2)), 0, 0); a.ch(8, Math.toRadians(34)).ch(12, 1); V3 from = a.p.add(v(0, 3.4, -1.5)); double rate = .11 + .02 * (i % 3);
            for (int k = 0; k < 15; k++) { double t = s - .03 * i - rate * k + .25; if (t < 0) continue; double d = 30 * t + 92 * t * t; V3 w = v(.02 * (odd(i, k) - .5), .56, -.83).norm(); if (d < 460) rocket(m, from.add(v((k % 3 - 1) * .5, (k % 2) * .5, 0)), w, d, .34 + .0022 * d, i * 31 + k); }
            if (s < 1.45) blast(m, from.add(v(0, -.7, 1.8)), v(0, -.5, .87), 1.1, .65 + .3 * Math.sin(s * 70 + i)); for (int k = 0; k < 5; k++) m.puff(a.p.add(v((odd(i, k) - .5) * 6, .8 + 1.5 * odd(i, k + 4), 5 + 5 * odd(i, k + 2) * cl(s + .4))), 2 + 2.4 * cl(s + .3), .34); }
        stone(m, 1, 1, beat(b), s); hand(m, s, .4); jolt(m, s, 1.6); jolt(m, s - .75, 1.2);
    }
    /** Ten metres through the air. */
    private void leap(double s, double b, Moment m) {
        day(m, 2700); double k = s * .62, V = 17, x = -9 + V * k, h = Math.max(0, 1.5 + 6.4 * k - 7.2 * k * k); double land = (6.4 + Math.sqrt(6.4 * 6.4 + 4 * 7.2 * 1.5)) / 14.4, nose = k < land ? lerp(13, -7, k / land) : -7 * Math.exp(-(k - land) * 9); V3 o = y(20, 0, 78); Act a = m.stand("leap", "t90m", o.add(v(x, h, 0)), lie(90, nose, 3 * Math.sin(k * 4))); a.gone = V * k * 1.6; a.ch(4, -.25).ch(5, .05); double e = k - land;
        for (int i = 0; i < 26; i++) { double r = odd(i, 1), t = k + .15 * r; m.puff(o.add(v(-10 + 7 * r - 2 * t, .5 + 2.6 * odd(i, 2) * t, (odd(i, 3) - .5) * 6)), 1.2 + 2.6 * t, .34 * Math.exp(-t)); if (e > 0) m.puff(o.add(v(x - 3 + 8 * r, .4 + 3 * e * odd(i, 4), (odd(i, 5) - .5) * (5 + 9 * e))), 1 + 4 * Math.sqrt(e), .5 * Math.exp(-e * 2)); } ramp(m, o.add(v(-16, 0, 0)));
        for (int i = 0; i < 4; i++) { Act c = land(m, "le" + i, HEAVY.get(i * 9 + 4), o.add(v(-34 + 13 * k - 11 * i, 0, -11 - 3 * i)), 90, 13 * k); dust(m, c, 13, .3, i); } stone(m, 1, 1, beat(b), s); see(m, o.add(v(up ? 9 : 10, .9, up ? 11 : 9.5)), a.p.add(v(0, 1.3, 0)), 4, f.lens(54, 74)); hand(m, s, .3); jolt(m, (k - land) / .62, 2.4);
    }
    /** A bank of earth to fly off. */
    private static void ramp(Moment m, V3 o) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o.add(v(4, 2, 4)), false); i.push(); i.move(o); int c = 0x5E4B3A; i.quad(v(0, 0, -4), v(8, 1.55, -4), v(8, 1.55, 4), v(0, 0, 4), v(-.2, 1, 0), c); i.quad(v(8, 1.55, -4), v(9.2, 0, -4.6), v(9.2, 0, 4.6), v(8, 1.55, 4), v(1, .3, 0), shade(c, .8)); for (int s = -1; s <= 1; s += 2) i.quad(v(0, 0, s * 4), v(8, 1.55, s * 4), v(9.2, 0, s * 4.6), v(4, 0, s * 4.9), v(0, .3, s), shade(c, .9)); i.pop(); }
    /** Standing in the hatch, the whole column behind him. */
    private void ride(double s, double b, Moment m) {
        day(m, 2700); double V = 13; V3 o = y(MonoSet.LETTER[0][0], 0, 60 - V * s); Act a = land(m, "rt", "t14", o.add(v(0, .03 * Math.sin(s * 9), 0)), 0, V * s); a.ch(4, 0); Doll d = rip(); d.at(o.add(v(-.62, 1.86, .80)), 0); d.arm(true, 82, 4, 0, 4, 0); d.arm(false, 20, 14, 0, 50, 0); d.headPitch = 2; d.lean = 4; ink(m, d); String[] id = {"abramsx", "t90m", "leopard2a7", "k2", "challenger3", "leclerc", "merkava4", "type10"};
        for (int i = 0; i < 16; i++) { Act c = land(m, "rc" + i, id[i % 8], o.add(v(i % 2 == 0 ? -5.4 : 4.8, 0, 13 + 12 * (i / 2))), 0, V * s + i); lamps(m, c, .9); dust(m, c, V, .28, i); } for (int i = 0; i < 4; i++) { Act h = m.stand("rh" + i, BLADES.get(i), o.add(v(-24 + 15 * i, 19 + 3 * (i % 2), 26 + 4 * i)), lie(0, -12, 0)); h.ch(4, 1).ch(5, 1).ch(7, 0); lampsAir(m, h); }
        lamps(m, a, .9); see(m, o.add(v(up ? 1.5 : 2.7, 3.9 + .2 * s, -5.0)), o.add(v(-.42, up ? 3.3 : 3.0, 2)), 2, f.lens(50, 72)); eyes(m, d, 1, m.eye); hand(m, s, .45); jolt(m, s, .6);
    }

    // ------------------------------------------------------------------ the sign
    /** A place on the ring, so many metres from its northern corner, so far outward, its corners rounded; and which way one goes there. */
    static double[] ring(double s, double out) {
        double L = MonoSet.SIGN * 6, x = 0, z = 0; for (int i = -3; i <= 3; i++) { double[] p = raw((s + i * 3.2) % L); x += p[0] / 7; z += p[1] / 7; } double[] a = raw((s - 7) % L), b = raw((s + 7) % L); double dx = b[0] - a[0], dz = b[1] - a[1], l = Math.hypot(dx, dz); dx /= l; dz /= l; return new double[]{x - dz * -out, z + dx * -out, heading(dx, dz)};
    }
    private static double[] raw(double s) { double L = MonoSet.SIGN; s = (s % (6 * L) + 6 * L) % (6 * L); int i = (int) (s / L); double t = s / L - i; double[] a = MonoSet.RING[i % 6], b = MonoSet.RING[(i + 1) % 6]; return new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t}; }
    /** And on the letter. */
    static double[] letter(double s) { double[][] p = MonoSet.LETTER; for (int i = 0; i < 4; i++) { double dx = p[i + 1][0] - p[i][0], dz = p[i + 1][1] - p[i][1], l = Math.hypot(dx, dz); if (s <= l || i == 3) return new double[]{p[i][0] + dx * s / l, p[i][1] + dz * s / l, heading(dx, dz)}; s -= l; } return null; }
    static final double LONG; static { double l = 0; for (int i = 0; i < 4; i++) l += Math.hypot(MonoSet.LETTER[i + 1][0] - MonoSet.LETTER[i][0], MonoSet.LETTER[i + 1][1] - MonoSet.LETTER[i][1]); LONG = l; }
    /** All of them, going: gone metres along the ring; the letter is full when `full` is one; fire: how the engines burn. */
    private void parade(Moment m, double gone, double full, double light, double fire, double speed) {
        double L = MonoSet.SIGN * 6; int n = 78; for (int lane = 0; lane < 2; lane++) for (int i = 0; i < n; i++) { double[] p = ring(L * (i + lane * .5) / n + (lane == 0 ? gone : gone), lane == 0 ? 4.4 : -4.4); String id = LAND.get((i * 29 + lane * 13) % LAND.size()); Act a = land(m, "p" + lane + "_" + i, id, y(p[0], 0, p[1]), p[2], gone); lamps(m, a, light); if (m.eye.y < C.y + 60) dust(m, a, speed, .16, i); }
        for (int i = 0; i < 114; i++) { double[] p = ring(L * i / 114, 0); m.light(y(p[0], 3.5, p[1]), 13); } for (int i = 0; i < 52; i++) { double[] p = letter(5 + (LONG - 10) * i / 51); m.light(y(p[0], 3.5, p[1]), 13); }
        int k = 25; for (int i = 0; i < k; i++) { double[] p = letter(13 + (LONG - 24) * i / (k - 1) - (1 - full) * 60); if (Math.hypot(y(p[0], 0, p[1]).x - m.eye.x, p[1] - (m.eye.z - C.z)) < 23 && m.eye.y < C.y + 34) continue; Act a = parked(m, "l" + i, JETS.get(i % JETS.size()), y(p[0], 0, p[1]), p[2]); a.v[SkyScript.AB] = fire; a.walked = gone * 120; if (fire > 0) { V3 t = a.at(0, 0, -11); m.glow(t, 7, 0xFF7A30, .5 * fire); } m.glow(a.at(0, .8, 0), 1.2, 0xFF3020, .7 * light); }
    }
    /** Like blood in veins. */
    private void streams(double s, double b, Moment m) {
        day(m, 12450); see(m, y(lerp(-40, -8, s / 1.5), 92, lerp(150, 118, s / 1.5)), y(lerp(-10, 6, s / 1.5), 0, 66), lerp(-9, 5, s / 1.5), f.lens(54, 72)); parade(m, 24 * s, .5 + .25 * s, 1, 0, 24); stone(m, 1, 1, beat(b), s); lines(m, 999, 1, beat(b), s); hand(m, s, .15); jolt(m, s, .5);
    }
    /** From where all of it is one sign, and how wide the eye is there. */
    private double TOP() { return up ? 292 : 232; } private double WIDE() { return up ? 88 : 80; }
    /** The eye leaves him and climbs until all of it is one sign; the day goes out on the way. */
    private void rise(double s, double b, Moment m) {
        double t = b / 24, k = Math.pow(ease(cl((b - .6) / 18.5)), .92), full = ease(cl((b - 2) / 15.5)), night = ease(cl((b - 4) / 13)), fire = cl((b - 19.7) / .5); m.hour = Math.round(lerp(12250, 15400, night)); m.ground = false; m.clouds = false; m.flat = C.y; double top = TOP();
        V3 a = y(1.2, 2.0, 32.5), c = y(0, top * .42, 128), e = y(0, top, .6), eye = bend(a, c, e, k); double h = lerp(0, 1, ease(cl(k * 1.25))); V3 to = mix(y(0, 12, 0), y(0, 0, 0), h); m.eye = eye; V3 fw = to.sub(eye).norm(); m.look = SkyScript.frame(fw, mix(v(0, 1, 0), v(0, 0, -1), ease(cl((k - .35) / .5)))); m.fov = lerp(f.lens(62, 80), WIDE(), ease(k));
        double go = 13 * s; parade(m, go, full, 1, fire, 13); stone(m, 1, 1, beat(b), s); lines(m, 999, .9 + .5 * night + .5 * fire, beat(b), s); Doll d = rip(); d.at(y(0, 0, 27.5), 0); d.arm(true, 6, 9, 0, 12, 0); d.arm(false, 6, 9, 0, 12, 0); if (k < .25) ink(m, d); hand(m, s, .25 * (1 - k)); jolt(m, (b - 20) * SkyScript.BEAT, .8);
        if (b > 17) for (int i = 0; i < 5; i++) { Act j = m.act("sj" + i, JETS.get(i)); double x = (i - 2) * 26; j.p = y(x, 120, 420 - 190 * (s - 17 * SkyScript.BEAT) + 22 * Math.abs(i - 2)); j.q = lie(0, 0, 0); j.v[SkyScript.AB] = 1; j.wet(5, 1); }
    }
    /** It burns below while the addresses stand. */
    private void rest(double s, double b, Moment m) {
        m.hour = 15400; m.ground = false; m.clouds = false; m.flat = C.y; double top = TOP(); double go = ease(cl(b / 3.2)); V3 eye = y(up ? 0 : 168 * go, top + 5 * s, .6 + (up ? 96 * go : 0)); m.eye = eye; double a = Math.toRadians(.8 * s); m.look = SkyScript.frame(v(0, -1, -.6 / top).norm(), v(Math.sin(a), 0, -Math.cos(a))); m.fov = WIDE(); parade(m, 13 * (s + 24 * SkyScript.BEAT), 1, 1, .75 + .25 * beat(b / 2), 13); stone(m, 1, 1, beat(b), s); lines(m, 999, 1.3, beat(b / 2), s);
    }
}
