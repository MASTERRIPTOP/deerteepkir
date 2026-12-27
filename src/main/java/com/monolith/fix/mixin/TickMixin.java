package com.monolith.fix.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.monolith.fix.Net;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.Consumer;

/** What goes wrong inside one vehicle or beast does not stop the whole server any more: it is written down, and that one rests for a while. */
@Mixin(Level.class)
public abstract class TickMixin {
    @WrapMethod(method = "guardEntityTick")
    private <T extends Entity> void monolith$net(Consumer<T> tick, T e, Operation<Void> way) {
        if (Net.resting(e)) return;
        try { way.call(tick, e); } catch (Throwable t) { if (!Net.caught(e, t)) throw t; }
    }
}
