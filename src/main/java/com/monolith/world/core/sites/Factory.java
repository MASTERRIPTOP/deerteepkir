package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A works: two halls with belts and arms, a chimney, a yard of boxes. */
public class Factory extends Site {
    final int seed;
    public Factory(String id, String name, int x, int z, int rot, int land, int y, boolean guarded) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.y = y; type = "factory"; war = PLANT; rank = 1; hostile = guarded; hu = 104; hv = 78; seed = id.hashCode();
        pad(-98, -72, 98, 72, 0, 28, P.PLATE, B.STONE); doors = new int[][]{{101, 0}};
    }
    @Override protected void build(Canvas c) {
        for (int k = 0; k < 2; k++) { int v0 = -64 + k * 52; Kit.shed(c, -88, v0, 40, v0 + 40, 0, 13, k == 0 ? P.BRICKS : P.CONC, P.STEEL_FLOOR, P.PLATE, 2 | 8, 13, 8);
            for (int u = -76; u <= 28; u++) { c.set(u, 1, v0 + 14, P.LINE_BELT); c.set(u, 1, v0 + 26, P.LINE_BELT); } for (int u = -70; u <= 20; u += 18) { c.set(u, 1, v0 + 11, P.LINE_ARM); c.set(u + 9, 1, v0 + 29, P.LINE_ARM); }
            c.set(-84, 1, v0 + 3, P.CHEST); c.mark("loot", -84, 1, v0 + 3).with("table", "parts"); c.fill(-84, 1, v0 + 34, -80, 2, v0 + 37, P.IRON); }
        Kit.chimney(c, 60, -56, 0, 46, 3.2); Kit.chimney(c, 76, -56, 0, 38, 2.6); Kit.house(c, 52, -36, 90, -18, 0, 2, Mil.office(), seed, S);
        Kit.containers(c, 50, 4, 92, 40, 0, seed); Kit.tank(c, 70, 56, 0, 7, 8, P.WHITE, P.BLUE); c.fill(48, 1, 50, 58, 3, 60, P.COAL);
        Kit.fenceBox(c, -96, -70, 96, 70, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); c.clear(96, 1, -4, 96, 3, 4); c.fill(42, 0, -4, 98, 0, 4, P.ASPHALT);
        if (hostile) { c.mark("garrison", 70, 1, -27).with("size", 8).with("radius", 44).with("hostile", 1).with("army", "").with("kit", "black"); Kit.watchtower(c, 88, 62, 0, 8, P.IRON, P.STEEL_FLOOR, P.OLIVE); }
    }
}
