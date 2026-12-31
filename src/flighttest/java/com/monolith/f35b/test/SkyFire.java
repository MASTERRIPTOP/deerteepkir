package com.monolith.f35b.test;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.MeshRenderer;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.trailer.Film;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fire out of the pipes of an aircraft, drawn as light and not as a thing: a blue sheath, an orange tail, the bright knots of the shock waves and a glow round the
 * mouth. Its edges are soft from wherever it is looked at. For the film alone.
 */
final class SkyFire {
    private SkyFire() { }
    /** Where one flame begins in the axes of the model, how wide and how long it is, and the part it belongs to, which swings with the pipe. */
    private record Pipe(ObjMesh.Part part, String name, float x, float y, float z, float r, float len) { }
    private static final Map<String, List<Pipe>> PIPES = new HashMap<>(); private static final Map<String, Float> CG = new HashMap<>();
    /** Who burns now, and how much of it: nought to one. */
    static final Map<AircraftEntity, Float> LIT = new HashMap<>();
    /** Counts the moments of the film, so that a flame is not the same twice. */
    static volatile double time;
    static volatile int kind = 3;

    // ------------------------------------------------------------------ in which way it is drawn
    private static final Identifier WHITE = MonolithF35B.id("textures/block/canvas_white.png");
    static final String[] KINDS = {"EMISSIVE_ENTITIES", "BEACON_BEAM", "ENTITIES_TRANSLUCENT", "PARTICLES_TRANSLUCENT", "EMISSIVE_ENTITIES", "ENTITIES_TRANSLUCENT"};
    static final RenderPipeline[] PIPE = new RenderPipeline[KINDS.length]; private static final RenderType[] TYPE = new RenderType[KINDS.length + 1];
    static {
        TYPE[KINDS.length] = net.minecraft.client.renderer.rendertype.RenderTypes.lightning();
        for (int i = 0; i < KINDS.length; i++) {
            String n = KINDS[i]; boolean beam = n.equals("BEACON_BEAM"), dust = n.equals("PARTICLES_TRANSLUCENT"), own = n.equals("EMISSIVE_ENTITIES");
            var b = RenderPipeline.builder(beam ? RenderPipelines.BEACON_BEAM_SNIPPET : dust ? RenderPipelines.PARTICLE_SNIPPET : own ? RenderPipelines.ENTITY_EMISSIVE_SNIPPET : RenderPipelines.ENTITY_SNIPPET).withLocation(MonolithF35B.id("pipeline/film_fire_" + i)).withBlend(i < 4 ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT).withCull(false).withDepthWrite(false);
            if (!beam && !dust) b.withSampler("Sampler1"); PIPE[i] = b.build(); var s = RenderSetup.builder(PIPE[i]).withTexture("Sampler0", WHITE); if (!beam && !own) s.useLightmap(); if (!beam && !dust) s.useOverlay(); TYPE[i] = RenderType.create("monolith_film_fire_" + i, s.sortOnUpload().createRenderSetup());
        }
    }

    // ------------------------------------------------------------------ the pipes
    private static List<Pipe> pipes(AircraftEntity e, String key) {
        List<Pipe> l = PIPES.get(key); if (l != null) return l;
        l = new ArrayList<>();
        try {
            Object r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e); var m = MeshRenderer.class.getDeclaredMethod("mesh"); m.setAccessible(true); var f = MeshRenderer.class.getDeclaredField("cgHeight"); f.setAccessible(true); CG.put(key, f.getFloat(r));
            ObjMesh mesh = (ObjMesh) m.invoke(r); if (mesh.parts.isEmpty()) return l;                        // the key has not come yet
            for (ObjMesh.Part p : mesh.parts.values()) if (p.name.startsWith("flame")) {
                Vector3f lo = new Vector3f(1e9f), hi = new Vector3f(-1e9f); for (int i = 0; i < p.pos.length; i += 3) { Vector3f v = new Vector3f(p.pos[i], p.pos[i + 1], p.pos[i + 2]); lo.min(v); hi.max(v); }
                float cx = (lo.x + hi.x) / 2, cy = (lo.y + hi.y) / 2, w = 0; for (int i = 0; i < p.pos.length; i += 3) if (p.pos[i + 2] < lo.z + 0.2f * (hi.z - lo.z)) w = Math.max(w, Math.max(Math.abs(p.pos[i] - cx), Math.abs(p.pos[i + 1] - cy)));
                l.add(new Pipe(p, p.name, cx, cy, lo.z, w, hi.z - lo.z)); Sky.say(String.format(java.util.Locale.ROOT, "fire %s %s at %.2f %.2f %.2f, %.2f wide, %.2f long", key, p.name, cx, cy, lo.z, w * 2, hi.z - lo.z));
            }
        } catch (ReflectiveOperationException x) { Sky.say("WRONG: no pipes for " + key + ": " + x); }
        PIPES.put(key, l); return l;
    }

    // ------------------------------------------------------------------ the drawing
    private static final int SIDES = 32;
    private static VertexConsumer buf; private static PoseStack.Pose pose; private static Vector3f eye; private static float green = 1, blue = 1;
    private static void dot(float x, float y, float z, float r, float g, float b, float a) { buf.addVertex(pose, x, y, z).setColor(Math.min(1, r), Math.min(1, g * green), Math.min(1, b * blue), Math.max(0, Math.min(1, a))).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0); }
    /** A body of light round the axis of the pipe: at every place along it how wide it is and how bright. It is brightest where one looks through the most of it. */
    private static void body(Pipe p, float[] at, float[] wide, float[][] rgba, float wild, float soft) {
        int n = at.length; float[][][] v = new float[n][SIDES + 1][7];
        for (int i = 0; i < n; i++) {
            float z = p.z + at[i], r = Math.max(0.004f, p.r * wide[i]), slope = i == 0 ? (wide[0] - wide[1]) * p.r / (at[1] - at[0]) : (wide[i - 1] - wide[i]) * p.r / (at[i] - at[i - 1]);
            for (int k = 0; k <= SIDES; k++) {
                double a = k * 2 * Math.PI / SIDES; float c = (float) Math.cos(a), s = (float) Math.sin(a), j = r * (1 + wild * (float) (at[i] / p.len) * (float) (0.6 * Math.sin(k * 2 + time * 151 - at[i] * 5) + 0.4 * Math.sin(k * 3 - time * 233 + at[i] * 9)));
                float x = p.x + c * j, y = p.y + s * j; Vector3f normal = new Vector3f(c, s, slope).normalize(), look = new Vector3f(eye.x - x, eye.y - y, eye.z - z).normalize(); float face = Math.max((float) Math.pow(Math.abs(normal.dot(look)), soft), 0.9f * (float) Math.pow(Math.abs(look.z), 5));
                v[i][k] = new float[]{x, y, z, rgba[i][0], rgba[i][1] * (0.40f + 0.60f * Math.min(1, face * 1.3f)), rgba[i][2] * Math.min(1, face * 1.3f), rgba[i][3] <= 0 ? 0 : Math.max(THIN, rgba[i][3] * face)};
            }
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < SIDES; k++) { float[] a = v[i][k], b = v[i][k + 1], c = v[i + 1][k + 1], d = v[i + 1][k]; for (float[] q : new float[][]{a, b, c, d}) dot(q[0], q[1], q[2], q[3], q[4], q[5], q[6]); }
    }
    /** A round patch of light that always looks at the eye, or lies across the pipe. */
    private static void patch(float x, float y, float z, float r, boolean across, float cr, float cg, float cb, float middle, float edge) {
        Vector3f to = across ? new Vector3f(0, 0, 1) : new Vector3f(eye.x - x, eye.y - y, eye.z - z).normalize(), u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), a = new Vector3f(u).cross(to).normalize(), b = new Vector3f(to).cross(a).normalize();
        for (int ring = 0; ring < 3; ring++) { float r0 = r * ring / 3f, r1 = r * (ring + 1) / 3f, a0 = bell(ring / 3f, middle, edge), a1 = bell((ring + 1) / 3f, middle, edge);
            for (int k = 0; k < 16; k++) { double g = k * Math.PI / 8, h = (k + 1) * Math.PI / 8; float c0 = (float) Math.cos(g), s0 = (float) Math.sin(g), c1 = (float) Math.cos(h), s1 = (float) Math.sin(h);
                dot(x + (a.x * c0 + b.x * s0) * r0, y + (a.y * c0 + b.y * s0) * r0, z + (a.z * c0 + b.z * s0) * r0, cr, cg, cb, a0); dot(x + (a.x * c1 + b.x * s1) * r0, y + (a.y * c1 + b.y * s1) * r0, z + (a.z * c1 + b.z * s1) * r0, cr, cg, cb, a0);
                dot(x + (a.x * c1 + b.x * s1) * r1, y + (a.y * c1 + b.y * s1) * r1, z + (a.z * c1 + b.z * s1) * r1, cr, cg, cb, a1); dot(x + (a.x * c0 + b.x * s0) * r1, y + (a.y * c0 + b.y * s0) * r1, z + (a.z * c0 + b.z * s0) * r1, cr, cg, cb, a1); } }
    }
    private static float bell(float t, float middle, float edge) { return edge + (middle - edge) * (1 - t) * (1 - t); }

    /** The shader leaves out whatever is thinner than a tenth, and gives light of its own to what is red through and through. */
    private static final float THIN = 0.115f;
    private static void flame(Pipe p, float much) {
        float pulse = 1 + 0.05f * (float) Math.sin(time * 97) + 0.04f * (float) Math.sin(time * 171 + 1), L = p.len * (0.55f + 0.70f * much) * pulse, k = 0.45f + 0.55f * much; double was = time;
        for (int pass = 0; pass < 2; pass++) {
            time = was + pass * 0.37;
            // the mouth of the pipe, white hot
            for (int i = 0; i < 4; i++) disc(p.x, p.y, p.z + 0.02f + i * 0.02f, p.r * (0.95f - 0.17f * i), true, 1, 0.60f + 0.10f * i, 0.22f + 0.14f * i, 0.32f * k);
            // the tail
            body(p, new float[]{0, L * 0.10f, L * 0.30f, L * 0.60f, L}, new float[]{0.84f, 0.86f, 0.70f, 0.40f, 0.03f}, new float[][]{{1, 0.56f, 0.20f, 0.44f * k}, {1, 0.52f, 0.16f, 0.44f * k}, {1, 0.43f, 0.11f, 0.42f * k}, {1, 0.34f, 0.08f, 0.36f * k}, {1, 0.26f, 0.05f, 0.24f * k}}, 0.16f, 0.6f);
            // the heart of it
            body(p, new float[]{0, L * 0.14f, L * 0.36f, L * 0.60f}, new float[]{0.56f, 0.46f, 0.25f, 0.02f}, new float[][]{{1, 0.88f, 0.62f, 0.46f * k}, {1, 0.80f, 0.48f, 0.40f * k}, {1, 0.68f, 0.30f, 0.32f * k}, {1, 0.56f, 0.24f, 0.24f * k}}, 0.08f, 0.6f);
        }
        time = was;
        // the knots, each a little weaker than the one before
        float step = Math.min(p.r * 1.55f, L * 0.16f); for (int i = 0; i < 5; i++) { float z = step * (0.80f + i), w = 0.42f * (1 - 0.13f * i), a = 0.42f * (float) Math.pow(0.80, i) * k; if (z > L * 0.8f) break; body(p, new float[]{z - step * 0.42f, z - step * 0.12f, z + step * 0.10f, z + step * 0.46f}, new float[]{0.03f, w * 0.8f, w, 0.03f}, new float[][]{{1, 0.8f, 0.5f, THIN}, {1, 0.94f, 0.76f, a}, {1, 0.94f, 0.76f, a}, {1, 0.75f, 0.4f, THIN}}, 0, 0.4f); }
    }
    /** What glows round the fire and has no edge at all: a violet sheath at the pipe and an orange breath along the tail. */
    private static void halo(Pipe p, float much, Vector3f day) {
        float pulse = 1 + 0.05f * (float) Math.sin(time * 97) + 0.04f * (float) Math.sin(time * 171 + 1), L = p.len * (0.55f + 0.70f * much) * pulse, k = 0.45f + 0.55f * much;
        shell(p, new float[]{-0.02f, L * 0.08f, L * 0.20f, L * 0.36f, L * 0.56f}, new float[]{1.04f, 1.20f, 1.16f, 1.02f, 0.80f}, new float[][]{{0.40f, 0.42f, 1, 0.55f * k}, {0.44f, 0.38f, 1, 0.62f * k}, {0.62f, 0.34f, 1, 0.48f * k}, {0.86f, 0.34f, 0.70f, 0.26f * k}, {1, 0.36f, 0.30f, 0}}, 1.3f, day);
        shell(p, new float[]{0, L * 0.12f, L * 0.34f, L * 0.62f, L * 0.86f, L * 1.10f}, new float[]{1.10f, 1.45f, 1.40f, 1.12f, 0.80f, 0.40f}, new float[][]{{1, 0.42f, 0.16f, 0.10f * k}, {1, 0.42f, 0.14f, 0.34f * k}, {1, 0.38f, 0.10f, 0.40f * k}, {1, 0.32f, 0.07f, 0.34f * k}, {1, 0.26f, 0.05f, 0.20f * k}, {1, 0.22f, 0.04f, 0}}, 1.8f, day);
    }
    private static void shell(Pipe p, float[] at, float[] wide, float[][] rgba, float soft, Vector3f day) {
        int n = at.length; float[][][] v = new float[n][SIDES + 1][7];
        for (int i = 0; i < n; i++) { float z = p.z + at[i], r = p.r * wide[i]; for (int s = 0; s <= SIDES; s++) { double a = s * 2 * Math.PI / SIDES; float c = (float) Math.cos(a), d = (float) Math.sin(a), x = p.x + c * r, y = p.y + d * r; Vector3f look = new Vector3f(eye.x - x, eye.y - y, eye.z - z).normalize(); float face = Math.max((float) Math.pow(Math.abs(c * look.x + d * look.y), soft), 0.8f * (float) Math.pow(Math.abs(look.z), 6)); v[i][s] = new float[]{x, y, z, rgba[i][0], rgba[i][1], rgba[i][2], rgba[i][3] * face}; } }
        for (int i = 0; i < n - 1; i++) for (int s = 0; s < SIDES; s++) for (float[] q : new float[][]{v[i][s], v[i][s + 1], v[i + 1][s + 1], v[i + 1][s]}) { float a = Math.max(0, Math.min(1, q[6])), t = Math.max(THIN, a), m = a / t; buf.addVertex(pose, q[0], q[1], q[2]).setColor(Math.min(1, q[3] * m), Math.min(1, q[4] * m * green), Math.min(1, q[5] * m * blue), t).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(pose, day.x, day.y, day.z); }
    }
    /** A round patch of one thickness, across the pipe. */
    private static void disc(float x, float y, float z, float r, boolean across, float cr, float cg, float cb, float a) { int S = 18; for (int k = 0; k < S; k += 2) { float[] q = new float[6]; for (int j = 0; j < 3; j++) { double g = (k + j) * 2 * Math.PI / S; q[j * 2] = x + (float) Math.cos(g) * r; q[j * 2 + 1] = y + (float) Math.sin(g) * r; } dot(x, y, z, cr, cg, cb, a); dot(q[0], q[1], z, cr, cg, cb, a); dot(q[2], q[3], z, cr, cg, cb, a); dot(q[4], q[5], z, cr, cg, cb, a); } }

    // ------------------------------------------------------------------ mist, threads and flares
    /** A thread of mist: its places, newest first, in the world; how wide it is at both its ends; how thick. */
    record Thread3(V3[] p, float w0, float w1, float a) { }
    record Cone(V3 p, Quat q, float much, float size) { }
    /** A missile on its way, one of those that hang in the bay of this aircraft. */
    record Arrow(V3 p, Quat q, AircraftEntity of) { }
    static final List<Thread3> THREADS = new ArrayList<>(); static final List<float[]> PUFFS = new ArrayList<>(); static final List<Cone> CONES = new ArrayList<>(); static final List<V3[]> FLARES = new ArrayList<>(); static final List<Arrow> ARROWS = new ArrayList<>(); static final List<double[]> FLASHES = new ArrayList<>(); static final List<V3[]> PLATES = new ArrayList<>(); static volatile int plate;
    static volatile Vector3f sun = new Vector3f(0, 1, 0);
    private static Vector3f from(V3 p) { var c = Film.eye; return new Vector3f((float) (p.x - c.x), (float) (p.y - c.y), (float) (p.z - c.z)); }
    /** One corner of something that only adds light. How much of it there is stands in its thickness, down to what the shader still draws, and below that in its colour: the shader lays the colour of the
     * distance over whatever it draws, and over something thick that would stay as a disc with an edge even where there is no mist left. */
    private static void mote(Vector3f p, float r, float g, float b, float a, int light) { a = Math.max(0, Math.min(1, a)); float t = Math.max(THIN, a), k = a / t; buf.addVertex(pose, p.x, p.y, p.z).setColor(Math.min(1, r * k), Math.min(1, g * k), Math.min(1, b * k), t).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, sun.x, sun.y, sun.z); }
    /** The same way without its corners: three more places between every two. */
    static V3[] round(V3[] p) {
        int n = p.length; if (n < 3) return p; V3[] q = new V3[(n - 1) * 4 + 1];
        for (int i = 0; i < n - 1; i++) { V3 a = p[Math.max(0, i - 1)], b = p[i], c = p[i + 1], d = p[Math.min(n - 1, i + 2)]; for (int k = 0; k < 4; k++) { double t = k / 4.0, u = t * t, w = u * t; q[i * 4 + k] = a.mul(-0.5 * w + u - 0.5 * t).add(b.mul(1.5 * w - 2.5 * u + 1)).add(c.mul(-1.5 * w + 2 * u + 0.5 * t)).add(d.mul(0.5 * w - 0.5 * u)); } }
        q[q.length - 1] = p[n - 1]; return q;
    }
    /** What is right before the eye is not a wall: it thins out there. */
    private static float near(Vector3f p) { float d = Math.max(0, Math.min(1, (p.length() - 2.5f) / 13)); return 0.15f + 0.85f * d * d * (3 - 2 * d); }
    /** A band that always shows its flat side, thick in the middle and nothing at its edges. */
    private static void band(V3[] w, float w0, float w1, float a0, float r, float g, float b, float r1, float g1, float b1, int light) {
        int n = w.length; if (n < 2) return; Vector3f[] q = new Vector3f[n], side = new Vector3f[n]; for (int i = 0; i < n; i++) q[i] = from(w[i]);
        for (int i = 0; i < n; i++) { Vector3f d = new Vector3f(q[Math.max(0, i - 1)]).sub(q[Math.min(n - 1, i + 1)]); if (d.length() < 1e-4f) d.set(0, 1, 0); side[i] = d.cross(new Vector3f(q[i]).negate()); if (side[i].length() < 1e-5f) side[i].set(0, 1, 0); side[i].normalize(); }
        for (int i = 0; i < n - 1; i++) {
            float t0 = i / (n - 1f), t1 = (i + 1) / (n - 1f), h0 = w0 + (w1 - w0) * t0, h1 = w0 + (w1 - w0) * t1, a = a0 * (1 - t0) * (1 - t0 * 0.4f) * near(q[i]), e = a0 * (1 - t1) * (1 - t1 * 0.4f) * near(q[i + 1]);
            for (int k = -1; k <= 1; k += 2) { Vector3f o0 = new Vector3f(side[i]).mul(k * h0).add(q[i]), o1 = new Vector3f(side[i + 1]).mul(k * h1).add(q[i + 1]); mote(q[i], r + (r1 - r) * t0, g + (g1 - g) * t0, b + (b1 - b) * t0, a, light); mote(o0, r + (r1 - r) * t0, g + (g1 - g) * t0, b + (b1 - b) * t0, 0, light); mote(o1, r + (r1 - r) * t1, g + (g1 - g) * t1, b + (b1 - b) * t1, 0, light); mote(q[i + 1], r + (r1 - r) * t1, g + (g1 - g) * t1, b + (b1 - b) * t1, e, light); }
        }
    }
    /** A round soft cloud that looks at the eye. */
    private static void blob(Vector3f p, float r, float a, float cr, float cg, float cb, int light) {
        Vector3f to = new Vector3f(p).negate(); if (to.length() < 1e-3f) return; to.normalize(); Vector3f u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), x = new Vector3f(u).cross(to).normalize(), y = new Vector3f(to).cross(x).normalize(); int R = 4, S = 14; Vector3f[] d = new Vector3f[S + 1];
        for (int k = 0; k <= S; k++) { double g = k * 2 * Math.PI / S; d[k] = new Vector3f(x).mul((float) Math.cos(g)).add(new Vector3f(y).mul((float) Math.sin(g))); }
        for (int i = 0; i < R; i++) { float t0 = i / (float) R, t1 = (i + 1f) / R, a0 = a * (1 - t0 * t0) * (1 - t0 * t0), a1 = a * (1 - t1 * t1) * (1 - t1 * t1); for (int k = 0; k < S; k++) { mote(new Vector3f(d[k]).mul(r * t0).add(p), cr, cg, cb, a0, light); mote(new Vector3f(d[k + 1]).mul(r * t0).add(p), cr, cg, cb, a0, light); mote(new Vector3f(d[k + 1]).mul(r * t1).add(p), cr, cg, cb, a1, light); mote(new Vector3f(d[k]).mul(r * t1).add(p), cr, cg, cb, a1, light); } }
    }
    /** The burning thing itself: small, red through and through, so that the shader makes it shine. */
    private static void spark(Vector3f p, float r, float g, float b, float a) {
        Vector3f to = new Vector3f(p).negate(); if (to.length() < 1e-3f) return; to.normalize(); Vector3f u = Math.abs(to.y) > 0.95f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), x = new Vector3f(u).cross(to).normalize(), y = new Vector3f(to).cross(x).normalize(); int S = 10;
        for (int k = 0; k < S; k += 2) { Vector3f[] e = new Vector3f[4]; e[0] = p; for (int j = 0; j < 3; j++) { double h = (k + j) * 2 * Math.PI / S; e[j + 1] = new Vector3f(x).mul((float) Math.cos(h) * r).add(new Vector3f(y).mul((float) Math.sin(h) * r)).add(p); } for (Vector3f q : e) buf.addVertex(pose, q.x, q.y, q.z).setColor(1f, g, b, a).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL).setNormal(pose, 0, 1, 0); }
    }
    /** The cone of cloud about something that comes close to the sound: a thin skin, seen best where one looks along it, and torn off sharply behind. */
    private static void cone(Cone c) {
        float[] z = {3.4f, 1.6f, -0.4f, -2.6f, -4.6f, -5.4f}, r = {1.1f, 2.6f, 4.2f, 5.7f, 6.7f, 7.0f}, a = {0, 0.30f, 0.42f, 0.50f, 0.42f, 0}; int S = 30, n = z.length; Vector3f[][] v = new Vector3f[n][S + 1]; float[][] w = new float[n][S + 1];
        for (int i = 0; i < n; i++) for (int k = 0; k <= S; k++) {
            double g = k * 2 * Math.PI / S, j = 1 + 0.035 * Math.sin(k * 3 + time * 60 + i) + 0.03 * Math.sin(k * 5 - time * 83); V3 at = c.p.add(c.q.rot(new V3(Math.cos(g) * r[i] * j * c.size, Math.sin(g) * r[i] * 0.82 * j * c.size, -z[i] * c.size))), nn = c.q.rot(new V3(Math.cos(g), Math.sin(g), -0.65)).norm(); Vector3f q = from(at), look = new Vector3f(q).negate().normalize();
            float face = Math.abs((float) (nn.x * look.x + nn.y * look.y + nn.z * look.z)); v[i][k] = q; w[i][k] = a[i] * c.much * (0.16f + 1.0f * (1 - face) * (1 - face)) * (float) (0.85 + 0.15 * Math.sin(k * 7 + time * 40));
        }
        for (int i = 0; i < n - 1; i++) for (int k = 0; k < S; k++) { mote(v[i][k], 1, 1, 1, w[i][k], SKY); mote(v[i][k + 1], 1, 1, 1, w[i][k + 1], SKY); mote(v[i + 1][k + 1], 1, 1, 1, w[i + 1][k + 1], SKY); mote(v[i + 1][k], 1, 1, 1, w[i + 1][k], SKY); }
    }
    private static final int SKY = 0xF00000, FULL = 0xF000F0;
    static void clear() { THREADS.clear(); PUFFS.clear(); CONES.clear(); FLARES.clear(); ARROWS.clear(); FLASHES.clear(); PLATES.clear(); LIT.clear(); }
    private static void air(WorldRenderContext c) {
        PoseStack ps = new PoseStack(); if (c.matrices() != null) ps = c.matrices(); ps.pushPose();
        if (!THREADS.isEmpty() || !PUFFS.isEmpty() || !CONES.isEmpty() || !FLARES.isEmpty() || !FLASHES.isEmpty()) c.commandQueue().order(1).submitCustomGeometry(ps, TYPE[2], (po, b) -> { buf = b; pose = po;
            for (Thread3 t : THREADS) band(t.p, t.w0, t.w1, t.a, 1, 1, 1, 1, 1, 1, SKY); for (float[] q : PUFFS) blob(from(new V3(q[0], q[1], q[2])), q[3], q[4], 1, 1, 1, SKY); for (Cone k : CONES) cone(k);
            for (V3[] f : FLARES) { band(f, 0.10f, 0.70f, 0.60f, 1, 0.94f, 0.86f, 0.95f, 0.95f, 1, SKY); Vector3f p = from(f[0]); float k = 0.84f + 0.16f * (float) Math.sin(time * 130 + f[0].x * 9); blob(p, 2.3f * k, 0.55f, 1, 0.50f, 0.20f, FULL); blob(p, 0.9f * k, 0.9f, 1, 0.72f, 0.42f, FULL); }
            for (double[] h : FLASHES) blob(from(new V3(h[0], h[1], h[2])), (float) h[3] * 3.2f, 0.5f, 1, 0.56f, 0.22f, FULL); });
        if (!FLARES.isEmpty() || !FLASHES.isEmpty()) c.commandQueue().order(2).submitCustomGeometry(ps, TYPE[3], (po, b) -> { buf = b; pose = po;
            for (V3[] f : FLARES) { Vector3f p = from(f[0]); float k = 0.84f + 0.16f * (float) Math.sin(time * 130 + f[0].x * 9); spark(p, 0.34f * k, 0.60f, 0.28f, 0.7f); spark(p, 0.24f * k, 0.84f, 0.56f, 1); spark(p, 0.17f * k, 0.94f, 0.76f, 1); }
            for (double[] h : FLASHES) { Vector3f p = from(new V3(h[0], h[1], h[2])); float w = (float) h[3]; spark(p, w, 0.52f, 0.18f, 0.5f); spark(p, w * 0.7f, 0.74f, 0.36f, 0.7f); spark(p, w * 0.4f, 0.94f, 0.72f, 1); } });
        ps.popPose();
    }

    private static void arrows(WorldRenderContext c) {
        for (Arrow w : ARROWS) try {
            Object r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(w.of); var m = MeshRenderer.class.getDeclaredMethod("mesh"); m.setAccessible(true); var t = MeshRenderer.class.getDeclaredField("texId"); t.setAccessible(true); ObjMesh.Part part = ((ObjMesh) m.invoke(r)).get("st1_0"); if (part == null) continue;
            Vector3f mid = part.middle(), at = from(w.p); Quaternionf q = new Quaternionf((float) w.q.x, (float) w.q.y, (float) w.q.z, (float) w.q.w); PoseStack ps = c.matrices() == null ? new PoseStack() : c.matrices(); ps.pushPose(); ps.translate(at.x, at.y, at.z); ps.mulPose(q); ps.translate(-mid.x, -mid.y, -mid.z);
            c.commandQueue().submitCustomGeometry(ps, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCull((Identifier) t.get(r)), (po, b) -> part.emit(po, b, SKY, 1f, 1f, 1f, 1f));
            Vector3f o = new Vector3f(at).negate().rotate(new Quaternionf(q).conjugate()).add(mid); Pipe p = new Pipe(part, "x", mid.x, mid.y, mid.z + 1.68f, 0.12f, 1.5f); Vector3f day = new Vector3f(sun).rotate(new Quaternionf(q).conjugate()); c.commandQueue().order(1).submitCustomGeometry(ps, TYPE[2], (po, b) -> { buf = b; pose = po; eye = o; green = blue = 1; halo(p, 1, day); }); c.commandQueue().order(2).submitCustomGeometry(ps, TYPE[kind], (po, b) -> { buf = b; pose = po; eye = o; green = blue = 1; flame(p, 1); }); ps.popPose();
        } catch (ReflectiveOperationException x) { Sky.say("WRONG: no missile: " + x); }
    }
    private static void plates(WorldRenderContext c) {
        if (PLATES.isEmpty()) return; PoseStack ps = c.matrices() == null ? new PoseStack() : c.matrices(); ps.pushPose(); float r = (plate >> 16 & 255) / 255f, g = (plate >> 8 & 255) / 255f, bl = (plate & 255) / 255f;
        c.commandQueue().submitCustomGeometry(ps, net.minecraft.client.renderer.rendertype.RenderTypes.entityCutoutNoCull(WHITE), (po, b) -> { for (V3[] q : PLATES) for (int i = 0; i < 4; i++) { Vector3f p = from(q[i]); b.addVertex(po, p.x, p.y, p.z).setColor(r, g, bl, 1f).setUv(i == 0 || i == 3 ? 0 : 1, i < 2 ? 0 : 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(SKY).setNormal(po, (float) q[4].x, (float) q[4].y, (float) q[4].z); } }); ps.popPose();
    }
    static void draw(WorldRenderContext c) {
        if (Film.on && c.commandQueue() != null) { plates(c); air(c); arrows(c); }
        if (LIT.isEmpty() || !Film.on || c.commandQueue() == null) return; PoseStack ps = c.matrices(); if (ps == null) ps = new PoseStack(); var cam = Film.eye;
        for (var in : LIT.entrySet()) {
            AircraftEntity e = in.getKey(); float much = in.getValue(); if (much < 0.02f || e.isRemoved()) continue; String key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); List<Pipe> all = pipes(e, key); if (all.isEmpty()) continue;
            Quaternionf q = e.renderQuat(1); float cg = CG.get(key), rud = e.vis(11, 1), elev = e.vis(9, 1);
            for (Pipe p : all) {
                ps.pushPose(); ps.translate(e.getX() - cam.x, e.getY() - cam.y, e.getZ() - cam.z); ps.mulPose(q); ps.translate(0, -cg, 0);
                Quaternionf turn = new Quaternionf(); boolean fixed = key.equals("su25") || key.equals("il76") || key.equals("rafale") || key.equals("typhoon") || !(p.name.equals("flame_l") || p.name.equals("flame_r")); if (!fixed) turn.rotateAxis((float) Math.toRadians(16 * rud), 0, 1, 0).rotateAxis((float) Math.toRadians(-16 * elev), 1, 0, 0);
                ps.translate(p.part.pivot.x, p.part.pivot.y, p.part.pivot.z); ps.mulPose(turn); ps.translate(-p.part.pivot.x, -p.part.pivot.y, -p.part.pivot.z);
                Vector3f o = new Vector3f((float) (cam.x - e.getX()), (float) (cam.y - e.getY()), (float) (cam.z - e.getZ())); o.rotate(new Quaternionf(q).conjugate()).add(0, cg, 0).sub(p.part.pivot).rotate(new Quaternionf(turn).conjugate()).add(p.part.pivot);
                Vector3f day = new Vector3f(sun).rotate(new Quaternionf(q).conjugate()).rotate(new Quaternionf(turn).conjugate()); c.commandQueue().order(1).submitCustomGeometry(ps, TYPE[2], (po, b) -> { buf = b; pose = po; eye = o; boolean foe = key.equals("fantom"); green = foe ? 0.42f : 1; blue = foe ? 0.55f : 1; halo(p, much, day); green = blue = 1; });
                c.commandQueue().order(2).submitCustomGeometry(ps, TYPE[kind], (po, b) -> { buf = b; pose = po; eye = o; boolean foe = key.equals("fantom"); green = foe ? 0.42f : 1; blue = foe ? 0.55f : 1; flame(p, much); green = blue = 1; }); ps.popPose();
            }
        }
    }
}
