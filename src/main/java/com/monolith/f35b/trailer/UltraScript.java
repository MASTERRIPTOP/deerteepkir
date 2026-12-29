package com.monolith.f35b.trailer;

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
            V3 a = Pitch.at(84, 186.5, 0); V3 along = Pitch.dir(180 - 90); double d = (b - 32) * step;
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
        o.x = CENTURION.x; o.y = 2.55; o.z = CENTURION.z - 2.2;                                    // M8 and after: on its armour
        if (b < 156) { right(o, HANG, HANG, 0); return; }
        double k = b >= eye ? Math.exp(-(b - eye) * 5.5) : 0; right(o, HANG, LEVEL, (b - 156) / 1.6); o.right[0] -= (float) (0.22 * k); o.kick = (float) k;   // A4: up at the eye, and on the last beat he fires
    }

    // ------------------------------------------------------------------ the machines
    public static void unit(Plan p, double tick, int u, Script.Pose o) { o.shown = false; o.pos = new V3(CX, -40, CZ); o.q = com.monolith.f35b.physics.Quat.ID; o.speed = 0; }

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
        if (b < 4) air(a, 21500, 4, lerp(40, 74, ramp(b, 0.5, 4)), 0x090C13, 0.92, 0);            // before dawn: the obelisk comes out of the dark
        else if (b < 16) air(a, 21500, 5, 70, 0x090C13, 0.92, 0);
        else if (b < 32) air(a, 22100, 24, 170, 0x0E121B, 0.85, 0);                              // searchlights in the mist
        else if (b < 64) air(a, (long) lerp(22750, 23650, (b - 32) / 32), 40, 240, 0xB9A898, 0.30, 0);   // dawn
        else if (b < 80) air(a, 600, 8, 96, 0x9CA1A7, 0.92, 0);                                  // grey, and the old ones come out of it
        else if (b < 112) air(a, 1500, 60, 280, 0xBCC6D0, 0.22, 0);                              // morning
        else if (b < 144) air(a, (long) lerp(12550, 13050, (b - 112) / 32), 20, 170, 0x272A35, 0.72, 1);   // dusk, and a thunderstorm
        else air(a, 15200, 20, 190, 0x0B0D13, 0.86, 0);                                         // night, fire and tracers
    }

    // ------------------------------------------------------------------ the eye
    private static void set(Script.Cam c, V3 eye, V3 look, double fov) { c.eye = eye; c.look = look; c.fov = fov; }
    private static void orbit(Script.Cam c, double r, double deg, double high, V3 look, double fov) { set(c, Pitch.at(r, deg, high), look, fov); }

    /** Where the eye is and what it looks at. */
    public static void cam(Plan p, double tick, boolean upright, Script.Cam c) {
        int k = p.at((int) Math.floor(tick)); c.white = 0; c.black = 0; c.shake = 0;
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
            case P5 -> { double e = ease(t / 0.3); set(c, new V3(st.x + lerp(0.28, 0.06, e), st.y + 1.60, st.z + lerp(2.05, 0.92, e)), new V3(st.x, st.y + 1.585, st.z), lerp(30, 24, e)); c.shake = 0.7 * Math.exp(-t * 3); }
            case H1 -> orbit(c, upright ? 27 : 23, lerp(204, 158, t), lerp(2.0, 3.4, t), new V3(CX, upright ? 11 : 8.5, CZ + 2), upright ? 48 : 62);                                                // round him and the obelisk
            case H2 -> {                                                                         // from his hand up over the obelisk, while the lights come on round the ring
                double e = ease((t - 0.2) / 0.8); V3 near = new V3(st.x + 2.3, st.y + 2.5, st.z + 3.6), far = new V3(CX, 98, CZ + 9);
                set(c, mix(near, far, e), mix(new V3(st.x + 0.36, st.y + 2.35, st.z), new V3(CX, 0, CZ + 1.5), ease((t - 0.25) / 0.5)), lerp(42, 100, e));
            }
            case H3 -> orbit(c, upright ? 74 : 66, lerp(203, 168, t), upright ? 50 : 40, new V3(CX, 5, CZ), upright ? 62 : 70);
            case H4 -> { orbit(c, 80, 183.5, 0.9, Pitch.at(96, 181, 1.6), 58); c.shake = 0.35 * beat; }
            case H5 -> { set(c, new V3(CX + 3.6, st.y + 2.9, CZ + 2.4), new V3(CX - 0.6, st.y + 1.5, CZ + 40), upright ? 50 : 60); c.shake = 0.6 * Math.exp(-t * 3); }
            case S13 -> { double e = ease(t); set(c, new V3(st.x - lerp(4.2, 1.9, e), st.y + 1.55, st.z + lerp(6.5, 3.0, e)), new V3(st.x, st.y + 1.5, st.z), upright ? 38 : 34); }
            case C4 -> set(c, new V3(st.x - 0.30, st.y + 1.62, st.z + 0.95), new V3(st.x - 0.08, st.y + 1.585, st.z), 20);
            case C5 -> { set(c, new V3(st.x + 1.9, st.y + 0.4, st.z + 2.6), new V3(st.x - 0.3, st.y + 3.2, st.z), upright ? 50 : 56); c.white = Math.exp(-t * 4.5); c.shake = 0.9 * Math.exp(-t * 3); }
            case F1, F2, F3 -> { orbit(c, 40, 180, 20, new V3(CX, 10, CZ), 60); c.black = 1; }
            default -> orbit(c, 58, 180 + 40 * Math.sin(b * 0.2), 26, new V3(CX, 6, CZ), 66);
        }
        if (k == A4 && b >= shotEye(p)) c.black = 1;
    }
    private UltraScript() { }
}
