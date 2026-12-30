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
        List<String> views; try (java.io.InputStream in = Autopilot.class.getResourceAsStream("/mw_views.txt")) { views = in == null ? List.of("centre 0 0 60 180 25") : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).lines().toList(); }
        say("dir " + mc.gameDirectory.getAbsolutePath() + " window " + get(m -> m.getWindow().getWidth() + "x" + m.getWindow().getHeight()) + " views " + views.size());
        run(m -> { m.options.renderDistance().set(16); m.options.save(); });
        int n = 0;
        for (String v : views) {
            String[] w = v.trim().split("\\s+"); if (v.isBlank() || v.startsWith("#")) continue;
            if (w[0].equals("cmd")) { cmd(v.trim().substring(4)); waitTicks(20); continue; }
            if (w[0].equals("wait")) { waitTicks(Integer.parseInt(w[1])); continue; }
            if (w[0].equals("npc")) { try { npcs(Integer.parseInt(w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), Integer.parseInt(w[4])); } catch (Throwable e) { say("npc FAILED " + e); } continue; }
            if (w[0].equals("wrap")) { try { wrap(); } catch (Throwable e) { say("wrap FAILED " + e); } continue; }
            if (w[0].equals("roads")) { roads(); continue; }
            if (w.length < 6) continue;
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
    /** Goes to the helpers of a peaceful town as a player would, lets them greet him, and uses each of them. */
    private void npcs(int x, int y, int z, int yaw) {
        cmd("gamemode creative"); cmd("tp @s " + x + ".5 " + y + " " + z + ".5 " + yaw + " 5"); waitTicks(60); near(x, z); cmd("mw wake"); waitTicks(60);
        run(m -> m.options.hideGui = false); waitTicks(40); shot("npc_greet");
        var srv = mc.getSingleplayerServer();
        List<java.util.UUID> ids = srv.submit(() -> { var sp = srv.getPlayerList().getPlayers().get(0); List<java.util.UUID> o = new java.util.ArrayList<>(); for (var e : srv.overworld().getEntities(sp, sp.getBoundingBox().inflate(48), q -> q.getTags().contains("mw_npc"))) o.add(e.getUUID()); return o; }).join();
        say("npc found " + ids.size());
        for (java.util.UUID id : ids) {
            String r = srv.submit(() -> { var sp = srv.getPlayerList().getPlayers().get(0); var l = srv.overworld(); var e = l.getEntity(id); if (e == null) return "gone";
                var res = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(sp, l, net.minecraft.world.InteractionHand.MAIN_HAND, e, null); return e.getTags() + " at " + e.blockPosition().toShortString() + " yaw " + (int) e.getYRot() + " -> " + res; }).join();
            say("npc " + r); waitTicks(30); shot("npc_" + ids.indexOf(id)); sleep(500);
        }
        say("npc inventory " + get(m -> { int c = 0; for (int i = 0; i < m.player.getInventory().getContainerSize(); i++) if (!m.player.getInventory().getItem(i).isEmpty()) c++; return c; }));
        run(m -> m.options.hideGui = true); cmd("gamemode spectator");
    }
    /**
     * The roads as a player finds them. A track through the bamboo is first made with the tidying switched off, which is how the map 1.2.0 made
     * it; then it is mended the way a world begun under that map is mended when its chunks are loaded. Another road is made tidy from the first.
     */
    private void roads() {
        var srv = mc.getSingleplayerServer(); int x = 4272, z = 240;
        srv.submit(() -> { com.monolith.world.Conf.now.tidy_roads = false; }).join();
        see("road_1_as_the_game_plants_it", x - 14, z, 5, -90, 18);
        int[] a = srv.submit(() -> com.monolith.world.Mend.survey(srv.overworld(), x, z, 6)).join(); say("road before: chunks " + a[0] + " columns " + a[1] + " in the way on the road " + a[2] + " (and " + a[4] + " creepers and grasses: " + com.monolith.world.Mend.found + ") beside " + a[3] + (a[2] > 0 ? " OVERGROWN" : " NOTHING GREW, the trial shows nothing"));
        int was = com.monolith.world.Mend.grown;
        srv.submit(() -> { com.monolith.world.Conf.now.tidy_roads = true; return com.monolith.world.Mend.again(srv.overworld(), x, z, 10); }).join();
        for (int i = 0; i < 600 && srv.submit(com.monolith.world.Mend::waiting).join() > 0; i++) waitTicks(5);
        waitTicks(40); int[] b = srv.submit(() -> com.monolith.world.Mend.survey(srv.overworld(), x, z, 6)).join();
        say("road after: in the way on the road " + b[2] + " (creepers and grasses " + b[4] + ": " + com.monolith.world.Mend.found + ") beside " + b[3] + ", taken away " + (com.monolith.world.Mend.grown - was) + (b[2] == 0 && a[2] > 0 ? " CLEARED" : " NOT cleared"));
        see("road_2_mended", x - 14, z, 5, -90, 18);
        see("road_3_made_tidy", 4902, 454, 6, -45, 18); int[] c = srv.submit(() -> com.monolith.world.Mend.survey(srv.overworld(), 4912, 464, 6)).join();
        say("road new: columns " + c[1] + " in the way on the road " + c[2] + " (creepers and grasses " + c[4] + ": " + com.monolith.world.Mend.found + ") beside " + c[3] + (c[2] == 0 && c[3] > 0 ? " OPEN" : " NOT open"));
        if (a[2] == 0 || b[2] != 0 || c[2] != 0 || c[3] == 0) throw new IllegalStateException("the roads are not as they should be: before " + a[2] + ", after " + b[2] + ", new " + c[2] + " with " + c[3] + " beside");
    }
    /** Over the edge of the world: on foot (flying) and in a boat. */
    private void wrap() {
        int z = 0; for (int k = 0; k < 120; k++) { int zz = k * 64 * (k % 2 == 0 ? 1 : -1); if (Planet.get().ground(8170, zz) < 56 && Planet.get().ground(-8170, zz) < 56) { z = zz; break; } }
        cmd("gamemode spectator"); cmd("tp @s 8150.5 90 " + z + ".5 -90 20"); waitTicks(60); near(8150, z);
        cmd("tp @s 8222.5 90 " + z + ".5 -90 20"); waitTicks(60); double x1 = get(m -> m.player.getX()); say("wrap flying: x " + (int) x1 + " z " + z + (x1 < -8000 ? " CARRIED" : " NOT carried")); near((int) x1, z); shot("wrap_west_side");
        cmd("tp @s -8222.5 90 " + z + ".5 90 20"); waitTicks(60); double x2 = get(m -> m.player.getX()); say("wrap back: x " + (int) x2 + (x2 > 8000 ? " CARRIED" : " NOT carried"));
        // a boat with the player in it
        cmd("gamemode creative"); cmd("tp @s 8150.5 66 " + z + ".5 -90 10"); waitTicks(40); near(8150, z);
        cmd("summon minecraft:oak_boat 8153.5 63.5 " + z + ".5 {Tags:[\"mwboat\"]}"); waitTicks(30); cmd("ride @s mount @e[tag=mwboat,limit=1]"); waitTicks(20);
        say("wrap boat: riding " + get(m -> m.player.getVehicle() != null) + " at " + pos());
        cmd("tp @e[tag=mwboat,limit=1] 8222.5 63.5 " + z + ".5"); waitTicks(80);
        double x3 = get(m -> m.player.getX()); boolean riding = get(m -> m.player.getVehicle() != null); say("wrap boat: x " + (int) x3 + " riding " + riding + (x3 < -8000 && riding ? " CARRIED WITH BOAT" : x3 < -8000 ? " carried, boat lost" : " NOT carried"));
        run(m -> m.options.hideGui = false); near((int) x3, z); shot("wrap_boat"); run(m -> m.options.hideGui = true);
        cmd("ride @s dismount"); cmd("kill @e[tag=mwboat]"); cmd("gamemode spectator");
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
