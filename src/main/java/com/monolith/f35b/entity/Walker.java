package com.monolith.f35b.entity;

import com.monolith.f35b.physics.V3;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.sounds.SoundSource;

/** Four legs that find their own footing: two at a time, crosswise, each to where the hull will be. Runs on every client by itself. */
public final class Walker {
    /** Hips and resting feet in the frame of the mesh: metres above ground, relative to the middle. */
    public static final V3[] HIP = {new V3(-1.58, 3.1, -1.55), new V3(1.58, 3.1, -1.55), new V3(-1.58, 3.1, 1.45), new V3(1.58, 3.1, 1.45)};
    public static final V3[] REST = {new V3(-3.25, 0, -2.95), new V3(3.25, 0, -2.95), new V3(-3.25, 0, 2.80), new V3(3.25, 0, 2.80)};
    public static final double L1 = 2.15, L2 = 3.25;

    private final V3[] foot = new V3[4], old = new V3[4], from = new V3[4], rest = new V3[4];
    private final double[] t = {1, 1, 1, 1};
    private int turn;

    public V3 foot(int i, double pt) { return foot[i] == null ? null : old[i].add(foot[i].sub(old[i]).mul(pt)); }

    public void tick(TankEntity e) {
        boolean air = false;
        for (int i = 0; i < 4; i++) {
            V3 r = e.st.pos.add(e.st.q.rot(new V3(REST[i].x, -e.spec().cg, REST[i].z)));
            double y = e.surface(r.x, r.z);
            if (Math.abs(y - r.y) > 2.6) { y = r.y; air = true; }
            r = new V3(r.x, y, r.z);
            V3 v = rest[i] == null ? V3.ZERO : r.sub(rest[i]);
            rest[i] = r;
            if (foot[i] == null || foot[i].sub(r).len() > 6 || v.len() > 3) { foot[i] = old[i] = from[i] = r; t[i] = 1; continue; }
            old[i] = foot[i];
            double speed = Math.hypot(v.x, v.z);
            int ticks = (int) Math.max(4, Math.min(9, 9 - speed * 9));
            V3 goal = new V3(r.x + v.x * ticks * 0.62, r.y, r.z + v.z * ticks * 0.62);
            if (t[i] >= 1) {
                double off = Math.hypot(foot[i].x - r.x, foot[i].z - r.z), far = speed > 0.02 ? 0.55 + speed * 1.6 : 0.30;
                int pair = i == 0 || i == 3 ? 0 : 1;
                boolean busy = pair == 0 ? t[1] < 1 || t[2] < 1 : t[0] < 1 || t[3] < 1;
                if (off > far && !busy && (turn == pair || off > far * 1.7)) { from[i] = foot[i]; t[i] = 0; turn = 1 - pair; }
                else { foot[i] = new V3(foot[i].x, Math.max(foot[i].y, e.surface(foot[i].x, foot[i].z)), foot[i].z); continue; }
            }
            t[i] = Math.min(1, t[i] + 1.0 / ticks);
            double k = t[i] * t[i] * (3 - 2 * t[i]), lift = Math.sin(Math.PI * t[i]) * (0.75 + Math.abs(goal.y - from[i].y) * 0.6);
            double gy = air ? goal.y : e.surface(goal.x, goal.z);
            if (Math.abs(gy - goal.y) > 1.6) gy = goal.y;
            foot[i] = new V3(from[i].x + (goal.x - from[i].x) * k, from[i].y + (gy - from[i].y) * k + lift, from[i].z + (goal.z - from[i].z) * k);
            if (t[i] >= 1) land(e, foot[i]);
        }
    }

    private static void land(TankEntity e, V3 p) {
        var l = e.level();
        l.playLocalSound(p.x, p.y, p.z, com.monolith.f35b.MonolithF35B.SND_TOUCH_HARD, SoundSource.NEUTRAL, 1.6f, 0.45f + l.getRandom().nextFloat() * 0.08f, false);
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            l.addParticle(ParticleTypes.POOF, p.x + Math.cos(a) * 0.45, p.y + 0.08, p.z + Math.sin(a) * 0.45, Math.cos(a) * 0.07, 0.02, Math.sin(a) * 0.07);
        }
    }

    /** Knee between a hip and an ankle: always bent upwards and outwards. */
    public static V3 knee(V3 h, V3 f) {
        V3 v = f.sub(h);
        double len = Math.max(0.4, Math.min(v.len(), L1 + L2 - 0.02)), a = Math.acos(Math.max(-1, Math.min(1, (L1 * L1 + len * len - L2 * L2) / (2 * L1 * len))));
        V3 d = v.norm(), n = d.cross(new V3(0, 1, 0).cross(d));
        n = n.len() < 1e-4 ? new V3(1, 0, 0) : n.norm();
        return h.add(d.mul(L1 * Math.cos(a))).add(n.mul(L1 * Math.sin(a)));
    }
}
