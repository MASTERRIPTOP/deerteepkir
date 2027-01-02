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
public class PickupRenderer extends EntityRenderer<PickupEntity, PickupRenderer.State> implements Aside.Warm {
    private static final int BRIGHT = 0xF000F0;
    private static final String[] DOORS = {"door_fl", "door_fr", "door_rl", "door_rr"};
    private ObjMesh mesh;
    private Identifier tex;
    private final net.minecraft.client.renderer.item.ItemModelResolver models;

    public PickupRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 1.5f; models = c.getItemModelResolver(); }
    private ObjMesh body(String id) {
        if (mesh == null) { tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + id + "_mesh.skin")); mesh = ObjMesh.later(id); }
        return mesh;
    }
    @Override public void warm(String id) { body(id); Aside.touch(tex); CabinMesh.of(id); }

    /** Somebody on board: his own render state, where he is, how he sits. */

    public static class State extends EntityRenderState {
        /** Lamps that are shot out, see Glass. */
        public int dark;
        /** The repair complex: 0 folded .. 1 at work; the patient in the frame of the mesh; where the crane looks. */
        public float work, crane, lean;
        /** Pressing on in a turn, a bike lies over. */
        public Vector3f bed;
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[COUNT];
        public Pickup.Spec spec = Pickup.V9;
        /** The camera sits in the cab: no tinted panes in front of the eyes. */
        public boolean inside;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public Live live;
        /** What lies in the boot, and who; I am the one who lies there and look out through the gap. */
        public final BootView boot = new BootView();
        public boolean peep;
        /** I sit in it with the hatch shut: the room in place of the machine. */
        public com.monolith.f35b.client.cabin.Under.Room room;
    }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(PickupEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        s.spec = e.spec;
        shadowRadius = (float) (e.spec.half * 1.5);
        for (int i = 0; i < COUNT; i++) s.v[i] = i >= LIGHTS && (i < TOOL || i > BUCKET) ? e.vis[i] : e.vis(i, pt);
        s.dark = com.monolith.f35b.entity.Glass.dark(e);
        s.lean = e.spec.bike ? Mth.clamp((float) Math.atan(s.v[SPEED] * s.v[SPEED] * Math.tan(s.v[STEER]) / (e.spec.axles[1] - e.spec.axles[0]) / 9.81), -0.75f, 0.75f) : 0;
        Minecraft mc = Minecraft.getInstance();
        boolean mine = mc.player != null && mc.player.getVehicle() == e && mc.options.getCameraType().isFirstPerson();
        s.inside = mine && e.eye == 0;
        if (s.inside) s.lean = 0;
        s.work = smooth(Mth.lerp(pt, e.workOld, e.work));
        if (e.bedside != null) {
            Vector3f d = new Vector3f((float) (e.bedside.x - Mth.lerp(pt, e.xo, e.getX())), (float) (e.bedside.y - Mth.lerp(pt, e.yo, e.getY())), (float) (e.bedside.z - Mth.lerp(pt, e.zo, e.getZ())));
            s.bed = new Quaternionf(s.q).conjugate().transform(d).add(0, (float) e.spec.cg, 0);
            s.crane = (float) Math.atan2(-s.bed.x, -s.bed.z + 2.75f);
        }
        s.live = Gauges.of(e, s.q, s.v, pt);
        s.peep = mine && e.stowed(mc.player);
        s.boot.read(e, s.q, s.v[GATE], models, pt);
        s.room = mine ? com.monolith.f35b.client.cabin.Under.room(e, s.q, s.v, pt) : null;
        CabinMesh cabin = CabinMesh.of(e.spec.id);
        for (Entity p : e.getPassengers()) {
            int i = e.seatOf(p);
            if (i < 0) continue;
            Pickup.Seat seat = e.spec.seats[i];
            boolean stands = seat.kind() == Pickup.GUNNER;
            float az = stands ? s.v[AZ] : (float) seat.yaw() + (e.spec.role == Pickup.DIG ? s.v[AZ] : 0), k = stands ? 0.90f : 0.86f;
            V3 at = e.seatSpot(i, s.v[AZ]);
            Vector3f right = null, left = null;
            if (stands && mesh != null && mesh.get("gun") != null) { right = grip(e, s.v, 0.09f); left = grip(e, s.v, -0.09f); }
            else if (i == 0 && cabin != null && !cabin.crew.isEmpty()) { right = cabin.held(cabin.crew.get(0).right(), s.live); left = cabin.held(cabin.crew.get(0).left(), s.live); }
            String hat = p instanceof SoldierEntity || seat.kind() == Pickup.BED || e.spec == Pickup.V9 || BARE.contains(e.spec.id) ? null : "truck";
            // in the hatch of a carrier a man in a frame is wide and deep: down to the shoulders and back from the glass, or his plates stand before the windscreen
            boolean wide = i < 2 && seat.kind() != Pickup.BED && com.monolith.f35b.client.cabin.Under.hull(e) != null && p instanceof net.minecraft.world.entity.LivingEntity w && com.monolith.f35b.suit.Exo.of(w.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST)).body() != null;
            Vector3f eye = new Vector3f((float) at.x, (float) at.y + (stands ? 1.62f * k : 0.789f) - (wide ? 0.27f : 0), (float) at.z + (wide ? 0.17f : 0));
            if (wide && !stands) { right = new Vector3f(eye).add(0.24f, -1.15f, 0.08f); left = new Vector3f(eye).add(-0.24f, -1.15f, 0.08f); }         // and his arms hang down, or the iron on them comes through the roof
            Crew.Rider r = Crew.one(p, s.q, eye, az, k, hat, right, left, p instanceof SoldierEntity && stands ? new float[]{0, -s.v[EL] * Mth.RAD_TO_DEG} : null, s.inside, !stands, stands || i == 0, pt);
            if (r != null) s.riders.add(r);
        }
    }

    /** Nobody drives to the shops in a steel helmet. */
    private static final java.util.Set<String> BARE = java.util.Set.of("vega", "taxi", "patrol", "vihr", "bizon", "taiga", "baton", "marshrut", "pozharka", "kaplya", "granit", "dalny", "ulitka", "krot", "taran", "kovsh", "zhuravl", "pahar", "kolos");
    /** Closed cars: whoever sits in one does not see its wheels. At full lock or on a bump a tyre came up through the floor beside his feet. */
    private static final java.util.Set<String> CASED = java.util.Set.of("brdm2", "utes", "marshrut", "bizon", "vega", "taxi", "patrol", "vihr", "ulitka", "kaplya", "pozharka", "zhuravl", "vol", "angel", "baton", "taiga", "tigr", "humvee", "tayfun", "maxxpro", "bars", "kaban", "mamont", "sanitar");
    /** One of the two handles of the machine gun, on the hull. */
    private Vector3f grip(PickupEntity e, float[] v, float x) {
        Vector3f m = mesh.get("mount").pivot, g = mesh.get("gun").pivot;
        return new Vector3f(x, 0.02f, 0.46f).rotateX(v[EL]).add(g).sub(m).rotateY(v[AZ]).add(m);
    }

    @Override protected AABB getBoundingBoxForCulling(PickupEntity e) { boolean far = e.work > 0 || e.spec.arm != null || e.spec.role == Pickup.BRIDGE; return e.getBoundingBox().inflate(far ? 28 : 3, far ? 16 : 2, far ? 28 : 3); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        if (body(s.spec.id).parts.isEmpty()) return;
        if (s.room != null) { ps.pushPose(); ps.mulPose(s.q); com.monolith.f35b.client.cabin.Under.draw(s.room, mesh, 0, (float) s.spec.cg, ps, out, cam, s.lightCoords); ps.popPose(); return; }
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.inside), glass = Clear.glass(tex, s.inside);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        ps.translate(0f, (float) -s.spec.cg, 0f);
        if (s.lean != 0) ps.mulPose(new Quaternionf().rotateZ(s.lean));
        Pickup.Spec k = s.spec;
        CabinMesh cabin = CabinMesh.of(s.spec.id);
        if (cabin != null) Cabin.draw(cabin, ps, out, s.live, light, Cabin.away(cabin, s, s.q, (float) s.spec.cg, cam));
        Crew.draw(s.riders, ps, out, cam);
        s.boot.draw(ps, out, cam, light);
        for (int pass = 0; pass < 2; pass++) for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            if (clear != (pass == 1) || clear && s.inside && !GlassClient.broken()) continue;                              // glass last, so that the people behind it stay visible
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (COPIES.contains(n) || s.peep && BootView.LIDS.contains(n)) continue;
            if (n.equals("inside") && s.distanceToCameraSq * com.monolith.f35b.client.Sight.fov * com.monolith.f35b.client.Sight.fov > 1500) continue;      // seats and dashboard: from forty metres nobody makes them out
            ps.pushPose();
            int glow = light;
            float dim = 1f;
            switch (n) {
                case "headlight" -> { if (v[LIGHTS] > 0.5f) glow = BRIGHT; }
                case "taillight" -> { boolean on = v[BRAKE] > 0.5f; if (on || v[LIGHTS] > 0.5f) glow = BRIGHT; dim = on ? 1f : v[LIGHTS] > 0.5f ? 0.7f : 0.85f; }
                case "tailgate", "boot", "gate_l", "gate_r" -> BootView.lid(ps, clear && mesh.get(n) != null ? mesh.get(n) : p, smooth(v[GATE]));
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
                    float w = smooth(s.work), a = s.ageInTicks * 0.045f + (n.endsWith("1") ? Mth.PI : 0);
                    ps.translate((s.bed.x + 2.4f * Mth.cos(a) - p.pivot.x) * w, (s.bed.y + 2.4f + 0.25f * Mth.sin(a * 3) - p.pivot.y) * w + 1.6f * Mth.sin(Mth.PI * w), (s.bed.z + 2.4f * Mth.sin(a) - p.pivot.z) * w);
                    about(ps, p.pivot, 0, 1, 0, -a);
                }
                case "arm0", "arm1", "arm2" -> joint(ps, v, n.charAt(3) - '0');
                case "tele1", "tele2" -> { joint(ps, v, 0); ps.translate(0f, 0f, -(v[ARM] - (float) k.arm[2]) * (n.endsWith("1") ? 0.5f : 1f)); }
                case "hook", "cable" -> { V3 t = com.monolith.f35b.entity.Works.tipOf(k, v[AZ], v[EL], v[ARM]); ps.translate((float) t.x, (float) t.y - (n.equals("hook") ? v[BUCKET] : 0), (float) t.z); if (n.equals("cable")) ps.scale(1f, v[BUCKET], 1f); }
                case "tool" -> about(ps, p.pivot, 1, 0, 0, tool(k, v));
                case "bucket" -> { about(ps, mesh.get("tool").pivot, 1, 0, 0, tool(k, v)); about(ps, p.pivot, 1, 0, 0, -tool(k, v) * 0.85f - (k.role == Pickup.SCOOP ? 1.1f * smooth(Math.max(0, v[ARM] * 5 - 4)) : v[BUSY] > 0.5f && v[TOOL] < 0.2f ? 1.1f : 0)); }
                case "reel" -> { about(ps, mesh.get("tool").pivot, 1, 0, 0, tool(k, v)); about(ps, p.pivot, 1, 0, 0, s.ageInTicks * (v[BUSY] > 0.5f ? 0.32f : 0) * (k.role == Pickup.TRENCH ? 0.7f : -1f)); }
                case "span0" -> { if (v[TOOL] > 0.985f) { ps.popPose(); continue; } about(ps, p.pivot, 1, 0, 0, span(v[TOOL])); }
                case "span1" -> { if (v[TOOL] > 0.985f) { ps.popPose(); continue; } about(ps, mesh.get("span0").pivot, 1, 0, 0, span(v[TOOL])); about(ps, p.pivot, 1, 0, 0, Mth.PI * smooth((v[TOOL] - 0.25f) / 0.45f)); }
                case "ski_l", "ski_r" -> { ps.translate(0f, v[WHEEL + (n.endsWith("l") ? 0 : 1)], 0f); about(ps, p.pivot, 0, 1, 0, v[STEER]); }
                case "fork" -> about(ps, p.pivot, p.axis.x, p.axis.y, p.axis.z, v[STEER]);
                case "beacon_l", "beacon_r" -> { if (v[LIGHTS] > 1.5f) { boolean on = ((int) (s.ageInTicks / 3) % 8 < 4) == n.endsWith("l") && (int) (s.ageInTicks / 1.5f) % 2 == 0; glow = on ? BRIGHT : light; dim = on ? 1f : 0.45f; } else dim = 0.6f; }
                case "swheel" -> about(ps, p.pivot, p.axis.x, p.axis.y, p.axis.z, v[STEER] * (k.mass < 800 ? 1f : 5.5f));
                case "mount" -> about(ps, p.pivot, 0, 1, 0, v[AZ]);
                case "gun" -> { about(ps, mesh.get("mount").pivot, 0, 1, 0, v[AZ]); about(ps, p.pivot, 1, 0, 0, v[EL]); }
                default -> { for (int d = 0; d < 4; d++) if (n.equals(DOORS[d])) about(ps, p.pivot, 0, 1, 0, (d % 2 == 0 ? -1.12f : 1.12f) * smooth(v[DOOR + d])); }
            }
            int dark = clear || glow == light ? 0 : n.equals("headlight") ? s.dark & 3 : n.equals("taillight") ? s.dark >> 2 & 3 : 0;
            if (dark != 0) {                                                                                               // one of the two is shot out
                for (int d = 0; d < 2; d++) { ObjMesh.Part q = p.half(d); if (q == null) continue; boolean off = (dark >> d & 1) != 0; int l = off ? light : glow; float w = off ? 0.55f : dim; out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> q.emit(po, buf, l, w, w, w, 1f))); }
                ps.popPose(); continue;
            }
            int lit = glow; float c = dim, red = n.equals("taillight") && glow == BRIGHT ? 1f : c;
            boolean hot = n.equals("taillight") && v[BRAKE] > 0.5f;
            if (clear && GlassClient.draw(p, n, ps, out, glass, lit, s.inside)) { ps.popPose(); continue; }
            out.submitCustomGeometry(ps, clear ? glass : solid, Gaze.with((po, buf) -> { p.emit(po, buf, lit, red, c, c, 1f); if (hot) p.emit(po, buf, lit, 1f, 1f, 1f, 1f); })); if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, lit);
            ps.popPose();
        }
        if (v[LIGHTS] > 0.5f || v[BRAKE] > 0.5f) {
            Vector3f eye = new Quaternionf(s.q).conjugate().transform(new Vector3f((float) (cam.pos.x - s.x), (float) (cam.pos.y - s.y), (float) (cam.pos.z - s.z))).add(0, (float) k.cg, 0);
            if (s.lean != 0) eye.rotateZ(-s.lean);
            if (v[LIGHTS] > 0.5f) Glare.draw(mesh.get("headlight"), ps, out, eye, -1, s.dark & 3, 1f, 0.96f, 0.84f, 0.9f);
            Glare.draw(mesh.get("taillight"), ps, out, eye, 1, s.dark >> 2 & 3, 1f, 0.16f, 0.10f, v[BRAKE] > 0.5f ? 0.85f : 0.45f);
        }
        ObjMesh.Part wheel = s.inside && CASED.contains(s.spec.id) ? null : mesh.get("wheel"), cap = mesh.get("cap");
        if (k.tracked) {
            if (gear == null) gear = new TrackGear(mesh, k);
            float[] travel = new float[k.roads.length * 2];
            for (int i = 0; i < k.roads.length; i++) { int a = 0; while (a < k.axles.length - 2 && k.roads[i] > k.axles[a + 1]) a++; float u = Mth.clamp((float) ((k.roads[i] - k.axles[a]) / (k.axles[a + 1] - k.axles[a])), 0, 1); for (int d = 0; d < 2; d++) travel[i * 2 + d] = Mth.lerp(u, v[WHEEL + a * 2 + d], v[WHEEL + a * 2 + 2 + d]); }
            out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> { for (int side = 0; side < 2; side++) gear.emit(po, buf, light, v[ROLL] * (float) k.R, travel, side); }));
        } else if (k.hubs != null) { if (wheel != null) for (int j = 0; j < k.hubs.length; j++) {
            double[] h = k.hubs[j]; int ax = (int) h[2]; float big = h.length > 3 ? (float) h[3] : 1, a = -v[ROLL] / big; boolean flip = !k.bike && h[0] < -0.3;
            ps.pushPose();
            ps.translate((float) h[0], (float) k.R * big + (v[WHEEL + ax * 2] + v[WHEEL + ax * 2 + 1]) / 2, (float) h[1]);
            if (big != 1) ps.scale(big, big, big);
            if (ax < k.steered) ps.mulPose(new Quaternionf().rotateY(v[STEER]));
            if (!WheelClient.draw(wheel, j, ps, out, solid, light, flip, Mth.cos(a), Mth.sin(a))) out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> wheel.emitAt(po, buf, light, flip, Mth.cos(a), Mth.sin(a), 0, 0, 0)));
            ps.popPose();
        } } else if (wheel != null) for (int i = 0; i < s.spec.axles.length * 2; i++) {
            boolean left = i % 2 == 0;
            float a = -v[ROLL];
            ps.pushPose();
            ps.translate((left ? -1 : 1) * (float) s.spec.tx, (float) s.spec.R + v[WHEEL + i], (float) s.spec.axles[i / 2]);
            if (i < 2 * s.spec.steered) ps.mulPose(new Quaternionf().rotateY(i < 2 ? v[STEER] : v[STEER] * 0.6f));
            if (!WheelClient.draw(wheel, i, ps, out, solid, light, left, Mth.cos(a), Mth.sin(a))) out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> wheel.emitAt(po, buf, light, left, Mth.cos(a), Mth.sin(a), 0, 0, 0)));
            ps.popPose();
        }
        WheelClient.jack(ps, out, light);
        if (cap != null && v[AMMO] > 0) {
            ps.pushPose();
            about(ps, mesh.get("mount").pivot, 0, 1, 0, v[AZ]);
            about(ps, mesh.get("gun").pivot, 1, 0, 0, v[EL]);
            int spent = 20 - Math.round(v[AMMO]);
            out.submitCustomGeometry(ps, solid, Gaze.with((po, buf) -> { for (int i = Math.max(0, spent); i < 20; i++) cap.emitAt(po, buf, light, false, 1, 0, (float) Pickup.TUBES[i][0], (float) (s.spec.hingeY + Pickup.TUBES[i][1]), (float) (s.spec.pivotZ - 0.74)); }));
            ps.popPose();
        }
        ps.popPose();
    }

    private static final java.util.Set<String> COPIES = java.util.Set.of("wheel", "cap", "road", "idler", "sprocket", "roller", "link");
    private TrackGear gear;
    /** How high a loader carries its bucket on the way, in radians: under the line of the driver's eyes. */
    private static final double LOW = 0.34;
    private static float tool(Pickup.Spec k, float[] v) { return (float) (k.role == Pickup.SCOOP ? LOW + (k.raised - LOW) * smooth(v[ARM]) : k.raised) * (k.role == Pickup.TIP ? smooth(v[TOOL]) : 1 - smooth(v[TOOL])); }
    /** The bridge goes up to the vertical, opens there and comes down in front. */
    private static float span(float t) { return -Mth.HALF_PI * (smooth(t / 0.45f) + smooth((t - 0.55f) / 0.45f)); }
    /** The chain of the arm: house, boom, stick, bucket. */
    private void joint(PoseStack ps, float[] v, int n) {
        about(ps, mesh.get("mount").pivot, 0, 1, 0, v[AZ]); about(ps, mesh.get("arm0").pivot, 1, 0, 0, v[EL]);
        if (n > 0) about(ps, mesh.get("arm1").pivot, 1, 0, 0, v[ARM]);
        if (n > 1) about(ps, mesh.get("arm2").pivot, 1, 0, 0, v[BUCKET]);
    }

    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
}
