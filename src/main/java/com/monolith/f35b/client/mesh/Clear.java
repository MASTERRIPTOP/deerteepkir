package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What one sees through on a machine: its glass and the haze of a spinning rotor. The game draws everything that belongs to an entity before
 * it draws water, and its own see-through kind leaves its depth behind, so the sea behind a canopy or under a rotor was not drawn at all and
 * one looked straight at the bottom. This kind is drawn the same way but leaves no depth: the water comes after it and stays.
 */
public final class Clear {
    private static final RenderPipeline PIPE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET).withLocation(MonolithF35B.id("pipeline/entity_clear"))
            .withShaderDefine("ALPHA_CUTOUT", 0.1F).withShaderDefine("PER_FACE_LIGHTING").withSampler("Sampler1").withBlend(BlendFunction.TRANSLUCENT).withCull(false).withDepthWrite(false).build();
    private static final Map<Identifier, RenderType> ALL = new ConcurrentHashMap<>();

    public static RenderType of(Identifier texture) {
        return ALL.computeIfAbsent(texture, t -> RenderType.create("monolith_clear", RenderSetup.builder(PIPE).withTexture("Sampler0", t).useLightmap().useOverlay().sortOnUpload().createRenderSetup()));
    }
    /** A pane of a machine seen from outside mirrors the sky; whoever sits behind it looks through plain glass. */
    public static RenderType glass(Identifier t, boolean within) { RenderType p = within ? null : com.monolith.f35b.client.light.Gloss.pane(t); return p == null ? of(t) : p; }
    /** To a shader pack it is an ordinary see-through part of an entity. */
    public static void tell() { Packs.tell(PIPE, "ENTITIES_TRANSLUCENT", "ENTITIES"); }
    private Clear() { }
}
