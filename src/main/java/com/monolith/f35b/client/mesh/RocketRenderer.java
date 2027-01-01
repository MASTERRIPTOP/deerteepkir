package com.monolith.f35b.client.mesh;

import com.monolith.f35b.space.RocketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;

/** The rocket, section by section: how they come together on the pad, and in flight, by the clock, how it rises, leans over and sheds what it has burnt out. */
public class RocketRenderer extends EntityRenderer<RocketEntity, RocketRenderer.State> {
    public static class State extends EntityRenderState { public int parts, state; public double t; public final float[] comes = new float[6]; public int seed; }

    public RocketRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override public boolean shouldRender(RocketEntity e, Frustum f, double x, double y, double z) { return e.parts() != 0; }
    @Override public void extractRenderState(RocketEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.parts = e.parts(); s.state = e.state(); s.t = e.since(pt); s.seed = e.getId() * 31; for (int i = 0; i < 6; i++) s.comes[i] = Math.max(0, e.comes[i] - pt); if (s.state == RocketEntity.FLIES) s.lightCoords = 0xF000F0; }

    /** Where the engines are, across from the axis; how wide; how long the flame. */
    private static final float[][] BELLS = {{0, 0, .60f, 13}, {.65f, .65f, .32f, 6}, {-.65f, .65f, .32f, 6}, {-.65f, -.65f, .32f, 6}, {.65f, -.65f, .32f, 6}}, SIDES = {{1.591f, 1.591f, .55f, 9}, {-1.591f, 1.591f, .55f, 9}, {-1.591f, -1.591f, .55f, 9}, {1.591f, -1.591f, .55f, 9}};

    private static void emit(ObjMesh.Part p, PoseStack ps, SubmitNodeCollector out, RenderType rt, int light) { if (p != null) out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)); }
    private static void fire(PoseStack ps, float[] b, float y, float much, int seed) {
        ps.pushPose(); ps.mulPose(new Quaternionf().rotateX((float) (Math.PI / 2))); JetFire.add(new JetFire.Pipe(b[0], b[1], -y, b[2], b[3]), ps.last(), much, much, false, seed); ps.popPose();
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ObjMesh m = RigRenderer.mesh("rocket"); if (m.parts.isEmpty()) return; RenderType rt = com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture("rocket")); int light = s.lightCoords, k = s.parts;
        String load = (k & RocketEntity.EYE) != 0 ? "sat_eye" : (k & RocketEntity.LINK) != 0 ? "sat_link" : (k & RocketEntity.ROD) != 0 ? "sat_rod" : null; int bit = (k & RocketEntity.EYE) != 0 ? 3 : (k & RocketEntity.LINK) != 0 ? 4 : 5;
        if (s.state != RocketEntity.FLIES) {
            String[][] what = {{"eng", "s1"}, {"b0", "b1", "b2", "b3"}, {"s2"}}; for (int i = 0; i < 3; i++) if ((k & 1 << i) != 0) { ps.pushPose(); float c = s.comes[i] / 60; ps.translate(0, c * c * 7, 0); for (String n : what[i]) emit(m.get(n), ps, out, rt, light); ps.popPose(); }
            if (load != null) { float c = s.comes[bit] / 60; ps.pushPose(); ps.translate(0, c * c * 7, 0); emit(m.get(load), ps, out, rt, light); ps.popPose(); for (int h = 0; h < 2; h++) { ps.pushPose(); ps.translate(0, c * c * 7, (h == 0 ? 1 : -1) * Math.max(0, c - 0.15f) * 2.6f); emit(m.get("fair" + h), ps, out, rt, light); ps.popPose(); } }
            return;
        }
        double t = s.t - RocketEntity.HOLD, high = RocketEntity.height(t), off = RocketEntity.drift(t), lean = RocketEntity.lean(t); float lit = (float) Math.max(0, Math.min(1, (s.t + 8) / 20)), shake = t < 0 ? 0.03f * lit : t < 60 ? 0.02f : 0;
        boolean sides = t < RocketEntity.T_SIDE, core = t < RocketEntity.T_CORE, nose = t < RocketEntity.T_NOSE;
        ps.pushPose(); ps.translate(off + Math.sin(s.t * 2.9) * shake, high, Math.cos(s.t * 3.7) * shake); ps.mulPose(new Quaternionf().rotateZ((float) -lean));
        if (core) { emit(m.get("eng"), ps, out, rt, light); emit(m.get("s1"), ps, out, rt, light); for (int i = 0; i < BELLS.length; i++) fire(ps, BELLS[i], i == 0 ? .22f : .82f, lit, s.seed + i); }
        if (sides) for (int i = 0; i < 4; i++) { emit(m.get("b" + i), ps, out, rt, light); fire(ps, SIDES[i], 1.07f, lit, s.seed + 9 + i); }
        emit(m.get("s2"), ps, out, rt, light); if (!core) fire(ps, new float[]{0, 0, .50f, 9}, 15.1f, (float) Math.min(1, (t - RocketEntity.T_CORE) / 14), s.seed + 20);
        if (load != null) emit(m.get(load), ps, out, rt, light); if (nose) { emit(m.get("fair0"), ps, out, rt, light); emit(m.get("fair1"), ps, out, rt, light); }
        ps.popPose();
        // what has been shed goes on along its way and falls, turning over
        if (!sides) for (int i = 0; i < 4; i++) { float[] b = SIDES[i]; shed(ps, out, rt, light, m.get("b" + i), t, RocketEntity.T_SIDE, b[0] * 2.2, b[1] * 2.2, 8, 0.050 + i * 0.008, i * 1.57f); }
        if (!core) for (String n : new String[]{"eng", "s1"}) shed(ps, out, rt, light, m.get(n), t, RocketEntity.T_CORE, 0, 0.6, 8, 0.018, 0.6f);
        if (!nose) for (int h = 0; h < 2; h++) shed(ps, out, rt, light, m.get("fair" + h), t, RocketEntity.T_NOSE, 0, h == 0 ? 5 : -5, 26, 0.06, h * 3.1f);
    }
    /** @param vx metres a second it is pushed aside with  @param mid height of its middle in the model  @param spin radians a tick */
    private static void shed(PoseStack ps, SubmitNodeCollector out, RenderType rt, int light, ObjMesh.Part p, double t, double from, double vx, double vz, float mid, double spin, float turn) {
        double s = (t - from) / 20, y = RocketEntity.height(from) + RocketEntity.speed(from) * s - 4.9 * s * s + mid * (1 - Math.min(1, s * 0.2)); if (p == null || s > 14 || y < -4) return; double lean = RocketEntity.lean(from), v = RocketEntity.speed(from) * Math.sin(lean);
        ps.pushPose(); ps.translate(RocketEntity.drift(from) + (vx + v) * s, y, vz * s); ps.mulPose(new Quaternionf().rotateZ((float) -lean).rotateY(turn * (float) Math.min(1, s)).rotateX((float) (spin * (t - from)))); ps.translate(0, -mid, 0); emit(p, ps, out, rt, light); ps.popPose();
    }
}
