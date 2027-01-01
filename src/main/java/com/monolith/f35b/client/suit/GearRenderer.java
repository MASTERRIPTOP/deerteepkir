package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.suit.Gear;
import com.monolith.f35b.suit.Look;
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
    /** The height of the elbow in a suit: the shoulder is at 1.375. */
    static final float ELBOW = 1.125f;
    private final Gear gear;
    public GearRenderer(Gear g) { gear = g; }

    private static ObjMesh mesh(Gear g) { return mesh(g.id()); }
    static ObjMesh mesh(String id) { return MESH.computeIfAbsent(id, n -> ObjMesh.load(MonolithF35B.id("meshes/" + n + ".obj"), MonolithF35B.id("meshes/" + n + "_parts.json"))); }
    /** The sheet of a piece in the chosen camouflage, if it is made in one. */
    private static final Map<String, Identifier> TEX = new HashMap<>();
    static Identifier tex(String id, Look l) {
        return TEX.computeIfAbsent(l == null || l.camo().isEmpty() ? id : id + "-" + l.camo(), n -> { Identifier t = MonolithF35B.id("textures/entity/" + n + ".png"); return net.minecraft.client.Minecraft.getInstance().getResourceManager().getResource(t).isPresent() ? t : MonolithF35B.id("textures/entity/" + id + ".png"); });
    }
    private static Worn worn(HumanoidRenderState s) { return ((Worn.Has) s).monolith$worn(); }

    @Override
    public void render(PoseStack ps, SubmitNodeCollector out, ItemStack stack, HumanoidRenderState s, EquipmentSlot slot, int light, HumanoidModel<HumanoidRenderState> m) {
        on(m); ObjMesh o = mesh(gear);
        if (o.parts.isEmpty()) return;
        float a = s.isInvisible ? .055f + .025f * Mth.sin(s.ageInTicks * .35f) : 1;             // under the cloak only a shimmer is left
        Identifier tx = tex(gear.id(), worn(s) == null ? null : worn(s).look());
        Draw d = new Draw(o, ps, out, a < 1 ? RenderTypes.entityTranslucent(tx) : com.monolith.f35b.client.light.Gloss.gear(tx), a < 1 ? RenderTypes.entityTranslucent(tx) : RenderTypes.eyes(tx), light, a);
        Crew.Pose seat = ((Crew.Posed) s).monolith$pose();
        boolean own = seat != null && seat.headless();                                          // seen with his own eyes at the controls: nothing may hang in front of them
        if (slot == EquipmentSlot.HEAD) { if (own) return; bone(ps, m.head, 0, 1.5f); d.part("head"); ps.popPose(); return; }
        if (slot != EquipmentSlot.CHEST) { Gear over = Gear.of(s.chestEquipment); if (over != null && !over.vest()) return; }       // a full suit has legs and boots of its own
        boolean knees = slot != EquipmentSlot.FEET || Gear.of(s.legsEquipment) != null;             // bare legs are the game's own and do not bend
        Gear under = Gear.of(s.legsEquipment);
        Marks.Set mk = a < 1 || slot == EquipmentSlot.FEET || slot == EquipmentSlot.LEGS && Gear.of(s.chestEquipment) != null ? null : Marks.of(worn(s), gear.nation);
        Marks.Size z = Marks.size(gear.id(), o); if (mk != null && slot == EquipmentSlot.CHEST && gear.vest() && under != null) z = z.with(Marks.size(under.id(), mesh(under)));
        float t = s.ageInTicks, pace = Math.min(1, s.walkAnimationSpeed);
        if (!own) {
            bone(ps, m.body, 0, 1.5f); d.part("torso");
            if (o.get("cape") != null && !s.isPassenger) {
                float back = .05f + .55f * pace + (s.isCrouching ? .35f : 0) + .025f * Mth.sin(t * .09f) + .05f * pace * Mth.sin(t * .55f);
                ps.pushPose(); at(ps, o.get("cape"), new Quaternionf().rotationX(-back).rotateZ(.02f * Mth.sin(t * .07f))); d.part("cape"); ps.popPose();
            }
            ObjMesh.Part halo = o.get("halo") != null ? o.get("halo") : o.get("haloGlow");
            if (halo != null && !s.isPassenger) { ps.pushPose(); ps.translate(0, .012f * Mth.sin(t * .08f), 0); at(ps, halo, new Quaternionf().rotationZ(t * .025f)); d.part("halo"); ps.popPose(); }
            if (mk != null) Marks.torso(ps, out, light, mk, z, gear.nation != null && (worn(s) == null || worn(s).pack() == null));
            ps.popPose();
        }
        if (!ownEyes(m, seat)) {                                                                // his own sleeves are drawn by the hands of the first person
            bone(ps, m.rightArm, .3125f, 1.375f); d.part("armR", -joint(m.rightArm)); if (mk != null) Marks.arm(ps, out, light, mk, z, true); ps.popPose();
            bone(ps, m.leftArm, -.3125f, 1.375f); d.part("armL", -joint(m.leftArm)); if (mk != null) Marks.arm(ps, out, light, mk, z, false); ps.popPose();
        }
        for (int i = 0; i < 2; i++) {
            ModelPart leg = i == 0 ? m.rightLeg : m.leftLeg; String n = i == 0 ? "R" : "L";
            bone(ps, leg, i == 0 ? .119f : -.119f, .75f); d.part("thigh" + n);
            ObjMesh.Part shin = o.get("shin" + n); if (shin != null) at(ps, shin, new Quaternionf().rotationX(-knee(leg, s, pace, knees)));
            d.part("shin" + n); ps.popPose();
        }
    }

    /** The elbow of the game's own arm or the knee of its leg, when another mod of ours has given it one: how far the lower half is turned, 0 when it is straight or has no joint. Elbows fold with minus, knees with plus. */
    static float joint(ModelPart limb) { return limb.hasChild("physics_low") ? limb.getChild("physics_low").xRot : 0; }
    /** The knee of what is worn: exactly where the body bends if it does, else guessed from the stride. */
    static float knee(ModelPart leg, HumanoidRenderState s, float pace, boolean knees) {
        float j = joint(leg); if (j != 0) return Math.max(-.2f, Math.min(2.4f, j));
        return !knees ? 0 : Math.min(1.3f, s.isPassenger ? 1.05f : .10f * pace + .95f * Math.max(0, leg.xRot) + (s.isCrouching ? .25f : 0));
    }
    /** Looking down at oneself: the head of the model is put away so it does not stand in the eyes, and the arms belong to the first person. */
    static boolean ownEyes(HumanoidModel<?> m, Crew.Pose seat) { return seat == null && !m.head.visible; }

    /** The whole body that is being dressed: a man who sits on the ground is moved by it. None for the arm of the first person. */
    private static ModelPart root;
    static void on(HumanoidModel<?> m) { root = m == null ? null : m.root(); }
    /** From the joint of a vanilla part (y down) into the space of the mesh (metres, y up, feet at zero). The caller pops. */
    static void bone(PoseStack ps, ModelPart p, float x, float y) {
        ps.pushPose(); if (root != null) root.translateAndRotate(ps); boolean v = p.visible; p.visible = true; p.translateAndRotate(ps); p.visible = v;
        ps.mulPose(new Quaternionf().rotationZ(Mth.PI)); ps.translate(-x, -y, 0);
    }
    static void at(PoseStack ps, ObjMesh.Part p, Quaternionf q) { ps.translate(p.pivot.x, p.pivot.y, p.pivot.z); ps.mulPose(q); ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z); }

    private record Draw(ObjMesh o, PoseStack ps, SubmitNodeCollector out, RenderType rt, RenderType lamp, int light, float a) {
        void part(String n) { part(n, 0); }
        /** {@code fold}: how far a sleeve is bent at the elbow, a quarter of a block under the shoulder. */
        void part(String n, float fold) {
            ObjMesh.Part p = o.get(n), g = o.get(n + "Glow");
            if (p != null) out.submitCustomGeometry(ps, rt, (po, b) -> p.emitBent(po, b, light, 1, 1, 1, a, ELBOW, fold));
            if (g != null) out.submitCustomGeometry(ps, lamp, (po, b) -> g.emitBent(po, b, LightTexture.FULL_BRIGHT, 1, 1, 1, a, ELBOW, fold));
        }
    }

    /** How far a suit stands out in front, where the straps of a pack run, and behind, where the bag rests; in model pixels from the middle. */
    record Deep(float front, float rear) { static final Deep SKIN = new Deep(2, 2); }
    private static final Map<String, Deep> DEEP = new HashMap<>();
    static Deep deep(String id) {
        ObjMesh o = mesh(id); if (o.parts.isEmpty()) return Deep.SKIN;
        return DEEP.computeIfAbsent(id, k -> { ObjMesh.Part t = o.get("torso"); return new Deep(-Marks.far(t, 2, -1, -2, -3.4f, 3.4f, 17.5f, 23), Marks.back(t)); });
    }
    /** What of his clothes the pack has to go over. */
    static Deep deep(ItemStack chest) {
        Gear g = Gear.of(chest); Deep d = g != null ? deep(g.id()) : chest.isEmpty() || chest.getItem() instanceof com.monolith.f35b.suit.ExoItem ? Deep.SKIN : new Deep(3.1f, 3.1f);
        com.monolith.f35b.suit.Exo.Frame f = com.monolith.f35b.suit.Exo.of(chest).body(); if (f == null) return d;
        Deep x = deep("suit_x_" + f.key); return new Deep(Math.max(d.front, x.front), d.rear + .6f);                      // the back of the frame stands inside the pack, which hangs on it: the pack itself lies against the man
    }
    /** A pack: the straps go round the wearer and whatever he has on, the bag itself rests against his back; it bobs with his stride. */
    static void pack(Worn w, HumanoidRenderState s, PoseStack ps, SubmitNodeCollector out, int light, ModelPart body, Deep d) {
        String id = "suit_p_" + w.pack(); ObjMesh o = mesh(id); Draw q = new Draw(o, ps, out, com.monolith.f35b.client.light.Gloss.gear(tex(id, w.look())), RenderTypes.eyes(tex(id, w.look())), light, 1); Marks.Set mk = Marks.of(w, w.pack());
        float pace = Math.min(1, s.walkAnimationSpeed), step = s.isPassenger || s.isVisuallySwimming ? 0 : pace * Mth.sin(s.walkAnimationPos * .6662f), bob = Math.abs(step);
        bone(ps, body, 0, 1.5f);
        ps.pushPose(); ps.translate(0, .75f, 0); ps.scale(1 + (d.front - 2) * .02f, 1 + (d.front - 2) * .012f, Math.max(1, (d.front + .9f) / 2.9f)); ps.translate(0, -.75f, 0); q.part("cape"); ps.popPose();
        ps.translate(0, 1.4f, Math.max(0, d.rear - 2.3f) / 16); ps.mulPose(new Quaternionf().rotationX(-.05f * bob).rotateZ(.035f * step)); ps.translate(0, -1.4f - .012f * bob, 0);
        q.part("torso"); if (mk != null) Marks.pack(ps, out, light, mk, Marks.size(id, o)); ps.popPose();
    }

    /** The bare hand of the first person view, dressed. */
    public static void hand(Gear g, PoseStack ps, SubmitNodeCollector out, int light, ModelPart arm, boolean right) {
        on(null); arm.resetPose(); arm.zRot = right ? .1f : -.1f;
        bone(ps, arm, right ? .3125f : -.3125f, 1.375f);
        var me = net.minecraft.client.Minecraft.getInstance().player; Worn w = me == null ? null : Worn.of(me); Marks.Set mk = Marks.of(w, g.nation);
        new Draw(mesh(g), ps, out, com.monolith.f35b.client.light.Gloss.gear(tex(g.id(), w == null ? null : w.look())), RenderTypes.eyes(tex(g.id(), w == null ? null : w.look())), light, 1).part(right ? "armR" : "armL"); if (mk != null) Marks.arm(ps, out, light, mk, Marks.size(g.id(), mesh(g)), right);
        ps.popPose();
    }
}
