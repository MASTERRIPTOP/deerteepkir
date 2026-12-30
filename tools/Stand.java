import com.monolith.world.core.*;
import java.util.*;
/**
 * Does everything that is to come to life have in the plan what it comes to life in? A chest that is to be filled is a box, a cage is a cage, a lock is a
 * socket, and where men are posted or a helper stands there is room for a man and ground under him. What one part of a place has built over another shows here.
 */
public class Stand {
    private static final Map<Long, short[]> CH = new LinkedHashMap<>(512, 0.75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<Long, short[]> e) { return size() > 400; } };
    private static String at(int x, int y, int z) {
        if (y < Geo.MIN_Y || y >= Geo.MIN_Y + Geo.HEIGHT) return "void";
        short[] b = CH.computeIfAbsent(((long) (x >> 4) << 32) ^ ((z >> 4) & 0xffffffffL), k -> Planet.get().chunk(x >> 4, z >> 4)); return B.name(b[(y - Geo.MIN_Y) << 8 | (z & 15) << 4 | (x & 15)]);
    }
    private static boolean open(String n) { return n.equals("air") || n.contains("carpet") || n.contains("grass") && !n.contains("block") || n.contains("fern") || n.contains("flower") || n.contains("torch") || n.contains("rail") || n.contains("button") || n.contains("plate[") || n.contains("snow[") || n.contains("lantern") && !n.startsWith("sea_") || n.contains("chain") || n.contains("cobweb") || n.contains("water") || n.contains("ladder") || n.contains("sign") || n.contains("banner") || n.contains("vine") || n.contains("bush") || n.contains("lever") || n.contains("trapdoor") || n.contains("door") || n.contains("dandelion") || n.contains("poppy"); }
    public static void main(String[] a) {
        Map<String, int[]> n = new TreeMap<>(); int bad = 0;
        for (Site s : Planet.get().layout.sites) { if (a.length > 0 && !s.id.startsWith(a[0])) continue;
            for (Mark m : s.marks()) {
                String here = at(m.x, m.y, m.z), up = at(m.x, m.y + 1, m.z), down = at(m.x, m.y - 1, m.z); boolean ok = switch (m.kind) {
                    case "loot", "keybox" -> here.contains("chest") || here.contains("barrel") || here.contains("crate") || here.contains("shulker") || here.contains("safe") || here.contains("locker") || here.contains("box");
                    case "cage" -> here.startsWith("spawner");
                    case "lock" -> here.startsWith("end_portal_frame");
                    case "lever" -> here.startsWith("lever");
                    case "garrison", "npc" -> open(here) && open(up) && !open(down);
                    default -> true;
                };
                int[] c = n.computeIfAbsent(m.kind, k -> new int[2]); c[0]++; if (!ok) { c[1]++; bad++; if (c[1] <= 25) System.out.println("STANDS WRONG " + s.id + " " + m + ": here " + here + ", above " + up + ", below " + down); }
            }
        }
        for (var e : n.entrySet()) System.out.println("  " + e.getKey() + ": " + e.getValue()[0] + ", wrong " + e.getValue()[1]);
        System.out.println(bad == 0 ? "STAND ALL RIGHT" : "STAND WRONG: " + bad);
    }
}
