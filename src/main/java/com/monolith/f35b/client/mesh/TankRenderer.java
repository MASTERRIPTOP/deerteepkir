package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Crew;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.PrigovorEntity;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.monolith.f35b.entity.TankEntity.*;

/** Hull, turret and gun as meshes; every road wheel and every one of the track links laid out each frame. */
public class TankRenderer extends EntityRenderer<TankEntity, TankRenderer.TankRenderState> implements Aside.Warm {
    private static final float TH = 0.040f;

    /** Running gear of one vehicle: z, y, radius of the wheels at both ends, return rollers, number of links. */
    public record Gear(String mesh, TankModel.Spec spec, int links, float wheel, float[] rear, String rearPart, float[] front, String frontPart, float[] rollers, float rollerY, double[] axles, float stagger) {
        public Gear(String mesh, TankModel.Spec spec, int links, float wheel, float[] rear, String rearPart, float[] front, String frontPart, float[] rollers, float rollerY) {
            this(mesh, spec, links, wheel, rear, rearPart, front, frontPart, rollers, rollerY, spec.wheelZ, 0);
        }
    }
    public static final Gear T90M = new Gear("t90m", TankModel.T90M, 104, 0.375f, new float[]{2.98f, 0.72f, 0.295f}, "sprocket", new float[]{-3.00f, 0.73f, 0.29f}, "idler", new float[]{-1.72f, 0f, 1.72f}, 0.885f),
            M2A3 = new Gear("m2a3", TankModel.M2A3, 84, 0.305f, new float[]{2.62f, 0.74f, 0.255f}, "idler", new float[]{-2.66f, 0.80f, 0.275f}, "sprocket", new float[]{-1.4f, 0.1f, 1.5f}, 0.90f),
            RASKOL = new Gear("raskol", TankModel.RASKOL, 100, 0.40f, new float[]{3.18f, 0.80f, 0.31f}, "sprocket", new float[]{-3.16f, 0.82f, 0.31f}, "idler", new float[]{-1.95f, 0f, 1.95f}, 1.00f),
            PRIGOVOR = new Gear("prigovor", TankModel.PRIGOVOR, 100, 0.40f, new float[]{3.18f, 0.80f, 0.31f}, "sprocket", new float[]{-3.16f, 0.82f, 0.31f}, "idler", new float[]{-1.95f, 0f, 1.95f}, 1.00f),
            CENTURION = new Gear("centurion", TankModel.CENTURION, 110, 0.42f, new float[]{3.68f, 0.86f, 0.33f}, "sprocket", new float[]{-3.66f, 0.88f, 0.33f}, "idler", new float[]{-2.4f, -0.8f, 0.8f, 2.4f}, 1.07f,
                    new double[]{-2.88, -1.92, -0.96, 0, 0.96, 1.92, 2.88}, 0),
            // nine overlapping wheels a side, the track lies on top of them; the physics makes do with six
            JAGDTIGER = new Gear("jagdtiger", TankModel.JAGDTIGER, 92, 0.40f, new float[]{2.98f, 0.70f, 0.32f}, "idler", new float[]{-3.12f, 0.84f, 0.40f}, "sprocket", new float[0], 0,
                    new double[]{-2.12, -1.59, -1.06, -0.53, 0, 0.53, 1.06, 1.59, 2.12}, 0.115f),
            FV4005 = new Gear("fv4005", TankModel.FV4005, 100, 0.40f, new float[]{3.10f, 0.78f, 0.31f}, "sprocket", new float[]{-3.08f, 0.80f, 0.30f}, "idler", new float[]{-2.1f, -0.7f, 0.7f, 2.1f}, 1.02f),
            SPRUT = new Gear("sprut", TankModel.SPRUT, 104, 0.30f, new float[]{2.86f, 0.72f, 0.26f}, "sprocket", new float[]{-2.88f, 0.70f, 0.25f}, "idler", new float[]{-1.6f, -0.2f, 1.2f}, 0.84f,
                    new double[]{-1.98, -1.32, -0.66, 0, 0.66, 1.32, 1.98}, 0);

    /** No tracks at all: four wheels a side, the first two steer. */
    public static final Gear BTR4 = new Gear("btr4", TankModel.BTR4, 0, 0.60f, new float[3], "", new float[3], "", new float[0], 0, new double[]{-2.55, -1.10, 0.95, 2.40}, 0);

    /** Running gear of a tank from the table. */
    public static Gear of(com.monolith.f35b.physics.Fleet.Kind k) { return k.spec.wheeled ? new Gear(k.id, k.spec, 0, (float) k.wheel, new float[3], "", new float[3], "", new float[0], 0, k.axles, 0) : new Gear(k.id, k.spec, k.links, (float) k.wheel, f(k.rear), k.rearPart, f(k.front), k.frontPart, f(k.rollers), (float) k.rollerY, k.axles, (float) k.stagger); }
    private static float[] f(double[] d) { float[] r = new float[d.length]; for (int i = 0; i < r.length; i++) r[i] = (float) d[i]; return r; }

    private final Gear g;
    private final Identifier tex;
    private ObjMesh mesh;

    private ObjMesh body() { if (mesh == null) mesh = ObjMesh.later(g.mesh); return mesh; }
    @Override public void warm(String id) { body(); Aside.touch(tex); }

    public TankRenderer(EntityRendererProvider.Context c, Gear g) {
        super(c);
        this.g = g;
        tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + g.mesh + "_mesh.skin"));
        shadowRadius = 2.6f;
    }

    public static class TankRenderState extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[TankEntity.COUNT];
        public float cloak; public boolean own;
        /** The commander, seen while his hatch is open, and whether that hatch is on the turret; the squad looking over the edge of the hold. */
        public Crew.Rider chief, mechanic;
        /** I sit in it with the hatch shut: the room in place of the hull. */
        public com.monolith.f35b.client.cabin.Under.Room room;
        public boolean onTurret, crewed;
        /** How far the turret hatch stands open: a commander at his gun keeps it up whatever the driver does. */
        public float lid;
        /** The driver's hatch and the doors of the hold, as far as somebody climbing in or out needs them. */
        public float low, back;
        /** Front wheels, radians; feet of a walker in the frame of the mesh. */
        public float steer;
        public V3[] feet;
        /** Tracks that are off: where they lie, seen from the machine, and how high the ground is under every link. */
        public final boolean[] off = new boolean[2];
        public final Vector3f[] lies = {new Vector3f(), new Vector3f()};
        public final Quaternionf[] laid = new Quaternionf[2];
        public final float[][] land = new float[2][];
        public final List<Crew.Rider> squad = new ArrayList<>();
    }

    @Override public TankRenderState createRenderState() { return new TankRenderState(); }

    @Override
    public void extractRenderState(TankEntity e, TankRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        s.cloak = e instanceof PrigovorEntity ? s.v[PrigovorEntity.CLOAK] : 0;
        s.own = e == com.monolith.f35b.client.TankClient.tank;
        s.crewed = e.isVehicle() || s.v[ENGINE] > 0.5f;
        if (e instanceof com.monolith.f35b.entity.IfvEntity i) s.steer = Mth.lerp(pt, i.steerOld, i.steer);
        if (e instanceof com.monolith.f35b.entity.FleetTank f && f.legs != null && f.legs.foot(0, 1) != null) {
            V3 at = new V3(Mth.lerp(pt, e.xo, e.getX()), Mth.lerp(pt, e.yo, e.getY()), Mth.lerp(pt, e.zo, e.getZ()));
            Quaternionf back = new Quaternionf(s.q).conjugate();
            s.feet = new V3[4];
            for (int i = 0; i < 4; i++) { V3 d = f.legs.foot(i, pt).sub(at); Vector3f w = back.transform(new Vector3f((float) d.x, (float) d.y, (float) d.z)); s.feet[i] = new V3(w.x, w.y + g.spec.cg, w.z); }
        }
        var tr = e.tracks;
        for (int i = 0; i < 2; i++) {
            s.off[i] = tr.off(i); s.laid[i] = null;
            if (!s.off[i] || tr.at[i] == null || g.links == 0) continue;
            double x = tr.at[i].x - Mth.lerp(pt, e.xo, e.getX()), y = tr.at[i].y - Mth.lerp(pt, e.yo, e.getY()), z = tr.at[i].z - Mth.lerp(pt, e.zo, e.getZ());
            if (x * x + y * y + z * z > 60 * 60) continue;
            s.lies[i].set((float) x, (float) y, (float) z); s.laid[i] = new Quaternionf((float) tr.q[i].x, (float) tr.q[i].y, (float) tr.q[i].z, (float) tr.q[i].w);
            if (tr.land[i] == null) tr.land[i] = land(e, tr.at[i], s.laid[i], i == 0 ? -(float) g.spec.trackX : (float) g.spec.trackX);
            s.land[i] = tr.land[i];
        }
        s.chief = s.mechanic = null; s.squad.clear();
        s.room = s.own ? com.monolith.f35b.client.cabin.Under.room(e, s.q, s.v, pt) : null;
        if (s.room != null) return;
        s.lid = s.v[HATCH]; s.low = s.v[HATCH]; s.back = 0;
        for (int i = 0, n = e.seats().count(); i < n; i++) {
            float d = e.seats().door(i, pt); int r = e.seats().role(i);
            if (r == com.monolith.f35b.entity.Seats.DRIVER) s.low = Math.max(s.low, d); else if (r == com.monolith.f35b.entity.Seats.RIDER) s.back = Math.max(s.back, d); else s.lid = Math.max(s.lid, d);
        }
        var on = e.getPassengers();
        if (on.isEmpty() || mesh == null || s.cloak > 0.3f) return;
        var seats = e.seats();
        var mc = net.minecraft.client.Minecraft.getInstance();
        boolean inside = mc.options.getCameraType().isFirstPerson();
        ObjMesh.Part top = mesh.get("hatch"), low = mesh.get("hullhatch");
        s.onTurret = top != null;
        net.minecraft.world.entity.Entity drv = seats.at(Seats.DRIVER), gnr = seats.at(Seats.GUNNER), cmd = seats.at(Seats.COMMANDER);
        // the turret hatch belongs to the commander, then to the gunner; a man alone shows himself there as before
        net.minecraft.world.entity.Entity up = top == null ? null : cmd != null ? cmd : gnr != null ? gnr : drv;
        net.minecraft.world.entity.Entity down = low == null ? null : drv != null && drv != up ? drv : top == null ? (drv != null ? drv : gnr != null ? gnr : cmd) : null;
        if (up != null && up == cmd && e.cupola()) s.lid = 1;
        for (int k = 0; k < 2; k++) {
            net.minecraft.world.entity.Entity who = k == 0 ? up : down;
            ObjMesh.Part lid = k == 0 ? top : low;
            float open = smooth(k == 0 ? s.lid : s.v[HATCH]);
            if (who == null || lid == null || open <= 0.4f || who == mc.player && inside) continue;
            Vector3f c = lid.middle(), eye = new Vector3f(c).add(0, 0.55f - (1 - open) * 1.1f, 0);
            Quaternionf q = k == 0 ? new Quaternionf(s.q).rotateY(s.v[TURRET]) : s.q;                           // he turns with the turret
            Crew.Rider r = Crew.one(who, q, eye, 0, 0.86f, "tank", open > 0.9f ? new Vector3f(c).add(0.27f, 0.07f, -0.24f) : null, open > 0.9f ? new Vector3f(c).add(-0.27f, 0.07f, -0.24f) : null, null, false, false, true, pt);
            if (k == 0) s.chief = r; else s.mechanic = r;
        }
        for (var p : on) {
            int seat = seats.of(p);
            if (seats.role(seat) != Seats.RIDER || p == mc.player && inside) continue;
            Crew.Rider r = Crew.one(p, s.q, stand(e, seat - e.crew() + 1), 0, 0.88f, null, null, null, null, false, true, false, pt);          // they sit on the armour behind the turret
            if (r != null) s.squad.add(r);
        }
    }

    /** Length of one link, once the belt has been laid round the wheels. */
    private float pitch;
    private float pitch() {
        if (pitch > 0) return pitch;
        float[][] c = new float[2 + g.axles.length][];
        c[0] = new float[]{g.rear[0], g.rear[1], g.rear[2] + TH}; c[1] = new float[]{g.front[0], g.front[1], g.front[2] + TH};
        for (int i = 0; i < g.axles.length; i++) c[2 + i] = new float[]{(float) g.axles[i], g.wheel + 2 * TH - 0.035f, g.wheel + TH};
        int n = belt(c);
        return pitch = len[n - 1] / g.links;
    }
    /** Where the links of a track that ran off lie: from under the front wheel straight back. */
    private float laid(int i) { return g.front[0] - 0.1f + i * pitch(); }
    /** The height of the ground under them, in the frame of the machine as it stood then. */
    private float[] land(TankEntity e, V3 at, Quaternionf q, float x) {
        float[] r = new float[g.links]; Vector3f p = new Vector3f(); Quaternionf back = new Quaternionf(q).conjugate(); var m = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int i = 0; i < r.length; i++) {
            q.transform(p.set(x + wave(i), (float) -g.spec.cg, laid(i))); double wx = at.x + p.x, wy = at.y + p.y, wz = at.z + p.z, top = wy - 2.2; boolean hit = false;
            for (int y = Mth.floor(wy + 1.1); y >= Mth.floor(wy - 2.2) && !hit; y--) {
                var b = e.level().getBlockState(m.set(Mth.floor(wx), y, Mth.floor(wz))).getCollisionShape(e.level(), m);
                if (!b.isEmpty()) { top = y + Math.min(1, b.max(net.minecraft.core.Direction.Axis.Y)); hit = true; }
            }
            r[i] = back.transform(p.set((float) (wx - at.x), (float) (top - at.y), (float) (wz - at.z))).y + (float) g.spec.cg;
        }
        for (int k = 0; k < 2; k++) for (int i = 1; i < r.length - 1; i++) r[i] = (r[i - 1] + 2 * r[i] + r[i + 1]) / 4;           // steel plates bridge a corner
        return r;
    }
    private static float wave(int i) { return 0.07f * Mth.sin(i * 0.23f); }
    private void strip(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buf, int light, int side, float[] land) {
        ObjMesh.Part link = mesh.get("link"); float X = side == 0 ? -(float) g.spec.trackX : (float) g.spec.trackX, p = pitch();
        for (int i = 0; i < g.links; i++) {
            float a = land[i], b = land[Math.min(g.links - 1, i + 1)], l = (float) Math.hypot(p, b - a);
            link.emitAt(pose, buf, light, false, p / l, -(b - a) / l, X + wave(i), a + TH, laid(i));
        }
    }

    private static Vector3f stand(TankEntity e, int i) {
        V3 p = e instanceof com.monolith.f35b.entity.BradleyEntity b ? b.standing(i) : com.monolith.f35b.entity.BradleyEntity.onRoof(e.spec(), i, Math.max(1, e.seats().count() - e.crew()));
        return new Vector3f((float) p.x, (float) p.y, (float) p.z);
    }

    @Override protected AABB getBoundingBoxForCulling(TankEntity e) { if (e instanceof PrigovorEntity p && p.bolt > 0) return e.getBoundingBox().inflate(Math.max(5, p.beam)); double r = e instanceof CenturionEntity c && c.beam > 0 ? 34 : 4.5; return e.getBoundingBox().inflate(r, r > 5 ? 14 : 1.5, r); }

    @Override
    public void submit(TankRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        if (body().parts.isEmpty()) return;
        alpha = 1 - s.cloak * (s.own ? 0.62f : 0.95f - 0.03f * Mth.sin(s.ageInTicks * 0.31f));      // the crew sees a ghost, everybody else a shimmer
        com.monolith.f35b.client.suit.Liveries.begin(s); Identifier tex = com.monolith.f35b.client.suit.Liveries.skin(mesh, this.tex);
        RenderType rt = s.cloak > 0.01f ? RenderTypes.entityTranslucent(tex) : com.monolith.f35b.client.light.Gloss.hull(tex);
        final int light = s.lightCoords;
        float[] v = s.v;
        if (s.room != null) {                                               // through the glass one sees his own barrel, the rest of the machine is round him
            ps.pushPose(); ps.mulPose(s.q);
            com.monolith.f35b.client.cabin.Under.draw(s.room, mesh, v[TURRET], (float) g.spec.cg, ps, out, cam, light);
            ps.translate(0f, (float) -g.spec.cg, 0f); turn(ps, "turret", 0, 1, 0, v[TURRET]); turn(ps, "gun", 1, 0, 0, v[GUN]); ps.translate(0f, 0f, (float) g.spec.recoilLen * v[RECOIL]);
            for (String n : new String[]{"barrel", "barrell", "barrelr"}) draw(ps, out, rt, n, light);
            ps.popPose(); return;
        }
        for (int i = 0; i < 2; i++) if (s.off[i] && s.laid[i] != null && mesh.get("link") != null) {             // it stays where it ran off
            final int side = i; final float[] land = s.land[i];
            ps.pushPose(); ps.translate(s.lies[i].x, s.lies[i].y, s.lies[i].z); ps.mulPose(s.laid[i]); ps.translate(0f, (float) -g.spec.cg, 0f);
            out.submitCustomGeometry(ps, com.monolith.f35b.client.light.Gloss.hull(tex), Gaze.with((p, buf) -> strip(p, buf, light, side, land))); ps.popPose();
        }
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -g.spec.cg, 0f);
        draw(ps, out, rt, "hull", light);
        float lit = s.crewed ? 1f : 0.25f;
        if (s.feet != null) for (int i = 0; i < 4; i++) leg(ps, out, rt, light, i, s.feet[i], lit);
        else if (mesh.get("wheel") != null) wheels(ps, out, rt, light, v, s.steer);
        else if (s.cloak < 0.4f && mesh.get("link") != null) out.submitCustomGeometry(ps, com.monolith.f35b.client.light.Gloss.hull(tex), Gaze.with((p, buf) -> { for (int side = 0; side < 2; side++) { gear(p, buf, light, v, side, s.off[side], (float) g.spec.trackX); if (g.spec.inner > 0) gear(p, buf, light, v, side, false, (float) g.spec.inner); } }));
        glow(ps, out, rt, "hlamps", lit);
        if (mesh.get("spade") != null) { ps.pushPose(); turn(ps, "spade", 1, 0, 0, -1.25f * (1 - Mth.clamp((v[GUN] - 0.08f) * 5, 0, 1))); draw(ps, out, rt, "spade", light); ps.popPose(); }
        for (int i = 0; i < 2; i++) { String n = i == 0 ? "rdoor_l" : "rdoor_r"; if (mesh.get(n) == null) break; ps.pushPose(); turn(ps, n, 0, 1, 0, (i == 0 ? -1.85f : 1.85f) * smooth(Math.max(v[RAMP], s.back))); draw(ps, out, rt, n, light); ps.popPose(); }

        if (mesh.get("ramp") != null) { ps.pushPose(); turn(ps, "ramp", 1, 0, 0, 2.05f * smooth(Math.max(v[RAMP], s.back))); draw(ps, out, rt, "ramp", light); ps.popPose(); }

        if (mesh.get("cells") != null) glow(ps, out, rt, "cells", 0.12f + 0.88f * v[PrigovorEntity.CELL]);
        if (mesh.get("fort") != null) { ps.pushPose(); ps.translate(0f, (float) -CenturionEntity.DROP * smooth(v[CenturionEntity.FORT]), 0f); draw(ps, out, rt, "fort", light); ps.popPose(); }

        if (mesh.get("hullhatch") != null) { ps.pushPose(); turn(ps, "hullhatch", 1, 0, 0, 1.9f * smooth(s.low)); draw(ps, out, rt, "hullhatch", light); ps.popPose(); }

        Crew.draw(s.squad, ps, out, cam);
        if (s.mechanic != null) Crew.draw(List.of(s.mechanic), ps, out, cam);
        turn(ps, "turret", 0, 1, 0, v[TURRET]);
        if (s.chief != null) Crew.draw(List.of(s.chief), ps, out, cam);
        if (mesh.get("emp") != null) {                                      // emitters glow by the charge, the mast rises as the pulse gets ready
            float full = Mth.clamp(v[RaskolEntity.CHARGES] / RaskolEntity.MAX_CHARGES, 0, 1), up = smooth(1 - v[RaskolEntity.EMP_CD] / (float) RaskolEntity.EMP_TIME);
            glow(ps, out, rt, "glow", 0.25f + 0.75f * full);
            ps.pushPose();
            ps.translate(0f, -0.42f * (1 - up), 0f);
            draw(ps, out, rt, "emp", light);
            glow(ps, out, rt, "empglow", 0.3f + 0.7f * up);
            ps.popPose();
        }
        if (mesh.get("tow") != null) {
            float up = smooth(v[TOW_UP]);
            ps.pushPose();
            ps.translate(0f, 2.75f, 0.15f);                                 // raised, it follows the gun
            ps.mulPose(new Quaternionf().rotationX(up * Mth.clamp(v[GUN], -0.15f, 0.5f)));
            ps.translate(0f, -2.75f, -0.15f);
            turn(ps, "tow", 0, 0, 1, -Mth.HALF_PI * up);
            draw(ps, out, rt, "tow", light);
            ps.popPose();
        }
        draw(ps, out, rt, "turret", light);
        glow(ps, out, rt, "lamps", lit);
        ps.pushPose(); turn(ps, "hatch", 1, 0, 0, -1.9f * smooth(s.lid) * -1f); draw(ps, out, rt, "hatch", light); ps.popPose();
        ps.pushPose(); turn(ps, "rws", 0, 1, 0, v[CMD_AZ]); turn(ps, "rws", 1, 0, 0, v[CMD_EL]); draw(ps, out, rt, "rws", light); ps.popPose();
        draw(ps, out, rt, "pano", light);
        turn(ps, "gun", 1, 0, 0, v[GUN]);
        draw(ps, out, rt, "gun", light);
        draw(ps, out, rt, "atgm", light);
        glow(ps, out, rt, "glamps", lit);
        if (mesh.get("beam") != null) {
            float len = v[CenturionEntity.BEAM], cell = v[CenturionEntity.CELL];
            glow(ps, out, rt, "cutglow", len > 0.1f ? 1f : v[CenturionEntity.HOT] > 0.5f ? 0.12f : 0.25f + 0.5f * cell);
            if (len > 0.1f) {
                ObjMesh.Part b = mesh.get("beam");
                float w = 1f + 0.25f * Mth.sin(s.ageInTicks * 4.1f) + 0.15f * Mth.sin(s.ageInTicks * 9.7f);
                ps.pushPose();
                ps.translate(b.pivot.x, b.pivot.y, b.pivot.z);
                ps.mulPose(new Quaternionf().rotationZ(s.ageInTicks * 1.3f));
                ps.scale(w, w, len);
                ps.translate(-b.pivot.x, -b.pivot.y, -b.pivot.z);
                glow(ps, out, rt, "beam", 1f);
                ps.popPose();
            }
        }
        if (mesh.get("barrell") != null) {
            boolean right = Math.round(v[SHOTS]) % 2 == 0;                   // the left barrel fires the odd shots
            for (int i = 0; i < 2; i++) {
                ps.pushPose();
                if (i == 1 == right) ps.translate(0f, 0f, (float) g.spec.recoilLen * v[RECOIL]);
                draw(ps, out, rt, i == 0 ? "barrell" : "barrelr", light);
                ps.popPose();
            }
        }
        ps.translate(0f, 0f, (float) g.spec.recoilLen * v[RECOIL]);
        draw(ps, out, rt, "barrel", light);
        if (mesh.get("charge") != null) {
            glow(ps, out, rt, "charge", 0.16f + 0.84f * Math.max(v[PrigovorEntity.CHARGE], v[PrigovorEntity.BOLT]));
            if (v[PrigovorEntity.BOLT] > 0.02f) {
                ObjMesh.Part b = mesh.get("bolt");
                float w = v[PrigovorEntity.BOLT] * (1.15f + 0.2f * Mth.sin(s.ageInTicks * 5f));
                ps.pushPose();
                ps.translate(b.pivot.x, b.pivot.y, b.pivot.z);
                ps.scale(w, w, Math.max(1, v[PrigovorEntity.BEAM]));
                ps.translate(-b.pivot.x, -b.pivot.y, -b.pivot.z);
                glow(ps, out, com.monolith.f35b.client.light.Gloss.hull(tex), "bolt", 1f);
                ps.popPose();
            }
            if (v[PrigovorEntity.BOLT] > 0.02f) bolt(ps, out, (float) g.spec.gunY, (float) g.spec.muzzleZ, v[PrigovorEntity.BEAM], v[PrigovorEntity.BOLT]);
        }
        ps.popPose();
    }

    /** The track of the slug: a white core in a violet sleeve that thins out as it fades. */
    private static void bolt(PoseStack ps, SubmitNodeCollector out, float y, float z, float len, float k) {
        out.submitCustomGeometry(ps, RenderTypes.lightning(), Gaze.with((p, buf) -> {
            for (int layer = 0; layer < 2; layer++) {
                float w = (layer == 0 ? 0.55f : 0.2f) * (0.35f + 0.65f * k), r = layer == 0 ? 0.55f : 1f, gr = layer == 0 ? 0.28f : 0.92f, a = Math.min(1, k * (layer == 0 ? 0.8f : 1.6f));
                for (int i = 0; i < 4; i++) {
                    float an = i * Mth.PI / 4, dx = Mth.cos(an) * w, dy = Mth.sin(an) * w;
                    for (int s = -1; s <= 1; s += 2) {                    // both windings: seen from either side
                        buf.addVertex(p, dx * s, y + dy * s, z).setColor(r, gr, 1f, a);
                        buf.addVertex(p, -dx * s, y - dy * s, z).setColor(r, gr, 1f, a);
                        buf.addVertex(p, -dx * s, y - dy * s, z - len).setColor(r, gr, 1f, a);
                        buf.addVertex(p, dx * s, y + dy * s, z - len).setColor(r, gr, 1f, a);
                    }
                }
            }
        }));
    }
    /** How solid the vehicle being drawn is. */
    private float alpha = 1;

    private void draw(PoseStack ps, SubmitNodeCollector out, RenderType rt, String name, int light) {
        ObjMesh.Part p = mesh.get(name);
        final float a = alpha;
        if (p != null) out.submitCustomGeometry(ps, rt, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, a)));
        if (a > 0.99f) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
    }

    /** Lit from inside: full brightness whatever the time of day. */
    private void glow(PoseStack ps, SubmitNodeCollector out, RenderType rt, String name, float k) {
        ObjMesh.Part p = mesh.get(name);
        final float a = alpha;
        if (p != null) out.submitCustomGeometry(ps, rt, Gaze.with((po, buf) -> p.emit(po, buf, 0xF000F0, k, k, k, a)));
    }

    private void turn(PoseStack ps, String name, float x, float y, float z, float rad) {
        ObjMesh.Part p = mesh.get(name);
        if (p == null || Math.abs(rad) < 1e-5f) return;
        ps.translate(p.pivot.x, p.pivot.y, p.pivot.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
    }

    // ------------------------------------------------------------ legs and wheels
    private void leg(PoseStack ps, SubmitNodeCollector out, RenderType rt, int light, int i, V3 foot, float lit) {
        V3 h = com.monolith.f35b.entity.Walker.HIP[i], a = foot.add(new V3(0, 0.42, 0)), k = com.monolith.f35b.entity.Walker.knee(h, a), side = new V3(foot.x - h.x, 0, foot.z - h.z).norm();
        ps.pushPose(); bone(ps, h, k.sub(h), new V3(0, 1, 0)); draw(ps, out, rt, "thigh", light); ps.popPose();
        ps.pushPose(); bone(ps, k, a.sub(k), side); draw(ps, out, rt, "shin", light); glow(ps, out, rt, "slamps", lit); ps.popPose();
        ps.pushPose(); ps.translate((float) foot.x, (float) foot.y, (float) foot.z); draw(ps, out, rt, "foot", light); ps.popPose();
    }
    /** Puts the origin at p with -Z along d and +Y as close to up as it gets. */
    private static void bone(PoseStack ps, V3 p, V3 d, V3 up) {
        V3 z = d.norm().mul(-1), y = up.add(z.mul(-up.dot(z))).norm(), x = y.cross(z);
        ps.translate((float) p.x, (float) p.y, (float) p.z);
        ps.mulPose(basis(x, y, z));
    }
    /** The rotation that carries the three axes onto x, y and z. */
    private static Quaternionf basis(V3 x, V3 y, V3 z) {
        double t = x.x + y.y + z.z, a, b, c, w;
        if (t > 0) { double s = Math.sqrt(t + 1) * 2; w = s / 4; a = (y.z - z.y) / s; b = (z.x - x.z) / s; c = (x.y - y.x) / s; }
        else if (x.x > y.y && x.x > z.z) { double s = Math.sqrt(1 + x.x - y.y - z.z) * 2; w = (y.z - z.y) / s; a = s / 4; b = (y.x + x.y) / s; c = (z.x + x.z) / s; }
        else if (y.y > z.z) { double s = Math.sqrt(1 + y.y - x.x - z.z) * 2; w = (z.x - x.z) / s; a = (y.x + x.y) / s; b = s / 4; c = (z.y + y.z) / s; }
        else { double s = Math.sqrt(1 + z.z - x.x - y.y) * 2; w = (x.y - y.x) / s; a = (z.x + x.z) / s; b = (z.y + y.z) / s; c = s / 4; }
        return new Quaternionf((float) a, (float) b, (float) c, (float) w);
    }
    private void wheels(PoseStack ps, SubmitNodeCollector out, RenderType rt, int light, float[] v, float steer) {
        ObjMesh.Part wheel = mesh.get("wheel");
        for (int side = 0; side < 2; side++) for (int i = 0; i < g.axles.length; i++) {
            boolean left = side == 0;
            float z = (float) g.axles[i], turn = i == 0 ? steer : i == 1 ? steer * 0.68f : 0, a = -v[TRACK_L + side] / g.wheel;
            ps.pushPose();
            ps.translate((float) (left ? -g.spec.trackX : g.spec.trackX), g.wheel + travel(v, side, z), z);
            if (turn != 0) ps.mulPose(new Quaternionf().rotationY(turn));
            if (!WheelClient.draw(wheel, i * 2 + side, ps, out, rt, light, left, Mth.cos(a), Mth.sin(a))) out.submitCustomGeometry(ps, rt, Gaze.with((po, buf) -> wheel.emitAt(po, buf, light, left, Mth.cos(a), Mth.sin(a), 0, 0, 0)));
            ps.popPose();
        }
        WheelClient.jack(ps, out, light);
    }

    // ------------------------------------------------------------ running gear
    private void gear(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buf, int light, float[] v, int side, boolean bare, float X) {
        boolean left = side == 0;
        float RW = g.wheel, BASE = RW + 2 * TH - 0.035f, x = left ? -X : X, dist = v[TRACK_L + side];
        int count = g.axles.length;
        float[][] c = new float[2 + count][];
        c[0] = new float[]{g.rear[0], g.rear[1], g.rear[2] + TH};
        c[1] = new float[]{g.front[0], g.front[1], g.front[2] + TH};
        ObjMesh.Part road = mesh.get("road"), link = mesh.get("link");
        for (int i = 0; i < count; i++) {
            float z = (float) g.axles[i], y = BASE + travel(v, side, z), a = -dist / RW, off = i % 2 == 0 ? g.stagger : -g.stagger;
            c[2 + i] = new float[]{z, y, RW + TH};
            road.emitAt(pose, buf, light, left, Mth.cos(a), Mth.sin(a), x + (left ? -off : off), y, z);
        }
        spin(pose, buf, light, g.frontPart, left, -dist / g.front[2], x, g.front[1], g.front[0]);
        spin(pose, buf, light, g.rearPart, left, -dist / g.rear[2], x, g.rear[1], g.rear[0]);
        for (float z : g.rollers) spin(pose, buf, light, "roller", left, -dist / 0.11f, x, g.rollerY, z);

        if (bare) return;
        int n = belt(c);
        float total = len[n - 1], pitch = total / g.links, phase = dist - pitch * (float) Math.floor(dist / pitch);
        int step = link.from(pose) == link ? 1 : 2;                            // from afar one plate stands for two links
        for (int i = 0, j = 0; i < g.links; i += step) {
            float s = i * pitch + phase;
            while (j < n - 2 && len[j + 1] < s) j++;
            float l = Math.max(1e-6f, len[j + 1] - len[j]), u = (s - len[j]) / l;
            float dz = (bz[j + 1] - bz[j]) / l, dy = (by[j + 1] - by[j]) / l;
            // +Z of the link follows the belt, +Y faces the wheels
            link.emitAt(pose, buf, light, false, dz, -dy, x, by[j] + (by[j + 1] - by[j]) * u, bz[j] + (bz[j + 1] - bz[j]) * u);
        }
    }

    /** Travel of a drawn wheel: between the two sprung wheels of the model next to it. */
    private float travel(float[] v, int side, float z) {
        double[] w = g.spec.wheelZ;
        int i = 0;
        while (i < 4 && z > w[i + 1]) i++;
        float u = Mth.clamp((float) ((z - w[i]) / (w[i + 1] - w[i])), 0, 1);
        return v[WHEEL + side * 6 + i] * (1 - u) + v[WHEEL + side * 6 + i + 1] * u;
    }

    private void spin(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buf, int light, String n, boolean flip, float a, float x, float y, float z) {
        mesh.get(n).emitAt(pose, buf, light, flip, Mth.cos(a), Mth.sin(a), x, y, z);
    }

    private final float[] bz = new float[256], by = new float[256], len = new float[256];

    /** Closed path of the track around the circles {z, y, r}: sprocket, idler, then the road wheels front to back. */
    private int belt(float[][] c) {
        int n = c.length, k = 0;
        float[] az = new float[n], ay = new float[n], ez = new float[n], ey = new float[n], ang = new float[n];
        for (int i = 0; i < n; i++) {
            float[] a = c[i], b = c[(i + 1) % n];
            float dz = b[0] - a[0], dy = b[1] - a[1], l = (float) Math.hypot(dz, dy);
            dz /= l; dy /= l;
            float s = Mth.clamp((a[2] - b[2]) / l, -1, 1), q = (float) Math.sqrt(1 - s * s), nz = dy * q + dz * s, ny = -dz * q + dy * s;
            az[i] = a[0] + nz * a[2]; ay[i] = a[1] + ny * a[2]; ez[i] = b[0] + nz * b[2]; ey[i] = b[1] + ny * b[2];
            ang[i] = (float) Math.atan2(ny, nz);
        }
        for (int i = 0; i < n; i++) {
            int steps = i == 0 ? 32 : 1;
            for (int j = 0; j <= steps; j++) {
                float t = j / (float) steps;
                bz[k] = az[i] + (ez[i] - az[i]) * t;
                by[k++] = ay[i] + (ey[i] - ay[i]) * t - (i == 0 ? 0.03f * Math.abs(Mth.sin(t * Mth.PI * 4)) : 0);   // sag between rollers
            }
            float[] w = c[(i + 1) % n];
            float d = ang[(i + 1) % n] - ang[i];
            while (d > Mth.PI) d -= Mth.TWO_PI;
            while (d < -Mth.PI) d += Mth.TWO_PI;
            if (d < 0 && (i == 0 || i == n - 1)) d += Mth.TWO_PI;                // round the two ends the long way
            if (d > 0.05f) for (int j = 1, m = Math.max(2, (int) (d / 0.15f)); j < m; j++) {
                float a = ang[i] + d * j / m;
                bz[k] = w[0] + w[2] * Mth.cos(a);
                by[k++] = w[1] + w[2] * Mth.sin(a);
            }
        }
        bz[k] = bz[0]; by[k++] = by[0];
        len[0] = 0;
        for (int i = 1; i < k; i++) len[i] = len[i - 1] + (float) Math.hypot(bz[i] - bz[i - 1], by[i] - by[i - 1]);
        return k;
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
