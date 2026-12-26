package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.PlantRenderer;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.oil.Fuel;
import com.monolith.f35b.oil.Oil;
import com.monolith.f35b.oil.PlantEntity;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.TankHud.*;

/** Fuel on the display and the console of the refinery. */
public final class OilClient {
    private static final int[] COLOUR = {0xFF565A60, 0xFFE08A2A, 0xFF4FAE62, 0xFF4C86D8, 0xFF38D8C8};

    public static void init() {
        EntityRendererRegistry.register(Oil.PUMP, PlantRenderer::new);
        EntityRendererRegistry.register(Oil.REFINERY, PlantRenderer::new);
        PlantEntity.clientOpen = e -> { var mc = Minecraft.getInstance(); if (mc.player != null && !mc.player.isPassenger()) mc.setScreen(new Console(e)); };
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.FuelState.TYPE, (p, ctx) -> {
            var l = ctx.client().level;
            if (l != null && l.getEntity(p.id()) instanceof Heavy h && !(h instanceof AircraftEntity a && a.locallyControlled)) h.solid().fuel.set(p.left());
        });
        HudElementRegistry.addLast(MonolithF35B.id("fuel_hud"), OilClient::hud);
    }

    private static void hud(GuiGraphics g, DeltaTracker d) {
        if (Optics.quiet()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !F35BClient.showHud || !(mc.player.getVehicle() instanceof Heavy h)) return;
        Entity e = h.self();
        int kind = Fuel.kind(e);
        if (kind == Fuel.NONE) return;
        double f = h.solid().fuel.left();
        int km = (int) Math.round(Fuel.range(e) * f), w = 78, x = g.guiWidth() - w - 8, y = CrewClient.below(), c = f < 0.1 ? RED : f < 0.25 ? AMBER : GREEN;
        g.fill(x - 4, y - 3, x + w + 4, y + 20, BACK);
        text(g, x, y, Oil.name(kind), c);
        Component n = km > 0 ? Component.translatable("hud.monolith_f35b.fuel_km", km) : Component.literal(Math.round(f * 100) + "%");
        text(g, x + w - mc.font.width(n), y, n, c);
        g.fill(x, y + 12, x + w, y + 16, 0xFF20262A);
        g.fill(x, y + 12, x + (int) Math.round(w * f), y + 16, f < 0.1 && e.tickCount % 10 < 5 ? RED : COLOUR[kind]);
        if (f < 0.1) { Component m = Component.translatable(f <= 0 ? "hud.monolith_f35b.fuel_empty" : "hud.monolith_f35b.fuel_low", Oil.name(kind)); text(g, g.guiWidth() - 8 - mc.font.width(m), y + 24, m, RED); }
    }

    /** Four tanks and what can be done with them. */
    public static final class Console extends Screen {
        public final PlantEntity e;
        private final Button[] b = new Button[5];
        private int left, top;
        private static final int W = 248, H = 168;
        public Console(PlantEntity e) { super(Component.translatable("entity.monolith_f35b.refinery")); this.e = e; }

        @Override
        protected void init() {
            left = (width - W) / 2; top = (height - H) / 2;
            for (int k = 1; k <= 3; k++) { int what = k; b[k - 1] = put("refinery_fill", left + 64 + (k - 1) * 60, top + 106, 56, what); }
            b[3] = put("refinery_pour", left + 4, top + 106, 56, PlantEntity.POUR);
            b[4] = put("refinery_vehicles", left + 4, top + 132, W - 8, PlantEntity.ROUND);
        }
        private Button put(String key, int x, int y, int w, int what) {
            return addRenderableWidget(Button.builder(Component.translatable("hud.monolith_f35b." + key), q -> ClientPlayNetworking.send(new ModNetwork.PlantAsk(e.getId(), what))).bounds(x, y, w, 20).build());
        }
        @Override public void tick() {
            if (e.isRemoved() || minecraft.player == null || e.distanceToSqr(minecraft.player) > 144) { onClose(); return; }
            for (int k = 1; k <= 3; k++) b[k - 1].active = e.stock(k) > 0;
            b[4].active = e.stock(1) + e.stock(2) + e.stock(3) > 0;
        }
        @Override
        public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
            g.fill(0, 0, width, height, 0x90080C0E);
            g.fill(left - 4, top - 6, left + W + 4, top + H, 0xF01A2024); g.fill(left - 4, top - 6, left + W + 4, top - 5, 0xFFE08A2A);
            text(g, left + 4, top, title, 0xFFE8ECEA);
            Component s = Component.translatable(e.working() ? "hud.monolith_f35b.refinery_on" : e.stock(0) == 0 ? "hud.monolith_f35b.refinery_dry" : "hud.monolith_f35b.refinery_stop");
            text(g, left + W - 4 - font.width(s), top, s, e.working() ? GREEN : AMBER);
            for (int k = 0; k < 4; k++) {
                int x = left + 4 + k * 60, y = top + 18, n = e.stock(k), h = 60, f = h * n / PlantEntity.ROOM;
                g.fill(x + 12, y, x + 44, y + h, 0xFF0E1214); g.fill(x + 12, y + h - f, x + 44, y + h, COLOUR[k]);
                for (int q = 1; q < 4; q++) g.fill(x + 12, y + h * q / 4, x + 20, y + h * q / 4 + 1, 0x80FFFFFF);
                g.renderItem(new ItemStack(k == 0 ? Oil.of("can_oil") : Oil.can(k)), x + 20, y + h - 18);
                Component m = k == 0 ? Component.translatable("fuel.monolith_f35b.oil") : Oil.name(k);
                text(g, x + 28 - font.width(m) / 2, y + h + 4, m, 0xFFE8ECEA);
                Component c = Component.literal(n + " / " + PlantEntity.ROOM); text(g, x + 28 - font.width(c) / 2, y + h + 14, c, DIM);
            }
            Component m = Component.translatable("hud.monolith_f35b.refinery_hint");
            text(g, left + W / 2 - font.width(m) / 2, top + 156, m, DIM);
        }
        @Override public boolean isPauseScreen() { return false; }
    }
    private OilClient() { }
}
