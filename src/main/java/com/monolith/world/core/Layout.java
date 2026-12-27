package com.monolith.world.core;

import java.util.ArrayList;
import java.util.List;

/** Where everything is: the places people built and the roads between them. Made once, the same every time. */
public final class Layout {
    /** One column of land after the builders have been over it. */
    public static final class Col {
        public int top, biome, land;
        public double h;
        public float river = 1, mount, temp, wet;
        /** Not 0: the ground is paved with this, and under it lies {@link #under}. */
        public short cover, under;
        /** The place that owns this column, or null. */
        public Site site;
        final Geo.Spot spot = new Geo.Spot();
    }

    public final List<Site> sites = new ArrayList<>();
    public final Roads roads;

    Layout() {
        roads = new Roads(this);
    }

    public Col col(int x, int z, Col c) {
        x = Geo.wrap(x); z = Geo.wrap(z);
        Geo.Spot s = Geo.at(x + 0.5, z + 0.5, c.spot);
        c.h = s.height; c.land = s.land; c.river = (float) s.river; c.mount = (float) s.mount; c.temp = (float) s.temp; c.wet = (float) s.wet; c.cover = 0; c.under = 0; c.site = null;
        c.biome = Geo.biome(s, x, z);
        c.top = (int) Math.floor(c.h);
        return c;
    }

    void build(short[] b, int cx, int cz) { }
    /** May the game plant its trees and ores in this chunk? */
    public boolean wild(int cx, int cz) { return true; }
    /** Does anything built stand in this chunk? */
    public boolean built(int cx, int cz) { return false; }
    /** A few words on where this is. */
    public String where(int x, int z) { Col c = col(x, z, new Col()); return Geo.LAND_RU[c.land < 0 ? Geo.ISLES : c.land] + " " + Geo.BIOMES[c.biome]; }
}
