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
    }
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
