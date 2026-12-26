package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.physics.DroneModel;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.TankHud.*;

/** The operator's screen: numbers, target, and snow when the link gets thin. */
public final class DroneHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("drone_hud"), new DroneHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        DroneEntity t = DroneClient.drone;
        if (t == null) {
            if (DroneClient.lost > 0) {
                snow(g, w, h, Math.min(1, DroneClient.lost / 14f), 0xE0);
                Component m = t("signal_lost");
                text(g, cx - mc.font.width(m) / 2, cy - 4, m, RED);
            }
            return;
        }
        if (DroneClient.flash > 0) g.fill(0, 0, w, h, DroneClient.flash * 42 << 24 | 0xFFFFFF);
        if (DroneClient.noise > 0.05f) snow(g, w, h, 0.35f + DroneClient.noise * 1.1f, (int) (0x60 + 0x80 * DroneClient.noise));
        if (DroneClient.signal < 0.3) snow(g, w, h, (float) (1 - DroneClient.signal / 0.3) * 0.75f, 0x70);
        if (!F35BClient.showHud) return;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        double cam = t.spec.camera();
        int c = t.auto == DroneEntity.HAND ? GREEN : AMBER;
        if (DroneClient.thermal) heat(g, mc, t, w, h, pt, cam);
        if (DroneClient.incoming && System.currentTimeMillis() / 160 % 2 == 0) { Component m = t(t.flares > 0 ? "drone_incoming" : "drone_incoming_bare", KeyBinds.COAX.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, cy - 34, m, RED); }
        // camera frame, crosshair, and a ring where the nose points right now
        for (int s = 0; s < 4; s++) { int x = s % 2 == 0 ? w / 6 : w - w / 6, y = s < 2 ? h / 7 : h - h / 5, dx = s % 2 == 0 ? 1 : -1, dy = s < 2 ? 1 : -1; g.fill(Math.min(x, x + 18 * dx), y, Math.max(x, x + 18 * dx), y + 1, DIM); g.fill(x, Math.min(y, y + 12 * dy), x + 1, Math.max(y, y + 12 * dy), DIM); }
        g.fill(cx - 9, cy, cx - 3, cy + 1, c); g.fill(cx + 4, cy, cx + 10, cy + 1, c); g.fill(cx, cy - 9, cx + 1, cy - 3, c); g.fill(cx, cy + 4, cx + 1, cy + 10, c);
        Vec3 nose = mc.player.getEyePosition(pt).add(new Vec3(t.st.dir.x, t.st.dir.y, t.st.dir.z).scale(120));
        if (t.st.phase == DroneModel.FLY && !t.spec.copter()) mark(g, mc, pt, nose, cam, 5, DIM);
        for (int[] a : DroneClient.TARGETS) {
            int y = mc.level.hasChunk(a[0] >> 4, a[1] >> 4) ? mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, a[0], a[1]) : (int) DroneClient.home.y;
            mark(g, mc, pt, new Vec3(a[0] + 0.5, y, a[1] + 0.5), cam, 8, a == DroneClient.TARGETS.get(DroneClient.TARGETS.size() - 1) && !t.spec.civil() ? RED : GREEN);
        }
        if (t.auto == DroneEntity.SPOT) { Vec3 s = new Vec3(t.ax, Double.isNaN(t.ay) ? t.getY() - 20 : t.ay, t.az); mark(g, mc, pt, s, cam, 7, RED); mark(g, mc, pt, s, cam, 11, RED); }
        Entity p = DroneClient.prey;
        if (t.spec.hunter()) {
            for (Entity e : DroneClient.CONTACTS) if (e != p) mark(g, mc, pt, RigClient.middle(e), cam, 5, AMBER);
            if (p != null) { boolean on = DroneClient.lock >= DroneClient.LOCKED; Vec3 at = p.getPosition(pt).add(RigClient.middle(p).subtract(p.position())); mark(g, mc, pt, at, cam, on ? 9 : 9 + DroneClient.LOCKED - DroneClient.lock, on ? RED : AMBER); if (t.auto == DroneEntity.CHASE) mark(g, mc, pt, at, cam, 13, RED); }
        }
        if (t.spec.seeker() && p != null) { mark(g, mc, pt, p.getPosition(pt).add(RigClient.middle(p).subtract(p.position())), cam, 9, t.auto == DroneEntity.CHASE ? RED : AMBER); }
        int x = 8, y = h - 86, ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, t.getBlockX(), t.getBlockZ());
        g.fill(x - 4, y - 16, x + 140, y + 62, BACK);
        text(g, x, y + 48, t.arms > 0 ? t("drone_load_arms", t.flares, t.arms) : t("drone_load", t.flares), t.flares > 0 ? GREEN : AMBER);
        if (t.auto == DroneEntity.ROUTE) text(g, x + 144, y + 24, t("drone_set_height", (int) Math.round(t.cruise)), AMBER);
        text(g, x, y - 12, t.getName(), GREEN);
        text(g, x, y, Component.literal("X " + t.getBlockX() + "  Y " + t.getBlockY() + "  Z " + t.getBlockZ()), DIM);
        text(g, x, y + 12, t.spec.copter() ? t("copter_speed", Math.round(t.st.speed * 3.6)) : t("drone_speed", Math.round(t.st.speed * 3.6), Math.round(DroneClient.throttle * 100)), GREEN);
        text(g, x, y + 24, t("drone_height", Math.round(t.getY() - ground), (int) Math.hypot(t.getX() - DroneClient.home.x, t.getZ() - DroneClient.home.z)), GREEN);
        int s = (int) Math.round(DroneClient.signal * 100);
        text(g, x, y + 36, t("signal", s), s > 40 ? GREEN : s > 15 ? AMBER : RED);
        int[] a = DroneClient.TARGETS.isEmpty() ? null : DroneClient.TARGETS.get(Math.min(t.leg, DroneClient.TARGETS.size() - 1));
        if (a != null) text(g, x + 72, y + 36, t("range", (int) Math.hypot(a[0] - t.getX(), a[1] - t.getZ())), t.spec.civil() ? GREEN : RED);

        Component m;
        int col = AMBER;
        if (t.st.phase == DroneModel.CHUTE) m = t("chute_down");
        else if (t.spec.civil()) {
            Component go = KeyBinds.BRAKE.getTranslatedKeyMessage(), back = KeyBinds.GEAR.getTranslatedKeyMessage();
            boolean rail = t.st.phase == DroneModel.RAIL;
            if (rail) m = t.st.armed ? t("starting") : t.spec.farm() ? t("agro_start") : a != null ? t("civil_start_auto", go) : t(t.spec.copter() ? "quad_start" : "orlan_start", KeyBinds.VTOL.getTranslatedKeyMessage());
            else if (t.auto == DroneEntity.HOME) m = t("going_home", back);
            else if (t.auto == DroneEntity.ROUTE) m = t.spec.farm() ? t("agro_works") : t("drone_route", go);
            else { m = t.spec.farm() ? t("agro_hint", back) : t(t.spec.copter() ? "quad_hint" : "orlan_hint", back); col = DIM; }
        }
        else if (t.st.phase == DroneModel.ROLL) m = t("uav_roll");
        else if (t.auto == DroneEntity.HOME) m = t("uav_home", KeyBinds.GEAR.getTranslatedKeyMessage());
        else if (t.auto == DroneEntity.LOITER) m = t("uav_loiter", KeyBinds.YAW_RIGHT.getTranslatedKeyMessage());
        else if (t.st.phase == DroneModel.RAIL) m = t.st.armed ? t("starting") : t.spec.hunter() ? t("drone_start") : a == null ? t("drone_start_map", KeyBinds.VTOL.getTranslatedKeyMessage()) : DroneClient.others > 0 ? t("drone_start_swarm", KeyBinds.BRAKE.getTranslatedKeyMessage(), KeyBinds.VTOL.getTranslatedKeyMessage(), DroneClient.others + 1) : t("drone_start_auto", KeyBinds.BRAKE.getTranslatedKeyMessage());
        else if (t.auto == DroneEntity.CHASE || t.auto == DroneEntity.SPOT) { m = t("drone_attack"); col = RED; }
        else if (t.auto == DroneEntity.ROUTE) m = t("drone_route", KeyBinds.BRAKE.getTranslatedKeyMessage());
        else if (t.spec.hunter()) { boolean on = p != null && DroneClient.lock >= DroneClient.LOCKED; m = t(on ? "drone_locked" : "no_lock"); col = on ? RED : DIM; }
        else if (t.spec.plane()) { m = t(t.arms > 0 ? "uav_hint_plane" : "uav_hint_empty", KeyBinds.GEAR.getTranslatedKeyMessage()); col = DIM; }
        else if (t.spec.seeker()) { m = t(p != null ? "uav_hint_locked" : "uav_hint_seeker"); col = p != null ? AMBER : DIM; }
        else if (t.spec.chute()) { m = t("drone_hint_chute", KeyBinds.GEAR.getTranslatedKeyMessage()); col = DIM; }
        else { m = t("drone_hint"); col = DIM; }
        text(g, cx - mc.font.width(m) / 2, h - 118, m, col);
        if (a != null && t.auto == DroneEntity.ROUTE) {
            Component n = t.spec.civil() ? t("civil_leg", Math.min(t.leg, DroneClient.TARGETS.size() - 1) + 1, DroneClient.TARGETS.size(), a[0], a[1]) : t(t.spec.plane() ? "uav_leg" : "drone_leg", Math.min(t.leg, DroneClient.TARGETS.size() - 1) + 1, DroneClient.TARGETS.size(), a[0], a[1], DroneClient.seconds());
            text(g, cx - mc.font.width(n) / 2, 10, n, AMBER);
        }
        if (!DroneClient.note.getString().isEmpty()) text(g, cx - mc.font.width(DroneClient.note) / 2, 24, DroneClient.note, GREEN);
    }

    /** Everything warm gets a frame: creatures white, vehicles amber. */
    private static void heat(GuiGraphics g, Minecraft mc, DroneEntity t, int w, int h, float pt, double cam) {
        g.fill(0, 0, w, h, 0x30102418);
        for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, 0x14000000);
        int n = 0;
        for (Entity e : mc.level.entitiesForRendering()) {
            boolean car = e instanceof com.monolith.f35b.entity.MonolithVehicle;
            if (e == t || e == mc.player || com.monolith.f35b.entity.Sides.hidden(e) || com.monolith.f35b.suit.Exos.cold(e) || e.getVehicle() != null || !car && !(e instanceof net.minecraft.world.entity.LivingEntity) || e.distanceTo(t) > 260) continue;
            mark(g, mc, pt, RigClient.middle(e), cam, car ? 7 : 4, car ? AMBER : 0xFFFFFFFF);
            n++;
        }
        text(g, w - 96, h / 7 + 4, t("drone_heat", n), 0xFFFFFFFF);
    }

    static void snow(GuiGraphics g, int w, int h, float k, int alpha) {
        var r = new java.util.Random(System.nanoTime() / 40_000_000L);
        int n = (int) (420 * k);
        for (int i = 0; i < n; i++) { int v = 60 + r.nextInt(190), x = r.nextInt(w), y = r.nextInt(h); g.fill(x, y, x + 3 + r.nextInt(26), y + 1 + r.nextInt(2), alpha << 24 | v << 16 | v << 8 | v); }
        for (int i = 0; i < 5 * k; i++) { int y = r.nextInt(h); g.fill(0, y, w, y + 2 + r.nextInt(7), (int) (alpha * 0.6) << 24 | 0x202428); }
    }
}
