package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.Matter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.monolith.f35b.entity.Glass;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.function.Predicate;

/** Crosshair and arrows meet the hull itself, not the big box round it. */
@Mixin(ProjectileUtil.class)
public abstract class LineMixin {
    private static final String BOX = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;";

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = BOX))
    private static AABB monolith$crosshair(Entity e, Entity by, Vec3 from, Vec3 to, AABB room, Predicate<Entity> which, double far) { return Matter.box(e, from, to); }

    @Redirect(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = BOX))
    private static AABB monolith$arrow(Entity e, Level l, Entity by, Vec3 from, Vec3 to, AABB room, Predicate<Entity> which, float margin) { return Matter.box(e, from, to); }

    /** A bullet that has met a machine: perhaps it went in through a window. */
    @ModifyReturnValue(method = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;", at = @At("RETURN"))
    private static EntityHitResult monolith$window(EntityHitResult r, Level l, Entity by, Vec3 from, Vec3 to, AABB room, Predicate<Entity> which, float margin) {
        return l instanceof ServerLevel sl && by != null ? Glass.meet(sl, by, from, to, which, r) : r;
    }
}
