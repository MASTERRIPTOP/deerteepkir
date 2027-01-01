package com.monolith.f35b.mixin;

import com.monolith.f35b.client.DroneClient;
import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.client.HeliClient;
import com.monolith.f35b.client.BlastClient;
import com.monolith.f35b.client.RigClient;
import com.monolith.f35b.client.TankClient;
import com.monolith.f35b.client.TruckClient;
import com.monolith.f35b.entity.AircraftEntity;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Bolts the camera to the airframe: it pitches, rolls and turns with the jet, the mouse moves the head. */
@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow private boolean detached;

    @Inject(method = "setRotation(FF)V", at = @At("TAIL"))
    private void monolith$ride(float yRot, float xRot, CallbackInfo ci) {
        if (com.monolith.f35b.client.os.Shots.lens || com.monolith.f35b.client.os.CamScreen.now != null) return;      // the eye stands on a tripod or hangs on a wall: it does not turn with the cockpit its owner sits in
        if (com.monolith.f35b.client.JetArmsClient.gunner) return;
        AircraftEntity jet = F35BClient.localJet;
        float shake = BlastClient.shake;
        float lean = DroneClient.roll(0);
        if ((jet == null || F35BClient.mouseAim && !com.monolith.f35b.client.JetArmsClient.bombsight) && shake < 0.01f && lean == 0) return;
        if (lean != 0) rotation.rotateZ(lean);
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float rad = (float) (Math.PI / 180.0);
        if (jet != null && !F35BClient.mouseAim) rotation.set(jet.renderQuat(pt)).mul(new Quaternionf()
                .rotationYXZ(-(yRot - F35BClient.headBase) * rad, -xRot * rad, 0f));
        if (jet != null && com.monolith.f35b.client.JetArmsClient.bombsight && com.monolith.f35b.client.JetArmsClient.mark != null) {      // belly camera: looks where the bomb will fall, nose of the aircraft up
            var m = com.monolith.f35b.client.JetArmsClient.markOld.lerp(com.monolith.f35b.client.JetArmsClient.mark, pt);
            var d = m.subtract(Minecraft.getInstance().player.getEyePosition(pt));
            var n = jet.st.q.forward();
            if (d.lengthSqr() > 4) rotation.set(new Quaternionf().lookAlong((float) d.x, (float) d.y, (float) d.z, (float) n.x, (float) n.y + 0.02f, (float) n.z).conjugate());
        }
        if (shake >= 0.01f) {
            float t = (System.nanoTime() / 1000000L % 100000L) * 0.001f, a = shake * rad;
            rotation.rotateX(a * (float) (Math.sin(t * 71) + 0.6 * Math.sin(t * 113))).rotateZ(a * (float) Math.sin(t * 87)).rotateY(a * 0.6f * (float) Math.sin(t * 59));
        }
        forwards.set(0, 0, -1).rotate(rotation);
        up.set(0, 1, 0).rotate(rotation);
        left.set(-1, 0, 0).rotate(rotation);
    }

    /** The man in the open hatch of a tank in the hold of an aircraft sits higher than its ceiling. */
    @Inject(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setPosition(DDD)V", shift = At.Shift.AFTER), require = 0)
    private void monolith$bowed(CallbackInfo ci) { var p = position(); var q = com.monolith.f35b.client.Rooms.bowed(Minecraft.getInstance(), p); if (q != p) setPosition(q); }

    /** Under the armour: the eye is fixed to the seat, the seat to the hull or the turret. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$armour(CallbackInfo ci) {
        if (!com.monolith.f35b.client.cabin.Under.inside || com.monolith.f35b.client.cabin.Under.elsewhere()) return;
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); var q = com.monolith.f35b.client.cabin.Under.turn(pt); var at = com.monolith.f35b.client.cabin.Under.eye(pt);
        if (q == null || at == null) return;
        float shake = BlastClient.shake;
        if (shake >= 0.01f) {
            float t = (System.nanoTime() / 1000000L % 100000L) * 0.001f, a = shake * (float) (Math.PI / 180.0);
            q.rotateX(a * (float) (Math.sin(t * 71) + 0.6 * Math.sin(t * 113))).rotateZ(a * (float) Math.sin(t * 87)).rotateY(a * 0.6f * (float) Math.sin(t * 59));
        }
        rotation.set(q); forwards.set(0, 0, -1).rotate(rotation); up.set(0, 1, 0).rotate(rotation); left.set(-1, 0, 0).rotate(rotation);
        setPosition(at);
    }
    /** Through the sight beside a gunship's gun: where the gunner turns his head, whatever the wing does. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$battery(CallbackInfo ci) {
        AircraftEntity jet = F35BClient.localJet; var p = Minecraft.getInstance().player; if (jet == null || p == null || !com.monolith.f35b.client.JetArmsClient.gunner) return;
        float pt = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false); var r = jet.renderQuat(pt); var at = jet.getPosition(pt);
        var e = com.monolith.f35b.entity.Gunship.eye(new com.monolith.f35b.physics.V3(at.x, at.y, at.z), new com.monolith.f35b.physics.Quat(r.x, r.y, r.z, r.w), com.monolith.f35b.client.JetArmsClient.slot(jet));
        setRotation(p.getViewYRot(pt), p.getViewXRot(pt)); setPosition(new net.minecraft.world.phys.Vec3(e.x, e.y, e.z));
    }

    /** Out of a camera on the wall. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$wall(CallbackInfo ci) {
        var c = com.monolith.f35b.client.os.CamScreen.now;
        if (c != null) { c.follow(net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)); setRotation(c.yaw, c.pitch); setPosition(c.eye); detached = true; }      // the eye is not in the player's head: he is drawn like anybody
        else if (com.monolith.f35b.client.os.Shots.lens) { var hand = com.monolith.f35b.client.os.Shots.follow; if (hand != null) hand.accept(net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)); setRotation(com.monolith.f35b.client.os.Shots.lensYaw, com.monolith.f35b.client.os.Shots.lensPitch); setPosition(com.monolith.f35b.client.os.Shots.lensEye); detached = true; }
    }
    /** Behind the round that got him. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$replay(CallbackInfo ci) {
        var c = com.monolith.f35b.client.KillCam.now;
        if (c != null) { c.look(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)); setRotation(c.yaw, c.pitch); setPosition(c.eye); }
        var s = com.monolith.f35b.client.Scene.now; var k = com.monolith.f35b.client.SceneScreen.now; var w = com.monolith.f35b.client.StoryScene.now;
        if (s != null) { s.look(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)); setRotation(s.yaw, s.pitch); setPosition(s.eye); detached = true; }
        else if (w != null) { w.look(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)); setRotation(w.yaw, w.pitch); setPosition(w.eye); detached = true; }
        else if (k != null) { k.look(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true)); setRotation(k.yaw, k.pitch); setPosition(k.eye); detached = true; }      // he sees himself
    }
    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow public abstract net.minecraft.world.phys.Vec3 position();
    @Shadow protected abstract void setPosition(net.minecraft.world.phys.Vec3 v);

    /** In the paint shop the strip covers the lower edge: look a little lower, so that the vehicle stands above it. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$lift(CallbackInfo ci) {
        float t = com.monolith.f35b.client.suit.PaintScreen.tilt(); if (t == 0) return;
        rotation.rotateX(-t); forwards.set(0, 0, -1).rotate(rotation); up.set(0, 1, 0).rotate(rotation); left.set(-1, 0, 0).rotate(rotation);
    }

    /** Four blocks behind the pilot is still inside a twenty metre aircraft. */
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float monolith$chase(float distance) {
        return DroneClient.drone != null ? (float) DroneClient.drone.spec.camera() : com.monolith.f35b.client.ShipClient.ship != null ? (float) com.monolith.f35b.client.ShipClient.ship.spec().camera : F35BClient.localJet != null ? (F35BClient.localJet instanceof com.monolith.f35b.entity.JetEntity && F35BClient.localJet.airframe().span > 40 ? F35BClient.localJet.airframe().span > 60 ? 88f : 62f : F35BClient.localJet.airframe().span > 30 ? 44f : 21f) : TankClient.tank != null ? 11f : com.monolith.f35b.client.PickupClient.ride != null ? (float) Math.max(5.5, 3 + com.monolith.f35b.client.PickupClient.ride.spec.tail - com.monolith.f35b.client.PickupClient.ride.spec.nose) : com.monolith.f35b.client.LunClient.ship != null ? 58f : HeliClient.heli != null ? (float) HeliClient.heli.spec().camera : TruckClient.truck != null ? 13f : RigClient.rig != null ? (RigClient.rig.spec.kin == com.monolith.f35b.physics.Rig.TOPOL ? 24f : RigClient.rig.spec.erects ? 18f : 14f) : distance;
    }
    /** The walls of a ship stop the eye as walls of blocks do: in the hangar it stays in the hangar. */
    @Inject(method = "getMaxZoom", at = @At("RETURN"), cancellable = true)
    private void monolith$hull(float distance, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Float> ci) {
        var mc = Minecraft.getInstance(); if (mc.level == null || mc.player == null) return;
        float d = ci.getReturnValue(), n = com.monolith.f35b.client.Rooms.back(mc, position(), forwards, d);
        if (n < d) ci.setReturnValue(n);
    }
    /** Into a seat, out of it, over to the next one: the eye travels there through the door. */
    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$entry(net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, boolean detached, boolean mirrored, float pt, CallbackInfo ci) {
        if (com.monolith.f35b.client.os.CamScreen.now != null || com.monolith.f35b.client.KillCam.now != null || com.monolith.f35b.client.Scene.now != null || com.monolith.f35b.client.SceneScreen.now != null || com.monolith.f35b.client.StoryScene.now != null) return;
        if (com.monolith.f35b.client.cabin.Under.inside) return;
        net.minecraft.world.phys.Vec3 p = com.monolith.f35b.client.Entry.eye(position(), pt);
        if (p == null) return;
        setPosition(p);
        float r = com.monolith.f35b.client.Entry.roll(pt);
        if (r != 0) { rotation.rotateZ(r); forwards.set(0, 0, -1).rotate(rotation); up.set(0, 1, 0).rotate(rotation); left.set(-1, 0, 0).rotate(rotation); }
    }
}
