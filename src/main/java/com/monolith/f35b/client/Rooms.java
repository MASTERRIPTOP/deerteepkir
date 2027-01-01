package com.monolith.f35b.client;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.Solid;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Under a roof that is no block: it does not rain in a hangar, and the lamps in there shine on whoever is in it. */
public final class Rooms {
    private static long asked = -1; private static int cx, cz;
    private static final java.util.List<Matter.Form> NEAR = new java.util.ArrayList<>();
    private static double eye;

    /** The island of the carrier: x0 x1 y0 y1 z0 z1. */
    private static final double[] ISLAND = {11.5, 17.2, 13.0, 25.3, -7, 24.5};

    /** The light of the lamps where somebody is: 0 for out of doors. */
    public static int lamps(Entity e) {
        if (e.level() == null) return 0;
        for (ShipEntity s : ShipEntity.near(e.level())) {
            if (s == e || s.distanceToSqr(e) > 90 * 90) continue;
            V3 p = s.inside(e.position()); double[] h = ShipEntity.HANGAR, i = ISLAND;
            if (p.y > h[2] - 1 && p.y < h[3] && p.x > h[0] && p.x < h[1] && p.z > h[4] && p.z < h[5]) return 13;
            if (p.y > i[2] && p.y < i[3] && p.x > i[0] && p.x < i[1] && p.z > i[4] && p.z < i[5]) return 13;
        }
        return 0;
    }

    /** Is there something of a machine over the eye in this column of the world. */
    public static boolean dry(int x, int z) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return false;
        long t = mc.level.getGameTime();
        if (t != asked) {
            asked = t; NEAR.clear();
            Vec3 c = mc.gameRenderer.getMainCamera().position(); eye = c.y;
            V3 at = new V3(c.x, c.y, c.z);
            for (Heavy h : Solid.all(mc.level)) {
                Matter.Form f = Matter.form(h);
                if (f == null || f.now == null || f.hull.reach < 2) continue;
                Hull.Group g = f.hull.groups.get("body");
                if (g == null) continue;
                V3 p = f.body().in(at);
                if (p.x < g.x0 - 1 || p.x > g.x1() + 1 || p.z < g.z0 - 1 || p.z > g.z1() + 1 || p.y > g.hi || p.y < g.lo - 3) continue;
                double top = g.top(p.x, p.z, 1e9);
                if (top == top && top > p.y + 0.3) NEAR.add(f);                          // only for somebody who has a roof over his own head
            }
        }
        for (Matter.Form f : NEAR) {
            Hull.Pose b = f.body(); V3 p = b.in(new V3(x + 0.5, eye, z + 0.5)); double top = f.hull.groups.get("body").top(p.x, p.z, 1e9);
            if (top == top && top > p.y + 0.3) return true;
        }
        return false;
    }
    /** How far back from the eye there is air, if a wall of a ship stands behind it. */
    public static float back(Minecraft mc, Vec3 from, org.joml.Vector3f ahead, float d) {
        Entity own = mc.player.getVehicle(); Vec3 to = from.subtract(ahead.x * d, ahead.y * d, ahead.z * d); double n = d;
        for (ShipEntity s : ShipEntity.near(mc.level)) {
            if (s == own || s.distanceToSqr(from) > 130 * 130) continue;
            Matter.Hit h = Matter.ray(Matter.form(s), from, to);
            if (h != null && h.t() * d > 0.4) n = Math.min(n, h.t() * d - 0.3);                 // an eye that is in the wall already is left where it is
        }
        return (float) n;
    }
    private Rooms() { }
}
