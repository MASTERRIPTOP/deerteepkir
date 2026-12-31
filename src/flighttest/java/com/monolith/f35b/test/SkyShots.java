package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

import static com.monolith.f35b.test.SkyScript.*;

/** The shots of the film about aircraft, one after another. */
final class SkyShots {
    private final SkyScript f; private final boolean up;
    SkyShots(SkyScript f) { this.f = f; up = f.up; }

    // ------------------------------------------------------------------ the places
    /** The strip: the middle of its beginning, on the ground. It runs east. */
    static final V3 BASE = v(4000, -60, 0);
    /** The carrier in the middle of the sea, on the water. She sails east. */
    static V3 SEA = v(8000, -60.11, 0);
    /** Somewhere over the clouds. */
    static V3 AIR = v(-4000, 0, 0);
    /** The enemy's road through his camp; it runs east. */
    static final V3 FIELD = v(-9000, -60, 0);
    /** The gorge: a river between two plateaus, in a land of its own (seed 22). The way through it, from the west end round the bend and down to the south. */
    static final V3 GORGE = v(3745, 150, -390), RIDGE = v(3290, 190, -650); static final long SEED = 22;
    private static final double[][] RIVER = {{3330, 104, -520}, {3384, 97, -512}, {3428, 93, -505}, {3476, 92, -491}, {3530, 92, -489}, {3566, 92, -513}, {3589, 91, -558}, {3616, 90, -588}, {3676, 88, -600}, {3744, 88, -592}, {3802, 89, -572}, {3844, 91, -536}, {3861, 93, -480}, {3864, 94, -410}, {3861, 94, -345}, {3843, 93, -291}, {3813, 92, -248}, {3799, 92, -188}, {3788, 94, -128}, {3769, 98, -62}, {3752, 104, 0}};
    static final double FAST = 122; private static final Way ALONG = river();
    private static Way river() { V3[] q = new V3[RIVER.length]; double[] t = new double[q.length]; for (int i = 0; i < q.length; i++) { q[i] = v(RIVER[i][0], RIVER[i][1], RIVER[i][2]); if (i > 0) t[i] = t[i - 1] + q[i].sub(q[i - 1]).len() / FAST; } return through(t, q); }
    /** Over the snow and down into it: nought when he is level over the river. */
    private static final Way DOWN = through(new double[]{-3.4, -2.3, -1.35, -0.62, 0, 0.45, 0.95}, v(3052, 262, -905), v(3140, 232, -796), v(3212, 184, -690), v(3274, 131, -598), v(3337, 106, -531), v(3384, 98, -512), v(3440, 93, -503));
    /** And out of it again, straight into the clouds. */
    private static final Way OUT = through(new double[]{-1.0, -0.45, 0, 0.5, 1.0, 1.5}, v(3812, 93, -226), v(3799, 97, -168), v(3788, 122, -128), v(3778, 176, -104), v(3770, 240, -92), v(3764, 306, -86));
    static final double KNOTS = 14;

    // ------------------------------------------------------------------ on the ground
    /** The strip lies along the ground from west to east, a pair of lamps every twelve blocks. */
    static final int LAMPS = 16; static final double LAMP_STEP = 12, LAMP_SIDE = 20.5;
    private void night(Moment m) { m.hour = 22550; m.flat = BASE.y; m.flatRgb = 0x30343A; m.fogFrom = 20; m.fogTo = 330; m.fogRgb = 0x232B3D; m.fogSky = 0.35; }
    private Act stands(Moment m, String key, String id, double x, double z, double heading) { Act a = m.act(key, id).parked(); a.p = BASE.add(v(x, a.cg, z)); a.q = lie(heading, 0, 0); return a; }
    private Act man(Moment m, double x, double z, double yaw) { Act a = m.act("rip", "rip"); a.p = BASE.add(v(x, 0, z)); a.yaw = yaw; return a; }

    // ------------------------------------------------------------------ on the ship
    /** The carrier s seconds into a shot. */
    private Act ship(Moment m, double s) { m.flat = SEA.y; Act a = m.act("ship", "admiral"); a.p = SEA.add(v(KNOTS * s, 0, 0)); a.q = lie(90, 0, 0); return a; }
    /** A place on her: to starboard, above the water, towards the bow. */
    private static V3 aboard(Act ship, double right, double high, double fwd) { return ship.at(right, high, fwd); }
    static double deck(double fwd) { double u = fwd - 46; return 13.2 + (u > 0 ? 4.6 * u * u / 1156 : 0); }
    private Act aboard(Moment m, Act ship, String key, String id, double right, double fwd, double turned) { Act a = m.act(key, id).parked(); a.p = ship.at(right, deck(fwd) + a.cg, fwd); a.q = ship.q.mul(lie(turned, 0, 0)); return a; }
    /** Who stands about on deck. */
    private void wing(Moment m, Act ship) {
        String[] a = {"mig29", "rafale", "f35b", "su47"}, b = {"rafale", "mig29", "f35b"};
        for (int i = 0; i < a.length; i++) aboard(m, ship, "r" + i, a[i], 12.2, -22 - i * 14, -52);
        for (int i = 0; i < b.length; i++) aboard(m, ship, "l" + i, b[i], -17.5, -24 - i * 14.5, 48);
    }
    /** Somebody on the rail, so far from where he stood: up the jump and off it. */
    private Act rail(Moment m, Act ship, String key, String id, double lane, double fwd) {
        Act a = m.act(key, id); a.v[GEAR] = 1; a.v[AB] = 1; double end = 80, on = Math.min(fwd, end), t = Math.atan(on > 46 ? 2 * 4.6 * (on - 46) / 1156 : 0), over = fwd - on;
        a.p = ship.at(lane, deck(on) + a.cg + over * Math.tan(t) + over * over * 0.0006, fwd); a.q = ship.q.mul(lie(0, Math.toDegrees(t) + Math.min(14, over * 0.16), 0)); if (over > 0) a.v[GEAR] = 1 - cl((over - 25) / 90); return a;
    }
    /** How far along the rail after so many seconds: it throws eighty four blocks in under two seconds. */
    private static double thrown(double s) { double v = 88, a = v * v / (2 * 84), t = v / a; return s <= 0 ? 0 : s < t ? a * s * s / 2 : 84 + v * (s - t) + 9 * (s - t) * (s - t); }

    // ------------------------------------------------------------------ in the air
    private void evening(Moment m) { m.hour = 12250; m.flat = -60.0; m.flatRgb = 0x3C5A34; }
    private Act free(Moment m, String key, String id, V3 p, double heading, double nose, double bank) { Act a = m.act(key, id); a.p = AIR.add(p); a.q = lie(heading, nose, bank); return a; }

    // ------------------------------------------------------------------ smoke, water, vapour
    private Moment then(String shot, double s) { return f.within(f.index(shot), s); }
    /** The cloud a wing makes that is pulled hard, over its roots and in two threads off the tips: spread over the twentieth of a second that has gone by, and going on with it. */
    private void vapour(String shot, String key, double s, double half, double much, Fx x) {
        Act a = then(shot, s).get(key), w = then(shot, s - 0.05).get(key); if (a == null || w == null || !a.on) return; V3 go = a.p.sub(w.p);
        for (int i = 0; i < 16 * much; i++) { double u = R.nextDouble(), k = i % 2 == 0 ? 1 : -1; V3 p = a.at(k * half * (0.18 + 0.42 * R.nextDouble()), 0.35 + 0.55 * R.nextDouble(), -0.6 - 3.2 * R.nextDouble()).sub(go.mul(u)); x.puff("dust", p, go.mul(0.62).add(rnd(0.03))); }
        for (int i = 0; i < 8; i++) for (int k = -1; k <= 1; k += 2) x.puff("thread", a.at(k * half, 0.05, -1.8).sub(go.mul(i / 8.0)), go.mul(0.02));
    }
    /** Fire and hot air out of the pipes. */
    private void burn(String shot, String key, double s, double side, double up, double aft, int n, Fx x) {
        Act a = then(shot, s).get(key), w = then(shot, s - 0.05).get(key); if (a == null || w == null) return; V3 go = a.p.sub(w.p), back = a.q.forward().mul(-1);
        for (int k = -1; k <= 1; k += 2) { if (side == 0 && k > 0) break; for (int i = 0; i < n; i++) x.puff("flame", a.at(k * side, up, -aft - 0.4 * R.nextDouble()).sub(go.mul(R.nextDouble())), go.mul(0.6).add(back.mul(0.7 + 0.5 * R.nextDouble())).add(rnd(0.05))); }
    }
    /** What the pipes blow over the ground behind them. */
    private void blast(V3 at, V3 back, double wide, int n, Fx x) { for (int i = 0; i < n; i++) x.puff(i % 3 == 0 ? "haze" : "dust", at.add(rnd(wide)), back.mul(0.5 + 0.9 * R.nextDouble()).add(v(0, 0.05 + 0.1 * R.nextDouble(), 0)).add(rnd(0.12))); }

    /** He and the two that hunt him, so many seconds along the river. */
    private void hunt(Moment m, double t) {
        m.hour = 1700; Act a = m.act("hero", "su57"); fly(a, ALONG, t, 0, 3); a.v[AB] = 1; Act r = m.act("rip", "rip"); r.in = "hero"; r.p = a.at(0, 0.99, 5.62);
        Act e = m.act("foe", "fantom"), g = m.act("foe2", "fantom"); fly(e, q -> ALONG.at(q).add(v(3.5 * Math.sin(q * 1.3), 3.2 + 1.2 * Math.sin(q * 1.9), 2.5 * Math.cos(q * 1.1))), t - 0.52, 0, 2); fly(g, q -> ALONG.at(q).add(v(-3 * Math.sin(q * 1.2 + 1), 7.5 + 1.3 * Math.sin(q * 1.6 + 2), -3 * Math.cos(q * 1.4))), t - 0.74, 0, 2); e.v[AB] = g.v[AB] = 1;
    }
    private void arrow(Act k, double s) { double t = 4.15 + s - 0.44 + 0.30 * in(s / 2.1); V3 off = v(1.6 * Math.sin(s * 5), 2.4 - 1.2 * s + 0.6 * Math.sin(s * 7), 1.2 * Math.cos(s * 4)); if (s > 1.7) off = off.add(v(0, 9 * (s - 1.7) * (s - 1.7) * 8, 0)); final V3 o = off; fly(k, q -> ALONG.at(q).add(o), t, 0, 0); k.pace = 160; }
    private void chased(String shot, double s, Fx x) { burn(shot, "hero", s, 1.38, -0.18, 7.6, 3, x); vapour(shot, "hero", s, 7, 0.8, x); burn(shot, "foe", s, 0.8, 0, 8.4, 2, x); vapour(shot, "foe", s, 5.6, 0.5, x); }
    /** Two fans of burning magnesium, down and away to both sides. */
    private void flares(String shot, double s, Fx x) {
        Act a = then(shot, s).get("hero"), w = then(shot, s - 0.05).get("hero"); V3 go = a.p.sub(w.p); for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 3; i++) { V3 out = go.mul(0.55).add(a.q.right().mul(k * (0.55 + 0.5 * R.nextDouble()))).add(a.q.up().mul(-0.35 + 0.5 * R.nextDouble())), p = a.at(k * 1.3, -0.7, -3.5).sub(go.mul(i / 3.0)); x.puff("ember", p, out); x.puff("ember", p, out.add(rnd(0.05))); x.puff("flame", p, out); x.puff("flare", p, out); x.puff("haze", p, out.mul(0.9)); }
    }

    void write() {
        // ================================================================ I. before dawn
        f.take("strip", 4, "base", (s, b, m) -> {
            night(m); m.light(BASE.add(v(74, 3, 0)), 7); for (int i = 0; i < LAMPS; i++) if (b > 0.35 + (LAMPS - 1 - i) * 0.21) { m.lamps.set(i); for (int k = -1; k <= 1; k += 2) m.boxes.add(new double[]{BASE.x + 10 + i * LAMP_STEP, BASE.y + 0.5, BASE.z + k * LAMP_SIDE, 0.5, 0.5, 0.5, 0xFFD890, 1}); }
            stands(m, "hero", "su57", 74, 0, 270); see(m, BASE.add(v(0.5 + 3.2 * s, 0.62 + 0.25 * s, 1.1)), BASE.add(v(74, 3.4, 0)), 0, f.lens(27, 40)); hand(m, s, 0.12);
        });
        f.take("line", 4, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < 9; i++) { m.light(BASE.add(v(10 + i * 17.5, 3, 68)), 9); m.light(BASE.add(v(6 + i * 17.5, 2, 60)), 8); } String[] in = {"sr71", "f35b", "mig31", "a10"}; for (int i = 0; i < in.length; i++) stands(m, "h" + i, in[i], 32 + i * 52, 113, 0); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); String[] who = {"f16", "f22", "j20", "su47", "typhoon", "rafale", "su35", "f15", "mig29"};
            for (int i = 0; i < who.length; i++) stands(m, "p" + i, who[i], 10 + i * 17.5, 70, 0);
            double x = 21 + 17 * s; see(m, BASE.add(v(x, 1.45, 55.2)), BASE.add(v(x + 13, 2.5, 66)), 0, f.lens(50, 66)); hand(m, s, 0.2);
        });
        f.take("walk", 4, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < 3; i++) m.light(BASE.add(v(51 + i * 3, 2, -3)), 10); m.light(BASE.add(v(74, 3, 0)), 9); m.light(BASE.add(v(67, 3, 1)), 9); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[CANOPY] = 1; double x = 53.2 + 1.55 * s; Act r = man(m, x, -1.6, -90); r.walked = 1.55 * s; r.pace = 1.55;
            see(m, BASE.add(v(x - 3.1, 0.62, -0.75)), BASE.add(v(x + 6, 2.35, -1.25)), 0, f.lens(48, 62)); hand(m, s, 0.35);
        });
        f.take("glass", 2, "base", (s, b, m) -> {
            night(m); m.light(BASE.add(v(68, 3, 0)), 11); m.light(BASE.add(v(74, 3, 0)), 9); m.light(BASE.add(v(65, 4, 2)), 9); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[CANOPY] = 1 - ease(b / 1.5); Act r = m.act("rip", "rip"); r.in = "hero"; r.p = a.at(0, 0.99, 5.62);
            see(m, a.at(2.05 - 0.3 * s, 1.35, 7.35 - 0.3 * s), a.at(0, 0.98, 5.6), 0, f.lens(27, 40)); hand(m, s, 0.2);
        });
        f.take("fire", 2, "base", 1, (s, b, m) -> {
            night(m); m.light(BASE.add(v(74, 3, 0)), 8); if (b > 1) { m.light(BASE.add(v(84, 1, 0)), 15); m.light(BASE.add(v(89, 1, 0)), 14); m.light(BASE.add(v(80, 2, 2)), 13); m.light(BASE.add(v(80, 2, -2)), 13); } for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[ELEV] = 0.9 * Math.sin(b * 6.2) * (1 - cl(b - 1)); a.v[RUD] = 0.9 * Math.cos(b * 6.2) * (1 - cl(b - 1)); a.v[AB] = b > 1 ? 1 : 0; a.v[N1] = 0.5 + 0.5 * cl(b);
            see(m, a.at(3.3 - 0.5 * s, 0.55, -13.6 + 0.8 * s), a.at(0.15, -0.12, -7.6), 0, f.lens(34, 48)); hand(m, s, 0.2); if (b > 1) hand(m, s * 3, 0.8);
        }, (s, b, x) -> { if (b > 1) { burn("fire", "hero", s, 1.38, -0.18, 7.6, 5, x); blast(BASE.add(v(84, 0.4, 0.5)), v(0.9, 0, 0.12), 0.9, 10, x); Act a = then("fire", s).get("hero"); for (int i = 0; i < 4; i++) x.puff("spark", a.at((i % 2 == 0 ? 1 : -1) * 1.38, -0.18, -7.8), a.q.forward().mul(-0.5).add(rnd(0.14))); } else if (R.nextInt(2) == 0) blast(BASE.add(v(84, 0.5, 0.5)), v(0.35, 0.02, 0), 0.5, 2, x); });
        // ================================================================ the ship at sunrise
        f.take("ship", 4, "sea", (s, b, m) -> {
            m.hour = 23350; Act q = ship(m, s); wing(m, q); aboard(m, q, "cat", "su47", -5, -8, 0); double e = ease(b / 4);
            see(m, q.at(lerp(up ? 24 : 34, up ? 10 : 15, e), lerp(5, 37, e), lerp(-150, -104, e)), q.at(lerp(4, -1, e), lerp(16, 14, e), 10), 0, f.lens(46, 60)); hand(m, s, 0.15);
        });
        f.take("cat", 4, "sea", 1, (s, b, m) -> {
            m.hour = 23500; Act q = ship(m, s); wing(m, q); Act a = rail(m, q, "cat", "su47", -5, -8); a.v[AB] = b > 1.4 ? 1 : 0; a.v[ELEV] = 0.8 * Math.sin(b * 5) * (1 - cl(b - 1.6)); a.v[N1] = cl(0.3 + b / 3); double sit = 0.12 * ease(b - 1.2); a.p = a.p.add(v(0, -sit, 0)); a.q = a.q.mul(Quat.axisAngle(v(1, 0, 0), -Math.toRadians(sit * 9)));
            see(m, q.at(lerp(-7.7, -6.4, ease(b / 4)), 13.2 + 0.85, lerp(15.5, 9.5, ease(b / 4))), a.at(0.15, -0.35, 3.2), up ? 3 : 5, f.lens(44, 56)); hand(m, s, 0.15 + 0.35 * cl((b - 1.4) / 2.6));
        }, (s, b, x) -> { Act q = then("cat", s).get("ship"), a = then("cat", s).get("cat"); for (int i = 0; i < 5; i++) x.puff("haze", q.at(-5 + 0.3 * R.nextGaussian(), 13.35, -14 + 44 * R.nextDouble()), v(-0.12, 0.05, 0).add(rnd(0.03))); if (b > 1.4) { burn("cat", "cat", s, 0.75, -0.1, 8.6, 5, x); blast(q.at(-5, 13.6, -20), v(-1.1, 0.1, 0), 0.8, 14, x); } });
        // ================================================================ II. up
        f.take("launch", 4, "sea", 1, (s, b, m) -> {
            m.hour = 23600; Act q = ship(m, s + 3); wing(m, q); double go = thrown(s + 0.42) - 8; Act a = rail(m, q, "cat", "su47", -5, go);
            V3 eye = q.at(-3.4, 19.9, 87); double past = go - 87; V3 to = a.at(0, 0.2, 1); see(m, eye, to, up ? 0 : -6 * step(s, 0.7, 1.4), f.lens(lerp(40, 74, step(go, 20, 76)) - 22 * step(go, 110, 210), lerp(52, 88, step(go, 20, 76)) - 26 * step(go, 110, 210))); hand(m, s, 0.3 + 1.5 * Math.exp(-past * past / 700));
        }, (s, b, x) -> { Act q = then("launch", s).get("ship"), a = then("launch", s).get("cat"); double go = thrown(s + 0.42) - 8; for (int i = 0; i < 16; i++) { double z = -8 + (Math.min(80, go) + 8) * R.nextDouble(); x.puff("haze", q.at(-5 + 0.35 * R.nextGaussian(), deck(z) + 0.2, z), v(-0.05, 0.08 + 0.08 * R.nextDouble(), 0).add(rnd(0.05))); } burn("launch", "cat", s, 0.75, -0.1, 8.6, 4, x); if (go > 78) vapour("launch", "cat", s, 7.6, 1, x); });
        f.take("abeam", 2, "sea", 1, (s, b, m) -> {
            m.hour = 23700; Act q = ship(m, s + 6); wing(m, q); double go = thrown(s + 0.95) - 8; Act a = rail(m, q, "cat", "rafale", 5, go);
            see(m, q.at(5 - (up ? 13 : 10.5), deck(Math.min(80, go)) + 1.0, go - 3 + 9 * s), a.at(0, 0.15, 0.6 - 2 * s), 7, f.lens(50, 66)); hand(m, s, 0.6);
        }, (s, b, x) -> { burn("abeam", "cat", s, 0.7, 0, 7.4, 4, x); Act q = then("abeam", s).get("ship"); double go = thrown(s + 0.95) - 8; for (int i = 0; i < 12; i++) { double z = go - 6 - 26 * R.nextDouble(); if (z < 80) x.puff("haze", q.at(5 + 0.4 * R.nextGaussian(), deck(z) + 0.2, z), v(-0.05, 0.10 * R.nextDouble(), 0).add(rnd(0.05))); } });
        f.take("climb", 2, "base", 1, (s, b, m) -> {
            m.hour = 23750; m.flat = BASE.y; m.flatRgb = 0x4A4E50; for (int i = 0; i < LAMPS; i++) { m.lamps.set(i); for (int k = -1; k <= 1; k += 2) m.boxes.add(new double[]{BASE.x + 10 + i * LAMP_STEP, BASE.y + 0.5, BASE.z + k * LAMP_SIDE, 0.5, 0.5, 0.5, 0xFFD890, 1}); }
            Way w = q -> { double X = 40 + 74 * q + 12 * q * q, r = Math.max(0, X - 74), turn = Math.min(r, 95); return BASE.add(v(74 + (r <= 0 ? X - 74 : 60 * Math.sin(turn / 60)), 1.9 + (r <= 0 ? 0 : 60 * (1 - Math.cos(turn / 60)) + Math.max(0, r - 95)), 0)); };
            Act a = m.act("hero", "su57"); fly(a, w, s, 0, 9 * step(s, 0.2, 0.5)); a.q = a.q.mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(120 * step(s, 0.62, 1.2)))); a.v[GEAR] = 1 - step(s, 0.45, 0.95); a.v[AB] = 1; a.v[LEF] = 0.7;
            Act was = new Act("was", "su57"); fly(was, w, s - 0.2, 0, 0); V3 back = was.q.forward(); see(m, a.p.sub(back.mul(up ? 17 : 14.5)).add(v(0, 2.1 - 1.0 * s, 3.6)), a.p.add(back.mul(7)), 8 - 16 * s, f.lens(66, 80)); hand(m, s, 1.2);
        }, (s, b, x) -> { burn("climb", "hero", s, 1.38, -0.18, 7.6, 4, x); Act a = then("climb", s).get("hero"); if (a.p.y < BASE.y + 9) blast(v(a.p.x - 9, BASE.y + 0.4, 0), v(-0.4, 0.06, 0), 1.2, 14, x); if (s > 0.42) vapour("climb", "hero", s, 7, 1.3, x); });
        f.take("hover", 4, "sea", 1, (s, b, m) -> {
            m.hour = 500; Act q = ship(m, s); wing(m, q); double e = in(b / 3.4), h = 9.5 * e, off = Math.max(0, b - 2.7); Act a = m.act("lift", "f35b"); a.p = q.at(-6 - off * off * 5, 13.2 + a.cg + h, -44 + off * off * 9); a.q = q.q.mul(lie(-28 - 46 * ease(b / 3.5), 3 - 5 * cl(off), -10 * ease(off))); a.v[GEAR] = 1 - step(b, 2.2, 3.6); a.v[NOZZLE] = 1 - 0.35 * ease(off); a.v[DOORS] = 1; a.v[FAN] = 1; a.v[HOVER] = 1; a.v[AB] = 0;
            double an = Math.toRadians(lerp(205, 158, ease(b / 4))), far = up ? 19 : 16.5; see(m, q.at(-6 + far * Math.sin(an), 13.2 + 1.3 + 0.9 * s, -44 + far * Math.cos(an)), a.at(0, 0.1, 0.5), 0, f.lens(54, 66)); hand(m, s, 0.45);
        }, (s, b, x) -> { Act q = then("hover", s).get("ship"), a = then("hover", s).get("lift"); double h = a.p.y - 1.8 - (SEA.y + 13.2), near = cl(1 - h / 13); for (int i = 0; i < 26 * near; i++) { double g = R.nextDouble() * 6.283, d = 1.5 + 3.5 * R.nextDouble(), v = 0.35 + 0.5 * R.nextDouble() * near; x.puff(i % 4 == 0 ? "haze" : "dust", v(a.p.x + d * Math.cos(g), SEA.y + 13.45, a.p.z + d * Math.sin(g)), v(v * Math.cos(g) + 0.3, 0.03 + 0.05 * R.nextDouble(), v * Math.sin(g))); } for (int i = 0; i < 3; i++) x.puff("flame", a.at(0, -0.9, -6.2), a.q.up().mul(-0.9).add(rnd(0.07))); });
        f.take("swan", 2, "air", 1, (s, b, m) -> {
            evening(m); double t = s - 0.25; V3 vel = way(300, 27).mul(112); Act a = free(m, "swan", "tu160", v(0, 184, 0).add(vel.mul(t)), 300, 30, -8); a.v[AB] = 1; a.sweep = 0.35;
            see(m, AIR.add(v(-70, 214 + 10 * s, 12 + 14 * s)), a.at(0, 0, 4), up ? 0 : -8, f.lens(54, 72)); hand(m, s, 0.7);
        }, (s, b, x) -> { Act a = then("swan", s).get("swan"), w = then("swan", s - 0.05).get("swan"); V3 go = a.p.sub(w.p); if (a.p.y < 226) for (int i = 0; i < 26; i++) { double g = R.nextDouble() * 6.283; x.puff(i % 2 == 0 ? "haze" : "dust", v(a.p.x + 9 * Math.cos(g) * R.nextDouble(), Math.min(a.p.y, 213) + 3 * R.nextDouble(), a.p.z + 9 * Math.sin(g) * R.nextDouble()), go.mul(0.10).add(v(0.25 * Math.cos(g), 0.12, 0.25 * Math.sin(g)))); } for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 5; i++) { x.puff("dust", a.at(k * 4.6, -1.6, -13).sub(go.mul(i / 5.0)), go.mul(0.03).add(rnd(0.02))); if (i < 3) x.puff("flame", a.at(k * 4.6, -1.6, -11.5).sub(go.mul(R.nextDouble())), go.mul(0.7).add(rnd(0.05))); } });
        f.take("spirit", 2, "air", 1, (s, b, m) -> {
            evening(m); V3 vel = way(268, 0).mul(92); Act a = free(m, "spirit", "b2", v(20, 226, 0).add(vel.mul(s)), 268, 2, lerp(20, -9, ease(b / 2)));
            see(m, a.p.add(v(lerp(31, 24, b / 2), lerp(13, 9, b / 2), lerp(-20, -27, b / 2))), a.p.add(v(-2, 0.5, 1)), up ? 0 : -6, f.lens(52, 70)); hand(m, s, 0.35);
        }, (s, b, x) -> { vapour("spirit", "spirit", s, 25, 0.5, x); });
        // ================================================================ eight names, one a beat
        String[] who = {"f22", "su47", "j20", "typhoon", "sr71", "mig29", "f15", "su35"};
        double[][] lies = {{300, 14, 62}, {250, 34, -28}, {285, -4, -74}, {215, 22, 48}, {270, 4, 18}, {318, 46, 20}, {240, -8, 100}, {292, 28, -52}};
        double[][] eyes = {{-9.5, 3.4, 10.5}, {8.4, -3.2, 12}, {-5, 5.8, 12.6}, {9.5, 2.0, 8.5}, {-11, 4.0, 17}, {-7.2, -3.0, 11.5}, {4.5, 6.4, 11.5}, {8.2, 2.6, 11.5}};
        for (int i = 0; i < who.length; i++) {
            final int k = i; f.take("name" + (i + 1), 1, "air", 1, (s, b, m) -> {
                evening(m); m.hour = k % 2 == 0 ? 12150 : 12450; double[] l = lies[k], e = eyes[k]; V3 vel = way(l[0], l[1] * 0.5).mul(80); Act a = free(m, "star", who[k], v(k * 6 - 20, 232, k * 11 - 40).add(vel.mul(s)), l[0], l[1], l[2] + (k % 2 == 0 ? 60 : -60) * s); a.v[AB] = 1; a.v[LEF] = 0.55; a.v[ELEV] = -0.4;
                double far = (up ? 1.42 : 1.08) - 0.16 * out(b); see(m, a.p.add(lie(l[0], l[1] * 0.4, l[2] * 0.2).rot(v(e[0] * far, e[1] * far, -e[2] * far))), a.at(0, 0, 0.6), k % 2 == 0 ? 7 : -7, f.lens(50, 56)); jolt(m, s, 1.5); hand(m, s, 0.5);
            }, (s, b, x) -> vapour("name" + (k + 1), "star", s, new double[]{6.6, 7.8, 6.3, 5.3, 8.2, 5.5, 6.4, 7.2}[k], k == 4 ? 0.4 : 1.1, x));
        }
        // ================================================================ through the sound
        f.take("boom", 4, "sea", 1, (s, b, m) -> {
            m.hour = 1200; m.flat = SEA.y; Act a = m.act("fast", "mig31"); Way w = t -> SEA.add(v(-286 + 215 * t, 7.4 + 0.35 * Math.sin(t * 2), 0.4 * Math.sin(t * 1.3))); fly(a, w, s, 0, 1); a.v[AB] = 1;
            see(m, SEA.add(v(30, 3.1, up ? 15 : 17)), a.at(0, 0.3, 4), 0, f.lens(lerp(24, 72, step(s, 0.75, 1.5)), lerp(32, 86, step(s, 0.75, 1.5)))); double past = s - 316 / 215.0; hand(m, s, 0.35 + 3.2 * Math.exp(-Math.abs(past) * 5)); jolt(m, past, 3);
        }, (s, b, x) -> { Act a = then("boom", s).get("fast"), w = then("boom", s - 0.05).get("fast"); V3 go = a.p.sub(w.p); for (int i = 0; i < 64; i++) { double g = R.nextDouble() * 6.283, d = 1.6 + 4.2 * Math.sqrt(R.nextDouble()); x.puff("dust", a.at(d * Math.cos(g), d * Math.sin(g) * 0.9, 1.5 - d * 0.55 + rnd(0.12).x), go.mul(0.985).add(rnd(0.02))); }
            for (int i = 0; i < 70; i++) { double u = R.nextDouble(), k = i % 2 == 0 ? 1 : -1; V3 p = v(a.p.x - 9 - go.x * u, SEA.y + 0.1, a.p.z + k * (1.6 + 3.2 * R.nextDouble())); x.puff(i % 5 < 3 ? "drop" : "dust", p, v(go.x * 0.06, 0.34 + 0.55 * R.nextDouble(), k * (0.05 + 0.22 * R.nextDouble()))); } burn("boom", "fast", s, 0.85, -0.1, 10.5, 4, x); });
        // ================================================================ III. through the gorge, and two behind him
        f.take("dive", 4, "ridge", 1, (s, b, m) -> {
            m.hour = 1700; double t = s - 1.75; Act h = m.act("hero", "su57"); fly(h, DOWN, t, 0, 2); h.v[AB] = 1; Act r = m.act("rip", "rip"); r.in = "hero"; r.p = h.at(0, 0.99, 5.62);
            Act e = m.act("foe", "fantom"), g = m.act("foe2", "fantom"); fly(e, q -> DOWN.at(q).add(v(4 * Math.sin(q * 1.3), 5.5, 6)), t - 0.42, 0, 2); fly(g, q -> DOWN.at(q).add(v(-6, 10, -9)), t - 0.62, 0, 2); e.v[AB] = g.v[AB] = 1;
            V3 eye = v(3338, 113.5, -484), to = mix(h.p, mix(e.p, g.p, 0.5), 0.16 + 0.70 * step(s, 1.55, 2.0)); see(m, eye, to, up ? 0 : 5, f.lens(lerp(26, 64, step(s, 0.75, 1.7)), lerp(36, 78, step(s, 0.75, 1.7)))); double past = s - 1.80, after = s - 2.05; hand(m, s, 0.4 + 2.0 * Math.exp(-past * past * 40) + 2.0 * Math.exp(-after * after * 60));
        }, (s, b, x) -> chased("dive", s, x));
        f.take("gorge", 4, "gorge", 1, (s, b, m) -> {
            hunt(m, s + 0.55); Act a = m.get("hero"); double t = s + 0.55; V3 back = ALONG.at(t - (up ? 0.185 : 0.155)); Act w = new Act("w", "su57"); fly(w, ALONG, t - 0.10, 0, 0); see(m, back.add(w.q.up().mul(2.7)).add(w.q.right().mul(1.2 * Math.sin(s * 1.7))), a.p.add(a.q.forward().mul(16)).add(v(0, 0.6, 0)), 0, f.lens(72, 88)); m.look = m.look.mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(0.45 * w.q.bankDeg()))); hand(m, s, 1.3);
        }, (s, b, x) -> chased("gorge", s, x));
        f.take("eyes", 2, "gorge", 1, (s, b, m) -> {
            hunt(m, s + 2.75); Act a = m.get("hero"); see(m, a.at(lerp(1.25, 0.75, b / 2), 1.62, 8.7 - 0.5 * s), a.at(-0.15, 1.12, 4.6), 0, f.lens(38, 54)); m.look = m.look.mul(Quat.axisAngle(v(0, 0, 1), Math.toRadians(0.5 * a.q.bankDeg()))); hand(m, s, 0.9);
        }, (s, b, x) -> chased("eyes", s, x));
        f.take("missile", 4, "gorge", 1, (s, b, m) -> {
            hunt(m, s + 4.15); Act k = m.act("arrow", "shell:10"); arrow(k, s); Act a = m.get("hero"); V3 n = k.q.forward(); see(m, k.p.sub(n.mul(up ? 4.6 : 3.9)).add(k.q.up().mul(0.95)).add(k.q.right().mul(0.75)), mix(k.p.add(n.mul(14)), a.p, 0.5), 9 * Math.sin(s * 3.1), f.lens(66, 82)); hand(m, s, 1.5);
        }, (s, b, x) -> { chased("missile", s, x); Act k = new Act("k", "shell:10"); arrow(k, s); Act k2 = new Act("k", "shell:10"); arrow(k2, s - 0.05); V3 go = k.p.sub(k2.p); for (int i = 0; i < 7; i++) x.puff(i < 3 ? "flame" : "haze", k.p.sub(go.mul(i / 7.0)).sub(k.q.forward().mul(1.6)), go.mul(0.12).add(rnd(0.05))); if (b > 1.9) flares("missile", s, x); if (s > 1.98) { x.many("great", 6, k.p, 1.2, go.mul(0.3), 0.3); x.many("ember", 20, k.p, 0.5, go.mul(0.4), 0.7); } });
        f.take("flares", 2, "gorge", 1, (s, b, m) -> {
            hunt(m, s + 6.05); Act a = m.get("hero"); V3 eye = ALONG.at(6.05 + 0.30 + 0.80 * s).add(v(2.2, 3.4, 0)); see(m, eye, a.p.add(v(0, 0.6, 0)), 7, f.lens(50, 66)); double past = s - 1.45; hand(m, s, 0.9 + 1.4 * Math.exp(-past * past * 30));
        }, (s, b, x) -> { chased("flares", s, x); flares("flares", s, x); });
        f.take("guns", 2, "gorge", 1, (s, b, m) -> {
            double t = s + 7.15; hunt(m, t); Act a = m.get("hero"), e = m.get("foe"); double r = Math.max(0, s - 0.28); V3 at = a.p, d = ALONG.at(t).sub(ALONG.at(t - 0.02)).norm(); a.p = at.add(v(0, 150 * r * r, 0)).sub(d.mul(38 * r * r)); a.q = frame(d.add(v(0, 3.4 * r, 0)), v(0, 1, 0).sub(d.mul(3.4 * r))); a.v[LEF] = 1; e.v[GUNFIRE] = 1;
            for (int i = 0; i < 14; i++) { double u = ((s * 6.5 + i / 14.0) % 1) * 1.0; Act k = m.act("t" + i, "shell:26"); V3 n = e.q.forward(); k.p = e.p.add(n.mul(9 + 170 * u)).add(e.q.right().mul(i % 2 == 0 ? 1.1 : -1.1)); k.q = e.q; k.pace = 400; }
            see(m, e.at(1.4, 4.3, -13.5), mix(a.p, e.p.add(e.q.forward().mul(60)), 0.45 - 0.4 * cl(r * 2)), -6, f.lens(58, 76)); hand(m, s, 1.4);
        }, (s, b, x) -> { chased("guns", s, x); Act e = then("guns", s).get("foe"); x.many("flame", 5, e.at(0, -0.3, 8.8), 0.15, e.q.forward().mul(1.6), 0.1); x.many("haze", 2, e.at(0, -0.3, 8.4), 0.2, e.q.forward().mul(0.6), 0.1); if (s > 0.3) vapour("guns", "hero", s, 7, 1.5, x); });
        f.take("pull", 2, "gorge", 1, (s, b, m) -> {
            m.hour = 1700; Act h = m.act("hero", "su57"); fly(h, OUT, s, 230 * s - 60, 4); h.v[AB] = 1; h.v[LEF] = 1; Act r = m.act("rip", "rip"); r.in = "hero"; r.p = h.at(0, 0.99, 5.62);
            Act e = m.act("foe", "fantom"), g = m.act("foe2", "fantom"); fly(e, q -> OUT.at(q).add(v(7, 0, 5)), s - 0.36, 40, 3); fly(g, q -> OUT.at(q).add(v(-9, 0, -6)), s - 0.52, -50, 3); e.v[AB] = g.v[AB] = 1;
            V3 n = OUT.at(s + 0.02).sub(OUT.at(s - 0.02)).norm(); see(m, h.p.add(n.mul(up ? 17 : 14.5)).add(v(-6.2, 1.5, 5.4)), h.p.add(n.mul(-7)), 14 - 26 * s, f.lens(62, 80)); hand(m, s, 1.2);
        }, (s, b, x) -> { chased("pull", s, x); vapour("pull", "hero", s, 7, 1.1, x); });
        // ================================================================ the quiet: he stands on his tail
        f.take("cobra", 8, "air", 0.42, (s, b, m) -> {
            evening(m); double r = s * 0.55; V3 o = v(0, 246, 0); double[] x = {0}; Way he = q -> { double t = q, w = Math.max(0, Math.min(1.15, t - 0.2)), d = 95 * t - 65 / 1.15 * w * w / 2 - Math.max(0, t - 1.35) * 65 + Math.max(0, t - 1.6) * Math.max(0, t - 1.6) * 22; return o.add(v(-d, 13 * ease((t - 0.35) / 1.3), 0)); };
            double nose = r < 0.15 ? 0 : r < 1.15 ? 112 * ease((r - 0.15) / 1.0) : r < 1.45 ? 112 : 112 - 106 * ease((r - 1.45) / 0.85);
            Act a = m.act("hero", "su57"); a.p = AIR.add(he.at(r)); a.q = lie(270, nose, 4 * Math.sin(r * 3)); a.v[AB] = r > 1.3 ? 1 : 0; a.v[ELEV] = -cl(nose / 60) * 0.9 * (r < 1.4 ? 1 : -0.6); a.v[LEF] = 1; Act rp = m.act("rip", "rip"); rp.in = "hero"; rp.p = a.at(0, 0.99, 5.62);
            Act e = m.act("foe", "fantom"); e.p = AIR.add(o).add(v(39 - 100 * r, -1.5 + 5.6 * r, -9.4 + 1.6 * r)); e.q = lie(270, 4, -10 - 46 * step(r, 1.15, 1.7)); e.v[AB] = 1;
            if (s > 3.5) { Act k = m.act("arrow", "shell:10"); double t = s - 3.5; V3 from = AIR.add(he.at(3.5 * 0.55)).add(v(-3, -1.6, -1)); k.p = from.add(v(-(34 * t + 130 * t * t), 0.6 * t, -5 * t)); k.q = lie(270, 1, 0); k.pace = 60 + 200 * t; }
            double az = Math.toRadians(lerp(28, 104, ease(b / 7.4))), far = lerp(up ? 30 : 25, up ? 26 : 21.5, ease(b / 8)); V3 mid = AIR.add(he.at(r)).add(v(0, 1.2 + 1.4 * step(r, 0.4, 1.0) * (1 - step(r, 1.6, 2.1)), 0)); see(m, mid.add(v(far * Math.sin(az), lerp(-3.4, 1.6, ease(b / 8)), -far * Math.cos(az))), mid, lerp(-7, 5, b / 8), f.lens(46, 60) + (up ? 6 : 13) * step(r, 0.35, 1.0) * (1 - 0.55 * step(r, 1.6, 2.2))); hand(m, s, 0.22);
        }, (s, b, x) -> { double r = s * 0.55; Act a = then("cobra", s).get("hero"), e = then("cobra", s).get("foe"); double much = step(r, 0.2, 0.7) * (1 - step(r, 1.7, 2.2)); V3 go = v(-4.6 * (1 - 0.6 * step(r, 0.3, 1.3)) * 0.4, 0.04, 0); for (int i = 0; i < 18 * much; i++) { double k = i % 2 == 0 ? 1 : -1; x.puff(i % 5 == 0 ? "haze" : "dust", a.at(k * 7 * (0.16 + 0.8 * R.nextDouble()), 0.5 + 0.6 * R.nextDouble(), 1.4 - 4.5 * R.nextDouble()), go.add(rnd(0.05))); }
            for (int k = -1; k <= 1; k += 2) for (int i = 0; i < 3; i++) x.puff("flame", e.at(k * 0.8, 0, -8.6 + i), v(-1.2, 0, 0).add(rnd(0.05))); if (s > 3.5) { Act q = then("cobra", s).get("arrow"); for (int i = 0; i < 8; i++) x.puff(i < 3 ? "flame" : "haze", q.p.add(v(0.5 + 2.6 * i / 8.0, 0, 0)), v(0.12, 0.01, 0).add(rnd(0.03))); } });
        // ================================================================ and the drums are back
        f.take("kill", 2, "air", 1, (s, b, m) -> {
            evening(m); V3 o = AIR.add(v(0, 246, 0)), c = o.add(v(-92 * s, 0, 0)); Act e = m.act("foe", "fantom"); e.p = c; e.q = lie(270 + 160 * s, 8 - 60 * s, 40 + 420 * s); e.v[AB] = 0; e.on = s < 0.17;
            Act a = m.act("hero", "su57"); Way w = t -> o.add(v(62 - 170 * t - 20 * t * t, -0.6 + 1.1 * t, 0.9 - 3.4 * t)); fly(a, w, s, lerp(-20, 74, ease(s / 1.05)), 2); a.v[AB] = 1; Act rp = m.act("rip", "rip"); rp.in = "hero"; rp.p = a.at(0, 0.99, 5.62);
            V3 eye = o.add(v(-47 - 78 * s, 1.2, 3.6)); see(m, eye, mix(c, a.p, 0.55), 5, f.lens(50, 64)); double past = s - 0.92; hand(m, s, 0.6 + 2.2 * Math.exp(-past * past * 40)); jolt(m, s, 3.4);
        }, (s, b, x) -> { V3 c = AIR.add(v(-92 * s, 246, 0)), go = v(-3.9, 0.05, 0); if (s >= -0.02 && s < 0.32) { x.many("great", 7, c, 2.2, go, 0.24); x.many("ball", 12, c, 1.8, go, 0.42); x.many("cloud", 5, c, 2.6, go.mul(0.8), 0.22); x.many("soot", 8, c, 2, go.mul(0.9), 0.3); x.many("ember", 34, c, 0.8, go, 0.75); x.many("spark", 26, c, 0.6, go, 0.9); if (s < 0.06) x.puff("burst", c, go); } burn("kill", "hero", s, 1.38, -0.18, 7.6, 4, x); vapour("kill", "hero", s, 7, 0.8, x); });
        // ================================================================ and down again: two who came for the ground
        f.take("brrt", 3, "field", 1, (s, b, m) -> {
            m.hour = 11900; m.flat = FIELD.y; m.flatRgb = 0x5A4A38; String[] col = {"t72b3", "bmp2", "t72b3", "btr82", "t80bvm", "bmp2", "t72b3"}; for (int i = 0; i < col.length; i++) { Act a = m.act("c" + i, col[i]); a.p = FIELD.add(v(-96 + i * 14.5, 1.05, i % 2 == 0 ? 0.6 : -0.7)); a.q = lie(90 + (i * 37 % 9 - 4), 0, 0); }
            Act a = m.act("hog", "a10"); Way w = t -> FIELD.add(v(-236 + 158 * t, 47 - 30 * t + 4.4 * t * t, -3 + 3 * t)); fly(a, w, s, -6, 0); a.v[GUNFIRE] = s < 1.15 ? 1 : 0; a.v[LEF] = 0;
            see(m, FIELD.add(v(9.5, up ? 2.6 : 2.9, up ? 4.6 : 7.4)), mix(FIELD.add(v(-60, 6, 0)), a.p, step(s, 0.1, 1.0) * 0.8 + 0.1), 0, f.lens(lerp(42, 66, step(s, 0.7, 1.4)), lerp(56, 80, step(s, 0.7, 1.4)))); hand(m, s, 0.5 + 1.6 * cl(s / 1.2)); jolt(m, s - 1.28, 3);
        }, (s, b, x) -> {
            double front = -118 + 100 * s; Act a = then("brrt", s).get("hog"); V3 n = a.q.forward(); for (int i = 0; i < 6; i++) x.puff(i < 3 ? "flame" : "haze", a.at(0, -0.6, 8.4 + i * 0.5), n.mul(2.6).add(rnd(0.12)));
            if (s < 1.25) for (int i = 0; i < 9; i++) { double z = front + 5 * R.nextDouble() * (i % 3); V3 p = FIELD.add(v(z, 0.15, 1.7 * R.nextGaussian())); x.many("dust", 4, p, 0.25, v(0, 0.75, 0), 0.22); x.puff("soot", p, v(0, 0.35, 0)); x.many("spark", 3, p, 0.1, v(0, 0.5, 0), 0.5); x.puff("flame", p, v(0, 0.4, 0)); }
            for (int i = 0; i < 6; i++) { double c = -96 + i * 14.5; if (Math.abs(front - c) < 2.6) { V3 p = FIELD.add(v(c, 1.6, 0)); x.puff("burst", p, V3.ZERO); x.many("great", 3, p, 0.9, v(0, 0.3, 0), 0.18); x.many("ember", 22, p, 0.5, v(0, 0.6, 0), 0.5); x.many("cloud", 2, p, 1, v(0, 0.35, 0), 0.1); } else if (front > c + 3 && R.nextInt(2) == 0) { V3 p = FIELD.add(v(c, 1.9, 0)); x.puff("flame", p, v(0, 0.06, 0)); x.puff("soot", p, v(0.05, 0.22, 0)); } }
        });
        f.take("carpet", 3, "field", 1, (s, b, m) -> {
            m.hour = 11950; m.flat = FIELD.y; m.flatRgb = 0x5A4A38; V3 vel = v(84, 0, 0), o = FIELD.add(v(-150, 92, 0)).add(vel.mul(s)); Act a = m.act("buff", "b52"); a.p = o; a.q = lie(90, 1.5, 0); a.v[BAY] = 1; a.v[N1] = 1;
            for (int i = 0; i < 36; i++) { double t0 = -2.6 + i * 0.12, t = s - t0; if (t < 0 || t > 4.2) continue; V3 from = FIELD.add(v(-150 + 84 * t0 + (i % 2 == 0 ? -2 : 2), 92 - 3.2, i % 2 == 0 ? 0.6 : -0.6)); double y = from.y - 17 * t * t / 2 - 3 * t; if (y < FIELD.y) continue; Act k = m.act("b" + i, "shell:23"); k.p = v(from.x + 82 * t, y, from.z); double down = Math.toDegrees(Math.atan2(17 * t + 3, 82)); k.q = lie(90, -down, 0); k.pace = 80; }
            V3 eye = o.add(v(lerp(34, 22, b / 3), -9, up ? 46 : 41)); see(m, eye, o.add(v(-6, up ? -16 : -14, 0)), up ? 0 : 6, f.lens(58, 72)); hand(m, s, 0.5);
        }, (s, b, x) -> {
            for (int i = 0; i < 36; i++) { double t0 = -2.6 + i * 0.12, fall = (-3 + Math.sqrt(9 + 2 * 17 * 88.8)) / 17, hit = t0 + fall; if (s >= hit && s < hit + 0.05) { V3 p = v(FIELD.x - 150 + 84 * t0 + 82 * fall, FIELD.y + 1.5, (i % 2 == 0 ? 7 : -7) + 3 * R.nextGaussian()); x.puff("burst", p, V3.ZERO); x.many("great", 9, p, 2.2, v(0, 0.35, 0), 0.32); x.many("cloud", 7, p, 2.6, v(0, 0.4, 0), 0.22); x.many("ember", 26, p, 1, v(0, 0.9, 0), 0.7); x.many("dust", 14, p, 1.5, v(0, 0.25, 0), 0.75); } }
        });
        // ================================================================ above it all
        f.take("armada", 8, "air", 1, (s, b, m) -> {
            evening(m); V3 vel = way(270, 0).mul(70), o = v(0, 238, 0).add(vel.mul(s)); Act a = free(m, "hero", "su57", o, 270, 2, 0); Act r = m.act("rip", "rip"); r.in = "hero"; r.p = a.at(0, 0.99, 5.62);
            String[] v1 = {"f22", "su47", "j20", "su35", "rafale", "typhoon", "f15", "mig29", "f16", "gripen", "mig31", "su34"}; for (int i = 0; i < v1.length; i++) { int row = i / 2 + 1; double k = i % 2 == 0 ? -1 : 1; Act w = free(m, "w" + i, v1[i], o.add(v(row * 15, row * 0.8, k * row * 15)), 270, 2, 0); w.p = w.p.add(v(0.4 * Math.sin(s * 1.1 + i), 0.5 * Math.sin(s * 1.4 + i * 2), 0.4 * Math.sin(s * 0.9 + i * 3))); w.v[AIL] = 0.12 * Math.sin(s * 2 + i); }
            Object[][] big = {{"b2", 105, -8, 0}, {"tu160", 150, 6, -64}, {"b52", 160, 6, 66}, {"sr71", 86, 16, -34}, {"a10", 84, -6, 40}, {"su25", 98, -6, -26}, {"vulcan", 200, 10, -26}, {"h6", 205, 10, 30}, {"mirage4", 118, 12, 36}, {"an225", 268, 16, 0}, {"an124", 262, 6, -108}, {"c17", 256, 6, 104}, {"il76", 316, 12, -60}, {"f35b", 72, 10, 0}, {"fantom", 120, -12, -58}, {"me262", 128, -14, 60}};
            for (int i = 0; i < big.length; i++) { Act w = free(m, "g" + i, (String) big[i][0], o.add(v(((Number) big[i][1]).doubleValue(), ((Number) big[i][2]).doubleValue(), ((Number) big[i][3]).doubleValue())), 270, 2, 0); w.p = w.p.add(v(0, 0.6 * Math.sin(s * 0.8 + i), 0)); }
            double e = ease((b - 1.1) / 6.6); V3 near = v(-8.4, 1.9, 5.4), far = up ? v(-66, 25, 17) : v(-60, 17, 27); V3 off = mix(near, far, e * e * 0.35 + e * 0.65); see(m, a.p.add(off), mix(a.at(0, 0.9, 5), AIR.add(o).add(v(62, 3, 0)), ease((b - 1.4) / 4.4)), 0, f.lens(lerp(34, 50, e), lerp(46, 64, e))); hand(m, s, 0.2);
        }, (s, b, x) -> { for (Act a : then("armada", s).cast) { if (a.id.equals("rip")) continue; double half = switch (a.id) { case "su57" -> 7.0; case "b2" -> 26; case "tu160" -> 27; case "b52", "an124", "an225", "c17", "il76" -> 28; default -> 5.6; }; for (int i = 0; i < 3; i++) for (int k = -1; k <= 1; k += 2) x.puff("thread", a.at(k * half * 0.98, 0, -2).add(v(3.5 * i / 3.0, 0, 0)), v(-0.05, 0, 0)); } });
        // ================================================================ away into the sun, and the name
        f.take("title", 10, "air", 1, (s, b, m) -> {
            evening(m); m.hour = 12400; V3 o = v(-40 - 62 * s, 242, 0); String[] nine = {"su57", "f22", "su47", "j20", "su35", "rafale", "typhoon", "f15", "mig29"}; for (int i = 0; i < nine.length; i++) { int row = (i + 1) / 2; double k = i % 2 == 0 ? 1 : -1, go = ease((s - 0.25) / 4.2); Act a = free(m, i == 0 ? "hero" : "w" + i, nine[i], o.add(v(row * 13 - go * 14, row * 1.0 + go * row * 9, k * row * (13 + 34 * go))), 270 + k * row * 7 * go, 5 + 9 * go, k * (row == 0 ? 0 : 16 + 26 * go)); a.v[AB] = 1; }
            see(m, AIR.add(v(6 - 22 * s, 236.5 + 0.8 * s, up ? 0 : 3)), AIR.add(v(-120 - 30 * s, up ? 236 : 244, 0)), 0, f.lens(48, 62)); hand(m, s, 0.12);
        }, (s, b, x) -> { if (s > 0.02 && s < 2.4) for (Act a : then("title", s).cast) for (int k = -1; k <= 1; k += 2) { V3 out = a.q.right().mul(k * (0.75 + 0.35 * R.nextDouble())).add(v(-2.4, 0.22 + 0.3 * R.nextDouble(), 0)); V3 p = a.at(k * 1.2, -0.7, -4); x.puff("ember", p, out); for (int i = 0; i < 3; i++) x.puff("flare", p.add(rnd(0.3)), out.add(rnd(0.06))); x.puff("flame", p, out); x.puff("haze", p, out.mul(0.9)); } for (Act a : then("title", s).cast) for (int i = 0; i < 4; i++) x.puff("thread", a.at(0, 0, -7).add(v(3.1 * i / 4.0, 0, 0)), v(-0.05, 0, 0)); });
    }
}
