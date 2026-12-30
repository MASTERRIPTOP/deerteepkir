package com.monolith.f35b.mixin;

import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.renderer.SectionBufferBuilderPack;
import net.minecraft.client.renderer.chunk.RenderSectionRegion;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A piece may be moved between the moment its land is read and the moment it is drawn, on another thread: it is drawn out of the land that was read. */
@Mixin(SectionCompiler.class)
public abstract class LapCompileMixin {
    @ModifyVariable(method = "compile", at = @At("HEAD"), argsOnly = true)
    private SectionPos monolith$there(SectionPos at, SectionPos same, RenderSectionRegion r, VertexSorting v, SectionBufferBuilderPack b) {
        LapRegionAt g = (LapRegionAt) r; int x = g.monolith$x() + 1, y = g.monolith$y() + 1, z = g.monolith$z() + 1;
        return at.x() == x && at.z() == z ? at : SectionPos.of(x, y, z);
    }
}
