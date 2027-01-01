package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.BukovelEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;

/** The lamp: dark when off, green on watch, red and blinking while it jams. */
public class BukovelRenderer extends EntityRenderer<BukovelEntity, BukovelRenderer.State> {
    public static class State extends EntityRenderState { public float yaw; public int mode; public boolean busy; public float time; }

    public BukovelRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.5f; }
    @Override public State createRenderState() { return new State(); }
    @Override public void extractRenderState(BukovelEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.yaw = e.getYRot(); s.mode = e.mode(); s.busy = e.busy(); s.time = e.tickCount + pt; }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(RigRenderer.mesh("bukovel"), RigRenderer.texture("bukovel")));
        int light = s.lightCoords;
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-s.yaw)));
        for (ObjMesh.Part p : RigRenderer.mesh("bukovel").parts.values()) {
            boolean lamp = p.name.equals("lamp"), red = s.busy && s.time % 10 < 6;
            float r = !lamp ? 1 : s.mode == 0 ? 0.25f : s.busy ? red ? 1f : 0.25f : 0.4f, g = !lamp ? 1 : s.mode == 0 ? 0.25f : s.busy ? 0.12f : 1f, b = !lamp ? 1 : s.mode == 0 ? 0.25f : s.busy ? 0.1f : 0.5f;
            out.submitCustomGeometry(ps, solid, (po, buf) -> p.emit(po, buf, lamp && s.mode != 0 ? 0xF000F0 : light, r, g, b, 1f)); com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
        }
        ps.popPose();
    }
}
