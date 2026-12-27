package com.monolith.f35b.war;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;

/**
 * The war mod that came before this one keeps a purse and a rank of its own and shows both on the screen: on a server that runs the two, that is the money
 * a player sees. It is another mod and may not be there, so it is reached by its names and nothing here needs it.
 */
public final class OldWar {
    private static boolean looked; private static Method of, changed, reward; private static Field money, xp; private static int[] steps;
    private static void look() {
        if (looked) return; looked = true;
        try {
            Class<?> d = Class.forName("com.monolith.war.Data"), s = Class.forName("com.monolith.war.Data$Soldier");
            of = d.getMethod("of", UUID.class); changed = d.getMethod("changed"); money = s.getField("money");
            try { xp = s.getField("xp"); steps = (int[]) Class.forName("com.monolith.war.Rank").getField("XP").get(null); } catch (ReflectiveOperationException | RuntimeException e) { xp = null; steps = null; }
            try { reward = Class.forName("com.monolith.war.Core").getMethod("reward", ServerPlayer.class, long.class, long.class, Component.class); } catch (ReflectiveOperationException | LinkageError e) { reward = null; }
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
    private OldWar() { }
}
