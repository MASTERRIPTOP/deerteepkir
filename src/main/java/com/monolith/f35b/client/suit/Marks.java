package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.suit.Look;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Flags, ranks and armbands. They belong to the wearer, so they are sewn onto whatever he has on: every piece is measured once, and the patches lie on its outermost surface. */
public final class Marks {
    public static final Identifier SHEET = MonolithF35B.id("textures/entity/marks.png");
    public static final int SW = 128, SH = 128;
    /** Rows of every flag, in the order of {@link Look#FLAGS}. */
    public static final int[] ROWS = {6, 7, 6, 6, 7, 6, 6, 7, 6, 7, 6, 6, 6, 7, 6, 7, 6, 6, 6, 6, 6, 6, 6, 7, 6, 6, 6, 6, 7, 7, 7, 6};
    /** Upper edge of a flag on the sheet: ranks and armbands stand between the second and the third row. */
    public static int v(int flag) { return flag < 16 ? flag / 8 * 9 : 46 + flag / 8 * 9; }
    private static final float P = 1 / 16f;

    /** Where the surfaces lie, in model pixels: chest, back, outside and top of the arm, and the sleeve round which an armband goes. */
    record Size(float chest, float back, float arm, float top, float bandOut, float bandIn, float bandFront, float bandRear) {
        static final Size SKIN = new Size(-2.25f, 2.25f, 8.25f, 24.25f, 8.25f, 3.95f, -2.25f, 2.25f);
        Size with(Size o) { return new Size(Math.min(chest, o.chest), Math.max(back, o.back), Math.max(arm, o.arm), Math.max(top, o.top), Math.max(bandOut, o.bandOut), Math.min(bandIn, o.bandIn), Math.min(bandFront, o.bandFront), Math.max(bandRear, o.bandRear)); }
    }
    private static final Map<String, Size> SIZE = new HashMap<>();
    static Size size(String id, ObjMesh o) {
        if (o.parts.isEmpty()) return Size.SKIN;                                                  // locked for now
        return SIZE.computeIfAbsent(id, k -> {
            ObjMesh.Part t = o.get("torso"), a = o.get("armR"); Size s = Size.SKIN;
            return new Size(far(t, 2, -1, s.chest, -3, 3, 20.2f, 23), far(t, 2, 1, s.back, -3, 3, 18.7f, 21.5f), far(a, 0, 1, s.arm, 18.5f, 23, -2, 2), far(a, 1, 1, s.top, 5.2f, 7.8f, -1.2f, 1.2f),
                    far(a, 0, 1, s.bandOut, 16.2f, 17.8f, -2, 2), 3.95f, far(a, 2, -1, s.bandFront, 4.5f, 7.5f, 16.2f, 17.8f), far(a, 2, 1, s.bandRear, 4.5f, 7.5f, 16.2f, 17.8f));
        });
    }
    /** The outermost surface that looks along an axis within a window over the two other axes. Aerials and hoses are too small to count. */
    /** How far out the back of a suit is where something large can lie against it: what stands out over that, a pouch or an aerial, goes into the pack and is hidden by it. */
    static float back(ObjMesh.Part p) {
        if (p == null) return 2; java.util.List<float[]> l = new java.util.ArrayList<>();
        for (int q = 0; q < p.quads; q++) {
            int b = q * 12; if (p.nrm[b + 2] < .7f) continue; float ul = 1e9f, uh = -1e9f, vl = 1e9f, vh = -1e9f, d = 0;
            for (int i = 0; i < 4; i++) { float x = p.pos[b + i * 3] * 16, y = p.pos[b + i * 3 + 1] * 16; ul = Math.min(ul, x); uh = Math.max(uh, x); vl = Math.min(vl, y); vh = Math.max(vh, y); d += p.pos[b + i * 3 + 2] * 4; }
            float w = Math.min(uh, 4.2f) - Math.max(ul, -4.2f), h = Math.min(vh, 23) - Math.max(vl, 13.5f); if (w > .2f && h > .2f && d > 2) l.add(new float[]{d, w * h});
        }
        l.sort((a, b) -> Float.compare(b[0], a[0])); float all = 0; for (float[] f : l) if ((all += f[1]) >= 34) return f[0]; return 2;
    }
    static float far(ObjMesh.Part p, int axis, int sign, float least, float u0, float u1, float v0, float v1) {
        if (p == null) return least;
        int u = axis == 0 ? 1 : 0, v = axis == 2 ? 1 : 2; float best = least;
        for (int q = 0; q < p.quads; q++) {
            int b = q * 12;
            if (p.nrm[b + axis] * sign < .7f) continue;
            float ul = 1e9f, uh = -1e9f, vl = 1e9f, vh = -1e9f, d = 0;
            for (int i = 0; i < 4; i++) { float x = p.pos[b + i * 3 + u] * 16, y = p.pos[b + i * 3 + v] * 16; ul = Math.min(ul, x); uh = Math.max(uh, x); vl = Math.min(vl, y); vh = Math.max(vh, y); d += p.pos[b + i * 3 + axis] * 4; }
            if (uh <= u0 || ul >= u1 || vh <= v0 || vl >= v1 || Math.min(uh - ul, vh - vl) < .9f || (uh - ul) * (vh - vl) < 1.8f) continue;
            best = sign > 0 ? Math.max(best, d) : Math.min(best, d);
        }
        return best;
    }

    /** What is to be shown: number of the flag or -1, rank, armband, places, the own chevron and the own flag, or null. */
    record Set(int flag, int rank, int band, int places, Identifier own, Identifier pic) {
        boolean flies() { return flag >= 0 || pic != null; }
        boolean at(int place) { return (places & place) != 0; }
        int rows() { return flag < 0 ? 6 : ROWS[flag]; }
    }
    /** The own choice of the wearer; without one the piece keeps the marks of its army. */
    static Set of(Worn w, String nation) {
        Look l = w == null ? null : w.look(); Identifier own = w == null ? null : Chevrons.texture(w.chevron()), pic = l == null || !l.flag().equals(Look.CUSTOM) ? null : Chevrons.texture(w.banner());
        String f = l == null || l.flag().isEmpty() ? nation : l.flag(); int band = l == null ? 0 : l.band();
        if (f == null && band == 0 && own == null) return null;
        return new Set(f == null ? -1 : Look.FLAGS.indexOf(f), f == null ? 0 : w == null ? 1 : w.rank(), band, l == null ? 7 : l.places(), own, pic);
    }

    private static final int FRONT = 0, REAR = 1, RIGHT = 2, LEFT = 3, TOP = 4;
    /** right and up as the onlooker sees them, and towards him. */
    private static final float[][][] FACE = {{{-1, 0, 0}, {0, 1, 0}, {0, 0, -1}}, {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}}, {{0, 0, -1}, {0, 1, 0}, {1, 0, 0}}, {{0, 0, 1}, {0, 1, 0}, {-1, 0, 0}}, {{-1, 0, 0}, {0, 0, 1}, {0, 1, 0}}};

    private record Pen(PoseStack.Pose po, VertexConsumer b, int light) {
        void quad(float[] c, float[] r, float[] u, float[] n, float w, float h, float u0, float v0, float u1, float v1) {
            for (int i = 0; i < 4; i++) {
                float a = i == 0 || i == 3 ? -w / 2 : w / 2, e = i < 2 ? -h / 2 : h / 2;
                b.addVertex(po, (c[0] + r[0] * a + u[0] * e) * P, (c[1] + r[1] * a + u[1] * e) * P, (c[2] + r[2] * a + u[2] * e) * P).setColor(1f, 1f, 1f, 1f).setUv((a < 0 ? u0 : u1) / SW, (e < 0 ? v1 : v0) / SH).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, n[0], n[1], n[2]);
            }
        }
        void face(int face, float x, float y, float z, float w, float h, float u, float v, float uw, float vh) { float[][] f = FACE[face]; quad(new float[]{x, y, z}, f[0], f[1], f[2], w, h, u, v, u + uw, v + vh); }
        /** A piece of cloth half a pixel thick with a picture from the sheet on it; x y z: middle of its face. */
        void patch(int face, float x, float y, float z, float w, float h, float u, float v, float uw, float vh) {
            float[][] f = FACE[face]; float[] r = f[0], up = f[1], n = f[2]; float t = .5f;
            quad(new float[]{x, y, z}, r, up, n, w, h, u, v, u + uw, v + vh);
            for (int s = -1; s <= 1; s += 2) {
                float[] nr = {r[0] * s, r[1] * s, r[2] * s}, nu = {up[0] * s, up[1] * s, up[2] * s};
                quad(new float[]{x + nr[0] * w / 2 - n[0] * t / 2, y + nr[1] * w / 2 - n[1] * t / 2, z + nr[2] * w / 2 - n[2] * t / 2}, n, up, nr, t, h, 1, 42, 5, 46);
                quad(new float[]{x + nu[0] * h / 2 - n[0] * t / 2, y + nu[1] * h / 2 - n[1] * t / 2, z + nu[2] * h / 2 - n[2] * t / 2}, r, n, nu, w, t, 1, 42, 5, 46);
            }
        }
        /** Half a pixel to the texel, with the dark hem or without it. */
        void flag(int face, float x, float y, float z, Set s, boolean hem) { int i = s.flag, e = hem ? 0 : 1, w = 12 - 2 * e, h = s.rows() + 2 - 2 * e; patch(face, x, y, z, w / 2f, h / 2f, i % 8 * 12 + e, v(i) + e, w, h); }
        void any(int face, float x, float y, float z, Set s, boolean hem) { if (s.pic == null) flag(face, x, y, z, s, hem); else patch(face, x, y, z, hem ? 6 : 5, hem ? 4 : 3, 1, 42, 4, 4); }
        void rank(int face, float x, float y, float z, int rank, float h) { patch(face, x, y, z, 2.5f, h, (rank - 1) * 8 + 1, 25 - (h - 3), 5, 2 * h); }
    }
    private interface Drawing { void with(Pen p); }
    private static void draw(PoseStack ps, SubmitNodeCollector out, int light, Drawing d) { out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SHEET), (po, b) -> d.with(new Pen(po, b, light))); }

    /** The own picture, five pixels square, on a dark square of six. */
    private static void own(PoseStack ps, SubmitNodeCollector out, int light, Set s, int face, float x, float y, float z) {
        float[] n = FACE[face][2];
        draw(ps, out, light, p -> p.patch(face, x, y, z, 6, 6, 1, 42, 4, 4));
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(s.own), (po, b) -> new Pen(po, b, light).face(face, x + n[0] * .04f, y + n[1] * .04f, z + n[2] * .04f, 5, 5, 0, 0, SW, SH));
    }
    /** The picture of an own flag, over the cloth that {@link Pen#any} has put there. */
    private static void pic(PoseStack ps, SubmitNodeCollector out, int light, Set s, int face, float x, float y, float z) {
        if (s.pic == null) return; float[] n = FACE[face][2];
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(s.pic), (po, b) -> new Pen(po, b, light).face(face, x + n[0] * .04f, y + n[1] * .04f, z + n[2] * .04f, 5, 3, 0, 0, SW, SH));
    }
    private static boolean ownBack(Set s) { return s.own != null && s.at(Look.BADGE); }

    static void torso(PoseStack ps, SubmitNodeCollector out, int light, Set s, Size z, boolean back) {
        boolean chest = s.at(Look.CHEST); if (back && ownBack(s)) own(ps, out, light, s, REAR, 0, 20, z.back + .5f); if (!chest && !(back && s.at(Look.BACK))) return;
        if (chest) pic(ps, out, light, s, FRONT, s.rank > 0 ? -1.25f : 0, 21.7f, z.chest - .5f); if (back && s.at(Look.BACK) && !ownBack(s)) pic(ps, out, light, s, REAR, 0, 20, z.back + .5f);
        draw(ps, out, light, p -> {
            float h = s.rows() / 2f, y = 23.2f - h / 2;
            if (chest) {                                                                         // rank to the right of the wearer, flag over the heart
                boolean both = s.flies() && s.rank > 0;
                if (s.flies()) p.any(FRONT, both ? -1.25f : 0, y, z.chest - .5f, s, false);
                if (s.rank > 0) p.rank(FRONT, both ? 2.5f : 0, y, z.chest - .5f, s.rank, h);
            }
            if (back && s.at(Look.BACK) && !ownBack(s) && s.flies()) p.any(REAR, 0, 20, z.back + .5f, s, true);
        });
    }
    static void arm(PoseStack ps, SubmitNodeCollector out, int light, Set s, Size z, boolean right) {
        boolean mine = !right && s.own != null; if (mine) own(ps, out, light, s, LEFT, -(z.arm + .4f), 21, 0);                     // the own chevron takes the left shoulder
        boolean on = s.at(Look.SHOULDERS) && (s.flies() || s.rank > 0); if (!on && s.band == 0) return;
        if (on && !mine) pic(ps, out, light, s, right ? RIGHT : LEFT, (z.arm + .4f) * (right ? 1 : -1), 20.9f, 0);
        draw(ps, out, light, p -> {
            int k = right ? 1 : -1, side = right ? RIGHT : LEFT, other = right ? LEFT : RIGHT;
            if (on && !mine && s.flies()) p.any(side, (z.arm + .4f) * k, 20.9f, 0, s, true);
            if (on && s.rank > 0) p.rank(TOP, 6.5f * k, z.top + .4f, 0, s.rank, 3);
            if (s.band > 0) {                                                                    // two pixels of cloth round the sleeve
                float u = s.band * 8 + 1, x0 = z.bandIn, x1 = z.bandOut + .3f, f = z.bandFront - .3f, r = z.bandRear + .3f, x = (x0 + x1) / 2 * k, m = (f + r) / 2, y = 17;
                p.face(FRONT, x, y, f, x1 - x0, 2, u, 40, 6, 8); p.face(REAR, x, y, r, x1 - x0, 2, u, 40, 6, 8); p.face(side, x1 * k, y, m, r - f, 2, u, 40, 6, 8); p.face(other, x0 * k, y, m, r - f, 2, u, 40, 6, 8);
                p.face(TOP, x, y + 1, m, x1 - x0, r - f, u, 41, 6, 1); p.quad(new float[]{x * 1f, y - 1, m}, FACE[TOP][0], FACE[TOP][1], new float[]{0, -1, 0}, x1 - x0, r - f, u, 47, u + 6, 48);
            }
        });
    }
    static void pack(PoseStack ps, SubmitNodeCollector out, int light, Set s, Size z) { if (ownBack(s)) own(ps, out, light, s, REAR, 0, 20, z.back + .95f); else if (s.flies() && s.at(Look.BACK)) { draw(ps, out, light, p -> p.any(REAR, 0, 20, z.back + .95f, s, true)); pic(ps, out, light, s, REAR, 0, 20, z.back + .95f); } }
    private Marks() { }
}
