package com.monolith.f35b.mixin;

import com.monolith.f35b.client.cabin.Crew;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Carries the pose of somebody at the controls from the vehicle's renderer to the model. */
@Mixin(HumanoidRenderState.class)
public abstract class CrewStateMixin implements Crew.Posed {
    @Unique private Crew.Pose monolith$pose;
    @Override public Crew.Pose monolith$pose() { return monolith$pose; }
    @Override public void monolith$pose(Crew.Pose p) { monolith$pose = p; }
}
