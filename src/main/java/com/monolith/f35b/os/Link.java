package com.monolith.f35b.os;

import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.regex.Pattern;

/**
 * News for the owner's Telegram bot, by way of the agent that looks after his server: a small file a piece in link/news of the game's
 * folder, which the agent takes away and hands to the bot. Where there is no such folder (a player's own game, a server without the
 * agent) nothing is written and nothing is made.
 * The agent passes on a name, sixteen letters of what it is and sixty-four of text, so a longer text goes in pieces: what#2/3.ab
 */
public final class Link {
    private Link() { }
    /** The name for news that is about nobody: the agent passes on nothing without a name a player could have. */
    public static final String NOBODY = "MONOLITH";
    private static final int PIECE = 64, MOST = 9;
    private static final Pattern NICK = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final SecureRandom RND = new SecureRandom();
    private static long swept;
    private static Path box() { return FabricLoader.getInstance().getGameDir().resolve("link").resolve("news"); }

    /** Whether somebody is there to take the news away. */
    public static boolean on() { try { return Files.isDirectory(box()); } catch (RuntimeException e) { return false; } }

    /** what: "ml:" and up to six small letters. name: whom it is about, or NOBODY. text: plain words, parts divided by "|". */
    public static void tell(String what, String name, String text) {
        try {
            Path box = box(); if (!Files.isDirectory(box)) return;
            long now = System.currentTimeMillis(); if (now - swept > 60_000L) { swept = now; sweep(box, now); }
            String who = name != null && NICK.matcher(name).matches() ? name : NOBODY;
            int[] cp = (text == null ? "" : text.replaceAll("\\p{Cntrl}", " ").strip()).codePoints().toArray();
            int n = Math.max(1, Math.min(MOST, (cp.length + PIECE - 1) / PIECE)); String group = String.format("%02x", RND.nextInt(256));
            for (int i = 0; i < n; i++) {
                int from = Math.min(cp.length, i * PIECE), len = Math.min(PIECE, cp.length - from);
                JsonObject o = new JsonObject(); o.addProperty("name", who); o.addProperty("ip", new String(cp, from, len)); o.addProperty("op", false); o.addProperty("fresh", false);
                o.addProperty("what", n == 1 ? what : what + "#" + (i + 1) + "/" + n + "." + group); o.addProperty("time", now);
                String id = hex(); Path t = box.resolve(id + ".tmp"); Files.writeString(t, o.toString(), StandardCharsets.UTF_8); Files.move(t, box.resolve(id + ".json"), StandardCopyOption.ATOMIC_MOVE);
            }
        } catch (Exception e) { System.err.println("[monolith_f35b] link: " + e); }
    }
    private static String hex() { byte[] b = new byte[16]; RND.nextBytes(b); StringBuilder s = new StringBuilder(32); for (byte x : b) s.append(String.format("%02x", x)); return s.toString(); }
    /** If nobody takes the news away, it does not pile up: what has lain for ten minutes is old. */
    private static void sweep(Path box, long now) {
        try (var all = Files.list(box)) { all.filter(f -> { String n = f.getFileName().toString(); return n.matches("[0-9a-f]{32}\\.(json|tmp)"); }).forEach(f -> { try { if (now - Files.getLastModifiedTime(f).toMillis() > 600_000L) Files.deleteIfExists(f); } catch (Exception ignored) { } }); }
        catch (Exception ignored) { }
    }
}
