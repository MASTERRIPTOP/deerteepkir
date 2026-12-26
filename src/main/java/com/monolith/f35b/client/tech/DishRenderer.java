package com.monolith.f35b.client.tech;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.tech.Radar;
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
import net.minecraft.world.phys.Vec3;

/** The aerial of a radar station: a curved mirror of five panels with its horn in front, going round once in four seconds. All stations turn together, by the clock of the world. */
public final class DishRenderer implements BlockEntityRenderer<Radar.Dish, DishRenderer.State> {
    public static final class State extends BlockEntityRenderState { float turn; int light; }
    private static final Identifier SKIN = MonolithF35B.id("textures/entity/radar_dish.png");
    public DishRenderer(BlockEntityRendererProvider.Context c) { }
    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(Radar.Dish d, State s, float pt, Vec3 eye, ModelFeatureRenderer.CrumblingOverlay o) {
        BlockEntityRenderer.super.extractRenderState(d, s, pt, eye, o);
        s.turn = (d.getLevel().getGameTime() % 80 + pt) * 4.5f; s.light = LevelRenderer.getLightColor(d.getLevel(), d.getBlockPos().above());
    }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ps.pushPose(); ps.translate(0.5, 1.0, 0.5); ps.mulPose(Axis.YP.rotationDegrees(-s.turn));
        int light = s.light;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SKIN), (po, b) -> {
            box(po, b, -0.13f, 0f, -0.13f, 0.13f, 0.22f, 0.13f, 0, 8, 8, 16, light);                      // the head it turns on
            box(po, b, -0.035f, 0.22f, -0.035f, 0.035f, 0.62f, 0.035f, 8, 8, 10, 16, light);              // a short post
            box(po, b, -0.02f, 0.55f, -0.62f, 0.02f, 0.60f, 0f, 8, 8, 10, 16, light);                     // the arm of the horn
            box(po, b, -0.07f, 0.50f, -0.70f, 0.07f, 0.66f, -0.60f, 10, 8, 16, 14, light);                // the horn
        });
        for (int i = -2; i <= 2; i++) {                                                                   // the mirror: five panels on an arc, leaning back a little
            ps.pushPose(); ps.translate(0, 0.60f, 0.10f); ps.mulPose(Axis.YP.rotationDegrees(i * 17f)); ps.translate(0, 0, 0.14f); ps.mulPose(Axis.XP.rotationDegrees(-8f));
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SKIN), (po, b) -> box(po, b, -0.20f, -0.42f, -0.02f, 0.20f, 0.42f, 0.02f, 0, 0, 8, 8, light));
            ps.popPose();
        }
        ps.popPose();
    }
    /** One piece of the picture, sixteen by sixteen, on every face. */
    private static void box(PoseStack.Pose po, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, int u0, int v0, int u1, int v1, int light) {
        float a = u0 / 16f, c = v0 / 16f, d = u1 / 16f, e = v1 / 16f;
        quad(po, b, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, a, c, d, e, 0, 1, 0, light); quad(po, b, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, a, c, d, e, 0, -1, 0, light);
        quad(po, b, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, a, c, d, e, 0, 0, 1, light); quad(po, b, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, a, c, d, e, 0, 0, -1, light);
        quad(po, b, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, a, c, d, e, 1, 0, 0, light); quad(po, b, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, a, c, d, e, -1, 0, 0, light);
    }
    private static void quad(PoseStack.Pose po, VertexConsumer b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1, float nx, float ny, float nz, int light) {
        put(po, b, ax, ay, az, u0, v0, nx, ny, nz, light); put(po, b, bx, by, bz, u0, v1, nx, ny, nz, light); put(po, b, cx, cy, cz, u1, v1, nx, ny, nz, light); put(po, b, dx, dy, dz, u1, v0, nx, ny, nz, light);
    }
    private static void put(PoseStack.Pose po, VertexConsumer b, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light) {
        b.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz);
    }
    @Override public boolean shouldRenderOffScreen() { return true; }
    @Override public int getViewDistance() { return 160; }
}
