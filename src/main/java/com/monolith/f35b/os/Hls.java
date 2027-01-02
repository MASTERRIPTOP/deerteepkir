package com.monolith.f35b.os;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A film or a broadcast that lies out there in small pieces, with a list of them that grows while it goes on. The pieces are fetched here one by one, by the
 * rules of {@link Web}, and poured into one stream: the tool that turns them never goes out by itself.
 */
final class Hls {
    private record Variant(URI at, int high, long rate, String sound) { }
    private record Piece(long n, URI at, long from, long len, URI key, byte[] iv, URI head, long headFrom, long headLen) { }
    private static final class Listing { final List<Variant> ways = new ArrayList<>(); final Map<String, URI> sounds = new HashMap<>(); final List<Piece> pieces = new ArrayList<>(); int target = 6; boolean end; double secs; }
    private static final int MOST = 64 << 20;

    private final URI at; private Listing now; /** Where the sound goes by itself, null when it is in the pieces already. */ final Hls sound;
    private URI keyAt; private byte[] key;

    private Hls(URI at, Listing l, Hls sound) { this.at = at; now = l; this.sound = sound; }
    boolean live() { return !now.end; }
    double seconds() { return now.secs; }

    /** Out of the first list, which may only name others: the picture that fits a set of this game, not the largest there is. */
    static Hls open(URI at, String text, boolean picture) throws IOException, InterruptedException {
        Listing l = parse(text, at); if (l.ways.isEmpty()) { if (l.pieces.isEmpty()) throw new Web.No("gone"); return new Hls(at, l, null); }
        Variant v = null; for (Variant w : l.ways) if (v == null || better(w, v, picture)) v = w;
        Web.Page p = Web.get(v.at); Web.good(p); String s = new String(Web.all(p, 8 << 20), java.nio.charset.StandardCharsets.UTF_8); Listing in = parse(s, p.at()); if (in.pieces.isEmpty()) throw new Web.No("gone"); Hls sound = null;
        URI a = v.sound == null ? null : l.sounds.get(v.sound); if (a != null) { Web.Page q = Web.get(a); Web.good(q); Listing al = parse(new String(Web.all(q, 8 << 20), java.nio.charset.StandardCharsets.UTF_8), q.at()); if (!al.pieces.isEmpty()) sound = new Hls(q.at(), al, null); }
        return new Hls(p.at(), in, sound);
    }
    private static boolean better(Variant a, Variant b, boolean picture) {
        if (!picture) return a.rate < b.rate; boolean fa = a.high <= 576, fb = b.high <= 576; if (fa != fb) return fa; if (a.high != b.high) return fa == a.high > b.high; return fa ? a.rate > b.rate && a.rate < 2_500_000 : a.rate < b.rate;
    }

    private static String say(String line, String name) { Matcher m = Pattern.compile("(?:^|[,:])" + name + "=(?:\"([^\"]*)\"|([^,]*))").matcher(line); return !m.find() ? "" : m.group(1) != null ? m.group(1) : m.group(2).trim(); }
    private static Listing parse(String text, URI at) throws IOException {
        Listing l = new Listing(); long n = 0, from = -1, len = 0, next = 0, hf = -1, hl = 0; URI key = null, head = null, before = null; byte[] iv = null; String way = null; double last = 0;
        for (String raw : text.split("\\r?\\n")) {
            String s = raw.strip(); if (s.isEmpty()) continue;
            if (!s.startsWith("#")) {
                URI u; try { u = Web.join(at, s); } catch (IllegalArgumentException e) { throw new Web.No("kind"); }
                if (way != null) { String r = say(way, "RESOLUTION"); int x = r.indexOf('x'), high = 0; long rate = 0; try { if (x > 0) high = Integer.parseInt(r.substring(x + 1).trim()); rate = Long.parseLong(say(way, "BANDWIDTH")); } catch (NumberFormatException e) { /* it does not say */ } String g = say(way, "AUDIO"); l.ways.add(new Variant(u, high, rate, g.isEmpty() ? null : g)); way = null; continue; }
                if (len > 0 && from < 0) from = u.equals(before) ? next : 0; if (len > 0) next = from + len; before = u; l.pieces.add(new Piece(n++, u, len > 0 ? from : -1, len, key, iv, head, hf, hl)); from = -1; len = 0; l.secs += last; last = 0; if (l.pieces.size() > 40_000) break; continue;
            }
            try {
                if (s.startsWith("#EXT-X-STREAM-INF")) way = s;
                else if (s.startsWith("#EXT-X-MEDIA:") && say(s, "TYPE").equals("AUDIO")) { String u = say(s, "URI"), g = say(s, "GROUP-ID"); if (!u.isEmpty() && (!l.sounds.containsKey(g) || say(s, "DEFAULT").equals("YES"))) l.sounds.put(g, Web.join(at, u)); }
                else if (s.startsWith("#EXT-X-MEDIA-SEQUENCE:")) n = Long.parseLong(s.substring(22).trim());
                else if (s.startsWith("#EXT-X-TARGETDURATION:")) l.target = Math.max(1, Math.min(30, (int) Double.parseDouble(s.substring(22).trim())));
                else if (s.startsWith("#EXTINF:")) { String d = s.substring(8).split(",", 2)[0].trim(); last = d.isEmpty() ? 0 : Double.parseDouble(d); }
                else if (s.startsWith("#EXT-X-ENDLIST")) l.end = true;
                else if (s.startsWith("#EXT-X-BYTERANGE:")) { String[] q = s.substring(17).replace("\"", "").trim().split("@"); len = Long.parseLong(q[0].trim()); from = q.length > 1 ? Long.parseLong(q[1].trim()) : -1; }
                else if (s.startsWith("#EXT-X-MAP:")) { head = Web.join(at, say(s, "URI")); String b = say(s, "BYTERANGE"); hf = -1; hl = 0; if (!b.isEmpty()) { String[] q = b.split("@"); hl = Long.parseLong(q[0].trim()); hf = q.length > 1 ? Long.parseLong(q[1].trim()) : 0; } }
                else if (s.startsWith("#EXT-X-KEY:")) {
                    String m = say(s, "METHOD"), f = say(s, "KEYFORMAT"); if (m.equals("NONE")) { key = null; iv = null; continue; } if (!m.equals("AES-128") || !f.isEmpty() && !f.equals("identity")) throw new Web.No("drm");
                    key = Web.join(at, say(s, "URI")); String v = say(s, "IV"); iv = null; if (v.toLowerCase(java.util.Locale.ROOT).startsWith("0x")) { v = v.substring(2); iv = HexFormat.of().parseHex("0".repeat(Math.max(0, 32 - v.length())) + v); }
                }
            } catch (IllegalArgumentException e) { /* a line nobody understands is no reason to stop */ }
        }
        return l;
    }

    private byte[] bytes(URI u, long from, long len) throws IOException, InterruptedException {
        IOException no = null;
        for (int i = 0; i < 3; i++) try { Web.Page p = from >= 0 ? Web.get(u, from, len) : Web.get(u); Web.good(p); if (from < 0) return Web.all(p, MOST); try (var in = p.in()) { return in.readNBytes((int) Math.min(MOST, len)); } } catch (Web.No e) { if (!e.why.equals("net")) throw e; no = e; Thread.sleep(600L * (i + 1)); } catch (IOException e) { no = e; Thread.sleep(600L * (i + 1)); }
        throw no;
    }
    private byte[] piece(Piece p) throws IOException, InterruptedException {
        byte[] b = bytes(p.at, p.from, p.len); if (p.key == null) return b;
        if (!p.key.equals(keyAt)) { byte[] k = bytes(p.key, -1, 0); if (k.length != 16) throw new Web.No("drm"); key = k; keyAt = p.key; }
        byte[] iv = p.iv; if (iv == null) { iv = new byte[16]; for (int i = 0; i < 8; i++) iv[15 - i] = (byte) (p.n >>> 8 * i); }
        try { var c = javax.crypto.Cipher.getInstance("AES/CBC/PKCS5Padding"); c.init(javax.crypto.Cipher.DECRYPT_MODE, new javax.crypto.spec.SecretKeySpec(key, "AES"), new javax.crypto.spec.IvParameterSpec(iv)); return c.doFinal(b); } catch (GeneralSecurityException e) { throw new Web.No("drm"); }
    }
    /** The first bytes of it, by which one sees what kind of pieces they are. */
    byte[] taste() throws IOException, InterruptedException { Piece p = first(); byte[] h = p.head == null ? null : bytes(p.head, p.headFrom, p.headLen), b = piece(p); if (h == null) return b; byte[] o = java.util.Arrays.copyOf(h, h.length + b.length); System.arraycopy(b, 0, o, h.length, b.length); return o; }
    private Piece first() { return now.pieces.get(now.end ? 0 : Math.max(0, now.pieces.size() - 3)); }

    /** Pours it all out, piece after piece, until it is over or nobody wants it any more. */
    void pour(OutputStream out, BooleanSupplier enough) throws IOException, InterruptedException {
        long next = first().n; URI head = null; int dry = 0, lost = 0;
        while (!enough.getAsBoolean()) {
            boolean some = false; if (!now.pieces.isEmpty() && next < now.pieces.get(0).n) next = now.pieces.get(0).n;                              // we have been away too long, what was there is gone
            for (Piece p : now.pieces) {
                if (p.n < next) continue; if (enough.getAsBoolean()) return; some = true; next = p.n + 1;
                try { if (p.head != null && !p.head.equals(head)) { out.write(bytes(p.head, p.headFrom, p.headLen)); head = p.head; } byte[] b = piece(p); lost = 0; write(out, b); } catch (Web.No e) { if (e.why.equals("drm") || ++lost > 4) throw e; }
            }
            out.flush(); if (now.end) return; dry = some ? 0 : dry + 1; if (dry > 24) throw new Web.No("net", "still");
            for (long t = Math.max(1000, now.target * 500L); t > 0 && !enough.getAsBoolean(); t -= 250) Thread.sleep(250);
            try { Web.Page p = Web.get(at); Web.good(p); Listing l = parse(new String(Web.all(p, 8 << 20), java.nio.charset.StandardCharsets.UTF_8), p.at()); if (!l.pieces.isEmpty()) { if (l.pieces.get(l.pieces.size() - 1).n + 1 < next - 200) next = l.pieces.get(0).n; now = l; } } catch (IOException e) { if (++lost > 8) throw e; }
        }
    }
    /** Whoever drinks at the other end has had enough: no reason to cry out. */
    static final class Full extends IOException { }
    private static void write(OutputStream out, byte[] b) throws Full { try { out.write(b); } catch (IOException e) { throw new Full(); } }
}
