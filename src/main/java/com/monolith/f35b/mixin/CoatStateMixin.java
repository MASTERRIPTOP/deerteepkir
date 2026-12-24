package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Liveries;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class CoatStateMixin implements Liveries.Has {
    @Unique private Liveries.Coat monolith$coat;
    @Override public Liveries.Coat monolith$coat() { return monolith$coat; }
    @Override public void monolith$coat(Liveries.Coat c) { monolith$coat = c; }
}
