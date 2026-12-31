package com.monolith.f35b.client.act;

import com.monolith.f35b.act.Acts;
import com.monolith.f35b.act.Captive;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * How a body stands when its owner drills, signals or is held. The game has posed it already; this has the last word and leans every limb towards
 * where it should be, so that a pose comes and goes instead of snapping. A man in this game has no elbows and no knees: what cannot be bent is pointed.
 * Angles as the game has them: an arm at -1.57 points forward, at -3.1 straight up, a positive angle goes back; sideways, plus is outward for the right arm and inward for the left.
 */
public final class Poses {
    private static final float UP = -3.0f, FWD = -1.5708f, PI = (float) Math.PI;
    /** Models whose whole body was moved in the last picture: put back before anything else. */
    private static final Set<HumanoidModel<?>> MOVED = Collections.newSetFromMap(new WeakHashMap<>());

    private static float c01(float v) { return v < 0 ? 0 : v > 1 ? 1 : v; }
    private static void to(ModelPart p, float k, float x, float y, float z) { p.xRot = Mth.lerp(k, p.xRot, x); p.yRot = Mth.lerp(k, p.yRot, y); p.zRot = Mth.lerp(k, p.zRot, z); }
    /** The whole body: down by so much, and laid over. */
    private static void whole(HumanoidModel<?> m, float k, float down, float back, float tilt) { ModelPart r = m.root(); r.y += down * k; r.z += back * k; r.xRot += tilt * k; MOVED.add(m); }
    private static void attention(HumanoidModel<?> m, float k) {
        to(m.rightArm, k, 0, 0, 0.02f); to(m.leftArm, k, 0, 0, -0.02f); to(m.rightLeg, k, 0, 0, 0); to(m.leftLeg, k, 0, 0, 0); m.body.xRot = Mth.lerp(k, m.body.xRot, -0.03f); m.head.xRot = Mth.lerp(k, m.head.xRot, -0.04f);
    }

    public static void apply(HumanoidModel<?> m, HumanoidRenderState s) {
        if (MOVED.remove(m)) m.root().resetPose();
        ActClient.Mien q = ((ActClient.Has) s).monolith$mien();
        if (q == null || Lie.of(s) != null) return;                                                             // whoever lies has been laid there already
        ModelPart head = m.head, body = m.body, ra = m.rightArm, la = m.leftArm, rl = m.rightLeg, ll = m.leftLeg;
        float age = q.age, t = age / 20f;
        if ((q.bits & Captive.STUN) != 0) {                                                                     // every muscle at once
            float j = Mth.sin(age * 2.9f) * 0.07f;
            to(ra, 1, 0.1f + j, 0, 0.42f + j); to(la, 1, 0.1f - j, 0, -0.42f + j); to(rl, 1, 0, 0, 0.05f); to(ll, 1, 0, 0, -0.05f); head.xRot = -0.3f + j; body.yRot = j * 0.6f;
            return;
        }
        if ((q.bits & Captive.BOUND) != 0) {                                                                    // wrists together behind his back
            to(ra, 1, 0.58f, 0, -0.3f); to(la, 1, 0.58f, 0, 0.3f); head.xRot += (q.bits & Captive.HOOD) != 0 ? 0.3f : 0.14f;
            if ((q.bits & Captive.LED) != 0) {                                                                  // led by the shoulder he rides a hand: the game seats him, this stands him up and gives him his steps
                float w = q.walk * 0.6662f, p = Math.min(1, q.pace);
                to(rl, 1, Mth.cos(w) * 1.0f * p, 0, 0); to(ll, 1, Mth.cos(w + PI) * 1.0f * p, 0, 0); body.xRot = 0.08f;
            }
            return;
        }
        if (q.air > 0 && (q.bits >> com.monolith.f35b.act.Stance.SHIFT & 3) != com.monolith.f35b.act.Stance.DEAD) {                    // the left hand brings the radio to the mouth, and the chin goes down to it
            float up = q.air * q.air * (3 - 2 * q.air); to(la, up, -1.72f + 0.55f * head.xRot, 0.535f + 0.6f * Mth.clamp(head.yRot, -0.7f, 0.7f), 0); head.xRot += 0.12f * up; head.zRot = Mth.lerp(up, head.zRot, -0.08f);
        }
        Acts.Act a = Acts.of(q.act);
        int stance = (q.bits >> com.monolith.f35b.act.Stance.SHIFT) & 3;
        if (stance == com.monolith.f35b.act.Stance.SIT) {                                                      // on the ground, legs before him; what he holds he goes on holding
            float ks = a != null ? 1 : c01(age / 6f);
            whole(m, ks, 10, 0, 0); to(rl, ks, -1.5f, 0.25f, 0); to(ll, ks, -1.5f, -0.25f, 0); if (q.bare) { to(ra, ks, -0.75f, 0, 0); to(la, ks, -0.75f, 0, 0); }
        } else if (stance == com.monolith.f35b.act.Stance.DEAD) {                                              // the game has laid him on his face already: this spreads him out as he fell
            float ks = c01(age / 6f);
            ModelPart r = m.root(); r.yRot += PI * ks; MOVED.add(m);                                           // over onto his back, face to the sky, arms and legs where they fell
            to(ra, ks, -0.35f, 0, 1.15f); to(la, ks, -2.2f, 0, -0.7f); to(rl, ks, 0.06f, 0, 0.2f); to(ll, ks, -0.3f, 0, -0.26f); head.xRot = Mth.lerp(ks, head.xRot, 0.12f); head.yRot = Mth.lerp(ks, head.yRot, 0.75f);
            return;
        }
        if (a == null) {
            if (q.hands != null && q.handsK > 0.01f) { if (q.hands.knee > 0.01 && stance == com.monolith.f35b.act.Stance.NONE && s.walkAnimationSpeed < 0.1f) { float kn = (float) q.hands.knee * q.handsK; whole(m, kn, 6, 0, 0); to(rl, kn, -1.2f, 0, 0); to(ll, kn, 0.9f, 0, 0); } HandsClient.pose(m, q); }
            return;
        }
        float k = c01(age / 5f); if (a.kind() == Acts.ONCE) k *= c01((a.ticks() - age) / 5f);
        float pos = s.walkAnimationPos * 0.6662f, sp = Math.min(1, s.walkAnimationSpeed);
        switch (a.id()) {
            case "smirno", "napravo", "nalevo", "krugom", "stoy" -> attention(m, k);
            case "ravnyais" -> { attention(m, k); head.yRot = Mth.lerp(k, head.yRot, 0.95f); }
            case "volno" -> { to(ra, k, 0.5f, 0, -0.28f); to(la, k, 0.5f, 0, 0.28f); to(rl, k, 0, 0, 0.08f); to(ll, k, 0, 0, -0.08f); }
            case "marsh" -> {                                                                                   // a parade step: straight legs thrown high, straight arms to the shoulder
                attention(m, k * (1 - sp));
                to(rl, k * sp, Mth.cos(pos) * 1.3f, 0, 0); to(ll, k * sp, Mth.cos(pos + PI) * 1.3f, 0, 0);
                to(ra, k * sp, -0.55f + Mth.cos(pos + PI) * 0.95f, -0.25f, 0); to(la, k * sp, -0.55f + Mth.cos(pos) * 0.95f, 0.25f, 0);
            }
            case "begom" -> { to(ra, k, -0.95f + Mth.cos(pos + PI) * 0.55f * sp, -0.3f, 0); to(la, k, -0.95f + Mth.cos(pos) * 0.55f * sp, 0.3f, 0); body.xRot = Mth.lerp(k, body.xRot, 0.12f * sp); }
            case "chest" -> { attention(m, k); to(ra, k, -2.45f, -0.5f, -0.3f); }
            case "reload" -> { to(ra, k, -1.15f + Mth.sin(t * 4.5f) * 0.1f, -0.35f, 0); to(la, k, -1.0f + Mth.sin(t * 9f) * 0.25f, 0.55f, 0); head.xRot = Mth.lerp(k, head.xRot, 0.3f); }
            case "ready" -> { to(ra, k, -1.45f, -0.3f, 0); to(la, k, -1.4f, 0.65f, 0); to(rl, k, 0.25f, 0, 0); to(ll, k, -0.3f, 0, 0); body.xRot = Mth.lerp(k, body.xRot, 0.14f); }
            case "grenade" -> {
                float x = t < 0.5f ? Mth.lerp(t / 0.5f, 0, 0.95f) : t < 0.75f ? Mth.lerp((t - 0.5f) / 0.25f, 0.95f, -2.7f) : Mth.lerp(c01((t - 0.75f) / 0.9f), -2.7f, -0.2f);
                to(ra, k, x, 0, 0.3f); to(la, k, t < 0.6f ? -1.1f : -0.3f, 0.2f, 0); body.yRot = Mth.lerp(k, body.yRot, t < 0.5f ? 0.3f : -0.2f); to(rl, k, 0.3f, 0, 0); to(ll, k, -0.3f, 0, 0);
            }
            case "cover" -> { whole(m, k, 7, 0, 0); to(rl, k, -1.1f, 0.1f, 0); to(ll, k, -1.1f, -0.1f, 0); body.xRot = Mth.lerp(k, body.xRot, 0.5f); head.xRot = Mth.lerp(k, head.xRot, 0.4f); to(ra, k, -2.7f, 0, -0.45f); to(la, k, -2.7f, 0, 0.45f); }
            case "wounded" -> { body.xRot = Mth.lerp(k, body.xRot, 0.4f); body.zRot = Mth.sin(t * 1.5f) * 0.04f * k; head.xRot = Mth.lerp(k, head.xRot, 0.45f); to(ra, k, -0.7f, -0.85f, 0); to(la, k, -0.5f, 0.6f, 0); to(rl, k, 0.12f, 0, 0); }
            case "death" -> { whole(m, k, 22, 8, -PI / 2); to(ra, k, 0, 0, 1.2f); to(la, k, 0, 0, -1.2f); to(rl, k, 0, 0, 0.15f); to(ll, k, 0, 0, -0.15f); head.yRot = Mth.lerp(k, head.yRot, 0.5f); head.xRot = Mth.lerp(k, head.xRot, 0); }
            case "inspect" -> { to(ra, k, -1.35f, -0.5f + Mth.sin(t * 3f) * 0.3f, 0); to(la, k, -1.0f, 0.5f, 0); head.xRot = Mth.lerp(k, head.xRot, 0.38f); head.yRot = Mth.lerp(k, head.yRot, Mth.sin(t * 2f) * 0.15f); }
            case "camo" -> { whole(m, k, 9, 0, 0); to(rl, k, -1.45f, 0.12f, 0); to(ll, k, -1.45f, -0.12f, 0); body.xRot = Mth.lerp(k, body.xRot, 0.9f); head.xRot = Mth.lerp(k, head.xRot, -0.5f); to(ra, k, -0.9f, 0, 0); to(la, k, -0.9f, 0, 0); }
            case "order" -> { to(ra, k, FWD + (t < 1 ? Mth.sin(t * 12f) * 0.07f : 0), 0, 0); to(la, k, 0, 0, -0.3f); }
            case "halt" -> to(ra, k, UP, 0, 0.12f);
            case "forward" -> to(ra, k, -2.1f + Mth.sin(t * 7f) * 0.8f, 0, 0.05f);
            case "silence" -> { to(ra, k, -2.3f, -0.75f, -0.2f); head.xRot = Mth.lerp(k, head.xRot, 0.05f); }
            case "ok" -> to(ra, k, -1.75f, -0.2f, 0.25f);
            case "yes" -> head.xRot += Mth.sin(t * 9f) * 0.3f * k;
            case "no" -> head.yRot += Mth.sin(t * 9f) * 0.45f * k;
            case "handshake" -> to(ra, k, -1.2f + Mth.sin(t * 10f) * 0.12f, -0.15f, 0);
            case "surrender" -> { to(ra, k, -2.75f, 0, 0.5f); to(la, k, -2.75f, 0, -0.5f); }
            case "film" -> { to(ra, k, -1.42f, -0.42f, 0.04f); to(la, k, -1.32f, 0.48f, -0.04f); head.xRot = Mth.lerp(k * 0.5f, head.xRot, 0.06f); }      // both hands before the face, the pocket computer between them
            case "sit" -> { whole(m, k, 10, 0, 0); to(rl, k, -1.5f, 0.25f, 0); to(ll, k, -1.5f, -0.25f, 0); to(ra, k, -0.75f, 0, 0); to(la, k, -0.75f, 0, 0); }
            case "lie" -> { whole(m, k, 22, -8, PI / 2); to(ra, k, -2.9f, 0, 0.3f); to(la, k, -2.9f, 0, -0.3f); to(rl, k, 0, 0, 0.1f); to(ll, k, 0, 0, -0.1f); head.xRot = Mth.lerp(k, head.xRot, -0.9f); }
            case "kneel" -> { whole(m, k, 6, 0, 0); to(rl, k, -1.2f, 0, 0); to(ll, k, 0.9f, 0, 0); body.xRot = Mth.lerp(k, body.xRot, 0.08f); }
            case "pushup" -> { whole(m, k, 22 - (5 + 4 * Mth.sin(t * 3f)), -8, PI / 2); to(ra, k, FWD, 0, 0.15f); to(la, k, FWD, 0, -0.15f); to(rl, k, 0, 0, 0); to(ll, k, 0, 0, 0); head.xRot = Mth.lerp(k, head.xRot, -0.6f); }
            case "squat" -> { float d = (0.5f - 0.5f * Mth.cos(t * 3f)) * k; whole(m, 1, 7 * d, 0, 0); to(rl, 1, Mth.lerp(d, rl.xRot, -1.1f), 0, 0); to(ll, 1, Mth.lerp(d, ll.xRot, -1.1f), 0, 0); to(ra, k, -1.4f * d, 0, 0); to(la, k, -1.4f * d, 0, 0); body.xRot = Mth.lerp(k, body.xRot, 0.25f * d); }
            case "wave" -> to(ra, k, -2.8f, 0, 0.35f + Mth.sin(t * 9f) * 0.3f);
            case "climb" -> { float u = c01(t / 0.5f), x = Mth.lerp(u, -3.0f, -0.5f); to(ra, k, x, 0, 0.15f); to(la, k, x, 0, -0.15f); to(rl, k, Mth.sin(t * 11f) * 0.55f - 0.3f, 0, 0); to(ll, k, -Mth.sin(t * 11f) * 0.55f - 0.3f, 0, 0); head.xRot = Mth.lerp(k, head.xRot, -0.35f * (1 - u)); }      // both hands on the edge, then pushing it down, the feet looking for a hold
            case "clap" -> { float c = 0.2f * (0.5f + 0.5f * Mth.sin(t * 14f)); to(ra, k, -1.2f, -0.55f - c, 0); to(la, k, -1.2f, 0.55f + c, 0); }
            default -> { }
        }
    }
    private Poses() { }
}
