package com.monolith.f35b.test;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;

/**
 * A real server for a real client: `gradle hostReleaseJar`. Everything else is tried in a game that is its own server, and a game like that
 * forgives what a server far away over a poor line does not. This one lets the trial's player in, makes him an operator, does what the
 * trial writes into real.cmd and writes down in real.txt what this side knows of him, so that the trial can hold it against its own side.
 */
final class RealHost {
    private static long read;
    private static int tick;
    private static final java.util.Map<String, net.minecraft.core.BlockPos> ASKED = new java.util.LinkedHashMap<>();
    private static final java.util.Map<String, Integer> COUNTED = new java.util.LinkedHashMap<>();
    /** The news our mods have left for the owner's bot, taken away as his agent would take it: "what name text" a piece. And what the console answered to the last question put with "?ask". */
    private static final java.util.List<String> NEWS = new java.util.ArrayList<>(), SAID = new java.util.ArrayList<>(); private static int asked;
    private static void news(Path box) {
        try (var all = Files.list(box)) { for (Path f : all.filter(q -> q.getFileName().toString().matches("[0-9a-f]{32}\\.json")).sorted().toList()) { var o = com.google.gson.JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8)).getAsJsonObject(); NEWS.add(o.get("what").getAsString() + " " + o.get("name").getAsString() + " " + o.get("ip").getAsString() + (Math.abs(System.currentTimeMillis() - o.get("time").getAsLong()) < 60_000 ? "" : " STALE")); Files.delete(f); } }
        catch (IOException | RuntimeException e) { System.out.println("JETTEST news: " + e); }
    }
    private static void ask(net.minecraft.server.MinecraftServer s, String line) {
        SAID.clear(); asked++;
        s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSource(new net.minecraft.commands.CommandSource() {
            @Override public void sendSystemMessage(net.minecraft.network.chat.Component c) { for (String l : c.getString().split("\n")) SAID.add(l); }
            @Override public boolean acceptsSuccess() { return true; } @Override public boolean acceptsFailure() { return true; } @Override public boolean shouldInformAdmins() { return false; }
        }), line);
        s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), line);                     // and once as the console itself, so that the answer stands in the server's log as the agent would read it
    }
    /** How many blocks of a kind lie in a box of the world; a star in the name stands for anything. The land is made if it is not there yet. */
    private static int count(net.minecraft.server.level.ServerLevel l, String what, int x0, int y0, int z0, int x1, int y1, int z1) {
        int star = what.indexOf('*'); String pre = star < 0 ? what : what.substring(0, star), suf = star < 0 ? null : what.substring(star + 1);
        java.util.Map<net.minecraft.world.level.block.Block, Boolean> known = new java.util.HashMap<>(); int n = 0; var p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int cx = x0 >> 4; cx <= x1 >> 4; cx++) for (int cz = z0 >> 4; cz <= z1 >> 4; cz++) {
            var c = l.getChunk(cx, cz);
            for (int x = Math.max(x0, cx << 4); x <= Math.min(x1, (cx << 4) + 15); x++) for (int z = Math.max(z0, cz << 4); z <= Math.min(z1, (cz << 4) + 15); z++) for (int y = y0; y <= y1; y++)
                if (known.computeIfAbsent(c.getBlockState(p.set(x, y, z)).getBlock(), k -> { String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(k).toString(); return suf == null ? id.equals(pre) : id.startsWith(pre) && id.endsWith(suf); })) n++;
        }
        return n;
    }

    /** How long each of the last ticks has taken, in millionths of a second. */
    private static final long[] TOOK = new long[1200]; private static int took; private static long began;
    private static void mate(net.minecraft.server.MinecraftServer s, String name, double x, double z, String how) {
        var l = s.overworld(); l.getChunk((int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4); int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        for (ServerPlayer p : Mate.ALL) if (p.getScoreboardName().equals(name)) { Mate.move(p, x, y, z, 0); l.getChunkSource().move(p); return; }
        ServerPlayer p = Mate.join(l, name, x, y, z, 0); l.getChunkSource().move(p); p.setInvulnerable(true); if (how.equals("armed")) p.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BREAD));
    }
    private static void time(net.minecraft.server.MinecraftServer s) {
        int n = Math.min(took, TOOK.length); long[] a = new long[n]; for (int i = 0; i < n; i++) a[i] = TOOK[(took - 1 - i + TOOK.length * 2) % TOOK.length]; java.util.Arrays.sort(a); double sum = 0; for (long q : a) sum += q;
        java.util.Map<String, Integer> kinds = new java.util.TreeMap<>(); int all = 0; for (Entity e : s.overworld().getAllEntities()) { kinds.merge(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(), 1, Integer::sum); all++; }
        String held = ""; try {                     // who keeps land awake: only where the game's own names are to be had
            var c = s.overworld().getChunkSource(); var f = net.minecraft.server.level.ServerChunkCache.class.getDeclaredField("ticketStorage"); f.setAccessible(true); var g = net.minecraft.world.level.TicketStorage.class.getDeclaredField("tickets"); g.setAccessible(true); java.util.Map<String, int[]> by = new java.util.TreeMap<>();
            for (Object v : ((java.util.Map<?, ?>) g.get(f.get(c))).values()) for (Object t : (java.util.List<?>) v) { var k = (net.minecraft.server.level.Ticket) t; by.computeIfAbsent(net.minecraft.core.registries.BuiltInRegistries.TICKET_TYPE.getKey(k.getType()).getPath() + "@" + k.getTicketLevel(), q -> new int[1])[0]++; }
            for (var e : by.entrySet()) held += e.getKey() + "*" + e.getValue()[0] + " "; held += "| ticking " + c.chunkMap.getDistanceManager().getNaturalSpawnChunkCount();
        } catch (ReflectiveOperationException | RuntimeException e) { held = e.toString(); }
        System.out.println("JETTEST tickets: " + held);
        System.out.println(String.format(Locale.ROOT, "JETTEST time: %d players, %d entities, %d chunks; over %d ticks: mean %.1f ms, half under %.1f, 95 of 100 under %.1f, 99 of 100 under %.1f, the worst %.1f; %s", s.getPlayerCount(), all, s.overworld().getChunkSource().getLoadedChunksCount(), n, sum / Math.max(1, n) / 1000, n == 0 ? 0 : a[n / 2] / 1000.0, n == 0 ? 0 : a[n * 95 / 100] / 1000.0, n == 0 ? 0 : a[n * 99 / 100] / 1000.0, n == 0 ? 0 : a[n - 1] / 1000.0, kinds)); took = 0;
    }

    static void init() {
        System.out.println("JETTEST a real server is up for the trial");
        Path dir = FabricLoader.getInstance().getGameDir(), in = dir.resolve("real.cmd"), out = dir.resolve("real.txt"), tmp = dir.resolve("real.tmp");
        try { Files.deleteIfExists(in); Files.deleteIfExists(out); } catch (IOException e) { }
        Path box = dir.resolve("link").resolve("news"); try { Files.createDirectories(box); } catch (IOException e) { System.out.println("JETTEST no box for the news: " + e); }
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
            String n = h.player.getScoreboardName();
            System.out.println("JETTEST joined " + n);
            s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "op " + n));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> System.out.println("JETTEST left " + h.player.getScoreboardName()));
        ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            tick++; TOOK[took++ % TOOK.length] = (System.nanoTime() - began) / 1000;
            try {
                if (Files.exists(in)) {
                    byte[] b = Files.readAllBytes(in);
                    if (b.length > read) {
                        int end = b.length; while (end > read && b[end - 1] != '\n') end--;              // a line that is still being written waits
                        String fresh = new String(b, (int) read, (int) (end - read), StandardCharsets.UTF_8); read = end;
                        for (String line : fresh.split("\n")) if (!line.isBlank()) {
                            System.out.println("JETTEST cmd " + line.strip());
                            if (line.startsWith("?chest ")) { String[] w = line.strip().split(" "); ASKED.put(w[1] + " " + w[2] + " " + w[3], new net.minecraft.core.BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]))); }      // a question, not a command: what lies in that box
                            else if (line.startsWith("?ask ")) ask(s, line.strip().substring(5));
                            else if (line.startsWith("?mate ")) { String[] w = line.strip().split(" "); mate(s, w[1], Double.parseDouble(w[2]), Double.parseDouble(w[3]), w.length > 4 ? w[4] : ""); }      // somebody made up, so that the server is as full as on a good evening
                            else if (line.startsWith("?time")) time(s);
                            else if (line.startsWith("?wake ")) { String[] w = line.strip().split(" "); com.monolith.f35b.army.Rounds.wake(s.overworld(), Integer.parseInt(w[1]), Integer.parseInt(w[2])); }
                            else if (line.startsWith("?rounds ")) { String[] w = line.strip().split(" "); System.out.println("JETTEST rounds " + w[1] + ": " + com.monolith.f35b.army.Rounds.near(s.overworld(), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]))); }
                            else if (line.startsWith("?count ")) { String[] w = line.strip().split(" "); COUNTED.put(line.strip().substring(7), count(s.overworld(), w[1], Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]), Integer.parseInt(w[5]), Integer.parseInt(w[6]), Integer.parseInt(w[7]))); }
                            else s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), line.strip());
                        }
                    }
                }
                if (tick % 2 != 0) return;
                news(box); StringBuilder o = new StringBuilder();
                o.append("news=").append(NEWS.size()).append('\n'); for (int i = 0; i < NEWS.size(); i++) o.append("news.").append(i).append('=').append(NEWS.get(i)).append('\n');
                o.append("asked=").append(asked).append('\n').append("said=").append(SAID.size()).append('\n'); for (int i = 0; i < SAID.size(); i++) o.append("said.").append(i).append('=').append(SAID.get(i)).append('\n');
                o.append("gen=").append(s.overworld().getChunkSource().getGenerator().getClass().getSimpleName()).append('\n');
                for (var q : ASKED.entrySet()) {
                    var c = s.overworld().isLoaded(q.getValue()) ? net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(s.overworld(), q.getValue()) : null; StringBuilder lies = new StringBuilder(c == null ? "none" : "");
                    for (int i = 0; c != null && i < c.getContainerSize(); i++) { var st = c.getItem(i); if (!st.isEmpty()) lies.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath()).append('*').append(st.getCount()).append(st.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? "[" + st.getHoverName().getString() + "]" : "").append(';'); }
                    o.append("chest ").append(q.getKey()).append('=').append(lies).append('\n');
                }
                for (var q : COUNTED.entrySet()) o.append("count ").append(q.getKey()).append('=').append(q.getValue()).append('\n');
                o.append("tick=").append(tick).append('\n').append(String.format(Locale.ROOT, "mspt=%.2f\n", s.getAverageTickTimeNanos() / 1e6)).append("saved=").append(com.monolith.f35b.entity.Free.saved).append('\n').append("land=").append(com.monolith.f35b.war.Pregen.made()).append(' ').append(com.monolith.f35b.war.Pregen.running()).append('\n');
                for (ServerPlayer p : s.getPlayerList().getPlayers()) {
                    Entity v = p.getVehicle();
                    o.append("name=").append(p.getScoreboardName()).append('\n');
                    o.append(String.format(Locale.ROOT, "pos=%.3f %.3f %.3f\n", p.getX(), p.getY(), p.getZ()));
                    o.append("veh=").append(v == null ? "-" : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(v.getType()).getPath()).append('\n');
                    if (v != null) o.append(String.format(Locale.ROOT, "vpos=%.3f %.3f %.3f\n", v.getX(), v.getY(), v.getZ()));
                    o.append("buried=").append(com.monolith.f35b.entity.Free.buried(p) ? 1 : 0).append('\n');
                    o.append("chunks=").append(p.level().getChunkSource().getLoadedChunksCount()).append('\n');
                    o.append("mode=").append(p.gameMode.getGameModeForPlayer().getName()).append('\n');
                }
                Files.writeString(tmp, o.toString(), StandardCharsets.UTF_8);
                Files.move(tmp, out, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) { }
        });
    }
    private RealHost() { }
}
