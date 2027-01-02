package com.monolith.f35b.client.light;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Searchlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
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

/** The fork and the drum of a searchlight, turned the way it looks; and its light. */
public final class HeadRenderer implements BlockEntityRenderer<Searchlight.Head, HeadRenderer.State> {
    public static final class State extends BlockEntityRenderState { float yaw, pitch; boolean lit, big, free; double high; int light; }
    private static Identifier skin(String n) { return MonolithF35B.id("textures/block/" + n + ".png"); }
    private static final Identifier DRUM = skin("panel_olive"), FORK = skin("lamp_metal"), OFF = skin("search_off"), ON = skin("search_on");
    private static final int SIDES = 16;
    public HeadRenderer(BlockEntityRendererProvider.Context c) { }

    /** Every tick of the client: it swings, and if it burns its beam goes along. */
    public static void tick(Searchlight.Head h) {
        h.step(); var mc = Minecraft.getInstance(); if (!h.lit() || mc.player == null || mc.level == null) return; double far = mc.player.getEyePosition().distanceTo(h.eye()); boolean big = h.big(); if (far > (big ? 190 : 110)) return;
        double a = Math.toRadians(h.yawAt), b = Math.toRadians(h.pitchAt), x = -Math.sin(a) * Math.cos(b), y = -Math.sin(b), z = Math.cos(a) * Math.cos(b), out = big ? .62 : .38; Vec3 e = h.eye();
        Shine.search(h.getBlockPos(), big ? 130 : 56, big ? 6.5f : 10, 1f, .97f, .88f, big ? 3.4f : 2.2f, big ? 74 : 26, e.x + x * out, e.y + y * out, e.z + z * out, x, y, z);
    }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(Searchlight.Head h, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(h, s, pt, eye, o);
        s.yaw = Float.isNaN(h.yawAt) ? h.yaw : Mth.lerp(pt, h.yawWas, h.yawAt); s.pitch = Float.isNaN(h.yawAt) ? h.pitch : Mth.lerp(pt, h.pitchWas, h.pitchAt); s.lit = h.lit(); s.big = h.big(); s.free = h.free(); s.high = h.high(); s.light = LevelRenderer.getLightColor(h.getLevel(), h.getBlockPos().above());
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (!s.free) return; float k = s.big ? 1.72f : 1; int light = s.light; float h = (float) s.high / k;
        ps.pushPose(); ps.translate(.5, 0, .5); ps.scale(k, k, k); ps.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(FORK), (po, b) -> {
            box(po, b, -.10f, .06f, -.10f, .10f, .15f, .10f, light); box(po, b, -.43f, .13f, -.05f, .43f, .19f, .05f, light);                                                    // the pivot and the bar
            box(po, b, -.44f, .13f, -.05f, -.385f, h + .07f, .05f, light); box(po, b, .385f, .13f, -.05f, .44f, h + .07f, .05f, light);                                        // the two arms
            box(po, b, -.47f, h - .045f, -.045f, -.34f, h + .045f, .045f, light); box(po, b, .34f, h - .045f, -.045f, .47f, h + .045f, .045f, light);                            // the pins
        });
        ps.translate(0, h, 0); ps.mulPose(Axis.XP.rotationDegrees(s.pitch));
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(DRUM), (po, b) -> { tube(po, b, .315f, .315f, -.17f, .20f, light); tube(po, b, .345f, .345f, .20f, .27f, light); ring(po, b, .27f, .345f, .27f, 1, light); ring(po, b, .315f, .345f, .20f, -1, light); tube(po, b, .17f, .315f, -.27f, -.17f, light); ring(po, b, 0, .17f, -.27f, -1, light); });
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(FORK), (po, b) -> { box(po, b, -.06f, -.05f, -.33f, .06f, .05f, -.26f, light); for (int i = -1; i <= 1; i += 2) { box(po, b, i * .24f - .015f, -.02f, -.40f, i * .24f + .015f, .02f, -.17f, light); } box(po, b, -.255f, -.018f, -.42f, .255f, .018f, -.385f, light); for (int i = -1; i <= 1; i++) box(po, b, i * .13f - .008f, -.285f, .255f, i * .13f + .008f, .285f, .272f, light); });      // the box of the carbon, the handles, the bars before the glass
        int lens = s.lit ? LightTexture.FULL_BRIGHT : light; out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(s.lit ? ON : OFF), (po, b) -> ring(po, b, 0, .29f, .245f, 1, lens));
        if (s.lit) out.submitCustomGeometry(ps, RenderTypes.eyes(ON), (po, b) -> ring(po, b, 0, .29f, .250f, 1, LightTexture.FULL_BRIGHT));
        ps.popPose();
    }

    // ------------------------------------------------------------------ plain shapes
    private static void tube(PoseStack.Pose po, VertexConsumer b, float r0, float r1, float z0, float z1, int light) {
        for (int i = 0; i < SIDES; i++) { double a = 2 * Math.PI * i / SIDES, c = 2 * Math.PI * (i + 1) / SIDES, m = (a + c) / 2; float x0 = (float) Math.cos(a), y0 = (float) Math.sin(a), x1 = (float) Math.cos(c), y1 = (float) Math.sin(c), u0 = i / (float) SIDES, u1 = (i + 1) / (float) SIDES; quad(po, b, x0 * r0, y0 * r0, z0, x1 * r0, y1 * r0, z0, x1 * r1, y1 * r1, z1, x0 * r1, y0 * r1, z1, u0, 0, u1, 1, (float) Math.cos(m), (float) Math.sin(m), 0, light); }
    }
    private static void ring(PoseStack.Pose po, VertexConsumer b, float in, float outer, float z, int way, int light) {
        for (int i = 0; i < SIDES; i++) { double a = 2 * Math.PI * i / SIDES, c = 2 * Math.PI * (i + 1) / SIDES; float x0 = (float) Math.cos(a), y0 = (float) Math.sin(a), x1 = (float) Math.cos(c), y1 = (float) Math.sin(c), q = .5f / outer;
            put(po, b, x0 * in, y0 * in, z, .5f + x0 * in * q, .5f - y0 * in * q, 0, 0, way, light); put(po, b, x0 * outer, y0 * outer, z, .5f + x0 * .5f, .5f - y0 * .5f, 0, 0, way, light); put(po, b, x1 * outer, y1 * outer, z, .5f + x1 * .5f, .5f - y1 * .5f, 0, 0, way, light); put(po, b, x1 * in, y1 * in, z, .5f + x1 * in * q, .5f - y1 * in * q, 0, 0, way, light); }
    }
    private static void box(PoseStack.Pose po, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        quad(po, b, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 0, x1 - x0, z1 - z0, 0, 1, 0, light); quad(po, b, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, 0, x1 - x0, z1 - z0, 0, -1, 0, light);
        quad(po, b, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, x1 - x0, y1 - y0, 0, 0, 1, light); quad(po, b, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, x1 - x0, y1 - y0, 0, 0, -1, light);
        quad(po, b, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 0, 0, z1 - z0, y1 - y0, 1, 0, 0, light); quad(po, b, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, 0, 0, z1 - z0, y1 - y0, -1, 0, 0, light);
    }
    private static void quad(PoseStack.Pose po, VertexConsumer b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int light) {
        put(po, b, ax, ay, az, u0, v0, nx, ny, nz, light); put(po, b, bx, by, bz, u0, v1, nx, ny, nz, light); put(po, b, cx, cy, cz, u1, v1, nx, ny, nz, light); put(po, b, dx, dy, dz, u1, v0, nx, ny, nz, light);
    }
    private static void put(PoseStack.Pose po, VertexConsumer b, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light) { b.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz); }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 128; }
}
