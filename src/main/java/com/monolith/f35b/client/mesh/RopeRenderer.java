package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.RopeEntity;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A sagging steel cable; taut, it is a straight line. */
public class RopeRenderer extends EntityRenderer<RopeEntity, RopeRenderer.State> {
    public static class State extends EntityRenderState { public Vec3 a, b; public float sag; }

    public RopeRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(RopeEntity e) { return e.getBoundingBox().inflate(10); }

    @Override
    public void extractRenderState(RopeEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.a = end(e, 0, pt); s.b = end(e, 1, pt);
        if (s.a == null || s.b == null) { s.a = null; return; }
        double d = s.a.distanceTo(s.b), l = e.length();
        s.sag = (float) Math.min(1.2, d < l ? 0.42 * Math.sqrt(l * l - d * d) : 0.02);
        Vec3 o = new Vec3(s.x, s.y, s.z);
        s.a = s.a.subtract(o); s.b = s.b.subtract(o);
    }
    private static Vec3 end(RopeEntity e, int i, float pt) {
        Heavy h = e.end(i); V3 k = e.hookOf(i);
        if (h == null || k == null) return null;
        V3 r = h.rigid().q.rot(k);
        return h.self().getPosition(pt).add(r.x, r.y, r.z);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.a == null) return;
        Vec3 a = s.a, b = s.b; float sag = s.sag; int light = s.lightCoords;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(MonolithF35B.id("textures/entity/rope.png")), (po, buf) -> {
            int n = 18; Vec3 d = b.subtract(a), side = d.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = side.cross(d).normalize();
            Vec3 p = a;
            for (int i = 1; i <= n; i++) {
                float t = i / (float) n;
                Vec3 q = a.add(d.scale(t)).add(0, -4 * sag * t * (1 - t), 0);
                ribbon(po, buf, p, q, side.scale(0.05), light, i, up); ribbon(po, buf, p, q, up.scale(0.05), light, i, side);
                p = q;
            }
        });
    }
    private static void ribbon(PoseStack.Pose po, VertexConsumer buf, Vec3 p, Vec3 q, Vec3 w, int light, int i, Vec3 n) {
        float u = i % 2 * 0.5f;
        put(po, buf, p.subtract(w), u, 0, light, n); put(po, buf, p.add(w), u, 1, light, n); put(po, buf, q.add(w), u + 0.5f, 1, light, n); put(po, buf, q.subtract(w), u + 0.5f, 0, light, n);
    }
    private static void put(PoseStack.Pose po, VertexConsumer buf, Vec3 p, float u, float v, int light, Vec3 n) {
        buf.addVertex(po, (float) p.x, (float) p.y, (float) p.z).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, (float) n.x, (float) n.y, (float) n.z);
    }
}
