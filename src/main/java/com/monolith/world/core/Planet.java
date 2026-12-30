package com.monolith.world.core;

import static com.monolith.world.core.B.*;

/**
 * The whole world in blocks. Ask it for a chunk and it gives the ground with everything that stands on it; nothing is kept in files,
 * the same place always comes out the same.
 */
public final class Planet {
    private static volatile Planet one;
    public static Planet get() { Planet p = one; if (p == null) synchronized (Planet.class) { p = one; if (p == null) one = p = new Planet(); } return p; }

    /**
     * The edition of the plan: 0 the map 1.2.0 and older; 1 the map 1.3.0, with order on the roads; 2 the map 1.4.0, with a square of its own for those who
     * come, more bunkers, the catacombs and the locks of the vault; 3 the map 1.5.0, with stores of shells, batteries, trenches, garrison towns, dead districts, a power
     * station and what has fallen from the sky, and with more houses on the bases there were. A chunk remembers under which it was made, and is brought up to this one from there.
     */
    public static final int NOW = 3;

    public final Layout layout;
    /** The short names of the capitals that are peaceful, said before the plan is first asked for. Null: all of them, as the plan itself has it. */
    public static volatile java.util.Set<String> peaceful;
    private Planet() { long t = System.nanoTime(); layout = new Layout(); java.util.Set<String> only = peaceful; if (only != null) for (Site s : layout.sites) if (s.peace && !only.contains(s.id)) s.peace = false; System.out.println("[monolith_world] the world is laid out: " + layout.sites.size() + " places, " + layout.roads.count() + " roads, " + (System.nanoTime() - t) / 1000000 + " ms"); }

    /** One column of land as it would be with the roads and the building plots levelled. */
    public Layout.Col col(int x, int z) { return layout.col(x, z, new Layout.Col()); }
    /** The highest solid block. */
    public int ground(int x, int z) { return layout.col(x, z, new Layout.Col()).top; }
    public int biome(int x, int z) { return layout.col(x, z, new Layout.Col()).biome; }

    public static int index(int x, int y, int z) { return (y - Geo.MIN_Y) << 8 | (z & 15) << 4 | (x & 15); }

    /** 16 x 384 x 16 blocks, index (y + 64) << 8 | z << 4 | x. */
    public short[] chunk(int cx, int cz) { short[] b = land(cx, cz, NOW); layout.build(b, cx, cz); return b; }
    /**
     * The chunk as this plan has it and as the plan of an older edition had it: {now, then}. The land is the same in both but for the last stretch
     * of a few roads, which the map 1.2.0 brought to their gates at the wrong level, and under the places that have been added since.
     */
    public short[][] both(int cx, int cz, int ed) { short[] b = land(cx, cz, NOW), o = ed == 0 && layout.roads.regraded(cx, cz) || layout.added(cx, cz, ed) ? land(cx, cz, ed) : b.clone(); layout.build(b, cx, cz, NOW); layout.build(o, cx, cz, ed); return new short[][]{b, o}; }
    public short[][] both(int cx, int cz) { return both(cx, cz, 0); }
    /** The bare land of a chunk, with the plots levelled and the roads cut, and nothing standing on it. */
    private short[] land(int cx, int cz, int ed) {
        short[] b = new short[Geo.HEIGHT << 8];
        int x0 = cx << 4, z0 = cz << 4;
        Layout.Col[] cols = new Layout.Col[18 * 18];
        for (int j = -1; j <= 16; j++) for (int i = -1; i <= 16; i++) cols[(j + 1) * 18 + i + 1] = layout.col(x0 + i, z0 + j, new Layout.Col(), ed);
        for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) {
            Layout.Col c = cols[(j + 1) * 18 + i + 1]; int x = x0 + i, z = z0 + j, h = c.top;
            int slope = Math.max(Math.max(Math.abs(h - cols[(j + 1) * 18 + i].top), Math.abs(h - cols[(j + 1) * 18 + i + 2].top)), Math.max(Math.abs(h - cols[j * 18 + i + 1].top), Math.abs(h - cols[(j + 2) * 18 + i + 1].top)));
            Ground.column(b, i, j, x, z, c, slope);
        }
        return b;
    }
}
