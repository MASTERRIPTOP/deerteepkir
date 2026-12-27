import com.monolith.world.core.*;
/** Lists what the plan holds, tab by tab: type, id, name, x, z, turn, level, half sizes, land, peaceful, held by raiders, marks. */
public class Sites { public static void main(String[] a) { for (Site s : Planet.get().layout.sites) System.out.println(s.type + "\t" + s.id + "\t" + s.name + "\t" + s.x + "\t" + s.z + "\t" + s.rot + "\t" + s.y + "\t" + s.hu + "x" + s.hv + "\t" + (s.land < 0 ? "sea" : Geo.LAND[s.land]) + "\t" + (s.peace ? "peace" : s.hostile ? "hostile" : "open") + "\t" + (a.length > 0 ? s.marks().size() : -1)); } }
