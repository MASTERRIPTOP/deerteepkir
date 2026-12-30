package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.act.Stance;
import com.monolith.f35b.client.act.ActClient;
import com.monolith.f35b.client.act.Lie;
import com.monolith.f35b.guard.Guard;
import com.monolith.f35b.physics.Cloth;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Gear;
import com.monolith.f35b.suit.Style;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Cloaks over the back and both sides, open in front. physics/Cloth hangs the cloth, tools/gen_cloaks.py has painted it: grey that takes the chosen colour,
 * colour that stays, and what glows. For every colour one sheet is mixed, so a cloak is drawn once.
 */
final class Cloak {
    private static final int W = 64, H = 96, R = Cloth.ROWS, C = Cloth.COLS;
    private static final Cloth CLOTH = new Cloth();
    /** How far below the shoulder the hem is, in model pixels; the rest are of the usual length. */
    private static final Map<String, Float> LONG = Map.of("royal", 20.5f, "night", 19f, "monocloak", 19f, "ragged", 18f, "leshy", 18f, "poncho", 16f, "winter", 17.5f);
    private record Sheet(Identifier cloth, Identifier glow) { }
    private static final Map<String, Sheet> SHEETS = new HashMap<>();
    private static final Sheet NONE = new Sheet(null, null);

    private static Sheet sheet(String id, int dye) {
        return SHEETS.computeIfAbsent(id + "_" + Integer.toHexString(dye), k -> {
            try (InputStream in = Guard.read(MonolithF35B.id("textures/entity/cloak_" + id + ".png")); NativeImage a = NativeImage.read(in)) {
                DynamicTexture cloth = new DynamicTexture(() -> "monolith cloak " + k, W, H, false), glow = new DynamicTexture(() -> "monolith cloak light " + k, W, H, false); boolean lit = false;
                int r = dye >> 16 & 255, g = dye >> 8 & 255, b = dye & 255;
                for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
                    int over = a.getPixel(x + W, y), base = a.getPixel(x, y), light = a.getPixel(x + 2 * W, y);
                    cloth.getPixels().setPixel(x, y, (over >>> 24) != 0 ? over : (base >>> 24) == 0 ? 0 : 0xFF000000 | (base >> 16 & 255) * r / 255 << 16 | (base >> 8 & 255) * g / 255 << 8 | (base & 255) * b / 255);
                    glow.getPixels().setPixel(x, y, light); lit |= (light >>> 24) != 0;
                }
                cloth.upload(); var tm = Minecraft.getInstance().getTextureManager(); Identifier i = MonolithF35B.id("cloak/" + k), j = MonolithF35B.id("cloak/" + k + "_light"); tm.register(i, cloth);
                if (lit) { glow.upload(); tm.register(j, glow); } else glow.close();
                return new Sheet(i, lit ? j : null);
            } catch (Exception e) { return NONE; }
        });
    }

    private static Quat turn(ModelPart m) { return Quat.axisAngle(new V3(0, 0, 1), m.zRot).mul(Quat.axisAngle(new V3(0, 1, 0), m.yRot)).mul(Quat.axisAngle(new V3(1, 0, 0), m.xRot)); }
    private static void limb(ModelPart p, float bend, boolean arm, int side) {
        V3 at = new V3(p.x, p.y, p.z); Quat q = turn(p); double w = arm ? 3.1 + CLOTH.wide : 2.3, back = arm ? 3.2 : 2.5, cut = arm ? 4 : 6;
        CLOTH.box[CLOTH.boxes++].set(at, q, -w, w, arm ? -2.2 : 0, cut, -2.2, back, side);
        CLOTH.box[CLOTH.boxes++].set(at.add(q.rot(new V3(0, cut, 0))), q.mul(Quat.axisAngle(new V3(1, 0, 0), bend)), -w, w, 0, arm ? 6.5 : 6.4, -2.2, back, side);
    }

    /** How far a sleeve with its patch stands out. */
    private static double sleeve(HumanoidRenderState s) { Gear g = Gear.of(s.chestEquipment); if (g == null) g = Gear.of(s.legsEquipment); return g == null ? 0 : Marks.size(g.id(), GearRenderer.mesh(g.id())).arm() - 8.25 + 1.1; }
    /** @param pack a pack hangs over it */
    static void draw(Style.Worn k, Worn w, HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light, GearRenderer.Deep d, float arm, boolean pack) {
        ActClient.Mien q = ((ActClient.Has) s).monolith$mien(); if (q != null && (q.bits >> Stance.SHIFT & 3) == Stance.DEAD) return;      // he lies on it
        String id = k.piece().id(); Sheet tx = sheet(id, Style.DYE[k.colour()]); if (tx.cloth == null) return;
        Cloth c = CLOTH; Lie lie = Lie.of(s); boolean sits = s.isPassenger; ModelPart body = m.body;
        c.at = new V3(body.x, body.y, body.z); c.turn = turn(body); c.length = LONG.getOrDefault(id, 17f) * (sits ? .8 : 1); c.rear = d.rear() + (pack ? 0 : .2); c.front = d.front(); c.wide = Math.max(arm * 1.1, sleeve(s));  c.high = d.front() > 2.2 ? .5 : 0;
        c.pace = Math.min(1, s.walkAnimationSpeed); c.time = s.ageInTicks / 20; c.pressed = pack; c.lean = c.side = c.lift = 0;
        if (s instanceof AvatarRenderState a) { c.lean = Math.toRadians(Mth.clamp(4 + a.capeLean * .45f + Math.max(0, a.capeFlap) * .5f, 0, 68)); c.side = Math.toRadians(a.capeLean2 * .4f); c.lift = Mth.clamp((a.capeFlap - 9) / 23, 0, 1); }
        c.boxes = 0; c.box[c.boxes++].set(c.at, c.turn, -4.2, 4.2, -1, 12.3, -2.2, d.rear() + .3, 0);
        limb(m.rightArm, GearRenderer.joint(m.rightArm), true, -1); limb(m.leftArm, GearRenderer.joint(m.leftArm), true, 1); limb(m.rightLeg, GearRenderer.joint(m.rightLeg), false, 0); limb(m.leftLeg, GearRenderer.joint(m.leftLeg), false, 0);
        if (lie != null) { c.flat = lie.flat(); c.down = lie.down(); c.wind = lie.behind(); c.ground = lie.ground(); }
        else { c.flat = 0; c.down = new V3(0, 1, 0); c.wind = new V3(0, 0, 1); ModelPart r = m.root(); c.ground = r.xRot == 0 && r.y > .5f ? new V3(0, 24 - r.y, 0) : null; }                           // sitting on the ground he sits on its hem too
        c.hang();

        float[] v = new float[R * C * 3], n = new float[R * C * 3]; for (int r = 0; r < R; r++) for (int i = 0; i < C * 3; i++) v[r * C * 3 + i] = (float) c.p[r][i] / 16;
        for (int r = 0; r + 1 < R; r++) for (int i = 0; i + 1 < C; i++) { float[] f = face(v, r, i); for (int e : new int[]{at(r, i), at(r, i + 1), at(r + 1, i), at(r + 1, i + 1)}) { n[e] += f[0]; n[e + 1] += f[1]; n[e + 2] += f[2]; } }
        for (int i = 0; i < n.length; i += 3) { float l = Mth.sqrt(n[i] * n[i] + n[i + 1] * n[i + 1] + n[i + 2] * n[i + 2]); if (l > 1e-6f) { n[i] /= l; n[i + 1] /= l; n[i + 2] /= l; } }
        ps.pushPose(); m.root().translateAndRotate(ps);
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(tx.cloth), (po, b) -> { sheet(po, b, v, n, .009f, 0, light); sheet(po, b, v, n, -.009f, .5f, light); });
        if (tx.glow != null) out.submitCustomGeometry(ps, RenderTypes.eyes(tx.glow), (po, b) -> sheet(po, b, v, n, .0105f, 0, LightTexture.FULL_BRIGHT));
        if (id.equals("banner")) flag(w, ps, out, v, n, light);
        ps.popPose();
    }
    private static int at(int r, int i) { return (r * C + i) * 3; }
    private static float[] face(float[] v, int r, int i) {
        int a = at(r, i), b = at(r, i + 1), c = at(r + 1, i + 1), d = at(r + 1, i); float ax = v[c] - v[a], ay = v[c + 1] - v[a + 1], az = v[c + 2] - v[a + 2], bx = v[d] - v[b], by = v[d + 1] - v[b + 1], bz = v[d + 2] - v[b + 2];
        float x = ay * bz - az * by, y = az * bx - ax * bz, z = ax * by - ay * bx, l = Mth.sqrt(x * x + y * y + z * z); return l < 1e-9f ? new float[]{0, 0, 1} : new float[]{x / l, y / l, z / l};
    }
    /** One face of the cloth. {@code off} metres from the middle of it, minus is the inside; {@code v0}: which half of the sheet. */
    private static void sheet(PoseStack.Pose po, VertexConsumer b, float[] v, float[] n, float off, float v0, int light) {
        for (int r = 0; r + 1 < R; r++) for (int i = 0; i + 1 < C; i++) {
            float[] f = face(v, r, i); float s = off < 0 ? -1 : 1;
            for (int e = 0; e < 4; e++) { int g = off < 0 ? 3 - e : e, rr = r + (g > 1 ? 1 : 0), ii = i + (g == 1 || g == 2 ? 1 : 0); knot(po, b, v, n, rr, ii, off, .002f + Cloth.U[ii] * .996f, v0 + .001f + Cloth.V[rr] * .498f, light, f[0] * s, f[1] * s, f[2] * s); }
        }
    }
    private static void knot(PoseStack.Pose po, VertexConsumer b, float[] v, float[] n, int r, int i, float off, float tu, float tv, int light, float nx, float ny, float nz) {
        int a = at(r, i); b.addVertex(po, v[a] + n[a] * off, v[a + 1] + n[a + 1] * off, v[a + 2] + n[a + 2] * off).setColor(1f, 1f, 1f, 1f).setUv(tu, tv).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz);
    }
    /** The own flag over the whole back. */
    private static void flag(Worn w, PoseStack ps, SubmitNodeCollector out, float[] v, float[] n, int light) {
        Dress.Flag f = Dress.flagOf(w); int i0 = 3, i1 = C - 4, r0 = 1, r1 = R - 2;
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(f.tx()), (po, b) -> {
            for (int r = r0; r < r1; r++) for (int i = i0; i < i1; i++) {
                float[] q = face(v, r, i);
                for (int e = 0; e < 4; e++) { int rr = r + (e > 1 ? 1 : 0), ii = i + (e == 1 || e == 2 ? 1 : 0); float a = 1 - (Cloth.U[ii] - Cloth.U[i0]) / (Cloth.U[i1] - Cloth.U[i0]), d = (rr - r0) / (float) (r1 - r0); knot(po, b, v, n, rr, ii, .011f, Mth.lerp(a, f.u0(), f.u1()), Mth.lerp(d, f.v0(), f.v1()), light, q[0], q[1], q[2]); }
            }
        });
    }
    private Cloak() { }
}
