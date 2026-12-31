package com.monolith.f35b.client.menu;

import com.monolith.f35b.client.OpsClient;
import com.monolith.f35b.client.os.Lands;
import com.monolith.f35b.client.os.OsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.ShareToLanScreen;
import net.minecraft.client.gui.screens.achievement.StatsScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.monolith.f35b.client.os.Os.L;

/** The menu in the middle of a game: one large plate back into it, the rest in two columns of plates for a thumb, and beside them who and where one is. */
public final class FieldMenu extends PauseScreen {
    private final Pad pad = new Pad(); private float shown; private long sure;
    public FieldMenu() { super(true); }
    @Override protected void init() { }
    private void back() { minecraft.setScreen(null); minecraft.mouseHandler.grabMouse(); }
    private float unit() { return Menu.H / (float) height; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { renderBlurredBackground(g); minecraft.gui.renderDeferredSubtitles(); }

    private record Plate(String id, int icon, String name, String note, Runnable go) { }
    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        Minecraft mc = minecraft; var p = mc.player; shown = Math.min(1, shown + dt * 0.12f); float a = shown * (2 - shown); Menu.begin(g); int w = (int) Menu.wide(g) + 1; pad.begin(mx * unit(), my * unit(), dt, a); float left = Math.max(48, w * 0.045f), col = Math.min(660, w * 0.46f);
        g.fill(0, 0, w, Menu.H, (int) (a * 96) << 24 | 0x040506); Menu.shade(g, 0, (int) (left + col + 260), false, (int) (a * 235) << 24 | 0x040506); Menu.sparks(g, 22, 0.55f * a);
        float end = Menu.spread(g, "MONOLITH", 72, left - 3, 98, 3 + 12 * (1 - a), 0xF1EDE4 | pad.ink(1)); g.fill((int) left, 114, (int) (left + (end - left) * a), 117, 0xFFB03A | pad.ink(1)); Menu.spread(g, L("ПАУЗА", "PAUSED"), 21, left, 144, 4, 0xFFC87A | pad.ink(1));

        float y = 168; pad.primary(g, "back", left, y, col, 96, 0, L("Продолжить", "Back to it"), L("Вернуться в игру", "Into the game again"), this::back); y += 106; List<Plate> l = new ArrayList<>();
        l.add(new Plate("setup", 4, L("Настройки", "Settings"), L("графика, экран, звук, клавиши", "picture, screen, sound, keys"), () -> mc.setScreen(new SetupScreen(this)))); l.add(new Plate("pda", 31, L("КПК", "PDA"), com.monolith.f35b.client.os.Os.carried() ? L("карта, чат, задания, деньги", "map, chat, contracts, money") : L("нет с собой, нужен КПК в сумке", "not with you, put one in your bag"), () -> { if (com.monolith.f35b.client.os.Os.carried()) OsScreen.open(true); else Pad.sound(true, 0.6f, 0.4f); })); l.add(new Plate("arsenal", 3, L("Арсенал", "Arsenal"), L("вся техника в 3D", "all machines in 3D"), () -> mc.setScreen(new ArsenalScreen(this)))); l.add(new Plate("guide", 27, L("Обучение", "Guide"), L("как всё работает", "how it all works"), () -> mc.setScreen(new GuideScreen(this))));
        l.add(new Plate("acts", 28, L("Движения", "Gestures"), L("сесть, лечь, сдаться, жесты", "sit, lie, surrender, gestures"), () -> mc.setScreen(new com.monolith.f35b.client.act.ActScreen(this)))); l.add(new Plate("rescue", 24, L("Я застрял", "I am stuck"), L("вытащит туда, где можно стоять", "puts you where you can stand"), () -> { if (p != null) p.connection.sendCommand("rescue"); back(); })); if (mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished()) l.add(new Plate("lan", 15, L("Позвать друзей", "Let friends in"), L("открыть мир по сети", "open the world to the network"), () -> mc.setScreen(new ShareToLanScreen(this)))); else l.add(new Plate("players", 15, L("Игроки", "Players"), L("кто в игре, кого не слушать", "who is on, whom to mute"), () -> mc.setScreen(new SocialInteractionsScreen(this))));
        l.add(new Plate("skin", 1, L("Скин", "Skin"), L("свой, с картинки или по ссылке", "your own, a picture or a link"), () -> OsScreen.alone("skin", this))); l.add(new Plate("cups", 25, L("Достижения", "Advancements"), "", () -> mc.setScreen(new AdvancementsScreen(p.connection.getAdvancements(), this)))); l.add(new Plate("stats", 26, L("Статистика", "Statistics"), "", () -> mc.setScreen(new StatsScreen(this, p.getStats()))));
        int rows = (l.size() + 1) / 2; float th = Math.min(92, (Menu.H - 84 - y) / rows - 10), tw = (col - 10) / 2; for (int i = 0; i < l.size(); i++) { Plate q = l.get(i); pad.tile(g, q.id, left + i % 2 * (tw + 10), y + i / 2 * (th + 10), tw, th, q.icon, q.name, th > 62 ? q.note : "", q.go); } y += rows * (th + 10) + 2;
        boolean ask = System.currentTimeMillis() - sure < 4000; String out = CommonComponents.disconnectButtonLabel(mc.isLocalServer()).getString(); if (ask) out = L("Точно выйти?", "Leave, sure?"); pad.pill(g, "leave", left, y, 48, 8, out, ask, () -> { if (System.currentTimeMillis() - sure > 4000) { sure = System.currentTimeMillis(); return; } mc.getReportingContext().draftReportHandled(mc, this, () -> mc.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE), true); });

        if (p != null && w - left - col > 420) card(g, p, w - 44 - 360, 40, 360); Menu.end(g);
    }
    /** Who he is, where he is, what he sits in, and the operation that is under way. */
    private void card(GuiGraphics g, net.minecraft.client.player.LocalPlayer p, float x, float y, float w) {
        List<String[]> l = new ArrayList<>(); var m = Lands.mine; if (m.contains("money")) l.add(new String[]{L("Деньги", "Money"), String.format(Locale.ROOT, "%,d", m.getLongOr("money", 0)).replace(',', ' ') + L(" кр", " cr")}); int lv = m.getIntOr("level", 0); if (lv > 0) l.add(new String[]{L("Уровень", "Level"), "" + lv}); if (p.getVehicle() != null) l.add(new String[]{L("Техника", "Machine"), p.getVehicle().getName().getString()});
        l.add(new String[]{L("Место", "Place"), Mth.floor(p.getX()) + "  " + Mth.floor(p.getY()) + "  " + Mth.floor(p.getZ())}); var info = p.connection.getPlayerInfo(p.getUUID()); l.add(new String[]{L("Кадры", "Frames"), minecraft.getFps() + (info != null && !minecraft.isLocalServer() ? L("   связь ", "   ping ") + info.getLatency() + L(" мс", " ms") : "")}); var op = OpsClient.all.getCompoundOrEmpty("mine"); if (!op.isEmpty()) l.add(new String[]{L("Операция", "Operation"), "«" + op.getStringOr("n", "") + "»"});
        float h = 84 + l.size() * 38; g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), 0x0C0F11 | pad.ink(0.72f)); g.fill((int) x, (int) y, (int) (x + w), (int) y + 3, 0xFFB03A | pad.ink(1)); g.pose().pushMatrix(); g.pose().translate(x + 16, y + 18); g.pose().scale(48 / 8f, 48 / 8f); PlayerFaceRenderer.draw(g, p.getSkin(), 0, 0, 8); g.pose().popMatrix(); Pad.fit(g, p.getGameProfile().name(), 28, x + 80, y + 46, 0, w - 96, true, 0xF4F1EA | pad.ink(1)); Pad.fit(g, minecraft.isLocalServer() ? L("одиночная игра", "alone") : minecraft.getCurrentServer() == null ? "" : minecraft.getCurrentServer().name, 17, x + 80, y + 68, 0, w - 96, false, 0xFFC87A | pad.ink(0.85f));
        for (int i = 0; i < l.size(); i++) { float q = y + 106 + i * 38; Menu.text(g, Pad.c(l.get(i)[0]), 19, x + 18, q, 0, 0x9A978F | pad.ink(1)); Pad.fit(g, l.get(i)[1], 21, x + w - 18, q, 1, w - 130, false, 0xF4F1EA | pad.ink(1)); if (i > 0) g.fill((int) x + 18, (int) q - 26, (int) (x + w - 18), (int) q - 25, 0xFFFFFF | pad.ink(0.06f)); }
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { return pad.click((float) e.x() * unit(), (float) e.y() * unit()) || super.mouseClicked(e, twice); }
    @Override
    public boolean keyPressed(KeyEvent e) {
        int n = pad.hits.size(); if (n == 0) return super.keyPressed(e); int f = pad.focus;
        switch (e.key()) { case GLFW.GLFW_KEY_DOWN -> pad.focus = f < 0 ? 0 : f == 0 ? 1 : Math.min(n - 1, f + 2); case GLFW.GLFW_KEY_UP -> pad.focus = f <= 0 ? n - 1 : f <= 2 ? 0 : f - 2; case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_TAB -> pad.focus = Math.floorMod(f + 1, n); case GLFW.GLFW_KEY_LEFT -> pad.focus = Math.floorMod(f < 0 ? n - 1 : f - 1, n); case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> { if (f >= 0 && f < n) pad.press(f); else pad.focus = 0; } default -> { return super.keyPressed(e); } } return true;
    }
    /** For the trials. */
    public String names() { StringBuilder b = new StringBuilder(); for (Pad.Hit h : pad.hits) b.append(h.id()).append(' '); return b.toString().trim(); }
    public boolean press(String id) { return pad.press(id); }
}
