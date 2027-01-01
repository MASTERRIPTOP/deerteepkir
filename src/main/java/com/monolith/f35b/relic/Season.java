package com.monolith.f35b.relic;

import com.monolith.f35b.os.OsServer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.List;

/** What the map mod knows of the season, for the window «Цитадель» of the pocket computer. It is asked for the same lines the bot of the owner reads. */
public final class Season {
    private static Method board; private static boolean looked;
    private static CompoundTag last = new CompoundTag(); private static long read;
    private Season() { }

    public static void hear(ServerPlayer p) { OsServer.tell(p, "season", now(p.level().getServer())); }
    private static CompoundTag now(MinecraftServer s) {
        long t = System.currentTimeMillis(); if (t - read < 2000) return last; read = t; CompoundTag o = new CompoundTag();
        try {
            if (!looked) { looked = true; if (FabricLoader.getInstance().isModLoaded("monolith_world")) { board = Class.forName("com.monolith.world.Events").getDeclaredMethod("board", MinecraftServer.class); board.setAccessible(true); } }
            if (board != null) for (Object l : (List<?>) board.invoke(null, s)) line(o, String.valueOf(l));
        } catch (ReflectiveOperationException | RuntimeException e) { board = null; System.err.println("[monolith_f35b] season: " + e); }
        return last = o;
    }
    private static int num(String s, int d) { try { return Integer.parseInt(s); } catch (NumberFormatException e) { return d; } }
    private static void line(CompoundTag o, String s) {
        String[] w = s.split(" "); if (w.length < 2 || !w[0].equals("mwboard")) return; java.util.Map<String, String> v = new java.util.HashMap<>(); for (int i = 2; i < w.length; i++) { int e = w[i].indexOf('='); if (e > 0) v.put(w[i].substring(0, e), w[i].substring(e + 1)); }
        switch (w[1]) {
            case "season" -> { o.putBoolean("there", true); o.putInt("day", num(v.get("day"), 1)); o.putInt("week", num(v.get("week"), 1)); o.putInt("need", num(v.get("need"), 4)); }
            case "bunker" -> { if (v.containsKey("x")) { o.putBoolean("bopen", "open".equals(v.get("state"))); o.putInt("bmin", num(v.get("min"), -1)); o.putInt("bx", num(v.get("x"), 0)); o.putInt("bz", num(v.get("z"), 0)); } }
            case "drop" -> { if ("lies".equals(v.get("state"))) { o.putInt("dx", num(v.get("x"), 0)); o.putInt("dy", num(v.get("y"), 64)); o.putInt("dz", num(v.get("z"), 0)); o.putInt("dmin", num(v.get("min"), 0)); } }
            case "keys" -> { if (w.length > 3) for (String k : w[2].split("\\+")) { int i = List.of(Relics.ROMAN).indexOf(k); if (i >= 0) o.putString("k" + (i + 1), w[3]); } }
            case "locks" -> o.putInt("in", 0);
            case "lock" -> { int i = w.length < 3 ? -1 : List.of(Relics.ROMAN).indexOf(w[2]); if (i >= 0) { o.putInt("in", o.getIntOr("in", 0) | 1 << i); if (w.length > 3) o.putString("l" + (i + 1), w[3]); } }
            case "citadel" -> { o.putInt("cx", num(v.get("x"), 0)); o.putInt("cy", num(v.get("y"), 64)); o.putInt("cz", num(v.get("z"), 0)); o.putBoolean("pass", "1".equals(v.get("pass"))); }
            case "fresh" -> o.putInt("rmin", num(v.get("min"), 0));
            default -> { }
        }
    }
}
