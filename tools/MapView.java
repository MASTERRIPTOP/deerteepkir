import com.monolith.world.core.*;
import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.util.stream.IntStream;

/** The whole world from above, as the plan has it: java MapView out.png [pixels] [grid] [names] */
public class MapView {
    static final int[] COL = {0x2f5f9e, 0x234b86, 0x3a6a94, 0xbfd6e6, 0x3f86b8, 0xe6dcae, 0xeef0f0, 0x8fb858, 0x4f8a3a, 0x7fae58, 0x3f7050, 0x9fb8a8, 0xf4f6f6, 0xe3d08c, 0xb8b05a, 0x3f9a2e, 0x5a7044, 0x9ac27a, 0x9a9a9a, 0x3f78c8, 0xc8e0f0, 0xb8c84a, 0x7f8f6f, 0x2f5f3f, 0xc8703a, 0x5fae2e, 0xf0b0c8, 0xe8eef4, 0xc8d8d0, 0x808080};
    public static void main(String[] a) throws Exception {
        Planet.peaceful = new java.util.HashSet<>(java.util.List.of("hub", "il"));          // as the server has it by default: two peaceful towns
        int n = a.length > 1 ? Integer.parseInt(a[1]) : 2048; boolean grid = a.length > 2 && a[2].equals("grid"), names = a.length > 3; double k = Geo.SIZE / (double) n; Layout L = Planet.get().layout;
        BufferedImage im = new BufferedImage(n, n, 1); float[] hh = new float[n * n]; int[] bb = new int[n * n]; byte[] kind = new byte[n * n];
        IntStream.range(0, n).parallel().forEach(j -> { Layout.Col c = new Layout.Col(); for (int i = 0; i < n; i++) { int x = (int) (-Geo.HALF + (i + .5) * k), z = (int) (-Geo.HALF + (j + .5) * k); L.col(x, z, c); hh[j * n + i] = (float) c.h; bb[j * n + i] = c.biome; kind[j * n + i] = (byte) (c.road == 1 ? 2 : c.site != null && c.cover != 0 ? 1 : 0); } });
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            double h = hh[j * n + i], hw = hh[j * n + (i + n - 1) % n], hn = hh[(j + n - 1) % n * n + i]; int c = COL[bb[j * n + i]];
            double sh = 1 + Nz.clamp((h - hw + h - hn) / k * 2.2, -0.45, 0.45); if (h < Geo.SEA - 1) { c = COL[bb[j * n + i] > 4 ? 0 : bb[j * n + i]]; sh = 1 - Nz.clamp((Geo.SEA - h) / 60, 0, 0.45); } else sh *= 0.92 + Math.min(0.5, (h - 63) / 260);
            if (kind[j * n + i] == 1 && h >= Geo.SEA - 1) { c = 0xa9a9a2; sh = 1; } if (kind[j * n + i] == 2) { c = 0x4a4038; sh = 1; }
            int r = (int) Math.min(255, (c >> 16 & 255) * sh), g = (int) Math.min(255, (c >> 8 & 255) * sh), b = (int) Math.min(255, (c & 255) * sh); im.setRGB(i, j, r << 16 | g << 8 | b);
        }
        Graphics2D g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        if (grid) { g.setColor(new Color(255, 255, 255, 46)); for (int q = 0; q <= 32; q++) { int p = (int) (q * n / 32.0); g.drawLine(p, 0, p, n); g.drawLine(0, p, n, p); }
            g.setFont(new Font("SansSerif", Font.PLAIN, Math.max(9, n / 190))); g.setColor(new Color(255, 255, 255, 120)); for (int q = 0; q < 32; q++) { g.drawString((q >= 26 ? "A" : "") + (char) ('A' + q % 26), (int) ((q + .35) * n / 32.0), n / 150 + 8); g.drawString("" + (q + 1), 3, (int) ((q + .6) * n / 32.0)); } }
        // the roads, drawn over the land so that they can be seen from this far
        for (int pass = 0; pass < 2; pass++) for (Roads.Road o : L.roads.all) {
            float w = (o.kind == Roads.HIGHWAY ? 2.6f : o.kind == Roads.ROAD ? 1.8f : 1.1f) * n / 1600f; g.setStroke(new BasicStroke(pass == 0 ? w + 1.6f * n / 1600f : w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 0; i + 1 < o.x.length; i++) {
                boolean br = o.bridge[i] && o.bridge[i + 1]; g.setColor(pass == 0 ? new Color(40, 30, 20, 150) : br ? new Color(0xF2F2F2) : o.kind == Roads.HIGHWAY ? new Color(0xF6C445) : o.kind == Roads.ROAD ? new Color(0xEDE6D0) : new Color(0xC9B28A));
                double ax = Geo.wrap((int) Math.floor(o.x[i])) + Geo.HALF, az = Geo.wrap((int) Math.floor(o.z[i])) + Geo.HALF, bx = ax + (o.x[i + 1] - o.x[i]), bz = az + (o.z[i + 1] - o.z[i]);
                for (int oy = -1; oy <= 1; oy++) for (int ox = -1; ox <= 1; ox++) { double sx = ox * Geo.SIZE, sz = oy * Geo.SIZE; if (Math.max(ax, bx) + sx < 0 || Math.min(ax, bx) + sx > Geo.SIZE || Math.max(az, bz) + sz < 0 || Math.min(az, bz) + sz > Geo.SIZE) continue; g.draw(new java.awt.geom.Line2D.Double((ax + sx) / k, (az + sz) / k, (bx + sx) / k, (bz + sz) / k)); }
            }
        }
        g.setStroke(new BasicStroke(1f));
        for (Site s : L.sites) {
            int px = (int) ((s.x + Geo.HALF) / k), pz = (int) ((s.z + Geo.HALF) / k), r = s.rank >= 3 ? n / 110 : s.rank == 2 ? n / 170 : s.rank == 1 ? n / 300 : n / 500; r = Math.max(2, r);
            Color c = s.peace ? new Color(0x4CD08C) : s.type.equals("citadel") ? new Color(0xF0B04A) : s.war == Site.OIL ? new Color(0x202020) : s.type.contains("base") || s.type.equals("outpost") || s.type.equals("radar") || s.type.equals("silo") ? new Color(0xE8605A) : new Color(0xF4F4F0);
            if (s.type.equals("bunker")) { c = new Color(0xB87BFF); r = Math.max(r, n / 330); } if (s.type.equals("catacombs")) { c = new Color(0xFF5FA8); r = Math.max(r, n / 330); }
            g.setColor(new Color(0, 0, 0, 170)); g.fillOval(px - r - 1, pz - r - 1, 2 * r + 3, 2 * r + 3); g.setColor(c); g.fillOval(px - r, pz - r, 2 * r + 1, 2 * r + 1);
            if (names && s.rank >= 1) { g.setFont(new Font("SansSerif", s.rank >= 2 ? Font.BOLD : Font.PLAIN, s.rank >= 3 ? n / 60 : s.rank == 2 ? n / 85 : n / 130)); FontMetrics fm = g.getFontMetrics(); int tw = fm.stringWidth(s.name), tx = Math.max(2, Math.min(n - tw - 2, px - tw / 2)), ty = pz - r - 4 < fm.getHeight() ? pz + r + fm.getAscent() + 2 : pz - r - 4;
                g.setColor(new Color(0, 0, 0, 200)); for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {1, 1}, {-1, -1}}) g.drawString(s.name, tx + o[0], ty + o[1]); g.setColor(Color.WHITE); g.drawString(s.name, tx, ty); }
        }
        g.dispose(); javax.imageio.ImageIO.write(im, "png", new File(a[0]));
    }
}
