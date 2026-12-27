package com.monolith.f35b.os;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** Makes a photograph that came from outside small enough for a letter in the chat of the pocket computers. */
final class Shrink {
    private static final long MOST = 60_000_000;
    /** A JPEG of not more than this many bytes, or null when it cannot be read, as on a machine whose Java has no pictures. */
    static byte[] letter(byte[] file, int room) { return letter(file, room, 512); }
    /** @param most the longest side it may keep */
    static byte[] letter(byte[] file, int room, int most) {
        try {
            ImageIO.setUseCache(false); BufferedImage i;
            try (var in = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
                var all = ImageIO.getImageReaders(in); if (!all.hasNext()) return null; ImageReader r = all.next();
                try { r.setInput(in, true, true); long w = r.getWidth(0), h = r.getHeight(0); if (w < 1 || h < 1 || w * h > MOST) return null; var p = r.getDefaultReadParam(); int k = (int) Math.max(1, Math.min(w, h) / Math.max(900, most)); if (k > 1) p.setSourceSubsampling(k, k, 0, 0); i = r.read(0, p); } finally { r.dispose(); }
            }
            for (int side = most; side >= 160; side = side * 3 / 4) {
                double k = Math.min(1, side / (double) Math.max(i.getWidth(), i.getHeight())); int w = Math.max(1, (int) Math.round(i.getWidth() * k)), h = Math.max(1, (int) Math.round(i.getHeight() * k)); BufferedImage s = i;
                while (s.getWidth() > w * 2) s = scaled(s, s.getWidth() / 2, Math.max(1, s.getHeight() / 2)); s = scaled(s, w, h); for (float q = 0.82f; q > 0.4f; q -= 0.14f) { byte[] b = jpeg(s, q); if (b.length <= room) return b; }
            }
            return null;
        } catch (IOException | RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] a photograph from outside: " + e); return null; }
    }
    private static BufferedImage scaled(BufferedImage i, int w, int h) { BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); Graphics2D g = o.createGraphics(); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.setColor(Color.WHITE); g.fillRect(0, 0, w, h); g.drawImage(i, 0, 0, w, h, null); g.dispose(); return o; }
    private static byte[] jpeg(BufferedImage i, float q) throws IOException { ImageWriter w = ImageIO.getImageWritersByFormatName("jpeg").next(); try { ByteArrayOutputStream b = new ByteArrayOutputStream(); ImageWriteParam p = w.getDefaultWriteParam(); p.setCompressionMode(ImageWriteParam.MODE_EXPLICIT); p.setCompressionQuality(q); try (var o = ImageIO.createImageOutputStream(b)) { w.setOutput(o); w.write(null, new IIOImage(i, null, null), p); } return b.toByteArray(); } finally { w.dispose(); } }
    private Shrink() { }
}
