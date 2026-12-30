package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Trail;
import com.monolith.f35b.physics.V3;
import net.minecraft.world.entity.Entity;

/**
 * A machine as it is seen by those who do not move it. On their side: the places that come over the net, played back evenly (physics/Trail), and whatever else
 * is drawn of it held back by the same moment, so that the turret does not turn before the hull. On the server: what has been told to the others, see net/Tracks.
 */
public final class Follow {
    /** Whoever has one. */
    public interface Seen {
        Follow follow();
        /** The way it lies now. */
        Quat lies();
        /** Server: writes everything down that is told to others, before anybody has been shown it. */
        default void tell() { }
    }

    private final Trail trail = new Trail();
    private final float[][] past = new float[12][];
    private int turn;
    private boolean shown;

    /** Server: number of the last state that came from its driver, how long it has stood still, how many states in a row were out of reach. */
    public int stamp, still, refused;
    public V3 told;
    public Quat toldQ;

    /** This side's clock, in ticks. */
    public static double now() { return net.minecraft.util.Util.getNanos() / 5e7; }

    // ------------------------------------------------------------------ the side that looks
    public void hear(int stamp, boolean far, double x, double y, double z, Quat q) { trail.add(stamp, far, x, y, z, q, now()); }

    /** It is moved from here: in the first moment from the newest place that is known and not from the one in the picture. When somebody else takes over, the picture goes on from there. */
    public void mine(Entity e, com.monolith.f35b.physics.Rigid r) {
        V3 at = shown ? newest() : null;
        if (at != null) { e.setPos(at.x, at.y, at.z); r.pos = at; r.q = trail.newestQ(); }
        trail.from(new V3(e.getX(), e.getY(), e.getZ()), r.q, r.vel.mul(0.05)); shown = false; forget();
    }
    /** What was kept from before somebody took the controls is nobody's present any more: a gun would fire again that fired an hour ago. */
    private void forget() { if (past[turn] != null) java.util.Arrays.fill(past, null); }

    /** Its way so far goes one lap on with it. */
    void lap(V3 d) { trail.lap(d.x, d.z); if (told != null) told = told.add(d); }

    /** Carried by something that is shown itself. */
    public void carried() { trail.clear(); shown = false; forget(); }

    /** One tick of the picture. @return false when nothing has been heard for a while: then it stays where the game itself puts it */
    public boolean show(Entity e, Quat q) {
        double now = now();
        shown = trail.live(now) && trail.play(now);
        if (shown) {
            V3 d = Lap.of(e.getX(), e.getY(), e.getZ(), trail.pos.x, trail.pos.y, trail.pos.z);
            if (d != null) Lap.place(e, d);                                                       // it has gone past the edge of the world: nothing is drawn on the way across
            e.setPos(trail.pos.x, trail.pos.y, trail.pos.z);
        }
        else trail.from(new V3(e.getX(), e.getY(), e.getZ()), q, V3.ZERO);
        return shown;
    }
    /** The way it lies in the picture, or null when the server's own word counts. */
    public Quat q() { return shown ? trail.rot : null; }
    /** Newest place that is known, for whoever takes the controls, or null. */
    public V3 newest() { return trail.live(now()) ? trail.newest() : null; }
    /** Ticks that the picture runs behind what is known. */
    public double behind() { return shown ? trail.behind : 0; }

    /** The first {@code n} of these values as they were when the picture was made, the rest as they are. */
    public float[] late(float[] v, int n) {
        past[turn = (turn + 1) % past.length] = v.clone();
        int k = shown ? Math.min(past.length - 1, (int) Math.round(trail.behind)) : 0;
        while (k > 0 && past[(turn - k + past.length) % past.length] == null) k--;      // it has only just begun: the oldest there is stays until the picture has caught up with it
        float[] o = past[(turn - k + past.length) % past.length];
        if (k > 0 && o != null && o.length == v.length) System.arraycopy(o, 0, v, 0, n);
        return v;
    }
    public float[] late(float[] v) { return late(v, v.length); }
}
