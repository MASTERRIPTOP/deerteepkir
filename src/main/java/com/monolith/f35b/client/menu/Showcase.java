package com.monolith.f35b.client.menu;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.cabin.Live;
import com.monolith.f35b.client.mesh.*;
import com.monolith.f35b.entity.*;
import com.monolith.f35b.physics.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.CachedPerspectiveProjectionMatrixBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Modifier;
import java.util.HashMap;
import java.util.Map;

/**
 * A machine on the turntable of the arsenal, drawn by the same renderer as in the world but without any world: it is seen by the camera that the
 * picture of the hall was made with, so it stands on the painted floor. The pictures of the menu are kept in textures/gui/menu, see tools/menu_art.
 */
public final class Showcase extends PictureInPictureRenderer<Showcase.Shown> {
    /** What stands there, how it is turned, how large; the whole screen is its window. */
    public record Shown(Catalog.Entry what, float yaw, float zoom, float time, int x0, int y0, int x1, int y1, @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
        public Shown(Catalog.Entry what, float yaw, float zoom, float time, int w, int h) { this(what, yaw, zoom, time, 0, 0, w, h, null, PictureInPictureRenderState.getBounds(0, 0, w, h, null)); }
        @Override public float scale() { return 1; }
    }
    /** The camera of the picture: height, distance, the point it looks at, field of view. */
    private static final float CY = 2.9f, CZ = 15.5f, TY = 1.55f, TZ = -4, FOV = 40, FLOOR = 0.26f, ROOM = 12.6f, TALL = 5.6f;
    private final CachedPerspectiveProjectionMatrixBuffer lens = new CachedPerspectiveProjectionMatrixBuffer("monolith arsenal", 0.5f, 120f);
    private static final Map<String, EntityRenderState> STILL = new HashMap<>();
    private static final java.util.Set<String> BAD = new java.util.HashSet<>();
    private Catalog.Entry last; private float lastYaw, lastZoom; private long drawn; private int news; private static int turn;

    public Showcase(MultiBufferSource.BufferSource b) { super(b); }

    @Override public Class<Shown> getRenderStateClass() { return Shown.class; }
    @Override protected String getTextureLabel() { return "monolith arsenal"; }
    /** Thirty pictures a second are enough for a turntable, and none at all while nothing moves. */
    @Override protected boolean textureIsReadyToBlit(Shown s) { return turn == com.monolith.f35b.guard.Guard.turn() && news == Aside.news() && s.what == last && (System.nanoTime() - drawn < 30_000_000L || s.yaw == lastYaw && s.zoom == lastZoom && !s.what.moves()); }

    @Override
    protected void renderToTexture(Shown s, PoseStack unused) {
        news = Aside.news(); last = s.what; lastYaw = s.yaw; lastZoom = s.zoom; drawn = System.nanoTime();
        if (turn != com.monolith.f35b.guard.Guard.turn()) { turn = com.monolith.f35b.guard.Guard.turn(); BAD.clear(); STILL.clear(); }
        if (BAD.contains(s.what.id) || com.monolith.f35b.guard.Guard.locked()) return;
        Minecraft mc = Minecraft.getInstance();
        int gs = (int) mc.getWindow().getGuiScale();
        RenderSystem.setProjectionMatrix(lens.getBuffer((s.x1 - s.x0) * gs, (s.y1 - s.y0) * gs, FOV), ProjectionType.PERSPECTIVE);
        if (mc.level == null) mc.gameRenderer.getLighting().updateLevel(DimensionType.CardinalLightType.DEFAULT);
        mc.gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
        try {
            EntityRenderState e = STILL.computeIfAbsent(s.what.id, k -> still(s.what));
            pose(e, s.time);
            float[] b = s.what.box;
            float k = Math.min(ROOM / Math.max(b[3] - b[0], b[5] - b[2]), TALL / (b[4] - b[1])) * s.zoom;
            PoseStack ps = new PoseStack();
            ps.mulPose(new Matrix4f().setLookAt(0, CY, CZ, 0, TY, TZ, 0, 1, 0));
            ps.translate(0f, FLOOR + (s.what.group.equals("drone") ? 0.9f : 0), 0f);
            ps.mulPose(new Quaternionf().rotationY(s.yaw));
            ps.scale(k, k, k);
            ps.translate(-(b[0] + b[3]) / 2, -b[1], -(b[2] + b[5]) / 2);
            var features = mc.gameRenderer.getFeatureRenderDispatcher();
            boolean rotor = s.what.group.equals("heli"); float hx = (b[3] - b[0]) * (rotor ? 0.34f : 0.62f), hz = (b[5] - b[2]) * (rotor ? 0.48f : 0.60f), mx = (b[0] + b[3]) / 2, mz = (b[2] + b[5]) / 2, fy = b[1] + (s.what.group.equals("drone") ? -0.9f / k : 0) + 0.01f / k, dark = s.what.group.equals("drone") ? 0.35f : rotor ? 0.55f : 0.8f;
            features.getSubmitNodeStorage().submitCustomGeometry(ps, RenderTypes.entityTranslucent(Menu.pic("shadow")), (po, buf) -> {      // what the lamps cannot reach under it
                float[][] q = {{-1, -1, 0, 0}, {-1, 1, 0, 1}, {1, 1, 1, 1}, {1, -1, 1, 0}};
                for (float[] v : q) buf.addVertex(po, mx + v[0] * hx, fy, mz + v[1] * hz).setColor(0f, 0f, 0f, dark).setUv(v[2], v[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(po, 0f, 1f, 0f);
            });
            CameraRenderState cam = new CameraRenderState();
            mc.getEntityRenderDispatcher().submit(e, cam, 0.0, 0.0, 0.0, ps, features.getSubmitNodeStorage());
            features.renderAllFeatures();
        } catch (Exception x) { BAD.add(s.what.id); System.err.println("[monolith_f35b] arsenal cannot show " + s.what.id + ": " + x); x.printStackTrace(); }
    }
    @Override public void close() { super.close(); lens.close(); }
    /** For tests. */
    public static java.util.Set<String> failed() { return BAD; }

    /** The drawing of a machine that nobody drives: parked, lamps on, tanks and racks full. */
    private static EntityRenderState still(Catalog.Entry c) {
        var type = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(c.id));
        EntityRenderState ask = new EntityRenderState(); ask.entityType = type;
        EntityRenderState s = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(ask).createRenderState();
        s.entityType = type; s.lightCoords = 0xF000F0; s.boundingBoxWidth = 3; s.boundingBoxHeight = 3;
        Live live = new Live(); live.on = true;
        if (s instanceof TankRenderer.TankRenderState t) {
            t.crewed = true;
            if (c.id.equals("raskol")) t.v[RaskolEntity.CHARGES] = RaskolEntity.MAX_CHARGES;
            if (c.id.equals("prigovor")) t.v[PrigovorEntity.CELL] = 1;
            if (c.id.equals("centurion")) t.v[CenturionEntity.CELL] = 1;
            if (c.id.equals("goliaf")) { t.feet = new V3[4]; for (int i = 0; i < 4; i++) t.feet[i] = new V3(Walker.HIP[i].x * 1.75, 0, Walker.HIP[i].z * 1.75); }
        } else if (s instanceof HeliRenderer.HeliState t) {
            t.spec = find(HeliModel.class, HeliModel.Spec.class, c.id); t.eye = 1; t.live = live; t.v[HeliEntity.GEAR] = 1; t.v[HeliEntity.ROTOR] = 0.45f; t.v[HeliEntity.NATGM] = 8; t.v[HeliEntity.AIM + 2] = -1;
        } else if (s instanceof MeshRenderer.MeshState t) {
            t.live = live; t.v[AircraftEntity.GEAR] = 1;
            for (int i = 0; i < 3; i++) t.max[i] = t.load[i] = i < c.arms.size() ? Math.max(1, c.arms.get(i).count()) : 1;
        } else if (s instanceof RigRenderer.RigRenderState t) {
            t.live = live; t.eye = 1; t.crewed = true; t.v[RigEntity.AMMO] = find(Rig.class, Rig.Spec.class, c.id).rounds;
        } else if (s instanceof TruckRenderer.TruckRenderState t) { t.live = live; t.eye = 1; t.crewed = true; t.v[TruckEntity.AMMO] = 6;
        } else if (s instanceof ShipRenderer.State t) { t.spec = Ship.of(c.id);
        } else if (s instanceof LunRenderer.State t) { t.live = live;
        } else if (s instanceof PickupRenderer.State t) { t.live = live; t.spec = c.id.equals("v9") || c.id.equals("shakal") || c.id.equals("shershen") || c.id.equals("angel") ? find(Pickup.class, Pickup.Spec.class, c.id) : find(Convoy.class, Pickup.Spec.class, c.id);
        } else if (s instanceof DroneRenderer.State t) { t.id = c.id; t.spec = find(DroneModel.class, DroneModel.Spec.class, c.id); t.arms = t.spec.arms(); t.wheels = true; }
        return s;
    }
    /** Rotors and propellers turn, radars look round. */
    private static void pose(EntityRenderState s, float time) {
        s.ageInTicks = time * 20;
        if (s instanceof HeliRenderer.HeliState t) t.spin = time * 2.4f;
        else if (s instanceof DroneRenderer.State t) t.spin = time * 9;
        else if (s instanceof ShipRenderer.State t) t.spin = time * 2;
    }

    /** The specification with this name among the constants of a class. */
    @SuppressWarnings("unchecked")
    private static <T> T find(Class<?> in, Class<T> what, String id) {
        try {
            for (var f : in.getFields()) {
                if (!Modifier.isStatic(f.getModifiers())) continue;
                Object o = f.get(null);
                if (what.isInstance(o) && id.equals(name(o))) return (T) o;
                if (o instanceof Object[] l) for (Object q : l) if (what.isInstance(q) && id.equals(name(q))) return (T) q;
                if (o instanceof Iterable<?> l) for (Object q : l) if (what.isInstance(q) && id.equals(name(q))) return (T) q;
                if (o instanceof Map<?, ?> l) for (Object q : l.values()) if (what.isInstance(q) && id.equals(name(q))) return (T) q;
            }
        } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        throw new IllegalArgumentException("no " + id + " in " + in.getSimpleName());
    }
    private static Object name(Object o) throws ReflectiveOperationException { return o.getClass().isRecord() ? o.getClass().getMethod("id").invoke(o) : o.getClass().getField("id").get(o); }
}
