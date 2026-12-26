package com.monolith.f35b.client.os;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/** Pictures from files on the graphics card: read beside the game, shown when they are there, dropped when nobody has looked for a while. */
public final class Pics {
    public static final class Pic { public Identifier id; public int w, h; public boolean bad; long used; }
    private static final Map<String, Pic> SHOWN = new HashMap<>();
    private static int count;

    /** A picture from the folder, not larger than {@code most} points on its long side. */
    public static Pic file(Path p, int most) { return of(p.toAbsolutePath() + "|" + most, () -> { if (Files.size(p) > 40 << 20) throw new IOException("too large"); return load(Files.readAllBytes(p), most); }); }
    /** A picture out of a message. */
    public static Pic sent(String hash) { byte[] b = Store.get(hash); return b == null ? null : of(hash, () -> load(b, 1024)); }
    private interface Maker { NativeImage get() throws IOException; }
    private static Pic of(String key, Maker m) {
        Pic p = SHOWN.get(key);
        if (p == null) {
            Pic q = p = new Pic(); SHOWN.put(key, p);
            Store.WORK.execute(() -> {
                NativeImage im; try { im = m.get(); } catch (IOException | RuntimeException | LinkageError e) { im = null; }
                NativeImage got = im;
                Minecraft.getInstance().execute(() -> {
                    if (got == null) { q.bad = true; return; }
                    if (SHOWN.get(key) != q) { got.close(); return; }
                    q.w = got.getWidth(); q.h = got.getHeight(); Identifier id = MonolithF35B.id("os_pic/" + count++);
                    Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(() -> "monolith picture", got)); q.id = id;
                });
            });
        }
        p.used = System.currentTimeMillis();
        return p;
    }
    static void tick() {
        if (SHOWN.size() < 40) return; long now = System.currentTimeMillis();
        for (Iterator<Pic> i = SHOWN.values().iterator(); i.hasNext(); ) { Pic p = i.next(); if (now - p.used > 20_000) { if (p.id != null) Minecraft.getInstance().getTextureManager().release(p.id); i.remove(); } }
    }

    /** PNG, JPEG or BMP; made smaller by whole averages, so that a photo stays clean. */
    public static NativeImage load(byte[] file, int most) throws IOException {
        ByteBuffer raw = MemoryUtil.memAlloc(file.length), px = null;
        try (MemoryStack st = MemoryStack.stackPush()) {
            raw.put(file).flip(); IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), n = st.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(raw, w, h, n) || (long) w.get(0) * h.get(0) > 50_000_000L) throw new IOException("no picture");
            px = STBImage.stbi_load_from_memory(raw, w, h, n, 4); if (px == null) throw new IOException("no picture");
            int W = w.get(0), H = h.get(0); double k = Math.max(1, Math.max(W, H) / (double) most); int nw = Math.max(1, (int) Math.round(W / k)), nh = Math.max(1, (int) Math.round(H / k));
            NativeImage o = new NativeImage(nw, nh, false);
            if (nw == W && nh == H) { MemoryUtil.memCopy(MemoryUtil.memAddress(px), o.getPointer(), (long) W * H * 4); return o; }
            for (int j = 0; j < nh; j++) for (int i = 0; i < nw; i++) {
                int xa = (int) ((long) i * W / nw), xb = Math.max(xa + 1, (int) ((long) (i + 1) * W / nw)), ya = (int) ((long) j * H / nh), yb = Math.max(ya + 1, (int) ((long) (j + 1) * H / nh)); long r = 0, g = 0, b = 0, a = 0; int m = 0;
                for (int y = ya; y < yb; y++) for (int x = xa; x < xb; x++) { int q = (y * W + x) * 4; r += px.get(q) & 255; g += px.get(q + 1) & 255; b += px.get(q + 2) & 255; a += px.get(q + 3) & 255; m++; }
                o.setPixel(i, j, (int) (a / m) << 24 | (int) (r / m) << 16 | (int) (g / m) << 8 | (int) (b / m));
            }
            return o;
        } finally { MemoryUtil.memFree(raw); if (px != null) STBImage.stbi_image_free(px); }
    }
    /** As a JPEG small enough for a message. */
    public static byte[] letter(byte[] file, int room) throws IOException { return letter(file, room, 480, 72); }
    public static byte[] letter(byte[] file, int room, int side, int fine) throws IOException {
        for (int most = side; most >= 120; most = most * 3 / 4) try (NativeImage im = load(file, most)) {
            int w = im.getWidth(), h = im.getHeight(); ByteBuffer b = MemoryUtil.memAlloc(w * h * 3);
            try {
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) { int c = im.getPixel(x, y); b.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c); }
                b.flip(); ByteArrayOutputStream out = new ByteArrayOutputStream();
                STBIWriteCallback cb = STBIWriteCallback.create((ctx, data, size) -> { byte[] q = new byte[size]; STBIWriteCallback.getData(data, size).get(q); out.write(q, 0, size); });
                try { if (STBImageWrite.stbi_write_jpg_to_func(cb, 0, w, h, 3, b, fine) == 0) throw new IOException("jpeg"); } finally { cb.free(); }
                if (out.size() <= room) return out.toByteArray();
            } finally { MemoryUtil.memFree(b); }
        }
        throw new IOException("too large");
    }
    private Pics() { }
}
