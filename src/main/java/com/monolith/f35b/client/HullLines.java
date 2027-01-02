package com.monolith.f35b.client;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.Solid;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.IdentityHashMap;
import java.util.Map;

/** What F3+B shows of a machine: its real shape, the one that stops bullets, feet and hands, in slices from the nose to the tail. The square box of the game is a rough reckoning about the middle, nothing is hit by it, and it is left out. */
public final class HullLines {
    private static final int SLICES = 18, COLOUR = 0xFF7CFFB4;
    private static final Map<Hull.Group, V3[][]> LOFT = new IdentityHashMap<>();
    public static boolean on = true;

    private static Matter.Form form(Heavy h) { Matter.Form f = Matter.form(h); return f == null || f.now == null || f.g.length == 0 ? null : f; }
    public static boolean has(Entity e) { return on && e instanceof Heavy h && form(h) != null; }

    public static void draw(float part) {
        var mc = Minecraft.getInstance(); if (!on || mc.level == null || mc.player == null) return; Vec3 eye = mc.gameRenderer.getMainCamera().position(); int left = 40;
        for (Heavy h : Solid.all(mc.level)) {
            Entity e = h.self(); Matter.Form f = form(h);
            if (f == null || e.isRemoved() || e.distanceToSqr(eye) > 200 * 200 || e == mc.player.getVehicle() && mc.options.getCameraType().isFirstPerson()) continue; if (left-- <= 0) return;
            Vec3 d = e.getPosition(part).subtract(e.position());                                      // the picture is between two ticks
            for (int i = 0; i < f.g.length; i++) {
                if (f.gone(i)) continue; V3[][] r = LOFT.computeIfAbsent(f.g[i], HullLines::loft); Hull.Pose p = f.now[i];
                for (int s = 0; s < r.length; s++) { if (r[s] == null) continue; for (int k = 0; k < 4; k++) { line(p, r[s][k], r[s][(k + 1) % 4], d); if (s + 1 < r.length && r[s + 1] != null) line(p, r[s][k], r[s + 1][k], d); } }
            }
        }
    }
    private static void line(Hull.Pose p, V3 a, V3 b, Vec3 d) { V3 x = p.out(a), y = p.out(b); Gizmos.line(new Vec3(x.x + d.x, x.y + d.y, x.z + d.z), new Vec3(y.x + d.x, y.y + d.y, y.z + d.z), COLOUR); }

    /** Where it is widest, highest and lowest, slice by slice. */
    private static V3[][] loft(Hull.Group g) {
        int n = Math.max(1, Math.min(SLICES, g.nz / 2)); V3[][] r = new V3[n + 1][];
        for (int s = 0; s <= n; s++) {
            int k = Math.min(g.nz - 1, s * g.nz / n); double z = g.z0 + (g.z1() - g.z0) * s / n, xl = 1e9, xr = -1e9, yl = 0, yr = 0, lo = 1e9, hi = -1e9, xlo = 0, xhi = 0;
            for (int i = 0; i < g.nx; i++) {
                double[] q = g.span(i, k); if (q == null) continue; double x = g.x0 + (i + .5) * g.c, m = (q[0] + q[1]) / 2;
                if (x < xl) { xl = x; yl = m; } if (x > xr) { xr = x; yr = m; } if (q[0] < lo) { lo = q[0]; xlo = x; } if (q[1] > hi) { hi = q[1]; xhi = x; }
            }
            if (xl <= xr) r[s] = new V3[]{new V3(xl - g.c / 2, yl, z), new V3(xhi, hi, z), new V3(xr + g.c / 2, yr, z), new V3(xlo, lo, z)};
        }
        return r;
    }
    private HullLines() { }
}
