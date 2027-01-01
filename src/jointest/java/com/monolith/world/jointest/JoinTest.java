package com.monolith.world.jointest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * A player who does not have the map mod joins a server that does. The game is started straight into the server
 * (--quickPlayMultiplayer); this looks at what such a player gets: the land, the helpers, their answers, the commands.
 */
public class JoinTest implements ClientModInitializer {
    private final Minecraft mc = Minecraft.getInstance(); private volatile long ticks;
    @Override public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(m -> ticks++);
        Thread t = new Thread(() -> { try { script(); say("ALL DONE"); } catch (Throwable e) { say("FAILED " + e); e.printStackTrace(); try { shot("join_failure"); } catch (Throwable x) { /* no picture then */ } } sleep(1500); Runtime.getRuntime().halt(0); }, "JoinTest"); t.setDaemon(true); t.start();
    }
    private void script() {
        // on its very first start the game asks about the narrator before it does anything else: answer that, and it goes on to the server
        long end = System.currentTimeMillis() + 300_000L; int closed = 0;
        while (!get(m -> m.level != null && m.player != null)) {
            if (closed < 5 && get(m -> m.getOverlay() == null && m.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen)) { say("the first-start screen is in the way: closing it"); run(m -> m.screen.onClose()); closed++; sleep(1500); }
            if (System.currentTimeMillis() > end) throw new IllegalStateException("timeout: the world of the server, screen " + get(m -> String.valueOf(m.screen)));
            sleep(250);
        }
        say("joined; the map mod on this client: " + FabricLoader.getInstance().isModLoaded("monolith_world") + ", mods " + FabricLoader.getInstance().getAllMods().size());
        waitTicks(120); say("first at " + pos()); shot("join_0_arrived");
        if (System.getProperty("mw.newyear") != null) { newYear(); return; }
        // the server puts the newcomer before the commandant
        until("standing before the helpers", 180, m -> m.player.distanceToSqr(-1957.5, 69, -955.5) < 9);
        waitTicks(140); say("now at " + pos() + " chunks " + get(m -> m.level.getChunkSource().getLoadedChunksCount())); shot("join_1_helpers");
        Entity e = get(m -> { Entity best = null; for (Entity q : m.level.entitiesForRendering()) if (q != m.player && !(q instanceof Player) && q.hasCustomName() && (best == null || q.distanceToSqr(m.player) < best.distanceToSqr(m.player))) best = q; return best; });
        say("nearest helper: " + (e == null ? "none" : e.getCustomName().getString() + " at " + e.blockPosition().toShortString() + ", " + String.format(Locale.ROOT, "%.1f", Math.sqrt(get(m -> e.distanceToSqr(m.player)))) + " blocks away"));
        if (e != null) { run(m -> m.gameMode.interact(m.player, e, InteractionHand.MAIN_HAND)); waitTicks(60); shot("join_2_talk"); }
        cmd("mw"); waitTicks(30); cmd("mw kit"); waitTicks(40); shot("join_3_kit");
        say("things in the inventory: " + get(m -> { int c = 0; for (int i = 0; i < m.player.getInventory().getContainerSize(); i++) if (!m.player.getInventory().getItem(i).isEmpty()) c++; return c; }));
        cmd("mw places"); waitTicks(30); shot("join_4_places");
        // the hall of the locks: the server brings him there with the second key of the Monolith in his hand
        run(m -> { m.gui.getChat().clearMessages(false); m.player.connection.sendChat("to the locks"); }); until("the hall of the locks", 240, m -> m.player.distanceToSqr(234.5, 52, 261.5) < 6); until("the lock before him", 120, m -> m.level.getBlockState(LOCK).is(Blocks.END_PORTAL_FRAME)); waitTicks(140);
        say("in his hand: " + get(m -> m.player.getMainHandItem().getHoverName().getString())); shot("join_5_locks"); run(m -> m.gameMode.useItem(m.player, InteractionHand.MAIN_HAND)); waitTicks(30); shot("join_6_where_the_key_belongs");
        run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(LOCK), Direction.NORTH, LOCK, false)));
        until("the key is in the lock", 20, m -> m.level.getBlockState(LOCK).getValue(EndPortalFrameBlock.HAS_EYE)); waitTicks(60); shot("join_7_key_in"); boolean gone = get(m -> m.player.getMainHandItem().isEmpty()); say("the key stays in the lock: " + gone); if (!gone) throw new IllegalStateException("the key is still in his hand");
        // what a stranger may do in that hall: a torch, yes; a stone, no; a chest he sees, yes; one behind the wall, no
        run(m -> { m.gui.getChat().clearMessages(false); m.player.connection.sendChat("to the walls"); }); until("a torch in his hand", 120, m -> m.player.getMainHandItem().is(net.minecraft.world.item.Items.TORCH) && m.player.distanceToSqr(243.5, 51, 262.5) < 4); waitTicks(20);
        put(new BlockPos(241, 50, 263)); until("the torch stands", 10, m -> m.level.getBlockState(new BlockPos(241, 51, 263)).is(Blocks.TORCH)); say("a torch may be put up");
        run(m -> m.player.getInventory().setSelectedSlot(1)); waitTicks(6); if (!get(m -> m.player.getMainHandItem().is(net.minecraft.world.item.Items.COBBLESTONE))) throw new IllegalStateException("no stone in his hand");
        put(new BlockPos(242, 50, 263)); waitTicks(40); if (!get(m -> m.level.getBlockState(new BlockPos(242, 51, 263)).isAir())) throw new IllegalStateException("a stone was laid in a warded place"); int left = get(m -> m.player.getMainHandItem().getCount()); if (left != 4) throw new IllegalStateException("the stone is not back in his hand: " + left); say("a stone may not, and stays in the hand");
        run(m -> m.player.getInventory().setSelectedSlot(2)); waitTicks(6); shot("join_8_walls");
        run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(HIDDEN), Direction.WEST, HIDDEN, false))); waitTicks(40); if (get(m -> m.screen != null)) throw new IllegalStateException("a chest behind the wall was opened: " + get(m -> m.screen.getClass().getSimpleName())); shot("join_9_through_the_wall"); say("a chest behind a wall stays shut");
        run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(241.5, 51.875, 261.5), Direction.UP, SEEN, false))); until("the chest he sees opens", 10, m -> m.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen); say("the chest he sees opens"); run(m -> m.player.closeContainer()); waitTicks(10);
        // without a key, and with nothing of his in the locks any more, he is a stranger in the Citadel: he is told so, and a few seconds later he is outside
        run(m -> { m.gui.getChat().clearMessages(false); m.player.connection.sendChat("to the fence"); }); waitTicks(80); shot("join_9_citadel_is_shut"); if (get(m -> Math.max(Math.abs(m.player.getX()), Math.abs(m.player.getZ())) > 560)) throw new IllegalStateException("put out without a word");
        until("he is outside the Citadel", 40, m -> Math.max(Math.abs(m.player.getX()), Math.abs(m.player.getZ())) > 560); waitTicks(60); say("outside the Citadel at " + pos()); shot("join_9_outside");
    }
    /** The turn of the year as a player without the map sees it on a real server: the dressed square by day and by night, the last seconds, the rockets, the chests, his present, and the square as it was. */
    private void newYear() {
        BlockPos star = new BlockPos(-2009, 109, -910), figure = new BlockPos(-1950, 89, -929), box = new BlockPos(-1978, 69, -960), cover = new BlockPos(-2008, 69, -940), way = new BlockPos(-1968, 69, -948);
        waitTicks(100); cmd("mw newyear clock 2026-12-31T22:10:00+03:00"); cmd("gamemode creative"); cmd("time set 5000"); cmd("weather clear"); cmd("gamerule send_command_feedback false"); waitTicks(20);
        until("the star stands on the fir", 240, m -> m.level.getBlockState(star).is(Blocks.GOLD_BLOCK)); say("the fir is up"); if (!get(m -> m.level.getBlockState(figure).is(Blocks.GOLD_BLOCK))) throw new IllegalStateException("no figures over the name"); until("snow on the square", 60, m -> m.level.getBlockState(cover).is(Blocks.SNOW)); say("the year stands over the name and snow lies on the square"); if (!get(m -> m.level.getBlockState(way).isAir())) throw new IllegalStateException("snow on the way over the square"); waitTicks(500);
        run(m -> m.options.hideGui = true); cmd("gamemode spectator");
        String[] by = {"day", "night"}; for (int i = 0; i < 2; i++) { cmd("time set " + (i == 0 ? 5000 : 17500)); see("ny_a_arrived_" + by[i], -1968, 70.2, -964, 0, -6); see("ny_b_from_above_" + by[i], -1968, 128, -1012, 0, 38); see("ny_c_fir_" + by[i], -2046, 88, -876, -133, 0); see("ny_d_way_" + by[i], -1968, 69.5, -953.5, 0, 2); see("ny_e_frost_" + by[i], -1964.4, 69.2, -955.4, -40, -4); see("ny_e_maiden_" + by[i], -1972, 69.2, -955, 36, 2); see("ny_f_town_" + by[i], -1900, 104, -850, 135, 22); }
        // his present, once
        cmd("gamemode creative"); cmd("time set 17500"); cmd("tp @s -1964.5 69.1 -954.0 -45 -6"); run(m -> { m.options.hideGui = false; m.gui.getChat().clearMessages(false); }); waitTicks(60); int had = things();
        Entity e = get(m -> { Entity best = null; for (Entity q : m.level.entitiesForRendering()) if (q != m.player && q.hasCustomName() && q.getCustomName().getString().contains("Мороз") && (best == null || q.distanceToSqr(m.player) < best.distanceToSqr(m.player))) best = q; return best; }); if (e == null) throw new IllegalStateException("no Father Frost on the square"); say("he stands at " + e.blockPosition().toShortString());
        run(m -> m.gameMode.interact(m.player, e, InteractionHand.MAIN_HAND)); waitTicks(40); shot("ny_g_present"); int now = things(); say("things before " + had + ", after " + now); if (now < had + 3) throw new IllegalStateException("no present");
        cmd("tp @s -1979.5 69.1 -961.5 -45 30"); waitTicks(30); run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(box), Direction.NORTH, box, false))); waitTicks(40); shot("ny_h_box"); if (things() != now) throw new IllegalStateException("a second present for the same man"); say("the second time there is none");
        // midnight
        cmd("tp @s -1968.5 70.1 -964.5 0 -14"); run(m -> { m.gui.getChat().clearMessages(false); m.player.getAbilities().flying = false; }); cmd("mw newyear clock 2026-12-31T23:59:35+03:00"); long from = System.currentTimeMillis(); say("the last seconds, the hour in the game " + get(m -> m.level.getDayTime() % 24000));
        int[] at = {14, 20, 26, 29, 32, 36, 41}; for (int k = 0; k < at.length; k++) { if (k == 3) cmd("tp @s -1968.5 70.1 -964.5 0 -28"); sleep(Math.max(0, from + at[k] * 1000L - System.currentTimeMillis())); shot("ny_i_midnight_" + k); say("at " + at[k] + " s: rockets in sight " + rockets() + ", the hour in the game " + get(m -> m.level.getDayTime() % 24000) + ", fps " + get(m -> m.getFps())); }
        cmd("tp @s -1968.5 70.1 -964.5 0 -48"); int[] sky = {48, 50, 52, 54, 56, 59}; for (int k = 0; k < sky.length; k++) { sleep(Math.max(0, from + sky[k] * 1000L - System.currentTimeMillis())); shot("ny_j_chests_" + k); }
        cmd("gamemode spectator"); see("ny_k_square", -1968, 96, -985, 0, 32); see("ny_l_rockets", -1968, 78, -1010, 0, -20); say("chests on the ground " + get(m -> { int c = 0; for (int x = -2015; x <= -1920; x++) for (int z = -980; z <= -876; z++) for (int y = 68; y <= 73; y++) if (m.level.getBlockState(new BlockPos(x, y, z)).is(Blocks.BARREL)) c++; return c; }) + " (barrels of the stands with them)");
        cmd("mw newyear stop"); waitTicks(60); cmd("gamemode creative"); cmd("tp @s -1968.5 70.1 -964.5 0 -36"); run(m -> { m.options.hideGui = true; m.player.getAbilities().flying = false; }); cmd("mw newyear show 1"); long end = System.currentTimeMillis(); for (int k = 0; k < 27; k++) { sleep(Math.max(0, end + 2500 + k * 2200L - System.currentTimeMillis())); shot(String.format(Locale.ROOT, "ny_m_%02d", k)); } say("the end of the show, rockets in sight " + rockets() + ", fps " + get(m -> m.getFps()));
        // somebody far from the square has a sky of his own
        cmd("mw newyear stop"); see("ny_o_far_before", -1968, 78, -569, 0, -30); cmd("mw newyear show 1"); long far = System.currentTimeMillis(); int[] when = {5, 7, 10, 14, 18}; for (int k = 0; k < when.length; k++) { sleep(Math.max(0, far + when[k] * 1000L - System.currentTimeMillis())); shot("ny_o_far_" + k); } say("far from the square: rockets in sight " + rockets()); cmd("mw newyear stop"); see("ny_o_back", -1968, 78, -1010, 0, -20);
        // the capital of China has its own midnight
        waitTicks(200); run(m -> { m.options.hideGui = false; m.gui.getChat().clearMessages(false); }); cmd("mw newyear clock 2026-12-31T19:00:05+03:00"); waitTicks(120); shot("ny_n_china");
        // and when it is over everything is as it was
        cmd("mw newyear off"); until("the fir is gone", 120, m -> m.level.getBlockState(star).isAir() && m.level.getBlockState(figure).isAir() && m.level.getBlockState(cover).isAir()); waitTicks(200); run(m -> m.options.hideGui = true); cmd("time set 5000"); see("ny_z_as_it_was", -1968, 128, -1012, 0, 38); say("the square is as it was");
    }
    private int things() { return get(m -> { int c = 0; for (int i = 0; i < m.player.getInventory().getContainerSize(); i++) if (!m.player.getInventory().getItem(i).isEmpty()) c++; return c; }); }
    private int rockets() { return get(m -> { int c = 0; for (Entity q : m.level.entitiesForRendering()) if (q instanceof net.minecraft.world.entity.projectile.FireworkRocketEntity) c++; return c; }); }
    private void see(String n, double x, double y, double z, int yaw, int pitch) { cmd(String.format(Locale.ROOT, "tp @s %.1f %.1f %.1f %d %d", x + 0.5, y, z + 0.5, yaw, pitch)); waitTicks(30); for (int i = 0; i < 100; i++) { waitTicks(5); if (get(m -> m.levelRenderer.hasRenderedAllSections())) break; } waitTicks(10); shot(n); }
    private static final BlockPos LOCK = new BlockPos(234, 52, 264);
    private static final BlockPos HIDDEN = new BlockPos(246, 52, 264), SEEN = new BlockPos(241, 51, 261);
    private void put(BlockPos floor) { run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false))); }
    private String pos() { return get(m -> String.format(Locale.ROOT, "%.0f %.0f %.0f on %s", m.player.getX(), m.player.getY(), m.player.getZ(), m.level.getBlockState(m.player.blockPosition().below()).getBlock())); }
    private static void say(String s) { System.out.println("JOINTEST " + s); }
    private static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new RuntimeException(e); } }
    private <T> T get(Function<Minecraft, T> f) { return mc.submit(() -> f.apply(mc)).join(); }
    private void run(java.util.function.Consumer<Minecraft> f) { mc.submit(() -> f.accept(mc)).join(); }
    private void waitTicks(int n) { long end = ticks + n; while (ticks < end) sleep(5); }
    private void until(String what, int s, Predicate<Minecraft> p) { long end = System.currentTimeMillis() + s * 1000L; while (!get(p::test)) { if (System.currentTimeMillis() > end) throw new IllegalStateException("timeout: " + what + ", screen " + get(m -> String.valueOf(m.screen))); sleep(200); } }
    private void shot(String n) { run(m -> Screenshot.grab(m.gameDirectory, n + ".png", m.getMainRenderTarget(), 1, c -> { })); sleep(400); }
    private void cmd(String c) { run(m -> m.player.connection.sendCommand(c)); waitTicks(3); }
}
