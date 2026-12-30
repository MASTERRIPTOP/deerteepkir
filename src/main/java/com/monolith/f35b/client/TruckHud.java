package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.TruckEntity;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.TankHud.*;

public final class TruckHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("truck_hud"), new TruckHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        if (BlastClient.flash > 0.01f) g.fill(0, 0, w, h, (int) (BlastClient.flash * 255) << 24 | 0xFFF4E0);
        if (mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        TruckEntity t = TruckClient.truck;
        if (!TruckClient.FLYING.isEmpty()) {                             // counts down even after getting out
            int y = 8;
            text(g, 8, y, t("in_flight"), AMBER);
            for (int[] f : TruckClient.FLYING) text(g, 8, y += 11, f[2] > 0 ? t("impact", f[0], f[1], String.format("%.1f", f[2] / 20.0)) : t("hit", f[0], f[1]), f[2] > 0 ? GREEN : RED);
        }
        if (t == null) return;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        cross(g, cx, cy, GREEN, true);
        if (TruckClient.range > 0) far(g, cx, cy, TruckClient.range); else Optics.range(-1);
        for (int[] a : TruckClient.TARGETS) {
            int y = mc.level.hasChunk(a[0] >> 4, a[1] >> 4) ? mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, a[0], a[1]) : (int) t.getY();
            mark(g, mc, pt, new Vec3(a[0] + 0.5, y, a[1] + 0.5), 13, 6, RED);
        }

        Optics.state(t.reload > 0 ? 0.5 : 1, TruckClient.TARGETS.isEmpty() ? -1 : TruckClient.ready() ? 1 : 0.5, t.damage); Optics.take();
        int x = 8, y = h - 74, d = (int) (TruckClient.TARGETS.isEmpty() ? 0 : TruckClient.distance(TruckClient.TARGETS.get(0)[0], TruckClient.TARGETS.get(0)[1]));
        back(g, x - 4, y - 4, x + 134, y + 50);
        text(g, x, y, t("speed", Math.round(Math.abs(t.st.forwardSpeed()) * 3.6)), GREEN);
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        text(g, x + 80, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x, y + 12, t(t.kind == 0 ? "gmlrs" : "atacms", t.ammo), t.ammo > 0 ? GREEN : AMBER);
        if (t.stock[t.kind] > 0) text(g, x + 104, y + 12, Component.literal("+" + t.stock[t.kind]), DIM);
        text(g, x, y + 24, t("targets", TruckClient.TARGETS.size()), GREEN);
        if (d > 0) text(g, x + 62, y + 24, t("range", d), GREEN);
        text(g, x, y + 36, t("map_key", KeyBinds.VTOL.getTranslatedKeyMessage()), DIM);

        Component m;
        int c = AMBER;
        if (t.reload > 0) m = t("reloading", (int) Math.ceil(t.reload));
        else if (t.ammo <= 0 && t.stock[t.kind] <= 0 && com.monolith.f35b.ammo.Rounds.of("himars", t.kind == 0 ? "shot" : "big") != null) m = Component.translatable("hud.monolith_f35b.round_none", com.monolith.f35b.ammo.Rounds.of("himars", t.kind == 0 ? "shot" : "big").name());
        else if (TruckClient.launching()) { m = t("launching"); c = RED; }
        else if (TruckClient.TARGETS.isEmpty()) m = t(TruckClient.engineOn() ? "mark" : "tank_start");
        else if (TruckClient.ready()) { m = t("fire", KeyBinds.BRAKE.getTranslatedKeyMessage()); c = GREEN; }
        else m = t(t.st.vel.len() > 0.6 ? "stop_first" : "laying");
        text(g, cx - mc.font.width(m) / 2, h - 62, m, c);
    }
}
