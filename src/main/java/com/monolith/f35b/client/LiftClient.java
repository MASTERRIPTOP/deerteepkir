package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Doors;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Who has driven onto a lift of the carrier is told so, and sends it down or up without getting out. */
public final class LiftClient {
    private static Doors.Lifted on;

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            on = mc.player != null && mc.level != null && mc.player.getVehicle() instanceof Heavy h && h.self().getControllingPassenger() == mc.player ? Doors.lifted(h) : null;
            if (on == null || mc.screen != null) return;
            boolean go = false;
            while (KeyBinds.GEAR.consumeClick()) go = true;                      // the wheels cannot be pulled up while one stands on them, so the key is free
            if (go) ClientPlayNetworking.send(new ModNetwork.LiftCall(on.n()));
        });
        HudElementRegistry.addLast(MonolithF35B.id("lift_hud"), (g, dt) -> {
            var mc = Minecraft.getInstance(); var d = on;
            if (d == null || mc.player == null || mc.screen != null || mc.options.hideGui) return;
            double t = d.ship().lift[d.n()]; boolean goes = t > 0.001 && t < 0.999;
            Component c = goes ? Component.translatable("hud.monolith_f35b.hull_lift_goes") : Component.translatable("hud.monolith_f35b.hull_lift_" + (t > 0.5 ? "up" : "down"), KeyBinds.GEAR.getTranslatedKeyMessage());
            int w = mc.font.width(c), x = g.guiWidth() / 2, y = 62;
            g.fill(x - w / 2 - 4, y - 2, x + w / 2 + 4, y + 10, 0x90101418); g.drawString(mc.font, c, x - w / 2, y, goes ? 0xFFFFC14C : 0xFF6CFFB0, false);
        });
    }
    private LiftClient() { }
}
