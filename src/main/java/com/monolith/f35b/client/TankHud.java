package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.BradleyEntity;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.TankModel;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Where you look, where the gun looks, whether it is loaded. The rest sits quietly in the corner. */
public final class TankHud implements HudElement {
    static final int GREEN = 0xFF7CFFB4, DIM = 0xFF4A8F6C, AMBER = 0xFFFFC14C, RED = 0xFFFF5A4C, BACK = 0x80101418;

    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("tank_hud"), new TankHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        TankEntity t = TankClient.tank;
        Minecraft mc = Minecraft.getInstance();
        if (t == null || mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        boolean ready = t.loadedUp();
        BradleyEntity b = t instanceof BradleyEntity a ? a : null;
        int sh = TankClient.shell();
        int ammo = sh == ShellEntity.ATGM ? b == null || b.flying || b.towUp < 1 ? 0 : b.tow : sh == ShellEntity.HE || sh == ShellEntity.CANNON || sh == ShellEntity.HE152 ? t.he : t.ap;
        RaskolEntity k = t instanceof RaskolEntity r ? r : null;
        com.monolith.f35b.entity.PrigovorEntity j = t instanceof com.monolith.f35b.entity.PrigovorEntity r ? r : null;
        CenturionEntity z = t instanceof CenturionEntity r ? r : null;

        com.monolith.f35b.entity.DestroyerEntity td = t instanceof com.monolith.f35b.entity.DestroyerEntity q ? q : null;
        if (td != null) ammo = td.ammo(sh);

        boolean guns = TankClient.guns, drives = TankClient.drives;
        com.monolith.f35b.entity.Seats crew = t.seats();
        int c = (ready || b != null) && ammo > 0 ? GREEN : AMBER;
        if (com.monolith.f35b.client.cabin.Under.inside) Optics.state(1, -1, t.damage);         // nothing over the glass and the instruments: they are there to be looked at
        else if (guns) {
            // centre: where the gunner wants it
            cross(g, cx, cy, c, false);
            mark(g, mc, pt, TankClient.boreHit, 11, 8, c);                    // ring: where the bore points right now
            double loaded = ready || b != null ? 1 : 1 - (z != null && z.loaded == 0 ? z.loadT / CenturionEntity.LOAD : t.reload / (t.spec().reload * t.quick()));
            Optics.state(j != null && TankClient.charge(j) > 0 ? TankClient.charge(j) : loaded, -1, t.damage);
            if (!ready && b == null && !Optics.on()) {                                                     // autoloader
                int len = (int) (44 * Mth.clamp(1 - (z != null && z.loaded == 0 ? z.loadT / CenturionEntity.LOAD : t.reload / (t.spec().reload * t.quick())), 0, 1));
                g.fill(cx - 22, cy + 16, cx + 22, cy + 18, BACK); g.fill(cx - 22, cy + 16, cx - 22 + len, cy + 18, AMBER);
            }
            if (j != null && TankClient.charge(j) > 0 && !Optics.on()) {                                     // the rails filling up
                int len = (int) (22 * TankClient.charge(j));
                g.fill(cx - 22, cy + 16, cx + 22, cy + 18, BACK); g.fill(cx - len, cy + 16, cx + len, cy + 18, 0xFFB088FF);
            }
        } else if (TankClient.cupola) {                                                  // the commander behind his own gun
            g.fill(cx - 4, cy, cx - 1, cy + 1, GREEN); g.fill(cx + 2, cy, cx + 5, cy + 1, GREEN); g.fill(cx, cy - 4, cx + 1, cy - 1, GREEN); g.fill(cx, cy + 2, cx + 1, cy + 5, GREEN);
            mark(g, mc, pt, TankClient.roofHit, 11, 5, GREEN);
        } else {
            Optics.state(1, -1, t.damage);
            if (!Optics.on()) g.fill(cx, cy, cx + 1, cy + 1, GREEN);
        }
        if (TankClient.range > 0 && (guns || crew.at(com.monolith.f35b.entity.Seats.COMMANDER) == mc.player)) far(g, cx, cy, TankClient.range); else Optics.range(-1);
        // what the commander points at, for everybody in the vehicle
        if (!com.monolith.f35b.client.cabin.Under.inside && crew.remote(com.monolith.f35b.entity.Seats.COMMANDER) != null && crew.held(com.monolith.f35b.entity.Seats.CUPOLA, com.monolith.f35b.entity.Seats.SECOND)) {
            pointer(g, mc, pt, crew.spot(com.monolith.f35b.entity.Seats.CUPOLA));
            if (TankClient.marking) text(g, cx - mc.font.width(t("marking")) / 2, cy + 26, t("marking"), AMBER);
        }

        com.monolith.f35b.entity.FleetTank f = t instanceof com.monolith.f35b.entity.FleetTank q ? q : null;
        java.util.List<Component> more = new java.util.ArrayList<>(); java.util.List<Integer> tint = new java.util.ArrayList<>();
        if (f != null) {
            var n = f.kind();
            if (n.arty) { more.add(ArtyClient.busy(f) ? t("arty_work", ArtyClient.left()) : t("arty_map", KeyBinds.VTOL.getTranslatedKeyMessage())); tint.add(ArtyClient.busy(f) ? AMBER : GREEN); }
            if (n.missiles > 0) { more.add(t("barrel_atgm", f.rockets)); tint.add(sh == ShellEntity.ATGM ? GREEN : DIM); }
            if (n.smoke > 0) { more.add(t("smoke", f.smokes, (n.arty ? KeyBinds.BRAKE : KeyBinds.VTOL).getTranslatedKeyMessage())); tint.add(f.smokes > 0 ? GREEN : RED); }
            if (n.dazzler) { more.add(t(f.shield > 0 ? "dazzler" : "dazzler_wait")); tint.add(f.shield > 0 ? GREEN : AMBER); }
            else if (n.aps > 0) { more.add(t("aps", f.shield, n.aps)); tint.add(f.shield > 0 ? GREEN : RED); }
            if (n.hydro > 0) { more.add(t(f.in.crouch ? "kneel_on" : "kneel", KeyBinds.BRAKE.getTranslatedKeyMessage())); tint.add(f.in.crouch ? GREEN : DIM); }
        }
        Optics.take();
        int y = h - (f != null ? 74 + 12 * more.size() : td != null && td.sprut() ? 86 : b == null && k == null && z == null && j == null ? 74 : z != null ? 110 : 98), x = 8;
        back(g, x - 4, y - 4, x + 128, h - 24);
        text(g, x, y, t("speed", Math.round(Math.abs(t.st.forwardSpeed()) * 3.6)), GREEN);
        String gear = t.st.forwardSpeed() < -0.3 ? "R" : Math.abs(t.st.forwardSpeed()) < 0.2 ? "N" : String.valueOf(t.st.gear + 1);
        text(g, x + 72, y, t("tank_gear", gear), GREEN);
        if (j != null) {
            text(g, x, y + 12, t("rail", j.ap), j.ap > 0 ? GREEN : RED);
            text(g, x, y + 24, j.volleyCd > 0 ? t("volley_wait", (int) Math.ceil(j.volleyCd)) : t("volley", KeyBinds.VTOL.getTranslatedKeyMessage()), j.volleyCd > 0 ? DIM : GREEN);
            text(g, x, y + 48, t(j.hidden() ? "cloak_on" : "cloak", (int) Math.round(j.cell * 100), KeyBinds.BRAKE.getTranslatedKeyMessage()), j.hidden() ? 0xFFB088FF : j.cell > 0.3 ? GREEN : AMBER);
        } else if (f != null) {
            text(g, x, y + 12, f.kind().arty ? shells(f, "ap", t.ap, "arty_guided") : t("ap", t.ap), sh == ShellEntity.AP ? GREEN : DIM);
            text(g, x, y + 24, f.kind().arty ? shells(f, "he", t.he, "arty_he") : t(f.kind().hesh ? "squash" : "he", t.he), sh == ShellEntity.HE || sh == ShellEntity.HESH || sh == ShellEntity.HE152 ? GREEN : DIM);
            for (int i = 0; i < more.size(); i++) text(g, x, y + 48 + 12 * i, more.get(i), tint.get(i));
        } else if (td != null) {
            text(g, x, y + 12, t(td.fv() ? "hesh" : td.jagd() ? "ap128" : "ap", t.ap), sh == td.kinds()[0] ? GREEN : DIM);
            if (!td.fv()) text(g, x, y + 24, t("he", t.he), sh == ShellEntity.HE ? GREEN : DIM);
            if (td.sprut()) text(g, x, y + 48, t("reflex", td.rockets), sh == ShellEntity.ATGM ? GREEN : DIM);
        } else {
            text(g, x, y + 12, t(k != null || z != null ? "ap152" : b == null ? "ap" : b instanceof com.monolith.f35b.entity.IfvEntity ? "dart30" : "dart", t.ap), sh == ShellEntity.AP || sh == ShellEntity.AP152 || sh == ShellEntity.DART ? GREEN : DIM);
            text(g, x, y + 24, t(k != null || z != null ? "he152" : b == null ? "he" : b instanceof com.monolith.f35b.entity.IfvEntity ? "hei30" : "hei", t.he), sh == ShellEntity.HE || sh == ShellEntity.HE152 || sh == ShellEntity.CANNON ? GREEN : DIM);
        }
        if (b != null) {
            text(g, x, y + 48, t(b instanceof com.monolith.f35b.entity.IfvEntity ? "atgm" : "tow", b.tow, b.spare), sh == ShellEntity.ATGM ? GREEN : DIM);
            text(g, x, y + 60, t("squad", b.troops, b.out, KeyBinds.GEAR.getTranslatedKeyMessage()), b.out > 0 ? AMBER : DIM);
        }
        if (z != null) {
            text(g, x, y + 48, z.loaded == 2 ? t("barrels", 2) : t("barrels_wait", z.loaded, (int) Math.ceil(z.untilLoaded())), z.loaded == 2 ? GREEN : z.loaded == 1 ? AMBER : RED);
            text(g, x, y + 60, z.hot ? t("cutter_hot") : t("cutter", (int) Math.round(z.cell * 100), KeyBinds.VTOL.getTranslatedKeyMessage()), z.hot ? RED : z.cell > 0.3 ? GREEN : AMBER);
            text(g, x, y + 72, t(z.fort > 0.98 ? "fort_on" : z.fort > 0.02 ? "fort_moves" : "fort_off", KeyBinds.BRAKE.getTranslatedKeyMessage()), z.fort > 0.98 ? GREEN : z.fort > 0.02 ? AMBER : DIM);
        }
        if (k != null) {
            text(g, x, y + 48, k.waveCd > 0 ? t("repulsor_wait", k.charges, RaskolEntity.MAX_CHARGES, (int) Math.ceil(k.waveCd)) : t("repulsor", k.charges, RaskolEntity.MAX_CHARGES, KeyBinds.VTOL.getTranslatedKeyMessage()), k.charges > 1 ? GREEN : k.charges > 0 ? AMBER : RED);
            text(g, x, y + 60, k.empCd > 0 ? t("emp_wait", (int) Math.ceil(k.empCd)) : t("emp_ready", KeyBinds.BRAKE.getTranslatedKeyMessage()), k.empCd > 0 ? DIM : GREEN);
        }
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        text(g, x, y + 36, t("hull", hp), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        // which way the hull points under the turret
        int mx = x + 106, my = y + 28;
        double rel = Math.toRadians(-mc.player.getViewYRot(pt) + t.st.q.mcYaw());
        for (int i = -11; i <= 11; i++) for (int s = -1; s <= 1; s += 2)
            dot(g, mx + Math.sin(rel) * i + Math.cos(rel) * 5 * s, my - Math.cos(rel) * i + Math.sin(rel) * 5 * s, DIM);
        double tr = rel - t.st.turret;
        Optics.hull(rel, tr);
        for (int i = 0; i < 15; i++) dot(g, mx + Math.sin(tr) * i, my - Math.cos(tr) * i, GREEN);

        Component msg = drives && !TankClient.engineOn() ? t("tank_start") : drives && t.st.engine < 1 ? t("starting") : !guns ? null : b != null && sh == ShellEntity.ATGM ? tow(b) : td != null && td.flying ? t("tow_guide") : ammo <= 0 ? t("no_ammo") : t.spec().yaw < 1 && Math.abs(t.st.turret) > t.spec().yaw * 0.98 ? t("gun_limit") : null;
        if (msg != null) text(g, cx - mc.font.width(msg) / 2, h - 62, msg, AMBER);
    }

    private static Component tow(BradleyEntity b) {
        if (b.flying) return t("tow_guide");
        if (b.tow <= 0) return b.spare <= 0 ? t("no_ammo") : t("reloading", (int) Math.ceil(BradleyEntity.TOW_RELOAD - b.towTimer));
        if (b.st.vel.len() >= b.steady() * 0.8) return t("stop_first");
        return b.towUp < 1 ? t("tow_raise") : null;
    }

    /** The middle of the screen when there is no sight with a reticle of its own. */
    static void cross(GuiGraphics g, int cx, int cy, int c, boolean top) {
        if (Optics.on()) return;
        g.fill(cx - 5, cy, cx - 1, cy + 1, c); g.fill(cx + 2, cy, cx + 6, cy + 1, c); g.fill(cx, cy + 2, cx + 1, cy + 6, c);
        if (top) g.fill(cx, cy - 5, cx + 1, cy - 1, c);
    }
    /** What the range finder says: beside the crosshair, or on the display of the sight. */
    static void far(GuiGraphics g, int cx, int cy, double m) { Optics.range((int) m); if (!Optics.on()) text(g, cx + 14, cy + 6, t("range", (int) m), DIM); }
    /** The dark ground under the figures in the corner. */
    static void back(GuiGraphics g, int x0, int y0, int x1, int y1) { bar(g, x0, y0, x1, y1, BACK); }
    static void bar(GuiGraphics g, int x0, int y0, int x1, int y1, int c) { if (Optics.taking) return; int dx = Layout.dx(g, x0, y0), dy = Layout.dy(g, x0, y0); g.fill(x0 + dx, y0 + dy, x1 + dx, y1 + dy, c); }

    /** A ring on a point in the world, seen from the seat or from the camera {@code dist} blocks behind it. */
    static void mark(GuiGraphics g, Minecraft mc, float pt, Vec3 at, double dist, int r, int c) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        Vec3 look = mc.player.getViewVector(pt), eye = mc.player.getEyePosition(pt);
        if (!mc.options.getCameraType().isFirstPerson()) eye = eye.subtract(look.scale(dist));
        Vec3 d = at.subtract(eye);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), up = right.cross(look);
        double f = d.dot(look);
        if (f > 1) {
            double fov = Math.toRadians(mc.options.fov().get() * Sight.at(pt));
            double k = h / 2.0 / Math.tan(fov / 2) / f;
            int x = (int) Math.round(cx + d.dot(right) * k), y = (int) Math.round(cy - d.dot(up) * k);
            if (Math.abs(x - cx) < w && Math.abs(y - cy) < h) ring(g, x, y, r, c);
        }
    }

    /** A diamond on what the commander has picked out; at the edge of the screen when it is off to the side. */
    static void pointer(GuiGraphics g, Minecraft mc, float pt, Vec3 at) {
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        Vec3 look = mc.player.getViewVector(pt), eye = mc.player.getEyePosition(pt);
        if (!mc.options.getCameraType().isFirstPerson()) eye = eye.subtract(look.scale(11));
        Vec3 d = at.subtract(eye);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt));
        Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw)), up = right.cross(look);
        double f = d.dot(look), fov = Math.toRadians(mc.options.fov().get() * Sight.at(pt));
        double k = h / 2.0 / Math.tan(fov / 2) / Math.max(1, Math.abs(f));
        double px = d.dot(right) * k, py = -d.dot(up) * k;
        if (f < 1) { double n = Math.max(1e-3, Math.hypot(px, py)); px = px / n * w; py = py / n * w; }      // behind: push it out to the rim
        int x = (int) Math.round(Mth.clamp(cx + px, 14, w - 14)), y = (int) Math.round(Mth.clamp(cy + py, 14, h - 14));
        if (x > w - 150 && y < 66 && !Optics.on()) y = 66;                                                // not over the list of the crew
        for (int i = 0; i <= 6; i++) { dot(g, x - 6 + i, y - i, AMBER); dot(g, x + i, y - 6 + i, AMBER); dot(g, x + 6 - i, y + i, AMBER); dot(g, x - i, y + 6 - i, AMBER); }
        int m = (int) Math.round(d.length());
        Component far = Component.literal(m + " m");
        text(g, x + 9 + mc.font.width(far) > w - 2 ? x - 9 - mc.font.width(far) : x + 9, Mth.clamp(y - 4, 2, h - 10), far, AMBER);
    }

    static void dot(GuiGraphics g, double x, double y, int c) { if (Optics.taking) return; int i = (int) Math.round(x), j = (int) Math.round(y); g.fill(i, j, i + 1, j + 1, c); }
    static void ring(GuiGraphics g, int x, int y, int r, int c) {
        if (Optics.on()) { if (!Optics.taking) Optics.ring(g, x, y, r, c); return; }
        for (int i = 0; i < 40; i++) dot(g, x + Math.cos(i * Math.PI / 20) * r, y + Math.sin(i * Math.PI / 20) * r, c);
    }
    /** What this gun really fires, by the name that stands on the crate. */
    private static Component shells(com.monolith.f35b.entity.FleetTank f, String slot, int n, String or) { var r = com.monolith.f35b.ammo.Rounds.of(f.kind().id, slot); return r == null ? t(or, n) : Component.empty().append(r.name()).append(": " + n); }
    static Component t(String key, Object... a) { return Component.translatable("hud.monolith_f35b." + key, a); }
    static void text(GuiGraphics g, int x, int y, Component c, int col) { if (!Optics.line(g, x, y, c, col)) g.drawString(Minecraft.getInstance().font, c, x + Layout.dx(g, x, y), y + Layout.dy(g, x, y), col, true); }
}
