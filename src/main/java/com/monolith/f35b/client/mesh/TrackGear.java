package com.monolith.f35b.client.mesh;

import com.mojang.blaze3d.vertex.PoseStack;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.TankModel;
import net.minecraft.util.Mth;

/** Road wheels and links of a launcher on tracks, laid out every frame. */
public final class TrackGear {
    private static final float TH = 0.040f;
    /** One kind of running gear: road wheel radius, half track gauge, {z, y, radius} of both ends, return rollers, links. */
    private record Kind(double[] axle, float rw, float x, float[] rear, float[] front, float[] rollers, float rollerY, int links) { }
    private static final Kind T72 = new Kind(TankModel.T90M.wheelZ, 0.375f, 1.395f, new float[]{2.98f, 0.72f, 0.295f}, new float[]{-3.00f, 0.73f, 0.29f}, new float[]{-1.72f, 0f, 1.72f}, 0.885f, 104),
            LEOPARD = new Kind(Rig.GEPARD.axle, 0.33f, 1.36f, new float[]{2.98f, 0.80f, 0.30f}, new float[]{-3.02f, 0.78f, 0.28f}, new float[]{-1.75f, -0.35f, 1.05f, 2.2f}, 0.96f, 100);
    private final ObjMesh mesh;
    private final Kind g;
    public TrackGear(ObjMesh mesh, Rig.Spec k) { this.mesh = mesh; g = k.rear != null ? new Kind(k.axle, (float) k.wheelR, (float) k.wheelX, f(k.rear), f(k.frontWheel), f(k.rollers), (float) k.rollerY, k.links) : k.kin == Rig.GEPARD ? LEOPARD : T72; }
    public TrackGear(ObjMesh mesh, com.monolith.f35b.physics.Pickup.Spec k) { this.mesh = mesh; g = new Kind(k.roads, (float) k.R, (float) k.tx, f(k.rear), f(k.front), f(k.rollers), (float) k.rollerY, k.links); }
    private static float[] f(double[] d) { float[] r = new float[d.length]; for (int i = 0; i < r.length; i++) r[i] = (float) d[i]; return r; }

    /** @param travel suspension travel, left and right of each axle in turn */
    public void emit(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buf, int light, float dist, float[] travel, int side) {
        boolean left = side == 0;
        float RW = g.rw, BASE = RW + 2 * TH - 0.035f, x = left ? -g.x : g.x;
        int LINKS = g.links;
        float[][] c = new float[2 + g.axle.length][];
        c[0] = new float[]{g.rear[0], g.rear[1], g.rear[2] + TH};
        c[1] = new float[]{g.front[0], g.front[1], g.front[2] + TH};
        ObjMesh.Part road = mesh.get("road"), link = mesh.get("link");
        for (int i = 0; i < g.axle.length; i++) {
            float z = (float) g.axle[i], y = BASE + travel[i * 2 + side], a = -dist / RW;
            c[2 + i] = new float[]{z, y, RW + TH};
            road.emitAt(pose, buf, light, left, Mth.cos(a), Mth.sin(a), x, y, z);
        }
        spin(pose, buf, light, "idler", left, -dist / g.front[2], x, g.front[1], g.front[0]);
        spin(pose, buf, light, "sprocket", left, -dist / g.rear[2], x, g.rear[1], g.rear[0]);
        for (float z : g.rollers) spin(pose, buf, light, "roller", left, -dist / 0.11f, x, g.rollerY, z);

        int n = belt(c);
        float total = len[n - 1], pitch = total / LINKS, phase = dist - pitch * (float) Math.floor(dist / pitch);
        int step = link.from(pose) == link ? 1 : 2;                            // from afar one plate stands for two links
        for (int i = 0, j = 0; i < LINKS; i += step) {
            float s = i * pitch + phase;
            while (j < n - 2 && len[j + 1] < s) j++;
            float l = Math.max(1e-6f, len[j + 1] - len[j]), u = (s - len[j]) / l;
            float dz = (bz[j + 1] - bz[j]) / l, dy = (by[j + 1] - by[j]) / l;
            // +Z of the link follows the belt, +Y faces the wheels
            link.emitAt(pose, buf, light, false, dz, -dy, x, by[j] + (by[j + 1] - by[j]) * u, bz[j] + (bz[j + 1] - bz[j]) * u);
        }
    }

    private void spin(PoseStack.Pose pose, com.mojang.blaze3d.vertex.VertexConsumer buf, int light, String n, boolean flip, float a, float x, float y, float z) {
        mesh.get(n).emitAt(pose, buf, light, flip, Mth.cos(a), Mth.sin(a), x, y, z);
    }

    private final float[] bz = new float[256], by = new float[256], len = new float[256];

    /** Closed path of the track around the circles {z, y, r}: sprocket, idler, then the road wheels front to back. */
    private int belt(float[][] c) {
        int n = c.length, k = 0;
        float[] az = new float[n], ay = new float[n], ez = new float[n], ey = new float[n], ang = new float[n];
        for (int i = 0; i < n; i++) {
            float[] a = c[i], b = c[(i + 1) % n];
            float dz = b[0] - a[0], dy = b[1] - a[1], l = (float) Math.hypot(dz, dy);
            dz /= l; dy /= l;
            float s = Mth.clamp((a[2] - b[2]) / l, -1, 1), q = (float) Math.sqrt(1 - s * s), nz = dy * q + dz * s, ny = -dz * q + dy * s;
            az[i] = a[0] + nz * a[2]; ay[i] = a[1] + ny * a[2]; ez[i] = b[0] + nz * b[2]; ey[i] = b[1] + ny * b[2];
            ang[i] = (float) Math.atan2(ny, nz);
        }
        for (int i = 0; i < n; i++) {
            int steps = i == 0 ? 32 : 1;
            for (int j = 0; j <= steps; j++) {
                float t = j / (float) steps;
                bz[k] = az[i] + (ez[i] - az[i]) * t;
                by[k++] = ay[i] + (ey[i] - ay[i]) * t - (i == 0 ? 0.03f * Math.abs(Mth.sin(t * Mth.PI * 4)) : 0);   // sag between rollers
            }
            float[] w = c[(i + 1) % n];
            float d = ang[(i + 1) % n] - ang[i];
            while (d > Mth.PI) d -= Mth.TWO_PI;
            while (d < -Mth.PI) d += Mth.TWO_PI;
            if (d < 0 && (i == 0 || i == n - 1)) d += Mth.TWO_PI;                // round the two ends the long way
            if (d > 0.05f) for (int j = 1, m = Math.max(2, (int) (d / 0.15f)); j < m; j++) {
                float a = ang[i] + d * j / m;
                bz[k] = w[0] + w[2] * Mth.cos(a);
                by[k++] = w[1] + w[2] * Mth.sin(a);
            }
        }
        bz[k] = bz[0]; by[k++] = by[0];
        len[0] = 0;
        for (int i = 1; i < k; i++) len[i] = len[i - 1] + (float) Math.hypot(bz[i] - bz[i - 1], by[i] - by[i - 1]);
        return k;
    }
}
