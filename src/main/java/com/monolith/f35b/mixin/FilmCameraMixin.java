package com.monolith.f35b.mixin;

import com.monolith.f35b.client.trailer.Film;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the trailer runs the eye is nobody's head: it stands where the script has it, and for an upright film it lies on its side. */
@Mixin(value = Camera.class, priority = 1500)
public abstract class FilmCameraMixin {
    @Shadow @Final private Quaternionf rotation;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void setPosition(Vec3 v);

    @Inject(method = "setup", at = @At("TAIL"))
    private void monolith$film(Level level, Entity entity, boolean detached, boolean mirrored, float pt, CallbackInfo ci) {
        if (!Film.on) return;
        Film.frame(pt);
        setRotation(Film.yaw, Film.pitch); setPosition(Film.eye);
        if (Film.roll != 0) { rotation.rotateZ(Film.roll * (float) (Math.PI / 180)); forwards.set(0, 0, -1).rotate(rotation); up.set(0, 1, 0).rotate(rotation); left.set(-1, 0, 0).rotate(rotation); }
    }
}
