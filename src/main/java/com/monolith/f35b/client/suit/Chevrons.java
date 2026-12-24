package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.suit.Look;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Own pictures on the sleeve: from a file, a link or the drawing board into 64 by 64 points, and from there onto the graphics card. */
public final class Chevrons {
    private static final int MOST = 16 << 20;

    // ------------------------------------------------------------------ on the card
    private static final class Shown { Identifier id; long used; }
    private static final Map<byte[], Long> KEY = new WeakHashMap<>();
    private static final Map<Long, Shown> SHOWN = new HashMap<>();
    private static int count;
    /** Two people with the same picture share it; one nobody has looked at for a minute makes room. */
    public static Identifier texture(byte[] p) {
        if (p == null || p.length != Look.BYTES && p.length != Look.FLAG_BYTES) return null;
        int w = p.length == Look.BYTES ? Look.SIZE : Look.FLAG_W, h0 = p.length / 2 / w;
        long now = System.currentTimeMillis();
        Shown s = SHOWN.computeIfAbsent(KEY.computeIfAbsent(p, a -> { long h = 1125899906842597L; for (byte b : a) h = 31 * h + b; return h; }), k -> new Shown());
        s.used = now;
        if (s.id == null) {
            s.id = MonolithF35B.id("chevron/" + count++);
            DynamicTexture t = new DynamicTexture(() -> "monolith chevron", w, h0, false); fill(t, unpack(p), w);
            Minecraft.getInstance().getTextureManager().register(s.id, t);
            if (SHOWN.size() > 48) for (Iterator<Shown> i = SHOWN.values().iterator(); i.hasNext(); ) { Shown o = i.next(); if (now - o.used > 60_000) { Minecraft.getInstance().getTextureManager().release(o.id); i.remove(); } }
        }
        return s.id;
    }
    static void fill(DynamicTexture t, int[] rgb, int w) { NativeImage m = t.getPixels(); for (int i = 0; i < rgb.length; i++) m.setPixel(i % w, i / w, 0xFF000000 | rgb[i]); t.upload(); }

    // ------------------------------------------------------------------ sixteen bits a point
    public static byte[] pack(int[] rgb) {
        byte[] b = new byte[rgb.length * 2];
        for (int i = 0; i < rgb.length; i++) { int c = rgb[i], v = Math.min(31, ((c >> 16 & 255) * 31 + 127) / 255) << 11 | Math.min(63, ((c >> 8 & 255) * 63 + 127) / 255) << 5 | Math.min(31, ((c & 255) * 31 + 127) / 255); b[i * 2] = (byte) (v >> 8); b[i * 2 + 1] = (byte) v; }
        return b;
    }
    public static int[] unpack(byte[] b) {
        int[] rgb = new int[b.length / 2];
        for (int i = 0; i < rgb.length; i++) { int v = (b[i * 2] & 255) << 8 | b[i * 2 + 1] & 255; rgb[i] = (v >> 11 & 31) * 255 / 31 << 16 | (v >> 5 & 63) * 255 / 63 << 8 | (v & 31) * 255 / 31; }
        return rgb;
    }

    // ------------------------------------------------------------------ pictures from outside
    /** The folder beside the game where photos can be put. */
    public static Path folder() { Path p = Minecraft.getInstance().gameDirectory.toPath().resolve("monolith_chevrons"); try { Files.createDirectories(p); } catch (IOException ignored) { } return p; }
    public static List<Path> files() {
        try (var s = Files.list(folder())) { return s.filter(p -> p.getFileName().toString().toLowerCase(java.util.Locale.ROOT).matches(".*\\.(png|jpe?g|bmp|gif)")).sorted().limit(500).toList(); } catch (IOException e) { return List.of(); }
    }
    public static int[] read(Path p, int w, int h) throws IOException { if (Files.size(p) > MOST) throw new IOException("too large"); return decode(Files.readAllBytes(p), w, h); }

    /** Fetched by the one who pasted the link; the others get the finished patch from the server and never touch the address. */
    public static int[] fetch(String link, int w, int h) throws IOException, InterruptedException {
        URI u; try { u = URI.create(link.trim()); } catch (IllegalArgumentException e) { throw new IOException("bad link"); }
        if (u.getScheme() == null || !u.getScheme().matches("(?i)https?") || u.getHost() == null) throw new IOException("bad link");
        HttpClient c = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<java.io.InputStream> r = c.send(HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(20)).header("User-Agent", "Mozilla/5.0 MonolithArsenal").header("Accept", "image/png,image/jpeg,image/*").build(), HttpResponse.BodyHandlers.ofInputStream());
        try (var in = r.body()) {
            if (r.statusCode() != 200) throw new IOException("status " + r.statusCode());
            byte[] b = in.readNBytes(MOST + 1); if (b.length > MOST) throw new IOException("too large");
            return decode(b, w, h);
        }
    }

    /** The middle of any PNG, JPEG, BMP or GIF, every point the mean of what it covers. Seen through where it is transparent: dark cloth. A flag of nearly the right shape is not cut but drawn out. */
    public static int[] decode(byte[] file, int N, int M) throws IOException {
        ByteBuffer raw = MemoryUtil.memAlloc(file.length), px = null;
        try (MemoryStack st = MemoryStack.stackPush()) {
            raw.put(file).flip();
            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), n = st.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(raw, w, h, n)) throw new IOException("no picture");
            if ((long) w.get(0) * h.get(0) > 50_000_000L) throw new IOException("too large");
            px = STBImage.stbi_load_from_memory(raw, w, h, n, 4);
            if (px == null) throw new IOException("no picture");
            int W = w.get(0), H = h.get(0), qw = (int) Math.min(W, (long) H * N / M), qh = (int) Math.min(H, (long) W * M / N); if (N != M && W > H * 1.2 && W < H * 2.2) { qw = W; qh = H; } int x0 = (W - qw) / 2, y0 = (H - qh) / 2; int[] out = new int[N * M];
            for (int j = 0; j < M; j++) for (int i = 0; i < N; i++) {
                int xa = x0 + (int) ((long) i * qw / N), xb = Math.max(xa + 1, x0 + (int) ((long) (i + 1) * qw / N)), ya = y0 + (int) ((long) j * qh / M), yb = Math.max(ya + 1, y0 + (int) ((long) (j + 1) * qh / M));
                long r = 0, g = 0, b = 0, m = 0;
                for (int y = ya; y < yb; y++) for (int x = xa; x < xb; x++) { int k = (y * W + x) * 4, a = px.get(k + 3) & 255; r += (px.get(k) & 255) * a + 0x17 * (255 - a); g += (px.get(k + 1) & 255) * a + 0x19 * (255 - a); b += (px.get(k + 2) & 255) * a + 0x1B * (255 - a); m += 255; }
                out[j * N + i] = (int) (r / m) << 16 | (int) (g / m) << 8 | (int) (b / m);
            }
            return out;
        } finally { MemoryUtil.memFree(raw); if (px != null) STBImage.stbi_image_free(px); }
    }
    /** A square by a quarter, a flag upside down. */
    static int[] turned(int[] a, int w) { int n = a.length, h = n / w; int[] b = new int[n]; for (int i = 0; i < n; i++) b[w == h ? i % w * w + w - 1 - i / w : n - 1 - i] = a[i]; return b; }
    static int[] plain(int c, int n) { int[] a = new int[n]; Arrays.fill(a, c); return a; }
    private Chevrons() { }
}
