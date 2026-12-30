package com.monolith.f35b.mixin;

import com.monolith.f35b.suit.PackItem;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A pack on the ground stands there like a pack: it does not float and does not turn. The game makes both out of one clock and one offset, so these are set to where nothing rises and the thing looks its own way. */
@Mixin(ItemEntityRenderer.class)
public abstract class LieMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V", at = @At("TAIL"))
    private void monolith$still(ItemEntity e, ItemEntityRenderState s, float part, CallbackInfo ci) {
        if (!(e.getItem().getItem() instanceof PackItem)) return;
        float r = e.getId() * 2.4f % Mth.TWO_PI; s.bobOffset = 2 * r + Mth.HALF_PI; s.ageInTicks = -20 * (Mth.HALF_PI + r);
    }
}
