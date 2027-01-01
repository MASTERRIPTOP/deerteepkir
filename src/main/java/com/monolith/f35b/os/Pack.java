package com.monolith.f35b.os;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** The stickers that come with the mod. Everybody has them in his own jar, so a message carries only the name of one; Telegram and Discord get them in the shape each of them shows. */
public final class Pack {
    /** @param m how it moves: its sheet lies among the assets, os/stick  @param sign what it stands for, as one sign */
    public record One(String id, Moving m, String sign, String ru, String en) { }
    private static Map<String, One> all;
    /** "id note sign words in Russian|words in English", a line each, in the order they are shown. */
    public static synchronized Map<String, One> all() {
        if (all != null) return all; Map<String, One> l = new LinkedHashMap<>(); var in = Pack.class.getResourceAsStream("/data/monolith_f35b/stickers.txt");
        if (in != null) try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) { if (s.isBlank() || s.charAt(0) == '#') continue; String[] w = s.split(" ", 4); Moving m = w.length < 4 ? null : Moving.read(w[1]); if (m == null) continue; int i = w[3].indexOf('|'); l.put(w[0], new One(w[0], m, w[2], i < 0 ? w[3] : w[3].substring(0, i), i < 0 ? w[3] : w[3].substring(i + 1))); }
        } catch (IOException e) { System.err.println("[monolith_f35b] stickers: " + e); }
        return all = l;
    }
    private static byte[] file(String n) { try (var in = Pack.class.getResourceAsStream("/data/monolith_f35b/stickers/" + n)) { return in == null ? null : in.readAllBytes(); } catch (IOException e) { return null; } }
    /** On its way out. */
    static Bridge.Out out(String id) {
        One o = all().get(id); if (o == null) return null; byte[] g = file(id + ".gif"), p = g == null ? file(id + ".png") : null, t = file(id + ".webm"), s = t == null ? file(id + ".webp") : null;
        Bridge.Out there = new Bridge.Out("sticker", g != null ? "sticker.gif" : p != null ? "sticker.png" : o.sign, g != null ? g : p, 0); return t == null && s == null ? there : new Bridge.Out("sticker", t != null ? "sticker.webm" : "sticker.webp", t != null ? t : s, 0, there);
    }
    private Pack() { }
}
