package com.monolith.f35b.client.mesh;

import com.monolith.f35b.entity.AirPostEntity;
import com.mojang.blaze3d.vertex.PoseStack;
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
import org.joml.Vector3f;

/** The tower that stands by itself and the small radar: a base, a table that turns, racks that rise, a plate that goes round. */
public class AirPostRenderer extends EntityRenderer<AirPostEntity, AirPostRenderer.State> {
    public static class State extends EntityRenderState { public float base, yaw, pitch, spin; public int spent; public boolean radar; }

    public AirPostRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 1.4f; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(AirPostEntity e) { return e.getBoundingBox().inflate(2, 2, 2); }
    @Override public void extractRenderState(AirPostEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt); s.radar = e.radar(); s.base = e.base(); s.yaw = Mth.rotLerp(pt, e.yawOld, e.yaw); s.pitch = Mth.lerp(pt, e.pitchOld, e.pitch); s.spin = Mth.lerp(pt, e.spinOld, e.spin); s.spent = (AirPostEntity.FULL - e.rounds() + 3) / 4;
    }

    private static void about(PoseStack ps, Vector3f p, Quaternionf q) { ps.translate(p.x, p.y, p.z); ps.mulPose(q); ps.translate(-p.x, -p.y, -p.z); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        String id = s.radar ? "rosa" : "smd"; ObjMesh m = RigRenderer.mesh(id); if (m.parts.isEmpty()) return;
        RenderType rt = com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture(id)); int light = s.lightCoords; float turn = (float) Math.toRadians(s.base - s.yaw), rise = (float) Math.toRadians(s.pitch), spin = (float) Math.toRadians(-s.spin);
        ps.pushPose(); ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180 - s.base)));
        for (ObjMesh.Part p : m.parts.values()) {
            if (p.name.equals("cap")) continue; ps.pushPose();
            if (!s.radar && !p.name.equals("body")) ps.mulPose(new Quaternionf().rotateY(turn));
            if (p.name.equals("racks")) about(ps, p.pivot, new Quaternionf().rotateX(rise)); else if (p.name.equals("radar")) about(ps, p.pivot, new Quaternionf().rotateY(spin));
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)); ps.popPose();
        }
        ObjMesh.Part cap = m.get("cap"), racks = m.get("racks");
        if (cap != null && racks != null && s.spent < 12) {
            ps.pushPose(); ps.mulPose(new Quaternionf().rotateY(turn)); about(ps, racks.pivot, new Quaternionf().rotateX(rise));
            for (int i = s.spent; i < 12; i++) { var t = AirPostEntity.TUBES[i]; ps.pushPose(); ps.translate(t.x, t.y, t.z); out.submitCustomGeometry(ps, rt, (po, buf) -> cap.emit(po, buf, light, 1f, 1f, 1f, 1f)); ps.popPose(); }
            ps.popPose();
        }
        ps.popPose();
    }
}
