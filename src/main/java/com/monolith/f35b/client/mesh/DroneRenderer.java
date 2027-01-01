package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.physics.DroneModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

public class DroneRenderer extends EntityRenderer<DroneEntity, DroneRenderer.State> implements Aside.Warm {
    public static class State extends EntityRenderState { public Quaternionf q = new Quaternionf(); public String id = "lis"; public float spin; public int arms; public boolean booster, chute, own, folded, wheels; public DroneModel.Spec spec = DroneModel.LIS; }

    public DroneRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.8f; }
    @Override public void warm(String id) { RigRenderer.mesh(id).parts.isEmpty(); Aside.touch(RigRenderer.texture(id)); }
    @Override protected float getShadowRadius(State s) { return s.id.equals("quad") ? 0.35f : super.getShadowRadius(s); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(DroneEntity e) { return e.getBoundingBox().inflate(Math.max(e.spec.length(), e.spec.half()), 12, Math.max(e.spec.length(), e.spec.half())); }

    @Override
    public void extractRenderState(DroneEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        s.id = e.spec.id();
        s.arms = e.arms;
        s.spec = e.spec;
        s.folded = e.st.phase == DroneModel.RAIL;
        s.wheels = e.st.phase != DroneModel.FLY || e.st.age < 4 || Math.round(e.vis[DroneEntity.AUTO]) == DroneEntity.HOME;
        s.own = e == com.monolith.f35b.client.DroneClient.drone && net.minecraft.client.Minecraft.getInstance().options.getCameraType().isFirstPerson();
        s.spin = Mth.lerp(pt, e.spinOld, e.spin);
        s.booster = e.st.phase == DroneModel.RAIL || e.st.phase == DroneModel.FLY && e.st.age < 1.6;
        s.chute = e.st.phase == DroneModel.CHUTE;
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.own) return;                                             // the camera is its nose
        ObjMesh mesh = RigRenderer.mesh(s.id);
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, RigRenderer.texture(s.id)));
        int light = s.lightCoords;
        ps.pushPose();
        ps.mulPose(s.q);
        for (ObjMesh.Part p : mesh.parts.values()) {
            if (p.name.equals("ramp") || p.name.equals("rocket") || p.name.equals("booster") && !s.booster || p.name.equals("chute") && !s.chute || p.name.equals("wings") && s.folded || p.name.equals("gear") && !s.wheels) continue;
            ps.pushPose();
            if (p.name.startsWith("rotor")) {
                ps.translate(p.pivot.x, p.pivot.y, p.pivot.z);
                ps.mulPose(new Quaternionf().rotateY((p.name.charAt(5) - '0') % 2 == 0 ? s.spin : -s.spin));
                ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
            }
            if (p.name.equals("prop")) {
                ps.translate(p.pivot.x, p.pivot.y, p.pivot.z);
                ps.mulPose(new Quaternionf().rotateZ(s.spin));
                ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
            }
            out.submitCustomGeometry(ps, solid, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)); com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
            ps.popPose();
        }
        ObjMesh.Part rocket = mesh.get("rocket");
        if (rocket != null && s.arms > 0) out.submitCustomGeometry(ps, solid, (po, buf) -> {
            for (int i = 4 - s.arms; i < 4; i++) { var v = s.spec.pylon(i); rocket.emitAt(po, buf, light, false, 1, 0, (float) v.x, (float) v.y, (float) v.z); }
        });
        ps.popPose();
    }
}
