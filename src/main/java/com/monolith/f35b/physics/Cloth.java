package com.monolith.f35b.physics;

/**
 * A cloak: hangs from the shoulders over the back and both sides, open in front. Thirteen threads run from the neck over the shoulder and down; each hangs as
 * the wind, the stride and the fall want it, and lies on whatever is in its way: the trunk, arms and legs wherever they are, the ground. Nothing is remembered
 * from picture to picture, so it costs little and cannot tangle. Sixteenths of the model: x to his left, y down, z to his back. Pure Java.
 */
public final class Cloth {
    /** Threads from the right front edge round the back to the left one; knots of a thread: neck, shoulder, and down. */
    public static final int COLS = 13, ROWS = 8;
    /** Where on the cut of the cloth a thread runs, 0..1, and a knot, 0..1. */
    public static final float[] U = new float[COLS], V = new float[ROWS];
    /** The right half of the neck and of the shoulders, from the front edge to the middle of the back; the left one mirrors it. */
    private static final double[][] NECK = {{3.3, -0.8, -2.5}, {4.2, -0.9, -1.5}, {4.4, -0.9, 0.1}, {4.2, -0.9, 1.7}, {3.3, -0.8, 2.7}, {1.7, -0.6, 3.0}, {0, -0.6, 3.1}};
    private static final double[][] EDGE = {{8.4, -0.7, -2.8}, {9.0, -0.8, -0.9}, {8.9, -0.8, 1.2}, {7.7, -0.6, 2.9}, {5.4, -0.2, 3.5}, {2.7, 0.2, 3.7}, {0, 0.4, 3.8}};
    private static final double[] OUT = {80, 86, 66, 38, 16, 6, 0};                                              // which way the cloth looks there: degrees from straight back towards his side
    static {
        double[] s = new double[COLS]; for (int c = 1; c < COLS; c++) { double[] a = edge(c - 1), b = edge(c); s[c] = s[c - 1] + Math.hypot(b[0] - a[0], b[2] - a[2]); }
        for (int c = 0; c < COLS; c++) U[c] = (float) (s[c] / s[COLS - 1]);
        for (int r = 0; r < ROWS; r++) V[r] = r == 0 ? 0 : (float) (0.22 + 0.78 * (r - 1) / (ROWS - 2));
    }
    private static double[] pick(double[][] t, int c) { int i = c <= 6 ? c : 12 - c; double[] a = t[i]; return new double[]{c <= 6 ? -a[0] : a[0], a[1], a[2]}; }      // his right is where x is negative
    private static double[] edge(int c) { return pick(EDGE, c); }

    /** Something in its way: a box on a joint, walls in the frame of the joint. */
    public static final class Box {
        private final double[] m = new double[9]; private double px, py, pz, x0, x1, y0, y1, z0, z1; private int side;
        /** @param side the wall by which the sides of the cloak leave it: -1 the one towards minus x, 1 the one towards x, 0 none but the back */
        public void set(V3 at, Quat q, double x0, double x1, double y0, double y1, double z0, double z1, int side) {
            px = at.x; py = at.y; pz = at.z; V3 a = q.rot(new V3(1, 0, 0)), b = q.rot(new V3(0, 1, 0)), c = q.rot(new V3(0, 0, 1)); m[0] = a.x; m[1] = b.x; m[2] = c.x; m[3] = a.y; m[4] = b.y; m[5] = c.y; m[6] = a.z; m[7] = b.z; m[8] = c.z;
            this.x0 = x0; this.x1 = x1; this.y0 = y0; this.y1 = y1; this.z0 = z0; this.z1 = z1; this.side = side;
        }
    }
    public final Box[] box = new Box[10];
    /** How many of them count. */
    public int boxes;

    /** Down, and where the wind blows him from the front, as the model lies now. */
    public V3 down = new V3(0, 1, 0), wind = new V3(0, 0, 1);
    /** The trunk: its joint and its turn. */
    public V3 at = V3.ZERO; public Quat turn = Quat.ID;
    /** How long below the shoulder; how far his clothes stand out: behind, at the arms, over the shoulders, in front. */
    public double length = 17, rear = 2, wide, high, front = 2;
    /** Radians it streams back and to the side; how much it is lifted by a fall, 0..1; stride 0..1; a clock in seconds, another for everybody. */
    public double lean, side, lift, pace, time;
    /** 0 he is upright, 1 he lies on his front: the cloth lies along his back, and its sides on the ground beside him. */
    public double flat;
    /** Something heavy lies on its back and presses it to him down to the belt. */
    public boolean pressed;
    /** The ground: a place on it, or null. */
    public V3 ground;
    /** What comes out: x, y, z of every knot, thread by thread within a row. */
    public final double[][] p = new double[ROWS][COLS * 3];

    public Cloth() { for (int i = 0; i < box.length; i++) box[i] = new Box(); }

    private void anchor(int row, int c, double[] a, double k) {
        double z = pressed && a[2] > 0 ? a[2] * 0.7 : a[2], n = Math.abs(a[0]) / 9; z = z > 0 ? z + Math.max(0, rear - 2) * (row == 0 ? 0.55 : 1) * Math.min(1, z / 3) : z - Math.max(0, front - 2) * 0.35 * k;
        V3 v = turn.rot(new V3(a[0] + Math.signum(a[0]) * wide * n * (row == 0 ? 0.3 : 1), a[1] - high, z)).add(at); p[row][c * 3] = v.x; p[row][c * 3 + 1] = v.y; p[row][c * 3 + 2] = v.z;
    }

    public void hang() {
        V3 left = turn.rot(new V3(1, 0, 0)), back = turn.rot(new V3(0, 0, 1)), spine = turn.rot(new V3(0, 1, 0)); double seg = length / (ROWS - 2);
        for (int c = 0; c < COLS; c++) { anchor(0, c, pick(NECK, c), 1); anchor(1, c, edge(c), 1); }
        for (int r = 2; r < ROWS; r++) {
            double k = (r - 1) / (double) (ROWS - 2);
            for (int c = 0; c < COLS; c++) {
                int i = c <= 6 ? c : 12 - c, sign = c <= 6 ? -1 : 1; double o = Math.toRadians(OUT[i]), away = i < 3 ? 0.62 + 0.12 * i : 1;      // the sides stream less, they keep to his arms
                V3 out = left.mul(sign * Math.sin(o)).add(back.mul(Math.cos(o)));
                double held = pressed && i >= 3 && r < 6 ? 0 : 1;
                double w = Math.sin(time * (2.1 + 5.5 * pace) - k * 3.4 + c * 0.75) * (0.035 + 0.13 * pace + 0.10 * lift) * k + Math.sin(time * 1.3 + c * 1.9) * 0.02;
                double a = held * (lean * away * (0.72 + 0.28 * k) + lift * 1.05), flare = held * (0.10 + 0.05 * k + w + 0.55 * lift * (i < 3 ? 1 : 0.4)) - (i == 0 ? 0.05 : 0);
                V3 d = down.mul(Math.cos(a)).add(wind.mul(Math.sin(a))).add(out.mul(flare)).add(left.mul(Math.sin(side) * held)).norm();
                if (flat > 0) {                                                                                  // down his back; what hung at his arms spreads on the ground
                    double away2 = i < 4 ? new double[]{0.62, 0.50, 0.36, 0.16}[i] : 0; V3 l = spine.add(left.mul(sign * away2 * (1 - 0.45 * k))).add(down.mul(i < 4 ? 0.75 : 0.18)).add(back.mul(w * 0.5)).norm(); d = d.mul(1 - flat).add(l.mul(flat)).norm();
                }
                double x = p[r - 1][c * 3], y = p[r - 1][c * 3 + 1], z = p[r - 1][c * 3 + 2]; put(r, c, x + d.x * seg, y + d.y * seg, z + d.z * seg);
                clear(r, c, back); again(r, c, seg);
            }
            // neighbours pull at each other, and nothing may be inside of anything after that
            double[] q = p[r].clone();
            for (int c = 1; c < COLS - 1; c++) for (int e = 0; e < 3; e++) p[r][c * 3 + e] = q[c * 3 + e] * 0.56 + (q[c * 3 - 3 + e] + q[c * 3 + 3 + e]) * 0.22;
            for (int c = 0; c < COLS; c++) clear(r, c, back);
        }
    }
    private void put(int r, int c, double x, double y, double z) { p[r][c * 3] = x; p[r][c * 3 + 1] = y; p[r][c * 3 + 2] = z; }
    /** The thread is as long as it is. */
    private void again(int r, int c, double seg) {
        double x = p[r - 1][c * 3], y = p[r - 1][c * 3 + 1], z = p[r - 1][c * 3 + 2], dx = p[r][c * 3] - x, dy = p[r][c * 3 + 1] - y, dz = p[r][c * 3 + 2] - z, l = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (l > 1e-6) put(r, c, x + dx / l * seg, y + dy / l * seg, z + dz / l * seg);
    }
    /** Out of every box: what hangs at his arms leaves to the side, what hangs behind him to the back; and up from the ground. */
    private void clear(int r, int c, V3 back) {
        double x = p[r][c * 3], y = p[r][c * 3 + 1], z = p[r][c * 3 + 2];
        for (int n = 0; n < boxes; n++) {
            Box b = box[n]; double[] m = b.m; double dx = x - b.px, dy = y - b.py, dz = z - b.pz, ly = m[1] * dx + m[4] * dy + m[7] * dz; if (ly < b.y0 || ly > b.y1) continue;
            double lx = m[0] * dx + m[3] * dy + m[6] * dz; if (lx < b.x0 || lx > b.x1) continue; double lz = m[2] * dx + m[5] * dy + m[8] * dz; if (lz < b.z0 || lz > b.z1) continue;
            double byBack = b.z1 - lz, bySide = b.side < 0 ? lx - b.x0 : b.x1 - lx;
            if (b.side == 0 || c > 2 && c < COLS - 3) { x += m[2] * byBack; y += m[5] * byBack; z += m[8] * byBack; } else { double s = bySide * b.side; x += m[0] * s; y += m[3] * s; z += m[6] * s; }
        }
        if (ground != null) { double deep = (x - ground.x) * down.x + (y - ground.y) * down.y + (z - ground.z) * down.z + 0.35; if (deep > 0) { x -= down.x * deep; y -= down.y * deep; z -= down.z * deep; } }
        put(r, c, x, y, z);
    }
}
