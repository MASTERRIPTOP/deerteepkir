package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** An item in the hand drawn from the same kind of mesh as the vehicles. */
public final class MeshItem implements NoDataSpecialModelRenderer {
    public record Unbaked(String mesh) implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("mesh").forGetter(Unbaked::mesh)).apply(i, Unbaked::new));
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext c) { return new MeshItem(mesh); }
    }

    public static void register() { SpecialModelRenderers.ID_MAPPER.put(MonolithF35B.id("mesh"), Unbaked.CODEC); }

    private final String name;
    private ObjMesh mesh;

    private MeshItem(String name) { this.name = name; }

    @Override
    public void submit(ItemDisplayContext ctx, PoseStack ps, SubmitNodeCollector out, int light, int overlay, boolean foil, int outline) {
        if (mesh == null) mesh = ObjMesh.load(MonolithF35B.id("meshes/" + name + ".obj"), MonolithF35B.id("meshes/" + name + "_parts.json"));
        var rt = RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + name + "_mesh.skin")));
        ps.pushPose();
        ps.translate(0.5f, 0.5f, 0.5f);                                    // the item box starts in its corner, the mesh in the hand
        for (ObjMesh.Part p : mesh.parts.values()) out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        ps.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        for (int i = 0; i < 8; i++) out.accept(new Vector3f((i & 1) == 0 ? 0 : 1, (i & 2) == 0 ? 0 : 1, (i & 4) == 0 ? -0.5f : 1.2f));
    }
}
