package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The film about aircraft, moment by moment: who is where, how he lies in the air, where the eye is. It knows nothing of the game, so that the same numbers
 * can be looked at without it. Cut in beats of its track: 113 a minute; that of the New Year's film goes at 140.
 */
public final class SkyScript {
    public static double BPM = 113, BEAT = 60.0 / BPM;
    /** The channels of an aircraft, by the numbers of AircraftEntity. */
    public static final int NOZZLE = 4, GEAR = 5, CANOPY = 6, FAN = 7, N1 = 8, ELEV = 9, AIL = 10, RUD = 11, LEF = 12, FLAPS = 13, DOORS = 14, STRUT_N = 15, STRUT_L = 16, STRUT_R = 17, ENGINE = 18, AB = 19, HOVER = 20, DUMP = 25, BAY = 26, GUNFIRE = 27, COUNT = 34;

    /** One of the cast at a moment. */
    public static final class Act {
        public final String key, id; public V3 p = V3.ZERO; public Quat q = Quat.ID; public final double[] v = new double[COUNT]; public boolean on = true; public double cg, sweep;
        /** For a man: which way he looks, how far his legs have swung, whether he sits in another one of the cast. */
        public double yaw, walked, pace; public String in; /** The paint it wears, by its name in the mod; null: as it left the factory. */ public String coat; /** On the ground: how many metres it has gone; its wheels or its tracks have turned as far. */ public double gone;
        /** For what is wet in the air: half the span between the two threads off the wing tips, how much mist lies over the wing, how full the cone about it is that comes close to the sound. */
        public double trail, mist, cone;
        /** For everything that does not fly on wings: its channels by their own numbers; p is then the ground under it, as it was drawn on. */
        public final Map<Integer, Double> ch = new LinkedHashMap<>(); public boolean foot; public double size = 1;
        Act ch(int i, double x) { ch.put(i, x); return this; }
        Act wet(double half, double much) { trail = half; mist = much; return this; }
        Act(String key, String id) { this.key = key; this.id = id; cg = CG.getOrDefault(id, 0.0); v[GEAR] = 0; v[N1] = 1; v[ENGINE] = 1; }
        public V3 at(double right, double up, double fwd) { return p.add(q.rot(new V3(right, up, -fwd))); }
        Act set(int i, double x) { v[i] = x; return this; }
        /** On its wheels, its engines still. */
        Act parked() { v[GEAR] = 1; v[N1] = 0.2; v[STRUT_L] = v[STRUT_R] = v[STRUT_N] = 0.3; return this; }
    }
    /** What one picture shows. */
    public static final class Moment {
        public V3 eye = V3.ZERO; public Quat look = Quat.ID; public double fov = 60, shake; public long hour = 6000; public double far = 1100;
        /** Mist: from here to there, its colour, how much of the sky it takes; none while fogTo is nought. */
        public double fogFrom, fogTo, fogSky = 0.6; public int fogRgb = 0xC8D4E8;
        public double rain; public boolean clouds = true, ground = true; public Double flat; public int flatRgb = 0x2A4A78;
        public final List<Act> cast = new ArrayList<>(); public final List<double[]> boxes = new ArrayList<>(), dots = new ArrayList<>();
        /** Light with no lamp to it: where, and how much, up to fifteen. */
        public final List<double[]> lights = new ArrayList<>();
        void light(V3 p, int level) { lights.add(new double[]{p.x, p.y, p.z, level}); }
        /** Lamps that burn, by their number. */
        public final java.util.BitSet lamps = new java.util.BitSet();
        /** Soft clouds: where, how wide, how thick. And flares: the way each of them has gone, the newest place first. */
        public final List<double[]> puffs = new ArrayList<>(); public final List<V3[]> flares = new ArrayList<>();
        void puff(V3 p, double r, double a) { puffs.add(new double[]{p.x, p.y, p.z, r, a}); }
        /** Smoke that has a colour of its own, as thick as said. */
        void smoke(V3 p, double r, double a, int rgb) { puffs.add(new double[]{p.x, p.y, p.z, r, a, rgb}); }
        /** And such as burns within: it stands before the clouds, as a glow does not. */
        void blaze(V3 p, double r, double a, int rgb) { puffs.add(new double[]{p.x, p.y, p.z, r, a, rgb, 1}); }
        /** A band of smoke: the places it goes through, the newest first; how wide there and at its end, how thick. */
        public record Trail(V3[] p, double w0, double w1, double a) { }
        public final List<Trail> trails = new ArrayList<>(); void trail(double w0, double w1, double a, V3... p) { if (p.length > 1) trails.add(new Trail(p, w0, w1, a)); }
        /** The fire before the mouth of a gun: where, and how wide. */
        public final List<double[]> flashes = new ArrayList<>();
        void flash(V3 p, double r) { flashes.add(new double[]{p.x, p.y, p.z, r}); }
        /** Something flat that closes a hole: four corners, the way it looks, its colour. */
        public final List<V3[]> plates = new ArrayList<>(); public int plateRgb = 0x3A4249;
        /** What is drawn by hand; balls of light: where, how wide, of what colour, how strong; how much it snows. */
        public final Ink ink = new Ink(); public final List<double[]> glows = new ArrayList<>(); public double snow;
        /** Bits of snow in the air, square as everything here: where, how large, of what colour. They turn to the eye once it is known where that is. */
        public final List<double[]> flakes = new ArrayList<>(); void flake(V3 p, double s, int rgb) { flakes.add(new double[]{p.x, p.y, p.z, s, rgb}); }
        void flurry() {
            V3 r = look.right(), u = look.up(), to = look.forward().neg(); ink.home(); int k = 0;
            for (double[] f : flakes) { V3 p = new V3(f[0], f[1], f[2]); double far = p.sub(eye).len(), big = f[3] * Math.min(1, (far - .35 - f[3] * 26) / (.3 + f[3] * 22)); if (big <= 0) continue; if (k++ % 30 == 0) ink.on(Ink.PLAIN, p, false); V3 a = r.mul(big), c = u.mul(big);          /* one right before the eye would be a grey pane: it melts away */ ink.quad(p.sub(a).add(c), p.add(a).add(c), p.add(a).sub(c), p.sub(a).sub(c), to, (int) f[4]); }
        }
        void glow(V3 p, double r, int rgb, double a) { glows.add(new double[]{p.x, p.y, p.z, r, rgb, a}); }
        /** A machine on its own ground. */
        Act stand(String key, String id, V3 p, Quat q) { Act a = act(key, id); a.foot = true; a.cg = 0; a.p = p; a.q = q; return a; }
        /** A flare thrown from here with this speed so long ago. */
        void flare(V3 p, V3 v, double age) { if (age <= 0 || age > 3.2) return; int n = 14; List<V3> l = new ArrayList<>(); for (int i = 0; i < n; i++) { double t = age - i * 0.095; if (t < 0) break; l.add(fallen(p, v, t)); } if (l.size() == 1) l.add(p); flares.add(l.toArray(new V3[0])); }
        public Act act(String key, String id) { Act a = new Act(key, id); cast.add(a); return a; }
        public Act get(String key) { for (Act a : cast) if (a.key.equals(key)) return a; return null; }
    }
    /** What happens once: fire, smoke, water. Asked for every twentieth of a second of the game. */
    public interface Fx { void puff(String kind, V3 at, V3 way); default void many(String kind, int n, V3 at, double wide, V3 way, double wild) { for (int i = 0; i < n; i++) puff(kind, at.add(rnd(wide)), way.add(rnd(wild))); } }
    interface Shot { void at(double s, double b, Moment m); }
    interface Tick { void at(double s, double b, Fx f); }
    /** @param pace how fast the game runs in it against the film, @param set where the player has to stand */
    public record Take(String name, double beats, String set, double pace, Shot shot, Tick tick) { }

    // ------------------------------------------------------------------ small tools
    static final java.util.Random R = new java.util.Random(7);
    static V3 rnd(double w) { return new V3(R.nextGaussian() * w, R.nextGaussian() * w, R.nextGaussian() * w); }
    static V3 v(double x, double y, double z) { return new V3(x, y, z); }
    static double cl(double x) { return x < 0 ? 0 : x > 1 ? 1 : x; }
    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static V3 mix(V3 a, V3 b, double t) { return a.add(b.sub(a).mul(t)); }
    static double ease(double t) { t = cl(t); return t * t * (3 - 2 * t); }
    static double in(double t) { t = cl(t); return t * t; }
    static double out(double t) { t = cl(t); return 1 - (1 - t) * (1 - t) * (1 - t); }
    static double step(double t, double from, double to) { return ease((t - from) / (to - from)); }
    /** Nose so many degrees east of north, so many up, rolled to the right. */
    public static Quat lie(double heading, double nose, double bank) { return Quat.axisAngle(v(0, 1, 0), -Math.toRadians(heading)).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(nose))).mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(bank))).normalize(); }
    static V3 way(double heading, double nose) { return lie(heading, nose, 0).forward(); }
    /** Nose along f, back towards u. */
    public static Quat frame(V3 f, V3 u) {
        f = f.norm(); V3 r = f.cross(u); if (r.len() < 1e-6) r = f.cross(v(1, 0, 0.01)); r = r.norm(); u = r.cross(f); V3 z = f.neg();
        double m00 = r.x, m10 = r.y, m20 = r.z, m01 = u.x, m11 = u.y, m21 = u.z, m02 = z.x, m12 = z.y, m22 = z.z, t = m00 + m11 + m22, x, y, zz, w;
        if (t > 0) { double s = Math.sqrt(t + 1) * 2; w = s / 4; x = (m21 - m12) / s; y = (m02 - m20) / s; zz = (m10 - m01) / s; }
        else if (m00 > m11 && m00 > m22) { double s = Math.sqrt(1 + m00 - m11 - m22) * 2; w = (m21 - m12) / s; x = s / 4; y = (m01 + m10) / s; zz = (m02 + m20) / s; }
        else if (m11 > m22) { double s = Math.sqrt(1 + m11 - m00 - m22) * 2; w = (m02 - m20) / s; x = (m01 + m10) / s; y = s / 4; zz = (m12 + m21) / s; }
        else { double s = Math.sqrt(1 + m22 - m00 - m11) * 2; w = (m10 - m01) / s; x = (m02 + m20) / s; y = (m12 + m21) / s; zz = s / 4; }
        return new Quat(x, y, zz, w).normalize();
    }
    interface Way { V3 at(double t); }
    /** Puts it on its way at a time, as a machine flies that is held up by its wings: it leans into its bends. @param roll degrees more than that, @param nose degrees its nose stands above the way it goes */
    static Act fly(Act a, Way w, double t, double roll, double nose) {
        double h = 0.12; V3 p0 = w.at(t - h), p1 = w.at(t), p2 = w.at(t + h), vel = p2.sub(p0).mul(1 / (2 * h)), acc = p2.add(p0).sub(p1.mul(2)).mul(1 / (h * h)), f = vel.norm(), up = acc.add(v(0, 9.8, 0)); up = up.sub(f.mul(up.dot(f)));
        double g = up.len() / 9.8; if (up.len() < 1.5) up = v(0, 1, 0);
        a.p = p1; a.q = frame(f, up).mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(roll))).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(nose))).normalize();
        a.v[LEF] = cl((g - 1.2) / 5); a.v[ELEV] = -cl((g - 1) / 9) * 0.6; return a;
    }
    /** How far he would lean into his bend at a time, in degrees, the right wing down is more than nought. */
    static double lean(Way w, double t) {
        double h = 0.12; V3 p0 = w.at(t - h), p2 = w.at(t + h), f = p2.sub(p0).norm(), up = p2.add(p0).sub(w.at(t).mul(2)).mul(1 / (h * h)).add(v(0, 9.8, 0)); up = up.sub(f.mul(up.dot(f)));
        if (up.len() < 1.5) return 0; V3 r = f.cross(v(0, 1, 0)).norm(); return Math.toDegrees(Math.atan2(up.dot(r), up.dot(r.cross(f))));
    }
    /** The same way, but he rolls from one bend into the next as a machine does that weighs something: he leans the middle of all that lies so many seconds before and after. */
    static Act glide(Act a, Way w, double t, double calm, double nose) {
        fly(a, w, t, 0, nose); double sum = 0, all = 0, was = lean(w, t); for (int i = 0; i <= 80; i++) { double k = 1 + Math.cos(Math.PI * i / 81), l = lean(w, t + i * calm / 80); l -= 360 * Math.rint((l - was) / 360); was = l; sum += k * l; all += k; } was = lean(w, t); for (int i = 1; i <= 80; i++) { double k = 1 + Math.cos(Math.PI * i / 81), l = lean(w, t - i * calm / 80); l -= 360 * Math.rint((l - was) / 360); was = l; sum += k * l; all += k; }
        V3 f = w.at(t + 0.12).sub(w.at(t - 0.12)).norm(); a.q = frame(f, v(0, 1, 0)).mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(sum / all))).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(nose))).normalize(); return a;
    }
    /** A smooth way through points that are passed at given times. */
    static Way through(double[] at, V3... p) {
        return t -> {
            int n = p.length; int i = 0; while (i < n - 2 && t > at[i + 1]) i++; double d = at[i + 1] - at[i], u = (t - at[i]) / d; V3 a = p[i], b = p[i + 1];
            V3 ma = i == 0 ? b.sub(a).mul(1 / d) : b.sub(p[i - 1]).mul(1 / (at[i + 1] - at[i - 1])), mb = i + 2 >= n ? b.sub(a).mul(1 / d) : p[i + 2].sub(a).mul(1 / (at[i + 2] - at[i]));
            if (u < 0) return a.add(ma.mul(u * d)); if (u > 1) return b.add(mb.mul((u - 1) * d));
            double u2 = u * u, u3 = u2 * u; return a.mul(2 * u3 - 3 * u2 + 1).add(ma.mul((u3 - 2 * u2 + u) * d)).add(b.mul(-2 * u3 + 3 * u2)).add(mb.mul((u3 - u2) * d));
        };
    }
    static V3 fallen(V3 p, V3 v, double t) { double k = 1.15, d = (1 - Math.exp(-k * t)) / k; return p.add(v.mul(d)).add(new V3(0, -3.0 * t * t, 0)); }
    /** The same number for the same place in a row, always: between nought and one. */
    static double odd(int i, int j) { long n = i * 73856093L ^ j * 19349663L; n = (n ^ n >>> 13) * 1274126177L; n ^= n >>> 16; return (n & 0xFFFFF) / (double) 0xFFFFF; }
    static Way line(V3 from, V3 vel) { return t -> from.add(vel.mul(t)); }
    /** The eye here, looking there, leaning so many degrees to the right. */
    static void see(Moment m, V3 eye, V3 to, double lean, double fov) { m.eye = eye; m.look = frame(to.sub(eye), v(0, 1, 0)).mul(Quat.axisAngle(v(0, 0, 1), -Math.toRadians(lean))).normalize(); m.fov = fov; }
    /** The hand that holds the camera is never quite still: degrees. */
    static void hand(Moment m, double t, double much) {
        double y = Math.sin(t * 5.3) + 0.6 * Math.sin(t * 11.9 + 1) + 0.35 * Math.sin(t * 23.7 + 2), x = Math.sin(t * 6.1 + 4) + 0.6 * Math.sin(t * 13.3 + 3) + 0.35 * Math.sin(t * 27.1 + 5), z = Math.sin(t * 4.1 + 2);
        m.look = m.look.mul(Quat.axisAngle(v(0, 1, 0), Math.toRadians(y * much * 0.5))).mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(x * much * 0.5))).mul(Quat.axisAngle(v(0, 0, 1), Math.toRadians(z * much * 0.4))).normalize();
    }
    /** A blow that dies away: the picture jumps. */
    static void jolt(Moment m, double since, double much) { if (since < 0) return; double a = much * Math.exp(-since * 5.5); m.look = m.look.mul(Quat.axisAngle(v(1, 0, 0), Math.toRadians(a * Math.sin(since * 61)))).mul(Quat.axisAngle(v(0, 0, 1), Math.toRadians(a * 0.8 * Math.sin(since * 47 + 1)))).normalize(); }
    /** Wide pictures and upright ones do not see the same: the angle is meant across the short side of the picture. */
    double lens(double wide, double tall) { return up ? tall : wide; }

    static final Map<String, Double> CG = new LinkedHashMap<>();
    static { Object[] c = {"f35b", 1.8, "su57", 2.0, "su47", 2.15, "a10", 1.95, "b2", 3.05, "f22", 2.05, "j20", 2.15, "rafale", 2.12, "typhoon", 2.16, "su25", 2.35, "tu160", 4.7, "il76", 4.4, "c17", 4.9, "an124", 4.7, "fantom", 2.05, "su35", 2.35, "su34", 2.5, "mig29", 2.1, "mig31", 2.75, "f16", 2.05, "f15", 2.25, "gripen", 2.0, "me262", 1.72, "spitfire", 1.46, "an2", 2.22, "sr71", 2.55, "b52", 3.6, "vulcan", 3.0, "mirage4", 2.5, "h6", 3.2, "an225", 4.7, "t72b3", 1.05, "bmp2", 1.05, "btr82", 1.05, "t80bvm", 1.05}; for (int i = 0; i < c.length; i += 2) CG.put((String) c[i], (Double) c[i + 1]); }

    // ================================================================== the film
    final boolean up; final List<Take> takes = new ArrayList<>(); private final double[] from;
    public SkyScript(boolean up) { this(up, "sky"); }
    public SkyScript(boolean up, String which) {
        this.up = up; boolean feast = which.startsWith("feast"), mono = which.startsWith("mono"); BPM = feast ? 140 : mono ? ZoneShots.BPM : 113; BEAT = 60.0 / BPM; if (mono) new ZoneShots(this).write(); else if (feast) new FeastShots(this).write(); else new SkyShots(this).write(); from = new double[takes.size() + 1]; for (int i = 0; i < takes.size(); i++) from[i + 1] = from[i] + takes.get(i).beats * BEAT;
    }
    void take(String name, double beats, String set, Shot s) { take(name, beats, set, 1, s, null); }
    void take(String name, double beats, String set, double pace, Shot s, Tick t) { takes.add(new Take(name, beats, set, pace, s, t)); }
    public int index(String n) { for (int i = 0; i < takes.size(); i++) if (takes.get(i).name.equalsIgnoreCase(n)) return i; throw new IllegalArgumentException("no shot " + n); }
    public int size() { return takes.size(); }
    public Take take(int i) { return takes.get(i); }
    public double start(int i) { return from[i]; }
    public double end() { return from[takes.size()]; }
    public int on(double t) { for (int i = 0; i < takes.size(); i++) if (t < from[i + 1] - 1e-9) return i; return takes.size() - 1; }
    public String name(double t) { return takes.get(on(t)).name; }
    /** Everything at a second of the film. */
    public Moment moment(double t) { int i = on(t); return within(i, t - from[i]); }
    /** Everything so many seconds after a cut, before it as well: what flies has come from somewhere. */
    public Moment within(int i, double s) { Moment m = new Moment(); takes.get(i).shot.at(s, s / BEAT, m); if (!m.flakes.isEmpty()) m.flurry(); return m; }
}
