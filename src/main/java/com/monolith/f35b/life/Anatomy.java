package com.monolith.f35b.life;

/**
 * Which part of a man a thing goes into. The way it came is followed through the boxes his body is made of, as he stands, crouches or lies, and the first of them it
 * meets has the wound. Knows nothing of the game, like {@link Body}. His own space: x to his left, y up, z before him, in blocks, from the place where he stands.
 */
public final class Anatomy {
    private Anatomy() { }
    private static final double PX = 0.9375 / 16, TALL = 1.8;
    /** From and to, for each zone of {@link Body}: a man who stands. */
    private static final double[][] PART = {box(-4, 24, -4, 4, 32, 4), box(-4, 12, -2, 4, 24, 2), box(4, 12, -2, 8, 24, 2), box(-8, 12, -2, -4, 24, 2), box(0, 0, -2, 4, 12, 2), box(-4, 0, -2, 0, 12, 2)};
    /** How much of him each of them is. */
    private static final double[] SIZE = {.08, .30, .12, .12, .19, .19};
    private static double[] box(double a, double b, double c, double d, double e, double f) { return new double[]{a * PX, b * PX, c * PX, d * PX, e * PX, f * PX}; }
    private static double off(double[] b, double x, double y, double z) { double dx = Math.max(Math.max(b[0] - x, x - b[3]), 0), dy = Math.max(Math.max(b[1] - y, y - b[4]), 0), dz = Math.max(Math.max(b[2] - z, z - b[5]), 0); return Math.sqrt(dx * dx + dy * dy + dz * dz); }

    /** The middle of a part of him, in the world's directions from his feet: where its blood runs from. */
    public static double[] middle(int zone, double yaw, double height) {
        double[] b = PART[zone]; double x = (b[0] + b[3]) / 2, y = (b[1] + b[4]) / 2, z = (b[2] + b[5]) / 2; if (height < 1) { double along = y - 12 * PX; y = .16; z = along; } else y *= Math.min(1, height / TALL);
        return new double[]{x * Math.cos(yaw) - z * Math.sin(yaw), y, x * Math.sin(yaw) + z * Math.cos(yaw)};
    }

    /**
     * @param o where it came from, seen from his feet, in the world's directions; d: the way it flew
     * @param yaw the way his body looks, in radians; height: of the box the game gives him: 1.8 standing, 1.5 crouching, 0.6 lying
     */
    public static int struck(double ox, double oy, double oz, double dx, double dy, double dz, double yaw, double height) {
        double n = Math.sqrt(dx * dx + dy * dy + dz * dz); if (n < 1e-9) return Body.CHEST; dx /= n; dy /= n; dz /= n; double c = Math.cos(yaw), s = Math.sin(yaw);
        double x = ox * c + oz * s, z = -ox * s + oz * c, u = dx * c + dz * s, w = -dx * s + dz * c; boolean flat = height < 1; double k = flat ? 1 : TALL / height, mid = flat ? .25 : height / 2;
        double near = -(x * u + (oy - mid) * dy + z * w), from = Math.max(0, near - 1.9), to = Math.max(from, near + 1.9), best = 1e9; int at = Body.CHEST;
        for (double t = from; t <= to + 1e-9; t += .02) {
            double px = x + u * t, py = oy + dy * t, pz = z + w * t;
            if (flat) {                     // the game's box round a man who lies is a cube at his hips: what comes in at its near end is meant for the whole length of him
                if (py > .62 || py < -.1 || Math.abs(px) > .4 || Math.abs(pz) > .4) continue; double along = pz / .34; return along > .5 ? Body.HEAD : along < -.2 ? px > 0 ? Body.LEG_L : Body.LEG_R : Math.abs(px) > .22 ? px > 0 ? Body.ARM_L : Body.ARM_R : Body.CHEST;
            }
            for (int i = 0; i < PART.length; i++) { double q = off(PART[i], px, py * k, pz); if (q <= 0) return i; if (q < best) { best = q; at = i; } }
        }
        return at;
    }

    /** A blast tears at what is nearest to it and turned towards it. {@code luck} is a number 0..1 that the game rolls. */
    public static int torn(double ox, double oy, double oz, double yaw, double height, double luck) {
        double[] w = new double[PART.length]; double all = 0;
        for (int i = 0; i < w.length; i++) { double[] m = middle(i, yaw, height); double a = ox - m[0], b = oy - m[1], c = oz - m[2]; w[i] = SIZE[i] / Math.pow(.3 + a * a + b * b + c * c, 1.5); all += w[i]; }
        double r = luck * all; for (int i = 0; i < w.length; i++) { r -= w[i]; if (r < 0) return i; } return Body.CHEST;
    }
}
