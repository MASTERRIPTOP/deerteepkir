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
    /** How far from the obelisk the two of the carousel run: between the rim of the basin and the ring of columns. */
    public static final double LANE = 9.6;
    /** The bearing on which the first six old ones come out of the mist: due east, between two roads, so that the low sun of that hour stands behind them. */
    public static final double OLD_AXIS = Pitch.bearing(2) + 180.0 / Pitch.N;
    /** The shot down the long street that the eye flies behind. */
    public static Shot DOWN_STREET;
    public static final TankModel.Spec[] SPEC = new TankModel.Spec[N];
    /** Half the length of each, metres; on the line: how far to the right of its country's bearing it stands, and that bearing. */
    public static final double[] HALF = new double[N], SLOT = new double[N], BEAR = new double[N];
    /** How far apart they stand on the line, and how far from the obelisk their middles are there. */
    public static final double GAP = 7, STAND = 94.5;

    // ------------------------------------------------------------------ how it is written down
    private static final class Leg { double b0, b1, x0, z0, cx, cz, x1, z1, h0, h1, a, f, r, a0, a1; boolean turn, back, ring; }
    @SuppressWarnings("unchecked") private static final ArrayList<Leg>[] WAY = new ArrayList[N];
    /** {from beat, to beat, kind, a, b, c}: by the end of it the gun lies as told. REL: turret a and gun b, degrees against the hull; POINT: at a place x y z; UNIT: at another machine. */
    @SuppressWarnings("unchecked") private static final ArrayList<double[]>[] AIM = new ArrayList[N];
    private static final int REL = 0, POINT = 1, UNIT = 2;
    /** From which beat a machine is there at all, and at which beat it is lost. */
    private static final double[] SEEN = new double[N], LOST = new double[N];
    /**
     * A shot: when, who, how fast the shell flies (blocks a tick), how far (nought or less: as far as the machine it is meant for, less so much), and what it does
     * where it arrives: nothing; sparks on the machine it is meant for; the same and it glances off upwards; a track of that machine, the left or the right one;
     * a cloud where active protection has met it; a column of the square; a burst.
     */
    public static final class Shot {
        public final double beat, speed, far; public final int unit, effect, at, arg;
        Shot(double b, int u, double v, double far, int e, int at, int arg) { beat = b; unit = u; speed = v; this.far = far; effect = e; this.at = at; this.arg = arg; }
    }
    public static final int NOTHING = 0, SPARKS = 1, GLANCE = 2, TRACK = 3, MET = 4, COLUMN = 5, BURST = 6, SHIELD = 7;
    public static final List<Shot> SHOTS = new ArrayList<>();
    private static Shot shot(double b, int u, double v, double far, int e, int at, int arg) { Shot s = new Shot(b, u, v, far, e, at, arg); SHOTS.add(s); return s; }
    /**
     * Something that happens at a beat: {beat, kind, unit or place, a}. Dust thrown ahead by a tank that brakes; the old wall broken by a machine; a smoke screen;
     * a track put on again; a piece of the town thrown down (0 the corner, 1 the house); the rail; the wave; the pulse; a missile from the first of MONOLITH at a
     * machine (a: 1 when active protection meets it); a turret that falls out of the sky beside the man.
     */
    public static final List<double[]> EVENTS = new ArrayList<>();
    public static final int DUST = 0, BREAK_WALL = 1, SMOKE = 2, MEND = 3, SMASH = 4, RAIL = 5, WAVE = 6, PULSE = 7, MISSILE = 8, DROP = 9;
    private static void event(double b, int kind, int u, double a) { EVENTS.add(new double[]{b, kind, u, a}); }
    /** The three of MONOLITH by the beat: the first is hidden, its rail is filling; the third has its shutters down, its cutter burns. */
    public static boolean cloaked(double b) { return b < 113.2; }
    public static double charging(double b) { return b >= 115.9 && b < 116.5 ? (b - 115.9) / 0.6 : 0; }
    public static double shut(double b) { return b < 115 ? 1 : b < 132 ? 1 - UltraScript.ramp(b, 115, 116.3) : b < 142 ? UltraScript.ramp(b, 132, 133.1) : 1 - UltraScript.ramp(b, 142, 143.4); }
    public static boolean cutting(double b) { return b >= 128.3 && b < 129.5; }
    /** The beat at which the track that is shot off in the west is on again: between two pictures. */
    public static final double MENDED = 113;
    /** When a machine is lost, in beats; never: a very big number. */
    public static double lost(int u) { return LOST[u]; }
    private static double[] xz(double x, double z) { return new double[]{x, z}; }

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
    /** Round the obelisk, so far out, from one bearing to another. */
    private static void ring(int u, double b0, double b1, double r, double a0, double a1) {
        Leg l = new Leg(); l.b0 = b0; l.b1 = b1; l.ring = true; l.r = r; l.a0 = a0; l.a1 = a1; double[] p = at(r, a1, 0); l.x1 = p[0]; l.z1 = p[1]; l.h0 = a0 + (a1 > a0 ? 90 : -90); l.h1 = a1 + (a1 > a0 ? 90 : -90); WAY[u].add(l);
    }
    /** From this beat it is somewhere else: between two pictures. */
    private static void jump(int u, double b, double[] p, double facing) { Leg l = new Leg(); l.b0 = l.b1 = b; l.x0 = l.cx = l.x1 = p[0]; l.z0 = l.cz = l.z1 = p[1]; l.h0 = l.h1 = facing; WAY[u].add(l); }
    private static void aim(int u, double b0, double b1, int kind, double a, double b, double c) { AIM[u].add(new double[]{b0, b1, kind, a, b, c}); }

    /** x, z from the obelisk, the bearing its nose points to, and how fast it goes, blocks a beat: for a machine at a beat. */
    static void where(int u, double b, double[] o) {
        ArrayList<Leg> w = WAY[u]; Leg l = w.get(0); for (int i = 1; i < w.size() && w.get(i).b0 <= b; i++) l = w.get(i);
        if (b >= l.b1) { o[0] = l.x1; o[1] = l.z1; o[2] = l.h1; o[3] = 0; return; }
        double t = (b - l.b0) / (l.b1 - l.b0);
        if (l.turn) { o[0] = l.x1; o[1] = l.z1; o[2] = l.h0 + wrap(l.h1 - l.h0) * UltraScript.ease(t); o[3] = 0; return; }
        if (l.ring) { double a = l.a0 + (l.a1 - l.a0) * t; double[] p = at(l.r, a, 0); o[0] = p[0]; o[1] = p[1]; o[2] = a + (l.a1 > l.a0 ? 90 : -90); o[3] = Math.toRadians(Math.abs(l.a1 - l.a0)) * l.r / (l.b1 - l.b0); return; }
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
        if (u == 32 && b >= 122.6 && b < 123.8) {                                                // the smallest of them, thrown by the wave: up, once over backwards, and down on its tracks
            double t = (b - 122.6) / 1.2; o.pos = o.pos.add(new V3(0, 5.2 * 4 * t * (1 - t), 0)); o.q = o.q.mul(Quat.axisAngle(new V3(1, 0, 0), 2 * Math.PI * UltraScript.ease(t))).normalize();
        }
        // the gun: as the last thing said of it says, coming from what was said before
        ArrayList<double[]> aims = AIM[u]; int i = -1; for (int j = 0; j < aims.size() && aims.get(j)[0] <= b; j++) i = j;
        V3 pivot = o.pos.add(o.q.rot(new V3(sp.turretX, sp.gunY - sp.cg, sp.turretZ))); double[] now = new double[2], was = new double[2];
        lay(u, i < 0 ? null : aims.get(i), b, pivot, o.q, now);
        if (i >= 0 && b < aims.get(i)[1]) { lay(u, i == 0 ? null : aims.get(i - 1), b, pivot, o.q, was); double e = UltraScript.ease((b - aims.get(i)[0]) / (aims.get(i)[1] - aims.get(i)[0])); now[0] = was[0] + Math.toRadians(wrap(Math.toDegrees(now[0] - was[0]))) * e; now[1] = was[1] + (now[1] - was[1]) * e; }
        c.turret = now[0]; c.gun = now[1];
        for (Shot s : SHOTS) if (s.unit == u && s.beat <= b) { c.shots++; c.since = UltraScript.world(p, tick) - UltraScript.world(p, tickAt(p, s.beat)); }       // by the game's own ticks: where the film runs slow, the gun comes back slowly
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
                aim(u, 78.5, 79.85, POINT, 0, 27, 0);                                           // and up again for the salvo over his head
                shot(80.0, u, 6, 77, MET, -1, 0);                                               // each shell bursts in the air short of the obelisk: a crown of them round its top
                aim(u, 81.0, 82.5, REL, 0, 2, 0);
            } else aim(u, 80.3, 81.8, REL, 0, 2, 0);
            // the clash, until each has its own part in it: across the field, over its bridge and to the edge of the town. Three flagships are at their bridges a beat apart
            double on = k == 4 ? 88.0 : k == 7 ? 89.0 : k == 8 ? 90.0 : 88.4;
            if (flag) { go(u, 80.4, 84, 0.5, 0, null, at(84, be, SLOT[u] * 0.5)); go(u, 84, on, 0, 0, null, at(67.5, be, 0)); go(u, on, on + 2, 0, 0.25, null, at(50.5, be, 0)); }
            else go(u, 81 + 0.4 * i, 91 + i, 0.2, 0.25, at(84, be, SLOT[u] * 0.4), at(63 + 9.5 * i, be, 0));
        }
        // ---- the old ones: on the line from the moment the mist lets them be seen, on the wings of their countries. The two shots that bring them on are slow ones:
        // what moves in them moves at a quarter of its pace, and between two pictures each is in its own place
        for (int u = MOD; u < OLD; u++) { double be = BEAR[u]; home(u, at(STAND, be, SLOT[u]), be + 180); SEEN[u] = 68; }
        // six of them first, in one picture: three from the east in a row, three from the west behind them in a wedge
        double axis = OLD_AXIS; int[] six = {24, 25, 26, 18, 20, 19}; double[][] off = {{0, -6.5}, {0, 0}, {0, 6.5}, {12, -3.25}, {12, 3.25}, {22, 0}};
        for (int i = 0; i < 6; i++) { int u = six[i]; SEEN[u] = 64; home(u, at(114 + off[i][0], axis, off[i][1]), axis + 180); go(u, 64, 68, 0, 0, null, at(107.5 + off[i][0], axis, off[i][1])); jump(u, 68, at(STAND, BEAR[u], SLOT[u]), BEAR[u] + 180); }
        for (int u = MOD; u < OLD; u++) {
            double be = BEAR[u];
            if (u == 22) { home(u, at(104.6, be, SLOT[u]), be + 180); go(u, 68, 72, 0, 0, null, at(99.4, be, SLOT[u])); jump(u, 72, at(STAND, be, SLOT[u]), be + 180); EVENTS.add(new double[]{69.5, BREAK_WALL, u, 0}); }   // the Maus, through the wall
            else if (u == 32) {                                                                 // the Renault, across before it under its gun; then to its own country
                home(u, at(88.6, BEAR[22], SLOT[22] + 2.4), BEAR[22] - 90); go(u, 68.2, 72, 0.1, 0, null, at(88.6, BEAR[22], SLOT[22] - 1.8)); jump(u, 72, at(STAND, be, SLOT[u]), be + 180);   // the shot runs slow: four blocks are all it makes
            }
            aim(u, 72.2, 73.5, REL, 0, 6, 0);
            go(u, 84 + 0.1 * (u - MOD), 110, 0.1, 0.2, u == 22 ? at(84, be, SLOT[u]) : null, at(72, be, SLOT[u] * 0.8));        // in the clash they press on from the outskirts; the biggest straight out of its gap in the wall first
        }
        // ---- the clash in the town. Between two pictures a machine may be somewhere else: nobody can follow seventeen of them.
        // the crossroads in the west: a shot that glances off a turret, one that takes a track; smoke, and they part
        jump(2, 92, xz(-30, -21), 180); go(2, 92, 93.2, 0, 0.4, null, xz(-30, -11)); aim(2, 92.1, 93.3, UNIT, 8, 1.6, 0); shot(93.5, 2, 6, 0, GLANCE, 8, 0);
        jump(8, 92, xz(-45, 0), 90); go(8, 92, 93.3, 0, 0.4, null, xz(-35, 0)); aim(8, 92.1, 93.4, UNIT, 2, 0.9, 0); shot(95.0, 8, 6, 0, TRACK, 2, 1);
        event(96.2, SMOKE, 2, 0); event(96.2, SMOKE, 8, 0); event(96.9, SMOKE, 2, 0); event(96.9, SMOKE, 8, 0); back(8, 96.6, 98, 0.3, 0.3, null, xz(-42, 0)); turn(2, 96.6, 98, 205);
        // the long street in the east: a shell down the whole of it, met by active protection before it arrives
        // Its first two beats run slow: the shell is seen to leave the gun and crawl; then the game has its pace again and the shell the rest of the street in a beat
        jump(0, 98, xz(30, -30), 180); aim(0, 97.6, 98.0, UNIT, 4, 1.6, 0); DOWN_STREET = shot(98.3, 0, 3.1, 34, MET, 4, 0); back(0, 100.8, 102, 0.3, 0.3, null, xz(30, -35));
        jump(4, 98, xz(30, 27), 0); aim(4, 97.6, 98.0, UNIT, 0, 1.6, 0); shot(101.35, 4, 8, 0, SPARKS, 0, 0);
        // the carousel: two of them round the basin, one after the other, gun to gun before the man on his pedestal, who does not stir. Between the rim of the basin and the columns
        // there is room for just one machine. They run a hundred degrees apart: then the line from gun to gun passes two blocks before the pedestal, over its lowest steps, and the
        // muzzles all but touch on it; nothing of either gun comes nearer to him than that. Half way through, that place is straight before him. Then each fires once, half a beat
        // apart: one shell goes by behind a tail and across before the man, the other brings a column down before a nose
        ring(15, 102, 106, LANE, 185, 275); ring(14, 102, 106, LANE, 85, 175);
        int[] c7 = Pitch.column(7), c6 = Pitch.column(6);
        aim(14, 102, 102.4, UNIT, 15, 1.7, 0); aim(14, 104.1, 104.45, POINT, c7[0], 2.6, c7[1]); shot(104.5, 14, 8, 9.5, COLUMN, -1, 7); aim(14, 104.7, 105.2, UNIT, 15, 1.7, 0);
        aim(15, 102, 102.4, UNIT, 14, 1.7, 0); aim(15, 104.6, 104.95, POINT, c6[0], 2.6, c6[1]); shot(105.0, 15, 8, 5, COLUMN, -1, 6);
        jump(15, 106, xz(-12, -30), 90); jump(14, 106, xz(12, -30), 270); aim(15, 106, 106.6, UNIT, 14, 1.6, 0); aim(14, 106, 106.6, UNIT, 15, 1.6, 0);
        // one comes out through the corner of a house at the flank of another; the turret comes round, and the guns stand against each other
        jump(1, 106, xz(-31.5, 36), 0); go(1, 106, 107.3, 0.1, 0.4, null, xz(-31.5, 13)); aim(1, 107.4, 108.8, UNIT, 5, 1.5, 0);
        jump(5, 106, xz(-18.5, 6.2), 234); go(5, 106.2, 107.7, 0.3, 0.4, null, xz(-25, 11)); aim(5, 107.5, 108.7, UNIT, 1, 1.5, 0); event(106.85, SMASH, 0, 0);
        // where the others stand in the town meanwhile
        jump(6, 100, xz(22, 36), 300); jump(12, 100, xz(-31.5, -22), 180); jump(13, 100, xz(-30, -40), 180); jump(4, 120, xz(40, 30), 270); jump(11, 100, xz(-21, 36), 60); jump(7, 100, xz(2.3, 49), 0); jump(9, 100, xz(-2.3, 57), 0); jump(10, 100, xz(0, 67), 0);
        jump(3, 100, xz(22, -30), 270); jump(16, 100, xz(-21, -30), 90); aim(3, 100, 101, UNIT, 16, 1.6, 0); aim(16, 100, 101, UNIT, 3, 1.6, 0);
        // ---- MONOLITH. The three wait unseen about the square: one north of it, one west, one south
        home(PRIGOVOR, xz(0, -12.5), 0); home(RASKOL, xz(-12.5, 0), 270); home(CENTURION, new double[]{UltraScript.CENTURION.x - Pitch.CX, UltraScript.CENTURION.z - Pitch.CZ}, 180);
        SEEN[PRIGOVOR] = SEEN[RASKOL] = SEEN[CENTURION] = 113;
        // the rail, up the north street: through the barricade and three old ones in a row, a turret a beat
        int[] row3 = {19, 25, 31};
        for (int i = 0; i < 3; i++) { int u = row3[i]; jump(u, 113, xz(0, -35 - 9 * i), 180); go(u, 113.1, 116.2, 0.2, 0.3, null, xz(0, -27 - 9 * i)); LOST[u] = 117 + i; }
        event(116.5, RAIL, PRIGOVOR, 0);
        // six against the second of them, down the west street: its shield takes what they fire, its wave throws the smallest, its pulse puts five of them out; then its own gun
        event(MENDED, MEND, 2, 1); jump(2, 120, xz(-20, 44), 20); jump(8, 120, xz(-30, 36), 45); jump(7, 120, xz(0, 49), 0);
        jump(32, 120, xz(-25, 0), 90); go(32, 120, 122.4, 0.1, 0.1, null, xz(-21.5, 0)); back(32, 122.6, 123.8, 0, 0, null, xz(-25.3, 0)); go(32, 124.3, 128, 0.3, 0, null, xz(-22.5, 0));
        int[] five = {12, 5, 13, 1, 11}; double[][] spot = {{-33, 2.35}, {-33.5, -2.35}, {-43.5, -2.35}, {-43, 2.35}, {-53.5, 0}};
        for (int i = 0; i < 5; i++) { int u = five[i]; jump(u, 120, spot[i], 90); aim(u, 120, 120.4, UNIT, RASKOL, 1.4, 0); shot(120.6 + 0.3 * i, u, 7, -7.5, SHIELD, RASKOL, 0); aim(u, 124.5, 125.6, REL, 0, -9, 0); }
        aim(32, 120, 120.4, UNIT, RASKOL, 1.2, 0); shot(122.1, 32, 7, -7.5, SHIELD, RASKOL, 0);
        event(114, WAVE, RASKOL, 0); event(122.5, WAVE, RASKOL, 0); event(124.3, PULSE, RASKOL, 0); shot(126.6, RASKOL, 9, 17, BURST, -1, 0);
        // the third: its cutter fells a house; both barrels, and two old ones lose their turrets; then its shutters come down, and what hits them does nothing
        // the two come at it from the east: one along the ring road from the corner, one down the ring road past the house as it falls. Where they are left, they are in nobody's way afterwards
        aim(CENTURION, 128.0, 128.3, REL, 95, 2, 0); aim(CENTURION, 128.3, 129.5, REL, 132, 2, 0); event(129.5, SMASH, 1, 0);
        jump(17, 128, xz(30, 37), 314); go(17, 128.2, 130.5, 0.2, 0.3, null, xz(15, 22.5)); aim(17, 128.3, 129.3, UNIT, CENTURION, 1.6, 0);
        jump(33, 128, xz(30, -4), 180); go(33, 128.2, 131.0, 0.2, 0.3, null, xz(28, 19)); aim(33, 129.6, 130.6, UNIT, CENTURION, 1.6, 0);
        aim(CENTURION, 129.7, 130.5, UNIT, 17, 1.5, 0); shot(130.8, CENTURION, 9, 0, SPARKS, 17, 0); LOST[17] = 131.05;
        aim(CENTURION, 130.9, 131.25, UNIT, 33, 1.5, 0); shot(131.3, CENTURION, 9, 0, SPARKS, 33, 0); LOST[33] = 131.55;
        aim(CENTURION, 131.6, 132.2, REL, 0, 1, 0);
        jump(6, 128, xz(20, 44), 335); int[] three = {7, 6, 2};
        for (int i = 0; i < 3; i++) { aim(three[i], 131.2, 132.2, UNIT, CENTURION, 1.3, 0); shot(132.6 + 0.4 * i, three[i], 7, 0, SPARKS, CENTURION, 0); }
        // six missiles of the first, out of the sky: three machines have active protection, and it meets theirs
        int[] prey = {14, 3, 11, 16, 4, 9}; for (int i = 0; i < 6; i++) event(134.3 + 0.3 * i, MISSILE, prey[i], i % 2 == 0 ? 1 : 0);
        event(138.5, DROP, 0, 0); event(140.45, DROP, 1, 0);                                    // it is let go high over the square, and two beats later it is down: beside him, while the eye before him sees it
        // the wedge: the other two come up on either side of the third, on which the man stands
        jump(PRIGOVOR, 142, xz(-6.2, 10.5), 180); go(PRIGOVOR, 142.1, 143.7, 0.2, 0.4, null, xz(-6.2, 16.5)); jump(RASKOL, 142, xz(6.2, 10.5), 180); go(RASKOL, 142.1, 143.7, 0.2, 0.4, null, xz(6.2, 16.5));
        // ---- all against one: the eleven flagships in one row south of the square, and everybody else who is left round the town; all guns on the three; the salvo
        int[] row = {13, 12, 11, 5, 15, 7, 14, 2, 6, 4, 0};
        for (int i = 0; i < 11; i++) {
            int u = row[i]; double x = -25 + 5 * i, late = 0.12 * Math.abs(i - 5);
            jump(u, 144, xz(x, 37.8), 0); go(u, 144.3 + late, 145.6 + late, 0.2, 0.3, null, xz(x, 36)); aim(u, 144, 144.2, REL, 0, 0, 0); aim(u, 146.7, 147.25, POINT, 0, 5.4, 19);
            shot(152.5, u, u == 7 ? 0.17 : 5, u == 7 ? 5.8 : 24, NOTHING, -1, 0);
        }
        double[][] rest = {{-30, -2}, {22, -30}, {-31, 30}, {31, 30}, {0, 57}, {-21, -30}}; int[] others = {1, 3, 8, 9, 10, 16}; double[] face = {90, 270, 45, 315, 0, 90};
        for (int i = 0; i < 6; i++) { int u = others[i]; jump(u, 144, rest[i], face[i]); aim(u, 148.2, 150.2, POINT, 0, 9, 14); shot(152.5, u, 5, 60, NOTHING, -1, 0); }
        for (int u = MOD; u < OLD; u++) if (LOST[u] > 1e8) {                                       // the old ones in a ring between the town and the river, each on its own bearing, facing in
            double be = BEAR[u] + Math.toDegrees(SLOT[u] * 0.62 / 50); jump(u, 144, at(50, be, 0), be + 180); aim(u, 148.2, 150.4, POINT, 0, 10, 12); shot(152.5, u, 5, 70, NOTHING, -1, 0);
        }
        for (int u = 0; u < N; u++) { WAY[u].sort((a, b) -> Double.compare(a.b0, b.b0)); AIM[u].sort((a, b) -> Double.compare(a[0], b[0])); }
        SHOTS.sort((a, b) -> Double.compare(a.beat, b.beat));
    }
    private UltraWays() { }
}
