package com.monolith.f35b.client.mesh;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.CameraRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The cone of the player's picture. What turns its back on him has long been left out; but whoever sits in a cockpit or stands beside a ship has three quarters of it
 * next to him and behind him, and a telephone wrote all of that anew for every picture.
 *
 * @param x which way he looks, in the world  @param cos of the angle from the middle of the picture to its corner
 */
public record Gaze(float x, float y, float z, float cos, float sin) {
    /** For comparison only: everything is written, wherever it lies. */
    public static boolean whole;
    /** How wide the game drew the world last, from the lower edge to the upper one, in degrees. */
    public static float fov;
    /** The one for the machine that is being handed in now. */
    public static Gaze here;

    /** Null: nobody knows, or he sees too much for it to matter. */
    public static Gaze of(CameraRenderState cam) {
        Minecraft mc = Minecraft.getInstance();
        if (whole || fov < 1 || cam == null || cam.orientation == null || mc.player == null || mc.player.hasEffect(net.minecraft.world.effect.MobEffects.NAUSEA)) return null;
        double wide = Math.max(1.78, mc.getWindow().getWidth() / (double) Math.max(1, mc.getWindow().getHeight()));
        double half = Math.atan(Math.tan(Math.toRadians(Math.min(160, fov) / 2)) * Math.sqrt(1 + wide * wide)) + (mc.player.hurtTime > 0 ? 0.30 : 0.06);      // a blow makes the picture stagger
        if (half > 1.45) return null;
        Vector3f l = new Quaternionf(cam.orientation).transform(new Vector3f(0, 0, -1));
        return new Gaze(l.x, l.y, l.z, (float) Math.cos(half), (float) Math.sin(half));
    }

    /** What is written when its turn comes knows then which way he looked when it was handed in. */
    public static SubmitNodeCollector.CustomGeometryRenderer with(SubmitNodeCollector.CustomGeometryRenderer g) {
        Gaze c = here;
        if (c == null) return g;
        return (po, buf) -> { Gaze was = ObjMesh.cone; ObjMesh.cone = c; try { g.render(po, buf); } finally { ObjMesh.cone = was; } };
    }

    /** The same direction in the frame of a part that stands in the world like this. */
    public static Vector3f into(Gaze g, float m00, float m01, float m02, float m10, float m11, float m12, float m20, float m21, float m22, float scale) {
        float u = (float) (1 / Math.sqrt(scale));
        return new Vector3f((m00 * g.x + m01 * g.y + m02 * g.z) * u, (m10 * g.x + m11 * g.y + m12 * g.z) * u, (m20 * g.x + m21 * g.y + m22 * g.z) * u);
    }

    /** 0: the ball lies wholly beside the picture, 2: wholly in it, 1: neither. v: from the eye to its middle; l: which way he looks. */
    int ball(float vx, float vy, float vz, float r, float lx, float ly, float lz) {
        float along = vx * lx + vy * ly + vz * lz, beside = (float) Math.sqrt(Math.max(0, vx * vx + vy * vy + vz * vz - along * along)), out = beside * cos - along * sin;
        return out > r ? 0 : out < -r ? 2 : 1;
    }
}
