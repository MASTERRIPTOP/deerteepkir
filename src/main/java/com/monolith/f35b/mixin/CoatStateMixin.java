package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Liveries;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(EntityRenderState.class)
public abstract class CoatStateMixin implements Liveries.Has, com.monolith.f35b.client.mesh.GlassClient.Has, com.monolith.f35b.client.mesh.WheelClient.Has, com.monolith.f35b.client.act.ActClient.Has {
    @Unique private com.monolith.f35b.client.act.ActClient.Mien monolith$mien;
    @Override public com.monolith.f35b.client.act.ActClient.Mien monolith$mien() { return monolith$mien; }
    @Override public void monolith$mien(com.monolith.f35b.client.act.ActClient.Mien m) { monolith$mien = m; }
    @Unique private com.monolith.f35b.physics.Tyres monolith$wheels;
    @Override public com.monolith.f35b.physics.Tyres monolith$wheels() { return monolith$wheels; }
    @Override public void monolith$wheels(com.monolith.f35b.physics.Tyres t) { monolith$wheels = t; }
    @Unique private com.monolith.f35b.client.mesh.GlassClient.Broken monolith$glass;
    @Override public com.monolith.f35b.client.mesh.GlassClient.Broken monolith$glass() { return monolith$glass; }
    @Override public void monolith$glass(com.monolith.f35b.client.mesh.GlassClient.Broken b) { monolith$glass = b; }
    @Unique private Liveries.Coat monolith$coat;
    @Override public Liveries.Coat monolith$coat() { return monolith$coat; }
    @Override public void monolith$coat(Liveries.Coat c) { monolith$coat = c; }
}
