package com.monolith.f35b.war;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * The land made beforehand: /monolith world make &lt;blocks&gt;. A jet crosses in a second what a server makes in ten, and land that is made
 * while somebody flies over it is the slowest land there is. So the owner lets the server make the country once, from the middle outwards,
 * and after that it is only read from the disk. It works while people play, taking less then; it survives a restart and goes on by itself.
 */
public final class Pregen {
    private static ServerLevel level;
    private static CommandSourceStack who;
    private static int cx, cz, radius, next, total, done, window = 8, age;
    private static int sx, sz, dx, dz, leg, walked, turns;                       // where the spiral is
    private static long began, told, kept;
    private static final List<ChunkPos> flying = new ArrayList<>();
    private static String wait;                                                  // left by the last run: goes on once the worlds are there

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Pregen::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { try { Path f = file(); if (Files.exists(f)) wait = Files.readString(f, StandardCharsets.UTF_8).strip(); } catch (Exception e) { wait = null; } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { if (level != null) keep(); level = null; flying.clear(); });
    }
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("monolith").resolve("world_make.txt"); }
    public static boolean running() { return level != null; }
    public static int made() { return done; }

    static String start(CommandSourceStack by, int blocks) {
        if (level != null) return "земля уже готовится: " + status() + ". Остановить: /monolith world stop";
        begin(by.getLevel(), Mth.floor(by.getPosition().x) >> 4, Mth.floor(by.getPosition().z) >> 4, Math.max(1, (blocks + 15) / 16), 0);
        who = by;
        long n = total;
        return String.format(Locale.ROOT, "готовлю землю: %d блоков во все стороны от точки %d %d, это %,d кусков. При игроках идёт медленнее. Узнать, сколько сделано: /monolith world status. После перезапуска сервера продолжит само", radius * 16, cx * 16 + 8, cz * 16 + 8, n).replace(',', ' ');
    }
    private static void begin(ServerLevel l, int x, int z, int r, int from) {
        level = l; cx = x; cz = z; radius = r; total = (2 * r + 1) * (2 * r + 1); next = 0; done = 0; age = 0; window = 8; flying.clear();
        sx = 0; sz = 0; dx = 1; dz = 0; leg = 1; walked = 0; turns = 0;
        for (; next < from && next < total; next++) step();                      // what an earlier run has made is not asked for again
        done = next; began = System.currentTimeMillis(); told = began; kept = began;
    }
    static String stop() {
        if (level == null) { try { Files.deleteIfExists(file()); } catch (Exception e) { } wait = null; return "земля сейчас не готовится"; }
        String s = "остановлено: " + status();
        for (ChunkPos p : flying) level.getChunkSource().removeTicketWithRadius(TicketType.PORTAL, p, 0);
        level = null; flying.clear();
        try { Files.deleteIfExists(file()); } catch (Exception e) { }
        return s;
    }
    static String status() {
        if (level == null) return "земля сейчас не готовится. Начать: /monolith world make 3000 (блоков во все стороны от тебя)";
        double sec = (System.currentTimeMillis() - began) / 1000.0, rate = sec < 1 ? 0 : (done - startedAt) / sec;
        String left = rate < 0.5 ? "" : String.format(Locale.ROOT, ", осталось около %s", span((total - done) / rate));
        return String.format(Locale.ROOT, "сделано %,d из %,d кусков (%d%%)%s", done, total, total == 0 ? 100 : (int) (100L * done / total), left).replace(',', ' ');
    }
    private static int startedAt;
    private static String span(double s) { return s < 90 ? Math.round(s) + " с" : s < 5400 ? Math.round(s / 60) + " мин" : String.format(Locale.ROOT, "%.1f ч", s / 3600); }

    /** The next place of a square spiral around the middle: the land nearest to it comes first. */
    private static int[] step() {
        int[] r = {sx, sz};
        sx += dx; sz += dz;
        if (++walked == leg) { walked = 0; int t = dx; dx = -dz; dz = t; if (++turns % 2 == 0) leg++; }
        return r;
    }
    private static void keep() {
        try { Path f = file(); Files.createDirectories(f.getParent()); Files.writeString(f, level.dimension().identifier() + " " + cx + " " + cz + " " + radius + " " + Math.max(0, next - flying.size()), StandardCharsets.UTF_8); } catch (Exception e) { }
    }
    private static void say(String s) {
        System.out.println("[monolith_f35b] world: " + s);
        if (who != null && who.getEntity() != null && !who.getEntity().isRemoved()) who.sendSuccess(() -> Component.literal(s), false);
    }

    private static void tick(MinecraftServer s) {
        if (wait != null && s.getTickCount() > 200) {                             // an unfinished run of before the restart
            String[] w = wait.split(" "); wait = null;
            try {
                for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(w[0])) { begin(l, Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4])); startedAt = done; who = null; say("продолжаю готовить землю: " + status()); }
            } catch (RuntimeException e) { level = null; }
        }
        if (level == null) return;
        if (age++ == 0) startedAt = done;
        var src = level.getChunkSource();
        for (Iterator<ChunkPos> it = flying.iterator(); it.hasNext(); ) { ChunkPos p = it.next(); if (src.getChunkNow(p.x, p.z) != null) { src.removeTicketWithRadius(TicketType.PORTAL, p, 0); it.remove(); done++; } }
        if (age % 100 == 0) for (ChunkPos p : flying) src.addTicketWithRadius(TicketType.PORTAL, p, 0);          // a slow one keeps its ticket
        // as many at once as the server takes without stumbling: everything while it is empty, a little while people play
        int most = s.getPlayerCount() == 0 ? 48 : 10;
        if (age % 20 == 0) { double ms = s.getAverageTickTimeNanos() / 1e6; window = ms > 42 ? Math.max(2, window / 2) : Math.min(most, window + 2); }
        window = Math.min(window, most);
        while (flying.size() < window && next < total) {
            int[] q = step(); next++;
            ChunkPos p = new ChunkPos(cx + q[0], cz + q[1]);
            if (!level.getWorldBorder().isWithinBounds(p)) { done++; continue; }
            src.addTicketWithRadius(TicketType.PORTAL, p, 0); flying.add(p);
        }
        long now = System.currentTimeMillis();
        if (next >= total && flying.isEmpty()) {
            say("земля готова: " + String.format(Locale.ROOT, "%,d", total).replace(',', ' ') + " кусков, " + radius * 16 + " блоков во все стороны. Теперь сервер её только читает");
            level = null; try { Files.deleteIfExists(file()); } catch (Exception e) { }
            return;
        }
        if (now - kept > 60_000) { kept = now; keep(); }
        if (now - told > 60_000) { told = now; say("земля готовится: " + status()); }
    }
    private Pregen() { }
}
