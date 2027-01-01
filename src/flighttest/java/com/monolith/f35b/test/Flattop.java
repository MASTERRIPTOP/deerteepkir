package com.monolith.f35b.test;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.CameraType;

import java.util.Locale;

/** The carrier under her deck: every stair on foot, the lifts with a man and with machines on them, the shields behind the catapults; and what she looks like. */
final class Flattop {
    private Flattop() { }
    private static final int X = 186000;

    private static int ship(Autopilot a, int x) { a.calm(); int s = a.put("admiral", x + .5, -41, 14, Autopilot.NORTH, V3.ZERO); a.cmd("tp @a " + (x + 24) + " -20 40 130 20"); a.waitTicks(70); return s; }
    private static ShipEntity of(net.minecraft.world.level.Level l, int s) { return (ShipEntity) l.getEntity(s); }
    /** A place of the ship in the world. */
    private static V3 out(Autopilot a, int s, double x, double y, double z) { return a.srv(l -> Ship.at(of(l, s).st, new V3(x, y, z))); }
    /** Where he is on his own screen, in the frame of the ship. */
    private static V3 me(Autopilot a, int s) { return a.get(m -> of(m.level, s).inside(m.player.position())); }
    private static V3 it(Autopilot a, int s, int e) { return a.srv(l -> of(l, s).inside(l.getEntity(e).position())); }
    private static String t(V3 p) { return String.format(Locale.ROOT, "%.1f/%.2f/%.1f", p.x, p.y, p.z); }
    private static void stand(Autopilot a, int s, double x, double y, double z) { a.srv(l -> { V3 p = Ship.at(of(l, s).st, new V3(x, y + .1, z)); var q = l.players().get(0); q.stopRiding(); q.teleportTo(p.x, p.y, p.z); return 0; }); a.run(m -> m.player.getAbilities().flying = false); a.waitTicks(12); }
    /** On foot, by his own keys, from place to place; the height is that of the floor he should find there. */
    private static boolean walk(Autopilot a, int s, double[]... way) {
        boolean all = true;
        for (double[] w : way) {
            boolean there = false; V3 p = me(a, s);
            a.hold(o -> o.keyUp);
            for (int i = 0; i < 260 && !there; i++) {
                a.run(m -> { V3 q = of(m.level, s).inside(m.player.position()); V3 d = of(m.level, s).st.q.rot(new V3(w[0] - q.x, 0, w[2] - q.z)); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot(8); });
                a.waitTicks(1); p = me(a, s); there = Math.hypot(p.x - w[0], p.z - w[2]) < .35;
            }
            a.release(o -> o.keyUp);
            if (!there || Math.abs(p.y - w[1]) > 1.0) { a.check(false, "on the way to " + t(new V3(w[0], w[1], w[2])) + " he is at " + t(p)); all = false; break; }
        }
        a.waitTicks(4); return all;
    }
    private static double lift(Autopilot a, int s, int n) { return a.srv(l -> of(l, s).lift[n]); }
    private static void use(Autopilot a, V3 at) { a.look(at.x, at.y, at.z); a.waitTicks(6); a.hold(o -> o.keyUse); a.waitTicks(2); a.release(o -> o.keyUse); a.waitTicks(8); }

    static void run(Autopilot a) {
        a.russian(); a.sea(X);
        a.each("the carrier on foot", () -> {
            int s = ship(a, X); a.cmd("gamemode survival @a"); a.cmd("effect give @a minecraft:resistance infinite 255 true"); a.view(CameraType.FIRST_PERSON); a.run(m -> m.options.hideGui = false);
            stand(a, s, 9.0, 13.2, 13.9); a.shot("ft_01_door");
            boolean in = walk(a, s, new double[]{11.6, 13.2, 13.9}, new double[]{13.9, 13.2, 13.9}); a.check(in, "through the door into the island: " + t(me(a, s))); a.shot("ft_02_lobby");
            boolean down = walk(a, s, new double[]{13.9, 13.2, 12.9}, new double[]{12.35, 13.2, 12.7}, new double[]{12.35, 9.0, 6.6}, new double[]{12.35, 5.0, 1.1}); a.check(down, "down the stairs: " + t(me(a, s))); a.shot("ft_03_stairs");
            boolean hall = walk(a, s, new double[]{11.3, 5.0, .7}, new double[]{9.4, 5.0, .7}, new double[]{6, 5.0, 4}); a.check(hall, "into the hangar: " + t(me(a, s))); a.face(0, 4); a.waitTicks(10); a.shot("ft_04_hangar");
            a.check(a.get(m -> com.monolith.f35b.client.Rooms.lamps(m.player)) == 13, "the lamps of the hangar shine on him");
            a.check(walk(a, s, new double[]{6, 5.0, -8}, new double[]{8.3, 5.0, -10.9}), "to the post of the first lift: " + t(me(a, s)));
            use(a, out(a, s, 9.7, 6.25, -11.0)); double l0 = lift(a, s, 0); a.check(l0 > 0, "a hand on the post and it comes: " + l0); a.waitTicks(60); a.shot("ft_05_lift_comes"); a.waitTicks(125); a.check(lift(a, s, 0) > .999, "it is down: " + lift(a, s, 0)); a.shot("ft_06_lift_down");
            a.check(walk(a, s, new double[]{7.0, 5.0, -14}, new double[]{12, 5.0, -20}), "onto the platform: " + t(me(a, s)));
            a.face(180, 70); a.waitTicks(4); V3 under = out(a, s, 12, 5.0, -21.2); use(a, under); double l1 = lift(a, s, 0); a.check(l1 < .999, "the platform under his feet takes him up: " + l1); a.face(90, 0); a.waitTicks(80); a.shot("ft_07_going_up"); V3 mid = me(a, s); a.check(mid.y > 6 && mid.y < 13, "he rides on it: " + t(mid)); a.waitTicks(110);
            V3 up = me(a, s); a.check(Math.abs(up.y - 13.2) < .4, "and stands on the deck: " + t(up)); a.shot("ft_08_on_deck");
            boolean br = walk(a, s, new double[]{9.5, 13.2, -10}, new double[]{9.3, 13.2, 13.9}, new double[]{10.2, 13.2, 13.9}, new double[]{13.9, 13.2, 13.9}, new double[]{14.0, 13.2, 9}, new double[]{14.0, 13.2, 2.6}, new double[]{16.05, 13.2, 2.4}, new double[]{16.05, 19.4, 10.5}); a.check(br, "up to the bridge of the flag: " + t(me(a, s))); a.face(180, 6); a.waitTicks(6); a.shot("ft_09_bridge");
            boolean top = walk(a, s, new double[]{14.6, 19.4, 10.6}, new double[]{14.6, 19.4, 5.9}, new double[]{15.72, 19.4, 5.8}, new double[]{15.72, 22.6, 1.4}, new double[]{14.3, 22.6, -1.2}); a.check(top, "and to the wheel: " + t(me(a, s))); a.face(180, 6); a.waitTicks(6); a.shot("ft_10_wheel");
            a.check(walk(a, s, new double[]{14.3, 22.6, 1}), "about on the bridge"); a.server(l -> l.players().get(0).startRiding(of(l, s))); a.waitTicks(30); a.shot("ft_11_helm"); a.cmd("ride @p dismount"); a.waitTicks(20); V3 o = me(a, s); a.check(Math.abs(o.y - 22.6) < .5 && o.x > 12 && o.x < 16.8, "who leaves the wheel stands beside it: " + t(o));
            stand(a, s, -14.55, 11.6, -26); a.check(walk(a, s, new double[]{-14.93, 11.6, -22.4}, new double[]{-15.15, 11.6, -18}, new double[]{-15.2, 11.6, -16.6}), "along the catwalk: " + t(me(a, s))); a.shot("ft_12_catwalk");
            a.cmd("gamemode creative @a");
        });
        a.each("machines on the lifts", () -> {
            int s = ship(a, X); a.cmd("gamemode creative @a"); Quat west = Quat.axisAngle(new V3(0, 1, 0), Math.PI / 2); V3 p = out(a, s, 12.5, 13.2 + 1.5, -20);
            int c = a.put("tigr", p.x, p.y, p.z, west, V3.ZERO); stand(a, s, 9, 13.2, -6); a.waitTicks(30); V3 c0 = it(a, s, c); a.server(l -> l.players().get(0).startRiding(l.getEntity(c))); a.waitTicks(30); a.view(CameraType.THIRD_PERSON_BACK);
            a.check(a.get(m -> com.monolith.f35b.entity.Doors.lifted((Heavy) m.player.getVehicle()) != null), "the driver is told of the lift he stands on " + t(c0)); a.shot("ft_20_car_on_lift"); a.tap(KeyBinds.GEAR); a.waitTicks(90); V3 half = it(a, s, c); a.check(half.y < c0.y - 1.5, "the car goes down with it: " + t(half)); a.shot("ft_21_car_half_way"); a.waitTicks(110); V3 low = it(a, s, c); a.check(Math.abs(low.y - (c0.y - 8.2)) < .5, "and is in the hangar: " + t(low)); a.view(CameraType.FIRST_PERSON); a.shot("ft_22_car_seat"); a.view(CameraType.THIRD_PERSON_BACK);
            a.tap(KeyBinds.ENGINE); a.waitTicks(20); a.hold(o -> o.keyUp); a.waitTicks(34); V3 r = it(a, s, c); a.shot("ft_23_car_in_hangar"); a.waitTicks(70); a.release(o -> o.keyUp); V3 wall = it(a, s, c); a.check(r.x < 11 && Math.abs(r.y - low.y) < .6, "it drives off the platform: " + t(r)); a.check(wall.x > -10 && wall.x < 5 && Math.abs(wall.y - low.y) < .7, "and stops at the far wall: " + t(wall)); a.shot("ft_24_car_wall");
            a.cmd("ride @p dismount"); a.waitTicks(20); V3 o = me(a, s); a.check(o.y > 4.5 && o.y < 7, "he gets out in the hangar: " + t(o));
            for (String id : new String[]{"gripen", "ka52"}) {
                double cg = id.equals("ka52") ? com.monolith.f35b.physics.HeliModel.KA52.cg : com.monolith.f35b.entity.JetKind.of(id).cg; V3 q = out(a, s, 12.2, 13.2 + cg + .2, 38); int j = a.put(id, q.x, q.y, q.z, Autopilot.NORTH, V3.ZERO); stand(a, s, 9, 13.2, 20); a.waitTicks(30); V3 j0 = it(a, s, j); a.server(l -> l.players().get(0).startRiding(l.getEntity(j))); a.waitTicks(30); a.view(CameraType.THIRD_PERSON_BACK); a.tap(KeyBinds.GEAR); a.waitTicks(200);
                V3 j1 = it(a, s, j); a.check(Math.abs(j1.y - (j0.y - 8.2)) < .6, id + " is brought down: " + t(j0) + " -> " + t(j1)); a.shot("ft_25_" + id + "_down"); a.tap(KeyBinds.GEAR); a.waitTicks(200); V3 j2 = it(a, s, j); a.check(Math.abs(j2.y - j0.y) < .6, id + " is up again: " + t(j2)); a.cmd("ride @p dismount"); a.waitTicks(10); a.srv(l -> { l.getEntity(j).discard(); return 0; });
            }
            V3 big = out(a, s, 9.5, 13.2 + com.monolith.f35b.entity.JetKind.of("su35").cg + .2, 38); int b = a.put("su35", big.x, big.y, big.z, Autopilot.NORTH, V3.ZERO); stand(a, s, 9, 13.2, 20); a.waitTicks(30); String why = a.srv(l -> of(l, s).callLift(1)); a.check("big".equals(why) || "edge".equals(why), "what does not fit stays up: " + why + " " + t(it(a, s, b))); a.srv(l -> { l.getEntity(b).discard(); return 0; });
            V3 side = out(a, s, 5.5, 14.8, -20); int e = a.put("tigr", side.x, side.y, side.z, west, V3.ZERO); a.waitTicks(40); String w2 = a.srv(l -> { of(l, s).low[0] = false; of(l, s).lift[0] = 0; return of(l, s).callLift(0); }); a.check("edge".equals(w2), "nor does it go with a car half on it: " + w2); a.srv(l -> { l.getEntity(e).discard(); l.getEntity(c).discard(); return 0; });
        });
        a.each("the shields", () -> {
            int s = ship(a, X); double cg = com.monolith.f35b.entity.JetKind.of("gripen").cg; V3 q = out(a, s, 5, 13.2 + cg + .2, 4); int j = a.put("gripen", q.x, q.y, q.z, Autopilot.NORTH, V3.ZERO); stand(a, s, 9, 13.2, 10); a.waitTicks(20); a.server(l -> l.players().get(0).startRiding(l.getEntity(j))); a.waitTicks(40);
            a.tap(KeyBinds.ENGINE); a.waitTicks(200); a.view(CameraType.THIRD_PERSON_BACK); float up = a.get(m -> of(m.level, s).shield[1]), other = a.get(m -> of(m.level, s).shield[0]); a.check(up > .95f && other == 0, "the shield is up behind him and the other lies: " + up + " " + other); a.face(160, 12); a.waitTicks(10); a.shot("ft_30_shield"); a.cmd("ride @p dismount");
        });
    }

    /** From the eyes of a man who stands there: ship frame, then what he looks at. */
    private static final double[][] EYES = {
            {-4, 14.9, -20, 13, 18, 10}, {9, 14.9, 4, 12.5, 16.5, 14}, {3.5, 14.9, 47, 14, 15, 70}, {0, 17.5, -76, 2, 13, 0}, {46, 11, 32, 8, 11, 8}, {-46, 8, 20, -10, 9, 30}, {28, 9, 118, 0, 8, 78}, {34, 12, -112, 0, 9, -60},
            {-5.5, 6.7, 53, 1.5, 7.4, -20}, {3, 6.7, -4, 14, 7.6, -24}, {1, 6.7, 30, -9.5, 5.6, 46}, {8.8, 6.6, 4, 11, 6.2, .7}, {13.6, 14.85, 14.3, 13, 14.3, 0}, {14.3, 14.85, .3, 14.2, 14.5, -10}, {14.2, 14.85, 16, 14.6, 14.4, 24}, {13.8, 21.0, 10.5, 14.4, 20.4, -6}, {13.1, 24.15, 6, 14.3, 23.5, -6}, {14.3, 24.1, -2.4, 13.6, 20, -40}};
    static void look(Autopilot a) {
        a.russian(); a.sea(X);
        a.each("the carrier looked at", () -> {
            int s = ship(a, X); a.srv(l -> of(l, s).callLift(0)); a.cmd("gamemode spectator @a"); a.run(m -> m.options.hideGui = true); a.waitTicks(200);
            String[] when = {"day", "night", "rain"};
            for (int k = 0; k < 3; k++) {
                if (k == 1) a.cmd("time set 18000"); if (k == 2) { a.cmd("time set 5000"); a.cmd("weather rain"); } a.waitTicks(k == 2 ? 160 : 40);
                for (int i = 0; i < EYES.length; i++) {
                    if (k == 1 && i % 2 == 1 && i < 8 || k == 2 && i != 0 && i != 8 && i != 9 && i != 12 && i != 16) continue;
                    double[] e = EYES[i]; V3 p = out(a, s, e[0], e[1], e[2]), q = out(a, s, e[3], e[4], e[5]); double eye = 1.62; a.cmd(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f", p.x, p.y - eye, p.z)); a.waitTicks(6); a.look(q.x, q.y, q.z); a.waitTicks(i < 8 ? 16 : 10); a.shot(String.format(Locale.ROOT, "fl_%s_%02d", when[k], i));
                }
                int fps = a.get(m -> m.getFps()); a.say("fps " + when[k] + " " + fps);
            }
            a.cmd("weather clear"); a.cmd("gamemode creative @a"); a.run(m -> m.options.hideGui = false);
        });
    }
}
