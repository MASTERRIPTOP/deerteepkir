package com.monolith.f35b.client.act;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.monolith.f35b.entity.GunBridge;
import com.monolith.f35b.kit.Kit;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.life.Life;
import com.monolith.f35b.physics.Prone;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;

/**
 * Lying on the ground, for the game's own bodies: what {@link Prone} says, put on the models. It goes for whoever is flat on dry land, by the key, wounded, or in
 * a hole one block high; and for the way down and up again, which takes half a second. Elbows and knees are there when the mod that gives bodies their physics is.
 */
public final class Lie {
    private static final RenderStateDataKey<Lie> KEY = RenderStateDataKey.create(() -> "monolith_f35b:lie");
    private static final float PX = 0.9375f / 16;
    private static final String LOW = "physics_low", JOINT = "physics_joint";
    private final Prone p = new Prone();
    private final Prone.In in = new Prone.In();

    /** How he lies, or null: he does not. */
    public static Lie of(Object state) { return state instanceof HumanoidRenderState s && s.swimAmount > 0 && !s.isInWater && !s.isFallFlying && !s.isAutoSpinAttack ? s.getData(KEY) : null; }

    public static void extract(Avatar who, AvatarRenderState s) {
        if (!(s.swimAmount > 0) || s.isInWater || s.isFallFlying || s.isSpectator || who.isDeadOrDying() || who.isSleeping()) return;
        if (who.isPassenger() && !(who.getVehicle() instanceof DragEntity) || Kit.freefall(who) || who instanceof Player p && com.monolith.f35b.act.Stance.feigning(p)) return;
        Lie l = new Lie(); Prone.In in = l.in; ItemStack main = who.getMainHandItem();
        in.down = s.swimAmount; in.way = s.walkAnimationPos; in.pace = Mth.clamp(s.walkAnimationSpeed / 0.2f, 0, 1); in.yaw = Math.toRadians(Mth.wrapDegrees(s.yRot)); in.pitch = Math.toRadians(s.xRot); in.time = s.ageInTicks / 20;
        in.lefty = s.mainArm == HumanoidArm.LEFT; in.hurt = who instanceof Player p && Life.down(p); in.hands = main.isEmpty() ? 0 : both(main) ? 2 : 1;
        l.p.update(in); s.setData(KEY, l);
    }
    /** Held with both hands before the face. */
    private static boolean both(ItemStack s) {
        var i = s.getItem(); return i instanceof com.monolith.f35b.item.BulldogItem || i instanceof com.monolith.f35b.item.LauncherItem || i instanceof com.monolith.f35b.item.EwItem || i instanceof BowItem || i instanceof CrossbowItem
                || i.getClass().getSimpleName().contains("Gun") || GunBridge.isGun(s);
    }

    /** For what hangs on him: how much he lies, 0..1; and in the space of his model down, behind him, and a place on the ground. */
    public double flat() { return Mth.clamp(-p.tilt / 1.3, 0, 1); }
    public V3 down() { return new V3(0, Math.cos(p.tilt), Math.sin(p.tilt)); }
    public V3 behind() { return new V3(0, -Math.sin(p.tilt), Math.cos(p.tilt)); }
    public V3 ground() { return new V3(0, 12, 0).add(down().mul(p.hipY)); }

    /** Lays the whole of him over, about his hips, instead of the game's plank that falls about its feet. */
    public void root(PoseStack ps) { ps.translate(0, (float) p.hipY * PX, (float) p.hipZ * PX); ps.mulPose(Axis.XP.rotation((float) p.tilt)); ps.translate(0, -(1.501f - 0.75f) * 0.9375f, 0); }

    private static Quat turn(ModelPart m) { return Quat.axisAngle(new V3(0, 0, 1), m.zRot).mul(Quat.axisAngle(new V3(0, 1, 0), m.yRot)).mul(Quat.axisAngle(new V3(1, 0, 0), m.xRot)); }
    private static void put(ModelPart m, Prone.Part q) { m.x = (float) q.x; m.y = (float) q.y; m.z = (float) q.z; m.xRot = (float) q.ax; m.yRot = (float) q.ay; m.zRot = (float) q.az; }
    /** After the game has posed this body: the same for the man and for every piece of armour on him. */
    public void pose(HumanoidModel<?> m) {
        in.joints = m.rightArm.hasChild(LOW); in.shoulder = m.rightArm.getInitialPose().y(); if (in.down < 0.45) { in.armR0 = turn(m.rightArm); in.armL0 = turn(m.leftArm); }
        p.update(in); put(m.head, p.head); put(m.body, p.body); put(m.rightArm, p.armR); put(m.leftArm, p.armL); put(m.rightLeg, p.legR); put(m.leftLeg, p.legL);
    }
    /** The last word on elbows and knees: whoever gave them to the body straightens them for a man who lies. */
    public static void bend(Object model, Object state) {
        if (!(model instanceof HumanoidModel<?> m)) return; Lie l = of(state); if (l == null || !l.in.joints) return;
        fold(m.rightArm, l.p.armR); fold(m.leftArm, l.p.armL); fold(m.rightLeg, l.p.legR); fold(m.leftLeg, l.p.legL);
    }
    private static void fold(ModelPart limb, Prone.Part q) {
        if (!limb.hasChild(LOW)) return; float a = (float) q.bend; limb.getChild(LOW).xRot = a;
        if (limb.hasChild(JOINT)) { ModelPart j = limb.getChild(JOINT); j.xRot = a / 2; j.visible = Math.abs(a) > 0.06f; }
    }
    /** What he holds: down to the end of the forearm, and a weapon turned to where he looks. The stack is where the game has laid the thing into the palm of a straight arm. */
    public void held(PoseStack ps, HumanoidArm arm) {
        boolean right = arm == HumanoidArm.RIGHT; Prone.Part q = right ? p.armR : p.armL; Quat h = right ? p.holdR : p.holdL; float x = (right ? 1 : -1) / 16f;
        if (in.joints && q.bend != 0) {
            ps.translate(-x, -0.125f, 0.625f); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.mulPose(Axis.XP.rotationDegrees(90)); ps.translate(0, 0.25f, 0); ps.mulPose(Axis.XP.rotation((float) q.bend)); ps.translate(0, -0.25f, 0);
            ps.mulPose(Axis.XP.rotationDegrees(-90)); ps.mulPose(Axis.YP.rotationDegrees(180)); ps.translate(x, 0.125f, -0.625f);
        }
        if (h != null) ps.mulPose(new Quaternionf((float) h.x, (float) h.y, (float) h.z, (float) h.w));
    }
}
