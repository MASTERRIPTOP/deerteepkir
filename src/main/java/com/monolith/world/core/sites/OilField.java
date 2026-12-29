package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** An oil field: derricks over pockets of oil rock, tanks, a shack. Some pumps of the MONOLITH mod stand and work already; under the other derricks the oil waits for whoever brings a pump. */
public class OilField extends Site {
    final int seed; final short ground;
    static final short OIL = B.m("oil_rock", "blackstone");
    /** The fields and the platforms at sea that have oil under them, said before the plan is first asked for. Null: all of them. One that is not among them stands dry: its towers rust over plain stone. */
    public static final java.util.List<String> FOUR = java.util.List.of("oil5", "oil7", "oil10", "rig1");
    public static volatile java.util.Set<String> live = new java.util.HashSet<>(FOUR);
    public final boolean dry;
    public OilField(String id, String name, int x, int z, int land, int y, boolean guarded, boolean sandy) {
        this.id = id; this.x = x; this.z = z; this.land = land; this.y = y; type = "oil"; rank = 1; hostile = guarded; hu = hv = 84; seed = id.hashCode();
        java.util.Set<String> only = live; dry = only != null && !only.contains(id); war = dry ? FIELD : OIL_KIND; this.name = dry ? name.replace("Промысел", "Заброшенный промысел") : name;
        ground = sandy ? B.SAND : P.COARSE; pad(-74, -74, 74, 74, 0, 30, ground, B.STONE); doors = new int[][]{{0, 76}, {76, 0}};
    }
    static final int OIL_KIND = Site.OIL;
    @Override protected void build(Canvas c) {
        int n = 0;
        for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) {
            if (i == 0 && j == 0) continue; int u = i * 46 + ((Nz.hash(i, j, seed) >>> 8) % 9 - 4), v = j * 46 + ((Nz.hash(j, i, seed) >>> 8) % 9 - 4); n++;
            if (!c.near(u - 9, v - 9, u + 9, v + 9)) continue;
            // the pocket of oil under it
            for (int y = -12; y <= -3; y++) for (int b = -6; b <= 6; b++) for (int a = -6; a <= 6; a++) { double d = a * a / 30.0 + b * b / 30.0 + (y + 7.5) * (y + 7.5) / 22.0; if (!dry && d < 1 - 0.3 * Nz.rnd(u + a, y, v + b, seed)) c.set(u + a, y, v + b, OIL); }
            c.fill(u - 3, 0, v - 3, u + 3, 0, v + 3, P.PLATE);
            boolean pump = n % 3 == 1 && !dry;
            if (pump) c.mark("entity", u, 1, v).with("id", "monolith_f35b:pumpjack").with("yaw", c.yaw(n % 2 == 0 ? N : E));
            else { for (int y = 1; y <= 14; y++) { int r = y < 5 ? 2 : y < 10 ? 1 : 0; if (r == 0) c.set(u, y, v, P.IRON_BARS); else { c.set(u - r, y, v - r, P.IRON_BARS); c.set(u + r, y, v - r, P.IRON_BARS); c.set(u - r, y, v + r, P.IRON_BARS); c.set(u + r, y, v + r, P.IRON_BARS); if (y % 4 == 0) c.walls(u - r, y, v - r, u + r, y, v + r, P.RUST); } } c.set(u, 15, v, P.ALARM); c.set(u, 1, v, P.RUST); }
            // a pipe towards the tanks
            int su = Integer.signum(-u), sv = Integer.signum(-v); for (int k = 4; k < 30; k++) { int a = u + su * k, b = v + (Math.abs(u) > 6 ? 0 : sv * k); if (Math.abs(a) < 16 && Math.abs(b) < 16) break; if (Math.abs(u) <= 6) a = u; c.set(a, 1, b, P.RUST); }
        }
        if (c.near(-24, -24, 24, 24)) {
            c.fill(-20, 0, -20, 20, 0, 20, P.PLATE); Kit.tank(c, -9, -8, 0, 7, 9, P.WHITE, P.RED); Kit.tank(c, 9, -8, 0, 7, 9, P.LGRAY, P.RED); Kit.tank(c, -9, 10, 0, 6, 7, P.WHITE, P.YELLOW_C);
            Kit.Style s = Mil.barrack(); Kit.house(c, 4, 6, 18, 16, 0, 1, s, seed, W); c.set(16, 1, 8, P.CHEST); c.mark("loot", 16, 1, 8).with("table", "fuel"); for (int i = 0; i < 5; i++) c.set(1, 1, 3 + i * 2, i % 2 == 0 ? P.DRUM_OLIVE : P.DRUM_RUST);
            if (hostile) c.mark("garrison", 10, 1, 11).with("size", 6).with("radius", 34).with("hostile", 1).with("army", "").with("kit", "black");
        }
        Kit.fenceBox(c, -72, -72, 72, 72, 0, 2, P.CHAIN_FENCE, P.CONC_WALL); c.clear(-3, 1, 72, 3, 3, 72); c.clear(72, 1, -3, 72, 3, 3);
        Kit.chimney(c, 60, -60, 0, 22, 1.6); c.set(60, 24, -60, P.CAMPFIRE); c.set(60, 23, -60, P.NETHER_BRICKS);
        if (hostile) { Kit.watchtower(c, -64, 64, 0, 8, P.IRON, P.STEEL_FLOOR, P.OLIVE); Kit.watchtower(c, 64, 64, 0, 8, P.IRON, P.STEEL_FLOOR, P.OLIVE); c.mark("vehicle", 30, 1, 40).with("id", "tigr").with("yaw", c.yaw(S)); }
    }
}
