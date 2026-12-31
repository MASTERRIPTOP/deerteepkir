package com.monolith.f35b.client.cabin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.client.Sight;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.entity.TankEntity.*;

/**
 * The hatch is shut: the crew's room of a tank from inside, with the world in the glass blocks. The eye is fixed to the seat, the seat to the hull or to the turret, and the head is free;
 * the turret stands where the sight has left it. The room is drawn small and close to the eye: on the screen that changes nothing, but no grass, water or rain in the same place can stand in it.
 */
public final class Under {
    private static final float CLOSE = 0.35f, RAD = Mth.DEG_TO_RAD;
    /** The local player looks from inside now. */
    public static boolean inside;
    private static int seat = -1;
    private static TankEntity tank;
    /** The player's yaw that means straight ahead. */
    private static float base;

    /** The mesh his place belongs to, turret or hull, and his seat in it. */
    public record Place(boolean top, CabinMesh.Seat seat) { }

    public static CabinMesh hull(TankEntity t) { return CabinMesh.of(t.model()); }
    public static CabinMesh top(TankEntity t) { return CabinMesh.of(t.model() + "_t"); }

    /** Where somebody sits inside; null: on the armour, or this machine has no inside. */
    public static Place place(TankEntity t, Entity p) {
        CabinMesh h = hull(t);
        if (h == null || h.crew.isEmpty()) return null;
        Seats s = t.seats();
        int i = s.of(p), r = s.role(i);
        if (i < 0) return null;
        if (r == Seats.RIDER) { int n = h.hold + i - t.crew(); return n >= h.hold && n < h.crew.size() ? new Place(false, h.crew.get(n)) : null; }
        if (r == Seats.DRIVER) return new Place(false, h.crew.get(0));
        int n = r == Seats.GUNNER ? 0 : r == Seats.COMMANDER ? 1 : 2;
        CabinMesh u = top(t);
        if (u != null && !u.crew.isEmpty()) return new Place(true, u.crew.get(Math.min(n, u.crew.size() - 1)));
        return new Place(false, h.crew.get(Math.min(n + 1, h.hold - 1)));
    }

    /** Is there anything to see for him in this one? */
    public static boolean has(TankEntity t, Entity p) { return t != null && place(t, p) != null; }

    /** The key: the hatch opens or shuts. */
    public static void flip() { Os.set.under = !Os.set.under; Os.changed(); }

    private static boolean wanted(Minecraft mc, TankEntity t) {
        return Os.set.under && t != null && t.isAlive() && mc.player != null && mc.options.getCameraType().isFirstPerson() && !Sight.zoomed && t.st.q.up().y > 0.3 && has(t, mc.player);
    }

    /** Once a tick, after the sight has made up its mind. */
    public static void tick(Minecraft mc, TankEntity t) {
        boolean now = wanted(mc, t);
        int s = t == null || mc.player == null ? -1 : t.seats().of(mc.player);
        if (now && (!inside || t != tank || s != seat)) { base = mc.player.getYRot(); look(mc, base, 3); }
        else if (!now && inside && t != null && t == tank && mc.player != null) {
            V3 b = Sight.zoomed && TankClient.guns ? TankModel.bore(t.st) : v(ahead(1f));
            look(mc, (float) Math.toDegrees(Math.atan2(-b.x, b.z)), (float) -Math.toDegrees(Math.asin(Mth.clamp(b.y, -1, 1))));
        }
        inside = now; tank = t; seat = s;
    }
    private static void look(Minecraft mc, float yaw, float pitch) { var p = mc.player; p.setYRot(yaw); p.yRotO = yaw; p.setXRot(pitch); p.xRotO = pitch; p.yHeadRot = p.yHeadRotO = yaw; }
    private static V3 v(Vector3f a) { return new V3(a.x, a.y, a.z); }

    // ------------------------------------------------------------------ the eye
    /** How his seat stands in the world. */
    private static Quaternionf frame(Place p, float pt) { Quaternionf q = tank.renderQuat(pt); if (p.top) q = new Quaternionf(q).rotateY(tank.vis(TURRET, pt)); return p.seat.yaw() == 0 ? q : new Quaternionf(q).rotateY(p.seat.yaw()); }

    /** Where the camera looks: seat and head together; null when he is not inside. */
    public static Quaternionf turn(float pt) {
        Minecraft mc = Minecraft.getInstance();
        if (!inside || tank == null || mc.player == null) return null;
        Place p = place(tank, mc.player);
        return p == null ? null : new Quaternionf(frame(p, pt)).rotateYXZ(-(mc.player.getViewYRot(pt) - base) * RAD, -mc.player.getViewXRot(pt) * RAD, 0);
    }
    /** The way he looks, world. */
    public static Vector3f ahead(float pt) { Quaternionf q = turn(pt); return q == null ? new Vector3f(0, 0, -1) : q.transform(new Vector3f(0, 0, -1)); }

    /** Where his eyes are, world. */
    public static Vec3 eye(float pt) {
        Minecraft mc = Minecraft.getInstance();
        Place p = tank == null || mc.player == null ? null : place(tank, mc.player);
        if (p == null) return null;
        Vector3f e = new Vector3f(p.seat.eye());
        if (p.top) { V3 h = com.monolith.f35b.entity.Mounts.pivot(tank.model(), "turret"); Vector3f c = h == null ? new Vector3f() : new Vector3f((float) h.x, (float) h.y, (float) h.z); e.sub(c).rotateY(tank.vis(TURRET, pt)).add(c); }
        e.y -= (float) tank.spec().cg;
        tank.renderQuat(pt).transform(e);
        return new Vec3(Mth.lerp(pt, tank.xo, tank.getX()) + e.x, Mth.lerp(pt, tank.yo, tank.getY()) + e.y, Mth.lerp(pt, tank.zo, tank.getZ()) + e.z);
    }

    // ------------------------------------------------------------------ the room
    /** What one frame of the room needs. */
    public static final class Room {
        final CabinMesh low, high; final Live live; Vector3f eyeLow, eyeHigh; final List<Crew.Rider> below = new ArrayList<>(), above = new ArrayList<>();
        Room(CabinMesh low, CabinMesh high, Live live) { this.low = low; this.high = high; this.live = live; }
    }

    /** For the one who sits inside, or null. */
    public static Room room(TankEntity t, Quaternionf q, float[] vis, float pt) {
        if (!inside || t != tank) return null;
        CabinMesh h = hull(t);
        if (h == null) return null;
        Live l = Gauges.of(t, q, vis, pt);
        Room r = new Room(h, top(t), l);
        Quaternionf up = new Quaternionf(q).rotateY(vis[TURRET]);
        Place me = place(t, Minecraft.getInstance().player);
        if (me != null) {                                                          // his eyes in the frame of the hull and in that of the turret
            V3 h3 = com.monolith.f35b.entity.Mounts.pivot(t.model(), "turret"); Vector3f c = h3 == null ? new Vector3f() : new Vector3f((float) h3.x, (float) h3.y, (float) h3.z);
            r.eyeLow = me.top ? new Vector3f(me.seat.eye()).sub(c).rotateY(vis[TURRET]).add(c) : new Vector3f(me.seat.eye()); r.eyeHigh = me.top ? new Vector3f(me.seat.eye()) : new Vector3f(me.seat.eye()).sub(c).rotateY(-vis[TURRET]).add(c);
        }
        for (Entity e : t.getPassengers()) {
            Place p = place(t, e);
            if (p == null) continue;
            CabinMesh m = p.top ? r.high : h; CabinMesh.Seat s = p.seat;
            Vector3f eye = Crew.own(e) ? s.eye() : new Vector3f(s.eye()).sub(0, 0.0725f * s.scale(), 0);
            Crew.Rider one = Crew.one(e, p.top ? up : q, eye, s.yaw(), s.scale(), s.helmet(), m.held(s.right(), l), m.held(s.left(), l), null, true, true, true, pt);
            if (one != null) (p.top ? r.above : r.below).add(one);
        }
        return r;
    }

    /** ps: at the middle of the machine, turned with it. The lamps burn as long as there is somebody inside. */
    public static void draw(Room r, ObjMesh mesh, float turret, float cg, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, int light) {
        int lamps = (r.live.on ? 12 : 9) << 4 | Math.min(light >> 20 & 15, 4) << 20;
        lamps = Math.max(lamps & 0xFFFF, light & 0xFFFF) | lamps & 0xFFFF0000;
        ps.pushPose();
        ps.last().pose().scaleLocal(CLOSE);
        ps.translate(0f, -cg, 0f);
        Cabin.draw(r.low, ps, out, r.live, lamps, 0, r.eyeLow);
        Crew.draw(lit(r.below, lamps), ps, out, cam);
        if (r.high != null) {
            ObjMesh.Part p = mesh.get("turret");
            Vector3f c = p == null ? new Vector3f() : p.pivot;
            ps.translate(c.x, c.y, c.z); ps.mulPose(new Quaternionf().rotationY(turret)); ps.translate(-c.x, -c.y, -c.z);
            Cabin.draw(r.high, ps, out, r.live, lamps, 0, r.eyeHigh);
            Crew.draw(lit(r.above, lamps), ps, out, cam);
        }
        ps.popPose();
    }
    /** The people inside stand in the light of the room. */
    private static List<Crew.Rider> lit(List<Crew.Rider> a, int light) { for (Crew.Rider r : a) r.state().lightCoords = light; return a; }

    private Under() { }
}
