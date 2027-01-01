package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LineEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;

/**
 * The assembly line as it is seen: the console, the arms of the shop grown large on feet of their own, and on the belt the thing that was ordered, full size and
 * drawn by its own renderer: solid below the seam that the arms weld, a picture made of light above it. Where blocks are still wanted, light shows the place.
 */
public class LineRenderer extends EntityRenderer<LineEntity, LineRenderer.State> {
    public static class State extends FactoryRenderer.State {
        public int mode, bits, need, back = LineEntity.BACK;
        public float[][] arms = new float[0][];
        public float rolled, mid, tall = 1.6f, sunk = 999;
        /** Nose, tail and half the width of the hull that is built, as the line itself measures it. */
        public float[] hull = LineEntity.hull(null, "");
        /** Into how many sections it is cut that come down from the crane; nought: it is welded from the floor up. */
        public int parts;
    }
    private static final Identifier DESK = MonolithF35B.id("textures/entity/line_console.png"), WHITE = MonolithF35B.id("textures/block/canvas_white.png");
    private static float foot = Float.NaN;
    private static final java.util.Map<String, Float> BODY = new java.util.HashMap<>();

    public LineRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    /** All that belongs to it: the belt, the thing on it, the way that the thing goes when it leaves. */
    @Override protected AABB getBoundingBoxForCulling(LineEntity e) {
        int b = e.beltBits();
        float l = b >> 8 & 255, r = b >> 16 & 255, len = Math.max(e.length, 6), wide = Math.max(e.half, 3) + LineEntity.REACH_ARM;
        Vec3 p = e.out(-l - len - 4, -24, -e.back() - wide), q = e.out(r + 2 * len + 8, Math.max(8, e.height * 2.4 + 14), -e.back() + wide);
        return new AABB(p, q).minmax(e.getBoundingBox());
    }

    @Override
    public void extractRenderState(LineEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.yaw = e.getYRot();
        s.busy = Mth.lerp(pt, e.prevBusy, e.busy);
        s.clock = Mth.lerp(pt, e.prevClock, e.clock);
        s.done = Mth.lerp(pt, e.prevDone, e.done);
        s.rolled = Mth.lerp(pt, e.prevRolled, e.rolled);
        s.picture = false;
        s.mode = e.mode(); s.bits = e.beltBits(); s.arms = e.arms(); s.mid = e.mid(); s.back = e.back();
        s.hull = LineEntity.hull(e.level(), e.shown); s.parts = e.shown.isEmpty() ? 0 : LineEntity.parts(e.level(), e.shown);
        s.sunk = e.sunk();
        s.need = e.shown.isEmpty() ? 0 : LineEntity.cells(e.level(), e.shown);
        Vec3 at = e.out(s.mid, LineEntity.DECK, -s.back);
        FactoryRenderer.fill(s, e.shown, new Vector3f((float) at.x, (float) at.y, (float) at.z), pt);
        if (s.inner != null) s.inner.lightCoords = Math.max(s.inner.lightCoords & 0xFFFF, 9 << 4) | s.inner.lightCoords & 0xFFFF0000;
        if (s.box != null) {
            float wx = s.box.x1() - s.box.x0(), wz = s.box.z1() - s.box.z0();
            if (!BODY.containsKey(e.shown)) BODY.put(e.shown, s.inner == null ? s.box.tall() : body(s.inner, s.box));
            s.tall = BODY.get(e.shown);
            e.height = s.tall; e.half = Math.min(wx, wz) / 2; e.length = Math.max(wx, wz);
        }
    }

    /** Aerials and masts are not what the work is measured by: the height under which nearly all of the thing lies. It is drawn once for nobody and its corners are counted by height. */
    private static float body(net.minecraft.client.renderer.entity.state.EntityRenderState inner, FactoryRenderer.Box box) {
        int[] rungs = new int[64];
        float y0 = box.y0(), tall = Math.max(0.01f, box.tall());
        VertexConsumer k = new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { rungs[Mth.clamp((int) ((y - y0) / tall * 64), 0, 63)]++; return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setColor(int c) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
            @Override public VertexConsumer setLineWidth(float w) { return this; }
        };
        java.lang.reflect.InvocationHandler[] h = new java.lang.reflect.InvocationHandler[1];
        h[0] = (self, m, a) -> {
            if (a != null && a.length == 3 && a[2] instanceof SubmitNodeCollector.CustomGeometryRenderer g && a[0] instanceof PoseStack ps) { g.render(ps.last(), k); return null; }
            Class<?> r = m.getReturnType();
            if (r.isInterface()) return Proxy.newProxyInstance(LineRenderer.class.getClassLoader(), new Class<?>[]{r.isAssignableFrom(SubmitNodeCollector.class) ? SubmitNodeCollector.class : r}, h[0]);
            return r == int.class ? (Object) 0 : r == boolean.class ? (Object) false : r == float.class ? (Object) 0f : null;
        };
        boolean was = Aside.atOnce; Aside.atOnce = true;
        try {
            CameraRenderState cam = new CameraRenderState();
            cam.pos = Vec3.ZERO; cam.entityPos = Vec3.ZERO; cam.blockPos = net.minecraft.core.BlockPos.ZERO; cam.orientation = new Quaternionf();
            Minecraft.getInstance().getEntityRenderDispatcher().submit(inner, cam, 0, 0, 0, new PoseStack(), (SubmitNodeCollector) Proxy.newProxyInstance(LineRenderer.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, h[0]));
        } catch (RuntimeException e) { return tall; } finally { Aside.atOnce = was; }
        int all = 0, sum = 0;
        for (int n : rungs) all += n;
        if (all == 0) return tall;
        for (int i = 0; i < 64; i++) { sum += rungs[i]; if (sum >= all * 0.985f) return tall * (i + 1) / 64f; }
        return tall;
    }

    // ------------------------------------------------------------------ drawing
    private static void put(PoseStack.Pose po, VertexConsumer v, int light, float x, float y, float z, float u, float w, float nx, float ny, float nz, float r, float g, float b, float a) {
        v.addVertex(po, x, y, z).setColor(r, g, b, a).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz);
    }
    /** A box with the same piece of the picture on every side. */
    private static void box(PoseStack.Pose po, VertexConsumer v, int light, float x0, float y0, float z0, float x1, float y1, float z1, float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        float[][] f = {
                {x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0, 0, 0, -1},
                {x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1, 0, 0, 1},
                {x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1, -1, 0, 0},
                {x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0, 1, 0, 0},
                {x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1, 0, 1, 0},
                {x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0, 0, -1, 0}};
        for (float[] q : f) for (int i = 0; i < 4; i++) put(po, v, light, q[i * 3], q[i * 3 + 1], q[i * 3 + 2], i == 0 || i == 3 ? u0 : u1, i < 2 ? v1 : v0, q[12], q[13], q[14], r, g, b, a);
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-s.yaw)));
        console(s, ps, out);
        boolean belt = (s.bits & 1) != 0;
        wanted(s, belt, s.bits >> 8 & 255, s.bits >> 16 & 255, ps, out);
        float tall = s.box == null ? 1.6f : s.tall, seam = LineEntity.DECK + Math.max(0.25f, tall * s.done);
        ObjMesh m = RigRenderer.mesh("factory");
        RenderType rt = RenderTypes.entityCutoutNoCull(RigRenderer.texture("factory"));
        boolean whole = s.mode == LineEntity.ROLLS || s.mode == LineEntity.BLOCKED || s.mode == LineEntity.DRY || s.done >= 0.999f, hangs = s.box != null && belt && s.parts > 0 && !whole; int k = LineEntity.section(s.done, s.parts); float share = LineEntity.share(s.done, s.parts);
        for (int i = 0; i < s.arms.length; i++) arm(m, i, s, hangs ? LineEntity.DECK + tall : seam, hangs ? LineEntity.joint(s.mid, s.hull, s.parts, k) : Float.NaN, s.box != null && LineEntity.reaches(s.arms[i][0], s.arms[i][1], s.mid, s.back, s.hull), ps, rt, out, s.lightCoords);
        if (s.box != null && belt) {
            Vector3f c = s.box.middle();
            float go = s.rolled * s.rolled * (3 - 2 * s.rolled), end = s.sunk > 900 ? 0 : s.sunk + s.box.y0();          // on the ground its wheels stand on it; in the water it lies as deep as it draws
            float slip = s.sunk > 900 ? go : Math.min(1, go * 1.25f), down = s.sunk > 900 ? go : Mth.clamp((go - 0.55f) / 0.45f, 0, 1);   // a ship runs down the slip first and takes the water at the end of it
            if (hangs) { sections(s, ps, out, cam, tall, k, share); ps.popPose(); super.submit(s, ps, out, cam); return; }
            ps.pushPose();                                                                     // the thing's own middle is where the line says; the middle of its picture may lie elsewhere
            ps.translate(Mth.lerp(slip, LineEntity.stand(s.mid, s.hull), LineEntity.exit(s.bits, s.hull)) - c.z, Mth.lerp(down * down, LineEntity.DECK, end), -s.back + c.x);
            float edge = whole ? 1e9f : ps.last().pose().m31() + tall * s.done;
            ps.mulPose(new Quaternionf().rotateY((float) -Math.PI / 2));                       // nose to where the belt runs out
            ps.translate(-c.x, -s.box.y0(), -c.z);
            thing(s, ps, out, cam, ObjMesh.Look.upTo(edge), edge > 1e6f ? 0 : 0.30f + 0.07f * Mth.sin(s.ageInTicks * 0.35f));
            ps.popPose();
        }
        ps.popPose();
        super.submit(s, ps, out, cam);
    }

    /**
     * Aircraft and ships in sections: what is joined already stands on the belt, the next section hangs under the crane and comes down to its place, and where the rest will be
     * there is a picture made of light. The crane runs on rails along both sides, as high as it has to be for what it carries.
     */
    private void sections(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, float tall, int k, float share) {
        Vector3f c = s.box.middle(); float down = Mth.clamp(share / LineEntity.DOWN, 0, 1), ease = down * down * (3 - 2 * down), high = tall * 1.12f + 2.2f, lift = (1 - ease) * high, a = LineEntity.joint(s.mid, s.hull, s.parts, k), b = LineEntity.joint(s.mid, s.hull, s.parts, k + 1); boolean there = down >= 1;
        var m = ps.last().pose(); float nx = m.m00(), ny = m.m01(), nz = m.m02(), n = nx * m.m30() + ny * m.m31() + nz * m.m32(), glow = 0.24f + 0.06f * Mth.sin(s.ageInTicks * 0.35f), hi = there ? k == s.parts - 1 ? 1e9f : b + n : k == 0 ? -1e9f : a + n;
        for (int pass = 0; pass < (there ? 1 : 2); pass++) {
            ps.pushPose(); ps.translate(LineEntity.stand(s.mid, s.hull) - c.z, LineEntity.DECK + (pass == 1 ? lift : 0), -s.back + c.x); ps.mulPose(new Quaternionf().rotateY((float) -Math.PI / 2)); ps.translate(-c.x, -s.box.y0(), -c.z);
            if (pass == 0) thing(s, ps, out, cam, ObjMesh.Look.between(nx, ny, nz, -1e9f, hi), glow); else thing(s, ps, out, cam, ObjMesh.Look.between(nx, ny, nz, k == 0 ? -1e9f : a + n, k == s.parts - 1 ? 1e9f : b + n), 0); ps.popPose();
        }
        // while it welds the hook goes up again and the crane runs on to the next one
        float on = there ? Mth.clamp((share - LineEntity.DOWN) / (1 - LineEntity.DOWN), 0, 1) : 0; on = on * on * (3 - 2 * on); float here = (a + b) / 2, next = k + 1 < s.parts ? LineEntity.joint(s.mid, s.hull, s.parts, k + 1) + (b - a) / 2 : here, x = Mth.lerp(on, here, next), hook = LineEntity.DECK + tall + (there ? Mth.sin((float) Math.PI * Math.min(1, on * 1.02f)) * 0.2f * high + on * high : lift);
        crane(s, ps, out, x, hook + 0.4f, LineEntity.DECK + tall + high + 1.6f, Math.max(1.6f, s.hull[2] + 1.8f), Math.max(0.6f, (b - a) * 0.32f), Math.max(0.5f, s.hull[2] * 0.5f));
    }
    /** Two legs on wheels at either side, a beam across them with a trolley, and four ropes down to what hangs on it. */
    private static void crane(State s, PoseStack ps, SubmitNodeCollector out, float x, float hook, float top, float wide, float along, float across) {
        int light = s.lightCoords; float z = -s.back, big = Mth.clamp(wide / 5, 0.55f, 2.6f), leg = 0.22f * big, l0 = LineEntity.joint(s.mid, s.hull, s.parts, 0) - 2 * big, l1 = LineEntity.joint(s.mid, s.hull, s.parts, s.parts) + 2 * big;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(DESK), (po, b) -> {
            for (int d = -1; d <= 1; d += 2) {
                float w = z + d * wide; box(po, b, light, l0, 0, w - 0.06f * big, l1, 0.07f, w + 0.06f * big, .5f, .5f, 1, 1, 0.55f, 0.57f, 0.6f, 1);                      // the rail
                box(po, b, light, x - 1.5f * big, 0.07f, w - leg, x + 1.5f * big, 0.07f + 0.5f * big, w + leg, .5f, .5f, 1, 1, 1f, 0.74f, 0.18f, 1);
                for (int e = -1; e <= 1; e += 2) { slant(po, b, light, x + e * 1.25f * big, 0.5f * big, w, x + e * 0.35f * big, top, w, leg * 0.8f, 1f, 0.74f, 0.18f); for (int q = 0; q < 2; q++) box(po, b, light, x + e * (0.7f + q * 0.5f) * big - 0.13f * big, 0.05f, w - leg * 1.2f, x + e * (0.7f + q * 0.5f) * big + 0.13f * big, 0.05f + 0.3f * big, w + leg * 1.2f, 0, 0, .5f, .5f, 0.35f, 0.36f, 0.4f, 1); }
                slant(po, b, light, x - 0.95f * big, top * 0.36f, w, x + 0.95f * big, top * 0.36f + 0.02f, w, leg * 0.5f, 1f, 0.74f, 0.18f);
            }
            box(po, b, light, x - 0.42f * big, top, z - wide - leg * 2, x + 0.42f * big, top + 0.75f * big, z + wide + leg * 2, .5f, .5f, 1, 1, 1f, 0.74f, 0.18f, 1);          // the beam
            box(po, b, light, x - 0.7f * big, top - 0.28f * big, z - 0.8f * big, x + 0.7f * big, top + 0.02f, z + 0.8f * big, 0, 0, .5f, .5f, 0.42f, 0.44f, 0.48f, 1);                      // the trolley
            float r = 0.035f * big; for (int d = -1; d <= 1; d += 2) for (int e = -1; e <= 1; e += 2) slant(po, b, light, x + e * 0.4f * big, top - 0.2f * big, z + d * 0.5f * big, x + e * along, hook, z + d * across, r, 0.16f, 0.17f, 0.2f);
            box(po, b, light, x - along - r * 3, hook - 0.12f * big, z - across - r * 3, x + along + r * 3, hook, z - across + r * 3, .5f, .5f, 1, 1, 0.9f, 0.3f, 0.16f, 1); box(po, b, light, x - along - r * 3, hook - 0.12f * big, z + across - r * 3, x + along + r * 3, hook, z + across + r * 3, .5f, .5f, 1, 1, 0.9f, 0.3f, 0.16f, 1);
        });
        boolean blink = ((int) (s.ageInTicks / 9) & 1) == 0; out.submitCustomGeometry(ps, RenderTypes.eyes(WHITE), (po, b) -> { for (int d = -1; d <= 1; d += 2) box(po, b, 0xF000F0, x - 0.12f * big, top + 0.75f * big, z + d * wide - 0.12f * big, x + 0.12f * big, top + 1.0f * big, z + d * wide + 0.12f * big, .4f, .4f, .6f, .6f, blink ? 1f : 0.25f, blink ? 0.55f : 0.12f, 0.05f, 1); });
    }
    /** A beam from one place to another, square across. */
    private static void slant(PoseStack.Pose po, VertexConsumer v, int light, float x0, float y0, float z0, float x1, float y1, float z1, float r, float cr, float cg, float cb) {
        Vector3f d = new Vector3f(x1 - x0, y1 - y0, z1 - z0).normalize(), u = Math.abs(d.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), a = u.cross(d).normalize().mul(r), b = new Vector3f(d).cross(a).normalize().mul(r);
        float[][] k = {{a.x + b.x, a.y + b.y, a.z + b.z}, {b.x - a.x, b.y - a.y, b.z - a.z}, {-a.x - b.x, -a.y - b.y, -a.z - b.z}, {a.x - b.x, a.y - b.y, a.z - b.z}};
        for (int i = 0; i < 4; i++) { float[] p = k[i], q = k[(i + 1) % 4]; Vector3f n = new Vector3f(p[0] + q[0], p[1] + q[1], p[2] + q[2]).normalize();
            put(po, v, light, x0 + p[0], y0 + p[1], z0 + p[2], .5f, 1, n.x, n.y, n.z, cr, cg, cb, 1); put(po, v, light, x0 + q[0], y0 + q[1], z0 + q[2], 1, 1, n.x, n.y, n.z, cr, cg, cb, 1); put(po, v, light, x1 + q[0], y1 + q[1], z1 + q[2], 1, .5f, n.x, n.y, n.z, cr, cg, cb, 1); put(po, v, light, x1 + p[0], y1 + p[1], z1 + p[2], .5f, .5f, n.x, n.y, n.z, cr, cg, cb, 1); }
    }

    /** A plinth, a column, a desk with keys and a screen that is always lit; the lamp on top says how the work stands. */
    private static void console(State s, PoseStack ps, SubmitNodeCollector out) {
        int light = s.lightCoords;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(DESK), (po, b) -> {
            box(po, b, light, -0.46f, 0, -0.36f, 0.46f, 0.12f, 0.36f, .5f, .5f, 1, 1, 1, 1, 1, 1);
            box(po, b, light, -0.28f, 0.12f, -0.22f, 0.28f, 0.86f, 0.16f, 0, 0, .5f, .5f, 1, 1, 1, 1);
            box(po, b, light, -0.46f, 0.86f, -0.30f, 0.46f, 0.96f, 0.40f, 0, 0, .5f, .5f, 1, 1, 1, 1);
            box(po, b, light, -0.44f, 0.96f, -0.30f, 0.44f, 1.50f, -0.17f, 0, 0, .5f, .5f, 1, 1, 1, 1);
            float y = 0.963f;                                                                   // the keys lie on the desk
            put(po, b, light, -0.42f, y, 0.36f, 0, 1, 0, 1, 0, 1, 1, 1, 1); put(po, b, light, 0.42f, y, 0.36f, .5f, 1, 0, 1, 0, 1, 1, 1, 1);
            put(po, b, light, 0.42f, y, -0.14f, .5f, .5f, 0, 1, 0, 1, 1, 1, 1); put(po, b, light, -0.42f, y, -0.14f, 0, .5f, 0, 1, 0, 1, 1, 1, 1);
            float z = -0.165f;                                                                  // the screen looks at whoever stands before it
            put(po, b, 0xF000F0, -0.40f, 1.00f, z, .5f, .5f, 0, 0, 1, 1, 1, 1, 1); put(po, b, 0xF000F0, 0.40f, 1.00f, z, 1, .5f, 0, 0, 1, 1, 1, 1, 1);
            put(po, b, 0xF000F0, 0.40f, 1.46f, z, 1, 0, 0, 0, 1, 1, 1, 1, 1); put(po, b, 0xF000F0, -0.40f, 1.46f, z, .5f, 0, 0, 0, 1, 1, 1, 1, 1);
        });
        boolean on = ((int) (s.ageInTicks / 8) & 1) == 0, trouble = s.mode == LineEntity.WAITS || s.mode >= LineEntity.SHORT;
        float r = trouble ? 1f : s.mode == LineEntity.IDLE ? 0.35f : 0.25f, g = trouble ? 0.55f : s.mode == LineEntity.IDLE ? 0.38f : 1f, bl = trouble ? 0.10f : s.mode == LineEntity.IDLE ? 0.40f : 0.45f;
        float k = s.mode == LineEntity.IDLE || on ? 1f : 0.35f;
        out.submitCustomGeometry(ps, RenderTypes.eyes(WHITE), (po, b) -> box(po, b, 0xF000F0, -0.07f, 1.50f, -0.29f, 0.07f, 1.60f, -0.19f, .4f, .4f, .6f, .6f, r * k, g * k, bl * k, 1));
    }

    /** Light where blocks are still wanted: nine of belt and four feet for a start, more belt if what was ordered is longer. */
    private static void wanted(State s, boolean belt, int l, int r, PoseStack ps, SubmitNodeCollector out) {
        int want = Math.max(9, s.need), have = belt ? l + r + 1 : 0, crew = 0;
        for (float[] f : s.arms) if (s.need == 0 || LineEntity.reaches(f[0], f[1], s.mid, s.back, s.hull)) crew++;
        if (have >= want && crew >= 4) return;
        boolean few = crew < 4;
        int lo = belt ? -l : 1, hi = belt ? r : 0, more = want - have, left = belt ? (more + 1) / 2 : 4, right = belt ? more / 2 : 4;
        float a = 0.22f + 0.07f * Mth.sin(s.ageInTicks * 0.2f), z = -s.back;
        int at = Math.round(s.mid), beside = s.need == 0 ? 3 : Math.max(3, Mth.ceil(s.hull[2] + 1f)), along = s.need == 0 ? 3 : Math.max(3, Math.round((s.hull[0] + s.hull[1]) * 0.3f));
        float[][] arms = s.arms;
        out.submitCustomGeometry(ps, RenderTypes.entityTranslucentEmissive(WHITE), (po, b) -> {
            if (have < want) {
                if (!belt) box(po, b, 0xF000F0, -0.5f, 0.001f, z - 0.5f, 0.5f, LineEntity.DECK, z + 0.5f, .4f, .4f, .6f, .6f, 0.3f, 1f, 0.55f, a + 0.2f);       // the first one goes here
                for (int i = 1; i <= left; i++) box(po, b, 0xF000F0, lo - i - 0.5f, 0.001f, z - 0.5f, lo - i + 0.5f, LineEntity.DECK, z + 0.5f, .4f, .4f, .6f, .6f, 0.3f, 0.86f, 1f, a);
                for (int i = 1; i <= right; i++) box(po, b, 0xF000F0, hi + i - 0.5f, 0.001f, z - 0.5f, hi + i + 0.5f, LineEntity.DECK, z + 0.5f, .4f, .4f, .6f, .6f, 0.3f, 0.86f, 1f, a);
            }
            if (few) for (int i = 0; i < 4; i++) {
                float x = at + (i < 2 ? -along : along), w = z + (i % 2 == 0 ? -beside : beside);
                boolean taken = false;
                for (float[] f : arms) if (Math.abs(f[0] - x) < 0.6f && Math.abs(f[1] - w) < 0.6f) taken = true;
                if (!taken) box(po, b, 0xF000F0, x - 0.44f, 0.001f, w - 0.44f, x + 0.44f, 1f, w + 0.44f, .4f, .4f, .6f, .6f, 1f, 0.72f, 0.2f, a);
            }
        });
    }

    /** The thing itself, everything twice: what is built as it is, the rest as a picture made of light. */
    private void thing(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, ObjMesh.Look k, float glow) {
        SubmitNodeCollector to = (SubmitNodeCollector) twice(out, k, glow, SubmitNodeCollector.class);
        if (s.inner != null) Minecraft.getInstance().getEntityRenderDispatcher().submit(s.inner, cam, 0, 0, 0, ps, to);
        else if (!s.part.isEmpty()) {
            RenderType rt = RenderTypes.entityCutoutNoCull(RigRenderer.texture(s.part));
            int light = s.lightCoords;
            for (ObjMesh.Part p : RigRenderer.mesh(s.part).parts.values()) to.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        }
    }

    /** Hands everything on, geometry twice: once so that the mesh knows how far it is built, once more for the light of what is still to come. */
    static Object twice(Object to, ObjMesh.Look k, float glow, Class<?> as) {
        return Proxy.newProxyInstance(LineRenderer.class.getClassLoader(), new Class<?>[]{as}, (self, method, a) -> {
            try {
                if (a != null && a.length == 3 && a[2] instanceof SubmitNodeCollector.CustomGeometryRenderer g) {
                    SubmitNodeCollector.CustomGeometryRenderer solid = (po, buf) -> { ObjMesh.look = k; try { if (k == null || k.cut() == null) g.render(po, buf); else { Slice c = new Slice(buf, k); g.render(po, c); c.end(); } } finally { ObjMesh.look = null; ObjMesh.lit = false; } };
                    Object r = method.invoke(to, a[0], a[1], solid);
                    if (glow > 0) {
                        SubmitNodeCollector.CustomGeometryRenderer light = (po, buf) -> { ObjMesh.look = k; ObjMesh.ghost = glow; try { g.render(po, new Gate(buf)); } finally { ObjMesh.look = null; ObjMesh.ghost = 0; ObjMesh.lit = false; } };
                        method.invoke(to, a[0], RenderTypes.entityTranslucentEmissive(WHITE), light);
                    }
                    return r;
                }
                Object r = method.invoke(to, a);
                return method.getReturnType().isInterface() && r != null && method.getReturnType().isAssignableFrom(SubmitNodeCollector.class) ? twice(r, k, glow, method.getReturnType()) : r;
            } catch (InvocationTargetException e) { throw e.getCause(); }
        });
    }

    /** In the picture of light only what a mesh itself draws has a place; whatever else a renderer adds (crews, lamps, flags) waits until the thing is there. */
    private static final class Gate implements VertexConsumer {
        private final VertexConsumer to;
        Gate(VertexConsumer to) { this.to = to; }
        @Override public VertexConsumer addVertex(float x, float y, float z) { if (ObjMesh.lit) to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { if (ObjMesh.lit) to.setColor(r, g, b, a); return this; }
        @Override public VertexConsumer setColor(int c) { if (ObjMesh.lit) to.setColor(c); return this; }
        @Override public VertexConsumer setUv(float u, float v) { if (ObjMesh.lit) to.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { if (ObjMesh.lit) to.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { if (ObjMesh.lit) to.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { if (ObjMesh.lit) to.setNormal(x, y, z); return this; }
        @Override public VertexConsumer setLineWidth(float w) { if (ObjMesh.lit) to.setLineWidth(w); return this; }
    }

    /** Of a section only what belongs to it: a mesh sees to that itself, everything else (the inside of the cockpit, its glass, lamps) is asked here, four corners at a time. */
    private static final class Slice implements VertexConsumer {
        private final VertexConsumer to; private final ObjMesh.Look k; private final float[] f = new float[4 * 9]; private final int[] c = new int[4], over = new int[4], sky = new int[4]; private int n;
        Slice(VertexConsumer to, ObjMesh.Look k) { this.to = to; this.k = k; }
        private int at() { return Math.max(0, n - 1); }
        void end() {
            if (n == 0) return; float x = 0, y = 0, z = 0; for (int i = 0; i < n; i++) { x += f[i * 9]; y += f[i * 9 + 1]; z += f[i * 9 + 2]; }
            if (k.deep(x / n, y / n, z / n) >= 0) for (int i = 0; i < n; i++) { int q = i * 9; to.addVertex(f[q], f[q + 1], f[q + 2]).setColor(c[i]).setUv(f[q + 3], f[q + 4]).setUv1(over[i] & 0xFFFF, over[i] >> 16 & 0xFFFF).setUv2(sky[i] & 0xFFFF, sky[i] >> 16 & 0xFFFF).setNormal(f[q + 5], f[q + 6], f[q + 7]); } n = 0;
        }
        @Override public VertexConsumer addVertex(float x, float y, float z) { if (ObjMesh.lit) { to.addVertex(x, y, z); return this; } if (n == 4) end(); int q = n * 9; f[q] = x; f[q + 1] = y; f[q + 2] = z; f[q + 3] = f[q + 4] = 0; f[q + 5] = 0; f[q + 6] = 1; f[q + 7] = 0; c[n] = -1; over[n] = 10 << 16; sky[n] = 0xF000F0; n++; return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { if (ObjMesh.lit) to.setColor(r, g, b, a); else c[at()] = (a & 255) << 24 | (r & 255) << 16 | (g & 255) << 8 | b & 255; return this; }
        @Override public VertexConsumer setColor(int v) { if (ObjMesh.lit) to.setColor(v); else c[at()] = v; return this; }
        @Override public VertexConsumer setUv(float u, float v) { if (ObjMesh.lit) to.setUv(u, v); else { f[at() * 9 + 3] = u; f[at() * 9 + 4] = v; } return this; }
        @Override public VertexConsumer setUv1(int u, int v) { if (ObjMesh.lit) to.setUv1(u, v); else over[at()] = u & 0xFFFF | v << 16; return this; }
        @Override public VertexConsumer setUv2(int u, int v) { if (ObjMesh.lit) to.setUv2(u, v); else sky[at()] = u & 0xFFFF | v << 16; return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { if (ObjMesh.lit) to.setNormal(x, y, z); else { int q = at() * 9; f[q + 5] = x; f[q + 6] = y; f[q + 7] = z; } return this; }
        @Override public VertexConsumer setLineWidth(float w) { if (ObjMesh.lit) to.setLineWidth(w); return this; }
    }

    /** One of the shop's arms, grown to the size of the work: foot, upper arm, forearm, wrist; two links find the point, the torch comes in from above. */
    private static void arm(ObjMesh m, int i, State s, float seam, float joint, boolean works, PoseStack ps, RenderType rt, SubmitNodeCollector out, int light) {
        ObjMesh.Part a0 = m.get("arm0a"), a1 = m.get("arm1a"), a2 = m.get("arm2a"), a3 = m.get("arm3a");
        if (a0 == null || a1 == null || a2 == null || a3 == null) return;
        if (Float.isNaN(foot)) { float y = 1e9f; for (int q = 1; q < a0.pos.length; q += 3) y = Math.min(y, a0.pos[q]); foot = y; }
        float ax = s.arms[i][0], az = s.arms[i][1], S = LineEntity.size(az, s.back), L1 = 0.70f, L2 = 0.66f, L3 = 0.26f;
        if (S > LineEntity.ARM * 1.05f) {                                                      // a crane does not stand on a block: a plinth of its own size hides the foot
            float p = 0.2f * S + 0.06f;
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(DESK), (po, b) -> box(po, b, light, ax - p, 0, az - p, ax + p, 1.02f, az + p, .5f, .5f, 1, 1, 1, 1, 1, 1));
        }
        float[] t = LineEntity.tip(i, ax, az, s.clock, s.mid, s.back, s.hull, seam, joint);
        float tx = a0.pivot.x + (t[0] - ax) / S, ty = foot + (t[1] - 1f) / S, tz = a0.pivot.z + (t[2] - az) / S;
        double dx = tx - a1.pivot.x, dz = tz - a1.pivot.z, far = Math.hypot(dx, dz), wrist = Math.toRadians(-35);
        double r = far - L3 * Math.cos(wrist), v = ty - L3 * Math.sin(wrist) - a1.pivot.y, D = Mth.clamp(Math.hypot(r, v), 0.2, (L1 + L2) * 0.995), dir = Math.atan2(v, r);
        double up = dir + Math.acos(Mth.clamp((L1 * L1 + D * D - L2 * L2) / (2 * L1 * D), -1, 1));
        double fore = Math.atan2(D * Math.sin(dir) - L1 * Math.sin(up), D * Math.cos(dir) - L1 * Math.cos(up));
        float w = works ? s.busy : 0, yaw = (float) Math.atan2(-dz, dx);                        // it faces the work also when it rests; what does not reach this hull rests
        float lean = Mth.lerp(w, -0.25f, (float) (Math.PI / 2 - up)), rise = Mth.lerp(w, -0.35f, (float) fore), end = Mth.lerp(w, -0.9f, (float) wrist);
        ps.pushPose();
        ps.translate(ax, 1f, az);
        ps.scale(S, S, S);
        ps.translate(-a0.pivot.x, -foot, -a0.pivot.z);
        FactoryRenderer.turn(ps, a0.pivot, new Quaternionf().rotateY(yaw)); FactoryRenderer.part(m, a0.name, ps, rt, out, light);
        FactoryRenderer.turn(ps, a1.pivot, new Quaternionf().rotateZ(-lean)); FactoryRenderer.part(m, a1.name, ps, rt, out, light);
        FactoryRenderer.turn(ps, a2.pivot, new Quaternionf().rotateZ(rise + lean)); FactoryRenderer.part(m, a2.name, ps, rt, out, light);
        FactoryRenderer.turn(ps, a3.pivot, new Quaternionf().rotateZ(end - rise)); FactoryRenderer.part(m, a3.name, ps, rt, out, light);
        ps.popPose();
    }
}
