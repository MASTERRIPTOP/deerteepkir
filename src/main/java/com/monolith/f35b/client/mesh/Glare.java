package com.monolith.f35b.client.mesh;

import com.monolith.f35b.MonolithF35B;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The shine of lamps that are on: a glow in front of each one, turned to whoever looks and strongest from straight ahead, so that a car at night is seen from afar. */
final class Glare {
    private static final Identifier GLOW = MonolithF35B.id("textures/entity/glare.png");
    private static final int MOST = 24;
    /** The lamps of a part: middle and radius. */
    private static final Map<ObjMesh.Part, float[][]> SPOTS = new WeakHashMap<>();

    private Glare() { }

    /** @param eye the camera in the frame of the mesh @param way where these lamps look along z @param dark bit one: those on the left are shot out, bit two: those on the right */
    static void draw(ObjMesh.Part p, PoseStack ps, SubmitNodeCollector out, Vector3f eye, int way, int dark, float r, float g, float b, float strong) {
        if (p == null || dark == 3) return;
        float[][] spots = SPOTS.computeIfAbsent(p, Glare::spots);
        float[] q = new float[spots.length * 13]; int n = 0;
        for (float[] o : spots) {
            if ((dark >> (o[0] < 0 ? 0 : 1) & 1) != 0) continue;
            float x = eye.x - o[0], y = eye.y - o[1], z = eye.z - o[2], far = Mth.sqrt(x * x + y * y + z * z), flat = Mth.sqrt(x * x + z * z);
            if (far < 0.3f || flat < 0.02f) continue;
            float a = Mth.clamp((z * way / far - 0.08f) * 1.7f, 0f, 1f) * strong;
            if (a < 0.03f) continue;
            float h = Math.min(0.9f, 0.09f + o[3] + far * 0.0045f), ux = z / flat * h, uz = -x / flat * h;                      // across the line of sight: level, and up
            float wx = y / far * uz, wy = (z * ux - x * uz) / far, wz = -y / far * ux;
            float[] v = {o[0] + x / far * 0.12f, o[1] + y / far * 0.12f, o[2] + z / far * 0.12f, ux, 0, uz, wx, wy, wz, a};      // in front of the glass that covers the lamp
            System.arraycopy(v, 0, q, n++ * 13, v.length);
        }
        if (n == 0) return;
        int count = n;
        out.order(2).submitCustomGeometry(ps, RenderTypes.entityTranslucentEmissive(GLOW), (po, buf) -> {
            for (int i = 0; i < count; i++) for (int k = 0; k < 4; k++) {
                int e = i * 13; float s = k == 0 || k == 3 ? -1 : 1, t = k < 2 ? -1 : 1;
                buf.addVertex(po, q[e] + q[e + 3] * s + q[e + 6] * t, q[e + 1] + q[e + 4] * s + q[e + 7] * t, q[e + 2] + q[e + 5] * s + q[e + 8] * t)
                        .setColor(r, g, b, q[e + 9]).setUv((s + 1) / 2, (1 - t) / 2).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(po, 0f, 1f, 0f);
            }
        });
    }

    /** Faces within a hand of each other are one lamp, a long strip is a row of them. */
    private static float[][] spots(ObjMesh.Part p) {
        List<float[]> l = new ArrayList<>(); List<float[]> box = new ArrayList<>();
        for (int i = 0; i < p.quads; i++) {
            float x = 0, y = 0, z = 0;
            for (int k = i * 12; k < i * 12 + 12; k += 3) { x += p.pos[k] / 4; y += p.pos[k + 1] / 4; z += p.pos[k + 2] / 4; }
            float[] of = null;
            for (int j = 0; j < l.size() && of == null; j++) { float[] c = l.get(j); if (Mth.abs(c[0] - x) < 0.1f && Mth.abs(c[1] - y) < 0.1f && Mth.abs(c[2] - z) < 0.12f) of = box.get(j); }
            if (of == null) { if (l.size() >= MOST) continue; l.add(new float[]{x, y, z}); box.add(of = new float[]{1e9f, 1e9f, 1e9f, -1e9f, -1e9f, -1e9f}); }
            for (int k = i * 12; k < i * 12 + 12; k++) { int c = k % 3; of[c] = Math.min(of[c], p.pos[k]); of[c + 3] = Math.max(of[c + 3], p.pos[k]); }
        }
        float[][] r = new float[l.size()][];
        for (int j = 0; j < r.length; j++) { float[] c = box.get(j); r[j] = new float[]{(c[0] + c[3]) / 2, (c[1] + c[4]) / 2, (c[2] + c[5]) / 2, Math.min(0.12f, Math.max(c[3] - c[0], c[4] - c[1]) / 2)}; }
        return r;
    }
}
