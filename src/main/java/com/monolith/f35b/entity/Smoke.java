package com.monolith.f35b.entity;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Smoke screens on the server: nobody sees through them, and a missile that looks for its target with a camera loses it. */
public final class Smoke {
    private record Cloud(Level level, Vec3 at, double r, long until) { }
    private static final List<Cloud> ALL = new ArrayList<>();

    public static void put(Level l, Vec3 at, double r, int ticks) { ALL.add(new Cloud(l, at, r, l.getGameTime() + ticks)); }

    private static void sweep(Level l) { ALL.removeIf(c -> c.level == l && c.until < l.getGameTime()); }

    /** The point lies in smoke. */
    public static boolean covers(Level l, Vec3 p) {
        if (ALL.isEmpty() || l.isClientSide()) return false;
        sweep(l);
        for (Cloud c : ALL) if (c.level == l && c.at.distanceToSqr(p) < c.r * c.r) return true;
        return false;
    }

    /** Smoke hangs somewhere between the two points; within six blocks one still makes out a shape. */
    public static boolean hides(Level l, Vec3 a, Vec3 b) {
        if (ALL.isEmpty() || l.isClientSide() || a.distanceToSqr(b) < 36) return false;
        sweep(l);
        Vec3 d = b.subtract(a);
        for (Cloud c : ALL) {
            if (c.level != l) continue;
            double f = Math.max(0, Math.min(1, c.at.subtract(a).dot(d) / d.lengthSqr()));
            if (a.add(d.scale(f)).distanceToSqr(c.at) < c.r * c.r * 0.7) return true;
        }
        return false;
    }

    public static void clear() { ALL.clear(); }
    private Smoke() { }
}
