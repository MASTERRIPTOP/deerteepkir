package com.monolith.f35b.client.mesh;

import com.monolith.f35b.client.cabin.Cabin;
import com.monolith.f35b.client.cabin.CabinMesh;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.client.cabin.Gauges;
import com.monolith.f35b.client.cabin.Live;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.F35BClient;
import com.monolith.f35b.entity.AircraftEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

import static com.monolith.f35b.entity.AircraftEntity.*;

/**
 * Draws an aircraft as a real mesh instead of a pile of boxes.
 *
 * Everything in this class that touches Minecraft's render pipeline sits in {@link #submit}; if
 * Mojang move things again that is the one method to fix. Geometry, parts and animation logic
 * are plain maths and stay valid.
 */
public class MeshRenderer extends EntityRenderer<AircraftEntity, MeshRenderer.MeshState> implements Aside.Warm {

    private final Identifier objId, metaId, texId;
    private final float cgHeight;
    private final String key;
    private final int[] shown = new int[3];                 // how many stores of each slot hang on the model
    private int counted = -1;
    private ObjMesh mesh;

    public MeshRenderer(EntityRendererProvider.Context ctx, String key, float cgHeight) {
        super(ctx);
        this.objId = MonolithF35B.id("meshes/" + key + ".obj");
        this.metaId = MonolithF35B.id("meshes/" + key + "_parts.json");
        this.texId = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + key + "_mesh.skin"));
        this.cgHeight = cgHeight;
        this.key = key;
        this.shadowRadius = 5.0f;
    }

    private ObjMesh mesh() {
        if (mesh == null) mesh = ObjMesh.later(objId, metaId);
        if (counted != mesh.parts.size()) {                 // once, and once more if the key came later than the first look
            counted = mesh.parts.size(); java.util.Arrays.fill(shown, 0);
            for (String n : mesh.parts.keySet()) if (n.startsWith("st") && n.charAt(3) == '_') shown[n.charAt(2) - '0']++;
            if (counted > 0) System.out.println("[monolith_f35b] mesh " + objId + ": "
                    + mesh.parts.size() + " parts, " + mesh.totalQuads + " quads");
        }
        return mesh;
    }

    @Override public void warm(String id) { mesh(); Aside.touch(texId); CabinMesh.of(key); }

    /** The tips of its wings and the mouths of its pipes, seen from the middle of its weight. */
    public record Air(org.joml.Vector3f[] tips, org.joml.Vector3f[] pipes) { }
    private Air air;
    public static Air air(AircraftEntity e) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof MeshRenderer r)) return null; if (r.air != null) return r.air; ObjMesh m = r.mesh(); if (m.parts.isEmpty()) return null;
        float wide = 0; List<org.joml.Vector3f> pipes = new ArrayList<>(); for (ObjMesh.Part p : m.parts.values()) { if (p.name.startsWith("flame")) { JetFire.Pipe q = JetFire.pipe(p); pipes.add(new org.joml.Vector3f(q.x(), q.y() - r.cgHeight, q.z() + 1.5f)); } else for (int i = 0; i < p.pos.length; i += 3) wide = Math.max(wide, Math.abs(p.pos[i])); }
        float y = 0, z = -1e9f; for (ObjMesh.Part p : m.parts.values()) if (!p.name.startsWith("flame")) for (int i = 0; i < p.pos.length; i += 3) if (Math.abs(p.pos[i]) > wide - 0.25f && p.pos[i + 2] > z) { z = p.pos[i + 2]; y = p.pos[i + 1]; }
        if (pipes.isEmpty()) for (int s = -1; s <= 1; s += 2) pipes.add(new org.joml.Vector3f(s * wide * 0.36f, 0, 2));
        while (pipes.size() > 2) pipes.remove(1);
        return r.air = new Air(new org.joml.Vector3f[]{new org.joml.Vector3f(-wide, y - r.cgHeight, z), new org.joml.Vector3f(wide, y - r.cgHeight, z)}, pipes.toArray(new org.joml.Vector3f[0]));
    }

    // ------------------------------------------------------------------ state
    public static class MeshState extends EntityRenderState {
        public Quaternionf orientation = new Quaternionf();
        public final float[] v = new float[AircraftEntity.COUNT];
        public float wheelSpin, fanSpin, sweep;
        public boolean inside, blank;
        public float fire, heat; public int seed;
        public Live live;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public final int[] load = new int[3], max = new int[3];
    }

    @Override
    public MeshState createRenderState() {
        return new MeshState();
    }

    @Override
    public void extractRenderState(AircraftEntity e, MeshState s, float partialTick) {
        super.extractRenderState(e, s, partialTick);
        s.orientation = e.renderQuat(partialTick);
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, partialTick);
        s.fire = JetFire.burning(e, partialTick); s.heat = s.v[ENGINE] < 0.5f ? 0 : Mth.clamp((s.v[N1] - 0.55f) / 0.4f, 0, 1); s.seed = e.getId() * 7;
        s.wheelSpin = Mth.lerp(partialTick, e.wheelRollOld, e.wheelRoll);
        s.fanSpin = Mth.lerp(partialTick, e.fanSpinPrev, e.fanSpin);
        boolean ownEyes = e == F35BClient.localJet && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        s.inside = ownEyes || Minecraft.getInstance().options.getCameraType().isFirstPerson() && e.hasPassenger(Minecraft.getInstance().player);
        s.blank = ownEyes && com.monolith.f35b.client.JetArmsClient.bombsight;
        s.sweep = e instanceof com.monolith.f35b.entity.JetEntity j ? smooth(Mth.lerp(partialTick, j.sweepOld, j.sweep)) : 0;
        for (int i = 0; i < 3; i++) { s.max[i] = e.arms()[i].max(); s.load[i] = e.arms()[i].rockets() ? s.max[i] : e.ammo[i]; }
        s.live = Gauges.of(e, s.orientation, s.v, partialTick);
        CabinMesh cabin = CabinMesh.of(key);
        if (cabin != null) Crew.seat(s.riders, e, s.orientation, cabin, s.live, new float[]{s.v[AircraftEntity.HEAD_Y], s.v[AircraftEntity.HEAD_X]}, true, partialTick);
    }

    /** The box people click on is far smaller than the aircraft. */
    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(AircraftEntity e) { return super.getBoundingBoxForCulling(e).inflate(e.airframe().span * 0.5 + 4); }

    // ----------------------------------------------------------------- drawing
    @Override
    public void submit(MeshState s, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        Gaze.here = Gaze.of(camera);
        ObjMesh m = mesh();
        if (m.parts.isEmpty() || s.blank) return;
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(m, texId), s.inside);
        RenderType glass = Clear.glass(texId, s.inside);

        pose.pushPose();
        // The quaternion already maps model axes (nose -Z) to world axes: no extra yaw needed.
        pose.mulPose(s.orientation);
        pose.translate(0f, -cgHeight, 0f);
        CabinMesh cabin = CabinMesh.of(key);
        if (cabin != null) Cabin.draw(cabin, pose, collector, s.live, s.lightCoords, Cabin.away(cabin, s, s.orientation, cgHeight, camera));
        Crew.draw(s.riders, pose, collector, camera);
        for (ObjMesh.Part p : m.parts.values()) {
            boolean isGlass = p.name.endsWith("@glass");
            String name = isGlass ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (name.startsWith("flame")) { if (s.fire > 0.02f || s.heat > 0.05f) { pose.pushPose(); move(pose, m, p, name, s); JetFire.add(p, pose.last(), s.fire, s.heat, key.equals("fantom"), s.seed + name.length() + name.charAt(name.length() - 1)); pose.popPose(); } continue; }
            boolean bare = isGlass && s.inside;                       // tinted glass is for looking at, not through
            if (hidden(name, s) || bare && !GlassClient.broken()) continue;
            pose.pushPose();
            move(pose, m, p, name, s);
            final int light = s.lightCoords;
            if (isGlass && GlassClient.draw(p, name, pose, collector, glass, light, bare)) { pose.popPose(); continue; }
            collector.order(isGlass ? 1 : 0).submitCustomGeometry(pose, isGlass ? glass : solid,
                    Gaze.with((po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f)));
            if (!isGlass) com.monolith.f35b.client.suit.Liveries.decal(p, pose, collector, light);
            pose.popPose();
        }
        pose.popPose();
    }

    private boolean hidden(String n, MeshState s) {
        if (n.startsWith("st") && n.charAt(3) == '_') {                          // bombs and missiles disappear as they are used
            int i = n.charAt(2) - '0', k = Integer.parseInt(n.substring(4));
            return k < shown[i] - (int) Math.ceil(shown[i] * s.load[i] / (double) s.max[i]);
        }
        if (n.startsWith("pilot_") || n.equals("cab")) return CabinMesh.of(key) != null;            // real people and real instruments instead
        if ((key.equals("a10") || key.equals("il2")) && (n.equals("wheel_l") || n.equals("wheel_r"))) return false;      // they stick out of the pods even when up
        if (key.equals("il2") && n.endsWith("nose")) return false;          // and this one never leaves its place
        return s.v[GEAR] < 0.03f && (n.startsWith("gear_") || n.startsWith("wheel"));
    }

    private Boolean steers;
    /** Do the nozzles of this one move? */
    private boolean vectors() { if (steers == null) { var k = com.monolith.f35b.entity.JetKind.of(key); steers = k == null || k.airframe.hasTvc(); } return steers; }

    /** The Ruslan and the bombers have more of everything: ten legs, sixteen moving surfaces, a nose that opens and a tail that does too. */
    private boolean ruslan(PoseStack ps, ObjMesh m, ObjMesh.Part p, String n, MeshState s) {
        float[] v = s.v;
        float side = n.endsWith("l") ? 1f : -1f, up = smooth(1.15f * (1f - v[GEAR]) - 0.05f), doors = smooth(v[GEAR] * 4f), dump = v[DUMP];
        boolean parked = v[STRUT_L] > 0.01f || v[STRUT_R] > 0.01f;
        float bow = parked ? v[BAY] : 0, lift = smooth(bow * 1.9f), fold = smooth(bow * 1.9f - 0.9f), tail = parked ? key.equals("an124") ? fold : 0 : smooth(v[BAY]);      // on the ground the Ruslan opens at both ends
        String k = n.endsWith("_l") || n.endsWith("_r") ? n.substring(0, n.length() - 2) : n;
        switch (k) {
            case "visor" -> turn(ps, p, 90f * lift);
            case "rampf1" -> turn(ps, p, (float) com.monolith.f35b.entity.Matter.bow1(fold));
            case "rampf2" -> { turn(ps, m.get("rampf1"), (float) com.monolith.f35b.entity.Matter.bow1(fold)); turn(ps, p, (float) com.monolith.f35b.entity.Matter.bow2(fold)); }
            case "rampr" -> turn(ps, p, -33f + (parked ? 50.5f : 40f) * tail);
            case "petal" -> turn(ps, p, -side * 75f * tail);
            case "flap1", "flap2" -> turn(ps, p, 32f * v[FLAPS] * (1 - 0.5f * dump));
            case "ail" -> turn(ps, p, side * 20f * v[AIL] + 8f * v[FLAPS]);
            case "spl0", "spl1", "spl2", "spl3" -> turn(ps, p, -48f * dump - 14f * Math.max(0, -side * v[AIL]));
            case "elev" -> turn(ps, p, -24f * v[ELEV]);
            case "elevon_a", "elevon_b" -> turn(ps, p, -16f * v[ELEV] + side * 20f * v[AIL]);
            case "bay" -> turn(ps, p, -side * 88f * smooth(v[BAY]));
            case "fan0", "fan1", "fan2", "fan3", "fan4", "fan5", "fan6", "fan7" -> about(ps, p, 0, 0, 1, s.ageInTicks * (6f + 47f * v[N1]) * (v[N1] > 0.01f ? 1 : 0));
            case "rev0", "rev1", "rev2", "rev3", "rev4", "rev5" -> ps.translate(0, 0, parked ? 0.85f * smooth(dump) : 0);
            case "door_nl", "door_nr", "door_ml", "door_mr" -> { if (m.get("rampf1") == null) turn(ps, p, (n.endsWith("l") ? -80f : 80f) * doors); else ps.translate(0, (n.charAt(5) == 'n' ? 0.42f : 0.26f) * doors, 0); }
            default -> {
                boolean wheel = n.startsWith("wheel_");
                if (!wheel && !n.startsWith("gear_")) return false;
                String leg = n.substring(n.indexOf('_') + 1);
                if (Character.isDigit(leg.charAt(0))) leg = leg.substring(1);                      // several pairs on one leg
                ObjMesh.Part g = m.get("gear_" + leg);
                squat(ps, leg.charAt(0) == 'n' ? "nose" : leg.endsWith("l") ? "l" : "r", v, wheel ? 1f : 0.5f);
                if (g != null) turn(ps, g, 90f * up);
                if (wheel) turn(ps, p, -s.wheelSpin);
            }
        }
        return true;
    }

    /** Pose one part. Positive angles about a hinge put the trailing edge DOWN. */
    private void move(PoseStack ps, ObjMesh m, ObjMesh.Part p, String n, MeshState s) {
        if (m.get("gear_nl") != null && ruslan(ps, m, p, n, s)) return;
        float[] v = s.v;
        float side = n.endsWith("_l") ? 1f : -1f;                 // + on the left wing
        float gear = v[GEAR], up = smooth(1.15f * (1f - gear) - 0.05f), doors = smooth(gear * 4f);
        float lift = smooth(v[DOORS]), bend = 95f * v[NOZZLE] / 3f, dump = v[DUMP];
        if (s.sweep > 0 && m.get("swing_l") != null) switch (n) {                 // everything on the outer wing goes with it
            case "flap_l", "aileron_l", "lef_l" -> turn(ps, m.get("swing_l"), 45f * s.sweep);
            case "flap_r", "aileron_r", "lef_r" -> turn(ps, m.get("swing_r"), 45f * s.sweep);
            default -> { }
        }
        switch (n) {
            case "swing_l", "swing_r" -> turn(ps, p, 45f * s.sweep);
            case "rudder" -> turn(ps, p, 22f * v[RUD]);
            case "prpa0", "prpa1", "prpa2", "prpa3" -> about(ps, p, 0, 0, 1, s.ageInTicks * (6f + 37f * v[N1]) * (v[N1] > 0.01f ? 1 : 0));
            case "prpb0", "prpb1", "prpb2", "prpb3" -> about(ps, p, 0, 0, 1, -s.ageInTicks * (6f + 37f * v[N1]) * (v[N1] > 0.01f ? 1 : 0));       // behind the first, the other way round
            case "rot_l", "rot_r" -> { turn(ps, m.get("vnoz" + n.substring(3)), 92f * v[NOZZLE]); about(ps, p, 0, 0, 1, (n.endsWith("l") ? 1 : -1) * s.ageInTicks * (8f + 39f * v[N1]) * (v[N1] > 0.01f ? 1 : 0)); }
            case "vnoz_l", "vnoz_r" -> { turn(ps, p, 92f * v[NOZZLE]); if (v[NOZZLE] < 0.02f && m.get("rot_l") == null) { about(ps, p, 0, 1, 0, 12f * v[RUD]); about(ps, p, 1, 0, 0, -12f * v[ELEV]); } }
            case "ramp" -> turn(ps, p, (key.equals("c17") ? 24f : 42f) * smooth(v[BAY]));
            case "aftDoor" -> turn(ps, p, 35f * smooth(v[BAY]));
            case "cargoDoor_l", "cargoDoor_r" -> turn(ps, p, 105f * smooth(v[BAY]));
            case "spoil_l", "spoil_r" -> turn(ps, p, -48f * dump - 16f * Math.max(0, side * v[AIL] * -1));
            case "stab_l", "stab_r" -> turn(ps, p, -22f * v[ELEV] + side * 5f * v[AIL]);
            case "aileron_l", "aileron_r" -> turn(ps, p, side * 20f * v[AIL] + 8f * v[FLAPS] - 25f * dump);
            case "flap2_l", "flap2_r" -> turn(ps, p, 25f * v[FLAPS] * (1 - dump));
            case "prop" -> about(ps, p, 0, 0, 1, com.monolith.f35b.client.trailer.Film.on && key.equals("il2") ? com.monolith.f35b.client.trailer.Film.prop : s.ageInTicks * (9f + 52f * v[N1]) * (v[N1] > 0.01f ? 1 : 0));
            case "flap_l", "flap_r" -> turn(ps, p, 25f * v[FLAPS] * (1 - dump) + side * 14f * v[AIL] - 20f * dump);
            case "lef_l", "lef_r" -> turn(ps, p, -25f * v[LEF]);
            case "levcon_l", "levcon_r" -> turn(ps, p, -22f * v[LEF]);
            case "tail_l", "tail_r" -> { if (m.get("rudder_l") == null) turn(ps, p, 18f * v[RUD]); }
            case "rudder_l", "rudder_r" -> turn(ps, p, 24f * v[RUD] - side * 22f * dump);
            case "canard_l", "canard_r" -> turn(ps, p, 20f * v[ELEV] + side * 5f * v[AIL]);
            case "elevator_l", "elevator_r" -> turn(ps, p, -24f * v[ELEV]);
            // B-2: no tail at all, everything is done by the trailing edge
            case "elevA_l", "elevA_r" -> turn(ps, p, -16f * v[ELEV] + side * 20f * v[AIL]);
            case "elevB_l", "elevB_r" -> turn(ps, p, -20f * v[ELEV] + side * 14f * v[AIL]);
            case "elevC_l", "elevC_r" -> turn(ps, p, -20f * v[ELEV]);
            case "beaver_l", "beaver_r" -> turn(ps, p, -10f * v[ELEV]);
            case "ruddU_l", "ruddU_r", "ruddD_l", "ruddD_r" -> {                  // split rudders: open on one side to yaw, on both as an air brake
                float open = Mth.clamp(Math.max(0, -side * v[RUD]) + 0.5f * gear + dump, 0, 1);
                turn(ps, p, (n.charAt(4) == 'U' ? -48f : 48f) * open);
            }
            case "bayIn_l", "bayIn_r", "bayOut_l", "bayOut_r" -> turn(ps, p, 88f * smooth(v[BAY]));
            case "fan_l", "fan_r" -> about(ps, p, 0, 0, 1, s.ageInTicks * (6f + 47f * v[N1]) * (v[N1] > 0.01f ? 1 : 0));
            case "gun" -> { if (v[GUNFIRE] > 0.05f) about(ps, p, 0, 0, 1, s.ageInTicks * 71f); }
            case "nozzle_l", "nozzle_r", "flame_l", "flame_r" -> {
                ObjMesh.Part swivel = m.get(n.startsWith("flame") ? "vnoz" + n.substring(5) : "");
                if (swivel != null) turn(ps, swivel, 92f * v[NOZZLE]);
                else if (key.equals("su25") || key.equals("il76") || key.equals("rafale") || key.equals("typhoon") || !vectors()) break;      // fixed pipes
                about(ps, p, 0, 1, 0, 16f * v[RUD]);
                about(ps, p, 1, 0, 0, -16f * v[ELEV]);
            }
            // F-35B: three segments, each bends a third of the way on the end of the previous one
            case "nozzle1" -> turn(ps, p, bend);
            case "nozzle2" -> { turn(ps, m.get("nozzle1"), bend); turn(ps, p, bend); }
            case "nozzle3", "flame" -> {
                if (m.get("nozzle1") == null) break;                                               // one plain engine
                turn(ps, m.get("nozzle1"), bend); turn(ps, m.get("nozzle2"), bend); turn(ps, m.get("nozzle3"), bend);
            }
            case "fanDoor" -> turn(ps, p, 66f * lift);
            case "auxDoor_l", "auxDoor_r" -> turn(ps, p, side * 70f * lift);
            case "fanExit_l", "fanExit_r" -> turn(ps, p, -side * 80f * lift);
            case "rollpost_l", "rollpost_r" -> turn(ps, p, side * 80f * lift);
            case "liftfan" -> turn(ps, p, s.fanSpin);
            case "gear_nose", "gear_l", "gear_r" -> { squat(ps, n.substring(5), v, 0.5f); if (!stays(n)) turn(ps, p, 90f * up); }
            case "wheel_nose", "wheel_l", "wheel_r" -> {
                String leg = n.substring(6);
                squat(ps, leg, v, 1f);                            // suspension travel
                if (m.get("gear_" + leg) != null && !stays(n)) turn(ps, m.get("gear_" + leg), 90f * up);
                turn(ps, p, -s.wheelSpin);
            }
            case "wheelA_l", "wheelA_r", "wheelB_l", "wheelB_r", "wheelC_l", "wheelC_r" -> {
                String leg = n.substring(7);
                squat(ps, leg, v, 1f);
                turn(ps, m.get("gear_" + leg), 90f * up);
                turn(ps, p, -s.wheelSpin);
            }
            case "noseDoor_l", "noseDoor_r" -> turn(ps, p, -side * 88f * doors);
            case "mainDoor_l", "mainDoor_r" -> turn(ps, p, -side * 85f * doors);
            case "canopy" -> {
                float o = smooth(v[CANOPY]);
                if (key.equals("a10")) turn(ps, p, 42f * o);                   // hinged at the back
                else if (key.equals("tu160") || key.equals("il76") || key.equals("c17")) break;         // a real flight deck: they come in through the hull
                else if (p.axis.z > 0.5f) turn(ps, p, -82f * o);                    // swings to the side
                else if (key.equals("spitfire") || key.equals("il2")) ps.translate(0f, 0.03f * o, 0.62f * o);
                else if (key.equals("an2") || m.get("gear_nl") != null) break;
                else if (key.equals("su57") || key.equals("su47")) ps.translate(0f, 0.05f * o, o);  // Su-57: slides aft
                else turn(ps, p, -50f * o);                       // the axis of the mesh knows which end is hinged
            }
            default -> { }
        }
    }

    /** A tail wheel that does not fold. */
    private boolean stays(String n) { return key.equals("il2") && n.endsWith("nose"); }
    /** The mesh is drawn as it sits parked; more or less load moves the wheels relative to that. */
    private static void squat(PoseStack ps, String leg, float[] v, float share) {
        float c = v[leg.equals("nose") ? STRUT_N : leg.equals("l") ? STRUT_L : STRUT_R];
        ps.translate(0f, share * Mth.clamp(c - 0.18f, -0.18f, 0.35f) * v[GEAR], 0f);
    }

    private static void turn(PoseStack ps, ObjMesh.Part p, float deg) {
        about(ps, p, p.axis.x, p.axis.y, p.axis.z, deg);
    }

    private static void about(PoseStack ps, ObjMesh.Part p, float x, float y, float z, float deg) {
        if (Math.abs(deg) < 1e-3f) return;
        ps.translate(p.pivot.x, p.pivot.y, p.pivot.z);
        ps.mulPose(new Quaternionf().rotateAxis(deg * Mth.DEG_TO_RAD, x, y, z));
        ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }
}
