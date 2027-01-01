package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.life.Body;
import com.monolith.f35b.life.Life;
import com.monolith.f35b.suit.Gear;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** What a blow has left on a man, for everybody to see and over whatever he wears: blood on the part of him that it struck, and the bandage once somebody has put one there. */
public final class Wounds {
    private Wounds() { }
    private static final RenderStateDataKey<Integer> KEY = RenderStateDataKey.create(() -> "monolith_f35b:wounds");
    private static final Identifier BLOOD = MonolithF35B.id("textures/entity/wound_blood.png"), BAND = MonolithF35B.id("textures/entity/wound_band.png");

    public static void extract(Entity who, HumanoidRenderState s) { Integer l = who instanceof com.monolith.f35b.entity.SoldierEntity q ? (Integer) q.wounds() : Life.looks.get(who.getId()); s.setData(KEY, l == null ? 0 : l); }

    static void draw(HumanoidRenderState s, HumanoidModel<?> m, PoseStack ps, SubmitNodeCollector out, int light) {
        Integer look = s.getData(KEY); if (look == null || look == 0 || s.isInvisible) return; Crew.Pose seat = ((Crew.Posed) s).monolith$pose(); boolean eyes = GearRenderer.ownEyes(m, seat); if (seat != null && seat.headless()) return;
        GearRenderer.Deep d = GearRenderer.deep(s.chestEquipment); Gear g = Gear.of(s.chestEquipment); boolean bare = s.chestEquipment.isEmpty() || s.chestEquipment.getItem() instanceof com.monolith.f35b.suit.ExoItem;
        float arm = (g != null ? g.vest() ? .35f : 1.1f : bare ? .25f : 1.05f) / 16, leg = (g != null && !g.vest() ? .8f : s.legsEquipment.isEmpty() ? .25f : .6f) / 16;
        for (int z = 0; z < Body.ZONES; z++) {
            int b = look >> z * 4 & 3, how = look >> z * 4 + 2 & 3; if (b == 0 && how == 0) continue; boolean wrapped = how == 2, head = z == Body.HEAD, chest = z == Body.CHEST; if (head && (eyes || !s.headEquipment.isEmpty())) continue;
            ModelPart p = switch (z) { case Body.HEAD -> m.head; case Body.CHEST -> m.body; case Body.ARM_L -> m.leftArm; case Body.ARM_R -> m.rightArm; case Body.LEG_L -> m.leftLeg; default -> m.rightLeg; };
            boolean left = z == Body.ARM_L || z == Body.LEG_L, a = z == Body.ARM_L || z == Body.ARM_R, l = Body.leg(z); float side = left ? -1 : 1, mid = a ? .375f * side : l ? .119f * side : 0;
            // half of the width, before and behind the middle, and from where to where the bandage goes
            float w = head ? .285f : a ? .125f + arm : l ? .125f + leg : Math.min(.30f, .25f + Math.max(0, d.front() - 2) / 16 * .35f + .02f), front = head ? .285f : a ? .125f + arm : l ? .125f + leg : d.front() / 16 + .022f, rear = head ? .285f : a || l ? front : d.rear() / 16 + .022f;
            float y0 = head ? 1.77f : a ? 1.15f : l ? .44f : .96f, y1 = head ? 1.91f : a ? 1.35f : l ? .65f : 1.20f; if (z != Body.CHEST) { w += .012f; front += .012f; rear += .012f; }
            GearRenderer.bone(ps, p, a ? .3125f * side : l ? .119f * side : 0, a ? 1.375f : l ? .75f : 1.5f); float W = w, F = front, R = rear;
            if (wrapped) out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(BAND), (po, v) -> band(po, v, mid - W, mid + W, y0, y1, -F, R, b > 0, light));
            else { float k = b >= 3 ? 1.25f : b == 2 ? 1.05f : .8f, h = (head ? .17f : a || l ? .16f : .21f) * k, yc = head ? 1.78f : a ? 1.22f : l ? .50f : 1.16f; float e = .006f;
                out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(BLOOD), (po, v) -> {
                    float x = mid + (head ? .06f : chest ? -.03f : 0), c = Math.min(h, W * .98f); quad(po, v, x - c, x + c, yc - h * 1.25f, yc + h * .8f, -F - e, true, light);
                    if (a) flank(po, v, mid + side * (W + e), -c, c, yc - h * 1.25f, yc + h * .8f, side, light); else if (chest && b > 1) quad(po, v, x - c * .7f, x + c * .7f, yc - h * .9f, yc + h * .6f, R + e, false, light);
                }); }
            ps.popPose();
        }
    }
    private static void at(PoseStack.Pose po, VertexConsumer v, float x, float y, float z, float u, float w, float nx, float nz, int light) { v.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, 0, nz); }
    /** A picture on his front or on his back. */
    private static void quad(PoseStack.Pose po, VertexConsumer v, float x0, float x1, float y0, float y1, float z, boolean front, int light) { float n = front ? -1 : 1; at(po, v, x0, y0, z, 0, 1, 0, n, light); at(po, v, x1, y0, z, 1, 1, 0, n, light); at(po, v, x1, y1, z, 1, 0, 0, n, light); at(po, v, x0, y1, z, 0, 0, 0, n, light); }
    private static void flank(PoseStack.Pose po, VertexConsumer v, float x, float z0, float z1, float y0, float y1, float side, int light) { at(po, v, x, y0, z0, 0, 1, side, 0, light); at(po, v, x, y0, z1, 1, 1, side, 0, light); at(po, v, x, y1, z1, 1, 0, side, 0, light); at(po, v, x, y1, z0, 0, 0, side, 0, light); }
    /** The turns of a bandage, and blood that has come through in front where it still runs. */
    private static void band(PoseStack.Pose po, VertexConsumer v, float x0, float x1, float y0, float y1, float z0, float z1, boolean red, int light) {
        float[][] c = {{x0, z0, x1, z0, 0, -1}, {x1, z1, x0, z1, 0, 1}, {x0, z1, x0, z0, -1, 0}, {x1, z0, x1, z1, 1, 0}}; for (int i = 0; i < 4; i++) { float[] q = c[i]; float u = red && i != 1 ? .5f : 0; at(po, v, q[0], y0, q[1], u, 1, q[4], q[5], light); at(po, v, q[2], y0, q[3], u + .5f, 1, q[4], q[5], light); at(po, v, q[2], y1, q[3], u + .5f, 0, q[4], q[5], light); at(po, v, q[0], y1, q[1], u, 0, q[4], q[5], light); }
        for (float y : new float[]{y0, y1}) { at(po, v, x0, y, z0, 0, 0, 0, -1, light); at(po, v, x1, y, z0, .5f, 0, 0, -1, light); at(po, v, x1, y, z1, .5f, 1, 0, -1, light); at(po, v, x0, y, z1, 0, 1, 0, -1, light); }
    }
}
