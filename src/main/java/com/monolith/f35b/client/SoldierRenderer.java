package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.SoldierEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import com.mojang.math.Axis;
import com.monolith.f35b.client.trailer.Film;
import com.monolith.f35b.trailer.UltraScript;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/** Soldiers are Minecraft players: the ordinary player model with a skin, a nickname and a real item in the hands. */
public class SoldierRenderer extends HumanoidMobRenderer<SoldierEntity, SoldierRenderer.State, HumanoidModel<SoldierRenderer.State>> {
    private static final int SKINS = 6;
    private static final Identifier[][] TEX = new Identifier[2][SKINS];
    static { for (int i = 0; i < SKINS; i++) { TEX[0][i] = MonolithF35B.id("textures/entity/npc/friend_" + i + ".png"); TEX[1][i] = MonolithF35B.id("textures/entity/npc/enemy_" + i + ".png"); } }

    /** The man of the second trailer wears his own skin: as he is, with his eyes shut, and his eyes alone, which burn. */
    private static final Identifier RIP = MonolithF35B.id("textures/entity/npc/rip.png"), RIP_SHUT = MonolithF35B.id("textures/entity/npc/rip_shut.png"), RIP_EYES = MonolithF35B.id("textures/entity/npc/rip_eyes.png"), HOLSTER = MonolithF35B.id("textures/entity/npc/rip_holster.png");

    public static class State extends HumanoidRenderState {
        public Identifier skin = TEX[0][0]; public float stoop; /** What an actor does with his hands, see the script of the trailer. */ public int act; /** He wears a hat of the wardrobe: the one painted on his skin stays under it. */ public boolean capped;
        /** The man of the second trailer: his eyes open, his arms where the script holds them, and the pistol at his thigh when it is not in his hand. */
        public boolean star, eyes, holdsRight, holdsLeft; public final float[] right = new float[3], left = new float[3]; public final ItemStackRenderState holster = new ItemStackRenderState();
    }

    public SoldierRenderer(EntityRendererProvider.Context c) { super(c, new Body(c.bakeLayer(ModelLayers.PLAYER)), 0.5f); addLayer(new com.monolith.f35b.client.suit.GearLayer<>(this)); addLayer(new Eyes(this)); addLayer(new Holster(this)); }

    /** His eyes, drawn once more over his face at full brightness: the dark does not reach them. */
    private static final class Eyes extends EyesLayer<State, HumanoidModel<State>> {
        private static final RenderType GLOW = RenderTypes.eyes(RIP_EYES);
        Eyes(RenderLayerParent<State, HumanoidModel<State>> p) { super(p); }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) { if (s.star && s.eyes && !s.isInvisible) super.submit(ps, out, light, s, yaw, pitch); }
        @Override public RenderType renderType() { return GLOW; }
    }
    /** The holster on his right thigh with its strap, and the pistol in it, muzzle down, as it will lie in his hand. */
    private static final class Holster extends RenderLayer<State, HumanoidModel<State>> {
        private final ModelPart leather;
        Holster(RenderLayerParent<State, HumanoidModel<State>> p) {
            super(p); MeshDefinition m = new MeshDefinition();
            m.getRoot().addOrReplaceChild("holster", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0f, 2.6f, -2.9f, 2.1f, 5.2f, 4.4f).texOffs(0, 10).addBox(-2.15f, 4.4f, -2.15f, 4.3f, 1.1f, 4.3f), PartPose.ZERO);
            leather = LayerDefinition.create(m, 32, 16).bakeRoot();
        }
        @Override public void submit(PoseStack ps, SubmitNodeCollector out, int light, State s, float yaw, float pitch) {
            if (!s.star || s.isInvisible) return;
            ps.pushPose(); getParentModel().rightLeg.translateAndRotate(ps);
            out.submitModelPart(leather, ps, RenderTypes.entityCutoutNoCull(HOLSTER), light, OverlayTexture.NO_OVERLAY, null);
            if (!s.holster.isEmpty()) {                                                           // turned as a thing in a hanging hand is, then set against the outside of the thigh
                ps.mulPose(Axis.XP.rotationDegrees(-90)); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.translate(3.0f / 16, 0.3f / 16, -2.5f / 16);
                s.holster.submit(ps, out, light, OverlayTexture.NO_OVERLAY, s.outlineColor);
            }
            ps.popPose();
        }
    }

    /** Under a uniform there is no other body, and no hair above a helmet. */
    private static final class Body extends HumanoidModel<State> {
        Body(net.minecraft.client.model.geom.ModelPart p) { super(p); }
        @Override public void setupAnim(State s) {
            super.setupAnim(s);
            if (s.star) {
                if (s.holdsRight) { rightArm.xRot = s.right[0]; rightArm.yRot = s.right[1]; rightArm.zRot = s.right[2]; }
                if (s.holdsLeft) { leftArm.xRot = s.left[0]; leftArm.yRot = s.left[1]; leftArm.zRot = s.left[2]; }
            } else
            if (s.act == 1) { rightArm.xRot = 0.5f; rightArm.yRot = 0; rightArm.zRot = -0.3f; leftArm.xRot = 0.5f; leftArm.yRot = 0; leftArm.zRot = 0.3f; }                 // hands behind his back
            else if (s.act == 2) { rightArm.xRot = -1.05f; leftArm.xRot = -0.8f; rightArm.yRot = -0.15f; leftArm.yRot = 0.15f; rightArm.zRot = leftArm.zRot = 0; }           // on the thing in front of him
            else if (s.act == 3) { rightArm.xRot = leftArm.xRot = -2.7f; rightArm.yRot = leftArm.yRot = 0; rightArm.zRot = -0.14f; leftArm.zRot = 0.14f; }                  // up, with the thing that is to fly
            body.visible = leftArm.visible = rightArm.visible = leftLeg.visible = rightLeg.visible = com.monolith.f35b.suit.Gear.of(s.legsEquipment) == null;
            hat.visible = com.monolith.f35b.suit.Gear.of(s.headEquipment) == null && !s.capped;
        }
    }

    @Override public State createRenderState() { return new State(); }
    @Override public Identifier getTextureLocation(State s) { return s.skin; }

    @Override
    public void extractRenderState(SoldierEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        ((com.monolith.f35b.client.suit.Worn.Has) s).monolith$worn(com.monolith.f35b.client.suit.Worn.of(e));
        if (!(e.act() >= SoldierEntity.STAR)) s.skin = TEX[e.raider() ? 1 : 0][Math.floorMod(e.getUUID().hashCode(), SKINS)];
        s.stoop = Mth.lerp(0.35f, s.stoop, e.crouch());
        star(e, s);
        s.isCrouching = e.crouch() > 0.5f; s.act = e.act(); String style = e.getAttached(com.monolith.f35b.suit.Style.TYPE); s.capped = style != null && com.monolith.f35b.suit.Style.read(style).containsKey("hat");
    }

    private static final UltraScript.Man MAN = new UltraScript.Man();
    private static ItemStack pistol(float glint) {
        ItemStack i = new ItemStack(MonolithF35B.DEAGLE_ITEM);
        if (glint >= 0) i.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(java.util.List.of(1 + Math.min(5f, (float) Math.floor(glint * 6))), java.util.List.of(), java.util.List.of(), java.util.List.of()));
        return i;
    }
    /**
     * The man of the second trailer. While that film runs, everything about him is the script's, reckoned for the very moment the picture shows: where his body and
     * his head look, how his legs go, what his arms do, whether his eyes are open, and whether the pistol is at his thigh or in his hand. So nothing of him
     * waits for the server, and a picture taken twice is the same picture. Outside the film he stands as he is, eyes open, the pistol in its holster.
     */
    private void star(SoldierEntity e, State s) {
        s.star = e.act() >= SoldierEntity.STAR; s.holdsRight = s.holdsLeft = false; s.eyes = true; if (!s.star) { s.holster.clear(); return; }
        boolean armed = false; float glint = -1;
        if (Film.ultra()) {
            UltraScript.Man m = MAN; UltraScript.man(Film.plan(), Film.time(), m);
            s.bodyRot = m.yaw; s.yRot = m.headYaw; s.xRot = m.headPitch; s.walkAnimationPos = (float) (m.walked * 4.6); s.walkAnimationSpeed = (float) Math.min(1, m.pace * 4.2);
            s.eyes = m.eyes > 0.5f; armed = m.armed; glint = m.glint; s.isInvisible = s.isInvisibleToPlayer = !m.shown;
            if (s.holdsRight = m.holdsRight) System.arraycopy(m.right, 0, s.right, 0, 3);
            if (s.holdsLeft = m.holdsLeft) System.arraycopy(m.left, 0, s.left, 0, 3);
        }
        s.skin = s.eyes ? RIP : RIP_SHUT;
        if (armed) { ItemStack i = pistol(glint); itemModelResolver.updateForLiving(s.rightHandItemState, i, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, e); s.rightHandItemStack = i; s.holster.clear(); }
        else itemModelResolver.updateForLiving(s.holster, pistol(-1), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, e);
    }

    /** Both hands on the weapon. The guns of Monolith Arsenal bring their own pose on top of this. */
    @Override
    protected HumanoidModel.ArmPose getArmPose(SoldierEntity e, HumanoidArm arm) {
        if (arm != HumanoidArm.RIGHT || e.getMainHandItem().isEmpty()) return HumanoidModel.ArmPose.EMPTY;
        return HumanoidModel.ArmPose.BOW_AND_ARROW;                        // the other two-handed pose turns the muzzle aside
    }

    /** The troop bay of the Bradley is lower than a player is tall. */
    @Override
    protected void scale(State s, PoseStack ps) { float k = 0.9375f * (1 - 0.24f * s.stoop); ps.scale(k, k, k); }
}
