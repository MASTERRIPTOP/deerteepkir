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

    static void gunship(Autopilot a) {
        a.each("the guns of the left side", () -> {
            final int X = 190000; a.calm(); a.takeOff("ac130", X, JetKind.of("ac130").cg); a.height(20); a.view(CameraType.FIRST_PERSON);
            for (int w = 0; w < 3; w++) {
                int n = w; a.select(w); a.level(70); V3 p = a.here(); int t = a.tank(p.x - 150, p.z - 90); V3 at = new V3(p.x - 150, -58.6, p.z - 90); int had = a.get(m -> F35BClient.localJet.ammo[n]);
                a.tap(KeyBinds.COAX); a.waitTicks(3); a.check(a.get(m -> JetArmsClient.gunner), "gun " + w + ": from the wheel to the sight of it");
                a.everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; V3 d = at.sub(Gunship.eye(j.st.pos, j.st.q, j.arms()[n])); double l = d.len(); m.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); m.player.setXRot((float) -Math.toDegrees(Math.asin(d.y / l))); });
                a.waitTicks(16); a.shot("gunship_" + w + "_a_sight"); a.hold(o -> o.keyAttack); for (int i = 0; i < 4; i++) { a.waitTicks(20); a.shot("gunship_" + w + "_b_fire_" + i); } a.release(o -> o.keyAttack); a.waitTicks(30);
                String s = a.get(m -> { var j = F35BClient.localJet; return String.format(Locale.ROOT, "at %.0f %.0f %.0f, %.0f from it, bank %.0f, %.0f m/s", j.getX(), j.getY(), j.getZ(), Math.hypot(j.getX() - at.x, j.getZ() - at.z), j.st.q.bankDeg(), j.st.tas); }); int now = a.get(m -> F35BClient.localJet.ammo[n]); String hurt = a.hurt(t); Autopilot.say("gun " + w + ": " + s + "; rounds " + had + " -> " + now + "; " + hurt);
                a.check(now < had, "gun " + w + " fires: " + had + " -> " + now); a.check(!hurt.equals("tank 0.00"), "and hits what it is laid on: " + hurt);
                if (w == 0) { double far = 0, near = 1e9; for (int i = 0; i < 12; i++) { a.waitTicks(20); double d = a.get(m -> Math.hypot(F35BClient.localJet.getX() - at.x, F35BClient.localJet.getZ() - at.z)); far = Math.max(far, d); near = Math.min(near, d); } a.check(near > 60 && far < 420, "the aircraft goes round the place by itself: between " + Math.round(near) + " and " + Math.round(far) + " m from it"); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(4); a.shot("gunship_round"); a.view(CameraType.FIRST_PERSON); }
                a.everyTick(null); a.tap(KeyBinds.COAX); a.waitTicks(3); a.check(!a.get(m -> JetArmsClient.gunner), "and back to the wheel"); a.gone(t);
            }
            a.eject("ac130"); a.sweep();
        });
    }

    static void tilt(Autopilot a) {
        a.each("the V-22", () -> {
            final int x = 194000; a.clean(x); a.sweep(); a.calm(); a.cmd("tp @a " + (x + 14) + " -60 -18 40 2"); a.waitTicks(100); a.cmd("summon monolith_f35b:v22 " + (x + 0.5) + " " + (-60 + JetKind.of("v22").cg) + " 0.5"); a.waitTicks(40); a.shot("v22_a_stands"); a.board("v22"); a.shot("v22_b_cockpit"); a.tap(KeyBinds.ENGINE); a.waitTicks(170); a.view(CameraType.THIRD_PERSON_BACK); a.waitTicks(4); a.shot("v22_c_runs");
            a.hold(KeyBinds.UP); for (int i = 0; i < 70 && a.get(m -> F35BClient.localJet.getY()) < -30; i++) a.waitTicks(5); a.release(KeyBinds.UP); a.waitTicks(50); a.log("hovers"); a.shot("v22_d_hovers"); a.check(a.get(m -> F35BClient.localJet.getY() > -45 && F35BClient.localJet.st.tas < 8), "it rises as a helicopter does");
            double y = a.get(m -> F35BClient.localJet.getY()); long t0 = a.get(m -> (long) a.ticks); double[] r = {-1, -1, 1e9}; a.everyTick(m -> { var j = F35BClient.localJet; if (j == null) return; double t = (a.ticks - t0) / 20.0; r[2] = Math.min(r[2], j.getY()); if (r[0] < 0 && j.st.nozzle < 0.03) r[0] = t; if (r[1] < 0 && j.st.tas > 60) r[1] = t; });
            a.tap(KeyBinds.VTOL); for (int i = 0; i < 16 && (r[0] < 0 || r[1] < 0); i++) { a.waitTicks(20); if (i < 4) a.shot("v22_e_turns_" + i); a.log("over"); } a.check(r[0] > 0 && r[0] < 6 && r[1] > 0 && r[1] < 9, "its propellers come forward after " + r[0] + " s, 60 m/s after " + r[1]); a.check(r[2] > y - 14, "and it does not fall on the way: " + r[2] + " from " + y); a.everyTick(null);
            a.tap(KeyBinds.GEAR); a.fly("v22 flies", 100); a.shot("v22_f_flies"); long t1 = a.get(m -> (long) a.ticks); double[] q = {-1}; a.everyTick(m -> { var j = F35BClient.localJet; double t = (a.ticks - t1) / 20.0; if (j != null && q[0] < 0 && t > 2 && Math.hypot(j.st.vel.x, j.st.vel.z) < 4) q[0] = t; }); a.tap(KeyBinds.VTOL); for (int i = 0; i < 60 && q[0] < 0; i++) { a.waitTicks(10); if (i == 8) a.shot("v22_g_back"); } a.check(q[0] > 0 && q[0] < 22, "and it stands again after " + q[0] + " s"); a.everyTick(null);
            a.waitTicks(40); a.hold(KeyBinds.DOWN); for (int i = 0; i < 90 && !a.get(m -> F35BClient.localJet.st.onGround); i++) a.waitTicks(10); a.release(KeyBinds.DOWN); a.waitTicks(20); a.log("lands"); a.shot("v22_h_lands"); a.check(a.get(m -> F35BClient.localJet.st.onGround && F35BClient.localJet.st.damage < 0.05), "it sits down unharmed"); a.eject("v22"); a.sweep();
        });
    }
}
