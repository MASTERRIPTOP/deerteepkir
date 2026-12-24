package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.PackLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AvatarRenderState.class)
public abstract class PackStateMixin implements PackLayer.Packed {
    @Unique private String monolith$pack;
    @Unique private com.monolith.f35b.suit.Look monolith$look;
    @Override public com.monolith.f35b.suit.Look monolith$look() { return monolith$look; }
    @Override public void monolith$look(com.monolith.f35b.suit.Look l) { monolith$look = l; }
    @Override public String monolith$pack() { return monolith$pack; }
    @Override public void monolith$pack(String n) { monolith$pack = n; }
}
