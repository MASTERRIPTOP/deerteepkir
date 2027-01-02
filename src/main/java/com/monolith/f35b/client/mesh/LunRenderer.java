package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.LunClient;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.physics.EkranoModel;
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

import static com.monolith.f35b.entity.LunEntity.*;

import java.util.ArrayList;
import java.util.List;

public class LunRenderer extends EntityRenderer<LunEntity, LunRenderer.State> implements Aside.Warm {
    private final Identifier tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/lun_mesh.skin"));
    private ObjMesh mesh;

    public LunRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0f; }
    private ObjMesh body() { if (mesh == null) mesh = ObjMesh.later("lun"); return mesh; }
    @Override public void warm(String id) { body(); Aside.touch(tex); CabinMesh.of("lun"); }

    public static class State extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[LunEntity.COUNT];
        /** What is inside: controls and screens as they stand, everybody who is seen, and whether one looks out of a seat himself. */
        public Live live;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public boolean within;
    }

    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(LunEntity e) { return e.getBoundingBox().inflate(38, 14, 38); }

    @Override
    public void extractRenderState(LunEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        boolean first = Minecraft.getInstance().options.getCameraType().isFirstPerson();
        int mine = e.seats().of(Minecraft.getInstance().player);
        s.within = first && (e == LunClient.ship && mine == 0 ? e.eye == 0 : mine == 0 || mine == 1);
        s.live = Gauges.of(e, s.q, s.v, pt);
        CabinMesh cabin = CabinMesh.of("lun");
        if (cabin != null) Crew.seat(s.riders, e, s.q, cabin, s.live, null, s.within, pt);
        for (var who : e.getPassengers()) {                                                        // on the roof between the launchers
            int i = e.seats().of(who);
            if (i < 2) continue;
            var at = LunEntity.seat(i);
            Crew.Rider r = Crew.one(who, s.q, new Vector3f((float) at.x, (float) at.y, (float) at.z), 0, 0.92f, null, null, null, null, false, true, false, pt);
            if (r != null) s.riders.add(r);
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        body();
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.within), glass = Clear.glass(tex, s.within);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -EkranoModel.CG, 0f);
        CabinMesh cabin = CabinMesh.of("lun");
        if (cabin != null) Cabin.draw(cabin, ps, out, s.live, light, Cabin.away(cabin, s, s.q, (float) EkranoModel.CG, cam));
        Crew.draw(s.riders, ps, out, cam);
        Vector3f aim = new Vector3f(v[AIM], v[AIM + 1], v[AIM + 2]);
        s.q.transformInverse(aim);
        float el = Mth.clamp((float) Math.atan2(aim.y, Math.hypot(aim.x, aim.z)), (float) -GUN_DOWN, (float) GUN_UP);
        int left = Math.round(v[MISSILES]);
        for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (clear && s.within && !GlassClient.broken()) continue;
            if (n.startsWith("msl_") && n.charAt(4) - '0' >= left) continue;
            ps.pushPose();
            switch (n) {
                case "noz_l", "noz_r" -> about(ps, p.pivot, 1, 0, 0, 0.50f * v[BLOW]);
                case "flap_l", "flap_r" -> about(ps, p.pivot, 1, 0, 0, 0.42f * v[FLAPS] + (n.endsWith("l") ? -0.12f : 0.12f) * -v[TURN]);
                case "elev_l", "elev_r" -> about(ps, p.pivot, 1, 0, 0, -0.30f * v[CLIMB]);
                case "rudder" -> about(ps, p.pivot, 0, 1, 0, -0.32f * v[TURN]);
                case "tur_f", "gun_f", "tur_t", "gun_t" -> {
                    boolean rear = n.endsWith("t"), bears = rear == aim.z > 0;
                    float k = rear ? -1 : 1, yaw = bears ? Mth.clamp((float) Math.atan2(-aim.x * k, -aim.z * k), (float) -GUN_YAW, (float) GUN_YAW) : 0;
                    about(ps, p.pivot, 0, 1, 0, yaw);
                    if (n.startsWith("gun")) about(ps, p.pivot, 1, 0, 0, bears ? el * k : 0);
                }
                default -> {
                    if (n.startsWith("lid_")) {
                        int i = n.charAt(4) - '0';
                        about(ps, p.pivot, 1, 0, 0, 1.9f * (i >= left ? 1 : i == left - 1 ? v[LID] : 0));
                    }
                }
            }
            if (clear && GlassClient.draw(p, n, ps, out, glass, light, s.within)) { ps.popPose(); continue; }
            out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? glass : solid, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)));
            if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
            ps.popPose();
        }
        ps.popPose();
    }

    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }
}
