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

    static void init() {
        System.out.println("JETTEST a real server is up for the trial");
        Path dir = FabricLoader.getInstance().getGameDir(), in = dir.resolve("real.cmd"), out = dir.resolve("real.txt"), tmp = dir.resolve("real.tmp");
        try { Files.deleteIfExists(in); Files.deleteIfExists(out); } catch (IOException e) { }
        ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> {
            String n = h.player.getScoreboardName();
            System.out.println("JETTEST joined " + n);
            s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), "op " + n));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> System.out.println("JETTEST left " + h.player.getScoreboardName()));
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            tick++;
            try {
                if (Files.exists(in)) {
                    byte[] b = Files.readAllBytes(in);
                    if (b.length > read) {
                        int end = b.length; while (end > read && b[end - 1] != '\n') end--;              // a line that is still being written waits
                        String fresh = new String(b, (int) read, (int) (end - read), StandardCharsets.UTF_8); read = end;
                        for (String line : fresh.split("\n")) if (!line.isBlank()) {
                            System.out.println("JETTEST cmd " + line.strip());
                            if (line.startsWith("?chest ")) { String[] w = line.strip().split(" "); ASKED.put(w[1] + " " + w[2] + " " + w[3], new net.minecraft.core.BlockPos(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]))); }      // a question, not a command: what lies in that box
                            else s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), line.strip());
                        }
                    }
                }
                if (tick % 2 != 0) return;
                StringBuilder o = new StringBuilder();
                o.append("gen=").append(s.overworld().getChunkSource().getGenerator().getClass().getSimpleName()).append('\n');
                for (var q : ASKED.entrySet()) {
                    var c = s.overworld().isLoaded(q.getValue()) ? net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(s.overworld(), q.getValue()) : null; StringBuilder lies = new StringBuilder(c == null ? "none" : "");
                    for (int i = 0; c != null && i < c.getContainerSize(); i++) { var st = c.getItem(i); if (!st.isEmpty()) lies.append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(st.getItem()).getPath()).append('*').append(st.getCount()).append(st.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? "[" + st.getHoverName().getString() + "]" : "").append(';'); }
                    o.append("chest ").append(q.getKey()).append('=').append(lies).append('\n');
                }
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
