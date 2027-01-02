package com.monolith.f35b.os;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.IDN;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Where a link of a player leads. The server goes there for him, so it goes only out into the world: never to itself, never to the machines beside it,
 * and it looks again at every turn of the road. Places that do not give a film as a file, and forbid to take it, are told by their name.
 */
final class Web {
    /** Why nothing came: "link" no address at all, "inside" a place of this machine's own network, "site" one that gives no files ({@code what} is its name), "page" nothing open on it, "closed", "gone", "net", "big", "kind", "drm", "tool", "adult". */
    static final class No extends IOException {
        final String why, what;
        No(String why) { this(why, ""); }
        No(String why, String what) { super(why); this.why = why; this.what = what; }
    }
    /** What answered: the address it came from in the end, and its body, which is read by whoever wants it. */
    record Page(URI at, int code, String type, long size, InputStream in, HttpHeaders head) implements Closeable { @Override public void close() throws IOException { in.close(); } }
    /** What is to be shown: one file, a list of pieces, or a sound without an end. */
    enum Shape { FILE, LIST, STREAM }
    record Source(Shape shape, String title, Page page, String text) { }

    private static final String AGENT = "Mozilla/5.0 (compatible; MonolithTV/1.0)";
    private static final HttpClient PLAIN = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).followRedirects(HttpClient.Redirect.NEVER).build();
    /** The way to a host, when it is not the plain one: the messengers may have a proxy of their own. */
    static volatile Function<String, HttpClient> way = h -> null;

    // ------------------------------------------------------------------ addresses
    private static final Pattern SHAPE = Pattern.compile("(?is)^(https?)://([^/?#\\s]+)([^#]*)(#.*)?$");
    /** The address in a line that somebody has pasted, with its letters made into what goes over the wire. */
    static URI address(String s) throws No {
        s = s.strip(); if (s.startsWith("<") && s.endsWith(">")) s = s.substring(1, s.length() - 1).strip(); Matcher in = Pattern.compile("(?i)https?://\\S+").matcher(s); if (in.find() && in.start() > 0) s = in.group(); else if (in.reset().find() && in.end() < s.length() && in.reset(s.substring(in.end())).find()) s = s.split("\\s+")[0]; if (!s.contains("://") && s.matches("(?i)[\\p{L}\\d-]+(\\.[\\p{L}\\d-]+)+([/?:].*)?")) s = "https://" + s;
        Matcher m = SHAPE.matcher(s); if (s.length() > 2000 || !m.matches()) throw new No("link"); String host = m.group(2), port = ""; if (host.contains("@")) throw new No("link"); Matcher p = Pattern.compile("^(.*?):(\\d{1,5})$").matcher(host); if (p.matches() && !p.group(1).endsWith(":")) { host = p.group(1); port = ":" + p.group(2); }
        try { if (!host.startsWith("[")) host = IDN.toASCII(host, IDN.ALLOW_UNASSIGNED).toLowerCase(Locale.ROOT); String rest = m.group(3); if (!rest.startsWith("/")) rest = "/" + rest; URI u = URI.create(m.group(1).toLowerCase(Locale.ROOT) + "://" + host + port + wire(rest)); if (u.getHost() == null || u.getPort() > 65535 || u.getPort() == 0) throw new No("link"); return u; } catch (IllegalArgumentException e) { throw new No("link"); }
    }
    private static String wire(String s) {
        StringBuilder b = new StringBuilder(); byte[] q = s.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < q.length; i++) { int c = q[i] & 255; boolean hex = c == '%' && i + 2 < q.length && Character.digit(q[i + 1], 16) >= 0 && Character.digit(q[i + 2], 16) >= 0; if (hex || c < 128 && (Character.isLetterOrDigit(c) || "-._~:/?@!$&'()*+,;=".indexOf(c) >= 0)) b.append((char) c); else b.append(String.format("%%%02X", c)); }
        return b.toString();
    }
    /** One address as it is written on a page that stands at another. */
    static URI join(URI at, String s) throws No {
        s = s.strip(); if (s.startsWith("//")) s = at.getScheme() + ":" + s; if (s.matches("(?i)^[a-z][a-z0-9+.-]*:.*")) return address(s); if (s.isEmpty()) return at;
        String root = at.getScheme() + "://" + at.getRawAuthority(), path = at.getRawPath() == null || at.getRawPath().isEmpty() ? "/" : at.getRawPath(); String full = s.startsWith("/") ? root + s : s.startsWith("?") ? root + path + s : root + path.substring(0, path.lastIndexOf('/') + 1) + s;
        return URI.create(address(full).normalize().toString());
    }
    static String host(URI u) { String h = u.getHost().toLowerCase(Locale.ROOT); while (h.endsWith(".")) h = h.substring(0, h.length() - 1); return h.startsWith("www.") ? h.substring(4) : h.startsWith("m.") && h.indexOf('.', 2) > 0 ? h.substring(2) : h; }
    private static boolean under(String h, String... of) { for (String s : of) if (h.equals(s) || h.endsWith("." + s)) return true; return false; }

    /** Is it a place out in the world, and not this machine or one of its own network? */
    static boolean outside(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress() || a.isMulticastAddress()) return false; byte[] b = a.getAddress();
        try { if (NetworkInterface.getByInetAddress(a) != null) return false; } catch (IOException | RuntimeException e) { /* nobody can say, then the numbers decide */ }
        if (b.length == 4) { int x = b[0] & 255, y = b[1] & 255; return x != 0 && x != 10 && x != 127 && x < 224 && !(x == 100 && y >= 64 && y < 128) && !(x == 169 && y == 254) && !(x == 172 && y >= 16 && y < 32) && !(x == 192 && (y == 168 || y == 0 && b[2] == 0)) && !(x == 198 && (y == 18 || y == 19)); }
        int x = b[0] & 255, y = b[1] & 255; if ((x & 0xFE) == 0xFC) return false;
        try {
            if (x == 0x20 && y == 0x02) return outside(InetAddress.getByAddress(new byte[]{b[2], b[3], b[4], b[5]}));                                    // an old address in the clothes of a new one
            boolean zero = true; for (int i = 0; i < 10; i++) zero &= b[i] == 0; if (zero || x == 0 && y == 0x64 && (b[2] & 255) == 0xFF && (b[3] & 255) == 0x9B) return outside(InetAddress.getByAddress(new byte[]{b[12], b[13], b[14], b[15]}));
        } catch (UnknownHostException e) { return false; }
        return true;
    }
    private static void check(URI u) throws No {
        if (!"http".equals(u.getScheme()) && !"https".equals(u.getScheme()) || u.getHost() == null) throw new No("link"); if (Boolean.getBoolean("monolith.tv.here")) return;                // a machine that tries itself out has its films beside it
        String h = u.getHost(); if (h.startsWith("[")) h = h.substring(1, h.length() - 1);
        try { for (InetAddress a : InetAddress.getAllByName(h)) if (!outside(a)) throw new No("inside"); } catch (UnknownHostException e) { throw new No("nohost"); }
    }

    // ------------------------------------------------------------------ going there
    static Page get(URI u) throws IOException, InterruptedException { return get(u, -1, 0); }
    /** Goes to an address, and on where it is sent from there. @param from the first byte wanted, when it is only a piece of {@code len} */
    static Page get(URI u, long from, long len) throws IOException, InterruptedException {
        for (int hop = 0; hop < 8; hop++) {
            check(u); HttpRequest.Builder b = HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(25)).header("User-Agent", AGENT).header("Accept", "*/*").header("Accept-Language", "ru,en;q=0.7"); if (from >= 0) b.header("Range", "bytes=" + from + "-" + (from + len - 1));
            HttpClient c = way.apply(host(u)); HttpResponse<InputStream> r; try { r = (c == null ? PLAIN : c).send(b.GET().build(), HttpResponse.BodyHandlers.ofInputStream()); } catch (IllegalArgumentException e) { throw new No("link"); } catch (IOException e) { if (from < 0 && "http".equals(u.getScheme()) && String.valueOf(e.getMessage()).contains("status line")) { Page p = icy(u); if (p != null) return p; } throw e; }
            InputStream body = new Timed(r.body()); int code = r.statusCode(); if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) { String to = r.headers().firstValue("location").orElse(""); body.close(); if (to.isEmpty()) throw new No("net"); u = join(u, to); continue; }
            if (from >= 0 && code == 200) { body.skipNBytes(from); return new Page(u, 206, type(r.headers()), len, body, r.headers()); }               // one that knows nothing of pieces
            return new Page(u, code, type(r.headers()), r.headers().firstValueAsLong("content-length").orElse(-1), body, r.headers());
        }
        throw new No("net");
    }
    /** A body that somebody keeps an eye on: one who waits for half a minute for the next byte waits in vain. */
    private static final class Timed extends java.io.FilterInputStream {
        private static final java.util.Set<Timed> OPEN = java.util.concurrent.ConcurrentHashMap.newKeySet(); private volatile long since;
        Timed(InputStream in) { super(in); OPEN.add(this); }
        @Override public int read() throws IOException { byte[] b = new byte[1]; int n = read(b, 0, 1); return n < 1 ? -1 : b[0] & 255; }
        @Override public int read(byte[] b, int at, int n) throws IOException { since = System.currentTimeMillis(); try { return in.read(b, at, n); } finally { since = 0; } }
        @Override public void close() throws IOException { OPEN.remove(this); in.close(); }
    }
    /** Once a second. */
    static void watch() { long now = System.currentTimeMillis(); for (Timed t : Timed.OPEN) { long s = t.since; if (s > 0 && now - s > 30_000) try { t.close(); } catch (IOException e) { /* it is shut then */ } } }
    private static String type(HttpHeaders h) { String s = h.firstValue("content-type").orElse("").toLowerCase(Locale.ROOT); int i = s.indexOf(';'); return (i < 0 ? s : s.substring(0, i)).trim(); }
    static void good(Page p) throws IOException { if (p.code < 300) return; p.close(); throw new No(p.code == 401 || p.code == 403 || p.code == 451 ? "closed" : p.code == 404 || p.code == 410 ? "gone" : "net", "" + p.code); }
    /** Radio stations of the old kind answer in a way of their own, "ICY 200 OK", which nothing that speaks plain HTTP takes for an answer; null from everybody else. */
    private static Page icy(URI u) throws IOException {
        String h = u.getHost(); if (h.startsWith("[")) h = h.substring(1, h.length() - 1); InetAddress a = InetAddress.getByName(h); if (!Boolean.getBoolean("monolith.tv.here") && !outside(a)) throw new No("inside"); java.net.Socket s = new java.net.Socket();
        try {
            s.connect(new java.net.InetSocketAddress(a, u.getPort() < 0 ? 80 : u.getPort()), 12_000); s.setSoTimeout(30_000); String p = u.getRawPath() == null || u.getRawPath().isEmpty() ? "/" : u.getRawPath(); if (u.getRawQuery() != null) p += "?" + u.getRawQuery();
            s.getOutputStream().write(("GET " + p + " HTTP/1.0\r\nHost: " + u.getRawAuthority() + "\r\nUser-Agent: " + AGENT + "\r\nAccept: */*\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII)); InputStream in = new java.io.BufferedInputStream(s.getInputStream()); java.util.Map<String, java.util.List<String>> m = new java.util.HashMap<>();
            for (int n = 0; n < 60; n++) {
                StringBuilder b = new StringBuilder(); for (int c; (c = in.read()) != '\n'; ) { if (c < 0 || b.length() > 4000) throw new No("net"); if (c != '\r') b.append((char) c); } String l = b.toString(); if (n == 0) { if (!l.startsWith("ICY 200")) { s.close(); return null; } continue; } if (l.isEmpty()) break;
                int i = l.indexOf(':'); if (i > 0) m.put(l.substring(0, i).trim().toLowerCase(Locale.ROOT), java.util.List.of(l.substring(i + 1).trim()));
            }
            m.putIfAbsent("icy-name", java.util.List.of("")); HttpHeaders head = HttpHeaders.of(m, (x, y) -> true); return new Page(u, 200, type(head), -1, new java.io.FilterInputStream(in) { @Override public void close() throws IOException { s.close(); } }, head);
        } catch (IOException | RuntimeException e) { s.close(); if (e instanceof No) throw e; return null; }
    }
    /** What stands in a head comes as bytes that nobody has named the letters of: most write them in the one way, old Russian stations in the other. */
    private static String letters(String v) {
        byte[] b = v.getBytes(StandardCharsets.ISO_8859_1); boolean plain = true; for (byte x : b) plain &= x >= 0; if (plain) return v;
        try { return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(b)).toString(); } catch (java.nio.charset.CharacterCodingException e) { return new String(b, java.nio.charset.Charset.forName("windows-1251")); }
    }
    /** All of it, when it is no larger than this. */
    static byte[] all(Page p, int most) throws IOException { try (InputStream in = p.in) { byte[] b = in.readNBytes(most + 1); if (b.length > most) throw new No("big"); return b; } }

    // ------------------------------------------------------------------ what is there
    /** These show their films in their own player alone, and their rules forbid to take them out of it. */
    private static final String[][] SHUT = {{"YouTube", "youtube.com", "youtu.be", "youtube-nocookie.com", "googlevideo.com"}, {"TikTok", "tiktok.com", "tiktokcdn.com"}, {"Instagram", "instagram.com", "cdninstagram.com"}, {"ВК", "vk.com", "vk.ru", "vkvideo.ru", "vkvideo.com", "vk.cc", "userapi.com"}, {"Rutube", "rutube.ru"}, {"Одноклассники", "ok.ru", "okcdn.ru"}, {"Дзен", "dzen.ru"}, {"Twitch", "twitch.tv", "ttvnw.net"}, {"Facebook", "facebook.com", "fb.watch", "fb.com"}, {"X", "x.com", "twitter.com", "t.co"},
            {"Кинопоиск", "kinopoisk.ru"}, {"Иви", "ivi.ru"}, {"Okko", "okko.tv"}, {"Wink", "wink.ru"}, {"Netflix", "netflix.com"}, {"Spotify", "spotify.com"}, {"Яндекс Музыка", "music.yandex.ru", "music.yandex.com"}, {"Apple Music", "music.apple.com"}, {"SoundCloud", "soundcloud.com"}, {"Deezer", "deezer.com"}, {"Kick", "kick.com"}};
    static String shut(String h) { for (String[] s : SHUT) for (int i = 1; i < s.length; i++) if (under(h, s[i])) return s[0]; return null; }
    private static final Pattern ADULT = Pattern.compile("porn|xvideo|xnxx|xhamster|redtube|brazzers|hentai|rule34|onlyfans|chaturbate|stripchat|eporner|erome|(^|[.-])sex|(^|\\.)xxx($|\\.)");
    private static final Pattern LIST = Pattern.compile("(?i).*\\.m3u8?$"), NAMES = Pattern.compile("(?i).*\\.(mp4|m4v|webm|mkv|mov|avi|gif|ogv|flv|ts|m2ts|mp3|m4a|ogg|oga|opus|wav|flac|aac|png|jpe?g|webp|m3u8?)$");

    /** Goes where the link leads and says what there is to be shown. What is opened must be closed by whoever asked. */
    static Source find(String link) throws IOException, InterruptedException {
        URI u = address(link); String title = ""; String h = host(u); String no = shut(h); if (no != null) throw new No("site", no); if (ADULT.matcher(h).find()) throw new No("adult"); u = door(u, h);
        for (int i = 0; i < 5; i++) {
            check(u); Page p = "http".equals(u.getScheme()) ? icy(u) : null; if (p == null) p = get(u); good(p); String t = p.type, path = p.at.getPath() == null ? "" : p.at.getPath(); h = host(p.at); no = shut(h); if (no != null) { p.close(); throw new No("site", no); }
            if (t.contains("mpegurl") || LIST.matcher(path).matches() && !t.startsWith("video/mp4") || t.equals("audio/x-scpls") || path.toLowerCase(Locale.ROOT).endsWith(".pls")) {
                String s = new String(all(p, 4 << 20), StandardCharsets.UTF_8); if (title.isEmpty()) title = named(p); if (s.contains("#EXT-X-")) return new Source(Shape.LIST, title, p, s);
                Matcher m = Pattern.compile("(?im)^(?:File\\d+=)?\\s*(https?://\\S+)").matcher(s); if (!m.find()) throw new No("kind"); u = address(m.group(1)); continue;                       // a short list of the old kind: the first address on it
            }
            if (t.equals("text/html") || t.equals("application/xhtml+xml")) {
                String s = new String(all(p, 6 << 20), StandardCharsets.UTF_8); if (i > 1) throw new No("page"); String n = inner(s, "og:title"); if (n.isEmpty()) { Matcher m = Pattern.compile("(?is)<title[^>]*>(.*?)</title>").matcher(s); if (m.find()) n = plain(m.group(1)); } if (!n.isBlank()) title = n;
                URI v = open(s, p.at); if (v == null) throw new No(h.equals("t.me") ? "post" : h.contains("drive.") && h.contains("google") ? "closed" : "page"); if (shut(host(v)) != null) throw new No("site", shut(host(v))); u = v; continue;
            }
            if (t.startsWith("text/") && !NAMES.matcher(path).matches() || t.equals("application/json") || t.equals("application/pdf") || t.equals("application/dash+xml")) { p.close(); throw new No("kind"); }
            boolean endless = p.size < 0 && (p.head.firstValue("icy-name").isPresent() || p.head.firstValue("icy-metaint").isPresent() || t.startsWith("audio/") && !NAMES.matcher(path).matches());
            if (endless) { String n = p.head.firstValue("icy-name").orElse(""); return new Source(Shape.STREAM, n.isBlank() ? title.isEmpty() ? host(p.at) : title : plain(letters(n)), p, null); }
            return new Source(Shape.FILE, title.isEmpty() ? named(p) : title, p, null);
        }
        throw new No("page");
    }
    /** Places that keep a file behind a page of their own, and have a door of their own to it. */
    private static URI door(URI u, String h) throws IOException, InterruptedException {
        String path = u.getPath() == null ? "" : u.getPath(), q = u.getRawQuery() == null ? "" : u.getRawQuery();
        if ((h.startsWith("disk.yandex.") || h.equals("yadi.sh") || h.startsWith("disk.360.yandex.")) && path.length() > 3) {                                                  // their own book of doors, open to everybody
            Page p = get(URI.create("https://cloud-api.yandex.net/v1/disk/public/resources/download?public_key=" + URLEncoder.encode(u.toString(), StandardCharsets.UTF_8))); if (p.code == 404 || p.code == 403) { p.close(); throw new No("closed"); } good(p);
            Matcher m = Pattern.compile("\"href\"\\s*:\\s*\"([^\"]+)\"").matcher(new String(all(p, 1 << 20), StandardCharsets.UTF_8)); if (!m.find()) throw new No("closed"); return address(m.group(1).replace("\\/", "/").replace("\\u0026", "&"));
        }
        if (h.equals("drive.google.com") || h.equals("docs.google.com")) { Matcher m = Pattern.compile("(?:/file/d/|/d/|[?&]id=)([\\w-]{15,})").matcher(path + "?" + q); if (m.find()) return URI.create("https://drive.usercontent.google.com/download?id=" + m.group(1) + "&export=download&confirm=t"); throw new No("page"); }
        if (under(h, "dropbox.com")) { String r = ("&" + q).replaceAll("&(dl|raw)=\\d", ""); return URI.create("https://" + u.getHost() + u.getRawPath() + "?" + (r.length() > 1 ? r.substring(1) + "&" : "") + "dl=1"); }
        if (h.equals("t.me") || h.equals("telegram.me")) { Matcher m = Pattern.compile("^/(?:s/)?(\\w{4,})/(\\d+)").matcher(path); if (!m.find() || m.group(1).equals("joinchat")) throw new No("post"); return URI.create("https://t.me/" + m.group(1) + "/" + m.group(2) + "?embed=1&mode=tme"); }
        if (h.equals("discord.com") || h.equals("discordapp.com")) throw new No("discord");
        if (h.equals("i.imgur.com") && path.endsWith(".gifv")) return URI.create("https://i.imgur.com" + path.substring(0, path.length() - 4) + "mp4");
        return u;
    }
    /** What a place says of its own film to everybody: the card that a link gets when the film itself stays where it is. {@code wide}: how many times it is wider than high, 0 when nobody said. */
    record Card(String site, String title, String by, URI link, byte[] picture, double wide) { }
    /** The books in which such places keep name and picture of every film, made for those who show a link to it. */
    private static final String[][] BOOKS = {{"youtube.com youtu.be", "https://www.youtube.com/oembed?format=json&url="}, {"tiktok.com", "https://www.tiktok.com/oembed?url="}, {"rutube.ru", "https://rutube.ru/api/oembed/?format=json&url="}, {"vimeo.com", "https://vimeo.com/api/oembed.json?url="}, {"soundcloud.com", "https://soundcloud.com/oembed?format=json&url="}, {"spotify.com", "https://open.spotify.com/oembed?url="}, {"dailymotion.com dai.ly", "https://www.dailymotion.com/services/oembed?format=json&url="}};
    /** The card of a link; null when there is nothing to put on it. */
    static Card card(String link) throws IOException, InterruptedException {
        URI u = address(link), at = u; String h = host(u), site = shut(h), title = "", by = "", pic = ""; double wide = 0; boolean book = false, lost = false; if (ADULT.matcher(h).find()) throw new No("adult");
        for (String[] b : BOOKS) if (under(h, b[0].split(" "))) try {
            Page p = get(URI.create(b[1] + URLEncoder.encode(u.toString(), StandardCharsets.UTF_8))); book = true; if (p.code >= 300) { System.err.println("[monolith_f35b] card of " + h + ": " + p.code); lost = p.code == 400 || p.code == 404 || p.code == 410; p.close(); break; } String s = new String(all(p, 1 << 20), StandardCharsets.UTF_8); title = word(s, "title"); by = word(s, "author_name"); pic = word(s, "thumbnail_url");
            if (b[0].startsWith("youtube")) { double x = number(s, "width"), y = number(s, "height"); if (x > 0 && y > 0) wide = x / y; } break;                              // their pictures have black beams around the film
        } catch (IOException e) { System.err.println("[monolith_f35b] card of " + h + ": " + e); }
        if (title.isBlank() && pic.isBlank()) try {                                               // it keeps no such book: then what the page says for everybody who shows a link to it
            Page p = get(h.equals("t.me") || h.equals("telegram.me") ? URI.create("https://t.me" + u.getRawPath().replaceFirst("^/s/", "/")) : u);
            if (p.code >= 300 || !p.type.contains("html")) p.close(); else { String s; try (InputStream in = p.in) { s = new String(in.readNBytes(3 << 20), StandardCharsets.UTF_8); } at = p.at; title = inner(s, "og:title"); pic = inner(s, "og:image"); if (h.equals("t.me") || h.equals("telegram.me")) { String t = inner(s, "og:description"); if (!t.isBlank()) { by = title; title = t; } } if (title.isBlank() && !book) { Matcher m = Pattern.compile("(?is)<title[^>]*>(.*?)</title>").matcher(s); if (m.find()) title = plain(m.group(1)); } }
        } catch (IOException e) { System.err.println("[monolith_f35b] card of " + h + ": " + e); }
        if (lost && title.isBlank()) throw new No("gone"); byte[] b = null; if (!pic.isBlank()) try { Page p = get(join(at, pic)); good(p); b = all(p, 8 << 20); } catch (IOException e) { System.err.println("[monolith_f35b] picture of " + h + ": " + e); }
        return site == null && title.isBlank() && b == null ? null : new Card(site != null ? site : h.equals("t.me") || h.equals("telegram.me") ? "Telegram" : h.equals("vimeo.com") ? "Vimeo" : h, title, by, u, b, wide);
    }
    private static double number(String s, String name) { Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"?(\\d{1,5})\\b").matcher(s); return m.find() ? Integer.parseInt(m.group(1)) : 0; }
    private static String word(String s, String name) {
        Matcher m = Pattern.compile("\"" + name + "\"\\s*:\\s*\"([^\"\\\\]*+(?:\\\\.[^\"\\\\]*+)*+)\"").matcher(s); if (!m.find()) return ""; Matcher e = Pattern.compile("\\\\(?:u([0-9a-fA-F]{4})|(.))").matcher(m.group(1)); StringBuilder b = new StringBuilder();
        while (e.find()) e.appendReplacement(b, Matcher.quoteReplacement(e.group(1) != null ? "" + (char) Integer.parseInt(e.group(1), 16) : switch (e.group(2)) { case "n", "t", "r", "b", "f" -> " "; default -> e.group(2); })); e.appendTail(b); return plain(b.toString());
    }
    /** What the page tells of itself under this name. */
    private static String inner(String s, String name) {
        Matcher m = Pattern.compile("(?is)<meta\\b[^>]*>").matcher(s);
        while (m.find()) { String t = m.group(); if (!Pattern.compile("(?i)\\b(?:property|name)\\s*=\\s*[\"']" + Pattern.quote(name) + "[\"']").matcher(t).find()) continue; Matcher c = Pattern.compile("(?is)\\bcontent\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')").matcher(t); if (c.find()) return plain(c.group(1) != null ? c.group(1) : c.group(2)); }
        return "";
    }
    /** A film that stands open on a page: what it names as its film, or the first one in it. */
    private static URI open(String s, URI at) throws No {
        String type = inner(s, "og:video:type"); for (String n : new String[]{"og:video:secure_url", "og:video:url", "og:video", "twitter:player:stream", "og:audio"}) { String v = inner(s, n); if (!v.isBlank() && (type.startsWith("video/") || NAMES.matcher(v.replaceFirst("[?#].*$", "")).matches())) return join(at, v); }
        Matcher m = Pattern.compile("(?is)<(?:video|source|audio)\\b[^>]*?\\bsrc\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)')").matcher(s);
        while (m.find()) { String v = plain(m.group(1) != null ? m.group(1) : m.group(2)); if (!v.startsWith("blob:") && !v.startsWith("data:")) return join(at, v); }
        return null;
    }
    static String plain(String s) {
        s = s.replaceAll("(?s)<[^>]*>", " ").replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'").replace("&#039;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " "); Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]{1,6});").matcher(s); StringBuilder b = new StringBuilder();
        while (m.find()) { int c; try { c = Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16); } catch (NumberFormatException e) { c = ' '; } m.appendReplacement(b, Matcher.quoteReplacement(Character.isValidCodePoint(c) && c > 31 ? new String(Character.toChars(c)) : " ")); } m.appendTail(b); return b.toString().replaceAll("\\s+", " ").strip();
    }
    /** What a file is called: by its own word, or by the end of its address. */
    private static String named(Page p) {
        String d = p.head.firstValue("content-disposition").orElse(""), n = ""; Matcher m = Pattern.compile("(?i)filename\\*\\s*=\\s*(?:UTF-8|utf-8)''([^;]+)").matcher(d);
        try { if (m.find()) n = URLDecoder.decode(m.group(1).trim().replace("+", "%2B"), StandardCharsets.UTF_8); else { m = Pattern.compile("(?i)filename\\s*=\\s*\"?([^\";]+)").matcher(d); if (m.find()) n = new String(m.group(1).getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8); } } catch (IllegalArgumentException e) { n = ""; }
        if (n.isBlank()) { String s = p.at.getPath() == null ? "" : p.at.getPath(); while (s.endsWith("/")) s = s.substring(0, s.length() - 1); n = s.substring(s.lastIndexOf('/') + 1); if (n.toLowerCase(Locale.ROOT).matches("(index|playlist|master|stream|live|video|chunklist.*|mono)\\.m3u8?")) return host(p.at); }
        int i = n.lastIndexOf('.'); if (i > 0 && n.length() - i < 7) n = n.substring(0, i); n = n.replace('_', ' ').strip(); return n.isEmpty() ? host(p.at) : n;
    }
    private Web() { }
}
