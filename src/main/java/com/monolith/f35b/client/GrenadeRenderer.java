package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.GunItem;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.entity.GrenadeEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A grenade in flight: the same one that sat in the cylinder, nose first, spinning. A thrown block of C-4 flies here too. */
public class GrenadeRenderer extends EntityRenderer<GrenadeEntity, GrenadeRenderer.Flight> {
    public static class Flight extends EntityRenderState { public final Vector3f dir = new Vector3f(0, 0, -1); public int kind; public float spin; }
    private static ObjMesh mesh;
    public GrenadeRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public Flight createRenderState() { return new Flight(); }
    @Override
    public void extractRenderState(GrenadeEntity e, Flight s, float pt) {
        super.extractRenderState(e, s, pt);
        var v = e.velocity();
        s.kind = e.kind(); s.spin = (e.tickCount + pt) * 1.9f;
        if (v.lengthSqr() > 1e-6) s.dir.set((float) v.x, (float) v.y, (float) v.z).normalize();
    }
    @Override
    public void submit(Flight s, PoseStack pose, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.kind == GrenadeEntity.C4) {                                // a block of C-4 thrown by hand, turning over as it goes
            pose.pushPose();
            pose.mulPose(new Quaternionf().rotationTo(0, 0, -1, s.dir.x, s.dir.y, s.dir.z));
            pose.mulPose(new Quaternionf().rotationX(s.spin * 0.35f));
            pose.translate(0, -0.045f, 0);
            ChargeRenderer.brick(pose, out, s.lightCoords, false, false);
            pose.popPose();
            return;
        }
        if (mesh == null) mesh = GunItem.mesh("bulldog");
        ObjMesh.Part p = mesh.get("round_0");
        if (p == null) return;
        float[] t = GunItem.TINT[Math.max(0, Math.min(s.kind, GrenadeEntity.KINDS))];
        int light = s.lightCoords;
        pose.pushPose();
        pose.mulPose(new Quaternionf().rotationTo(0, 0, -1, s.dir.x, s.dir.y, s.dir.z));
        pose.mulPose(new Quaternionf().rotationZ(s.spin));
        pose.scale(1.6f, 1.6f, 1.6f);                                   // a little larger than life, or nobody would see it go
        pose.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
        out.submitCustomGeometry(pose, RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/bulldog_mesh.skin"))), (po, buf) -> p.emit(po, buf, light, t[0], t[1], t[2], 1f));
        pose.popPose();
    }
}
