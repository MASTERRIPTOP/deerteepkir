package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import javazoom.jl.decoder.Bitstream;
import javazoom.jl.decoder.Decoder;
import javazoom.jl.decoder.Header;
import javazoom.jl.decoder.SampleBuffer;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.stb.STBVorbisInfo;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;

/** Samples out of an OGG, MP3 or WAV file that lies in memory, from any moment of it. */
public abstract class Pcm implements AutoCloseable {
    public static final int RATE = 44100;
    protected int rate = RATE, channels = 2;
    /** The next samples, interleaved; how many of them, 0 at the end. */
    protected abstract int more(short[] to) throws Exception;
    @Override public void close() { }

    public static Pcm open(byte[] b, int fromMs) throws IOException {
        try {
            if (b.length > 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g') return new Vorbis(b, fromMs);
            if (b.length > 12 && b[0] == 'R' && b[1] == 'I' && b[8] == 'W') return new Wav(b, fromMs);
            return new Mp3(b, fromMs);
        } catch (IOException e) { throw e; } catch (Exception | LinkageError e) { throw new IOException(e); }
    }

    // ------------------------------------------------------------------ to 44100 and two ears
    private final short[] in = new short[8192];
    private int have, at; private double frac; private short l0, r0, l1, r1; private boolean first = true, over;
    private boolean step() throws Exception {
        if (at + channels > have) { have = more(in); at = 0; if (have < channels) { over = true; return false; } }
        l0 = l1; r0 = r1; l1 = in[at]; r1 = channels > 1 ? in[at + 1] : l1; at += channels; return true;
    }
    /** Fills so many frames of left and right; fewer at the end. */
    public int pull(short[] out, int from, int frames) {
        if (over) return 0;
        try {
            if (first) { first = false; if (!step()) return 0; l0 = l1; r0 = r1; }
            double k = rate / (double) RATE;
            for (int i = 0; i < frames; i++) {
                frac += k;
                while (frac >= 1) { frac -= 1; if (!step()) return i; }
                out[(from + i) * 2] = (short) (l0 + (l1 - l0) * frac); out[(from + i) * 2 + 1] = (short) (r0 + (r1 - r0) * frac);
            }
            return frames;
        } catch (Exception | LinkageError e) { over = true; return 0; }
    }

    // ------------------------------------------------------------------ kinds
    private static final class Vorbis extends Pcm {
        private final ByteBuffer mem; private long h; private final ShortBuffer buf;
        Vorbis(byte[] b, int ms) throws IOException {
            mem = MemoryUtil.memAlloc(b.length); mem.put(b).flip(); buf = MemoryUtil.memAllocShort(8192);
            IntBuffer e = MemoryUtil.memAllocInt(1);
            try {
                h = STBVorbis.stb_vorbis_open_memory(mem, e, null);
                if (h == 0) { close(); throw new IOException("ogg " + e.get(0)); }
                try (STBVorbisInfo i = STBVorbisInfo.malloc()) { STBVorbis.stb_vorbis_get_info(h, i); rate = i.sample_rate(); channels = Math.min(2, i.channels()); }
                if (ms > 0) STBVorbis.stb_vorbis_seek(h, (int) ((long) ms * rate / 1000));
            } finally { MemoryUtil.memFree(e); }
        }
        @Override protected int more(short[] to) { if (h == 0) return 0; buf.clear(); int n = STBVorbis.stb_vorbis_get_samples_short_interleaved(h, channels, buf) * channels; buf.get(0, to, 0, n); return n; }
        private boolean shut;
        @Override public synchronized void close() { if (shut) return; shut = true; if (h != 0) STBVorbis.stb_vorbis_close(h); h = 0; MemoryUtil.memFree(mem); MemoryUtil.memFree(buf); }
    }
    private static final class Wav extends Pcm {
        private final byte[] b; private int p; private final int end, bytes;
        private static int le(byte[] b, int i, int n) { int v = 0; for (int k = 0; k < n; k++) v |= (b[i + k] & 255) << 8 * k; return v; }
        Wav(byte[] b, int ms) throws IOException {
            this.b = b; int i = 12, bits = 16, data = -1, n = 0;
            while (i + 8 <= b.length) { n = le(b, i + 4, 4); if (b[i] == 'f' && b[i + 1] == 'm') { channels = le(b, i + 10, 2); rate = le(b, i + 12, 4); bits = le(b, i + 22, 2); } if (b[i] == 'd' && b[i + 1] == 'a') { data = i + 8; break; } if (n < 0) break; i += 8 + n + (n & 1); }
            if (data < 0 || channels < 1 || rate < 4000 || bits != 8 && bits != 16 && bits != 24) throw new IOException("wav");
            bytes = bits / 8; end = (int) Math.min(b.length, (long) data + (n <= 0 ? Integer.MAX_VALUE : n)); p = (int) Math.min(end, data + (long) ms * rate / 1000 * bytes * channels); all = channels; channels = Math.min(2, all);
        }
        private final int all;
        @Override protected int more(short[] to) { int k = 0; while (k + channels <= to.length && p + bytes * all <= end) { for (int c = 0; c < channels; c++) { int q = p + c * bytes; to[k++] = bytes == 1 ? (short) ((b[q] & 255) - 128 << 8) : (short) le(b, q + bytes - 2, 2); } p += bytes * all; } return k; }
    }
    private static final class Mp3 extends Pcm {
        private final Bitstream s; private final Decoder d = new Decoder(); private short[] left; private int leftN; private Header pending; private long read;
        /**
         * The moment asked for is counted the way players and editors count it. A file may begin with a frame that is a note about the file and no sound
         * (it says Xing or Info); after it the sound comes late by what the encoder says it held back plus the 529 samples every decoder holds back.
         * Neither is part of the music, so neither is counted, and the first sample given is the one of the moment asked for, not the frame before it.
         */
        Mp3(byte[] b, int ms) throws Exception {
            int i = Media.id3(b); s = new Bitstream(new ByteArrayInputStream(b, i, b.length - i));
            Header h = s.readFrame(); if (h == null) throw new IOException("mp3");
            int hz = Math.max(8000, h.frequency()), each = Math.max(1, (int) Math.round(h.ms_per_frame() * hz / 1000.0)); long lead = 0;
            int x = note(b, i);
            if (x >= 0) {                                                                         // the note is passed over; what it says about the delay is believed of the encoders that write it
                s.closeFrame(); h = null; int f = x + 7 < b.length ? b[x + 7] & 15 : 0, e = x + 8 + ((f & 1) != 0 ? 4 : 0) + ((f & 2) != 0 ? 4 : 0) + ((f & 4) != 0 ? 100 : 0) + ((f & 8) != 0 ? 4 : 0);
                if (e + 24 <= b.length && (is(b, e, "LAME") || is(b, e, "Lavf") || is(b, e, "Lavc"))) lead = ((b[e + 21] & 255) << 4 | (b[e + 22] & 255) >> 4) + 529;
            }
            long want = Math.round(Math.max(0, ms) * (double) hz / 1000) + lead, at = 0;
            while (at + 5L * each <= want) { if (h == null) h = s.readFrame(); if (h == null) break; s.closeFrame(); h = null; at += each; }       // passing over is quick, only the heads are read; the last few frames before the moment are decoded, for the decoder to find its feet
            pending = h; read = at / each; leftN = frame(); if (leftN <= 0 && at == 0) throw new IOException("mp3");
            // a frame whose beginning lies in frames that were passed over gives nothing, so what has been decoded begins with the frame read last, not with the first one tried
            for (long drop = (want - (read - 1) * each) * channels; drop > 0 && leftN > 0; ) {
                int k = (int) Math.min(drop, leftN); System.arraycopy(left, k, left, 0, leftN - k); leftN -= k; drop -= k;
                if (leftN == 0 && drop > 0) leftN = frame();
            }
        }
        private static boolean is(byte[] b, int at, String s) { if (at < 0 || at + s.length() > b.length) return false; for (int k = 0; k < s.length(); k++) if (b[at + k] != s.charAt(k)) return false; return true; }
        /** Where the first frame says that it is a note and no sound, or -1. The word stands behind the frame's head and its side information. */
        private static int note(byte[] b, int i) {
            for (int end = Math.min(b.length - 4, i + 8192); i < end && !(b[i] == -1 && (b[i + 1] & 0xE6) == 0xE2 && (b[i + 2] & 0xF0) != 0xF0 && (b[i + 2] & 0x0C) != 0x0C); ) i++;      // the head of the first frame of the third layer, wherever the tag before it really ends
            for (int k = i + 4 + 9; k <= i + 4 + 32 && k + 4 <= b.length; k++) if (is(b, k, "Xing") || is(b, k, "Info")) return k;
            return -1;
        }
        private int frame() throws Exception {
            for (int tries = 0; tries < 20; tries++) {
                Header h = pending != null ? pending : s.readFrame(); pending = null; if (h == null) return 0; read++;
                try { SampleBuffer o = (SampleBuffer) d.decodeFrame(h, s); rate = o.getSampleFrequency(); channels = o.getChannelCount(); left = o.getBuffer(); int n = o.getBufferLength(); if (n > 0) return n; } catch (javazoom.jl.decoder.DecoderException | RuntimeException e) { /* a torn frame: the next one */ } finally { s.closeFrame(); }
            }
            return 0;
        }
        @Override protected int more(short[] to) throws Exception { int n = leftN > 0 ? leftN : frame(); leftN = 0; if (n <= 0) return 0; System.arraycopy(left, 0, to, 0, n); return n; }
        @Override public void close() { try { s.close(); } catch (Exception ignored) { } }
    }
}
