package com.monolith.f35b.os;

import com.monolith.f35b.war.Conf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Voices, songs and films that players say in their pocket computers. A file comes up piece by piece, each piece answered, is looked at beside the game and
 * kept by its sum among the files of the messages; the message then names it. Nobody is sent anything he has not asked for: the others fetch it when they press
 * Play or Download. For Telegram and Discord it is made into what they can show.
 */
final class Clips {
    /** What a player has brought up: "voice", "music", "video" or "gif", which is a film without a sound that goes round and round; its name, its sum, how large and how long it is. */
    record Held(String kind, String name, String sum, int size, int secs, Moving mv) {
        void into(CompoundTag m) { m.putString("fk", kind); m.putString("fn", name); m.putLong("fs", size); m.putInt("ft", secs); m.putString("fh", sum); m.putString("fo", name); m.putLong("fz", size); }
    }
    private static final int PIECE = OsServer.CLIP, VOICE = 1 << 20, SECONDS = 125, MUSIC = OsServer.CLIP_SONG, AT_ONCE = 12; private static final long HOUR = 160L << 20;
    private static final class Up { final int id, all; final String kind, name; final Path f; final RandomAccessFile out; int got; long at = System.currentTimeMillis(); Up(int id, int all, String kind, String name, Path f) throws IOException { this.id = id; this.all = all; this.kind = kind; this.name = name; this.f = f; out = new RandomAccessFile(f.toFile(), "rw"); out.setLength(0); } void drop() { try { out.close(); Files.deleteIfExists(f); } catch (IOException e) { /* it goes with the next cleaning */ } } }
    private static final Map<UUID, Up> UPS = new HashMap<>(); private static final Map<UUID, LinkedHashMap<String, Held>> HELD = new HashMap<>(); private static final Map<UUID, ArrayDeque<long[]>> BROUGHT = new HashMap<>();
    /** Films are turned one after another: the game needs the machine more. */
    private static final ExecutorService TURN = Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "monolith-films-out"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; });

    static int most() { return Math.max(0, Math.min(64, Conf.main.chat_file_mb)) << 20; }
    private static void tell(ServerPlayer p, int id, String key, Object v) { CompoundTag a = new CompoundTag(); a.putInt("id", id); if (v instanceof Integer i) a.putInt(key, i); else a.putString(key, String.valueOf(v)); OsServer.tell(p, "clip", a); }
    /** Why this file is not taken; nothing when it is. */
    private static String against(ServerPlayer p, String kind, String name, int all) {
        int most = most(); if (most == 0) return "off"; long now = System.currentTimeMillis(), sum = all; int cap = switch (kind) { case "voice" -> VOICE; case "music" -> Math.min(MUSIC, most); case "video", "gif" -> most; default -> 0; };
        if (cap == 0 || !(kind.equals("voice") || name.matches(kind.equals("music") ? Media.SOUND : Media.VIDEO))) return "kind"; if (all < 64 || all > cap) return "large"; if (UPS.size() >= AT_ONCE && !UPS.containsKey(p.getUUID())) return "busy";
        var q = BROUGHT.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()); while (!q.isEmpty() && now - q.peekFirst()[0] > 3_600_000) q.pollFirst(); for (long[] b : q) sum += b[1]; return sum > HOUR || q.size() >= 120 ? "much" : "";
    }
    /** A piece has come. The first one says what it is going to be. */
    static void up(ServerPlayer p, CompoundTag t) throws IOException {
        int id = t.getIntOr("id", 0), at = t.getIntOr("o", -1), all = t.getIntOr("all", 0); byte[] d = t.getByteArray("d").orElse(new byte[0]); UUID me = p.getUUID(); Up u = UPS.get(me);
        if (at == 0) {
            String kind = t.getStringOr("k", ""), name = name(t.getStringOr("n", "")), no = against(p, kind, name, all); if (u != null) { UPS.remove(me); u.drop(); u = null; } if (!no.isEmpty()) { tell(p, id, "no", no); return; }
            if (kind.equals("voice")) name = "voice " + p.getGameProfile().name() + " " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH-mm-ss")) + ".ogg"; Files.createDirectories(OsServer.files()); u = new Up(id, all, kind, name, OsServer.files().resolve(".up-" + me)); UPS.put(me, u);
        }
        if (u == null || u.id != id) return; if (at != u.got || d.length == 0 || d.length > PIECE || at + d.length > u.all) { UPS.remove(me); u.drop(); tell(p, id, "no", "net"); return; }
        u.out.write(d); u.got += d.length; u.at = System.currentTimeMillis(); if (u.got < u.all) { tell(p, id, "o", u.got); return; }
        UPS.remove(me); u.out.close(); Up x = u; MinecraftServer s = OsServer.server(); Path to = OsServer.files();
        OsServer.beside(() -> {
            Held h = null; String no = "bad";
            try { byte[] b = Files.readAllBytes(x.f); int secs = seconds(x.kind, b); if (secs < 0) no = "long"; else if (secs > 0) { String sum = Media.hash(b); Moving mv = x.kind.equals("gif") ? Moving.of(b, false, false) : null; if (x.kind.equals("gif") && mv == null) no = Fit.ffmpeg() ? "bad" : "tool"; else { Files.move(x.f, to.resolve(sum), StandardCopyOption.REPLACE_EXISTING); h = new Held(x.kind, x.name, sum, b.length, secs, mv); } } }
            catch (InterruptedException e) { no = "net"; } catch (IOException | RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] clip: " + e); no = "net"; } finally { try { Files.deleteIfExists(x.f); } catch (IOException e) { /* the next cleaning takes it */ } }
            Held got = h; String why = no; s.execute(() -> {
                if (OsServer.server() != s) return; ServerPlayer q = s.getPlayerList().getPlayer(me); if (got == null) { if (q != null) tell(q, id, "no", why); return; }
                var l = HELD.computeIfAbsent(me, k -> new LinkedHashMap<>()); l.remove(got.sum); l.put(got.sum, got); while (l.size() > 6) l.remove(l.keySet().iterator().next()); BROUGHT.computeIfAbsent(me, k -> new ArrayDeque<>()).addLast(new long[]{System.currentTimeMillis(), got.size}); if (q != null) tell(q, id, "h", got.sum);
            });
        });
    }
    /** Is it what it says it is? Its length in seconds then; 0 when not, -1 when it is a voice without an end. */
    private static int seconds(String kind, byte[] b) {
        try {
            if (kind.equals("voice")) { byte[] w = Fit.voice(b); if (w == null) return 0; int s = Math.max(1, (w.length - 44 + 16000) / 32000); return s > SECONDS ? -1 : s; }
            if (kind.equals("music")) { if (Fit.sound(b) == null) return 0; int ms = Media.millis(b); return ms >= 500 ? Math.max(1, ms / 1000) : 0; }
            return Fit.film(b) ? Math.max(1, Media.millis(b) / 1000) : 0;
        } catch (Fit.No e) { return -1; }
    }
    private static String name(String s) { s = OsServer.safe(s); return s.isEmpty() ? "file" : s; }
    /** A file this very player has brought up a moment ago. */
    static Held held(ServerPlayer p, String sum) { var l = HELD.get(p.getUUID()); Held h = l == null ? null : l.get(sum); return h != null && Files.isRegularFile(OsServer.files().resolve(h.sum)) ? h : null; }

    /** Gives it to the game's own thread as the messengers can show it: a voice and a song as they are, a film as an MP4 where this machine has the tool, otherwise the file itself. */
    static void out(Held h, Consumer<Bridge.Out> to) {
        MinecraftServer s = OsServer.server(); Path f = OsServer.files().resolve(h.sum); Runnable r = () -> {
            Bridge.Out o; try { o = shown(h.kind, h.name, Files.readAllBytes(f), h.secs); } catch (IOException e) { o = new Bridge.Out(h.kind, h.name, null, h.secs); }
            Bridge.Out made = o; s.execute(() -> { if (OsServer.server() == s) to.accept(made); });
        };
        if (h.kind.equals("video")) TURN.execute(r); else OsServer.beside(r);
    }
    /** The largest file that all of the messengers here take. */
    private static long fits() { return Math.min(48, Math.max(1, Bridge.set.discord_file_mb)) * 1_000_000L - 60_000; }
    static Bridge.Out shown(String kind, String name, byte[] b, int secs) {
        if (!kind.equals("video") || b.length <= fits() && !Fit.film(b)) return new Bridge.Out(kind, name, b, secs); String stem = name.lastIndexOf('.') > 0 ? name.substring(0, name.lastIndexOf('.')) : name;
        try { byte[] m = Fit.mp4(b, secs, fits()); if (m != null) return new Bridge.Out(kind, stem + ".mp4", m, secs); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] film for the messengers: " + e); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return new Bridge.Out(kind, name, b, secs);
    }
    /** A film from one messenger for another, off the game's thread already or on it: in its turn with the others. */
    static void turn(Runnable r) { TURN.execute(r); }

    static void tick() { long now = System.currentTimeMillis(); for (Iterator<Up> i = UPS.values().iterator(); i.hasNext(); ) { Up u = i.next(); if (now - u.at > 45_000) { i.remove(); u.drop(); } } }
    static void clear() { for (Up u : UPS.values()) u.drop(); UPS.clear(); HELD.clear(); BROUGHT.clear(); }
    private Clips() { }
}
