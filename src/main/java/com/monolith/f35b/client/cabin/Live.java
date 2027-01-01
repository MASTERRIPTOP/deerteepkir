package com.monolith.f35b.client.cabin;

import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What the needles and screens of a cabin show and how its controls stand, for one frame. */
public final class Live {
    /** Shares of the full scale, 0 to 1 and a little more. */
    public float rpm, torque, temp, fuel = 1, oil, damage;
    /** km/h, metres, m/s, degrees (0 north, 90 east), degrees up, degrees to the right. */
    public float kmh, alt, climb, heading, pitch, roll, g = 1;
    /** Controls, -1 to 1: right, pulled, right foot; 0 to 1: lever forward, lever up; radians: road wheels to the left. */
    public float stickX, stickY, yaw, throttle, coll, steer;
    public float door, doorR, rear, rearR, gear = 1, time, day;
    public boolean on, brake, lights, fast, ru;
    public double x, z;
    /** Where the sight looks, radians from the nose: left, up. */
    public float aimAz, aimEl;
    public String name = "";
    public String[] arms = {};
    public int[] ammo = {}, full = {};
    public int weapon = -1;
    /** Under the armour: how far the gun has run back, metres; how far the loading has got, 1 when it is done; the share of the rounds that is left. */
    public float recoil, load = 1, left = 1;
    /** How far the way out behind is open. */
    public float ramp;
    /** How far the breech stands open. */
    public float open() { return Math.clamp((load - 0.005f) / 0.03f, 0, 1) * (1 - Math.clamp((load - 0.80f) / 0.08f, 0, 1)); }

    /** Attitude and heading from the rotation of the hull. */
    public Live turn(Quaternionf q) {
        Vector3f f = q.transform(new Vector3f(0, 0, -1)), r = q.transform(new Vector3f(1, 0, 0)), u = q.transform(new Vector3f(0, 1, 0));
        pitch = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f.y))));
        roll = (float) Math.toDegrees(Math.atan2(-r.y, u.y));
        heading = (float) (Math.toDegrees(Math.atan2(f.x, -f.z)) + 360) % 360;
        return this;
    }

    /** Aim given as a direction in the world. */
    public Live aim(Quaternionf q, float x, float y, float z) {
        Vector3f a = q.transformInverse(new Vector3f(x, y, z));
        aimAz = (float) Math.atan2(-a.x, -a.z); aimEl = (float) Math.atan2(a.y, Math.hypot(a.x, a.z));
        return this;
    }
}
