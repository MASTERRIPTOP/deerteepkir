package com.monolith.world;

import com.monolith.world.core.Site;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * The owner's own server mod (monolith_server) lies beside this one: it has /spawn, /home and the password at the door. The place its /spawn leads to is kept
 * with the world, and in a world that has just been begun there is none: the command says that no spawn has been set. Here it is given the platform of the
 * first square, unless somebody has chosen a place himself. Nothing of that mod is changed; where it is not, or is another, nothing happens.
 */
final class Beside {
    private Beside() { }
    /** @param was where the squares of older maps let people appear */
    static void spawn(ServerLevel l, Site hub, int[] to, java.util.List<int[]> was) {
        if (!FabricLoader.getInstance().isModLoaded("monolith_server")) return;
        try {
            Class<?> store = Class.forName("com.monolith.server.Store"); Field d = store.getDeclaredField("D"), at = store.getDeclaredField("spawn"); d.setAccessible(true); at.setAccessible(true); Object place = at.get(d.get(null));
            if (place != null) {
                double x = number(place, "x"), z = number(place, "z"); if (Math.abs(x - to[0] - .5) < 1.5 && Math.abs(z - to[2] - .5) < 1.5) return;
                if (was.stream().noneMatch(q -> Math.abs(x - q[0]) <= 8 && Math.abs(z - q[2]) <= 8)) { System.out.println("[monolith_world] /spawn of the server mod stays where somebody has set it: " + (int) x + " " + (int) z); return; }
            }
            Method set = Class.forName("com.monolith.server.Spawn").getDeclaredMethod("set", ServerLevel.class, double.class, double.class, double.class, float.class); set.setAccessible(true); set.invoke(null, l, to[0] + .5, (double) to[1], to[2] + .5, (float) to[3]);
            System.out.println("[monolith_world] /spawn of the server mod leads to the platform of " + hub.name + " now");
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { System.err.println("[monolith_world] /spawn of the server mod is left as it was: " + e); }
    }
    private static double number(Object o, String f) throws ReflectiveOperationException { Field q = o.getClass().getDeclaredField(f); q.setAccessible(true); return q.getDouble(o); }
}
