package com.monolith.f35b.client.mesh;

import net.fabricmc.loader.api.FabricLoader;

/** A shader pack looks at the machines from the sun as well, for their shadows: then the sides turned away from the player have to be drawn too. */
final class Packs {
    private static java.lang.reflect.Method ask;
    private static Object api;
    private static boolean looked, use;
    private static long next;

    static boolean inUse() {
        long now = System.currentTimeMillis();
        if (now < next) return use;
        next = now + 500;
        if (!looked) {
            looked = true;
            if (FabricLoader.getInstance().isModLoaded("iris")) try {
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi"); api = c.getMethod("getInstance").invoke(null); ask = c.getMethod("isShaderPackInUse");
            } catch (Throwable e) { use = true; }
        }
        if (ask != null) try { use = (Boolean) ask.invoke(api); } catch (Throwable e) { use = true; }
        return use;
    }
    private Packs() { }
}
