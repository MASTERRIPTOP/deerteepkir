package com.monolith.f35b.suit;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * What the paint of a vehicle is good for: eyes notice one that has the colours of the country round it later. Standing still hides best, driving gives half of it away, and whoever fires is seen by everybody for five seconds.
 * Radar does not care, so ships and air defence vehicles do not ask here.
 */
public final class Hide {
    /** The most that paint takes off the distance. */
    public static final double MOST = .5;
    private static final int LOOK = 40, SHOWN = 100;
    private static final class State { long at = -1000; float fits; double speed; Vec3 from; String camo; }
    private static final Map<Entity, State> STATES = new WeakHashMap<>();
    private static final Map<Entity, Long> FIRED = new WeakHashMap<>();

    /** How well this paint goes with the place, 0 to 1. Works on both sides. */
    public static float fits(Level l, Entity v, String camo) { return fits(around(l, v), camo); }
    /** The ready one that hides best here. */
    public static String best(Level l, Entity v) { float[][] g = around(l, v); String b = ""; float most = -1; for (String s : Camo.NAMES) { float f = fits(g, s); if (!s.isEmpty() && f > most) { most = f; b = s; } } return b; }
    public static float fits(float[][] g, String camo) { float[] m = Camo.mean(camo); if (m == null) return 0; float s = 0; for (float[] c : g) s += Camo.like(m, c); return s / g.length * m[3]; }
    /** The colours of the ground on 25 spots about it; for one that flies, the sky. */
    public static float[][] around(Level l, Entity v) {
        int x = v.getBlockX(), z = v.getBlockZ();
        if (v.getY() - l.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) > 9) return l.isBrightOutside() ? new float[][]{{110, 135, 160}} : new float[][]{{34, 40, 50}};                 // from below, against the sky
        float[][] r = new float[25][]; BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 25; i++) {
            int bx = x + (i % 5 - 2) * 5, bz = z + (i / 5 - 2) * 5; if (!l.hasChunk(bx >> 4, bz >> 4)) { bx = x; bz = z; }
            p.set(bx, l.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1, bz); float[] c = Camo.ground(l.getBlockState(p).getMapColor(l, p).col); r[i] = c;
        }
        return r;
    }
    /** What is left of the distance at which this one is noticed by eye: 1 down to one half. Server only. */
    public static double seen(Entity v) {
        Livery y = v.getAttached(Livery.TYPE); if (y == null || y.camo().isEmpty()) return 1;
        long now = v.level().getGameTime(); Long f = FIRED.get(v); if (f != null && now - f < SHOWN) return 1;
        State s = STATES.computeIfAbsent(v, k -> new State());
        if (now - s.at >= LOOK || !y.camo().equals(s.camo)) { s.speed = s.from == null || now - s.at > 200 || now <= s.at ? 0 : s.from.distanceTo(v.position()) / (now - s.at) * 20; s.from = v.position(); s.at = now; s.camo = y.camo(); s.fits = fits(v.level(), v, s.camo); }
        return 1 - MOST * s.fits * (s.speed < .6 ? 1 : s.speed < 5 ? .6 : .3);
    }
    /** It has fired. */
    public static void flash(Entity v) { FIRED.put(v, v.level().getGameTime()); }
    private Hide() { }
}
