package com.monolith.f35b.client.os;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;

/** The outside of a film of this game: an AVI of JPEG pictures, with plain sound or without. A head of fixed length, the pictures and the sound between them, the list of where they lie. */
final class Avi {
    /** Length of the head of a film without sound and of one with it, and where the word "movi" stands in each. */
    static final int HEAD = 224, MOVI = 220, HEARD = HEAD + 100, HEARD_MOVI = MOVI + 100;
    private Avi() { }
    private static ByteBuffer room(int n) { return ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN); }
    static byte[] head(int n, int each, int w, int h, int largest, long end, long all, long ms) { return head(n, each, w, h, largest, end, all, ms, -1, 0); }
    /**
     * @param n pictures @param each thousandths of a millisecond between two of them @param largest bytes of the largest one @param end where the pictures end @param all length of the file @param ms length of the film
     * @param heard how many samples of sound in one channel; -1: none, and a shorter head  @param rate how many of them a second
     */
    static byte[] head(int n, int each, int w, int h, int largest, long end, long all, long ms, int heard, int rate) {
        boolean s = heard >= 0; int more = s ? 100 : 0; ByteBuffer b = room(HEAD + more); Consumer<String> four = q -> b.put(q.getBytes(StandardCharsets.US_ASCII));
        four.accept("RIFF"); b.putInt((int) (all - 8)); four.accept("AVI ");
        four.accept("LIST"); b.putInt(192 + more); four.accept("hdrl");
        four.accept("avih"); b.putInt(56).putInt(each).putInt((int) Math.min(Integer.MAX_VALUE, (end - HEAD - more) * 1000L / Math.max(1, ms))).putInt(0).putInt(s ? 0x110 : 0x10).putInt(n).putInt(0).putInt(s ? 2 : 1).putInt(largest).putInt(w).putInt(h).putInt(0).putInt(0).putInt(0).putInt(0);
        four.accept("LIST"); b.putInt(116); four.accept("strl");
        four.accept("strh"); b.putInt(56); four.accept("vids"); four.accept("MJPG"); b.putInt(0).putShort((short) 0).putShort((short) 0).putInt(0).putInt(each).putInt(1_000_000).putInt(0).putInt(n).putInt(largest).putInt(-1).putInt(0).putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
        four.accept("strf"); b.putInt(40).putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 24); four.accept("MJPG"); b.putInt(w * h * 3).putInt(0).putInt(0).putInt(0).putInt(0);
        if (s) {
            four.accept("LIST"); b.putInt(92); four.accept("strl");
            four.accept("strh"); b.putInt(56); four.accept("auds"); b.putInt(0).putInt(0).putShort((short) 0).putShort((short) 0).putInt(0).putInt(2).putInt(rate * 2).putInt(0).putInt(heard).putInt(rate).putInt(-1).putInt(2).putShort((short) 0).putShort((short) 0).putShort((short) 0).putShort((short) 0);
            four.accept("strf"); b.putInt(16).putShort((short) 1).putShort((short) 1).putInt(rate).putInt(rate * 2).putShort((short) 2).putShort((short) 16);
        }
        four.accept("LIST"); b.putInt((int) (end - MOVI - more)); four.accept("movi");
        return b.array();
    }
    /** What stands before every picture: its length. */
    static byte[] mark(int n) { return mark(n, false); }
    static byte[] mark(int n, boolean sound) { return room(8).put((sound ? "01wb" : "00dc").getBytes(StandardCharsets.US_ASCII)).putInt(n).array(); }
    static byte[] bytes(short[] s, int from, int n) { ByteBuffer b = room(n * 2); for (int i = 0; i < n; i++) b.putShort(s[from + i]); return b.array(); }
    /** @param l for every picture and piece of sound: how far behind the word "movi" it begins, its length, and 1 for sound */
    static byte[] index(List<int[]> l) {
        ByteBuffer x = room(8 + l.size() * 16); x.put("idx1".getBytes(StandardCharsets.US_ASCII)).putInt(l.size() * 16);
        for (int[] e : l) x.put((e.length > 2 && e[2] == 1 ? "01wb" : "00dc").getBytes(StandardCharsets.US_ASCII)).putInt(0x10).putInt(e[0]).putInt(e[1]); return x.array();
    }
}
