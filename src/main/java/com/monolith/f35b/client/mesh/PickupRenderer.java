package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.entity.PickupEntity.*;

/** The truck, its doors and lamps, and the real players in their real skins on the seats. */
public class PickupRenderer extends EntityRenderer<PickupEntity, PickupRenderer.State> {
    private static final int BRIGHT = 0xF000F0;
    private static final String[] DOORS = {"door_fl", "door_fr", "door_rl", "door_rr"};
    private ObjMesh mesh;
    private Identifier tex;

    public PickupRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 1.5f; }

    /** Somebody on board: his own render state, where he is, how he sits. */

    public static class State extends EntityRenderState {
        /** The repair complex: 0 folded .. 1 at work; the patient in the frame of the mesh; where the crane looks. */
        public float work, crane;
        public Vector3f bed;
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[COUNT];
        public Pickup.Spec spec = Pickup.V9;
        /** The camera sits in the cab: no tinted panes in front of the eyes. */
        public boolean inside;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public Live live;
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(PickupEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        s.spec = e.spec;
        shadowRadius = (float) (e.spec.half * 1.5);
        for (int i = 0; i < COUNT; i++) s.v[i] = i >= LIGHTS ? e.vis[i] : e.vis(i, pt);
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.player != null && mc.player.getVehicle() == e && mc.options.getCameraType().isFirstPerson();
        s.inside = mine && e.eye == 0;
        s.work = smooth(Mth.lerp(pt, e.workOld, e.work));
        if (e.bedside != null) {
            Vector3f d = new Vector3f((float) (e.bedside.x - Mth.lerp(pt, e.xo, e.getX())), (float) (e.bedside.y - Mth.lerp(pt, e.yo, e.getY())), (float) (e.bedside.z - Mth.lerp(pt, e.zo, e.getZ())));
            s.bed = new Quaternionf(s.q).conjugate().transform(d).add(0, (float) e.spec.cg, 0);
            s.crane = (float) Math.atan2(-s.bed.x, -s.bed.z + 2.75f);
        }
        s.live = Gauges.of(e, s.q, s.v, pt);
        CabinMesh cabin = CabinMesh.of(e.spec.id);
        for (Entity p : e.getPassengers()) {
            int i = e.seatOf(p);
            if (i < 0) continue;
            Pickup.Seat seat = e.spec.seats[i];
            boolean stands = seat.kind() == Pickup.GUNNER;
            float az = stands ? s.v[AZ] : (float) seat.yaw(), k = stands ? 0.90f : 0.86f;
            V3 at = e.seatSpot(i, s.v[AZ]);
            Vector3f right = null, left = null;
            if (stands && mesh != null && mesh.get("gun") != null) { right = grip(e, s.v, 0.09f); left = grip(e, s.v, -0.09f); }
            else if (i == 0 && cabin != null && !cabin.crew.isEmpty()) { right = cabin.held(cabin.crew.get(0).right(), s.live); left = cabin.held(cabin.crew.get(0).left(), s.live); }
            String hat = p instanceof SoldierEntity || seat.kind() == Pickup.BED || e.spec == Pickup.V9 ? null : "truck";
            Crew.Rider r = Crew.one(p, s.q, new Vector3f((float) at.x, (float) at.y + (stands ? 1.62f * k : 0.789f), (float) at.z), az, k, hat, right, left, p instanceof SoldierEntity && stands ? new float[]{0, -s.v[EL] * Mth.RAD_TO_DEG} : null, s.inside, !stands, stands || i == 0, pt);
            if (r != null) s.riders.add(r);
        }
    }

    /** One of the two handles of the machine gun, on the hull. */
    private Vector3f grip(PickupEntity e, float[] v, float x) {
        Vector3f m = mesh.get("mount").pivot, g = mesh.get("gun").pivot;
        return new Vector3f(x, 0.02f, 0.46f).rotateX(v[EL]).add(g).sub(m).rotateY(v[AZ]).add(m);
    }

    @Override protected AABB getBoundingBoxForCulling(PickupEntity e) { return e.getBoundingBox().inflate(e.work > 0 ? 28 : 3, e.work > 0 ? 8 : 2, e.work > 0 ? 28 : 3); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (mesh == null) { mesh = ObjMesh.load(MonolithF35B.id("meshes/" + s.spec.id + ".obj"), MonolithF35B.id("meshes/" + s.spec.id + "_parts.json")); tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + s.spec.id + "_mesh.skin")); }
        if (mesh.parts.isEmpty()) return;
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = RenderTypes.entityCutoutNoCull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex)), glass = RenderTypes.entityTranslucent(tex);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -s.spec.cg, 0f);
        CabinMesh cabin = CabinMesh.of(s.spec.id);
        if (cabin != null) Cabin.draw(cabin, ps, out, s.live, light, Cabin.away(cabin, s, s.q, (float) s.spec.cg, cam));
        Crew.draw(s.riders, ps, out, cam);
        for (int pass = 0; pass < 2; pass++) for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            if (clear != (pass == 1) || clear && s.inside) continue;                              // glass last, so that the people behind it stay visible
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (n.equals("wheel") || n.equals("cap")) continue;
            ps.pushPose();
            int glow = light;
            float dim = 1f;
            switch (n) {
                case "headlight" -> { if (v[LIGHTS] > 0.5f) glow = BRIGHT; }
                case "taillight" -> { boolean on = v[BRAKE] > 0.5f; if (on || v[LIGHTS] > 0.5f) glow = BRIGHT; dim = on ? 1f : v[LIGHTS] > 0.5f ? 0.7f : 0.85f; }
                case "tailgate" -> about(ps, p.pivot, 1, 0, 0, 1.52f * smooth(v[GATE]));
                case "crane" -> about(ps, p.pivot, 0, 1, 0, s.crane * s.work);
                case "boom" -> { about(ps, mesh.get("crane").pivot, 0, 1, 0, s.crane * s.work); about(ps, p.pivot, 1, 0, 0, 0.55f * s.work + 0.05f * Mth.sin(s.ageInTicks * 0.05f) * s.work); }
                case "arma_l", "arma_r", "armb_l", "armb_r", "armc_l", "armc_r", "spark_l", "spark_r" -> {
                    char d = n.charAt(n.length() - 1); float sg = d == 'l' ? 1 : -1, t = s.ageInTicks * 0.07f + sg;
                    if (n.startsWith("spark")) { if (s.work < 0.5f || Mth.sin(s.ageInTicks * 2.3f + sg * 2) < 0.1f) { ps.popPose(); continue; } glow = BRIGHT; }
                    about(ps, mesh.get("arma_" + d).pivot, 0, 1, 0, s.work * (sg * 0.9f + 0.45f * Mth.sin(t)));
                    if (n.charAt(3) != 'a') about(ps, mesh.get("armb_" + d).pivot, 1, 0, 0, s.work * (0.45f + 0.22f * Mth.sin(t * 1.3f)));
                    if (n.charAt(3) == 'c' || n.startsWith("spark")) about(ps, mesh.get("armc_" + d).pivot, 1, 0, 0, s.work * (0.35f + 0.30f * Mth.cos(t * 1.7f)));
                }
                case "drone_0", "drone_1" -> {
                    if (s.bed == null || s.work <= 0) break;
                    float k = smooth(s.work), a = s.ageInTicks * 0.045f + (n.endsWith("1") ? Mth.PI : 0);
                    ps.translate((s.bed.x + 2.4f * Mth.cos(a) - p.pivot.x) * k, (s.bed.y + 2.4f + 0.25f * Mth.sin(a * 3) - p.pivot.y) * k + 1.6f * Mth.sin(Mth.PI * k), (s.bed.z + 2.4f * Mth.sin(a) - p.pivot.z) * k);
                    about(ps, p.pivot, 0, 1, 0, -a);
                }
                case "swheel" -> about(ps, p.pivot, p.axis.x, p.axis.y, p.axis.z, v[STEER] * (s.spec.mass < 800 ? 1f : 5.5f));
                case "mount" -> about(ps, p.pivot, 0, 1, 0, v[AZ]);
                case "gun" -> { about(ps, mesh.get("mount").pivot, 0, 1, 0, v[AZ]); about(ps, p.pivot, 1, 0, 0, v[EL]); }
                default -> { for (int d = 0; d < 4; d++) if (n.equals(DOORS[d])) about(ps, p.pivot, 0, 1, 0, (d % 2 == 0 ? -1.12f : 1.12f) * smooth(v[DOOR + d])); }
            }
            int lit = glow; float c = dim, red = n.equals("taillight") && glow == BRIGHT ? 1f : c;
            boolean hot = n.equals("taillight") && v[BRAKE] > 0.5f;
            out.submitCustomGeometry(ps, clear ? glass : solid, (po, buf) -> { p.emit(po, buf, lit, red, c, c, 1f); if (hot) p.emit(po, buf, lit, 1f, 1f, 1f, 1f); }); if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, lit);
            ps.popPose();
        }
        ObjMesh.Part wheel = mesh.get("wheel"), cap = mesh.get("cap");
        for (int i = 0; i < s.spec.axles.length * 2; i++) {
            boolean left = i % 2 == 0;
            float a = -v[ROLL];
            ps.pushPose();
            ps.translate((left ? -1 : 1) * (float) s.spec.tx, (float) s.spec.R + v[WHEEL + i], (float) s.spec.axles[i / 2]);
            if (i < 2 * s.spec.steered) ps.mulPose(new Quaternionf().rotateY(i < 2 ? v[STEER] : v[STEER] * 0.6f));
            out.submitCustomGeometry(ps, solid, (po, buf) -> wheel.emitAt(po, buf, light, left, Mth.cos(a), Mth.sin(a), 0, 0, 0));
            ps.popPose();
        }
        if (cap != null && v[AMMO] > 0) {
            ps.pushPose();
            about(ps, mesh.get("mount").pivot, 0, 1, 0, v[AZ]);
            about(ps, mesh.get("gun").pivot, 1, 0, 0, v[EL]);
            int spent = 20 - Math.round(v[AMMO]);
            out.submitCustomGeometry(ps, solid, (po, buf) -> { for (int i = Math.max(0, spent); i < 20; i++) cap.emitAt(po, buf, light, false, 1, 0, (float) Pickup.TUBES[i][0], (float) (s.spec.hingeY + Pickup.TUBES[i][1]), (float) (s.spec.pivotZ - 0.74)); });
            ps.popPose();
        }
        ps.popPose();
    }

    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
