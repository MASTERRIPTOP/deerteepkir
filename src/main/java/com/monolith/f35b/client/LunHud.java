package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.LunEntity;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.TankHud.*;

public final class LunHud implements HudElement {
    public static void register() { HudElementRegistry.addLast(MonolithF35B.id("lun_hud"), new LunHud()); }

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        LunEntity t = LunClient.ship;
        Minecraft mc = Minecraft.getInstance();
        if (t == null || mc.player == null || !F35BClient.showHud || mc.options.hideGui) return;
        int w = g.guiWidth(), h = g.guiHeight(), cx = w / 2, cy = h / 2;
        float pt = delta.getGameTimeDeltaPartialTick(false);
        if (Sight.zoomed) frame(g, w, h);
        boolean missile = LunClient.moskit, locked = LunClient.target != null && LunClient.lock >= 1;
        int c = missile ? locked || !LunClient.MARK.isEmpty() ? GREEN : AMBER : t.shells > 0 ? GREEN : RED;
        g.fill(cx - 5, cy, cx - 1, cy + 1, c); g.fill(cx + 2, cy, cx + 6, cy + 1, c); g.fill(cx, cy + 2, cx + 1, cy + 6, c);
        if (!missile) mark(g, mc, pt, LunClient.hitMark, 58, 7, c);
        if (missile && LunClient.target != null) {
            int r = (int) (28 - 17 * LunClient.lock), col = locked ? RED : AMBER;
            mark(g, mc, pt, HeliClient.middle(LunClient.target), 58, r, col);
            if (locked) mark(g, mc, pt, HeliClient.middle(LunClient.target), 58, r - 4, col);
        }
        if (missile && !LunClient.MARK.isEmpty()) { int[] m = LunClient.MARK.get(0); mark(g, mc, pt, new Vec3(m[0] + 0.5, t.getY(), m[1] + 0.5), 58, 9, GREEN); }
        if (LunClient.range > 0) text(g, cx + 14, cy + 6, t("range", (int) LunClient.range), DIM);

        int x = 8, y = h - 96;
        g.fill(x - 4, y - 4, x + 128, y + 72, BACK);
        int hp = (int) Math.max(0, Math.round(100 * (1 - t.damage)));
        text(g, x, y, t("speed", Math.round(t.st.speed() * 3.6)), GREEN);
        text(g, x + 88, y, Component.literal(hp + "%"), hp > 55 ? GREEN : hp > 25 ? AMBER : RED);
        text(g, x, y + 12, t("height", String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, t.st.height))), GREEN);
        text(g, x, y + 24, t("throttle", Math.round(t.st.throttle * 100)), t.st.engine < 1 ? AMBER : GREEN);
        g.fill(x + 88, y + 12, x + 92, y + 34, 0xFF20302A); g.fill(x + 88, y + 34 - (int) (22 * t.st.throttle), x + 92, y + 34, GREEN);
        text(g, x, y + 38, t("gun23x2", t.shells), missile ? DIM : GREEN);
        text(g, x, y + 48, t("moskit", t.missiles), missile ? GREEN : DIM);
        text(g, x, y + 60, t("lun_map", KeyBinds.VTOL.getTranslatedKeyMessage()), DIM);

        Component m = null; int col = AMBER;
        double v = t.st.speed() * 3.6;
        if (t.st.sink > 0) { m = t("lun_sinks"); col = RED; }
        else if (missile && t.lid > 0) m = t("lun_lid");
        else if (missile && locked) { m = t("lock_gun"); col = RED; }
        else if (missile && LunClient.target != null) m = t("arm_locking");
        else if (missile && LunClient.range > 0 && LunClient.range < LunEntity.MIN_RANGE && LunClient.MARK.isEmpty()) m = t("lun_near");
        else if (!LunClient.engineOn()) m = t("lun_start");
        else if (t.st.engine < 1) m = t("starting");
        else if (t.st.height > 12) { m = t("lun_jump"); col = v < 290 ? RED : AMBER; }
        else if (t.st.throttle < 0.1 && v < 30) m = t("lun_go");
        else if (v < 280 && t.st.throttle > 0.3) m = t("lun_blow");
        else if (t.st.flying() && t.tickCount % 200 < 100) { m = t("lun_screen", KeyBinds.UP.getTranslatedKeyMessage()); col = GREEN; }
        if (m != null) text(g, cx - mc.font.width(m) / 2, h - 62, m, col);
    }
}
