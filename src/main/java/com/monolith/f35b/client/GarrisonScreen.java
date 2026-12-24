package com.monolith.f35b.client;

import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.GunBridge;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** How many soldiers, how large the building, whose side, and do they man the tanks. */
public class GarrisonScreen extends Screen {
    private final GarrisonEntity g;
    private int size, radius;
    private boolean hostile, crew;
    private String army;

    public GarrisonScreen(GarrisonEntity g) {
        super(t("g_title"));
        this.g = g;
        size = g.size(); radius = g.radius(); hostile = g.hostile(); crew = g.crews(); army = g.army();
    }

    private static Component t(String key, Object... a) { return Component.translatable("hud.monolith_f35b." + key, a); }

    @Override
    protected void init() {
        int w = 220, x = width / 2 - w / 2, y = height / 2 - 96;
        step(x, y + 26, w, -1, 1, true);
        step(x, y + 50, w, -4, 4, false);
        put(x, y + 74, w, t(hostile ? "g_side_enemy" : "g_side_mine"), () -> hostile = !hostile);
        put(x, y + 98, w, t(crew ? "g_crew_on" : "g_crew_off"), () -> crew = !crew);
        put(x, y + 122, w, t("g_army", army.isEmpty() ? t(hostile ? "g_army_raiders" : "g_army_mine") : Component.translatable("look.monolith_f35b.flag_" + army)), () -> { var f = com.monolith.f35b.suit.Look.FLAGS; int i = f.indexOf(army) + 1; army = i < f.size() ? f.get(i) : ""; });
        order(x, y + 146, w, "g_deploy", GarrisonEntity.DEPLOY);
        order(x, y + 168, w / 2 - 2, "g_withdraw", GarrisonEntity.WITHDRAW);
        order(x + w / 2 + 2, y + 168, w / 2 - 2, "g_pack", GarrisonEntity.PACK);
    }

    private void step(int x, int y, int w, int down, int up, boolean men) {
        for (int k = 0; k < 2; k++) {
            int by = k == 0 ? down : up;
            addRenderableWidget(Button.builder(Component.literal(k == 0 ? "-" : "+"), b -> { if (men) size = Math.max(1, Math.min(GarrisonEntity.MAX, size + by)); else radius = Math.max(8, Math.min(48, radius + by)); }).bounds(k == 0 ? x : x + w - 24, y, 24, 20).build());
        }
    }
    private void put(int x, int y, int w, Component label, Runnable r) { addRenderableWidget(Button.builder(label, b -> { r.run(); rebuildWidgets(); }).bounds(x, y, w, 20).build()); }
    private void order(int x, int y, int w, String key, int action) {
        addRenderableWidget(Button.builder(t(key), b -> { ClientPlayNetworking.send(new ModNetwork.GarrisonOrder(g.getId(), action, hostile, size, radius, crew, army)); onClose(); }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics gg, int mx, int my, float pt) {
        super.render(gg, mx, my, pt);
        int c = width / 2, y = height / 2 - 96;
        gg.drawCenteredString(font, title, c, y - 8, 0xFFFFC14C);
        gg.drawCenteredString(font, t("g_alive", g.alive(), g.size()), c, y + 8, 0xFF7CFFB4);
        gg.drawCenteredString(font, t("g_size", size), c, y + 32, 0xFFFFFFFF);
        gg.drawCenteredString(font, t("g_radius", radius), c, y + 56, 0xFFFFFFFF);
        gg.drawCenteredString(font, t(GunBridge.ready() ? "g_guns_on" : "g_guns_off"), c, y + 191, 0xFF9FB4C0);
    }

    @Override public void tick() { if (g.isRemoved()) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
