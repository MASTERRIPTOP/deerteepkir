package com.monolith.f35b.client;

import com.monolith.f35b.client.suit.ChevronScreen;
import com.monolith.f35b.client.suit.Chevrons;
import com.monolith.f35b.client.suit.Marks;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.GunBridge;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Look;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** How many soldiers, how large the building, whose side, and do they man the tanks. */
public class GarrisonScreen extends Screen {
    private final GarrisonEntity g;
    private int size, radius;
    private boolean hostile, crew;
    private String army, kit;
    private int marchers; private boolean ride;

    public GarrisonScreen(GarrisonEntity g) {
        super(t("g_title"));
        this.g = g;
        size = g.size(); radius = g.radius(); hostile = g.hostile(); crew = g.crews(); army = g.army(); kit = g.kit(); marchers = g.marchers(); ride = g.rides();
    }

    private static Component t(String key, Object... a) { return Component.translatable("hud.monolith_f35b." + key, a); }

    @Override
    protected void init() {
        int w = 220, x = width / 2 - w / 2, y = height / 2 - 112;
        step(x, y + 26, w, -1, 1, true);
        step(x, y + 50, w, -4, 4, false);
        put(x, y + 74, w / 2 - 2, t(hostile ? "g_side_enemy" : "g_side_mine"), () -> hostile = !hostile);
        put(x + w / 2 + 2, y + 74, w / 2 - 2, t(crew ? "g_crew_on" : "g_crew_off"), () -> crew = !crew);
        // the flag of the base: that of the owner, a country, or one of its own; everybody here wears it
        java.util.List<String> f = new java.util.ArrayList<>(Look.FLAGS); f.add(0, ""); f.add(Look.CUSTOM);
        put(x, y + 98, 20, Component.literal("<"), () -> army = f.get((f.indexOf(army) + f.size() - 1) % f.size())); put(x + 136, y + 98, 20, Component.literal(">"), () -> army = f.get((f.indexOf(army) + 1) % f.size()));
        addRenderableWidget(Button.builder(t("g_draw"), b -> minecraft.setScreen(ChevronScreen.base(this, g.getId(), g.getAttached(Look.BANNER), () -> army = Look.CUSTOM))).bounds(x + 160, y + 98, w - 160, 20).build());
        java.util.List<String> k = new java.util.ArrayList<>(java.util.Arrays.asList(com.monolith.f35b.suit.Gear.NATIONS)); k.add(0, ""); k.add("black");
        put(x, y + 122, w, t("g_army", kit.equals("black") ? t("g_army_raiders") : kit.isEmpty() ? t("g_army_auto") : Component.translatable("look.monolith_f35b.flag_" + kit)), () -> kit = k.get((k.indexOf(kit) + 1) % k.size()));
        int[] n = {0, 8, 16, 24, 32}; put(x, y + 146, w / 2 - 2, marchers == 0 ? t("g_company_none") : t("g_company", marchers), () -> { int i = 0; while (i < n.length && n[i] <= marchers) i++; marchers = i >= n.length || n[i] > 16 && !minecraft.player.hasInfiniteMaterials() ? 0 : n[i]; });
        put(x + w / 2 + 2, y + 146, w / 2 - 2, t(ride ? "g_ride_on" : "g_ride_off"), () -> ride = !ride);
        order(x, y + 170, w, "g_deploy", GarrisonEntity.DEPLOY);
        order(x, y + 192, w / 2 - 2, "g_withdraw", GarrisonEntity.WITHDRAW);
        order(x + w / 2 + 2, y + 192, w / 2 - 2, "g_pack", GarrisonEntity.PACK);
    }

    private void step(int x, int y, int w, int down, int up, boolean men) {
        for (int k = 0; k < 2; k++) {
            int by = k == 0 ? down : up;
            addRenderableWidget(Button.builder(Component.literal(k == 0 ? "-" : "+"), b -> { if (men) size = Math.max(1, Math.min(GarrisonEntity.MAX, size + by)); else radius = Math.max(8, Math.min(48, radius + by)); }).bounds(k == 0 ? x : x + w - 24, y, 24, 20).build());
        }
    }
    private void put(int x, int y, int w, Component label, Runnable r) { addRenderableWidget(Button.builder(label, b -> { r.run(); rebuildWidgets(); }).bounds(x, y, w, 20).build()); }
    private void order(int x, int y, int w, String key, int action) {
        addRenderableWidget(Button.builder(t(key), b -> { ClientPlayNetworking.send(new ModNetwork.GarrisonOrder(g.getId(), action, hostile, size, radius, crew, army, kit, marchers, ride)); onClose(); }).bounds(x, y, w, 20).build());
    }

    @Override
    public void render(GuiGraphics gg, int mx, int my, float pt) {
        super.render(gg, mx, my, pt);
        int c = width / 2, y = height / 2 - 112;
        gg.drawCenteredString(font, title, c, y - 8, 0xFFFFC14C);
        gg.drawCenteredString(font, t("g_alive", g.alive(), g.size()), c, y + 8, 0xFF7CFFB4);
        gg.drawCenteredString(font, t("g_size", size), c, y + 32, 0xFFFFFFFF);
        gg.drawCenteredString(font, t("g_radius", radius), c, y + 56, 0xFFFFFFFF);
        int l = c - 110 + 21, f = Look.FLAGS.indexOf(army); gg.fill(l, y + 98, l + 114, y + 118, 0x90101312);
        var pic = army.equals(Look.CUSTOM) && g.army().equals(Look.CUSTOM) ? Chevrons.texture(g.getAttached(Look.BANNER)) : null;
        if (f >= 0) gg.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, l + 4, y + 102, f % 8 * 12 + 1f, Marks.v(f) + 1f, 20, 12, 10, Marks.ROWS[f], Marks.SW, Marks.SH);
        if (pic != null) gg.blit(RenderPipelines.GUI_TEXTURED, pic, l + 4, y + 102, 0f, 0f, 20, 12, 20, 12);
        gg.drawString(font, army.isEmpty() ? t(hostile ? "g_flag_none" : "g_flag_mine") : Component.translatable("look.monolith_f35b.flag_" + army), l + (f >= 0 || pic != null ? 28 : 6), y + 104, 0xFFFFFFFF);
        gg.drawCenteredString(font, t(GunBridge.ready() ? "g_guns_on" : "g_guns_off"), c, y + 215, 0xFF9FB4C0);
    }

    @Override public void tick() { if (g.isRemoved()) onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
