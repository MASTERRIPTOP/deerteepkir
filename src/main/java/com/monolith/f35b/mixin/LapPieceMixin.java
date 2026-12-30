package com.monolith.f35b.mixin;

import com.monolith.f35b.client.LapLand;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A drawn piece of land that is moved as it is, without being drawn again; and that stays in the picture until its land has come. */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class LapPieceMixin implements LapLand.Piece {
    @Shadow volatile long sectionNode;
    @Shadow @Final BlockPos.MutableBlockPos renderOrigin;
    @Shadow private AABB bb;

    @Shadow protected abstract void cancelTasks();

    @Override public void monolith$move(int x, int y, int z) {
        cancelTasks();
        sectionNode = SectionPos.asLong(x, y, z); int i = x << 4, j = y << 4, k = z << 4;
        renderOrigin.set(i, j, k); bb = new AABB(i, j, k, i + 16, j + 16, k + 16);
    }
    @Inject(method = "hasAllNeighbors", at = @At("RETURN"), cancellable = true)
    private void monolith$known(CallbackInfoReturnable<Boolean> cir) { if (!cir.getReturnValueZ() && !LapLand.asks() && LapLand.kept(sectionNode)) cir.setReturnValue(true); }
    @Inject(method = "isDirty", at = @At("RETURN"), cancellable = true)
    private void monolith$waits(CallbackInfoReturnable<Boolean> cir) { if (cir.getReturnValueZ() && LapLand.kept(sectionNode) && LapLand.empty((SectionRenderDispatcher.RenderSection) (Object) this)) cir.setReturnValue(false); }
}
