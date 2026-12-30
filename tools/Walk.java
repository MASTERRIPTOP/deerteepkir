import com.monolith.world.core.*;

import java.util.*;

/**
 * A walk through a place without the game: from a point beside it one goes wherever a man could go on foot (a block up, three down, room for his head),
 * and it is said which of its chests, posts, levers and locks he comes to and which he does not.   Walk <id of the place> <u> <v> [ids of gates that stand open ...] [from=<height over the ground of the place>] [top=<never above that>]
 */
public class Walk {
    static final Map<Long, short[]> CH = new HashMap<>(); static final Planet W = Planet.get(); static final Map<Long, Short> MADE = new HashMap<>();
    static long key(int x, int y, int z) { return ((long) (x & 0x3FFFFF) << 42) | ((long) (z & 0x3FFFFF) << 20) | (y & 0xFFFFF); }
    static short at(int x, int y, int z) { Short m = MADE.get(key(Geo.wrap(x), y, Geo.wrap(z))); if (m != null) return m; x = Geo.wrap(x); z = Geo.wrap(z); if (y < Geo.MIN_Y || y >= Geo.MAX_Y) return 0; final int X = x >> 4, Z = z >> 4; short[] c = CH.computeIfAbsent((long) X << 32 | Z & 0xFFFFFFFFL, k -> W.chunk(X, Z)); return c[Planet.index(x, y, z)]; }
    static final String[] THIN = {"lantern", "torch", "cobweb", "skull", "candle", "carpet", "chain", "lever", "button", "sign", "grass", "bush", "poppy", "dandelion", "fern", "cornflower", "tulip", "rail", "lamp[", "bunker_lamp", "siren", "snow", "light", "door["};
    static final Map<Short, Boolean> FREE = new HashMap<>();
    static boolean free(short b) { return b == 0 || FREE.computeIfAbsent(b, k -> { String n = B.name(k); if (n.contains("sea_lantern") || n.contains("trapdoor") || n.contains("froglight") || n.contains("runway_light") || n.contains("searchlight") || n.contains("snow_block") || n.contains("grass_block")) return false; for (String t : THIN) if (n.contains(t)) return true; return false; }); }
    static boolean stand(int x, int y, int z) { return free(at(x, y, z)) && free(at(x, y + 1, z)) && !free(at(x, y - 1, z)) && !B.name(at(x, y - 1, z)).contains("water"); }

    public static void main(String[] a) {
        Site s = W.layout.byId(a[0]); int x = s.wx(Integer.parseInt(a[1]), Integer.parseInt(a[2])), z = s.wz(Integer.parseInt(a[1]), Integer.parseInt(a[2])), y = W.ground(x, z) + 1; int top = 999; for (String q : a) { if (q.startsWith("from=")) y = s.y + Integer.parseInt(q.substring(5)); if (q.startsWith("top=")) top = s.y + Integer.parseInt(q.substring(4)); } while (!stand(x, y, z) && y < Geo.MAX_Y - 2) y++;
        for (int i = 3; i < a.length; i++) for (Mark m : s.marks()) if (m.kind.equals("gate") && m.get("id", "").equals(a[i])) { String[] b = m.get("box", "").split(","); for (int gx = Integer.parseInt(b[0]); gx <= Integer.parseInt(b[3]); gx++) for (int gy = Integer.parseInt(b[1]); gy <= Integer.parseInt(b[4]); gy++) for (int gz = Integer.parseInt(b[2]); gz <= Integer.parseInt(b[5]); gz++) MADE.put(key(Geo.wrap(gx), gy, Geo.wrap(gz)), (short) 0); }
        ArrayDeque<int[]> q = new ArrayDeque<>(); Set<Long> seen = new HashSet<>(); q.add(new int[]{x, y, z}); seen.add(key(x, y, z)); int low = y, R = Math.max(s.hu, s.hv) + 30;
        while (!q.isEmpty()) {
            int[] p = q.poll(); low = Math.min(low, p[1]);
            for (int d = 0; d < 4; d++) {
                int nx = Geo.wrap(p[0] + Canvas.du(d)), nz = Geo.wrap(p[2] + Canvas.dv(d)); if (Math.abs(Geo.delta(s.x, nx)) > R || Math.abs(Geo.delta(s.z, nz)) > R) continue;
                for (int dy = 1; dy >= -3; dy--) {
                    int ny = p[1] + dy; if (ny > top || !stand(nx, ny, nz)) continue; if (dy == 1 && !free(at(p[0], p[1] + 2, p[2]))) continue; boolean ok = true; for (int k = ny; k <= p[1] + 1 && ok; k++) ok = free(at(nx, k, nz)); if (!ok) continue;
                    if (seen.add(key(nx, ny, nz))) q.add(new int[]{nx, ny, nz}); break;
                }
            }
        }
        System.out.println(s + ": from " + x + " " + y + " " + z + " one comes to " + seen.size() + " places, down to " + low + " (" + (low - s.y) + " from the ground of the place)");
        Map<String, int[]> n = new TreeMap<>(); StringBuilder no = new StringBuilder(); int shown = 0;
        for (Mark m : s.marks()) {
            if (!Set.of("loot", "garrison", "cage", "keybox", "lever", "vault", "lock", "npc", "spawn", "plaza").contains(m.kind)) continue; boolean r = false;
            for (int dx = -2; dx <= 2 && !r; dx++) for (int dz = -2; dz <= 2 && !r; dz++) for (int dy = -3; dy <= 2 && !r; dy++) r = seen.contains(key(Geo.wrap(m.x + dx), m.y + dy, Geo.wrap(m.z + dz)));
            int[] c = n.computeIfAbsent(m.kind + (m.get("table", "").isEmpty() ? "" : ":" + m.get("table", "")), k -> new int[2]); c[r ? 0 : 1]++; if (!r && shown++ < 12) no.append("\n   not reached: ").append(m);
        }
        for (var e : n.entrySet()) System.out.println("  " + e.getKey() + ": reached " + e.getValue()[0] + (e.getValue()[1] > 0 ? ", NOT REACHED " + e.getValue()[1] : ""));
        if (no.length() > 0) System.out.println(no.substring(1));
    }
}
