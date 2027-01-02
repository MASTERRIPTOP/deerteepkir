package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.ShipClient;
import com.monolith.f35b.client.cabin.Crew;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.entity.ShipEntity.*;

public class ShipRenderer extends EntityRenderer<ShipEntity, ShipRenderer.State> implements Aside.Warm {
    private Identifier tex;
    private ObjMesh mesh;

    public ShipRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0f; }
    private ObjMesh body(String id) {
        if (mesh == null) { tex = com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/" + id + "_mesh.skin")); mesh = ObjMesh.later(id); }
        return mesh;
    }
    @Override public void warm(String id) { body(id); Aside.touch(tex); }

    public static class State extends EntityRenderState {
        public Quaternionf q = new Quaternionf();
        public final float[] v = new float[ShipEntity.COUNT], az = new float[4], el = new float[4], lids = new float[8];
        public float spin, dive;
        public Ship.Spec spec = Ship.KARAKURT;
        public final List<Crew.Rider> riders = new ArrayList<>();
        public boolean within;
        public final float[] shield = new float[2];
    }

    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(ShipEntity e) { double r = e.spec().length() * 0.55; return e.getBoundingBox().inflate(r, e.spec().lever ? 18 : 3, r); }

    @Override
    public void extractRenderState(ShipEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.q = e.renderQuat(pt);
        s.spec = e.spec();
        for (int i = 0; i < s.v.length; i++) s.v[i] = e.vis(i, pt);
        s.spin = Mth.lerp(pt, e.spinOld, e.spin);
        s.dive = Mth.clamp((e.visOld[DEPTH] - e.vis[DEPTH]) * 4, -0.4f, 0.4f);
        System.arraycopy(e.lids, 0, s.lids, 0, 8);
        for (int i = 0; i < 2; i++) s.shield[i] = Mth.lerp(pt, e.shieldOld[i], e.shield[i]);
        Ship.Arm a = e.armed();
        for (int n = 0; n < s.spec.turrets.length; n++) {
            boolean mine = false;
            if (a != null && e.isVehicle()) for (int i : a.turrets()) mine |= i == n;
            Ship.Turret t = s.spec.turrets[n];
            double[] o = mine ? e.angles(n, new V3(s.v[AIM], s.v[AIM + 1], s.v[AIM + 2])) : t.guard() ? new double[]{s.v[GAZ], s.v[GEL]} : new double[2];
            s.az[n] = (float) (t.back() ? o[0] + Math.PI : o[0]); s.el[n] = (float) o[1];      // every turret is drawn looking to the bow
        }
        boolean first = Minecraft.getInstance().options.getCameraType().isFirstPerson(), ski = s.spec == Ship.JETSKI;
        var on = e.getPassengers();
        s.within = first && on.contains(Minecraft.getInstance().player) && (!s.spec.lever || s.spec.bridge);
        for (int n = 0; n < on.size(); n++) {
            int i = e.seats().of(on.get(n));                                                           // where he sits, not when he came aboard
            if (i < 0) continue;
            V3 at = i == 0 ? e.helm() : s.spec.seats[Math.min(i, s.spec.seats.length - 1)];
            Vector3f right = ski && i == 0 ? new Vector3f(0.30f, 1.13f, -0.30f) : null, left = ski && i == 0 ? new Vector3f(-0.30f, 1.13f, -0.30f) : null;
            Crew.Rider r = Crew.one(on.get(n), s.q, new Vector3f((float) at.x, (float) at.y, (float) at.z), 0, 0.92f, null, right, left, null, s.within && (e != ShipClient.ship || e.eye == 0), ski || s.spec == Ship.RAPTOR, i == 0, pt);
            if (r != null) s.riders.add(r);
        }
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        Gaze.here = Gaze.of(cam);
        if (body(s.spec.id).parts.isEmpty()) return;
        com.monolith.f35b.client.suit.Liveries.begin(s);
        RenderType solid = com.monolith.f35b.client.light.Gloss.hull(com.monolith.f35b.client.suit.Liveries.skin(mesh, tex), s.within), glass = Clear.glass(tex, s.within);
        int light = s.lightCoords;
        float[] v = s.v;
        ps.pushPose();
        ps.mulPose(s.q);
        Crew.draw(s.riders, ps, out, cam);
        for (ObjMesh.Part p : mesh.parts.values()) {
            boolean clear = p.name.endsWith("@glass");
            String n = clear ? p.name.substring(0, p.name.length() - 6) : p.name;
            if (clear && s.within && !GlassClient.broken()) continue;
            float out_ = v[RAMP];
            // the carrier: rooms have their own lamps, and some things shine
            int lit = n.startsWith("lit_") ? 0xF000F0 : n.startsWith("in_") ? 13 << 4 | 3 << 20 : light;
            if (s.spec.carrier && lit == light) { int own = n.equals("isle") ? 6 : n.equals("body") ? 4 : 3; lit = Math.max(light >> 4 & 15, own) << 4 | light & 0xF00000; }
            float shine = 1;
            if (n.startsWith("lit_pool")) { shine = Math.max(0, Math.min(1, 1.3f - JetFire.day() * 2.2f)); if (shine < 0.03f) continue; }
            if (n.startsWith("fence") && v[LIFT + n.charAt(5) - '0'] < 0.005f) continue;
            if (n.equals("netup") && out_ > 0.35f || n.equals("net") && out_ <= 0.35f) continue;
            ps.pushPose();
            if (n.equals("net")) { float k = 0.15f + 0.85f * smooth((out_ - 0.35f) / 0.65f); ps.translate(p.pivot.x, p.pivot.y, p.pivot.z); ps.scale(0.5f + 0.5f * k, k, k); ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z); }
            if (n.startsWith("gun") && n.length() > 4) {
                int i = n.charAt(3) - '0';
                ObjMesh.Part ring = mesh.get("gun" + i + "_t");
                about(ps, (ring == null ? p : ring).pivot, 0, 1, 0, s.az[i]);
                if (n.endsWith("_b")) about(ps, p.pivot, 1, 0, 0, s.el[i]);
            } else if (n.startsWith("lid_")) turn(ps, p, 1.9f * smooth(s.lids[n.charAt(4) - '0']));
            else if (n.startsWith("lift")) ps.translate(0f, (float) (-DROP * eased(v[LIFT + n.charAt(4) - '0'])), 0f);
            else if (n.startsWith("fence")) ps.translate(0f, -1.15f * (1 - Math.min(1, v[LIFT + n.charAt(5) - '0'] * 9)), 0f);
            else if (n.startsWith("jbd")) turn(ps, p, -0.92f * smooth(s.shield[n.charAt(3) - '0']));
            else if (n.startsWith("prop")) turn(ps, p, n.endsWith("l") || n.endsWith("0") ? -s.spin : s.spin);
            else if (n.startsWith("rudder")) turn(ps, p, -0.5f * v[TURN]);
            else switch (n) {
                case "radar" -> turn(ps, p, v[ENGINE] > 0.1f ? s.ageInTicks * 0.085f : 0);
                case "radar2" -> { ObjMesh.Part ring = mesh.get("gun1_t"); if (ring != null) about(ps, ring.pivot, 0, 1, 0, s.az[1]); turn(ps, p, v[ENGINE] > 0.1f ? s.ageInTicks * 0.21f : 0); }
                case "ramp" -> turn(ps, p, -2.426f * smooth(v[RAMP]));
                case "mast" -> ps.translate(0f, -4.6f * smooth((v[DEPTH] - 9) / 5), 0f);
                case "bow_l", "bow_r" -> turn(ps, p, s.dive);
                case "stern_l", "stern_r" -> turn(ps, p, -s.dive);
                case "wheel" -> turn(ps, p, 0.55f * v[TURN]);
                default -> { }
            }
            int lit_ = lit; float glow = shine;
            if (clear && !n.startsWith("lit_") && GlassClient.draw(p, n, ps, out, glass, light, s.within)) { ps.popPose(); continue; }
            out.order(clear ? 1 : 0).submitCustomGeometry(ps, clear ? glass : solid, Gaze.with((po, buf) -> p.emit(po, buf, lit_, 1f, 1f, 1f, glow)));
            if (!clear) com.monolith.f35b.client.suit.Liveries.decal(p, ps, out, light);
            ps.popPose();
        }
        ps.popPose();
    }

    private static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }
    private static void turn(PoseStack ps, ObjMesh.Part p, float rad) { about(ps, p.pivot, p.axis.x, p.axis.y, p.axis.z, rad); }
    private static void about(PoseStack ps, Vector3f c, float x, float y, float z, float rad) {
        if (Math.abs(rad) < 1e-4f) return;
        ps.translate(c.x, c.y, c.z);
        ps.mulPose(new Quaternionf().rotateAxis(rad, x, y, z));
        ps.translate(-c.x, -c.y, -c.z);
    }
}
