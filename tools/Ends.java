import com.monolith.world.core.*;
import java.util.*;

/**
 * Every road must come to both its places at the level of their gates: java Ends
 * The map 1.2.0 held only the first end; the second came out as the slope from the first left it, up to eight blocks over the street
 * it should have met. Counts the ends that are off as the plan is now (none may be) and as it was (some must be, or this check sees nothing).
 */
public class Ends {
    public static void main(String[] a) {
        Planet w = Planet.get(); Layout L = w.layout; int now = 0, then = 0, steep = 0; double worst = 0; String where = "";
        for (Roads.Road o : L.roads.all) { int n = o.x.length; Site from = L.byId(o.a), to = L.byId(o.b); double[] was = o.was != null ? o.was : o.y;
            if (Math.abs(o.y[0] - (from.y + 0.5)) >= 0.75 || Math.abs(o.y[n - 1] - (to.y + 0.5)) >= 0.75) now++;
            double off = Math.max(Math.abs(was[0] - (from.y + 0.5)), Math.abs(was[n - 1] - (to.y + 0.5))); if (off >= 0.75) then++; if (off > worst) { worst = off; where = to.name + " " + Geo.wrap((int) o.x[n - 1]) + " " + Geo.wrap((int) o.z[n - 1]); }
            for (int i = 1; i < n; i++) if (!o.bridge[i] && !o.bridge[i - 1] && Math.abs(o.y[i] - o.y[i - 1]) > 1.6001) steep++; }
        System.out.println(String.format(Locale.ROOT, "ENDS roads %d; an end off the level of its gate: now %d, then %d (the worst then: %.1f blocks at %s); steps steeper than one in five: %d", L.roads.count(), now, then, worst, where, steep));
        if (now > 0 || steep > 0) { System.out.println("ENDS WRONG"); System.exit(1); }
        if (then == 0) { System.out.println("ENDS WRONG: the old plan shows nothing to put right, so this check sees nothing"); System.exit(1); }
        System.out.println("ENDS ALL RIGHT");
    }
}
