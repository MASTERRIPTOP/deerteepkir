package com.monolith.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What has happened in this world so far: which places have come to life, how the gates stand, who has taken what. Kept in the world's folder. */
public final class State {
    /** A place by its name: which of its marks are done, as a string of 0 and 1. */
    public Map<String, String> done = new HashMap<>();
    /** A gate: how many steps it has opened, and how many it is to open. */
    public Map<String, int[]> gates = new HashMap<>();
    public Map<String, Long> kit = new HashMap<>(), travel = new HashMap<>(), heal = new HashMap<>();
    public long vault;
    public boolean spawn;
    /** When the season began and when its vault was opened; who opened it in every season so far: "name day time". */
    public long season, won; public List<String> wins = new ArrayList<>();
    /** The bunker: when it opens next, until when it is open (0: shut), whether everybody has been told, and whether its guards and chests are still to be made new. */
    public long bunkerNext, bunkerUntil; public boolean bunkerWarned, bunkerLast, bunkerFresh;
    /** Which bunker is open or opens next, by its name for commands. */
    public String bunkerAt = "";
    /** The load from the sky: when the next falls, where the last lies and until when. */
    public long dropNext, dropUntil; public int[] dropAt;
    /** The sockets of the vault that are filled, as bits, and who has filled each of them. */
    public int locks; public String[] lockBy = {"", "", "", ""};
    /** Who was last seen with a key in his bag, and who has put one into the locks this season: the id of the man and his name. They and their allies are let into the Citadel. */
    public Map<String, String> holders = new HashMap<>(), brought = new HashMap<>();
    /** When a place was last made fresh, and when its machines were last put into its yards; and the hour the whole map was last made fresh at. */
    public Map<String, Long> filled = new HashMap<>(), parked = new HashMap<>(); public long fresh;
    /** Who has already seen the picture of all the keys in one hand, and in which season. */
    public Map<String, Long> seen = new HashMap<>();
    /** The edition of the plan this book was last kept under, and what still stands where it had it: "x y z" of people and signs that are to go. */
    public int edition; public List<String> gone = new ArrayList<>();

    static State now = new State();
    static boolean dirty;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    static Path dir(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith_world"); }
    static void load(MinecraftServer s) {
        now = new State(); dirty = false;
        try { Path f = dir(s).resolve("state.json"); if (Files.isRegularFile(f)) { State t = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), State.class); if (t != null) { if (t.holders == null) t.holders = new HashMap<>(); if (t.brought == null) t.brought = new HashMap<>(); if (t.done == null) t.done = new HashMap<>(); if (t.gates == null) t.gates = new HashMap<>(); if (t.wins == null) t.wins = new ArrayList<>(); if (t.kit == null) t.kit = new HashMap<>(); if (t.travel == null) t.travel = new HashMap<>(); if (t.heal == null) t.heal = new HashMap<>(); if (t.filled == null) t.filled = new HashMap<>(); if (t.parked == null) t.parked = new HashMap<>(); if (t.seen == null) t.seen = new HashMap<>(); if (t.gone == null) t.gone = new ArrayList<>(); if (t.bunkerAt == null) t.bunkerAt = ""; if (t.lockBy == null || t.lockBy.length != 4) t.lockBy = new String[]{"", "", "", ""}; now = t; } } }
        catch (Exception e) { System.err.println("[monolith_world] state.json: " + e); }
    }
    /**
     * A book kept under an older map counts the marks of a place in the order that map had them. The marks that are still there keep their word, new ones
     * are to be done yet, and whoever stood where nobody is to stand now is noted down, to be taken away when his chunk is loaded. True if there was any.
     */
    static boolean renew() {
        if (now.edition >= Planet.NOW) return false; boolean old = !now.done.isEmpty() || now.spawn; now.edition = Planet.NOW; dirty = true; if (!old) return false;
        for (Site x : Planet.get().layout.sites) {
            String was = now.done.get(x.id); if (was == null) continue; List<Mark> n = x.marks(), o = null; for (int ed = Planet.NOW - 1; ed >= 0 && o == null; ed--) { List<Mark> q = x.marks(ed); if (q.size() == was.length()) o = q; }
            if (o == null) { if (was.length() != n.size()) now.done.remove(x.id); continue; }
            Map<String, Integer> at = new HashMap<>(); for (int i = 0; i < o.size(); i++) at.put(o.get(i).toString(), i);
            StringBuilder d = new StringBuilder(); for (Mark m : n) { Integer i = at.remove(m.toString()); d.append(i == null ? '0' : was.charAt(i)); }
            for (int i : at.values()) { Mark m = o.get(i); if (was.charAt(i) == '1' && (m.kind.equals("npc") || m.kind.equals("garrison"))) now.gone.add(m.kind + " " + m.x + " " + m.y + " " + m.z); }
            now.done.put(x.id, d.toString());
        }
        return true;
    }
    static void save(MinecraftServer s) {
        if (!dirty) return;
        try { Path d = dir(s); Files.createDirectories(d); Path tmp = d.resolve("state.tmp"); Files.writeString(tmp, GSON.toJson(now), StandardCharsets.UTF_8); Files.move(tmp, d.resolve("state.json"), StandardCopyOption.REPLACE_EXISTING); dirty = false; }
        catch (Exception e) { System.err.println("[monolith_world] state.json: " + e); }
    }
}
