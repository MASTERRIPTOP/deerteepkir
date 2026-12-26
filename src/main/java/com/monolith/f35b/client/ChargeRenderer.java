package com.monolith.f35b.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.GunItem;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.entity.ChargeEntity;
import com.monolith.f35b.entity.GrenadeEntity;
import com.monolith.f35b.entity.Mount;
import com.monolith.f35b.physics.Hull;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A charge where it sits: a taped block of C-4 with its little receiver, or the sticky grenade nose down in what it hit.
 * It is drawn where its carrier is in this very picture, so it never slides about on a moving hull, and it turns with a tank's turret.
 */
public class ChargeRenderer extends EntityRenderer<ChargeEntity, ChargeRenderer.State> {
    public static class State extends EntityRenderState {
        public final Vector3f shift = new Vector3f(); public Quaternionf turn = new Quaternionf();
        public int kind; public boolean armed, lamp;
    }
    private static final Identifier SKIN = MonolithF35B.id("textures/entity/charge.png");
    private static final int BRIGHT = 0xF000F0;
    private static ObjMesh mesh;

    public ChargeRenderer(EntityRendererProvider.Context c) { super(c); }
    @Override public State createRenderState() { return new State(); }
    @Override protected AABB getBoundingBoxForCulling(ChargeEntity e) { return e.getBoundingBox().inflate(1.5); }

    @Override
    public void extractRenderState(ChargeEntity e, State s, float pt) {
        super.extractRenderState(e, s, pt);
        Entity host = e.host();
        V3 n = e.normal();
        boolean rides = host != null && !host.isRemoved();
        Hull.Pose seat = rides ? Mount.seat(host, e.part(), e.turret(), pt) : null;
        Quat frame = seat != null ? seat.q() : rides ? Mount.pose(host, pt) : Quat.ID;          // on a part this side knows nothing of it is drawn where the server says, turned with the machine
        V3 m = seat == null ? null : seat.out(e.local());
        Vec3 mid = m == null ? new Vec3(s.x, s.y + ChargeEntity.MID, s.z) : new Vec3(m.x, m.y, m.z);
        V3 out = frame.rot(n);
        // the model stands on the skin: its foot is a little way back from the middle of the charge
        s.shift.set((float) (mid.x - out.x * ChargeEntity.OFF - s.x), (float) (mid.y - out.y * ChargeEntity.OFF - s.y), (float) (mid.z - out.z * ChargeEntity.OFF - s.z));
        s.turn = new Quaternionf((float) frame.x, (float) frame.y, (float) frame.z, (float) frame.w).mul(new Quaternionf().rotationTo(0, 1, 0, (float) n.x, (float) n.y, (float) n.z));
        s.kind = e.kind(); s.armed = e.armed();
        s.lamp = e.lit() ? e.tickCount % 4 < 2 : s.armed && e.tickCount % 20 < 3;
    }

    @Override
    public void submit(State s, PoseStack ps, SubmitNodeCollector out, CameraRenderState cam) {
        ps.pushPose();
        ps.translate(s.shift.x, s.shift.y, s.shift.z);
        ps.mulPose(s.turn);
        // both a good deal larger than life: a thing the size of a hand is lost on a tank at ten paces
        if (s.kind == ChargeEntity.C4) { ps.scale(1.4f, 1.4f, 1.4f); brick(ps, out, s.lightCoords, s.lamp, s.armed); }
        else { ps.scale(1.3f, 1.3f, 1.3f); round(ps, out, s.lightCoords, s.lamp, s.armed); }
        ps.popPose();
    }

    // ------------------------------------------------------------------ the two shapes, standing on y = 0
    /** A block of C-4: 30 by 17 by 9 centimetres, two straps of tape, a receiver with an aerial and a lamp. */
    public static void brick(PoseStack ps, SubmitNodeCollector out, int light, boolean lamp, boolean armed) {
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SKIN), (po, buf) -> {
            box(po, buf, -0.15f, 0, -0.085f, 0.15f, 0.09f, 0.085f, uv(0, 0, 40, 22), uv(40, 10, 64, 22), uv(0, 22, 40, 32), uv(40, 0, 62, 10), light);
            float[] dark = uv(40, 22, 52, 32);
            box(po, buf, -0.06f, 0.09f, -0.045f, 0.05f, 0.128f, 0.045f, dark, dark, dark, dark, light);
            float[] wire = uv(62, 22, 64, 32);
            box(po, buf, 0.030f, 0.128f, 0.022f, 0.040f, 0.235f, 0.032f, wire, wire, wire, wire, light);
            float[] led = lamp ? uv(58, 24, 60, 26) : armed ? uv(54, 24, 56, 26) : uv(54, 28, 56, 30);
            box(po, buf, -0.040f, 0.128f, -0.012f, -0.016f, 0.142f, 0.012f, led, led, led, led, lamp ? BRIGHT : light);
        });
    }

    /** The sticky grenade: the one from the cylinder, nose in, with a lamp on its tail. */
    public static void round(PoseStack ps, SubmitNodeCollector out, int light, boolean lamp, boolean armed) {
        if (mesh == null) mesh = GunItem.mesh("bulldog");
        ObjMesh.Part p = mesh.get("round_0");
        float[] t = GunItem.TINT[GrenadeEntity.STICKY];
        if (p != null) {
            ps.pushPose();
            ps.translate(0, 0.075f, 0);
            ps.mulPose(new Quaternionf().rotationX((float) Math.toRadians(-90)));                    // its nose looks along -z; here that is down into the skin
            ps.scale(1.6f, 1.6f, 1.6f);
            ps.translate(-p.pivot.x, -p.pivot.y, -p.pivot.z);
            out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(com.monolith.f35b.guard.Guard.texture(MonolithF35B.id("textures/entity/bulldog_mesh.skin"))), (po, buf) -> p.emit(po, buf, light, t[0], t[1], t[2], 1f));
            ps.popPose();
        }
        out.submitCustomGeometry(ps, RenderTypes.entityCutoutNoCull(SKIN), (po, buf) -> {
            float[] led = lamp ? uv(58, 24, 60, 26) : armed ? uv(54, 24, 56, 26) : uv(54, 28, 56, 30);
            box(po, buf, -0.014f, 0.150f, -0.014f, 0.014f, 0.172f, 0.014f, led, led, led, led, lamp ? BRIGHT : light);
        });
    }

    /** A corner of the picture, 64 by 32, as the box wants it. */
    private static float[] uv(int u0, int v0, int u1, int v1) { return new float[]{u0 / 64f, v0 / 32f, u1 / 64f, v1 / 32f}; }

    /** @param top,bottom,side,end which piece of the picture goes on the faces that look up, down, along z and along x */
    private static void box(PoseStack.Pose po, VertexConsumer b, float x0, float y0, float z0, float x1, float y1, float z1, float[] top, float[] bottom, float[] side, float[] end, int light) {
        quad(po, b, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, top, 0, 1, 0, light);
        quad(po, b, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, bottom, 0, -1, 0, light);
        quad(po, b, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, side, 0, 0, 1, light);
        quad(po, b, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, side, 0, 0, -1, light);
        quad(po, b, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, end, 1, 0, 0, light);
        quad(po, b, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, end, -1, 0, 0, light);
    }
    /** Four corners: upper left, lower left, lower right, upper right of the piece of picture. */
    private static void quad(PoseStack.Pose po, VertexConsumer b, float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, float[] t, float nx, float ny, float nz, int light) {
        put(po, b, ax, ay, az, t[0], t[1], nx, ny, nz, light); put(po, b, bx, by, bz, t[0], t[3], nx, ny, nz, light);
        put(po, b, cx, cy, cz, t[2], t[3], nx, ny, nz, light); put(po, b, dx, dy, dz, t[2], t[1], nx, ny, nz, light);
    }
    private static void put(PoseStack.Pose po, VertexConsumer b, float x, float y, float z, float u, float v, float nx, float ny, float nz, int light) {
        b.addVertex(po, x, y, z).setColor(1f, 1f, 1f, 1f).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(po, nx, ny, nz);
    }
}
