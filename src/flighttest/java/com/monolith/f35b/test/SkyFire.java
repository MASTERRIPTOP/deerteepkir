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
    static volatile int kind = 0;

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
    private static final int SIDES = 14;
    private static VertexConsumer buf; private static PoseStack.Pose pose; private static Vector3f eye;
    private static void dot(float x, float y, float z, float r, float g, float b, float a) { buf.addVertex(pose, x, y, z).setColor(Math.min(1, r), Math.min(1, g), Math.min(1, b), Math.max(0, Math.min(1, a))).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(pose, 0, 1, 0); }
    /** A body of light round the axis of the pipe: at every place along it how wide it is and how bright. It is brightest where one looks through the most of it. */
    private static void body(Pipe p, float[] at, float[] wide, float[][] rgba, float wild, float soft) {
        int n = at.length; float[][][] v = new float[n][SIDES + 1][7];
        for (int i = 0; i < n; i++) {
            float z = p.z + at[i], r = Math.max(0.004f, p.r * wide[i]), slope = i == 0 ? (wide[0] - wide[1]) * p.r / (at[1] - at[0]) : (wide[i - 1] - wide[i]) * p.r / (at[i] - at[i - 1]);
            for (int k = 0; k <= SIDES; k++) {
                double a = k * 2 * Math.PI / SIDES; float c = (float) Math.cos(a), s = (float) Math.sin(a), j = r * (1 + wild * (float) (at[i] / p.len) * (float) (0.6 * Math.sin(k * 2 + time * 151 - at[i] * 5) + 0.4 * Math.sin(k * 3 - time * 233 + at[i] * 9)));
                float x = p.x + c * j, y = p.y + s * j; Vector3f normal = new Vector3f(c, s, slope).normalize(), look = new Vector3f(eye.x - x, eye.y - y, eye.z - z).normalize(); float face = (float) Math.pow(Math.abs(normal.dot(look)), soft);
                v[i][k] = new float[]{x, y, z, rgba[i][0], rgba[i][1], rgba[i][2], rgba[i][3] * face};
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

    private static void flame(Pipe p, float much) {
        float pulse = 1 + 0.05f * (float) Math.sin(time * 97) + 0.04f * (float) Math.sin(time * 171 + 1), L = p.len * (0.55f + 0.65f * much) * pulse, k = 0.35f + 0.65f * much;
        // the mouth of the pipe, white hot
        patch(p.x, p.y, p.z + 0.03f, p.r * 0.94f, true, 1, 0.80f, 0.52f, 0.95f * k, 0.55f * k);
        // the sheath: violet and blue, thin
        body(p, new float[]{0, L * 0.12f, L * 0.35f, L * 0.62f, L * 0.88f}, new float[]{0.98f, 1.03f, 0.90f, 0.60f, 0.22f}, new float[][]{{0.50f, 0.52f, 1, 0.50f * k}, {0.52f, 0.44f, 1, 0.42f * k}, {0.80f, 0.36f, 0.72f, 0.30f * k}, {1, 0.36f, 0.26f, 0.16f * k}, {1, 0.30f, 0.12f, 0}}, 0.10f, 0.9f);
        // the tail
        body(p, new float[]{0, L * 0.10f, L * 0.30f, L * 0.58f, L}, new float[]{0.84f, 0.86f, 0.70f, 0.42f, 0.08f}, new float[][]{{1, 0.66f, 0.30f, 0.80f * k}, {1, 0.60f, 0.24f, 0.72f * k}, {1, 0.48f, 0.15f, 0.55f * k}, {1, 0.36f, 0.09f, 0.32f * k}, {1, 0.26f, 0.05f, 0}}, 0.16f, 1.2f);
        // the heart of it
        body(p, new float[]{0, L * 0.14f, L * 0.34f, L * 0.55f}, new float[]{0.60f, 0.50f, 0.28f, 0.05f}, new float[][]{{1, 0.94f, 0.80f, 0.95f * k}, {1, 0.90f, 0.70f, 0.80f * k}, {1, 0.78f, 0.45f, 0.45f * k}, {1, 0.6f, 0.3f, 0}}, 0.08f, 1.4f);
        // the knots, each a little weaker than the one before
        float step = Math.min(p.r * 1.55f, L * 0.16f); for (int i = 0; i < 5; i++) { float z = step * (0.75f + i), w = 0.50f * (1 - 0.13f * i), a = 0.95f * (float) Math.pow(0.74, i) * k; if (z > L * 0.8f) break; body(p, new float[]{z - step * 0.34f, z, z + step * 0.40f}, new float[]{0.03f, w, 0.03f}, new float[][]{{1, 0.8f, 0.5f, 0}, {1, 0.97f, 0.88f, a}, {1, 0.75f, 0.4f, 0}}, 0, 0.8f); }
        // and what it does to the air round it
        patch(p.x, p.y, p.z + p.r * 0.9f, p.r * 4.4f, false, 1, 0.52f, 0.22f, 0.30f * k * pulse, 0);
    }

    static void draw(WorldRenderContext c) {
        if (LIT.isEmpty() || !Film.on || c.commandQueue() == null) return; PoseStack ps = c.matrices(); if (ps == null) ps = new PoseStack(); var cam = Film.eye;
        for (var in : LIT.entrySet()) {
            AircraftEntity e = in.getKey(); float much = in.getValue(); if (much < 0.02f || e.isRemoved()) continue; String key = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); List<Pipe> all = pipes(e, key); if (all.isEmpty()) continue;
            Quaternionf q = e.renderQuat(1); float cg = CG.get(key), rud = e.vis(11, 1), elev = e.vis(9, 1);
            for (Pipe p : all) {
                ps.pushPose(); ps.translate(e.getX() - cam.x, e.getY() - cam.y, e.getZ() - cam.z); ps.mulPose(q); ps.translate(0, -cg, 0);
                Quaternionf turn = new Quaternionf(); boolean fixed = key.equals("su25") || key.equals("il76") || key.equals("rafale") || key.equals("typhoon") || !(p.name.equals("flame_l") || p.name.equals("flame_r")); if (!fixed) turn.rotateAxis((float) Math.toRadians(16 * rud), 0, 1, 0).rotateAxis((float) Math.toRadians(-16 * elev), 1, 0, 0);
                ps.translate(p.part.pivot.x, p.part.pivot.y, p.part.pivot.z); ps.mulPose(turn); ps.translate(-p.part.pivot.x, -p.part.pivot.y, -p.part.pivot.z);
                Vector3f o = new Vector3f((float) (cam.x - e.getX()), (float) (cam.y - e.getY()), (float) (cam.z - e.getZ())); o.rotate(new Quaternionf(q).conjugate()).add(0, cg, 0).sub(p.part.pivot).rotate(new Quaternionf(turn).conjugate()).add(p.part.pivot);
                c.commandQueue().order(2).submitCustomGeometry(ps, TYPE[kind], (po, b) -> { buf = b; pose = po; eye = o; flame(p, much); }); ps.popPose();
            }
        }
    }
}
