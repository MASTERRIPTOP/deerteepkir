package com.monolith.f35b.client;

/** The magnifying sight, shared by everything that has one. How it looks from inside is {@link Optics}. */
public final class Sight {
    /** Field of view factor of a sight without a scale of its own: about six times. */
    public static final float ZOOM = 0.17f;
    public static boolean zoomed;
    /** The camera eases into a new field of view; the marks have to follow the same curve. */
    public static float fov = 1, fovOld = 1;
    static boolean ticked;

    public static void tick(boolean on) { ticked = true; zoomed = on; fovOld = fov; fov += ((on ? factor() : 1f) - fov) * 0.5f; if (!on && fov > 0.995f) fov = 1; }
    /** What the field of view is multiplied by in the sight, at the magnification that is set. */
    public static float factor() { return Optics.set == null ? ZOOM : Optics.factor(); }
    /** Now, between two ticks. */
    public static float at(float pt) { return fovOld + (fov - fovOld) * pt; }
    /** The eye has just moved to another place on the vehicle: turn the head so the crosshair stays on the same spot. */
    public static void keepOn(net.minecraft.world.entity.Entity player, net.minecraft.world.phys.Vec3 spot, com.monolith.f35b.physics.V3 eye) {
        double x = spot.x - eye.x, y = spot.y - eye.y, z = spot.z - eye.z, h = Math.hypot(x, z);
        if (h < 6) return;
        player.setYRot((float) Math.toDegrees(Math.atan2(-x, z)));
        player.setXRot((float) -Math.toDegrees(Math.atan2(y, h)));
    }

    private Sight() { }
}
