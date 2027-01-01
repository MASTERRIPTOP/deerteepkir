package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Speed, height, power, gear, mode. Anything else appears only when it needs attention. */
public final class JetHud implements HudElement {
    private static final int GREEN = 0xFF6CFFB0, DIM = 0xFF3FB07A, AMBER = 0xFFFFC14C, RED = 0xFFFF5A4C;
    /** Where the word about the bomb sight stands this frame: a row higher when the hold has a line of its own. */
    private static int sightY;

    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("jet_hud"), new JetHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        AircraftEntity jet = F35BClient.localJet;
        Minecraft mc = Minecraft.getInstance();
        if (jet == null || !F35BClient.showHud || mc.options.hideGui) return;
        var st = jet.st;
        boolean inside = mc.options.getCameraType().isFirstPerson();
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2, top = cy - 18;
        // from outside the aircraft fills the middle, so the figures move out to the sides
        int gap = inside ? 0 : Math.min(110, Math.max(0, cx - 150)), l = cx - 104 - gap, r = cx + 62 + gap;
        boolean hover = st.hoverMode;

        Optics.take();                                                             // under the bomb sight all this is written in the sight
        text(g, l, top, t("speed", (int) (st.tas * 3.6)), GREEN);
        text(g, l, top + 12, hover ? t("vs", String.format("%+.1f", st.vsi)) : t("thrust", F35BClient.throttle() >= 1 && jet.ctl.afterburner
                ? Component.translatable("hud.monolith_f35b.ab") : (int) Math.round(F35BClient.throttle() * 100) + "%"), GREEN);
        text(g, r, top, t("height", (int) Math.max(0, st.aglM - jet.airframe().gearLeft.z - jet.airframe().wheelR + 0.5)), GREEN);
        boolean moving = st.gear > 0.01 && st.gear < 0.99;
        text(g, r, top + 12, t(moving ? "gear_moving" : st.gear > 0.5 ? "gear_down" : "gear_up"), moving ? AMBER : st.gear > 0.5 ? GREEN : DIM);

        if (Optics.on()) { arms(g, mc, jet, delta.getGameTimeDeltaPartialTick(false)); return; }
        // mode badge: on the F-35B it must be impossible to miss
        String mode; int col = GREEN;
        if (!F35BClient.engineOn()) { mode = "engine_off"; col = AMBER; }
        else if (st.engine < 1) { mode = "starting"; col = AMBER; }
        else if (st.ready < 0.6) { mode = "world_wait"; col = AMBER; }                    // the land ahead has not come from the server yet, see Ahead
        else if (F35BClient.vtolOn() && !hover) { mode = "too_fast"; col = RED; }
        else if (F35BClient.vtolOn() && st.fanRpm < 0.98) { mode = "to_vtol"; col = AMBER; }
        else if (!F35BClient.vtolOn() && st.fanRpm > 0.02) { mode = "from_vtol"; col = AMBER; }
        else if (hover) mode = "vtol";
        else mode = jet.airframe().hasLiftSystem() ? "flight" : "normal";
        Component badge = t(mode);
        if (seat != jet.getId()) { seat = jet.getId(); sat = System.currentTimeMillis(); }
        int w = mc.font.width(badge), by = g.guiHeight() - (System.currentTimeMillis() - sat < 3500 ? 92 : 74);      // the game's own line, how to get out, stands there for three seconds
        g.fill(cx - w / 2 - 5, by - 3, cx + w / 2 + 5, by + 11, 0x90101418);
        g.fill(cx - w / 2 - 5, by + 11, cx + w / 2 + 5, by + 12, col);
        g.drawString(mc.font, badge, cx - w / 2, by, col, false);

        // a single horizon line; numbers and ladders are left to the brave
        if (!st.onGround && mc.options.getCameraType().isFirstPerson() && !F35BClient.mouseAim) {
            double a = Math.toRadians(-st.q.bankDeg()), off = Math.max(-60, Math.min(60, Math.toDegrees(Math.asin(st.q.forward().y)) * 2.2));
            double c = Math.cos(a), s = Math.sin(a);
            for (int i = 16; i <= 44; i += 2) for (int k = -1; k <= 1; k += 2)
                g.fill((int) (cx + i * k * c - off * s), (int) (cy + i * k * s + off * c), (int) (cx + i * k * c - off * s) + 2, (int) (cy + i * k * s + off * c) + 1, DIM);
        }

        // Two lines over the hotbar and no more: the hold's own, and over it the word about the bomb sight. Each has its row, so they never print over one another.
        Component low = null;
        if (jet instanceof com.monolith.f35b.entity.Holder h && h.hold() != null) {
            int load = com.monolith.f35b.entity.LashEntity.count(h);
            low = st.onGround ? st.vel.len() < 4 ? t(JetArmsClient.ramp ? "ship_ramp_close" : "ship_ramp_open", KeyBinds.GEAR.getTranslatedKeyMessage()) : null : load > 0 ? t("il76_drop") : null;
        }
        if (low == null && !st.onGround && JetArmsClient.slot(jet) != null && JetArmsClient.slot(jet).side()) low = t(JetArmsClient.gunner ? "side_back" : "side_key", KeyBinds.COAX.getTranslatedKeyMessage());
        sightY = g.guiHeight() - (low != null ? 58 : 52);
        arms(g, mc, jet, delta.getGameTimeDeltaPartialTick(false));
        if (low != null) text(g, cx - mc.font.width(low) / 2, g.guiHeight() - 46, low, GREEN);
        // The autopilot speaks at the top, in the middle. The corner on the left belongs to the map, and with the instruments moved to the top
        // the list of weapons stands right under this line: then the second line goes over it, not under.
        Component ap = AutoClient.words(jet);
        if (ap != null) { int aw = mc.font.width(ap); g.fill(cx - aw / 2 - 5, 24, cx + aw / 2 + 5, 38, 0x90101418); g.fill(cx - aw / 2 - 5, 38, cx + aw / 2 + 5, 39, GREEN); text(g, cx - aw / 2, 27, ap, GREEN); }
        else if (jet.canAuto() && !RaceClient.on) { Component m = t("auto_key", KeyBinds.VTOL.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, 27, m, DIM); }
        else if (jet.airframe().tilt && jet.locallyControlled && F35BClient.engineOn()) { Component m = st.onGround ? t("tilt_up", KeyBinds.UP.getTranslatedKeyMessage()) : hover ? t("tilt_go", KeyBinds.VTOL.getTranslatedKeyMessage(), KeyBinds.DOWN.getTranslatedKeyMessage()) : t("tilt_back", KeyBinds.VTOL.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, 27, m, DIM); }
        if (ap != null && !st.onGround && jet instanceof com.monolith.f35b.entity.Holder ch && ch.hold() != null) { Component m = t("auto_walk", mc.options.keyShift.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, Layout.side == Layout.TOP ? 12 : 42, m, DIM); }
        DeckClient.render(g, mc, jet, delta.getGameTimeDeltaPartialTick(false));
        int wy = cy + 30;
        if (JetArmsClient.warned && jet.tickCount % 8 < 5) wy = warn(g, mc, cx, wy, "missile", RED);
        if (st.fuel < jet.airframe().fuelMax * 0.1) wy = warn(g, mc, cx, wy, "fuel", AMBER);
        // beyond the stall on purpose is a figure, not a warning; and where such a figure can be flown the pilot is told how
        if (st.figure > 0 && st.alphaDeg > Math.toDegrees(jet.airframe().alphaLim)) wy = warn(g, mc, cx, wy, "cobra", GREEN);
        else if (st.stalled) wy = warn(g, mc, cx, wy, "stall", RED);
        else if (jet.locallyControlled && !hover && st.figure <= 0 && st.gear < 0.5 && com.monolith.f35b.physics.FlightModel.corridor(jet.airframe(), st)) {
            Component m = t("cobra_key", KeyBinds.LIMITER.getTranslatedKeyMessage(), mc.options.keyDown.getTranslatedKeyMessage()); text(g, cx - mc.font.width(m) / 2, wy, m, DIM); wy += 12;
        }
        if (!hover && st.gear < 0.5 && st.aglM < 40 && st.vsi < -6) wy = warn(g, mc, cx, wy, "gear_warn", RED);
        if (st.onGround && F35BClient.brakeOn()) warn(g, mc, cx, wy, "brake", AMBER);
    }

    private static int seat = -1; private static long sat;

    /** Weapon list, the gun or bomb mark, and the box round the target. */
    private static void arms(GuiGraphics g, Minecraft mc, AircraftEntity jet, float pt) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2, y = h - 62;
        var s = JetArmsClient.slot(jet);
        boolean sight = JetArmsClient.bombsight;
        int wide = 0;
        for (var a : jet.arms()) wide = Math.max(wide, mc.font.width(Component.literal("> ").append(t("w_" + a.key())).append(": " + a.max())));
        TankHud.back(g, 4, y - 4, 13 + wide, y + 32);
        for (int i = 0; i < 3; i++) {
            boolean on = i == JetArmsClient.weapon;
            text(g, 8, y + i * 11, Component.literal(on ? "> " : "  ").append(t("w_" + jet.arms()[i].key())).append(": " + jet.ammo[i]), jet.ammo[i] == 0 ? RED : on ? GREEN : DIM);
        }
        if (jet.st.onGround) return;
        Optics.taking = false;
        if (JetArmsClient.mark != null) {
            if (sight) { Optics.range((int) JetArmsClient.mark.distanceTo(jet.position())); Optics.state(1, -1, jet.st.damage); }
            int c = jet.ammo[JetArmsClient.weapon] == 0 ? RED : GREEN;
            int[] p = project(mc, JetArmsClient.markOld.lerp(JetArmsClient.mark, pt), pt);
            if (p != null) {
                int r = s.gun() || s.rockets() ? 9 : sight ? 16 : 12;
                TankHud.ring(g, p[0], p[1], r, c);
                g.fill(p[0], p[1], p[0] + 1, p[1] + 1, c);
                if (s.bomb()) { g.fill(p[0] - r - 5, p[1], p[0] - r, p[1] + 1, c); g.fill(p[0] + r, p[1], p[0] + r + 5, p[1] + 1, c); g.fill(p[0], p[1] - r - 5, p[0] + 1, p[1] - r, c); }
                if (s.bomb() && !sight) text(g, p[0] + r + 8, p[1] - 4, t("range", (int) JetArmsClient.mark.distanceTo(jet.position())), DIM);
            }
        }
        if (sight) Optics.take();
        if (s.bay()) { double b = jet.st.bays; if (b > 0.02) { Component m = t(b > 0.9 ? "bay_open" : "bay_moving"); text(g, cx - mc.font.width(m) / 2, h - 92, m, b > 0.9 ? GREEN : AMBER); } }
        if (s.bomb() && !sight) { Component m = t("bombsight"); text(g, cx - mc.font.width(m) / 2, sightY > 0 ? sightY : h - 52, m, DIM); }
        if (s.map()) { Component m = t("jet_map"); text(g, cx - mc.font.width(m) / 2, h - 52, m, jet.ammo[JetArmsClient.weapon] > 0 ? GREEN : RED); }
        if (s.seeker()) {
            Component m;
            if (JetArmsClient.target == null) m = t(s.type() == com.monolith.f35b.entity.JetArms.AAM ? "arm_seek_air" : "agm_point");
            else {
                boolean ok = JetArmsClient.lock >= 1;
                int[] p = project(mc, JetArmsClient.middle(JetArmsClient.target), pt);
                if (p != null) {
                    int r = (int) (28 - 18 * JetArmsClient.lock), c = ok ? RED : AMBER;
                    TankHud.ring(g, p[0], p[1], r, c); if (ok) TankHud.ring(g, p[0], p[1], r - 3, c);
                    text(g, p[0] + r + 4, p[1] - 4, t("range", (int) JetArmsClient.target.distanceTo(jet)), c);
                }
                m = t(ok ? "arm_locked" : "arm_locking");
            }
            text(g, cx - mc.font.width(m) / 2, h - 52, m, JetArmsClient.lock >= 1 ? GREEN : AMBER);
        }
    }

    /** A point of the world on the screen, through whatever the camera is doing. Null when it is behind. */
    static int[] project(Minecraft mc, net.minecraft.world.phys.Vec3 at, float pt) {
        var cam = mc.gameRenderer.getMainCamera();
        var d = at.subtract(cam.position());
        var v = new org.joml.Vector3f((float) d.x, (float) d.y, (float) d.z).rotate(new org.joml.Quaternionf(cam.rotation()).conjugate());
        if (v.z > -1) return null;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        double fov = Math.toRadians(mc.options.fov().get() * Sight.at(pt)), k = h / 2.0 / Math.tan(fov / 2) / -v.z;
        int x = (int) Math.round(w / 2.0 + v.x * k), y = (int) Math.round(h / 2.0 - v.y * k);
        return Math.abs(x - w / 2) > w || Math.abs(y - h / 2) > h ? null : new int[]{x, y};
    }

    private static Component t(String key, Object... a) { return Component.translatable("hud.monolith_f35b." + key, a); }
    private static void text(GuiGraphics g, int x, int y, Component c, int col) { if (!Optics.line(g, x, y, c, col)) g.drawString(Minecraft.getInstance().font, c, x + Layout.dx(g, x, y), y + Layout.dy(g, x, y), col, true); }
    private static int warn(GuiGraphics g, Minecraft mc, int cx, int y, String key, int col) {
        Component c = t(key); text(g, cx - mc.font.width(c) / 2, y, c, col); return y + 12;
    }
}
