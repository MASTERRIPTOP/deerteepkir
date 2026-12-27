package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A light on a cape, and the keeper's house. */
public class Lighthouse extends Site {
    final int seed;
    public Lighthouse(String id, String name, int x, int z, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "lighthouse"; rank = 0; hu = hv = 14; tidy = false; seed = id.hashCode();
        round(0, 0, 11, 0, 12, B.STONE, B.STONE); doors = new int[0][];
    }
    @Override protected void build(Canvas c) {
        int h = 30;
        for (int y = 1; y <= h; y++) { double r = 4.4 - 1.6 * y / h; c.ring(0, 0, y, y, r, r - 1.2, (y / 5) % 2 == 0 ? P.WHITE : P.RED); }
        c.clear(0, 1, 4, 0, 2, 5); for (int y = 1; y <= h; y++) c.set(0, y, -2, c.f("ladder[facing=%s]", S));
        c.disc(0, 0, h + 1, h + 1, 4.5, P.SMOOTH); c.set(0, h + 1, -2, c.f("ladder[facing=%s]", S)); c.ring(0, 0, h + 2, h + 2, 4.5, 3.6, P.IRON_BARS); c.ring(0, 0, h + 2, h + 4, 2.4, 1.6, P.GLASS); c.fill(0, h + 2, 0, 0, h + 4, 0, P.SEA_LANTERN); c.disc(0, 0, h + 5, h + 5, 3.2, P.RED); c.set(0, h + 6, 0, P.LIGHTNING_ROD);
        Kit.house(c, 5, -4, 12, 3, 0, 1, Civ.house(land, seed), seed, W); c.set(10, 1, -2, P.CHEST); c.mark("loot", 10, 1, -2).with("table", "common");
    }
}
