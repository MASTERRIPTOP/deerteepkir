import com.monolith.world.core.*;
/** A slice through the generated world, one letter a block: java Cut x z0 z1 y0 y1 (a wall of the world at this x, south to the right, up at the top), or Cut z x0 x1 y0 y1 with "-z" first. */
public class Cut {
    public static void main(String[] a) {
        boolean alongX = a[0].equals("-z"); int o = alongX ? 1 : 0, fix = Integer.parseInt(a[o]), p0 = Integer.parseInt(a[o + 1]), p1 = Integer.parseInt(a[o + 2]), y0 = Integer.parseInt(a[o + 3]), y1 = Integer.parseInt(a[o + 4]);
        Planet w = Planet.get(); java.util.Map<Long, short[]> ch = new java.util.HashMap<>();
        for (int y = y1; y >= y0; y--) {
            StringBuilder s = new StringBuilder(String.format("%4d ", y));
            for (int p = p0; p <= p1; p++) {
                int x = alongX ? p : fix, z = alongX ? fix : p; short[] b = ch.computeIfAbsent(((long) (x >> 4) << 32) ^ ((z >> 4) & 0xffffffffL), k -> w.chunk(x >> 4, z >> 4));
                String n = B.name(b[(y - Geo.MIN_Y) << 8 | (z & 15) << 4 | (x & 15)]); n = n.replace("monolith_f35b:", "");
                s.append(n.equals("air") ? ' ' : n.startsWith("bunker_concrete_stairs") ? '/' : n.startsWith("bunker") ? '#' : n.startsWith("chest") ? 'C' : n.startsWith("sea_lantern") ? '*' : n.startsWith("armor_steel") || n.startsWith("netherite") ? '=' : n.startsWith("steel_floor") || n.startsWith("concrete_tiles") ? '_' : n.startsWith("stone") || n.startsWith("sand") || n.startsWith("gravel") || n.startsWith("deepslate") || n.startsWith("dirt") ? '.' : n.startsWith("lever") ? 'L' : n.startsWith("beacon") ? 'B' : n.charAt(0));
            }
            System.out.println(s);
        }
    }
}
