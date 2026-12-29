package com.monolith.f35b.trailer;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

/**
 * The script of the second film, "the tanks of all countries": where its man stands and what he does, where its thirty-seven machines are, where the eye is,
 * what hour it is and what the air is like, all as functions of the tick. Like the script of the first film it remembers nothing: any shot can be shown alone,
 * and the server and the game of whoever films reckon the same. Times are counted in beats of the track from the first picture, see {@link Plan#song}.
 */
public final class UltraScript {
    public static final int P1 = 0, P2 = 1, P3 = 2, P4 = 3, P5 = 4, H1 = 5, H2 = 6, H3 = 7, H4 = 8, H5 = 9, S0 = 10, S1 = 11, S11 = 21, S12 = 22, S13 = 23, L1 = 24, L2 = 25, C1 = 26, C2 = 27, C3 = 28, C4 = 29, C5 = 30,
            D1 = 31, D2 = 32, D3 = 33, D4 = 34, D5 = 35, D6 = 36, D7 = 37, D8 = 38, M0 = 39, M1 = 40, M2 = 41, M3 = 42, M4 = 43, M5 = 44, M6 = 45, M7 = 46, M8 = 47, A1 = 48, A2 = 49, A3 = 50, A4 = 51, F1 = 52, F2 = 53, F3 = 54;
    public static final int UNITS = 37;
    /** The cast: seventeen tanks of today, the flagship of each country first; seventeen of the old ones; the three of MONOLITH. The country of each, as {@link Pitch} numbers them; -1 for MONOLITH. */
    public static final String[] UNIT = {"challenger3", "challenger2", "leopard2a7", "kf51", "merkava4", "ariete", "type99a", "t14", "t90m", "t80bvm", "t72b3", "m1a2", "oplot", "leclerc", "k2", "type10", "type90",
            "chieftain", "tiger1", "tiger2", "panther", "pz4", "maus", "leopard1", "t34", "is3", "kv2", "t55a", "t62m", "t64bv", "sherman", "m60a3", "ft17", "type74", "prigovor", "raskol", "centurion"};
    public static final int[] LAND = {0, 0, 1, 1, 2, 3, 4, 5, 5, 5, 5, 6, 7, 8, 9, 10, 10,   0, 1, 1, 1, 1, 1, 1, 5, 5, 5, 5, 5, 5, 6, 6, 8, 10,   -1, -1, -1};
    public static final int[] FLAGSHIP = {0, 2, 4, 5, 6, 7, 11, 12, 13, 14, 15};
    public static final String[] NAMES_RU = {"Challenger 3", "Challenger 2", "Leopard 2A7", "KF51 Panther", "«Меркава» Mk.4M", "C1 «Ариете»", "Type 99A", "Т-14 «Армата»", "Т-90М «Прорыв»", "Т-80БВМ", "Т-72Б3М", "M1A2 SEPv3 «Абрамс»", "БМ «Оплот»", "Leclerc XLR", "K2 «Чёрная пантера»", "Type 10", "Type 90",
            "Chieftain Mk.11", "«Тигр»", "«Тигр II»", "«Пантера»", "Pz.Kpfw. IV", "«Маус»", "Leopard 1A5", "Т-34-85", "ИС-3", "КВ-2", "Т-55А", "Т-62М", "Т-64БВ", "M4A3E8 «Шерман»", "M60A3", "Рено FT-17", "Type 74", "«Приговор»", "«Раскол»", "«Центурион-М»"};
    public static final String[] NAMES_EN = {"Challenger 3", "Challenger 2", "Leopard 2A7", "KF51 Panther", "Merkava Mk.4M", "C1 Ariete", "Type 99A", "T-14 Armata", "T-90M Proryv", "T-80BVM", "T-72B3M", "M1A2 SEPv3 Abrams", "BM Oplot", "Leclerc XLR", "K2 Black Panther", "Type 10", "Type 90",
            "Chieftain Mk.11", "Tiger", "Tiger II", "Panther", "Pz.Kpfw. IV", "Maus", "Leopard 1A5", "T-34-85", "IS-3", "KV-2", "T-55A", "T-62M", "T-64BV", "M4A3E8 Sherman", "M60A3", "Renault FT-17", "Type 74", "Prigovor", "Raskol", "Centurion-M"};
    private static final double CX = Pitch.CX, CZ = Pitch.CZ;

    static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    static double clamp(double t) { return Math.max(0, Math.min(1, t)); }
    static double ease(double t) { t = clamp(t); return t * t * (3 - 2 * t); }
    /** 0 before a beat, 1 after another, smoothly between. */
    static double ramp(double b, double from, double to) { return ease((b - from) / (to - from)); }
    private static V3 mix(V3 a, V3 b, double t) { return a.add(b.sub(a).mul(t)); }

    // ------------------------------------------------------------------ the man
    /** How fast he walks, blocks a second: a man who is in no hurry. */
    public static final double WALK = 1.4;
    public static final class Man {
        public double x, y, z;
        /** Degrees: where his body looks as the game counts it (0 is south), and his head against his body. */
        public float yaw, headYaw, headPitch;
        /** How far he has gone on foot in this shot, blocks, and how fast he goes, blocks a tick: for his legs. */
        public double walked, pace;
        /** His arms as the model takes them, radians about x, y, z; only where the script holds them, otherwise they hang and swing as he walks. */
        public final float[] right = new float[3], left = new float[3]; public boolean holdsRight, holdsLeft;
        /** His eyes: 0 shut, 1 open and burning. The pistol: in his hand or in its holster, how far a glint has run along it (-1: none), how hard it has just kicked, 0..1. */
        public float eyes, glint, kick; public boolean armed, shown;
        void arm(boolean rightArm, double x, double y, double z) { float[] a = rightArm ? right : left; a[0] = (float) x; a[1] = (float) y; a[2] = (float) z; if (rightArm) holdsRight = true; else holdsLeft = true; }
    }
    /** What his right arm does, as three angles: hanging, on the pistol in its holster, the pistol just out, held up at the sky, pointing down at the field, straight at the eye. */
    private static final double[] HANG = {0, 0, 0.06}, HOLSTER = {0.10, 0, 0.10}, REACH = {-0.42, 0, 0.30}, OUT = {-0.62, -0.08, 0.14}, SKY = {-2.96, 0, 0.13}, FIELD = {-1.12, -0.06, 0.05}, LEVEL = {-1.54, -0.10, 0.02}, BEHIND = {0.5, 0, -0.3};
    private static void right(Man o, double[] a, double[] b, double t) { t = ease(t); o.arm(true, lerp(a[0], b[0], t), lerp(a[1], b[1], t), lerp(a[2], b[2], t)); }
    /** When he fires: at the sky, and at the eye. In beats. */
    public static double shotSky(Plan p) { return p.from[C5]; }
    public static double shotEye(Plan p) { return p.from[F1] - 1; }
    /** Where the three of MONOLITH stand at the end, and the one he steps on. */
    public static final V3 CENTURION = new V3(CX, 0, CZ + 19);
    /** How far the roof of that machine's turret lies above the middle of its gun. */
    public static final double ROOF = 0.62;
    /** A place of the field given from the obelisk: so far east, so high, so far south. */
    private static V3 f(double x, double y, double z) { return new V3(CX + x, y, CZ + z); }

    public static void man(Plan p, double tick, Man o) {
        double b = p.beatAt(tick), sky = shotSky(p), eye = shotEye(p);
        o.shown = true; o.armed = false; o.eyes = tick < p.start[P5] ? 0 : 1; o.kick = 0; o.glint = -1; o.headYaw = o.headPitch = 0; o.walked = 0; o.pace = 0; o.holdsRight = o.holdsLeft = false;
        V3 s = Pitch.STAND; o.x = s.x; o.y = s.y; o.z = s.z; o.yaw = 0;
        double step = WALK * 60 / p.bpm;                                                         // blocks a beat
        if (b < 4 || b >= 160) { o.shown = false; return; }
        if (b < 8) { double d = (b - 4) * step; o.z = CZ + 22 - d; o.y = 0; o.yaw = 180; o.walked = d; o.pace = WALK / 20; return; }               // P2: to the obelisk
        if (b < 20) { right(o, REACH, HOLSTER, (b - 8.5) / 1.6); if (b < 8.5) right(o, HANG, REACH, (b - 8) / 0.5); return; }                          // P3..H1: his hand comes to rest on the pistol
        if (b < 32) {                                                                           // H2..H5: the left arm goes up, the searchlights answer; on the bass it falls
            right(o, HOLSTER, HOLSTER, 0); double up = ramp(b, 20.15, 21.0), down = ramp(b, p.from[H5], p.from[H5] + 0.22);
            o.arm(false, lerp(lerp(0, -2.86, up), 0.12, down), 0, lerp(lerp(-0.06, -0.24, up), -0.06, down)); o.headPitch = (float) lerp(lerp(0, -9, up), 4, down); return;
        }
        if (b < 36) {                                                                           // S0: along the line, hands behind his back
            V3 a = Pitch.at(87.3, 180, 9, 0); V3 along = Pitch.dir(90); double d = (b - 32) * step;       // under the muzzles of the four that stand due south
            o.x = a.x + along.x * d; o.z = a.z + along.z * d; o.y = 0; o.yaw = -90; o.walked = d; o.pace = WALK / 20; o.arm(true, BEHIND[0], 0, BEHIND[2]); o.arm(false, BEHIND[0], 0, -BEHIND[2]); o.headYaw = (float) (22 * ramp(b, 33, 34.5)); return;
        }
        if (b < 72) {                                                                           // the roll-call, the old ones: on his pedestal, hands behind his back; in S13 he turns his head to the eye
            o.arm(true, BEHIND[0], 0, BEHIND[2]); o.arm(false, BEHIND[0], 0, -BEHIND[2]); if (b >= 60 && b < 64) { o.headYaw = (float) (-34 * ramp(b, 61.2, 62.6)); o.headPitch = (float) (3 * ramp(b, 61.2, 62.6)); } return;
        }
        if (b < 74) { right(o, BEHIND, HOLSTER, (b - 72) / 0.9); o.arm(false, lerp(BEHIND[0], 0, ramp(b, 72, 73)), 0, lerp(-BEHIND[2], -0.06, ramp(b, 72, 73))); return; }   // C1: three, the holster
        o.armed = true;
        if (b < 76) { right(o, HOLSTER, OUT, (b - 74.1) / 0.8); o.armed = b >= 74.1; o.glint = (float) clamp((b - 74.9) / 0.9); if (b < 74.9 || b > 75.8) o.glint = -1; return; }   // C2: two, it comes out, and the light runs along it
        if (b < sky) { right(o, OUT, SKY, (b - 76) / 1.3); o.headPitch = (float) (-6 * ramp(b, 76, 77.3)); return; }                                  // C3, C4: one, up at the sky
        if (b < 84) { double k = Math.exp(-(b - sky) * 5.5); right(o, SKY, HANG, (b - 81) / 2); o.right[0] += (float) (0.30 * k); o.kick = (float) k; o.headPitch = (float) (-6 * (1 - ramp(b, 80.5, 82))); return; }   // C5, D1: the shot
        if (b < 112) { right(o, HANG, HANG, 0); return; }                                       // the clash: he stands in the middle of it and does not stir
        if (b < 138) { right(o, HANG, FIELD, (b - 112) / 0.8); if (b >= 126) right(o, FIELD, HANG, (b - 126) / 2); return; }                         // M0: the pistol comes down on the field
        if (b < 142) {                                                                          // M7: through the fight to his machine, and he does not look round
            V3 from = new V3(CX + 0.0, 0, CZ + 9.2), to = CENTURION.add(new V3(0, 0, -6.2)); double d = Math.min((b - 138) * step, to.sub(from).len()); V3 at = from.add(to.sub(from).norm().mul(d));
            o.x = at.x; o.y = 0; o.z = at.z; o.walked = d; o.pace = d < to.sub(from).len() ? WALK / 20 : 0; return;
        }
        com.monolith.f35b.physics.TankModel.Spec third = UltraWays.SPEC[UltraWays.CENTURION];
        o.x = CENTURION.x; o.y = third.gunY + ROOF; o.z = CENTURION.z - third.turretZ;                // M8 and after: on its armour, on the roof of its turret
        if (b < 156) { right(o, HANG, HANG, 0); return; }
        double k = b >= eye ? Math.exp(-(b - eye) * 5.5) : 0; right(o, HANG, LEVEL, (b - 156) / 1.6); o.right[0] -= (float) (0.22 * k); o.kick = (float) k;   // A4: up at the eye, and on the last beat he fires
    }

    // ------------------------------------------------------------------ the searchlights
    /** Whether a country's searchlight burns: they come on from the south round both sides to the north as his arm goes up, burn through the dawn and the mist, are put out for the day and lit again for the night. */
    public static boolean lit(Plan p, double tick, int k) {
        double b = p.beatAt(tick); int away = Math.min(Math.floorMod(k - 5, Pitch.N), Math.floorMod(5 - k, Pitch.N));
        return b >= 20.6 + away * 0.55 && b < 80 || b >= 144 && b < 160;
    }

    // ------------------------------------------------------------------ the hour and the air
    public static final class Air {
        public long hour; public float rain, thunder;
        /** The mist: where it begins and where nothing is seen any more, blocks; its colour and how much of it is the mist's own, 0..1. */
        public float from, to, own; public int rgb;
    }
    private static void air(Air a, long hour, double from, double to, int rgb, double own, double rain) { a.hour = hour; a.from = (float) from; a.to = (float) to; a.rgb = rgb; a.own = (float) own; a.rain = a.thunder = (float) rain; }
    public static void air(Plan p, double tick, Air a) {
        double b = p.beatAt(tick);
        if (b < 4) air(a, 22550, 4, lerp(40, 74, ramp(b, 0.5, 4)), 0x0B0F18, 0.92, 0);            // before dawn: the obelisk comes out of the dark
        else if (b < 16) air(a, 22550, 5, 70, 0x0B0F18, 0.92, 0);
        else if (b < 32) air(a, (long) lerp(22600, 22800, (b - 16) / 16), b >= 24 && b < 28 ? 70 : 24, b >= 24 && b < 28 ? 340 : 170, 0x10141E, 0.85, 0);   // searchlights in the mist; from on high it is thinner
        else if (b < 64) air(a, (long) lerp(22900, 23750, (b - 32) / 32), 40, 240, 0xB9A898, 0.30, 0);   // dawn
        else if (b < 68) air(a, 450, 5, 58, 0xA9A49B, 0.95, 0);                                  // grey, the low sun behind it, and the old ones come out of it
        else if (b < 80) air(a, 600, 8, 96, 0x9CA1A7, 0.92, 0);
        else if (b < 112) air(a, 1500, 60, 280, 0xBCC6D0, 0.22, 0);                              // morning
        else if (b < 144) air(a, (long) lerp(12550, 13050, (b - 112) / 32), 20, 170, 0x272A35, 0.72, 1);   // dusk, and a thunderstorm
        else air(a, 15200, 20, 190, 0x0B0D13, 0.86, 0);                                         // night, fire and tracers
    }

    // ------------------------------------------------------------------ the one in the air
    /**
     * The three have one of their own in the air. While the man walks to the third it comes in from the north over the roofs; as he stands on the armour it is beside the obelisk,
     * and there it rears up and stands on its tail, as that machine can: nose past the upright, all but stopped in the air, and down again. Then it is gone over the row to the south.
     */
    public static final double JET_ON = 138, JET_UP = 141.7, JET_OFF = 148;
    private static final double[] JET_T = {0, 3.7, 5.0, 6.4, 10}, JET_V = {100, 100, 30, 70, 120};      // beats since it came, and blocks a second then
    public static void jet(Plan p, double tick, Script.Pose o) {
        double b = p.beatAt(tick); o.shown = p.ultra() && b >= JET_ON && b < JET_OFF; o.speed = 0; o.jack = o.el = o.lid = 0;
        if (!o.shown) { o.pos = new V3(CX + 60, -46, CZ + 104); o.q = Quat.ID; return; }
        double beat = 60 / p.bpm, t = b - JET_ON, s = 0, v = JET_V[0];
        for (int i = 0; i + 1 < JET_T.length && t > JET_T[i]; i++) { double u = Math.min(t, JET_T[i + 1]) - JET_T[i], v1 = JET_V[i] + (JET_V[i + 1] - JET_V[i]) * u / (JET_T[i + 1] - JET_T[i]); s += (JET_V[i] + v1) / 2 * u * beat; v = v1; }
        double up = b - JET_UP, pitch = up <= 0 ? 0 : up < 1.1 ? 112 * ease(up / 1.1) : up < 1.5 ? 112 : up < 2.7 ? 112 - 104 * ease((up - 1.5) / 1.2) : 8;
        double rise = up <= 0 ? 0 : 9 * ease(Math.min(1, up / 1.6)) + Math.max(0, up - 2.6) * 6;
        o.pos = new V3(CX + 12, 32 + rise, CZ - 272.6 + s); o.q = Quat.fromYawPitchRoll(0, -pitch, 0); o.speed = v; o.el = pitch;
    }

    // ------------------------------------------------------------------ the pace
    /**
     * The ticks of the film between which the game runs slow: both shots in which the old ones come on, the first two beats of the shell down the long street, the first two
     * of the pulse. The film itself goes on as the music does: where the game runs at a quarter of its pace, four ticks of the film go to one of the game's.
     * A plan whose slow rate is 1 has no such tricks at all: that is how a showing is told to do without them.
     */
    public static int[][] slow(Plan p) {
        return new int[][]{{p.start[L1], p.start[C1]}, {p.start[D5], (int) Math.ceil(UltraWays.tickAt(p, p.from[D5] + 2))}, {p.start[M4], (int) Math.ceil(UltraWays.tickAt(p, p.from[M4] + 2))}};
    }
    private static boolean tricks(Plan p) { return p.ultra() && p.slow > 0 && p.slow < 0.999; }
    /** How fast the game runs at a tick of the film, against its own pace: 1, or the plan's slow rate. */
    public static double pace(Plan p, double tick) { if (tricks(p)) for (int[] s : slow(p)) if (tick >= s[0] && tick < s[1]) return p.slow; return 1; }
    /** Whether the game stands still at a tick of the film: for the one beat on which the bass is gone. The eye and the man go on. */
    public static boolean still(Plan p, double tick) { return tricks(p) && tick >= p.start[M0] && tick < p.start[M1]; }
    /** How many ticks of the game have gone by at a tick of the film, counted from its first: fewer than the film's own, by what it ran slow. */
    public static double world(Plan p, double tick) { double w = tick; if (tricks(p)) for (int[] s : slow(p)) w -= (1 - p.slow) * Math.max(0, Math.min(tick, s[1]) - s[0]); return w; }
    /** The other way round: the tick of the film at which so many ticks of the game have gone by. */
    public static double film(Plan p, double world) {
        double t = world; if (!tricks(p)) return t;
        for (int[] s : slow(p)) { double w0 = world(p, s[0]); if (world <= w0) break; double in = Math.min(world - w0, (s[1] - s[0]) * p.slow); t += in / p.slow - in; }
        return t;
    }

    // ------------------------------------------------------------------ the eye
    private static void set(Script.Cam c, V3 eye, V3 look, double fov) { c.eye = eye; c.look = look; c.fov = fov; }
    private static void orbit(Script.Cam c, double r, double deg, double high, V3 look, double fov) { set(c, Pitch.at(r, deg, high), look, fov); }
    /** Beside a machine: the eye and what it looks at, both given from the machine's own middle: to its right, up, ahead. */
    private static void ride(Script.Cam c, Plan p, double tick, int u, double right, double up, double fwd, double lookRight, double lookUp, double lookFwd, double fov) {
        UltraWays.Car car = new UltraWays.Car(); UltraWays.unit(p, tick, u, car); set(c, car.pose.at(right, up, fwd), car.pose.at(lookRight, lookUp, lookFwd), fov);
    }
    private static V3 unitAt(Plan p, double tick, int u) { UltraWays.Car car = new UltraWays.Car(); UltraWays.unit(p, tick, u, car); return car.pose.pos; }

    /** Where the eye is and what it looks at. */
    public static void cam(Plan p, double tick, boolean upright, Script.Cam c) {
        int k = p.at((int) Math.floor(tick)); c.white = 0; c.black = 0; c.shake = 0; c.follow = 0;
        if (k < 0) { k = 0; tick = 0; c.black = 1; } else if (k >= p.names.length) { k = p.names.length - 1; tick = p.total() - 0.001; }
        double n = tick - p.start[k], len = p.length(k), t = n / len, b = p.beatAt(tick), beat = p.kick(tick);
        Man m = new Man(); man(p, tick, m); V3 st = Pitch.STAND;
        switch (k) {
            case P1 -> {                                                                         // from the ground, slowly nearer: the letter burning in the dark
                double e = ease(t); set(c, new V3(CX + 0.6, lerp(0.5, 1.5, e), CZ + lerp(47, 37, e)), new V3(CX, lerp(21, 19, e), CZ), upright ? 34 : 52); c.black = 1 - ease(t / 0.4);
            }
            case P2 -> set(c, new V3(m.x + 0.38, 0.92 + 0.02 * Math.sin(m.walked * 4.4), m.z + (upright ? 3.5 : 2.9)), new V3(m.x - 0.1, upright ? 7.6 : 5.2, m.z - 7), upright ? 44 : 58);   // behind him, low: his back, and the obelisk over him
            case P3 -> set(c, new V3(st.x - (upright ? 1.75 : 1.4), st.y + 0.78 - 0.05 * t, st.z + 0.72), new V3(st.x - 0.34, st.y + 0.66, st.z + 0.02), upright ? 36 : 30);                       // the holster, from his right
            case P4 -> { double y = st.y + lerp(0.18, 1.60, ease(t / 0.86)); set(c, new V3(st.x + 0.28, y, st.z + 2.05), new V3(st.x, y, st.z), upright ? 30 : 30); }                                // up along him to the shut eyes
            case P5 -> { double e = ease(t / 0.3); set(c, new V3(st.x + lerp(0.28, 0.08, e), st.y + 1.60, st.z + lerp(2.05, 1.3, e)), new V3(st.x, st.y + 1.57, st.z), lerp(30, 26, e)); c.shake = 0.7 * Math.exp(-t * 3); }
            case H1 -> {                                                                         // round him and the obelisk, close: in the wide picture he stands left of the middle, his name beside him
                double be = Math.toRadians(lerp(248, 204, ease(t))), far = upright ? 4.1 : 3.5; V3 eye = new V3(st.x + far * Math.sin(be), st.y + lerp(0.95, 1.15, t), st.z - far * Math.cos(be)), at = new V3(st.x, st.y + (upright ? 1.2 : 1.32), st.z), d = at.sub(eye), right = new V3(-d.z, 0, d.x).norm();
                set(c, eye, upright ? at : at.add(right.mul(0.85)), upright ? 62 : 52);
            }
            case H2 -> {                                                                         // from his hand up over the obelisk, while the lights come on round the ring
                double e = ease((t - 0.2) / 0.8); V3 near = new V3(st.x + 2.3, st.y + 2.5, st.z + 3.6), far = new V3(CX, 98, CZ + 9);
                set(c, mix(near, far, e), mix(new V3(st.x + 0.36, st.y + 2.35, st.z), new V3(CX, 0, CZ + 1.5), ease((t - 0.25) / 0.5)), lerp(42, 100, e));
            }
            case H3 -> orbit(c, upright ? 166 : 152, lerp(173, 187, t), upright ? 58 : 40, Pitch.at(upright ? 30 : 40, 180, 0, upright ? 8 : 4), upright ? 84 : 70);                             // from on high, south of the ring, turning slowly: the columns come out, and in the middle the obelisk
            case H4 -> { ride(c, p, tick, 8, -3.1, -0.42, 6.2, -0.9, 0.1, 1.5, upright ? 64 : 56); c.shake = 0.4 * beat; }                                    // at the track of one of them, at the height of its wheels
            case S0 -> set(c, new V3(m.x + 1.2, 0.95, m.z - (upright ? 4.6 : 3.9)), new V3(m.x + 0.5, upright ? 2.9 : 2.5, m.z + 5), upright ? 56 : 60);       // beside him along the line, low: the guns over him
            case S12 -> { double a = Math.toRadians(180 + 30 * t); set(c, new V3(CX, 70, CZ), new V3(CX + 6 * Math.sin(a), 0, CZ - 6 * Math.cos(a)), 106); }   // from over the obelisk straight down, turning: all eleven
            case L1 -> {                                                                         // low before the first three as they come out of the mist
                double axis = UltraWays.OLD_AXIS; set(c, Pitch.at(upright ? lerp(91.8, 91.0, t) : lerp(89, 88, t), axis, lerp(3.6, 2.4, t), 0.7), Pitch.at(113, axis, 0, 2.5), upright ? 42 : 30);       // upright, beyond the white line of the field: the tall picture would have it as a slab along its lower edge
            }
            case L2 -> set(c, Pitch.at(lerp(86, 85, t), UltraWays.BEAR[22], UltraWays.SLOT[22] + lerp(9, 7.5, t), 1.2), Pitch.at(99, UltraWays.BEAR[22], UltraWays.SLOT[22] - 0.5, 2.9), upright ? 60 : 54);   // the wall, and what comes through it
            case C1 -> set(c, new V3(st.x - (upright ? 1.7 : 1.35), st.y + 0.8, st.z + 0.75), new V3(st.x - 0.34, st.y + 0.68, st.z + 0.02), upright ? 36 : 30);
            case C2 -> { double e = ease(t); set(c, new V3(st.x - lerp(0.95, 0.8, e), st.y + lerp(0.62, 0.95, e), st.z + lerp(1.15, 0.95, e)), new V3(st.x - 0.36, st.y + lerp(0.62, 0.9, e), st.z + 0.12), upright ? 40 : 34); }
            case C3 -> set(c, new V3(st.x + 0.15, st.y + 0.2, st.z + 1.75), new V3(st.x - 0.4, st.y + lerp(1.4, 2.25, ease(t)), st.z), upright ? 58 : 54);    // from below: his arm and the sky
            case D1 -> { double a = Math.toRadians(180 + 14 * t); set(c, new V3(CX, upright ? lerp(124, 112, t) : lerp(118, 108, t), CZ), new V3(CX + 2 * Math.sin(a), 0, CZ - 2 * Math.cos(a)), upright ? 104 : 98); c.shake = 0.5 * beat; }   // from high over the obelisk, straight down: the salvo runs in to the middle, and the ring breaks loose
            case H5 -> { set(c, Pitch.at(84.2, 180, upright ? 0 : -1.5, 0.85), Pitch.at(95, 180, 0, upright ? 2.6 : 1.9), upright ? 78 : 66); c.shake = 0.7 * Math.exp(-t * 3); }                  // before the four that stand due south, as they halt
            case S13 -> { double e = ease(t); set(c, new V3(st.x - lerp(4.2, 1.9, e), st.y + 1.55, st.z + lerp(6.5, 3.0, e)), new V3(st.x, st.y + 1.5, st.z), upright ? 38 : 34); }
            case C4 -> set(c, new V3(st.x - 0.42, st.y + 1.62, st.z + lerp(1.5, 1.25, t)), new V3(st.x - (upright ? 0.0 : 0.1), st.y + 1.57, st.z), upright ? 36 : 24);                                                               // his eye, and above it the hand with the pistol
            case C5 -> { set(c, new V3(st.x + 1.9, st.y + 0.4, st.z + 2.6), new V3(st.x - 0.25, st.y + (upright ? 1.7 : 2.0), st.z), upright ? 54 : 56); c.white = Math.exp(-t * 4.5); c.shake = 0.9 * Math.exp(-t * 3); }
            case D2 -> {                                                                         // across the field, a beat a machine: at its track, riding with it
                int j = (int) Math.min(3, Math.floor(b - p.from[D2])), u = new int[]{7, 11, 2, 14}[j], side = j % 2 == 0 ? -1 : 1;
                ride(c, p, tick, u, side * 3.5, -0.45, -1.2, side * 1.3, upright ? 0.85 : -0.05, 4.5, upright ? 70 : 62); c.shake = 0.45 * beat + 0.12;       // upright, the eye looks up a little: the machine in the middle of the tall picture, not the ground
            }
            case D3 -> {                                                                         // three bridges, each from the water; on the last beat the river
                int j = (int) Math.min(3, Math.floor(b - p.from[D3]));
                if (j < 3) { double be = Pitch.bearing(new int[]{4, 7, 8}[j]); set(c, Pitch.at(Pitch.RIVER + 1.0, be, upright ? 15.5 : 13.5, upright ? 3.8 : 3.4), Pitch.at(Pitch.RIVER, be, 0, upright ? 4.2 : 3.6), upright ? 60 : 50); c.shake = 0.3 * beat; }
                else orbit(c, 12, 250, upright ? 70 : 58, Pitch.at(60, 250, 0), upright ? 88 : 80);
            }
            case D4 -> {                                                                         // the crossroads: the two meet; the track, close; smoke, and they part
                int j = (int) Math.min(2, Math.floor((b - p.from[D4]) / 2));
                if (j == 0) { if (upright) set(c, f(-28.5, 1.5, 9.5), f(-32.4, 2.0, -1.85), 72); else set(c, f(-27.2, 1.3, 3.4), f(-33, 2.0, -6), 64); }       // upright from farther down the street: both in the narrow picture
                else if (j == 1) set(c, f(-32.9, 0.7, -6.6), f(-31.7, 0.7, -11), upright ? 50 : 42);
                else set(c, f(-27.2, lerp(7.5, 9.5, t), 3.6), f(-32.5, 1, -6.5), upright ? 74 : 66);
            }
            case D5 -> {                                                                         // behind the shell, down the whole street, into the cloud
                UltraWays.Shot sh = UltraWays.DOWN_STREET; double fired = Math.ceil(UltraWays.tickAt(p, sh.beat) - 1e-6), w = world(p, tick) - world(p, fired), life = Math.ceil(sh.far / sh.speed);
                V3[] mz = UltraWays.muzzle(p, fired, sh.unit); V3 shell = mz[0].add(mz[1].mul(sh.speed * Math.max(0, Math.min(life, w - 1)))), back = mz[1].mul(w <= life ? 2.6 : 2.6 - 3.4 * (1 - Math.exp(-(w - life) / 9)));
                c.follow = w >= 1 && w <= life ? 1 : 0;                                          // while it flies the eye goes by the shell as this game has it, if it has it
                set(c, shell.sub(back).add(new V3(0.35, 0.38, 0)), shell.add(mz[1].mul(12)), upright ? 64 : 60); if (w > life) c.shake = 0.6 * Math.exp(-(w - life) / 6);
            }
            case D6 -> orbit(c, 12.0, lerp(215, 145, t), 3.7, f(0, upright ? 4.4 : 3.1, 3.6), upright ? 76 : 64);                                                  // round the basin against the way they go, over each as it comes by; half way, straight before the man, with the muzzles meeting under him
            case D7 -> set(c, f(-29.4, 1.0, lerp(2.6, 3.6, t)), f(-28.4, 2.3, 14), upright ? 70 : 62);                                                         // from the ground, as one comes out through the wall
            case D8 -> set(c, f(8, lerp(42, 78, t), 26), f(0, 0, -6), upright ? 92 : 84);                                                                         // all of the town from above, rising
            case M0 -> { double e = ease(t); set(c, new V3(st.x - lerp(2.4, 1.7, e), st.y + lerp(2.1, 1.9, e), st.z + lerp(5.6, 4.0, e)), new V3(st.x, st.y + 1.35, st.z), lerp(40, 34, e)); }   // everything stands still; nearer to him
            case M1 -> {                                                                         // a beat a machine: the first shows itself, the second flares, the third lifts its shutters
                int j = (int) Math.min(2, Math.floor(b - p.from[M1]));
                if (j == 0) set(c, f(upright ? 2.4 : 3.3, 1.2, upright ? -20.0 : -19.6), f(-0.3, upright ? 2.6 : 2.3, -12.5), upright ? 66 : 58); else if (j == 1) set(c, f(-22.5, 1.4, -3.2), f(-12.5, 2.0, 0), upright ? 58 : 50); else set(c, f(3.8, 1.2, 30.5), f(0, 2.4, 19), upright ? 56 : 48);
            }
            case M2 -> set(c, f(3.3, 2.7, -14.6), f(-0.7, 2.2, -46), upright ? 58 : 50);                                                                           // beside the gun, along the rail
            case M3 -> set(c, f(-8.2, 4.8, 2.3), f(-33, 1.4, 0), upright ? 70 : 62);                                                                              // over the shoulder of the second, down the street
            case M4 -> set(c, f(-29.3, 3.5, 0), f(-45, 1.5, 0), upright ? 70 : 62);                                                                           // among the five as they go dark
            case M5 -> {                                                                         // the cutter and the house; both barrels; the shutters
                int j = (int) Math.min(2, Math.floor((b - p.from[M5]) / 2));
                if (j == 0) set(c, f(-5.6, 2.2, 27.5), f(12, 4.2, 11.5), upright ? 74 : 66); else if (j == 1) set(c, f(upright ? -5.6 : -4.6, upright ? 3.7 : 3.4, upright ? 20.3 : 21.6), f(upright ? 18 : 20, upright ? 2.0 : 1.6, 23.2), upright ? 70 : 62); else set(c, f(4.4, 1.5, 28), f(0, 2.3, 19), upright ? 52 : 44);
            }
            case M6 -> set(c, f(5.0, 0.45, -6.0), mix(f(0.5, 9, -12.5), f(2, 30, -16), ease(t)), upright ? 88 : 80);                                                                          // from the ground, up at what comes down
            case M7 -> {                                                                         // backing away before him; his machine stands behind the eye, so it stops short of it and he walks up to it: his face fills the picture
                double back = upright ? 3.9 : 3.3, ez = Math.min(m.z + back, CENTURION.z - 4.9), near = Math.max(0, Math.min(1, (m.z + back - ez) / 2.0));
                set(c, new V3(m.x + 0.55, 1.5 + 0.14 * near, ez), new V3(m.x, (upright ? 1.9 : 1.55) + (upright ? 0.0 : 0.16) * near, m.z), upright ? 56 : 50);
            }
            case M8 -> set(c, f(2.4, 0.7, 27.6), new V3(m.x, m.y + 1.2, m.z), upright ? 70 : 62);                                                                  // from below, the three closing up
            case A1 -> { double x = lerp(-27, 27, t); set(c, f(x, 0.9, 28.8), f(x + 4.5, 2.1, 36), upright ? 68 : 58); if (b >= 147) c.shake = 0.5 * Math.exp(-(b - 147) * 3); }   // along the row, low, head on
            case A2 -> { double e = ease(t / 0.9); set(c, mix(f(0, 72, 46), f(1.6, 7.6, 27.5), e), mix(f(0, 0, 14), new V3(m.x, m.y + 1.35, m.z), e), lerp(82, 34, e)); }                 // from on high down to the man
            case A3 -> {                                                                         // the salvo from behind the row; then with one of the shells, towards him
                double since = tick - UltraWays.tickAt(p, 152.5);
                if (since < 2) set(c, f(3.2, 8, 51), f(0, 3.5, 19), upright ? 74 : 66); else { double e = ease((since - 2) / (len - 7)); set(c, f(0.3, 2.95, lerp(33.5, 26.5, e)), new V3(m.x, m.y + 1.3, m.z), lerp(62, 44, e)); }
                c.shake = 0.8 * Math.exp(-Math.max(0, since) / 5); if (since >= 0 && since < 2) c.white = 0.5;
            }
            case A4 -> {                                                                         // head on, on the line of his pistol: it comes up at the eye; white with the shot, then nothing
                set(c, new V3(m.x - 0.31, m.y + 1.33, m.z + lerp(3.5, 1.95, ease(t / 0.74))), new V3(m.x - 0.2, m.y + 1.40, m.z), upright ? 46 : 40);
                double since = tick - UltraWays.tickAt(p, shotEye(p)); if (since >= 0) { c.white = since < 1.4 ? 1 : 0; c.black = since < 1.4 ? 0 : 1; }
            }
            case F1, F2, F3 -> { orbit(c, 40, 180, 20, new V3(CX, 10, CZ), 60); c.black = 1; }
            default -> {
                if (k >= S1 && k <= S11) {                                                       // the roll-call: each flagship from one of four sides in turn
                    int land = k - S1, u = FLAGSHIP[land], view = land % 4; double be = Pitch.bearing(land), slot = UltraWays.SLOT[u]; V3 tank = unitAt(p, tick, u).add(new V3(0, 0.35, 0));
                    if (view == 0) set(c, Pitch.at(lerp(75, 77, t), be, slot + 3.2, 0.95), tank, upright ? 46 : 38);
                    else if (view == 1) set(c, Pitch.at(lerp(87, 85, t), be, slot + (upright ? 13 : 11), 2.1), tank, upright ? 50 : 42);
                    else if (view == 2) set(c, Pitch.at(79, be, slot + (land == 10 ? 1 : -1) * lerp(8, 10, t), upright ? 9.5 : 7.5), tank, upright ? 52 : 44);   // on the side where no wood stands
                    else set(c, Pitch.at(lerp(101.5, 99.5, t), be, slot + 2.6, upright ? 5.6 : 4.9), Pitch.at(70, be, slot - 1, 3), upright ? 58 : 50);
                } else orbit(c, 58, 180 + 40 * Math.sin(b * 0.2), 26, new V3(CX, 6, CZ), 66);
            }
        }
    }
    private UltraScript() { }
}
