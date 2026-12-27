package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import net.minecraft.world.entity.Entity;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import static com.monolith.f35b.client.TankHud.*;

public final class HeliHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("heli_hud"), new HeliHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        HeliEntity t = HeliClient.heli;
        Minecraft mc = Minecraft.getInstance();
        if (t == null || mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2, sel = HeliClient.weapon();
        float pt = delta.getGameTimeDeltaPartialTick(false);
        double back = t.spec().camera;
        for (Entity e : HeliClient.CONTACTS) if (e.isAlive()) {               // the radar's marks
            boolean fly = Sides.air(e);
            mark(g, mc, pt, HeliClient.middle(e), back, 3, fly ? AMBER : GREEN);
        }
        Entity prey = HeliClient.target;
        boolean locked = prey != null && HeliClient.lock >= 1;
        if (prey != null) {
            int r = (int) (28 - 17 * HeliClient.lock), col = locked ? RED : AMBER;
            mark(g, mc, pt, HeliClient.middle(prey), back, r, col);
            if (locked) mark(g, mc, pt, HeliClient.middle(prey), back, r - 4, col);
        }
        int c = HeliClient.inArc && t.ammo[sel] > 0 ? GREEN : AMBER;
        if (HeliClient.guns) {
            cross(g, cx, cy, c, false);
            mark(g, mc, pt, HeliClient.hitMark, back, sel == 0 ? 6 : 10, c);
            if (HeliClient.range > 0) far(g, cx, cy, HeliClient.range); else Optics.range(-1);
        } else if (!Optics.on()) g.fill(cx, cy, cx + 1, cy + 1, GREEN);                                   // the pilot just flies: the sight is the operator's

        Optics.state(1, prey == null ? -1 : HeliClient.lock, t.damage); Optics.take();
        int x = 8, y = h - 96 - (t.spec().troops > 0 ? 10 : 0);
        back(g, x - 4, y - 4, x + 128, y + 72 + (t.spec().troops > 0 ? 10 : 0));
        double agl = Math.max(0, t.getY() - t.spec().cg - t.ground(t.getX(), t.getZ()));
        text(g, x, y, t("speed", Math.round(Math.hypot(t.st.vel.x, t.st.vel.z) * 3.6)), GREEN);
        text(g, x, y + 12, t("height", Math.round(agl)), GREEN);
        text(g, x + 76, y + 12, Component.literal(String.format("%+.0f", t.st.vel.y)), t.st.vel.y < -7 && agl < 40 ? RED : GREEN);
        for (int i = 0; i < 3; i++) if (t.spec().max[i] > 0) text(g, x, y + 24 + i * 10, t(t.spec().names[i], t.ammo[i]), i == sel ? GREEN : DIM);
        if (t.spec().water) text(g, x, y + 34, t(t.ammo[0] < 100 ? "water_how" : "water_full"), DIM);
        if (t.spec().slide > 0 && t.spec().troops == 0) text(g, x, y + 44, t("side_doors", KeyBinds.GEAR.getTranslatedKeyMessage()), t.cabin > 0.5 ? AMBER : DIM);
        text(g, x, y + 56, t("flares", t.flares, KeyBinds.BRAKE.getTranslatedKeyMessage()), t.decoy > 0 ? AMBER : t.flares > 0 ? GREEN : RED);
        if (t.spec().troops > 0) text(g, x, y + 66, t("squad", t.troops, t.out, KeyBinds.GEAR.getTranslatedKeyMessage()), t.orderOut || t.out > 0 ? AMBER : DIM);
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        text(g, x + 76, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);

        String mode = !HeliClient.flies ? null : !HeliClient.engineOn() ? "heli_start" : t.st.rotor < 0.9 ? "rotor" : HeliClient.manual ? "manual" : t.st.settled ? "ready" : null;
        if (HeliClient.flies && !HeliClient.engineOn() && !t.st.onGround) mode = "autorotation";
        boolean seeker = t.spec().kinds[sel] == ShellEntity.SAM || t.spec().kinds[sel] == ShellEntity.JAVELIN;
        if (mode == null && HeliClient.guns && seeker && t.ammo[sel] > 0) {
            Component m = locked ? t("lock_gun") : prey != null ? t("arm_locking") : t(t.spec().kinds[sel] == ShellEntity.SAM ? "arm_seek_air" : "arm_point");
            text(g, cx - mc.font.width(m) / 2, h - 62, m, locked ? RED : AMBER);
        }
        if (t.tailShot()) { Component m = t("tail_gone", KeyBinds.ENGINE.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, h / 2 - 58, m, RED); }
        else if (t.st.ready < 0.6) { Component m = Component.translatable("hud.monolith_f35b.world_wait"); text(g, cx - mc.font.width(m) / 2, h / 2 - 58, m, AMBER); }
        if (HeliClient.incoming && System.currentTimeMillis() / 160 % 2 == 0) { Component m = t.flares > 0 ? t("drone_incoming", KeyBinds.BRAKE.getTranslatedKeyMessage()) : t("drone_incoming_bare"); text(g, cx - mc.font.width(m) / 2, h / 2 - 46, m, RED); }
        if (mode != null) { Component m = t(mode); text(g, cx - mc.font.width(m) / 2, h - 62, m, HeliClient.manual || mode.equals("autorotation") ? RED : AMBER); }
    }
}
