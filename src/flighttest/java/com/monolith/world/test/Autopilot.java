package com.monolith.world.test;

import com.monolith.world.WorldMod;
import com.monolith.world.core.Planet;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/** Makes the world the way a player would and looks at it with a camera. What to look at is read from views.txt beside the game: name x z up yaw pitch [time]. */
public class Autopilot implements ClientModInitializer {
    private final Minecraft mc = Minecraft.getInstance(); private volatile long ticks;
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(m -> ticks++);
        Thread t = new Thread(() -> { try { script(); say("ALL DONE"); } catch (Throwable e) { say("FAILED " + e); e.printStackTrace(); shot("failure"); } sleep(1500); Runtime.getRuntime().halt(0); }, "Autopilot"); t.setDaemon(true); t.start();
    }
    private void script() throws Exception {
        until("title", 240, m -> m.getOverlay() == null && m.screen != null && ticks > 40);
        run(m -> CreateWorldScreen.openFresh(m, () -> { })); until("create screen", 60, m -> m.screen instanceof CreateWorldScreen);
        run(m -> {
            CreateWorldScreen scr = (CreateWorldScreen) m.screen; WorldCreationUiState ui = scr.getUiState(); ui.setGameMode(WorldCreationUiState.SelectedGameMode.CREATIVE); boolean ok = false;
            for (var e : ui.getNormalPresetList()) if (e.preset() != null && e.preset().unwrapKey().isPresent()) { var id = e.preset().unwrapKey().get().identifier(); say("preset " + id + " = " + e.describePreset().getString()); if (id.equals(WorldMod.id("loop"))) { ui.setWorldType(e); ok = true; } }
            if (!ok) throw new IllegalStateException("no preset");
            for (var w : scr.children()) if (w instanceof Button b && b.getMessage().equals(Component.translatable("selectWorld.create"))) { b.onPress(new KeyEvent(257, 0, 0)); return; }
            throw new IllegalStateException("no create button");
        });
        until("warning or world", 180, m -> m.level != null || m.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen);
        run(m -> { if (m.screen instanceof net.minecraft.client.gui.screens.ConfirmScreen c) for (var w : c.children()) if (w instanceof Button b && b.getMessage().equals(net.minecraft.network.chat.CommonComponents.GUI_YES)) { say("warned, yes"); b.onPress(new KeyEvent(257, 0, 0)); return; } });
        long t0 = System.currentTimeMillis(); until("world", 400, m -> m.level != null && m.player != null && m.screen == null); say("world in " + (System.currentTimeMillis() - t0) / 1000 + " s");
        waitTicks(100); say("spawn " + pos());
        cmd("time set 5000"); cmd("gamerule advance_time false"); cmd("gamerule advance_weather false"); cmd("weather clear"); cmd("gamerule spawn_mobs false"); cmd("gamerule send_command_feedback false");
        run(m -> { m.options.hideGui = true; }); cmd("gamemode spectator");
        Path f = mc.gameDirectory.toPath().resolve("views.txt"); List<String> views = Files.exists(f) ? Files.readAllLines(f) : List.of("centre 0 0 60 180 25");
        int n = 0;
        for (String v : views) {
            String[] w = v.trim().split("\\s+"); if (w.length < 6 || v.startsWith("#")) continue;
            if (w[0].equals("cmd")) { cmd(v.trim().substring(4)); waitTicks(20); continue; }
            if (w.length > 6) { cmd("time set " + w[6]); }
            see(String.format(Locale.ROOT, "%02d_%s", n++, w[0]), Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4]), Integer.parseInt(w[5]));
            if (w.length > 6) cmd("time set 5000");
        }
    }
    private void see(String n, int x, int z, int up, int yaw, int pitch) {
        int g = Math.max(62, Planet.get().ground(x, z)); cmd("tp @s " + x + ".5 " + (g + up) + " " + z + ".5 " + yaw + " " + pitch); waitTicks(40);
        near(x, z); shot(n); say(n + " ground " + g + " at " + pos() + " chunks " + get(m -> m.level.getChunkSource().getLoadedChunksCount()) + " fps " + get(m -> m.getFps()));
    }
    /** Waits until the country round a place is there and drawn. */
    private void near(int x, int z) {
        long t = System.currentTimeMillis(); for (int i = 0; i < 400; i++) { waitTicks(4); int px = get(m -> m.player.getBlockX()), pz = get(m -> m.player.getBlockZ()); if (get(m -> { int c = 0; for (int b = -8; b <= 8; b += 2) for (int a = -8; a <= 8; a += 2) if (m.level.getChunkSource().hasChunk((px >> 4) + a, (pz >> 4) + b)) c++; return c >= 78; }) && i > 3) break; }
        say("  land in " + (System.currentTimeMillis() - t) + " ms"); for (int i = 0; i < 80; i++) { waitTicks(5); if (get(m -> m.levelRenderer.hasRenderedAllSections())) break; } waitTicks(10);
    }
    private String pos() { return get(m -> String.format(Locale.ROOT, "%.0f %.0f %.0f on %s", m.player.getX(), m.player.getY(), m.player.getZ(), m.level.getBlockState(m.player.blockPosition().below()).getBlock())); }
    private static void say(String s) { System.out.println("JETTEST " + s); }
    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    private <T> T get(Function<Minecraft, T> f) { return mc.submit(() -> f.apply(mc)).join(); }
    private void run(java.util.function.Consumer<Minecraft> f) { mc.submit(() -> f.accept(mc)).join(); }
    private void waitTicks(int n) { long end = ticks + n; while (ticks < end) sleep(5); }
    private void until(String what, int s, Predicate<Minecraft> p) { long end = System.currentTimeMillis() + s * 1000L; while (!get(p::test)) { if (System.currentTimeMillis() > end) throw new IllegalStateException("timeout: " + what + " " + get(m -> String.valueOf(m.screen))); sleep(100); } }
    private void shot(String n) { run(m -> Screenshot.grab(m.gameDirectory, n + ".png", m.getMainRenderTarget(), 1, c -> { })); sleep(400); }
    private void cmd(String c) { run(m -> m.player.connection.sendCommand(c)); waitTicks(3); }
}
