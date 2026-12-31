package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.entity.ShellEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Vector3f;

/** A glowing streak along the line of flight. */
public class ShellRenderer extends EntityRenderer<ShellEntity, ShellRenderer.Streak> {
    public static class Streak extends EntityRenderState { public final Vector3f dir = new Vector3f(); public int kind; public float len; public ShellEntity.Body body; }

    /** Longest streak in blocks, and half its thickness. */
    private static float length(int k) {
        return switch (k) {
            case ShellEntity.MG, ShellEntity.CANNON -> 3; case ShellEntity.HMG -> 5; case ShellEntity.DART -> 5; case ShellEntity.WARHEAD -> 34; case ShellEntity.THERMO, ShellEntity.SAM, ShellEntity.TAMIR -> 4; case ShellEntity.SAM4, ShellEntity.MOSKIT -> 8; case ShellEntity.FLAK -> 4;
            case ShellEntity.JAVELIN, ShellEntity.ROCKET, ShellEntity.ATGM -> 2; case ShellEntity.AP152 -> 11; case ShellEntity.SLUG -> 15; case ShellEntity.GAU, ShellEntity.AGM -> 5; default -> 7;
        };
    }
    private static float width(int k) {
        return switch (k) {
            case ShellEntity.MG -> 0.025f; case ShellEntity.GAU -> 0.07f; case ShellEntity.HMG -> 0.035f; case ShellEntity.CANNON, ShellEntity.DART -> 0.05f; case ShellEntity.WARHEAD -> 0.55f; case ShellEntity.THERMO -> 0.22f;
            case ShellEntity.SAM, ShellEntity.TAMIR -> 0.13f; case ShellEntity.SAM4 -> 0.28f; case ShellEntity.MOSKIT -> 0.40f; case ShellEntity.CRUISE -> 0.20f; case ShellEntity.SLUG -> 0.075f; case ShellEntity.FLAK -> 0.06f; case ShellEntity.HESH -> 0.20f; case ShellEntity.GMLRS, ShellEntity.ATACMS -> 0.30f; case ShellEntity.JAVELIN, ShellEntity.ROCKET, ShellEntity.ATGM, ShellEntity.AP152, ShellEntity.HE152 -> 0.14f; default -> 0.09f;
        };
    }

    public ShellRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public Streak createRenderState() { return new Streak(); }

    @Override
    public void extractRenderState(ShellEntity e, Streak s, float pt) {
        super.extractRenderState(e, s, pt);
        var v = e.flight();
        s.kind = e.kind(); s.body = e.body();
        s.len = (float) Math.min(v.length() * (s.kind == ShellEntity.WARHEAD ? 2 : 1) * Math.min(1, (e.tickCount + pt) / 2f), length(s.kind));
        s.dir.set((float) v.x, (float) v.y, (float) v.z).normalize();
    }

    private static com.monolith.f35b.client.mesh.ObjMesh stores, sams;
    private static final net.minecraft.resources.Identifier SAMS = com.monolith.f35b.MonolithF35B.id("textures/entity/sams_mesh.skin");
    /** The missile itself, its flame behind it. */
    private static void body(Streak s, PoseStack pose, SubmitNodeCollector out) {
        if (sams == null) sams = com.monolith.f35b.client.mesh.ObjMesh.load(com.monolith.f35b.MonolithF35B.id("meshes/sams.obj"), com.monolith.f35b.MonolithF35B.id("meshes/sams_parts.json"));
        var p = sams.get(s.body.part()); if (p == null) return; int light = s.lightCoords;
        pose.pushPose(); pose.mulPose(new org.joml.Quaternionf().rotationTo(0, 0, -1, s.dir.x, s.dir.y, s.dir.z));
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(SAMS)), (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)); pose.popPose();
        pose.translate(-s.dir.x * s.body.half(), -s.dir.y * s.body.half(), -s.dir.z * s.body.half());
    }
    private static final net.minecraft.resources.Identifier SKIN = com.monolith.f35b.MonolithF35B.id("textures/entity/stores_mesh.skin");

    /** Bombs and guided missiles are big enough to be seen as what they are. */
    private static boolean store(Streak s, PoseStack pose, SubmitNodeCollector out) {
        String n = switch (s.kind) { case ShellEntity.MK82 -> "mk82"; case ShellEntity.GBU -> "gbu"; case ShellEntity.MOP -> "mop"; case ShellEntity.AGM -> "agm"; case ShellEntity.FAB -> "fab"; case ShellEntity.FOAB -> "foab"; case ShellEntity.CRUISE -> "kh101"; case ShellEntity.TORPEDO -> "torpedo"; default -> null; };
        if (n == null) return false;
        if (stores == null) stores = com.monolith.f35b.client.mesh.ObjMesh.load(com.monolith.f35b.MonolithF35B.id("meshes/stores.obj"), com.monolith.f35b.MonolithF35B.id("meshes/stores_parts.json"));
        var p = stores.get(n);
        if (p == null) return true;
        pose.pushPose();
        pose.mulPose(new org.joml.Quaternionf().rotationTo(0, 0, -1, s.dir.x, s.dir.y, s.dir.z));
        int light = s.lightCoords;
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(SKIN)), (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        pose.popPose();
        return s.kind != ShellEntity.AGM && s.kind != ShellEntity.CRUISE;                                        // the missile keeps its flame
    }

    @Override
    public void submit(Streak s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        boolean own = s.body != null && s.body.half() > 0; if (own) { pose.pushPose(); body(s, pose, out); streak(s, pose, out); pose.popPose(); return; }
        if (store(s, pose, out)) return;
        streak(s, pose, out);
    }
    private static void streak(Streak s, PoseStack pose, SubmitNodeCollector out) {
        float w = width(s.kind), g = s.kind == ShellEntity.AP || s.kind == ShellEntity.DART ? 0.35f : 0.62f, b = s.kind == ShellEntity.AP ? 0.20f : s.kind == ShellEntity.AP152 || s.kind == ShellEntity.SLUG ? 1f : 0.25f;
        Vector3f a = new Vector3f(s.dir).cross(0, 1, 0).normalize(w), c = new Vector3f(s.dir).cross(a).normalize(w), t = new Vector3f(s.dir).mul(-s.len);
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buf) -> {
            for (Vector3f q : new Vector3f[]{a, c}) for (int k = 0; k < 2; k++) {        // both windings: seen from either side
                float m = k == 0 ? 1 : -1;
                buf.addVertex(p, q.x * m, q.y * m, q.z * m).setColor(1f, g + 0.3f, b + 0.3f, 1f);
                buf.addVertex(p, -q.x * m, -q.y * m, -q.z * m).setColor(1f, g + 0.3f, b + 0.3f, 1f);
                buf.addVertex(p, t.x - q.x * m * 0.2f, t.y - q.y * m * 0.2f, t.z - q.z * m * 0.2f).setColor(1f, g, b, 0f);
                buf.addVertex(p, t.x + q.x * m * 0.2f, t.y + q.y * m * 0.2f, t.z + q.z * m * 0.2f).setColor(1f, g, b, 0f);
            }
        });
    }
}
