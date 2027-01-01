package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The fire behind a jet as light and not as a thing: a white heart with the bright knots of the shock waves in it, an orange tail, a violet sheath at the mouth. From the
 * side one sees a painted picture of it that always turns to the eye round the axis of the pipe, from behind a few round ones one behind the other, so ten quads make a flame
 * and a phone can draw it. It is drawn after the water, or the sea would lie over it.
 */
public final class JetFire {
    private static final int MOMENTS = 8;
    /** What covers a little of what lies behind it, so that the orange stays orange before a bright sky, and what only adds its light. */
    private static final RenderPipeline COVER = pipe("jet_fire", BlendFunction.TRANSLUCENT, 0.65f, false), LIGHT = pipe("jet_light", BlendFunction.LIGHTNING, 0.5f, false);
    /** Thin cloud: white by day and dark at night, as the sky lights it. A shader pack has a way of its own there, which draws nothing thin, so with one the clouds are light as well. */
    private static final RenderPipeline CLOUD = pipe("jet_cloud", BlendFunction.TRANSLUCENT, 1, true);
    /** Leaves nothing but its depth: clouds are drawn later still, and those behind a flame are not to lie over it. */
    private static final RenderPipeline SHAPE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(MonolithF35B.id("pipeline/jet_shape")).withCull(false).withColorWrite(false).withDepthWrite(true).build();
    /** Light alone, a round one. */
    private static final RenderType SHINE = type("shine", LIGHT, "jetsoft"), GLOW = type("glow", LIGHT, "jetglow"), LAMP = type("lamp", LIGHT, "jetlamp");
    /** A shader pack throws away every dot that is thinner than a tenth: in the dark a lamp that looked at one stood in a disc with a sharp edge. Its picture there is as thick everywhere and only gets darker towards the edge; and it is wide, for small ones are taken for sparks of lava. */
    public static RenderType shine() { return Packs.inUse() ? GLOW : SHINE; }
    /** Lamps of machines: a point and a thin halo. A wide even patch becomes a ball under a shader pack, which makes light of light. */
    public static RenderType lamp() { return Packs.inUse() ? LAMP : SHINE; }
    private static final RenderType SIDE = type("side", COVER, "jetfire"), MOUTH = type("mouth", COVER, "jetmouth"), HULL = type("hull", SHAPE, "jetfire");
    private static final RenderType PUFF = type("puff", CLOUD, "jetsoft"), RIBBON = type("ribbon", CLOUD, "jetband"), LIT_PUFF = type("lit_puff", LIGHT, "jetsoft"), LIT_RIBBON = type("lit_ribbon", LIGHT, "jetramp");
    /** For the clouds and threads a wing leaves in the air. */
    public static RenderType puff() { return Packs.inUse() ? LIT_PUFF : PUFF; }
    /** Only the depth of it, so that a cloud that stands behind is not drawn over it. */
    private static final RenderType BANDS = type("bands", RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(MonolithF35B.id("pipeline/jet_edge")).withFragmentShader(MonolithF35B.id("core/jet")).withShaderDefine("HAZE", 1f).withShaderDefine("SOFT").withShaderDefine("CUT", 0.1f).withCull(false).withColorWrite(false).withDepthWrite(true).build(), "jetband");
    public static RenderType shape() { return BANDS; }
    /** With a shader pack how strong it is stands in the picture, from left to right: a pack paints a triangle in one colour, and a thread would look like a saw. */
    public static RenderType ribbon() { return Packs.inUse() ? LIT_RIBBON : RIBBON; }
    /** Coloured smoke is thick enough for a shader pack to draw it as what it is: a thing that covers what lies behind it. */
    public static RenderType stream() { return RIBBON; }
    public static RenderType billow() { return PUFF; }
    public static final int FULL = 0xF000F0, SKY = 0xF00000;

    /** @param haze how much of it is lost at the edge of what one sees */
    public static RenderPipeline pipe(String n, BlendFunction how, float haze, boolean soft) { var b = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET).withLocation(MonolithF35B.id("pipeline/" + n)).withFragmentShader(MonolithF35B.id("core/jet")).withShaderDefine("HAZE", haze).withBlend(how).withCull(false).withDepthWrite(false); if (soft) b.withShaderDefine("SOFT"); return b.build(); }
    private static RenderType type(String n, RenderPipeline p, String picture) { return RenderType.create("monolith_jet_" + n, RenderSetup.builder(p).withTexture("Sampler0", MonolithF35B.id("textures/misc/" + picture + ".png")).useLightmap().createRenderSetup()); }
    /** To a shader pack all of it is what floats in the air. */
    public static void tell() { for (RenderPipeline p : new RenderPipeline[]{COVER, LIGHT, CLOUD}) Packs.tell(p, "PARTICLES_TRANSLUCENT", "PARTICLES", "TEXTURED"); }

    /** A shader pack paints even light in the colour of its haze, and a shine far away would be a disc of haze: with one it is gone before that. */
    public static float reach(float far) { return !Packs.inUse() ? 1 : 1 - smooth((far / (net.minecraft.client.Minecraft.getInstance().options.getEffectiveRenderDistance() * 16f) - 0.28f) / 0.45f); }
    /** Nought at night, one by day: before a bright sky nobody sees a shine. */
    public static float day() { var l = net.minecraft.client.Minecraft.getInstance().level; if (l == null) return 0; double up = Math.sin(Math.floorMod(l.getDayTime(), 24000L) / 12000.0 * Math.PI); return smooth((float) (up + 0.12) / 0.55f) * (l.isRaining() ? 0.7f : 1); }

    // ------------------------------------------------------------------ how much it burns
    private static final Map<AircraftEntity, float[]> LEVEL = new WeakHashMap<>();
    /** Nought to one: it lights up within a third of a second and dies down a little slower. */
    static float burning(AircraftEntity e, float pt) {
        float[] l = LEVEL.computeIfAbsent(e, k -> new float[]{k.tickCount, 0, 0}); boolean on = e.vis[AircraftEntity.AB] >= 0.5f;
        for (int n = Math.min(12, Math.max(0, e.tickCount - (int) l[0])); n > 0; n--) { l[1] = l[2]; l[2] = on ? Math.min(1, l[2] + 0.17f) : Math.max(0, l[2] - 0.11f); }
        l[0] = e.tickCount; return l[1] + (l[2] - l[1]) * pt;
    }

    // ------------------------------------------------------------------ where it burns
    /** The mouth in the axes of the model, how wide it is and how long the flame. */
    public record Pipe(float x, float y, float z, float r, float len) { }
    private static final Map<ObjMesh.Part, Pipe> PIPES = new WeakHashMap<>();
    public static Pipe pipe(ObjMesh.Part p) {
        return PIPES.computeIfAbsent(p, q -> {
            Vector3f lo = new Vector3f(1e9f), hi = new Vector3f(-1e9f), v = new Vector3f(); for (int i = 0; i < q.pos.length; i += 3) { v.set(q.pos[i], q.pos[i + 1], q.pos[i + 2]); lo.min(v); hi.max(v); }
            float x = (lo.x + hi.x) / 2, y = (lo.y + hi.y) / 2, r = 0; for (int i = 0; i < q.pos.length; i += 3) if (q.pos[i + 2] < lo.z + 0.2f * (hi.z - lo.z)) r = Math.max(r, Math.max(Math.abs(q.pos[i] - x), Math.abs(q.pos[i + 1] - y)));
            return new Pipe(x, y, lo.z, r, hi.z - lo.z);
        });
    }
    private record Flame(PoseStack.Pose at, Vector3f eye, Pipe p, float much, float heat, boolean red, int seed) { }
    private static final List<Flame> NOW = new ArrayList<>();
    /** While the machine itself is drawn it says where its pipes are; the light is drawn later. */
    static void add(ObjMesh.Part p, PoseStack.Pose at, float much, float heat, boolean red, int seed) {
        if (much < 0.02f && heat < 0.05f || Packs.fromTheSun() || NOW.size() > 160) return;
        add(pipe(p), at, much, heat, red, seed);
    }
    /** The same for a mouth that is no part of a shape. */
    static void add(Pipe p, PoseStack.Pose at, float much, float heat, boolean red, int seed) {
        if (much < 0.02f && heat < 0.05f || Packs.fromTheSun() || NOW.size() > 160) return;
        Vector3f eye = new Matrix4f(at.pose()).invert().transformPosition(new Vector3f()); NOW.add(new Flame(at.copy(), eye, p, much, heat, red, seed));
    }

    // ------------------------------------------------------------------ the drawing
    private static VertexConsumer buf; private static PoseStack.Pose pose;
    private static void dot(float x, float y, float z, float u, float v, float r, float g, float b, float a) { buf.addVertex(pose, x, y, z).setUv(u, v).setColor(r, g, b, a).setLight(FULL); }
    private static float smooth(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }
    /** Along the axis, turned round it towards the eye. */
    private static void side(Flame f, float len, float wide, int moment, boolean over, float a) {
        Pipe p = f.p; float z0 = p.z - 0.05f * len, z1 = p.z + 1.05f * len, dx = f.eye.x - p.x, dy = f.eye.y - p.y, d = (float) Math.sqrt(dx * dx + dy * dy), far = (float) Math.sqrt(d * d + (f.eye.z - z0) * (f.eye.z - z0)), slant = d / Math.max(0.01f, far); a *= smooth((slant - 0.05f) / 0.35f); if (a < 0.03f || d < 1e-4f) return;
        float h = Math.max(1.55f * p.r * wide, far * 0.0011f), sx = -dy / d * h, sy = dx / d * h, v0 = moment / (float) MOMENTS, v1 = (moment + 1) / (float) MOMENTS, g = f.red ? 0.42f : 1, b = f.red ? 0.50f : 1; if (over) { float t = v0; v0 = v1; v1 = t; }
        dot(p.x - sx, p.y - sy, z0, 0, v0, 1, g, b, a); dot(p.x + sx, p.y + sy, z0, 0, v1, 1, g, b, a); dot(p.x + sx, p.y + sy, z1, 1, v1, 1, g, b, a); dot(p.x - sx, p.y - sy, z1, 1, v0, 1, g, b, a);
    }
    /** Across the pipe. */
    private static void across(Flame f, float z, float r, float turn, float cr, float cg, float cb, float a) {
        if (a < 0.03f) return; Pipe p = f.p; float c = (float) Math.cos(turn) * r * 1.3f, s = (float) Math.sin(turn) * r * 1.3f; if (f.red) { cg *= 0.42f; cb *= 0.50f; }
        dot(p.x - c + s, p.y - s - c, z, 0, 0, cr, cg, cb, a); dot(p.x + c + s, p.y + s - c, z, 1, 0, cr, cg, cb, a); dot(p.x + c - s, p.y + s + c, z, 1, 1, cr, cg, cb, a); dot(p.x - c - s, p.y - s + c, z, 0, 1, cr, cg, cb, a);
    }
    /** A shine that looks at the eye, a little in front of what shines. */
    private static void shine(Flame f, float z, float r, float cg, float cb, float a) {
        Pipe p = f.p; Vector3f to = new Vector3f(f.eye.x - p.x, f.eye.y - p.y, f.eye.z - z); float far = to.length(); if (far < 0.05f) return; to.div(far); r += far * 0.007f; float near = Math.min(far * 0.5f, p.r * 1.1f); a *= Math.min(1, far / (r * 1.4f)) * reach(far); if (a < 0.02f) return; if (f.red) { cg *= 0.45f; cb *= 0.6f; }
        Vector3f x = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), s = new Vector3f(x).cross(to).normalize().mul(r), t = new Vector3f(to).cross(s).normalize().mul(r); float ox = p.x + to.x * near, oy = p.y + to.y * near, oz = z + to.z * near, k = a = (float) Math.sqrt(a);
        dot(ox - s.x - t.x, oy - s.y - t.y, oz - s.z - t.z, 0, 0, k, cg * k, cb * k, a); dot(ox + s.x - t.x, oy + s.y - t.y, oz + s.z - t.z, 1, 0, k, cg * k, cb * k, a); dot(ox + s.x + t.x, oy + s.y + t.y, oz + s.z + t.z, 1, 1, k, cg * k, cb * k, a); dot(ox - s.x + t.x, oy - s.y + t.y, oz - s.z + t.z, 0, 1, k, cg * k, cb * k, a);
    }
    private static final float[] DEEP = {0.015f, 0.10f, 0.22f, 0.38f, 0.58f}, BROAD = {1.10f, 1.06f, 0.92f, 0.70f, 0.42f}, THICK = {0.95f, 0.60f, 0.50f, 0.45f, 0.40f};
    private static float length(Flame f, double t) { return f.p.len * (0.55f + 0.70f * f.much) * (1 + 0.05f * (float) Math.sin(t * 97 + f.seed) + 0.04f * (float) Math.sin(t * 171 + f.seed * 3)); }

    /** For the trials: how many pipes had fire in them in the last picture. */
    public static int seen;
    public static void draw(WorldRenderContext c) {
        seen = NOW.size(); if (NOW.isEmpty()) return; List<Flame> all = List.copyOf(NOW); NOW.clear(); var out = c.consumers(); if (out == null) return; double t = Util.getMillis() % 1000000 / 1000.0; int beat = (int) (t * 27); float dim = 1 - 0.68f * day();
        buf = out.getBuffer(shine()); for (Flame f : all) { pose = f.at; if (f.much > 0.02f) { float k = dim * f.much * (0.92f + 0.08f * (float) Math.sin(t * 61 + f.seed)); shine(f, f.p.z + 0.1f, f.p.r * 4.2f, 0.52f, 0.22f, 0.42f * k); shine(f, f.p.z + 0.34f * length(f, t), f.p.r * 2.8f + 0.16f * f.p.len, 0.44f, 0.15f, 0.26f * k); } }
        buf = out.getBuffer(SIDE); for (Flame f : all) if (f.much > 0.02f) { pose = f.at; int h = (beat + f.seed) * 0x9E3779B9; side(f, length(f, t), 0.94f + 0.06f * f.much, (h >>> 16) % MOMENTS, (h >>> 13 & 1) != 0, 0.35f + 0.62f * f.much); }
        buf = out.getBuffer(MOUTH);
        for (Flame f : all) {
            pose = f.at; Pipe p = f.p; float far = f.eye.distance(p.x, p.y, p.z), look = Math.abs(f.eye.z - p.z) / Math.max(0.01f, far), w = smooth((look - 0.06f) / 0.5f); if (w <= 0) continue;
            if (f.heat > 0.05f) across(f, p.z + 0.01f, p.r * 0.86f, 0, 1, 0.42f, 0.18f, 0.55f * f.heat * w);
            if (f.much > 0.02f) { float len = length(f, t); boolean back = f.eye.z > p.z; for (int j = 0, n = far > 260 ? 2 : DEEP.length; j < n; j++) { int i = back ? j : n - 1 - j; across(f, p.z + DEEP[i] * len, p.r * BROAD[i], (float) (beat * 1.7 + i * 2.1), 1, 1 - 0.05f * i, 1 - 0.10f * i, THICK[i] * (0.4f + 0.6f * f.much) * w); } }
        }
        if (!Packs.inUse()) { buf = out.getBuffer(HULL); for (Flame f : all) if (f.much > 0.3f) { pose = f.at; side(f, length(f, t), 0.9f, (beat + f.seed & 7), false, 0.19f); } }
    }
    private JetFire() { }
}
