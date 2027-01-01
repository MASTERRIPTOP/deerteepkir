package com.monolith.f35b.os;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import org.w3c.dom.Node;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * A picture that moves: a sticker or a GIF. All its moments stand beside one another on one sheet, so whoever shows it loads one picture and walks over it;
 * nothing is unpacked while it runs, and a telephone has no trouble with a talk full of them.
 * @param sheet a PNG where one sees through it, a JPEG where not  @param cols how many moments stand in a row  @param n how many there are
 * @param w,h how large one of them is  @param ms how long one of them stays  @param soft it does not move by itself, though where it was sent it does: here it sways a little
 */
public record Moving(byte[] sheet, boolean sticker, boolean soft, int cols, int n, int w, int h, int ms) {
    static final int ROOM = OsServer.BIG, EDGE = 2048;
    /** What a message says of it. */
    public String note() { return (sticker ? soft ? "b" : "s" : "g") + "," + cols + "," + n + "," + w + "," + h + "," + ms; }
    /** The same read again, without the sheet; null when it is none. */
    public static Moving read(String s) {
        String[] q = s.split(","); if (q.length != 6) return null;
        try { int c = Integer.parseInt(q[1]), n = Integer.parseInt(q[2]), w = Integer.parseInt(q[3]), h = Integer.parseInt(q[4]), ms = Integer.parseInt(q[5]); return c < 1 || n < 1 || n > 400 || w < 1 || h < 1 || w > EDGE || h > EDGE || ms < 10 ? null : new Moving(null, !q[0].equals("g"), q[0].equals("b"), c, n, w, h, ms); } catch (NumberFormatException e) { return null; }
    }
    /** Which of its moments is to be seen now. */
    public int at(long now) { return n < 2 ? 0 : (int) (now / ms % n); }

    private record Cut(BufferedImage pic, int ms) { }
    /**
     * Out of what a messenger sends: GIF, PNG, JPEG by the means of Java alone; WebP, WebM and MP4 by ffmpeg. Takes its time: never on the main thread.
     * @return null when it cannot be read here
     */
    static Moving of(byte[] raw, boolean sticker, boolean soft) throws InterruptedException {
        try {
            List<BufferedImage> l = new ArrayList<>(); int ms = 100, side = sticker ? 144 : 216, most = sticker ? 30 : 72; String in = Fit.moving(raw); boolean webp = is(raw, 0, "RIFF") && is(raw, 8, "WEBP"), still = webp;
            if ("gif".equals(in)) { List<Cut> c = gif(raw); if (c.isEmpty()) return null; int all = 0; for (Cut q : c) all += q.ms; still = c.size() == 1; ms = Math.max(still ? 100 : 70, Math.min(160, all / Math.max(1, Math.min(most, c.size())))); if (still) l.add(c.get(0).pic); else for (int t = 0, k = 0, end = c.get(0).ms; t < Math.min(all, most * ms); t += ms) { while (t >= end && k + 1 < c.size()) end += c.get(++k).ms; l.add(c.get(k).pic); } }
            else if (webp || in != null && !in.equals("ogv")) { if (!Fit.ffmpeg()) return null; side = still ? 256 : side; for (byte[] b : Fit.moments(raw, webp ? "webp" : in, still, side, still ? 1 : most, ms)) { BufferedImage i = ImageIO.read(new ByteArrayInputStream(b)); if (i != null) l.add(i); } }
            else { BufferedImage i = first(raw); if (i == null) return null; l.add(i); still = true; }
            if (l.isEmpty()) return null; if (l.size() == 1 && sticker) side = 256; return lay(l, sticker, soft && l.size() == 1, side, ms);
        } catch (IOException | RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] a sticker or a GIF from outside: " + e); return null; }
    }
    private static boolean is(byte[] b, int i, String s) { if (i + s.length() > b.length) return false; for (int k = 0; k < s.length(); k++) if (b[i + k] != (byte) s.charAt(k)) return false; return true; }
    private static BufferedImage first(byte[] raw) throws IOException {
        ImageIO.setUseCache(false); try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(raw))) { var all = ImageIO.getImageReaders(in); if (!all.hasNext()) return null; ImageReader r = all.next(); try { r.setInput(in, true, true); return (long) r.getWidth(0) * r.getHeight(0) > 16_000_000 ? null : r.read(0); } finally { r.dispose(); } }
    }
    /** The pictures of a GIF as they stand on the screen one after another: each is only what has changed, and says itself what becomes of it afterwards. */
    private static List<Cut> gif(byte[] raw) throws IOException {
        List<Cut> l = new ArrayList<>(); ImageIO.setUseCache(false);
        try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(raw))) {
            ImageReader r = ImageIO.getImageReadersByFormatName("gif").next();
            try {
                r.setInput(in, false, false); int n = Math.min(400, r.getNumImages(true)), W = (raw[6] & 255) | (raw[7] & 255) << 8, H = (raw[8] & 255) | (raw[9] & 255) << 8; if (W < 1 || H < 1 || (long) W * H > 4_000_000) return l;
                BufferedImage all = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                for (int i = 0; i < n; i++) {
                    BufferedImage p; try { p = r.read(i); } catch (IOException | RuntimeException e) { break; }                    // the end of it is missing: what there is will do
                    int x = 0, y = 0, d = 10; String after = "none"; Node t = r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                    for (Node c = t.getFirstChild(); c != null; c = c.getNextSibling()) { var a = c.getAttributes(); if (c.getNodeName().equals("ImageDescriptor")) { x = Integer.parseInt(a.getNamedItem("imageLeftPosition").getNodeValue()); y = Integer.parseInt(a.getNamedItem("imageTopPosition").getNodeValue()); } else if (c.getNodeName().equals("GraphicControlExtension")) { d = Integer.parseInt(a.getNamedItem("delayTime").getNodeValue()); after = a.getNamedItem("disposalMethod").getNodeValue(); } }
                    BufferedImage was = after.equals("restoreToPrevious") ? copy(all) : null; Graphics2D g = all.createGraphics(); g.drawImage(p, x, y, null); l.add(new Cut(copy(all), (d < 2 ? 10 : d) * 10));
                    if (after.equals("restoreToBackgroundColor")) { g.setComposite(AlphaComposite.Clear); g.fillRect(x, y, p.getWidth(), p.getHeight()); } g.dispose(); if (was != null) all = was;
                    if ((long) l.size() * W * H > 60_000_000) break;
                }
            } finally { r.dispose(); }
        }
        return l;
    }
    private static BufferedImage copy(BufferedImage i) { BufferedImage o = new BufferedImage(i.getWidth(), i.getHeight(), BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.drawImage(i, 0, 0, null); g.dispose(); return o; }
    private static BufferedImage fit(BufferedImage i, int w, int h) { BufferedImage s = i; while (s.getWidth() > w * 2 && s.getHeight() > h * 2) s = draw(s, s.getWidth() / 2, s.getHeight() / 2); return s.getWidth() == w && s.getHeight() == h ? s : draw(s, w, h); }
    private static BufferedImage draw(BufferedImage i, int w, int h) { BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); g.drawImage(i, 0, 0, w, h, null); g.dispose(); return o; }

    /** Puts the moments on a sheet: fewer of them or smaller ones until it goes into a letter. */
    private static Moving lay(List<BufferedImage> l, boolean sticker, boolean soft, int side, int ms) throws IOException {
        int W = l.get(0).getWidth(), H = l.get(0).getHeight(); boolean clear = false; for (BufferedImage i : l) if (!clear && i.getColorModel().hasAlpha()) out: for (int y = 0; y < i.getHeight(); y += 3) for (int x = 0; x < i.getWidth(); x += 3) if (i.getRGB(x, y) >>> 24 < 250) { clear = true; break out; }
        for (int go = 0; go < 9; go++) {
            double k = Math.min(1, side / (double) Math.max(W, H)); int w = Math.max(1, (int) Math.round(W * k)), h = Math.max(1, (int) Math.round(H * k)), n = l.size(), cols = Math.min(n, Math.max(1, EDGE / w)), rows = (n + cols - 1) / cols; if (rows * h > EDGE) { side = side * 5 / 6; continue; }
            BufferedImage o = new BufferedImage(cols * w, rows * h, clear ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); for (int i = 0; i < n; i++) g.drawImage(fit(l.get(i), w, h), i % cols * w, i / cols * h, null); g.dispose();
            byte[] b = null; if (clear) { var s = new ByteArrayOutputStream(); ImageIO.write(o, "png", s); b = s.toByteArray(); } else for (float q = .8f; q > .5f; q -= .12f) { b = jpeg(o, q); if (b.length <= ROOM) break; }
            if (b.length <= ROOM) return new Moving(b, sticker, soft, cols, n, w, h, ms);
            if (n > 20 && go % 2 == 0) { List<BufferedImage> q = new ArrayList<>(); for (int i = 0; i < n; i += 2) q.add(l.get(i)); l = q; ms *= 2; } else side = side * 5 / 6;
        }
        return null;
    }
    private static byte[] jpeg(BufferedImage i, float q) throws IOException { ImageWriter w = ImageIO.getImageWritersByFormatName("jpeg").next(); try { var b = new ByteArrayOutputStream(); ImageWriteParam p = w.getDefaultWriteParam(); p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(q); try (var o = ImageIO.createImageOutputStream(b)) { w.setOutput(o); w.write(null, new IIOImage(i, null, null), p); } return b.toByteArray(); } finally { w.dispose(); } }
}
