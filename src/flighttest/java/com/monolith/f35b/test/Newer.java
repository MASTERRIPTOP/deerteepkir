package com.monolith.f35b.test;

import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.client.JetArmsClient;
import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.entity.Gunship;
import com.monolith.f35b.entity.JetKind;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.CameraType;

import java.util.Locale;

/** Two machines of 9.17 that fly like nothing before them: the gunship, whose guns look out of the left side, and the one that turns its propellers up. */
final class Newer {
    private Newer() { }

    /** Pressed by a finger, not by a click alone: what asks whether a key is down sees it too. */
    private static void key(Autopilot a, net.minecraft.client.KeyMapping k) { a.hold(k); a.waitTicks(3); a.release(k); a.waitTicks(3); }

    static void gunship(Autopilot a) {
        a.each("the guns of the left side", () -> {
            final int X = 190000; a.calm(); a.takeOff("ac130", X, JetKind.of("ac130").cg); a.height(20); a.view(CameraType.FIRST_PERSON);
            for (int w = 0; w < 3; w++) {
                int n = w; a.select(w); a.level(70); V3 p = a.here(); int t = a.tank(p.x - 150, p.z - 90); V3 at = new V3(p.x - 150, -58.6, p.z - 90); int had = a.get(m -> F35BClient.localJet.ammo[n]);
                key(a, KeyBinds.COAX); a.check(a.get(m -> JetArmsClient.gunner), "gun " + w + ": from the wheel to the sight of it");
                a.everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; V3 d = at.sub(Gunship.eye(j.st.pos, j.st.q, j.arms()[n])); double l = d.len(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y / l))); });
                a.waitTicks(16); a.shot("gunship_" + w + "_a_sight"); a.hold(o -> o.keyAttack); for (int i = 0; i < 4; i++) { a.waitTicks(20); a.shot("gunship_" + w + "_b_fire_" + i); } a.release(o -> o.keyAttack); a.waitTicks(30);
                String s = a.get(m -> { var j = F35BClient.localJet; return String.format(Locale.ROOT, "at %.0f %.0f %.0f, %.0f from it, bank %.0f, %.0f m/s", j.getX(), j.getY(), j.getZ(), Math.hypot(j.getX() - at.x, j.getZ() - at.z), j.st.q.bankDeg(), j.st.tas); }); int now = a.get(m -> F35BClient.localJet.ammo[n]); String hurt = a.hurt(t); Autopilot.say("gun " + w + ": " + s + "; rounds " + had + " -> " + now + "; " + hurt);
                a.check(now < had, "gun " + w + " fires: " + had + " -> " + now); a.check(!hurt.equals("tank 0.00"), "and hits what it is laid on: " + hurt);
                if (w == 0) { double far = 0, near = 1e9; for (int i = 0; i < 12; i++) { a.waitTicks(20); double d = a.get(m -> Math.hypot(F35BClient.localJet.getX() - at.x, F35BClient.localJet.getZ() - at.z)); far = Math.max(far, d); near = Math.min(near, d); } a.check(near > 60 && far < 420, "the aircraft goes round the place by itself: between " + Math.round(near) + " and " + Math.round(far) + " m from it"); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(4); a.shot("gunship_round"); a.view(CameraType.FIRST_PERSON); }
                a.everyTick(null); key(a, KeyBinds.COAX); a.check(!a.get(m -> JetArmsClient.gunner), "and back to the wheel"); a.gone(t);
            }
            a.eject("ac130"); a.sweep();
        });
    }

    static void tilt(Autopilot a) {
        a.each("the V-22", () -> {
            final int x = 194000; a.clean(x); a.sweep(); a.calm(); a.cmd("tp @a " + (x + 14) + " -60 -18 40 2"); a.waitTicks(100); a.cmd("summon monolith_f35b:v22 " + (x + 0.5) + " " + (-60 + JetKind.of("v22").cg) + " 0.5"); a.waitTicks(40); a.shot("v22_a_stands"); a.cmd("tp @a " + (x + 5) + " -60 -8 40 2"); a.waitTicks(6); a.board("v22"); a.shot("v22_b_cockpit"); a.tap(KeyBinds.ENGINE); a.waitTicks(170); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(4); a.shot("v22_c_runs");
            a.hold(KeyBinds.UP); for (int i = 0; i < 70 && a.get(m -> F35BClient.localJet.getY()) < -30; i++) a.waitTicks(5); a.release(KeyBinds.UP); a.waitTicks(50); a.log("hovers"); a.shot("v22_d_hovers"); a.check(a.get(m -> F35BClient.localJet.getY() > -45 && F35BClient.localJet.st.tas < 8), "it rises as a helicopter does");
            double y = a.get(m -> F35BClient.localJet.getY()); long t0 = a.get(m -> (long) a.ticks); double[] r = {-1, -1, 1e9}; a.everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; double t = (a.ticks - t0) / 20.0; r[2] = Math.min(r[2], j.getY()); if (r[0] < 0 && j.st.nozzle < 0.03) r[0] = t; if (r[1] < 0 && j.st.tas > 60) r[1] = t; });
            a.tap(KeyBinds.VTOL); for (int i = 0; i < 16 && (r[0] < 0 || r[1] < 0); i++) { a.waitTicks(20); if (i < 4) a.shot("v22_e_turns_" + i); a.log("over"); } a.check(r[0] > 0 && r[0] < 6 && r[1] > 0 && r[1] < 9, "its propellers come forward after " + r[0] + " s, 60 m/s after " + r[1]); a.check(r[2] > y - 14, "and it does not fall on the way: " + r[2] + " from " + y); a.everyTick(null);
            a.tap(KeyBinds.GEAR); a.fly("v22 flies", 100); a.shot("v22_f_flies"); long t1 = a.get(m -> (long) a.ticks); double[] q = {-1}; a.everyTick(m -> { var j = F35BClient.localJet; double t = (a.ticks - t1) / 20.0; if (j != null && q[0] < 0 && t > 2 && Math.hypot(j.st.vel.x, j.st.vel.z) < 4) q[0] = t; }); a.tap(KeyBinds.VTOL); for (int i = 0; i < 60 && q[0] < 0; i++) { a.waitTicks(10); if (i == 8) a.shot("v22_g_back"); } a.check(q[0] > 0 && q[0] < 22, "and it stands again after " + q[0] + " s"); a.everyTick(null);
            a.waitTicks(40); a.hold(KeyBinds.DOWN); for (int i = 0; i < 90 && !a.get(m -> F35BClient.localJet.st.onGround); i++) a.waitTicks(10); a.release(KeyBinds.DOWN); a.waitTicks(20); a.log("lands"); a.shot("v22_h_lands"); a.check(a.get(m -> F35BClient.localJet.st.onGround && F35BClient.localJet.st.damage < 0.05), "it sits down unharmed"); a.eject("v22"); a.sweep();
        });
    }

    /** Lamps and flashes on the land, at night: a car before a wall, a tank, an aircraft, a helicopter, a shot and a blast; and by day none of it. */
    static void shine(Autopilot a) {
        final int X = 146000; var S = new Object() { void see(String n, double x, double y, double z, double tx, double ty, double tz) { a.at(x, y, z, tx, ty, tz); a.waitTicks(6); a.shot(n); } int faces() { return a.get(m -> com.monolith.f35b.client.light.Shine.faces); } };
        a.each("a car at night", () -> {
            a.clean(X); a.sweep(); a.calm(); a.cmd("time set midnight"); a.run(m -> m.options.hideGui = true); a.cmd("fill " + (X - 9) + " -60 -27 " + (X + 9) + " -54 -27 minecraft:stone_bricks"); a.cmd("fill " + (X + 4) + " -60 -14 " + (X + 4) + " -57 -14 minecraft:oak_log"); a.cmd("fill " + (X - 5) + " -60 -17 " + (X - 3) + " -60 -15 minecraft:birch_planks"); a.cmd("setblock " + (X - 4) + " -59 -16 minecraft:hay_block"); for (int i = -8; i < 9; i += 2) a.cmd("setblock " + (X + i) + " -60 -10 minecraft:short_grass");
            int c = a.car("vega", X + 0.5, 0); a.waitTicks(20); a.cmd("summon cow " + (X + 1.5) + " -60 -12 {NoAI:1b,Rotation:[90f,0f]}"); S.see("shine_a_car_dark", X + 9, -55, 7, X, -59, -12); a.srv(l -> { ((com.monolith.f35b.entity.PickupEntity) l.getEntity(c)).vis[com.monolith.f35b.entity.PickupEntity.LIGHTS] = 1; return 0; }); a.waitTicks(20);
            a.check(a.get(m -> ((com.monolith.f35b.entity.PickupEntity) m.level.getEntity(c)).vis[com.monolith.f35b.entity.PickupEntity.LIGHTS]) > 0.5f && a.get(m -> com.monolith.f35b.client.light.Shine.lamps()) == 1, "its lamps are on: " + a.get(m -> com.monolith.f35b.client.light.Shine.lamps()));
            S.see("shine_a_car_behind", X + 7, -56, 9, X, -59, -14); Autopilot.say("faces " + S.faces() + ", " + Math.round((double) a.<Double>get(m -> com.monolith.f35b.client.light.Shine.cost)) + " us"); a.check(S.faces() > 120, "the ground and the wall are lit: " + S.faces()); S.see("shine_a_car_side", X + 22, -52, -9, X, -59, -12); S.see("shine_a_car_above", X + 1, -38, -8, X, -60, -13); S.see("shine_a_car_front", X - 3, -58.4, -24, X, -59, -2);
            int lit = a.get(m -> com.monolith.f35b.client.light.Shine.bright(X + 1.5, -59.3, -12)), off = a.get(m -> com.monolith.f35b.client.light.Shine.bright(X + 1.5, -59.3, 8)); a.check(lit > 5 && off == 0, "whoever stands in the beam is lit, and behind the car nobody: " + lit + " and " + off);
            a.run(m -> com.monolith.f35b.client.os.Os.set.shine = 1); a.waitTicks(30); S.see("shine_b_car_phone", X + 7, -56, 9, X, -59, -14); Autopilot.say("on a telephone: faces " + S.faces() + ", " + Math.round((double) a.<Double>get(m -> com.monolith.f35b.client.light.Shine.cost)) + " us"); a.run(m -> com.monolith.f35b.client.os.Os.set.shine = 0); a.waitTicks(30); S.see("shine_b_car_off", X + 7, -56, 9, X, -59, -14); a.check(S.faces() == 0, "switched off there is none: " + S.faces()); a.run(m -> com.monolith.f35b.client.os.Os.set.shine = 2);
            a.sitIn(c); a.view(CameraType.FIRST_PERSON); a.waitTicks(20); a.shot("shine_c_from_the_seat"); a.view(CameraType.THIRD_PERSON_BACK); a.hold(o -> o.keyUp); a.waitTicks(14); a.shot("shine_c_drives"); a.release(o -> o.keyUp); a.hold(o -> o.keyJump); a.waitTicks(30); a.release(o -> o.keyJump); a.hold(o -> o.keyShift); a.waitTicks(20); a.release(o -> o.keyShift); a.cmd("time set noon"); a.waitTicks(30); a.check(S.faces() == 0, "by day nobody sees it: " + S.faces()); a.cmd("time set midnight"); a.sweep();
        });
        a.each("a tank, an aircraft, a helicopter", () -> {
            a.clean(X + 1000); a.calm(); a.cmd("time set midnight"); a.run(m -> m.options.hideGui = true); int x = X + 1000, t = a.tank("t90m", x + 0.5, 0); a.waitTicks(20); String cow = "summon cow " + (x + 2.5) + " -60 -14 {NoAI:1b,PersistenceRequired:1b}"; a.cmd(cow);
            a.srv(l -> { var v = net.minecraft.world.entity.EntityType.VILLAGER.create(l, net.minecraft.world.entity.EntitySpawnReason.COMMAND); v.setPos(x, -58, 0); l.addFreshEntity(v); v.startRiding(l.getEntity(t), true, true); return 0; }); a.everyBeat(s -> { var l = s.overworld(); if (l.getEntity(t) instanceof com.monolith.f35b.entity.TankEntity k) { k.st.engine = 1; k.st.rpm = 0.5; k.tell(); } }); a.waitTicks(30); S.see("shine_d_tank", x + 10, -55, 10, x, -59, -12); Autopilot.say("a tank: lamps " + a.get(m -> com.monolith.f35b.client.light.Shine.lamps()) + ", faces " + S.faces());
            a.srv(l -> { com.monolith.f35b.entity.ShellEntity.fire((com.monolith.f35b.entity.TankEntity) l.getEntity(t), com.monolith.f35b.entity.ShellEntity.AP); return 0; }); a.everyBeat(null); a.sweep(); a.waitTicks(20);
            int j = a.put("f16", x + 0.5, -60 + JetKind.of("f16").cg, 0, Autopilot.NORTH, V3.ZERO); a.waitTicks(20); a.everyBeat(s -> { var l = s.overworld(); if (l.getEntity(j) instanceof com.monolith.f35b.entity.AircraftEntity k) { k.st.n1 = 0.4; k.st.gear = 1; k.tell(); } }); a.waitTicks(30); S.see("shine_e_aircraft", x + 14, -53, 16, x, -60, -22); a.check(a.get(m -> com.monolith.f35b.client.light.Shine.lamps()) == 1 && S.faces() > 60, "an aircraft on its wheels lights the strip: " + S.faces()); a.everyBeat(null); a.sweep();
        });
        a.each("a shot and a blast", () -> {
            int x = X + 2000; a.clean(x); a.calm(); a.cmd("time set midnight"); a.run(m -> m.options.hideGui = true); a.cmd("fill " + (x - 10) + " -60 -34 " + (x + 10) + " -52 -34 minecraft:bricks"); for (int i = -8; i < 9; i += 4) { a.cmd("fill " + (x + i) + " -60 -14 " + (x + i) + " -57 -14 minecraft:quartz_pillar"); a.cmd("summon cow " + (x + i + 1.5) + " -60 -18 {NoAI:1b}"); } S.see("shine_f_dark", x + 0.5, -56, 6, x, -58, -24);
            for (int kind : new int[]{0, 2, 1, 3, 11}) { int most = 0; a.srv(l -> { for (var p : l.players()) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Blast(x + .5, -59.5, -24, kind)); return 0; }); int[] top = {0}; a.everyTick(m -> top[0] = Math.max(top[0], com.monolith.f35b.client.light.Shine.faces)); for (int i = 0; i < 3; i++) { a.waitTicks(1); most = Math.max(most, S.faces()); a.run(m -> net.minecraft.client.Screenshot.grab(m.gameDirectory, "shine_g_blast_" + kind + ".png", m.getMainRenderTarget(), 1, q -> { })); } a.waitTicks(4); a.everyTick(null); most = Math.max(most, top[0]); int fps = a.get(m -> m.getFps()); if (most == 0 && fps < 9) Autopilot.say("a blast of kind " + kind + " was over between two pictures, " + fps + " a second"); else a.check(most > 100, "a blast of kind " + kind + " lights the land: " + most); a.waitTicks(60); }
            a.noise(com.monolith.f35b.MonolithF35B.SND_RIFLE, x + 0.5, -58.4, -12, 1, 1); a.waitTicks(1); a.shot("shine_h_rifle"); a.waitTicks(20); a.noise(com.monolith.f35b.MonolithF35B.SND_LAUNCH, x + 0.5, -58, -20, 1, 1); a.waitTicks(3); a.shot("shine_h_launch"); a.waitTicks(60); a.check(S.faces() == 0, "and it is dark again: " + S.faces()); a.run(m -> m.options.hideGui = false); a.cmd("time set noon"); a.sweep();
        });
        a.each("under the armour", () -> {
            int x = X + 3000; a.clean(x); a.calm(); a.cmd("time set 3500"); a.run(m -> m.options.hideGui = true); a.cmd("fill " + (x - 9) + " -60 -27 " + (x + 9) + " -54 -27 minecraft:stone_bricks"); a.cmd("fill " + (x + 5) + " -60 -14 " + (x + 6) + " -57 -13 minecraft:red_concrete"); int t = a.tank("t90m", x + 0.5, 0); a.waitTicks(20);
            a.srv(l -> { l.players().get(0).startRiding(l.getEntity(t), true, true); return 0; }); a.waitTicks(24); a.view(CameraType.FIRST_PERSON); a.run(m -> com.monolith.f35b.client.os.Os.set.under = true); a.waitTicks(16); a.check(a.get(m -> com.monolith.f35b.client.cabin.Under.inside), "the hatch is shut"); a.shot("shine_i_day_driver");
            a.run(m -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.monolith.f35b.net.ModNetwork.CrewSeat(t, 2))); a.waitTicks(14); a.shot("shine_i_day_chief"); a.run(m -> m.player.turn(0, 260)); a.waitTicks(4); a.shot("shine_i_day_chief_down"); a.cmd("time set midnight"); a.waitTicks(30); a.shot("shine_i_night_chief_down"); a.run(m -> m.player.turn(0, -260)); a.waitTicks(4); a.shot("shine_i_night_chief");
            a.run(m -> com.monolith.f35b.client.os.Os.set.under = false); a.waitTicks(8); a.shot("shine_i_night_out"); a.cmd("time set 3500");
        });
    }
}
