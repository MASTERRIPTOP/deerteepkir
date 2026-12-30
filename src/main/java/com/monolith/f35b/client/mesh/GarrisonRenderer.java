package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.GarrisonEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** Flagpole, sandbags, radio, and a cloth that waves. Blue for friends, red for the enemy. */
public class GarrisonRenderer extends EntityRenderer<GarrisonEntity, GarrisonRenderer.State> {
    private final Identifier tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/flag_mesh.skin"));
    private ObjMesh mesh;

    public GarrisonRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.8f; }
    public static class State extends EntityRenderState { public float yaw, time, drop; public boolean hostile; public int flag; public Identifier own; }

    @Override public State createRenderState() { return new State(); }
    @Override
    public void extractRenderState(GarrisonEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.yaw = e.getYRot(); s.time = e.tickCount + pt; s.hostile = e.hostile(); s.flag = com.monolith.f35b.suit.Look.FLAGS.indexOf(e.flag()); s.own = e.flag().equals(com.monolith.f35b.suit.Look.CUSTOM) ? com.monolith.f35b.client.suit.Chevrons.texture(e.getAttached(com.monolith.f35b.suit.Look.BANNER)) : null;
        if (e.tickCount % 40 == 1 || e.room < 0) {                         // indoors the pole ends under the ceiling
            e.room = 4.5f;
            for (int i = 1; i <= 4; i++) if (!e.level().getBlockState(e.blockPosition().above(i)).getCollisionShape(e.level(), e.blockPosition().above(i)).isEmpty()) { e.room = i - 0.05f; break; }
        }
        s.drop = Math.max(0, 4.4f - Math.max(2.4f, e.room));
    }
    @Override protected AABB getBoundingBoxForCulling(GarrisonEntity e) { return e.getBoundingBox().inflate(2, 2.5, 2); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (mesh == null) mesh = ObjMesh.load(MonolithF35B.id("meshes/flag.obj"), MonolithF35B.id("meshes/flag_parts.json"));
        if (mesh.parts.isEmpty()) return;
        RenderType rt = RenderTypes.entityCutoutNoCull(tex);
        int light = s.lightCoords;
        float drop = s.drop;
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotationY((180 - s.yaw) * Mth.DEG_TO_RAD));
        ObjMesh.Part base = mesh.get("base"), cloth = mesh.get("cloth");
        out.submitCustomGeometry(ps, rt, (p, buf) -> {
            for (int i = 0, n = base.pos.length / 3; i < n; i++) {
                float y = base.pos[i * 3 + 1];
                buf.addVertex(p, base.pos[i * 3], y > 2.2f ? y - drop : y, base.pos[i * 3 + 2]).setColor(1f, 1f, 1f, 1f).setUv(base.uv[i * 2], base.uv[i * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, base.nrm[i * 3], base.nrm[i * 3 + 1], base.nrm[i * 3 + 2]);
            }
        });
        cloth(ps, out, rt, cloth, light, s.time, drop, s.own, s.flag, s.hostile);
        ps.popPose();
    }

    /** The cloth alone, waving, its staff side at the origin and its top at four metres: of a country, with a picture of its own, or plain. */
    public static void cloth(PoseStack ps, SubmitNodeCollector out, RenderType rt, ObjMesh.Part cloth, int light, float time, float drop, Identifier own, int flag, boolean hostile) {
        boolean pic = own != null; int f = pic ? 0 : flag, rows = f < 0 ? 0 : com.monolith.f35b.client.suit.Marks.ROWS[f];                // the country of the men below
        float t = time * 0.19f, r = f >= 0 ? 1 : hostile ? 0.92f : 0.36f, g = f >= 0 ? 1 : hostile ? 0.24f : 0.62f, b = f >= 0 ? 1 : hostile ? 0.20f : 0.98f;
        out.submitCustomGeometry(ps, f < 0 ? rt : RenderTypes.entityCutoutNoCull(pic ? own : com.monolith.f35b.client.suit.Marks.SHEET), (p, buf) -> {
            for (int i = 0, n = cloth.pos.length / 3; i < n; i++) {
                float x = cloth.pos[i * 3], y = cloth.pos[i * 3 + 1], a = x * 4.4f - t + y * 0.6f, k = 0.15f * Math.min(1, x * 0.9f);
                float z = cloth.pos[i * 3 + 2] + k * Mth.sin(a), slope = 4.4f * k * Mth.cos(a), side = cloth.nrm[i * 3 + 2] > 0 ? 1 : -1, l = Mth.sqrt(1 + slope * slope);
                buf.addVertex(p, x * (1 - 0.03f * Math.abs(slope)), y - drop - 0.05f * x * x, z).setColor(r, g, b, 1f).setUv(f < 0 ? cloth.uv[i * 2] : pic ? (x - 0.03f) / 1.62f : (f % 8 * 12 + 1.02f + (x - 0.03f) / 1.62f * 9.96f) / com.monolith.f35b.client.suit.Marks.SW, f < 0 ? cloth.uv[i * 2 + 1] : pic ? (4.12f - y) / 1.02f : (com.monolith.f35b.client.suit.Marks.v(f) + 1.02f + (4.12f - y) / 1.02f * (rows - 0.04f)) / com.monolith.f35b.client.suit.Marks.SH)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(p, -slope / l * side, 0.35f, side / l);
            }
        });
    }
}
