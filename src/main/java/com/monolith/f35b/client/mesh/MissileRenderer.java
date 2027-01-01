package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.MissileEntity;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** The Oreshnik in flight: the very part that sat in the container, and a tongue of fire once the engine runs. */
public class MissileRenderer extends EntityRenderer<MissileEntity, MissileRenderer.State> {
    public static class State extends EntityRenderState { public final Quaternionf q = new Quaternionf(); public float flame, time; }

    public MissileRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(MissileEntity e) { return e.getBoundingBox().inflate(16, 20, 16); }

    @Override
    public void extractRenderState(MissileEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        V3 h = e.heading(e.tiltOld + (e.tilt - e.tiltOld) * pt);
        s.q.identity().rotationTo(0, 0, -1, (float) h.x, (float) h.y, (float) h.z);
        s.time = e.tickCount + pt;
        s.flame = e.burning() ? Math.min(1, (s.time - MissileEntity.IGNITION + 1) / 6f) : 0;
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ObjMesh.Part body = RigRenderer.mesh("topol").get("missile");
        if (body == null) return;
        int light = s.lightCoords;
        ps.pushPose();
        ps.mulPose(s.q);
        out.submitCustomGeometry(ps, com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture("topol")), (po, buf) -> body.emit(po, buf, light, 1f, 1f, 1f, 1f));
        if (s.flame > 0) out.submitCustomGeometry(ps, RenderTypes.lightning(), (po, buf) -> {
            for (int layer = 0; layer < 3; layer++) {                                 // white core, yellow, red rim
                float w = new float[]{0.28f, 0.55f, 0.85f}[layer] * s.flame, l = new float[]{5f, 9f, 13f}[layer] * s.flame * (1 + 0.09f * Mth.sin(s.time * 2.7f + layer));
                float g = new float[]{0.95f, 0.75f, 0.35f}[layer], b = new float[]{0.85f, 0.30f, 0.08f}[layer], al = new float[]{1f, 0.8f, 0.5f}[layer];
                int n = 12;
                for (int i = 0; i < n; i++) for (int side = 0; side < 2; side++) {
                    float a0 = (i + side) * Mth.TWO_PI / n, a1 = (i + 1 - side) * Mth.TWO_PI / n;
                    buf.addVertex(po, Mth.cos(a0) * w, Mth.sin(a0) * w, 0.3f).setColor(1f, g, b, al);
                    buf.addVertex(po, Mth.cos(a1) * w, Mth.sin(a1) * w, 0.3f).setColor(1f, g, b, al);
                    buf.addVertex(po, Mth.cos(a1) * w * 1.25f, Mth.sin(a1) * w * 1.25f, 0.3f + l * 0.4f).setColor(1f, g * 0.9f, b, al * 0.8f);
                    buf.addVertex(po, Mth.cos(a0) * w * 1.25f, Mth.sin(a0) * w * 1.25f, 0.3f + l * 0.4f).setColor(1f, g * 0.9f, b, al * 0.8f);
                    buf.addVertex(po, Mth.cos(a0) * w * 1.25f, Mth.sin(a0) * w * 1.25f, 0.3f + l * 0.4f).setColor(1f, g * 0.9f, b, al * 0.8f);
                    buf.addVertex(po, Mth.cos(a1) * w * 1.25f, Mth.sin(a1) * w * 1.25f, 0.3f + l * 0.4f).setColor(1f, g * 0.9f, b, al * 0.8f);
                    buf.addVertex(po, Mth.cos(a1) * w * 0.3f, Mth.sin(a1) * w * 0.3f, 0.3f + l).setColor(1f, g * 0.6f, b * 0.5f, 0f);
                    buf.addVertex(po, Mth.cos(a0) * w * 0.3f, Mth.sin(a0) * w * 0.3f, 0.3f + l).setColor(1f, g * 0.6f, b * 0.5f, 0f);
                }
            }
        });
        ps.popPose();
    }
}
