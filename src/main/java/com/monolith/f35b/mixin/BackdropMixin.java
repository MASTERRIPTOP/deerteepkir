package com.monolith.f35b.mixin;

import com.monolith.f35b.client.menu.Menu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pictures of the menu stay behind the settings, the lists of worlds and servers and the loading screens. */
@Mixin(Screen.class)
public abstract class BackdropMixin {
    @Inject(method = "renderPanorama", at = @At("HEAD"), cancellable = true)
    private void monolith$picture(GuiGraphics g, float dt, CallbackInfo ci) { if (Menu.on) { Menu.quiet(g); ci.cancel(); } }
}
