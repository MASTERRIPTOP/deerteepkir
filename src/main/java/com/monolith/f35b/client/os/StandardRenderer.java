package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.Standard;
import com.monolith.f35b.block.Army;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A pole of eight metres with the flag of the country that holds the region; it goes up and comes down with the fight for it. */
public final class StandardRenderer implements BlockEntityRenderer<Standard.Mast, StandardRenderer.State> {
    public static final class State extends BlockEntityRenderState { float turn, lift, time; int light, rgb; boolean any; Identifier pic; float u0, v0, u1, v1; }
    private static final float TOP = 8.2f, W = 3.4f, H = 2.05f;
    private static final Identifier POLE = MonolithF35B.id("textures/block/gate_steel.png"), CLOTH = MonolithF35B.id("textures/block/canvas_white.png");
    public StandardRenderer(BlockEntityRendererProvider.Context c) { }
    /** Every tick: the flag moves a little towards where it belongs. */
    static void tick(Standard.Mast m) {
        String who = m.own.isEmpty() ? m.by : m.own; float to = who.isEmpty() ? 0 : m.own.isEmpty() ? m.prog : 1 - m.prog; if (m.lift < 0) { m.lift = m.liftOld = to; m.shown = who; return; } m.liftOld = m.lift;
        if (!who.equals(m.shown)) { m.lift = Math.max(0, m.lift - 0.05f); if (m.lift <= 0) { m.shown = who; m.liftOld = m.lift; } } else m.lift += Mth.clamp(to - m.lift, -0.02f, 0.02f);
    }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(Standard.Mast m, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(m, s, pt, eye, o); s.turn = -m.getBlockState().getValue(Army.FACING).toYRot(); s.lift = Mth.lerp(pt, m.liftOld, m.lift); s.time = m.getLevel().getGameTime() % 100000 + pt; s.light = LevelRenderer.getLightColor(m.getLevel(), m.getBlockPos().above(2)); Lands.Nation n = Lands.ALL.get(m.shown); s.any = n != null && s.lift > 0.01f; s.pic = null; if (n == null) return; s.rgb = n.rgb();
        Lands.Pic p = Lands.flag(m.shown); if (p != null) { s.pic = p.id(); s.u0 = (p.u() + 0.02f) / p.sw(); s.v0 = (p.v() + 0.02f) / p.sh(); s.u1 = (p.u() + p.w() - 0.02f) / p.sw(); s.v1 = (p.v() + p.h() - 0.02f) / p.sh(); }
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn));
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(POLE), (po, b) -> { for (int i = 0; i < 8; i++) box(po, b, 0.055f - i * 0.003f, i == 0 ? 0.5f : i, i + 1 + (i == 7 ? 0.2f : 0), s.light); box(po, b, 0.10f, TOP, TOP + 0.2f, s.light); });
        if (s.any) {
            float y1 = 1.2f + (TOP - 0.1f - H - 1.2f) * s.lift + H, r = s.pic == null ? (s.rgb >> 16 & 255) / 255f : 1, g = s.pic == null ? (s.rgb >> 8 & 255) / 255f : 1, bl = s.pic == null ? (s.rgb & 255) / 255f : 1, t = s.time * 0.16f; float u0 = s.pic == null ? 0 : s.u0, v0 = s.pic == null ? 0 : s.v0, u1 = s.pic == null ? 1 : s.u1, v1 = s.pic == null ? 1 : s.v1;
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(s.pic == null ? CLOTH : s.pic), (po, b) -> { int nx = 14, ny = 4; for (int side = 0; side < 2; side++) for (int j = 0; j < ny; j++) for (int i = 0; i < nx; i++) { float a = i / (float) nx, c = (i + 1) / (float) nx, d = j / (float) ny, e = (j + 1) / (float) ny; float[][] q = side == 0 ? new float[][]{{a, e}, {c, e}, {c, d}, {a, d}} : new float[][]{{c, e}, {a, e}, {a, d}, {c, d}}; for (float[] p : q) cloth(po, b, p[0], p[1], y1, t, side == 0 ? 1 : -1, u0 + (u1 - u0) * p[0], v0 + (v1 - v0) * p[1], s.light, r, g, bl); } });
        }
        ps.popPose();
    }
    private static void cloth(PoseStack.Pose po, VertexConsumer v, float a, float d, float top, float t, int side, float u, float w, int l, float r, float g, float b) {
        float x = 0.05f + a * W, k = 0.26f * Math.min(1, a * 1.6f), f = x * 2.1f - t + d * 0.7f, z = k * Mth.sin(f), slope = 2.1f * k * Mth.cos(f), n = Mth.sqrt(1 + slope * slope), shade = 0.86f + 0.14f * Mth.cos(f + 0.6f);
        v.addVertex(po, x * (1 - 0.04f * Math.abs(slope)), top - d * H - 0.10f * a * a, z + side * 0.004f).setColor(r * shade, g * shade, b * shade, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, -slope / n * side * 0.4f, 0.85f, side / n * 0.4f);
    }
    private static void box(PoseStack.Pose po, VertexConsumer v, float r, float y0, float y1, int l) {
        float[][] c = {{-r, -r}, {r, -r}, {r, r}, {-r, r}}; float[][] n = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}}; for (int i = 0; i < 4; i++) { float[] a = c[i], b = c[(i + 1) % 4]; put(po, v, b[0], y0, b[1], 0.3f, 0.9f, n[i], l); put(po, v, a[0], y0, a[1], 0.4f, 0.9f, n[i], l); put(po, v, a[0], y1, a[1], 0.4f, 0.1f, n[i], l); put(po, v, b[0], y1, b[1], 0.3f, 0.1f, n[i], l); }
        v.addVertex(po, -r, y1, -r).setColor(1f, 1f, 1f, 1f).setUv(0.3f, 0.3f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, 0, 1, 0); v.addVertex(po, -r, y1, r).setColor(1f, 1f, 1f, 1f).setUv(0.3f, 0.4f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, 0, 1, 0); v.addVertex(po, r, y1, r).setColor(1f, 1f, 1f, 1f).setUv(0.4f, 0.4f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, 0, 1, 0); v.addVertex(po, r, y1, -r).setColor(1f, 1f, 1f, 1f).setUv(0.4f, 0.3f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, 0, 1, 0);
    }
    private static void put(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float u, float w, float[] n, int l) { v.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, n[0], 0, n[1]); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 256; }
}
