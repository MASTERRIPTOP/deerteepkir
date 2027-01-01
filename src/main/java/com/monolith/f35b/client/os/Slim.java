package com.monolith.f35b.client.os;

import com.mojang.blaze3d.platform.NativeImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * A film as small as a message can carry it. A minute out of the camera is sixty megabytes of large pictures; here every one of them is drawn again
 * smaller, twelve in a second, and the size of the picture is chosen by what there is room for. Off the game's thread.
 */
final class Slim {
    /** @param cut the end did not fit and has been left out */
    record Made(byte[] data, int secs, boolean cut) { }
    private static final int[][] STEPS = {{640, 66}, {560, 60}, {480, 56}, {400, 50}, {320, 44}}; private static final double FPS = 12;

    /** @param how told from 0 to 100 as it goes @return null when it is too large and cannot be made smaller */
    static Made film(byte[] avi, int most, IntConsumer how) throws IOException { return film(avi, most, true, how); }
    /** @param heard whether its sound comes along: one channel, 22050 a second, whatever it was before */
    static Made film(byte[] avi, int most, boolean heard, IntConsumer how) throws IOException {
        Reel.Film f = new Reel.Film(avi); if (avi.length <= most) return new Made(avi, Math.max(1, f.ms() / 1000), false); short[] pcm = heard && f.sound.length > 64 ? sound(f.sound, f.ms()) : new short[0]; int rate = com.monolith.f35b.client.sound.Mic.RATE, said = 0;
        if (pcm.length * 2L > most * 3L / 10) { short[] half = new short[pcm.length / 2]; for (int i = 0; i < half.length; i++) half[i] = (short) (pcm[i * 2] + pcm[i * 2 + 1] >> 1); pcm = half; rate /= 2; if (pcm.length * 2L > most * 3L / 10) pcm = new short[0]; }          // the picture comes first
        boolean loud = pcm.length > 0; int HEAD = loud ? Avi.HEARD : Avi.HEAD, MOVI = loud ? Avi.HEARD_MOVI : Avi.MOVI;
        double each = Math.max(1000 / FPS, f.perFrame); int n = (int) Math.max(1, f.frames * f.perFrame / each); long room = (most - 8192L - pcm.length * 2L) / n - (loud ? 56 : 24);
        int[] step = STEPS[STEPS.length - 1]; double size = 0;
        for (int[] s : STEPS) { long sum = 0; for (int k = 0; k < 6; k++) sum += small(f, (int) ((k + 0.5) * n / 6 * each / f.perFrame), s).length; size = sum / 6.0; step = s; if (size * 1.12 < room) break; }
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(most, (int) Math.min(Integer.MAX_VALUE, (long) (size * n * 1.1)))); out.write(new byte[HEAD]); List<int[]> index = new ArrayList<>(); int pictures = 0; int largest = 0, w = 0, h = 0; boolean cut = false;
        for (int i = 0; i < n; i++) {
            byte[] j = small(f, (int) (i * each / f.perFrame), step); if (w == 0) { int[] q = size(j); w = q[0]; h = q[1]; }
            int to = loud ? (int) Math.min(pcm.length, Math.round((i + 1) * each * rate / 1000)) : 0; if (out.size() + j.length + Math.max(0, to - said) * 2L + (index.size() + 4) * 16L + 64 > most) { cut = true; break; }
            index.add(new int[]{out.size() - MOVI, j.length}); pictures++; out.write(Avi.mark(j.length)); out.write(j); if ((j.length & 1) != 0) out.write(0);
            if (to > said) { index.add(new int[]{out.size() - MOVI, (to - said) * 2, 1}); out.write(Avi.mark((to - said) * 2, true)); out.write(Avi.bytes(pcm, said, to - said)); said = to; } largest = Math.max(largest, j.length); how.accept((int) (100L * i / n));
        }
        if (index.isEmpty()) return null; int end = out.size(); out.write(Avi.index(index)); byte[] b = out.toByteArray(); long ms = Math.round(pictures * each); System.arraycopy(Avi.head(pictures, (int) Math.round(each * 1000), w, h, largest, end, b.length, ms, loud ? said : -1, rate), 0, b, 0, HEAD);
        return new Made(b, (int) Math.max(1, ms / 1000), cut);
    }
    private static short[] sound(byte[] file, int ms) throws IOException {
        int rate = com.monolith.f35b.client.sound.Mic.RATE, most = (int) ((ms + 500L) * rate / 1000), k = 0; short[] o = new short[most + 4], two = new short[8192];
        try (Pcm p = Pcm.open(file, 0)) { for (int g; k < most && (g = p.pull(two, 0, 4096)) > 1; ) for (int q = 0; q + 1 < g && k < most; q += 2) o[k++] = (short) ((two[q * 2] + two[q * 2 + 1] + two[q * 2 + 2] + two[q * 2 + 3]) >> 2); }
        return Arrays.copyOf(o, k);
    }
    private static byte[] small(Reel.Film f, int k, int[] s) throws IOException {
        k = Math.max(0, Math.min(f.frames - 1, k)); while (k > 0 && f.len[k] < 16) k--;                       // an empty one means: as before
        try (NativeImage im = Pics.load(Arrays.copyOfRange(f.data, f.at[k], f.at[k] + f.len[k]), 4096)) {
            int W = im.getWidth(), H = im.getHeight(); double q = Math.min(1, s[0] / (double) Math.max(W, H)); int w = Math.max(2, (int) (W * q) & ~1), h = Math.max(2, (int) (H * q) & ~1);
            try (NativeImage o = Pics.smaller(im, w, h)) { return Pics.jpeg(o, s[1]); }
        }
    }
    /** Width and height out of the head of a JPEG. */
    private static int[] size(byte[] b) {
        for (int i = 2; i + 9 < b.length && (b[i] & 255) == 0xFF; ) { int m = b[i + 1] & 255, l = (b[i + 2] & 255) << 8 | b[i + 3] & 255; if (m >= 0xC0 && m <= 0xC3) return new int[]{(b[i + 7] & 255) << 8 | b[i + 8] & 255, (b[i + 5] & 255) << 8 | b[i + 6] & 255}; i += 2 + l; }
        return new int[]{640, 360};
    }
    private Slim() { }
}
