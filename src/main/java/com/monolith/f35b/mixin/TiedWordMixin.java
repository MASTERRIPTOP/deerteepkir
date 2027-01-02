package com.monolith.f35b.mixin;

import com.monolith.f35b.act.Captive;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No word takes a tied man home. */
@Mixin(Commands.class)
public abstract class TiedWordMixin {
    @Inject(method = "performCommand", at = @At("HEAD"), cancellable = true)
    private void monolith$tied(ParseResults<CommandSourceStack> r, String typed, CallbackInfo ci) { if (Captive.refuses(r.getContext().getSource(), typed)) ci.cancel(); }
}
