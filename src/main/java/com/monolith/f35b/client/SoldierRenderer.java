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

/** Soldiers are Minecraft players: the ordinary player model with a skin, a nickname and a real item in the hands. */
public class SoldierRenderer extends HumanoidMobRenderer<SoldierEntity, SoldierRenderer.State, HumanoidModel<SoldierRenderer.State>> {
    private static final int SKINS = 6;
    private static final Identifier[][] TEX = new Identifier[2][SKINS];
    static { for (int i = 0; i < SKINS; i++) { TEX[0][i] = MonolithF35B.id("textures/entity/npc/friend_" + i + ".png"); TEX[1][i] = MonolithF35B.id("textures/entity/npc/enemy_" + i + ".png"); } }

    public static class State extends HumanoidRenderState { public Identifier skin = TEX[0][0]; public float stoop; /** What an actor does with his hands, see the script of the trailer. */ public int act; /** He wears a hat of the wardrobe: the one painted on his skin stays under it. */ public boolean capped; }

    public SoldierRenderer(EntityRendererProvider.Context c) { super(c, new Body(c.bakeLayer(ModelLayers.PLAYER)), 0.5f); addLayer(new com.monolith.f35b.client.suit.GearLayer<>(this)); }

    /** Under a uniform there is no other body, and no hair above a helmet. */
    private static final class Body extends HumanoidModel<State> {
        Body(net.minecraft.client.model.geom.ModelPart p) { super(p); }
        @Override public void setupAnim(State s) {
            super.setupAnim(s);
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
        s.skin = TEX[e.raider() ? 1 : 0][Math.floorMod(e.getUUID().hashCode(), SKINS)];
        s.stoop = Mth.lerp(0.35f, s.stoop, e.crouch());
        s.isCrouching = e.crouch() > 0.5f; s.act = e.act(); String style = e.getAttached(com.monolith.f35b.suit.Style.TYPE); s.capped = style != null && com.monolith.f35b.suit.Style.read(style).containsKey("hat");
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
