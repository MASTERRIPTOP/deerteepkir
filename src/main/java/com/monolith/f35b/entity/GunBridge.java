package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Lets a soldier use the guns of the Monolith Arsenal mod. That mod is optional, so everything goes by name:
 * without it, or if it has changed too much, soldiers keep their built-in rifles.
 */
public final class GunBridge {
    private static final String P = "ru.monolith.weapons.api.";
    private static boolean tried, ready;
    private static Class<?> builder, operator, gun, mode;
    private static final Map<String, Method> CACHE = new HashMap<>();

    public static boolean ready() {
        if (tried) return ready;
        tried = true;
        if (!FabricLoader.getInstance().isModLoaded("monolith_weapons")) return false;
        try {
            builder = Class.forName(P + "item.builder.GunItemBuilder");
            operator = Class.forName(P + "entity.IGunOperator");
            gun = Class.forName(P + "item.IGun");
            mode = Class.forName(P + "item.gun.FireMode");
            ready = true;
        } catch (Throwable t) { fail(t); }
        return ready;
    }

    private static void fail(Throwable t) {
        if (t instanceof InvocationTargetException i && i.getCause() != null) t = i.getCause();
        System.err.println("[monolith_f35b] guns of monolith_weapons are not available to soldiers: " + t);
        ready = false;
    }

    private static Object call(Class<?> c, Object on, String name, Object... a) throws ReflectiveOperationException {
        Method m = CACHE.computeIfAbsent(c.getName() + name + a.length, k -> {
            for (Method q : c.getMethods()) if (q.getName().equals(name) && q.getParameterCount() == a.length) return q;
            return null;
        });
        if (m == null) throw new NoSuchMethodException(c.getName() + "." + name);
        return m.invoke(on, a);
    }

    /** A loaded gun, or an empty stack when there is no such gun. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static ItemStack make(String id, int rounds, boolean auto) {
        if (!ready()) return ItemStack.EMPTY;
        try {
            Object b = call(builder, null, "create");
            call(builder, b, "setCount", 1);
            call(builder, b, "setId", Identifier.parse(id));
            call(builder, b, "setAmmoCount", rounds);
            call(builder, b, "setAmmoInBarrel", true);
            call(builder, b, "setFireMode", Enum.valueOf((Class) mode, auto ? "AUTO" : "SEMI"));
            return (ItemStack) call(builder, b, "build");
        } catch (Throwable t) { fail(t); return ItemStack.EMPTY; }
    }

    public static boolean isGun(ItemStack s) {
        if (s.isEmpty() || !ready()) return false;
        try { return call(gun, null, "getIGunOrNull", s) != null; } catch (Throwable t) { fail(t); return false; }
    }

    /** Takes the gun in the main hand into use. */
    public static void draw(LivingEntity e) {
        if (!ready()) return;
        try {
            Object op = call(operator, null, "fromLivingEntity", e);
            call(operator, op, "initialData");
            call(operator, op, "draw", (Supplier<ItemStack>) e::getMainHandItem);
            call(operator, op, "aim", true);
        } catch (Throwable t) { fail(t); }
    }

    /** @return SUCCESS, COOL_DOWN, NO_AMMO, NEED_BOLT and so on; null when the bridge is down */
    public static String shoot(LivingEntity e, float pitch, float yaw) {
        if (!ready()) return null;
        try {
            Object op = call(operator, null, "fromLivingEntity", e);
            String r = ((Enum<?>) call(operator, op, "shoot", (Supplier<Float>) () -> pitch, (Supplier<Float>) () -> yaw)).name();
            if (r.equals("NEED_BOLT")) call(operator, op, "bolt");
            else if (r.equals("NOT_DRAW")) draw(e);
            return r;
        } catch (Throwable t) { fail(t); return null; }
    }

    public static void fill(ItemStack s, int rounds) {
        try {
            Object g = call(gun, null, "getIGunOrNull", s);
            if (g == null) return;
            call(gun, g, "setCurrentAmmoCount", s, rounds);
            call(gun, g, "setBulletInBarrel", s, true);
        } catch (Throwable t) { fail(t); }
    }

    private GunBridge() { }
}
