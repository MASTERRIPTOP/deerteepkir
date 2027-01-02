package com.monolith.f35b.client.os;

import com.monolith.f35b.block.Army;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/** The film on a wall of panels: one picture over all of them. */
public final class TvRenderer implements BlockEntityRenderer<OsBlocks.Caster, TvRenderer.State> {
    public static final class State extends BlockEntityRenderState { Identifier id; String says, where; java.util.List<String> title; int w, h, iw, ih; float turn; }
    public TvRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(OsBlocks.Caster c, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(c, s, pt, eye, o); s.id = null; s.says = s.where = null; s.title = null; if (!c.tv() || !c.on || !c.corner) return; Media.Station st = Os.station(c.station); if (st == null) return;
        Reel r = Cast.picture(st); s.id = r.id; s.iw = r.w; s.ih = r.h; s.w = c.wide; s.h = c.high; s.turn = -c.getBlockState().getValue(Army.FACING).toYRot(); Tubes.One q = Tubes.ALL.get(c.station); if (q != null && q.card() && q.state.isEmpty()) { s.title = Tubes.lines(q.title, 190, 2); s.where = Tubes.lines(q.where(), 190, 1).stream().findFirst().orElse(""); } else if (r.id == null && q != null) s.says = Tubes.says(q);
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.id == null || s.iw < 1) { if (s.w > 0) { if (s.title != null) { ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn)); card(s, ps, out, -0.44f, 0.06f, s.w - 0.12f, s.h - 0.12f); ps.popPose(); } else if (s.says != null) words(s, ps, out); } return; } ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn));                      // the face looks along +z now, right is +x
        float e = 0.06f, x0 = -0.5f + e, y0 = e, w = s.w - 2 * e, h = s.h - 2 * e, k = Math.min(w / s.iw, h / s.ih), pw = s.iw * k, ph = s.ih * k, a = x0 + (w - pw) / 2, b = y0 + (h - ph) / 2, z = -0.5f + 2.8f / 16 + 0.004f;
        out.submitCustomGeometry(ps, RenderTypes.entityTranslucentEmissive(s.id), (po, buf) -> { put(po, buf, a, b, z, 0, 1); put(po, buf, a + pw, b, z, 1, 1); put(po, buf, a + pw, b + ph, z, 1, 0); put(po, buf, a, b + ph, z, 0, 0); });
        if (s.title != null) card(s, ps, out, a, b, pw, ph);
        ps.popPose();
    }
    /** What is put on by a link takes a few seconds to come, and some links come to nothing: the screen says so itself. */
    private static void words(State s, PoseStack ps, SubmitNodeCollector out) {
        var font = net.minecraft.client.Minecraft.getInstance().font; var l = font.split(net.minecraft.network.chat.FormattedText.of(s.says), 120); float k = Math.min(s.h / 72f, s.w / 130f);
        ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn)); ps.translate(-0.5f + s.w / 2f, s.h / 2f + l.size() * 5 * k, -0.5f + 2.8f / 16 + 0.006f); ps.scale(k, -k, k);
        for (int i = 0; i < l.size(); i++) out.submitText(ps, -font.width(l.get(i)) / 2f, i * 10, l.get(i), false, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0xF000F0, 0xFFDCE8E2, 0, 0); ps.popPose();
    }
    /** Over the cover of a film that stays where it is: what it is called, who shows it, and that a touch leads there. */
    private static void card(State s, PoseStack ps, SubmitNodeCollector out, float a, float b, float pw, float ph) {
        var font = net.minecraft.client.Minecraft.getInstance().font; float k = Math.min(0.42f * ph / 48, pw / 200); java.util.List<String> l = new java.util.ArrayList<>(s.title); int head = l.size(); l.add(s.where); l.add(Os.L("Нажми, и откроется у тебя", "Touch it, and it opens for you")); float z = -0.5f + 2.8f / 16 + 0.007f;
        ps.pushPose(); ps.translate(a + pw / 2, b + 0.21f * ph + l.size() * 5.5f * k, z); ps.scale(k, -k, k);
        for (int i = 0; i < l.size(); i++) out.submitText(ps, -font.width(l.get(i)) / 2f, i * 11, net.minecraft.network.chat.Component.literal(l.get(i)).getVisualOrderText(), false, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0xF000F0, i < head ? 0xFFFFFFFF : i == head ? 0xFFB4C0BC : 0xFF000000 | Os.accent(), 0, 0);
        ps.popPose(); float x = a + pw / 2, y = b + 0.71f * ph, r = Math.min(0.13f * ph, 0.1f * pw), q = -0.5f + 2.8f / 16;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(WHITE), (po, v) -> { sign(po, v, x, y, q + 0.0065f, r * 1.34f, 0.05f); sign(po, v, x, y, q + 0.0085f, r, 1f); });
    }
    private static final Identifier WHITE = com.monolith.f35b.MonolithF35B.id("textures/misc/white.png");
    /** The sign that says: a film. Three corners, drawn and not written: the game's own letter for it looks like a pin. */
    private static void sign(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float r, float c) { float[][] p = {{-0.5f, -0.87f}, {1f, 0f}, {-0.5f, 0.87f}, {-0.5f, 0.87f}}; for (float[] o : p) v.addVertex(po, x + r * o[0], y + r * o[1], z).setColor(c, c, c, 1f).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(po, 0f, 1f, 0f); }
    private static void put(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float u, float w) { v.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(po, 0f, 0f, 1f); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 96; }
}
