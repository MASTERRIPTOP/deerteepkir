package com.monolith.f35b.war;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

/**
 * The war mod that came before this one keeps a purse and a rank of its own and shows both on the screen: on a server that runs the two, that is the money
 * a player sees. It is another mod and may not be there, so it is reached by its names and nothing here needs it. Once it has been taken off the server,
 * what it has kept for the players is taken over from its file: the money and the rank.
 */
public final class OldWar {
    /** Where the classes of that mod are; the trials have a stand-in for it elsewhere. */
    private static String home = "com.monolith.war";
    static void lookIn(String pack) { home = pack; looked = false; of = changed = reward = null; money = xp = null; steps = null; }
    private static boolean looked; private static Method of, changed, reward; private static Field money, xp; private static int[] steps;
    private static void look() {
        if (looked) return; looked = true;
        try {
            Class<?> d = Class.forName(home + ".Data"), s = Class.forName(home + ".Data$Soldier");
            try { d.getField("BRIDGE"); return; } catch (NoSuchFieldException e) { }                    // only our own signpost with the names of that mod: it leads back here
            of = d.getMethod("of", UUID.class); changed = d.getMethod("changed"); money = s.getField("money");
            try { xp = s.getField("xp"); steps = (int[]) Class.forName(home + ".Rank").getField("XP").get(null); } catch (ReflectiveOperationException | RuntimeException e) { xp = null; steps = null; }
            try { reward = Class.forName(home + ".Core").getMethod("reward", ServerPlayer.class, long.class, long.class, Component.class); } catch (ReflectiveOperationException | LinkageError e) { reward = null; }
        } catch (ReflectiveOperationException | LinkageError e) { of = null; }
    }
    public static boolean there() { look(); return of != null; }
    /** What he has there, or -1 where nobody keeps such a purse. */
    public static long money(UUID id) { look(); if (of == null) return -1; try { return money.getLong(of.invoke(null, id)); } catch (ReflectiveOperationException | RuntimeException e) { return -1; } }
    /** Adds to that purse, or takes with a sum below nought; false where there is no such purse or not enough in it. */
    public static boolean move(UUID id, long sum) {
        look(); if (of == null) return false;
        try { Object s = of.invoke(null, id); long have = money.getLong(s); if (have + sum < 0) return false; money.setLong(s, have + sum); changed.invoke(null); return true; }
        catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }
    public static long xp(UUID id) { look(); if (of == null || xp == null) return -1; try { return xp.getLong(of.invoke(null, id)); } catch (ReflectiveOperationException | RuntimeException e) { return -1; } }
    /** How many ranks that mod has; none where it is not. */
    public static int ranks() { look(); return of == null || steps == null ? 0 : steps.length; }
    private static int step(long x) { int r = 0; while (r + 1 < steps.length && x >= steps[r + 1]) r++; return r; }
    /** His rank there, counted from nought, or -1. */
    public static int rank(UUID id) { long x = xp(id); return x < 0 || steps == null ? -1 : step(x); }
    /**
     * Gives that rank and no other. Up, with the player here, it is that mod's own promotion with its title and its word to everybody; down, or in his
     * absence, the number is set and that is all. The rank he already has is left as it is, with what he has earned towards the next.
     */
    public static boolean rank(UUID id, ServerPlayer here, int r) {
        look(); if (of == null || xp == null || steps == null || r < 0 || r >= steps.length) return false;
        try {
            Object s = of.invoke(null, id); long have = xp.getLong(s), want = steps[r];
            if (step(have) == r) return true;
            if (want > have && here != null && reward != null) reward.invoke(null, here, 0L, want - have, null);
            else { xp.setLong(s, want); changed.invoke(null); }
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) { return false; }
    }

    // ------------------------------------------------------------------ after it
    /** Its fifteen ranks by experience, and which of our eight each of them is. */
    private static final int[] XP = {0, 100, 300, 700, 1300, 2200, 3500, 5200, 7500, 10500, 14500, 20000, 28000, 40000, 60000}, OURS = {1, 1, 2, 3, 4, 4, 5, 6, 6, 7, 7, 8, 8, 8, 8};
    static int ours(long xp) { int r = 0; while (r + 1 < XP.length && xp >= XP[r + 1]) r++; return OURS[r]; }
    /** Once, on the first start without that mod: everybody's money and rank from its file, to be handed over as each of them comes in. The file stays as it is. */
    static void inherit() {
        if (there()) return; var b = War.server.getScoreboard();
        for (var t : List.copyOf(b.getPlayerTeams())) if (t.getName().startsWith("war_")) b.removePlayerTeam(t);          // the teams of its countries outlive it and would keep ours off its players
        if (War.st.heir) return; Path f = War.server.getWorldPath(LevelResource.ROOT).resolve("monolith_war.json"); if (!Files.isRegularFile(f)) return;
        try {
            JsonElement e = JsonParser.parseString(Files.readString(f)).getAsJsonObject().get("soldiers"); int n = 0; long sum = 0;
            if (e != null && e.isJsonObject()) for (var q : e.getAsJsonObject().entrySet()) {
                String id; try { id = UUID.fromString(q.getKey()).toString(); } catch (IllegalArgumentException x) { continue; }
                JsonObject s = q.getValue().getAsJsonObject(); long money = Math.max(0, number(s, "money")), xp = number(s, "xp"); String name = s.has("name") && s.get("name").isJsonPrimitive() ? s.get("name").getAsString() : "?";
                War.Man m = War.man(id, name.equals("?") ? null : name); m.heirMoney = money; m.heirRank = xp >= XP[1] ? ours(xp) : 0; m.frags += (int) number(s, "kills"); m.deaths += (int) number(s, "deaths"); n++; sum += money;
            }
            War.st.heir = true; War.dirty = true; War.save(); System.out.println("[monolith_f35b] taken over from the war mod before this one: " + n + " players, " + sum + " in their purses");
        } catch (IOException | RuntimeException x) { System.err.println("[monolith_f35b] monolith_war.json could not be read, nothing is taken over from it: " + x); }
    }
    private static long number(JsonObject o, String k) { return o.has(k) && o.get(k).isJsonPrimitive() && o.get(k).getAsJsonPrimitive().isNumber() ? o.get(k).getAsLong() : 0; }
    /** What waits for him from that mod is his now. */
    static void joined(ServerPlayer p, War.Man m) {
        if (m.heirMoney == 0 && m.heirRank == 0) return; long money = m.heirMoney; int rank = m.heirRank; m.heirMoney = 0; m.heirRank = 0; m.money += money; War.dirty = true; if (rank > Look.rank(p)) Staff.promote(p, rank);
        if (money > 0) War.card(p, "Кошелёк перенесён", "Your purse is here", "Из мода «Война»: " + War.num(money) + " кр. Деньги и страна теперь в КПК", "From the War mod: " + War.num(money) + " cr. Money and country are in the pocket computer now", 0xF0B04A);
    }
    private OldWar() { }
}
