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

    /** @param how told from 0 to 100 as it goes @return null when it is too large and cannot be made smaller: a film with sound */
    static Made film(byte[] avi, int most, IntConsumer how) throws IOException {
        Reel.Film f = new Reel.Film(avi); if (avi.length <= most) return new Made(avi, Math.max(1, f.ms() / 1000), false); if (f.sound.length > 0) return null;
        double each = Math.max(1000 / FPS, f.perFrame); int n = (int) Math.max(1, f.frames * f.perFrame / each); long room = (most - 8192L) / n - 24;
        int[] step = STEPS[STEPS.length - 1]; double size = 0;
        for (int[] s : STEPS) { long sum = 0; for (int k = 0; k < 6; k++) sum += small(f, (int) ((k + 0.5) * n / 6 * each / f.perFrame), s).length; size = sum / 6.0; step = s; if (size * 1.12 < room) break; }
        ByteArrayOutputStream out = new ByteArrayOutputStream(Math.min(most, (int) Math.min(Integer.MAX_VALUE, (long) (size * n * 1.1)))); out.write(new byte[Avi.HEAD]); List<int[]> index = new ArrayList<>(); int largest = 0, w = 0, h = 0; boolean cut = false;
        for (int i = 0; i < n; i++) {
            byte[] j = small(f, (int) (i * each / f.perFrame), step); if (w == 0) { int[] q = size(j); w = q[0]; h = q[1]; }
            if (out.size() + j.length + (index.size() + 2) * 16L + 64 > most) { cut = true; break; }
            index.add(new int[]{out.size() - Avi.MOVI, j.length}); out.write(Avi.mark(j.length)); out.write(j); if ((j.length & 1) != 0) out.write(0); largest = Math.max(largest, j.length); how.accept((int) (100L * i / n));
        }
        if (index.isEmpty()) return null; int end = out.size(); out.write(Avi.index(index)); byte[] b = out.toByteArray(); long ms = Math.round(index.size() * each); System.arraycopy(Avi.head(index.size(), (int) Math.round(each * 1000), w, h, largest, end, b.length, ms), 0, b, 0, Avi.HEAD);
        return new Made(b, (int) Math.max(1, ms / 1000), cut);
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
