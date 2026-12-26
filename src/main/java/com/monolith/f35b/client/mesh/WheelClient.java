package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.Wheels;
import com.monolith.f35b.physics.Tyres;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Wheels that are not as usual: a flat tyre lies on the ground and bulges, a torn one loses piece after piece, then there is the bare rim, then the drum of the brake.
 * Other tyres show what they are: lugs, studs, a stripe. The renderers ask here for every wheel before they draw it; whole ones of the works are not our business.
 */
public final class WheelClient {
    public interface Has { Tyres monolith$wheels(); void monolith$wheels(Tyres t); }

    private static final Identifier SHEET = MonolithF35B.id("textures/entity/garage.png");
    /** Pictures on the sheet, eight in a row. */
    private static final int BLACK = 0, STEEL = 1, ICE = 2, OLIVE = 3, WHITE = 4, RED = 5, RUST = 6, DARK = 7;
    private static Tyres now;

    private WheelClient() { }
    public static void init() { ClientTickEvents.END_CLIENT_TICK.register(WheelClient::tick); }
    /** A copy of what the machine has on its hubs now, null when all is as usual. */
    public static Tyres of(Entity e) {
        byte[] b = e.getAttached(Wheels.TYPE);
        if (b == null) return null;
        Tyres.Set s = Tyres.of(EntityType.getKey(e.getType()).getPath());
        if (s == null) return null;
        Tyres t = new Tyres(s); Wheels.read(t, b);
        return t.changed ? t : null;
    }
    public static void begin(EntityRenderState s) { now = s == null ? null : ((Has) s).monolith$wheels(); }

    // ================================================================== the wheel of a mesh, cut into rim and rubber
    private static final class Cut { int[] rim, rubber; float[] turn; float R, W; float u, v; }
    private static final Map<ObjMesh.Part, Cut> CUTS = new WeakHashMap<>();
    private static Cut cut(ObjMesh.Part p, float share) {
        return CUTS.computeIfAbsent(p, k -> {
            Cut c = new Cut();
            for (int i = 0; i < p.pos.length; i += 3) { c.R = Math.max(c.R, (float) Math.hypot(p.pos[i + 1], p.pos[i + 2])); c.W = Math.max(c.W, Math.abs(p.pos[i])); }
            int[] a = new int[p.quads], b = new int[p.quads]; float[] turn = new float[p.quads]; int n = 0, m = 0;
            for (int q = 0; q < p.quads; q++) {
                float y = 0, z = 0; for (int i = q * 12; i < q * 12 + 12; i += 3) { y += p.pos[i + 1] / 4; z += p.pos[i + 2] / 4; }
                if (Math.hypot(y, z) > share * c.R) { turn[m] = (float) (Math.atan2(z, y) / (2 * Math.PI) + 1) % 1; b[m++] = q; } else a[n++] = q;
            }
            c.rim = java.util.Arrays.copyOf(a, n); c.rubber = java.util.Arrays.copyOf(b, m); c.turn = turn;
            return c;
        });
    }

    /** @param i which wheel of the machine @param c,s cosine and sine of its roll; under the pose of its hub. @return false: it is as usual, draw it yourself */
    public static boolean draw(ObjMesh.Part p, int i, PoseStack ps, SubmitNodeCollector out, RenderType solid, int light, boolean flip, float c, float s) {
        Tyres t = now;
        if (t == null || i >= t.n || p == null) return false;
        Tyres.Wheel w = t.set.at[i]; int kind = t.kind[i]; boolean extra = kind != t.set.stock && kind != Tyres.NONE;
        if (!extra && kind != Tyres.NONE && t.air[i] > 0.98f && t.rubber[i] > 0.98f) return false;
        Cut k = cut(p, (float) (w.rim() / w.r()));
        float to = k.R / (float) w.r(), rubber = t.rubber[i], air = t.air[i], floor = (float) (w.r() - t.low(i)) * to; boolean up = i == t.jacked && t.up > 0.5f, warm = com.monolith.f35b.client.Optics.heat();
        if (kind == Tyres.NONE) { float[] d = drum(k.R * (float) (w.rim() / w.r()) * 0.55f, k.W * 0.55f); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SHEET), (po, buf) -> list(po, buf, light, d, flip, c, s, 9, warm)); return true; }
        float ground = up || rubber <= 0 ? 9 : floor;
        out.submitCustomGeometry(ps, solid, (po, buf) -> {
            if (p.from(po) != p && rubber > 0) { p.emitAt(po, buf, light, flip, c, s, 0, 0, 0); return; }       // from afar only a missing tyre is seen
            part(po, buf, light, p, k.rim, null, 1, flip, c, s, ground, warm);
            if (rubber > 0) part(po, buf, light, p, k.rubber, k.turn, air > 0.15f || rubber > 0.93f ? 1 : rubber, flip, c, s, ground, warm);
        });
        if (extra && rubber > 0) { float[] d = marks(kind, k.R, k.W, (float) (w.rim() / w.r())); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SHEET), (po, buf) -> { if (p.from(po) == p) list(po, buf, light, d, flip, c, s, ground, warm); }); }
        return true;
    }

    /** @param left how much of the rubber is there, piece by piece @param floor how far under the hub the ground is */
    private static void part(PoseStack.Pose po, VertexConsumer buf, int light, ObjMesh.Part p, int[] quads, float[] turn, float left, boolean flip, float c, float s, float floor, boolean warm) {
        float k = flip ? -1 : 1;
        for (int j = 0; j < quads.length; j++) {
            if (turn != null && left < 1) { int h = (int) (turn[j] * 20) * 0x9E3779B1; h ^= h >>> 15; if ((h & 255) / 255f > left + 0.06f) continue; }
            for (int v = quads[j] * 4, e = v + 4; v < e; v++) vertex(po, buf, light, p.pos[v * 3] * k, p.pos[v * 3 + 1], p.pos[v * 3 + 2] * k, p.nrm[v * 3] * k, p.nrm[v * 3 + 1], p.nrm[v * 3 + 2] * k, p.uv[v * 2], p.uv[v * 2 + 1], c, s, floor, warm);
        }
    }
    private static void vertex(PoseStack.Pose po, VertexConsumer buf, int light, float x, float y, float z, float a, float b, float d, float u, float v, float c, float s, float floor, boolean warm) {
        float Y = y * c - z * s, Z = y * s + z * c;
        if (Y < -floor) { float deep = -floor - Y; Y = -floor; x += Math.signum(x) * deep * 0.55f; }                // what the ground pushes in comes out at the sides
        buf.addVertex(po, x, Y, Z).setColor(1f, warm ? 0f : 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, a, b * c - d * s, b * s + d * c);
    }

    // ================================================================== things that are built here: eight numbers a corner, place, direction, picture
    private static void list(PoseStack.Pose po, VertexConsumer buf, int light, float[] q, boolean flip, float c, float s, float floor, boolean warm) {
        float k = flip ? -1 : 1;
        for (int i = 0; i < q.length; i += 8) vertex(po, buf, light, q[i] * k, q[i + 1], q[i + 2] * k, q[i + 3] * k, q[i + 4], q[i + 5] * k, q[i + 6], q[i + 7], c, s, floor, warm);
    }
    private static final class Shape {
        final java.util.ArrayList<Float> f = new java.util.ArrayList<>();
        void quad(V3 a, V3 b, V3 c, V3 d, int pic) {
            V3 n = b.sub(a).cross(d.sub(a)).norm(); V3[] p = {a, b, c, d}; float u = pic % 8 / 8f, v = pic / 8 / 2f;
            for (int i = 0; i < 4; i++) for (double x : new double[]{p[i].x, p[i].y, p[i].z, n.x, n.y, n.z, u + (i == 0 || i == 3 ? 0.005 : 0.12), v + (i < 2 ? 0.01 : 0.48)}) f.add((float) x);
        }
        /** A box round o, along three directions that are as long as it reaches. */
        void box(V3 o, V3 x, V3 y, V3 z, int pic) {
            V3[] a = {x, y, z};
            for (int i = 0; i < 3; i++) for (int g = -1; g <= 1; g += 2) { V3 n = a[i].mul(g), u = a[(i + 1) % 3], v = a[(i + 2) % 3].mul(g); quad(o.add(n).sub(u).sub(v), o.add(n).add(u).sub(v), o.add(n).add(u).add(v), o.add(n).sub(u).add(v), pic); }
        }
        float[] done() { float[] r = new float[f.size()]; for (int i = 0; i < r.length; i++) r[i] = f.get(i); return r; }
    }
    private static V3 round(double a, double r) { return new V3(0, Math.cos(a) * r, Math.sin(a) * r); }
    private static final Map<Long, float[]> BUILT = new HashMap<>();
    private static long key(int kind, float a, float b) { return (long) kind << 40 | (long) Math.round(a * 1000) << 20 | Math.round(b * 1000); }

    /** What is left on the axle without a wheel. */
    private static float[] drum(float r, float w) {
        return BUILT.computeIfAbsent(key(9, r, w), k -> {
            Shape s = new Shape(); int n = 10;
            for (int i = 0; i < n; i++) {
                double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n; V3 x = new V3(w, 0, 0);
                s.quad(round(a, r).sub(x), round(b, r).sub(x), round(b, r).add(x), round(a, r).add(x), RUST);
                for (int g = -1; g <= 1; g += 2) s.quad(round(a, r).add(x.mul(g)), round(b, r).add(x.mul(g)), x.mul(g), x.mul(g), DARK);
            }
            for (int i = 0; i < 5; i++) s.box(new V3(w, 0, 0).add(round(i * 2 * Math.PI / 5, r * 0.6)), new V3(w * 0.35, 0, 0), new V3(0, r * 0.07, 0), new V3(0, 0, r * 0.07), STEEL);
            return s.done();
        });
    }
    /** What tells one tyre from another. */
    private static float[] marks(int kind, float R, float W, float rim) {
        return BUILT.computeIfAbsent(key(kind, R, W), k -> {
            Shape s = new Shape();
            if (kind == Tyres.MUD) for (int i = 0; i < 14; i++) for (int g = -1; g <= 1; g += 2) {      // lugs like the paws of a tractor
                double a = (i + (g > 0 ? 0.5 : 0)) * 2 * Math.PI / 14; V3 o = round(a, 1), t = round(a + Math.PI / 2, 1);
                s.box(o.mul(R * 1.0).add(new V3(g * W * 0.56, 0, 0)), new V3(W * 0.50, 0, 0).add(t.mul(R * 0.05 * g)), o.mul(R * 0.045), t.mul(R * 0.055), BLACK);
                s.box(o.mul(R * 0.93).add(new V3(g * W * 1.02, 0, 0)), new V3(W * 0.07, 0, 0), o.mul(R * 0.085), t.mul(R * 0.05), BLACK);
            }
            if (kind == Tyres.WINTER) {
                for (int i = 0; i < 20; i++) for (int g = -1; g <= 1; g++) { double a = (i + g * 0.33) * 2 * Math.PI / 20; V3 o = round(a, 1), t = round(a + Math.PI / 2, 1); s.box(o.mul(R * 1.012).add(new V3(g * W * 0.62, 0, 0)), new V3(R * 0.022, 0, 0), o.mul(R * 0.022), t.mul(R * 0.022), STEEL); }
                ring(s, W * 1.012, R * 0.80, R * 0.86, 24, 2, 3, ICE);
            }
            if (kind == Tyres.ROAD) ring(s, W * 1.012, R * 0.80, R * 0.835, 24, 1, 1, WHITE);
            if (kind == Tyres.ARMY) { ring(s, W * 1.012, R * 0.76, R * 0.86, 24, 4, 6, OLIVE); ring(s, W * 1.010, R * Math.max(rim + 0.03, 0.62), R * Math.max(rim + 0.06, 0.65), 24, 1, 1, OLIVE); }
            return s.done();
        });
    }
    /** A band on both flanks: of every `of` pieces the first `on` are painted. */
    private static void ring(Shape s, double x, double r0, double r1, int n, int on, int of, int pic) {
        for (int i = 0; i < n; i++) if (i % of < on) for (int g = -1; g <= 1; g += 2) { double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n; V3 o = new V3(x * g, 0, 0); s.quad(round(a, r0).add(o), round(a, r1).add(o), round(b, r1).add(o), round(b, r0).add(o), pic); }
    }

    /** The jack under the sill beside the wheel somebody works on; in the frame of the mesh. */
    public static void jack(PoseStack ps, SubmitNodeCollector out, int light) {
        Tyres t = now;
        if (t == null || t.jacked < 0 || t.up <= 0) return;
        Tyres.Wheel w = t.set.at[t.jacked]; float k = (float) Math.max(0.55, Math.min(1.6, w.r() / 0.42)), up = t.up * t.up * (3 - 2 * t.up);
        double x = t.set.bike ? 0 : Math.signum(w.x()) * (t.set.half - 0.16 * k), z = t.set.bike ? 0 : w.z() + (w.z() < 0 ? 1 : -1) * (w.r() + 0.26 * k), low = -0.07 * up, top = w.r() * (t.set.bike ? 0.85 : 0.74) - 0.10 * (1 - up), h = top - low, half = 0.17 * k, lean = Math.max(0.05, half * (1.15 - 0.45 * up));
        Shape s = new Shape(); double d = 0.025 * k;
        s.box(new V3(x, low + d, z), new V3(0.10 * k, 0, 0), new V3(0, d, 0), new V3(0, 0, half), RED);
        s.box(new V3(x, top - d, z), new V3(0.07 * k, 0, 0), new V3(0, d, 0), new V3(0, 0, 0.07 * k), DARK);
        for (int g = -1; g <= 1; g += 2) {                                               // four arms, a screw through their knees
            V3 foot = new V3(x, low + 2 * d, z + g * 0.03 * k), knee = new V3(x, low + h / 2, z + g * lean), head = new V3(x, top - 2 * d, z + g * 0.03 * k);
            for (V3[] a : new V3[][]{{foot, knee}, {knee, head}}) { V3 m = a[0].add(a[1]).mul(0.5), y = a[1].sub(a[0]).mul(0.5), q = new V3(1, 0, 0).cross(y).norm().mul(d * 0.8); s.box(m, new V3(0.045 * k, 0, 0), y, q, RED); }
        }
        s.box(new V3(x, low + h / 2, z), new V3(d * 0.5, 0, 0), new V3(0, d * 0.5, 0), new V3(0, 0, lean + 0.10 * k), STEEL);
        s.box(new V3(x + Math.signum(x == 0 ? 1 : x) * 0.05 * k, low + h / 2, z + lean + 0.10 * k), new V3(0.09 * k, 0, 0), new V3(0, d * 0.45, 0), new V3(0, 0, d * 0.45), STEEL);
        float[] q = s.done();
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SHEET), (po, buf) -> list(po, buf, light, q, false, 1, 0, 9, false));
    }

    // ================================================================== what one hears and sees of them on the road
    private static final Map<Tyres, double[]> BEAT = new WeakHashMap<>();
    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        var r = mc.level.getRandom();
        for (Matter.Form f : Matter.forms(mc.level)) {
            Tyres t = f.h.rigid().tyres; Entity e = f.h.self();
            if (t == null || !t.changed || f.now == null || e.isRemoved() || e.distanceToSqr(mc.player) > 72 * 72) continue;
            double v = f.h.rigid().vel.len();
            if (v < 1) continue;
            double[] beat = BEAT.computeIfAbsent(t, k -> new double[t.n]);
            boolean grinds = false;
            for (int i = 0; i < t.n; i++) {
                Tyres.Wheel w = t.set.at[i]; boolean bare = t.kind[i] == Tyres.NONE || t.rubber[i] <= 0;
                if (!bare && t.air[i] > 0.3f) continue;
                V3 p = f.body().out(new V3(w.x(), t.low(i) + 0.03, w.z()));
                var on = mc.level.getBlockState(BlockPos.containing(p.x, p.y - 0.2, p.z)); boolean soft = on.is(BlockTags.DIRT) || on.is(BlockTags.SAND) || on.is(BlockTags.SNOW) || on.isAir();
                if (on.isAir()) continue;
                V3 back = f.h.rigid().vel.mul(-0.012);
                if (bare) {
                    grinds |= !soft || r.nextInt(3) == 0;
                    for (int k = 0; k < (soft ? 1 : 2 + (int) (v / 7)); k++) mc.level.addParticle(soft ? new BlockParticleOption(Fx.BLOCK, on) : k == 0 && r.nextInt(4) == 0 ? Fx.LAVA : Fx.ELECTRIC_SPARK, p.x, p.y + 0.04, p.z, back.x + r.nextGaussian() * 0.08, 0.12 + r.nextDouble() * 0.16, back.z + r.nextGaussian() * 0.08);
                } else {
                    beat[i] += v * 0.05 / (2 * Math.PI * w.r());
                    if (beat[i] >= 1) { beat[i] %= 1; mc.level.playLocalSound(p.x, p.y, p.z, MonolithF35B.SND_TYRE_FLAP, SoundSource.NEUTRAL, (float) Math.min(0.8, 0.25 + v * 0.04), (float) Mth.clamp(0.62 / w.r() * 0.7 + r.nextDouble() * 0.12, 0.55, 1.8), false); }
                    if (r.nextFloat() < v * 0.03f) mc.level.addParticle(r.nextBoolean() ? new BlockParticleOption(Fx.BLOCK, Blocks.BLACK_CONCRETE.defaultBlockState()) : Fx.SMOKE, p.x, p.y + 0.05, p.z, back.x, 0.05, back.z);
                }
            }
            if (grinds && e.tickCount % 9 == 0) mc.level.playLocalSound(e.getX(), e.getY(), e.getZ(), MonolithF35B.SND_RIM, SoundSource.NEUTRAL, (float) Math.min(1, 0.25 + v * 0.05), (float) Mth.clamp(0.7 + v * 0.02, 0.7, 1.4), false);
        }
    }
}
