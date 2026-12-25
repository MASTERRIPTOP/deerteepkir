package com.monolith.pack;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Turns the text of the models into something small that the game reads at once: whole numbers instead of written ones, every corner once, the quads already in the
 * order the game wants them in. Runs at the end of processResources; the sources stay readable. The other side is client/mesh/ObjMesh.
 */
public final class MeshPack {
    public static void all(File dir) throws IOException {
        File[] l = dir.listFiles((d, n) -> n.endsWith(".obj"));
        if (l == null) return;
        long[] sum = new long[2];
        Arrays.stream(l).parallel().forEach(f -> {
            try {
                byte[] was = Files.readAllBytes(f.toPath());
                if (was.length > 4 && was[0] == 'M' && was[1] == 'M' && was[2] == 'S' && was[3] == 'H') return;
                byte[] now = pack(new String(was, StandardCharsets.ISO_8859_1));
                Files.write(f.toPath(), now);
                synchronized (sum) { sum[0] += was.length; sum[1] += now.length; }
            } catch (IOException e) { throw new UncheckedIOException(f.getName(), e); }
        });
        System.out.println("[mesh] " + l.length + " models, " + (sum[0] >> 20) + " MB of text -> " + (sum[1] >> 20) + " MB");
    }

    private static final class Floats { float[] a = new float[1 << 14]; int n; void add(float v) { if (n == a.length) a = Arrays.copyOf(a, n * 2); a[n++] = v; } }
    private static final class Ints { int[] a = new int[1 << 12]; int n; void add(int v) { if (n == a.length) a = Arrays.copyOf(a, n * 2); a[n++] = v; } }

    static byte[] pack(String s) throws IOException {
        Floats V = new Floats(), T = new Floats(), N = new Floats();
        Map<String, Ints> parts = new LinkedHashMap<>(), backs = new HashMap<>();
        Ints f = null, back = null; String group = "mesh"; int shut = 0;                              // "s 1": from here on the backs of the quads are never seen
        for (int i = 0, e; i < s.length(); i = e + 1) {
            e = s.indexOf('\n', i); if (e < 0) e = s.length();
            if (e - i < 3) continue;
            char c = s.charAt(i), d = s.charAt(i + 1);
            if (c == 'v') numbers(s, i + 2, e, d == ' ' ? V : d == 't' ? T : N, d == 't' ? 2 : 3);
            else if (c == 'g') { group = s.substring(i + 2, e).trim(); f = null; shut = 0; }
            else if (c == 's') shut = s.charAt(i + 2) == '1' ? 1 : 0;
            else if (c == 'f') {
                StringTokenizer t = new StringTokenizer(s.substring(i + 2, e), " /");
                if (t.countTokens() < 12) continue;                                                    // quads only, as ever
                if (f == null) { f = parts.computeIfAbsent(group, k -> new Ints()); back = backs.computeIfAbsent(group, k -> new Ints()); }
                back.add(shut);
                for (int k = 0; k < 12; k++) f.add(Integer.parseInt(t.nextToken().trim()) - 1);
            }
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream(1 << 18); DataOutputStream o = new DataOutputStream(bytes);
        o.writeBytes("MMSH"); o.writeByte(2); o.writeShort(parts.size());
        for (var p : parts.entrySet()) write(o, p.getKey(), p.getValue(), backs.get(p.getKey()), V, T, N);
        o.flush();
        return bytes.toByteArray();
    }
    private static void numbers(String s, int i, int e, Floats to, int most) {
        for (int k = 0; k < most; k++) {
            while (i < e && s.charAt(i) <= ' ') i++;
            int a = i; while (i < e && s.charAt(i) > ' ') i++;
            to.add(Float.parseFloat(s.substring(a, i)));
        }
    }

    private static void write(DataOutputStream o, String name, Ints f, Ints back, Floats V, Floats T, Floats N) throws IOException {
        int quads = f.n / 12, corners = quads * 4;
        float[] pos = new float[corners * 3];
        for (int i = 0; i < corners; i++) for (int k = 0; k < 3; k++) pos[i * 3 + k] = V.a[f.a[i * 3] * 3 + k];
        float[] size = pieces(pos);
        Integer[] order = new Integer[quads]; for (int i = 0; i < quads; i++) order[i] = i;
        Arrays.sort(order, (a, b) -> Float.compare(size[b], size[a]));                            // stable: the game sorted them this way itself

        float[] lo = {1e9f, 1e9f, 1e9f}, hi = {-1e9f, -1e9f, -1e9f};
        for (int i = 0; i < pos.length; i++) { lo[i % 3] = Math.min(lo[i % 3], pos[i]); hi[i % 3] = Math.max(hi[i % 3], pos[i]); }
        int[] idx = new int[corners]; Map<Long, Map<Long, Integer>> seen = new HashMap<>(); int[][] c = new int[7][corners]; int n = 0;
        for (int q = 0; q < quads; q++) for (int j = 0; j < 4; j++) {
            int i = order[q] * 4 + j, t = f.a[i * 3 + 1] * 2, m = f.a[i * 3 + 2] * 3; int[] v = new int[7];
            for (int k = 0; k < 3; k++) v[k] = hi[k] > lo[k] ? Math.round((pos[i * 3 + k] - lo[k]) / (hi[k] - lo[k]) * 65535f) : 0;
            v[3] = unit(T.a[t]); v[4] = unit(1f - T.a[t + 1]);                                   // the picture hangs the other way up in the game
            float x = N.a[m], y = N.a[m + 1], z = N.a[m + 2], l = Math.abs(x) + Math.abs(y) + Math.abs(z); if (l < 1e-6f) { y = 1; l = 1; }
            float a = x / l, b = y / l; if (z < 0) { float u = (1 - Math.abs(b)) * (a >= 0 ? 1 : -1); b = (1 - Math.abs(a)) * (b >= 0 ? 1 : -1); a = u; }
            v[5] = Math.round(a * 127) & 0xFF; v[6] = Math.round(b * 127) & 0xFF;
            long k1 = (long) v[0] << 32 | (long) v[1] << 16 | v[2], k2 = (long) v[3] << 32 | (long) v[4] << 16 | v[5] << 8 | v[6];
            Map<Long, Integer> at = seen.computeIfAbsent(k1, k -> new HashMap<>(4)); Integer had = at.get(k2);
            if (had == null) { for (int k = 0; k < 7; k++) c[k][n] = v[k]; at.put(k2, had = n++); }
            idx[q * 4 + j] = had;
        }
        o.writeUTF(name); o.writeInt(quads); o.writeInt(n);
        for (int k = 0; k < 3; k++) { o.writeFloat(lo[k]); o.writeFloat(hi[k] - lo[k]); }
        // sizes of the pieces, in runs
        int runs = 0; for (int q = 0; q < quads; q++) if (q == 0 || size[order[q]] != size[order[q - 1]]) runs++;
        o.writeInt(runs);
        for (int q = 0; q < quads; ) { int r = q; while (r < quads && size[order[r]] == size[order[q]]) r++; o.writeFloat(size[order[q]]); varint(o, r - q); q = r; }
        byte[] shut = new byte[(quads + 7) / 8]; for (int q = 0; q < quads; q++) if (back.a[order[q]] == 1) shut[q >> 3] |= (byte) (1 << (q & 7));
        o.write(shut);
        for (int k = 0; k < 5; k++) { int was = 0; byte[] a = new byte[n], b = new byte[n]; for (int i = 0; i < n; i++) { int d = (short) (c[k][i] - was); was = c[k][i]; d = d << 1 ^ d >> 31; a[i] = (byte) (d >> 8); b[i] = (byte) d; } o.write(a); o.write(b); }
        for (int k = 5; k < 7; k++) { byte[] a = new byte[n]; int was = 0; for (int i = 0; i < n; i++) { a[i] = (byte) (c[k][i] - was); was = c[k][i]; } o.write(a); }
        int top = 0; for (int i = 0; i < corners; i++) { varint(o, top - idx[i]); if (idx[i] == top) top++; }        // 0: a new corner; otherwise how far back it was
    }
    private static int unit(float v) { return Math.max(0, Math.min(65535, Math.round(v * 65535f))); }
    private static void varint(DataOutputStream o, int v) throws IOException { while (v > 127) { o.writeByte(v & 127 | 128); v >>>= 7; } o.writeByte(v); }

    /** The same as in the game: bolts, handles and lamps are pieces of their own; a hull skin is one large piece. Returns for every quad the diagonal of its piece. */
    private static float[] pieces(float[] v) {
        int n = v.length / 3; int[] up = new int[n], id = new int[n]; HashMap<Long, Integer> at = new HashMap<>(n * 2);
        for (int i = 0; i < n; i++) {
            long k = (Math.round(v[i * 3] * 400f) & 0x1FFFFFL) << 42 | (Math.round(v[i * 3 + 1] * 400f) & 0x1FFFFFL) << 21 | Math.round(v[i * 3 + 2] * 400f) & 0x1FFFFFL;
            Integer had = at.putIfAbsent(k, i); id[i] = had == null ? i : had; up[i] = i;
        }
        for (int i = 0; i < n; i++) if (i % 4 != 0) { int a = root(up, id[i - i % 4]), b = root(up, id[i]); if (a != b) up[b] = a; }
        float[][] box = new float[n][];
        for (int i = 0; i < n; i++) {
            int r = root(up, id[i]); float x = v[i * 3], y = v[i * 3 + 1], z = v[i * 3 + 2]; float[] b = box[r];
            if (b == null) box[r] = new float[]{x, y, z, x, y, z};
            else { b[0] = Math.min(b[0], x); b[1] = Math.min(b[1], y); b[2] = Math.min(b[2], z); b[3] = Math.max(b[3], x); b[4] = Math.max(b[4], y); b[5] = Math.max(b[5], z); }
        }
        float[] size = new float[n / 4];
        for (int i = 0; i < size.length; i++) { float[] b = box[root(up, id[i * 4])]; float d = (float) Math.sqrt((b[3] - b[0]) * (b[3] - b[0]) + (b[4] - b[1]) * (b[4] - b[1]) + (b[5] - b[2]) * (b[5] - b[2])); size[i] = Math.round(d * 1000) / 1000f; }
        return size;
    }
    private static int root(int[] up, int a) { while (up[a] != a) { up[a] = up[up[a]]; a = up[a]; } return a; }

    public static void main(String[] a) throws IOException { all(new File(a[0])); }
}
