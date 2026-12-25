package com.monolith.f35b.os;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * Translates between Russian and English on the spot, without the internet: a small neural network reads one line and writes another.
 * The networks and their word lists are the open ones of Mozilla's Firefox Translations (Mozilla Public License 2.0), read here as they are; this class is all that is needed to run them.
 * Six layers read, two or four write; the weights stay in bytes and are spread out as they are used, so a network takes as much memory as its file.
 */
public final class Tongue {
    private static final int HEADS = 8, LONGEST = 160;

    // ------------------------------------------------------------------ what a network consists of
    /** A table of bytes: rows for what comes in, columns for what goes out. */
    private static final class Table { final int in, out; final byte[] w; final float k; Table(int in, int out, byte[] w, float k) { this.in = in; this.out = out; this.w = w; this.k = k; } }
    private static final class Self { Table q, k, v, o; float[] bq, bk, bv, bo, scale, bias; }
    private static final class Step { Table a, b; float[] ba, bb, scale, bias; }
    private static final class Read { Self self; Step step; }
    private static final class Write { Table w, f; float[] bf, scale, bias; Self look; Step step; }

    private final int dim; private final Table words; private final float[] last; private final Read[] read; private final Write[] write;
    private final String[] piece; private final float[] score; private final byte[] kind; private final Map<String, Integer> of = new HashMap<>(); private int longest; private float worst = 0;

    /** From two streams packed with gzip. */
    public Tongue(InputStream network, InputStream list) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(all(network)).order(ByteOrder.LITTLE_ENDIAN); if (b.getLong() != 1) throw new IOException("another version"); int n = (int) b.getLong(); long[][] h = new long[n][4]; for (long[] q : h) for (int i = 0; i < 4; i++) q[i] = b.getLong();
        String[] name = new String[n]; for (int i = 0; i < n; i++) { byte[] s = new byte[(int) h[i][0]]; b.get(s); name[i] = new String(s, 0, s.length - 1, StandardCharsets.UTF_8); } int[][] shape = new int[n][]; for (int i = 0; i < n; i++) { shape[i] = new int[(int) h[i][2]]; for (int j = 0; j < shape[i].length; j++) shape[i][j] = b.getInt(); } long skip = b.getLong(); b.position((int) (b.position() + skip));
        Map<String, Table> t = new HashMap<>(); Map<String, float[]> f = new HashMap<>();
        for (int i = 0; i < n; i++) {
            int at = b.position(), size = 1; for (int s : shape[i]) size *= s;
            if (h[i][1] == 0x4101 && size > 1) { int in = shape[i][0], out = shape[i][1]; byte[] w = new byte[size]; b.get(at, w); float k = 1 / b.getFloat(at + size); if (!name[i].equals("Wemb")) { byte[] x = new byte[size]; for (int a = 0; a < in; a++) for (int c = 0; c < out; c++) x[a * out + c] = w[c * in + a]; w = x; } t.put(name[i], new Table(in, out, w, k)); }          // all but the words lie on their side in the file
            else if (h[i][1] == 0x404) { float[] v = new float[size]; for (int j = 0; j < size; j++) v[j] = b.getFloat(at + j * 4); f.put(name[i], v); }
            b.position((int) (at + h[i][3]));
        }
        words = t.get("Wemb"); dim = words.out; last = f.get("decoder_ff_logit_out_b"); int r = 0, w = 0; while (t.containsKey("encoder_l" + (r + 1) + "_self_Wq")) r++; while (t.containsKey("decoder_l" + (w + 1) + "_rnn_W")) w++; read = new Read[r]; write = new Write[w];
        for (int i = 0; i < r; i++) { String p = "encoder_l" + (i + 1); read[i] = new Read(); read[i].self = self(t, f, p + "_self"); read[i].step = step(t, f, p + "_ffn"); }
        for (int i = 0; i < w; i++) { String p = "decoder_l" + (i + 1); Write q = write[i] = new Write(); q.w = t.get(p + "_rnn_W"); q.f = t.get(p + "_rnn_Wf"); q.bf = f.get(p + "_rnn_bf"); q.scale = f.get(p + "_rnn_ffn_ln_scale"); q.bias = f.get(p + "_rnn_ffn_ln_bias"); q.look = self(t, f, p + "_context"); q.step = step(t, f, p + "_ffn"); }
        // the word list: pieces with a score and a kind
        byte[] l = all(list); List<String> ps = new ArrayList<>(); List<Float> ss = new ArrayList<>(); List<Byte> ks = new ArrayList<>(); int[] o = {0};
        while (o[0] < l.length) {
            long tag = var(l, o); int wire = (int) (tag & 7);
            if (wire == 2) { int len = (int) var(l, o), end = o[0] + len; if (tag >> 3 == 1) { String s = ""; float c = 0; byte k = 1; while (o[0] < end) { long q = var(l, o); if (q >> 3 == 1) { int m = (int) var(l, o); s = new String(l, o[0], m, StandardCharsets.UTF_8); o[0] += m; } else if (q >> 3 == 2) { c = Float.intBitsToFloat(l[o[0]] & 255 | (l[o[0] + 1] & 255) << 8 | (l[o[0] + 2] & 255) << 16 | l[o[0] + 3] << 24); o[0] += 4; } else k = (byte) var(l, o); } ps.add(s); ss.add(c); ks.add(k); } o[0] = end; }
            else if (wire == 0) var(l, o); else o[0] += wire == 5 ? 4 : 8;
        }
        piece = ps.toArray(new String[0]); score = new float[piece.length]; kind = new byte[piece.length]; for (int i = 0; i < piece.length; i++) { score[i] = ss.get(i); kind[i] = ks.get(i); if (kind[i] == 1) { worst = Math.min(worst, score[i]); longest = Math.max(longest, piece[i].length()); of.putIfAbsent(piece[i], i); } }
    }
    private static Self self(Map<String, Table> t, Map<String, float[]> f, String p) { Self s = new Self(); s.q = t.get(p + "_Wq"); s.k = t.get(p + "_Wk"); s.v = t.get(p + "_Wv"); s.o = t.get(p + "_Wo"); s.bq = f.get(p + "_bq"); s.bk = f.get(p + "_bk"); s.bv = f.get(p + "_bv"); s.bo = f.get(p + "_bo"); s.scale = f.get(p + "_Wo_ln_scale"); s.bias = f.get(p + "_Wo_ln_bias"); return s; }
    private static Step step(Map<String, Table> t, Map<String, float[]> f, String p) { Step s = new Step(); s.a = t.get(p + "_W1"); s.b = t.get(p + "_W2"); s.ba = f.get(p + "_b1"); s.bb = f.get(p + "_b2"); s.scale = f.get(p + "_ffn_ln_scale"); s.bias = f.get(p + "_ffn_ln_bias"); return s; }
    private static byte[] all(InputStream in) throws IOException { try (InputStream z = new GZIPInputStream(in, 1 << 16)) { ByteArrayOutputStream o = new ByteArrayOutputStream(1 << 20); z.transferTo(o); return o.toByteArray(); } }
    private static long var(byte[] b, int[] o) { long r = 0; for (int s = 0; ; s += 7) { byte c = b[o[0]++]; r |= (long) (c & 127) << s; if (c >= 0) return r; } }

    // ------------------------------------------------------------------ sums
    /** y = x times the table, plus a constant. */
    private static void mul(float[] x, int xo, Table t, float[] add, float[] y, int yo) {
        int out = t.out; float[] s = new float[out]; byte[] w = t.w;
        for (int i = 0; i < t.in; i++) { float a = x[xo + i] * t.k; if (a == 0) continue; int o = i * out; for (int j = 0; j < out; j++) s[j] += a * w[o + j]; }
        if (add != null) for (int j = 0; j < out; j++) s[j] += add[j]; System.arraycopy(s, 0, y, yo, out);
    }
    /** x + y, brought back to an even size. */
    private static void even(float[] x, int o, float[] y, int yo, int n, float[] scale, float[] bias) { float m = 0; for (int i = 0; i < n; i++) { x[o + i] += y[yo + i]; m += x[o + i]; } m /= n; float v = 0; for (int i = 0; i < n; i++) { float d = x[o + i] - m; v += d * d; } float k = 1 / (float) Math.sqrt(v / n + 1e-6f); for (int i = 0; i < n; i++) x[o + i] = (x[o + i] - m) * k * scale[i] + bias[i]; }
    private void place(float[] x, int o, int at) { int h = dim / 2; double k = -Math.log(10000) / (h - 1); for (int i = 0; i < h; i++) { double v = at * Math.exp(i * k); x[o + i] += (float) Math.sin(v); x[o + h + i] += (float) Math.cos(v); } }
    private void word(int id, float[] x, int o) { float k = words.k * (float) Math.sqrt(dim); int a = id * dim; for (int i = 0; i < dim; i++) x[o + i] = words.w[a + i] * k; }
    /** Every row of q looks at all the rows of k and takes what it needs from v. */
    private void look(Self s, float[] q, int rows, float[] k, float[] v, int many, float[] y) {
        int h = dim / HEADS; float root = 1 / (float) Math.sqrt(h); float[] a = new float[many], z = new float[dim], p = new float[dim];
        for (int r = 0; r < rows; r++) {
            mul(q, r * dim, s.q, s.bq, p, 0); Arrays.fill(z, 0);
            for (int e = 0; e < HEADS; e++) {
                int o = e * h; float top = -1e30f; for (int m = 0; m < many; m++) { float d = 0; int b = m * dim + o; for (int i = 0; i < h; i++) d += p[o + i] * k[b + i]; a[m] = d * root; top = Math.max(top, a[m]); }
                float sum = 0; for (int m = 0; m < many; m++) { a[m] = (float) Math.exp(a[m] - top); sum += a[m]; } for (int m = 0; m < many; m++) { float c = a[m] / sum; int b = m * dim + o; for (int i = 0; i < h; i++) z[o + i] += c * v[b + i]; }
            }
            mul(z, 0, s.o, s.bo, y, r * dim);
        }
    }
    private void step(Step s, float[] x, int rows) { float[] m = new float[s.a.out], y = new float[dim]; for (int r = 0; r < rows; r++) { mul(x, r * dim, s.a, s.ba, m, 0); for (int i = 0; i < m.length; i++) if (m[i] < 0) m[i] = 0; mul(m, 0, s.b, s.bb, y, 0); even(x, r * dim, y, 0, dim, s.scale, s.bias); } }

    // ------------------------------------------------------------------ from a line to numbers and back
    /** The likeliest way to cut a line into known pieces. */
    private int[] cut(String text) {
        String t = "▁" + String.join("▁", Normalizer.normalize(text, Normalizer.Form.NFKC).strip().split("\\s+")); int n = t.length(); float[] best = new float[n + 1]; Arrays.fill(best, -1e18f); best[0] = 0; int[] from = new int[n + 1], id = new int[n + 1];
        for (int i = 0; i < n; i++) { if (best[i] < -1e17f) continue; boolean one = false; for (int l = 1; l <= Math.min(longest, n - i); l++) { Integer k = of.get(t.substring(i, i + l)); if (k == null) continue; if (l == 1) one = true; float s = best[i] + score[k]; if (s > best[i + l]) { best[i + l] = s; from[i + l] = i; id[i + l] = k; } } if (!one) { float s = best[i] + worst - 10; if (s > best[i + 1]) { best[i + 1] = s; from[i + 1] = i; id[i + 1] = 1; } } }
        List<Integer> l = new ArrayList<>(); for (int i = n; i > 0; i = from[i]) l.add(0, id[i]); while (l.size() > LONGEST) l.remove(l.size() - 1); l.add(0); return l.stream().mapToInt(Integer::intValue).toArray();
    }
    /** One line in the other language. */
    public String say(String text) {
        if (text.isBlank()) return text; int[] in = cut(text); int n = in.length; float[] x = new float[n * dim], y = new float[n * dim], k = new float[n * dim], v = new float[n * dim]; for (int i = 0; i < n; i++) { word(in[i], x, i * dim); place(x, i * dim, i); }
        for (Read r : read) { for (int i = 0; i < n; i++) { mul(x, i * dim, r.self.k, r.self.bk, k, i * dim); mul(x, i * dim, r.self.v, r.self.bv, v, i * dim); } look(r.self, x, n, k, v, n, y); for (int i = 0; i < n; i++) even(x, i * dim, y, i * dim, dim, r.self.scale, r.self.bias); step(r.step, x, n); }
        int d = write.length; float[][] keys = new float[d][n * dim], vals = new float[d][n * dim], cell = new float[d][dim]; for (int l = 0; l < d; l++) for (int i = 0; i < n; i++) { mul(x, i * dim, write[l].look.k, write[l].look.bk, keys[l], i * dim); mul(x, i * dim, write[l].look.v, write[l].look.bv, vals[l], i * dim); }
        StringBuilder out = new StringBuilder(); float[] z = new float[dim], f = new float[dim], g = new float[dim]; int was = -1, same = 0;
        for (int t = 0; t < n * 2 + 12; t++) {
            if (was < 0) Arrays.fill(z, 0); else word(was, z, 0); place(z, 0, t);
            for (int l = 0; l < d; l++) { Write w = write[l]; mul(z, 0, w.f, w.bf, f, 0); mul(z, 0, w.w, null, g, 0); float[] c = cell[l]; for (int i = 0; i < dim; i++) { float s = 1 / (1 + (float) Math.exp(-f[i])); c[i] = s * c[i] + (1 - s) * g[i]; g[i] = Math.max(0, c[i]); } even(z, 0, g, 0, dim, w.scale, w.bias); look(w.look, z, 1, keys[l], vals[l], n, g); even(z, 0, g, 0, dim, w.look.scale, w.look.bias); step(w.step, z, 1); }
            int b = best(z); if (b == 0) break; same = b == was ? same + 1 : 0; if (same > 4) break; was = b; out.append(piece[b]);
        }
        return out.toString().replace('▁', ' ').strip();
    }
    /** The word that fits best; never the unknown one. */
    private int best(float[] z) { byte[] w = words.w; int b = 0; float top = -1e30f; float[] q = new float[dim]; for (int i = 0; i < dim; i++) q[i] = z[i] * words.k; for (int r = 0; r < words.in; r++) { if (r == 1) continue; int o = r * dim; float a0 = 0, a1 = 0, a2 = 0, a3 = 0; for (int i = 0; i < dim; i += 4) { a0 += q[i] * w[o + i]; a1 += q[i + 1] * w[o + i + 1]; a2 += q[i + 2] * w[o + i + 2]; a3 += q[i + 3] * w[o + i + 3]; } float s = a0 + a1 + a2 + a3 + last[r]; if (s > top) { top = s; b = r; } } return b; }
}
