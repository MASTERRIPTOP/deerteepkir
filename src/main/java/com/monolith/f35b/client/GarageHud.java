package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.Wheels;
import com.monolith.f35b.garage.Garage;
import com.monolith.f35b.physics.Tyres;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** What the hands can do at a machine and how far they are; the wheel under the crosshair; for whoever sits inside a plan of the wheels as soon as one of them is not well. */
public final class GarageHud {
    private static final int GREEN = 0xFF66E08A, AMBER = 0xFFF2C14E, RED = 0xFFE8605A, DIM = 0xFFB8C4C0, GREY = 0xFF5C6664;
    private static Garage.Job job;
    /** Without a tool in the hand: the machine and the wheel that needs help. */
    private static Heavy sick; private static int wheel;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            job = null; sick = null;
            Player p = mc.player;
            if (p == null || mc.level == null || p.isSpectator()) return;
            if (!p.isUsingItem()) Garage.progress = -1;
            if (p.isPassenger()) return;
            job = Garage.look(p, p.getMainHandItem());
            if (job == null) job = Garage.look(p, p.getOffhandItem());
            if (job != null || p.tickCount % 2 != 0) return;
            Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(Garage.REACH));
            Wheels.Strike s = Wheels.first(mc.level, from, to, e -> true, 1, null);
            if (s != null) { Tyres t = Wheels.of(s.f().h); if (t != null && t.changed) { sick = s.f().h; wheel = s.i(); } }
        });
        HudElementRegistry.addLast(MonolithF35B.id("garage_hud"), (g, dt) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.options.hideGui) return;
            if (mc.player.getVehicle() instanceof Heavy h) { if (F35BClient.showHud) plan(g, mc, h); return; }
            if (mc.screen != null) return;
            int x = g.guiWidth() / 2, y = g.guiHeight() / 2;
            if (job != null) {
                Tyres t = Wheels.of(job.h()); boolean at = job.what() == Garage.Do.FIT || job.what() == Garage.Do.STRIP || job.what() == Garage.Do.PATCH;
                if (at && t != null) mid(g, mc, x, y - 26, state(t, job.i()), colour(t, job.i()));
                if (Garage.progress >= 0) {
                    int w = 70; g.fill(x - w / 2 - 1, y + 13, x + w / 2 + 1, y + 20, 0xC0101617); g.fill(x - w / 2, y + 14, x + w / 2, y + 19, 0xFF2A3436); g.fill(x - w / 2, y + 14, x - w / 2 + (int) (w * Math.min(1, Garage.progress)), y + 19, GREEN);
                    mid(g, mc, x, y + 24, Component.literal(Math.round(Garage.progress * 100) + "%"), 0xFFFFFFFF);
                } else mid(g, mc, x, y + 12, job.no() != null ? t("" + job.no()) : what(mc), job.no() != null ? AMBER : 0xFFFFFFFF);
                mid(g, mc, x, y + (Garage.progress >= 0 ? 35 : 23), job.h().self().getName(), DIM);
            } else if (sick != null) { Tyres t = Wheels.of(sick); if (t != null && wheel < t.n) mid(g, mc, x, y - 26, state(t, wheel), colour(t, wheel)); }
        });
    }
    private static Component t(String k, Object... a) { return Component.translatable("hud.monolith_f35b.garage_" + k, a); }
    private static Component what(Minecraft mc) {
        Component key = mc.options.keyUse.getTranslatedKeyMessage(); String s = String.format(java.util.Locale.ROOT, "%.0f", Math.ceil(job.ticks() / 20.0));
        return switch (job.what()) { case FIT -> t("do_fit", key, s); case STRIP -> t("do_strip", key, s); case PATCH -> t("do_patch", key); case GLAZE -> t("do_glaze", key); case TRACK -> t("do_track", key, s); case CRACK -> t("do_crack", key, s); case ALARM -> t("do_alarm", key, s); case DOUSE -> t("do_douse", key, s); case DRAIN -> t("do_drain", key, s); default -> t("do_mend", key, Math.round((1 - Matter.damage(job.h())) * 100)); };
    }
    private static Component state(Tyres t, int i) {
        if (t.kind[i] == Tyres.NONE) return t("none");
        if (t.rubber[i] <= 0) return t("rim");
        return t(t.air[i] < 0.05f ? "flat" : "wheel", t("tyre_" + t.kind[i]), Math.round(t.air[i] * 100), Math.round(t.rubber[i] * 100));
    }
    private static int colour(Tyres t, int i) { return t.kind[i] == Tyres.NONE || t.rubber[i] <= 0 || t.air[i] < 0.12f ? RED : t.air[i] < 0.75f || t.leak[i] > 0 ? AMBER : GREEN; }
    private static void mid(GuiGraphics g, Minecraft mc, int x, int y, Component c, int k) { int w = mc.font.width(c); g.fill(x - w / 2 - 3, y - 2, x + w / 2 + 3, y + 9, 0x70101617); g.drawString(mc.font, c, x - w / 2, y, k); }

    /** Seen from above, the nose up. */
    private static void plan(GuiGraphics g, Minecraft mc, Heavy h) {
        if (h instanceof com.monolith.f35b.entity.TankEntity k) { tracks(g, mc, k); if (!k.spec().wheeled) return; }
        Tyres t = Wheels.of(h);
        if (t == null || !t.changed) return;
        int bad = 0; for (int i = 0; i < t.n; i++) if (!t.fine(i)) bad++;
        double z0 = 1e9, z1 = -1e9; for (var w : t.set.at) { z0 = Math.min(z0, w.z()); z1 = Math.max(z1, w.z()); }
        int high = Math.min(74, 24 + t.n / 2 * 9), W = 46, x = g.guiWidth() - W - 6, y = CrewClient.below() + 26, cx = x + W / 2;
        g.fill(x, y, x + W, y + high + 14, 0x90101617); g.fill(cx - 9, y + 5, cx + 9, y + high - 5, 0x50B8C4C0); g.fill(cx - 7, y + 3, cx + 7, y + 5, 0x50B8C4C0);
        for (int i = 0; i < t.n; i++) {
            var w = t.set.at[i]; int side = Math.abs(w.x()) < 0.2 ? 0 : w.x() < 0 ? -1 : 1, a = cx + side * 13 - 2, b = y + 6 + (int) ((high - 22) * (w.z() - z0) / Math.max(0.1, z1 - z0)), k = colour(t, i);
            boolean none = t.kind[i] == Tyres.NONE, blink = k == RED && mc.level.getGameTime() / 6 % 2 == 0;
            if (none) { g.fill(a, b, a + 5, b + 1, RED); g.fill(a, b + 9, a + 5, b + 10, RED); g.fill(a, b, a + 1, b + 10, RED); g.fill(a + 4, b, a + 5, b + 10, RED); continue; }
            g.fill(a, b, a + 5, b + 10, blink ? 0xFF8A2A26 : k); if (t.rubber[i] <= 0) g.fill(a + 1, b + 2, a + 4, b + 8, GREY);
        }
        Component c = t(bad == 0 ? "plan_ok" : "plan", bad); g.drawString(mc.font, c, cx - mc.font.width(c) / 2, y + high + 2, bad == 0 ? DIM : RED);
    }
    /** A tank from above: what is left of its two tracks. */
    private static void tracks(GuiGraphics g, Minecraft mc, com.monolith.f35b.entity.TankEntity k) {
        var p = com.monolith.f35b.entity.Tracks.of(k);
        if (p == null || p.fine()) return;
        int W = 46, high = 56, x = g.guiWidth() - W - 6, y = CrewClient.below() + 26, cx = x + W / 2; boolean off = p.off(0) || p.off(1), blink = mc.level.getGameTime() / 6 % 2 == 0;
        g.fill(x, y, x + W, y + high + 14, 0x90101617); g.fill(cx - 9, y + 9, cx + 9, y + high - 7, 0x50B8C4C0); g.fill(cx - 6, y + 20, cx + 6, y + 36, 0x70B8C4C0); g.fill(cx - 1, y + 3, cx + 1, y + 20, 0x70B8C4C0);
        for (int i = 0; i < 2; i++) {
            int a = cx + (i == 0 ? -17 : 11), c = p.off(i) ? RED : p.whole[i] < 0.5f ? AMBER : GREEN;
            for (int r = 0; r < 11; r++) { int b = y + 7 + r * 4; if (p.off(i)) { if (r < 3 || r > 8) g.fill(a, b, a + 6, b + 3, blink ? 0xFF8A2A26 : c); } else g.fill(a, b, a + 6, b + 3, c); }
        }
        Component c = off ? t("track_off") : t("track_worn", Math.round(Math.min(p.whole[0], p.whole[1]) * 100)); g.drawString(mc.font, c, Math.min(cx - mc.font.width(c) / 2, g.guiWidth() - mc.font.width(c) - 4), y + high + 2, off ? RED : AMBER);
    }
    private GarageHud() { }
}
