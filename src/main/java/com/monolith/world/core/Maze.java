package com.monolith.world.core;

/** A maze: cells side by side, every one of them can be reached from every other, and a few ways more than that so that one may walk in a ring. The same seed always gives the same one. */
public final class Maze {
    public final int w, h;
    private final byte[] open;                      // for every cell the sides that are open: 1 north, 2 east, 4 south, 8 west

    public Maze(int w, int h, int seed, int rings) {
        this.w = w; this.h = h; open = new byte[w * h]; boolean[] seen = new boolean[w * h]; int[] way = new int[w * h]; int n = 0, k = 0;
        way[n++] = 0; seen[0] = true;
        while (n > 0) {
            int at = way[n - 1], i = at % w, j = at / w, turn = Nz.hash(at, k++, seed) >>> 8, go = -1;
            for (int t = 0; t < 4 && go < 0; t++) { int d = (turn + t * ((turn >> 4 & 1) == 0 ? 1 : 3)) & 3, a = i + Canvas.du(d), b = j + Canvas.dv(d); if (a >= 0 && b >= 0 && a < w && b < h && !seen[b * w + a]) go = d; }
            if (go < 0) { n--; continue; }
            join(i, j, go); int to = (j + Canvas.dv(go)) * w + i + Canvas.du(go); seen[to] = true; way[n++] = to;
        }
        for (int t = 0, made = 0; made < rings && t < rings * 40; t++) {
            int at = (Nz.hash(t, 7, seed + 5) >>> 8) % (w * h), i = at % w, j = at / w, d = (Nz.hash(t, 9, seed + 5) >>> 8) & 3, a = i + Canvas.du(d), b = j + Canvas.dv(d);
            if (a < 0 || b < 0 || a >= w || b >= h || open(i, j, d)) continue; join(i, j, d); made++;
        }
    }
    private void join(int i, int j, int d) { open[j * w + i] |= (byte) (1 << d); open[(j + Canvas.dv(d)) * w + i + Canvas.du(d)] |= (byte) (1 << ((d + 2) & 3)); }
    /** Is there a way out of this cell to that side? */
    public boolean open(int i, int j, int side) { return (open[j * w + i] >> (side & 3) & 1) != 0; }
    /** How many ways lead out of a cell: one from a dead end. */
    public int ways(int i, int j) { return Integer.bitCount(open[j * w + i] & 15); }
    /** The side to which a dead end opens. */
    public int out(int i, int j) { for (int d = 0; d < 4; d++) if (open(i, j, d)) return d; return 0; }
    /** How many cells one can come to from the first one: all of them. For the trials. */
    public int reached() {
        boolean[] seen = new boolean[w * h]; int[] q = new int[w * h]; int n = 0, r = 0; q[n++] = 0; seen[0] = true;
        while (r < n) { int at = q[r++]; for (int d = 0; d < 4; d++) if (open(at % w, at / w, d)) { int to = (at / w + Canvas.dv(d)) * w + at % w + Canvas.du(d); if (!seen[to]) { seen[to] = true; q[n++] = to; } } }
        return n;
    }
}
