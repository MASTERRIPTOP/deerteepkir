package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A camp of raiders behind earth-filled baskets: tents, a bunker, towers at the corners, crates worth coming for. */
public class Outpost extends Site {
    final int seed;
    public Outpost(String id, String name, int x, int z, int rot, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.y = y; type = "outpost"; war = STEEL; rank = 1; hostile = true; hu = hv = 46; seed = id.hashCode();
        pad(-42, -42, 42, 42, 0, 20, P.GRAVEL, B.STONE); doors = new int[][]{{0, 46}};
    }
    @Override protected void build(Canvas c) {
        int r = 38; c.walls(-r, 1, -r, r, 2, r, P.HESCO); c.walls(-r + 1, 1, -r + 1, r - 1, 1, r - 1, P.HESCO); c.walls(-r, 3, -r, r, 3, r, P.SANDBAG_SLAB);
        c.clear(-3, 1, r - 1, 3, 3, r); for (int i = 0; i < 6; i++) c.set(-5 + i * 2, 1, r + 6 + (i % 2) * 5, c.f(P.JERSEY, E));
        for (int[] q : new int[][]{{-r + 4, -r + 4}, {r - 4, -r + 4}, {-r + 4, r - 4}, {r - 4, r - 4}}) Kit.watchtower(c, q[0], q[1], 0, 8, P.SPRUCE_LOG, P.SPRUCE, P.CANVAS_OLIVE);
        Kit.Style b = Mil.bunker(); Kit.house(c, -12, -30, 12, -16, 0, 1, b, seed, S); c.mark("garrison", 0, 1, -23).with("size", 10).with("radius", 40).with("hostile", 1).with("army", "").with("kit", "black");
        c.set(-9, 1, -27, c.f(P.RADIO, S)); c.set(-6, 1, -27, c.f(P.DESK, S)); c.set(8, 1, -27, c.f(P.CRATE_WEAPON, S)); c.mark("loot", 8, 1, -27).with("table", "weapons"); c.set(10, 1, -27, c.f(P.CRATE_AMMO, S)); c.mark("loot", 10, 1, -27).with("table", "ammo");
        for (int i = 0; i < 4; i++) Kit.tent(c, -30 + (i % 2) * 14, -4 + (i / 2) * 16, -20 + (i % 2) * 14, 8 + (i / 2) * 16, 0, i == 3 ? P.CANVAS_WHITE : P.CANVAS_OLIVE);
        c.set(-25, 1, 0, c.f(P.CRATE_MED, E)); c.mark("loot", -25, 1, 0).with("table", "med"); c.set(-11, 1, 16, c.f(P.CRATE_FOOD, E)); c.mark("loot", -11, 1, 16).with("table", "food");
        Kit.helipad(c, 22, -4, 0); Kit.nest(c, 22, 20, 0, 3, N); c.set(22, 1, 20, P.RUST);
        for (int i = 0; i < 6; i++) c.set(10 + i % 3, 1, 28 + i / 3, i % 2 == 0 ? P.DRUM_OLIVE : P.DRUM_RED);
        Kit.flag(c, 0, -12, 0, 10, P.BLACK, P.BLACK, P.RED); Kit.mast(c, -30, -30, 0, 22); Kit.lamp(c, 0, 10, 0, 6);
        c.mark("vehicle", 2, 1, 26).with("id", (seed & 1) == 0 ? "tigr" : "btr82").with("yaw", c.yaw(S)).with("group", "armor");
        if (c.ed < 3) return;
        // since the map 1.5.0 no two camps are the same: a store of shells everywhere, and one thing more
        Mil.igloo(c, 17, -34, 33, -22, S, seed + 3); c.set(20, 1, -31, c.f(P.CRATE_AMMO, S)); c.mark("loot", 20, 1, -31).with("table", Base.rounds(land)); int v = Math.floorMod(seed >> 3, 4);
        switch (v) {
            case 0 -> { Base.waterTower(c, -26, -22, 12); Base.garages(c, 26, 26, W, "-"); }
            case 1 -> { for (int i = 0; i < 2; i++) { Mil.gunpit(c, -24, -30 + i * 14, 3, E); c.mark("entity", -24, 1, -30 + i * 14).with("id", "monolith_f35b:mortar82").with("yaw", c.yaw(S)); } Base.net(c, -30, -36, -18, -10, 6); }
            case 2 -> { c.fill(-32, 1, -30, -24, 3, -27, P.BOX_OLIVE); c.fill(-31, 1, -29, -25, 2, -28, B.AIR); c.clear(-28, 1, -27, -28, 2, -27); c.set(-31, 1, -28, c.f(P.RACK, E)); c.set(-25, 1, -28, c.f(P.COMPUTER, W)); c.set(-22, 1, -28, c.f(P.GENERATOR, S)); Kit.radome(c, -27, -17, 0, 4, 3); Base.net(c, -34, -33, -21, -24, 5); }
            default -> { Base.hospital(c, -34, -34, -17, -20, 1, seed, E); }
        }
        Base.trench(c, 28, 4, 28, 16, E); Base.steps(c, 28, 17, S);
    }
}
