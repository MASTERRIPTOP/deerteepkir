package com.monolith.f35b.war;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * The land made beforehand: /monolith world make &lt;blocks&gt;, or the whole of a looped map with /monolith world all. A jet crosses in a second what
 * a server makes in ten, and land that is made while somebody flies over it is the slowest land there is. So the owner lets the server make the
 * country once, from the middle outwards, and after that it is only read from the disk. It works while people play, taking less then; it survives
 * a restart and goes on by itself, also through a night when nobody is there and the server would sleep.
 */
public final class Pregen {
    /** Only makes the land and keeps it for the moment: nothing grows, walks or burns in it. */
    private static final TicketType MAKING = Registry.register(BuiltInRegistries.TICKET_TYPE, MonolithF35B.id("making"), new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING));
    /** Pieces are asked for in squares of so many to each side of the middle one: neighbours need each other to be made, so they are made together. */
    private static final int R = 2, STEP = 2 * R + 1;
    private record Job(ChunkPos at, CompletableFuture<?> ready, long since) { }
    private static ServerLevel level;
    private static CommandSourceStack who;
    /** The middle and how far it goes, in chunks; squares: how many there are, the next one, how many are made. */
    private static int cx, cz, radius, next, total, done, startedAt;
    private static double window = 2;                                            // squares under way at once
    private static int sx, sz, dx, dz, leg, walked, turns, age;                  // where the spiral is
    private static long began, told, kept;
    private static final List<Job> flying = new ArrayList<>();
    /** What was surely on the disk, minute by minute: after a crash it goes on from the oldest of these. */
    private static final ArrayDeque<Integer> SURE = new ArrayDeque<>();
    private static String wait;                                                  // left by the last run: goes on once the worlds are there

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Pregen::tick);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { try { Path f = file(); if (Files.exists(f)) wait = Files.readString(f, StandardCharsets.UTF_8).strip(); } catch (Exception e) { wait = null; } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { if (level != null) keep(Math.max(0, next - flying.size())); level = null; flying.clear(); });
    }
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("monolith").resolve("world_make.txt"); }
    /** While it works the server does not go to sleep for want of players. */
    public static boolean running() { return level != null || wait != null; }
    /** Pieces of land that are there by now; and how many it is to be. */
    public static int made() { return done * STEP * STEP; }
    public static int asked() { return total * STEP * STEP; }

    static String start(CommandSourceStack by, int blocks) { return start(by, by.getLevel(), Mth.floor(by.getPosition().x) >> 4, Mth.floor(by.getPosition().z) >> 4, blocks); }
    /** The whole of a looped map, with the strip past its edge that is seen from this side. */
    static String all(CommandSourceStack by) {
        ServerLevel l = by.getServer().overworld(); int half = 0;
        try { if (l.getChunkSource().getGenerator().getClass().getName().equals("com.monolith.world.LoopGenerator")) half = Class.forName("com.monolith.world.core.Geo").getField("HALF").getInt(null); } catch (ReflectiveOperationException e) { half = 0; }
        if (half == 0) return "этот мир без края, целиком его не сделать. Напиши, на сколько блоков: /monolith world make 3000";
        return start(by, l, 0, 0, half + 24 + 16 * Math.max(10, by.getServer().getPlayerList().getViewDistance()));
    }
    private static String start(CommandSourceStack by, ServerLevel l, int x, int z, int blocks) {
        if (level != null) return "земля уже готовится: " + status() + ". Остановить: /monolith world stop";
        begin(l, x, z, Math.max(1, (blocks + 15) / 16), 0); who = by;
        return "готовлю землю: " + radius * 16 + " блоков во все стороны от точки " + (cx * 16 + 8) + " " + (cz * 16 + 8) + ", это " + num(pieces(total)) + " кусков. При игроках идёт медленнее. Узнать, сколько сделано: /monolith world status. После перезапуска сервера продолжит само";
    }
    private static void begin(ServerLevel l, int x, int z, int r, int from) {
        level = l; cx = x; cz = z; radius = r; int side = 2 * ((r - R + STEP - 1) / STEP) + 1; total = side * side; next = 0; age = 0; window = 2; flying.clear(); SURE.clear();
        sx = 0; sz = 0; dx = 1; dz = 0; leg = 1; walked = 0; turns = 0;
        for (; next < from && next < total; next++) step();                      // what an earlier run has made is not asked for again
        done = startedAt = next; began = System.currentTimeMillis(); told = began; kept = began;
    }
    private static long pieces(long squares) { return squares * STEP * STEP; }
    private static String num(long n) { return String.format(Locale.ROOT, "%,d", n).replace(',', ' '); }
    static String stop() {
        String s = level == null ? "земля сейчас не готовится" : "остановлено: " + status(); wait = null;
        if (level != null) for (Job j : flying) level.getChunkSource().removeTicketWithRadius(MAKING, j.at, R);
        level = null; flying.clear();
        try { Files.deleteIfExists(file()); } catch (Exception e) { }
        return s;
    }
    static String status() {
        if (level == null) return "земля сейчас не готовится. Начать: /monolith world all (вся карта) или /monolith world make 3000 (столько блоков во все стороны от тебя)";
        double sec = (System.currentTimeMillis() - began) / 1000.0, rate = sec < 5 ? 0 : (done - startedAt) / sec;
        return "сделано " + num(pieces(done)) + " из " + num(pieces(total)) + " кусков (" + (total == 0 ? 100 : String.format(Locale.ROOT, "%.1f", 100.0 * done / total)) + "%)" + (rate < 0.01 ? "" : ", " + Math.round(rate * STEP * STEP) + " в секунду, осталось около " + span((total - done) / rate));
    }
    private static String span(double s) { return s < 90 ? Math.round(s) + " с" : s < 5400 ? Math.round(s / 60) + " мин" : String.format(Locale.ROOT, "%.1f ч", s / 3600); }

    /** The next place of a square spiral around the middle: the land nearest to it comes first. */
    private static int[] step() {
        int[] r = {sx, sz};
        sx += dx; sz += dz;
        if (++walked == leg) { walked = 0; int t = dx; dx = -dz; dz = t; if (++turns % 2 == 0) leg++; }
        return r;
    }
    private static void keep(int from) {
        try { Path f = file(); Files.createDirectories(f.getParent()); Files.writeString(f, level.dimension().identifier() + " " + cx + " " + cz + " " + radius + " " + from + " by" + STEP, StandardCharsets.UTF_8); } catch (Exception e) { }
    }
    private static void say(String s) {
        System.out.println("[monolith_f35b] world: " + s);
        if (who != null && who.getEntity() != null && !who.getEntity().isRemoved()) who.sendSuccess(() -> Component.literal(s), false);
    }

    private static void tick(MinecraftServer s) {
        if (wait != null && s.getTickCount() > 200) {                             // an unfinished run of before the restart
            String[] w = wait.split(" "); wait = null;
            try {
                boolean same = w.length > 5 && w[5].equals("by" + STEP);          // an older one counted otherwise: what it made is only looked through
                for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(w[0])) { begin(l, Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), same ? Integer.parseInt(w[4]) : 0); who = null; say("продолжаю готовить землю: " + status()); }
            } catch (RuntimeException e) { level = null; }
        }
        if (level == null) return;
        // as many at once as the server takes without stumbling: all it has while it is empty, a little while people play
        if (++age % 10 == 0) {
            int cores = Runtime.getRuntime().availableProcessors(); boolean alone = s.getPlayerCount() == 0; double ms = s.getAverageTickTimeNanos() / 1e6, most = alone ? Math.max(4, cores * 2.5) : Math.max(1, cores * 0.4);
            window = ms > (alone ? 48 : 38) ? Math.max(1, window * 0.6) : Math.min(most, window + (alone ? 1 : 0.25));
        }
        work();
        if (level == null) return;
        long now = System.currentTimeMillis();
        if (now - kept > 60_000) { kept = now; SURE.add(Math.max(0, next - flying.size())); if (SURE.size() > 3) keep(SURE.poll()); else keep(SURE.peek() == null ? 0 : startedAt); }
        if (now - told > 300_000) { told = now; say("земля готовится: " + status()); }
    }
    /** Takes in what is ready and asks for more, at once and not only when a tick is over: a quick server makes many pieces in one. */
    private static void work() {
        if (busy) { again = true; return; }                                       // called back while it is still asking
        busy = true; try { do { again = false; look(); } while (again && level != null); } finally { busy = false; }
    }
    private static boolean busy, again;
    private static void look() {
        if (level == null) return;
        ServerLevel l = level; var src = l.getChunkSource(); var server = l.getServer(); long now = System.currentTimeMillis();
        for (Iterator<Job> it = flying.iterator(); it.hasNext(); ) { Job j = it.next(); if (j.ready.isDone() || now - j.since > 120_000) { src.removeTicketWithRadius(MAKING, j.at, R); it.remove(); done++; } }
        long mem = Runtime.getRuntime().maxMemory(), room = Math.max(2500, Math.min(16000, mem / 1_100_000)), theirs = 0;                  // land that waits to be written takes memory
        for (var p : server.getPlayerList().getPlayers()) { long side = 2L * (Math.min(server.getPlayerList().getViewDistance(), Math.max(2, p.requestedViewDistance())) + 13) + 1; theirs += side * side; }      // what is there for those who play is not ours
        room = Math.max(room, Math.min(room + theirs, mem / 350_000));
        while (flying.size() < window && next < total && src.getLoadedChunksCount() < room) {
            int[] q = step(); next++; ChunkPos p = new ChunkPos(cx + q[0] * STEP, cz + q[1] * STEP);
            if (!l.getWorldBorder().isWithinBounds(p)) { done++; continue; }
            CompletableFuture<?> f = src.addTicketAndLoadWithRadius(MAKING, p, R); flying.add(new Job(p, f, now));
            f.whenComplete((a, b) -> server.execute(Pregen::work));
        }
        if (next >= total && flying.isEmpty()) {
            say("земля готова: " + num(pieces(total)) + " кусков, " + radius * 16 + " блоков во все стороны. Теперь сервер её только читает");
            level = null; try { Files.deleteIfExists(file()); } catch (Exception e) { }
        }
    }
    private Pregen() { }
}
