package com.monolith.f35b.os;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * What is on the air. A few stations come with the mod; every folder inside {@code monolith/radio} and {@code monolith/tv} beside the game or the server
 * is one more. Everybody hears the same second of the same song, because it follows from the clock alone.
 */
public final class Media {
    /** {@code hash}: of the file, or "res:" and the name of something in the jar. */
    public record Track(String title, String hash, long size, int ms, Path file) { }
    /** {@code start}: when its first track began, for what somebody has put on by a link; 0 for a programme that goes round by the clock alone. {@code open}: more of it is on its way. */
    public record Station(String id, String name, String en, double freq, boolean tv, List<Track> tracks, long start, boolean open) {
        public Station(String id, String name, String en, double freq, boolean tv, List<Track> tracks) { this(id, name, en, freq, tv, tracks, 0, false); }
        public long length() { long n = 0; for (Track t : tracks) n += t.ms; return n; }
    }
    public static final String SOUND = "(?i).*\\.(ogg|mp3|wav)", VIDEO = "(?i).*\\.avi", PICTURE = "(?i).*\\.(png|jpe?g|bmp)";
    public static final long MOST = 96L << 20;
    private record Known(long size, long time, String hash, int ms) { }
    private static final Map<Path, Known> KNOWN = new HashMap<>();
    private static List<Station> built;

    public static Path root() { return FabricLoader.getInstance().getGameDir().resolve("monolith"); }
    /** Puts a guide into the folder. The words are the mod's own, so a newer mod brings newer ones. A machine that has not been told its language, as many servers have not, takes no Russian letters in the name of a file: there it gets the other name. */
    public static void guide(byte[] words, String name, String plain) {
        for (String n : new String[]{name, plain}) try { Path f = root().resolve(n); Files.createDirectories(root()); if (!Files.exists(f) || !java.util.Arrays.equals(Files.readAllBytes(f), words)) Files.write(f, words); return; } catch (java.nio.file.InvalidPathException e) { /* the plain one, then */ } catch (IOException e) { System.err.println("[monolith_f35b] " + plain + ": " + e.getClass().getSimpleName()); return; }
    }
    public static void guide(String from, String name, String plain) { try (var in = Media.class.getResourceAsStream(from)) { if (in != null) guide(in.readAllBytes(), name, plain); } catch (IOException ignored) { } }
    public static Path radio() { return root().resolve("radio"); }
    public static Path tv() { return root().resolve("tv"); }

    // ------------------------------------------------------------------ stations
    /** Those in the jar: "radio id frequency name|name" and under it "- name|name file milliseconds". */
    public static synchronized List<Station> built() {
        if (built != null) return built;
        List<Station> l = new ArrayList<>();
        var in = Media.class.getResourceAsStream("/data/monolith_f35b/stations.txt");
        if (in != null) try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) {
                if (s.isBlank() || s.charAt(0) == '#') continue;
                if (s.charAt(0) == '-') {
                    int b = s.lastIndexOf(' '), a = s.lastIndexOf(' ', b - 1);
                    l.get(l.size() - 1).tracks.add(new Track(s.substring(2, a), "res:" + s.substring(a + 1, b), 0, Integer.parseInt(s.substring(b + 1).trim()), null));
                } else { String[] w = s.split(" ", 4), n = w[3].split("\\|"); l.add(new Station(w[1], n[0], n[n.length - 1], Double.parseDouble(w[2]), w[0].equals("tv"), new ArrayList<>())); }
            }
        } catch (IOException e) { System.err.println("[monolith_f35b] stations: " + e); }
        return built = l;
    }

    /** Looks through the folders. Reads every new file once, so never call it on the thread of the game. */
    public static synchronized List<Station> scan() {
        List<Station> l = new ArrayList<>(built());
        try { Files.createDirectories(radio()); Files.createDirectories(tv()); } catch (IOException ignored) { }
        for (boolean tv : new boolean[]{false, true}) {
            Path root = tv ? tv() : radio();
            List<Path> dirs = new ArrayList<>(list(root, true));
            dirs.add(0, root);
            for (Path d : dirs) {
                List<Track> t = new ArrayList<>();
                for (Path f : list(d, false)) if (f.getFileName().toString().matches(tv ? VIDEO : SOUND)) { Track k = track(f); if (k != null) t.add(k); }
                if (t.isEmpty()) continue;
                String name = d.equals(root) ? (tv ? "Мой канал" : "Моё радио") : called(d);
                double freq = 88 + Math.floorMod(name.hashCode(), 190) / 10.0;
                var m = java.util.regex.Pattern.compile("^(\\d{2,3}[.,]\\d)\\s+(.+)$").matcher(name);
                if (m.matches()) { freq = Math.max(87.5, Math.min(108, Double.parseDouble(m.group(1).replace(',', '.')))); name = m.group(2); }
                while (near(l, freq, tv)) { freq = Math.round((freq + 0.6) * 10) / 10.0; if (freq > 107.9) freq = 87.7; }
                l.add(new Station((tv ? "tv/" : "radio/") + (d.equals(root) ? "" : d.getFileName()), name, d.equals(root) ? tv ? "My channel" : "My radio" : name, freq, tv, t));
            }
        }
        return List.copyOf(l);
    }
    private static boolean near(List<Station> l, double f, boolean tv) { if (l.size() > 60) return false; for (Station s : l) if (s.tv == tv && Math.abs(s.freq - f) < 0.45) return true; return false; }
    private static List<Path> list(Path d, boolean dirs) {
        try (var s = Files.list(d)) { return s.filter(p -> dirs == Files.isDirectory(p) && !p.getFileName().toString().startsWith(".")).sorted(Comparator.comparing(p -> p.getFileName().toString().toLowerCase(Locale.ROOT))).limit(400).toList(); } catch (IOException e) { return List.of(); }
    }
    private static Track track(Path f) {
        try {
            long size = Files.size(f), time = Files.getLastModifiedTime(f).toMillis();
            if (size > MOST || size < 64) return null;
            Known k = KNOWN.get(f);
            if (k == null || k.size != size || k.time != time) { byte[] b = Files.readAllBytes(f); KNOWN.put(f, k = new Known(size, time, hash(b), millis(b))); }
            return k.ms < 500 ? null : new Track(title(f), k.hash, size, k.ms, f);
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] " + f + ": " + e); return null; }
    }
    /**
     * Where a file of this name lies. A machine that has not been told its language, as many servers and some telephones have not, takes no Russian letters
     * in a name: there it gets a plain one, and a list beside it, titles.txt, keeps what it is called.
     */
    public static Path place(Path dir, String name) {
        try { return dir.resolve(name); } catch (java.nio.file.InvalidPathException e) { /* the plain one, then */ }
        int dot = name.lastIndexOf('.'); String end = dot > 0 && name.length() - dot < 6 ? name.substring(dot).replaceAll("[^A-Za-z0-9.]", "") : "", stem = end.isEmpty() ? name : name.substring(0, dot), n = plain(stem) + " " + hash(name.getBytes(StandardCharsets.UTF_8)).substring(0, 4) + end;
        synchronized (TITLES) { Map<String, String> t = titles(dir); if (!name.equals(t.get(n))) try { Files.createDirectories(dir); Files.writeString(dir.resolve("titles.txt"), n + "\t" + name + "\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND); TITLES.remove(dir); } catch (IOException x) { System.err.println("[monolith_f35b] titles: " + x); } }
        return dir.resolve(n);
    }
    private static final String RU = "абвгдеёжзийклмнопрстуфхцчшщъыьэюяіїєґ"; private static final String[] EN = {"a", "b", "v", "g", "d", "e", "e", "zh", "z", "i", "y", "k", "l", "m", "n", "o", "p", "r", "s", "t", "u", "f", "h", "ts", "ch", "sh", "sch", "", "y", "", "e", "yu", "ya", "i", "yi", "ye", "g"};
    private static String plain(String s) { StringBuilder b = new StringBuilder(); for (char c : s.toCharArray()) { int i = RU.indexOf(Character.toLowerCase(c)); if (i >= 0) { String e = EN[i]; b.append(Character.isUpperCase(c) && !e.isEmpty() ? Character.toUpperCase(e.charAt(0)) + e.substring(1) : e); } else b.append(c < 127 && c >= 32 ? c : '_'); } String n = b.toString().replaceAll("_{2,}", "_").strip(); return n.length() > 60 ? n.substring(0, 60).strip() : n.isEmpty() ? "file" : n; }
    private static final Map<Path, Map<String, String>> TITLES = new HashMap<>();
    private static Map<String, String> titles(Path dir) { synchronized (TITLES) { return TITLES.computeIfAbsent(dir, d -> { Map<String, String> t = new HashMap<>(); try { Path f = d.resolve("titles.txt"); if (Files.isRegularFile(f)) for (String s : Files.readAllLines(f, StandardCharsets.UTF_8)) { int i = s.indexOf('\t'); if (i > 0) t.put(s.substring(0, i), s.substring(i + 1)); } } catch (IOException | RuntimeException e) { /* then their plain names will do */ } return t; }); } }
    /** What it is called, whatever its name on the disk is. */
    public static String called(Path f) { String n = f.getFileName().toString(); Path d = f.getParent(); return d == null ? n : titles(d).getOrDefault(n, n); }
    public static String title(Path f) { String n = called(f); int i = n.lastIndexOf('.'); return (i > 0 ? n.substring(0, i) : n).replace('_', ' ').trim(); }
    public static String hash(byte[] b) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(b)); } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); } }

    // ------------------------------------------------------------------ how long is it
    private static int le(byte[] b, int i) { return b[i] & 255 | (b[i + 1] & 255) << 8 | (b[i + 2] & 255) << 16 | (b[i + 3] & 255) << 24; }
    private static boolean is(byte[] b, int i, String s) { if (i < 0 || i + s.length() > b.length) return false; for (int k = 0; k < s.length(); k++) if (b[i + k] != s.charAt(k)) return false; return true; }
    public static int millis(byte[] b) {
        if (is(b, 0, "OggS")) {
            int rate = 0;
            for (int i = 0; i < Math.min(b.length - 20, 4096); i++) if (b[i] == 1 && is(b, i + 1, "vorbis")) { rate = le(b, i + 12); break; }
            if (rate <= 0) return 0;
            for (int i = b.length - 27; i >= 0; i--) if (is(b, i, "OggS")) { long g = le(b, i + 6) & 0xFFFFFFFFL | (long) le(b, i + 10) << 32; if (g > 0) return (int) (g * 1000 / rate); }
            return 0;
        }
        if (is(b, 0, "RIFF") && is(b, 8, "WAVE")) {
            int bytes = 0;
            for (int i = 12; i + 8 < b.length; ) { int n = le(b, i + 4); if (is(b, i, "fmt ")) bytes = le(b, i + 16); if (is(b, i, "data")) return bytes <= 0 ? 0 : (int) (Math.min(n < 0 ? Integer.MAX_VALUE : n, b.length - i - 8) * 1000L / bytes); if (n < 0) return 0; i += 8 + n + (n & 1); }
            return 0;
        }
        if (is(b, 0, "RIFF") && is(b, 8, "AVI ")) { for (int i = 12; i < Math.min(b.length - 64, 4096); i++) if (is(b, i, "avih")) return (int) ((long) le(b, i + 8) * le(b, i + 24) / 1000); return 0; }
        return mp3(b);
    }
    private static final int[][] RATE = {{44100, 48000, 32000}, {22050, 24000, 16000}, {11025, 12000, 8000}};
    private static final int[] KB1 = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320}, KB2 = {0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160};
    /** Where the sound begins behind the labels in front of it. */
    public static int id3(byte[] b) { return is(b, 0, "ID3") && b.length > 10 ? Math.min(b.length, 10 + ((b[6] & 127) << 21 | (b[7] & 127) << 14 | (b[8] & 127) << 7 | b[9] & 127) + ((b[5] & 16) != 0 ? 10 : 0)) : 0; }
    /** Counts the frames; the bytes of the next one follow from the head of this. */
    private static int mp3(byte[] b) {
        double ms = 0; int i = id3(b), miss = 0;
        while (i + 4 < b.length) {
            int v = b[i + 1] >> 3 & 3, layer = b[i + 1] >> 1 & 3, br = b[i + 2] >> 4 & 15, sr = b[i + 2] >> 2 & 3;
            if (b[i] != -1 || (b[i + 1] & 0xE0) != 0xE0 || v == 1 || layer != 1 || br == 0 || br == 15 || sr == 3) { i++; if (++miss > 200_000 && ms == 0) return 0; continue; }
            boolean one = v == 3;
            int rate = RATE[one ? 0 : v == 2 ? 1 : 2][sr], samples = one ? 1152 : 576, len = samples / 8 * (one ? KB1 : KB2)[br] * 1000 / rate + (b[i + 2] >> 1 & 1);
            ms += samples * 1000.0 / rate; i += Math.max(len, 4);
        }
        return (int) ms;
    }

    // ------------------------------------------------------------------ over the wire
    public static CompoundTag write(List<Station> l) {
        CompoundTag t = new CompoundTag(); ListTag all = new ListTag();
        for (Station s : l) {
            CompoundTag c = new CompoundTag(); ListTag k = new ListTag();
            c.putString("id", s.id); c.putString("name", s.name); c.putString("en", s.en); c.putDouble("freq", s.freq); c.putBoolean("tv", s.tv); if (s.start > 0) c.putLong("from", s.start); if (s.open) c.putBoolean("open", true);
            for (Track r : s.tracks) { CompoundTag q = new CompoundTag(); q.putString("t", r.title); q.putString("h", r.hash); q.putLong("n", r.size); q.putInt("ms", r.ms); k.add(q); }
            c.put("tracks", k); all.add(c);
        }
        t.put("list", all); t.putLong("now", System.currentTimeMillis());
        return t;
    }
    public static List<Station> read(CompoundTag t) {
        List<Station> l = new ArrayList<>(); ListTag all = t.getListOrEmpty("list");
        for (int i = 0; i < all.size(); i++) {
            CompoundTag c = all.getCompoundOrEmpty(i); ListTag k = c.getListOrEmpty("tracks"); List<Track> r = new ArrayList<>();
            for (int j = 0; j < k.size(); j++) { CompoundTag q = k.getCompoundOrEmpty(j); r.add(new Track(q.getStringOr("t", "?"), q.getStringOr("h", ""), q.getLongOr("n", 0), Math.max(500, q.getIntOr("ms", 0)), null)); }
            if (!r.isEmpty()) l.add(new Station(c.getStringOr("id", ""), c.getStringOr("name", "?"), c.getStringOr("en", "?"), c.getDoubleOr("freq", 100), c.getBooleanOr("tv", false), r, c.getLongOr("from", 0), c.getBooleanOr("open", false)));
        }
        return l;
    }
    private Media() { }
}
