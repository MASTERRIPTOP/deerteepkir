package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.TerminalEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** The case on its stand with the mast next to it; the screens glow in the dark. */
public class TerminalRenderer extends EntityRenderer<TerminalEntity, TerminalRenderer.State> {
    public static class State extends EntityRenderState { public float yaw; }

    public TerminalRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.5f; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(TerminalEntity e) { return e.getBoundingBox().inflate(1, 1.2, 1); }
    @Override public void extractRenderState(TerminalEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.yaw = e.getYRot(); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        RenderType rt = RenderTypes.entityCutoutNoCull(RigRenderer.texture("terminal"));
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180 - s.yaw)));
        for (ObjMesh.Part p : RigRenderer.mesh("terminal").parts.values()) {
            int light = p.name.equals("screen") ? 0xF000F0 : s.lightCoords;
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        }
        ps.popPose();
    }
}
