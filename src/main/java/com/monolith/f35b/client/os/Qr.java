package com.monolith.f35b.client.os;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** The square of dots a telephone reads with its camera: bytes, middle correction, up to 213 letters. After ISO/IEC 18004. */
final class Qr {
    /** For sizes 1 to 10: how many correction words a block has, and how many blocks there are. */
    private static final int[] FIX = {10, 16, 26, 18, 24, 16, 18, 22, 22, 26}, BLOCKS = {1, 1, 1, 2, 2, 4, 4, 4, 5, 5};
    private static final int[][] AT = {{}, {6, 18}, {6, 22}, {6, 26}, {6, 30}, {6, 34}, {6, 22, 38}, {6, 24, 42}, {6, 26, 46}, {6, 28, 50}};
    final int n; final boolean[][] on; private final boolean[][] kept;

    static Qr of(String s) { byte[] b = s.getBytes(StandardCharsets.UTF_8); for (int v = 1; v <= 10; v++) if (room(v) * 8 >= 4 + (v < 10 ? 8 : 16) + b.length * 8) return new Qr(v, b); return null; }
    private static int raw(int v) { int r = (16 * v + 128) * v + 64; if (v >= 2) { int a = v / 7 + 2; r -= (25 * a - 10) * a - 55; if (v >= 7) r -= 36; } return r / 8; }
    private static int room(int v) { return raw(v) - FIX[v - 1] * BLOCKS[v - 1]; }

    private Qr(int v, byte[] b) {
        n = 17 + 4 * v; on = new boolean[n][n]; kept = new boolean[n][n];
        // what never changes
        for (int i = 0; i < n; i++) { put(6, i, i % 2 == 0); put(i, 6, i % 2 == 0); } for (int[] c : new int[][]{{3, 3}, {n - 4, 3}, {3, n - 4}}) for (int y = -4; y <= 4; y++) for (int x = -4; x <= 4; x++) { int d = Math.max(Math.abs(x), Math.abs(y)), a = c[0] + x, e = c[1] + y; if (a >= 0 && e >= 0 && a < n && e < n) put(a, e, d != 2 && d != 4); }
        int[] q = AT[v - 1]; for (int i = 0; i < q.length; i++) for (int j = 0; j < q.length; j++) { if (i == 0 && j == 0 || i == 0 && j == q.length - 1 || i == q.length - 1 && j == 0) continue; for (int y = -2; y <= 2; y++) for (int x = -2; x <= 2; x++) put(q[i] + x, q[j] + y, Math.max(Math.abs(x), Math.abs(y)) != 1); }
        form(0); if (v >= 7) { int r = v; for (int i = 0; i < 12; i++) r = r << 1 ^ (r >>> 11) * 0x1F25; int w = v << 12 | r; for (int i = 0; i < 18; i++) { boolean k = (w >>> i & 1) != 0; int a = n - 11 + i % 3, c = i / 3; put(a, c, k); put(c, a, k); } }
        // the words, then the correction
        int all = room(v), at = 0; byte[] d = new byte[all]; int[] bit = {0}; add(d, bit, 4, 4); add(d, bit, b.length, v < 10 ? 8 : 16); for (byte x : b) add(d, bit, x & 255, 8); bit[0] = Math.min(all * 8, bit[0] + 4); bit[0] = (bit[0] + 7) / 8 * 8; for (int i = bit[0] / 8, k = 0; i < all; i++, k++) d[i] = (byte) (k % 2 == 0 ? 0xEC : 0x11);
        int blocks = BLOCKS[v - 1], fix = FIX[v - 1], sum = raw(v), few = blocks - sum % blocks, len = sum / blocks; byte[][] w = new byte[blocks][]; byte[] div = divisor(fix); for (int i = 0; i < blocks; i++) { int m = len - fix + (i < few ? 0 : 1); byte[] k = Arrays.copyOfRange(d, at, at + m); at += m; w[i] = Arrays.copyOf(k, len + 1); System.arraycopy(rest(k, div), 0, w[i], len + 1 - fix, fix); }
        byte[] o = new byte[sum]; int z = 0; for (int i = 0; i < len + 1; i++) for (int j = 0; j < blocks; j++) if (i != len - fix || j >= few) o[z++] = w[j][i];
        z = 0; for (int r = n - 1; r >= 1; r -= 2) { if (r == 6) r = 5; for (int k = 0; k < n; k++) for (int j = 0; j < 2; j++) { int x = r - j; boolean up = (r + 1 & 2) == 0; int y = up ? n - 1 - k : k; if (!kept[y][x] && z < sum * 8) { on[y][x] = (o[z >>> 3] >>> 7 - (z & 7) & 1) != 0; z++; } } }
        // the mask that leaves the calmest picture
        int best = 0; long low = Long.MAX_VALUE; for (int m = 0; m < 8; m++) { mask(m); form(m); long p = pain(); if (p < low) { low = p; best = m; } mask(m); } mask(best); form(best);
    }
    private static void add(byte[] d, int[] at, int v, int bits) { for (int i = bits - 1; i >= 0; i--, at[0]++) if ((v >>> i & 1) != 0) d[at[0] >>> 3] |= (byte) (1 << 7 - (at[0] & 7)); }
    private void put(int x, int y, boolean v) { on[y][x] = v; kept[y][x] = true; }
    private void form(int mask) { int d = mask, r = d; for (int i = 0; i < 10; i++) r = r << 1 ^ (r >>> 9) * 0x537; int w = (d << 10 | r) ^ 0x5412; for (int i = 0; i <= 5; i++) put(8, i, bit(w, i)); put(8, 7, bit(w, 6)); put(8, 8, bit(w, 7)); put(7, 8, bit(w, 8)); for (int i = 9; i < 15; i++) put(14 - i, 8, bit(w, i)); for (int i = 0; i < 8; i++) put(n - 1 - i, 8, bit(w, i)); for (int i = 8; i < 15; i++) put(8, n - 15 + i, bit(w, i)); put(8, n - 8, true); }
    private static boolean bit(int w, int i) { return (w >>> i & 1) != 0; }
    private void mask(int m) { for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { boolean k = switch (m) { case 0 -> (x + y) % 2 == 0; case 1 -> y % 2 == 0; case 2 -> x % 3 == 0; case 3 -> (x + y) % 3 == 0; case 4 -> (x / 3 + y / 2) % 2 == 0; case 5 -> x * y % 2 + x * y % 3 == 0; case 6 -> (x * y % 2 + x * y % 3) % 2 == 0; default -> ((x + y) % 2 + x * y % 3) % 2 == 0; }; on[y][x] ^= k & !kept[y][x]; } }
    private long pain() {
        long p = 0; int dark = 0; for (int t = 0; t < 2; t++) for (int y = 0; y < n; y++) { int run = 0; boolean was = false; int row = 0; for (int x = 0; x < n; x++) { boolean c = t == 0 ? on[y][x] : on[x][y]; if (x > 0 && c == was) { run++; if (run == 5) p += 3; else if (run > 5) p++; } else run = 1; was = c; row = (row << 1 | (c ? 1 : 0)) & 0x7FF; if (x >= 10 && (row == 0x05D || row == 0x5D0)) p += 40; if (t == 0 && c) dark++; } }
        for (int y = 0; y + 1 < n; y++) for (int x = 0; x + 1 < n; x++) if (on[y][x] == on[y][x + 1] && on[y][x] == on[y + 1][x] && on[y][x] == on[y + 1][x + 1]) p += 3; return p + 10L * (Math.abs(dark * 20 - n * n * 10) / (n * n));
    }
    // sums in the field of 256
    private static int mul(int a, int b) { int z = 0; for (int i = 7; i >= 0; i--) { z = z << 1 ^ (z >>> 7) * 0x11D; z ^= (b >>> i & 1) * a; } return z; }
    private static byte[] divisor(int k) { byte[] r = new byte[k]; r[k - 1] = 1; int root = 1; for (int i = 0; i < k; i++) { for (int j = 0; j < k; j++) { r[j] = (byte) mul(r[j] & 255, root); if (j + 1 < k) r[j] ^= r[j + 1]; } root = mul(root, 2); } return r; }
    private static byte[] rest(byte[] d, byte[] div) { byte[] r = new byte[div.length]; for (byte b : d) { int f = (b ^ r[0]) & 255; System.arraycopy(r, 1, r, 0, r.length - 1); r[r.length - 1] = 0; for (int i = 0; i < r.length; i++) r[i] ^= (byte) mul(div[i] & 255, f); } return r; }
}
