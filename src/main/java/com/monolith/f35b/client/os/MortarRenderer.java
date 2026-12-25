package com.monolith.f35b.client.os;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.mesh.RigRenderer;
import com.monolith.f35b.entity.MortarEntity;
import com.monolith.f35b.physics.V3;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** The tube leans, the legs follow the collar and keep their feet on the ground. */
public final class MortarRenderer extends EntityRenderer<MortarEntity, MortarRenderer.State> {
    public static final class State extends EntityRenderState { float az, el, kick; boolean heavy; }
    private static final float P = 0.12f;
    public MortarRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(MortarEntity e) { return e.getBoundingBox().inflate(1.2); }
    @Override public void extractRenderState(MortarEntity e, State s, float pt) { super.extractRenderState(e, s, pt); s.az = e.azOld + (e.az - e.azOld) * pt; s.el = Mth.lerp(pt, e.elOld, e.el); s.kick = Mth.lerp(pt, e.kickOld, e.kick); s.heavy = e.heavy(); }
    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        String id = s.heavy ? "mortar120" : "mortar82"; ObjMesh mesh = RigRenderer.mesh(id); RenderType rt = RenderTypes.entityCutoutNoCull(RigRenderer.texture(id)); float k = s.heavy ? 1.38f : 1, L = (s.heavy ? 1.72f : 1.22f) * 0.66f, leg = s.heavy ? 1.52f : 1.10f, push = s.kick * 0.07f * k;
        ps.pushPose(); ps.mulPose(new Quaternionf().rotateY(s.az));
        for (ObjMesh.Part p : mesh.parts.values()) {
            ps.pushPose(); float l = L - push, cy = P + l * Mth.sin(s.el), cz = l * Mth.cos(s.el);
            if (p.name.equals("tube")) { ps.translate(0, P, 0); ps.mulPose(new Quaternionf().rotateX((float) Math.PI / 2 - s.el)); ps.translate(0, -P - push, 0); }
            else if (p.name.equals("legs")) { ps.translate(0, cy, cz); ps.mulPose(new Quaternionf().rotateX(-(float) Math.acos(Mth.clamp(cy / leg, 0, 1)))); }
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, s.lightCoords, 1f, 1f, 1f, 1f)); ps.popPose();
        }
        ps.popPose();
    }
    static void shot(MortarEntity e) {
        V3 b = e.bore(), m = new V3(e.getX(), e.getY() + P, e.getZ()).add(b.mul(e.tube())); var l = e.level(); var r = e.getRandom(); l.playLocalSound(e.getX(), e.getY() + 1, e.getZ(), MonolithF35B.SND_MORTAR, SoundSource.BLOCKS, e.heavy() ? 1f : 0.8f, e.heavy() ? 0.8f : 1.15f, false);
        for (int i = 0; i < 14; i++) l.addParticle(Fx.FLAME, m.x, m.y, m.z, b.x * 0.25 + r.nextGaussian() * 0.03, b.y * 0.3 + r.nextGaussian() * 0.03, b.z * 0.25 + r.nextGaussian() * 0.03);
        for (int i = 0; i < 12; i++) l.addParticle(Fx.LARGE_SMOKE, m.x, m.y, m.z, b.x * 0.12 + r.nextGaussian() * 0.03, b.y * 0.14 + r.nextGaussian() * 0.02, b.z * 0.12 + r.nextGaussian() * 0.03);
        for (int i = 0; i < 16; i++) { double a = i * Math.PI / 8; l.addParticle(Fx.SMOKE, e.getX() + Math.cos(a) * 0.5, e.getY() + 0.05, e.getZ() + Math.sin(a) * 0.5, Math.cos(a) * 0.09, 0.01, Math.sin(a) * 0.09); }
    }
}
