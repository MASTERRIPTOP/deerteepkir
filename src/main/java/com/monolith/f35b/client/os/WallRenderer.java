package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.os.Walls;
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
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Pictures over any number of blocks, and doors that slide into the wall together with what is painted on them. */
public final class WallRenderer implements BlockEntityRenderer<Walls.Panel, WallRenderer.State> {
    public static final class State extends BlockEntityRenderState { boolean on, gate, glow; int w, h, fit, frame, style, mode; float turn, open; int[] light; Identifier pic; int iw, ih; }
    public WallRenderer(BlockEntityRendererProvider.Context c) { }
    /** Every tick of every panel that is near. */
    static void tick(Walls.Panel p) {
        long t = p.getLevel().getGameTime(); if ((t + p.getBlockPos().asLong()) % 10 == 0 || p.wide == 0) p.measure(); if (!p.gate()) return;
        p.openOld = p.open; float to = p.getBlockState().getValue(Walls.OPEN) ? 1 : 0, v = 1f / (9 + 2f * Math.max(p.wide, p.high)); p.open = to > p.open ? Math.min(to, p.open + v) : Math.max(to, p.open - v);
    }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(Walls.Panel p, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(p, s, pt, eye, o); s.on = p.corner; if (!s.on) return; var t = p.set; Direction f = p.getBlockState().getValue(Army.FACING), r = f.getCounterClockWise();
        s.gate = p.gate(); s.w = p.wide; s.h = p.high; s.fit = t.getIntOr("fit", 0); s.frame = t.getIntOr("frame", 0); s.style = Math.min(Gallery.STYLES.length - 1, t.getIntOr("style", 0)); s.mode = t.getIntOr("mode", 0); s.glow = t.getBooleanOr("glow", false); s.turn = -f.toYRot(); s.open = Mth.lerp(pt, p.openOld, p.open);
        s.light = new int[s.w * s.h]; for (int y = 0; y < s.h; y++) for (int x = 0; x < s.w; x++) s.light[y * s.w + x] = LevelRenderer.getLightColor(p.getLevel(), p.getBlockPos().relative(r, x).above(y));
        String[] pics = p.pics(); s.pic = null; if (pics.length == 0) return; int k = pics.length == 1 ? 0 : (int) (p.getLevel().getGameTime() / (20L * Math.max(2, t.getIntOr("sec", 8))) % pics.length); Pics.Pic q = Pics.sent(pics[k]); if (q != null && q.id != null) { s.pic = q.id; s.iw = q.w; s.ih = q.h; }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.on || s.light == null) return; ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn)); ps.translate(-0.5, 0, 0);                    // x to the right from 0 to w, the face looks along +z
        if (s.gate) gate(s, ps, out); else poster(s, ps, out);
        ps.popPose();
    }
    /** The part of the picture that is seen: where it lies and what of it. */
    private static float[] place(State s, float m) {
        float w = s.w - 2 * m, h = s.h - 2 * m; if (s.fit == 2) return new float[]{m, m, m + w, m + h, 0, 0, 1, 1}; float a = s.iw / (float) s.ih, b = w / h;
        if (s.fit == 1) { float u = a > b ? b / a : 1, v = a > b ? 1 : a / b; return new float[]{m, m, m + w, m + h, (1 - u) / 2, (1 - v) / 2, (1 + u) / 2, (1 + v) / 2}; }
        float pw = a > b ? w : h * a, ph = a > b ? w / a : h; return new float[]{m + (w - pw) / 2, m + (h - ph) / 2, m + (w + pw) / 2, m + (h + ph) / 2, 0, 0, 1, 1};
    }
    private static void poster(State s, PoseStack ps, SubmitNodeCollector out) {
        float z = -0.5f + 1f / 16; float m = s.frame > 0 ? 0.06f : 0;
        if (s.pic != null) out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(MonolithF35B.id("textures/block/gate_dark.png")), (po, b) -> { for (int y = 0; y < s.h; y++) for (int x = 0; x < s.w; x++) quad(po, b, x, y, z + 0.002f, x + 1, y, z + 0.002f, x + 1, y + 1, z + 0.002f, x, y + 1, z + 0.002f, 0.40f, 0.10f, 0.42f, 0.12f, 0, 1, 0, s.light[y * s.w + x], 0.35f, 0.35f, 0.35f); });
        if (s.pic != null) { float[] q = place(s, m); var type = s.glow ? RenderTypes.entityTranslucentEmissive(s.pic) : RenderTypes.entityTranslucent(s.pic); out.submitCustomGeometry(ps, type, (po, b) -> sheet(s, po, b, q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7], 0, 0, 0, s.w, 0, s.h, z + 0.008f, 1, s.glow)); }
        if (s.frame > 0) {
            Identifier t = MonolithF35B.id("textures/block/gate_" + (s.frame == 1 ? "wood" : s.frame == 3 ? "dark" : "steel") + ".png"); float r = 1, g = s.frame == 2 ? 0.80f : 1, bl = s.frame == 2 ? 0.34f : 1, d = 0.035f;
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(t), (po, b) -> { for (float[] e : new float[][]{{0, 0, s.w, m}, {0, s.h - m, s.w, s.h}, {0, m, m, s.h - m}, {s.w - m, m, s.w, s.h - m}}) bar(s, po, b, e[0], e[1], e[2], e[3], z, z + d, r, g, bl); });
        }
    }
    private static int light(State s, float x, float y) { return s.light[Mth.clamp((int) y, 0, s.h - 1) * s.w + Mth.clamp((int) x, 0, s.w - 1)]; }
    private static void bar(State s, PoseStack.Pose po, VertexConsumer v, float x0, float y0, float x1, float y1, float z0, float z1, float r, float g, float b) {
        int n = Math.max(1, Math.round(Math.max(x1 - x0, y1 - y0))); boolean wide = x1 - x0 > y1 - y0;
        for (int i = 0; i < n; i++) {
            float a0 = wide ? x0 + (x1 - x0) * i / n : x0, a1 = wide ? x0 + (x1 - x0) * (i + 1) / n : x1, b0 = wide ? y0 : y0 + (y1 - y0) * i / n, b1 = wide ? y1 : y0 + (y1 - y0) * (i + 1) / n; int l = light(s, (a0 + a1) / 2, (b0 + b1) / 2); float q = 0.2f;
            quad(po, v, a0, b0, z1, a1, b0, z1, a1, b1, z1, a0, b1, z1, 0.3f, 0.3f, 0.3f + q, 0.3f + q, 0, 0, 1, l, r, g, b); quad(po, v, a0, b1, z1, a1, b1, z1, a1, b1, z0, a0, b1, z0, 0.3f, 0.3f, 0.5f, 0.35f, 0, 1, 0, l, r, g, b); quad(po, v, a0, b0, z0, a1, b0, z0, a1, b0, z1, a0, b0, z1, 0.3f, 0.3f, 0.5f, 0.35f, 0, -1, 0, l, r, g, b);
            quad(po, v, a0, b0, z0, a0, b0, z1, a0, b1, z1, a0, b1, z0, 0.3f, 0.3f, 0.35f, 0.5f, -1, 0, 0, l, r, g, b); quad(po, v, a1, b0, z1, a1, b0, z0, a1, b1, z0, a1, b1, z1, 0.3f, 0.3f, 0.35f, 0.5f, 1, 0, 0, l, r, g, b);
        }
    }

    // ------------------------------------------------------------------ doors
    private static final float T = 0.125f, LIP = 0.12f;
    private static void gate(State s, PoseStack ps, SubmitNodeCollector out) {
        float e = s.open, k = e * e * (3 - 2 * e); Identifier t = MonolithF35B.id("textures/block/gate_" + Gallery.STYLES[s.style] + ".png");
        // leaves: from, to on the door itself, and how far they have moved
        float[][] leaf = s.mode == 1 ? new float[][]{{0, s.w, 0, k * (s.h - LIP)}} : s.mode == 2 ? new float[][]{{0, s.w, -k * (s.w - LIP), 0}} : new float[][]{{0, s.w / 2f, -k * (s.w / 2f - LIP), 0}, {s.w / 2f, s.w, k * (s.w / 2f - LIP), 0}};
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(t), (po, b) -> { for (float[] f : leaf) plate(s, po, b, f); });
        if (s.pic != null) { float[] q = place(s, 0.03f); out.submitCustomGeometry(ps, RenderTypes.entityTranslucent(s.pic), (po, b) -> { for (float[] f : leaf) { sheet(s, po, b, q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7], f[2], f[3], f[0], f[1], 0, s.h, T + 0.003f, 1, false); sheet(s, po, b, q[0], q[1], q[2], q[3], q[4], q[5], q[6], q[7], f[2], f[3], f[0], f[1], 0, s.h, -T - 0.003f, -1, false); } }); }
    }
    private static void plate(State s, PoseStack.Pose po, VertexConsumer v, float[] f) {
        float mx = f[2], my = f[3];
        for (int j = 0; j < s.h; j++) for (int i = (int) Math.floor(f[0]); i < f[1]; i++) {
            float a0 = Math.max(Math.max(i, f[0]) + mx, 0), a1 = Math.min(Math.min(i + 1, f[1]) + mx, s.w), b0 = Math.max(j + my, 0), b1 = Math.min(j + 1 + my, s.h); if (a1 - a0 < 1e-4 || b1 - b0 < 1e-4) continue;
            float u0 = a0 - mx - i, u1 = a1 - mx - i, v0 = 1 - (b1 - my - j), v1 = 1 - (b0 - my - j); int l = light(s, (a0 + a1) / 2, (b0 + b1) / 2);
            quad(po, v, a0, b0, T, a1, b0, T, a1, b1, T, a0, b1, T, u0, v0, u1, v1, 0, 0, 1, l, 1, 1, 1); quad(po, v, a1, b0, -T, a0, b0, -T, a0, b1, -T, a1, b1, -T, 1 - u1, v0, 1 - u0, v1, 0, 0, -1, l, 1, 1, 1);
            // the edges that can be seen
            if (i <= f[0]) quad(po, v, a0, b0, -T, a0, b0, T, a0, b1, T, a0, b1, -T, 0.05f, v0, 0.2f, v1, -1, 0, 0, l, 0.85f, 0.85f, 0.85f); if (i + 1 >= f[1]) quad(po, v, a1, b0, T, a1, b0, -T, a1, b1, -T, a1, b1, T, 0.05f, v0, 0.2f, v1, 1, 0, 0, l, 0.85f, 0.85f, 0.85f);
            if (j == 0) quad(po, v, a0, b0, -T, a1, b0, -T, a1, b0, T, a0, b0, T, u0, 0.05f, u1, 0.2f, 0, -1, 0, l, 0.7f, 0.7f, 0.7f); if (j == s.h - 1) quad(po, v, a0, b1, T, a1, b1, T, a1, b1, -T, a0, b1, -T, u0, 0.05f, u1, 0.2f, 0, 1, 0, l, 1, 1, 1);
        }
    }
    /** The picture at x0..x1, y0..y1 with its corners u0,v0..u1,v1, moved by mx,my together with the leaf l0..l1; cut to the opening and to blocks, each with its own light. */
    private static void sheet(State s, PoseStack.Pose po, VertexConsumer v, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float mx, float my, float l0, float l1, float h0, float h1, float z, int face, boolean glow) {
        for (int j = 0; j < s.h; j++) for (int i = 0; i < s.w; i++) {
            float a0 = Math.max(Math.max(x0, l0) + mx, i), a1 = Math.min(Math.min(x1, l1) + mx, i + 1), b0 = Math.max(Math.max(y0, h0) + my, j), b1 = Math.min(Math.min(y1, h1) + my, j + 1); if (a1 - a0 < 1e-4 || b1 - b0 < 1e-4) continue;
            float p0 = (a0 - mx - x0) / (x1 - x0), p1 = (a1 - mx - x0) / (x1 - x0), q0 = 1 - (b1 - my - y0) / (y1 - y0), q1 = 1 - (b0 - my - y0) / (y1 - y0); int l = glow ? 0xF000F0 : s.light[j * s.w + i];
            if (face > 0) quad(po, v, a0, b0, z, a1, b0, z, a1, b1, z, a0, b1, z, u0 + (u1 - u0) * p0, v0 + (v1 - v0) * q0, u0 + (u1 - u0) * p1, v0 + (v1 - v0) * q1, 0, 1, 0, l, 1, 1, 1);
            else quad(po, v, a1, b0, z, a0, b0, z, a0, b1, z, a1, b1, z, u0 + (u1 - u0) * (1 - p1), v0 + (v1 - v0) * q0, u0 + (u1 - u0) * (1 - p0), v0 + (v1 - v0) * q1, 0, 1, 0, l, 1, 1, 1);
        }
    }
    /** Lower left, lower right, upper right, upper left; the picture from u0,v0 above to u1,v1 below. */
    private static void quad(PoseStack.Pose po, VertexConsumer v, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int l, float r, float g, float b) { put(po, v, ax, ay, az, u0, v1, nx, ny, nz, l, r, g, b); put(po, v, bx, by, bz, u1, v1, nx, ny, nz, l, r, g, b); put(po, v, cx, cy, cz, u1, v0, nx, ny, nz, l, r, g, b); put(po, v, dx, dy, dz, u0, v0, nx, ny, nz, l, r, g, b); }
    private static void put(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float u, float w, float nx, float ny, float nz, int l, float r, float g, float b) { v.addVertex(po, x, y, z).setColor(r, g, b, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(po, nx, ny, nz); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 128; }
}
