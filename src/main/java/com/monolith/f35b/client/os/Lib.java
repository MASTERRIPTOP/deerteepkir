package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;

/**
 * The songs and the films of everybody: what was put into the common chat, here or in Telegram or in Discord, and what the radio and the television of the
 * server play. Pressed, it comes from the server and plays; the player goes on with the next one by itself.
 */
public final class Lib {
    /** @param id its number on the shelf of the server, 0 for one of the radio  @param hash the sum of what plays, empty while the server has not made it ready */
    public record One(long id, boolean film, String name, String by, String via, int secs, long size, String hash, String file, String wrong, boolean mine) { }
    public static List<One> all = List.of(); private static long rev = -1, asked; public static boolean tool = true, out, heard;
    /** What is on its way to be played, and among what. */
    private static One want, plays; private static List<One> among = List.of(); private static long since; private static boolean keep;

    static void ask() { long now = System.currentTimeMillis(); if (now - asked > 2500) { asked = now; Os.send("shelf", "r", rev); } }
    static void hear(String op, CompoundTag t) {
        if (op.equals("shelf")) { heard = true; rev = t.getLongOr("r", 0); tool = t.getBooleanOr("tool", true); out = t.getBooleanOr("out", false); List<One> l = new ArrayList<>(); ListTag a = t.getListOrEmpty("all"); for (int i = 0; i < a.size(); i++) l.add(of(a.getCompoundOrEmpty(i))); all = List.copyOf(l); return; }
        One o = of(t); List<One> l = new ArrayList<>(all); for (int i = 0; i < l.size(); i++) if (l.get(i).id == o.id) l.set(i, o); all = List.copyOf(l);
        if (want != null && want.id == o.id) { if (!o.wrong.isEmpty() && o.hash.isEmpty()) { want = null; Os.note(Saved.why(o.wrong)); } else want = o; }
    }
    private static One of(CompoundTag c) { String n = c.getStringOr("n", "?"); int dot = n.lastIndexOf('.'); return new One(c.getLongOr("id", 0), c.getStringOr("k", "").equals("video"), (dot > 0 ? n.substring(0, dot) : n).replace('_', ' ').strip(), c.getStringOr("by", ""), c.getStringOr("via", ""), c.getIntOr("s", 0), c.getLongOr("z", 0), c.getStringOr("fh", ""), c.getStringOr("fo", n), c.getStringOr("e", ""), c.getBooleanOr("my", false)); }
    /** Everything of one kind, the newest first, and after it what the stations play. */
    static List<One> list(boolean film, String find) {
        List<One> l = new ArrayList<>(); for (One o : all) if (o.film == film) l.add(o); for (Media.Station s : Os.stations) if (s.tv() == film) for (Media.Track t : s.tracks()) { String n = Os.title(t), h = t.hash(); if (l.stream().noneMatch(o -> o.hash.equals(h))) l.add(new One(0, film, n, Os.name(s), "", t.ms() / 1000, t.size(), h, n + (film ? ".avi" : h.endsWith(".ogg") ? ".ogg" : ".mp3"), "", false)); }
        if (!find.isBlank()) { String f = find.toLowerCase(java.util.Locale.ROOT); l.removeIf(o -> !o.name.toLowerCase(java.util.Locale.ROOT).contains(f) && !o.by.toLowerCase(java.util.Locale.ROOT).contains(f)); } return l;
    }
    static boolean same(One a, One b) { return a != null && b != null && (a.id > 0 ? a.id == b.id : a.hash.equals(b.hash)); }
    public static boolean plays(One o) { return same(o, plays) && Cast.song != null && Cast.song.equals(path(plays)); }
    public static boolean waits(One o) { return same(o, want); }
    /** From 0 to 1 while it comes; nothing yet while the server still makes it ready. */
    static float coming() { return want == null || want.hash.isEmpty() ? 0 : Math.max(0, Store.progress(want.hash)); }
    /** Where it lies here once it has come. */
    private static Path path(One o) { return Store.cache().resolve(o.hash.startsWith("res:") ? "jar-" + o.hash.substring(4).replace('/', '-') : o.hash); }

    public static void play(One o, List<One> l) { if (plays(o)) { if (Cast.playing()) Cast.pause(); else Cast.go(Cast.at()); return; } want = o; among = l; keep = false; since = System.currentTimeMillis(); fetch(); }
    /** Into his own files. */
    public static void save(One o) { want = o; among = List.of(); keep = true; since = System.currentTimeMillis(); fetch(); }
    private static void fetch() { if (want.hash.isEmpty()) Os.send("shelf.get", "id", want.id); else Store.get(want.hash); }
    /** The one before it or after it. Only what the player took from here. */
    static boolean skip(int d) { if (plays == null || among.size() < 2 || Cast.song == null || !Cast.song.equals(path(plays))) return false; int i = 0; for (int k = 0; k < among.size(); k++) if (same(among.get(k), plays)) i = k; List<One> l = among; play(l.get(Math.floorMod(i + (Cast.shuffle ? 1 + (int) (Math.random() * (l.size() - 1)) : d), l.size())), l); return true; }
    static void tick() {
        if (want == null) return; if (System.currentTimeMillis() - since > 480_000) { want = null; Os.note(L("Сервер так и не прислал файл", "The server never sent the file")); return; } if (want.hash.isEmpty()) return;
        byte[] b = Store.get(want.hash); if (b == null) return; One o = want; boolean mine = keep; List<One> l = among; want = null;
        Store.WORK.execute(() -> {
            try {
                if (mine) { Path d = Store.media().resolve(o.film ? "video" : "music"), f = Media.place(d, clean(o.file)); Files.createDirectories(d); Files.write(f, b); net.minecraft.client.Minecraft.getInstance().execute(() -> Os.note(L("Теперь лежит в «Моём»: ", "It is among my own now: ") + Media.title(f))); return; }
                Path f = path(o); if (!Files.isRegularFile(f) || Files.size(f) != b.length) { Files.createDirectories(Store.cache()); Files.write(f, b); }
                net.minecraft.client.Minecraft.getInstance().execute(() -> { plays = o; among = l; Cast.called(f, o.name); Cast.play(f, List.of(f)); });
            } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] library: " + e); net.minecraft.client.Minecraft.getInstance().execute(() -> Os.note(Saved.why("disk"))); }
        });
    }
    private static String clean(String n) { n = n.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(); while (n.startsWith(".")) n = n.substring(1); return n.isEmpty() ? "file" : n; }
    static boolean saved(One o) { if (o.hash.isEmpty()) return false; try { return Files.isRegularFile(Media.place(Store.media().resolve(o.film ? "video" : "music"), clean(o.file))); } catch (RuntimeException e) { return false; } }
    static void leave() { all = List.of(); rev = -1; asked = 0; want = plays = null; among = List.of(); heard = false; }
    private Lib() { }
}
