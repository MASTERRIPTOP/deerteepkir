package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LiftEntity;
import com.monolith.f35b.entity.PickupEntity;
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
import org.joml.Quaternionf;

/** The car lift as it is seen: two posts, a carriage on each, two arms to a carriage that swing in under the sills, and a lamp that tells how it stands. */
public class LiftRenderer extends EntityRenderer<LiftEntity, LiftRenderer.State> {
    private static final Identifier SHEET = MonolithF35B.id("textures/entity/lift.png");
    /** Pixels of the sheet to a metre; the size of the sheet. */
    private static final float PX = 32, W = 64, H = 128;
    public static class State extends EntityRenderState {
        public float yaw, up, padX = 0.62f, front = -0.85f, rear = 0.85f, under = 0.24f;
        public boolean moves, load;
    }
    public LiftRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(LiftEntity e) { return e.getBoundingBox().inflate(0.3, 0.3, 0.3); }

    @Override
    public void extractRenderState(LiftEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.yaw = e.getYRot(); s.up = Mth.lerp(pt, e.upOld, e.up); s.moves = e.moves();
        PickupEntity c = e.load(); s.load = c != null;
        if (c != null) {
            double[] a = c.spec.axles, b = c.hullShape().boxes()[0];
            s.padX = (float) Math.min(0.9, c.spec.tx * 0.86); s.front = (float) (Math.min(a[0], a[a.length - 1]) + c.spec.R + 0.16); s.rear = (float) (Math.max(a[0], a[a.length - 1]) - c.spec.R - 0.16); s.under = (float) Mth.clamp(c.spec.cg + b[1], 0.14, 0.75);
        }
    }

    private static void put(PoseStack.Pose p, VertexConsumer v, int l, float x, float y, float z, float u, float w, float nx, float ny, float nz) {
        v.addVertex(p, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u / W, w / H).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(p, nx, ny, nz);
    }
    /** A box whose sides take their piece of the sheet from (u, v) on, as many pixels as they are long, but no more than the piece has. */
    private static void box(PoseStack.Pose p, VertexConsumer b, int l, float x0, float y0, float z0, float x1, float y1, float z1, float u, float v, float w, float h) {
        float dx = Math.min(w, (x1 - x0) * PX), dy = Math.min(h, (y1 - y0) * PX), dz = Math.min(w, (z1 - z0) * PX), ez = Math.min(h, (z1 - z0) * PX);
        put(p, b, l, x1, y0, z0, u, v + h, 0, 0, -1); put(p, b, l, x0, y0, z0, u + dx, v + h, 0, 0, -1); put(p, b, l, x0, y1, z0, u + dx, v + h - dy, 0, 0, -1); put(p, b, l, x1, y1, z0, u, v + h - dy, 0, 0, -1);
        put(p, b, l, x0, y0, z1, u, v + h, 0, 0, 1); put(p, b, l, x1, y0, z1, u + dx, v + h, 0, 0, 1); put(p, b, l, x1, y1, z1, u + dx, v + h - dy, 0, 0, 1); put(p, b, l, x0, y1, z1, u, v + h - dy, 0, 0, 1);
        put(p, b, l, x0, y0, z0, u, v + h, -1, 0, 0); put(p, b, l, x0, y0, z1, u + dz, v + h, -1, 0, 0); put(p, b, l, x0, y1, z1, u + dz, v + h - dy, -1, 0, 0); put(p, b, l, x0, y1, z0, u, v + h - dy, -1, 0, 0);
        put(p, b, l, x1, y0, z1, u, v + h, 1, 0, 0); put(p, b, l, x1, y0, z0, u + dz, v + h, 1, 0, 0); put(p, b, l, x1, y1, z0, u + dz, v + h - dy, 1, 0, 0); put(p, b, l, x1, y1, z1, u, v + h - dy, 1, 0, 0);
        put(p, b, l, x0, y1, z1, u, v + ez, 0, 1, 0); put(p, b, l, x1, y1, z1, u + dx, v + ez, 0, 1, 0); put(p, b, l, x1, y1, z0, u + dx, v, 0, 1, 0); put(p, b, l, x0, y1, z0, u, v, 0, 1, 0);
        put(p, b, l, x0, y0, z0, u, v, 0, -1, 0); put(p, b, l, x1, y0, z0, u + dx, v, 0, -1, 0); put(p, b, l, x1, y0, z1, u + dx, v + ez, 0, -1, 0); put(p, b, l, x0, y0, z1, u, v + ez, 0, -1, 0);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        int l = s.lightCoords; var rt = RenderTypes.entityCutoutNoCull(SHEET);
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(180 - s.yaw)));                          // -z is the way the car looks
        float up = (float) LiftEntity.rise(s.up), in = Mth.clamp(s.up / (float) LiftEntity.GRAB, 0, 1), k = in * in * (3 - 2 * in);
        out.submitCustomGeometry(ps, rt, (p, b) -> {
            box(p, b, l, -1.5f, 0, -0.22f, 1.5f, 0.022f, 0.22f, 24, 96, 40, 32);
            for (int i = -1; i <= 1; i += 2) {
                float a = i < 0 ? -2.0f : 1.66f, c = a + 0.34f, in0 = i < 0 ? c - 0.02f : a - 0.10f;
                box(p, b, l, Math.min(a, c) - 0.10f, 0, -0.34f, Math.max(a, c) + 0.10f, 0.035f, 0.34f, 24, 96, 40, 32);
                box(p, b, l, a, 0.03f, -0.155f, c, 2.95f, 0.155f, 0, 0, 12, 94);                        // the column
                box(p, b, l, a - 0.03f, 2.95f, -0.185f, c + 0.03f, 3.0f, 0.185f, 24, 32, 32, 16);
                float y = 0.10f + up;                                                                  // the carriage that rides on it
                box(p, b, l, i < 0 ? -1.70f : 1.50f, y, -0.20f, i < 0 ? -1.50f : 1.70f, y + 0.72f, 0.20f, 24, 0, 32, 32);
                box(p, b, l, i < 0 ? -1.72f : 1.68f, y + 0.72f, -0.03f, i < 0 ? -1.68f : 1.72f, 2.93f, 0.03f, 56, 0, 4, 64);        // the cable
            }
            box(p, b, l, 2.0f, 1.10f, -0.17f, 2.26f, 1.72f, 0.17f, 24, 64, 32, 32);                       // pump and motor
            box(p, b, l, 2.05f, 1.72f, -0.10f, 2.21f, 2.02f, 0.10f, 24, 32, 32, 16);
            box(p, b, l, 1.70f, 1.18f, 0.155f, 1.96f, 1.52f, 0.215f, 40, 48, 16, 16);                     // the buttons
            box(p, b, l, 1.70f, 1.18f, -0.215f, 1.96f, 1.52f, -0.155f, 40, 48, 16, 16);
        });
        for (int i = 0; i < 4; i++) {                                                                       // four arms, folded away along the posts or under the sills
            float side = i % 2 == 0 ? -1 : 1, end = i < 2 ? -1 : 1, px = side * 1.56f, pz = end * 0.13f, y = 0.16f + up, tx = side * Mth.lerp(k, 1.44f, s.padX), tz = Mth.lerp(k, end * 1.28f, i < 2 ? s.front : s.rear), dx = tx - px, dz = tz - pz, len = (float) Math.hypot(dx, dz), a = (float) Math.atan2(-dz, dx), top = Mth.lerp(k, 0.20f, Math.max(0.20f, s.under + 0.012f)) + up;
            ps.pushPose(); ps.translate(px, 0, pz); ps.mulPose(new Quaternionf().rotateY(a));
            out.submitCustomGeometry(ps, rt, (p, b) -> {
                box(p, b, l, -0.07f, y - 0.055f, -0.075f, 0.07f, y + 0.075f, 0.075f, 24, 32, 32, 16);
                box(p, b, l, 0.02f, y - 0.045f, -0.055f, Math.min(len, 0.72f), y + 0.045f, 0.055f, 24, 0, 32, 32);
                box(p, b, l, 0.10f, y - 0.033f, -0.04f, len, y + 0.033f, 0.04f, 24, 32, 32, 16);
                box(p, b, l, len - 0.035f, y, -0.035f, len + 0.035f, top - 0.03f, 0.035f, 56, 0, 4, 64);
                box(p, b, l, len - 0.09f, top - 0.035f, -0.09f, len + 0.09f, top, 0.09f, 24, 48, 16, 16);
            });
            ps.popPose();
        }
        boolean blink = ((int) (s.ageInTicks / 5) & 1) == 0; float r = s.moves ? 1f : s.up > 0.01f ? 0.95f : 0.2f, g = s.moves ? 0.62f : s.up > 0.01f ? 0.25f : 1f, bl = s.moves ? 0.08f : s.up > 0.01f ? 0.18f : 0.42f, w = s.moves && !blink ? 0.3f : 1;
        out.submitCustomGeometry(ps, RenderTypes.eyes(MonolithF35B.id("textures/block/canvas_white.png")), (p, b) -> {
            for (int i = -1; i <= 1; i += 2) for (int f = 0; f < 6; f++) {
                float x = i * 1.83f, h = 0.05f; float[][] q = {{-h, 0, -h, -h, 2 * h, -h, h, 2 * h, -h, h, 0, -h}, {-h, 0, h, h, 0, h, h, 2 * h, h, -h, 2 * h, h}, {-h, 0, -h, -h, 0, h, -h, 2 * h, h, -h, 2 * h, -h}, {h, 0, -h, h, 2 * h, -h, h, 2 * h, h, h, 0, h}, {-h, 2 * h, -h, -h, 2 * h, h, h, 2 * h, h, h, 2 * h, -h}, {-h, 0, -h, h, 0, -h, h, 0, h, -h, 0, h}};
                for (int j = 0; j < 4; j++) b.addVertex(p, x + q[f][j * 3], 3.0f + q[f][j * 3 + 1], q[f][j * 3 + 2]).setColor(r * w, g * w, bl * w, 1f).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(p, 0, 1, 0);
            }
        });
        ps.popPose();
        super.submit(s, ps, out, cam);
    }
}
