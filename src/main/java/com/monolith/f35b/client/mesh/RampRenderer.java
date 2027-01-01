package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.RampEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

public class RampRenderer extends EntityRenderer<RampEntity, RampRenderer.State> {
    public static class State extends EntityRenderState { public String id = "lis"; public float yaw; }

    public RampRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(RampEntity e) { return e.getBoundingBox().inflate(6, 3, 6); }
    @Override public void extractRenderState(RampEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.id = e.kind().id(); s.yaw = e.yaw(); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ObjMesh.Part p = RigRenderer.mesh(s.id).get("ramp");
        if (p == null) return;
        int light = s.lightCoords;
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180 - s.yaw)));
        out.submitCustomGeometry(ps, com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture(s.id)), (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        ps.popPose();
    }
}
