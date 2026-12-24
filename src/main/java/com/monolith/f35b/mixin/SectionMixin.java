package com.monolith.f35b.mixin;

import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The game hides entities over country it has not drawn yet. At speed that is most of the time, and one's own machine must not vanish. */
@Mixin(LevelRenderer.class)
public abstract class SectionMixin {
    @Inject(method = "isSectionCompiledAndVisible", at = @At("HEAD"), cancellable = true)
    private void monolith$ownMachine(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        var p = Minecraft.getInstance().player;
        Entity v = p == null ? null : p.getVehicle();
        if (v instanceof MonolithVehicle && v.blockPosition().distManhattan(pos) < 6) cir.setReturnValue(true);
    }
}
