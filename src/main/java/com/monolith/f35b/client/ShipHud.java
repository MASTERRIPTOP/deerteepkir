package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.physics.Ship;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static com.monolith.f35b.client.TankHud.*;

public final class ShipHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("ship_hud"), new ShipHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        ShipEntity t = ShipClient.ship;
        Minecraft mc = Minecraft.getInstance();
        if (t == null || mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        Ship.Spec k = t.spec();
        Ship.Arm a = t.armed();
        if (a != null) {
            boolean locked = ShipClient.target != null && ShipClient.lock >= 1;
            int c = t.ammo[t.arm()] > 0 ? GREEN : RED;
            cross(g, cx, cy, c, false);
            if (a.what() == Ship.GUN || a.what() == Ship.SALVO || a.what() == Ship.WATER) mark(g, mc, pt, ShipClient.hitMark, k.camera, 7, c);
            if (ShipClient.target != null) {
                mark(g, mc, pt, ShipClient.target.position().add(0, 2, 0), k.camera, (int) (28 - 17 * ShipClient.lock), locked ? RED : AMBER);
                if (locked) text(g, cx + 14, cy - 12, t("range", (int) ShipClient.target.distanceTo(t)), RED);
            }
            if (ShipClient.range > 0) far(g, cx, cy, ShipClient.range); else Optics.range(-1);
        }
        Optics.state(1, ShipClient.target != null ? ShipClient.lock : -1, t.damage); Optics.take();
        int rows = k.arms.length, x = 8, y = h - 62 - rows * 10 - (k.type == Ship.SUB ? 12 : 0) - (ShipClient.guns(k) ? 11 : 0);
        back(g, x - 4, y - 4, x + 140, h - 26);
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        double v = Math.abs(t.st.speed());
        text(g, x, y, t("knots", Math.round(v * 1.944), Math.round(v * 3.6)), GREEN);
        text(g, x + 104, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x, y + 12, t("throttle", Math.round(t.st.throttle * 100)), t.st.engine < 1 ? AMBER : GREEN);
        bar(g, x + 104, y + 21 - 8, x + 134, y + 21 - 4, 0xFF20302A);
        int bar = (int) (15 * t.st.throttle); bar(g, x + 119 + Math.min(0, bar), y + 13, x + 119 + Math.max(0, bar), y + 17, GREEN);
        y += 24;
        if (k.type == Ship.SUB) {
            double under = t.surface(t.getX(), t.getZ()) - t.ground(t.getX(), t.getZ()) - k.keel - t.st.depth;
            text(g, x, y, t("depth", String.format(java.util.Locale.ROOT, "%.0f", t.st.depth), (int) Math.max(0, under)), under < 4 ? AMBER : GREEN); y += 12;
        }
        for (int i = 0; i < rows; i++, y += 10) text(g, x, y, Component.literal(i == t.arm() ? "> " : "  ").append(t("w_" + k.arms[i].key())).append(k.arms[i].what() == Ship.WATER ? "" : ": " + t.ammo[i]), t.ammo[i] == 0 ? RED : i == t.arm() ? GREEN : DIM);
        if (ShipClient.guns(k)) text(g, x, y + 1, t(t.guard ? "duty_on" : "duty_off", KeyBinds.LIMITER.getTranslatedKeyMessage()), t.guard ? GREEN : DIM);

        Component m = null; int col = AMBER;
        if (t.st.sink > 0) { m = t("lun_sinks"); col = RED; }
        else if (!ShipClient.engineOn()) m = t("ship_start");
        else if (t.st.engine < 1) m = t("starting");
        else if (t.st.aground) { m = t("aground"); col = RED; }
        else if (k.type == Ship.CUSHION && v < 3) m = t(t.rampOpen || t.ramp > 0.5 ? "ship_ramp_close" : "ship_ramp_open", KeyBinds.GEAR.getTranslatedKeyMessage());
        else if (k.type == Ship.SUB && t.st.depth < 1) m = t("sub_dive", KeyBinds.DOWN.getTranslatedKeyMessage());
        else if (k.net != null) { m = t(t.rampOpen || t.ramp > 0 ? "net_down" : "net_how", KeyBinds.GEAR.getTranslatedKeyMessage()); col = t.ramp > 0 ? GREEN : DIM; }
        else if (a != null && a.what() == Ship.WATER && v < 1.5 && !t.solid().roped()) { m = t("tow_how"); col = DIM; }
        else if (a != null && a.what() == Ship.MAP) m = t("jet_map");
        else if (a != null && a.what() == Ship.TORPEDO) { boolean on = ShipClient.target != null && ShipClient.lock >= 1; m = t(on ? "arm_locked" : ShipClient.target != null ? "arm_locking" : "torpedo_free"); col = on ? RED : DIM; }
        if (m != null) text(g, cx - mc.font.width(m) / 2, h - 62, m, col);
    }
}
