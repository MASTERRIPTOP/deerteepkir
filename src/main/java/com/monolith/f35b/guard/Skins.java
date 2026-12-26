package com.monolith.f35b.guard;

import com.mojang.blaze3d.platform.NativeImage;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.Arrays;

/**
 * The picture on a vehicle: a JPEG with a small see-through mask behind it (grey PNG, then its length and the letters MSKN).
 * A quarter of what the same sheet weighs as a PNG, and nobody can tell them apart in the game. Written by tools/shrink.py. A plain PNG is read as well.
 */
public final class Skins {
    private static final byte[] TAIL = {'M', 'S', 'K', 'N'};

    public static NativeImage read(byte[] b) throws IOException {
        if (b.length < 16 || (b[0] & 0xFF) != 0xFF || (b[1] & 0xFF) != 0xD8) return NativeImage.read(new ByteArrayInputStream(b));
        int end = b.length, mask = 0;
        if (Arrays.equals(b, b.length - 4, b.length, TAIL, 0, 4)) { end -= 8; for (int i = 0; i < 4; i++) mask = mask << 8 | b[end + i] & 0xFF; end -= mask; }
        ByteBuffer raw = MemoryUtil.memAlloc(end), px = null;
        try (MemoryStack st = MemoryStack.stackPush()) {
            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), n = st.mallocInt(1);
            raw.put(b, 0, end).flip();
            px = STBImage.stbi_load_from_memory(raw, w, h, n, 4);
            if (px == null) throw new IOException("no picture: " + STBImage.stbi_failure_reason());
            NativeImage o = new NativeImage(w.get(0), h.get(0), false);
            MemoryUtil.memCopy(MemoryUtil.memAddress(px), o.getPointer(), (long) w.get(0) * h.get(0) * 4);
            if (mask > 0) try (NativeImage a = NativeImage.read(new ByteArrayInputStream(b, end, mask))) {        // may be smaller than the sheet: glass has no fine detail
                int k = Math.max(1, w.get(0) / a.getWidth()); long at = o.getPointer();
                for (int y = 0; y < h.get(0); y++) for (int x = 0; x < w.get(0); x++) {
                    int v = a.getPixel(Math.min(a.getWidth() - 1, x / k), Math.min(a.getHeight() - 1, y / k)) & 0xFF;
                    if (v != 255) MemoryUtil.memPutByte(at + ((long) y * w.get(0) + x) * 4 + 3, (byte) v);
                }
            }
            return o;
        } finally { MemoryUtil.memFree(raw); if (px != null) STBImage.stbi_image_free(px); }
    }
    private Skins() { }
}
