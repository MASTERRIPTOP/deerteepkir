package com.monolith.f35b.trailer;

import com.monolith.f35b.physics.Fleet;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

/**
 * The ways of the thirty-seven machines of the second film: where each of them is at every beat, where its gun points, when it fires and what becomes of it.
 * All of it is written down once, as legs of a way and turns of a turret, and read back for any moment: nothing is remembered from one tick to the next.
 * Places are counted from the obelisk, x to the east and z to the south; directions are bearings, degrees from north over east.
 */
public final class UltraWays {
    private static final int N = UltraScript.UNITS, MOD = 17, OLD = 34;
    public static final int PRIGOVOR = 34, RASKOL = 35, CENTURION = 36;
    public static final TankModel.Spec[] SPEC = new TankModel.Spec[N];
    /** Half the length of each, metres; on the line: how far to the right of its country's bearing it stands, and that bearing. */
    public static final double[] HALF = new double[N], SLOT = new double[N], BEAR = new double[N];
    /** How far apart they stand on the line, and how far from the obelisk their middles are there. */
    public static final double GAP = 7, STAND = 94.5;

    // ------------------------------------------------------------------ how it is written down
    private static final class Leg { double b0, b1, x0, z0, cx, cz, x1, z1, h0, h1, a, f; boolean turn, back; }
    @SuppressWarnings("unchecked") private static final ArrayList<Leg>[] WAY = new ArrayList[N];
    /** {from beat, to beat, kind, a, b, c}: by the end of it the gun lies as told. REL: turret a and gun b, degrees against the hull; POINT: at a place x y z; UNIT: at another machine. */
    @SuppressWarnings("unchecked") private static final ArrayList<double[]>[] AIM = new ArrayList[N];
    private static final int REL = 0, POINT = 1, UNIT = 2;
    /** From which beat a machine is there at all, and at which beat it is lost. */
    private static final double[] SEEN = new double[N], LOST = new double[N];
    /** A shot: when, who, how fast the shell flies (blocks a tick), how far, and what it does where it arrives. */
    public static final class Shot { public final double beat; public final int unit, effect; public final double speed, far; Shot(double b, int u, double v, double far, int e) { beat = b; unit = u; speed = v; this.far = far; effect = e; } }
    public static final int NOTHING = 0, SPARKS = 1, BURST = 2;
    public static final List<Shot> SHOTS = new ArrayList<>();
    /** Something that happens at a beat: {beat, kind, unit or place, a}. */
    public static final List<double[]> EVENTS = new ArrayList<>();
    public static final int DUST = 0, BREAK_WALL = 1;

    private static double[] at(double r, double bearing, double right) { double a = Math.toRadians(bearing), s = Math.sin(a), c = Math.cos(a); return new double[]{r * s + right * c, -r * c + right * s}; }
    private static double bearing(double dx, double dz) { return Math.toDegrees(Math.atan2(dx, -dz)); }
    private static double wrap(double d) { d %= 360; return d > 180 ? d - 360 : d < -180 ? d + 360 : d; }
    private static Leg last(int u) { return WAY[u].get(WAY[u].size() - 1); }
    /** Where it stands before anything else is said of it. */
    private static void home(int u, double[] p, double facing) { Leg l = new Leg(); l.b0 = l.b1 = -1e9; l.x0 = l.cx = l.x1 = p[0]; l.z0 = l.cz = l.z1 = p[1]; l.h0 = l.h1 = facing; WAY[u].clear(); WAY[u].add(l); }
    /** Drives from where it is to a place, between two beats: so much of the time getting under way, so much braking; round a bend if a place to bend by is given. */
    private static void go(int u, double b0, double b1, double a, double f, double[] via, double[] to) {
        Leg p = last(u), l = new Leg(); l.b0 = b0; l.b1 = b1; l.a = a; l.f = f; l.x0 = p.x1; l.z0 = p.z1; l.x1 = to[0]; l.z1 = to[1];
        l.cx = via == null ? (l.x0 + l.x1) / 2 : via[0]; l.cz = via == null ? (l.z0 + l.z1) / 2 : via[1];
        l.h0 = bearing(l.cx - l.x0, l.cz - l.z0); l.h1 = bearing(l.x1 - l.cx, l.z1 - l.cz); WAY[u].add(l);
    }
    /** The same, tail first. */
    private static void back(int u, double b0, double b1, double a, double f, double[] via, double[] to) { go(u, b0, b1, a, f, via, to); Leg l = last(u); l.back = true; l.h0 += 180; l.h1 += 180; }
    private static void turn(int u, double b0, double b1, double facing) { Leg p = last(u), l = new Leg(); l.b0 = b0; l.b1 = b1; l.turn = true; l.x0 = l.cx = l.x1 = p.x1; l.z0 = l.cz = l.z1 = p.z1; l.h0 = p.h1; l.h1 = facing; WAY[u].add(l); }
    /** From this beat it is somewhere else: between two pictures. */
    private static void jump(int u, double b, double[] p, double facing) { Leg l = new Leg(); l.b0 = l.b1 = b; l.x0 = l.cx = l.x1 = p[0]; l.z0 = l.cz = l.z1 = p[1]; l.h0 = l.h1 = facing; WAY[u].add(l); }
    private static void aim(int u, double b0, double b1, int kind, double a, double b, double c) { AIM[u].add(new double[]{b0, b1, kind, a, b, c}); }

    /** x, z from the obelisk, the bearing its nose points to, and how fast it goes, blocks a beat: for a machine at a beat. */
    static void where(int u, double b, double[] o) {
        ArrayList<Leg> w = WAY[u]; Leg l = w.get(0); for (int i = 1; i < w.size() && w.get(i).b0 <= b; i++) l = w.get(i);
        if (b >= l.b1) { o[0] = l.x1; o[1] = l.z1; o[2] = l.h1; o[3] = 0; return; }
        double t = (b - l.b0) / (l.b1 - l.b0);
        if (l.turn) { o[0] = l.x1; o[1] = l.z1; o[2] = l.h0 + wrap(l.h1 - l.h0) * UltraScript.ease(t); o[3] = 0; return; }
        double v = 1 / (1 - l.a / 2 - l.f / 2), s, ds;
        if (t < l.a) { s = v * t * t / (2 * l.a); ds = v * t / l.a; } else if (t <= 1 - l.f) { s = v * (t - l.a / 2); ds = v; } else { double q = t - (1 - l.f); s = v * (1 - l.f - l.a / 2) + v * (q - q * q / (2 * l.f)); ds = v * (1 - q / l.f); }
        double m = 1 - s, dx = 2 * m * (l.cx - l.x0) + 2 * s * (l.x1 - l.cx), dz = 2 * m * (l.cz - l.z0) + 2 * s * (l.z1 - l.cz), len = Math.hypot(dx, dz);
        o[0] = m * m * l.x0 + 2 * m * s * l.cx + s * s * l.x1; o[1] = m * m * l.z0 + 2 * m * s * l.cz + s * s * l.z1;
        o[2] = len > 1e-6 ? bearing(dx, dz) + (l.back ? 180 : 0) : l.h1; o[3] = len * ds / (l.b1 - l.b0) * (l.back ? -1 : 1);
    }

    // ------------------------------------------------------------------ a machine at a moment
    public static final class Car {
        public final Script.Pose pose = new Script.Pose();
        /** Its turret against its hull and its gun up, radians; how many shots it has fired, and how many ticks ago the last one; whether it is lost. */
        public double turret, gun, since; public int shots; public boolean lost;
    }
    private static void hide(int u, Script.Pose o) { o.shown = false; o.speed = 0; o.pos = new V3(Pitch.CX - 104 + u * 5.5, -46, Pitch.CZ + 104); o.q = Quat.ID; }

    /** Turret and gun, radians, for a gun at a place with its hull turned so, to lie as an entry of the list says at a beat. */
    private static void lay(int u, double[] a, double b, V3 pivot, Quat q, double[] out) {
        TankModel.Spec sp = SPEC[u];
        if (a == null) { out[0] = 0; out[1] = Math.toRadians(3); return; }
        if (a[2] == REL) { out[0] = Math.toRadians(a[3]); out[1] = Math.toRadians(a[4]); }
        else {
            V3 to; if (a[2] == UNIT) { double[] w = new double[4]; int t = (int) a[3]; where(t, b, w); to = new V3(Pitch.CX + w[0], Pitch.ground(Pitch.CX + w[0], Pitch.CZ + w[1]) + a[4], Pitch.CZ + w[1]); } else to = new V3(Pitch.CX + a[3], a[4], Pitch.CZ + a[5]);
            V3 d = q.inv(to.sub(pivot)).norm(); out[0] = Math.atan2(-d.x, -d.z); out[1] = Math.asin(Math.max(-1, Math.min(1, d.y)));
        }
        if (sp.yaw < Math.PI) out[0] = Math.max(-sp.yaw, Math.min(sp.yaw, out[0]));
        out[1] = Math.max(sp.gunMin, Math.min(sp.gunMax, out[1]));
    }

    /** One of the thirty-seven at a tick of the film. */
    public static void unit(Plan p, double tick, int u, Car c) {
        double b = p.beatAt(tick); Script.Pose o = c.pose; c.turret = 0; c.gun = 0; c.shots = 0; c.since = 1e9; c.lost = b >= LOST[u];
        if (b < SEEN[u]) { hide(u, o); return; }
        double[] w = new double[4]; where(u, b, w); TankModel.Spec sp = SPEC[u];
        double wx = Pitch.CX + w[0], wz = Pitch.CZ + w[1], half = HALF[u], side = sp.trackX; V3 f = Pitch.dir(w[2]);
        double g = Pitch.ground(wx, wz), gf = Pitch.ground(wx + f.x * half, wz + f.z * half), gb = Pitch.ground(wx - f.x * half, wz - f.z * half), gr = Pitch.ground(wx - f.z * side, wz + f.x * side), gl = Pitch.ground(wx + f.z * side, wz - f.x * side);
        double nose = Math.toDegrees(Math.atan2(gf - gb, 2 * half)), lean = Math.toDegrees(Math.atan2(gr - gl, 2 * side));
        o.shown = true; o.pos = new V3(wx, Math.max(g, (gf + gb) / 2) + sp.cg, wz); o.q = Quat.fromYawPitchRoll(w[2] - 180, -nose, lean); o.speed = w[3] * p.bpm / 60; o.jack = o.el = o.lid = 0;
        // the gun: as the last thing said of it says, coming from what was said before
        ArrayList<double[]> aims = AIM[u]; int i = -1; for (int j = 0; j < aims.size() && aims.get(j)[0] <= b; j++) i = j;
        V3 pivot = o.pos.add(o.q.rot(new V3(sp.turretX, sp.gunY - sp.cg, sp.turretZ))); double[] now = new double[2], was = new double[2];
        lay(u, i < 0 ? null : aims.get(i), b, pivot, o.q, now);
        if (i >= 0 && b < aims.get(i)[1]) { lay(u, i == 0 ? null : aims.get(i - 1), b, pivot, o.q, was); double e = UltraScript.ease((b - aims.get(i)[0]) / (aims.get(i)[1] - aims.get(i)[0])); now[0] = was[0] + Math.toRadians(wrap(Math.toDegrees(now[0] - was[0]))) * e; now[1] = was[1] + (now[1] - was[1]) * e; }
        c.turret = now[0]; c.gun = now[1];
        for (Shot s : SHOTS) if (s.unit == u && s.beat <= b) { c.shots++; c.since = tick - tickAt(p, s.beat); }
    }
    /** The tick of the film on which a beat of the script falls: the other way round from {@link Plan#beatAt}. */
    public static double tickAt(Plan p, double beat) { int k = 0; while (k + 1 < p.names.length && p.from[k + 1] <= beat) k++; return p.start[k] + (beat - p.from[k]) * p.length(k) / p.asked[k]; }

    /** Where a shell leaves the gun of a machine as it stands at a tick, and which way: for the shot that is fired then. */
    public static V3[] muzzle(Plan p, double tick, int u) {
        Car c = new Car(); unit(p, tick, u, c); TankModel.State st = new TankModel.State(SPEC[u]); st.pos = c.pose.pos; st.q = c.pose.q; st.turret = c.turret; st.gun = c.gun;
        return new V3[]{TankModel.muzzle(st), TankModel.bore(st)};
    }
    /** How far back its gun is in its cradle so long after a shot, 0..1: back fast, out again slowly. */
    public static double recoil(int u, double since) {
        TankModel.Spec sp = SPEC[u]; double t = since / 20; if (t < 0 || sp.recoilBack <= 0) return 0;
        return t < sp.recoilBack ? t / sp.recoilBack : Math.max(0, 1 - UltraScript.ease((t - sp.recoilBack * 1.6) / Math.max(0.05, sp.recoilOut)));
    }

    // ------------------------------------------------------------------ what is written down
    static {
        String[] id = UltraScript.UNIT; int[] land = UltraScript.LAND;
        for (int u = 0; u < N; u++) {
            SPEC[u] = id[u].equals("t90m") ? TankModel.T90M : u == PRIGOVOR ? TankModel.PRIGOVOR : u == RASKOL ? TankModel.RASKOL : u == CENTURION ? TankModel.CENTURION : Fleet.of(id[u]).spec;
            double far = 3; if (SPEC[u].wheelZ != null) for (double z : SPEC[u].wheelZ) far = Math.max(far, Math.abs(z) + 0.7); HALF[u] = far;
            WAY[u] = new ArrayList<>(); AIM[u] = new ArrayList<>(); SEEN[u] = 1e9; LOST[u] = 1e9; BEAR[u] = land[u] < 0 ? 0 : Pitch.bearing(land[u]);
        }
        // the line: of every country the tanks of today in the middle, its flagship among them, the old ones on either wing
        @SuppressWarnings("unchecked") List<Integer>[] file = new List[Pitch.N];
        for (int k = 0; k < Pitch.N; k++) {
            LinkedList<Integer> row = new LinkedList<>(); file[k] = new ArrayList<>(); int n = 0;
            for (int u = 0; u < MOD; u++) if (land[u] == k) { file[k].add(u); if (n == 0 || n % 2 == 1) row.addLast(u); else row.addFirst(u); n++; }
            n = 0; for (int u = MOD; u < OLD; u++) if (land[u] == k) { if (n % 2 == 0) row.addLast(u); else row.addFirst(u); n++; }
            for (int i = 0; i < row.size(); i++) SLOT[row.get(i)] = (i - (row.size() - 1) / 2.0) * GAP;
        }
        // ---- the tanks of today: in file in their caponiers; out and to the line as his arm is up; halted on the bass; one hull forward when their country is called
        for (int k = 0; k < Pitch.N; k++) for (int i = 0; i < file[k].size(); i++) {
            int u = file[k].get(i); double be = Pitch.bearing(k), in = be + 180; boolean flag = i == 0;
            home(u, at(106 + 9.5 * i, be, 0), in); SEEN[u] = 16;
            go(u, 24.2 + 0.12 * i, 31.72, 0.12, 0.056, at(STAND + 7 + 4 * i, be, SLOT[u] * 0.95), at(STAND, be, SLOT[u]));
            EVENTS.add(new double[]{31.5, DUST, u, 0});
            aim(u, 32.3, 33.7, REL, flag ? (k % 2 == 0 ? 28 : -28) : 0, 12, 0);                  // halted: guns up, the flagships' turrets aside
            if (flag) {
                go(u, 36.1 + 2 * k, 37.35 + 2 * k, 0.3, 0.4, null, at(STAND - 7, be, SLOT[u]));
                aim(u, 36.25 + 2 * k, 37.6 + 2 * k, REL, 0, 12, 0);                             // called: the turret comes round to the obelisk
                aim(u, 58.15, 59.7, POINT, 0, 3.6, 4);                                          // all eleven come down on the man in the middle
                aim(u, 78.5, 79.85, POINT, 0, 25, 0);                                           // and up again for the salvo over his head
                SHOTS.add(new Shot(80.0, u, 6, 150, NOTHING));
                aim(u, 81.0, 82.5, REL, 0, 2, 0);
            } else aim(u, 80.3, 81.8, REL, 0, 2, 0);
            // the clash, until each has its own part in it: over its bridge and to the edge of the town, in file behind its flagship
            go(u, 80.15 + 0.2 * i, 88.0 + 0.4 * i, 0.3, 0, at(80, be, SLOT[u] * 0.3), at(68 + 9.5 * i, be, 0));
            go(u, 88.0 + 0.4 * i, 96 + 0.6 * i, 0, 0.25, null, at(48 + 8.5 * i, be, 0));
        }
        // ---- the old ones: on the line from the moment the mist lets them be seen, on the wings of their countries. The two shots that bring them on are slow ones:
        // what moves in them moves at a quarter of its pace, and between two pictures each is in its own place
        for (int u = MOD; u < OLD; u++) { double be = BEAR[u]; home(u, at(STAND, be, SLOT[u]), be + 180); SEEN[u] = 68; }
        // six of them first, in one picture: three from the east in a row, three from the west behind them in a wedge
        double axis = Pitch.bearing(5) + 180.0 / Pitch.N; int[] six = {24, 25, 26, 18, 20, 19}; double[][] off = {{0, -6.5}, {0, 0}, {0, 6.5}, {13, 0}, {21, -7.5}, {21, 7.5}};
        for (int i = 0; i < 6; i++) { int u = six[i]; SEEN[u] = 64; home(u, at(114 + off[i][0], axis, off[i][1]), axis + 180); go(u, 64, 68, 0, 0, null, at(107.5 + off[i][0], axis, off[i][1])); jump(u, 68, at(STAND, BEAR[u], SLOT[u]), BEAR[u] + 180); }
        for (int u = MOD; u < OLD; u++) {
            double be = BEAR[u];
            if (u == 22) { home(u, at(104.6, be, SLOT[u]), be + 180); go(u, 68, 72, 0, 0, null, at(99.4, be, SLOT[u])); jump(u, 72, at(STAND, be, SLOT[u]), be + 180); EVENTS.add(new double[]{69.5, BREAK_WALL, u, 0}); }   // the Maus, through the wall
            else if (u == 32) {                                                                 // the Renault, across before it under its gun; then to its own country
                home(u, at(95.5, BEAR[22], SLOT[22] + 7.5), BEAR[22] - 90); go(u, 69.6, 72, 0.1, 0, null, at(94.5, BEAR[22], SLOT[22] - 4)); jump(u, 72, at(STAND, be, SLOT[u]), be + 180);
            }
            aim(u, 72.2, 73.5, REL, 0, 6, 0);
            go(u, 84 + 0.1 * (u - MOD), 110, 0.1, 0.2, null, at(72, be, SLOT[u] * 0.8));        // in the clash they press on from the outskirts
        }
        // ---- the three of MONOLITH wait unseen about the square
        home(PRIGOVOR, at(11, 0, 0), 0); home(RASKOL, at(11, 270, 0), 270); home(CENTURION, new double[]{UltraScript.CENTURION.x - Pitch.CX, UltraScript.CENTURION.z - Pitch.CZ}, 180);
        SEEN[PRIGOVOR] = SEEN[RASKOL] = SEEN[CENTURION] = 113;
    }
    private UltraWays() { }
}
