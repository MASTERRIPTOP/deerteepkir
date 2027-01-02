package com.monolith.f35b.client.os;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/** Films: AVI files made of JPEG pictures, with MP3 or plain sound. One reel shows on any number of screens. */
public final class Reel {
    /** Where every picture lies, and the sound by itself. */
    public static final class Film {
        final byte[] data; int[] at = new int[1024], len = new int[1024]; int frames; double perFrame = 83.3; byte[] sound = new byte[0]; public int w, h;
        private static int le(byte[] b, int i) { return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | (b[i + 3] & 255) << 24; }
        private static boolean is(byte[] b, int i, String s) { for (int k = 0; k < 4; k++) if (b[i + k] != s.charAt(k)) return false; return true; }
        private int kind, rate, ch;
        Film(byte[] b) throws IOException {
            data = b; if (b.length < 300 || !is(b, 0, "RIFF") || !is(b, 8, "AVI ")) throw new IOException("not an AVI");
            ByteArrayOutputStream s = new ByteArrayOutputStream(); walk(12, b.length, s, 0);
            if (frames == 0) throw new IOException("no pictures of the MJPEG kind");
            sound = s.toByteArray();
            if (kind == 1 && sound.length > 0) {                                                  // plain samples get the head of a WAV
                byte[] o = new byte[44 + sound.length]; System.arraycopy(sound, 0, o, 44, sound.length); java.nio.ByteBuffer q = java.nio.ByteBuffer.wrap(o).order(java.nio.ByteOrder.LITTLE_ENDIAN);
                q.put("RIFF".getBytes()).putInt(36 + sound.length).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) ch).putInt(rate).putInt(rate * ch * 2).putShort((short) (ch * 2)).putShort((short) 16).put("data".getBytes()).putInt(sound.length); sound = o;
            } else if (kind != 0x55) sound = new byte[0];
        }
        private void walk(int i, int end, ByteArrayOutputStream s, int depth) {
            byte[] b = data;
            while (i + 8 <= end) {
                int n = le(b, i + 4); if (n < 0 || (long) i + 8 + n > b.length) n = b.length - i - 8; int d = i + 8;
                if (is(b, i, "LIST") && depth < 4 && n >= 4) walk(d + 4, d + n, s, depth + 1);
                else if (is(b, i, "avih") && n >= 40) { perFrame = Math.max(5, le(b, d) / 1000.0); w = le(b, d + 32); h = le(b, d + 36); }
                else if (is(b, i, "strf") && n >= 16 && n < 40 && kind == 0) { kind = b[d] & 255 | (b[d + 1] & 255) << 8; ch = b[d + 2]; rate = le(b, d + 4); }
                else if (b[i + 2] == 'd' && (b[i + 3] == 'c' || b[i + 3] == 'b')) { if (frames == at.length) { at = java.util.Arrays.copyOf(at, frames * 2); len = java.util.Arrays.copyOf(len, frames * 2); } at[frames] = d; len[frames++] = n; }
                else if (b[i + 2] == 'w' && b[i + 3] == 'b') s.write(b, d, n);
                i = d + n + (n & 1);
            }
        }
        public int ms() { return (int) (frames * perFrame); }
    }
    private static final Map<String, Film> FILMS = new LinkedHashMap<>(8, 0.75f, true);
    private static final java.util.Set<String> CUTTING = java.util.concurrent.ConcurrentHashMap.newKeySet(), BAD = java.util.concurrent.ConcurrentHashMap.newKeySet();
    /** By the name of the file in the store; nothing while it is on its way. */
    public static Film film(String hash) {
        synchronized (FILMS) { Film f = FILMS.get(hash); if (f != null) return f; }
        if (BAD.contains(hash)) return null;
        byte[] b = Store.get(hash); if (b != null) cut(hash, b);
        return null;
    }
    public static void cut(String key, byte[] b) {
        if (CUTTING.add(key)) Store.WORK.execute(() -> { try { Film f = new Film(b); synchronized (FILMS) { FILMS.put(key, f); long all = 0; for (Film x : FILMS.values()) all += x.data.length; for (var i = FILMS.values().iterator(); (FILMS.size() > 8 || FILMS.size() > 2 && all > (150L << 20)) && i.hasNext(); ) { all -= i.next().data.length; i.remove(); } } } catch (IOException | RuntimeException e) { BAD.add(key); System.err.println("[monolith_f35b] film: " + e.getMessage()); } finally { CUTTING.remove(key); } });
    }
    public static boolean bad(String key) { return BAD.contains(key); }

    // ------------------------------------------------------------------ on the screen
    private static final Map<String, Reel> REELS = new HashMap<>();
    /** Pictures of films are unpacked on a thread of their own: on the common one a film stuttered whenever a file was read or a photograph was kept. */
    private static final java.util.concurrent.ExecutorService DECODE = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "monolith-film"); t.setDaemon(true); return t; });
    private static int count;
    /** One for each station, and one for the player. */
    public static Reel of(String key) { Reel r = REELS.computeIfAbsent(key, k -> new Reel()); r.used = System.currentTimeMillis(); return r; }
    static void tick() { long now = System.currentTimeMillis(); for (Iterator<Reel> i = REELS.values().iterator(); i.hasNext(); ) { Reel r = i.next(); if (now - r.used > 5000 && !r.busy.get()) { if (r.id != null) Minecraft.getInstance().getTextureManager().release(r.id); i.remove(); } } }

    public Identifier id; public int w, h; private long used; private Film of; private int shown = -1; private DynamicTexture tex; private final AtomicBoolean busy = new AtomicBoolean();
    /** Puts the picture of this moment on; the decoder works beside the game, a late picture is skipped. */
    public void show(Film f, double ms) {
        int k = Math.max(0, Math.min(f.frames - 1, (int) (ms / f.perFrame)));
        if (f == of && k == shown || f.len[k] < 16 || !busy.compareAndSet(false, true)) return;
        of = f; shown = k;
        DECODE.execute(() -> {
            NativeImage im = null; try { im = Pics.load(java.util.Arrays.copyOfRange(f.data, f.at[k], f.at[k] + f.len[k]), 1280); } catch (IOException | RuntimeException | LinkageError ignored) { }
            NativeImage got = im;
            Minecraft.getInstance().execute(() -> {
                try {
                    if (got == null) return;
                    if (tex == null || w != got.getWidth() || h != got.getHeight()) {
                        w = got.getWidth(); h = got.getHeight(); if (id == null) id = MonolithF35B.id("os_reel/" + count++);
                        tex = Pics.texture("monolith reel", got); Minecraft.getInstance().getTextureManager().register(id, tex);
                    } else { tex.getPixels().copyFrom(got); got.close(); tex.upload(); }
                } finally { busy.set(false); }
            });
        });
    }
    private Reel() { }
}
