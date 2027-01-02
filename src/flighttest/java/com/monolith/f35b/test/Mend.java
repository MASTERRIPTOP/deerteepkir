package com.monolith.f35b.test;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.block.Searchlight;
import com.monolith.f35b.client.light.Shine;
import com.monolith.f35b.client.os.CamScreen;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.war.Conf;
import com.monolith.f35b.war.Heal;
import com.monolith.f35b.war.Rollback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What is put right again, the land after weapons and what a player carried; and the searchlights that turn by the hand and by a camera. */
final class Mend {
    private static float[] head(Trials a, BlockPos p) { return a.srv(l -> l.getBlockEntity(p) instanceof Searchlight.Head h ? new float[]{h.yaw, h.pitch} : new float[]{999, 999}); }
    private static boolean lit(Trials a, BlockPos p) { return a.srv(l -> l.getBlockState(p).hasProperty(Army.LIT) && l.getBlockState(p).getValue(Army.LIT)); }
    /** By how many degrees the lamp looks past a place. */
    private static double off(Trials a, BlockPos p, Vec3 at) { return a.srv(l -> { if (!(l.getBlockEntity(p) instanceof Searchlight.Head h)) return 999.0; Vec3 d = Vec3.directionFromRotation(h.pitch, h.yaw), to = at.subtract(h.eye()).normalize(); return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, d.dot(to))))); }); }
    /** Where the camera on the screen looks. */
    private static Vec3 seen(Trials a) { double[] c = a.get(m -> m.screen instanceof CamScreen s ? new double[]{s.eye.x, s.eye.y, s.eye.z, s.yaw, s.pitch} : new double[5]); return a.srv(l -> { Vec3 e = new Vec3(c[0], c[1], c[2]), d = Vec3.directionFromRotation((float) c[4], (float) c[3]); var h = l.clip(new ClipContext(e.add(d.scale(.6)), e.add(d.scale(160)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())); return h.getType() == HitResult.Type.MISS ? e.add(d.scale(160)) : h.getLocation(); }); }

    static void lamps(Trials a) {
        final int X = 261000; a.say("=== searchlights that turn ==="); a.russian(); a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); a.waitTicks(10);
        a.cmd("fill " + (X - 40) + " -60 45 " + (X + 50) + " -44 45 stone_bricks"); a.cmd("fill " + (X - 60) + " -60 100 " + (X + 70) + " -36 100 polished_andesite"); BlockPos p = new BlockPos(X, -60, 0), q = new BlockPos(X + 6, -60, 0);
        a.cmd("setblock " + X + " -60 0 monolith_f35b:searchlight[facing=south,lit=false]"); a.cmd("setblock " + (X + 6) + " -60 0 monolith_f35b:searchlight_big[facing=south,lit=false]"); a.waitTicks(6); a.check(head(a, p)[0] != 999 && head(a, q)[0] != 999, "both of them stand and have a head");
        a.each("turned by the hand", () -> {
            a.cmd("tp @a " + X + ".5 -60 -1.6 0 30"); a.run(m -> { m.player.getAbilities().flying = false; m.player.onUpdateAbilities(); }); a.waitTicks(20); a.look(X + .5, -59.5, .5); a.waitTicks(3); a.press(o -> o.keyUse); a.waitTicks(4); a.check(lit(a, p), "a press lights it");
            a.hold(o -> o.keyShift); a.waitTicks(10); a.look(X + .5, -59.5, .5); a.waitTicks(3); a.press(o -> o.keyUse); a.waitTicks(4); a.check(lit(a, p), "crouching, a press takes hold of it, and it goes on burning");
            Vec3[] to = {new Vec3(X + 24.5, -52, 45), new Vec3(X - 22.5, -47, 45), new Vec3(X + 3.5, -57, 45)}; for (int i = 0; i < to.length; i++) { a.look(to[i].x, to[i].y, to[i].z); a.waitTicks(10); double d = off(a, p, to[i]); a.check(d < 2.5, "it goes where I look: past it by " + String.format(Locale.ROOT, "%.1f", d) + " degrees"); }
            a.release(o -> o.keyShift); a.waitTicks(8); float[] was = head(a, p); a.look(X + 40, -58, 10); a.waitTicks(10); float[] now = head(a, p); a.check(was[0] == now[0] && was[1] == now[1], "on my feet I have let go of it"); a.cmd("tp @a " + (X + 20) + " -60 -30"); a.waitTicks(4);
        });
        a.each("at night", () -> {
            a.cmd("time set midnight"); a.run(m -> m.options.hideGui = true); Vec3[] to = {new Vec3(X - 26.5, -50, 45), new Vec3(X + 24.5, -54, 45)}; a.at(X - 7, -55.5, -11, X + 2, -55, 30);
            for (int i = 0; i < 2; i++) { Vec3 t = to[i]; a.srv(l -> Searchlight.aim(l, p, t)); a.waitTicks(40); a.shot("lamps_" + (i + 1) + (i == 0 ? "_left" : "_right")); } a.check(a.get(m -> Shine.searchlights()) >= 1, "its beam is drawn: " + a.get(m -> Shine.searchlights()));
            a.srv(l -> { l.setBlock(p, l.getBlockState(p).setValue(Army.LIT, false), 3); l.setBlock(q, l.getBlockState(q).setValue(Army.LIT, true), 3); return Searchlight.aim(l, q, new Vec3(X - 12, -50, 100)); }); a.cmd("fill " + (X - 40) + " -60 45 " + (X + 50) + " -44 45 air"); a.waitTicks(40); a.at(X - 1, -55, -13, X + 2, -54, 60); a.waitTicks(20); a.shot("lamps_3_big"); a.srv(l -> Searchlight.aim(l, q, new Vec3(X + 40, -42, 100))); a.waitTicks(40); a.shot("lamps_4_big_turned"); a.at(X + 9, -58.6, 3.2, X + 6.5, -59.3, .5); a.waitTicks(10); a.shot("lamps_5_big_near"); a.at(X + 2, -58.8, 2.4, X + .5, -59.5, .5); a.waitTicks(10); a.shot("lamps_6_small_near");
            a.cmd("time set 6000"); a.at(X + 9, -58.2, 4.4, X + 4, -59.5, .5); a.waitTicks(20); a.shot("lamps_7_by_day"); a.srv(l -> { l.setBlock(q, l.getBlockState(q).setValue(Army.LIT, false), 3); return 0; }); a.cmd("time set midnight");
        });
        a.each("led by a camera", () -> {
            a.cmd("gamemode survival @a"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); a.cmd("tp @a " + (X + 3) + ".5 -60 -4.5 0 10"); a.waitTicks(20); a.cmd("setblock " + (X + 3) + " -60 2 monolith_f35b:tripod[facing=south]"); a.waitTicks(4); BlockPos c = new BlockPos(X + 3, -60, 2); a.srv(l -> { com.monolith.f35b.os.Probe.tripod(a.first(l), c, 0); return 0; }); a.waitTicks(30);
            a.run(m -> com.monolith.f35b.os.OsBlocks.openCam.accept(c)); a.check(a.wait(6, m -> m.screen instanceof CamScreen), "the camera's picture is open"); a.waitTicks(15); double[] s = a.get(m -> new double[]{m.screen.width - 25, m.screen.height / 2.0 - 72 + 6 * 21 + 9}); a.tapUi(s[0], s[1]); a.waitTicks(20);
            a.check(lit(a, p) && lit(a, q), "its seventh button lights both of them"); Vec3 t = seen(a); a.check(off(a, p, t) < 3 && off(a, q, t) < 3, "and they look where it looks: " + String.format(Locale.ROOT, "%.1f %.1f", off(a, p, t), off(a, q, t))); a.shot("lamps_8_cam");
            double w = a.get(m -> (double) m.screen.width), h = a.get(m -> (double) m.screen.height); a.drag(w * .5, h * .5, w * .22, h * .05); a.waitTicks(25); Vec3 u = seen(a); a.check(u.distanceTo(t) > 8 && off(a, p, u) < 3 && off(a, q, u) < 3, "it is turned, and they turn with it: " + String.format(Locale.ROOT, "%.0f blocks, %.1f %.1f", u.distanceTo(t), off(a, p, u), off(a, q, u))); a.waitTicks(20); a.shot("lamps_9_cam_turned");
            a.tapUi(s[0], s[1]); a.waitTicks(15); a.check(!lit(a, p) && !lit(a, q), "the same button puts them out"); a.run(m -> m.setScreen(null)); a.waitTicks(4);
        });
        a.run(m -> m.options.hideGui = false); a.cmd("gamemode creative @a"); a.cmd("time set 3500"); a.sweep(); a.clean(X);
    }

    // ------------------------------------------------------------------ the land
    private static final int N = 44;
    private static Map<BlockPos, BlockState> land(Trials a, int X) { return a.srv(l -> { Map<BlockPos, BlockState> m = new HashMap<>(); for (BlockPos p : BlockPos.betweenClosed(X - 6, -60, -6, X + N + 6, -36, N + 6)) m.put(p.immutable(), l.getBlockState(p)); return m; }); }
    private static List<String> differ(Map<BlockPos, BlockState> was, Map<BlockPos, BlockState> now) { List<String> d = new ArrayList<>(); for (var e : was.entrySet()) { BlockState x = e.getValue(), y = now.get(e.getKey()); if (x == y || x.getBlock() instanceof LeavesBlock && y.getBlock() == x.getBlock() || x.is(net.minecraft.tags.BlockTags.DIRT) && y.is(net.minecraft.tags.BlockTags.DIRT)) continue; d.add(e.getKey().toShortString() + " " + x.getBlock().getDescriptionId() + " -> " + y.getBlock().getDescriptionId()); } return d; }
    /** How many heaps lie where he died, and what mark they bear. */
    private static List<String> mark = List.of();
    private static int heap(Trials a, int X) { return a.srv(l -> { var all = l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(X + 8, -62, -7, X + 33, -36, 18)); int n = 0; for (var i : all) if (i.getTags().stream().anyMatch(t -> t.startsWith("monolith_heap_"))) { mark = List.copyOf(i.getTags()); n++; } return n; }); }
    private static void done(Trials a) { for (int i = 0; i < 300; i++) { a.waitTicks(2); if (!a.srv(Heal::busy)) return; } }

    static void land(Trials a) {
        final int X = 264000; a.say("=== the land after weapons, and what was carried ==="); a.russian(); a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); String me = a.get(m -> m.getUser().getName()); a.at(X + 22, -38, -3, X + 22, -48, 20); a.waitTicks(20);
        for (int i = 0; i < 4; i++) a.cmd("fill " + X + " " + (-60 + 3 * i) + " 0 " + (X + N) + " " + (i == 3 ? -51 : -58 + 3 * i) + " " + N + (i == 3 ? " grass_block" : i == 2 ? " dirt" : " stone")); a.cmd("fill " + (X + 4) + " -58 30 " + (X + 12) + " -56 38 iron_ore"); a.cmd("fill " + X + " -51 36 " + (X + 14) + " -51 " + N + " sand"); a.cmd("fill " + X + " -52 36 " + (X + 14) + " -52 " + N + " sand");
        for (int[] t : new int[][]{{10, 10}, {14, 13}, {30, 8}}) a.cmd("place feature oak " + (X + t[0]) + " -50 " + t[1]);
        a.cmd("fill " + (X + 26) + " -50 26 " + (X + 34) + " -45 34 oak_planks hollow"); a.cmd("fill " + (X + 28) + " -48 26 " + (X + 32) + " -47 26 glass"); a.cmd("setblock " + (X + 28) + " -49 30 chest"); a.cmd("item replace block " + (X + 28) + " -49 30 container.0 with diamond 5"); a.cmd("setblock " + (X + 30) + " -49 30 oak_sign"); a.waitTicks(10);
        BlockPos chest = new BlockPos(X + 28, -49, 30), sign = new BlockPos(X + 30, -49, 30); a.srv(l -> { if (l.getBlockEntity(sign) instanceof SignBlockEntity s) s.updateText(t -> t.setMessage(0, Component.literal("дом РИПа")), true); return 0; }); a.waitTicks(30); Map<BlockPos, BlockState> was = land(a, X); Conf.main.heal_minutes = 0;
        a.each("a shell, a bomb, a rocket", () -> {
            a.shot("mend_1_before");
            a.srv(l -> { ShellEntity.launch(l, null, new V3(X + 12, -30, 12), new V3(0, -1, 0), ShellEntity.HE152, V3.ZERO); return 0; }); a.waitTicks(20); a.srv(l -> { l.explode(null, X + 29, -48, 29, 5f, Level.ExplosionInteraction.TNT); l.explode(null, X + 7, -50, 39, 6f, Level.ExplosionInteraction.TNT); return 0; }); a.waitTicks(5);
            a.srv(l -> { Strikes.blast(l, new Vec3(X + 24, -50, 15), 1, null, null); return 0; }); a.waitTicks(20); a.srv(l -> { ShellEntity.launch(l, null, new V3(X + 8, -30, 34), new V3(0, -1, 0), ShellEntity.HE152, V3.ZERO); return 0; }); a.waitTicks(60); a.shot("mend_2_after"); List<String> d = differ(was, land(a, X)); int n = a.srv(Heal::scars); a.check(d.size() > 200 && n >= d.size() * .8, "the land is torn: " + d.size() + " blocks are not what they were, " + n + " are remembered");
            a.check(a.srv(l -> !(l.getBlockEntity(chest) instanceof Container)), "the chest is gone");
        });
        a.each("as after a restart, and one word", () -> {
            int n = a.srv(Heal::scars); a.srv(l -> { Heal.again(l); return 0; }); a.check(a.srv(Heal::scars) == n, "a restart forgets nothing: " + n + " " + a.srv(Heal::scars)); a.cmd("kill @e[type=item]"); a.cmd("kill @e[type=falling_block]"); List<String> said = Every.ask(a, "monolith heal", "me"); a.check(said.toString().contains("возвращаю"), "the word is answered: " + said); a.waitTicks(20); a.shot("mend_3_on_the_way"); done(a); a.waitTicks(20); a.shot("mend_4_again");
            List<String> d = differ(was, land(a, X)); a.say("still not as it was: " + d.size() + " " + d.subList(0, Math.min(12, d.size()))); a.check(d.size() <= 3, "everything stands where it stood"); a.check(a.srv(l -> l.getBlockEntity(chest) instanceof Container c && c.isEmpty()), "the chest is there and empty: nothing is doubled");
            a.check(a.srv(l -> l.getBlockEntity(sign) instanceof SignBlockEntity s && s.getFrontText().getMessage(0, false).getString().equals("дом РИПа")), "the sign says what it said"); a.check(a.srv(Heal::scars) == 0, "nothing is left to do: " + a.srv(Heal::scars)); a.check(a.srv(l -> { int k = 0; for (BlockPos p : BlockPos.betweenClosed(X + 4, -58, 30, X + 12, -56, 38)) if (l.getBlockState(p).is(net.minecraft.world.level.block.Blocks.IRON_ORE)) k++; return k; }) == 243, "the ore is whole when the staff asks");
        });
        a.each("by itself", () -> {
            Conf.main.heal_minutes = 10; a.srv(l -> { l.explode(null, X + 20, -50, 20, 6f, Level.ExplosionInteraction.TNT); l.explode(null, X + 29, -48, 29, 4f, Level.ExplosionInteraction.TNT); l.explode(null, X + 8, -57, 34, 5f, Level.ExplosionInteraction.TNT); return 0; }); a.waitTicks(60); int n = a.srv(Heal::scars);
            BlockPos mine = a.srv(l -> { for (int y = -51; y > -60; y--) { BlockPos p = new BlockPos(X + 20, y, 20); if (l.getBlockState(p).isAir() && !l.getBlockState(p.below()).isAir()) { l.setBlock(p, net.minecraft.world.level.block.Blocks.GOLD_BLOCK.defaultBlockState(), 3); return p; } } return BlockPos.ZERO; }); a.cmd("tp @a " + (X + 20) + ".5 -44 20.5"); a.waitTicks(100); a.check(a.srv(Heal::scars) == n, "ten minutes have not gone by: nothing moves, " + n);
            a.srv(l -> { Heal.age(l, 11); return 0; }); a.waitTicks(60); done(a); a.waitTicks(60); done(a); int left = a.srv(Heal::scars); a.at(X + 22, -38, -3, X + 22, -48, 20); a.waitTicks(10); a.shot("mend_5_by_itself"); a.check(left < n && left > 0, "the land has closed, the house waits for a word: " + n + " -> " + left);
            a.check(a.srv(l -> l.getBlockState(mine).is(net.minecraft.world.level.block.Blocks.GOLD_BLOCK)), "what somebody has built in the hole stays"); a.check(a.srv(l -> l.getBlockState(new BlockPos(X + 20, -51, 20)).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)), "grass over it again"); int ore = a.srv(l -> { int k = 0; for (BlockPos p : BlockPos.betweenClosed(X + 4, -58, 30, X + 12, -56, 38)) if (l.getBlockState(p).is(net.minecraft.world.level.block.Blocks.IRON_ORE)) k++; return k; }); a.check(ore < 243, "ore does not grow back by itself: " + ore + " of 243");
            Every.ask(a, "monolith heal all", "me"); done(a); a.check(a.srv(Heal::scars) == 0, "and the word closes the house too: " + a.srv(Heal::scars));
        });
        a.each("a man in the hole", () -> {
            a.srv(l -> { l.explode(null, X + 20, -50, 20, 6f, Level.ExplosionInteraction.TNT); return 0; }); a.cmd("gamemode survival @a"); a.waitTicks(5); double y = a.srv(l -> { for (int k = -51; k > -61; k--) if (!l.getBlockState(new BlockPos(X + 20, k, 20)).isAir()) return k + 1.0; return -60.0; }); a.cmd(String.format(Locale.ROOT, "tp @a %d.5 %.1f 20.5", X + 20, y)); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(20); float hp = a.srv(l -> a.first(l).getHealth());
            Every.ask(a, "monolith heal all", "me"); done(a); a.waitTicks(40); a.check(a.srv(l -> !a.first(l).isInWall()) && a.srv(l -> a.first(l).getHealth()) >= hp, "he is not walled in"); a.cmd("gamemode creative @a"); a.cmd("tp @a " + (X + 20) + ".5 -40 20.5"); a.run(m -> m.player.getAbilities().flying = true); a.waitTicks(120); done(a); a.check(a.srv(Heal::scars) == 0, "and when he has gone the hole closes: " + a.srv(Heal::scars));
        });
        a.each("what he carried", () -> {
            a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + 20) + ".5 -49 5.5"); a.cmd("give @a diamond 7"); a.cmd("item replace entity @a armor.chest with netherite_chestplate[enchantments={protection:4}]"); a.cmd("item replace entity @a weapon.offhand with shield"); a.cmd("give @a bread 20"); a.waitTicks(10); a.srv(l -> { Rollback.snap(a.first(l), "по часам"); return 0; }); a.cmd("clear @a"); a.cmd("give @a dirt 3"); a.waitTicks(10);
            List<String> said = Every.ask(a, "monolith inv " + me, ""); for (String s : said) a.say("  " + s); a.check(said.size() >= 3 && said.toString().contains("×7"), "two times are kept: what he has now and what he had"); said = Every.ask(a, "monolith inv " + me + " 2", ""); a.waitTicks(6); a.say("" + said);
            a.check(a.srv(l -> { ServerPlayer q = a.first(l); return q.getInventory().countItem(Items.DIAMOND) == 7 && q.getInventory().countItem(Items.BREAD) == 20 && q.getInventory().countItem(Items.DIRT) == 0 && q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).is(Items.NETHERITE_CHESTPLATE) && q.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEnchanted() && q.getOffhandItem().is(Items.SHIELD); }), "he has it again, in its places, with its enchantment"); a.check(a.get(m -> m.player.getInventory().countItem(Items.DIAMOND)) == 7, "and his own game knows");
            a.cmd("kill " + me); a.waitTicks(8); int heap = heap(a, X); a.say("what fell out of him: " + heap + " " + mark); a.waitTicks(22); a.run(m -> { if (m.player.isDeadOrDying()) m.player.respawn(); m.setScreen(null); }); a.waitTicks(40); a.check(a.srv(l -> a.first(l).getInventory().countItem(Items.DIAMOND)) == 0, "dead, he has lost it"); said = Every.ask(a, "monolith inv " + me, ""); int no = 0; for (String s : said) { var w = java.util.regex.Pattern.compile("^(\\d+)\\. .*смерть").matcher(s); if (w.find()) { no = Integer.parseInt(w.group(1)); break; } } a.check(no > 0, "the minute before his death is kept: " + no); said = Every.ask(a, "monolith inv " + me + " " + no, ""); a.waitTicks(6); a.check(a.srv(l -> a.first(l).getInventory().countItem(Items.DIAMOND)) == 7, "and comes back to him");
            a.cmd("tp @a " + (X + 20) + ".5 -49 5.5"); a.waitTicks(80); int still = heap(a, X), has = a.srv(l -> a.first(l).getInventory().countItem(Items.DIAMOND)); a.check(heap == 4 && !mark.isEmpty() && still == 0 && has == 7 && said.toString().contains("с земли"), "what fell out of him is not there any more when he comes back to the place, so nothing is doubled: " + heap + " -> " + still + ", " + has + " diamonds " + said);
            if (!mark.isEmpty()) a.srv(l -> { var old = new net.minecraft.world.entity.item.ItemEntity(l, X + 20.5, -49, 5.5, new ItemStack(Items.DIAMOND, 7)); for (String t : List.copyOf(mark)) old.addTag(t); l.addFreshEntity(old); return 0; }); a.waitTicks(4); a.check(!mark.isEmpty() && heap(a, X) == 0, "nor is anything of it that turns up later: " + mark);
            a.cmd("tp @a " + (X + 20) + ".5 -49 5.5"); a.waitTicks(60); List<String> go = Every.ask(a, "monolith test", "me"); a.cmd("clear @a"); a.cmd("give @a tnt 9"); int n0 = a.srv(Heal::scars); a.srv(l -> { l.explode(null, X + 34, -50, 14, 6f, Level.ExplosionInteraction.TNT); return 0; }); a.waitTicks(10); int n1 = a.srv(Heal::scars); List<String> end = Every.ask(a, "monolith test", "me"); done(a); a.waitTicks(10);
            a.check(n1 > n0 + 40 && a.srv(Heal::scars) == n0 && a.srv(l -> a.first(l).getInventory().countItem(Items.DIAMOND) == 7 && a.first(l).getInventory().countItem(Items.TNT) == 0), "a trial begun and ended: his things are back and the hole is closed: " + n0 + " " + n1 + " " + a.srv(Heal::scars) + " " + go + " " + end);
            a.check(Every.ask(a, "monolith inv Nobody_9", "").toString().contains("здесь не было") && Every.ask(a, "monolith inv " + me + " 98", "").toString().contains("нет"), "a wrong name or number is told"); a.cmd("clear @a");
        });
        a.each("what the owner's bot reads, and his own hand in somebody's pockets", () -> {
            ServerPlayer ann = a.srv(l -> com.monolith.f35b.test.Mate.join(l, "Ann", X + 16.5, -49, 5.5, 0)); a.cmd("give Ann diamond 5"); a.cmd("give Ann monolith_f35b:pda"); a.cmd("item replace entity Ann armor.chest with diamond_chestplate[damage=100,enchantments={protection:4}]"); a.cmd("item replace entity Ann container.9 with shulker_box[container=[{slot:0,item:{id:\"minecraft:emerald\",count:9}},{slot:3,item:{id:\"monolith_f35b:pda\",count:1}}]]"); a.cmd("item replace entity Ann enderchest.4 with gold_ingot 12"); a.waitTicks(10);
            for (String w : new String[]{"", " ender", " in 9", " item 38", " snaps", " take 0 2", " item 0", " mend", " item 38", " take 4 0 ender", " ender", " snap 1"}) { List<String> o = Every.ask(a, "monolith bag Ann" + w, ""); int most = 0; for (String s : o) { a.say("BAG" + w + " | " + s); most = Math.max(most, s.length()); } a.check(!o.isEmpty() && o.size() <= 25 && most < 262, "an answer the bot can read to" + (w.isEmpty() ? " the plain question" : w) + ": " + o.size() + " lines, the longest " + most); }
            a.check(a.srv(l -> ann.getInventory().countItem(Items.DIAMOND)) == 3 && a.srv(l -> ann.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getDamageValue()) == 0 && a.srv(l -> ann.getEnderChestInventory().isEmpty()), "two diamonds taken, the armour mended, the gold out of the ender chest");
            a.srv(l -> { var c = a.first(l).createCommandSourceStack(); l.getServer().getCommands().performPrefixedCommand(c, "monolith see Ann"); return 0; }); a.check(a.wait(5, m -> m.screen instanceof net.minecraft.client.gui.screens.inventory.ContainerScreen), "her pockets are open before me"); a.waitTicks(10); a.shot("mend_6_pockets");
            a.run(m -> { var h = m.player.containerMenu; int s = -1; for (int i = 0; i < 54; i++) if (h.getSlot(i).getItem().is(Items.DIAMOND)) s = i; if (s >= 0) m.gameMode.handleInventoryMouseClick(h.containerId, s, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, m.player); }); a.waitTicks(10); a.check(a.srv(l -> ann.getInventory().countItem(Items.DIAMOND)) == 0 && a.srv(l -> a.first(l).getInventory().countItem(Items.DIAMOND)) >= 3, "what I take out of them is mine"); a.run(m -> { if (m.player != null) m.player.closeContainer(); }); a.waitTicks(6);
            // somebody who is away: what he had last, and what will wait for him
            a.srv(l -> { com.monolith.f35b.war.Rollback.snap(ann, "по часам"); com.monolith.f35b.test.Mate.leave(ann); return 0; }); a.waitTicks(20); List<String> far = Every.ask(a, "monolith bag Ann", ""); a.say("BAG away | " + far); a.check(far.toString().contains("bag begin last Ann") && far.toString().contains("online=false"), "of one who is away it tells what he had last"); far = Every.ask(a, "monolith bag Ann back 2", ""); a.say("BAG back | " + far); a.check(far.toString().contains("как только он зайдёт"), "and it will be given back when he comes");
            ServerPlayer again = a.srv(l -> com.monolith.f35b.test.Mate.join(l, "Ann", X + 16.5, -49, 5.5, 0)); a.waitTicks(20); a.check(a.srv(l -> again.getInventory().countItem(Items.DIAMOND)) > 0, "he comes, and has it: " + a.srv(l -> again.getInventory().countItem(Items.DIAMOND))); a.srv(l -> { com.monolith.f35b.test.Mate.leave(again); return 0; });
        });
        a.each("every land but the desert has its winter", () -> {
            a.cmd("gamemode creative @a"); a.run(m -> m.player.getAbilities().flying = true); a.cmd("tp @a " + (X + 80) + " -50 68"); a.waitTicks(80); String[] land = {"plains", "jungle", "savanna", "badlands", "desert", "windswept_savanna"}; for (int i = 0; i < land.length; i++) a.cmd("fillbiome " + (X + 32 * i) + " -62 60 " + (X + 32 * i + 15) + " -40 75 minecraft:" + land[i]);
            a.cmd("season set winter 3"); a.cmd("weather rain"); a.waitTicks(20); StringBuilder s = new StringBuilder(); for (int i = 0; i < land.length; i++) { BlockPos p = new BlockPos(X + 32 * i + 8, -58, 68); String w = a.srv(l -> l.getBiome(p).value().getPrecipitationAt(p, l.getSeaLevel()).toString()), c = a.get(m -> m.level.getBiome(p).value().getPrecipitationAt(p, m.level.getSeaLevel()).toString()); s.append(land[i]).append("=").append(w).append("/").append(c).append(" "); }
            a.check(s.toString().equals("plains=SNOW/SNOW jungle=SNOW/SNOW savanna=SNOW/SNOW badlands=SNOW/SNOW desert=NONE/NONE windswept_savanna=SNOW/SNOW "), "snow everywhere but in the desert, on both sides: " + s); int[] g = a.get(m -> { int[] o = new int[2]; for (int i = 0; i < 2; i++) { BlockPos p = new BlockPos(X + 32 * (i == 0 ? 2 : 4) + 8, -58, 68); o[i] = m.level.getBiome(p).value().getGrassColor(p.getX(), p.getZ()); } return o; }); a.say(String.format(Locale.ROOT, "grass in winter: savanna %06x, desert %06x", g[0], g[1]));
            a.cmd("season set summer 3"); a.waitTicks(20); StringBuilder u = new StringBuilder(); for (int i = 0; i < land.length; i++) { BlockPos p = new BlockPos(X + 32 * i + 8, -58, 68); String w = a.srv(l -> l.getBiome(p).value().getPrecipitationAt(p, l.getSeaLevel()).toString()); u.append(w).append(" "); } a.check(u.toString().equals("RAIN RAIN NONE NONE NONE NONE "), "in summer it rains where it always has: " + u); a.cmd("weather clear");
        });
        a.cmd("gamemode creative @a"); a.sweep(); a.clean(X);
    }
}
