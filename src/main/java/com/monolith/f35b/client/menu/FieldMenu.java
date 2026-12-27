package com.monolith.f35b.client.menu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** The menu in the middle of a game. */
public final class FieldMenu extends PauseScreen {
    private int row; private float left, shown;
    public FieldMenu() { super(true); }

    private final java.util.List<Object[]> lines = new java.util.ArrayList<>();
    private void line(Component c, Runnable go) { lines.add(new Object[]{c, go}); }
    /** As many lines as there are fit between the title and the bottom: a dozen at sixty apart would run off a phone's screen. */
    private void set() {
        float pitch = Math.min(60, (Menu.H - 250 - 24) / (float) Math.max(1, lines.size()));
        for (Object[] l : lines) { addRenderableWidget(new Menu.Line(row, left, 250 + row * pitch, 460, pitch - 6, Math.min(38, pitch * 0.64f), (Component) l[0], null, (Runnable) l[1], height)); row++; }
        lines.clear();
    }

    @Override
    protected void init() {
        var mc = minecraft; row = 0; left = Math.max(56, (width * (float) Menu.H / height) * 0.052f);
        line(Menu.t("back_to_war"), () -> { mc.setScreen(null); mc.mouseHandler.grabMouse(); });
        line(Menu.t("arsenal"), () -> mc.setScreen(new ArsenalScreen(this)));
        line(Menu.t("guide"), () -> mc.setScreen(new GuideScreen(this)));
        line(Menu.t("acts"), () -> mc.setScreen(new com.monolith.f35b.client.act.ActScreen(this)));
        line(Menu.t("rescue"), () -> { if (mc.player != null) mc.player.connection.sendCommand("rescue"); mc.setScreen(null); });
        line(Component.translatable("gui.advancements"), () -> mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements(), this)));
        line(Component.translatable("gui.stats"), () -> mc.setScreen(new StatsScreen(this, mc.player.getStats())));
        if (mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished()) line(Menu.t("lan"), () -> mc.setScreen(new ShareToLanScreen(this)));
        else line(Menu.t("players"), () -> mc.setScreen(new SocialInteractionsScreen(this)));
        if (Menu.has("iris")) line(Menu.t("shaders"), () -> mc.setScreen(Menu.shaders(this)));
        // MONOLITH: Physics rides inside our jar and has switches of its own; on a phone a menu line is easier than a key or a command
        if (Menu.has("monolith_physics")) line(Menu.t("physics"), () -> { try { mc.setScreen((net.minecraft.client.gui.screens.Screen) Class.forName("com.monolith.physics.client.SettingsScreen").getDeclaredConstructor().newInstance()); } catch (ReflectiveOperationException | LinkageError | ClassCastException e) { System.err.println("[monolith_f35b] the settings of MONOLITH: Physics do not open: " + e); } });
        line(Menu.t("far_" + Menu.detail), () -> { Menu.nextDetail(); mc.setScreen(new FieldMenu()); });
        line(Menu.t("side_" + com.monolith.f35b.client.Layout.side), () -> { Menu.nextSide(); mc.setScreen(new FieldMenu()); });
        line(Menu.t("options"), () -> mc.setScreen(new OptionsScreen(this, mc.options)));
        line(CommonComponents.disconnectButtonLabel(mc.isLocalServer()), () -> mc.getReportingContext().draftReportHandled(mc, this, () -> mc.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true));
        set();
    }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { renderBlurredBackground(g); minecraft.gui.renderDeferredSubtitles(); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        shown = Math.min(1, shown + dt * 0.12f); float a = shown * (2 - shown);
        Menu.begin(g);
        int w = (int) Menu.wide(g) + 1, ink = (int) (a * 255) << 24;
        g.fill(0, 0, w, Menu.H, (int) (a * 96) << 24 | 0x040506); Menu.shade(g, 0, 900, false, (int) (a * 235) << 24 | 0x040506); Menu.sparks(g, 22, 0.55f * a);
        float end = Menu.spread(g, "MONOLITH", 84, left - 4, 150, 3 + 14 * (1 - a), 0xF1EDE4 | ink);
        g.fill((int) left, 168, (int) (left + (end - left) * a), 171, 0xFFB03A | ink); Menu.spread(g, Menu.upper(Menu.t("paused")), 22, left, 202, 4, 0xFFC87A | ink);
        var p = minecraft.player;
        if (p != null) {                                                                          // where I am and what I sit in
            Component what = p.getVehicle() != null ? p.getVehicle().getName() : Menu.t("on_foot");
            Menu.head(g, what, 38, w - 44, Menu.H - 84, 1, 0xF4F1EA | ink);
            Menu.text(g, Component.literal(String.format("X %d   Y %d   Z %d", Mth.floor(p.getX()), Mth.floor(p.getY()), Mth.floor(p.getZ()))), 22, w - 44, Menu.H - 50, 1, 0xFFC87A | ink);
        }
        Menu.end(g);
        for (var c : children()) if (c instanceof Renderable r) r.render(g, mx, my, dt);
    }
}
