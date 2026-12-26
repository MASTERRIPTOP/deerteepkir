package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Glass;
import com.monolith.f35b.physics.Panes;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Windows with holes in them, and windows that are out: teeth of glass are left along the frame. The renderers ask here before they draw a pane. */
public final class GlassClient {
    /** @param id which machine @param s as in {@link Glass#TYPE} */
    public record Broken(String id, byte[] s) { }
    public interface Has { Broken monolith$glass(); void monolith$glass(Broken b); }

    private static final Identifier SHEET = MonolithF35B.id("textures/entity/glass_holes.png");
    private static final float[] SIZE = {0.10f, 0.19f, 0.12f, 0.15f};
    private static Broken now;
    /** Which window every quad of a part belongs to; what is left of a window along its frame; the holes of one state, by part. */
    private static final Map<ObjMesh.Part, short[]> OF = new WeakHashMap<>();
    private static final Map<Panes.Pane, float[]> TEETH = new WeakHashMap<>();
    private static final Map<byte[], Map<String, float[]>> HOLES = new WeakHashMap<>();

    private GlassClient() { }
    public static Broken of(Entity e) {
        byte[] s = e.getAttached(Glass.TYPE);
        if (s == null) return null;
        String id = EntityType.getKey(e.getType()).getPath();
        return Panes.ALL.containsKey(id) ? new Broken(id, s) : null;
    }
    public static void begin(EntityRenderState s) { now = s == null ? null : ((Has) s).monolith$glass(); }
    /** The machine that is being drawn has seen a bullet. */
    public static boolean broken() { return now != null; }

    /** @param n name of the part without "@glass" @param bare the player sits behind this glass: only what is wrong with it is shown @return true when nothing is left to be drawn */
    public static boolean draw(ObjMesh.Part p, String n, PoseStack ps, SubmitNodeCollector out, RenderType glass, int light, boolean bare) {
        Broken b = now;
        if (b == null) return false;
        Panes w = Panes.ALL.get(b.id);
        boolean here = false;
        for (Panes.Pane g : w.panes) if (g.part.equals(n)) { here = true; break; }
        if (!here) return bare;
        byte[] s = b.s;
        short[] of = OF.computeIfAbsent(p, k -> sort(k, n, w));
        out.order(1).submitCustomGeometry(ps, glass, (po, buf) -> {
            ObjMesh.Part q = p.from(po);
            if (q != p) { if (!bare) q.emit(po, buf, light, 1f, 1f, 1f, 1f); return; }                    // from afar nobody sees it
            if (!bare) for (int i = 0; i < p.quads; i++) if (of[i] < 0 || Glass.wear(s, of[i]) < Glass.OUT) for (int k = i * 4; k < i * 4 + 4; k++)
                buf.addVertex(po, p.pos[k * 3], p.pos[k * 3 + 1], p.pos[k * 3 + 2]).setColor(1f, 1f, 1f, 1f).setUv(p.uv[k * 2], p.uv[k * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, p.nrm[k * 3], p.nrm[k * 3 + 1], p.nrm[k * 3 + 2]);
            for (int j = 0; j < w.panes.length; j++) {
                Panes.Pane g = w.panes[j];
                if (!g.part.equals(n) || Glass.wear(s, j) < Glass.OUT) continue;
                int first = 0; while (first < of.length - 1 && of[first] != j) first++;
                float u = p.uv[first * 8], v = p.uv[first * 8 + 1]; float[] t = TEETH.computeIfAbsent(g, GlassClient::teeth);
                for (int k = 0; k < t.length; k += 3) buf.addVertex(po, t[k], t[k + 1], t[k + 2]).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, (float) g.look.x, (float) g.look.y, (float) g.look.z);
            }
        });
        float[] h = HOLES.computeIfAbsent(s, k -> holes(k, w)).get(n);
        if (h != null) out.order(1).submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SHEET), (po, buf) -> {
            if (p.from(po) != p) return;
            for (int k = 0; k < h.length; k += 8) buf.addVertex(po, h[k], h[k + 1], h[k + 2]).setColor(1f, 1f, 1f, 1f).setUv(h[k + 3], h[k + 4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, h[k + 5], h[k + 6], h[k + 7]);
        });
        return true;
    }

    private static short[] sort(ObjMesh.Part p, String n, Panes w) {
        short[] r = new short[p.quads];
        for (int i = 0; i < r.length; i++) {
            float x = 0, y = 0, z = 0;
            for (int k = i * 12; k < i * 12 + 12; k += 3) { x += p.pos[k] / 4; y += p.pos[k + 1] / 4; z += p.pos[k + 2] / 4; }
            float best = 0.0064f; r[i] = -1;                                                  // eight centimetres: the inner face goes with the outer one
            for (int j = 0; j < w.panes.length; j++) if (w.panes[j].part.equals(n)) { float d = near(w.panes[j].q, x, y, z, null); if (d < best) { best = d; r[i] = (short) j; } }
        }
        return r;
    }
    /** How far the middle of the nearest quad is, squared; which one that is. */
    private static float near(float[] q, float x, float y, float z, int[] which) {
        float best = 1e9f;
        for (int k = 0; k < q.length; k += 12) {
            float a = (q[k] + q[k + 3] + q[k + 6] + q[k + 9]) / 4 - x, b = (q[k + 1] + q[k + 4] + q[k + 7] + q[k + 10]) / 4 - y, c = (q[k + 2] + q[k + 5] + q[k + 8] + q[k + 11]) / 4 - z, d = a * a + b * b + c * c;
            if (d < best) { best = d; if (which != null) which[0] = k; }
        }
        return best;
    }

    private static V3 at(float[] q, int k) { return new V3(q[k], q[k + 1], q[k + 2]); }
    private static String key(V3 p) { return Math.round(p.x * 250) + "," + Math.round(p.y * 250) + "," + Math.round(p.z * 250); }
    /** Teeth of glass along the frame of a window that is out. */
    private static float[] teeth(Panes.Pane g) {
        Map<String, V3[]> edges = new HashMap<>();
        for (int k = 0; k < g.q.length; k += 12) for (int i = 0; i < 4; i++) {
            V3 a = at(g.q, k + i * 3), b = at(g.q, k + (i + 1) % 4 * 3);
            if (a.sub(b).lenSq() < 1e-6) continue;
            String p = key(a), q = key(b), e = p.compareTo(q) < 0 ? p + "|" + q : q + "|" + p;
            if (edges.remove(e) == null) edges.put(e, new V3[]{a, b});                       // an edge that two quads share is inside the window
        }
        java.util.Random r = new java.util.Random(g.q.length * 31L + Math.round(g.mid.x * 100) * 17 + Math.round(g.mid.z * 100));
        List<V3> out = new ArrayList<>();
        for (V3[] e : edges.values()) {
            double l = e[1].sub(e[0]).len(); int n = Math.max(1, (int) Math.round(l / 0.09));
            for (int i = 0; i < n; i++) {
                if (r.nextInt(4) == 0) continue;
                V3 a = e[0].add(e[1].sub(e[0]).mul(i / (double) n)), b = e[0].add(e[1].sub(e[0]).mul((i + 1) / (double) n)), m = a.add(b).mul(0.5), in = g.mid.sub(m);
                double far = Math.min(in.len() * 0.6, 0.03 + r.nextDouble() * r.nextDouble() * 0.17);
                V3 tip = m.add(in.norm().mul(far)).add(b.sub(a).mul(r.nextDouble() - 0.5));
                out.add(a); out.add(b); out.add(tip); out.add(tip);
            }
        }
        float[] f = new float[out.size() * 3];
        for (int i = 0; i < out.size(); i++) { f[i * 3] = (float) out.get(i).x; f[i * 3 + 1] = (float) out.get(i).y; f[i * 3 + 2] = (float) out.get(i).z; }
        return f;
    }

    /** Every hole a small picture a hair off the glass: place, picture, direction. */
    private static Map<String, float[]> holes(byte[] s, Panes w) {
        Map<String, List<float[]>> all = new HashMap<>();
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(s);
        for (int o = w.panes.length; o + 8 <= s.length; o += 8) {
            float x = b.getShort(o) / 200f, y = b.getShort(o + 2) / 200f, z = b.getShort(o + 4) / 200f; int j = s[o + 6] & 255, kind = s[o + 7] & 3;
            if (j >= w.panes.length) continue;
            Panes.Pane g = w.panes[j]; int[] at = {0}; near(g.q, x, y, z, at); int k = at[0];
            V3 n = at(g.q, k + 6).sub(at(g.q, k)).cross(at(g.q, k + 9).sub(at(g.q, k + 3))).norm();
            if (n.dot(g.look) < 0) n = n.neg();
            V3 u = (Math.abs(n.y) < 0.95 ? new V3(0, 1, 0) : new V3(1, 0, 0)).cross(n).norm(), v = n.cross(u);
            int turn = (s[o + 1] ^ s[o + 5]) & 3;                                             // a quarter turn, so that they are not all alike and the pixels stay square to the frame
            float r = SIZE[kind] * (0.85f + ((s[o + 3] & 7) * 0.05f)); float[] q = new float[32];
            for (int i = 0; i < 4; i++) {
                double a = i == 0 || i == 3 ? -r : r, c = i < 2 ? -r : r; int e = (i + turn) & 3;
                V3 p = new V3(x, y, z).add(u.mul(a)).add(v.mul(c)).add(n.mul(0.011));
                q[i * 8] = (float) p.x; q[i * 8 + 1] = (float) p.y; q[i * 8 + 2] = (float) p.z; q[i * 8 + 3] = (kind + (e == 0 || e == 3 ? 0f : 1f)) / 4; q[i * 8 + 4] = e < 2 ? 1f : 0f; q[i * 8 + 5] = (float) n.x; q[i * 8 + 6] = (float) n.y; q[i * 8 + 7] = (float) n.z;
            }
            all.computeIfAbsent(g.part, a -> new ArrayList<>()).add(q);
        }
        Map<String, float[]> r = new HashMap<>();
        all.forEach((n, l) -> { float[] f = new float[l.size() * 32]; for (int i = 0; i < l.size(); i++) System.arraycopy(l.get(i), 0, f, i * 32, 32); r.put(n, f); });
        return r;
    }
}
