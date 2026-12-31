package com.monolith.f35b.client.mesh;

import net.fabricmc.loader.api.FabricLoader;

/** A shader pack looks at the machines from the sun as well, for their shadows: then the sides turned away from the player have to be drawn too. */
public final class Packs {
    private static java.lang.reflect.Method ask;
    private static Object api;
    private static boolean looked, use;
    private static long next;

    public static boolean inUse() {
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
    private static java.lang.reflect.Method shade; private static boolean sought;
    /** Is it the sun that looks just now, for the shadows? */
    public static boolean fromTheSun() {
        if (!inUse()) return false; if (!sought) { sought = true; try { shade = api.getClass().getMethod("isRenderingShadowPass"); } catch (Throwable e) { shade = null; } }
        if (shade != null) try { return (Boolean) shade.invoke(api); } catch (Throwable e) { shade = null; } return false;
    }
    /** Iris leaves out of its picture whatever is drawn in a way it has never heard of. Our glass and our soft smoke are ways of our own, so with a shader pack there were none: it is told what they are like. */
    public static void tell(com.mojang.blaze3d.pipeline.RenderPipeline p, String... like) {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return;
        try {
            Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi"), k = Class.forName("net.irisshaders.iris.api.v0.IrisProgram"); Object it = c.getMethod("getInstance").invoke(null), kind = null;
            for (String n : like) for (Object o : k.getEnumConstants()) if (kind == null && ((Enum<?>) o).name().equals(n)) kind = o;
            if (kind != null) for (var m : c.getMethods()) if (m.getName().equals("assignPipeline") && m.getParameterCount() == 2) { m.invoke(it, p, kind); return; }
        } catch (Throwable e) { Throwable x = e; while (x.getCause() != null) x = x.getCause(); System.out.println("[MONOLITH] the shader pack was not told of " + p.getLocation() + ": " + x); }
    }
    private Packs() { }
}
