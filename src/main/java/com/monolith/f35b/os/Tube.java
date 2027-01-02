package com.monolith.f35b.os;

import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.Conf;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A screen shows what a link leads to. The server goes there once for everybody, cuts what it finds into pieces of half a minute and hands them out like any
 * other film of the television, so that all who stand before the screen see the same second of it, on a telephone as well. The first piece is ready after a few
 * seconds, the rest is made while it plays. A broadcast goes on as long as somebody looks at it.
 */
final class Tube {
    private static final int PIECE = 30, LIVE = 8, KEEP = 12, AT_WORK = 4, MOST = 14; private static final long IDLE = 180_000, DAY = 86_400_000L;
    private static final class One {
        final String id; String title = "", by = "", who = "", host = "", link = "", site = "", author = "", kept = ""; boolean tv = true, ready; volatile boolean live, enough; long start; final long made = System.currentTimeMillis(); volatile long asked = made;
        final List<Media.Track> parts = new ArrayList<>(); long bytes; volatile String state = "look"; volatile float part = -1; String wrong = "", what = ""; volatile boolean stop, told; float shown = -2;
        One(String id) { this.id = id; }
        long length() { long n = 0; for (Media.Track t : parts) n += t.ms(); return n; }
        boolean over() { return ready || !wrong.isEmpty(); }
    }
    private static final Map<String, One> ALL = new LinkedHashMap<>(); private static final Map<UUID, ArrayDeque<Long>> ASKED = new HashMap<>(); private static long next = 1; private static boolean dirty;

    static { Web.way = h -> h.equals("t.me") || h.endsWith(".telesco.pe") || h.endsWith(".telegram.org") || h.endsWith(".cdn-telegram.org") || h.endsWith(".discordapp.com") || h.endsWith(".discordapp.net") ? messengers() : null; }
    private static java.net.http.HttpClient mail; private static String mailBy = "";
    private static synchronized java.net.http.HttpClient messengers() { String p = Bridge.set == null ? "" : Bridge.set.proxy; if (p == null || p.isBlank()) return null; if (mail == null || !p.equals(mailBy)) { mail = Mail.net(Bridge.set, java.net.http.HttpClient.Redirect.NEVER); mailBy = p; } return mail; }

    // ------------------------------------------------------------------ what is asked
    /** "tube": {@code u} a link, with {@code pos} for the set that is to show it or without one for the television in the hand; {@code on} somebody looks at it; {@code del} take it away. */
    static void hear(ServerPlayer p, CompoundTag t) {
        String on = t.getStringOr("on", ""), del = t.getStringOr("del", ""); if (!on.isEmpty()) { One o = ALL.get(on); if (o != null) o.asked = System.currentTimeMillis(); return; }
        if (!del.isEmpty()) { One o = ALL.get(del); if (o != null && mine(p, o)) drop(o); return; }
        String link = t.getStringOr("u", "").strip(); OsBlocks.Caster c = null; BlockPos at = null;
        if (t.contains("pos")) {
            at = BlockPos.of(t.getLongOr("pos", 0)); if (!p.blockPosition().closerThan(at, 16) || !p.level().isLoaded(at) || !p.mayBuild() || !(p.level().getBlockEntity(at) instanceof OsBlocks.Caster q)) { no(p, "far"); return; } if (q.tv()) { at = q.root(); if (!(p.level().getBlockEntity(at) instanceof OsBlocks.Caster r)) return; c = r; } else c = q;
        } else if (!OsServer.linked(p)) return;
        if (c != null && t.contains("lib")) { shelf(p, t.getLongOr("lib", 0), c, at); return; }
        String rule = Conf.main.tv_links; boolean staff = Staff.commander(p); if (rule.equals("off") || rule.equals("staff") && !staff) { no(p, "off"); return; } if (link.isEmpty()) { no(p, "link"); return; }
        long now = System.currentTimeMillis(); var q = ASKED.computeIfAbsent(p.getUUID(), k -> new ArrayDeque<>()); while (!q.isEmpty() && now - q.peekFirst() > 3_600_000) q.pollFirst(); if (!staff && q.size() >= 20) { no(p, "much"); return; }
        int work = 0; for (One o : ALL.values()) if (!o.over() && !o.live) { work++; if (o.who.equals(p.getStringUUID()) && o.parts.isEmpty()) { no(p, "busy"); return; } } if (work >= AT_WORK) { no(p, "busy"); return; }
        int shows = 0; for (One o : ALL.values()) if (o.live && !o.over()) shows++; boolean full = shows >= AT_WORK;
        q.addLast(now); One o = new One("web/" + next++); o.tv = c == null || c.tv(); o.by = p.getGameProfile().name(); o.who = p.getStringUUID(); try { o.host = Web.host(Web.address(link)); } catch (IOException e) { no(p, "link"); return; } o.title = o.host; ALL.put(o.id, o);
        System.out.println("[monolith_f35b] link: " + o.by + " puts on " + (o.tv ? "a screen" : "a radio") + " " + (link.length() > 300 ? link.substring(0, 300) : link).replaceAll("\\p{Cntrl}", " "));
        if (c != null) tune(p, c, at, o); CompoundTag a = new CompoundTag(); a.putString("yes", o.id); OsServer.tell(p, "tube", a); show(o); MinecraftServer s = OsServer.server(); Thread w = new Thread(() -> work(s, o, link, full), "monolith-" + o.id.replace('/', '-')); w.setDaemon(true); w.setPriority(Thread.MIN_PRIORITY + 1); w.start();
    }
    private static void tune(ServerPlayer p, OsBlocks.Caster c, BlockPos at, One o) { c.station = o.id; c.on = true; c.setChanged(); p.level().sendBlockUpdated(at, c.getBlockState(), c.getBlockState(), 3); }
    /** A film or a song of the common shelf on a set in the world. It is here already, and nothing has to be made of it; whoever asks for it again sees it from its beginning. */
    private static void shelf(ServerPlayer p, long id, OsBlocks.Caster c, BlockPos at) {
        CompoundTag f = Shelf.whole(id); if (f == null) { no(p, "gone"); return; } boolean tv = f.getStringOr("k", "").equals("video"); if (tv != c.tv()) { no(p, "kind"); return; } String h = f.getStringOr("fh", ""), n = f.getStringOr("n", "?"); int dot = n.lastIndexOf('.'); String title = line((dot > 0 ? n.substring(0, dot) : n).replace('_', ' '), 60); MinecraftServer s = OsServer.server(); Path file = OsServer.files().resolve(h);
        OsServer.beside(() -> {
            int ms; long z; try { byte[] b = Files.readAllBytes(file); ms = Media.millis(b); z = b.length; } catch (IOException e) { ms = 0; z = 0; } int took = ms; long size = z;
            s.execute(() -> {
                if (OsServer.server() != s || p.hasDisconnected()) return; if (took < 200) { no(p, "kind"); return; } long now = System.currentTimeMillis(); One o = null; for (One q : ALL.values()) if (q.ready && q.tv == tv && q.parts.size() == 1 && q.parts.get(0).hash().equals(h)) o = q;
                if (o == null) { o = new One("web/" + next++); o.title = title.isEmpty() ? "?" : title; o.tv = tv; o.by = p.getGameProfile().name(); o.who = p.getStringUUID(); o.parts.add(new Media.Track(o.title, h, size, took, null)); o.bytes = size; o.state = ""; o.ready = true; ALL.put(o.id, o); }
                o.start = now + 1500; o.asked = now; dirty = true; tune(p, c, at, o); CompoundTag a = new CompoundTag(); a.putString("yes", o.id); OsServer.tell(p, "tube", a); show(o);
            });
        });
    }
    private static boolean mine(ServerPlayer p, One o) { return o.who.equals(p.getStringUUID()) || Staff.commander(p); }
    private static void no(ServerPlayer p, String why) { CompoundTag a = new CompoundTag(); a.putString("no", why); OsServer.tell(p, "tube", a); }

    // ------------------------------------------------------------------ what the others are told
    private static CompoundTag write(One o) {
        CompoundTag c = new CompoundTag(); ListTag l = new ListTag(); c.putString("id", o.id); c.putString("name", o.title); c.putString("by", o.by); c.putString("who", o.who); c.putBoolean("tv", o.tv); c.putLong("from", o.start); c.putBoolean("open", !o.over()); c.putBoolean("live", o.live); c.putString("st", o.state); c.putFloat("p", o.part); if (!o.link.isEmpty()) { c.putString("u", o.link); c.putString("site", o.site); c.putString("au", o.author); c.putString("k", o.kept); } if (!o.wrong.isEmpty()) { c.putString("e", o.wrong); c.putString("w", o.what); }
        for (Media.Track t : o.parts) { CompoundTag q = new CompoundTag(); q.putString("h", t.hash()); q.putLong("n", t.size()); q.putInt("ms", t.ms()); l.add(q); } c.put("tracks", l); c.putLong("now", System.currentTimeMillis()); return c;
    }
    private static void show(One o) { MinecraftServer s = OsServer.server(); if (s == null) return; CompoundTag c = write(o); o.shown = o.part; for (ServerPlayer p : s.getPlayerList().getPlayers()) OsServer.tell(p, "tube", c); }
    static void hello(ServerPlayer p) { for (One o : ALL.values()) OsServer.tell(p, "tube", write(o)); }
    private static void drop(One o) {
        o.stop = true; if (ALL.remove(o.id) == null) return; dirty = true; Set<String> still = kept(); still.addAll(Shelf.kept()); for (Media.Track t : o.parts) if (!still.contains(t.hash())) gone(t.hash());
        CompoundTag c = new CompoundTag(); c.putString("gone", o.id); MinecraftServer s = OsServer.server(); if (s != null) for (ServerPlayer p : s.getPlayerList().getPlayers()) OsServer.tell(p, "tube", c);
    }
    private static void gone(String h) { try { Files.deleteIfExists(OsServer.files().resolve(h)); } catch (IOException e) { /* the next cleaning takes it */ } }
    static Set<String> kept() { Set<String> s = new HashSet<>(); for (One o : ALL.values()) for (Media.Track t : o.parts) s.add(t.hash()); return s; }

    // ------------------------------------------------------------------ one link on its way, off the thread of the game
    private static void work(MinecraftServer s, One o, String link, boolean full) {
        Path dir = null; String wrong = "", what = "";
        try {
            if (!Fit.ffmpeg()) throw new Web.No("tool"); dir = Files.createTempDirectory("monolith-tube"); Web.Source q; try { q = Web.find(link); } catch (Web.No e) { if (!o.tv || !Set.of("site", "page", "post").contains(e.why)) throw e; card(s, o, link, e, dir); return; }
            String n = line(q.title(), 60), title = n.isEmpty() ? o.host : n; Path out = Files.createDirectories(dir.resolve("out"));
            switch (q.shape()) {
                case FILE -> {
                    s.execute(() -> { o.title = title; o.state = "load"; if (ALL.containsKey(o.id)) show(o); }); Path f = dir.resolve("in"); load(o, q.page(), f); String kind = kind(f); if (kind == null) throw new Web.No("kind");
                    s.execute(() -> { o.state = "make"; o.part = -1; if (ALL.containsKey(o.id)) show(o); }); Look l = look(f, kind); if (!l.picture && !l.sound) throw new Web.No("kind"); make(s, o, out, before(f, kind), l, null);
                }
                case LIST -> {
                    Hls h = Hls.open(q.page().at(), q.text(), o.tv); boolean live = h.live(); if (live && full) throw new Web.No("busy"); o.live = live; s.execute(() -> { o.title = title; o.state = "make"; if (ALL.containsKey(o.id)) show(o); });
                    Path f = dir.resolve("in"); Files.write(f, h.taste()); String kind = kind(f); if (kind == null) throw new Web.No("kind"); Look l = look(f, kind);
                    if (h.sound != null && !live) {                                                                        // the sound lies by itself: both are fetched first, then put together
                        Path a = dir.resolve("sound"); long most = most(); s.execute(() -> o.state = "load"); for (var e : Map.of(f, h, a, h.sound).entrySet()) try (OutputStream w = new Capped(Files.newOutputStream(e.getKey()), most)) { e.getValue().pour(w, () -> o.stop); } String ka = kind(a); if (ka == null) throw new Web.No("kind");
                        s.execute(() -> o.state = "make"); List<String> in = new ArrayList<>(before(f, kind)); in.addAll(before(a, ka)); make(s, o, out, in, new Look(l.picture, true, 0, true), null);
                    } else { Files.delete(f); if (!l.picture && !l.sound) throw new Web.No("kind"); make(s, o, out, List.of("-protocol_whitelist", "pipe", "-f", kind, "-i", "pipe:0"), l, w -> h.pour(w, () -> o.stop)); }
                }
                case STREAM -> {
                    if (full) { q.page().close(); throw new Web.No("busy"); } o.live = true; s.execute(() -> { o.title = title; o.state = "make"; if (ALL.containsKey(o.id)) show(o); }); InputStream in = q.page().in(); byte[] head = in.readNBytes(1 << 14); Path f = dir.resolve("in"); Files.write(f, head); String kind = kind(f); Files.delete(f); String t = q.page().type();
                    if (kind == null) kind = t.contains("aac") ? "aac" : t.contains("mpeg") || t.contains("mp3") ? "mp3" : null; if (kind == null || !Set.of("mp3", "aac", "ogg", "flac").contains(kind)) { in.close(); throw new Web.No("kind"); }
                    make(s, o, out, List.of("-protocol_whitelist", "pipe", "-f", kind, "-i", "pipe:0"), new Look(false, true, 0, false), w -> { try (in) { w.write(head); byte[] b = new byte[1 << 14]; for (int k; !o.stop && (k = in.read(b)) > 0; ) { w.write(b, 0, k); w.flush(); } } });
                }
            }
            if (!o.stop && !o.told) wrong = o.live ? "over" : "kind";
        } catch (Web.No e) { wrong = e.why; what = e.what; } catch (Fit.No e) { wrong = e.why; } catch (IOException e) { wrong = o.stop ? "" : "net"; if (!o.stop) System.err.println("[monolith_f35b] link " + o.id + ": " + e); } catch (InterruptedException e) { wrong = "net"; } catch (RuntimeException | LinkageError e) { wrong = "net"; System.err.println("[monolith_f35b] link " + o.id + ": " + e); } finally { sweep(dir); }
        String a = wrong, b = what; s.execute(() -> {
            if (OsServer.server() != s || ALL.get(o.id) != o) return; if (o.live && o.told && a.isEmpty()) { o.wrong = "over"; } else if (o.parts.isEmpty()) { o.wrong = a.isEmpty() ? "net" : a; o.what = b; } else if (o.live) o.wrong = a.isEmpty() ? "over" : a; else { o.ready = true; dirty = true; }          // what has come of a film before the line broke is shown all the same
            if (!o.wrong.isEmpty()) System.out.println("[monolith_f35b] link " + o.id + ": " + o.wrong + " " + o.what); o.state = ""; show(o);
        });
    }
    /** A place that shows its films only at home still tells everybody their name and their picture. That is put on the wall, and whoever wants to see the film opens it at his own place. */
    private static void card(MinecraftServer s, One o, String link, Web.No no, Path dir) throws IOException, InterruptedException {
        Web.Card k = Web.card(link); if (k == null) throw no; String n = line(k.title(), 120), by = line(k.by(), 40), title = n.isEmpty() ? k.site() : n;
        s.execute(() -> { o.title = title; o.link = k.link().toString(); o.site = k.site(); o.author = by; o.kept = no.why; o.state = "make"; if (ALL.containsKey(o.id)) show(o); });
        if (k.picture() != null) try { Path f = dir.resolve("in"); Files.write(f, k.picture()); String kind = kind(f); if (kind != null && (kind.endsWith("_pipe") || kind.equals("gif"))) make(s, o, Files.createDirectories(dir.resolve("out")), before(f, kind), new Look(true, false, 0, false, true, k.wide()), null); } catch (Web.No | Fit.No e) { /* then a card without a picture */ }
        s.execute(() -> { if (OsServer.server() != s || ALL.get(o.id) != o) return; System.out.println("[monolith_f35b] link " + o.id + ": a card of " + o.site + (o.parts.isEmpty() ? " without a picture" : "")); o.ready = true; dirty = true; o.state = ""; show(o); });
    }
    /** What strangers have written, as one line of our own. */
    private static String line(String s, int most) { s = s.replaceAll("[\\p{Cntrl}§]", " ").replace('|', '/').replaceAll("\\s+", " ").strip(); return s.length() > most ? s.substring(0, most).strip() + "…" : s; }
    private static boolean idle(One o) { return System.currentTimeMillis() - o.asked > IDLE; }
    private static long most() { return Math.max(16, Conf.main.tv_link_mb) * (1L << 20); }
    private static final class Capped extends java.io.FilterOutputStream { private long left; Capped(OutputStream o, long most) { super(o); left = most; } @Override public void write(byte[] b, int at, int n) throws IOException { if ((left -= n) < 0) throw new Web.No("big"); out.write(b, at, n); } }
    private static void load(One o, Web.Page p, Path to) throws IOException {
        long most = most(), n = 0; if (p.size() > most) { p.close(); throw new Web.No("big"); } byte[] b = new byte[1 << 16];
        try (InputStream in = p.in(); OutputStream out = Files.newOutputStream(to)) { for (int k; (k = in.read(b)) > 0; ) { if (o.stop) throw new IOException("nobody wants it any more"); n += k; if (n > most) throw new Web.No("big"); out.write(b, 0, k); if (p.size() > 0) o.part = n / (float) p.size(); } }
        if (n < 16 || p.size() > 0 && n < p.size()) throw new Web.No("net");
    }
    private static void sweep(Path dir) { if (dir == null) return; try (var l = Files.walk(dir)) { for (Path f : l.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(f); } catch (IOException e) { /* the system clears its own folder */ } }

    // ------------------------------------------------------------------ what it is, and the tool
    /** What kind of file it is by its first bytes, in the words of the tool; null when it is none that shows or sounds. Lists of other files are never given to it. */
    private static String kind(Path f) throws IOException {
        byte[] b; try (InputStream in = Files.newInputStream(f)) { b = in.readNBytes(4096); } if (b.length < 16) return null; int x = b[0] & 255, y = b[1] & 255; String s = new String(b, 0, 16, StandardCharsets.ISO_8859_1);
        if (x == 0x89 && s.startsWith("PNG", 1)) return "png_pipe"; if (x == 0xFF && y == 0xD8) return "jpeg_pipe"; if (s.startsWith("RIFF") && s.startsWith("WEBP", 8)) return "webp_pipe"; if (x == 0x47 && (b.length < 377 || (b[188] & 255) == 0x47 && (b[376] & 255) == 0x47)) return "mpegts"; if (s.startsWith("styp", 4) || s.startsWith("moof", 4) || s.startsWith("sidx", 4)) return "mp4";
        byte[] q = b.length < 64 ? java.util.Arrays.copyOf(b, 64) : b; String m = Fit.moving(q); if (m == null) m = Fit.sound(q); return m == null ? null : switch (m) { case "mkv", "mka" -> "matroska"; case "ogv" -> "ogg"; case "m4a" -> "mp4"; case "wma" -> "asf"; default -> m; };
    }
    private static List<String> before(Path f, String kind) { List<String> l = new ArrayList<>(List.of("-protocol_whitelist", "file", "-f", kind)); if (kind.equals("gif")) l.addAll(List.of("-ignore_loop", "0")); l.addAll(List.of("-i", f.toString())); return l; }
    /** Is there a picture in it, a sound; {@code apart}: the sound is the second file. */
    private record Look(boolean picture, boolean sound, double secs, boolean apart, boolean card, double wide) { Look(boolean picture, boolean sound, double secs, boolean apart) { this(picture, sound, secs, apart, false, 0); } }
    private static Look look(Path f, String kind) throws IOException, InterruptedException {
        List<String> c = new ArrayList<>(List.of(Fit.tool(), "-hide_banner", "-nostdin", "-protocol_whitelist", "file", "-f", kind, "-i", f.toString())); Process p = new ProcessBuilder(c).redirectErrorStream(true).start(); p.getOutputStream().close(); byte[] b = p.getInputStream().readNBytes(1 << 18); if (!p.waitFor(20, TimeUnit.SECONDS)) p.destroyForcibly();
        boolean v = false, a = false; String s = new String(b, StandardCharsets.UTF_8); Matcher m = Pattern.compile("Stream #\\d+:\\d+[^\\n]*?: (Video|Audio): ([^\\n]*)").matcher(s); while (m.find()) if (m.group(1).equals("Audio")) a = true; else if (!m.group(2).contains("(attached pic)")) v = true;
        double d = 0; m = Pattern.compile("Duration: (\\d+):(\\d\\d):(\\d\\d(?:\\.\\d+)?)").matcher(s); if (m.find()) d = Integer.parseInt(m.group(1)) * 3600 + Integer.parseInt(m.group(2)) * 60 + Double.parseDouble(m.group(3)); return new Look(v, a, d, false);
    }
    private interface Spring { void pour(OutputStream out) throws IOException, InterruptedException; }

    /** Runs the tool and hands over every piece the moment it is whole. Two threads of it at most, and behind the game in everything. */
    private static void make(MinecraftServer s, One o, Path out, List<String> in, Look l, Spring spring) throws IOException, InterruptedException, Fit.No {
        boolean still = in.stream().anyMatch(x -> x.endsWith("_pipe")), gif = in.contains("gif"), mp3 = true;
        for (int go = 0; go < 2; go++) {
            List<String> c = new ArrayList<>(Fit.polite() ? List.of("nice", "-n", "15") : List.of()); c.addAll(List.of(Fit.tool(), "-hide_banner", "-loglevel", "error", "-y", "-threads", "2")); if (spring == null) c.add("-nostdin"); c.addAll(in); c.addAll(List.of("-map_metadata", "-1"));
            if (!o.live) c.addAll(List.of("-t", "" + (still || l.card ? 8 : gif ? 12 : Math.max(1, Conf.main.tv_link_minutes) * 60))); String aud = (l.apart ? "1" : "0") + ":a:0", size = "scale=w='min(640,iw)':h='min(480,ih)':force_original_aspect_ratio=decrease:force_divisible_by=2";
            if (l.card) c.addAll(List.of("-filter_complex", "[0:v:0]" + (l.wide > .2 && l.wide < 5 ? String.format(java.util.Locale.ROOT, "crop=w='min(iw,ih*%1$.4f)':h='min(ih,iw/%1$.4f)',", l.wide) : "") + "format=yuv420p,split[a][b];[a]scale=32:18,scale=640:360:flags=bicubic,setsar=1[c];[b]scale=640:360:force_original_aspect_ratio=decrease:force_divisible_by=2,setsar=1[d];[c][d]overlay=(W-w)/2:(H-h)/2,drawbox=x=0:y=0:w=iw:h=ih:color=black@0.25:t=fill,drawbox=x=0:y=ih*0.58:w=iw:h=ih*0.42:color=black@0.62:t=fill,loop=loop=15:size=1:start=0,setpts=N/2/TB,fps=2[v]", "-map", "[v]"));          // the picture as it is, its own colours around it, and a dark place below for the words
            else if (o.tv && l.picture) { c.addAll(List.of("-map", "0:v:0")); if (l.sound) c.addAll(List.of("-map", aud + "?")); c.addAll(List.of("-vf", (still ? "loop=loop=15:size=1:start=0,setpts=N/2/TB," : "") + size + (still ? ",fps=2" : ",fps=15"))); }
            else if (o.tv) c.addAll(List.of("-filter_complex", "[" + aud + "]asplit[a][b];[b]showwaves=s=480x270:mode=cline:rate=15:colors=0xE0A030:scale=sqrt,format=yuv420p[v]", "-map", "[v]", "-map", "[a]")); else c.addAll(List.of("-vn", "-map", aud));
            if (o.tv) c.addAll(List.of("-c:v", "mjpeg", "-q:v", still || l.card ? "4" : "7", "-pix_fmt", "yuvj420p")); if (l.sound) c.addAll(mp3 ? List.of("-c:a", "libmp3lame", "-ar", "44100", "-ac", "2", "-b:a", "112k") : List.of("-c:a", "pcm_s16le", "-ar", "22050", "-ac", "1"));
            String end = o.tv ? "avi" : mp3 ? "mp3" : "wav"; c.addAll(List.of("-f", "segment", "-segment_format", end, "-segment_time", "" + (o.live ? LIVE : PIECE), "-reset_timestamps", "1", out.resolve("p%06d." + end).toString()));
            Path log = out.resolve("log.txt"); Process p = new ProcessBuilder(c).directory(out.toFile()).redirectErrorStream(true).redirectOutput(log.toFile()).start(); IOException[] broke = {null}; Thread w = null;
            if (spring == null) p.getOutputStream().close(); else { w = new Thread(() -> { try (OutputStream to = p.getOutputStream()) { spring.pour(to); } catch (Hls.Full e) { /* it has had enough */ } catch (IOException e) { if (p.isAlive() && !o.stop) broke[0] = e; } catch (InterruptedException e) { /* so be it */ } catch (RuntimeException e) { broke[0] = new IOException(e.toString()); } }, "monolith-tube-in"); w.setDaemon(true); w.start(); }
            int n = 0, got = 0; long last = System.currentTimeMillis();
            try {
                while (true) {
                    boolean over = !p.isAlive(); Path a = out.resolve(String.format("p%06d.%s", n, end)), b = out.resolve(String.format("p%06d.%s", n + 1, end));
                    if (Files.exists(b) || over && Files.exists(a)) { if (Files.exists(a) && piece(s, o, a)) got++; n++; last = System.currentTimeMillis(); continue; } if (over) break;
                    if (o.stop || o.live && idle(o)) { o.stop = true; break; } if (o.enough) break; if (System.currentTimeMillis() - last > (o.live ? 90_000 : 420_000)) { System.err.println("[monolith_f35b] link " + o.id + ": nothing more comes"); break; } Thread.sleep(150);
                }
            } finally { if (p.isAlive()) { p.destroy(); if (!p.waitFor(3, TimeUnit.SECONDS)) p.destroyForcibly(); } if (w != null) w.interrupt(); }
            if (got > 0) return; if (broke[0] != null) throw broke[0]; String say = Files.isRegularFile(log) ? Files.readString(log, StandardCharsets.ISO_8859_1).strip() : ""; if (!say.isEmpty()) System.err.println("[monolith_f35b] ffmpeg: " + say.lines().reduce((x, y) -> y).orElse("")); if (o.stop || spring != null || !l.sound) break; mp3 = false;                       // a tool without the MP3 writer: plain sound
        }
        throw new Web.No("kind");
    }
    /** One piece is whole: it goes among the files of the messages by its sum, and everybody hears of it. */
    private static boolean piece(MinecraftServer s, One o, Path f) throws IOException {
        long z = Files.size(f); if (z < 300 || z > Media.MOST) { Files.deleteIfExists(f); return false; } byte[] b = Files.readAllBytes(f); int ms = Media.millis(b); if (ms < 200) { Files.deleteIfExists(f); return false; } String h = Media.hash(b); Files.createDirectories(OsServer.files()); Path to = OsServer.files().resolve(h); if (Files.isRegularFile(to)) Files.deleteIfExists(f); else Files.move(f, to, StandardCopyOption.REPLACE_EXISTING); o.told = true;
        s.execute(() -> {
            if (OsServer.server() != s || ALL.get(o.id) != o) { if (OsServer.server() == s && !kept().contains(h)) gone(h); return; } long now = System.currentTimeMillis(), all = o.length(); int had = o.parts.size();
            if (o.live ? had == 0 : false) o.start = now + 600_000; else if (had == (o.live ? 1 : 0)) o.start = now + 1500; else if (now - o.start > all) o.start = now - all;                     // it was not ready in time: nothing of it is missed
            o.parts.add(new Media.Track(o.title, h, z, ms, null)); o.bytes += z; o.state = ""; while (o.live && o.parts.size() > KEEP) { Media.Track t = o.parts.remove(0); o.start += t.ms(); o.bytes -= t.size(); if (!kept().contains(t.hash())) gone(t.hash()); } show(o);
            if (!o.live && o.bytes > 1500L << 20) o.enough = true;
        });
        return true;
    }

    // ------------------------------------------------------------------ once a second; and between two games
    static void tick() {
        Web.watch(); long now = System.currentTimeMillis(), room = Math.max(1, Conf.main.tv_links_gb) * (1L << 30), all = 0; List<One> go = new ArrayList<>(); One oldest = null;
        for (One o : ALL.values()) { if (!o.over() && Math.abs(o.part - o.shown) > .04f) show(o); all += o.bytes; if (!o.wrong.isEmpty() && now - o.made > 600_000 && idle(o) || now - o.asked > DAY || o.stop && !o.over()) go.add(o); else if (o.over() && (oldest == null || o.asked < oldest.asked)) oldest = o; }
        for (One o : go) drop(o); if (oldest != null && (ALL.size() > MOST || all > room)) drop(oldest);
    }
    private static Path file() { return OsServer.files().resolveSibling("links.dat"); }
    static void save() {
        if (!dirty || OsServer.server() == null) return; ListTag l = new ListTag(); for (One o : ALL.values()) if (o.ready) l.add(write(o)); CompoundTag t = new CompoundTag(); t.put("all", l); t.putLong("next", next);
        try { Files.createDirectories(file().getParent()); Path tmp = file().resolveSibling("links.tmp"); NbtIo.writeCompressed(t, tmp); Files.move(tmp, file(), StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (IOException e) { System.err.println("[monolith_f35b] links: " + e); }
    }
    static void load() {
        clear(); try {
            if (!Files.isRegularFile(file())) return; CompoundTag t = NbtIo.readCompressed(file(), NbtAccounter.unlimitedHeap()); next = Math.max(1, t.getLongOr("next", 1)); ListTag l = t.getListOrEmpty("all");
            for (int i = 0; i < l.size(); i++) {
                CompoundTag c = l.getCompoundOrEmpty(i); One o = new One(c.getStringOr("id", "")); o.title = c.getStringOr("name", "?"); o.by = c.getStringOr("by", ""); o.who = c.getStringOr("who", ""); o.tv = c.getBooleanOr("tv", true); o.start = c.getLongOr("from", 1); o.state = ""; o.ready = true; o.link = c.getStringOr("u", ""); o.site = c.getStringOr("site", ""); o.author = c.getStringOr("au", ""); o.kept = c.getStringOr("k", ""); ListTag k = c.getListOrEmpty("tracks"); boolean whole = (k.size() > 0 || !o.link.isEmpty()) && o.id.startsWith("web/");
                for (int j = 0; j < k.size(); j++) { CompoundTag q = k.getCompoundOrEmpty(j); String h = q.getStringOr("h", ""); whole &= h.matches("[0-9a-f]{40}") && Files.isRegularFile(OsServer.files().resolve(h)); o.parts.add(new Media.Track(o.title, h, q.getLongOr("n", 0), q.getIntOr("ms", 500), null)); o.bytes += q.getLongOr("n", 0); } if (whole) ALL.put(o.id, o);
            }
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] links: " + e); }
    }
    static void clear() { for (One o : ALL.values()) o.stop = true; ALL.clear(); ASKED.clear(); next = 1; dirty = false; }
    /** For the trials: how it stands with everything that is on. */
    static String told() { StringBuilder b = new StringBuilder(); for (One o : ALL.values()) b.append(o.id).append(' ').append(o.title).append(' ').append(o.state.isEmpty() ? o.ready ? "ready" : o.wrong.isEmpty() ? "plays" : "no:" + o.wrong + ":" + o.what : o.state).append(' ').append(o.parts.size()).append(" parts ").append(o.length() / 1000).append(" s; "); return b.toString(); }
    private Tube() { }
}
