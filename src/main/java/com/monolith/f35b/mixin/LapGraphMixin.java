package com.monolith.f35b.mixin;

import com.monolith.f35b.client.LapLand;
import net.minecraft.client.renderer.SectionOcclusionGraph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.concurrent.Future;

/** What can be seen is found out beside the picture, a frame or two late. When the whole land has moved that would be a frame or two of nothing: this once it is waited for. */
@Mixin(SectionOcclusionGraph.class)
public abstract class LapGraphMixin implements LapLand.Graph {
    @Shadow private Future<?> fullUpdateTask;

    @Override public void monolith$wait() { if (fullUpdateTask != null) try { fullUpdateTask.get(); } catch (Exception e) { fullUpdateTask = null; } }
    @Inject(method = "update", at = @At("TAIL"))
    private void monolith$atOnce(CallbackInfo ci) { if (LapLand.fresh) { LapLand.fresh = false; monolith$wait(); } }
}
