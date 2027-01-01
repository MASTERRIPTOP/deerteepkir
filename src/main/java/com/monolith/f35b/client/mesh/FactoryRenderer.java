package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.FactoryEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

/** The shop with its crane and robots, and the thing on the table that grows from the floor up. Whatever is built is drawn by its own renderer, so it looks exactly as it will. */
public class FactoryRenderer extends EntityRenderer<FactoryEntity, FactoryRenderer.State> {
    public static class State extends EntityRenderState {
        public float yaw, busy, clock, done;
        /** What is on the table; on its own if this is only a picture for the screen. */
        public EntityRenderState inner;
        public Box box;
        public String part = "";
        public boolean picture;
    }
    /** The room that a thing takes, as it is really drawn. */
    public record Box(float x0, float y0, float z0, float x1, float y1, float z1) {
        public Vector3f middle() { return new Vector3f((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2); }
        public float across() { return (float) Math.hypot(x1 - x0, z1 - z0); }
        public float tall() { return y1 - y0; }
    }

    private static final Map<String, Entity> GHOSTS = new HashMap<>();
    private static final Map<String, Box> BOXES = new HashMap<>();
    private static Level where;

    public FactoryRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(FactoryEntity e) { return e.getBoundingBox().inflate(0.6); }

    /** A thing that exists only to be looked at; nobody ticks it. */
    private static Entity ghost(String id) {
        Level l = Minecraft.getInstance().level;
        if (l != where) { GHOSTS.clear(); where = l; }
        if (l == null) return null;
        if (GHOSTS.containsKey(id)) return GHOSTS.get(id);
        Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> t.create(l, EntitySpawnReason.LOAD)).orElse(null);
        GHOSTS.put(id, e);
        return e;
    }

    /** Things without an entity of their own are shown as the mesh that comes nearest. */
    private static String mesh(String id) {
        if (id.startsWith("sat_")) return "sats:" + id.substring(4); if (id.equals("command_case")) return "terminal";
        if (id.equals("rocket_core")) return "rocket:eng,s1"; if (id.equals("rocket_side")) return "rocket:b0"; if (id.equals("rocket_top")) return "rocket:s2,fair0,fair1"; if (id.equals("launch_pad")) return "rocket:eng,s1,b0,b1,b2,b3,s2,fair0,fair1";
        return switch (id) { case "igla_missile" -> "igla"; case "javelin_missile" -> "javelin"; case "vog25", "vog25p", "vg40tb", "gdm40", "vog_sticky" -> "bulldog"; case "nemesis", "c4", "detonator" -> "part_board"; case "titanium_ingot", "aluminium_ingot", "tungsten_ingot" -> "part_alloy"; case "garrison", "tow_rope", "plate_kit" -> "part_steel"; case "exo_cell", "mod_battery" -> "suit_a_reactor"; case "parachute" -> "suit_p_ru"; case "aqualung" -> "suit_a_jetpack"; case "headlamp" -> "suit_a_lantern";
            default -> id.startsWith("plate_") ? "part_steel" : id.startsWith("exo_") ? "suit_x_" + id.substring(4) : id.startsWith("mod_") ? "part_board" : id.startsWith("inj_") ? "suit_a_flask" : id; };
    }

    static void fill(State s, String id, Vector3f at, float pt) {
        s.inner = null; s.part = ""; s.box = null;
        if (id.isEmpty()) return;
        Entity g = id.equals("garrison") ? null : ghost(id);
        if (g != null) try {
            g.setPos(at.x, at.y, at.z);
            g.setOldPosAndRot();
            s.inner = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(g, pt);
            s.inner.shadowPieces.clear();
            s.inner.nameTag = null;
            if (!BOXES.containsKey(id)) BOXES.put(id, measure(s.inner));
            s.box = BOXES.get(id);
        } catch (RuntimeException e) { GHOSTS.put(id, null); s.inner = null; }
        if (s.inner != null && s.box != null) return;
        s.inner = null;
        s.part = mesh(id);
        if (!BOXES.containsKey(s.part)) BOXES.put(s.part, measure(s.part));
        s.box = BOXES.get(s.part);
        if (s.box == null) s.part = "";
    }

    /** "sats:eye", "rocket:s2,fair0": some things out of a file of several. */
    private static String file(String mesh) { int i = mesh.indexOf(':'); return i < 0 ? mesh : mesh.substring(0, i); }
    private static boolean shows(String mesh, ObjMesh.Part p) { int i = mesh.indexOf(':'); return i < 0 || java.util.Arrays.asList(mesh.substring(i + 1).split(",")).contains(p.name); }

    /** Draws it once for nobody and keeps the corners. */
    private static Box measure(EntityRenderState inner) {
        boolean was = Aside.atOnce; Aside.atOnce = true;                                         // what is not here cannot be measured
        try { return corners(inner); } finally { Aside.atOnce = was; }
    }
    private static Box corners(EntityRenderState inner) {
        Corners k = new Corners();
        InvocationHandler[] h = new InvocationHandler[1];
        h[0] = (self, m, a) -> {
            if (a != null && a.length == 3 && a[2] instanceof SubmitNodeCollector.CustomGeometryRenderer g && a[0] instanceof PoseStack ps) { g.render(ps.last(), k); return null; }
            Class<?> r = m.getReturnType();
            if (r.isInterface()) return Proxy.newProxyInstance(FactoryRenderer.class.getClassLoader(), new Class<?>[]{r.isAssignableFrom(SubmitNodeCollector.class) ? SubmitNodeCollector.class : r}, h[0]);
            return r == int.class ? (Object) 0 : r == boolean.class ? (Object) false : r == float.class ? (Object) 0f : null;
        };
        CameraRenderState cam = new CameraRenderState();
        cam.pos = net.minecraft.world.phys.Vec3.ZERO; cam.entityPos = net.minecraft.world.phys.Vec3.ZERO; cam.blockPos = net.minecraft.core.BlockPos.ZERO; cam.orientation = new Quaternionf();
        Minecraft.getInstance().getEntityRenderDispatcher().submit(inner, cam, 0, 0, 0, new PoseStack(), (SubmitNodeCollector) Proxy.newProxyInstance(FactoryRenderer.class.getClassLoader(), new Class<?>[]{SubmitNodeCollector.class}, h[0]));
        return k.box();
    }
    private static Box measure(String mesh) {
        boolean was = Aside.atOnce; Aside.atOnce = true;
        try { return corners(mesh); } finally { Aside.atOnce = was; }
    }
    private static Box corners(String mesh) {
        Corners k = new Corners();
        PoseStack ps = new PoseStack();
        for (ObjMesh.Part p : RigRenderer.mesh(file(mesh)).parts.values()) if (shows(mesh, p)) p.emit(ps.last(), k, 0, 1, 1, 1, 1);
        return k.box();
    }
    private static final class Corners implements VertexConsumer {
        float x0 = 1e9f, y0 = 1e9f, z0 = 1e9f, x1 = -1e9f, y1 = -1e9f, z1 = -1e9f;
        Box box() { return x1 < x0 ? null : new Box(x0, y0, z0, x1, y1, z1); }
        @Override public VertexConsumer addVertex(float x, float y, float z) { x0 = Math.min(x0, x); y0 = Math.min(y0, y); z0 = Math.min(z0, z); x1 = Math.max(x1, x); y1 = Math.max(y1, y); z1 = Math.max(z1, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setColor(int c) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        @Override public VertexConsumer setLineWidth(float w) { return this; }
    }

    /** For the screen: the thing alone, standing at the origin. */
    public static State picture(String id) {
        State s = new State();
        s.entityType = MonolithF35B.FACTORY;
        s.picture = true;
        s.lightCoords = 0xF000F0;
        s.boundingBoxWidth = s.boundingBoxHeight = 1;
        var p = Minecraft.getInstance().player;
        fill(s, id, p == null ? new Vector3f() : new Vector3f((float) p.getX(), (float) p.getY(), (float) p.getZ()), 1);
        if (s.inner != null) s.inner.lightCoords = 0xF000F0;
        return s.box == null ? null : s;
    }

    @Override
    public void extractRenderState(FactoryEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        s.yaw = e.getYRot();
        s.busy = Mth.lerp(pt, e.prevBusy, e.busy);
        s.clock = Mth.lerp(pt, e.prevClock, e.clock);
        s.done = Mth.lerp(pt, e.prevDone, e.done);
        s.picture = false;
        fill(s, e.shown, new Vector3f((float) e.getX(), (float) e.getY() + 0.4f, (float) e.getZ()), pt);
        s.lightCoords = Math.max(s.lightCoords & 0xFFFF, 13 << 4) | s.lightCoords & 0xFFFF0000;      // the lamps under the roof are on
        if (s.inner != null) s.inner.lightCoords = s.lightCoords;
        if (s.box != null) e.height = s.box.tall() * scale(s.box);
    }
    /** Two and a half metres across the table and up to the hook. */
    private static float scale(Box b) { return Math.min(2.5f / Math.max(0.1f, b.across()), 1.38f / Math.max(0.05f, b.tall())); }

    // ------------------------------------------------------------------ drawing
    static void turn(PoseStack ps, Vector3f at, Quaternionf q) { ps.translate(at.x, at.y, at.z); ps.mulPose(q); ps.translate(-at.x, -at.y, -at.z); }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        if (s.picture) { thing(s, ps, out, cam, 1e9f); return; }
        ObjMesh m = RigRenderer.mesh("factory");
        RenderType rt = com.monolith.f35b.client.light.Gloss.hull(RigRenderer.texture("factory"));
        ps.pushPose();
        ps.mulPose(new Quaternionf().rotateY((float) Math.toRadians(-s.yaw)));
        int light = s.lightCoords;
        part(m, "body", ps, rt, out, light);
        part(m, "screen", ps, rt, out, 0xF000F0);
        part(m, "glow", ps, rt, out, 0xF000F0);
        part(m, "lamp", ps, rt, out, s.busy > 0.3f && ((int) (s.ageInTicks / 8) & 1) == 0 ? 0xF000F0 : light);
        // the crane runs to and fro over the table
        float run = (float) Math.sin(s.clock * 0.55f) * 1.1f * s.busy, drop = (float) (0.5 + 0.5 * Math.sin(s.clock * 0.9f)) * 0.12f * s.busy;
        ps.pushPose(); ps.translate(run, 0, 0); part(m, "trolley", ps, rt, out, light); ps.translate(0, drop, 0); part(m, "hook", ps, rt, out, light); ps.popPose();
        // the table with what stands on it
        ObjMesh.Part table = m.get("table");
        float spin = s.clock * 0.35f;
        ps.pushPose();
        if (table != null) turn(ps, table.pivot, new Quaternionf().rotateY(spin));
        part(m, "table", ps, rt, out, light);
        if (s.box != null) {
            float k = scale(s.box);
            Vector3f c = s.box.middle();
            ps.translate(0, 0.305f, -0.05f);
            float edge = s.done >= 0.999f ? 1e9f : ps.last().pose().m31() + s.box.tall() * k * s.done;
            ps.scale(k, k, k);
            ps.translate(-c.x, -s.box.y0, -c.z);
            thing(s, ps, out, cam, edge);
        }
        ps.popPose();
        float top = 0.32f + (s.box == null ? 0.4f : s.box.tall() * scale(s.box) * s.done);
        for (int d = 0; d < 2; d++) arm(m, d, s, top, ps, rt, out, light);
        ps.popPose();
    }

    private void thing(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam, float edge) {
        ObjMesh.Look k = ObjMesh.Look.upTo(edge);
        SubmitNodeCollector to = (SubmitNodeCollector) WreckRenderer.sooty(out, k, SubmitNodeCollector.class);
        ps.pushPose();
        if (s.inner != null) Minecraft.getInstance().getEntityRenderDispatcher().submit(s.inner, cam, 0, 0, 0, ps, to);
        else if (!s.part.isEmpty()) {
            RenderType rt = com.monolith.f35b.client.light.Gloss.hull(s.part.startsWith("suit_") ? MonolithF35B.id("textures/entity/" + s.part + ".png") : RigRenderer.texture(file(s.part)));
            int light = s.lightCoords;
            String of = s.part; for (ObjMesh.Part p : RigRenderer.mesh(file(of)).parts.values()) if (shows(of, p)) to.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
        }
        ps.popPose();
    }

    static void part(ObjMesh m, String name, PoseStack ps, RenderType rt, SubmitNodeCollector out, int light) {
        ObjMesh.Part p = m.get(name);
        if (p != null) out.submitCustomGeometry(ps, rt, (po, buf) -> p.emit(po, buf, light, 1f, 1f, 1f, 1f));
    }

    /** Foot, upper arm, forearm, wrist: two links find the point, the torch comes in from above. */
    private static void arm(ObjMesh m, int d, State s, float top, PoseStack ps, RenderType rt, SubmitNodeCollector out, int light) {
        String n = d == 0 ? "a" : "b";
        ObjMesh.Part a0 = m.get("arm0" + n), a1 = m.get("arm1" + n), a2 = m.get("arm2" + n), a3 = m.get("arm3" + n);
        if (a0 == null || a1 == null || a2 == null || a3 == null) return;
        float f = d == 0 ? 1 : -1, L1 = 0.70f, L2 = 0.66f, L3 = 0.26f;
        float[] t = FactoryEntity.tip(d, s.clock, top);
        double dx = t[0] - a1.pivot.x, dz = t[2] - a1.pivot.z, far = Math.hypot(dx, dz), wrist = Math.toRadians(-35);
        double r = far - L3 * Math.cos(wrist), v = t[1] - L3 * Math.sin(wrist) - a1.pivot.y, D = Mth.clamp(Math.hypot(r, v), 0.2, (L1 + L2) * 0.995), dir = Math.atan2(v, r);
        double up = dir + Math.acos(Mth.clamp((L1 * L1 + D * D - L2 * L2) / (2 * L1 * D), -1, 1));
        double fore = Math.atan2(D * Math.sin(dir) - L1 * Math.sin(up), D * Math.cos(dir) - L1 * Math.cos(up));
        float w = s.busy, yaw = w * (float) Math.atan2(-f * dz, f * dx);
        float lean = Mth.lerp(w, -0.25f, (float) (Math.PI / 2 - up)), rise = Mth.lerp(w, -0.35f, (float) fore), end = Mth.lerp(w, -0.9f, (float) wrist);
        ps.pushPose();
        turn(ps, a0.pivot, new Quaternionf().rotateY(yaw)); part(m, a0.name, ps, rt, out, light);
        turn(ps, a1.pivot, new Quaternionf().rotateZ(-f * lean)); part(m, a1.name, ps, rt, out, light);
        turn(ps, a2.pivot, new Quaternionf().rotateZ(f * (rise + lean))); part(m, a2.name, ps, rt, out, light);
        turn(ps, a3.pivot, new Quaternionf().rotateZ(f * (end - rise))); part(m, a3.name, ps, rt, out, light);
        ps.popPose();
    }
}
