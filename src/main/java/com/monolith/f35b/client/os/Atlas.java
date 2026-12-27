package com.monolith.f35b.client.os;

import com.monolith.f35b.client.FireMapScreen;
import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.storage.LevelResource;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** What has been seen of a world stays on the map: squares of 32 by 32 chunks on disk, one folder for every world and dimension. */
final class Atlas {
    private static Path dir; private static Object level;
    private static final Set<Long> READ = new HashSet<>(), DONE = new HashSet<>();
    private static final Map<Long, int[]> KEPT = new HashMap<>();
    private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }

    private static Path place() {
        Minecraft mc = Minecraft.getInstance(); String w;
        if (mc.getSingleplayerServer() != null) w = "world-" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        else if (mc.getCurrentServer() != null) w = "server-" + mc.getCurrentServer().ip; else return null;
        return Media.root().resolve("maps").resolve(w.replaceAll("[^\\p{L}\\p{N}._-]", "_")).resolve(mc.level.dimension().identifier().toString().replace(':', '_').replace('/', '_'));
    }
    static void tick(int tick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != level) { save(); level = mc.level; READ.clear(); DONE.clear(); KEPT.clear(); dir = place(); FireMapScreen.look(mc.player.getX(), mc.player.getZ(), 0); }
        if (tick % 40 == 7) { int x = mc.player.chunkPosition().x >> 5, z = mc.player.chunkPosition().z >> 5; for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) read(x + a, z + b); }
        if (tick % 2400 == 0) save();
    }
    static void leave() { save(); level = null; dir = null; READ.clear(); DONE.clear(); KEPT.clear(); }
    /** Asks for a square of the map; it appears when it has been read. */
    static void read(int rx, int rz) {
        if (dir == null || !READ.add(key(rx, rz))) return; Path f = dir.resolve(rx + "." + rz + ".map"); Object of = level;
        Store.WORK.execute(() -> {
            Map<Long, int[]> got = new HashMap<>();
            if (Files.isRegularFile(f)) try (DataInputStream in = new DataInputStream(new GZIPInputStream(Files.newInputStream(f), 1 << 16))) {
                int n = in.readInt(); for (int i = 0; i < n && i < 1024; i++) { long k = in.readLong(); int[] c = new int[256]; byte[] b = new byte[512]; in.readFully(b); for (int j = 0; j < 256; j++) { int v = (b[j * 2] & 255) << 8 | b[j * 2 + 1] & 255; c[j] = 0xFF000000 | (v >> 11 & 31) * 255 / 31 << 16 | (v >> 5 & 63) * 255 / 63 << 8 | (v & 31) * 255 / 31; } if (!FireMapScreen.blank(c)) got.put(k, c); }       // what was kept black from before the land had come is not the map
            } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] map: " + e); }
            Minecraft.getInstance().execute(() -> { if (level != of) return; DONE.add(key(rx, rz)); got.forEach((k, c) -> { if (FireMapScreen.seen().putIfAbsent(k, c) == null) KEPT.put(k, c); }); });
        });
    }
    /** Writes the squares in which something is new. */
    static void save() {
        if (dir == null || level == null) return; Map<Long, Map<Long, int[]>> squares = new HashMap<>(); Set<Long> dirty = new HashSet<>();
        FireMapScreen.seen().forEach((k, c) -> { long s = key((int) (k >> 32) >> 5, (int) (long) k >> 5); squares.computeIfAbsent(s, q -> new HashMap<>()).put(k, c); if (KEPT.get(k) != c) dirty.add(s); });
        for (long s : dirty) {
            int rx = (int) (s >> 32), rz = (int) s; if (!DONE.contains(s)) { read(rx, rz); continue; }                    // first what is on disk already, then the new
            Map<Long, int[]> m = squares.get(s); KEPT.putAll(m); Path d = dir, f = d.resolve(rx + "." + rz + ".map");
            Store.WORK.execute(() -> {
                try {
                    Files.createDirectories(d); Path tmp = d.resolve(rx + "." + rz + ".tmp");
                    try (DataOutputStream o = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(tmp), 1 << 16))) { o.writeInt(m.size()); byte[] b = new byte[512]; for (var e : m.entrySet()) { o.writeLong(e.getKey()); for (int j = 0; j < 256; j++) { int c = e.getValue()[j], v = (c >> 16 & 255) >> 3 << 11 | (c >> 8 & 255) >> 2 << 5 | (c & 255) >> 3; b[j * 2] = (byte) (v >> 8); b[j * 2 + 1] = (byte) v; } o.write(b); } }
                    Files.move(tmp, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) { System.err.println("[monolith_f35b] map: " + e); }
            });
        }
    }
    private Atlas() { }
}
