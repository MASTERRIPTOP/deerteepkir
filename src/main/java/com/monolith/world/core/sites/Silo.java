package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** A missile base: three shafts with their rockets under steel lids, launchers on wheels, and a command post deep under the ground. */
public class Silo extends Site {
    final int seed;
    public Silo(String id, String name, int x, int z, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "silo"; war = PLANT; rank = 1; hostile = true; hu = hv = 60; seed = id.hashCode();
        boolean sand = land == Geo.WASTE || land == Geo.IL; pad(-56, -56, 56, 56, 0, 24, sand ? B.SAND : P.GRASS, sand ? B.STONE : P.DIRT); doors = new int[][]{{0, 59}};
    }
    @Override protected void build(Canvas c) {
        int k = 0;
        for (int[] q : new int[][]{{-30, -30}, {0, -34}, {30, -30}}) {
            if (c.near(q[0] - 8, q[1] - 8, q[0] + 8, q[1] + 8)) {
                c.disc(q[0], q[1], -24, 0, 6.5, P.BUNKER); c.disc(q[0], q[1], -23, 2, 4.5, B.AIR); c.ring(q[0], q[1], 0, 1, 6.5, 4.6, P.HAZARD);
                c.disc(q[0], q[1], -22, -4, 1.6, P.WHITE); c.disc(q[0], q[1], -8, -7, 1.6, P.RED); c.disc(q[0], q[1], -3, -2, 1.0, P.RED); c.set(q[0], -1, q[1], P.BLACK);
                if (k != 1) c.fill(q[0] - 5, 1, q[1] - 5, q[0], 1, q[1] + 5, P.STEEL);                    // a lid half drawn
                for (int y = -22; y <= -2; y += 5) c.set(q[0] + 4, y, q[1], P.SEA_LANTERN);
            }
            k++;
        }
        // the post under the ground: a stair down from a small bunker
        if (c.near(-14, 0, 40, 44)) {
            Kit.house(c, -10, 8, 10, 22, 0, 1, Mil.bunker(), seed, S);
            c.fill(-12, -16, 4, 36, -9, 40, P.BUNKER); c.clear(-9, -14, 7, 33, -11, 37); c.fill(-9, -15, 7, 33, -15, 37, P.STEEL_FLOOR);
            for (int i = 0; i < 14; i++) { c.set(-8, -i, 10 + i, c.f(P.BUNKER_STAIRS, N)); c.clear(-8, -i + 1, 10 + i, -8, -i + 3, 10 + i); c.fill(-8, -i - 1, 10 + i, -8, -i - 1, 10 + i, P.BUNKER); }
            for (int v = 10; v <= 34; v += 8) for (int u = -4; u <= 30; u += 8) c.set(u, -10, v, P.SEA_LANTERN);
            for (int u = 0; u <= 28; u += 4) { c.set(u, -14, 8, c.f(P.RACK, S)); c.set(u, -14, 36, c.f(u % 8 == 0 ? P.COMPUTER : P.DESK, N)); }
            c.set(32, -14, 20, c.f("chest[facing=%s,type=single]", W)); c.mark("loot", 32, -14, 20).with("table", "command"); c.set(32, -14, 24, c.f(P.CRATE_AMMO, W)); c.mark("loot", 32, -14, 24).with("table", "ammo"); c.set(20, -14, 22, c.f(P.MAP_TABLE, N)); c.set(20, -11, 36, c.f(P.TV, N));
            c.mark("garrison", 0, 1, 15).with("size", 8).with("radius", 44).with("hostile", 1).with("army", "").with("kit", "black"); c.mark("garrison", 12, -14, 22).with("size", 6).with("radius", 24).with("hostile", 1).with("army", "").with("kit", "black").with("crew", 0);
        }
        for (int[] q : new int[][]{{-36, 30}, {38, 10}}) { c.fill(q[0] - 6, 0, q[1] - 12, q[0] + 6, 0, q[1] + 12, P.PLATE); c.walls(q[0] - 6, 0, q[1] - 12, q[0] + 6, 0, q[1] + 12, P.HAZARD); }
        c.mark("vehicle", -36, 1, 30).with("id", "topol").with("yaw", c.yaw(N)).with("group", "armor"); c.mark("vehicle", 38, 1, 10).with("id", "iskander").with("yaw", c.yaw(N)).with("group", "armor");
        Kit.fenceBox(c, -55, -55, 55, 55, 0, 3, P.WIRE_FENCE, P.CONC_WALL); Kit.fenceBox(c, -51, -51, 51, 51, 0, 2, P.CHAIN_FENCE, P.CONC_WALL); c.clear(-3, 1, 51, 3, 3, 55);
        for (int[] q : new int[][]{{-48, -48}, {48, -48}, {-48, 48}, {48, 48}}) Kit.watchtower(c, q[0], q[1], 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE);
        Kit.mast(c, 44, 40, 0, 26);
        if (c.ed < 3) return; Base.barracks(c, 14, 29, 40, 43, 2, Base.home(land), seed + 2, N); Base.men(c, 30, 1, 36, 10, 44); Base.garages(c, -49, -10, E, "btr82", "-"); c.set(46, 1, -8, c.f(P.CRATE_AMMO, W)); c.mark("loot", 46, 1, -8).with("table", Base.rounds(land)); c.set(46, 1, -5, c.f(P.CRATE_AMMO, W)); c.mark("loot", 46, 1, -5).with("table", Base.rounds(land)); Base.net(c, 40, -11, 48, -2, 5);
        Mil.gunpit(c, -18, 44, 4, N); Base.machine(c, -18, 1, 44, "shilka", S, "aa"); Base.checkpoint(c, 0, 44, N);
    }
}
