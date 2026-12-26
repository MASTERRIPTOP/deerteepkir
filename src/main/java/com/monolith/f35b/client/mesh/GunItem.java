package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.GunClient;
import com.monolith.f35b.entity.GrenadeEntity;
import com.monolith.f35b.item.BulldogItem;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.special.SpecialModelRenderers;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.function.Consumer;

/**
 * The grenade launcher in the hand, with everything that moves on it: the cylinder turns, the grenades in it can be seen,
 * the front swings aside for loading, the leaf of the sight stands up at the shoulder, the whole thing kicks.
 * What the cylinder holds comes with the item; how the owner's own launcher moves right now comes from {@link GunClient}.
 */
public final class GunItem implements SpecialModelRenderer<Integer> {
    public record Unbaked(String mesh) implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(Codec.STRING.fieldOf("mesh").forGetter(Unbaked::mesh)).apply(i, Unbaked::new));
        @Override public MapCodec<Unbaked> type() { return CODEC; }
        @Override public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakingContext c) { return new GunItem(mesh); }
    }
    public static void register() { SpecialModelRenderers.ID_MAPPER.put(MonolithF35B.id("gun"), Unbaked.CODEC); }

    /** Colour of a grenade by its kind: the renderer tints the pale mesh. */
    public static final float[][] TINT = {{1, 1, 1}, {0.62f, 0.68f, 0.50f}, {0.98f, 0.82f, 0.28f}, {0.95f, 0.30f, 0.24f}, {0.55f, 0.78f, 1f}, {0.42f, 0.95f, 0.36f}};
    private final String name;
    private ObjMesh mesh;
    private GunItem(String name) { this.name = name; }

    public static ObjMesh mesh(String name) { return ObjMesh.load(MonolithF35B.id("meshes/" + name + ".obj"), MonolithF35B.id("meshes/" + name + "_parts.json")); }
    private static void about(PoseStack ps, Vector3f pivot, Vector3f axis, float angle) {
        ps.translate(pivot.x, pivot.y, pivot.z); ps.mulPose(new Quaternionf().rotationAxis(angle, axis.x, axis.y, axis.z)); ps.translate(-pivot.x, -pivot.y, -pivot.z);
    }

    @Override public Integer extractArgument(ItemStack stack) { return BulldogItem.drum(stack); }

    @Override
    public void submit(Integer arg, ItemDisplayContext ctx, PoseStack ps, SubmitNodeCollector out, int light, int overlay, boolean foil, int outline) {
        if (mesh == null) mesh = mesh(name);
        int drum = arg == null ? 0 : arg;
        boolean own = ctx.firstPerson();
        float aim = own ? GunClient.aim() : 0, kick = own ? GunClient.kick() : 0, open = own ? GunClient.open() : 0, slide = own ? GunClient.slide() : 1;
        float turn = own ? GunClient.turn() : BulldogItem.cur(drum);
        int coming = own ? GunClient.coming() : -1;
        var rt = RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + name + "_mesh.skin")));
        ps.pushPose();
        ps.translate(0.5f, 0.5f, 0.5f);                                    // the item box starts in its corner, the mesh in the hand
        if (own) {
            float side = ctx.leftHand() ? 1 : -1;
            ps.translate(side * 0.548f * aim, 0.094f * aim, 0.10f * aim);     // up to the eye
            ps.translate(side * 0.16f * open, -0.06f * open, 0.04f * open); ps.mulPose(new Quaternionf().rotationXYZ(0.50f * open, -side * 0.45f * open, side * 0.30f * open));   // muzzle up and across to load it
            ps.translate(0, 0.012f * kick, 0.085f * kick); ps.mulPose(new Quaternionf().rotationX(0.16f * kick));
        }
        ObjMesh.Part cyl = mesh.get("drum");
        for (ObjMesh.Part p : mesh.parts.values()) {
            String n = p.name;
            float r = 1, g = 1, b = 1;
            ps.pushPose();
            if (n.equals("drum")) about(ps, p.pivot, p.axis, (float) Math.toRadians(-60 * turn));
            else if (n.startsWith("round_")) {
                int i = n.charAt(6) - '0', kind = BulldogItem.at(drum, i);
                if (kind == 0) { ps.popPose(); continue; }
                float[] t = TINT[Math.min(kind, GrenadeEntity.KINDS)]; r = t[0]; g = t[1]; b = t[2];
                if (cyl != null) about(ps, cyl.pivot, cyl.axis, (float) Math.toRadians(-60 * turn));
                if (i == coming) ps.translate(0, 0, -0.17f * (1 - slide));                    // on its way into the chamber
            }
            else if (n.equals("front")) about(ps, p.pivot, p.axis, (float) Math.toRadians(100 * open));
            else if (n.equals("sight")) about(ps, p.pivot, p.axis, (float) Math.toRadians(-90 * (1 - aim)));
            float fr = r, fg = g, fb = b;
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, fr, fg, fb, 1f));
            ps.popPose();
        }
        ps.popPose();
    }

    @Override
    public void getExtents(Consumer<Vector3fc> out) {
        for (int i = 0; i < 8; i++) out.accept(new Vector3f((i & 1) == 0 ? 0.3f : 0.7f, (i & 2) == 0 ? 0.3f : 0.9f, (i & 4) == 0 ? 0.1f : 0.95f));
    }
}
