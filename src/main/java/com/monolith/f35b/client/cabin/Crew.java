package com.monolith.f35b.client.cabin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/** The people inside: real players in their own skins, turning their heads where they look, hands on what they steer with. */
public final class Crew {
    /** Points the hands reach for, in the model's own measure (sixteenths, y down), or null; no head for one's own eyes. */
    /** @param free nothing behind his back: on a motorcycle, on the armour of a tank */
    public record Pose(Vector3f right, Vector3f left, boolean headless, boolean sits, boolean free) { }
    public interface Posed { Pose monolith$pose(); void monolith$pose(Pose p); }
    /** One of them, ready to be drawn. at: under the feet if he stood. */
    public record Rider(EntityRenderState state, Vector3f at, float yaw, float scale, String helmet, float headYaw, float headPitch, int light) { }

    private static final float PX = 0.05859375f;                      // a sixteenth of the player model, which is drawn at 15/16

    /** Turns an arm towards a point and stretches it a little so that the palm is there. */
    public static void reach(ModelPart arm, Vector3f to) {
        if (to == null) return;
        float dx = to.x - arm.x, dy = to.y - arm.y, dz = to.z - arm.z, d = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d < 1) return;
        arm.xRot = -(float) Math.acos(Mth.clamp(dy / d, -1, 1)); arm.yRot = (float) Mth.atan2(-dx, -dz); arm.zRot = 0;
        arm.yScale = Mth.clamp(d / 9f, 0.75f, 1.35f);
    }

    /** Is this the one whose eyes the picture is seen with? */
    public static boolean own(Entity p) { Minecraft mc = Minecraft.getInstance(); return p == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson(); }

    /**
     * Everybody who has a seat in the cabin. head: yaw and pitch of the first one relative to the hull, or null to take them from where he looks.
     * inside: the one's own eyes are at his seat, so his body is drawn without the head; otherwise he is left out of his own picture.
     */
    public static void seat(List<Rider> to, Entity vehicle, Quaternionf q, CabinMesh m, Live l, float[] head, boolean inside, float pt) {
        List<Entity> on = vehicle.getPassengers();
        com.monolith.f35b.entity.Seats places = vehicle instanceof com.monolith.f35b.entity.Seats.Host h ? h.seats() : null;
        for (int n = 0; n < on.size(); n++) {
            int i = places == null ? n : places.of(on.get(n));                                                    // where he sits, not when he got in
            if (i < 0 || i >= m.crew.size()) continue;
            CabinMesh.Seat s = m.crew.get(i);
            Vector3f eye = own(on.get(n)) ? s.eye() : new Vector3f(s.eye()).sub(0, 0.0725f * s.scale(), 0);       // down onto the cushion: the canopies are low
            Rider r = one(on.get(n), q, eye, s.yaw(), s.scale(), s.helmet(), m.held(s.right(), l), m.held(s.left(), l), i == 0 ? head : null, inside, true, true, pt);
            if (r != null) to.add(r);
        }
    }

    /** eye: his eyes in model space; hands: what he holds, model space, or null. */
    public static Rider one(Entity p, Quaternionf q, Vector3f eye, float yaw, float scale, String helmet, Vector3f right, Vector3f left, float[] head, boolean inside, boolean sits, boolean busy, float pt) {
        boolean own = own(p);
        if (p.isInvisible() || own && !inside) return null;
        Vector3f way = com.monolith.f35b.client.Entry.body(p, q, pt);                // still climbing in: he is on his way from the door
        if (way != null) { eye = new Vector3f(eye).add(way); if (right != null) right = new Vector3f(right).add(way); if (left != null) left = new Vector3f(left).add(way); }
        Minecraft mc = Minecraft.getInstance();
        EntityRenderState r = mc.getEntityRenderDispatcher().extractEntity(p, pt);
        r.nameTag = null; r.shadowPieces.clear(); r.outlineColor = 0;
        float hy, hp;
        if (head != null) { hy = head[0]; hp = head[1]; }
        else {
            float a = p.getViewYRot(pt) * Mth.DEG_TO_RAD, b = p.getViewXRot(pt) * Mth.DEG_TO_RAD;
            Vector3f d = q.transformInverse(new Vector3f(-Mth.sin(a) * Mth.cos(b), -Mth.sin(b), Mth.cos(a) * Mth.cos(b)));
            hy = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(d.x, -d.z)) + yaw * Mth.RAD_TO_DEG); hp = (float) -Math.toDegrees(Math.asin(Mth.clamp(d.y, -1, 1)));
        }
        hy = Mth.clamp(hy, -82, 82); hp = Mth.clamp(hp, -65, 58);
        if (p instanceof net.minecraft.world.entity.player.Player w && com.monolith.f35b.life.Life.down(w)) { hy = 12; hp = 46 + 2 * Mth.sin((p.tickCount + pt) * 0.07f); right = left = null; }      // wounded: the head hangs, the hands let go
        Vector3f at = new Vector3f(eye).sub(0, 1.62f * scale, 0);
        if (own) at.add(Mth.sin(yaw) * 0.17f * scale, -0.02f, Mth.cos(yaw) * 0.17f * scale);               // out of his own way
        if (r instanceof LivingEntityRenderState l) {
            l.bodyRot = 180 - yaw * Mth.RAD_TO_DEG; l.yRot = hy; l.xRot = hp;
            l.walkAnimationSpeed = 0; l.isInWater = false; l.isAutoSpinAttack = false; l.bedOrientation = null;
            if (p instanceof LivingEntity) l.pose = net.minecraft.world.entity.Pose.STANDING;
        }
        boolean hat = true;
        if (r instanceof HumanoidRenderState h) {
            h.isPassenger = sits; h.isCrouching = false; h.isFallFlying = false; h.isVisuallySwimming = false; h.swimAmount = 0;
            if (busy) { h.rightHandItemState.clear(); h.leftHandItemState.clear(); h.rightArmPose = h.leftArmPose = HumanoidModel.ArmPose.EMPTY; h.isUsingItem = false; h.attackTime = 0; }
            hat = h.headEquipment.isEmpty() && h.headItem.isEmpty();
            if (own) { h.headEquipment = ItemStack.EMPTY; h.headItem.clear(); h.wornHeadType = null; }
            ((Posed) r).monolith$pose(new Pose(measure(right, at, yaw, scale), measure(left, at, yaw, scale), own, sits, free(p.getVehicle(), sits)));
        }
        if (r instanceof AvatarRenderState a) { a.showCape = false; a.parrotOnLeftShoulder = null; a.parrotOnRightShoulder = null; a.fallFlyingTimeInTicks = 0; }
        return new Rider(r, at, yaw, scale, hat && !own ? helmet : null, hy, hp, r.lightCoords);
    }

    private static boolean free(Entity v, boolean sits) {
        return v instanceof com.monolith.f35b.entity.PickupEntity b && b.spec.bike || v instanceof com.monolith.f35b.entity.TankEntity && sits;
    }
    /** From the hull's space to that of the model: sixteenths from the neck, x to the left, y down, the face towards -z. */
    private static Vector3f measure(Vector3f p, Vector3f at, float yaw, float scale) {
        if (p == null) return null;
        Vector3f d = new Vector3f(p).sub(at.x, at.y + 24 * PX * scale, at.z).rotateY(-yaw).div(PX * scale);
        return d.set(-d.x, -d.y, d.z);
    }

    /** ps: at the origin of the hull model. */
    public static void draw(List<Rider> all, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        CabinMesh kit = CabinMesh.of("crew");
        for (Rider r : all) {
            ps.pushPose();
            ps.translate(r.at.x, r.at.y, r.at.z);
            ps.scale(r.scale, r.scale, r.scale);
            Minecraft.getInstance().getEntityRenderDispatcher().submit(r.state, cam, 0, 0, 0, ps, out);
            CabinMesh.Part h = kit == null || r.helmet == null ? null : kit.parts.get("helmet_" + r.helmet);
            if (h != null) {
                ps.translate(0, 24 * PX, 0);
                ps.mulPose(new Quaternionf().rotateY(r.yaw - r.headYaw * Mth.DEG_TO_RAD).rotateX(-r.headPitch * Mth.DEG_TO_RAD));
                out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(MonolithF35B.id("textures/entity/cabin.png")), (po, buf) -> h.emit(po, buf, r.light, 1f));
            }
            ps.popPose();
        }
    }
    private Crew() { }
}
