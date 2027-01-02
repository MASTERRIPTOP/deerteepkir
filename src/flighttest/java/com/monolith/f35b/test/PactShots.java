package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.test.SkyScript.Act;
import com.monolith.f35b.test.SkyScript.Moment;

import java.util.List;

import static com.monolith.f35b.test.MonoSet.C;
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

/** "The pact": one side fires a tank at the other and does him no harm, he answers and does none either, and they shake hands. Cut on the beats of its song, 113 a minute, sixteen of them before the blow. */
final class PactShots {
    private final SkyScript f; private final boolean up;
    PactShots(SkyScript f) { this.f = f; up = f.up; }
    static final double B = SkyScript.BEAT, TX = -20, MX = 14; static final int RED = 0xFF2412, CYAN = 0x22E6F2, CORE = 0xFFC08A, ICE = 0xC8FCFF;
    /** The place of the meeting, x to the east where the other one stands, z to the south. */
    private static V3 p(double x, double up, double z) { return C.add(v(x, up, 118 + z)); }
    private static final V3 EAST = v(1, 0, 0);

    // ================================================================== the light of an evening
    private void dusk(Moment m, long hour) { m.hour = hour; m.ground = false; m.clouds = false; m.flat = C.y; }

    // ================================================================== the two
    private static Doll rip() { return FeastShots.rip(); }
    private static Doll mate() { return FeastShots.mate(); }
    private static void folded(Doll d) { d.handR = d.p.add(d.q.rot(v(-.15, 1.10, -.25))); d.handL = d.p.add(d.q.rot(v(.15, 1.02, -.22))); }
    private static void eyes(Moment m, Doll d, double k, int rgb) { if (k <= 0) return; V3 e = m.eye.sub(d.face).norm().mul(.06); double ahead = e.norm().dot(d.gaze.rot(v(0, 0, -1))); if (ahead < .1) return; k *= cl(ahead * 2.2); for (int s = -1; s <= 1; s += 2) { V3 o = d.face.add(d.gaze.rot(v(.117 * s, .055, 0))).add(e); m.glow(o, .055, rgb, 1.2 * k); m.glow(o, .26, rgb, .55 * k); } }
    /** In the hatch of his tank, which stands at x, nose to the east. */
    private static Doll hatch(V3 tank, double pitch) { Doll d = rip(); Quat q = lie(90, pitch, 0); d.at(tank.add(q.rot(v(-.62, 1.86, .80))), 90); return d; }
    /** The gun: where its mouth is when it looks to the east. */
    private static V3 mouth(V3 tank, Quat q) { return tank.add(q.rot(v(0, 2.19, -6.5))); }
    private static Act tank(Moment m, double turret, double kick, double back) { Act a = land(m, "rt", "t14", p(TX - back, 0, 0), 90, 0); a.q = lie(90, 1.7 * kick, 0); a.ch(4, turret).ch(5, .02).ch(30, kick); return a; }

    /** His ground: what grows where he stands, square by square, with lights in it that breathe. */
    private static void sculk(Moment m, double cx, double R, double k, double t, double bare) {
        Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p(cx, .5, 0), false); int r = (int) Math.ceil(R);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) { double d = Math.hypot(x, z), e = R * (.72 + .5 * odd(x * 31 + 7, z)); if (d > e || d < bare) continue; double X = Math.floor(cx) + x, Z = z, n = odd(x * 13 + 5, z * 7 + 3); int c = n > .7 ? 0x0D3540 : n > .35 ? 0x0A2730 : 0x071C24; i.quad(p(X, .014, Z), p(X + 1, .014, Z), p(X + 1, .014, Z + 1), p(X, .014, Z + 1), v(0, 1, 0), c); }
        i.on(Ink.PLAIN, p(cx, .5, 0), true);
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) { double d = Math.hypot(x, z), e = R * (.72 + .5 * odd(x * 31 + 7, z)); if (d > e || d < bare) continue; for (int q = 0; q < 3; q++) { double o = odd(x * 17 + q, z * 5 + 11); if (o < .55) continue; double X = Math.floor(cx) + x + .0625 * Math.floor(14 * odd(x + q * 3, z + 40)), Z = z + .0625 * Math.floor(14 * odd(x + 60, z + q * 9)), b = k * (.35 + .65 * Math.pow(Math.max(0, Math.sin(t * 2.6 - d * .9 + o * 3)), 2)), w = o > .88 ? .125 : .0625; i.quad(p(X, .02, Z), p(X + w, .02, Z), p(X + w, .02, Z + w), p(X, .02, Z + w), v(0, 1, 0), shade(o > .8 ? ICE : CYAN, b)); } }
    }
    /** Burnt earth, the darker the nearer. */
    private static void scorch(Moment m, double cx, double R, double bare) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p(cx, .5, 0), false); for (int k = 0; k < 420; k++) { double a = odd(k, 1) * 2 * Math.PI, d = R * Math.sqrt(odd(k, 2)) * (.6 + .6 * odd(k, 6)); if (d < bare) continue; double w = .125 * (1 + Math.floor(4 * odd(k, 3))), X = Math.floor((cx + Math.cos(a) * d) * 8) / 8, Z = Math.floor(Math.sin(a) * d * 8) / 8, h = .022 + .0004 * (k % 11); int c = odd(k, 4) > .5 ? 0x14110F : 0x201A16; i.quad(p(X, h, Z), p(X + w, h, Z), p(X + w, h, Z + w), p(X, h, Z + w), v(0, 1, 0), c); } }

    /** What a shell does where it meets him: e seconds ago. */
    private static void burst(Moment m, V3 o, double e, double size) {
        if (e < 0) return; if (e < .8) { double g = Math.pow(1 - e / .8, 1.5), R = size * (1 - Math.exp(-e * 11)); m.glow(o, size * (1.3 + 1.6 * g), 0xFFF4DC, 1.5 * Math.pow(Math.max(0, 1 - e / .22), 1.4)); m.glow(o, size * 5.5, 0xFF9A48, .55 * g);
            for (int k = 0; k < 34; k++) { double a = odd(k, 1) * 2 * Math.PI, h = odd(k, 2) * .95, c = Math.sqrt(1 - h * h), far = R * (.35 + .75 * odd(k, 3)); V3 q = o.add(v(Math.cos(a) * c * far, h * far * 1.1 + 1.6 * e, Math.sin(a) * c * far)); m.glow(q, size * (.30 + .34 * odd(k, 4)) * (1 - .35 * e), k % 3 == 0 ? 0xFFE0A0 : k % 3 == 1 ? 0xFFA450 : 0xFF6A24, .95 * g); } }
        if (e < 1.5) { Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o, false); for (int k = 0; k < 46; k++) { double a = odd(k, 11) * 2 * Math.PI, s = 5 + 11 * odd(k, 12), u = 5 + 10 * odd(k, 13), x = Math.cos(a) * s * e, z = Math.sin(a) * s * e, y = .3 + u * e - 9.8 * e * e; if (o.y + y < C.y + .05) continue; double w = .05 + .12 * odd(k, 14); i.push(); i.move(o.add(v(x, y, z))).turn(v(odd(k, 15) - .5, .7, odd(k, 16) - .5).norm().x, .8, .3, 700 * e * odd(k, 17)); i.box(-w, -w, -w, w, w, w, odd(k, 18) > .5 ? 0x5B4230 : 0x3A3532); i.pop(); }
            for (int k = 0; k < 40; k++) { double a = odd(k, 21) * 2 * Math.PI, s = 9 + 16 * odd(k, 22), u = 3 + 13 * odd(k, 23), l = .35 + .8 * odd(k, 24); if (e > l) continue; double q = (1 - Math.exp(-2.2 * e)) / 2.2; V3 w = o.add(v(Math.cos(a) * s * q, .2 + u * q - 4 * e * e, Math.sin(a) * s * q)); m.glow(w, .06, 0xFFD48A, 1.3 * (1 - e / l)); m.glow(w, .26, 0xFF7A28, .45 * (1 - e / l)); } }
    }
    /** And the smoke of it: k how much is left. */
    private static void smoke(Moment m, V3 o, double e, double size, double k) { for (int i = 0; i < 46; i++) { double a = odd(i, 31) * 2 * Math.PI, h = odd(i, 32), c = Math.sqrt(1 - .7 * h * h), far = size * (.3 + .8 * odd(i, 33)) * (1 - Math.exp(-3.2 * e - .2)), rise = .35 * e * (.5 + odd(i, 34)); m.puff(o.add(v(Math.cos(a) * c * far + .5 * e, h * size * .95 * (1 - Math.exp(-2.5 * e - .2)) + rise, Math.sin(a) * c * far)), size * (.34 + .30 * odd(i, 35)) * (1 + .22 * e), k * (.55 + .45 * odd(i, 36))); } }

    /** A ring that stands across its way. */
    private static void hoop(Ink i, V3 o, V3 way, double r, double w, int rgb) { V3 a = way.cross(v(0, 1, 0)).norm(), b = a.cross(way).norm(); int n = 30; for (int k = 0; k < n; k++) { double s = 2 * Math.PI * k / n, t = 2 * Math.PI * (k + 1) / n; V3 x = a.mul(Math.cos(s)).add(b.mul(Math.sin(s))), z = a.mul(Math.cos(t)).add(b.mul(Math.sin(t))); i.quad(o.add(x.mul(r + w)), o.add(z.mul(r + w)), o.add(z.mul(r - w)), o.add(x.mul(r - w)), way.neg(), rgb); i.quad(o.add(x.mul(r - w)), o.add(z.mul(r - w)), o.add(z.mul(r + w)), o.add(x.mul(r + w)), way, rgb); } }
    /** What he sends: rings one after another from his chest, as far as `to`. s: seconds since the first. */
    private static void song(Moment m, double s, double to) {
        if (s < 0) return; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p(MX - 4, 1.2, 0), true); V3 o = p(MX - .5, 1.22, 0), w = v(-1, .01, 0).norm(); double V = 62;
        for (int k = 0; k < 15; k++) { double d = V * (s - .045 * k); if (d < 0 || d > to) continue; double r = .25 + .078 * d, g = (1 - .55 * d / to) * (1.15 - .05 * k); V3 q = o.add(w.mul(d)); hoop(i, q, w, r, .055 + .004 * d, shade(CYAN, g)); hoop(i, q.add(w.mul(.02)), w, r, .02 + .0015 * d, shade(ICE, g)); m.glow(q, r * 1.5, CYAN, .22 * g); }
        double c = Math.exp(-s * 4); m.glow(o, 1.1 + 1.5 * c, CYAN, .9 * c); m.glow(o, 4.5, CYAN, .3 * c);
    }
    private static Doll walk(Doll d, V3 at, double heading, double n) { return MonoShots.walk(d, at, heading, n, 1); }

    // ================================================================== those who stand behind them
    /** Dark and tall, a light in the breast that beats. */
    private static void guard(Moment m, V3 o, double heading, double t, int seed) {
        Ink i = m.ink; i.home(); i.on(Ink.PLAIN, o.add(v(0, 1.2, 0)), false); double h = 1.05 + .16 * odd(seed, 1), sway = 2.2 * Math.sin(t * 1.9 + seed); int a = 0x0B2C36, b = 0x12404C, c = 0x08202A; i.push(); i.move(o).turn(0, 1, 0, -heading).size(h);
        for (int s = -1; s <= 1; s += 2) { i.box(s * .24 - .17, 0, -.17, s * .24 + .17, .82, .17, c); i.push(); i.move(s * .62, 1.95, 0).turn(1, 0, 0, sway * s); i.box(-.17, -1.35, -.17, .17, .12, .17, b); i.pop(); i.push(); i.move(s * .34, 2.62, 0).turn(0, 0, 1, -s * 24); i.box(-.07, 0, -.06, .07, .55, .06, 0x1C6470); i.pop(); }
        i.box(-.46, .80, -.26, .46, 2.06, .26, a); i.box(-.40, 2.02, -.32, .40, 2.66, .30, b); i.on(Ink.PLAIN, o.add(v(0, 1.2, 0)), true); double g = .55 + .45 * Math.max(0, Math.sin(t * 5.9 + seed * .7)); for (int q = 0; q < 3; q++) for (int s = -1; s <= 1; s += 2) i.box(s * .20 - .13, 1.20 + .22 * q, -.285, s * .20 + .13, 1.28 + .22 * q, -.262, shade(CYAN, g)); for (int s = -1; s <= 1; s += 2) i.box(s * .17 - .07, 2.30, -.335, s * .17 + .07, 2.39, -.322, ICE); i.pop();
        m.glow(o.add(Quat.axisAngle(v(0, 1, 0), -Math.toRadians(heading)).rot(v(0, 1.45 * h, -.5))), .9, CYAN, .35 * g);
    }
    private static final String[] HIS = {"t14", "t90m", "leopard2a7", "abramsx", "k2", "challenger3", "t80bvm", "merkava4", "leclerc", "type10", "tigr", "bmp3"};
    /** Both hosts, k: how brightly they burn. */
    private static void hosts(Moment m, double t, double k, double near) {
        int n = 0; for (int r = 0; r < 4; r++) for (int i = 0; i < 7; i++, n++) { V3 q = p(-13 - 10.5 * r - 1.5 * Math.abs(i - 3), 0, (i - 3) * 8.2 + (r % 2) * 3); if (q.sub(m.eye).len() < near) continue; Act a = land(m, "h" + n, HIS[(n * 5 + r) % HIS.length], q, 90, 0); a.ch(4, 0); lamps(m, a, k); }
        for (int r = 0; r < 6; r++) for (int i = 0; i < 13; i++) { V3 q = p(9.5 + 4.4 * r + .9 * odd(r, i), 0, (i - 6) * 3.9 + 1.9 * (r % 2) + odd(i, r)); if (q.sub(m.eye).len() < near) continue; guard(m, q, 270 + 6 * (odd(i, r + 9) - .5), t, r * 17 + i); }
    }
    /** A light that runs outward from their hands over the ground: his half red, the other half his friend's. */
    private static void oath(Moment m, double s, double k) {
        if (s < 0 || k <= 0) return; Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p(0, .5, 0), true); int n = 72; for (int q = 0; q < 4; q++) { double R = 17 * (s - .12 * q); if (R <= .2) continue; double w = .10 + .016 * R, g = k * Math.exp(-.45 * (s - .12 * q)) * (1 - .18 * q); for (int j = 0; j < n; j++) { double a = 2 * Math.PI * j / n, b = 2 * Math.PI * (j + 1) / n; boolean his = Math.cos((a + b) / 2) < 0; for (int l = 0; l < 2; l++) { double e = l == 0 ? w : w * .35, h = .035 + .004 * l + .001 * q; i.quad(p(Math.cos(a) * (R + e), h, Math.sin(a) * (R + e)), p(Math.cos(b) * (R + e), h, Math.sin(b) * (R + e)), p(Math.cos(b) * (R - e), h, Math.sin(b) * (R - e)), p(Math.cos(a) * (R - e), h, Math.sin(a) * (R - e)), v(0, 1, 0), shade(his ? l == 0 ? RED : CORE : l == 0 ? CYAN : ICE, g)); } } }
    }
    private static final String[] WING = {"su57", "f22", "su57", "f35b", "su47"};
    private void jets(Moment m, double s, double y0) { for (int i = 0; i < 5; i++) { Act j = m.act("j" + i, WING[i]); double q = i - 2; j.p = p(q * 15, y0 + 2 * Math.abs(q), 190 + 20 * Math.abs(q) - 165 * s); j.q = lie(0, 1, 0); j.v[SkyScript.AB] = 1; j.wet(5, 1); } }

    // ================================================================== the film
    void write() {
        // ------------------------------------------------ nobody speaks
        f.take("face", 5, "mono", (s, b, m) -> {
            dusk(m, 12250); double t = ease(b / 5); Act a = tank(m, 0, 0, 0); Doll d = hatch(a.p, 0); d.headPitch = -2; d.arm(true, 8, 12, 0, 20, 0); d.arm(false, 8, 12, 0, 20, 0); d.draw(m.ink); Doll o = mate(); o.at(p(MX, 0, 0), 270); folded(o); o.draw(m.ink); sculk(m, MX, 6, .9, s, 0);
            see(m, p(TX - lerp(9.5, 6.4, t), lerp(up ? 4.6 : 3.9, up ? 4.9 : 4.3, t), lerp(up ? 1.2 : 3.4, up ? .9 : 2.3, t)), p(lerp(6, 11, t), lerp(.6, 1.3, t), 0), 0, f.lens(46, 64)); hand(m, s, .2); m.glow(p(MX, 1.1, 0), 3.2, CYAN, .35); for (int i = 0; i < 16; i++) { double x = -12 + 24 * odd(i, 1); m.puff(p(x + 1.2 * s, .5 + .9 * odd(i, 2), -9 + 18 * odd(i, 3)), 1.6 + 1.8 * odd(i, 4), .10); }
        });
        f.take("him", 3, "mono", (s, b, m) -> {
            dusk(m, 12100); Doll o = mate(); o.at(p(MX, 0, 0), 270); folded(o); o.headPitch = -3; o.headRoll = 9 * ease(cl((b - 1) / 1.1)); o.lean = -2; o.draw(m.ink); double t = b / 3; see(m, p(MX - lerp(2.15, 1.75, t), lerp(.95, 1.10, t), lerp(.95, .70, t)), p(MX, up ? 1.18 : 1.32, 0), -3, f.lens(44, 62)); hand(m, s, .15); eyes(m, o, .8, CYAN); sculk(m, MX, 6, 1, s, 0); m.glow(p(MX, .2, 0), 1.6, CYAN, .22);
        });
        f.take("rip", 3, "mono", (s, b, m) -> {
            dusk(m, 12100); Act a = tank(m, 0, 0, 0); Doll d = hatch(a.p, 0); double k = ease(cl((b - .6) / 1.0)); d.headPitch = -4; d.handR = d.p.add(d.q.rot(mix(v(.38, .95, -.12), v(.36, 1.98, -.10), k))); d.arm(false, 20, 12, 0, 46, 0); d.draw(m.ink); double t = b / 3; see(m, d.p.add(d.q.rot(v(lerp(-1.05, -.75, t), lerp(1.02, 1.12, t), -lerp(1.95, 1.60, t)))), d.p.add(v(0, up ? 1.46 : 1.44, 0)), 3, f.lens(46, 64)); hand(m, s, .15); eyes(m, d, .5 + .5 * k, 0xFF1830);
        });
        f.take("barrel", 5, "mono", (s, b, m) -> {
            dusk(m, 12100); double t = ease(cl(b / 3.3)), yaw = lerp(.95, 0, t); Act a = tank(m, yaw, 0, 0); Doll d = hatch(a.p, 0); d.handR = d.p.add(d.q.rot(v(.36, 1.98, -.10))); d.arm(false, 20, 12, 0, 46, 0); d.draw(m.ink); double in = ease(cl((b - 3.0) / 2)); V3 g = mouth(a.p, lie(90, 0, 0)); see(m, g.add(v(lerp(2.6, .62, in), lerp(.30, .075, in), lerp(1.25, .20, in))), g.add(v(-3.2, lerp(-.05, .12, in), lerp(0, -.10, in))), lerp(-4, 0, in), lerp(f.lens(58, 76), f.lens(50, 68), in)); hand(m, s, .15); eyes(m, d, 1, 0xFF1830); lamps(m, a, .7);
        });
        // ------------------------------------------------ the blow
        f.take("shot", 2, "mono", (s, b, m) -> {
            dusk(m, 12100); double k = Math.exp(-s * 6) * Math.min(1, s * 60 + .2); Act a = tank(m, 0, k, .7 * (1 - Math.exp(-s * 14)) * Math.exp(-s * 1.2)); Doll d = hatch(a.p, 1.7 * k); d.handR = d.p.add(d.q.rot(mix(v(.36, 1.98, -.10), v(.30, 1.02, -.52), ease(cl(s / .14))))); d.arm(false, 20, 12, 0, 46, 0); d.draw(m.ink); V3 g = mouth(a.p, a.q); double e = s;
            if (e < .30) blast(m, g, EAST, 3.2, 1.5 * Math.pow(1 - e / .30, 1.2)); for (int i = 0; i < 30; i++) { double l = .25 + .6 * odd(i, 2), r = (1 - Math.exp(-2 * e)) / 2; if (e > l) continue; V3 w = g.add(v((18 + 40 * odd(i, 3)) * r, (9 * odd(i, 5) - 1) * r, 17 * (odd(i, 4) - .5) * r)); m.glow(w, .07, 0xFFC070, 1.3 * (1 - e / l)); m.glow(w, .32, 0xFF7A28, .45 * (1 - e / l)); }
            for (int i = 0; i < 9; i++) { double u = e * (1.3 + .5 * i); m.puff(g.add(v(1.6 * Math.sqrt(u) * 2 + i * .6, (odd(i, 7) - .3) * (1 + 2 * e), (odd(i, 8) - .5) * (1.5 + 3 * e))), 1.3 + 2.8 * Math.sqrt(e) + .3 * i, .5 * Math.exp(-e * 1.2)); } for (int i = 0; i < 22; i++) { double an = (i + odd(i, 9)) * 2 * Math.PI / 22, w = 3.2 + 7 * Math.sqrt(e); m.puff(p(TX + 5.5 + Math.cos(an) * w, .35 + .9 * e, Math.sin(an) * w), .9 + 2.1 * Math.sqrt(e), .36 * Math.exp(-e * 1.3)); }
            see(m, p(TX + (up ? 13.6 : 12.4), 1.05, up ? 6.2 : 5.6), p(TX + 3.4, up ? 2.5 : 2.1, 0), -3, f.lens(56, 76)); hand(m, s, .4); jolt(m, s, 3.2); eyes(m, d, 1, 0xFF1830); lamps(m, a, .7);
        });
        f.take("hit", 3, "mono", (s, b, m) -> {
            dusk(m, 12100); double at = .24, e = s - at; Doll o = mate(); o.at(p(MX, 0, 0), 270); folded(o); o.draw(m.ink); sculk(m, MX, 6, 1, s, 0); V3 c = p(MX - .6, 1.1, 0); if (e < 0) { double d = -e * 150; V3 q = p(MX - .6 - d, 1.25 + .004 * d, 0); m.glow(q, .5, 0xFFF0C0, 1.4); for (int i = 1; i < 12; i++) m.glow(q.add(v(-.8 * i, 0, 0)), .42 - .028 * i, 0xFF9A40, 1 - .08 * i); } else { burst(m, c, e, 4.6); smoke(m, p(MX, .2, 0), e, 4.6, .85 * cl(e * 6)); scorch(m, MX, 5.5, 0); }
            double t = s / (3 * B); see(m, p(MX - lerp(10.5, 9.4, t), 1.25, up ? 9.5 : 7.4), p(MX - lerp(.9, .1, t), up ? 2.6 : 1.9, 0), 2, f.lens(50, 72)); hand(m, s, .3); jolt(m, e, 4.0);
        });
        f.take("smoke", 4, "mono", (s, b, m) -> {
            dusk(m, 12100); double e = 1.35 + s, left = .85 * Math.pow(1 - ease(cl(b / 2.5)), 1.3); Doll o = mate(); o.at(p(MX, 0, 0), 270); folded(o); o.headPitch = -2; o.headRoll = -11 * ease(cl((b - 2.7) / .7)); o.draw(m.ink); scorch(m, MX, 5.5, .62); sculk(m, MX, 6, .8, s, 2.2); double t = ease(b / 4);
            see(m, p(MX - lerp(5.6, 3.3, t), lerp(.75, .95, t), lerp(1.7, 1.0, t)), p(MX, up ? 1.25 : 1.15, 0), 0, f.lens(50, 68)); hand(m, s, .2); smoke(m, p(MX, .2, 0), e, 4.4, left); for (int i = 0; i < 14; i++) m.puff(p(MX - 5 + 10 * odd(i, 41) + .8 * s, .3 + 1.3 * odd(i, 42) + .25 * s, -4 + 8 * odd(i, 43)), 1 + 1.3 * odd(i, 44), .16 * (1 - .6 * t)); eyes(m, o, cl((b - .5) * 1.4) * 1.1, CYAN); m.glow(p(MX - .1, 1.45, 0), 1.0, CYAN, .25 * (1 - t));
        });
        f.take("brush", 3, "mono", (s, b, m) -> {
            dusk(m, 12100); Doll o = mate(); o.at(p(MX, 0, 0), 270); double q = cl(b / .35), beat = b < 2 ? Math.sin(Math.PI * 2 * b) : 0, off = ease(cl((b - 2.1) / .5)); o.handR = o.p.add(o.q.rot(mix(mix(v(-.15, 1.10, -.25), v(-.27 - .09 * beat, 1.40, -.15 - .03 * beat), q), v(.30, .72, -.06), off))); o.arm(false, lerp(4, 2, off), 7, 0, 10, 0); o.headYaw = lerp(lerp(0, 42, q), -6, off); o.headPitch = lerp(lerp(-2, -24, q), 2, off); o.headRoll = lerp(0, -5, off); o.draw(m.ink); scorch(m, MX, 5.5, .62);
            for (int i = 0; i < 10; i++) { double a = b - .25 - .5 * (i % 4); if (a < 0 || a > 1.3 || b > 2.9) continue; V3 w = o.p.add(o.q.rot(v(-.34 - .25 * a - .05 * odd(i, 2), 1.42 + .05 * odd(i, 3) - .22 * a * a, -.10 - .18 * odd(i, 4) * a))); m.puff(w, .05 + .16 * a, .55 * (1 - a / 1.3)); }
            double t = b / 3; see(m, p(MX - lerp(1.75, 1.52, t), 1.42, lerp(-1.0, -.60, t)), p(MX, up ? 1.30 : 1.40, .03), 2, f.lens(45, 62)); hand(m, s, .12); eyes(m, o, .9, CYAN);
        });
        // ------------------------------------------------ and his answer
        f.take("boom", 3, "mono", (s, b, m) -> {
            dusk(m, 12250); double draw = ease(cl(b / .8)) * (1 - ease(cl((b - .92) / .2))), out = ease(cl((b - .92) / .2)) * (1 - .6 * ease(cl((b - 2.0) / 1))), e = s - B; Act a = tank(m, 0, 0, 0); Doll h = hatch(a.p, 0); folded(h); h.draw(m.ink); Doll o = mate(); o.at(p(MX, 0, 0), 270); o.lean = -14 * draw + 22 * out; o.hip = 1.2 * draw + 2.2 * out; o.leg(true, -14 * out, 4, 0, 12 * out); o.leg(false, 18 * out, 4, 0, 30 * out); o.arm(true, -30 * draw - 42 * out, 24, 0, 24, 0); o.arm(false, -30 * draw - 42 * out, 24, 0, 24, 0); o.headPitch = 12 * draw - 10 * out; o.draw(m.ink); sculk(m, MX, 6, 1 + draw, s, 2.2); scorch(m, MX, 5.5, .62);
            m.glow(o.p.add(v(-.3, 1.15, 0)), .5 + .9 * draw, CYAN, 1.1 * draw + .2); song(m, e, 30.5); see(m, p(MX + (up ? 4.6 : 4.1), up ? 2.6 : 2.1, up ? 1.5 : 2.2), p(MX - 9, 1.2, -.3), 2, f.lens(58, 76)); hand(m, s, .25); jolt(m, e, 2.2); lamps(m, a, .7); if (e > 0) for (int i = 0; i < 12; i++) m.puff(p(MX - 2 - 14 * odd(i, 51) - 4 * e, .3 + 1.2 * e * odd(i, 52), (odd(i, 53) - .5) * (2 + 8 * e)), .8 + 2.2 * e, .28 * Math.exp(-e * 1.5));
        });
        f.take("armour", 2, "mono", (s, b, m) -> {
            dusk(m, 12100); double push = 0; double[] hit = {.10, .28, .46, .64}; for (double q : hit) if (s > q) push += Math.exp(-(s - q) * 9) * .5; Act a = tank(m, 0, push * .35, .05 * push); Doll d = hatch(a.p, .6 * push); folded(d); d.headPitch = -3; d.draw(m.ink);
            Ink i = m.ink; i.home(); i.on(Ink.PLAIN, p(TX + 5, 1.4, 0), true); for (int n = 0; n < hit.length; n++) { double e = s - hit[n]; if (e < -.16 || e > .55) continue; if (e < 0) { double x = TX + 4.6 - e * 62; hoop(i, p(x, 1.3, 0), EAST.neg(), 2.05, .12, shade(CYAN, 1)); hoop(i, p(x + .02, 1.3, 0), EAST.neg(), 2.05, .045, ICE); } else { double g = Math.pow(1 - e / .55, 1.6), R = 2.05 + 9 * e; hoop(i, p(TX + 4.7 + 1.2 * e, 1.3, 0), EAST, R, .10 + .16 * e, shade(CYAN, g)); m.glow(p(TX + 4.6, 1.3, 0), 2.6, CYAN, .75 * g); for (int k = 0; k < 16; k++) { double an = odd(k, n) * 2 * Math.PI, q = e * (7 + 9 * odd(k, n + 5)); V3 z = p(TX + 4.8 + q * .5, 1.2 + Math.sin(an) * q - 3 * e * e, Math.cos(an) * q); if (z.y > C.y + .05) { m.glow(z, .06, ICE, 1.2 * g); m.glow(z, .24, CYAN, .5 * g); } } } }
            for (int k = 0; k < 26; k++) { double e = s - .12 - .02 * k; if (e < 0) continue; double side = k % 2 == 0 ? -1 : 1; m.puff(p(TX + 4 - 9 * e, .4 + 1.5 * odd(k, 61) + .6 * e, side * (2.6 + 2.4 * odd(k, 62) + 1.6 * e)), .8 + 1.9 * e, .34 * Math.exp(-e * 1.5)); }
            double t = b / 2; see(m, p(TX + lerp(12.5, 11.2, t), lerp(1.35, 1.6, t), lerp(up ? 5.4 : 6.2, up ? 4.6 : 5.2, t)), p(TX + 1.6, up ? 2.4 : 2.0, 0), 2, f.lens(50, 70)); hand(m, s, .25); for (double q : hit) jolt(m, s - q, 1.0); eyes(m, d, .9, 0xFF1830); lamps(m, a, .7);
        });
        f.take("shrug", 3, "mono", (s, b, m) -> {          // he looks at his watch
            dusk(m, 12100); Act a = tank(m, 0, 0, 0); Doll d = hatch(a.p, 0); double w = ease(cl((b - .25) / .5)) * (1 - ease(cl((b - 1.95) / .45))); V3 r0 = v(-.15, 1.10, -.25), l0 = v(.15, 1.02, -.22); d.handR = d.p.add(d.q.rot(mix(r0, v(.02, 1.13, -.33), w))); d.handL = d.p.add(d.q.rot(mix(l0, v(.03, 1.27, -.42), w))); d.headPitch = lerp(-2, -27, w); d.headYaw = lerp(-8, 7, w); d.headRoll = -6 * ease(cl((b - 2.1) / .5)); d.draw(m.ink);
            for (int k = 0; k < 16; k++) m.puff(d.p.add(v(3 - 3.2 * s + 2 * odd(k, 71), .2 + 1.6 * odd(k, 72), (odd(k, 73) - .5) * 7)), .9 + 1.1 * odd(k, 74), .20 * Math.exp(-s * 1.1)); m.glow(p(TX + 6, 1.3, 0), 4, CYAN, .30 * Math.exp(-s * 2.2));
            double t = b / 3; see(m, d.p.add(d.q.rot(v(lerp(-.95, -.70, t), lerp(1.50, 1.44, t), -lerp(1.75, 1.50, t)))), d.p.add(v(0, up ? 1.33 : 1.38, 0)), 2, f.lens(46, 64)); hand(m, s, .12); eyes(m, d, .9, 0xFF1830);
        });
        // ------------------------------------------------ enough
        f.take("walk", 5, "mono", (s, b, m) -> {
            dusk(m, 12350); double t = b / 5, gone = 5.7 * (1.02 * t); hosts(m, s, 1, 9); Doll d = walk(rip(), p(-6.3 + gone, 0, 0), 90, gone / .74), o = walk(mate(), p(6.3 - gone, 0, 0), 270, gone / .74 + .5); d.headPitch = -2; o.headPitch = -2; d.draw(m.ink); o.draw(m.ink); see(m, p(lerp(.9, .15, t), lerp(.55, .95, t), lerp(up ? 12.5 : 8.2, up ? 6.4 : 4.3, ease(t))), p(0, up ? 1.7 : 1.25, 0), 0, f.lens(56, 74)); hand(m, s, .2); eyes(m, d, .8, 0xFF1830); eyes(m, o, .8, CYAN); sculk(m, 9.5, 7, .8, s, 0);
        });
        f.take("hands", 4, "mono", (s, b, m) -> {
            dusk(m, 12350); hosts(m, s + 3, 1, 9); double k = ease(cl(b / .95)), e = s - B, pump = e > 0 ? .045 * Math.sin(e * 11) * Math.exp(-e * 1.6) : 0; V3 c = p(0, 1.07 + pump, 0); Doll d = rip(), o = mate(); d.at(p(-.47, 0, 0), 90); o.at(p(.47, 0, 0), 270); d.lean = o.lean = 6 * k; d.twist = o.twist = 9 * k; d.handR = mix(d.p.add(d.q.rot(v(.30, .74, -.05))), c.add(v(-.045, 0, .02)), k); o.handR = mix(o.p.add(o.q.rot(v(.30, .74, -.05))), c.add(v(.045, .012, -.02)), k); d.arm(false, 3, 6, 0, 10, 0); o.arm(false, 3, 6, 0, 10, 0); d.headPitch = -3; o.headPitch = -3; d.draw(m.ink); o.draw(m.ink); oath(m, e, 1.2);
            double a = Math.toRadians(lerp(70, 101, b / 4)), R = lerp(up ? 2.5 : 1.9, up ? 3.3 : 2.5, ease(b / 4)); see(m, p(Math.cos(a) * R, lerp(1.62, 1.50, b / 4), Math.sin(a) * R), p(0, lerp(1.14, 1.24, ease(b / 4)), 0), 0, f.lens(46, 64)); hand(m, s, .12); if (e > 0) { double g = Math.exp(-e * 2.6); m.glow(c, .16 + .5 * g, 0xFFFFFF, 1.1 * g + .15); m.glow(c, 1.5, 0xE8B0FF, .55 * g + .1); jolt(m, e, 1.6); } eyes(m, d, .8, 0xFF1830); eyes(m, o, .8, CYAN);
        });
        f.take("army", 6, "mono", (s, b, m) -> {
            m.hour = Math.round(lerp(12350, 12700, b / 6)); m.ground = false; m.clouds = false; m.flat = C.y; double t = ease(b / 6); hosts(m, s + 5, 1, 7); pair(m, s); oath(m, s + 1.5, 1.2); oath(m, s - .1, 1.3); jets(m, s, 34); see(m, p(lerp(.6, 0, t), lerp(2.2, up ? 24 : 17, t), lerp(6.5, up ? 52 : 40, t)), p(0, lerp(1.5, up ? 7 : 5, t), lerp(0, -6, t)), 0, f.lens(56, 74)); hand(m, s, .18); jolt(m, s, .8);
        });
        f.take("links", 8, "mono", (s, b, m) -> {
            m.hour = Math.round(lerp(12700, 13050, b / 8)); m.ground = false; m.clouds = false; m.flat = C.y; double T = s + 6 * B, t = 1 + .10 * ease(b / 8); hosts(m, s + 8.2, 1, 7); pair(m, T); oath(m, (T % (4 * B)), 1.25); jets(m, T, 34); see(m, p(0, (up ? 24 : 17) * t, (up ? 52 : 40) * t), p(0, up ? 7 : 5, -6), 0, f.lens(56, 74)); hand(m, T, .1);
        });
    }
    /** Their hands stay as they are. */
    private static void pair(Moment m, double s) { V3 c = p(0, 1.07, 0); Doll d = rip(), o = mate(); d.at(p(-.47, 0, 0), 90); o.at(p(.47, 0, 0), 270); d.lean = o.lean = 6; d.twist = o.twist = 9; d.handR = c.add(v(-.045, 0, .02)); o.handR = c.add(v(.045, .012, -.02)); d.draw(m.ink); o.draw(m.ink); m.glow(c, .5, 0xFFFFFF, .5); m.glow(c, 3.2, 0xE8B0FF, .22 + .08 * Math.sin(s * 11.8)); }
}
