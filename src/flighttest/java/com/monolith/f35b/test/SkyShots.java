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

    void write() {
        // ================================================================ I. before dawn
        f.take("strip", 4, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < LAMPS; i++) if (b > 0.35 + (LAMPS - 1 - i) * 0.21) { m.lamps.set(i); for (int k = -1; k <= 1; k += 2) m.boxes.add(new double[]{BASE.x + 10 + i * LAMP_STEP, BASE.y + 0.5, BASE.z + k * LAMP_SIDE, 0.5, 0.5, 0.5, 0xFFD890, 1}); }
            stands(m, "hero", "su57", 74, 0, 270); see(m, BASE.add(v(0.5 + 3.2 * s, 0.62 + 0.25 * s, 1.1)), BASE.add(v(74, 3.4, 0)), 0, f.lens(27, 40)); hand(m, s, 0.12);
        });
        f.take("line", 4, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); String[] who = {"f16", "f22", "j20", "su47", "typhoon", "rafale", "su35", "f15", "mig29"};
            for (int i = 0; i < who.length; i++) stands(m, "p" + i, who[i], 10 + i * 17.5, 70, 0);
            double x = 21 + 17 * s; see(m, BASE.add(v(x, 1.45, 55.2)), BASE.add(v(x + 13, 2.5, 66)), 0, f.lens(50, 66)); hand(m, s, 0.2);
        });
        f.take("walk", 4, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[CANOPY] = 1; double x = 53.2 + 1.55 * s; Act r = man(m, x, -1.6, -90); r.walked = 1.55 * s; r.pace = 1.55;
            see(m, BASE.add(v(x - 3.1, 0.62, -0.75)), BASE.add(v(x + 6, 2.35, -1.25)), 0, f.lens(48, 62)); hand(m, s, 0.35);
        });
        f.take("glass", 2, "base", (s, b, m) -> {
            night(m); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[CANOPY] = 1 - ease(b / 1.5); Act r = m.act("rip", "rip"); r.in = "hero"; r.p = a.at(0, 0.99, 5.62);
            see(m, a.at(2.05 - 0.3 * s, 1.35, 7.35 - 0.3 * s), a.at(0, 0.98, 5.6), 0, f.lens(27, 40)); hand(m, s, 0.2);
        });
        f.take("fire", 2, "base", 1, (s, b, m) -> {
            night(m); for (int i = 0; i < LAMPS; i++) m.lamps.set(i); Act a = stands(m, "hero", "su57", 74, 0, 262); a.v[ELEV] = 0.9 * Math.sin(b * 6.2) * (1 - cl(b - 1)); a.v[RUD] = 0.9 * Math.cos(b * 6.2) * (1 - cl(b - 1)); a.v[AB] = b > 1 ? 1 : 0; a.v[N1] = 0.5 + 0.5 * cl(b);
            see(m, a.at(3.3 - 0.5 * s, 0.55, -13.6 + 0.8 * s), a.at(0.15, -0.12, -7.6), 0, f.lens(34, 48)); hand(m, s, 0.2); if (b > 1) hand(m, s * 3, 0.8);
        }, (s, b, x) -> { });
        // ================================================================ the ship at sunrise
        f.take("ship", 4, "sea", (s, b, m) -> {
            m.hour = 23350; Act q = ship(m, s); wing(m, q); aboard(m, q, "cat", "su47", -5, -8, 0); double e = ease(b / 4);
            see(m, q.at(lerp(up ? 24 : 34, up ? 10 : 15, e), lerp(5, 37, e), lerp(-150, -104, e)), q.at(lerp(4, -1, e), lerp(16, 14, e), 10), 0, f.lens(46, 60)); hand(m, s, 0.15);
        });
        f.take("cat", 4, "sea", 1, (s, b, m) -> {
            m.hour = 23500; Act q = ship(m, s); wing(m, q); Act a = rail(m, q, "cat", "su47", -5, -8); a.v[AB] = b > 1.4 ? 1 : 0; a.v[ELEV] = 0.8 * Math.sin(b * 5) * (1 - cl(b - 1.6)); a.v[N1] = cl(0.3 + b / 3); double sit = 0.12 * ease(b - 1.2); a.p = a.p.add(v(0, -sit, 0)); a.q = a.q.mul(Quat.axisAngle(v(1, 0, 0), -Math.toRadians(sit * 9)));
            see(m, q.at(lerp(-7.7, -6.4, ease(b / 4)), 13.2 + 0.85, lerp(15.5, 9.5, ease(b / 4))), a.at(0.15, -0.35, 3.2), up ? 3 : 5, f.lens(44, 56)); hand(m, s, 0.15 + 0.35 * cl((b - 1.4) / 2.6));
        }, (s, b, x) -> { });
        // ================================================================ II. up
        f.take("launch", 4, "sea", 1, (s, b, m) -> {
            m.hour = 23600; Act q = ship(m, s + 3); wing(m, q); double go = thrown(s + 0.42) - 8; Act a = rail(m, q, "cat", "su47", -5, go);
            V3 eye = q.at(-3.4, 19.9, 87); double past = go - 87; V3 to = a.at(0, 0.2, 1); see(m, eye, to, up ? 0 : -6 * step(s, 0.7, 1.4), f.lens(lerp(40, 74, step(go, 20, 76)) - 22 * step(go, 110, 210), lerp(52, 88, step(go, 20, 76)) - 26 * step(go, 110, 210))); hand(m, s, 0.3 + 1.5 * Math.exp(-past * past / 700));
        }, (s, b, x) -> { });
        f.take("abeam", 2, "sea", 1, (s, b, m) -> {
            m.hour = 23700; Act q = ship(m, s + 6); wing(m, q); double go = thrown(s + 0.95) - 8; Act a = rail(m, q, "cat", "rafale", 5, go);
            see(m, q.at(5 - (up ? 13 : 10.5), deck(Math.min(80, go)) + 1.0, go - 3 + 9 * s), a.at(0, 0.15, 0.6 - 2 * s), 7, f.lens(50, 66)); hand(m, s, 0.6);
        }, (s, b, x) -> { });
        f.take("climb", 2, "base", 1, (s, b, m) -> {
            m.hour = 23750; m.flat = BASE.y; m.flatRgb = 0x4A4E50; for (int i = 0; i < LAMPS; i++) { m.lamps.set(i); for (int k = -1; k <= 1; k += 2) m.boxes.add(new double[]{BASE.x + 10 + i * LAMP_STEP, BASE.y + 0.5, BASE.z + k * LAMP_SIDE, 0.5, 0.5, 0.5, 0xFFD890, 1}); }
            Way w = q -> { double X = 40 + 74 * q + 12 * q * q, r = Math.max(0, X - 74), turn = Math.min(r, 95); return BASE.add(v(74 + (r <= 0 ? X - 74 : 60 * Math.sin(turn / 60)), 1.9 + (r <= 0 ? 0 : 60 * (1 - Math.cos(turn / 60)) + Math.max(0, r - 95)), 0)); };
            Act a = m.act("hero", "su57"); fly(a, w, s, 0, 9 * step(s, 0.2, 0.5)); a.q = a.q.mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(120 * step(s, 0.62, 1.2)))); a.v[GEAR] = 1 - step(s, 0.45, 0.95); a.v[AB] = 1; a.v[LEF] = 0.7;
            Act was = new Act("was", "su57"); fly(was, w, s - 0.2, 0, 0); V3 back = was.q.forward(); see(m, a.p.sub(back.mul(up ? 17 : 14.5)).add(v(0, 2.1 - 1.0 * s, 3.6)), a.p.add(back.mul(7)), 8 - 16 * s, f.lens(66, 80)); hand(m, s, 1.2);
        }, (s, b, x) -> { });
        f.take("hover", 4, "sea", 1, (s, b, m) -> {
            m.hour = 500; Act q = ship(m, s); wing(m, q); double e = in(b / 3.4), h = 9.5 * e, off = Math.max(0, b - 2.7); Act a = m.act("lift", "f35b"); a.p = q.at(-6 - off * off * 5, 13.2 + a.cg + h, -44 + off * off * 9); a.q = q.q.mul(lie(-28 - 46 * ease(b / 3.5), 3 - 5 * cl(off), -10 * ease(off))); a.v[GEAR] = 1 - step(b, 2.2, 3.6); a.v[NOZZLE] = 1 - 0.35 * ease(off); a.v[DOORS] = 1; a.v[FAN] = 1; a.v[HOVER] = 1; a.v[AB] = 0;
            double an = Math.toRadians(lerp(205, 158, ease(b / 4))), far = up ? 19 : 16.5; see(m, q.at(-6 + far * Math.sin(an), 13.2 + 1.3 + 0.9 * s, -44 + far * Math.cos(an)), a.at(0, 0.1, 0.5), 0, f.lens(54, 66)); hand(m, s, 0.45);
        }, (s, b, x) -> { });
        f.take("swan", 2, "air", 1, (s, b, m) -> {
            evening(m); double t = s - 0.25; V3 vel = way(300, 24).mul(118); Act a = free(m, "swan", "tu160", v(0, 197, 0).add(vel.mul(t)), 300, 27, -8); a.v[AB] = 1; a.sweep = 0.35;
            see(m, AIR.add(v(-74, 210 + 9 * s, 8 + 14 * s)), a.at(0, 0, 4), up ? 0 : -8, f.lens(52, 70)); hand(m, s, 0.7);
        }, (s, b, x) -> { });
        f.take("spirit", 2, "air", 1, (s, b, m) -> {
            evening(m); V3 vel = way(262, 0).mul(92); Act a = free(m, "spirit", "b2", v(0, 226, 0).add(vel.mul(s)), 262, 2, lerp(-16, 14, ease(b / 2)));
            see(m, a.p.add(v(lerp(26, 6, b / 2), 31, lerp(16, 9, b / 2))), a.p.add(v(-3, 0, 0)), up ? 78 : 22, f.lens(66, 74)); hand(m, s, 0.35);
        }, (s, b, x) -> { });
        // ================================================================ eight names, one a beat
        String[] who = {"f22", "su47", "j20", "typhoon", "sr71", "mig29", "f15", "su35"};
        double[][] lies = {{300, 14, 62}, {250, 34, -28}, {285, -4, -74}, {215, 22, 48}, {270, 4, 18}, {318, 46, 20}, {240, -8, 100}, {292, 28, -52}};
        double[][] eyes = {{-9.5, 3.4, 10.5}, {8.4, -3.2, 12}, {-5, 5.8, 12.6}, {9.5, 2.0, 8.5}, {-11, 4.0, 17}, {-7.2, -3.0, 11.5}, {4.5, 6.4, 11.5}, {8.2, 2.6, 11.5}};
        for (int i = 0; i < who.length; i++) {
            final int k = i; f.take("name" + (i + 1), 1, "air", 1, (s, b, m) -> {
                evening(m); m.hour = k % 2 == 0 ? 12150 : 12450; double[] l = lies[k], e = eyes[k]; V3 vel = way(l[0], l[1] * 0.5).mul(80); Act a = free(m, "star", who[k], v(k * 40, 232, k * 30).add(vel.mul(s)), l[0], l[1], l[2] + (k % 2 == 0 ? 60 : -60) * s); a.v[AB] = 1; a.v[LEF] = 0.55; a.v[ELEV] = -0.4;
                double far = (up ? 1.42 : 1.08) - 0.16 * out(b); see(m, a.p.add(lie(l[0], l[1] * 0.4, l[2] * 0.2).rot(v(e[0] * far, e[1] * far, -e[2] * far))), a.at(0, 0, 0.6), k % 2 == 0 ? 7 : -7, f.lens(50, 56)); jolt(m, s, 1.5); hand(m, s, 0.5);
            }, (s, b, x) -> { });
        }
        // ================================================================ through the sound
        f.take("boom", 4, "sea", 1, (s, b, m) -> {
            m.hour = 1200; m.flat = SEA.y; Act a = m.act("fast", "mig31"); Way w = t -> SEA.add(v(-300 + 215 * t, 7.4 + 0.5 * Math.sin(t * 3), 3 * Math.sin(t * 2))); fly(a, w, s, 0, 1); a.v[AB] = 1;
            see(m, SEA.add(v(30, 3.1, up ? 15 : 17)), a.at(0, 0.3, 4), 0, f.lens(lerp(24, 72, step(s, 0.75, 1.5)), lerp(32, 86, step(s, 0.75, 1.5)))); double past = s - 330 / 215.0; hand(m, s, 0.35 + 3.2 * Math.exp(-Math.abs(past) * 5)); jolt(m, past, 3);
        }, (s, b, x) -> { });
        // ================================================================ above it all
        f.take("armada", 8, "air", 1, (s, b, m) -> {
            evening(m); V3 vel = way(270, 0).mul(70), o = v(0, 238, 0).add(vel.mul(s)); Act a = free(m, "hero", "su57", o, 270, 2, 0); Act r = m.act("rip", "rip"); r.in = "hero"; r.p = a.at(0, 0.99, 5.62);
            String[] v1 = {"f22", "su47", "j20", "su35", "rafale", "typhoon", "f15", "mig29", "f16", "gripen", "mig31", "su34"}; for (int i = 0; i < v1.length; i++) { int row = i / 2 + 1; double k = i % 2 == 0 ? -1 : 1; Act w = free(m, "w" + i, v1[i], o.add(v(row * 15, row * 0.8, k * row * 15)), 270, 2, 0); w.p = w.p.add(v(0.4 * Math.sin(s * 1.1 + i), 0.5 * Math.sin(s * 1.4 + i * 2), 0.4 * Math.sin(s * 0.9 + i * 3))); w.v[AIL] = 0.12 * Math.sin(s * 2 + i); }
            Object[][] big = {{"b2", 105, -8, 0}, {"tu160", 150, 6, -64}, {"b52", 160, 6, 66}, {"sr71", 86, 16, -34}, {"a10", 84, -6, 40}, {"su25", 98, -6, -26}, {"vulcan", 200, 10, -26}, {"h6", 205, 10, 30}, {"mirage4", 118, 12, 36}, {"an225", 268, 16, 0}, {"an124", 262, 6, -108}, {"c17", 256, 6, 104}, {"il76", 316, 12, -60}, {"f35b", 72, 10, 0}, {"fantom", 120, -12, -58}, {"me262", 128, -14, 60}};
            for (int i = 0; i < big.length; i++) { Act w = free(m, "g" + i, (String) big[i][0], o.add(v(((Number) big[i][1]).doubleValue(), ((Number) big[i][2]).doubleValue(), ((Number) big[i][3]).doubleValue())), 270, 2, 0); w.p = w.p.add(v(0, 0.6 * Math.sin(s * 0.8 + i), 0)); }
            double e = ease((b - 1.3) / 6.2); V3 near = v(-8.6, 2.0, 5.6), far = up ? v(-118, 34, 30) : v(-104, 30, 46); V3 off = mix(near, far, e * e * 0.4 + e * 0.6); see(m, a.p.add(off), mix(a.at(0, 0.9, 5), AIR.add(o).add(v(90, 2, 0)), ease((b - 1.6) / 4)), 0, f.lens(lerp(34, 52, e), lerp(46, 66, e))); hand(m, s, 0.2);
        }, (s, b, x) -> { });
    }
}
