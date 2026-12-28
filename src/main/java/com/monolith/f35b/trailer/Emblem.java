package com.monolith.f35b.trailer;

/** The sign of MONOLITH for the film: black cloth and a red letter. It is drawn here, point by point, so that no picture has to be carried along. */
public final class Emblem {
    public static final int RED = 0xC8201C, BLACK = 0x0C0C0E, FIELD = 0x141416;
    /** The sizes the uniforms and the vehicles expect of an own flag and an own chevron, see the looks of a soldier. */
    public static final int FLAG_W = 80, FLAG_H = 48, SIZE = 64;

    /** Whether a point lies on the letter that fills the square from 0 to 1 both ways, y downwards: two posts, and two strokes that meet above the foot. */
    public static boolean letter(double x, double y, double thick) {
        if (x < 0 || x > 1 || y < 0 || y > 1) return false;
        if (x < thick || x > 1 - thick) return true;
        double deep = 0.7, w = thick * 0.6, at = Math.min(0.5, thick * 0.5 + (0.5 - thick * 0.5) * (y / (deep - w * 0.9)));
        return y <= deep && (Math.abs(x - at) < w || Math.abs(1 - x - at) < w);
    }
    private static byte[] pack(int[] rgb) {
        byte[] b = new byte[rgb.length * 2];
        for (int i = 0; i < rgb.length; i++) { int c = rgb[i], v = Math.min(31, ((c >> 16 & 255) * 31 + 127) / 255) << 11 | Math.min(63, ((c >> 8 & 255) * 63 + 127) / 255) << 5 | Math.min(31, ((c & 255) * 31 + 127) / 255); b[i * 2] = (byte) (v >> 8); b[i * 2 + 1] = (byte) v; }
        return b;
    }
    /** The figures 0 to 9, five points wide and seven high, a row to a number, the left point in the highest bit. */
    private static final int[][] FIGURES = {{14, 17, 19, 21, 25, 17, 14}, {4, 12, 4, 4, 4, 4, 14}, {14, 17, 1, 2, 4, 8, 31}, {31, 2, 4, 2, 1, 17, 14}, {2, 6, 10, 18, 31, 2, 2}, {31, 16, 30, 1, 1, 17, 14}, {6, 8, 16, 30, 17, 17, 14}, {31, 1, 2, 4, 8, 8, 8}, {14, 17, 17, 14, 17, 17, 14}, {14, 17, 17, 15, 1, 2, 12}};
    public static final int WHITE = 0xECECE8;
    private static final byte[][] NUMBERED = new byte[100][];
    /** The flag of a vehicle of the column: the letter, and beside it the number it has in the column, so that its side says which one it is. */
    public static synchronized byte[] flag(int number) {
        if (number < 0 || number > 99) return flag();
        if (NUMBERED[number] != null) return NUMBERED[number];
        int w = FLAG_W, h = FLAG_H; int[] p = new int[w * h]; java.util.Arrays.fill(p, BLACK);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (letter((x + 0.5 - 7) / 27.0, (y + 0.5 - 11) / 26.0, 0.21)) p[y * w + x] = RED;
        for (int d = 0; d < 2; d++) { int[] f = FIGURES[d == 0 ? number / 10 : number % 10]; for (int j = 0; j < 7; j++) for (int i = 0; i < 5; i++) if ((f[j] >> (4 - i) & 1) != 0) for (int b = 0; b < 3; b++) for (int a = 0; a < 3; a++) p[(13 + j * 3 + b) * w + 41 + d * 18 + i * 3 + a] = WHITE; }
        return NUMBERED[number] = pack(p);
    }
    private static byte[] flag, chevron;
    /** The flag: five by three, black, the letter in the middle. */
    public static synchronized byte[] flag() {
        if (flag != null) return flag;
        int w = FLAG_W, h = FLAG_H; int[] p = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) p[y * w + x] = letter((x + 0.5 - 23) / 34.0, (y + 0.5 - 9) / 30.0, 0.2) ? RED : BLACK;
        return flag = pack(p);
    }
    /** The chevron for the sleeve: a shield with a red rim on black cloth, the letter on it. */
    public static synchronized byte[] chevron() {
        if (chevron != null) return chevron;
        int n = SIZE; int[] p = new int[n * n];
        for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
            double d = shield(x + 0.5, y + 0.5);
            p[y * n + x] = d < 0 ? BLACK : d < 2.6 ? RED : letter((x + 0.5 - 19) / 26.0, (y + 0.5 - 15) / 25.0, 0.21) ? RED : FIELD;
        }
        return chevron = pack(p);
    }
    /** How deep a point lies inside the shield, in points; negative outside. Straight shoulders, then down to a tip. */
    private static double shield(double x, double y) {
        double half = y < 34 ? 24 : 24 * Math.sqrt(Math.max(0, 1 - Math.pow((y - 34) / 26.0, 1.7))), side = half - Math.abs(x - 32);
        return Math.min(side, Math.min(y - 5, 60 - y));
    }
    private Emblem() { }
}
