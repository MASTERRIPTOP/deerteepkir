package com.monolith.f35b.os;

import com.monolith.f35b.lib.opus.OpusApplication;
import com.monolith.f35b.lib.opus.OpusEncoder;
import com.monolith.f35b.lib.opus.OpusException;
import com.monolith.f35b.lib.opus.OpusSignal;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** A voice message the way Telegram and Discord send theirs: Opus in an Ogg file. Written by the coder the mod's own radio speaks through, so no other tool is asked for. */
public final class Ogg {
    /** What the microphone gives: one channel at this many a second. */
    public static final int RATE = 24000, FRAME = RATE / 50;
    private static final int[] CRC = new int[256];
    static { for (int i = 0; i < 256; i++) { int r = i << 24; for (int k = 0; k < 8; k++) r = (r & 0x80000000) != 0 ? r << 1 ^ 0x04C11DB7 : r << 1; CRC[i] = r; } }

    /** Takes the frames as they are spoken and gives the file when he has finished: nothing is left to be worked out then, however long he has talked. */
    public static final class Writer {
        private static final int SKIP = 312; private final OpusEncoder e; private final List<byte[]> packets = new ArrayList<>(); private final byte[] b = new byte[1500]; private long samples;
        public Writer() throws OpusException { e = new OpusEncoder(RATE, 1, OpusApplication.OPUS_APPLICATION_VOIP); e.setBitrate(32000); e.setComplexity(5); e.setSignalType(OpusSignal.OPUS_SIGNAL_VOICE); }
        /** @param f {@link #FRAME} samples of one channel */
        public synchronized void add(short[] f) throws OpusException { int n = e.encode(f, 0, FRAME, b, 0, b.length); if (n > 0) { packets.add(Arrays.copyOf(b, n)); samples += FRAME; } }
        public synchronized int ms() { return (int) (samples * 1000 / RATE); }
        public synchronized byte[] end() {
            ByteArrayOutputStream out = new ByteArrayOutputStream(); int serial = 0x4D4F4E4F, page = 0;
            byte[] head = new byte[19]; put(head, 0, "OpusHead"); head[8] = 1; head[9] = 1; head[10] = (byte) SKIP; head[11] = (byte) (SKIP >> 8); le(head, 12, RATE); page(out, List.of(head), 2, 0, serial, page++);
            byte[] tags = new byte[8 + 4 + 8 + 4]; put(tags, 0, "OpusTags"); le(tags, 8, 8); put(tags, 12, "MONOLITH"); page(out, List.of(tags), 0, 0, serial, page++);
            for (int i = 0; i < packets.size(); i += 50) { int to = Math.min(packets.size(), i + 50); boolean last = to == packets.size(); page(out, packets.subList(i, to), last ? 4 : 0, to * 48000L * FRAME / RATE, serial, page++); }
            return out.toByteArray();
        }
    }
    /** @param pcm one channel at {@link #RATE} */
    public static byte[] opus(short[] pcm) throws OpusException { Writer w = new Writer(); short[] f = new short[FRAME]; for (int i = 0; i < pcm.length; i += FRAME) { Arrays.fill(f, (short) 0); System.arraycopy(pcm, i, f, 0, Math.min(FRAME, pcm.length - i)); w.add(f); } return w.end(); }
    private static void put(byte[] b, int at, String s) { byte[] a = s.getBytes(StandardCharsets.US_ASCII); System.arraycopy(a, 0, b, at, a.length); }
    private static void le(byte[] b, int at, int v) { for (int i = 0; i < 4; i++) b[at + i] = (byte) (v >> 8 * i); }
    private static void page(ByteArrayOutputStream out, List<byte[]> packets, int kind, long at, int serial, int number) {
        ByteArrayOutputStream lace = new ByteArrayOutputStream(), body = new ByteArrayOutputStream(); for (byte[] p : packets) { int n = p.length; while (n >= 255) { lace.write(255); n -= 255; } lace.write(n); body.write(p, 0, p.length); }
        byte[] l = lace.toByteArray(), d = body.toByteArray(), q = new byte[27 + l.length + d.length]; put(q, 0, "OggS"); q[5] = (byte) kind; for (int i = 0; i < 8; i++) q[6 + i] = (byte) (at >> 8 * i); le(q, 14, serial); le(q, 18, number); q[26] = (byte) l.length;
        System.arraycopy(l, 0, q, 27, l.length); System.arraycopy(d, 0, q, 27 + l.length, d.length); int c = 0; for (byte v : q) c = c << 8 ^ CRC[(c >>> 24 ^ v) & 255]; le(q, 22, c); out.write(q, 0, q.length);
    }
    private Ogg() { }
}
