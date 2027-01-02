package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.physics.HeliModel;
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

import static com.monolith.f35b.entity.HeliEntity.*;

import java.util.ArrayList;
import java.util.List;

public class HeliRenderer extends EntityRenderer<HeliEntity, HeliRenderer.HeliState> implements Aside.Warm {
    private Identifier tex;
    private ObjMesh mesh;

    public HeliRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 4f; }
    private ObjMesh body(String id) {
        if (mesh == null) { tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + id + "_mesh.skin")); mesh = ObjMesh.later(id); }
        return mesh;
    }
    @Override public void warm(String id) { body(id); Aside.touch(tex); CabinMesh.of(id); }

    public static class HeliState extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[HeliEntity.COUNT];
        public float spin;
        public int eye;
        public HeliModel.Spec spec = HeliModel.KA52;
        /** What is inside: controls and screens as they stand, everybody who is seen, and whether one looks out of a seat himself. */
        public Live live;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public boolean within;
    }

    @Override public HeliState createRenderState() { return new HeliState(); }

    @Override
    public void extractRenderState(HeliEntity e, HeliState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        s.spin = Mth.lerp(pt, e.spinOld, e.spin);
        s.spec = e.spec();
        var on = e.getPassengers();
        int mine = Minecraft.getInstance().options.getCameraType().isFirstPerson() ? e.seats().of(Minecraft.getInstance().player) : -1;
        s.eye = e == HeliClient.heli && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? e.eye : 1;
        s.within = mine == 1 || s.eye == 0;
        s.live = Gauges.of(e, s.q, s.v, pt);
        CabinMesh cabin = CabinMesh.of(s.spec.id);
        if (cabin != null) Crew.seat(s.riders, e, s.q, cabin, s.live, null, s.eye != 2, pt);
        for (int n = 0; n < on.size() && s.spec.seats.length > 1; n++) {                          // the cabin behind: back to back, facing the doors
            int i = e.seats().of(on.get(n));
            if (i < 2) continue;
            var at = s.spec.seats[Math.max(1, s.spec.seats.length + 1 - i)];
            Crew.Rider r = Crew.one(on.get(n), s.q, new Vector3f((float) at.x * (s.spec.ramp > 0 ? 1f : 0.62f), (float) at.y, (float) at.z), at.x > 0 == s.spec.ramp > 0 ? Mth.HALF_PI : -Mth.HALF_PI, s.spec.ramp > 0 ? 0.95f : 0.84f, null, null, null, null, true, true, false, pt);
            if (r != null) s.riders.add(r);
        }
    }

    @Override protected AABB getBoundingBoxForCulling(HeliEntity e) { return e.getBoundingBox().inflate(4 + e.spec().r + e.spec().tandem, 5, 4 + e.spec().r + e.spec().tandem); }

    @Override
    public void submit(HeliState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        if (body(s.spec.id).parts.isEmpty()) return;
        HeliModel.Spec k = s.spec;
        double[] gun = k.gunArc, pod = k.podArc;
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.within), glass = Clear.of(tex), pane = Clear.glass(tex, s.within);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -s.spec.cg, 0f);

        CabinMesh cabin = CabinMesh.of(k.id);
        if (cabin != null && s.eye != 2) Cabin.draw(cabin, ps, out, s.live, light, Cabin.away(cabin, s, s.q, (float) k.cg, cam));
        Crew.draw(s.riders, ps, out, cam);
        Vector3f aim = new Vector3f(v[AIM], v[AIM + 1], v[AIM + 2]);
        s.q.transformInverse(aim);
        float az = (float) Math.atan2(-aim.x, -aim.z), el = (float) Math.atan2(aim.y, Math.hypot(aim.x, aim.z));
        for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (n.equals("hub") || n.equals("blade") || n.equals("disc") || n.equals("mast") || n.equals("trotor") || n.equals("tdisc")) continue;
            if (n.startsWith("hf_") && n.charAt(3) - '0' >= Math.round(v[NATGM])) continue;           // it has left
            if (n.startsWith("troop_")) {
                if (n.charAt(6) - '0' >= Math.round(v[TROOPS])) continue;
            }
            if (s.within && clear && !GlassClient.broken() || s.eye == 2 && n.equals("ball")) continue;
            if (v[GEAR] < 0.04f && (n.startsWith("gear") || n.startsWith("wheel"))) continue;
            ps.pushPose();
            switch (n) {
                case "door_l", "door_r" -> about(ps, p.pivot, 0, 0, 1, (n.equals("door_r") ? 1.25f : -1.25f) * smooth(Math.max(v[DOOR], n.equals("door_r") ? s.live.doorR : s.live.door)));
                case "canopy" -> { if (mesh.get("door_l") == null) about(ps, hinge(mesh), 0, 0, 1, -0.95f * smooth(Math.max(v[DOOR], Math.max(s.live.door, s.live.doorR)))); }   // made in one piece: it tips over to the right for the crew
                case "ball" -> { about(ps, p.pivot, 0, 1, 0, Mth.clamp(az, -1.6f, 1.6f)); about(ps, p.pivot, 1, 0, 0, Mth.clamp(el, -1.3f, 0.5f)); }
                case "turret" -> about(ps, p.pivot, 0, 1, 0, Mth.clamp(az, (float) -gun[0], (float) gun[0]));
                case "cabup_r", "cabup_l" -> about(ps, p.pivot, 0, 0, 1, (n.endsWith("r") ? 1.75f : -1.75f) * smooth(v[CABIN]));
                case "cablo_r", "cablo_l" -> about(ps, p.pivot, 0, 0, 1, (n.endsWith("r") ? -1.85f : 1.85f) * smooth(v[CABIN]));
                case "bay_r", "bay_l" -> about(ps, p.pivot, 0, 0, 1, (n.endsWith("r") ? BAY_SWING : -BAY_SWING) * smooth(v[BAY]));
                case "hf_0", "hf_1", "hf_2", "hf_3", "hf_4", "hf_5", "hf_6", "hf_7" -> {
                    if (k.bays) about(ps, p.pivot, 0, 0, 1, (n.charAt(3) % 2 == 0 ? BAY_SWING : -BAY_SWING) * smooth(v[BAY]));
                    else about(ps, p.pivot, 1, 0, 0, v[WEAPON] > 0.5f ? Mth.clamp(el, (float) -pod[1], (float) pod[2]) : 0);
                }
                case "gun" -> {
                    ObjMesh.Part ring = mesh.get("turret");
                    about(ps, ring == null ? p.pivot : ring.pivot, 0, 1, 0, Mth.clamp(az, (float) -gun[0], (float) gun[0]));
                    about(ps, p.pivot, 1, 0, 0, Mth.clamp(el, (float) -gun[1], (float) gun[2]));
                }
                case "stores_l", "stores_r" -> about(ps, p.pivot, 1, 0, 0, v[WEAPON] > 0.5f ? Mth.clamp(el, (float) -pod[1], (float) pod[2]) : 0);
                case "pusher" -> about(ps, p.pivot, 0, 0, 1, s.spin * 2.6f);
                case "ramp" -> about(ps, p.pivot, 1, 0, 0, (float) k.turn * smooth(v[CABIN]));
                case "slide_l", "slide_r" -> { float open = smooth(v[CABIN]); if (open > 0) ps.translate((n.endsWith("l") ? -0.03f : 0.03f) * Math.min(1, open * 5), 0f, (float) k.slide * open); }      // a little out, then back along the rail
                case "cargoDoor_l", "cargoDoor_r" -> about(ps, p.pivot, 0, 1, 0, (n.endsWith("l") ? -1.75f : 1.75f) * smooth(v[CABIN]));
                case "gear_nose", "gear_l", "gear_r" -> fold(ps, p.pivot, n.substring(5), k, 1 - v[GEAR]);
                case "wheel_nose", "wheel_l", "wheel_r" -> {
                    String leg = n.substring(6);
                    float squat = v[STRUT + (leg.equals("nose") ? 0 : leg.equals("l") ? 1 : 2)] - 0.10f;
                    ps.translate(0f, Mth.clamp(squat, -0.10f, 0.25f) * v[GEAR], 0f);
                    fold(ps, mesh.get("gear_" + leg).pivot, leg, k, 1 - v[GEAR]);
                }
                default -> { }
            }
            if (clear && GlassClient.draw(p, n, ps, out, pane, light, s.within)) { ps.popPose(); continue; }
            out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? pane : solid, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)));
            if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
            ps.popPose();
        }

        ps.pushPose(); ps.mulPose(new Quaternionf().rotateY(s.spin)); draw(ps, out, solid, "mast", light, 1f); ps.popPose();
        float cone = -0.035f + 0.11f * v[ROTOR] * v[ROTOR] * Math.min(1, v[COLL] * 1.4f + 0.1f);
        for (int j = 0; j < (k.coax ? 2 : 1); j++) {
            ps.pushPose();
            ps.translate(0f, (float) (j == 0 ? k.low : k.top), (float) (j == 0 ? -k.tandem : k.tandem));
            ps.mulPose(new Quaternionf().rotateX(v[TILT_X]).rotateZ(v[TILT_Z]));
            if (j == 1 || k.clockwise) ps.scale(1f, 1f, -1f);                         // the upper rotor is the lower one in a mirror
            ps.pushPose();
            ps.mulPose(new Quaternionf().rotateY(s.spin + j * 0.5f));
            draw(ps, out, solid, "hub", light, 1f);
            for (int b = 0; b < k.blades; b++) {
                ps.pushPose();
                ps.mulPose(new Quaternionf().rotateY(b * Mth.TWO_PI / k.blades).rotateZ(cone));
                draw(ps, out, solid, "blade", light, 1f);
                ps.popPose();
            }
            ps.popPose();
            float haze = Mth.clamp((v[ROTOR] - 0.35f) * 0.5f, 0, 0.26f);
            if (haze > 0.02f) { ps.translate(0f, 0.35f * cone * 10, 0f); draw(ps, out, glass, "disc@glass", light, haze); }
            ps.popPose();
        }
        ObjMesh.Part tail = mesh.get("trotor");
        if (tail != null) {                                             // stands still once it has been shot off its shaft
            float turn = v[DAMAGE] >= 0.78f ? 0.6f : s.spin * (float) k.tailGear;
            ps.pushPose(); about(ps, tail.pivot, 1, 0, 0, turn); draw(ps, out, solid, "trotor", light, 1f); ps.popPose();
            float haze = v[DAMAGE] >= 0.78f ? 0 : Mth.clamp((v[ROTOR] - 0.35f) * 0.6f, 0, 0.32f);
            if (haze > 0.02f) draw(ps, out, glass, "tdisc@glass", light, haze);
        }
        ps.popPose();
    }

    /** The main legs of the Mi-24 swing back into the flanks; the others fold forwards or backwards along the hull. */
    private static final float BAY_SWING = 2.02f;
    private static void fold(PoseStack ps, Vector3f pivot, String leg, HeliModel.Spec k, float up) {
        about(ps, pivot, 1, 0, 0, (k == HeliModel.KA52 ? -1.5f : k == HeliModel.MI24 && !leg.equals("nose") ? -1.45f : leg.equals("nose") ? k == HeliModel.MI24 ? -1.5f : 1.45f : -1.45f) * smooth(up));
        if (k == HeliModel.RAH66 && !leg.equals("nose")) ps.translate((leg.equals("r") ? -0.42f : 0.42f) * smooth(up), 0f, 0f);
        if (k == HeliModel.MI24 && !leg.equals("nose")) ps.translate((leg.equals("r") ? -0.70f : 0.70f) * smooth(up), 0f, 0f);
    }

    private void draw(PoseStack ps, SubmitNodeCollector out, RenderType rt, String name, int light, float a) {
        ObjMesh.Part p = mesh.get(name);
        if (p != null) out.order(name.endsWith("@glass") ? 2 : 0).submitCustomGeometry(ps, rt, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, a)));
    }

    private static final java.util.Map<ObjMesh, Vector3f> HINGE = new java.util.IdentityHashMap<>();
    /** Where a canopy made in one piece turns: along its lower right edge. */
    private static Vector3f hinge(ObjMesh m) {
        return HINGE.computeIfAbsent(m, k -> {
            ObjMesh.Part c = k.get("canopy");
            float hx = -1e9f, ly = 1e9f, z0 = 1e9f, z1 = -1e9f;
            for (int i = 0; i < c.pos.length; i += 3) { hx = Math.max(hx, c.pos[i]); ly = Math.min(ly, c.pos[i + 1]); z0 = Math.min(z0, c.pos[i + 2]); z1 = Math.max(z1, c.pos[i + 2]); }
            return new Vector3f(hx, ly, (z0 + z1) / 2);
        });
    }
    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
