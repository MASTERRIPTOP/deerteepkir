package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.sounds.SoundEvents;

/** What a stun grenade does to the one who saw it: the screen goes white and comes back slowly, the ears ring. */
public final class FlashFx {
    private static float light, noise;
    /** How white the screen is now, 0 to 1. */
    public static float light() { return light; }
    public static float noise() { return noise; }

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Flash.TYPE, (p, ctx) -> {
            light = Math.max(light, p.light()); noise = Math.max(noise, p.noise());
            if (p.noise() > 0.15f && ctx.client().player != null) ctx.client().player.playSound(SoundEvents.BELL_RESONATE, 0.4f + p.noise() * 0.8f, 1.9f);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.isPaused()) return;
            if (mc.level == null) { light = noise = 0; return; }
            light = light > 0.6f ? light - 0.009f : light * 0.96f - 0.002f;       // two seconds of nothing at all, then the world comes back
            if (light < 0) light = 0;
            noise = Math.max(0, noise - 0.006f);
        });
        HudElementRegistry.addLast(MonolithF35B.id("flash_hud"), (g, dt) -> {
            if (light <= 0.004f) return;
            int a = (int) (Math.min(1f, light * 1.3f) * 255);
            g.fill(0, 0, g.guiWidth(), g.guiHeight(), a << 24 | 0xFFFFFF);
        });
    }

    private FlashFx() { }
}
