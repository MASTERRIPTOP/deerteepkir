package com.monolith.f35b.mixin;

import com.monolith.f35b.client.trailer.Film;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The titles of the trailer go over the picture when everything else that is written on the screen is switched off. */
@Mixin(Gui.class)
public abstract class FilmTitlesMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void monolith$film(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) { if (Film.on) Film.draw(g); }
}
