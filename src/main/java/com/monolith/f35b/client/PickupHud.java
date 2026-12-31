package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.TankHud.*;
import static com.monolith.f35b.entity.PickupEntity.*;

/** A dashboard for the driver, a ring and a round counter for the gunner. */
public final class PickupHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("pickup_hud"), new PickupHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        PickupEntity t = PickupClient.ride;
        if (t == null || PickupClient.seat < 0 || mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        float[] v = t.vis;
        boolean tool = PickupClient.operator() && t.spec.weapon != Pickup.HMG && t.spec.weapon != Pickup.ROCKETS, gun = PickupClient.operator() && !tool, rockets = t.spec.weapon == Pickup.ROCKETS, armed = t.spec.weapon != Pickup.NONE && t.spec.weapon != Pickup.WATER, tank = t.spec.role >= Pickup.DIG && t.spec.role != Pickup.LIFT && t.spec.role != Pickup.BRIDGE && t.spec.role != Pickup.HOME && t.spec.role < Pickup.TAXI;
        if (tool) { double d = PickupClient.range, reach = t.spec.arm == null ? 60 : t.spec.arm[1] + t.spec.arm[3] + (t.spec.role == Pickup.DIG ? t.spec.arm[2] : 0); cross(g, cx, cy, d > 0 && d < reach + 1.5 ? v[BUSY] > 0.5f ? AMBER : GREEN : RED, false); }
        if (gun && !com.monolith.f35b.client.cabin.Under.inside) {
            int c = v[AMMO] > 0 && v[RELOAD] <= 0 ? GREEN : AMBER;
            cross(g, cx, cy, c, false);
            V3 b = Pickup.bore(t.st, v[AZ], v[EL]), o = Pickup.onGun(t.spec, t.st, v[AZ], v[EL], 0, t.spec.muzzleY, t.spec.hingeZ);
            double d = PickupClient.range > 0 ? PickupClient.range : 300, k = d / com.monolith.f35b.entity.ShellEntity.SPEED[rockets ? 4 : 20], fall = 0.5 * 9.81 * k * k * (rockets ? 0.35 : 1);
            mark(g, mc, pt, new Vec3(o.x + b.x * d, o.y + b.y * d - fall, o.z + b.z * d), 4, 8, c);              // where the rounds go right now
            if (PickupClient.range > 0) far(g, cx, cy, PickupClient.range); else Optics.range(-1);
            Optics.state(v[RELOAD] > 0 ? 1 - v[RELOAD] / t.spec.reload : 1, -1, v[DAMAGE]);
            if (v[RELOAD] > 0 && !Optics.on()) { int n = (int) (44 * (1 - v[RELOAD] / t.spec.reload)); g.fill(cx - 22, cy + 16, cx + 22, cy + 18, BACK); g.fill(cx - 22, cy + 16, cx - 22 + n, cy + 18, AMBER); }
        }
        int x = 8, y = h - (armed || tank ? 86 : 74);
        Optics.take();
        back(g, x - 4, y - 4, x + 132, h - 24);
        int kmh = Math.round(Math.abs(v[SPEED]) * 3.6f), gear = Math.round(v[GEAR]);
        text(g, x, y, t("speed", kmh), GREEN);
        text(g, x + 72, y, t("tank_gear", gear < 0 ? "R" : kmh < 1 ? "N" : String.valueOf(gear)), GREEN);
        for (int i = 0; i < 30; i++) { boolean on = i < v[RPM] * 30; bar(g, x + i * 4, y + 12, x + i * 4 + 3, y + 17, on ? i > 25 ? RED : i > 20 ? AMBER : GREEN : 0x40FFFFFF); }
        int hp = (int) Math.max(0, Math.round(100 * (1 - v[DAMAGE])));
        text(g, x, y + 22, t("hull", hp), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x + 72, y + 22, t(v[LIGHTS] > 1.5f ? "beacons" : "lights"), v[LIGHTS] > 1.5f ? AMBER : v[LIGHTS] > 0.5f ? GREEN : DIM);
        if (tank && !armed) { int f = Math.round(v[LOAD] * 100); boolean liquid = t.spec.role == Pickup.HOSE || t.spec.role == Pickup.FUEL; text(g, x, y + 46, t(t.spec.role == Pickup.HOSE ? "water_left" : t.spec.role == Pickup.FUEL ? "fuel_load" : "body_load", f), liquid && f < 20 || !liquid && f > 90 ? AMBER : GREEN); }
        text(g, x, y + 34, t("seat", PickupClient.seat + 1, t.spec.seats.length, key(KeyBinds.VTOL)), DIM);
        if (armed) {
            Component a = v[RELOAD] > 0 ? t("reloading", (int) Math.ceil(v[RELOAD])) : t(rockets ? "nurs" : "hmg", (int) v[AMMO], (int) v[SPARE]);
            text(g, x, y + 46, a, v[AMMO] > 0 && v[RELOAD] <= 0 ? GREEN : AMBER);
        }
        long left = PickupClient.stunt == null ? 0 : PickupClient.stuntTill - net.minecraft.util.Util.getMillis();
        if (left > 0) {
            float k = left > 2400 ? 1.5f + (left - 2400) / 200f : 1.5f; int a = (int) Math.min(255, left);
            g.pose().pushMatrix(); g.pose().translate(cx, cy - 58); g.pose().scale(k, k); g.drawString(mc.font, PickupClient.stunt, -mc.font.width(PickupClient.stunt) / 2, 0, Math.max(8, a) << 24 | 0xFFC83C, true); g.pose().popMatrix();
        }
        Component m = null;
        int col = AMBER;
        if (t.spec.bike && PickupClient.driving() && PickupClient.engineOn() && PickupClient.since() < 260) {
            Component a = t("stunt_help", key(KeyBinds.DOWN)), b = t("stunt_help2", key(mc.options.keyUp), key(mc.options.keyDown), key(mc.options.keyLeft), key(mc.options.keyRight)); int wide = Math.max(mc.font.width(a), mc.font.width(b));
            back(g, cx - wide / 2 - 5, h - 78, cx + wide / 2 + 5, h - 52); text(g, cx - mc.font.width(a) / 2, h - 74, a, 0xFFE6E6DC); text(g, cx - mc.font.width(b) / 2, h - 63, b, 0xFFE6E6DC);
        } else
        if (PickupClient.driving() && !PickupClient.engineOn()) m = t("tank_start");
        else if (t.spec.role > Pickup.ANGEL && PickupClient.driving() && t.spec.role != Pickup.COPS && t.spec.role != Pickup.TAXI && (Math.abs(v[SPEED]) < 2.5f || t.spec.arm != null)) { m = t("work_" + WORK[t.spec.role], key(KeyBinds.AFTERBURNER)); col = GREEN; }
        else if (t.spec.role > 0 && t.spec.role <= Pickup.ANGEL && PickupClient.driving() && Math.abs(v[SPEED]) < 0.5f) { m = t(t.spec.role == Pickup.HEAL ? "heals" : t.spec.role == Pickup.ANGEL ? t.patient() != null ? "angel_work" : "angel" : "repairs"); col = GREEN; }
        else if (armed && v[AMMO] <= 0 && v[SPARE] <= 0 && gun) m = t("pickup_empty");
        else if (t.spec.gunner() >= 0 && PickupClient.driving() && t.operator() == null) { m = t("no_gunner", key(KeyBinds.VTOL), key(KeyBinds.BRAKE)); col = DIM; }
        if (m != null) text(g, cx - mc.font.width(m) / 2, h - 62, m, col);
    }
    private static final String[] WORK = {"", "", "", "", "dig", "doze", "scoop", "lift", "plough", "reap", "trench", "bridge", "hose", "fuel", "home", "tip", "taxi", "cops"};
    private static Component key(KeyMapping k) { return k.getTranslatedKeyMessage(); }
}
