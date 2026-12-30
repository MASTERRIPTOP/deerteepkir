package com.monolith.world.core;

import java.util.ArrayList;
import java.util.List;

/** Where everything is: the places people built and the roads between them. Made once, the same every time. */
public final class Layout {
    /** One column of land after the builders have been over it. */
    public static final class Col {
        public int top, biome, land;
        public double h;
        public float river = 1, mount, temp;
        public double moist;
        /** Not 0: the ground is paved with this, and under it lies {@link #under}. */
        public short cover, under;
        /** Water that somebody dug: a harbour, a channel. dry: a pit under the level of the sea that is kept empty. */
        public boolean wet, dry;
        /** The place that owns this column, or null. */
        public Site site;
        /** On a road: 0 no, 1 the carriageway, 2 the verge. */
        public int road;
        final Geo.Spot spot = new Geo.Spot();
    }

    public final List<Site> sites = new ArrayList<>();
    public final Roads roads;
    private static final int CELL = 256, CELLS = Geo.SIZE / CELL;
    private final Site[][] near = new Site[CELLS * CELLS][];
    private static final Site[] NONE = new Site[0];

    Layout() {
        Plan.sites(this);
        index();
        Roads r = new Roads(this); Plan.roads(this, r);
        roads = r;
        int had = sites.size(); Plan.later(this); Plan.latest(this); if (sites.size() > had) index();                 // the roads know nothing of these, and so they run as they ran before
    }

    /** Puts a place on the map; false if it would overlap one that is there already. */
    boolean add(Site s) {
        for (Site o : sites) if (Geo.dist(s.x, s.z, o.x, o.z) < Math.hypot(s.hu, s.hv) + Math.hypot(o.hu, o.hv) + 40 && overlap(s, o, 30)) return false;
        s.layout = this; sites.add(s); return true;
    }
    private static boolean overlap(Site a, Site b, int gap) {
        int ax = a.rot % 2 == 0 ? a.hu : a.hv, az = a.rot % 2 == 0 ? a.hv : a.hu, bx = b.rot % 2 == 0 ? b.hu : b.hv, bz = b.rot % 2 == 0 ? b.hv : b.hu;
        return Math.abs(Geo.delta(a.x, b.x)) < ax + bx + gap && Math.abs(Geo.delta(a.z, b.z)) < az + bz + gap;
    }
    private void index() {
        List<List<Site>> l = new ArrayList<>(); for (int i = 0; i < near.length; i++) l.add(null);
        for (Site s : sites) {
            int r = s.reach() + 2, a0 = Math.floorDiv(s.x - r + Geo.HALF, CELL), a1 = Math.floorDiv(s.x + r + Geo.HALF, CELL), b0 = Math.floorDiv(s.z - r + Geo.HALF, CELL), b1 = Math.floorDiv(s.z + r + Geo.HALF, CELL);
            for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) { int k = Math.floorMod(b, CELLS) * CELLS + Math.floorMod(a, CELLS); if (l.get(k) == null) l.set(k, new ArrayList<>()); if (!l.get(k).contains(s)) l.get(k).add(s); }
        }
        for (int i = 0; i < near.length; i++) near[i] = l.get(i) == null ? NONE : l.get(i).toArray(NONE);
    }
    /** The places that may have changed the land here. */
    public Site[] near(int x, int z) { return near[((Geo.wrap(z) + Geo.HALF) / CELL) * CELLS + (Geo.wrap(x) + Geo.HALF) / CELL]; }

    /** The land as nature left it. */
    public Col wild(int x, int z, Col c) {
        x = Geo.wrap(x); z = Geo.wrap(z);
        Geo.Spot s = Geo.at(x + 0.5, z + 0.5, c.spot);
        c.h = s.height; c.land = s.land; c.river = (float) s.river; c.mount = (float) s.mount; c.temp = (float) s.temp; c.moist = s.wet; c.cover = 0; c.under = 0; c.site = null; c.wet = false; c.dry = false; c.road = 0;
        c.biome = Geo.biome(s, x, z); c.top = (int) Math.floor(c.h);
        return c;
    }
    public Col col(int x, int z, Col c) { return col(x, z, c, Planet.NOW); }
    /** ed: as which map has it, see {@link Planet#NOW}. */
    public Col col(int x, int z, Col c, int ed) {
        x = Geo.wrap(x); z = Geo.wrap(z);
        wild(x, z, c);
        Site[] n = near == null ? NONE : near[((z + Geo.HALF) / CELL) * CELLS + (x + Geo.HALF) / CELL];
        for (Site s : n) { if (s.since > ed) continue; double dx = Geo.delta(s.x, x), dz = Geo.delta(s.z, z); if (Math.abs(dx) > s.reach() || Math.abs(dz) > s.reach()) continue; s.shape(s.lu(dx, dz), s.lv(dx, dz), c); }
        if (roads != null) roads.shape(x, z, c, ed == 0);
        if (c.wet && (c.biome == Geo.FROZEN_OCEAN || c.biome == Geo.FROZEN_RIVER || c.biome == Geo.SNOWY_BEACH || c.biome == Geo.SNOWY_PLAINS || c.biome == Geo.SNOWY_TAIGA)) c.biome = Geo.COLD_OCEAN;      // a harbour is kept free of ice
        c.top = (int) Math.floor(c.h);
        return c;
    }

    void build(short[] b, int cx, int cz) { build(b, cx, cz, Planet.NOW); }
    void build(short[] b, int cx, int cz, int ed) {
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        for (Site s : near(x, z)) { if (s.since > ed) continue; double dx = Geo.delta(s.x, x), dz = Geo.delta(s.z, z); int r = (int) Math.hypot(s.hu, s.hv) + 24; if (Math.abs(dx) > r || Math.abs(dz) > r) continue; s.build(new Canvas(s, b, cx, cz, null, ed)); }
        roads.build(b, cx, cz, ed == 0);
    }
    /** Does a place that this map has and the map of that edition had not change anything in this chunk? */
    public boolean added(int cx, int cz, int ed) {
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        for (Site s : near(x, z)) { if (s.since <= ed) continue; double dx = Geo.delta(s.x, x), dz = Geo.delta(s.z, z); int r = s.reach() + 12; if (Math.abs(dx) <= r && Math.abs(dz) <= r) return true; }
        return false;
    }
    /** May the game plant its trees and ores in this chunk? Not where any of it is somebody's paved plot: a tree must not come up through a floor. */
    public boolean wild(int cx, int cz) {
        int x = cx << 4, z = cz << 4; Col c = new Col();
        for (int[] p : new int[][]{{0, 0}, {15, 0}, {0, 15}, {15, 15}, {8, 8}}) { col(x + p[0], z + p[1], c); if (c.site != null && c.site.tidy) return false; }
        return true;
    }
    /** Does anything built stand in this chunk? */
    public boolean built(int cx, int cz) {
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        for (Site s : near(x, z)) { double dx = Geo.delta(s.x, x), dz = Geo.delta(s.z, z); int r = (int) Math.hypot(s.hu, s.hv) + 24; if (Math.abs(dx) <= r && Math.abs(dz) <= r) return true; }
        return false;
    }
    /** The place a point belongs to, or null. */
    public Site at(int x, int z) { for (Site s : near(x, z)) if (s.holds(x, z)) return s; return null; }
    public Site byId(String id) { for (Site s : sites) if (s.id.equals(id)) return s; return null; }
    /** A few words on where this is. */
    public String where(int x, int z) { Col c = col(x, z, new Col()); Site s = at(x, z); return (s != null ? s.name + ", " : "") + Geo.LAND_RU[c.land < 0 ? Geo.ISLES : c.land]; }
}
