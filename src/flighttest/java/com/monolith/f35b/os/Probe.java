package com.monolith.f35b.os;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Map;

/** Hands of the tests inside the network of the computers. */
public final class Probe {
    /** A film or a song as the computers of the mod play it. */
    public static byte[] made(String kind, String name, byte[] raw) throws Exception { try { return Fit.make(kind, name, raw).data(); } catch (Fit.No e) { throw new java.io.IOException(e.why); } }
    /** What stands on the shelf of the server: kind, name, whether its file is here. And the same after it has been written down and read again. */
    public static List<String> shelf(boolean again) {
        if (again) { Shelf.save(); Shelf.load(); }
        try { var f = Shelf.class.getDeclaredField("ALL"); f.setAccessible(true); List<String> l = new java.util.ArrayList<>(); for (CompoundTag c : (List<CompoundTag>) f.get(null)) { String h = c.getStringOr("fh", ""); l.add(c.getStringOr("k", "") + "|" + c.getStringOr("n", "") + "|" + c.getStringOr("by", "") + "|" + (h.isEmpty() ? "none" : java.nio.file.Files.isRegularFile(OsServer.files().resolve(h)) ? "here" : "gone") + "|" + c.getStringOr("e", "")); } return l; } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
    }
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
    // ------------------------------------------------------------------ the bridge
    public static String code(String what) { return Bridge.issue(what, 10); }
    /** A camera of his that keeps watch. */
    @SuppressWarnings("unchecked")
    public static void camera(ServerPlayer who, net.minecraft.core.BlockPos at, float yaw) { OsServer.camera(who, at, yaw); try { var f = OsServer.class.getDeclaredField("CAMS"); f.setAccessible(true); var l = (List<CompoundTag>) f.get(null); l.get(l.size() - 1).putBoolean("al", true); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    /** One picture out of a film that went to a messenger, to look at; nothing when this machine cannot. */
    public static byte[] frame(byte[] film) {
        try { var d = java.nio.file.Files.createTempDirectory("frame"); var a = d.resolve("a.mp4"); var b = d.resolve("b.png"); java.nio.file.Files.write(a, film); Process p = new ProcessBuilder("ffmpeg", "-loglevel", "error", "-y", "-ss", "1", "-i", a.toString(), "-frames:v", "1", b.toString()).start(); p.waitFor(20, java.util.concurrent.TimeUnit.SECONDS); return java.nio.file.Files.isRegularFile(b) ? java.nio.file.Files.readAllBytes(b) : new byte[0]; }
        catch (java.io.IOException | InterruptedException e) { return new byte[0]; }
    }
    public static byte[] small(byte[] jpg) { return Shrink.letter(jpg, 20000); }
    public static void tripod(ServerPlayer who, net.minecraft.core.BlockPos at, float yaw) { OsServer.camera(who, at, yaw, true); }
    public static String bridge() { return Bridge.status(); }
    public static boolean english(String s) { return Talk.lang(s).equals("en"); }
    private static String[] until(Bridge.Bot b) throws InterruptedException { b.begin(); for (int i = 0; i < 300 && (b.trouble() == null || b.trouble()[0].contains("связи")); i++) Thread.sleep(100); String[] t = b.trouble(); b.end(100); return t == null ? new String[]{"nothing", "nothing"} : t; }
    /** With keys that do not fit at the real doors: does the real Telegram, the real Discord and its real gateway understand us so far that they say no? Nothing else is said there. */
    public static String[] doors(String tg, String dc, String withGateway) throws InterruptedException {
        Bridge.Settings s = new Bridge.Settings(); s.telegram_token = tg; s.discord_token = dc; String a = until(new Tg(s))[1], b = until(new Dc(s))[1]; s.discord_api = withGateway; return new String[]{a, b, until(new Dc(s))[1]};
    }
    private static void pass(net.minecraft.server.MinecraftServer server, ServerPlayer who, Voice.Up u) { server.execute(() -> { try { var m = Voice.class.getDeclaredMethod("pass", ServerPlayer.class, Voice.Up.class); m.setAccessible(true); m.invoke(null, who, u); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }); }
    public static void tune(ServerPlayer p, String f) { try { var m = OsServer.class.getDeclaredMethod("man", ServerPlayer.class); m.setAccessible(true); ((CompoundTag) m.invoke(null, p)).putString("freq", f); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    /** As if this player's own computer had asked the server. */
    public static void ask(ServerPlayer who, String op, CompoundTag t) { try { var m = OsServer.class.getDeclaredMethod("hear", ServerPlayer.class, String.class, CompoundTag.class); m.setAccessible(true); m.invoke(null, who, op, t); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    private static CompoundTag man(ServerPlayer p) { try { var m = OsServer.class.getDeclaredMethod("man", ServerPlayer.class); m.setAccessible(true); return (CompoundTag) m.invoke(null, p); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); } }
    /** Up to when the server takes this talk as read by him. */
    public static long read(ServerPlayer p, String ch) { return man(p).getCompoundOrEmpty("read").getLongOr(ch, 0); }
    /** Something that came for him when he was not here: laid by as the server lays it by. */
    public static void away(ServerPlayer p, String op, CompoundTag t, long time) { CompoundTag a = new CompoundTag(); a.putString("op", op); a.put("t", t); a.putLong("time", time); CompoundTag m = man(p); var l = m.getListOrEmpty("away"); l.add(a); m.put("away", l); }
    /** How large a picture lies on the server under this sum, or -1. */
    public static long picture(String sum) { try { var m = OsServer.class.getDeclaredMethod("pictures"); m.setAccessible(true); var f = ((java.nio.file.Path) m.invoke(null)).resolve(sum); return java.nio.file.Files.isRegularFile(f) ? java.nio.file.Files.size(f) : -1; } catch (ReflectiveOperationException | java.io.IOException e) { throw new IllegalStateException(e); } }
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
