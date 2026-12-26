package com.monolith.f35b.client.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.net.URI;

/** The first screen of the game. */
public final class HomeScreen extends TitleScreen {
    private float shown; private int row; private float left;

    private void line(String key, Runnable go) { line(Menu.t(key), Menu.t(key + ".note"), go); }
    private void line(Component name, Component note, Runnable go) { addRenderableWidget(new Menu.Line(row, left, 330 + row * 58, 470, 54, 40, name, note, go, height)); row++; }

    @Override
    protected void init() {
        row = 0; left = Math.max(56, (width * (float) Menu.H / height) * 0.052f);
        Minecraft mc = minecraft;
        if (!Menu.server.isEmpty() && mc.allowsMultiplayer()) line(Menu.t("battle"), Component.literal(Menu.serverName), () -> ConnectScreen.startConnecting(this, mc, ServerAddress.parseString(Menu.server), new ServerData(Menu.serverName, Menu.server, ServerData.Type.OTHER), false, null));
        line("single", () -> mc.setScreen(new SelectWorldScreen(this)));
        line("multi", () -> mc.setScreen(new JoinMultiplayerScreen(this)));
        line("arsenal", () -> mc.setScreen(new ArsenalScreen(this)));
        if (Menu.has("iris")) line("shaders", () -> mc.setScreen(Menu.shaders(this)));
        if (Menu.has("modmenu")) line("mods", () -> mc.setScreen(Menu.mods(this)));
        line("options", () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        line("quit", mc::stop);
    }
    @Override public void tick() { }
    @Override public void removed() { }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        shown = Math.min(1, shown + dt * 0.05f);
        Menu.backdrop(g, mx / (float) width, my / (float) height);
        Menu.begin(g);
        int w = (int) Menu.wide(g) + 1; float t = Menu.time(), a = Mth.clamp(shown * 2, 0, 1);
        Menu.shade(g, 0, 980, false, 0xF0040506); g.fillGradient(0, 0, w, 130, 0x90040506, 0x00040506); g.fillGradient(0, Menu.H - 190, w, Menu.H, 0x00040506, 0xD8040506);
        Menu.sparks(g, 46, 0.9f);
        int ink = (int) (a * 255) << 24;
        // the name, with a glint that runs over it now and then
        float x = left - 6, gap = 5 + 26 * (1 - a) * (1 - a);
        String name = "MONOLITH"; float run = t % 9 * 420 - 200;
        for (int i = 0; i < name.length(); i++) {
            float lit = Math.max(0, 1 - Math.abs(x - left + 40 - run) / 130);
            Menu.head(g, Component.literal(name.substring(i, i + 1)), 134, x + 4, 208 + 5, 0, (int) (a * 150) << 24);
            x += Menu.head(g, Component.literal(name.substring(i, i + 1)), 134, x, 208, 0, Menu.mix(0xF1EDE4, 0xFFC46A, lit) | ink) + gap;
        }
        float end = x - gap;
        g.fill((int) left, 234, (int) (left + (end - left) * a), 238, 0xFFB03A | ink);
        Menu.spread(g, Menu.upper(Menu.t("subtitle")), 27, left, 276, 4.6f, 0xFFC87A | ink);
        // what is in the picture, who plays, what runs
        String mod = FabricLoader.getInstance().getModContainer("monolith_f35b").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
        Menu.text(g, Component.literal("Minecraft " + SharedConstants.getCurrentVersion().name() + "   ·   MONOLITH " + mod + "   ·   " + Menu.t("mods_count", FabricLoader.getInstance().getAllMods().size()).getString()), 19, left, Menu.H - 26, 0, 0xB0C9C5BB);
        String site = Menu.site.replaceFirst("https?://", ""); boolean over = overSite(mx, my);
        Menu.text(g, Component.literal(site), 21, w - 44, Menu.H - 26, 1, over ? Menu.AMBER : 0xD0C9C5BB);
        Menu.text(g, Component.literal(minecraft.getUser().getName()), 24, w - 44, 54, 1, 0xE0F4F1EA); Menu.text(g, Menu.t("soldier"), 17, w - 44, 78, 1, 0xB0FFB03A);
        Component where = Menu.t("scene." + Menu.scene()); float in = t % 16, f = Math.min(1, Math.min(in, 16 - in));
        Menu.head(g, where, 30, w - 44, Menu.H - 74, 1, (int) (f * a * 225) << 24 | 0xF4F1EA); g.fill(w - 124, Menu.H - 62, w - 44, Menu.H - 59, (int) (f * a * 255) << 24 | 0xFFB03A);
        Menu.end(g);
        for (var r : renderables()) r.render(g, mx, my, dt);
        if (shown < 1) g.fill(0, 0, width, height, (int) (Math.max(0, 1 - shown * 2.4f) * 255) << 24);
    }
    private java.util.List<net.minecraft.client.gui.components.Renderable> renderables() { java.util.List<net.minecraft.client.gui.components.Renderable> l = new java.util.ArrayList<>(); for (var c : children()) if (c instanceof net.minecraft.client.gui.components.Renderable r) l.add(r); return l; }

    private boolean overSite(double x, double y) { double k = Menu.H / (double) height; return y * k > Menu.H - 54 && x * k > width * k - 330; }
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (overSite(e.x(), e.y()) && Menu.site.startsWith("https://")) { ConfirmLinkScreen.confirmLinkNow(this, URI.create(Menu.site)); return true; }
        return super.mouseClicked(e, twice);
    }
}
