package com.monolith.f35b.client.light;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.JetFire;
import com.monolith.f35b.client.mesh.Packs;
import com.monolith.f35b.client.os.Os;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The sun in the glass: a halo round it, rays, a ring, and the little panes of light that run through the middle of the picture to its other side. A hill, a roof or a cloud of rain puts it out. */
public final class Sun {
    private Sun() { }
    private static final RenderPipeline LIGHT = JetFire.pipe("sun_glass", BlendFunction.LIGHTNING, 0, false);
    private static final RenderType TYPE = RenderType.create("monolith_sun", RenderSetup.builder(LIGHT).withTexture("Sampler0", MonolithF35B.id("textures/misc/sun_glass.png")).useLightmap().createRenderSetup());
    private static final float FAR = 60;
    private static float seen, was;
    /** For the trials: how much of the sun is in sight just now. */
    public static float seen() { return seen; }

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            was = seen; float want = 0; if (mc.level != null && mc.player != null && Os.set.film > 0 && !Packs.inUse() && mc.level.dimensionType().hasSkyLight()) {
                float[] s = Gloss.sun(); if (s[1] > -0.04f) { Vec3 e = mc.gameRenderer.getMainCamera().position(), d = new Vec3(s[0], s[1], 0).normalize(); if (mc.level.clip(new ClipContext(e, e.add(d.scale(190)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player)).getType() == HitResult.Type.MISS) want = (1 - mc.level.getRainLevel(1)) * Mth.clamp((s[1] + 0.04f) / 0.1f, 0, 1); }
            } seen += (want - seen) * 0.34f; if (seen < 0.01f) seen = 0;
        });
    }
    public static void tell() { Packs.tell(LIGHT, "PARTICLES_TRANSLUCENT", "PARTICLES", "TEXTURED"); }

    /** One little picture of the four in the sheet, turned to the eye. */
    private static void one(VertexConsumer b, PoseStack.Pose p, Vector3f at, Vector3f r, Vector3f u, float half, int which, float turn, float cr, float cg, float cb, float a) {
        if (a < 0.004f) return; float u0 = (which & 1) * .5f, v0 = (which >> 1) * .5f, c = Mth.cos(turn) * half, s = Mth.sin(turn) * half;
        for (int k = 0; k < 4; k++) { float i = k == 0 || k == 3 ? -1 : 1, j = k < 2 ? -1 : 1, x = i * c - j * s, y = i * s + j * c; b.addVertex(p, at.x + r.x * x + u.x * y, at.y + r.y * x + u.y * y, at.z + r.z * x + u.z * y).setUv(u0 + (i + 1) * .25f, v0 + (1 - j) * .25f).setColor(cr, cg, cb, Math.min(1, a)).setLight(JetFire.FULL); }
    }
    public static void draw(WorldRenderContext c) {
        if (seen <= 0 && was <= 0 || c.consumers() == null || Os.set.film <= 0 || Packs.inUse()) return; Minecraft mc = Minecraft.getInstance(); var cam = mc.gameRenderer.getMainCamera(); float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true), on = Mth.lerp(pt, was, seen);
        float[] s = Gloss.sun(); Vector3f sun = new Vector3f(s[0], s[1], 0).normalize(), look = new Vector3f(0, 0, -1).rotate(cam.rotation()), r = new Vector3f(1, 0, 0).rotate(cam.rotation()), u = new Vector3f(0, 1, 0).rotate(cam.rotation()); float in = sun.dot(look); if (in < 0.35f) return;
        float low = Mth.clamp(1 - s[1] / 0.45f, 0, 1), cr = 1, cg = 0.95f - 0.36f * low, cb = 0.84f - 0.52f * low, near = Mth.clamp((in - 0.55f) / 0.43f, 0, 1), much = on * (Os.set.film > 1 ? 1 : 0.7f); near *= near;
        PoseStack ps = new PoseStack(); var pose = ps.last(); VertexConsumer b = c.consumers().getBuffer(TYPE); Vector3f at = new Vector3f(sun).mul(FAR);
        one(b, pose, at, r, u, FAR * 0.62f, 0, 0, cr, cg, cb, much * (0.20f + 0.34f * near)); one(b, pose, at, r, u, FAR * 0.42f, 1, 0.3f, cr, cg, cb, much * (0.10f + 0.42f * near)); one(b, pose, at, r, u, FAR * 0.40f, 2, 0, 1, 1, 1, much * 0.10f * near);
        // the line from the sun through the middle of the picture
        Vector3f mid = new Vector3f(look).mul(FAR / Math.max(0.35f, in) * in); float[][] g = {{0.55f, 0.035f, 1, 0.80f, 0.50f, 0.22f}, {0.82f, 0.075f, 0.60f, 0.90f, 1, 0.10f}, {1.18f, 0.030f, 0.50f, 1, 0.70f, 0.20f}, {1.45f, 0.110f, 1, 0.70f, 0.45f, 0.10f}, {1.78f, 0.055f, 0.65f, 0.75f, 1, 0.16f}, {2.15f, 0.170f, 1, 0.86f, 0.60f, 0.07f}};
        for (float[] q : g) { Vector3f o = new Vector3f(mid).sub(at).mul(q[0]).add(at); one(b, pose, o, r, u, FAR * q[1], 3, 0.2f, q[2], q[3], q[4], much * q[5] * near); }
    }
}
