package com.monolith.f35b.os;

import com.monolith.f35b.war.Conf;
import com.monolith.f35b.suit.Staff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The shelf of the whole server: every song and every film that was put into the common chat, in the game, in Telegram or in Discord. A talk forgets what
 * was said long ago, the shelf does not. What came from outside is fetched and made ready at once, one thing after another, so that it plays the moment
 * somebody presses it, and is still here when the messenger has long let go of it.
 */
final class Shelf {
    private static final List<CompoundTag> ALL = new ArrayList<>(); private static final int MOST = 500; private static long next = 1, rev = 1; private static boolean dirty, busy; private static long rest;
    /** Who waits for what is being made ready. */
    private static final Map<Long, Set<UUID>> WAIT = new HashMap<>();

    private static Path file() { return OsServer.server().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_os").resolve("shelf.dat"); }
    static void load() {
        clear(); try { if (!Files.isRegularFile(file())) return; CompoundTag t = NbtIo.readCompressed(file(), NbtAccounter.unlimitedHeap()); ListTag l = t.getListOrEmpty("all"); for (int i = 0; i < l.size(); i++) ALL.add(l.getCompoundOrEmpty(i)); next = Math.max(1, t.getLongOr("next", 1)); rev = System.currentTimeMillis(); } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] shelf: " + e); }
    }
    static void save() {
        if (!dirty || OsServer.server() == null) return; CompoundTag t = new CompoundTag(); ListTag l = new ListTag(); for (CompoundTag c : ALL) l.add(c.copy()); t.put("all", l); t.putLong("next", next);
        try { Files.createDirectories(file().getParent()); Path tmp = file().resolveSibling("shelf.tmp"); NbtIo.writeCompressed(t, tmp); Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (IOException e) { System.err.println("[monolith_f35b] shelf: " + e); }
    }
    static void clear() { ALL.clear(); WAIT.clear(); next = 1; rev = 1; dirty = busy = false; rest = 0; }
    private static void touch() { dirty = true; rev++; }
    /** The sums of the files that stand on it: nobody throws those away. */
    static Set<String> kept() { Set<String> s = new HashSet<>(); for (CompoundTag c : ALL) { String h = c.getStringOr("fh", ""); if (!h.isEmpty()) s.add(h); } return s; }

    /** A message of the common chat: if a song or a film came with it, it goes on the shelf too. */
    static void said(CompoundTag m) {
        String k = m.getStringOr("fk", ""); if (!k.equals("music") && !k.equals("video")) return; String h = m.getStringOr("fh", ""), r = m.getStringOr("fr", ""); if (h.isEmpty() && r.isEmpty()) return;
        if (!h.isEmpty() && ALL.removeIf(c -> h.equals(c.getStringOr("fh", "")))) touch();                                  // put in again: it goes to the top
        CompoundTag c = new CompoundTag(); c.putLong("id", next++); c.putString("k", k); c.putString("n", m.getStringOr("fn", "?")); c.putString("by", m.getStringOr("by", "?")); c.putString("who", m.getStringOr("who", "")); c.putString("via", m.getStringOr("via", "")); c.putLong("t", System.currentTimeMillis()); c.putInt("s", m.getIntOr("ft", 0)); c.putLong("z", m.getLongOr("fs", 0));
        c.putLong("msg", m.getLongOr("id", 0)); if (!r.isEmpty()) c.putString("fr", r); if (!h.isEmpty()) ready(c, h, m.getStringOr("fo", m.getStringOr("fn", "?")), m.getLongOr("fz", 0)); ALL.add(c); while (ALL.size() > MOST) ALL.remove(0); touch();
    }
    private static void ready(CompoundTag c, String h, String o, long z) { c.putString("fh", h); c.putString("fo", o); c.putLong("fz", z); c.remove("e"); }
    private static CompoundTag of(long id) { for (CompoundTag c : ALL) if (c.getLongOr("id", 0) == id) return c; return null; }
    /** One that lies here ready to be played, null when there is none of this number. */
    static CompoundTag whole(long id) { CompoundTag c = of(id); return c == null || !here(c) ? null : c; }
    private static boolean here(CompoundTag c) { String h = c.getStringOr("fh", ""); return h.matches("[0-9a-f]{40}") && Files.isRegularFile(OsServer.files().resolve(h)); }

    /** Once a second. Fetches what is not here yet, and when there is too much of it lets the oldest go. */
    static void tick() {
        if (busy || System.currentTimeMillis() < rest) return;
        for (int i = ALL.size() - 1; i >= 0; i--) { CompoundTag c = ALL.get(i); if (!here(c) && !c.getStringOr("fr", "").isEmpty() && (c.getStringOr("e", "").isEmpty() || WAIT.containsKey(c.getLongOr("id", 0)))) { bring(c); return; } }
        long most = Math.max(1, Conf.main.media_shelf_gb) * (1L << 30), all = 0; for (int i = ALL.size() - 1; i >= 0; i--) { all += ALL.get(i).getLongOr("fz", 0); if (all > most) { ALL.subList(0, i + 1).clear(); touch(); break; } }
        rest = System.currentTimeMillis() + 4000;
    }
    private static void bring(CompoundTag c) {
        busy = true; MinecraftServer s = OsServer.server(); long id = c.getLongOr("id", 0); String kind = c.getStringOr("k", ""), name = c.getStringOr("n", ""), ref = c.getStringOr("fr", "");
        OsServer.beside(() -> {
            String h = "", o = name, wrong = ""; long z = 0;
            try { Fit.Made m = Fit.make(kind, name, Bridge.fetch(ref, 20L << 20)); h = Media.hash(m.data()); o = m.name(); z = m.data().length; Files.createDirectories(OsServer.files()); Path f = OsServer.files().resolve(h); if (!Files.isRegularFile(f)) Files.write(f, m.data()); }
            catch (Fit.No e) { wrong = e.why; } catch (IOException e) { String why = String.valueOf(e.getMessage()); wrong = List.of("big", "gone", "off").contains(why) ? why : "net"; } catch (InterruptedException e) { wrong = "net"; } catch (RuntimeException | LinkageError e) { wrong = "bad"; System.err.println("[monolith_f35b] shelf: " + e); }
            String sum = h, out = o, e = wrong; long size = z;
            s.execute(() -> {
                if (OsServer.server() != s) return; busy = false; CompoundTag q = of(id); if (q == null) return;
                if (e.isEmpty()) { ready(q, sum, out, size); OsServer.ready(q.getLongOr("msg", 0), sum, out, size); } else { int n = q.getIntOr("try", 0) + 1; q.putInt("try", n); boolean again = (e.equals("net") || e.equals("off") || e.equals("tool")) && n < 4; if (!again) q.putString("e", e); rest = System.currentTimeMillis() + (again ? 20_000L * n : 500); if (again && !WAIT.containsKey(id)) return; if (again) q.putString("e", e); }
                touch(); var w = WAIT.remove(id); if (w != null) for (UUID u : w) { ServerPlayer p = s.getPlayerList().getPlayer(u); if (p != null) got(p, q); }
            });
        });
    }

    // ------------------------------------------------------------------ what is asked
    private static CompoundTag shown(ServerPlayer p, CompoundTag c) { CompoundTag t = c.copy(); t.remove("fr"); t.remove("who"); t.remove("msg"); t.remove("try"); if (!here(c)) { t.remove("fh"); t.remove("fz"); } if (mine(p, c)) t.putBoolean("my", true); return t; }
    private static boolean mine(ServerPlayer p, CompoundTag c) { return c.getStringOr("who", "").equals(p.getStringUUID()) || Staff.commander(p); }
    private static void got(ServerPlayer p, CompoundTag c) { OsServer.tell(p, "shelf.got", shown(p, c)); }
    static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("shelf")) return false; CompoundTag c = of(t.getLongOr("id", 0));
        switch (op) {
            case "shelf" -> { if (t.getLongOr("r", -1) == rev) return true; CompoundTag a = new CompoundTag(); ListTag l = new ListTag(); for (int i = ALL.size() - 1, n = 0; i >= 0 && n < 400; i--, n++) l.add(shown(p, ALL.get(i))); a.put("all", l); a.putLong("r", rev); a.putBoolean("tool", Fit.ffmpeg()); a.putBoolean("out", Bridge.heardOutside("all")); OsServer.tell(p, "shelf", a); }
            case "shelf.get" -> { if (c == null) return true; if (here(c)) { got(p, c); return true; } if (c.getStringOr("fr", "").isEmpty()) { c.putString("e", "gone"); got(p, c); return true; } c.remove("e"); WAIT.computeIfAbsent(c.getLongOr("id", 0), k -> new HashSet<>()).add(p.getUUID()); rest = 0; }
            case "shelf.del" -> { if (c != null && mine(p, c)) { ALL.remove(c); touch(); } }
            case "shelf.air" -> {                                                                                            // onto the radio of the server, or its television
                if (c == null || !here(c)) return true; if (!Staff.commander(p)) { OsServer.note(p, "В эфир ставит командир сервера", "The commander of the server puts things on the air"); return true; } boolean tv = c.getStringOr("k", "").equals("video"); String st = OsServer.safe(t.getStringOr("s", ""));
                try { Path root = tv ? Media.tv() : Media.radio(), dir = st.isEmpty() ? root : Media.place(root, st); Files.createDirectories(dir); Path to = Media.place(dir, OsServer.safe(c.getStringOr("fo", "track"))); Files.copy(OsServer.files().resolve(c.getStringOr("fh", "")), to, StandardCopyOption.REPLACE_EXISTING); OsServer.fresh(); OsServer.note(p, "В эфире: " + Media.title(to), "On the air: " + Media.title(to)); }
                catch (IOException | RuntimeException e) { OsServer.note(p, "Не вышло поставить в эфир", "It could not be put on the air"); System.err.println("[monolith_f35b] shelf: " + e); }
            }
            default -> { }
        }
        return true;
    }
    private Shelf() { }
}
