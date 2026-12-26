package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A point fixed to something that moves: on the hull of a machine, on the turret of a tank, on a man's back.
 * The same arithmetic on both sides, now and between two ticks, so that what is stuck there never lags behind.
 * A machine that has a real shape ({@link Matter}) is held by the part that was met: turret, ramp, cage or body, each turning as its renderer turns it.
 * Everything else is held by its own turn, a tank without a shape by its armour boxes.
 */
public final class Mount {
    private static final V3 UP = new V3(0, 1, 0);
    private Mount() { }

    /** How the carrier is turned now. */
    public static Quat pose(Entity e) {
        if (e instanceof Heavy h) return h.rigid().q;
        if (e instanceof HeliEntity h) return h.st.q;
        if (e instanceof ShipEntity s) return s.st.q;
        if (e instanceof DroneEntity d) return d.q;
        return Quat.axisAngle(UP, -Math.toRadians(e instanceof LivingEntity l ? l.yBodyRot : e.getYRot()));
    }
    /** How it was turned a tick ago. */
    private static Quat before(Entity e) {
        if (e instanceof TankEntity t) return t.prevQ;
        if (e instanceof TruckEntity t) return t.prevQ;
        if (e instanceof PickupEntity t) return t.prevQ;
        if (e instanceof RigEntity t) return t.prevQ;
        if (e instanceof AircraftEntity t) return t.prevQ;
        if (e instanceof WreckEntity t) return t.prevQ;
        if (e instanceof LunEntity t) return t.prevQ;
        if (e instanceof HeliEntity t) return t.prevQ;
        if (e instanceof ShipEntity t) return t.prevQ;
        if (e instanceof DroneEntity t) return t.prevQ;
        return null;
    }
    /** How it is turned in the picture that is being drawn. */
    public static Quat pose(Entity e, float pt) {
        Quat was = before(e);
        if (was != null) return Quat.slerp(was, pose(e), pt);
        if (e instanceof Heavy || e instanceof HeliEntity || e instanceof ShipEntity || e instanceof DroneEntity) return pose(e);
        return Quat.axisAngle(UP, -Math.toRadians(e instanceof LivingEntity l ? Mth.rotLerp(pt, l.yBodyRotO, l.yBodyRot) : Mth.rotLerp(pt, e.yRotO, e.getYRot())));
    }

    private static boolean turns(Entity e, boolean turret) { return turret && e instanceof TankEntity; }
    /** The axes the point is given in: those of the hull, or of the turret that turns on it. */
    public static Quat frame(Entity e, boolean turret) { Quat q = pose(e); return turns(e, turret) ? q.mul(Quat.axisAngle(UP, ((TankEntity) e).st.turret)) : q; }
    public static Quat frame(Entity e, boolean turret, float pt) { Quat q = pose(e, pt); return turns(e, turret) ? q.mul(Quat.axisAngle(UP, ((TankEntity) e).vis(TankEntity.TURRET, pt))) : q; }
    /** Where the turret turns, in the axes of the hull. */
    private static V3 pivot(Entity e, boolean turret) { return turns(e, turret) ? new V3(((TankEntity) e).spec().turretX, 0, ((TankEntity) e).spec().turretZ) : V3.ZERO; }

    /** A point of the world in the carrier's own axes. */
    public static V3 into(Entity e, Vec3 world, boolean turret) {
        V3 v = new V3(world.x - e.getX(), world.y - e.getY(), world.z - e.getZ()).sub(pose(e).rot(pivot(e, turret)));
        return frame(e, turret).inv(v);
    }
    /**
     * What a point and a direction are given in. null when it sits on a part whose pose this side does not know.
     * @param part name of the part of the machine's real shape, "" for the machine as a whole  @param pt how far into the tick the picture is; 1 for now
     */
    public static Hull.Pose seat(Entity e, String part, boolean turret, float pt) {
        if (!part.isEmpty()) {
            Matter.Form f = e instanceof Heavy h ? Matter.form(h) : null;
            if (f == null || f.now == null) return null;
            for (int i = 0; i < f.g.length; i++) if (f.g[i].name.equals(part)) {
                Hull.Pose n = f.now[i], w = pt >= 1 || f.was == null || f.was.length != f.now.length ? n : f.was[i];
                return w == n ? n : new Hull.Pose(w.at().add(n.at().sub(w.at()).mul(pt)), Quat.slerp(w.q(), n.q(), pt));
            }
            return null;
        }
        if (pt >= 1) { Quat q = pose(e); return new Hull.Pose(new V3(e.getX(), e.getY(), e.getZ()).add(q.rot(pivot(e, turret))), frame(e, turret)); }
        Vec3 o = e.getPosition(pt);
        return new Hull.Pose(new V3(o.x, o.y, o.z).add(pose(e, pt).rot(pivot(e, turret))), frame(e, turret, pt));
    }
    public static Hull.Pose seat(Entity e, String part, boolean turret) { return seat(e, part, turret, 1); }

    /** Does this point on a tank lie on its turret? What is stuck there goes round with the gun. */
    public static boolean onTurret(Entity e, Vec3 world) {
        if (!(e instanceof TankEntity t)) return false;
        V3 a = into(e, world, false), b = into(e, world, true), lo = t.spec().turretLo, hi = t.spec().turretHi;
        double m = 0.06;
        return a.y > t.spec().hullHi.y - 0.02 && b.x > lo.x - m && b.x < hi.x + m && b.y > lo.y - m && b.y < hi.y + m && b.z > lo.z - m && b.z < hi.z + m;
    }
}
