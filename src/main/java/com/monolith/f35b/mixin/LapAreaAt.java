package com.monolith.f35b.mixin;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ViewArea.class)
public interface LapAreaAt {
    @Accessor("sectionGridSizeX") int monolith$nx();
    @Accessor("sectionGridSizeY") int monolith$ny();
    @Accessor("sectionGridSizeZ") int monolith$nz();
    @Accessor("cameraSectionPos") void monolith$eye(SectionPos p);
}
