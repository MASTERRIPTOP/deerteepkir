package com.monolith.f35b.client.mesh;

import com.monolith.f35b.entity.CatapultEntity;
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

/** The catapult on its trailer: legs that fold for the road, wheels that turn on it. */
public class CatapultRenderer extends EntityRenderer<CatapultEntity, CatapultRenderer.State> {
    public static class State extends EntityRenderState { public float yaw, spin, legs; }

    public CatapultRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 1.1f; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(CatapultEntity e) { return e.getBoundingBox().inflate(3, 2, 3); }
    @Override public void extractRenderState(CatapultEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.yaw = Mth.rotLerp(pt, e.yawOld, e.yaw); s.spin = Mth.lerp(pt, e.spinOld, e.spin); s.legs = Mth.lerp(pt, e.legsOld, e.legs); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ObjMesh m = RigRenderer.mesh("catapult"); if (m.parts.isEmpty()) return;
        RenderType rt = com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture("catapult")); int light = s.lightCoords;
        ps.pushPose(); ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180 - s.yaw)));
        for (ObjMesh.Part p : m.parts.values()) {
            ps.pushPose();
            if (p.name.startsWith("wheel")) { ps.translate(p.pivot.x, p.pivot.y, p.pivot.z); ps.mulPose(new Quaternionf().rotateX(-s.spin)); ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z); }
            else if (p.name.equals("legs")) ps.translate(0, (1 - s.legs) * 0.34f, 0);
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)); ps.popPose();
        }
        ps.popPose();
    }
}
