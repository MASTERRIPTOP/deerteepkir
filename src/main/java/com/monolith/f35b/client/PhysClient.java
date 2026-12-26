package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.RopeRenderer;
import com.monolith.f35b.client.mesh.WreckRenderer;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Solid;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Dynamics;
import com.monolith.f35b.physics.Rigid;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Blows from the server, the tow rope key, and the few words the driver needs about all that. */
public final class PhysClient {
    /** How much the last blow changed the speed of our own vehicle, for tests. */
    public static double felt;

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.WRECK, WreckRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.ROPE, RopeRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.LASH, com.monolith.f35b.client.mesh.LashRenderer::new);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (mc.level != null) com.monolith.f35b.entity.LashEntity.carry(mc.level); });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Shove.TYPE, (p, ctx) -> {
            var l = Minecraft.getInstance().level;
            if (l == null || !(l.getEntity(p.id()) instanceof Heavy h) || !h.own()) return;
            V3 was = h.rigid().speed3();
            Dynamics.impulse(h.rigid(), new V3(p.jx(), p.jy(), p.jz()), new V3(p.rx(), p.ry(), p.rz()));
            felt = h.rigid().speed3().sub(was).len();
            BlastClient.shake = (float) Math.max(BlastClient.shake, Math.min(1.8, felt * 0.35));
        });
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            boolean pull = false;
            while (KeyBinds.UNHOOK.consumeClick()) pull = true;
            if (pull && mc.player != null && mc.player.getVehicle() instanceof com.monolith.f35b.entity.JetEntity j && j.hold() != null && !j.st.onGround) JetArmsClient.doors(260);
            if (pull && mc.player != null && mc.player.getVehicle() instanceof Heavy h && (h.solid().roped() || h.solid().lashed() || h instanceof com.monolith.f35b.entity.Holder c && c.hold() != null)) ClientPlayNetworking.send(new ModNetwork.Unhook(h.self().getId()));
        });
        HudElementRegistry.addLast(MonolithF35B.id("phys_hud"), PhysClient::hud);
    }

    private static void hud(GuiGraphics g, DeltaTracker d) {
        if (Optics.quiet()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !F35BClient.showHud || !(mc.player.getVehicle() instanceof Heavy h) || !h.own()) return;
        Solid s = h.solid(); Rigid r = h.rigid();
        int w = g.guiWidth(), y = g.guiHeight() / 2 + 34;
        if (s.tipped > 0.6 && !(PickupClient.ride != null && PickupClient.ride.spec.bike)) { Component m = TankHud.t("tipped", mc.options.keyJump.getTranslatedKeyMessage()); int tw = mc.font.width(m); g.fill(w / 2 - tw / 2 - 6, y - 5, w / 2 + tw / 2 + 6, y + 13, 0xB0100406); TankHud.text(g, w / 2 - tw / 2, y, m, TankHud.RED); }
        else if (s.stalled() && r.flood > 0.5) mid(g, mc, y, TankHud.t("drowned"), TankHud.RED);
        else if (r.flood > 0.04 && r.wet > 0.02) mid(g, mc, y, TankHud.t("flood", Math.round(r.flood * 100)), TankHud.AMBER);
        int x = w - 8;
        if (s.roped()) { Component m = TankHud.t("rope", KeyBinds.UNHOOK.getTranslatedKeyMessage()); TankHud.text(g, x - mc.font.width(m), 34, m, TankHud.AMBER); }
        double wind = Math.hypot(r.wind.x, r.wind.z);
        if (h.flies() && wind > 0.5) {
            V3 b = r.q.inv(r.wind);
            int a = (int) Math.floorMod(Math.round(Math.atan2(b.x, -b.z) / (Math.PI / 4)), 8L);
            Component m = TankHud.t("wind", Math.round(wind), "↑↗→↘↓↙←↖".substring(a, a + 1));
            TankHud.text(g, x - mc.font.width(m), 22, m, wind > 9 ? TankHud.RED : wind > 5 ? TankHud.AMBER : TankHud.DIM);
        }
    }
    private static void mid(GuiGraphics g, Minecraft mc, int y, Component m, int col) { TankHud.text(g, g.guiWidth() / 2 - mc.font.width(m) / 2, y, m, col); }

    private PhysClient() { }
}
