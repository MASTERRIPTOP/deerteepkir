package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** An oil platform out at sea, on four legs: a derrick, a flare, a pad for a helicopter, and a pump that already works. */
public class Rig extends Site {
    final int seed; public final boolean dry;
    public Rig(String id, String name, int x, int z, int land, boolean guarded) {
        this.id = id; this.x = x; this.z = z; this.land = land; this.y = Geo.SEA + 9; type = "rig"; rank = 1; java.util.Set<String> only = OilField.live; dry = only != null && !only.contains(id); war = dry ? FIELD : OIL; this.name = dry ? name.replace("Платформа", "Заброшенная платформа") : name; hostile = guarded; hu = hv = 30; tidy = false; seed = id.hashCode(); doors = new int[0][];
    }
    @Override protected void build(Canvas c) {
        if (!c.near(-32, -32, 40, 32)) return;
        for (int[] q : new int[][]{{-20, -20}, {20, -20}, {-20, 20}, {20, 20}}) { c.fill(q[0] - 2, -48, q[1] - 2, q[0] + 2, -1, q[1] + 2, P.YELLOW_C); for (int y = -9; y < 0; y += 3) c.walls(q[0] - 2, y, q[1] - 2, q[0] + 2, y, q[1] + 2, P.RUST); }
        c.fill(-24, 0, -24, 24, 0, 24, P.STEEL_FLOOR); c.walls(-24, 1, -24, 24, 1, 24, P.IRON_BARS); c.fill(-24, -1, -24, 24, -1, 24, P.RUST);
        // the well: the pump of the mod stands on a block of oil rock that reaches down into the sea
        c.fill(-3, -40, -3, 3, 0, 3, dry ? B.STONE : OilField.OIL); c.walls(-4, -40, -4, 4, 0, 4, P.RUST); c.fill(-4, 0, -4, 4, 0, 4, P.PLATE); if (!dry) c.mark("entity", 0, 1, 0).with("id", "monolith_f35b:pumpjack").with("yaw", 0);
        for (int y = 1; y <= 26; y++) { int r = y < 9 ? 5 : y < 18 ? 4 : 3; c.set(-r, y, -r - 8, P.IRON_BARS); c.set(r, y, -r - 8, P.IRON_BARS); c.set(-r, y, r - 8 - 2 * (5 - r), P.IRON_BARS); c.set(r, y, r - 8 - 2 * (5 - r), P.IRON_BARS); if (y % 6 == 0) c.fill(-r, y, -13, r, y, -13 + 2 * r, P.RUST); } c.set(0, 27, -8, P.ALARM);
        // quarters, a pad, a flare on a boom, a crane, tanks
        Kit.house(c, 6, 6, 22, 20, 0, 2, Mil.barrack(), seed, W); Kit.helipad(c, -14, 14, 0);
        for (int i = 0; i < 14; i++) c.set(25 + i, 1 + i / 2, -20, P.IRON_BARS); c.set(39, 8, -20, P.CAMPFIRE); c.set(39, 7, -20, P.NETHER_BRICKS);
        Kit.tank(c, 16, -14, 0, 4, 6, P.WHITE, P.RED); Kit.tank(c, -16, -14, 0, 4, 6, P.LGRAY, P.RED); c.set(20, 1, 8, P.CHEST); c.mark("loot", 20, 1, 8).with("table", "fuel");
        for (int y = -9; y <= 0; y++) c.set(-25, y, 0, c.f("ladder[facing=%s]", W)); c.fill(-30, -9, -3, -25, -9, 3, P.STEEL_FLOOR);
        if (hostile) c.mark("garrison", 14, 1, 13).with("size", 6).with("radius", 30).with("hostile", 1).with("army", "").with("kit", "black").with("crew", 0);
    }
}
