package com.monolith.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
    /** The load from the sky: when the next falls, where the last lies and until when. */
    public long dropNext, dropUntil; public int[] dropAt;

    static State now = new State();
    static boolean dirty;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    static Path dir(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith_world"); }
    static void load(MinecraftServer s) {
        now = new State(); dirty = false;
        try { Path f = dir(s).resolve("state.json"); if (Files.isRegularFile(f)) { State t = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), State.class); if (t != null) { if (t.done == null) t.done = new HashMap<>(); if (t.gates == null) t.gates = new HashMap<>(); if (t.wins == null) t.wins = new ArrayList<>(); if (t.kit == null) t.kit = new HashMap<>(); if (t.travel == null) t.travel = new HashMap<>(); if (t.heal == null) t.heal = new HashMap<>(); now = t; } } }
        catch (Exception e) { System.err.println("[monolith_world] state.json: " + e); }
    }
    static void save(MinecraftServer s) {
        if (!dirty) return;
        try { Path d = dir(s); Files.createDirectories(d); Path tmp = d.resolve("state.tmp"); Files.writeString(tmp, GSON.toJson(now), StandardCharsets.UTF_8); Files.move(tmp, d.resolve("state.json"), StandardCopyOption.REPLACE_EXISTING); dirty = false; }
        catch (Exception e) { System.err.println("[monolith_world] state.json: " + e); }
    }
}
