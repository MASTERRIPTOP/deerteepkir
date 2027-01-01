package com.monolith.f35b.client.light;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Glass;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.show.Smoke;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Which machines have their lamps on, and where these look: whatever drives at night with somebody in it, an aircraft that is about to land, a helicopter near the ground. */
final class Lamps {
    private Lamps() { }
    private record One(Entity e, double far) { }

    static void tick(Minecraft mc) {
        if (mc.player == null) return; int step = Shine.step(); double reach = step == 1 ? 40 : 110; List<One> l = new ArrayList<>(); Entity ride = mc.player.getRootVehicle();
        for (Entity e : mc.level.entitiesForRendering()) if (on(e)) { double d = e == ride ? 0 : Math.max(0.1, e.distanceTo(mc.player)); if (d < reach) l.add(new One(e, d)); }
        l.sort(Comparator.comparingDouble(One::far)); int n = 0; for (One o : l) { if (n >= (step == 1 ? 2 : 6)) break; if (light(mc, o.e)) n++; }
    }
    private static boolean on(Entity e) {
        if (e.isRemoved()) return false;
        if (e instanceof PickupEntity p) return p.vis[PickupEntity.LIGHTS] > 0.5f && (Glass.dark(p) & 3) != 3;
        if (e instanceof TankEntity t) return t.vis[TankEntity.ENGINE] > 0.5f && t.isVehicle() && !(t instanceof com.monolith.f35b.entity.PrigovorEntity z && z.cloak > 0.05);
        if (e instanceof TruckEntity || e instanceof RigEntity) return e.isVehicle() && e.getControllingPassenger() != null;
        if (e instanceof AircraftEntity a) return a.vis[AircraftEntity.GEAR] > 0.6f && a.vis[AircraftEntity.N1] > 0.1f && Smoke.lamps(a) != Smoke.NEVER;
        if (e instanceof HeliEntity h) return h.vis[HeliEntity.ROTOR] > 0.4f && Smoke.lamps(h) != Smoke.NEVER && h.getY() - h.level().getHeight(Heightmap.Types.MOTION_BLOCKING, h.getBlockX(), h.getBlockZ()) < 45; return false;
    }
    /** False: by day nobody sees it. */
    private static boolean light(Minecraft mc, Entity e) {
        BlockPos p = BlockPos.containing(e.getX(), e.getY() + 1.2, e.getZ()); if (Math.max(mc.level.getBrightness(LightLayer.BLOCK, p) - 3, mc.level.getBrightness(LightLayer.SKY, p) - Shine.dim(mc.level)) > 11) return false;
        V3 at, way; float range, wide, high, strong = 1.15f, gap = 0;
        if (e instanceof HeliEntity h) { Quat q = h.st.q; at = new V3(h.getX(), h.getY(), h.getZ()).add(q.rot(new V3(0, 0.3, -3.2))); way = q.rot(new V3(0, -0.52, -1)); range = 58; wide = 15; high = 15; }
        else {
            Matter.Form f = Matter.form((Heavy) e); if (f == null || f.now == null) return false; Hull.Group g = f.g[0]; boolean air = e instanceof AircraftEntity; double y = air ? g.lo + 0.3 * (g.hi - g.lo) : g.lo + Math.min(1.5, 0.42 * (g.hi - g.lo)), z = air ? g.z0 * 0.62 : g.z0 - 0.12;
            at = f.now[0].out(new V3(0, y, z)); way = f.now[0].out(new V3(0, y - (air ? 0.16 : 0.085), z - 1)).sub(at); range = air ? 72 : 40; wide = air ? 15 : 30; high = air ? 10 : 13; if (!air) gap = (float) Math.min(1.5, (g.x1() - g.x0) / 2 * 0.72);
        }
        Shine.lamp(e.getUUID(), range, wide, high, 1f, 0.94f, 0.80f, strong, at.x, at.y, at.z, way.x, way.y, way.z); Shine.pair(e.getUUID(), gap); return true;
    }
}
