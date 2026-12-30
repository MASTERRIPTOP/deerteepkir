package com.monolith.f35b.physics;

import java.util.Arrays;

/**
 * What somebody else drives, as it is seen from here. Where it was comes over the net in pieces: two at once, none for a moment, one late. Shown as they come
 * they make a jerk each. So every piece carries the number of the tick it was made in, they are laid out on their own time again, and the picture runs a little
 * behind them, by as much as this connection needs and no more, along a curve through them. When the next one is late the machine goes on the way it went, and
 * what it was wrong by is made good over a few ticks, never at once. Pure Java, time in ticks.
 */
public final class Trail {
    private static final int N = 32;
    /** Size of the world that repeats itself. */
    private static final double LAP = 16384;
    private final int[] at = new int[N];
    private final double[] x = new double[N], y = new double[N], z = new double[N];
    private final Quat[] q = new Quat[N];
    private int n;
    /** How long the last pieces were on their way, against the quickest of them. */
    private final double[] way = new double[48];
    private int ways, wayAt;
    private boolean source;

    private double head = Double.NaN, wait = 2, heard = -1e9;
    private V3 offset = V3.ZERO, expect, pace = V3.ZERO;
    private Quat turn = Quat.ID, expectQ;

    /** The picture of this tick. */
    public V3 pos = V3.ZERO;
    public Quat rot = Quat.ID;
    /** Ticks that the picture is behind what is known. */
    public double behind;

    public void clear() { n = ways = wayAt = 0; head = Double.NaN; heard = -1e9; offset = V3.ZERO; turn = Quat.ID; expect = null; expectQ = null; behind = 0; }

    /** Everything known of the way goes that far on: the world is a ring. */
    public void lap(double dx, double dz) {
        for (int i = 0; i < n; i++) { x[i] += dx; z[i] += dz; }
        V3 d = new V3(dx, 0, dz); pos = pos.add(d); if (expect != null) expect = expect.add(d);
    }

    /** What is shown now comes from elsewhere; the way goes on from there as soon as pieces come again. */
    public void from(V3 at, Quat r, V3 speed) { if (n > 0) clear(); pos = at; rot = r; pace = speed; expect = at.add(speed); expectQ = r; expectAt = Double.NaN; }

    /**
     * A piece has come.
     * @param stamp number of the tick it was made in, by the clock of whoever moves it; @param far that clock is a player's and not the server's; @param now this side's clock, in ticks
     */
    public void add(int stamp, boolean far, double px, double py, double pz, Quat pq, double now) {
        if (n > 0 && (far != source || stamp <= at[n - 1] - 200 || stamp > at[n - 1] + 200)) { n = ways = wayAt = 0; head = Double.NaN; }      // somebody else moves it now
        source = far;
        if (n > 0) {
            int l = n - 1;
            double lx = Math.rint((px - x[l]) / LAP) * LAP, lz = Math.rint((pz - z[l]) / LAP) * LAP;
            if (lx != 0 || lz != 0) lap(lx, lz);                                                                         // past the edge of the world: the same way, one lap on
            double d = Math.abs(px - x[l]) + Math.abs(py - y[l]) + Math.abs(pz - z[l]);
            if (d > 64 + 40.0 * Math.max(1, stamp - at[l])) { clear(); source = far; }                                     // put somewhere else: nobody flies there
            else if (stamp <= at[l]) return;
        }
        if (n == N) { int k = N / 4; System.arraycopy(at, k, at, 0, N - k); System.arraycopy(x, k, x, 0, N - k); System.arraycopy(y, k, y, 0, N - k); System.arraycopy(z, k, z, 0, N - k); System.arraycopy(q, k, q, 0, N - k); n -= k; }
        at[n] = stamp; x[n] = px; y[n] = py; z[n] = pz; q[n] = n > 0 && dot(q[n - 1], pq) < 0 ? new Quat(-pq.x, -pq.y, -pq.z, -pq.w) : pq; n++;
        way[wayAt] = now - stamp; wayAt = (wayAt + 1) % way.length; ways = Math.min(ways + 1, way.length);
        heard = now;
    }
    private static double dot(Quat a, Quat b) { return a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w; }

    /** Newest place that is known, null if there is none. */
    public V3 newest() { return n == 0 ? null : new V3(x[n - 1], y[n - 1], z[n - 1]); }
    public Quat newestQ() { return n == 0 ? null : q[n - 1]; }
    /** Something has been heard lately. */
    public boolean live(double now) { return n > 0 && now - heard < 25; }

    /** One tick of this side goes by. @return false if there is nothing to show */
    public boolean play(double now) {
        if (n == 0) return false;
        double[] w = Arrays.copyOf(way, ways); Arrays.sort(w);
        double quick = w[ways / 10], slow = w[Math.min(ways - 1, (int) (ways * 0.92))], need = clamp(slow - quick + 0.9, 1.1, 9);
        wait += clamp(need - wait, -0.02, 0.15);                                // more at once when the net gets worse, less only slowly
        double goal = now - quick - wait;
        boolean fresh = Double.isNaN(head) || Math.abs(goal - head) > 14;
        if (fresh) head = Math.min(goal, at[n - 1]); else { double off = goal - head; head += 1 + clamp(off * 0.10, -0.25, 0.25); }
        V3 p = place(head); Quat r = pose(head);
        if (!fresh && expect != null) {                                         // what was shown so far had been guessed: the difference is not jumped over
            V3 d = expect.add(pace.mul(head - expectAt)).sub(p);
            double l = d.len();
            if (l > 6 + pace.len() * 4) { offset = V3.ZERO; turn = Quat.ID; }
            else {
                if (l > 1e-4) offset = offset.add(d);
                turn = turn.mul(expectQ.mul(inv(r))).normalize();
            }
        } else if (fresh && expect != null) {
            V3 d = pos.add(pace).sub(p);
            if (d.len() < 6) { offset = d; turn = rot.mul(inv(r)).normalize(); } else { offset = V3.ZERO; turn = Quat.ID; }
        }
        pos = p.add(offset); rot = turn.mul(r).normalize();
        offset = offset.mul(0.78); turn = Quat.slerp(turn, Quat.ID, 0.24);
        expectAt = head + 1; expect = place(expectAt); expectQ = pose(expectAt); pace = place(expectAt + 0.5).sub(place(expectAt - 0.5));
        behind = Math.max(0, now - quick - head);
        return true;
    }
    private double expectAt;

    private int before(double t) { int i = n - 1; while (i > 0 && at[i] > t) i--; return i; }
    private V3 at(int i) { return new V3(x[i], y[i], z[i]); }
    /** Speed at a piece, metres a tick: from its neighbours. */
    private V3 speed(int i) { int a = Math.max(0, i - 1), b = Math.min(n - 1, i + 1); return a == b ? V3.ZERO : at(b).sub(at(a)).mul(1.0 / (at[b] - at[a])); }

    private V3 place(double t) {
        if (n == 1 || t <= at[0]) return at(0);
        int i = before(t);
        if (i == n - 1) {                                                       // nothing newer yet: on as it went, and no further than a moment
            double d = ahead(t - at[i]);
            V3 v = speed(i), b = n > 2 ? speed(i - 1) : v, a = v.sub(b).mul(0.5);
            if (a.len() > 0.12) a = a.norm().mul(0.12);
            return at(i).add(v.mul(d)).add(a.mul(Math.min(d, 2) * d * 0.5));
        }
        double h = at[i + 1] - at[i], u = (t - at[i]) / h, u2 = u * u, u3 = u2 * u;
        V3 a = at(i), b = at(i + 1), va = speed(i).mul(h), vb = speed(i + 1).mul(h);
        return a.mul(2 * u3 - 3 * u2 + 1).add(va.mul(u3 - 2 * u2 + u)).add(b.mul(3 * u2 - 2 * u3)).add(vb.mul(u3 - u2));
    }
    /** How far on it is taken when nothing comes: as it went for two ticks, then slower and slower, and never more than four. */
    private static double ahead(double d) { return d <= 2 ? d : 2 + 2 * (1 - Math.exp(-(d - 2) / 2)); }

    private Quat pose(double t) {
        if (n == 1 || t <= at[0]) return q[0];
        int i = before(t);
        if (i == n - 1) {
            Quat step = q[i].mul(inv(q[i - 1])); double d = ahead(t - at[i]) / (at[i] - at[i - 1]);
            if (step.w < 0) step = new Quat(-step.x, -step.y, -step.z, -step.w);
            double s = Math.sqrt(step.x * step.x + step.y * step.y + step.z * step.z);
            if (s < 1e-7) return q[i];
            double an = 2 * Math.atan2(s, step.w) * Math.min(d, 2.5);
            return Quat.axisAngle(new V3(step.x / s, step.y / s, step.z / s), an).mul(q[i]).normalize();
        }
        return Quat.slerp(q[i], q[i + 1], (t - at[i]) / (at[i + 1] - at[i]));
    }
    private static Quat inv(Quat a) { return new Quat(-a.x, -a.y, -a.z, a.w); }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }
}
