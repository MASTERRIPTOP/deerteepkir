import com.monolith.world.core.*;
/** The points of the roads near a place: RoadDump x z r */
public class RoadDump { public static void main(String[] a) { int x = Integer.parseInt(a[0]), z = Integer.parseInt(a[1]), r = Integer.parseInt(a[2]); Layout L = Planet.get().layout; Layout.Col c = new Layout.Col(), w = new Layout.Col();
    for (Roads.Road o : L.roads.all) for (int i = 0; i < o.x.length; i++) if (Geo.dist(o.x[i], o.z[i], x, z) < r) { L.wild((int) Math.floor(o.x[i]), (int) Math.floor(o.z[i]), w); L.col((int) Math.floor(o.x[i]), (int) Math.floor(o.z[i]), c); System.out.printf("%s-%s k%d i%d  %.0f %.0f  y %.1f  wild %.1f  col %.1f road %d bridge %b%n", o.a, o.b, o.kind, i, o.x[i], o.z[i], o.y[i], w.h, c.h, c.road, o.bridge[i]); } } }
