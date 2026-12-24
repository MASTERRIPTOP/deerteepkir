package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.suit.Gear;
import net.fabricmc.fabric.api.client.rendering.v1.ArmorRenderer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Map;

/** Hangs the pieces of a suit on the joints of the vanilla body, so that every pose works, those of other mods too. Knees, cloaks and what floats behind the back move on top of that. */
public class GearRenderer implements ArmorRenderer {
    private static final Map<String, ObjMesh> MESH = new HashMap<>();
    private final Gear gear;
    public GearRenderer(Gear g) { gear = g; }

    private static ObjMesh mesh(Gear g) { return mesh(g.id()); }
    private static ObjMesh mesh(String id) { return MESH.computeIfAbsent(id, n -> ObjMesh.load(MonolithF35B.id("meshes/" + n + ".obj"), MonolithF35B.id("meshes/" + n + "_parts.json"))); }
    private static Identifier tex(Gear g) { return MonolithF35B.id("textures/entity/" + g.id() + ".png"); }

    @Override
    public void render(PoseStack ps, SubmitNodeCollector out, ItemStack stack, HumanoidRenderState s, EquipmentSlot slot, int light, HumanoidModel<HumanoidRenderState> m) {
        ObjMesh o = mesh(gear);
        if (o.parts.isEmpty()) return;
        float a = s.isInvisible ? .055f + .025f * Mth.sin(s.ageInTicks * .35f) : 1;             // under the cloak only a shimmer is left
        Draw d = new Draw(o, ps, out, a < 1 ? RenderTypes.entityTranslucent(tex(gear)) : RenderTypes.entityCutoutNoCull(tex(gear)), light, a);
        Crew.Pose seat = ((Crew.Posed) s).monolith$pose();
        boolean own = seat != null && seat.headless();                                          // seen with his own eyes at the controls: nothing may hang in front of them
        if (slot == EquipmentSlot.HEAD) { if (own) return; bone(ps, m.head, 0, 1.5f); d.part("head"); ps.popPose(); return; }
        if (slot != EquipmentSlot.CHEST) { Gear over = Gear.of(s.chestEquipment); if (over != null && !over.vest()) return; }       // a full suit has legs and boots of its own
        boolean knees = slot != EquipmentSlot.FEET || Gear.of(s.legsEquipment) != null;             // bare legs are the game's own and do not bend
        float t = s.ageInTicks, pace = Math.min(1, s.walkAnimationSpeed);
        if (!own) {
            bone(ps, m.body, 0, 1.5f); d.part("torso");
            if (o.get("cape") != null && !s.isPassenger) {
                float back = .05f + .55f * pace + (s.isCrouching ? .35f : 0) + .025f * Mth.sin(t * .09f) + .05f * pace * Mth.sin(t * .55f);
                ps.pushPose(); at(ps, o.get("cape"), new Quaternionf().rotationX(-back).rotateZ(.02f * Mth.sin(t * .07f))); d.part("cape"); ps.popPose();
            }
            ObjMesh.Part halo = o.get("halo") != null ? o.get("halo") : o.get("haloGlow");
            if (halo != null && !s.isPassenger) { ps.pushPose(); ps.translate(0, .012f * Mth.sin(t * .08f), 0); at(ps, halo, new Quaternionf().rotationZ(t * .025f)); d.part("halo"); ps.popPose(); }
            ps.popPose();
        }
        bone(ps, m.rightArm, .3125f, 1.375f); d.part("armR"); ps.popPose();
        bone(ps, m.leftArm, -.3125f, 1.375f); d.part("armL"); ps.popPose();
        for (int i = 0; i < 2; i++) {
            ModelPart leg = i == 0 ? m.rightLeg : m.leftLeg; String n = i == 0 ? "R" : "L";
            bone(ps, leg, i == 0 ? .119f : -.119f, .75f); d.part("thigh" + n);
            float bend = !knees ? 0 : s.isPassenger ? 1.05f : .10f * pace + .95f * Math.max(0, leg.xRot) + (s.isCrouching ? .25f : 0);
            ObjMesh.Part shin = o.get("shin" + n); if (shin != null) at(ps, shin, new Quaternionf().rotationX(-Math.min(1.3f, bend)));
            d.part("shin" + n); ps.popPose();
        }
    }

    /** From the joint of a vanilla part (y down) into the space of the mesh (metres, y up, feet at zero). The caller pops. */
    private static void bone(PoseStack ps, ModelPart p, float x, float y) {
        ps.pushPose(); boolean v = p.visible; p.visible = true; p.translateAndRotate(ps); p.visible = v;
        ps.mulPose(new Quaternionf().rotationZ(Mth.PI)); ps.translate(-x, -y, 0);
    }
    private static void at(PoseStack ps, ObjMesh.Part p, Quaternionf q) { ps.translate(p.pivot.x, p.pivot.y, p.pivot.z); ps.mulPose(q); ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z); }

    private record Draw(ObjMesh o, PoseStack ps, SubmitNodeCollector out, RenderType rt, int light, float a) {
        void part(String n) {
            ObjMesh.Part p = o.get(n), g = o.get(n + "Glow");
            if (p != null) out.submitCustomGeometry(ps, rt, (po, b) -> p.emit(po, b, light, 1, 1, 1, a));
            if (g != null) out.submitCustomGeometry(ps, rt, (po, b) -> g.emit(po, b, LightTexture.FULL_BRIGHT, 1, 1, 1, a));
        }
    }

    /** A pack: the straps lie on the wearer, the bag itself moves back by the thickness of what he wears. */
    static void pack(String nation, PoseStack ps, SubmitNodeCollector out, int light, ModelPart body, float back) {
        String id = "suit_p_" + nation; ObjMesh o = mesh(id); Draw d = new Draw(o, ps, out, RenderTypes.entityCutoutNoCull(MonolithF35B.id("textures/entity/" + id + ".png")), light, 1);
        bone(ps, body, 0, 1.5f); d.part("cape"); ps.translate(0, 0, back); d.part("torso"); ps.popPose();
    }

    /** The bare hand of the first person view, dressed. */
    public static void hand(Gear g, PoseStack ps, SubmitNodeCollector out, int light, ModelPart arm, boolean right) {
        arm.resetPose(); arm.zRot = right ? .1f : -.1f;
        bone(ps, arm, right ? .3125f : -.3125f, 1.375f);
        new Draw(mesh(g), ps, out, RenderTypes.entityCutoutNoCull(tex(g)), light, 1).part(right ? "armR" : "armL");
        ps.popPose();
    }
}
