package com.monolith.f35b.mixin;

import com.monolith.f35b.client.Sight;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Through a magnifying sight the mouse has to be finer by the same factor. */
@Mixin(Entity.class)
public abstract class LookMixin {
    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private double monolith$yaw(double v) { return (Object) this == Minecraft.getInstance().player && com.monolith.f35b.client.cabin.Under.head(v, 0) ? 0 : monolith$fine(v); }

    @ModifyVariable(method = "turn", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private double monolith$pitch(double v) { return (Object) this == Minecraft.getInstance().player && com.monolith.f35b.client.cabin.Under.head(0, v) ? 0 : monolith$fine(v); }

    private double monolith$fine(double v) {
        return Sight.zoomed && (Object) this == Minecraft.getInstance().player ? v * Sight.factor() : v;
    }
}
