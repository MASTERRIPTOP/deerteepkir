import com.monolith.world.core.*;
/** Where the roads cross water: the first point and the length of every bridge. */
public class Bridges { public static void main(String[] a) { for (Roads.Road o : Planet.get().layout.roads.all) { for (int i = 0; i < o.x.length; ) { if (!o.bridge[i]) { i++; continue; } int j = i; while (j < o.x.length && o.bridge[j]) j++; System.out.printf("%s-%s kind %d at %d %d len %d top %.0f%n", o.a, o.b, o.kind, (int) o.x[(i + j) / 2], (int) o.z[(i + j) / 2], (int) (o.s[Math.min(o.x.length - 1, j)] - o.s[i]), o.y[(i + j) / 2]); i = j; } } } }
