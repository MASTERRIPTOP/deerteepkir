package com.monolith.f35b.client;

import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Deck;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

/** The way back to the carrier: what was last heard of it, and the words and the ring on the pilot's display. */
public final class DeckClient {
    private static final int GREEN = 0xFF6CFFB0, DIM = 0xFF3FB07A, AMBER = 0xFFFFC14C;
    /** Radians below the horizon at which the wheels come down on the deck. */
    private static final double GLIDE = Math.toRadians(4);
    private static Vec3 at, speed;
    private static double yaw;
    private static long heard = -999;
    private static int caught;

    static void init() {
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.DeckCue.TYPE, (p, ctx) -> {
            if (ctx.client().level == null) return;
            at = new Vec3(p.x(), p.y(), p.z()); speed = new Vec3(p.vx() / 20, 0, p.vz() / 20); yaw = p.yaw(); heard = ctx.client().level.getGameTime();
        });
    }

    static void render(GuiGraphics g, Minecraft mc, AircraftEntity jet, float pt) {
        int cx = g.guiWidth() / 2, y = 44;
        if (jet.wire > 0) caught = 40;
        if (jet.cat >= 0) { mid(g, mc, cx, y, t("cat_go"), GREEN); return; }
        if (caught > 0) { caught--; mid(g, mc, cx, y, t(jet.netted > 0 ? "net_caught" : "wire"), GREEN); return; }
        Deck d = jet.solid().deck();
        if (d != null && jet.st.onGround) {
            // on the catapult: what it still waits for. Beside it: where it is, for nothing on the steel says so to a newcomer
            if (d.loaded(jet)) { mid(g, mc, cx, y, t(jet.st.engine < 1 ? "cat_engine" : jet.ctl.brake ? "cat_brake" : "cat_ready"), AMBER); return; }
            double[] w = d.way(jet);
            if (w == null || jet.st.vel.len() > 20) return;
            if (w[3] == 0) { mid(g, mc, cx, y, t("cat_big"), DIM); return; }
            String arrow = Math.abs(w[1]) < 0.5 ? "\u2191" : Math.abs(w[1]) > 2.6 ? "\u2193" : w[1] > 0 ? "\u2192" : "\u2190";
            mid(g, mc, cx, y, w[0] > 1.2 ? t("cat_way", (int) Math.round(w[0]), arrow) : t("cat_turn"), AMBER);
            if (w[0] > 1.2) mid(g, mc, cx, y + 12, t("cat_how"), DIM);
            return;
        }
        long age = mc.level == null ? 999 : mc.level.getGameTime() - heard;
        if (at == null || age < 0 || age > 60 || jet.st.onGround) return;
        Vec3 to = at.add(speed.scale(age + pt)), r = jet.position().subtract(to);
        double far = Math.hypot(r.x, r.z);
        if (far > 6000) return;
        boolean gear = jet.st.gear > 0.5;
        if (gear || far < 1500) { int[] p = JetHud.project(mc, to, pt); if (p != null) { TankHud.ring(g, p[0], p[1], 9, gear ? GREEN : DIM); TankHud.ring(g, p[0], p[1], 3, gear ? GREEN : DIM); } }
        mid(g, mc, cx, y, t("deck_far", String.format(java.util.Locale.ROOT, "%.1f", far / 1000)), gear ? GREEN : DIM);
        double ax = -Math.sin(yaw), az = -Math.cos(yaw), along = -(r.x * ax + r.z * az), side = r.x * -az + r.z * ax, high = r.y - jet.airframe().gearLeft.z - jet.airframe().wheelR;
        var f = jet.st.q.forward();
        if (along < 40 || along > 5000 || f.x * ax + f.z * az < 0.6) return;
        if (!gear) { if (along < 2500 && jet.st.vel.len() < 170) mid(g, mc, cx, y + 12, t("deck_gear"), AMBER); return; }
        double dh = high - along * Math.tan(GLIDE), room = Math.max(3, along * 0.012);
        Component h = Math.abs(dh) < room ? t("deck_ok") : t(dh < 0 ? "deck_low" : "deck_high", (int) Math.round(Math.abs(dh))), l = Math.abs(side) < room ? t("deck_ok") : t(side < 0 ? "deck_left" : "deck_right", (int) Math.round(Math.abs(side)));
        mid(g, mc, cx, y + 12, t("deck_line", h, l), Math.abs(dh) < room && Math.abs(side) < room ? GREEN : AMBER);
    }

    private static Component t(String k, Object... a) { return Component.translatable("hud.monolith_f35b." + k, a); }
    private static void mid(GuiGraphics g, Minecraft mc, int cx, int y, Component c, int col) { int w = mc.font.width(c); g.fill(cx - w / 2 - 4, y - 2, cx + w / 2 + 4, y + 10, 0x90101418); g.drawString(mc.font, c, cx - w / 2, y, col, false); }
    private DeckClient() { }
}
