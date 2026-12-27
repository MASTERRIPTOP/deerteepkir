package com.monolith.world.core;

/** Repeatable randomness: the same place always gives the same number, and the land comes round again after the size of the world. */
public final class Nz {
    private Nz() { }
    public static int hash(int x, int z, int s) {
        int h = x * 0x27d4eb2d ^ z * 0x165667b1 ^ s * 0x9e3779b1; h ^= h >>> 15; h *= 0x85ebca6b; h ^= h >>> 13; h *= 0xc2b2ae35; return h ^ h >>> 16;
    }
    public static int hash(int x, int y, int z, int s) { return hash(x * 31 + y * 7919, z, s); }
    /** 0..1 */
    public static float rnd(int x, int z, int s) { return (hash(x, z, s) >>> 8) / (float) (1 << 24); }
    public static float rnd(int x, int y, int z, int s) { return (hash(x, y, z, s) >>> 8) / (float) (1 << 24); }

    private static final double[] GX = new double[16], GZ = new double[16];
    static { for (int i = 0; i < 16; i++) { double a = (i + 0.5) * Math.PI / 8; GX[i] = StrictMath.cos(a); GZ[i] = StrictMath.sin(a); } }

    /** Smooth noise of -1..1 on a lattice that repeats after {@code period} cells. */
    public static double grad(double x, double z, int period, int seed) {
        int i = (int) Math.floor(x), j = (int) Math.floor(z); double u = x - i, v = z - j;
        int i0 = Math.floorMod(i, period), j0 = Math.floorMod(j, period), i1 = i0 + 1 == period ? 0 : i0 + 1, j1 = j0 + 1 == period ? 0 : j0 + 1;
        int a = hash(i0, j0, seed) & 15, b = hash(i1, j0, seed) & 15, c = hash(i0, j1, seed) & 15, d = hash(i1, j1, seed) & 15;
        double fa = GX[a] * u + GZ[a] * v, fb = GX[b] * (u - 1) + GZ[b] * v, fc = GX[c] * u + GZ[c] * (v - 1), fd = GX[d] * (u - 1) + GZ[d] * (v - 1);
        double su = u * u * u * (u * (u * 6 - 15) + 10), sv = v * v * v * (v * (v * 6 - 15) + 10);
        double r = fa + (fb - fa) * su + (fc - fa) * sv + (fa - fb - fc + fd) * su * sv;
        return r * 1.5;
    }
    /**
     * Several layers of it. @param cell blocks to one lattice cell of the coarsest layer: a power of two, so that the world's size divides by it.
     */
    public static double fbm(double x, double z, int cell, int octaves, int seed) {
        double sum = 0, amp = 1, norm = 0;
        for (int o = 0; o < octaves && cell >= 2; o++, cell >>= 1) { sum += amp * grad(x / cell, z / cell, Geo.SIZE / cell, seed + o * 131); norm += amp; amp *= 0.5; }
        return sum / norm;
    }
    /** Sharp crests: 0..1. */
    public static double ridged(double x, double z, int cell, int octaves, int seed) {
        double sum = 0, amp = 1, norm = 0;
        for (int o = 0; o < octaves && cell >= 2; o++, cell >>= 1) { double n = 1 - Math.abs(grad(x / cell, z / cell, Geo.SIZE / cell, seed + o * 177)); sum += amp * n * n; norm += amp; amp *= 0.5; }
        return sum / norm;
    }
    public static double smooth(double a, double b, double x) { double t = (x - a) / (b - a); t = t < 0 ? 0 : t > 1 ? 1 : t; return t * t * (3 - 2 * t); }
    public static double clamp(double v, double a, double b) { return v < a ? a : v > b ? b : v; }
    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
}
