package com.monolith.f35b.test;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.DroneClient;
import com.monolith.f35b.client.TerminalScreen;
import com.monolith.f35b.entity.AirPostEntity;
import com.monolith.f35b.entity.CatapultEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/** What guards the sky without a crew and what starts from a rail of its own: the tower and its radar, the warheads of the large missiles, the catapult with the new drones. */
final class Guards {
    private Guards() { }

    private static void slot(Autopilot a, int i) { a.run(m -> m.player.getInventory().setSelectedSlot(i)); a.waitTicks(4); }
    private static void use(Autopilot a, int x, int z) { a.run(m -> m.gameMode.useItemOn(m.player, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(x + .5, -60, z + .5), Direction.UP, new BlockPos(x, -61, z), false))); a.waitTicks(8); }
    private static <T extends Entity> int id(Autopilot a, Class<T> c, int x) { return a.srv(l -> { List<T> q = l.getEntitiesOfClass(c, new AABB(x - 40, -70, -60, x + 40, 0, 60)); return q.isEmpty() ? -1 : q.get(q.size() - 1).getId(); }); }
    private static void touch(Autopilot a, int id) { a.run(m -> { Entity e = m.level.getEntity(id); if (e != null) m.gameMode.interact(m.player, e, InteractionHand.MAIN_HAND); }); a.waitTicks(5); }
    private static void crouch(Autopilot a, int id) { a.hold(o -> o.keyShift); a.waitTicks(4); touch(a, id); a.release(o -> o.keyShift); a.waitTicks(4); }
    private static int have(Autopilot a, String what) { return a.srv(l -> { int n = 0; for (ItemStack s : l.players().get(0).getInventory().getNonEquipmentItems()) if (net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath().equals(what)) n += s.getCount(); return n; }); }
    private static AirPostEntity post(net.minecraft.server.level.ServerLevel l, int id) { return (AirPostEntity) l.getEntity(id); }
    private static int until(Autopilot a, int most, java.util.function.BooleanSupplier q) { for (int i = 0; i < most; i += 5) { if (q.getAsBoolean()) return i; a.waitTicks(5); } return -1; }

    static void guards(Autopilot a) {
        final int X = 202000; int[] smd = {-1}, rosa = {-1};
        a.each("the tower is set up and loaded by hand", () -> {
            a.clean(X); a.sweep(); a.calm(); a.cmd("tp @a " + (X + .5) + " -60 -4.5 180 20"); a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.waitTicks(10);
            a.cmd("item replace entity @a hotbar.0 with monolith_f35b:smd"); a.cmd("item replace entity @a hotbar.1 with monolith_f35b:round_zur1 14"); a.cmd("item replace entity @a hotbar.2 with monolith_f35b:rosa"); a.waitTicks(6);
            slot(a, 0); use(a, X, -9); smd[0] = id(a, AirPostEntity.class, X); a.check(smd[0] >= 0 && have(a, "smd") == 0, "the tower stands and the thing is gone from the hand"); a.check(a.srv(l -> post(l, smd[0]).rounds()) == 0, "it is empty at first");
            slot(a, 1); touch(a, smd[0]); int one = a.srv(l -> post(l, smd[0]).rounds()); crouch(a, smd[0]); int all = a.srv(l -> post(l, smd[0]).rounds()); a.check(one == 4 && all == 48 && have(a, "round_zur1") == 2, "four missiles at a click, crouching all of them: " + one + ", then " + all + ", left in the pocket " + have(a, "round_zur1"));
            a.at(X + 6, -57.5, -3, X + .5, -58, -8.5); a.waitTicks(10); a.shot("smd_1_front"); a.at(X - 6, -56.5, -15, X + .5, -58, -8.5); a.waitTicks(6); a.shot("smd_2_other"); a.cmd("tp @a " + (X + .5) + " -60 -4.5 180 0"); a.waitTicks(10);
            slot(a, 5); touch(a, smd[0]); a.check(a.srv(l -> post(l, smd[0]).mode()) == 1, "an empty hand turns it on: mode " + a.srv(l -> post(l, smd[0]).mode()));
        });
        a.each("it brings drones and rockets down by itself", () -> {
            a.cmd("gamemode creative @a"); a.at(X + 9, -56, 4, X, -48, -40); for (int[] q : new int[][]{{24, -25, -60}, {-40, -15, -50}, {10, -5, 70}}) a.bandit(X + q[0], q[1], q[2]); long n = a.bandits(); a.waitTicks(14); a.shot("smd_3_aims"); a.waitTicks(10); a.shot("smd_4_fires"); int t = until(a, 400, () -> a.bandits() == 0);
            a.say("drones " + n + ", all down after " + t + " ticks, missiles left " + a.srv(l -> post(l, smd[0]).rounds())); a.check(n == 3 && t >= 0, "three strangers' drones are down after " + t + " ticks"); a.shot("smd_5_after"); a.check(a.srv(l -> post(l, smd[0]).rounds()) < 48, "it has spent missiles: " + a.srv(l -> post(l, smd[0]).rounds()) + " left");
            double[][] at = {{X + 10, 20}, {X - 10, 25}, {X + 30, 10}, {X - 25, -30}, {X + 20, 35}, {X, -45}}; for (double[] p : at) { a.rain(ShellEntity.GMLRS, p[0], p[1]); a.waitTicks(6); } a.waitTicks(60); int holes = 0; for (double[] p : at) if (a.srv(l -> l.getBlockState(BlockPos.containing(p[0], -61, p[1])).isAir())) holes++;
            a.say("of six rockets " + holes + " got through; the tower " + a.srv(l -> l.getEntity(smd[0]) == null ? "is gone" : "stands")); a.check(holes <= 2 && a.srv(l -> l.getEntity(smd[0]) != null), "it meets rockets in the air: " + holes + " of six got through");
            // its own people's drone is let by
            int mine = a.srv(l -> { DroneEntity d = MonolithF35B.LIUTYI.create(l, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED); d.setPos(X + 20, -30, -50); d.st.pos = new V3(X + 20, -30, -50); d.st.dir = new V3(1, 0, 0); d.st.phase = 1; d.st.speed = 30; d.st.armed = true; d.cruise = 31; d.hold(X + 20, -50); d.ownedBy(l.players().get(0)); l.addFreshEntity(d); return d.getId(); });
            a.waitTicks(120); a.check(a.srv(l -> l.getEntity(mine) != null), "a drone of its owner flies on"); a.gone(mine);
        });
        a.each("the radar tells and helps", () -> {
            a.sweepAll(DroneEntity.class); a.cmd("gamemode survival @a"); a.cmd("tp @a " + (X + 6.5) + " -60 -4.5 180 20"); a.waitTicks(10); int far = a.bandit(X, 0, -178); a.waitTicks(160); a.check(a.srv(l -> l.getEntity(far) != null), "without the radar a drone at 180 m is too far for the tower");
            slot(a, 2); use(a, X + 6, -8); rosa[0] = a.srv(l -> { for (AirPostEntity e : l.getEntitiesOfClass(AirPostEntity.class, new AABB(X - 40, -70, -60, X + 40, 0, 60))) if (e.radar()) return e.getId(); return -1; }); a.check(rosa[0] >= 0, "the radar stands"); a.waitTicks(14); a.shot("rosa_1_alarm");
            int seen = a.srv(l -> post(l, rosa[0]).seen()); int t = until(a, 400, () -> a.srv(l -> l.getEntity(far) == null)); a.say("strangers before the radar " + seen + ", the far drone is down after " + t + " ticks"); a.check(seen == 1, "it sees one stranger: " + seen); a.check(t >= 0, "and with it the tower reaches the drone: after " + t + " ticks");
            a.at(X + 9.5, -58.4, -5, X + 6.5, -59, -8); a.waitTicks(6); a.shot("rosa_2_near"); a.cmd("tp @a " + (X + 6.5) + " -60 -4.5 180 20"); a.waitTicks(8); slot(a, 5); int left = a.srv(l -> post(l, smd[0]).rounds()); crouch(a, rosa[0]); a.check(have(a, "rosa") == 1 && a.srv(l -> l.getEntity(rosa[0]) == null), "crouching packs the radar up");
            a.cmd("tp @a " + (X + .5) + " -60 -4.5 180 20"); a.waitTicks(8); int had = have(a, "round_zur1"); crouch(a, smd[0]); a.check(have(a, "smd") == 1 && have(a, "round_zur1") == had + left / 4, "and the tower with what is left in it: " + (have(a, "round_zur1") - had) + " bundles of " + left + " missiles"); a.cmd("gamemode creative @a"); a.cmd("clear @a");
        });
        a.each("the warheads of the large missiles", () -> {
            int x = X + 1000; a.clean(x); a.sweep(); a.calm(); a.cmd("summon monolith_f35b:s400 " + x + ".5 -58.4 0.5"); a.waitTicks(30); int rig = a.srv(l -> l.getEntitiesOfClass(com.monolith.f35b.entity.RigEntity.class, new AABB(x - 9, -70, -9, x + 9, 0, 9)).get(0).getId());
            a.view(CameraType.FIRST_PERSON); a.at(x + 26, -30, 8, x, -20, -30); int k = 0;
            for (String who : new String[]{"s500", "s400", "s350", "s125", "buk", "tor", "patriot", "thaad", "nasams", "irist"}) {
                double cx = x, cz = -30; int first = a.bandit(cx, -20, cz), second = a.bandit(cx + 9, -18, cz + 3); a.waitTicks(4); long was = a.bandits();
                a.srv(l -> { Entity t = l.getEntity(first); Vec3 p = t.position(); ShellEntity.sam(l, l.getEntity(rig), null, new V3(p.x - 60, p.y - 40, p.z + 30), new V3(60, 40, -30).norm(), t, ShellEntity.SAM4).from(who); return 0; });
                boolean flash = false; for (int i = 0; i < 40 && !flash; i++) { a.waitTicks(1); flash = a.srv(l -> l.getEntity(first) == null); } a.waitTicks(2); a.shot("burst_" + who + "_a"); a.waitTicks(5); a.shot("burst_" + who + "_b"); a.waitTicks(14); a.shot("burst_" + who + "_c"); a.waitTicks(20);
                long now = a.bandits(); double reach = 0; for (ShellEntity.Body b : ShellEntity.BODIES) if (b.part().equals(a.srv(l -> { ShellEntity s = new ShellEntity(MonolithF35B.SHELL, l); return s.from(who).body().part(); }))) reach = b.far();
                a.say(who + ": strangers " + was + " -> " + now + ", splinters reach " + reach + " m"); a.check(flash, who + ": the one it was meant for is down"); if (reach >= 18) a.check(now == 0, who + ": and the one beside it too"); a.gone(first); a.gone(second); a.waitTicks(4); k++;
            }
            a.sweep();
        });
    }

    static void catapult(Autopilot a) {
        final int X = 206000; int[] cat = {-1};
        a.each("the catapult takes five drones and no more", () -> {
            a.clean(X); a.sweep(); a.calm(); a.cmd("tp @a " + (X + .5) + " -60 -12.5 0 20"); a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.waitTicks(10); String[] d = {"geran3", "geran4", "geran5", "filin", "lancet", "geran2"};
            a.cmd("item replace entity @a hotbar.0 with monolith_f35b:catapult"); for (int i = 0; i < d.length; i++) a.cmd("item replace entity @a hotbar." + (i + 1) + " with monolith_f35b:" + d[i]); a.waitTicks(6);
            slot(a, 0); use(a, X, -8); cat[0] = id(a, CatapultEntity.class, X); a.check(cat[0] >= 0, "the catapult stands"); a.at(X + 5, -57.6, -11, X + .5, -59, -7.5); a.waitTicks(8); a.shot("cat_1_empty"); a.cmd("tp @a " + (X + 2.6) + " -60 -9.5 60 10"); a.waitTicks(8);
            for (int i = 0; i < d.length; i++) { slot(a, i + 1); touch(a, cat[0]); a.waitTicks(i == 0 ? 60 : 4); if (i == 0) { a.at(X + 5, -57.6, -11, X + .5, -58.6, -7.5); a.waitTicks(6); a.shot("cat_2_laid"); a.cmd("tp @a " + (X + 2.6) + " -60 -9.5 60 10"); a.waitTicks(8); } }
            String s = a.srv(l -> { CatapultEntity c = (CatapultEntity) l.getEntity(cat[0]); return (c.lying() == null ? "nothing" : c.lying().spec.id()) + " on the rail, " + c.stock() + " waiting"; }); a.say(s); a.check(s.equals("geran3 on the rail, 4 waiting"), "one on the rail and four waiting: " + s); a.check(have(a, "geran2") == 1, "the sixth stays in the hand");
        });
        a.each("a car takes it away", () -> {
            a.cmd("gamemode creative @a"); int car = a.car("kaban", X + 0.5, -15.2); a.waitTicks(30); a.at(X + 9, -56, -12, X, -59, -10); a.waitTicks(6); a.shot("cat_3_backed"); a.cmd("tp @a " + (X + 2.6) + " -60 -9.5 60 10"); a.waitTicks(8); slot(a, 8); touch(a, cat[0]); boolean on = a.srv(l -> ((CatapultEntity) l.getEntity(cat[0])).towed()); a.check(on, "it is hitched to the car");
            double z0 = a.srv(l -> l.getEntity(cat[0]).getZ()); a.sitIn(car); a.hold(o -> o.keyUp); a.waitTicks(70); a.shot("cat_4_towed"); a.hold(o -> o.keyLeft); a.waitTicks(24); a.release(o -> o.keyLeft); a.waitTicks(10); a.shot("cat_5_turns"); a.release(o -> o.keyUp); a.hold(o -> o.keyJump); a.waitTicks(50); a.release(o -> o.keyJump);
            double[] p = a.srv(l -> { Entity c = l.getEntity(cat[0]), t = l.getEntity(car); return new double[]{Math.abs(c.getZ() - z0), c.distanceTo(t), c.getY(), ((CatapultEntity) c).lying() == null ? 99 : ((CatapultEntity) c).lying().distanceTo(c)}; }); a.say(String.format(Locale.ROOT, "towed %.1f m, %.1f m behind the car, at height %.2f, the drone %.1f m from it", p[0], p[1], p[2], p[3]));
            a.check(p[0] > 12 && p[1] < 8 && Math.abs(p[2] + 60) < 0.2, "it runs after the car and stays on the ground"); a.check(p[3] < 3, "and the drone lies on it all the way"); a.hold(o -> o.keyShift); a.waitTicks(30); a.release(o -> o.keyShift); a.waitTicks(10); int[] at = a.srv(l -> { Entity c = l.getEntity(cat[0]); return new int[]{c.getBlockX(), c.getBlockZ()}; });
            a.cmd("tp @a " + (at[0] + 2.6) + " -60 " + (at[1] - .5) + " 60 10"); a.waitTicks(10); touch(a, cat[0]); a.check(!a.srv(l -> ((CatapultEntity) l.getEntity(cat[0])).towed()), "and is let go"); a.gone(car);
        });
        a.each("the new drones start from it one after another and find the house", () -> {
            int x = X + 1000; a.clean(x); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); a.view(CameraType.FIRST_PERSON); a.cmd("forceload add " + (x - 24) + " -330 " + (x + 24) + " 24"); a.waitTicks(20);
            a.cmd("fill " + (x - 9) + " -60 -308 " + (x + 9) + " -52 -290 bricks hollow"); a.waitTicks(10); int full = a.srv(l -> { int n = 0; for (int i = -9; i <= 9; i++) for (int j = -308; j <= -290; j++) for (int y = -60; y <= -52; y++) if (l.getBlockState(new BlockPos(x + i, y, j)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; });
            a.cmd("tp @a " + (x + .5) + " -60 4.5 180 20"); a.waitTicks(10); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:catapult"); a.waitTicks(5); slot(a, 0); use(a, x, 0); int c = id(a, CatapultEntity.class, x); a.cmd("tp @a " + (x + 2.6) + " -60 2.5 120 10"); a.waitTicks(8);
            for (String d : new String[]{"geran3", "geran4", "geran5", "filin"}) { a.cmd("item replace entity @a hotbar.0 with monolith_f35b:" + d); a.waitTicks(6); touch(a, c); a.waitTicks(4); } a.waitTicks(60); int was = full;
            for (String d : new String[]{"geran3", "geran4", "geran5", "filin"}) {
                a.cmd("tp @a " + (x + 9) + " -58 9 160 6"); a.waitTicks(6); int it = a.srv(l -> { var q = ((CatapultEntity) l.getEntity(c)).lying(); return q == null ? -1 : q.getId(); }); a.check(it >= 0 && a.srv(l -> ((DroneEntity) l.getEntity(it)).spec.id()).equals(d), d + " lies on the rail"); if (it < 0) continue;
                a.terminal(); a.pick(d); a.points(30, x, -299); a.waitTicks(4); a.run(m -> TerminalScreen.launch()); a.waitTicks(12); a.shut(); a.at(x + 12, -57, 8, x, -57, -6); a.waitTicks(6); a.shot("cat_6_" + d + "_a"); a.waitTicks(16); a.shot("cat_6_" + d + "_b");
                double[] far = {0, 0}; int t = 0; for (; t < 900; t += 10) { double[] p = a.srv(l -> l.getEntity(it) instanceof DroneEntity q ? new double[]{q.getZ(), q.st.speed, q.getY()} : null); if (p == null) break; far[0] = Math.min(far[0], p[0]); far[1] = Math.max(far[1], p[1]); if (t == 60) { a.run(m -> { }); } a.waitTicks(10); }
                a.waitTicks(20); int now = a.srv(l -> { int n = 0; for (int i = -9; i <= 9; i++) for (int j = -308; j <= -290; j++) for (int y = -60; y <= -52; y++) if (l.getBlockState(new BlockPos(x + i, y, j)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; });
                a.say(String.format(Locale.ROOT, "%s: %d ticks in the air, as far as z %.0f, up to %.0f m/s; bricks %d -> %d", d, t, far[0], far[1], was, now)); a.check(now < was, d + " hits the house: bricks " + was + " -> " + now); was = now; a.waitTicks(60);
            }
            a.at(x + 26, -44, -276, x, -56, -299); a.waitTicks(60); a.shot("cat_7_house"); a.cmd("forceload remove all"); a.sweep();
        });
        a.each("what they look like in flight", () -> {
            int x = X + 2000; a.clean(x); a.sweep(); a.calm(); int i = 0;
            for (String d : new String[]{"geran3", "geran4", "geran5", "filin"}) {
                int it = a.srv(l -> { DroneModel.Spec k = null; for (var q : DroneModel.ALL) if (q.id().equals(d)) k = q; DroneEntity e = ((com.monolith.f35b.item.DroneItem) net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(MonolithF35B.id(d))).make(l); e.setPos(x, -40, 60); e.st.pos = new V3(x, -40, 60); e.st.dir = new V3(0, 0, -1); e.st.phase = 1; e.st.speed = 40; e.st.armed = true; e.cruise = 21; e.auto = DroneEntity.ROUTE; e.program = new int[]{x, -900}; e.ownedBy(l.players().get(0)); l.addFreshEntity(e); return e.getId(); });
                a.waitTicks(20); for (int n = 0; n < 2; n++) { int m_ = n; a.run(m -> { if (m.level.getEntity(it) instanceof DroneEntity e) { m.player.getAbilities().flying = true; m.player.setPos(e.getX() + (m_ == 0 ? 6 : -4), e.getY() + 1.6, e.getZ() - 14); } }); a.follow(it, 3); a.shot("fly_" + d + "_" + n); a.waitTicks(6); }
                a.gone(it); i++;
            }
            a.sweep();
        });
    }

    /** The command case: a plan put together by finger on the map, kept, launched; missiles out of the pocket; and air defence in their way. */
    static void plans(Autopilot a) {
        final int X = 210000; int[] z = {-220, -250, -280, -310, -340};
        java.util.function.IntFunction<Integer> house = i -> a.srv(l -> { int n = 0; for (int q = -4; q <= 4; q++) for (int w = -4; w <= 4; w++) for (int y = -60; y <= -55; y++) if (l.getBlockState(new BlockPos(X + (i % 2 == 0 ? -40 : 40) + q, y, z[i] + w)).is(net.minecraft.world.level.block.Blocks.BRICKS)) n++; return n; });
        a.each("a plan by finger", () -> {
            a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode survival @a"); a.cmd("clear @a"); a.cmd("tp @a " + (X + .5) + " -60 .5 180 0"); a.waitTicks(20); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:command_case"); a.cmd("item replace entity @a hotbar.1 with monolith_f35b:round_x101 2"); a.cmd("item replace entity @a hotbar.2 with monolith_f35b:round_kalibr 1"); a.cmd("item replace entity @a hotbar.3 with monolith_f35b:round_zircon 1"); a.cmd("item replace entity @a hotbar.4 with monolith_f35b:round_kinzhal 1"); a.waitTicks(8);
            slot(a, 0); a.shot("case_0_in_hand"); a.press(o -> o.keyUse); a.waitTicks(40); a.check(a.get(m -> com.monolith.f35b.client.os.OsScreen.watching("case")), "the case opens its program"); a.shot("case_1_empty"); int[] have = a.get(m -> com.monolith.f35b.client.os.AppsCase.told.getIntArray("have").orElse(new int[0])); a.check(java.util.Arrays.equals(have, new int[]{2, 1, 1, 1}), "it counts what is in the pockets: " + java.util.Arrays.toString(have));
            int[] map = a.get(m -> com.monolith.f35b.client.os.Ui.last.get("casemap")); a.key("case:zircon"); a.tapUi(map[0] - 40, map[1] - 30); a.waitTicks(4); a.key("case:kinzhal"); a.tapUi(map[0] + 30, map[1] - 40); a.waitTicks(6); a.shot("case_2_two_points"); int n = a.get(m -> com.monolith.f35b.client.os.AppsCase.POINTS.size()); String kinds = a.get(m -> { StringBuilder b = new StringBuilder(); for (int[] q : com.monolith.f35b.client.os.AppsCase.POINTS) b.append(q[2]); return b.toString(); }); a.check(n == 2 && kinds.equals("23"), "a finger puts the points down, each with its missile: " + n + ", " + kinds);
            a.key("case:keep"); a.waitTicks(16); a.check(a.get(m -> com.monolith.f35b.client.os.AppsCase.told.getListOrEmpty("plans").size()) == 1, "the plan is kept in the case"); a.key("case:remove"); a.waitTicks(4); a.check(a.get(m -> com.monolith.f35b.client.os.AppsCase.POINTS.isEmpty()), "the table is cleared"); a.key("plan:0"); a.waitTicks(6); a.check(a.get(m -> com.monolith.f35b.client.os.AppsCase.POINTS.size()) == 2, "and the kept plan comes back"); a.shot("case_3_kept"); a.key("case:remove");
        });
        a.each("five missiles arrive together", () -> {
            for (int i = 0; i < 5; i++) { a.cmd("tp @a " + X + " -40 " + (z[i] + 40)); a.waitTicks(i == 0 ? 30 : 8); a.cmd("fill " + (X + (i % 2 == 0 ? -44 : 36)) + " -60 " + (z[i] - 4) + " " + (X + (i % 2 == 0 ? -36 : 44)) + " -55 " + (z[i] + 4) + " bricks hollow"); a.waitTicks(4); } a.cmd("gamemode spectator @a"); a.cmd("tp @a " + X + " -12 -170 180 24"); a.waitTicks(30); int[] was = new int[5]; for (int i = 0; i < 5; i++) was[i] = house.apply(i);
            a.cmd("gamemode survival @a"); a.cmd("effect give @a resistance 60 5 true"); a.cmd("tp @a " + (X + .5) + " -60 -170.5 180 0"); a.waitTicks(20); slot(a, 0); int before = a.get(m -> com.monolith.f35b.os.Plans.sent);
            a.press(o -> o.keyUse); a.waitTicks(40); a.run(m -> { com.monolith.f35b.client.os.AppsCase.POINTS.clear(); com.monolith.f35b.client.os.AppsCase.wave = false; int[] k = {0, 1, 2, 3, 0}; for (int i = 0; i < 5; i++) { com.monolith.f35b.client.os.AppsCase.kind = k[i]; com.monolith.f35b.client.os.AppsCase.add(X + (i % 2 == 0 ? -40 : 40), z[i]); } }); a.waitTicks(10); a.shot("case_4_five"); a.key("case:safety"); a.waitTicks(4); a.shot("case_5_safety"); a.key("case:fire"); a.waitTicks(30); a.shot("case_6_counts");
            int left = a.get(m -> com.monolith.f35b.client.os.AppsCase.told.getIntOr("left", -1)); a.check(left > 100 && left < 200, "the count is running: " + left); a.check(have(a, "round_x101") + have(a, "round_zircon") + have(a, "round_kinzhal") + have(a, "round_kalibr") == 0, "the missiles are out of the pockets"); a.shut(); a.cmd("gamemode spectator @a"); a.cmd("tp @a " + X + " -12 -170 180 24");
            int[] hit = {-1, -1, -1, -1, -1}; int got = 0; long t0 = a.srv(l -> l.getGameTime()); for (int t = 0; t < 500 && got < 5; t++) { a.waitTicks(1); long now = a.srv(l -> l.getGameTime()) - t0; if (t % 2 == 0) for (int i = 0; i < 5; i++) if (hit[i] < 0 && house.apply(i) < was[i]) { hit[i] = (int) now; if (++got == 1) a.shot("case_7_hits"); } } a.waitTicks(4); a.shot("case_8_after"); a.waitTicks(60); a.shot("case_9_smoke");
            a.say("houses hit after " + java.util.Arrays.toString(hit) + " ticks, sent " + (a.get(m -> com.monolith.f35b.os.Plans.sent) - before)); a.check(got == 5, "all five houses are hit: " + got); int lo = 9999, hi = 0; for (int h : hit) if (h >= 0) { lo = Math.min(lo, h); hi = Math.max(hi, h); } a.check(hi - lo < 50, "and nearly at one time: within " + (hi - lo) + " ticks");
            a.cmd("gamemode survival @a"); a.cmd("tp @a " + (X + .5) + " -60 -170.5 180 0"); a.waitTicks(20); a.run(m -> { com.monolith.f35b.client.os.Os.send("case.fire", points(new int[]{X, -300, 0})); }); a.waitTicks(10); a.check(a.get(m -> com.monolith.f35b.os.Plans.sent) - before == 5, "with empty pockets nothing more leaves");
        });
        a.each("air defence stands in the way", () -> {
            int x = X + 1000; a.clean(x); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:command_case"); slot(a, 0); a.cmd("tp @a " + x + ".5 -60 -40.5 180 0"); a.waitTicks(20);
            int[] posts = a.srv(l -> { int[] r = new int[2]; for (int i = 0; i < 2; i++) { AirPostEntity e = new AirPostEntity(MonolithF35B.SMD, l); e.place(x + 12.5 - 24 * i, -60, -180.5, 0, null); e.mode(1); e.rounds(48); l.addFreshEntity(e); r[i] = e.getId(); } return r; }); a.cmd("tp @a " + x + ".5 -60 -90.5 180 0"); a.waitTicks(20);
            int[] q = new int[24]; for (int i = 0; i < 8; i++) { q[i * 3] = x - 14 + i * 4; q[i * 3 + 1] = -190 - i % 3 * 6; q[i * 3 + 2] = i % 2; } int before = a.get(m -> com.monolith.f35b.os.Plans.sent); a.run(m -> com.monolith.f35b.client.os.Os.send("case.fire", points(q))); int[] top = {0}; for (int t = 0; t < 420; t++) { a.waitTicks(1); int n = a.srv(l -> l.getEntitiesOfClass(ShellEntity.class, new AABB(x - 400, -80, -600, x + 400, 200, 200), e -> e.kind() == ShellEntity.CRUISE).size()); top[0] = Math.max(top[0], n); if (n >= 4 && t % 8 == 0) a.shot("case_10_defence_" + t); if (t > 260 && n == 0) break; }
            a.waitTicks(30); int spent = a.srv(l -> { int n = 0; for (int i : posts) n += l.getEntity(i) instanceof AirPostEntity e ? 48 - e.rounds() : 0; return n; }), stand = a.srv(l -> { int n = 0; for (int i : posts) if (l.getEntity(i) != null) n++; return n; }); int holes = 0; for (int i = 0; i < 8; i++) { int m_ = i; if (a.srv(l -> l.getBlockState(new BlockPos(q[m_ * 3], -61, q[m_ * 3 + 1])).isAir())) holes++; }
            a.say("eight missiles, " + (a.get(m -> com.monolith.f35b.os.Plans.sent) - before) + " left, at most " + top[0] + " seen at once, the towers fired " + spent + ", " + holes + " craters, towers standing " + stand); a.check(top[0] >= 4, "they fly together: " + top[0] + " at once"); a.check(spent > 0 && holes < 8, "some are met in the air: " + holes + " of eight got through"); a.sweep();
        });
    }
    private static net.minecraft.nbt.CompoundTag points(int[] q) { net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag(); t.putIntArray("p", q); t.putBoolean("w", false); return t; }
}
