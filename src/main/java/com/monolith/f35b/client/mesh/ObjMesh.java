package com.monolith.f35b.client.mesh;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A quad mesh loaded from a Wavefront OBJ.
 *
 * Minecraft draws triangles; boxes are a GeckoLib limitation, not an engine one. Feeding the
 * vertex consumer a real mesh with averaged normals gives a continuously curved surface, because
 * the entity shader lights each vertex from its own normal.
 *
 * The file is grouped ({@code g name}) into parts, and each part can be rotated on its own, which
 * is all the animation an aircraft needs: control surfaces, nozzles, gear, doors, canopy.
 */
public class ObjMesh implements Aside.Load {

    /** What a fire has done to a mesh: which parts are gone and how black the rest is. Set around the drawing of a wreck, on the render thread only. */
    public record Look(java.util.Set<String> gone, float tint, float edge, float[] cut) {
        public Look(java.util.Set<String> gone, float tint) { this(gone, tint, Float.NaN, null); }
        /** Being built in sections: what lies between two planes across this direction, as the camera sees it, is there. */
        public static Look between(float x, float y, float z, float lo, float hi) { return new Look(java.util.Set.of(), 1, 0, new float[]{x, y, z, lo, hi}); }
        /** How deep a place lies within what is built; less than nothing: it is not there. */
        float deep(float x, float y, float z) { if (cut == null) return edge - y; float d = cut[0] * x + cut[1] * y + cut[2] * z; return Math.min(d - cut[3], cut[4] - d); }
        /** Not burnt but being built: only what lies below the edge (its height as the camera sees it) is there yet. */
        public static Look upTo(float edge) { return new Look(java.util.Set.of(), 1, edge, null); }
        boolean built() { return !Float.isNaN(edge); }
        /** How far the middle of a quad stands below the edge; less than nothing means that it is not there. */
        float below(PoseStack.Pose pose, float[] pos, int quad) {
            var m = pose.pose();
            int i = quad * 12;
            float x = (pos[i] + pos[i + 3] + pos[i + 6] + pos[i + 9]) / 4, y = (pos[i + 1] + pos[i + 4] + pos[i + 7] + pos[i + 10]) / 4, z = (pos[i + 2] + pos[i + 5] + pos[i + 8] + pos[i + 11]) / 4;
            float up = m.m01() * x + m.m11() * y + m.m21() * z + m.m31(); return cut == null ? edge - up : deep(m.m00() * x + m.m10() * y + m.m20() * z + m.m30(), up, m.m02() * x + m.m12() * y + m.m22() * z + m.m32());
        }
        boolean hides(String n) { return !built() && n.endsWith("@glass") || gone.contains(n); }
        /** Soot lies in patches. */
        float shade(int quad) { if (built()) return 1; int h = quad / 3 * 0x9E3779B1; h ^= h >>> 15; return tint * (0.72f + 0.56f * ((h & 0xFF) / 255f)); }
    }
    static Look look;
    /** Which part of the world is in the picture that is being drawn, while a machine writes itself; null: all of it is written. */
    public static Gaze cone;
    /** More than nothing: only what is not built yet is drawn, as a picture made of light, this strong. The assembly line draws everything twice. */
    static float ghost;
    /** True while a mesh itself draws into the picture of light; whatever else a renderer adds is kept out of it. */
    static boolean lit;
    /** Set while something is drawn that does not stand in the world. */
    public static boolean bothSides;
    /** Everything in full however far away it is; for comparison only. */
    public static boolean whole;
    /** How much farther than meant the whole models reach: a line in the menu of the game. */
    public static float stretch = 1;
    /** How dark a fire has left what is drawn now. */
    public static float soot() { return look == null ? 1 : look.tint; }

    /** One named, independently movable group of quads. */
    public static final class Part {
        /** Middle of the box round this part. */
        public Vector3f middle() {
            Vector3f lo = new Vector3f(1e9f), hi = new Vector3f(-1e9f);
            for (int i = 0; i < pos.length; i += 3) { lo.min(new Vector3f(pos[i], pos[i + 1], pos[i + 2])); hi.max(new Vector3f(pos[i], pos[i + 1], pos[i + 2])); }
            return lo.add(hi).mul(0.5f);
        }
        public final String name;
        public final float[] pos;      // 3 floats per vertex, 4 vertices per quad
        public final float[] uv;       // 2 per vertex
        public final float[] nrm;      // 3 per vertex
        public final Vector3f pivot = new Vector3f();
        /** Hinge line. Swept surfaces turn about their own spar, not about the X axis. */
        public final Vector3f axis = new Vector3f(1, 0, 0);
        /** A lid: how far it turns until it is wide open, radians, 0 if nobody has said; or it rolls up instead. */
        public float open; public boolean roll;
        /** The place for a flag on this part, texture 0 to 1 over the flag; null: none. */
        public Part decal;
        public final int quads;
        /** The quads stand in the order of the size of the piece they belong to, the largest pieces first; this is that size, in metres. */
        private final float[] piece;
        /** Warmer than the hull around it. */
        private final boolean hot;
        /** A lamp, and the lining of a room that has lamps of its own: neither is ever as dark as the night outside. */
        private final boolean lamp, room;
        /** Farthest corner from the origin of the model. */
        private float reach;
        /** For every quad the plane it lies in, a b c d with a x + b y + c z = d; d is minus infinity where the back can be seen as well. Null: nobody has looked. */
        private float[] plane;
        /** The same part as it is drawn from afar, with a tenth of the faces and pixels twice as big (tools/pixel.py); null: it is light enough as it is. */
        public Part afar;
        /** From how many blocks on that is. */
        float limit = 34;
        /** Rooms and halls: every wall is drawn for the side it is seen from, so what turns its back can be left out even for somebody who stands inside. */
        boolean walls;
        /** From the eye to the box round this part. */
        private float off(org.joml.Matrix4f m) {
            float ex = -(m.m00() * m.m30() + m.m01() * m.m31() + m.m02() * m.m32()), ey = -(m.m10() * m.m30() + m.m11() * m.m31() + m.m12() * m.m32()), ez = -(m.m20() * m.m30() + m.m21() * m.m31() + m.m22() * m.m32());
            float dx = Math.max(0, Math.max(x0 - ex, ex - x1)), dy = Math.max(0, Math.max(y0 - ey, ey - y1)), dz = Math.max(0, Math.max(z0 - ez, ez - z1));
            return (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        /** The one to draw from here: beyond `limit` blocks two pixels of a skin fall on one of the screen. */
        public Part from(PoseStack.Pose pose) {
            if (afar == null || whole) return this;
            var m = pose.pose();
            if (m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02() > 64) return this;
            float far = walls ? off(m) : (float) Math.sqrt(m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32()) - Math.min(reach, 40);
            return far * Math.min(1, com.monolith.f35b.client.Sight.fov) > limit * stretch ? afar : this;
        }
        private Part[] halves;
        /** The faces to the left of the middle, or those to the right of it; null: none. */
        public Part half(int side) {
            if (halves == null) {
                halves = new Part[2];
                for (int h = 0; h < 2; h++) {
                    int n = 0; int[] of = new int[quads];
                    for (int q = 0; q < quads; q++) if (pos[q * 12] + pos[q * 12 + 3] + pos[q * 12 + 6] + pos[q * 12 + 9] >= 0 == (h == 1)) of[n++] = q;
                    if (n == 0) continue;
                    float[] p = new float[n * 12], u = new float[n * 8], m = new float[n * 12], s = new float[n];
                    for (int i = 0; i < n; i++) { System.arraycopy(pos, of[i] * 12, p, i * 12, 12); System.arraycopy(uv, of[i] * 8, u, i * 8, 8); System.arraycopy(nrm, of[i] * 12, m, i * 12, 12); s[i] = piece[of[i]]; }
                    halves[h] = new Part(name, p, u, m, s);
                }
            }
            return halves[side];
        }
        /** The middle of every quad and how far its corners reach from there; the last four numbers are those of the whole part. */
        private float[] ball;
        private float[] balls() {
            if (ball != null) return ball;
            float[] b = new float[quads * 4 + 4]; float lx = 1e9f, ly = 1e9f, lz = 1e9f, hx = -1e9f, hy = -1e9f, hz = -1e9f;
            for (int q = 0; q < quads; q++) {
                int i = q * 12, o = q * 4; float x = (pos[i] + pos[i + 3] + pos[i + 6] + pos[i + 9]) / 4, y = (pos[i + 1] + pos[i + 4] + pos[i + 7] + pos[i + 10]) / 4, z = (pos[i + 2] + pos[i + 5] + pos[i + 8] + pos[i + 11]) / 4, r = 0;
                for (int k = 0; k < 12; k += 3) {
                    float px = pos[i + k], py = pos[i + k + 1], pz = pos[i + k + 2], dx = px - x, dy = py - y, dz = pz - z;
                    r = Math.max(r, dx * dx + dy * dy + dz * dz); lx = Math.min(lx, px); hx = Math.max(hx, px); ly = Math.min(ly, py); hy = Math.max(hy, py); lz = Math.min(lz, pz); hz = Math.max(hz, pz);
                }
                b[o] = x; b[o + 1] = y; b[o + 2] = z; b[o + 3] = (float) Math.sqrt(r);
            }
            int o = quads * 4; b[o] = (lx + hx) / 2; b[o + 1] = (ly + hy) / 2; b[o + 2] = (lz + hz) / 2; b[o + 3] = (float) Math.sqrt((hx - lx) * (hx - lx) + (hy - ly) * (hy - ly) + (hz - lz) * (hz - lz)) / 2;
            return ball = b;
        }
        /** The box round this part: whoever stands in it may see anything from behind. */
        private float x0, y0, z0, x1, y1, z1;

        Part(String name, List<float[]> v, List<float[]> t, List<float[]> n) {
            this.name = name;
            hot = HOT.matcher(name).matches();
            lamp = name.startsWith("lit_"); room = name.startsWith("in_");
            this.quads = v.size() / 4;
            float[] size = pieces(v);
            Integer[] order = new Integer[quads];
            for (int i = 0; i < quads; i++) order[i] = i;
            java.util.Arrays.sort(order, (a, b) -> Float.compare(size[b], size[a]));
            piece = new float[quads];
            for (int i = 0; i < quads; i++) piece[i] = size[order[i]];
            for (float[] p : v) reach = Math.max(reach, p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            reach = (float) Math.sqrt(reach);
            pos = new float[v.size() * 3];
            uv = new float[v.size() * 2];
            nrm = new float[v.size() * 3];
            for (int i = 0; i < v.size(); i++) {
                int j = order[i / 4] * 4 + i % 4;
                pos[i * 3] = v.get(j)[0]; pos[i * 3 + 1] = v.get(j)[1]; pos[i * 3 + 2] = v.get(j)[2];
                uv[i * 2] = t.get(j)[0];  uv[i * 2 + 1] = t.get(j)[1];
                nrm[i * 3] = n.get(j)[0]; nrm[i * 3 + 1] = n.get(j)[1]; nrm[i * 3 + 2] = n.get(j)[2];
            }
        }

        /** Everything ready, from the packed form. */
        Part(String name, float[] pos, float[] uv, float[] nrm, float[] piece) {
            this.name = name; this.pos = pos; this.uv = uv; this.nrm = nrm; this.piece = piece; quads = piece.length; hot = HOT.matcher(name).matches(); lamp = name.startsWith("lit_"); room = name.startsWith("in_");
            for (int i = 0; i < pos.length; i += 3) reach = Math.max(reach, pos[i] * pos[i] + pos[i + 1] * pos[i + 1] + pos[i + 2] * pos[i + 2]);
            reach = (float) Math.sqrt(reach);
        }
        /** @param shut one bit a quad: what is behind it is closed on all sides, see tools/pixel.py */
        void shut(byte[] shut) {
            x0 = y0 = z0 = 1e9f; x1 = y1 = z1 = -1e9f;
            for (int i = 0; i < pos.length; i += 3) { x0 = Math.min(x0, pos[i]); x1 = Math.max(x1, pos[i]); y0 = Math.min(y0, pos[i + 1]); y1 = Math.max(y1, pos[i + 1]); z0 = Math.min(z0, pos[i + 2]); z1 = Math.max(z1, pos[i + 2]); }
            x0 -= 0.4f; y0 -= 0.4f; z0 -= 0.4f; x1 += 0.4f; y1 += 0.4f; z1 += 0.4f;
            plane = new float[quads * 4];
            for (int q = 0; q < quads; q++) {
                plane[q * 4 + 3] = Float.NEGATIVE_INFINITY;
                if ((shut[q >> 3] >> (q & 7) & 1) == 0) continue;
                int i = q * 12;
                float ax = pos[i + 6] - pos[i], ay = pos[i + 7] - pos[i + 1], az = pos[i + 8] - pos[i + 2], bx = pos[i + 9] - pos[i + 3], by = pos[i + 10] - pos[i + 4], bz = pos[i + 11] - pos[i + 5];
                float a = ay * bz - az * by, b = az * bx - ax * bz, c = ax * by - ay * bx, l = (float) Math.sqrt(a * a + b * b + c * c);
                if (l < 1e-9f) continue;
                if (a * nrm[i] + b * nrm[i + 1] + c * nrm[i + 2] < 0) l = -l;
                a /= l; b /= l; c /= l;
                float d = Float.POSITIVE_INFINITY;
                for (int k = 0; k < 12; k += 3) d = Math.min(d, a * pos[i + k] + b * pos[i + k + 1] + c * pos[i + k + 2]);
                plane[q * 4] = a; plane[q * 4 + 1] = b; plane[q * 4 + 2] = c; plane[q * 4 + 3] = d - 0.002f;
            }
        }
        /** A thing that shines of itself: the game would darken what looks down. */
        void glow() { for (int i = 0; i < nrm.length; i += 3) { nrm[i] = 0; nrm[i + 1] = 1; nrm[i + 2] = 0; } }
        /** Is this drawn as the player sees it, so that what turns its back on him can be left out? Not in a menu, not under a shader pack with shadows. */
        private boolean seen(float scale) { return plane != null && !bothSides && scale > 0.97f && scale < 1.03f && !Packs.inUse(); }
        private boolean within(float x, float y, float z) { return x > x0 && x < x1 && y > y0 && y < y1 && z > z0 && z < z1 || about != null && about.within(x, y, z); }
        /** The body round a door, a ramp or a hold: whoever is inside of the machine sees the back of these from farther away than their own box goes, and would look through them at the sky. */
        Part about;
        private static final java.util.regex.Pattern LEAF = java.util.regex.Pattern.compile("(ramp|door|rdoor|gate|tailgate|hold|inside|in_|hatch|hullhatch|canopy|visor|troop|lid|swing|hood|boot|trunk|glass|windows|windscreen|cab).*");
        static void inside(Map<String, Part> all) { Part b = all.get("body"); if (b == null) b = all.get("hull"); if (b == null || b.plane == null) return; for (Part q : all.values()) if (q != b && LEAF.matcher(q.name).matches()) q.about = b; }

        private static final java.util.regex.Pattern HOT = java.util.regex.Pattern.compile(".*(barrel|gun|muzzle|wheel|track|sprocket|exhaust|nozzle|engine|rotor|hub|mast|burner|turbine|prop).*");

        /** Bolts, handles and lamps are pieces of their own; a hull skin is one large piece. Returns for every quad the diagonal of its piece. */
        private static float[] pieces(List<float[]> v) {
            int n = v.size();
            int[] up = new int[n], id = new int[n];
            java.util.HashMap<Long, Integer> at = new java.util.HashMap<>(n * 2);
            for (int i = 0; i < n; i++) {
                float[] p = v.get(i);
                long k = (Math.round(p[0] * 400f) & 0x1FFFFFL) << 42 | (Math.round(p[1] * 400f) & 0x1FFFFFL) << 21 | Math.round(p[2] * 400f) & 0x1FFFFFL;
                Integer had = at.putIfAbsent(k, i);
                id[i] = had == null ? i : had; up[i] = i;
            }
            for (int i = 0; i < n; i++) if (i % 4 != 0) { int a = root(up, id[i - i % 4]), b = root(up, id[i]); if (a != b) up[b] = a; }
            float[][] box = new float[n][];
            for (int i = 0; i < n; i++) {
                int r = root(up, id[i]); float[] p = v.get(i), b = box[r];
                if (b == null) box[r] = new float[]{p[0], p[1], p[2], p[0], p[1], p[2]};
                else for (int j = 0; j < 3; j++) { b[j] = Math.min(b[j], p[j]); b[j + 3] = Math.max(b[j + 3], p[j]); }
            }
            float[] size = new float[n / 4];
            for (int i = 0; i < size.length; i++) { float[] b = box[root(up, id[i * 4])]; size[i] = (float) Math.sqrt((b[3] - b[0]) * (b[3] - b[0]) + (b[4] - b[1]) * (b[4] - b[1]) + (b[5] - b[2]) * (b[5] - b[2])); }
            return size;
        }
        private static int root(int[] up, int a) { while (up[a] != a) { up[a] = up[up[a]]; a = up[a]; } return a; }

        /** How many vertices are worth drawing from here: a piece smaller than some three pixels only costs time. Through a sight everything counts again. */
        private int worth(PoseStack.Pose pose, float share) {
            var m = pose.pose();
            if (m.m00() * m.m00() + m.m01() * m.m01() + m.m02() * m.m02() > 64) return piece.length * 4;       // in a window of the inventory a metre is many units long
            float far = walls ? off(m) : (float) Math.sqrt(m.m30() * m.m30() + m.m31() * m.m31() + m.m32() * m.m32()) - Math.min(reach, 40);
            if (afar == null && name.startsWith("in_") && far > limit) return 0;                                             // nobody looks into a room from there
            if (far < 7 || look != null || piece.length == 0) return piece.length * 4;
            float least = far * (name.startsWith("lit_") ? share * 0.15f : share) * Math.min(1, com.monolith.f35b.client.Sight.fov);      // lamps are seen from farther off than bolts
            if (piece[piece.length - 1] >= least) return piece.length * 4;
            int lo = 0, hi = piece.length;
            while (lo < hi) { int mid = (lo + hi) >>> 1; if (piece[mid] >= least) lo = mid + 1; else hi = mid; }
            return lo * 4;
        }

        private static int argb(float r, float g, float b, float a) { return byt(a) << 24 | byt(r) << 16 | byt(g) << 8 | byt(b); }
        private static int byt(float v) { return v <= 0 ? 0 : v >= 1 ? 255 : (int) (v * 255f); }

        /** One of many copies (wheels, track links): optional half turn about Y, then a turn about X, then an offset. */
        public void emitAt(PoseStack.Pose pose, VertexConsumer buf, int light, boolean flip, float c, float s, float tx, float ty, float tz) {
            if (afar != null && (look == null || !look.built())) { Part q = from(pose); if (q != this) { if (look == null || !look.hides(name)) q.emitAt(pose, buf, light, flip, c, s, tx, ty, tz); return; } }
            float k = flip ? -1f : 1f;
            if (look != null) { if (!look.hides(name)) slowAt(pose, buf, light, k, c, s, tx, ty, tz); return; }
            if (ghost > 0) return;
            var m = pose.pose(); var q = pose.normal();
            float a00 = m.m00(), a01 = m.m01(), a02 = m.m02(), a10 = m.m10(), a11 = m.m11(), a12 = m.m12(), a20 = m.m20(), a21 = m.m21(), a22 = m.m22(), scale = a00 * a00 + a01 * a01 + a02 * a02;
            // the copy's own matrix: first the turn, then where the machine stands
            float m00 = a00 * k, m01 = a01 * k, m02 = a02 * k, m10 = a10 * c + a20 * s, m11 = a11 * c + a21 * s, m12 = a12 * c + a22 * s, m20 = (a20 * c - a10 * s) * k, m21 = (a21 * c - a11 * s) * k, m22 = (a22 * c - a12 * s) * k,
                    m30 = a00 * tx + a10 * ty + a20 * tz + m.m30(), m31 = a01 * tx + a11 * ty + a21 * tz + m.m31(), m32 = a02 * tx + a12 * ty + a22 * tz + m.m32();
            float n00 = q.m00() * k, n01 = q.m01() * k, n02 = q.m02() * k, n10 = q.m10() * c + q.m20() * s, n11 = q.m11() * c + q.m21() * s, n12 = q.m12() * c + q.m22() * s, n20 = (q.m20() * c - q.m10() * s) * k, n21 = (q.m21() * c - q.m11() * s) * k, n22 = (q.m22() * c - q.m12() * s) * k;
            fill(buf, worth(pose, 0.0016f), light, com.monolith.f35b.client.Optics.heat() ? 0xFFFF00FF : -1, scale, m00, m01, m02, m10, m11, m12, m20, m21, m22, m30, m31, m32, n00, n01, n02, n10, n11, n12, n20, n21, n22);
        }

        /** Push this part's quads straight into the buffer under the current pose. */
        public void emit(PoseStack.Pose pose, VertexConsumer buf, int light, float r, float g, float b, float a) {
            if (afar != null && (look == null || !look.built())) { Part q = from(pose); if (q != this) { if (look == null || !look.hides(name)) q.emit(pose, buf, light, r, g, b, a); return; } }
            if (look != null) { if (!look.hides(name)) slow(pose, buf, light, r, g, b, a); return; }
            if (ghost > 0) return;
            if (lamp) light = 0xF000F0; else if (room) light = Math.max(light >> 4 & 15, 11) << 4 | Math.min(light >> 20 & 15, 10) << 20;
            if (com.monolith.f35b.client.Optics.heat() && a > 0.9f) { g = 0; r = Math.max(r, 0.9f); b = hot ? r : r * 0.62f; }      // engines, barrels and tracks shine, armour glows
            var m = pose.pose(); var q = pose.normal(); float m00 = m.m00(), m01 = m.m01(), m02 = m.m02();
            fill(buf, worth(pose, 0.0036f), light, argb(r, g, b, a), m00 * m00 + m01 * m01 + m02 * m02, m00, m01, m02, m.m10(), m.m11(), m.m12(), m.m20(), m.m21(), m.m22(), m.m30(), m.m31(), m.m32(),
                    q.m00(), q.m01(), q.m02(), q.m10(), q.m11(), q.m12(), q.m20(), q.m21(), q.m22());
        }

        /** The bulk of all drawing: what turns its back on the player is left out, everything else is written in one go. */
        private void fill(VertexConsumer buf, int n, int light, int colour, float scale, float m00, float m01, float m02, float m10, float m11, float m12, float m20, float m21, float m22, float m30, float m31, float m32,
                          float n00, float n01, float n02, float n10, float n11, float n12, float n20, float n21, float n22) {
            float[] pos = this.pos, uv = this.uv, nrm = this.nrm, pl = plane;
            // where the player's eye is, as this part sees it
            float ex = -(m00 * m30 + m01 * m31 + m02 * m32) / scale, ey = -(m10 * m30 + m11 * m31 + m12 * m32) / scale, ez = -(m20 * m30 + m21 * m31 + m22 * m32) / scale;
            boolean cull = seen(scale) && (walls || !within(ex, ey, ez));
            float len = n00 * n00 + n01 * n01 + n02 * n02, u = len > 0.98f && len < 1.02f || len < 1e-12f ? 1 : (float) (1 / Math.sqrt(len));
            float lx = 9, ly = 9, lz = 9, X = 0, Y = 1, Z = 0; int over = OverlayTexture.NO_OVERLAY;
            Gaze g = quads > 0 && scale > 0.97f && scale < 1.03f && !bothSides && !Packs.inUse() ? cone : null; float[] bs = null; float gx = 0, gy = 0, gz = 0, sin = 0, cos2 = 0;
            if (g != null) {
                Vector3f l = Gaze.into(g, m00, m01, m02, m10, m11, m12, m20, m21, m22, scale); gx = l.x; gy = l.y; gz = l.z; sin = g.sin(); cos2 = g.cos() * g.cos();
                bs = balls(); int o = quads * 4, in = g.ball(bs[o] - ex, bs[o + 1] - ey, bs[o + 2] - ez, bs[o + 3], gx, gy, gz);
                if (in == 0) return;
                if (in == 2) bs = null;
            }
            for (int j = 0, end = n / 4; j < end; j++) {
                if (bs != null) {                                                       // beside the picture
                    int o = j * 4; float vx = bs[o] - ex, vy = bs[o + 1] - ey, vz = bs[o + 2] - ez, along = vx * gx + vy * gy + vz * gz, t = along * sin + bs[o + 3];
                    if (t < 0 || (vx * vx + vy * vy + vz * vz - along * along) * cos2 > t * t) continue;
                }
                if (cull && pl[j * 4] * ex + pl[j * 4 + 1] * ey + pl[j * 4 + 2] * ez < pl[j * 4 + 3]) continue;
                for (int i = j * 4, stop = i + 4; i < stop; i++) {
                    int p = i * 3; float x = pos[p], y = pos[p + 1], z = pos[p + 2], a = nrm[p], b = nrm[p + 1], c = nrm[p + 2];
                    if (a != lx || b != ly || c != lz) { lx = a; ly = b; lz = c; X = (n00 * a + n10 * b + n20 * c) * u; Y = (n01 * a + n11 * b + n21 * c) * u; Z = (n02 * a + n12 * b + n22 * c) * u; }
                    buf.addVertex(m00 * x + m10 * y + m20 * z + m30, m01 * x + m11 * y + m21 * z + m31, m02 * x + m12 * y + m22 * z + m32, colour, uv[i * 2], uv[i * 2 + 1], over, light, X, Y, Z);
                }
            }
        }

        /** Burnt or half built, see {@link Look}. */
        private void slowAt(PoseStack.Pose pose, VertexConsumer buf, int light, float k, float c, float s, float tx, float ty, float tz) {
            if (ghost > 0 && !(look.built() && look.edge < 1e6f)) return;
            boolean warm = com.monolith.f35b.client.Optics.heat(), light1 = ghost > 0;
            lit = light1 || look.cut() != null;
            for (int i = 0, n = worth(pose, 0.0016f); i < n; i++) {
                float x = pos[i * 3] * k, y = pos[i * 3 + 1], z = pos[i * 3 + 2] * k;
                if (i % 4 == 0 && look.built() && look.edge < 1e6f) { var m = pose.pose(); float px = x + tx, py = y * c - z * s + ty, pz = y * s + z * c + tz, up = m.m01() * px + m.m11() * py + m.m21() * pz + m.m31(); if ((look.cut() == null ? look.edge - up : look.deep(m.m00() * px + m.m10() * py + m.m20() * pz + m.m30(), up, m.m02() * px + m.m12() * py + m.m22() * pz + m.m32())) < 0 != light1) { i += 3; continue; } }
                float a = nrm[i * 3] * k, b = nrm[i * 3 + 1], d = nrm[i * 3 + 2] * k, w = look.shade(i / 4);
                buf.addVertex(pose, x + tx, y * c - z * s + ty, y * s + z * c + tz)
                   .setColor(light1 ? 0.30f : w, light1 ? 0.86f : warm ? 0 : w, light1 ? 1f : w, light1 ? ghost : 1f)
                   .setUv(uv[i * 2], uv[i * 2 + 1])
                   .setOverlay(OverlayTexture.NO_OVERLAY)
                   .setLight(light1 ? 0xF000F0 : light)
                   .setNormal(pose, a, b * c - d * s, b * s + d * c);
            }
            lit = false;
        }
        /**
         * The same piece folded at a joint: what lies below the height {@code y} turns about the X axis through it by {@code turn}, a finger's width
         * around the joint half way, so a sleeve bends with the elbow under it. Vertex by vertex: for the small pieces a body wears.
         */
        public void emitBent(PoseStack.Pose pose, VertexConsumer buf, int light, float r, float g, float b, float a, float y, float turn) {
            if (Math.abs(turn) < 0.02f || look != null || afar != null) { emit(pose, buf, light, r, g, b, a); return; }
            if (com.monolith.f35b.client.Optics.heat() && a > 0.9f) { g = 0; r = Math.max(r, 0.9f); b = hot ? r : r * 0.62f; }
            float[] pos = this.pos, uv = this.uv, nrm = this.nrm; int n = quads * 4;
            for (int i = 0; i < n; i++) {
                float px = pos[i * 3], py = pos[i * 3 + 1], pz = pos[i * 3 + 2], nx = nrm[i * 3], ny = nrm[i * 3 + 1], nz = nrm[i * 3 + 2];
                float t = Math.max(0, Math.min(1, (y + 0.05f - py) / 0.10f)), ang = turn * t * t * (3 - 2 * t);
                if (ang != 0) { float c = (float) Math.cos(ang), s = (float) Math.sin(ang), dy = py - y, oz = pz, on = ny; py = y + dy * c - oz * s; pz = dy * s + oz * c; ny = on * c - nz * s; nz = on * s + nz * c; }
                buf.addVertex(pose, px, py, pz).setColor(r, g, b, a).setUv(uv[i * 2], uv[i * 2 + 1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, nx, ny, nz);
            }
        }
        private void slow(PoseStack.Pose pose, VertexConsumer buf, int light, float r, float g, float b, float a) {
            int n = worth(pose, 0.0036f);
            boolean building = look.built() && look.edge < 1e6f, light1 = ghost > 0;
            if (light1) { if (!building) return; r = 0.30f; g = 0.86f; b = 1f; a = ghost; light = 0xF000F0; }
            if (com.monolith.f35b.client.Optics.heat() && a > 0.9f) { g = 0; r = Math.max(r, 0.9f); b = hot ? r : r * 0.62f; }
            float r0 = r, g0 = g, b0 = b, w = 1f;
            int light0 = light;
            lit = light1 || look.cut() != null;
            for (int i = 0; i < n; i++) {
                if (building && i % 4 == 0) {
                    float d = look.below(pose, pos, i / 4);
                    if (light1 ? d >= 0 : d < 0) { i += 3; continue; }
                    boolean seam = !light1 && d < 0.035f;                                            // the seam that was welded a moment ago
                    light = seam ? 0xF000F0 : light0; r = seam ? 1 : r0; g = seam ? 0.62f : g0; b = seam ? 0.22f : b0;
                }
                if (i % 4 == 0) w = look.shade(i / 4);
                buf.addVertex(pose, pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                   .setColor(r * w, g * w, b * w, a)
                   .setUv(uv[i * 2], uv[i * 2 + 1])
                   .setOverlay(OverlayTexture.NO_OVERLAY)
                   .setLight(light)
                   .setNormal(pose, nrm[i * 3], nrm[i * 3 + 1], nrm[i * 3 + 2]);
            }
            lit = false;
        }
    }

    /** Whoever looks in here looks after a model that was locked when it was asked for: it is read as soon as the key has come. */
    public final Map<String, Part> parts = new LinkedHashMap<>() {
        @Override public Part get(Object k) { wake(); return super.get(k); }
        @Override public java.util.Collection<Part> values() { wake(); return super.values(); }
        @Override public java.util.Set<String> keySet() { wake(); return super.keySet(); }
        @Override public boolean isEmpty() { wake(); return super.isEmpty(); }
        @Override public int size() { wake(); return super.size(); }
    };
    public int totalQuads;
    private Identifier from, about;
    private boolean shut, aside;
    private int used;
    private java.util.concurrent.CompletableFuture<ObjMesh> coming;
    private void wake() {
        if (!aside) { if (shut && com.monolith.f35b.guard.Guard.open()) { shut = false; read(from, about); } return; }
        used = Aside.clock;
        if (shut) {
            if (com.monolith.f35b.guard.Guard.shut(from)) return;
            shut = false; Identifier o = from, m = about;
            if (Aside.atOnce) { Aside.here(() -> { read(o, m); return null; }); return; }
            coming = Aside.read(() -> { ObjMesh n = new ObjMesh(); n.read(o, m); return n; });
        }
        if (coming != null && (Aside.atOnce || coming.isDone())) take();
    }
    /** It is being read just now: it has no parts yet, but will have. */
    public boolean coming() { wake(); return coming != null; }
    @Override public boolean take() {
        var c = coming; coming = null;
        try { ObjMesh n = c.join(); parts.putAll(n.parts); totalQuads = n.totalQuads; } catch (RuntimeException e) { System.err.println("[monolith_f35b] failed to read mesh " + from + ": " + e); }
        Aside.came(); return true;
    }
    @Override public long weight() { return totalQuads * 170L; }
    @Override public int used() { return used; }
    @Override public void drop() { parts.clear(); totalQuads = 0; shut = true; }

    public Part get(String name) { return parts.get(name); }

    // ---------------------------------------------------------------- loading
    public static ObjMesh load(Identifier obj, Identifier meta) {
        ObjMesh mesh = new ObjMesh(); mesh.from = obj; mesh.about = meta;
        if (com.monolith.f35b.guard.Guard.shut(obj)) mesh.shut = true; else mesh.read(obj, meta);
        return mesh;
    }
    private static final Map<Identifier, ObjMesh> SHARED = new java.util.HashMap<>();
    /** The same, read beside the game: it has no parts until it is here, see {@link Aside}. Whoever asks for the same one gets the same one: a wreck is drawn from what the machine was drawn from. */
    public static ObjMesh later(Identifier obj, Identifier meta) {
        ObjMesh mesh = SHARED.get(obj); if (mesh != null) return mesh;
        mesh = new ObjMesh(); mesh.from = obj; mesh.about = meta; mesh.shut = mesh.aside = true; SHARED.put(obj, mesh); Aside.keep(mesh); mesh.wake();
        return mesh;
    }
    public static ObjMesh later(String id) { return later(com.monolith.f35b.MonolithF35B.id("meshes/" + id + ".obj"), com.monolith.f35b.MonolithF35B.id("meshes/" + id + "_parts.json")); }
    /** The form the build gives the models (buildSrc, MeshPack): quads in drawing order, every corner once, the rest is differences. */
    private void unpack(byte[] all) throws java.io.IOException {
        java.nio.ByteBuffer b = java.nio.ByteBuffer.wrap(all, 5, all.length - 5);
        for (int parts = b.getShort() & 0xFFFF; parts > 0; parts--) {
            byte[] nm = new byte[b.getShort() & 0xFFFF]; b.get(nm); String name = new String(nm, StandardCharsets.UTF_8);
            int quads = b.getInt(), n = b.getInt(); float[] lo = new float[3], ext = new float[3];
            for (int k = 0; k < 3; k++) { lo[k] = b.getFloat(); ext[k] = b.getFloat() / 65535f; }
            float[] piece = new float[quads]; int at = 0;
            for (int runs = b.getInt(); runs > 0; runs--) { float d = b.getFloat(); int m = varint(b); java.util.Arrays.fill(piece, at, at + m, d); at += m; }
            byte[] shut = null; if (all[4] >= 2) { shut = new byte[(quads + 7) / 8]; b.get(shut); }
            int[][] c = new int[7][n]; int base = b.position();
            for (int k = 0; k < 5; k++, base += 2 * n) for (int i = 0, was = 0; i < n; i++) { int z = (all[base + i] & 0xFF) << 8 | all[base + n + i] & 0xFF; c[k][i] = was = was + (z >>> 1 ^ -(z & 1)) & 0xFFFF; }
            for (int k = 5; k < 7; k++, base += n) for (int i = 0, was = 0; i < n; i++) { was += all[base + i]; c[k][i] = (byte) was; }
            b.position(base);
            float[] x = new float[n], y = new float[n], z = new float[n];
            for (int i = 0; i < n; i++) {
                float u = c[5][i] / 127f, v = c[6][i] / 127f, w = 1 - Math.abs(u) - Math.abs(v);
                if (w < 0) { float o = (1 - Math.abs(v)) * (u >= 0 ? 1 : -1); v = (1 - Math.abs(u)) * (v >= 0 ? 1 : -1); u = o; }
                float l = 1 / (float) Math.sqrt(u * u + v * v + w * w); x[i] = u * l; y[i] = v * l; z[i] = w * l;
            }
            int corners = quads * 4, top = 0; float[] pos = new float[corners * 3], uv = new float[corners * 2], nrm = new float[corners * 3];
            for (int i = 0; i < corners; i++) {
                int j = top - varint(b); if (j == top) top++;
                pos[i * 3] = lo[0] + c[0][j] * ext[0]; pos[i * 3 + 1] = lo[1] + c[1][j] * ext[1]; pos[i * 3 + 2] = lo[2] + c[2][j] * ext[2];
                uv[i * 2] = c[3][j] / 65535f; uv[i * 2 + 1] = c[4][j] / 65535f; nrm[i * 3] = x[j]; nrm[i * 3 + 1] = y[j]; nrm[i * 3 + 2] = z[j];
            }
            Part made = new Part(name, pos, uv, nrm, piece); if (shut != null) made.shut(shut); parts().put(name, made); totalQuads += quads;
        }
    }
    private Map<String, Part> parts() { return parts; }
    private static int varint(java.nio.ByteBuffer b) { int v = 0, s = 0, c; do { c = b.get(); v |= (c & 127) << s; s += 7; } while (c < 0); return v; }

    private void read(Identifier obj, Identifier meta) {
        ObjMesh mesh = this;
        List<float[]> V = new ArrayList<>(), VT = new ArrayList<>(), VN = new ArrayList<>();
        Map<String, List<float[]>> gv = new LinkedHashMap<>(), gt = new LinkedHashMap<>(),
                gn = new LinkedHashMap<>();
        String group = "mesh";
        byte[] all;
        try (var in = com.monolith.f35b.guard.Guard.read(obj)) { all = in.readAllBytes(); }
        catch (Exception e) { System.err.println("[monolith_f35b] failed to read mesh " + obj + ": " + e); return; }

        if (all.length > 7 && all[0] == 'M' && all[1] == 'M' && all[2] == 'S' && all[3] == 'H') {
            try { unpack(all); } catch (Exception e) { System.err.println("[monolith_f35b] failed to unpack mesh " + obj + ": " + e); return; }
        } else try (BufferedReader in = new BufferedReader(new InputStreamReader(new java.io.ByteArrayInputStream(all), StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                if (line.startsWith("v ")) {
                    String[] p = line.split("\\s+");
                    V.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                } else if (line.startsWith("vt ")) {
                    String[] p = line.split("\\s+");
                    VT.add(new float[]{Float.parseFloat(p[1]), 1f - Float.parseFloat(p[2])});
                } else if (line.startsWith("vn ")) {
                    String[] p = line.split("\\s+");
                    VN.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                } else if (line.startsWith("g ")) {
                    group = line.substring(2).trim();
                } else if (line.startsWith("f ")) {
                    String[] p = line.split("\\s+");
                    if (p.length < 5) continue;                 // quads only
                    List<float[]> lv = gv.computeIfAbsent(group, k -> new ArrayList<>());
                    List<float[]> lt = gt.computeIfAbsent(group, k -> new ArrayList<>());
                    List<float[]> ln = gn.computeIfAbsent(group, k -> new ArrayList<>());
                    for (int i = 1; i <= 4; i++) {
                        String[] q = p[i].split("/");
                        lv.add(V.get(Integer.parseInt(q[0]) - 1));
                        lt.add(VT.get(Integer.parseInt(q[1]) - 1));
                        ln.add(VN.get(Integer.parseInt(q[2]) - 1));
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[monolith_f35b] failed to read mesh " + obj + ": " + e);
            return;
        }

        for (String name : gv.keySet()) {
            Part part = new Part(name, gv.get(name), gt.get(name), gn.get(name));
            mesh.parts.put(name, part);
            mesh.totalQuads += part.quads;
        }

        // what is drawn from afar is no part of its own
        for (String n : new ArrayList<>(mesh.parts().keySet())) if (n.endsWith("~")) { Part q = mesh.parts().remove(n), near = mesh.parts().get(n.substring(0, n.length() - 1)); if (near != null) near.afar = q; }

        // a flag is cut out of the hull in a file of its own
        String at = obj.getPath();
        if (!at.endsWith("_decal.obj")) {
            Identifier d = Identifier.fromNamespaceAndPath(obj.getNamespace(), at.replace(".obj", "_decal.obj"));
            if (com.monolith.f35b.guard.Guard.has(d)) for (Part q : load(d, null).parts.values()) { Part on = mesh.parts.get(q.name); if (on != null) on.decal = q; }
        } else return;

        // pivots
        try (BufferedReader in = new BufferedReader(new InputStreamReader(
                com.monolith.f35b.guard.Guard.read(meta), StandardCharsets.UTF_8))) {
            JsonObject root = JsonParser.parseReader(in).getAsJsonObject();
            if (root.has("afar")) for (Part q : mesh.parts().values()) q.limit = root.get("afar").getAsFloat();
            if (root.has("walls")) for (Part q : mesh.parts().values()) { q.walls = true; if (q.afar != null) q.afar.walls = true; } else Part.inside(mesh.parts());
            for (Part q : mesh.parts().values()) if (q.name.startsWith("lit")) { q.glow(); if (q.afar != null) q.afar.glow(); }
            JsonObject ps = root.getAsJsonObject("parts");
            for (String name : ps.keySet()) {
                Part part = mesh.parts.get(name);
                if (part == null) continue;
                var arr = ps.getAsJsonObject(name).getAsJsonArray("pivot");
                var ax = ps.getAsJsonObject(name).getAsJsonArray("axis");
                part.axis.set(ax.get(0).getAsFloat(), ax.get(1).getAsFloat(), ax.get(2).getAsFloat());
                part.pivot.set(arr.get(0).getAsFloat(), arr.get(1).getAsFloat(), arr.get(2).getAsFloat());
                if (ps.getAsJsonObject(name).has("open")) part.open = ps.getAsJsonObject(name).get("open").getAsFloat();
                part.roll = ps.getAsJsonObject(name).has("roll");
            }
        } catch (Exception e) {
            System.err.println("[monolith_f35b] failed to read mesh metadata " + meta + ": " + e);
        }
    }
}
