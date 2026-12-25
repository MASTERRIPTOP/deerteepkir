package com.monolith.f35b.os;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

/** Hands of the tests inside the network of the computers. */
public final class Probe {
    public static String turn(String text, String from) { return Talk.turn(text, from); }
    public static String lang(String s) { return Talk.lang(s); }
    /** Voice of somebody else: 24 kHz, one channel; goes the way of a real packet, forty milliseconds in each. Blocks as long as he speaks. */
    public static int speak(net.minecraft.server.MinecraftServer server, ServerPlayer who, int mode, short[] pcm) {
        try {
            var enc = new com.monolith.f35b.lib.opus.OpusEncoder(24000, 1, com.monolith.f35b.lib.opus.OpusApplication.OPUS_APPLICATION_VOIP); enc.setBitrate(26000); enc.setComplexity(4); int n = 0; long at = System.nanoTime();
            for (int i = 0; i + 960 <= pcm.length; i += 960) {
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); for (int k = 0; k < 2; k++) { byte[] b = new byte[400]; int m = enc.encode(pcm, i + k * 480, 480, b, 0, b.length); o.write(m >> 8); o.write(m); o.write(b, 0, m); }
                pass(server, who, new Voice.Up(mode, n++, o.toByteArray())); long to = at + n * 40_000_000L; while (System.nanoTime() < to) Thread.sleep(2);
            }
            pass(server, who, new Voice.Up(mode, n, new byte[0])); return n;
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
    private static void pass(net.minecraft.server.MinecraftServer server, ServerPlayer who, Voice.Up u) { server.execute(() -> { try { var m = Voice.class.getDeclaredMethod("pass", ServerPlayer.class, Voice.Up.class); m.setAccessible(true); m.invoke(null, who, u); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); }
    public static void tune(ServerPlayer p, String f) { try { var m = OsServer.class.getDeclaredMethod("man", ServerPlayer.class); m.setAccessible(true); ((CompoundTag) m.invoke(null, p)).putString("freq", f); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    /** A message from somebody who is not here. */
    @SuppressWarnings("unchecked")
    public static void message(ServerPlayer to, String by, String text) {
        try {
            var next = OsServer.class.getDeclaredField("next"); next.setAccessible(true); long id = next.getLong(null); next.setLong(null, id + 1); CompoundTag m = new CompoundTag(); m.putLong("id", id); m.putString("ch", "all"); m.putString("who", "00000000-0000-0000-0000-0000000000aa"); m.putString("by", by); m.putString("text", text); m.putLong("time", System.currentTimeMillis()); m.putString("lang", Talk.lang(text));
            var chat = OsServer.class.getDeclaredField("CHAT"); chat.setAccessible(true); ((Map<String, ArrayDeque<CompoundTag>>) chat.get(null)).computeIfAbsent("all", k -> new ArrayDeque<>()).addLast(m); OsServer.tell(to, "msg", m.copy());
            var tr = OsServer.class.getDeclaredMethod("translate", CompoundTag.class, List.class); tr.setAccessible(true); tr.invoke(null, m, List.of(to));
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
}
