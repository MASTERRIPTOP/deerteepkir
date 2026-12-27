package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A refinery: columns, a farm of tanks, a flare, and a rack where two works of the MONOLITH mod turn crude into fuel for whoever holds the place. */
public class Refinery extends Site {
    final int seed;
    public Refinery(String id, String name, int x, int z, int rot, int land, int y, boolean guarded) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.y = y; type = "refinery"; war = OIL; rank = 1; hostile = guarded; hu = 104; hv = 84; seed = id.hashCode();
        pad(-98, -78, 98, 78, 0, 30, P.PLATE, B.STONE); doors = new int[][]{{61, 80}};
    }
    @Override protected void build(Canvas c) {
        int[] h = {28, 34, 24, 30};
        for (int i = 0; i < 4; i++) { int u = -84 + i * 20, v = -60; c.disc(u, v, 1, h[i], 3.2, i % 2 == 0 ? P.WHITE : P.LGRAY); c.ring(u, v, h[i] / 2, h[i] / 2, 4.4, 3.2, P.STEEL_FLOOR); c.ring(u, v, h[i], h[i], 4.4, 3.2, P.STEEL_FLOOR); c.set(u, h[i] + 1, v, P.ALARM); c.fill(u, 7, v + 3, u, 7, v + 14, P.RUST); }
        for (int v : new int[]{-46, -42}) { c.fill(-90, 6, v, 30, 6, v, P.IRON); c.fill(-90, 7, v, 30, 7, v, v == -46 ? P.COPPER_OX : P.RUST); for (int u = -90; u <= 30; u += 9) c.fill(u, 1, v, u, 5, v, P.IRON_BARS); }
        Kit.chimney(c, 84, -64, 0, 44, 2.4); c.set(84, 46, -64, P.CAMPFIRE); c.set(84, 45, -64, P.NETHER_BRICKS);
        for (int j = 0; j < 2; j++) for (int i = 0; i < 3; i++) Kit.tank(c, -78 + i * 30, 0 + j * 34, 0, 11, 12, (i + j) % 2 == 0 ? P.WHITE : P.LGRAY, P.RED);
        Kit.sphere(c, 20, -10, 0, 7, P.WHITE); Kit.sphere(c, 40, -10, 0, 7, P.WHITE);
        Kit.shed(c, 20, -72, 64, -50, 0, 8, P.CONC, P.STEEL_FLOOR, P.PLATE, 4, 7, 5); Kit.house(c, 56, -30, 90, -14, 0, 2, Mil.office(), seed, S);
        // the rack where fuel is poured
        c.fill(30, 0, 20, 90, 0, 60, P.ASPHALT); c.fill(36, 6, 26, 84, 6, 54, P.STEEL_FLOOR); for (int[] q : new int[][]{{36, 26}, {84, 26}, {36, 54}, {84, 54}, {60, 26}, {60, 54}}) c.fill(q[0], 1, q[1], q[0], 5, q[1], P.IRON);
        c.mark("entity", 50, 1, 40).with("id", "monolith_f35b:refinery").with("yaw", c.yaw(S)).with("stock", hostile ? 24 : 0); c.mark("entity", 70, 1, 40).with("id", "monolith_f35b:refinery").with("yaw", c.yaw(S)).with("stock", hostile ? 24 : 0);
        for (int i = 0; i < 8; i++) c.set(34 + i * 2, 1, 62, i % 3 == 0 ? P.DRUM_RED : i % 3 == 1 ? P.DRUM_OLIVE : P.DRUM_BLUE);
        Kit.fenceBox(c, -96, -76, 96, 76, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); c.clear(58, 1, 76, 64, 3, 76);
        c.set(88, 1, -16, P.CHEST); c.mark("loot", 88, 1, -16).with("table", "fuel");
        if (hostile) { c.mark("garrison", 72, 1, -22).with("size", 10).with("radius", 44).with("hostile", 1).with("army", "").with("kit", "black"); Kit.watchtower(c, -88, 68, 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE); Kit.watchtower(c, 88, 68, 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE); c.mark("vehicle", 10, 1, 62).with("id", "btr82").with("yaw", c.yaw(S)); }
    }
}
