package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.TruckClient;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.physics.TruckModel;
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

import static com.monolith.f35b.entity.TruckEntity.*;

import java.util.ArrayList;
import java.util.List;

public class TruckRenderer extends EntityRenderer<TruckEntity, TruckRenderer.TruckRenderState> implements Aside.Warm {
    private final Identifier tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/himars_mesh.skin"));
    private ObjMesh mesh;

    public TruckRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 2.6f; }
    private ObjMesh body() { if (mesh == null) mesh = ObjMesh.later("himars"); return mesh; }
    @Override public void warm(String id) { body(); Aside.touch(tex); CabinMesh.of("himars"); }

    public static class TruckRenderState extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[TruckEntity.COUNT];
        public int eye;
        public boolean crewed;
        /** What is inside: controls and screens as they stand, everybody who is seen, and whether one looks out of a seat himself. */
        public Live live;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public boolean within;
    }

    @Override public TruckRenderState createRenderState() { return new TruckRenderState(); }

    @Override
    public void extractRenderState(TruckEntity e, TruckRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        s.v[AMMO] = e.vis[AMMO]; s.v[KIND] = e.vis[KIND];
        s.crewed = e.isVehicle();
        s.eye = e == TruckClient.truck && Minecraft.getInstance().options.getCameraType().isFirstPerson() ? e.eye : 1;
        CabinMesh cabin = CabinMesh.of("himars");
        s.within = cabin != null && (s.eye == 0 || e != TruckClient.truck && Minecraft.getInstance().options.getCameraType().isFirstPerson() && e.hasPassenger(Minecraft.getInstance().player));
        s.live = Gauges.of(e, s.q, s.v, pt);
        if (cabin != null) Crew.seat(s.riders, e, s.q, cabin, s.live, null, s.within, pt);
    }

    @Override protected AABB getBoundingBoxForCulling(TruckEntity e) { return e.getBoundingBox().inflate(3, 4, 3); }

    @Override
    public void submit(TruckRenderState s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        if (body().parts.isEmpty()) return;
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.eye == 0 || s.within), glass = Clear.glass(tex, s.eye == 0 || s.within);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -TruckModel.CG, 0f);
        CabinMesh cabin = CabinMesh.of("himars");
        if (cabin != null) Cabin.draw(cabin, ps, out, s.live, s.lightCoords, Cabin.away(cabin, s, s.q, (float) TruckModel.CG, cam));
        Crew.draw(s.riders, ps, out, cam);
        for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (n.equals("wheel") || n.equals("cap") || clear && (s.eye == 0 || s.within) && !GlassClient.broken() || n.equals("driver") && (!s.crewed || s.eye == 0)) continue;
            ps.pushPose();
            switch (n) {
                case "door_l" -> about(ps, p.pivot, 0, 1, 0, -1.15f * s.live.door);
                case "door_r" -> about(ps, p.pivot, 0, 1, 0, 1.15f * s.live.doorR);
                case "table" -> about(ps, p.pivot, 0, 1, 0, v[AZ]);
                case "cage", "pod" -> { about(ps, mesh.get("table").pivot, 0, 1, 0, v[AZ]); about(ps, p.pivot, 1, 0, 0, v[EL]); }
                default -> { }
            }
            if (clear && GlassClient.draw(p, n, ps, out, glass, light, s.eye == 0 || s.within)) { ps.popPose(); continue; }
            if (!n.equals("pod") || v[RELOAD] <= 0 || v[RELOAD] < 1.5f) { out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? glass : solid, Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f))); if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light); }
            ps.popPose();
        }
        ObjMesh.Part wheel = mesh.get("wheel"), cap = mesh.get("cap");
        for (int i = 0; i < 6; i++) {
            boolean left = i % 2 == 0;
            float a = -v[ROLL];
            ps.pushPose();
            ps.translate(left ? -(float) TruckModel.WHEEL_X : (float) TruckModel.WHEEL_X, (float) TruckModel.WHEEL_R + v[WHEEL + i], (float) TruckModel.AXLE[i / 2]);
            if (i < 2) ps.mulPose(new Quaternionf().rotateY(v[STEER]));
            if (!WheelClient.draw(wheel, i, ps, out, solid, light, left, Mth.cos(a), Mth.sin(a))) out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> wheel.emitAt(po, buf, light, left, Mth.cos(a), Mth.sin(a), 0, 0, 0)));
            ps.popPose();
        }
        WheelClient.jack(ps, out, light);
        ps.pushPose();
        about(ps, mesh.get("table").pivot, 0, 1, 0, v[AZ]);
        about(ps, mesh.get("cage").pivot, 1, 0, 0, v[EL]);
        int spent = v[KIND] > 0.5f ? (v[AMMO] > 0.5f ? 0 : 6) : 6 - Math.round(v[AMMO]);      // an ATACMS pod wears six false caps
        out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> {
            for (int i = spent; i < 6; i++) cap.emitAt(po, buf, light, false, 1, 0, (i % 3 - 1) * 0.385f, (float) TruckModel.POD_Y + (0.5f - i / 3) * 0.385f, -0.90f);
        }));
        ps.popPose();
        ps.popPose();
    }

    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
