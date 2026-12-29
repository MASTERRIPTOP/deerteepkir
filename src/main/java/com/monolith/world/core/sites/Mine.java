package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** An open pit with ore in its walls, a headframe over it and heaps of what was dug. */
public class Mine extends Site {
    final int seed;
    /** What shows in the walls of the pit. The first three are also what lies one block deeper; the metals that came later stand among them, uranium once in seventeen. */
    static final short[] ORES = {B.m("bauxite_ore", "iron_ore"), B.m("titanium_ore", "copper_ore"), B.m("tungsten_ore", "coal_ore"), B.b("iron_ore"), B.b("coal_ore"), B.b("copper_ore"),
            B.m("nickel_ore", "iron_ore"), B.m("chromium_ore", "copper_ore"), B.m("lead_ore", "coal_ore"), B.m("lithium_ore", "redstone_ore"), B.m("sulfur_ore", "coal_ore"),
            B.b("iron_ore"), B.b("coal_ore"), B.m("nickel_ore", "iron_ore"), B.m("lead_ore", "coal_ore"), B.m("sulfur_ore", "coal_ore"), B.m("uranium_ore", "emerald_ore")};
    public Mine(String id, String name, int x, int z, int land, int y, boolean guarded) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.land = land; this.y = y; type = "mine"; war = STEEL; rank = 1; hostile = guarded; hu = hv = 66; seed = id.hashCode();
        pad(-60, -60, 60, 60, 0, 26, P.GRAVEL, B.STONE); doors = new int[][]{{62, 0}};
        for (int k = 1; k <= 5; k++) dig(-46 + k * 7, -40 + k * 6, 14 - k * 5, 40 - k * 6, -k * 4, k == 5 ? P.GRAVEL : B.STONE);
    }
    @Override protected void build(Canvas c) {
        // ore in the steps of the pit
        if (c.near(-42, -36, 12, 36)) for (int v = -36; v <= 36; v++) for (int u = -42; u <= 12; u++) { if (!c.in(u, v)) continue; int h = Nz.hash(u, v, seed); if ((h & 15) > 2) continue; int g = Mil.groundAbove(c, u, v) - 1; if (g > -3) continue; c.set(u, g, v, ORES[(h >>> 8) % ORES.length]); if ((h & 0x1000) != 0) c.set(u, g - 1, v, ORES[(h >>> 12) % 3]); }
        // a road down
        // the headframe and the sheds
        if (c.near(16, -50, 58, 50)) {
            for (int[] q : new int[][]{{24, -30}, {34, -30}, {24, -20}, {34, -20}}) c.fill(q[0], 1, q[1], q[0], 22, q[1], P.IRON); c.fill(24, 22, -30, 34, 23, -20, P.RUST); c.fill(27, 24, -26, 31, 27, -24, P.RUST); c.ring(29, -25, 25, 25, 2.5, 1.5, P.IRON); c.fill(24, 8, -30, 34, 8, -20, P.IRON_BARS); c.fill(24, 15, -30, 34, 15, -20, P.IRON_BARS);
            for (int i = 0; i < 16; i++) c.fill(20 - i, 1 + (16 - i) * 12 / 16, -26, 20 - i, 1 + (16 - i) * 12 / 16, -24, P.RUST);
            Kit.shed(c, 22, 0, 54, 24, 0, 8, P.TERRA_CYAN, P.STEEL_FLOOR, P.PLATE, 8, 9, 6); Kit.house(c, 30, 32, 52, 44, 0, 1, Mil.barrack(), seed, W);
            c.set(50, 1, 34, P.CHEST); c.mark("loot", 50, 1, 34).with("table", "parts");
            for (int i = 0; i < 3; i++) { int u = 22 + i * 12, v = -46; for (int y = 0; y < 4; y++) c.disc(u, v, 1 + y, 1 + y, 4 - y, i == 0 ? B.b("raw_iron_block") : i == 1 ? P.COAL : B.b("raw_copper_block")); }
            if (hostile) c.mark("garrison", 40, 1, 38).with("size", 6).with("radius", 36).with("hostile", 1).with("army", "").with("kit", "black");
        }
        Kit.fenceBox(c, -58, -58, 58, 58, 0, 2, P.CHAIN_FENCE, P.CONC_WALL); c.clear(58, 1, -3, 58, 3, 3);
    }
}
