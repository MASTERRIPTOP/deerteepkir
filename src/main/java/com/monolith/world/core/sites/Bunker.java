package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * A bunker that keeps its doors shut: a concrete block over the ground with a blast door, a long stair down, a hall of stores under
 * fourteen blocks of earth and a strongroom behind a second door. The doors open by themselves when the hour of the bunker comes
 * (the game does that), and whoever is inside can let himself out by the handle beside the outer door.
 */
public class Bunker extends Site {
    final int seed;
    public Bunker(String id, String name, int x, int z, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "bunker"; war = PLANT; rank = 1; hostile = true; gated = true; hu = hv = 44; seed = id.hashCode();
        boolean sand = land == Geo.WASTE || land == Geo.IL; pad(-40, -40, 40, 40, 0, 20, sand ? B.SAND : P.GRAVEL, B.STONE); doors = new int[0][];
    }
    @Override protected void build(Canvas c) {
        // the block over the ground: thick walls, slits, a roof with earth on it, the blast door in its south face
        if (c.near(-14, 2, 14, 24)) {
            c.fill(-10, 0, 5, 10, 6, 19, P.BUNKER); c.clear(-7, 1, 8, 7, 4, 16); c.fill(-7, 0, 8, 7, 0, 16, P.STEEL_FLOOR);
            c.fill(-11, 7, 4, 11, 7, 20, P.BUNKER_OLIVE); c.fill(-9, 8, 6, 9, 8, 18, P.GRASS);
            for (int u = -8; u <= 8; u += 4) if (u != 0) c.set(u, 3, 19, c.f(P.EMBRASURE, S));
            for (int v = 9; v <= 15; v += 3) { c.set(-10, 3, v, c.f(P.EMBRASURE, W)); c.set(10, 3, v, c.f(P.EMBRASURE, E)); }
            for (int u = -6; u <= 6; u += 6) c.set(u, 4, 12, P.SEA_LANTERN);
            c.clear(-3, 1, 19, 3, 4, 19); c.fill(-4, 5, 20, 4, 6, 20, P.HAZARD); c.set(0, 6, 21, c.f(P.SIREN, S)); c.set(-6, 5, 20, c.f(P.SEARCHLIGHT, S)); c.set(6, 5, 20, c.f(P.SEARCHLIGHT, S));
        }
        Mil.slideGate(c, "door", "Ворота бункера", true, -3, 3, 17, 18, 1, 4, P.STEEL, "armor_steel|iron_block", new int[]{6, 2, 16}, false, -999);
        if (c.near(4, 14, 8, 18)) Mil.lever(c, 6, 2, 16, N);
        // the stair: fourteen steps down to the north under a vault of concrete
        for (int i = 0; i <= 14; i++) {
            int v = 7 - i; if (!c.near(-4, v - 1, 4, v + 1)) continue;
            c.fill(-3, -i - 1, v, 3, -i + 5, v, P.BUNKER); c.clear(-1, -i + 1, v, 1, -i + 4, v);
            for (int u = -1; u <= 1; u++) c.set(u, -i, v, c.f(P.BUNKER_STAIRS, S));
            if (i % 4 == 2) c.set(0, -i + 5, v, P.SEA_LANTERN);
        }
        // the hall of stores
        if (c.near(-24, -36, 24, -6)) {
            c.fill(-22, -16, -34, 22, -8, -8, P.BUNKER); c.clear(-20, -14, -30, 20, -10, -10); c.fill(-20, -15, -30, 20, -15, -10, P.STEEL_FLOOR);
            c.clear(-1, -14, -9, 1, -11, -8);                                                        // the way in from the stair
            for (int u = -12; u <= 12; u += 12) for (int v = -26; v <= -14; v += 12) { c.fill(u, -14, v, u, -10, v, P.REBAR); c.set(u, -12, v + 1, c.f(P.LAMP, S)); }
            for (int u = -16; u <= 16; u += 8) for (int v = -28; v <= -12; v += 8) c.set(u, -9, v, P.SEA_LANTERN);
            for (int u = -19; u <= -8; u += 2) { c.set(u, -14, -10, c.f(P.SHELL_RACK, N)); c.set(u, -13, -10, c.f(P.SHELL_RACK, N)); }
            for (int v = -28; v <= -14; v += 2) c.set(20, -14, v, (v & 2) == 0 ? P.DRUM_OLIVE : P.DRUM_RED);
            c.set(-20, -14, -28, c.f(P.GENERATOR, E)); c.set(-20, -14, -26, c.f(P.GENERATOR, E)); c.set(-20, -14, -22, c.f(P.RACK, E)); c.set(-20, -14, -20, c.f(P.COMPUTER, E)); c.set(-20, -14, -18, c.f(P.DESK, E)); c.set(-20, -12, -24, c.f(P.TV, E));
            c.set(8, -14, -10, c.f(P.CRATE_WEAPON, N)); c.mark("loot", 8, -14, -10).with("table", "weapons"); c.set(10, -14, -10, c.f(P.CRATE_AMMO, N)); c.mark("loot", 10, -14, -10).with("table", "ammo");
            c.set(12, -14, -10, c.f(P.CRATE_MED, N)); c.mark("loot", 12, -14, -10).with("table", "med"); c.set(14, -14, -10, c.f(P.CRATE_AMMO, N)); c.mark("loot", 14, -14, -10).with("table", "parts");
            Kit.containers(c, 4, -29, 16, -24, -14, seed);
            c.mark("garrison", 0, -14, -20).with("size", 8).with("radius", 22).with("hostile", 1).with("army", "").with("kit", "black").with("crew", 0);
        }
        // the strongroom behind the second door
        if (c.near(-12, -42, 12, -28)) {
            c.fill(-10, -16, -41, 10, -8, -31, P.BUNKER); c.clear(-8, -14, -39, 8, -11, -33); c.fill(-8, -15, -39, 8, -15, -33, P.TILES);
            c.set(-6, -10, -36, P.SEA_LANTERN); c.set(6, -10, -36, P.SEA_LANTERN);
            for (int u = -7; u <= 7; u += 14) for (int v = -38; v <= -34; v += 2) { c.set(u, -14, v, c.f("chest[facing=%s,type=single]", u < 0 ? E : W)); c.mark("loot", u, -14, v).with("table", "bunker"); }
            c.fill(-1, -14, -39, 1, -14, -39, P.NETHERITE); c.set(0, -13, -39, c.f("chest[facing=%s,type=single]", S)); c.mark("keybox", 0, -13, -39); c.set(0, -11, -39, P.BEACON);
            c.mark("garrison", 0, -14, -36).with("size", 4).with("radius", 8).with("hostile", 1).with("army", "").with("kit", "black").with("crew", 0);
        }
        Mil.slideGate(c, "strongroom", "Хранилище бункера", true, -2, 2, -32, -31, -14, -11, P.NETHERITE, "netherite_block", null, false, -999);          // dry: it lies below the level of the sea, and a gate that knows of the sea would let water in
        // what stands above: wire, towers, nests of sandbags, a mast with a lamp
        Kit.fenceBox(c, -39, -39, 39, 39, 0, 3, P.WIRE_FENCE, P.CONC_WALL); c.clear(-4, 1, 39, 4, 3, 39);
        for (int[] q : new int[][]{{-34, -34}, {34, -34}, {-34, 34}, {34, 34}}) Kit.watchtower(c, q[0], q[1], 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE);
        Kit.nest(c, -12, 28, 0, 3, S); Kit.nest(c, 12, 28, 0, 3, S); Mil.teeth(c, -30, 30, -8, 36, seed); Mil.teeth(c, 8, 30, 30, 36, seed + 1);
        Kit.mast(c, 26, -26, 0, 24); Kit.lamp(c, -16, 22, 0, 7); Kit.lamp(c, 16, 22, 0, 7);
        for (int i = 0; i < 5; i++) c.set(-28 + i, 1, -10 + (i % 2), i % 2 == 0 ? P.DRUM_RUST : P.BOX_OLIVE);
        c.mark("garrison", 0, 1, 26).with("size", 8).with("radius", 40).with("hostile", 1).with("army", "").with("kit", "black");
        c.mark("vehicle", -24, 1, 14).with("id", (seed & 1) == 0 ? "tigr" : "btr82").with("yaw", c.yaw(S)).with("group", "armor");
    }
}
