package com.monolith.f35b.client;

import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * Where this mod meets MONOLITH: Physics, the mod that bends knees and elbows, hangs weapons on backs and lets the fallen fall.
 * It rides inside our jar, but it is a mod of its own and may be missing: everything here goes by name and does nothing without it.
 */
public final class Joined {
    private static RenderStateDataKey<Object> key; private static Object blank; private static boolean asked;

    @SuppressWarnings("unchecked")
    private static boolean there() {
        if (!asked) {
            asked = true;
            if (FabricLoader.getInstance().isModLoaded("monolith_physics")) try {
                Class<?> f = Class.forName("com.monolith.physics.client.Figure");
                blank = f.getDeclaredConstructor().newInstance(); key = (RenderStateDataKey<Object>) f.getField("KEY").get(null);
            } catch (ReflectiveOperationException | LinkageError | ClassCastException e) { key = null; System.err.println("[monolith_f35b] MONOLITH: Physics is of a kind this mod does not know, crews are left to it: " + e); }
        }
        return key != null;
    }

    /**
     * Somebody sits in one of our machines, in a pose of our own, the hands on the controls: the figure that the other mod has just made
     * for him is replaced by an empty one, so he is drawn as before. The fallen keep theirs.
     */
    public static void seated(EntityRenderState s) {
        if (s == null || !there()) return;
        FabricRenderState d = (FabricRenderState) (Object) s;
        if (d.getData(key) != null) d.setData(key, blank);
    }

    private Joined() { }
}
