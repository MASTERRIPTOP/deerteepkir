package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Worn;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(HumanoidRenderState.class)
public abstract class PackStateMixin implements Worn.Has {
    @Unique private Worn monolith$worn;
    @Override public Worn monolith$worn() { return monolith$worn; }
    @Override public void monolith$worn(Worn w) { monolith$worn = w; }
}
