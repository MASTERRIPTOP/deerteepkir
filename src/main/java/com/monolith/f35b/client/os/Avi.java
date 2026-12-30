package com.monolith.f35b.client.os;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** The outside of a film of this game: an AVI of JPEG pictures without sound. A head of fixed length, the pictures, the list of where they lie. */
final class Avi {
    static final int HEAD = 224, MOVI = 220;
    private Avi() { }
    /** @param n pictures @param each thousandths of a millisecond between two of them @param largest bytes of the largest one @param end where the pictures end @param all length of the file @param ms length of the film */
    static byte[] head(int n, int each, int w, int h, int largest, long end, long all, long ms) {
        ByteBuffer b = ByteBuffer.allocate(HEAD).order(ByteOrder.LITTLE_ENDIAN); java.util.function.Consumer<String> four = s -> b.put(s.getBytes(StandardCharsets.US_ASCII));
        four.accept("RIFF"); b.putInt((int) (all - 8)); four.accept("AVI ");
        four.accept("LIST"); b.putInt(192); four.accept("hdrl");
        four.accept("avih"); b.putInt(56).putInt(each).putInt((int) Math.min(Integer.MAX_VALUE, (end - HEAD) * 1000L / Math.max(1, ms))).putInt(0).putInt(0x10).putInt(n).putInt(0).putInt(1).putInt(largest).putInt(w).putInt(h).putInt(0).putInt(0).putInt(0).putInt(0);
        four.accept("LIST"); b.putInt(116); four.accept("strl");
        four.accept("strh"); b.putInt(56); four.accept("vids"); four.accept("MJPG"); b.putInt(0).putShort((short) 0).putShort((short) 0).putInt(0).putInt(each).putInt(1_000_000).putInt(0).putInt(n).putInt(largest).putInt(-1).putInt(0).putShort((short) 0).putShort((short) 0).putShort((short) w).putShort((short) h);
        four.accept("strf"); b.putInt(40).putInt(40).putInt(w).putInt(h).putShort((short) 1).putShort((short) 24); four.accept("MJPG"); b.putInt(w * h * 3).putInt(0).putInt(0).putInt(0).putInt(0);
        four.accept("LIST"); b.putInt((int) (end - MOVI)); four.accept("movi");
        return b.array();
    }
    /** What stands before every picture: its length. */
    static byte[] mark(int n) { return ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).put("00dc".getBytes(StandardCharsets.US_ASCII)).putInt(n).array(); }
    /** @param l for every picture: how far behind {@link #MOVI} it begins, and its length */
    static byte[] index(List<int[]> l) {
        ByteBuffer x = ByteBuffer.allocate(8 + l.size() * 16).order(ByteOrder.LITTLE_ENDIAN); x.put("idx1".getBytes(StandardCharsets.US_ASCII)).putInt(l.size() * 16);
        for (int[] e : l) x.put("00dc".getBytes(StandardCharsets.US_ASCII)).putInt(0x10).putInt(e[0]).putInt(e[1]); return x.array();
    }
}
