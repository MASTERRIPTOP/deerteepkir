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
    public static final class State extends BlockEntityRenderState { Identifier id; String says; int w, h, iw, ih; float turn; }
    public TvRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(OsBlocks.Caster c, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(c, s, pt, eye, o); s.id = null; s.says = null; if (!c.tv() || !c.on || !c.corner) return; Media.Station st = Os.station(c.station); if (st == null) return;
        Reel r = Cast.picture(st); s.id = r.id; s.iw = r.w; s.ih = r.h; s.w = c.wide; s.h = c.high; s.turn = -c.getBlockState().getValue(Army.FACING).toYRot(); if (r.id == null) { Tubes.One q = Tubes.ALL.get(c.station); if (q != null) s.says = Tubes.says(q); }
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.id == null || s.iw < 1) { if (s.says != null && s.w > 0) words(s, ps, out); return; } ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn));                      // the face looks along +z now, right is +x
        float e = 0.06f, x0 = -0.5f + e, y0 = e, w = s.w - 2 * e, h = s.h - 2 * e, k = Math.min(w / s.iw, h / s.ih), pw = s.iw * k, ph = s.ih * k, a = x0 + (w - pw) / 2, b = y0 + (h - ph) / 2, z = -0.5f + 2.8f / 16 + 0.004f;
        out.submitCustomGeometry(ps, RenderTypes.entityTranslucentEmissive(s.id), (po, buf) -> { put(po, buf, a, b, z, 0, 1); put(po, buf, a + pw, b, z, 1, 1); put(po, buf, a + pw, b + ph, z, 1, 0); put(po, buf, a, b + ph, z, 0, 0); });
        ps.popPose();
    }
    /** What is put on by a link takes a few seconds to come, and some links come to nothing: the screen says so itself. */
    private static void words(State s, PoseStack ps, SubmitNodeCollector out) {
        var font = net.minecraft.client.Minecraft.getInstance().font; var l = font.split(net.minecraft.network.chat.FormattedText.of(s.says), 120); float k = Math.min(s.h / 72f, s.w / 130f);
        ps.pushPose(); ps.translate(0.5, 0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(s.turn)); ps.translate(-0.5f + s.w / 2f, s.h / 2f + l.size() * 5 * k, -0.5f + 2.8f / 16 + 0.006f); ps.scale(k, -k, k);
        for (int i = 0; i < l.size(); i++) out.submitText(ps, -font.width(l.get(i)) / 2f, i * 10, l.get(i), false, net.minecraft.client.gui.Font.DisplayMode.NORMAL, 0xF000F0, 0xFFDCE8E2, 0, 0); ps.popPose();
    }
    private static void put(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float u, float w) { v.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(po, 0f, 0f, 1f); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 96; }
}
