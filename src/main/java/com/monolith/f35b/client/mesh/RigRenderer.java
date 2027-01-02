package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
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

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static com.monolith.f35b.entity.RigEntity.*;

import java.util.ArrayList;
import java.util.List;

public class RigRenderer extends EntityRenderer<RigEntity, RigRenderer.RigRenderState> implements Aside.Warm {
    private static final Map<String, ObjMesh> MESHES = new HashMap<>();
    /** Drawn as copies, not where they were modelled. */
    private static final Set<String> COPIES = Set.of("wheel", "cap", "jack", "ram0", "ram1", "ram2", "missile", "road", "idler", "sprocket", "roller", "link");

    private final Rig.Spec k;
    private final Identifier tex;
    private TrackGear gear;

    public RigRenderer(EntityRendererProvider.Context c, Rig.Spec k) { super(c); this.k = k; tex = texture(k.id); shadowRadius = k.erects ? 4f : 2.8f; }

    public static Identifier texture(String id) { return com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + id + "_mesh.skin")); }
    /** Empty until it has been read, see {@link Aside}. */
    public static ObjMesh mesh(String id) { return MESHES.computeIfAbsent(id, ObjMesh::later); }
    @Override public void warm(String id) { mesh(k.id).parts.isEmpty(); Aside.touch(tex); CabinMesh.of(k.id); }

    public static class RigRenderState extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[RigEntity.COUNT];
        public int eye;
        public boolean crewed;
        /** What is inside: controls and screens as they stand, everybody who is seen, and whether one looks out of a seat himself. */
        public Live live;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public boolean within;
        public float time, mast;
        /** I sit in it with the hatch shut: the room in place of the machine. */
        public com.monolith.f35b.client.cabin.Under.Room room;
    }

    @Override public RigRenderState createRenderState() { return new RigRenderState(); }

    @Override
    public void extractRenderState(RigEntity e, RigRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        s.v[AMMO] = e.vis[AMMO]; s.v[RELOAD] = e.vis[RELOAD];
        s.crewed = e.isVehicle();
        s.mast = Mth.lerp(pt, e.mastOld, e.mast);
        s.time = e.tickCount % 100000 + pt;
        s.eye = e == RigClient.rig && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? e.eye : 1;
        CabinMesh cabin = CabinMesh.of(k.id);
        s.within = cabin != null && (s.eye == 0 || e != RigClient.rig && Minecraft.getInstance().options.getCameraType().isFirstPerson() && e.hasPassenger(Minecraft.getInstance().player));
        s.live = Gauges.of(e, s.q, s.v, pt);
        if (cabin != null) Crew.seat(s.riders, e, s.q, cabin, s.live, null, s.within, pt);
        s.room = e == RigClient.rig ? com.monolith.f35b.client.cabin.Under.room(e, s.q, s.v, pt) : null;
    }

    @Override protected AABB getBoundingBoxForCulling(RigEntity e) { return e.getBoundingBox().inflate(k.front, k.kin == Rig.TOPOL ? 22 : k.erects ? 11 : k.jam ? 7 : 5, k.front); }

    @Override
    public void submit(RigRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        ObjMesh mesh = mesh(k.id);
        if (mesh.parts.isEmpty()) return;
        if (gear == null && k.tracked) gear = new TrackGear(mesh, k);
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.eye == 0 || s.within), glass = Clear.glass(tex, s.eye == 0 || s.within);
        int light = s.lightCoords;
        float[] v = s.v;
        Rig.State st = new Rig.State();                                 // only the two angles matter here
        st.az = v[AZ]; st.el = v[EL];
        if (s.room != null) { ps.pushPose(); ps.mulPose(s.q); com.monolith.f35b.client.cabin.Under.draw(s.room, mesh, 0, (float) k.cg, ps, out, cam, light); ps.popPose(); return; }
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -k.cg, 0f);
        CabinMesh cabin = CabinMesh.of(k.id);
        if (cabin != null) Cabin.draw(cabin, ps, out, s.live, s.lightCoords, Cabin.away(cabin, s, s.q, (float) k.cg, cam));
        Crew.draw(s.riders, ps, out, cam);
        for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (COPIES.contains(n) || clear && (s.eye == 0 || s.within) && !GlassClient.broken() || n.equals("driver") && (!s.crewed || s.eye == 0)) continue;
            ps.pushPose();
            switch (n) {
                case "door_l" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 1, 0, -1.15f * s.live.door);
                case "door_r" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 1, 0, 1.15f * s.live.doorR);
                case "swheel" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, p.axis.x, p.axis.y, p.axis.z, v[STEER] * 5.5f);
                case "door_fl" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 1, 0, -1.15f * s.live.door);
                case "door_fr" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 1, 0, 1.15f * s.live.doorR);
                case "table" -> table(ps, v);
                case "track" -> { table(ps, v); about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 1, 0, 0, Mth.clamp(v[EL] * 0.45f, 0, 0.5f)); }
                case "radar" -> { if (k.kin == Rig.PATRIOT) break; if (k.kin == Rig.PANTSIR || k.kin == Rig.GEPARD || k.kin == Rig.KLYATVA) table(ps, v); about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 1, 0, v[ENGINE] > 0.9f || s.crewed ? s.time * 0.16f : 0.4f); }
                case "cage", "pod", "clamps" -> mount(ps, v);
                case "tlamps" -> table(ps, v);
                case "mast0", "mast1", "mast2" -> ps.translate(0f, 0.72f * smooth(s.mast) * (n.charAt(4) - '0' + 1), 0f);
                case "head" -> { ps.translate(0f, 2.16f * smooth(s.mast), 0f); table(ps, v); }
                case "roof_l", "roof_r" -> about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 0, 0, 1, (n.endsWith("l") ? 1.92f : -1.92f) * smooth(Math.max(v[JACK], v[EL] > 0.01f ? 1 : 0)));
                case "lid" -> { mount(ps, v); about(ps, p.pivot.x, p.pivot.y, p.pivot.z, 1, 0, 0, -2.0f * smooth(v[LID])); }
                default -> { }
            }
            int lit = n.endsWith("lamps") || n.equals("clamps") ? glow(n, s, v, light) : light;
            if (clear && GlassClient.draw(p, n, ps, out, glass, lit, s.eye == 0 || s.within)) { ps.popPose(); continue; }
            out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? glass : solid, Gaze.with((po, buf) -> p.emit(po, buf, lit, 1f, 1f, 1f, 1f)));
            if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, lit);
            ps.popPose();
        }
        ObjMesh.Part wheel = mesh.get("wheel"), cap = mesh.get("cap"), jack = mesh.get("jack"), missile = mesh.get("missile");
        if (k.tracked) {
            float[] travel = new float[k.wheels()];
            System.arraycopy(v, WHEEL, travel, 0, travel.length);
            out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> { for (int side = 0; side < 2; side++) gear.emit(po, buf, light, v[ROLL_L + side], travel, side); }));
        } else for (int i = 0; i < k.wheels(); i++) {
            boolean left = i % 2 == 0;
            float a = -v[left ? ROLL_L : ROLL_R] / (float) k.wheelR;
            ps.pushPose();
            ps.translate((float) (left ? -k.wheelX : k.wheelX), (float) k.wheelR + v[WHEEL + i], (float) k.axle[i / 2]);
            if (k.turn[i / 2] != 0) ps.mulPose(new Quaternionf().rotateY(v[STEER] * (float) k.turn[i / 2]));
            if (!WheelClient.draw(wheel, i, ps, out, solid, light, left, Mth.cos(a), Mth.sin(a))) out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> wheel.emitAt(po, buf, light, left, Mth.cos(a), Mth.sin(a), 0, 0, 0)));
            ps.popPose();
        }
        WheelClient.jack(ps, out, light);
        if (jack != null) out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> {
            for (double z : k.jackZ) for (int sg = -1; sg <= 1; sg += 2) jack.emitAt(po, buf, light, false, 1, 0, (float) (sg * k.jackX), 0.22f - 0.58f * smooth(v[JACK]), (float) z);
        }));
        for (double x : k.ramX) ram(ps, out, solid, mesh, light, st, x, k.ramFoot, k.ramHead, (float) k.ramLen, k.ramN);
        if (missile != null && v[AMMO] > 0.5f && v[LID] > 0.02f) {
            ps.pushPose();
            mount(ps, v);
            ps.translate((float) k.tubes[0].x, (float) k.tubes[0].y, (float) k.tubes[0].z);
            out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> missile.emit(po, buf, light, 1f, 1f, 1f, 1f)));
            ps.popPose();
        }
        if (cap != null) {
            ps.pushPose();
            mount(ps, v);
            // while loading, the tubes fill up one after another
            int full = v[RELOAD] > 0 ? (int) Math.max(v[AMMO], k.rounds * Mth.clamp(1.1f - v[RELOAD] / (float) k.reload, 0, 1)) : Math.round(v[AMMO]);
            out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> {
                for (int i = Math.max(0, (k.rounds - full + k.pack - 1) / k.pack); i < k.tubes.length; i++) cap.emitAt(po, buf, light, false, 1, 0, (float) k.tubes[i].x, (float) k.tubes[i].y, (float) k.tubes[i].z);
            }));
            ps.popPose();
        }
        ps.popPose();
    }

    /** The coils burn while the engine runs and flare up when the rails fire. */
    private static int glow(String n, RigRenderState s, float[] v, int light) {
        return v[ENGINE] < 0.5f && !s.crewed ? light : 0xF000F0;
    }

    private void table(PoseStack ps, float[] v) { about(ps, 0, 0, (float) k.tableZ, 0, 1, 0, v[AZ]); }
    private void mount(PoseStack ps, float[] v) { table(ps, v); about(ps, 0, (float) k.hingeY, (float) k.hingeZ, 1, 0, 0, v[EL]); }

    /** A telescopic cylinder between a point of the turntable and a point of the cradle. */
    private void ram(PoseStack ps, SubmitNodeCollector out, RenderType rt, ObjMesh mesh, int light, Rig.State st, double x, V3 foot, V3 head, float len, int stages) {
        V3 a = Rig.tableLocal(k, st, new V3(x, foot.y, foot.z)), b = Rig.mountLocal(k, st, new V3(x, head.y, head.z)), d = b.sub(a);
        double l = d.len();
        d = d.mul(1 / l);
        Quaternionf q = new Quaternionf().rotationTo(0, 0, 1, (float) d.x, (float) d.y, (float) d.z);
        for (int i = 0; i < stages; i++) {
            ObjMesh.Part p = mesh.get("ram" + i);
            if (p == null) continue;
            double o = Math.max(0, l - len) * i / (stages - 1);
            ps.pushPose();
            ps.translate((float) (a.x + d.x * o), (float) (a.y + d.y * o), (float) (a.z + d.z * o));
            ps.mulPose(q);
            out.submitCustomGeometry(ps, rt, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)));
            ps.popPose();
        }
    }

    private static void about(PoseStack ps, float cx, float cy, float cz, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(cx, cy, cz);
        ps.mulPose(new Quaternionf().rotateAxis(rad, new Vector3f(x, y, z)));
        ps.translate(-cx, -cy, -cz);
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
