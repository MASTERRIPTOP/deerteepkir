import com.monolith.world.core.*;
import java.util.*;

/**
 * Nothing may stand on a carriageway: java Posts [list]
 * Goes over every town of the plan, as it is now and as the map 1.2.0 had it, and counts the lamps and border posts that stand
 * on the asphalt of a street or on a road. The plan of now must have none; the old one is counted to show what has been put right.
 * Also says how many columns of grass lie between a road's end and the street it has come to.
 */
public class Posts {
    public static void main(String[] a) {
        Planet w = Planet.get(); Layout L = w.layout; boolean list = a.length > 0;
        short wall = P.CONC_WALL, lime = B.b("lime_concrete"), lantern = P.SEA_LANTERN, asphalt = P.ASPHALT, line = P.WHITE_LINE, worn = P.ASPHALT_WORN, grass = P.GRASS;
        int[] onStreet = new int[2], onRoad = new int[2], lamps = new int[2], gaps = new int[2]; int towns = 0; List<String> said = new ArrayList<>();
        for (Site s : L.sites) {
            if (!(s.type.equals("capital") || s.type.equals("town") || s.type.equals("village"))) continue; towns++;
            int r = (int) Math.hypot(s.hu, s.hv) + 60, c0x = (s.x - r) >> 4, c1x = (s.x + r) >> 4, c0z = (s.z - r) >> 4, c1z = (s.z + r) >> 4;
            for (int cz = c0z; cz <= c1z; cz++) for (int cx = c0x; cx <= c1x; cx++) {
                short[][] both = w.both(cx, cz);
                for (int e = 0; e < 2; e++) { short[] b = both[e];
                    for (int j = 0; j < 16; j++) for (int i = 0; i < 16; i++) {
                        int x = (cx << 4) + i, z = (cz << 4) + j, k = j << 4 | i; double[] rd = L.roads.by(x, z);
                        for (int y = Math.max(Geo.MIN_Y + 2, s.y - 12); y <= s.y + 24; y++) {
                            short q = b[(y - Geo.MIN_Y) << 8 | k], under = b[(y - 1 - Geo.MIN_Y) << 8 | k];
                            boolean lamp = q == wall && b[(y + 5 - Geo.MIN_Y) << 8 | k] == lantern && under != wall, post = q == lime && under != lime;
                            if (!lamp && !post) continue; if (lamp) lamps[e]++;
                            boolean street = under == asphalt || under == line || under == worn, road = rd != null && rd[0] <= rd[2] + Roads.VERGE;
                            if (street) { onStreet[e]++; if (list && said.size() < 60) said.add((e == 0 ? "now " : "then ") + s.name + ": " + (lamp ? "a lamp" : "a post") + " on the asphalt at " + Geo.wrap(x) + " " + y + " " + Geo.wrap(z)); }
                            else if (road) { onRoad[e]++; if (list && said.size() < 60) said.add((e == 0 ? "now " : "then ") + s.name + ": " + (lamp ? "a lamp" : "a post") + " on the road at " + Geo.wrap(x) + " " + y + " " + Geo.wrap(z)); }
                        }
                        // grass between the end of a road and the street: a column of the plot that is grass and has asphalt of a street on one side and a road on the other, along one line
                        if (s.type.equals("village")) continue;
                        int y = s.y; if (b[(y - Geo.MIN_Y) << 8 | k] != grass || L.at(x, z) != s) continue;
                        for (int[] d : new int[][]{{1, 0}, {0, 1}}) {
                            boolean st = false, ro = false;
                            for (int n = 1; n <= 5; n++) for (int sg = -1; sg <= 1; sg += 2) { int xx = x + d[0] * n * sg, zz = z + d[1] * n * sg; double[] q = L.roads.by(xx, zz); if (q != null && q[0] <= 0.6 && L.at(xx, zz) != s) ro = true; }
                            if (!ro) continue;
                            // is the middle of a street within five blocks on the other side? ask the chunk itself where it can
                            for (int n = 1; n <= 5; n++) for (int sg = -1; sg <= 1; sg += 2) { int ii = i + d[0] * n * sg, jj = j + d[1] * n * sg; if (ii < 0 || ii > 15 || jj < 0 || jj > 15) continue; if (b[(y - Geo.MIN_Y) << 8 | jj << 4 | ii] == line) st = true; }
                            if (st) gaps[e]++;
                        }
                    }
                }
            }
        }
        for (String q : said) System.out.println(q);
        System.out.println("POSTS towns " + towns + "; lamps now " + lamps[0] + ", then " + lamps[1]);
        System.out.println("POSTS on the asphalt of a street: now " + onStreet[0] + ", then " + onStreet[1]);
        System.out.println("POSTS on a road: now " + onRoad[0] + ", then " + onRoad[1]);
        System.out.println("POSTS grass between a road and its street (columns on the middle line): now " + gaps[0] + ", then " + gaps[1]);
        if (onStreet[0] + onRoad[0] + gaps[0] > 0) { System.out.println("POSTS WRONG"); System.exit(1); }
        if (onStreet[1] + onRoad[1] == 0) { System.out.println("POSTS WRONG: the old plan shows nothing to put right, so this check sees nothing"); System.exit(1); }
        System.out.println("POSTS ALL RIGHT");
    }
}
