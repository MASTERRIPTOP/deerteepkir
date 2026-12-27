import com.monolith.world.core.*;
/** Every block the world may ask the game for, after all places have drawn themselves once. */
public class Names { public static void main(String[] a) { Layout L = Planet.get().layout; for (Site s : L.sites) s.marks(); Planet.get().chunk(0, 0); Planet.get().chunk(3, 45); for (String n : B.names()) System.out.println(n); } }
