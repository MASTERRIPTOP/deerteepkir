package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.entity.LashEntity;
import com.monolith.f35b.entity.Heavy;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Four canopies over whatever was pushed out of the aircraft. */
public class LashRenderer extends EntityRenderer<LashEntity, LashRenderer.State> {
    private static final Identifier CLOTH = Identifier.withDefaultNamespace("textures/block/white_wool.png");
    private static final int GORES = 12, RINGS = 5;

    public static class State extends EntityRenderState { public float open; public Vec3 at; }

    public LashRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(LashEntity e) { return e.getBoundingBox().inflate(14, 24, 14); }

    @Override
    public void extractRenderState(LashEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.open = e.phase() == LashEntity.CHUTE ? Mth.lerp(pt, e.openOld, e.open) : 0;
        Heavy l = e.load();
        s.at = l == null ? null : l.self().getPosition(pt).subtract(s.x, s.y, s.z).add(0, 1.6, 0);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.open <= 0 || s.at == null) return;
        int light = s.lightCoords;
        float k = s.open * s.open * (3 - 2 * s.open), time = s.ageInTicks * 0.05f;
        for (int c = 0; c < 4; c++) {
            float a = c * Mth.HALF_PI + 0.785f, lean = 4.3f * k, r = 0.5f + 4.4f * k, h = 9f + 3f * k;
            float sway = 0.25f * Mth.sin(time * 1.7f + c);
            Vec3 base = s.at, mid = base.add(Math.cos(a) * lean + sway, h, Math.sin(a) * lean + 0.2 * Mth.cos(time + c));
            float tone = c % 2 == 0 ? 0.92f : 0.80f;
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(CLOTH), (po, buf) -> {
                for (int i = 0; i < GORES; i++) {
                    float a0 = i * Mth.TWO_PI / GORES, a1 = (i + 1) * Mth.TWO_PI / GORES, shade = i % 2 == 0 ? 1f : 0.86f;
                    for (int j = 0; j < RINGS; j++) {
                        float t0 = j / (float) RINGS * 1.45f, t1 = (j + 1) / (float) RINGS * 1.45f;
                        put(po, buf, dome(mid, r, a0, t0), i, j, light, tone * shade); put(po, buf, dome(mid, r, a1, t0), i + 1, j, light, tone * shade);
                        put(po, buf, dome(mid, r, a1, t1), i + 1, j + 1, light, tone * shade); put(po, buf, dome(mid, r, a0, t1), i, j + 1, light, tone * shade);
                    }
                    if (i % 2 == 0) {                                        // suspension lines
                        Vec3 p = dome(mid, r, a0, 1.45f), w = new Vec3(-Math.sin(a0) * 0.025, 0, Math.cos(a0) * 0.025);
                        put(po, buf, base.subtract(w), 0, 0, light, 0.35f); put(po, buf, base.add(w), 1, 0, light, 0.35f); put(po, buf, p.add(w), 1, 1, light, 0.35f); put(po, buf, p.subtract(w), 0, 1, light, 0.35f);
                    }
                }
            });
        }
    }
    private static Vec3 dome(Vec3 c, float r, float a, float t) { return c.add(Math.cos(a) * Math.sin(t) * r, Math.cos(t) * r * 0.62f, Math.sin(a) * Math.sin(t) * r); }
    private static void put(PoseStack.Pose po, VertexConsumer buf, Vec3 p, float u, float v, int light, float c) {
        buf.addVertex(po, (float) p.x, (float) p.y, (float) p.z).setColor(c, c, c * 0.97f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, 0f, 1f, 0f);
    }
}
