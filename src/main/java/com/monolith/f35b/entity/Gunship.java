package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.FlightModel;
import com.monolith.f35b.physics.FlightState;
import com.monolith.f35b.physics.AutoFlight;
import com.monolith.f35b.physics.V3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A battery that looks out of the left side. The aircraft flies round a place with that side turned to it, the gunner looks through the sight beside his gun,
 * and the round goes where he looks. Both sides work the place out in the same way: from the eye of the sight along his head.
 */
public final class Gunship {
    public static final double REACH = 460;
    /** Blocks from the place to the aircraft that goes round it. */
    public static final double RING = 170, RING_LEAST = 90;

    /** The eye of the sight: outside the skin, above the gun that is chosen. */
    public static V3 eye(V3 at, com.monolith.f35b.physics.Quat q, JetArms.Slot s) { V3 f = s.from()[0]; return at.add(q.rot(new V3(f.x - 0.7, f.y + 0.7, f.z))); }
    /** What is in the way of a look, or null: nothing within reach. */
    public static Vec3 spot(Level l, AircraftEntity a, V3 eye, Vec3 look) {
        Vec3 from = new Vec3(eye.x, eye.y, eye.z);
        ShellEntity.Hit h = ShellEntity.trace(l, a, from, from.add(look.scale(REACH)), a);
        return h == null ? null : h.at();
    }
    /** How a round leaves the muzzle so that it comes down there; it takes the way of the aircraft with it, and it falls. */
    public static V3 lay(V3 from, Vec3 at, int kind, V3 drift) {
        double v = ShellEntity.SPEED[kind], t = Math.sqrt(Math.pow(at.x - from.x, 2) + Math.pow(at.y - from.y, 2) + Math.pow(at.z - from.z, 2)) / v; V3 d = new V3(0, -1, 0);
        for (int i = 0; i < 6; i++) {
            double x = at.x - from.x - drift.x * t, y = at.y - from.y - drift.y * t + 0.5 * 9.81 * ShellEntity.DROP[kind] * t * t, z = at.z - from.z - drift.z * t, l = Math.sqrt(x * x + y * y + z * z);
            t = l / v; d = new V3(x / l, y / l, z / l);
        }
        return d;
    }
    /** The guns turn fifty degrees every way from straight out, and never up into their own wing. */
    public static boolean bears(AircraftEntity a, V3 d) { V3 m = a.st.q.inv(d); return m.x < -0.64 && m.y < 0.30; }

    /** The gunner has pulled the trigger. */
    static void fire(AircraftEntity a, ServerLevel sl, Player gunner, int slot, long now) {
        JetArms.Slot s = a.arms()[slot]; V3 at = new V3(a.getX(), a.getY(), a.getZ()), from = a.mount(slot, 0); int k = s.shell();
        Vec3 spot = spot(sl, a, eye(at, a.st.q, s), gunner.getViewVector(1));
        if (spot == null) return;
        V3 d = lay(from, spot, k, a.drift());
        if (!bears(a, d)) return;
        var r = a.getRandom(); double wide = k == ShellEntity.GAU ? 0.0045 : 0.002;
        Strikes.ticket(sl, spot.x, spot.z);
        com.monolith.f35b.net.Din.told = true; ShellEntity.launch(sl, a, from, d.add(new V3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).mul(wide)).norm(), k, a.drift()); com.monolith.f35b.net.Din.told = false;
        a.ammo[slot]--; a.ready[slot] = now + s.pause() - 1;
        boolean big = k == ShellEntity.HE152, small = k == ShellEntity.GAU; SoundEvent e = big ? MonolithF35B.SND_TANK_SHOT : MonolithF35B.SND_BUSHMASTER;
        sl.playSound(null, from.x, from.y, from.z, e, SoundSource.PLAYERS, big ? 7f : 4f, big ? 0.9f : small ? 1.15f : 0.72f);
        V3 m = from.add(d.mul(big ? 1.6 : 1.0));
        for (int i = 0; i < (big ? 9 : small ? 1 : 3); i++) sl.sendParticles(i < (big ? 3 : 1) ? Fx.FLAME : Fx.SMOKE, true, true, m.x, m.y, m.z, 0, d.x + r.nextGaussian() * 0.2, d.y + r.nextGaussian() * 0.2, d.z + r.nextGaussian() * 0.2, big ? 0.35 : 0.2);
    }

    /**
     * Round a place that one still sees on a telephone a real aircraft of this size could not turn: its circle is a kilometre and a half wide. So on the circle
     * the world goes by slower than the wing feels, as much as makes the circle fit; far from it everything is as ever.
     */
    static void calm(AircraftEntity a, FlightState s) {
        AutoFlight f = a.auto; double want = 1;
        if (f.on() && f.tight > 0 && f.mode == AutoFlight.ROUTE && !f.points.isEmpty() && f.leg >= f.points.size() - 1 && !s.onGround) {
            double[] p = f.points.get(f.points.size() - 1); double off = Math.abs(Math.hypot(p[0] - s.pos.x, p[1] - s.pos.z) - f.tight) / f.tight, k = Math.max(0, Math.min(1, (off - 0.35) / 0.8)), v = Math.max(30, s.vel.len());
            double own = v * v * FlightModel.worldScale(v) / (9.81 * Math.tan(Math.toRadians(23))); double in = Math.max(0.08, Math.min(1, f.tight / own)); want = in + (1 - in) * k * k * (3 - 2 * k);
        }
        s.calm += Math.max(-0.02, Math.min(0.02, want - s.calm));
    }
    private Gunship() { }
}
