package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.util.Set;

/** Burnt hulls are drawn by the renderers of the living vehicles, with soot on and the lost parts left out; loose pieces straight from the mesh. */
public class WreckRenderer extends EntityRenderer<WreckEntity, WreckRenderer.State> {
    public static class State extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public String kind = "", part = "";
        public ObjMesh.Look look;
        public EntityRenderState inner;
    }

    public WreckRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0.6f; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(WreckEntity e) { return e.getBoundingBox().inflate(e.hull() ? 9 : 5); }

    @Override
    public void extractRenderState(WreckEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        Quat q = Quat.slerp(e.prevQ, e.body.q, pt);
        s.q = new Quaternionf((float) q.x, (float) q.y, (float) q.z, (float) q.w);
        s.kind = e.kind(); s.part = e.part();
        float age = e.tickCount + pt;
        s.look = new ObjMesh.Look(Set.of(e.gone().split(",")), Mth.lerp(Mth.clamp(age / (e.hull() ? 30f : 50f), 0, 1), 0.85f, e.hull() ? 0.24f : 0.36f));
        s.inner = null;
        if (!e.hull() || s.kind.isEmpty()) return;
        if (e.ghost == null) {
            e.ghost = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(s.kind)).create(e.level(), EntitySpawnReason.LOAD);
            if (e.ghost == null) return;
        }
        e.ghost.setPos(e.getPosition(pt));
        e.ghost.setOldPosAndRot();
        ((Heavy) e.ghost).thaw(e.vis(), e.prevQ, e.body.q);
        s.inner = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(e.ghost, pt);
        ((com.monolith.f35b.client.suit.Liveries.Has) s.inner).monolith$coat(((com.monolith.f35b.client.suit.Liveries.Has) s).monolith$coat());
        s.inner.lightCoords = s.lightCoords;
        s.inner.shadowPieces.clear();
        s.inner.nameTag = null;
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.inner != null) { Minecraft.getInstance().getEntityRenderDispatcher().submit(s.inner, cam, 0, 0, 0, ps, (SubmitNodeCollector) sooty(out, s.look, SubmitNodeCollector.class)); return; }
        Breakup.Chunk c = Breakup.chunk(s.kind, s.part);
        if (c == null) return;
        ObjMesh m = RigRenderer.mesh(s.kind);
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType rt = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(m, RigRenderer.texture(s.kind)));
        V3 mid = c.middle();
        int light = s.lightCoords;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate((float) -mid.x, (float) -mid.y, (float) -mid.z);
        for (String n : c.parts()) {
            ObjMesh.Part p = m.get(n);
            if (p == null) continue;
            ObjMesh.Look k = s.look;
            out.submitCustomGeometry(ps, rt, (po, buf) -> { ObjMesh.look = k; try { p.emit(po, buf, light, 1f, 1f, 1f, 1f); } finally { ObjMesh.look = null; } });
        }
        ps.popPose();
    }

    /** Hands everything on; geometry is wrapped so that the mesh knows, when its turn comes, that it has burnt. */
    static Object sooty(Object to, ObjMesh.Look k, Class<?> as) {
        return Proxy.newProxyInstance(WreckRenderer.class.getClassLoader(), new Class<?>[]{as}, (self, method, a) -> {
            if (a != null && a.length == 3 && a[2] instanceof SubmitNodeCollector.CustomGeometryRenderer g) {
                SubmitNodeCollector.CustomGeometryRenderer dark = (po, buf) -> { ObjMesh.look = k; try { g.render(po, buf); } finally { ObjMesh.look = null; } };
                a = new Object[]{a[0], a[1], dark};
            }
            Object r;
            try { r = method.invoke(to, a); } catch (InvocationTargetException e) { throw e.getCause(); }
            // order(n) gives another collector to draw into
            return method.getReturnType().isInterface() && r != null && method.getReturnType().isAssignableFrom(SubmitNodeCollector.class) ? sooty(r, k, method.getReturnType()) : r;
        });
    }
}
