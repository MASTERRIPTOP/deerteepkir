package com.monolith.f35b.mixin;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The drawn land round the eye, for {@link com.monolith.f35b.client.LapLand}. */
@Mixin(LevelRenderer.class)
public interface LapViewAt { @Accessor("viewArea") ViewArea monolith$area(); }
