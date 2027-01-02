package com.monolith.f35b.test;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;

/** A man of the game with knees and elbows. Lengths in sixteenths as his skin has them, angles in degrees; he looks where the minus of his z axis goes. */
public final class Doll {
    private static final double PX = .9375 / 16;
    public final String skin; public boolean slim; public String eyes;
    /** Where his feet would stand, how he lies in the world, how large he is. */
    public V3 p = V3.ZERO; public Quat q = Quat.ID; public double k = 1;
    /** How far his hips are down; how he bends forward, to his right, and turns to his left from the hips up. */
    public double hip, lean, side, twist;
    /** To his left, up, towards his right shoulder. */
    public double headYaw, headPitch, headRoll;
    /** Arms and legs: forward, away from the body, and when forward outward; the bend of elbow or knee; the turn about its own axis. */
    public final double[] armR = {0, 4, 0, 6, 0}, armL = {0, 4, 0, 6, 0}, legR = {0, 1, 0, 0, 0}, legL = {0, 1, 0, 0, 0};
    /** Or where the palm or the sole is to be, in the world; whatever the angles say then counts for nothing. */
    public V3 handR, handL, footR, footL;
    /** After he has been drawn: his palms, his eyes, and which way his hands point. */
    public V3 palmR, palmL, face; public Quat gripR, gripL, gaze;
    /** The suit and the helmet of the mod that he wears, or null; nothing smaller than this is drawn of them, in sixteenths; what he carries in both hands. */
    public String suit, helm; public double least; public Wear.Arm arm; /** What shines in them does not. */ public boolean dim;
    public Doll(String skin) { this.skin = skin; }

    public Doll at(V3 p, double heading) { this.p = p; q = Quat.axisAngle(new V3(0, 1, 0), -Math.toRadians(heading)); return this; }
    public Doll arm(boolean right, double fwd, double out, double swing, double bend, double turn) { double[] a = right ? armR : armL; a[0] = fwd; a[1] = out; a[2] = swing; a[3] = bend; a[4] = turn; return this; }
    public Doll leg(boolean right, double fwd, double out, double swing, double bend) { double[] a = right ? legR : legL; a[0] = fwd; a[1] = out; a[2] = swing; a[3] = bend; return this; }

    private static Quat rx(double d) { return Quat.axisAngle(new V3(1, 0, 0), Math.toRadians(d)); }
    private static Quat ry(double d) { return Quat.axisAngle(new V3(0, 1, 0), Math.toRadians(d)); }
    private static Quat rz(double d) { return Quat.axisAngle(new V3(0, 0, 1), Math.toRadians(d)); }
    /** The turn that lays x y z along these three. */
    private static Quat frame(V3 x, V3 y) {
        y = y.norm(); x = x.sub(y.mul(x.dot(y))); if (x.len() < 1e-6) x = Math.abs(y.x) < .9 ? new V3(1, 0, 0).sub(y.mul(y.x)) : new V3(0, 0, 1).sub(y.mul(y.z)); x = x.norm(); V3 z = x.cross(y);
        double t = x.x + y.y + z.z, a, b, c, w, s;
        if (t > 0) { s = Math.sqrt(t + 1) * 2; w = s / 4; a = (y.z - z.y) / s; b = (z.x - x.z) / s; c = (x.y - y.x) / s; }
        else if (x.x > y.y && x.x > z.z) { s = Math.sqrt(1 + x.x - y.y - z.z) * 2; w = (y.z - z.y) / s; a = s / 4; b = (y.x + x.y) / s; c = (z.x + x.z) / s; }
        else if (y.y > z.z) { s = Math.sqrt(1 + y.y - x.x - z.z) * 2; w = (z.x - x.z) / s; a = (y.x + x.y) / s; b = s / 4; c = (z.y + y.z) / s; }
        else { s = Math.sqrt(1 + z.z - x.x - y.y) * 2; w = (x.y - y.x) / s; a = (z.x + x.z) / s; b = (z.y + y.z) / s; c = s / 4; }
        return new Quat(a, b, c, w).normalize();
    }

    /** A piece of a skin wrapped round a box: its width, height and depth, where it lies on the sheet, from which to which of its rows; grown by so much on every side. */
    private static void wrap(Ink i, double x0, double y1, double z0, int w, int h, int d, int u, int v, double r0, double r1, double grow, boolean top, boolean bottom) {
        double s = 1 / 64.0, x = x0 - grow, X = x0 + w + grow, z = z0 - grow, Z = z0 + d + grow, Y = y1 - r0 + (r0 == 0 ? grow : 0), y = y1 - r1 - (r1 == h ? grow : 0), a = (v + d + r0) * s, b = (v + d + r1) * s;
        V3 xf = new V3(X, 0, z), c0 = new V3(X, Y, z), c1 = new V3(x, Y, z), c2 = new V3(x, y, z), c3 = new V3(X, y, z), e0 = new V3(X, Y, Z), e1 = new V3(x, Y, Z), e2 = new V3(x, y, Z), e3 = new V3(X, y, Z); int W = 0xFFFFFF;
        i.quad(c0, c1, c2, c3, (u + d) * s, a, (u + d + w) * s, b, new V3(0, 0, -1), W); i.quad(e0, c0, c3, e3, u * s, a, (u + d) * s, b, new V3(1, 0, 0), W); i.quad(c1, e1, e2, c2, (u + d + w) * s, a, (u + 2 * d + w) * s, b, new V3(-1, 0, 0), W); i.quad(e1, e0, e3, e2, (u + 2 * d + w) * s, a, (u + 2 * d + 2 * w) * s, b, new V3(0, 0, 1), W);
        if (top) i.quad(e0, e1, c1, c0, (u + d) * s, v * s, (u + d + w) * s, (v + d) * s, new V3(0, 1, 0), W);
        if (bottom) i.quad(c3, c2, e2, e3, (u + d + w) * s, v * s, (u + d + 2 * w) * s, (v + d) * s, new V3(0, -1, 0), W);
    }

    /** Two bones from a joint: which way each goes and how the piece lies, in the frame it hangs in. */
    private record Limb(V3 joint, Quat upper, V3 knee, Quat lower) { }
    private static Limb byAngles(V3 j, double[] a, double side, double first, double bend) {
        double away = bend > 0 ? a[1] * Math.cos(Math.toRadians(a[0])) : a[1]; Quat u = rz(side * away).mul(ry(-side * a[2])).mul(rx(a[0])),                  // an arm that is up goes away from the head by the turn that would bring a hanging one to the body
             l = u.mul(ry(side * a[4])).mul(rx(bend * a[3])); return new Limb(j, u, j.add(u.rot(new V3(0, -first, 0))), l);
    }
    private static Limb byGoal(V3 j, V3 to, V3 pole, double first, double second, double bend) {
        V3 d = to.sub(j); double r = Math.max(Math.abs(first - second) + .02, Math.min(first + second - .02, d.len())); d = d.norm(); double ca = (first * first + r * r - second * second) / (2 * first * r), al = Math.acos(Math.max(-1, Math.min(1, ca)));
        V3 p = pole.sub(d.mul(pole.dot(d))); p = p.len() < 1e-6 ? new V3(0, 0, -1) : p.norm(); V3 u = d.mul(Math.cos(al)).add(p.mul(Math.sin(al))), knee = j.add(u.mul(first)), l = j.add(d.mul(r)).sub(knee).norm(), x = u.cross(l).mul(bend); if (x.len() < 1e-4) x = d.cross(p).mul(-bend); if (x.x < 0) x = x.neg();
        return new Limb(j, frame(x, u.neg()), knee, frame(x, l.neg()));
    }

    public void draw(Ink i) {
        i.home(); V3 up = q.rot(new V3(0, 1, 0)); i.on(skin, p.add(up.mul(1.1 * k)), false); i.push(); i.move(p).turn(q).size(PX * k);
        V3 hips = new V3(0, 12 - hip, 0); Quat trunk = ry(twist).mul(rz(-side)).mul(rx(-lean));
        // the legs hang from the hips and not from the trunk
        for (int s = 1; s >= -1; s -= 2) {
            V3 j = new V3(s * 1.95, 12 - hip, 0), goal = s > 0 ? footR : footL; Limb m = goal == null ? byAngles(j, s > 0 ? legR : legL, s, 6, -1) : byGoal(j, in(goal), new V3(s * .30, .1, -1), 6, 6, -1); int u = s > 0 ? 0 : 16, v = s > 0 ? 16 : 48, u2 = 0, v2 = s > 0 ? 32 : 48; if (suit == null) { limb(i, m, u, v, u2, v2, 4, -2, 0, 6, 1.0); continue; }
            String e = s > 0 ? "R" : "L"; i.push().move(m.joint).turn(m.upper); Wear.part(i, suit, "thigh" + e, new V3(s * 1.95, 12, 0), -99, 99, least, dim); i.pop(); i.push().move(m.knee).turn(m.lower); Wear.part(i, suit, "shin" + e, new V3(s * 1.95, 6, 0), -99, 99, least, dim); i.pop();
        }
        if (arm != null) { i.push().move(hips).turn(rx(-lean)); V3[] h = Wear.arm(i, arm); i.pop(); handR = h[0]; handL = h[1]; }      // it lies where he points it, whichever way his shoulders are turned, and his hands go there
        i.push().move(hips).turn(trunk);
        if (suit != null) Wear.part(i, suit, "torso", new V3(0, 12, 0), -99, 99, least, dim); else { wrap(i, -4, 12, -2, 8, 12, 4, 16, 16, 0, 12, 0, true, true); wrap(i, -4, 12, -2, 8, 12, 4, 16, 32, 0, 12, .25, true, true); }
        int w = slim ? 3 : 4; V3[] palm = new V3[2]; Quat[] grip = new Quat[2];
        for (int s = 1; s >= -1; s -= 2) {
            V3 j = new V3(s * 5.0, 10, 0), goal = s > 0 ? handR : handL; Limb m = goal == null ? byAngles(j, s > 0 ? armR : armL, s, 4, 1) : byGoal(j, trunk.inv(in(goal).sub(hips)), new V3(s * .75, -.9, .35), 4, 5.2, 1);
            if (suit == null) limb(i, m, s > 0 ? 40 : 32, s > 0 ? 16 : 48, s > 0 ? 40 : 48, s > 0 ? 32 : 48, w, s > 0 ? -1 : 1 - w, 2, 6, .8);
            else { String e = s > 0 ? "R" : "L"; i.push().move(m.joint).turn(m.upper); Wear.part(i, suit, "arm" + e, new V3(s * 5, 22, 0), 17.7, 99, least, dim); i.pop(); i.push().move(m.knee).turn(m.lower); Wear.part(i, suit, "arm" + e, new V3(s * 5, 18, 0), -99, 17.7, least, dim); i.pop(); } int n = s > 0 ? 0 : 1; i.push().move(m.knee).turn(m.lower); palm[n] = i.out(new V3(s * .5, -5.2, 0)); grip[n] = i.lies(); i.pop();
        }
        palmR = palm[0]; palmL = palm[1]; gripR = grip[0]; gripL = grip[1];
        i.push().move(0, 12, 0).turn(ry(headYaw - twist * 0).mul(rx(headPitch)).mul(rz(-headRoll))); if (helm == null) { wrap(i, -4, 8, -4, 8, 8, 8, 0, 0, 0, 8, 0, true, true); wrap(i, -4, 8, -4, 8, 8, 8, 32, 0, 0, 8, .5, true, true); } else Wear.part(i, "h_" + helm, "head", new V3(0, 24, 0), -99, 99, least, dim); face = i.out(new V3(0, 4, -4)); gaze = i.lies(); Quat h = i.lies(); V3 head = i.out(V3.ZERO); i.pop(); i.pop(); i.pop();
        if (eyes != null) { i.on(eyes, face, true); i.push().move(head).turn(h).size(PX * k); wrap(i, -4, 8, -4, 8, 8, 8, 0, 0, 0, 8, .05, false, false); i.pop(); }
    }
    /** A place of the world in his own sixteenths. */
    private V3 in(V3 w) { return q.inv(w.sub(p)).mul(1 / (PX * k)); }
    /** @param first where the joint sits below the upper edge, @param half rows of the upper piece; the lower one reaches a little into it, so that no light falls through a bent elbow */
    private static void limb(Ink i, Limb m, int u, int v, int u2, int v2, int w, double x0, double first, int half, double lap) {
        i.push().move(m.joint).turn(m.upper); wrap(i, x0 - (first == 0 ? 0 : 0), first, -2, w, 12, 4, u, v, 0, half, 0, true, false); wrap(i, x0, first, -2, w, 12, 4, u2, v2, 0, half, .25, true, false); i.pop();
        i.push().move(m.knee).turn(m.lower); wrap(i, x0, half, -2, w, 12, 4, u, v, half - lap, 12, -.02, true, true); wrap(i, x0, half, -2, w, 12, 4, u2, v2, half - lap, 12, .23, false, true); i.pop();
    }
}
