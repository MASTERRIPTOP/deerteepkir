package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Layout;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;

import java.lang.reflect.Field;

/**
 * The war map of the MONOLITH mod deals out what a region gives by chance. Here the regions are real: oil where the oil fields are,
 * cities where the cities are. This tells the mod so, without the mod having to know of this one. If the mod is away or built otherwise, nothing happens.
 */
final class Hook {
    private Hook() { }
    private static byte[] mine; private static boolean dead; static String state = "нет мода MONOLITH";

    private static boolean asked; static String wards = "is not asked";
    /** The MONOLITH mod asks before a weapon takes a block away: here it learns which places keep theirs. A mod from before 9.12 has no such question. */
    private static void ward() { if (asked || !Brain.ARSENAL) return; asked = true; try { Class.forName("com.monolith.f35b.war.War").getField("ward").set(null, Ward.PLACE); wards = "asks"; } catch (ReflectiveOperationException | RuntimeException e) { System.err.println("[monolith_world] the mod does not ask which places are warded: " + e); } }

    static void tick() {
        ward();
        if (dead || !Conf.now.map_kinds || !Brain.ARSENAL) return;
        try {
            Class<?> conf = Class.forName("com.monolith.f35b.war.Conf"), war = Class.forName("com.monolith.f35b.war.War"); Object m = conf.getField("main").get(null); Class<?> mc = m.getClass();
            int cx = mc.getField("center_x").getInt(m), cz = mc.getField("center_z").getInt(m), radius = mc.getField("map_radius").getInt(m), size = mc.getField("region_size").getInt(m);
            int n = Math.min(128, 2 * Math.max(1, (int) Math.ceil(radius / (double) size)));
            Field f = war.getDeclaredField("kinds"); f.setAccessible(true);
            if (mine == null || mine.length != n * n) mine = kinds(n, cx, cz, size);
            if (f.get(null) != mine) { f.set(null, mine); state = "карта областей передана моду: " + n + " x " + n; }
        } catch (Throwable e) { dead = true; state = "мод MONOLITH устроен иначе, области остаются его: " + e; System.err.println("[monolith_world] " + state); }
    }

    /** What every region is: the best thing that stands in it, mountains give metal, the rest are fields. */
    static byte[] kinds(int n, int cx, int cz, int size) {
        byte[] k = new byte[n * n]; Layout L = Planet.get().layout; Layout.Col c = new Layout.Col();
        for (int b = 0; b < n; b++) for (int a = 0; a < n; a++) { int x = cx + (a - n / 2) * size + size / 2, z = cz + (b - n / 2) * size + size / 2; L.wild(x, z, c); k[b * n + a] = (byte) (c.mount > 0.2f && c.h > Geo.SEA ? Site.STEEL : Site.FIELD); }
        int[] rank = new int[n * n];
        for (Site s : L.sites) {
            int r = Math.max(s.hu, s.hv);
            for (int dz = -r; dz <= r; dz += Math.max(16, size / 4)) for (int dx = -r; dx <= r; dx += Math.max(16, size / 4)) {
                int x = Geo.wrap(s.x + dx), z = Geo.wrap(s.z + dz); if (!s.holds(x, z)) continue;
                int a = Math.floorDiv(x - cx, size) + n / 2, b = Math.floorDiv(z - cz, size) + n / 2; if (a < 0 || b < 0 || a >= n || b >= n) continue;
                int w = s.warAt(x, z), score = s.rank * 10 + (w == Site.CITY ? 5 : w == Site.OIL ? 4 : w == Site.PLANT ? 3 : w == Site.STEEL ? 2 : 1); if (score > rank[b * n + a]) { rank[b * n + a] = score; k[b * n + a] = (byte) w; }
            }
        }
        return k;
    }
}
