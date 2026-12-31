package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

/** The places of a vehicle: who sits where, and the key that moves you to the next free one. */
public final class CrewClient implements HudElement {
    private static final int MINE = 0xFF7CFFB4, TAKEN = 0xFFD8E2DC, EMPTY = 0xFF6F7C76, BACK = 0x80101418;

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(CrewClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("crew_hud"), new CrewClient());
    }

    private static int bottom = 48;
    private static boolean held, chose;
    /** Where the list ends and the next thing in that corner of the screen may begin. */
    static int below() { return bottom; }

    /** The vehicle I sit in, if it has places to choose from. */
    public static Seats.Host host() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof Seats.Host h ? h : null;
    }
    /** In a machine with several places: the seat key means the seat, not the backpack. */
    public static boolean seated() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (mc.player.getVehicle() instanceof com.monolith.f35b.entity.PickupEntity || host() != null && host().seats().count() > 1);
    }
    /** My place in it, or -1. */
    public static int role() { Seats.Host h = host(); return h == null ? -1 : h.seats().roleOf(Minecraft.getInstance().player); }

    private static void tick(Minecraft mc) {
        boolean press = false;
        // the seat key held down and a number: straight to that place
        if (mc.player != null && mc.screen == null && seated() && KeyBinds.SEAT.isDown()) for (int i = 0; i < 9; i++) {
            boolean hit = false;
            while (mc.options.keyHotbarSlots[i].consumeClick()) hit = true;
            if (!hit) continue;
            chose = true;
            var v = mc.player.getVehicle();
            if (v instanceof com.monolith.f35b.entity.PickupEntity car) { if (i < car.spec.seats.length) ClientPlayNetworking.send(new ModNetwork.PickupOrder(car.getId(), com.monolith.f35b.entity.PickupEntity.O_SEAT, i + 1)); }
            else if (host() != null && i < host().seats().count()) ClientPlayNetworking.send(new ModNetwork.CrewSeat(v.getId(), i));
        }
        boolean down = KeyBinds.SEAT.isDown() || seated() && KeyBinds.PACK.same(KeyBinds.SEAT) && KeyBinds.PACK.isDown();
        while (KeyBinds.SEAT.consumeClick()) held = true;
        if (seated() && KeyBinds.PACK.same(KeyBinds.SEAT)) while (KeyBinds.PACK.consumeClick()) held = true;                          // on foot the same key opens the backpack
        if (held && !down) { press = !chose; held = false; chose = false; }                                                             // let go without a number: on to the next free place
        if (!press) return;
        Seats.Host h = host();
        if (h == null && mc.player != null && mc.player.getVehicle() instanceof com.monolith.f35b.entity.PickupEntity car) {            // cars keep their own book of who sits where
            if (mc.screen == null) ClientPlayNetworking.send(new ModNetwork.PickupOrder(car.getId(), com.monolith.f35b.entity.PickupEntity.O_SEAT, 0));
            return;
        }
        if (h != null && mc.screen == null && h.seats().count() > 1) ClientPlayNetworking.send(new ModNetwork.CrewSeat(mc.player.getVehicle().getId(), -1));
    }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Seats.Host h = host();
        bottom = 48;
        if (h == null || Optics.quiet() || !F35BClient.showHud || mc.options.hideGui || mc.screen != null) return;
        Seats s = h.seats();
        int n = s.count();
        if (n < 2) return;
        java.util.List<Component> lines = new java.util.ArrayList<>(); java.util.List<Integer> tint = new java.util.ArrayList<>();
        int riders = 0, riding = 0; boolean back = false;
        for (int i = 0; i < n; i++) {
            Entity p = s.in(i);
            if (s.role(i) == Seats.RIDER) { riders++; if (p != null) riding++; back |= p == mc.player; continue; }
            Component who = p == null ? Component.literal("\u2014") : p.getName();
            lines.add(Component.translatable("hud.monolith_f35b.seat_line", i + 1, Component.translatable("hud.monolith_f35b.seat." + h.seatName(i)), who));
            tint.add(p == mc.player ? MINE : p == null ? EMPTY : TAKEN);
        }
        if (riders > 0) { lines.add(Component.translatable("hud.monolith_f35b.seat_riders", riding, riders)); tint.add(back ? MINE : riding > 0 ? TAKEN : EMPTY); }
        lines.add(Component.translatable("hud.monolith_f35b.seat_key", KeyBinds.SEAT.getTranslatedKeyMessage())); tint.add(EMPTY);
        if (mc.player.getVehicle() instanceof com.monolith.f35b.entity.TankEntity t && com.monolith.f35b.client.cabin.Under.has(t, mc.player)) { lines.add(Component.translatable(com.monolith.f35b.client.os.Os.set.under ? "hud.monolith_f35b.hatch_open" : "hud.monolith_f35b.hatch_shut", KeyBinds.FLARES.getTranslatedKeyMessage())); tint.add(EMPTY); }
        int w = 0;
        for (Component c : lines) w = Math.max(w, mc.font.width(c));
        int x = g.guiWidth() - w - 10, y = 48;                                    // under the wind and the rope
        bottom = y + lines.size() * 10 + 8;
        g.fill(x - 4, y - 4, x + w + 4, y + lines.size() * 10 + 2, BACK);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), x, y + i * 10, tint.get(i), true);
    }
}
