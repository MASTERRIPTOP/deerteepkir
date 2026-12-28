package com.monolith.f35b.mixin;

import com.monolith.f35b.client.trailer.Film;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server says once a second what time it is; while the trailer runs the hour is the shot's, and stays so. */
@Mixin(ClientLevel.class)
public abstract class FilmSkyMixin {
    @Inject(method = "setTimeFromServer", at = @At("TAIL"))
    private void monolith$film(long gameTime, long dayTime, boolean runs, CallbackInfo ci) { if (Film.on) Film.sky((ClientLevel) (Object) this); }
}
