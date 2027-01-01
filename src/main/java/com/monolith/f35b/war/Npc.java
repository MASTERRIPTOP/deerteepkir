package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Staff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * How the soldiers nobody plays fight: npc.json in the folder of the settings, the window «НПС» of the pocket computer for whoever commands the server, and
 * /monolith npc. Four levels, each for one kind of men: raiders and foreign garrisons, the army of the Monolith, and the men who serve a player.
 */
public final class Npc {
    /**
     * @param spread how far their bullets stray, 1 a good shot  @param react ticks before the first burst at somebody new
     * @param nade ticks between two grenades of one man, 0 none  @param call how far their shout is heard, metres
     */
    public record Level(String id, double health, int armour, double spread, int react, double sight, double speed, int nade, int call, boolean cover, boolean flank) { }
    public static final Level EASY = new Level("easy", 0.5, 2, 2.4, 28, 0.75, 0.95, 0, 14, false, false), NORMAL = new Level("normal", 0.7, 4, 1.5, 15, 1, 1, 480, 28, true, false),
            HARD = new Level("hard", 0.95, 7, 1.2, 10, 1.1, 1.04, 340, 40, true, true), CORE = new Level("hardcore", 1.25, 9, 1, 7, 1.25, 1.08, 260, 55, true, true);
    public static final List<Level> LEVELS = List.of(EASY, NORMAL, HARD, CORE);

    public static final class Main {
        /** easy, normal, hard or hardcore. */
        public String raiders = "normal", monolith = "hardcore", own = "normal";
        /** On top of the level: how many men a base has, what they stand, how well they aim, how far they see. 1 is as it is meant. */
        public double numbers = 1, health = 1, aim = 1, sight = 1;
        /** Seconds until a fallen man is replaced while his flag stands. */
        public int reinforce_seconds = 60;
        public boolean grenades = true, medics = true, patrols = true, officers = true, heavies = true, loot = true;
        /** The Warden of the Monolith: whether he is there at all, and what he stands compared with the level. */
        public boolean warden = true; public double warden_health = 1;
        public int edition = 1;
    }
    public static Main now = new Main();
    /** Goes up with every change: the men look at their level again. */
    public static volatile int turn;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path file() { return Conf.dir().resolve("npc.json"); }

    static void load(List<String> bad) {
        try {
            Path f = file();
            if (Files.isRegularFile(f)) { Main m = GSON.fromJson(Files.readString(f), Main.class); if (m != null) now = m; } else { now = new Main(); save(); }
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] npc.json: " + e); bad.add("npc.json"); now = new Main(); }
        tidy(); turn++;
    }
    private static void tidy() {
        Main m = now; if (find(m.raiders) == null) m.raiders = "normal"; if (find(m.monolith) == null) m.monolith = "hardcore"; if (find(m.own) == null) m.own = "normal";
        m.numbers = in(m.numbers, 0.25, 3); m.health = in(m.health, 0.25, 5); m.aim = in(m.aim, 0.25, 4); m.sight = in(m.sight, 0.4, 2); m.warden_health = in(m.warden_health, 0.25, 5); m.reinforce_seconds = Math.max(5, Math.min(3600, m.reinforce_seconds));
    }
    private static double in(double v, double a, double b) { return Double.isFinite(v) ? Math.max(a, Math.min(b, v)) : 1; }
    private static void save() { try { Files.createDirectories(Conf.dir()); Files.write(file(), GSON.toJson(now).getBytes(StandardCharsets.UTF_8)); } catch (IOException e) { System.err.println("[monolith_f35b] npc.json: " + e); } }

    public static Level find(String id) { for (Level l : LEVELS) if (l.id.equals(id)) return l; return null; }
    /** @param own what a garrison has been told for itself, "" for what holds for all of its kind  @param army whose uniform it wears */
    public static Level of(boolean hostile, String army, String own) {
        boolean cap = own.startsWith("max_"); Level l = own.isEmpty() ? null : find(cap ? own.substring(4) : own), set = find(!hostile ? now.own : army.equals("mono") ? now.monolith : now.raiders); if (set == null) set = NORMAL;
        return l == null ? set : cap && LEVELS.indexOf(set) < LEVELS.indexOf(l) ? set : l;
    }

    // ------------------------------------------------------------------ the window and the commands
    public static final List<String> KNOBS = List.of("raiders", "monolith", "own", "numbers", "health", "aim", "sight", "reinforce_seconds", "grenades", "medics", "patrols", "officers", "heavies", "loot", "warden", "warden_health");
    /** @return what has been set, in words, or null when there is no such knob or no such value */
    static String set(String k, String v) {
        try {
            switch (k) {
                case "raiders", "monolith", "own" -> { if (find(v) == null) return null; if (k.equals("raiders")) now.raiders = v; else if (k.equals("monolith")) now.monolith = v; else now.own = v; }
                case "numbers" -> now.numbers = Double.parseDouble(v); case "health" -> now.health = Double.parseDouble(v); case "aim" -> now.aim = Double.parseDouble(v); case "sight" -> now.sight = Double.parseDouble(v); case "warden_health" -> now.warden_health = Double.parseDouble(v);
                case "reinforce_seconds" -> now.reinforce_seconds = (int) Double.parseDouble(v);
                case "grenades" -> now.grenades = Boolean.parseBoolean(v); case "medics" -> now.medics = Boolean.parseBoolean(v); case "patrols" -> now.patrols = Boolean.parseBoolean(v); case "officers" -> now.officers = Boolean.parseBoolean(v);
                case "heavies" -> now.heavies = Boolean.parseBoolean(v); case "loot" -> now.loot = Boolean.parseBoolean(v); case "warden" -> now.warden = Boolean.parseBoolean(v);
                default -> { return null; }
            }
        } catch (NumberFormatException e) { return null; }
        tidy(); save(); turn++; return k + " = " + get(k);
    }
    static String get(String k) {
        Main m = now;
        return switch (k) { case "raiders" -> m.raiders; case "monolith" -> m.monolith; case "own" -> m.own; case "numbers" -> num(m.numbers); case "health" -> num(m.health); case "aim" -> num(m.aim); case "sight" -> num(m.sight); case "warden_health" -> num(m.warden_health); case "reinforce_seconds" -> "" + m.reinforce_seconds;
            case "grenades" -> "" + m.grenades; case "medics" -> "" + m.medics; case "patrols" -> "" + m.patrols; case "officers" -> "" + m.officers; case "heavies" -> "" + m.heavies; case "loot" -> "" + m.loot; case "warden" -> "" + m.warden; default -> ""; };
    }
    private static String num(double v) { return v == Math.rint(v) ? "" + (long) v : String.format(java.util.Locale.ROOT, "%.2f", v); }
    /** What the console offers for a knob. */
    static List<String> values(String k) { return switch (k) { case "raiders", "monolith", "own" -> LEVELS.stream().map(Level::id).toList(); case "grenades", "medics", "patrols", "officers", "heavies", "loot", "warden" -> List.of("true", "false"); case "reinforce_seconds" -> List.of("30", "60", "180", "600"); default -> List.of("0.5", "1", "1.5", "2"); }; }
    static String word(String l, boolean ru) { return switch (l) { case "easy" -> ru ? "лёгкий уровень" : "easy"; case "hard" -> ru ? "сложный уровень" : "hard"; case "hardcore" -> ru ? "хардкор" : "hardcore"; default -> ru ? "обычный уровень" : "normal"; }; }
    static String all() { StringBuilder b = new StringBuilder("НПС:"); for (String k : KNOBS) b.append("\n  ").append(k).append(" = ").append(get(k)); return b.toString(); }

    /** From the window of the pocket computer: only whoever commands the server may look and turn. */
    public static void hear(ServerPlayer p, String op, CompoundTag t) {
        if (!Staff.commander(p)) return;
        if (op.equals("set")) set(t.getStringOr("k", ""), t.getStringOr("v", ""));
        if (op.equals("shells")) { Conf.main.finite_shells = t.getBooleanOr("v", true); Conf.keep(); }
        CompoundTag o = new CompoundTag(); for (String k : KNOBS) o.putString(k, get(k)); o.putBoolean("shells", Conf.main.finite_shells); OsServer.tell(p, "npc", o);
    }
    /** The Warden is down: money and glory for those who have done it, and everybody hears of it. */
    public static void felled(net.minecraft.server.level.ServerLevel l, net.minecraft.world.entity.Entity at, List<ServerPlayer> who) {
        if (War.server == null) return; StringBuilder n = new StringBuilder();
        for (ServerPlayer p : who) { Jobs.pay(p, 3000 / Math.max(1, Math.min(6, who.size())) + 500); Jobs.xp(p, 300); Trophies.feat(p, "warden"); if (n.length() < 80) n.append(n.isEmpty() ? "" : ", ").append(p.getGameProfile().name()); }
        String s = n.isEmpty() ? "" : ": " + n; War.log("Хранитель Монолита повержен" + s, "The Warden of the Monolith has fallen" + s);
        for (ServerPlayer p : War.server.getPlayerList().getPlayers()) War.card(p, "Хранитель Монолита повержен", "The Warden has fallen", n.isEmpty() ? "" : n.toString(), n.toString(), 0xE8605A);
    }
    private Npc() { }
}
