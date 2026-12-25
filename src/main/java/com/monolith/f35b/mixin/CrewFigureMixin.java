package com.monolith.f35b.mixin;

import com.monolith.f35b.client.Joined;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A crew is posed by its machine. MONOLITH: Physics makes its figure for everybody at this very place; a later mixin has the last word. */
@Mixin(value = EntityRenderDispatcher.class, priority = 1500)
public abstract class CrewFigureMixin {
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void monolith$crew(Entity e, float pt, CallbackInfoReturnable<EntityRenderState> cir) {
        if (e.getVehicle() instanceof MonolithVehicle && e instanceof LivingEntity l && l.isAlive()) Joined.seated(cir.getReturnValue());
    }
}
