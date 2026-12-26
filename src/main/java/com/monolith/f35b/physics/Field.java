package com.monolith.f35b.physics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Lays the rows for a farm drone: finds the bed next to it and covers it like a lawn mower. Pure Java. */
public final class Field {
    /** Width of one pass, blocks. */
    public static final int SWATH = 7;

    /** @param cells {x, z} of every planted block around  @return x and z of the turning points, empty when nothing grows nearby */
    public static int[] plan(List<int[]> cells, double x, double z, int most) {
        if (cells.isEmpty()) return new int[0];
        Map<Long, int[]> left = new HashMap<>();
        int[] seed = null; double best = 1e18;
        for (int[] c : cells) {
            left.put(key(c[0], c[1]), c);
            double d = Math.hypot(c[0] + 0.5 - x, c[1] + 0.5 - z);
            if (d < best) { best = d; seed = c; }
        }
        // the bed: everything that hangs together, ditches and paths up to two blocks wide included
        List<int[]> bed = new ArrayList<>();
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        todo.add(left.remove(key(seed[0], seed[1])));
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            bed.add(c);
            for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { int[] n = left.remove(key(c[0] + i, c[1] + j)); if (n != null) todo.add(n); }
        }
        int x0 = 1 << 30, x1 = -x0, z0 = x0, z1 = -x0;
        for (int[] c : bed) { x0 = Math.min(x0, c[0]); x1 = Math.max(x1, c[0]); z0 = Math.min(z0, c[1]); z1 = Math.max(z1, c[1]); }
        int a = x1 - x0 >= z1 - z0 ? 0 : 1, b = 1 - a, lo = a == 0 ? z0 : x0, wide = (a == 0 ? z1 - z0 : x1 - x0) + 1, n = (wide + SWATH - 1) / SWATH;
        List<int[]> rows = new ArrayList<>();                                            // {across, from, to}
        for (int i = 0; i < n; i++) {
            double s0 = lo + (double) wide * i / n, s1 = lo + (double) wide * (i + 1) / n;
            int from = 1 << 30, to = -from;
            for (int[] c : bed) if (c[b] + 0.5 >= s0 && c[b] + 0.5 < s1) { from = Math.min(from, c[a]); to = Math.max(to, c[a]); }
            if (from > to) continue;
            int in = Math.min(2, (to - from) / 2);                                       // the spray reaches three blocks ahead
            rows.add(new int[]{(int) Math.floor((s0 + s1) / 2), from + in, to - in});
        }
        // four corners to begin from: the nearest one wins
        int[] path = null; best = 1e18;
        for (int turn = 0; turn < 4; turn++) {
            int[] p = new int[Math.min(most, rows.size() * 2) / 2 * 4];
            for (int i = 0; i < p.length / 4; i++) {
                int[] r = rows.get((turn & 1) == 0 ? i : rows.size() - 1 - i);
                boolean back = (i + (turn >> 1)) % 2 == 1;
                p[i * 4 + a] = back ? r[2] : r[1]; p[i * 4 + b] = r[0];
                p[i * 4 + 2 + a] = back ? r[1] : r[2]; p[i * 4 + 2 + b] = r[0];
            }
            double d = Math.hypot(p[0] + 0.5 - x, p[1] + 0.5 - z);
            if (d < best) { best = d; path = p; }
        }
        return path;
    }

    private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }
    private Field() { }
}
