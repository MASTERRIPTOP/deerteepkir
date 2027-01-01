package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.NoDataSpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/** Something worn as a thing of its own: in the hand, on the ground, in a frame. The same mesh as on the body, in its real size. {@code low}, {@code high}, {@code front}, {@code rear}: how far it reaches, in model pixels. */
public final class PackModel implements NoDataSpecialModelRenderer {
    public record Unbaked(String mesh, float low, float high, float front, float rear) implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("mesh").forGetter(Unbaked::mesh), Codec.FLOAT.fieldOf("low").forGetter(Unbaked::low), Codec.FLOAT.fieldOf("high").forGetter(Unbaked::high),
                Codec.FLOAT.fieldOf("front").forGetter(Unbaked::front), Codec.FLOAT.fieldOf("rear").forGetter(Unbaked::rear)).apply(i, Unbaked::new));
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext c) { return new PackModel(this); }
    }
    public static void register() { SpecialModelRenderers.ID_MAPPER.put(MonolithF35B.id("worn"), Unbaked.CODEC); }

    private final Unbaked k;
    private PackModel(Unbaked u) { k = u; }

    /** The middle of the thing is the middle of the item's box; its back, which lies on the wearer, looks along -z. */
    private float y(float px) { return .5f + (px - (k.low + k.high) / 2) / 16; }
    private float z(float px) { return .5f + (px - (k.front + k.rear) / 2) / 16; }

    @Override
    public void submit(ItemDisplayContext ctx, PoseStack ps, SubmitNodeCollector out, int light, int overlay, boolean foil, int outline) {
        ObjMesh o = GearRenderer.mesh(k.mesh); if (o.parts.isEmpty()) return;
        Identifier tx = GearRenderer.tex(k.mesh, null); var rt = com.monolith.f35b.client.light.Gloss.gear(tx); var lamp = RenderTypes.eyes(tx);
        ps.pushPose(); ps.translate(.5f, y(0), z(0));
        for (ObjMesh.Part p : o.parts.values()) { boolean glow = p.name.endsWith("Glow"); out.submitCustomGeometry(ps, glow ? lamp : rt, (po, b) -> p.emit(po, b, glow ? LightTexture.FULL_BRIGHT : light, 1f, 1f, 1f, 1f)); }
        ps.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) { for (int i = 0; i < 8; i++) out.accept(new Vector3f((i & 1) == 0 ? .02f : .98f, y((i & 2) == 0 ? k.low + 1 : k.high), z((i & 4) == 0 ? k.front : k.rear))); }
}
