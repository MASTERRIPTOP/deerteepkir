package com.monolith.f35b.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.monolith.f35b.MonolithF35B;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/** Defaults stay clear of the inventory, drop and chat keys. Everything can be rebound. */
public final class KeyBinds {
    private static final KeyMapping.Category CAT = KeyMapping.Category.register(MonolithF35B.id("main"));

    public static KeyMapping UP, DOWN, AFTERBURNER, YAW_LEFT, YAW_RIGHT, ENGINE, VTOL, GEAR, BRAKE,
            LIMITER, MOUSE_AIM, HUD, COAX, FLARES, UNHOOK, CLOAK, VISION, PULSE, PACK, LOOK, SEAT, PDA, VOICE, RADIO, INJECT, STEREO, LAMP;

    private static final java.util.List<KeyMapping> ALL = new java.util.ArrayList<>();
    private static net.minecraft.world.entity.Entity ride;
    /** On foot: flat on the ground and up again. */
    public static KeyMapping PRONE;
    /** At the controls of whatever flies: coloured smoke on and off. */
    public static KeyMapping SMOKE;

    private static KeyMapping reg(String name, int key) {
        KeyMapping k = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.monolith_f35b." + name, InputConstants.Type.KEYSYM, key, CAT));
        ALL.add(k);
        return k;
    }

    public static void init() {
        ENGINE      = reg("engine", GLFW.GLFW_KEY_I);
        PRONE       = reg("prone", GLFW.GLFW_KEY_Z);
        SMOKE       = reg("smoke", GLFW.GLFW_KEY_K);
        UP          = reg("throttle_up", GLFW.GLFW_KEY_SPACE);
        DOWN        = reg("throttle_down", GLFW.GLFW_KEY_LEFT_CONTROL);
        AFTERBURNER = reg("afterburner", GLFW.GLFW_KEY_R);
        YAW_LEFT    = reg("yaw_left", GLFW.GLFW_KEY_Z);
        YAW_RIGHT   = reg("yaw_right", GLFW.GLFW_KEY_C);
        VTOL        = reg("vtol", GLFW.GLFW_KEY_V);
        GEAR        = reg("gear", GLFW.GLFW_KEY_G);
        BRAKE       = reg("brake", GLFW.GLFW_KEY_B);
        LIMITER     = reg("limiter", GLFW.GLFW_KEY_H);
        MOUSE_AIM   = reg("mouse_aim", GLFW.GLFW_KEY_M);
        COAX        = reg("coax", GLFW.GLFW_KEY_LEFT_ALT);
        FLARES      = reg("flares", GLFW.GLFW_KEY_X);
        HUD         = reg("hud", GLFW.GLFW_KEY_Y);
        UNHOOK      = reg("unhook", GLFW.GLFW_KEY_N);
        CLOAK       = reg("suit_cloak", GLFW.GLFW_KEY_K);
        VISION      = reg("suit_vision", GLFW.GLFW_KEY_O);
        PULSE       = reg("suit_pulse", GLFW.GLFW_KEY_U);
        PACK        = reg("pack", GLFW.GLFW_KEY_J);
        LOOK        = reg("look", GLFW.GLFW_KEY_F6);
        SEAT        = reg("seat", GLFW.GLFW_KEY_J);
        PDA         = reg("pda", GLFW.GLFW_KEY_F7);
        VOICE       = reg("voice", GLFW.GLFW_KEY_CAPS_LOCK);
        RADIO       = reg("voice_radio", GLFW.GLFW_KEY_GRAVE_ACCENT);
        INJECT      = reg("inject", GLFW.GLFW_KEY_F8);
        STEREO      = reg("stereo", GLFW.GLFW_KEY_RIGHT_BRACKET);
        LAMP        = reg("headlamp", GLFW.GLFW_KEY_F9);
        // keys pressed on foot are remembered by the game; without this the engine would start by itself on boarding
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            var now = mc.player == null ? null : mc.player.getVehicle();
            if (now != null && now != ride) for (KeyMapping k : ALL) while (k.consumeClick()) { }
            ride = now;
        });
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register(KeyBinds::settle);
    }

    /**
     * MONOLITH: Physics opens its settings with the key of the suit's vision: the two mods were made apart. Settled once, when they first meet;
     * after that the keys are the player's own business, also if he puts them together again.
     */
    private static void settle(net.minecraft.client.Minecraft mc) {
        KeyMapping other = null; for (KeyMapping k : mc.options.keyMappings) if (k.getName().equals("key.monolith_physics.settings")) other = k;
        java.nio.file.Path done = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_keys.txt");
        if (other == null || java.nio.file.Files.exists(done)) return;
        if (other.same(VISION)) { other.setKey(InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_BACKSLASH)); KeyMapping.resetMapping(); mc.options.save(); }
        try { java.nio.file.Files.writeString(done, "The settings of the physics have been moved off the key of the suit's vision once. Delete this file to have it done again.\n"); } catch (java.io.IOException e) { }
    }

    private KeyBinds() { }
}
