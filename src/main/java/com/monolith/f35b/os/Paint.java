package com.monolith.f35b.os;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.GZIPInputStream;

/** A picture a server draws without a screen, without fonts of the machine and without the drawing classes of Java: boxes, letters, and out it goes as a PNG. */
public final class Paint {
    public final int w, h; private final int[] p;
    public Paint(int w, int h, int ground) { this.w = w; this.h = h; p = new int[w * h]; java.util.Arrays.fill(p, ground & 0xFFFFFF); }
    private static int mix(int a, int b, int k) { int r = ((a >> 16 & 255) * (255 - k) + (b >> 16 & 255) * k) / 255, g = ((a >> 8 & 255) * (255 - k) + (b >> 8 & 255) * k) / 255, c = ((a & 255) * (255 - k) + (b & 255) * k) / 255; return r << 16 | g << 8 | c; }
    public void dot(int x, int y, int rgb, int alpha) { if (x >= 0 && y >= 0 && x < w && y < h) p[y * w + x] = mix(p[y * w + x], rgb, alpha); }
    public void box(int x, int y, int a, int b, int rgb, int alpha) { for (int j = Math.max(0, y); j < Math.min(h, y + b); j++) for (int i = Math.max(0, x); i < Math.min(w, x + a); i++) p[j * w + i] = alpha >= 255 ? rgb & 0xFFFFFF : mix(p[j * w + i], rgb, alpha); }
    /** Slanting stripes. */
    public void hatch(int x, int y, int a, int b, int rgb, int alpha) { for (int j = 0; j < b; j++) for (int i = 0; i < a; i++) if (Math.floorMod(x + i + y + j, 12) < 6) dot(x + i, y + j, rgb, alpha); }
    public void star(int x, int y, double r, int rgb) { for (int j = (int) -r - 1; j <= r + 1; j++) for (int i = (int) -r - 1; i <= r + 1; i++) { int in = 0; for (int s = 0; s < 9; s++) { double u = i + s % 3 / 3.0 - .33, v = j + s / 3 / 3.0 - .33, a = Math.atan2(u, -v) / (2 * Math.PI) * 5, f = Math.abs(a - Math.round(a)) * 2; if (Math.hypot(u, v) < r * (0.42 / (0.42 + f * 0.62))) in++; } if (in > 0) dot(x + i, y + j, rgb, in * 255 / 9); } }

    // ------------------------------------------------------------------ letters
    private record Glyph(int w, int h, int x, int y, int next, byte[] g) { }
    private static final Map<Integer, Map<Character, Glyph>> SETS = new HashMap<>(); private static boolean read;
    private static synchronized Map<Character, Glyph> set(int size) {
        if (!read) { read = true; try (DataInputStream in = new DataInputStream(new GZIPInputStream(Paint.class.getResourceAsStream("/data/monolith_f35b/letters.bin.gz")))) { for (int s : new int[]{SMALL, LARGE}) { in.readUnsignedByte(); int n = in.readUnsignedShort(); Map<Character, Glyph> m = new HashMap<>(); for (int i = 0; i < n; i++) { char c = (char) in.readUnsignedShort(); int a = in.readUnsignedByte(), b = in.readUnsignedByte(), x = in.readByte(), y = in.readByte(), k = in.readUnsignedByte(); byte[] g = new byte[a * b]; in.readFully(g); m.put(c, new Glyph(a, b, x, y, k, g)); } SETS.put(s, m); } } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] letters: " + e); } }
        return SETS.getOrDefault(size, Map.of());
    }
    public static final int SMALL = 20, LARGE = 30;
    private static Glyph of(Map<Character, Glyph> m, char c) { Glyph g = m.get(c); return g != null ? g : m.get('?'); }
    public static int width(String s, int size) { var m = set(size); int n = 0; for (int i = 0; i < s.length(); i++) { Glyph g = of(m, s.charAt(i)); if (g != null) n += g.next; } return n; }
    public static String cut(String s, int size, int room) { if (width(s, size) <= room) return s; while (!s.isEmpty() && width(s + "…", size) > room) s = s.substring(0, s.length() - 1); return s + "…"; }
    public int text(String s, int x, int y, int size, int rgb) { var m = set(size); for (int i = 0; i < s.length(); i++) { Glyph g = of(m, s.charAt(i)); if (g == null) continue; for (int b = 0; b < g.h; b++) for (int a = 0; a < g.w; a++) { int k = g.g[b * g.w + a] & 255; if (k > 0) dot(x + g.x + a, y + g.y + b, rgb, k); } x += g.next; } return x; }
    public void mid(String s, int x, int y, int size, int rgb) { text(s, x - width(s, size) / 2, y, size, rgb); }
    /** With a dark rim, so that it can be read on any colour. */
    public void rimmed(String s, int x, int y, int size, int rgb) { x -= width(s, size) / 2; for (int[] d : new int[][]{{-2, 0}, {2, 0}, {0, -2}, {0, 2}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) text(s, x + d[0], y + d[1], size, 0x10181A); text(s, x, y, size, rgb); }

    // ------------------------------------------------------------------ out
    public byte[] png() {
        try {
            ByteArrayOutputStream z = new ByteArrayOutputStream(w * h / 8); Deflater d = new Deflater(7); byte[] line = new byte[w * 3 + 1], was = new byte[w * 3], now = new byte[w * 3];
            try (DeflaterOutputStream o = new DeflaterOutputStream(z, d, 1 << 15)) { for (int y = 0; y < h; y++) { for (int x = 0; x < w; x++) { int c = p[y * w + x]; now[x * 3] = (byte) (c >> 16); now[x * 3 + 1] = (byte) (c >> 8); now[x * 3 + 2] = (byte) c; } line[0] = 2; for (int i = 0; i < now.length; i++) line[i + 1] = (byte) (now[i] - was[i]); o.write(line); byte[] t = was; was = now; now = t; } } finally { d.end(); }
            ByteArrayOutputStream b = new ByteArrayOutputStream(z.size() + 80); DataOutputStream o = new DataOutputStream(b); o.write(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10}); ByteArrayOutputStream head = new ByteArrayOutputStream(); DataOutputStream q = new DataOutputStream(head); q.writeInt(w); q.writeInt(h); q.write(new byte[]{8, 2, 0, 0, 0}); part(o, "IHDR", head.toByteArray()); part(o, "IDAT", z.toByteArray()); part(o, "IEND", new byte[0]); return b.toByteArray();
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    private static void part(DataOutputStream o, String n, byte[] d) throws IOException { byte[] t = n.getBytes(StandardCharsets.US_ASCII); o.writeInt(d.length); o.write(t); o.write(d); CRC32 c = new CRC32(); c.update(t); c.update(d); o.writeInt((int) c.getValue()); }
}
