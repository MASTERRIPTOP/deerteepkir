package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.oil.PlantEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;

/** The nodding pump and the refinery. The rods of the pump are worked out from the crank, so everything stays hinged together. */
public class PlantRenderer extends EntityRenderer<PlantEntity, PlantRenderer.State> {
    public static class State extends EntityRenderState { public float yaw, turn, busy; public boolean refinery; }
    /** Hinge of the beam, middle of the crank, its pin, the back end of the beam, the length of the pitman. */
    private static final double OY = 3.14, CY = 1.12, CZ = 1.75, PIN = 0.55, BACK = 1.90, ROD = 2.0;

    public PlantRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(PlantEntity e) { return e.getBoundingBox().inflate(1.5); }
    @Override
    public void extractRenderState(PlantEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.yaw = e.getYRot(); s.turn = Mth.lerp(pt, e.clockOld, e.clock); s.busy = e.busy; s.refinery = e.refinery();
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        String id = s.refinery ? "refinery" : "pumpjack";
        ObjMesh mesh = RigRenderer.mesh(id);
        RenderType rt = com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture(id));
        // the pin goes round, the beam follows at the distance of the pitman
        double py = CY + PIN * Math.cos(s.turn), pz = CZ + PIN * Math.sin(s.turn), lo = -0.6, hi = 0.6;
        for (int i = 0; i < 18; i++) { double a = (lo + hi) / 2; if (Math.hypot(OY - BACK * Math.sin(a) - py, BACK * Math.cos(a) - pz) > ROD) lo = a; else hi = a; }
        double beam = (lo + hi) / 2, ey = OY - BACK * Math.sin(beam), ez = BACK * Math.cos(beam);
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY(-s.yaw * Mth.DEG_TO_RAD));
        for (ObjMesh.Part p : mesh.parts.values()) {
            int light = p.name.equals("glow") ? s.busy > 0.4f ? 0xF000F0 : s.lightCoords : p.name.equals("screen") ? 0xF000F0 : s.lightCoords;
            ps.pushPose();
            switch (p.name) {
                case "beam" -> about(ps, 0, OY, 0, (float) beam);
                case "crank" -> about(ps, 0, CY, CZ, s.turn);
                case "pitman" -> { ps.translate(0, py, pz); ps.mulPose(new Quaternionf().rotateX((float) Math.atan2(ez - pz, ey - py))); }
                case "rod" -> ps.translate(0, 2.15 * Math.sin(beam), 0);
                default -> { }
            }
            out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
            ps.popPose();
        }
        ps.popPose();
    }
    private static void about(PoseStack ps, double x, double y, double z, float a) { ps.translate(x, y, z); ps.mulPose(new Quaternionf().rotateX(a)); ps.translate(-x, -y, -z); }
}
