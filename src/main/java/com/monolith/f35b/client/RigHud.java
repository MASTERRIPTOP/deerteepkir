package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.physics.Rig;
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

/** One panel for the three launchers; the Pantsir also gets a radar scope. */
public final class RigHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("rig_hud"), new RigHud()); }

    /** The radar scope stands in the corner of the screen, or in the corner of the operator's tube. */
    private static int scopeX(int w, int h) { return Optics.on() ? w / 2 + (int) (h * 0.567) - 48 : w - 46; }
    private static int scopeY(int h) { return Optics.on() ? (int) (h * 0.903) - 48 : h - 50; }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        RigEntity t = RigClient.rig;
        if (!RigClient.FLYING.isEmpty()) {                               // counts down even after getting out
            int y = 8;
            text(g, 8, y, t("oreshnik_flight"), AMBER);
            for (int[] f : RigClient.FLYING) text(g, 8, y += 11, f[2] > 0 ? t("impact", f[0], f[1], String.format("%.1f", f[2] / 20.0)) : t("hit", f[0], f[1]), f[2] > 0 ? GREEN : RED);
        }
        if (t == null || com.monolith.f35b.client.cabin.Under.inside) return;       // in there the instruments say it
        float pt = delta.getGameTimeDeltaPartialTick(false);
        if (RigClient.noise > 0.05f) DroneHud.snow(g, w, h, RigClient.noise * 0.8f, 0x80);
        if (t.spec.jam) { jammer(g, mc, t, w, h, pt); return; }
        boolean topol = t.spec.kin == Rig.TOPOL, pantsir = t.spec.radar, far = t.spec.far, dome = t.spec.kin == Rig.DOME, oath = t.spec.kin == Rig.KLYATVA, gepard = t.spec.kin == Rig.GEPARD || oath, salvo = t.spec.salvo;
        double cam = topol ? 24 : far ? 18 : 14;
        int c = topol || salvo || t.reload <= 0 && (pantsir || far && t.st.aligned || t.st.aligned && RigClient.inReach) ? GREEN : AMBER;
        cross(g, cx, cy, c, true);
        if (RigClient.range > 0) TankHud.far(g, cx, cy, RigClient.range); else Optics.range(-1);
        for (int[] a : RigClient.TARGETS) {
            int y = mc.level.hasChunk(a[0] >> 4, a[1] >> 4) ? mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, a[0], a[1]) : (int) t.getY();
            mark(g, mc, pt, new Vec3(a[0] + 0.5, y, a[1] + 0.5), cam, 7, RED);
        }
        if (pantsir) {
            if (t.spec.muzzles != null) mark(g, mc, pt, RigClient.boreHit, cam, 8, c);
            Entity p = RigClient.prey;
            if (p != null) {
                boolean on = RigClient.lock >= RigClient.LOCKED;
                Vec3 at = p.getPosition(pt).add(RigClient.middle(p).subtract(p.position()));
                mark(g, mc, pt, at, cam, on ? 10 : 10 + (RigClient.LOCKED - RigClient.lock), on ? RED : AMBER);
                if (on) mark(g, mc, pt, at, cam, 12, RED);
            }
            scope(g, mc, t, scopeX(w, h), scopeY(h), pt);
        }

        if (far) {
            for (RigClient.Echo e : RigClient.ECHOES) mark(g, mc, pt, e.at().add(0, 1, 0), cam, 4, RigClient.echo != null && e.id() == RigClient.echo.id() ? RED : GREEN);
            if (RigClient.echo != null) mark(g, mc, pt, RigClient.echo.at().add(0, 1, 0), cam, 9 + RigClient.LOCKED - RigClient.lock, RigClient.lock >= RigClient.LOCKED ? RED : AMBER);
            far(g, mc, t, scopeX(w, h), scopeY(h), pt);
        }

        Optics.state(1, RigClient.lock > 0 ? Math.min(1.0, RigClient.lock / (double) RigClient.LOCKED) : -1, t.damage); Optics.take();
        int x = 8, y = h - 74;
        back(g, x - 4, y - 4, x + 134, y + 50);
        text(g, x, y, t("speed", Math.round(Math.abs(t.st.forwardSpeed()) * 3.6)), GREEN);
        if (t.spec.dirt > 0) text(g, x, y - 16, t(t.st.rough ? "road_dirt" : "road_hard"), t.st.rough ? AMBER : DIM);
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        text(g, x + 80, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x, y + 12, gepard ? t(t.spec.rounds_ != null ? t.spec.rounds_ : oath ? "belt57" : "belt35", t.rounds()) : t(t.spec.shots != null ? t.spec.shots : topol ? "oreshnik" : t.spec.heavy ? "iskander" : salvo ? "rockets300" : t.spec.kin == Rig.PATRIOT ? "pac3" : far ? "sam400" : dome ? "tamir" : pantsir ? "sam" : "thermo", t.ammo), gepard ? t.rounds() > 0 ? GREEN : AMBER : t.ammo > 0 ? GREEN : AMBER);
        if (t.stock + t.cans > 0) text(g, x + 104, y + 12, Component.literal("+" + (gepard ? t.cans : t.stock)), DIM);
        if (topol) {
            text(g, x, y + 24, t("erector", (int) Math.round(Math.toDegrees(t.st.el))), t.st.aligned ? GREEN : DIM);
            text(g, x, y + 36, t("map_key", KeyBinds.VTOL.getTranslatedKeyMessage()), DIM);
        } else {
            text(g, x, y + 24, t.spec.guards ? t(t.duty() ? "duty_on" : "duty_off", (far ? KeyBinds.MOUSE_AIM : KeyBinds.VTOL).getTranslatedKeyMessage()) : far ? t("contacts", RigClient.ECHOES.size()) : gepard ? t("contacts", RigClient.CONTACTS.size()) : pantsir ? t.spec.muzzles == null ? t("contacts", RigClient.CONTACTS.size()) : t("belt", t.belt) : t("elevation", (int) Math.round(Math.toDegrees(t.st.el))), GREEN);
            text(g, x, y + 36, dome ? t("caught", t.caught()) : t("reload_key", KeyBinds.AFTERBURNER.getTranslatedKeyMessage()), DIM);
        }

        Component m; c = AMBER;
        if (t.reload > 0) m = t(topol && t.st.lid >= 1 ? "launching" : topol && t.st.el > 0.01 ? "lowering" : t.st.vel.len() > 0.5 ? "reload_stop" : "reloading", (int) Math.ceil(t.reload));
        else if (none(t) != null) m = Component.translatable("hud.monolith_f35b.round_none", none(t)); 
        else if (topol) {
            if (RigClient.ready()) { m = t("launch_ready", KeyBinds.BRAKE.getTranslatedKeyMessage()); c = RED; }
            else if (RigClient.TARGETS.isEmpty()) m = t("mark_topol", KeyBinds.VTOL.getTranslatedKeyMessage());
            else m = t(t.st.vel.len() > 0.6 ? "stop_first" : t.st.jack < 1 ? "jacks" : t.st.aligned ? "launching" : "erecting");
        } else if (salvo) {
            m = !t.st.aligned ? t(RigClient.deploy ? t.st.jack < 1 ? "jacks" : "erecting" : "deploy", KeyBinds.VTOL.getTranslatedKeyMessage()) : t("salvo_ready"); c = t.st.aligned ? GREEN : AMBER;
        } else if (far) {
            boolean on = RigClient.echo != null && RigClient.lock >= RigClient.LOCKED;
            m = !t.st.aligned ? t(RigClient.deploy ? t.st.jack < 1 ? "jacks" : "erecting" : "deploy", KeyBinds.VTOL.getTranslatedKeyMessage()) : on ? t("lock_far", (int) Math.sqrt(RigClient.echo.at().distanceToSqr(t.position())), KeyBinds.BRAKE.getTranslatedKeyMessage()) : t("no_lock");
            c = on && t.st.aligned ? RED : t.st.aligned ? DIM : AMBER;
        } else if (gepard) {
            boolean on = RigClient.prey != null && RigClient.lock >= RigClient.LOCKED;
            m = t(on ? "lock_gun" : "no_lock"); c = on ? RED : DIM;
        } else if (dome && t.duty() && (RigClient.prey == null || RigClient.lock < RigClient.LOCKED)) {
            m = t("guarding"); c = GREEN;
        } else if (dome) {
            boolean on = RigClient.prey != null && RigClient.lock >= RigClient.LOCKED;
            m = on ? t("lock_missile", KeyBinds.BRAKE.getTranslatedKeyMessage()) : t("no_lock"); c = on ? RED : DIM;
        } else if (pantsir) {
            boolean on = RigClient.prey != null && RigClient.lock >= RigClient.LOCKED;
            m = on ? t("locked", KeyBinds.BRAKE.getTranslatedKeyMessage()) : t("no_lock"); c = on ? RED : DIM;
        } else {
            boolean ok = t.st.aligned && RigClient.inReach;
            m = t(!RigClient.inReach ? "out_of_reach" : ok ? "tos_ready" : "laying"); c = ok ? GREEN : AMBER;
        }
        text(g, cx - mc.font.width(m) / 2, h - 92, m, c);
    }

    /** What it has run out of, tubes and reserve, or null. */
    private static Component none(RigEntity t) {
        boolean guns = t.spec.muzzles != null && t.rounds() <= 0 && t.cans <= 0, tubes = t.spec.rounds > 0 && t.ammo <= 0 && t.stock <= 0; if (!tubes && !guns || !tubes && t.spec.rounds > 0) return null;
        var r = com.monolith.f35b.ammo.Rounds.of(net.minecraft.world.entity.EntityType.getKey(t.getType()).getPath(), tubes ? "shot" : "belt"); return r == null ? null : r.name();
    }

    /** Krasukha and Fuchs: the scope shows the beam and every drone the station hears. */
    private static void jammer(GuiGraphics g, Minecraft mc, RigEntity t, int w, int h, float pt) {
        int cx = w / 2, cy = h / 2, r = 38, ox = scopeX(w, h), oy = scopeY(h);
        boolean wide = t.spec.cone < -1, on = t.radiates(), held = RigClient.echo != null && RigClient.lock >= RigClient.LOCKED;
        double cam = 14, half = wide ? Math.PI : Math.acos(t.spec.cone);
        int c = on ? RED : t.emitting() ? AMBER : GREEN;
        cross(g, cx, cy, c, true);
        var d = Rig.dir(t.spec, t.st);
        Vec3 horn = t.horn(), beam = new Vec3(d.x, d.y, d.z);
        if (!wide) mark(g, mc, pt, horn.add(beam.scale(150)), cam, 14, on ? RED : DIM);
        int hit = 0;
        for (int j = -r; j <= r; j++) { int q = (int) Math.sqrt(r * r - j * j); g.fill(ox - q, oy + j, ox + q + 1, oy + j + 1, 0xA0081410); }
        ring(g, ox, oy, r, GREEN); ring(g, ox, oy, r * 2 / 3, DIM);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt)), az = Math.atan2(-beam.x, beam.z) - yaw;
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < r * 2 / 3 && !wide; i++) dot(g, ox + Math.sin(az + s * half) * i, oy - Math.cos(az + s * half) * i, c);
        for (RigClient.Echo e : RigClient.ECHOES) {
            Vec3 to = e.at().subtract(horn);
            double far = to.length();
            boolean in = far < t.spec.reach && (wide || to.dot(beam) > t.spec.cone * far);
            if (in) hit++;
            boolean mine = RigClient.echo != null && e.id() == RigClient.echo.id();
            mark(g, mc, pt, e.at(), cam, mine ? 9 + RigClient.LOCKED - RigClient.lock : 5, in && on ? RED : mine ? AMBER : GREEN);
            double dx = e.x() - t.getX(), dz = e.z() - t.getZ(), k = Math.min(r - 2, Math.hypot(dx, dz) * r / (t.spec.reach * 1.5)), a = Math.atan2(-dx, dz) - yaw;
            int i = (int) Math.round(ox + Math.sin(a) * k), j = (int) Math.round(oy - Math.cos(a) * k);
            g.fill(i - 1, j - 1, i + 2, j + 2, in && on ? RED : GREEN);
        }
        if (held) text(g, ox - r, oy - r - 10, t("contact", (int) Math.sqrt(RigClient.echo.at().distanceToSqr(t.position())), (int) (RigClient.echo.y() - t.getY())), AMBER);
        Optics.state(1, held ? 1 : -1, t.damage); Optics.take();
        int x = 8, y = h - 74, hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        back(g, x - 4, y - 4, x + 148, y + 50);
        text(g, x, y, t("speed", Math.round(Math.abs(t.st.forwardSpeed()) * 3.6)), GREEN);
        text(g, x + 94, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x, y + 12, t(t.emitting() ? "jam_on" : "jam_off", KeyBinds.VTOL.getTranslatedKeyMessage()), t.emitting() ? RED : GREEN);
        text(g, x, y + 24, t(t.picky() ? "jam_foreign" : "jam_all", KeyBinds.AFTERBURNER.getTranslatedKeyMessage()), GREEN);
        text(g, x, y + 36, t("jam_count", t.caught()), DIM);
        Component m = !t.emitting() ? t("jam_start", KeyBinds.VTOL.getTranslatedKeyMessage()) : !on ? t("jam_stop") : hit > 0 ? t("jam_hit", hit) : t(wide ? "jam_clear" : "jam_aim");
        text(g, cx - mc.font.width(m) / 2, h - 92, m, !t.emitting() ? DIM : !on ? AMBER : hit > 0 ? RED : GREEN);
    }

    /** The same for six hundred blocks around, fed by the server. */
    private static void far(GuiGraphics g, Minecraft mc, RigEntity t, int x, int y, float pt) {
        int r = 38;
        for (int j = -r; j <= r; j++) { int q = (int) Math.sqrt(r * r - j * j); g.fill(x - q, y + j, x + q + 1, y + j + 1, 0xA0081410); }
        ring(g, x, y, r, GREEN); ring(g, x, y, r / 2, DIM);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt)), sweep = (mc.level.getGameTime() + pt) * 0.10;
        for (int i = 0; i < r; i++) dot(g, x + Math.sin(sweep) * i, y - Math.cos(sweep) * i, DIM);
        for (RigClient.Echo e : RigClient.ECHOES) {
            double dx = e.x() - t.getX(), dz = e.z() - t.getZ(), k = Math.min(r - 2, Math.hypot(dx, dz) * r / RigEntity.FAR_RANGE), a = Math.atan2(-dx, dz) - yaw;
            int i = (int) Math.round(x + Math.sin(a) * k), j = (int) Math.round(y - Math.cos(a) * k);
            g.fill(i - 1, j - 1, i + 2, j + 2, RigClient.echo != null && e.id() == RigClient.echo.id() ? RED : GREEN);
        }
        if (RigClient.echo != null) right(g, y - r - 10, t("contact", (int) Math.sqrt(RigClient.echo.at().distanceToSqr(t.position())), (int) (RigClient.echo.y() - t.getY())), AMBER);
    }

    /** Text that ends at the right edge of the screen, whatever its length. */
    private static void right(GuiGraphics g, int y, Component c, int col) { text(g, g.guiWidth() - 6 - Minecraft.getInstance().font.width(c), y, c, col); }

    /** Up is where the player looks; a sweep, and a dot for everything in the air. */
    private static void scope(GuiGraphics g, Minecraft mc, RigEntity t, int x, int y, float pt) {
        int r = 38;
        for (int j = -r; j <= r; j++) { int q = (int) Math.sqrt(r * r - j * j); g.fill(x - q, y + j, x + q + 1, y + j + 1, 0xA0081410); }
        ring(g, x, y, r, GREEN); ring(g, x, y, r / 2, DIM);
        double yaw = Math.toRadians(mc.player.getViewYRot(pt)), sweep = (mc.level.getGameTime() + pt) * 0.16;
        for (int i = 0; i < r; i++) dot(g, x + Math.sin(sweep) * i, y - Math.cos(sweep) * i, DIM);
        for (Entity e : RigClient.CONTACTS) {
            double dx = e.getX() - t.getX(), dz = e.getZ() - t.getZ(), k = Math.min(r - 2, Math.hypot(dx, dz) * r / 300), a = Math.atan2(-dx, dz) - yaw;
            int i = (int) Math.round(x + Math.sin(a) * k), j = (int) Math.round(y - Math.cos(a) * k), col = e == RigClient.prey ? RED : GREEN;
            g.fill(i - 1, j - 1, i + 2, j + 2, col);
        }
        if (RigClient.prey != null) right(g, y - r - 10, t("contact", (int) RigClient.prey.distanceTo(t), (int) (RigClient.prey.getY() - t.getY())), AMBER);
    }
}
