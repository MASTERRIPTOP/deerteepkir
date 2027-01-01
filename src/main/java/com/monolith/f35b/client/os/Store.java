package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Songs, films and pictures: out of the jar, out of the folder, or piece by piece from the server and then kept. */
public final class Store {
    static final ExecutorService WORK = Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "monolith-os"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1); return t; });
    private static final int WINDOW = 6, CHUNK = 32000;
    private static final class Load { final String h; long size; byte[] data; long next, got; long heard = System.currentTimeMillis(); boolean[] parts; int fails; Load(String h) { this.h = h; } }
    /** The last few files stay in memory. */
    private static final Map<String, byte[]> READY = new LinkedHashMap<>(16, 0.75f, true);
    private static final Map<String, Load> LOADS = new ConcurrentHashMap<>();
    private static final Map<String, Long> BAD = new ConcurrentHashMap<>();
    private static final java.util.Set<String> READING = ConcurrentHashMap.newKeySet();

    public static Path cache() { return Media.root().resolve("cache"); }
    public static Path media() { return Media.root().resolve("media"); }

    /** The file, or nothing yet: it is on its way then. From any thread. */
    public static byte[] get(String h) {
        if (h.isEmpty()) return null;
        synchronized (READY) { byte[] b = READY.get(h); if (b != null) return b; }
        Long bad = BAD.get(h); if (bad != null && System.currentTimeMillis() - bad < 15_000) return null;
        if (!LOADS.containsKey(h) && READING.add(h)) WORK.execute(() -> { try { read(h); } finally { READING.remove(h); } });
        return null;
    }
    private static void read(String h) {
        try {
            if (h.startsWith("res:")) {
                String n = h.substring(4);
                try (var in = Store.class.getResourceAsStream("/assets/monolith_f35b/os/" + (n.startsWith("art/") || n.startsWith("stick/") ? "" : n.endsWith(".avi") ? "tv/" : "radio/") + n)) { if (in == null) throw new IOException("not in the jar: " + n); put(h, in.readAllBytes()); }
                return;
            }
            Path f = cache().resolve(h);
            if (Files.isRegularFile(f)) { byte[] b = Files.readAllBytes(f); if (Media.hash(b).equals(h)) { put(h, b); return; } Files.deleteIfExists(f); }
            Minecraft.getInstance().execute(() -> { if (LOADS.putIfAbsent(h, new Load(h)) == null) ask(LOADS.get(h)); });
        } catch (IOException e) { BAD.put(h, System.currentTimeMillis()); System.err.println("[monolith_f35b] " + e); }
    }
    private static void put(String h, byte[] b) {
        synchronized (READY) {
            READY.put(h, b); long all = 0; for (byte[] x : READY.values()) all += x.length;
            for (var i = READY.entrySet().iterator(); all > (120L << 20) && READY.size() > 1 && i.hasNext(); ) { byte[] x = i.next().getValue(); if (x == b) break; all -= x.length; i.remove(); }
        }
    }
    /** From 0 to 1, or -1 when nothing is coming. */
    public static float progress(String h) { Load l = LOADS.get(h); return l == null ? -1 : l.size <= 0 ? 0 : l.got / (float) l.size; }

    // ------------------------------------------------------------------ piece by piece
    private static void ask(Load l) {
        for (int i = 0; i < WINDOW; i++) { if (l.size > 0 && l.next >= l.size || l.size <= 0 && l.next > 0) return; need(l, l.next); l.next += CHUNK; }
    }
    private static void need(Load l, long at) { CompoundTag t = new CompoundTag(); t.putString("h", l.h); t.putLong("o", at); Os.send("get", t); }
    static void part(CompoundTag t) {
        Load l = LOADS.get(t.getStringOr("h", "")); if (l == null) return;
        long n = t.getLongOr("n", -1), at = t.getLongOr("o", 0); byte[] d = t.getByteArray("d").orElse(new byte[0]);
        if (n <= 0 || n > Media.MOST) { LOADS.remove(l.h); BAD.put(l.h, System.currentTimeMillis()); return; }
        if (l.data == null) { l.size = n; l.data = new byte[(int) n]; l.parts = new boolean[(int) ((n + CHUNK - 1) / CHUNK)]; }
        int k = (int) (at / CHUNK); if (n != l.size || at % CHUNK != 0 || k >= l.parts.length || l.parts[k] || at + d.length > n) return;
        System.arraycopy(d, 0, l.data, (int) at, d.length); l.parts[k] = true; l.got += d.length; l.heard = System.currentTimeMillis();
        if (l.got < l.size) { while (l.next < l.size && l.next - l.got < (long) WINDOW * CHUNK) { need(l, l.next); l.next += CHUNK; } return; }
        LOADS.remove(l.h);
        WORK.execute(() -> {
            if (!Media.hash(l.data).equals(l.h)) { BAD.put(l.h, System.currentTimeMillis()); return; }
            put(l.h, l.data);
            try { Files.createDirectories(cache()); Path tmp = cache().resolve(l.h + ".tmp"); Files.write(tmp, l.data); Files.move(tmp, cache().resolve(l.h), java.nio.file.StandardCopyOption.REPLACE_EXISTING); prune(700L << 20); } catch (IOException e) { System.err.println("[monolith_f35b] cache: " + e); }
        });
    }
    /** A file of my own that the server now has under this sum: no need to fetch it back. */
    static void own(String h, byte[] b) {
        put(h, b); WORK.execute(() -> { try { Files.createDirectories(cache()); Path tmp = cache().resolve(h + ".tmp"); Files.write(tmp, b); Files.move(tmp, cache().resolve(h), java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] cache: " + e); } });
    }
    /** What got lost on the way is asked for again. */
    static void tick() {
        long now = System.currentTimeMillis();
        for (Load l : LOADS.values()) if (now - l.heard > 6000) {
            l.heard = now; if (++l.fails > 5) { LOADS.remove(l.h); BAD.put(l.h, now); continue; }
            if (l.parts == null) { need(l, 0); continue; }
            int k = 0; for (int i = 0; i < l.parts.length && k < WINDOW; i++) if (!l.parts[i] && (long) i * CHUNK < l.next) { need(l, (long) i * CHUNK); k++; }
        }
    }
    static void leave() { LOADS.clear(); BAD.clear(); }
    /** Forgets the oldest until not more than this is left. */
    static long prune(long most) {
        long all = 0; if (!Files.isDirectory(cache())) return 0;
        try (var s = Files.list(cache())) {
            var l = new ArrayList<>(s.filter(Files::isRegularFile).toList()); l.sort(Comparator.comparingLong(p -> { try { return -Files.getLastModifiedTime(p).toMillis(); } catch (IOException e) { return 0; } }));
            for (Path p : l) { long n = Files.size(p); if (all + n > most) Files.deleteIfExists(p); else all += n; }
        } catch (IOException ignored) { }
        return all;
    }
    private Store() { }
}
