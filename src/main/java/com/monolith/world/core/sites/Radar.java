package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A radar on a height with launchers round it: whoever holds it sees the sky and may shut it. */
public class Radar extends Site {
    final int seed;
    public Radar(String id, String name, int x, int z, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "radar"; war = STEEL; rank = 1; hostile = true; hu = hv = 44; seed = id.hashCode();
        pad(-40, -40, 40, 40, 0, 26, P.PLATE, B.STONE); doors = new int[][]{{0, 43}};
    }
    @Override protected void build(Canvas c) {
        Kit.radome(c, 0, -10, 0, 11, 12); Kit.mast(c, 26, -28, 0, 34); Kit.house(c, -30, 14, -6, 30, 0, 1, Mil.bunker(), seed, E);
        c.mark("garrison", -18, 1, 22).with("size", 8).with("radius", 40).with("hostile", 1).with("army", "").with("kit", "black"); c.set(-28, 1, 16, c.f(P.RACK, E)); c.set(-28, 1, 18, c.f(P.COMPUTER, E)); c.set(-28, 1, 28, P.CHEST); c.mark("loot", -28, 1, 28).with("table", "parts");
        String[] v = {"buk", "tor", "pantsir"}; int k = 0;
        for (int[] q : new int[][]{{-28, -26}, {28, 6}, {14, 30}}) { Mil.gunpit(c, q[0], q[1], 6, S); c.mark("vehicle", q[0], 1, q[1]).with("id", v[k++]).with("yaw", 0).with("group", "aa"); }
        Kit.fenceBox(c, -39, -39, 39, 39, 0, 3, P.WIRE_FENCE, P.CONC_WALL); c.clear(-2, 1, 39, 2, 3, 39); Kit.watchtower(c, -34, 34, 0, 8, P.IRON, P.STEEL_FLOOR, P.OLIVE);
        if (c.ed < 3) return; Base.staff(c, -37, -13, -18, 6, 2, Mil.office(), seed + 2, E, null); Base.men(c, -27, 1, -4, 8, 36); c.set(20, 1, -34, c.f(P.GENERATOR, S)); c.set(17, 1, -34, c.f(P.GENERATOR, S)); Base.net(c, 12, -37, 24, -31, 5); c.set(14, 1, -34, c.f(P.CRATE_AMMO, S)); c.mark("loot", 14, 1, -34).with("table", Base.rounds(land));
        Kit.nest(c, -8, 34, 0, 2, N); Kit.nest(c, 8, 34, 0, 2, N); Kit.pillbox(c, 33, -14, 0, 3, W);
    }
}
