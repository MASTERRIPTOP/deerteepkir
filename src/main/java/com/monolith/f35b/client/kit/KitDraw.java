package com.monolith.f35b.client.kit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.kit.Chute;
import com.monolith.f35b.kit.Kit;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/**
 * What is seen of a man's kit: the canopy over him with its lines, the rig on his back, the tank, mask and fins in the water, the lamp on his forehead.
 * Everything is built here from flat pieces, in metres with the feet at zero, x to his right, y up and z to his back, and hung on the joints of the body.
 */
public final class KitDraw {
    private static final Identifier CLOTH = MonolithF35B.id("textures/entity/canopy.png"), GEAR = MonolithF35B.id("textures/entity/kit.png");
    private static final int BRIGHT = 0xF000F0;
    /** Pieces of the two pictures, 64 by 64: u0, v0, u1, v1. */
    private static final float[] TOP = uv(0, 0, 64, 28), UNDER = uv(0, 28, 64, 44), MOUTH = uv(1, 45, 15, 47), LINE = uv(17, 45, 19, 47), RISER = uv(21, 45, 23, 47), WHITE = uv(0, 48, 32, 64), ORANGE = uv(32, 48, 64, 64);
    private static final float[] FABRIC = uv(0, 0, 16, 16), STRAP = uv(16, 0, 32, 16), PAINT = uv(32, 0, 48, 16), STEEL = uv(48, 0, 64, 16), RUBBER = uv(0, 16, 16, 32), GLASS = uv(16, 16, 32, 32), BLADE = uv(32, 16, 48, 32),
            HOUSING = uv(48, 16, 56, 24), LENS = uv(56, 16, 64, 24), LENS_ON = uv(48, 24, 56, 32), HANDLE = uv(56, 24, 64, 32);
    private static float[] uv(int a, int b, int c, int d) { return new float[]{a / 64f, b / 64f, c / 64f, d / 64f}; }

    /** How the canopy over somebody has been seen to move: when it came, how he turns. */
    private static final class Anim { int kind; float since, bank, yaw, age; }
    private static final Map<Integer, Anim> SEEN = new HashMap<>();

    private KitDraw() { }

    // ------------------------------------------------------------------ the body under it
    /** Hands on the toggles, legs hanging; with the brakes the hands come down. */
    public static void hang(HumanoidModel<?> m, int kit, float t) {
        int brake = (kit & Kit.BRAKE) >> 8, canopy = kit & Kit.CANOPY;
        float up = canopy != Chute.MAIN ? -2.95f : brake == 2 ? -0.95f : brake == 1 ? -2.05f : -2.75f, sway = 0.05f * Mth.sin(t * 0.11f);
        m.rightArm.xRot = up; m.leftArm.xRot = up; m.rightArm.yRot = m.leftArm.yRot = 0; m.rightArm.zRot = 0.20f; m.leftArm.zRot = -0.20f;
        m.rightLeg.xRot = 0.16f + sway; m.leftLeg.xRot = 0.04f - sway; m.rightLeg.yRot = m.leftLeg.yRot = 0; m.rightLeg.zRot = 0.05f; m.leftLeg.zRot = -0.05f;
    }
    /** Belly to the ground: arms and legs spread and a little bent, as a body flies. */
    public static void arch(HumanoidModel<?> m, float t) {
        float wave = 0.05f * Mth.sin(t * 0.9f);
        m.rightArm.xRot = -2.25f + wave; m.leftArm.xRot = -2.25f - wave; m.rightArm.yRot = m.leftArm.yRot = 0; m.rightArm.zRot = 1.05f; m.leftArm.zRot = -1.05f;
        m.rightLeg.xRot = 0.55f - wave; m.leftLeg.xRot = 0.55f + wave; m.rightLeg.yRot = m.leftLeg.yRot = 0; m.rightLeg.zRot = 0.36f; m.leftLeg.zRot = -0.36f;
        m.head.xRot = -0.9f;
    }

    // ------------------------------------------------------------------ the whole of it
    public static void draw(int kit, AvatarRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light, float back) {
        if (kit == 0 || s.isInvisible) return;
        int canopy = kit & Kit.CANOPY;
        boolean wet = (kit & Kit.BREATH) != 0, eyes = !m.head.visible;                             // his own body seen with his own eyes: no mask and no lamp before them
        if (wet) {
            bone(ps, m.body, 0, 1.5f); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> tank(po, b, light, back)); ps.popPose();
            if (!eyes) { bone(ps, m.head, 0, 1.5f); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> mask(po, b, light)); ps.popPose(); }
            for (int i = 0; i < 2; i++) { float x = i == 0 ? 0.119f : -0.119f; bone(ps, i == 0 ? m.rightLeg : m.leftLeg, x, 0.75f); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> fin(po, b, light, x)); ps.popPose(); }
        } else if ((kit & Kit.RIG) != 0 || canopy != 0) {
            boolean seat = (kit & Kit.SEAT) != 0;
            bone(ps, m.body, 0, 1.5f); out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> rig(po, b, light, back, seat)); ps.popPose();
        }
        if ((kit & Kit.LAMP) != 0 && !eyes) {
            boolean lit = (kit & Kit.LIT) != 0, helmet = !s.headEquipment.isEmpty();
            bone(ps, m.head, 0, 1.5f);
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> lamp(po, b, light, helmet));
            out.submitCustomGeometry(ps, lit ? RenderTypes.eyes(GEAR) : RenderTypes.entityCutoutNoCull(GEAR), (po, b) -> lens(po, b, lit ? BRIGHT : light, helmet, lit));
            ps.popPose();
        }
        if (canopy == 0) { SEEN.remove(s.id); return; }
        if (SEEN.size() > 300) SEEN.clear();
        Anim a = SEEN.computeIfAbsent(s.id, k -> new Anim());
        float t = s.ageInTicks, dt = t - a.age;
        if (a.kind != canopy || dt < 0 || dt > 40) { a.kind = canopy; a.since = t; a.bank = 0; }
        else if (dt > 0.001f) { float want = Mth.clamp(Mth.wrapDegrees(s.bodyRot - a.yaw) / dt * 7f, -24, 24); a.bank += (want - a.bank) * Math.min(1, dt * 0.2f); }
        a.yaw = s.bodyRot; a.age = t;
        float open = Mth.clamp((t - a.since) / (canopy == Chute.RESERVE ? Chute.FILL_RESERVE : Chute.FILL), 0, 1), bank = canopy == Chute.MAIN ? a.bank : 0;
        int brake = (kit & Kit.BRAKE) >> 8;
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotationZ(Mth.PI));
        ps.translate(0, -1.5f, 0);                                                              // the same room as the joints of the body, without its nodding
        ps.translate(0, 1.60f, 0.04f);                                                          // the risers end over the shoulders: everything turns about them
        if (canopy == Chute.STREAMER) ps.mulPose(new Quaternionf().rotationY(t * 0.55f));
        ps.mulPose(new Quaternionf().rotationZ(-bank * Mth.DEG_TO_RAD).rotateX(0.06f * Mth.sin(t * 0.07f)));
        if (canopy == Chute.RESERVE) out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(CLOTH), (po, b) -> dome(po, b, light, open, t));
        else { boolean bad = canopy == Chute.STREAMER; out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(CLOTH), (po, b) -> wing(po, b, light, bad ? 0.5f : open, brake, t, bad)); }
        ps.popPose();
    }

    private static void bone(PoseStack ps, ModelPart p, float x, float y) {
        ps.pushPose(); boolean v = p.visible; p.visible = true; p.translateAndRotate(ps); p.visible = v;
        ps.mulPose(new Quaternionf().rotationZ(Mth.PI)); ps.translate(-x, -y, 0);
    }
    private static float ease(float x) { return x * x * (3 - 2 * x); }

    // ------------------------------------------------------------------ the wing
    private static final int CELLS = 9, SUB = 2, NX = CELLS * SUB, NZ = 6;
    /** A place on the wing: u from the left tip to the right, -1 to 1; v from the nose to the tail; the upper skin or the lower. */
    private static void wingAt(float[] o, float u, float v, boolean top, float span, float chord, float arc, float rise, int brake, float flutter, float t) {
        float a = u * arc, r = span / 2 / Math.max(0.05f, Mth.sin(arc));
        float x = r * Mth.sin(a), y = rise + r * (Mth.cos(a) - 1), z = (v - 0.3f) * chord;
        float th = 0.34f * chord / 3.1f * (v < 0.25f ? 0.55f + 0.45f * Mth.sin(v / 0.25f * Mth.HALF_PI) : Mth.cos((v - 0.25f) / 0.75f * Mth.HALF_PI));
        if (top) {
            float cell = (u + 1) / 2 * CELLS, bulge = 0.07f * Mth.sin(Mth.PI * (cell - Mth.floor(cell))) * Math.min(1, th * 4);
            x += (th + bulge) * Mth.sin(a); y += (th + bulge) * Mth.cos(a);
        }
        if (v > 0.72f && brake > 0) y -= brake * 0.20f * Mth.square((v - 0.72f) / 0.28f);
        if (flutter > 0) { y += flutter * 0.35f * Mth.sin(t * 1.9f + u * 7 + v * 5); z += flutter * 0.2f * Mth.cos(t * 1.3f + u * 5); }
        o[0] = x; o[1] = y; o[2] = z;
    }
    private static void wing(PoseStack.Pose po, VertexConsumer b, int light, float open, int brake, float t, boolean streamer) {
        float e = ease(open), span = streamer ? 1.1f : 7.4f * (0.13f + 0.87f * e), chord = 3.1f * (streamer ? 0.8f : 0.5f + 0.5f * e), arc = 0.56f * (streamer ? 0.3f : 0.25f + 0.75f * e), rise = streamer ? 3.6f : 4.0f, flutter = streamer ? 1f : 1 - e;
        float[][][] top = new float[NX + 1][NZ + 1][3], low = new float[NX + 1][NZ + 1][3];
        for (int i = 0; i <= NX; i++) for (int j = 0; j <= NZ; j++) {
            float u = i * 2f / NX - 1, v = j / (float) NZ;
            wingAt(top[i][j], u, v, true, span, chord, arc, rise, brake, flutter, t); wingAt(low[i][j], u, v, false, span, chord, arc, rise, brake, flutter, t);
        }
        for (int i = 0; i < NX; i++) {
            float u0 = i / (float) NX, u1 = (i + 1) / (float) NX;
            for (int j = 0; j < NZ; j++) {
                float v0 = j / (float) NZ, v1 = (j + 1) / (float) NZ;
                quad(po, b, top[i][j], top[i][j + 1], top[i + 1][j + 1], top[i + 1][j], TOP, u0, v0, u1, v1, light);
                quad(po, b, low[i + 1][j], low[i + 1][j + 1], low[i][j + 1], low[i][j], UNDER, u1, v0, u0, v1, light);
            }
            quad(po, b, top[i][0], top[i + 1][0], low[i + 1][0], low[i][0], MOUTH, 0, 0, 1, 1, light);               // the open noses of the cells
        }
        for (int i = 0; i <= NX; i += SUB) for (int j = 0; j < NZ; j++) quad(po, b, top[i][j], low[i][j], low[i][j + 1], top[i][j + 1], i == 0 || i == NX ? UNDER : MOUTH, 0, 0, 1, 1, light);    // the ribs
        // the lines: four rows from every second rib down to the two risers, and the brake lines from the tail to the hands
        float hand = brake == 2 ? -0.55f : brake == 1 ? 0.25f : 0.62f;
        for (int i = 0; i <= NX; i += SUB * 2) {
            float side = i * 2 < NX ? -1 : i * 2 > NX ? 1 : 0;
            for (int j = 0; j <= 3; j++) {
                float[] p = low[i][Math.min(NZ, j * 2)];
                if (side == 0) { line(po, b, p, -0.2f, 0, 0, light); line(po, b, p, 0.2f, 0, 0, light); } else line(po, b, p, side * 0.2f, 0, 0, light);
            }
        }
        if (!streamer) for (int k = -1; k <= 1; k += 2) { float[] p = low[NX / 2 + k * NX / 4][NZ]; line(po, b, p, k * 0.36f, hand, -0.18f, light); }
        for (int k = -1; k <= 1; k += 2) box(po, b, k * 0.2f - 0.02f, -0.34f, -0.012f, k * 0.2f + 0.02f, 0, 0.012f, RISER, light);                  // the risers to the shoulders
    }

    // ------------------------------------------------------------------ the round one
    private static final int GORES = 16, RINGS = 6;
    private static void dome(PoseStack.Pose po, VertexConsumer b, int light, float open, float t) {
        float e = ease(open), r = 3.05f * (0.18f + 0.82f * e), tall = 0.74f * (1.9f - 0.9f * e), rise = 3.7f, breathe = 1 + 0.025f * Mth.sin(t * 0.21f);
        float[][][] p = new float[GORES + 1][RINGS + 1][3];
        for (int i = 0; i <= GORES; i++) for (int j = 0; j <= RINGS; j++) {
            float phi = 0.13f + (1.47f - 0.13f) * j / RINGS, a = i * Mth.TWO_PI / GORES, rr = r * Mth.sin(phi) * breathe;
            if (j == RINGS) rr *= 0.97f;                                                         // the skirt turns in a little
            p[i][j][0] = rr * Mth.cos(a); p[i][j][2] = rr * Mth.sin(a); p[i][j][1] = rise + r * tall * (Mth.cos(phi) - Mth.cos(1.47f)) + (1 - e) * 0.3f * Mth.sin(t * 2 + i);
        }
        for (int i = 0; i < GORES; i++) for (int j = 0; j < RINGS; j++) {
            float v0 = j / (float) RINGS, v1 = (j + 1) / (float) RINGS;
            quad(po, b, p[i][j], p[i][j + 1], p[i + 1][j + 1], p[i + 1][j], i % 2 == 0 ? WHITE : ORANGE, 0.1f, v0, 0.9f, v1, light);
        }
        for (int i = 0; i < GORES; i++) line(po, b, p[i][RINGS], p[i][RINGS][0] < 0 ? -0.2f : 0.2f, 0, 0, light);
        for (int k = -1; k <= 1; k += 2) box(po, b, k * 0.2f - 0.02f, -0.34f, -0.012f, k * 0.2f + 0.02f, 0, 0.012f, RISER, light);
    }

    // ------------------------------------------------------------------ what is worn
    /** The container on the back with its harness; a pilot's seat pack is the same, lower. */
    private static void rig(PoseStack.Pose po, VertexConsumer b, int light, float back, boolean seat) {
        float z = 0.125f + back, y = seat ? 0.86f : 0.98f;
        box(po, b, -0.17f, y, z, 0.17f, y + 0.46f, z + 0.115f, FABRIC, light);
        box(po, b, -0.13f, y + 0.30f, z + 0.115f, 0.13f, y + 0.45f, z + 0.150f, FABRIC, light);                  // the reserve sits on top
        box(po, b, -0.15f, y + 0.02f, z + 0.115f, 0.15f, y + 0.27f, z + 0.135f, STRAP, light);                   // the flap of the main
        for (int k = -1; k <= 1; k += 2) {
            box(po, b, k * 0.13f - 0.025f, 1.02f, -0.135f - back, k * 0.13f + 0.025f, 1.50f, -0.123f - back, STRAP, light);     // over the shoulders and down the chest
            box(po, b, k * 0.13f - 0.025f, 1.49f, -0.135f - back, k * 0.13f + 0.025f, 1.515f, z, STRAP, light);
        }
        box(po, b, -0.13f, 1.22f, -0.140f - back, 0.13f, 1.26f, -0.126f - back, STRAP, light);                       // the chest strap
        box(po, b, 0.105f, 1.28f, -0.150f - back, 0.155f, 1.33f, -0.132f - back, HANDLE, light);                     // the handle that lets the main go
        box(po, b, -0.155f, 1.28f, -0.150f - back, -0.105f, 1.33f, -0.132f - back, STEEL, light);                    // and the one of the reserve
    }

    private static void tank(PoseStack.Pose po, VertexConsumer b, int light, float back) {
        float cz = 0.215f + back, r = 0.088f; int n = 10;
        for (int i = 0; i < n; i++) {
            float a0 = i * Mth.TWO_PI / n, a1 = (i + 1) * Mth.TWO_PI / n, x0 = r * Mth.cos(a0), z0 = cz + r * Mth.sin(a0), x1 = r * Mth.cos(a1), z1 = cz + r * Mth.sin(a1);
            float[] q0 = {x0, 1.50f, z0}, q1 = {x0, 0.96f, z0}, q2 = {x1, 0.96f, z1}, q3 = {x1, 1.50f, z1};
            quad(po, b, q0, q1, q2, q3, PAINT, i / (float) n, 0, (i + 1) / (float) n, 1, light);
            quad(po, b, new float[]{x0 * 0.35f, 1.565f, cz + (z0 - cz) * 0.35f}, q0, q3, new float[]{x1 * 0.35f, 1.565f, cz + (z1 - cz) * 0.35f}, PAINT, i / (float) n, 0, (i + 1) / (float) n, 0.2f, light);
            quad(po, b, q1, new float[]{0, 0.955f, cz}, new float[]{0, 0.955f, cz}, q2, STEEL, 0, 0, 1, 1, light);
        }
        box(po, b, -0.028f, 1.565f, cz - 0.028f, 0.028f, 1.63f, cz + 0.028f, STEEL, light);                       // the valve and the first stage
        box(po, b, -0.06f, 1.585f, cz - 0.045f, 0.06f, 1.625f, cz - 0.02f, STEEL, light);
        box(po, b, -0.15f, 1.18f, cz - r - 0.012f, 0.15f, 1.23f, cz - r + 0.01f, RUBBER, light);                    // the band that holds it and the plate on the back
        box(po, b, -0.15f, 1.00f, 0.125f + back, 0.15f, 1.46f, cz - r + 0.004f, RUBBER, light);
        for (int k = -1; k <= 1; k += 2) box(po, b, k * 0.13f - 0.022f, 1.02f, -0.135f - back, k * 0.13f + 0.022f, 1.50f, -0.123f - back, RUBBER, light);
        // the hose over the right shoulder to the mouth
        float[][] hose = {{0.05f, 1.60f, cz - 0.03f}, {0.16f, 1.58f, 0.10f}, {0.19f, 1.55f, -0.06f}, {0.12f, 1.52f, -0.20f}};
        for (int i = 0; i + 1 < hose.length; i++) rod(po, b, hose[i], hose[i + 1], 0.014f, RUBBER, light);
    }
    private static void mask(PoseStack.Pose po, VertexConsumer b, int light) {
        box(po, b, -0.215f, 1.715f, -0.300f, 0.215f, 1.905f, -0.252f, RUBBER, light);
        quad(po, b, new float[]{-0.19f, 1.885f, -0.302f}, new float[]{-0.19f, 1.735f, -0.302f}, new float[]{0.19f, 1.735f, -0.302f}, new float[]{0.19f, 1.885f, -0.302f}, GLASS, 0, 0, 1, 1, light);
        for (int k = -1; k <= 1; k += 2) box(po, b, k * 0.262f - 0.008f, 1.78f, -0.26f, k * 0.262f + 0.008f, 1.83f, 0.262f, RUBBER, light);          // the strap round the head
        box(po, b, -0.262f, 1.78f, 0.254f, 0.262f, 1.83f, 0.270f, RUBBER, light);
        box(po, b, -0.075f, 1.575f, -0.335f, 0.075f, 1.665f, -0.252f, STEEL, light);                             // the regulator in the mouth
        box(po, b, -0.035f, 1.595f, -0.355f, 0.035f, 1.645f, -0.335f, RUBBER, light);
    }
    private static void fin(PoseStack.Pose po, VertexConsumer b, int light, float x) {
        box(po, b, x - 0.075f, -0.01f, -0.20f, x + 0.075f, 0.11f, 0.13f, RUBBER, light);                           // the foot pocket
        float[] a = {x - 0.075f, 0.035f, -0.20f}, c = {x + 0.075f, 0.035f, -0.20f}, d = {x + 0.125f, 0.015f, -0.66f}, e = {x - 0.125f, 0.015f, -0.66f};
        quad(po, b, a, e, d, c, BLADE, 0, 0, 1, 1, light);
        quad(po, b, new float[]{c[0], 0.02f, c[2]}, new float[]{d[0], 0.0f, d[2]}, new float[]{e[0], 0.0f, e[2]}, new float[]{a[0], 0.02f, a[2]}, BLADE, 0, 0, 1, 1, light);
    }
    private static void lamp(PoseStack.Pose po, VertexConsumer b, int light, boolean helmet) {
        float z = helmet ? -0.345f : -0.252f, y = helmet ? 1.87f : 1.80f;
        if (!helmet) {
            for (int k = -1; k <= 1; k += 2) box(po, b, k * 0.262f - 0.008f, y + 0.02f, -0.26f, k * 0.262f + 0.008f, y + 0.06f, 0.262f, STRAP, light);
            box(po, b, -0.262f, y + 0.02f, 0.254f, 0.262f, y + 0.06f, 0.270f, STRAP, light); box(po, b, -0.262f, y + 0.02f, -0.270f, 0.262f, y + 0.06f, -0.254f, STRAP, light);
            box(po, b, -0.02f, y + 0.02f, -0.262f, 0.02f, 2.012f, -0.25f, STRAP, light); box(po, b, -0.02f, 2.0f, -0.262f, 0.02f, 2.014f, 0.262f, STRAP, light);       // and the one over the top
        }
        box(po, b, -0.058f, y, z - 0.07f, 0.058f, y + 0.085f, z, HOUSING, light);
        box(po, b, -0.03f, y + 0.085f, z - 0.05f, 0.03f, y + 0.10f, z - 0.01f, HOUSING, light);                      // the switch
    }
    private static void lens(PoseStack.Pose po, VertexConsumer b, int light, boolean helmet, boolean lit) {
        float z = (helmet ? -0.345f : -0.252f) - 0.0715f, y = helmet ? 1.87f : 1.80f;
        quad(po, b, new float[]{-0.045f, y + 0.074f, z}, new float[]{-0.045f, y + 0.011f, z}, new float[]{0.045f, y + 0.011f, z}, new float[]{0.045f, y + 0.074f, z}, lit ? LENS_ON : LENS, 0, 0, 1, 1, light);
    }

    // ------------------------------------------------------------------ flat pieces
    /** Four corners in turn; u and v say which part of the piece of picture lies on them, 0 to 1. */
    private static void quad(PoseStack.Pose po, VertexConsumer b, float[] p0, float[] p1, float[] p2, float[] p3, float[] t, float u0, float v0, float u1, float v1, int light) {
        float ax = p1[0] - p0[0], ay = p1[1] - p0[1], az = p1[2] - p0[2], bx = p3[0] - p0[0], by = p3[1] - p0[1], bz = p3[2] - p0[2];
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx, n = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        if (n < 1e-7f) { ax = p2[0] - p1[0]; ay = p2[1] - p1[1]; az = p2[2] - p1[2]; nx = ay * bz - az * by; ny = az * bx - ax * bz; nz = ax * by - ay * bx; n = Mth.sqrt(nx * nx + ny * ny + nz * nz); if (n < 1e-7f) { nx = 0; ny = 1; nz = 0; n = 1; } }
        nx /= n; ny /= n; nz /= n;
        float tu0 = t[0] + (t[2] - t[0]) * u0, tu1 = t[0] + (t[2] - t[0]) * u1, tv0 = t[1] + (t[3] - t[1]) * v0, tv1 = t[1] + (t[3] - t[1]) * v1;
        put(po, b, p0, tu0, tv0, nx, ny, nz, light); put(po, b, p1, tu0, tv1, nx, ny, nz, light); put(po, b, p2, tu1, tv1, nx, ny, nz, light); put(po, b, p3, tu1, tv0, nx, ny, nz, light);
    }
    private static void put(PoseStack.Pose po, VertexConsumer b, float[] p, float u, float v, float nx, float ny, float nz, int light) {
        b.addVertex(po, p[0], p[1], p[2]).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz);
    }
    private static void box(PoseStack.Pose po, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, float[] t, int light) {
        float[] a = {x0, y0, z0}, c = {x1, y0, z0}, d = {x1, y0, z1}, e = {x0, y0, z1}, f = {x0, y1, z0}, g = {x1, y1, z0}, h = {x1, y1, z1}, i = {x0, y1, z1};
        quad(po, b, f, i, h, g, t, 0, 0, 1, 1, light); quad(po, b, e, a, c, d, t, 0, 0, 1, 1, light);
        quad(po, b, i, e, d, h, t, 0, 0, 1, 1, light); quad(po, b, g, c, a, f, t, 0, 0, 1, 1, light);
        quad(po, b, h, d, c, g, t, 0, 0, 1, 1, light); quad(po, b, f, a, e, i, t, 0, 0, 1, 1, light);
    }
    /** A thin line from a place on the canopy to a place by the shoulders: two ribbons crossed, so that it is seen from every side. */
    private static void line(PoseStack.Pose po, VertexConsumer b, float[] from, float x, float y, float z, int light) { rod(po, b, from, new float[]{x, y, z}, 0.008f, LINE, light); }
    private static void rod(PoseStack.Pose po, VertexConsumer b, float[] p, float[] q, float w, float[] t, int light) {
        quad(po, b, new float[]{p[0] - w, p[1], p[2]}, new float[]{q[0] - w, q[1], q[2]}, new float[]{q[0] + w, q[1], q[2]}, new float[]{p[0] + w, p[1], p[2]}, t, 0, 0, 1, 1, light);
        quad(po, b, new float[]{p[0], p[1], p[2] - w}, new float[]{q[0], q[1], q[2] - w}, new float[]{q[0], q[1], q[2] + w}, new float[]{p[0], p[1], p[2] + w}, t, 0, 0, 1, 1, light);
        quad(po, b, new float[]{p[0], p[1] - w, p[2]}, new float[]{q[0], q[1] - w, q[2]}, new float[]{q[0], q[1] + w, q[2]}, new float[]{p[0], p[1] + w, p[2]}, t, 0, 0, 1, 1, light);
    }
}
