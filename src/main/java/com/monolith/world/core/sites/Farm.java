package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A farm: a house, a barn, a tower for the grain and the fields about them. */
public class Farm extends Site {
    final int seed;
    public Farm(String id, String name, int x, int z, int rot, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.y = y; type = "farm"; war = FIELD; rank = 0; hu = 72; hv = 56; tidy = false; seed = id.hashCode();
        pad(-68, -52, 68, 52, 0, 22, P.GRASS, P.DIRT); doors = new int[][]{{2, -55}, {2, 55}};
    }
    @Override protected void build(Canvas c) {
        int crop = land == Geo.UA ? 5 : (seed >>> 4) % 5;
        Civ.field(c, -64, -48, -22, -6, crop); Civ.field(c, -64, 4, -22, 48, (crop + 1) % 5); Civ.field(c, 26, -48, 64, -6, land == Geo.UA || land == Geo.RU ? 0 : (crop + 2) % 5); Civ.field(c, 26, 4, 64, 48, 6);
        Kit.fenceBox(c, -65, -49, -21, -5, 0, 1, P.OAK_FENCE, P.OAK_FENCE); Kit.fenceBox(c, -65, 3, -21, 49, 0, 1, P.OAK_FENCE, P.OAK_FENCE); Kit.fenceBox(c, 25, -49, 65, -5, 0, 1, P.OAK_FENCE, P.OAK_FENCE);
        c.fill(-18, 0, -50, 22, 0, 50, P.PATH);
        Kit.house(c, -12, -36, 4, -22, 0, 1 + (seed & 1), Civ.house(land, seed), seed, S); c.set(-10, 1, -34, P.CHEST); c.mark("loot", -10, 1, -34).with("table", "food");
        Kit.shed(c, -14, 4, 14, 26, 0, 6, P.TERRA_RED, P.DARK_OAK, P.COARSE, 1, 5, 4); for (int i = 0; i < 6; i++) c.fill(-11 + i * 4, 1, 22, -10 + i * 4, 1 + i % 2, 23, P.HAY);
        c.disc(12, -30, 1, 12, 3.4, P.WHITE); c.disc(12, -30, 13, 13, 2.4, P.RED); c.disc(12, -30, 14, 14, 1.2, P.RED);
        Civ.garden(c, -16, 32, 16, 46, land, seed);
    }
}
