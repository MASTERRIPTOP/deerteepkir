package com.monolith.f35b.mixin;

import com.monolith.f35b.client.suit.Liveries;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.suit.Livery;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every renderer of a vehicle passes through here: flag and paint go into the state. */
@Mixin(EntityRenderer.class)
public abstract class CoatMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("HEAD"))
    private void monolith$coat(Entity e, EntityRenderState s, float pt, CallbackInfo ci) {
        if (e instanceof net.minecraft.world.entity.player.Player) ((com.monolith.f35b.client.act.ActClient.Has) s).monolith$mien(com.monolith.f35b.client.act.ActClient.of(e, pt));       // what he does with his body: drill, a gesture, his hands tied
        if (Livery.takes(e) || e instanceof WreckEntity) { ((Liveries.Has) s).monolith$coat(Liveries.of(e)); ((com.monolith.f35b.client.mesh.GlassClient.Has) s).monolith$glass(com.monolith.f35b.client.mesh.GlassClient.of(e)); ((com.monolith.f35b.client.mesh.WheelClient.Has) s).monolith$wheels(com.monolith.f35b.client.mesh.WheelClient.of(e)); }
    }
    /** Nobody reads the name of a man who lies as if dead: a name over a body says that it lives. */
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("RETURN"))
    private void monolith$nameless(Entity e, EntityRenderState s, float pt, CallbackInfo ci) { if (com.monolith.f35b.act.Stance.feigning(e)) s.nameTag = null; }
}
