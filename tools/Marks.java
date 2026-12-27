import com.monolith.world.core.*;
/** What comes to life at a place: Marks id [kind] */
public class Marks { public static void main(String[] a) { Site s = Planet.get().layout.byId(a[0]); System.out.println(s + " y " + s.y + " rot " + s.rot); for (Mark m : s.marks()) if (a.length < 2 || m.kind.equals(a[1])) System.out.println(m); } }
