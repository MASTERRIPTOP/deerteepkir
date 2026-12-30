package com.monolith.world.mixin;

import com.mojang.brigadier.ParseResults;
import com.monolith.world.Ward;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When the staff, the console or a command block sends somebody into a warded place, he may stay there. */
@Mixin(Commands.class)
public abstract class WardCommandMixin {
    @Inject(method = "performCommand", at = @At("HEAD"))
    private void monolith_world$pass(ParseResults<CommandSourceStack> q, String line, CallbackInfo c) {
        Ward.command(q.getContext().getSource());
    }
}
