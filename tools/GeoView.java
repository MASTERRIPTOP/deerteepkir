import com.monolith.world.core.*;
import java.awt.image.BufferedImage; import java.io.File; import java.util.stream.IntStream;
/** The bare geography from above: java GeoView out.png [pixels] */
public class GeoView {
    static final int[] COL = {0x2f5f9e, 0x234b86, 0x3a6a94, 0xbfd6e6, 0x3f86b8, 0xe6dcae, 0xeef0f0, 0x8fb858, 0x4f8a3a, 0x7fae58, 0x3f7050, 0x9fb8a8, 0xf4f6f6, 0xe3d08c, 0xb8b05a, 0x3f9a2e, 0x5a7044, 0x9ac27a, 0x9a9a9a, 0x3f78c8, 0xc8e0f0, 0xb8c84a, 0x7f8f6f, 0x2f5f3f, 0xc8703a, 0x5fae2e, 0xf0b0c8, 0xe8eef4, 0xc8d8d0, 0x808080};
    public static void main(String[] a) throws Exception {
        int n = a.length > 1 ? Integer.parseInt(a[1]) : 1024; double k = Geo.SIZE / (double) n; BufferedImage im = new BufferedImage(n, n, 1); double[] hh = new double[n * n]; int[] bb = new int[n * n];
        long t0 = System.nanoTime();
        IntStream.range(0, n).parallel().forEach(j -> { Geo.Spot s = new Geo.Spot(); for (int i = 0; i < n; i++) { double x = -Geo.HALF + (i + .5) * k, z = -Geo.HALF + (j + .5) * k; Geo.at(x, z, s); hh[j * n + i] = s.height; bb[j * n + i] = Geo.biome(s, x, z); } });
        System.out.printf("%.2f us a column%n", (System.nanoTime() - t0) / 1e3 / (n * n));
        int land = 0; int[] cnt = new int[COL.length];
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            double h = hh[j * n + i], hw = hh[j * n + (i + n - 1) % n], hn = hh[(j + n - 1) % n * n + i]; int c = COL[bb[j * n + i]]; cnt[bb[j * n + i]]++;
            double sh = 1 + Nz.clamp((h - hw + h - hn) / k * 2.2, -0.45, 0.45); if (h < Geo.SEA) sh = 1 - Nz.clamp((Geo.SEA - h) / 60, 0, 0.45); else { land++; sh *= 0.92 + Math.min(0.5, (h - 63) / 260); }
            int r = (int) Math.min(255, (c >> 16 & 255) * sh), g = (int) Math.min(255, (c >> 8 & 255) * sh), b = (int) Math.min(255, (c & 255) * sh); im.setRGB(i, j, r << 16 | g << 8 | b);
        }
        // the grid of regions
        if (a.length > 2) for (int q = 0; q < 32; q++) for (int i = 0; i < n; i++) { int p = q * n / 32; im.setRGB(p, i, mix(im.getRGB(p, i))); im.setRGB(i, p, mix(im.getRGB(i, p))); }
        javax.imageio.ImageIO.write(im, "png", new File(a[0]));
        System.out.printf("land %.1f%%%n", 100.0 * land / (n * n)); for (int i = 0; i < cnt.length; i++) if (cnt[i] > 0) System.out.printf("  %-22s %.1f%%%n", Geo.BIOMES[i], 100.0 * cnt[i] / (n * n));
    }
    static int mix(int c) { return ((c >> 16 & 255) * 3 / 4) << 16 | ((c >> 8 & 255) * 3 / 4) << 8 | (c & 255) * 3 / 4; }
}
