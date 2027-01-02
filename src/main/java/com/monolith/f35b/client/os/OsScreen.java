package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.os.OsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** The desk with its windows, or the one screen of the pocket computer. */
public final class OsScreen extends Screen {
    private static final class Win { final App app; int x, y, w, h; boolean full; Win(App a) { app = a; } }
    /** Windows stay where they were between two looks at the screen; the pocket one has its own app. */
    private static final List<Win> WINS = new ArrayList<>();
    private static App pocket;
    private static long booted;
    public final boolean pda;
    private final Ui u = new Ui();
    private int left, top, w, h, tick;                                      // the glass
    private double px, py, moved; private boolean tap, press, held; private int downX, downY; private double wheel, ddx, ddy;
    private Win drag; private int grab; private boolean start;

    /** With tied hands nobody takes a computer out of his pocket. */
    private static boolean tied() { var mc = Minecraft.getInstance(); if (!com.monolith.f35b.act.Captive.bound(mc.player)) return false; mc.player.displayClientMessage(net.minecraft.network.chat.Component.translatable("captive.monolith_f35b.no_hands"), true); return true; }
    public static void open(boolean pda) { if (tied()) return; bare = lone = false; AppsStrike.beside = -1; Os.sound(MonolithF35B.SND_OS_OPEN, 0.5f); Os.send("hello"); Os.send("stations"); Minecraft.getInstance().setScreen(new OsScreen(pda)); }
    private OsScreen(boolean pda) { super(Component.literal("MONOLITH OS")); this.pda = pda; if (System.currentTimeMillis() - booted > 600_000) booted = System.currentTimeMillis(); }
    /** The panel of a mortar: the same program without a computer in the bag. */
    static void aim() { aim("strike"); }
    private static void aim(String id) { bare = true; lone = false; then = null; if (pocket != null) pocket.closed(); pocket = null; booted = System.currentTimeMillis() - 5000; Minecraft.getInstance().setScreen(new OsScreen(true)); run(id); }
    private static boolean bare, lone; private static net.minecraft.client.gui.screens.Screen then;
    /** One program out of the menu or the settings, whether he has a computer with him or not; it closes to where he came from. */
    public static void alone(String id, net.minecraft.client.gui.screens.Screen from) { aim(id); lone = true; then = from; Os.send("hello"); }
    /** Opens an app here; on a desk an open one comes to the front. */
    public static void run(String id) {
        if (!(Minecraft.getInstance().screen instanceof OsScreen s)) return;
        s.start = false; s.u.focus = null; Os.FRESH.computeIfPresent(id, (k, v) -> v);
        if (s.pda) { if (pocket == null || !pocket.id.equals(id)) { if (pocket != null) pocket.closed(); pocket = Apps.make(id); } return; }
        for (Win o : WINS) if (o.app.id.equals(id)) { WINS.remove(o); WINS.add(o); return; }
        Win n = new Win(Apps.make(id)); int k = WINS.size() % 5; n.w = n.app.wide; n.h = n.app.high; int room = s.h - BAR - 4; n.h = Math.min(n.h, room); n.w = Math.min(n.w, s.w - 10); n.x = Math.max(4, Math.min(58 + k * 16, s.w - n.w - 4)); n.y = Math.max(0, Math.min(4 + k * 13, room - n.h)); WINS.add(n); while (WINS.size() > 8) WINS.remove(0).app.closed();
    }
    /** Is this app in front of the eyes? */
    public static boolean watching(String id) { return Minecraft.getInstance().screen instanceof OsScreen s && (s.pda ? pocket != null && pocket.id.equals(id) : !WINS.isEmpty() && WINS.get(WINS.size() - 1).app.id.equals(id)); }
    /** For the trials: the programs that have fallen over, and where. */
    public static final java.util.Set<String> fell = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());
    /** For the tests. */
    public static App front() { return !(Minecraft.getInstance().screen instanceof OsScreen s) ? null : s.pda ? pocket : WINS.isEmpty() ? null : WINS.get(WINS.size() - 1).app; }
    public static void home() { if (pocket != null) pocket.closed(); pocket = null; for (Win o : WINS) o.app.closed(); WINS.clear(); }

    @Override
    protected void init() {
        if (pda) { int fw = Math.min(width - 8, 430), fh = Math.min(height - 8, 262); w = fw - 44; h = fh - 26; left = (width - w) / 2; top = (height - h) / 2; }
        else { left = 5; top = 5; w = width - 10; h = height - 14; }
    }
    @Override
    public void tick() {
        var p = minecraft.player; if (p == null || !p.isAlive()) { onClose(); return; }
        if (++tick % 20 == 0) Os.send("poll");
        if (pda && !bare && tick % 10 == 0 && !Os.carried()) { onClose(); return; }
        if (bare && !lone && tick % 10 == 0 && !(minecraft.level.getEntity(AppsStrike.beside) instanceof com.monolith.f35b.entity.MortarEntity m && m.distanceToSqr(p) < 60)) { onClose(); return; }
        if (tick % 20 == 0) com.monolith.f35b.client.FireMapScreen.look(p.getX(), p.getZ(), tick);
        if (pda) { if (pocket != null) pocket.tick(); } else for (Win o : List.copyOf(WINS)) o.app.tick();
    }

    // ------------------------------------------------------------------ drawing
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { if (!pda) g.fill(0, 0, width, height, 0xFF0A0D0E); else g.fill(0, 0, width, height, 0x60060A0A); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Ui.last = Ui.spots; Ui.spots = new java.util.HashMap<>();
        u.g = g; u.pt = pt; u.pda = pda; u.mx = tap || press || held ? (int) px : mx; u.my = tap || press || held ? (int) py : my; u.tap = tap; u.press = press; u.held = held; u.wheel = wheel; u.dx = ddx; u.dy = ddy; u.downX = downX; u.downY = downY; u.live = true;
        tap = press = false; wheel = 0; ddx = ddy = 0;
        if (pda) shell(g); else { g.fill(left - 3, top - 3, left + w + 3, top + h + 7, 0xFF23292C); g.fill(left - 3, top + h + 6, left + w + 3, top + h + 7, 0xFF111516); }
        g.enableScissor(left, top, left + w, top + h);
        long up = System.currentTimeMillis() - booted;
        if (up < 1300) boot(g, up / 1300f); else { wall(g); if (pda) pocket(); else desk(); }
        g.disableScissor();
        g.enableScissor(left, top, left + w, top + h); Os.cards(g, left + w - 2, top + 14); g.disableScissor();          // a card slides in from behind the frame, not over it
    }
    private void wall(GuiGraphics g) {
        if (Os.set.wall.equals("photo") && !Os.set.photo.isEmpty()) { Pics.Pic p = Pics.file(Path.of(Os.set.photo), 960); if (p.id != null) { u.cover(p.id, p.w, p.h, left, top, w, h); return; } if (p.bad) { Os.set.wall = "lines"; Os.changed(); } }
        u.cover(MonolithF35B.id("textures/os/wall/" + (List.of("lines", "night", "depot", "ship").contains(Os.set.wall) && !(pda && Os.set.wall.equals("lines")) ? Os.set.wall : pda ? "plain" : "lines") + ".png"), 640, 360, left, top, w, h);
    }
    private void boot(GuiGraphics g, float k) {
        g.fill(left, top, left + w, top + h, 0xFF0A1010); int cx = left + w / 2, cy = top + h / 2 - 14; float s = Math.min(1, k * 2.4f); int hh = (int) (44 * s);
        g.fill(cx - 10, cy + 22 - hh, cx + 10, cy + 22, 0xFF1C2A2A); g.fill(cx - 3, cy + 22 - hh * 4 / 5, cx - 1, cy + 18, Ui.fade(Os.accent(), (int) (255 * s)));
        g.drawCenteredString(font, "М О Н О Л И Т   О С", cx, cy + 32, Ui.fade(0xE4ECE8, Math.max(8, (int) (255 * s)))); g.fill(cx - 50, cy + 48, cx + 50, cy + 50, 0xFF1C2A2A); g.fill(cx - 50, cy + 48, cx - 50 + (int) (100 * k), cy + 50, Os.accent());
    }
    /** The case of the pocket computer. */
    private void shell(GuiGraphics g) {
        int a = left - 22, b = top - 13, c = left + w + 22, d = top + h + 13;
        g.fill(c - 46, b - 8, c - 38, b, 0xFF23281F); g.fill(a + 3, b, c - 3, d, 0xFF4A563A); g.fill(a, b + 3, c, d - 3, 0xFF4A563A); g.fill(a + 3, b, c - 3, b + 2, 0xFF72825A); g.fill(a + 3, d - 2, c - 3, d, 0xFF2C3424); g.fill(a, b + 3, a + 2, d - 3, 0xFF62714C); g.fill(c - 2, b + 3, c, d - 3, 0xFF333C28);
        g.fill(left - 4, top - 4, left + w + 4, top + h + 4, 0xFF1B201A); g.fill(left - 1, top - 1, left + w + 1, top + h + 1, 0xFF0A0D0C);
        for (int i = 0; i < 4; i++) { int x = i % 2 == 0 ? a + 5 : c - 9, y = i < 2 ? b + 5 : d - 9; g.fill(x, y, x + 4, y + 4, 0xFF2C3424); g.fill(x + 1, y + 1, x + 3, y + 3, 0xFF8A9A70); }
        for (int i = 0; i < 6; i++) g.fill(a + 8, top + h / 2 - 16 + i * 6, a + 14, top + h / 2 - 13 + i * 6, 0xFF2C3424);
        g.fill(c - 14, b + 14, c - 10, b + 18, Os.unread() > 0 && System.currentTimeMillis() / 400 % 2 == 0 ? 0xFFFF6050 : 0xFF50E090); int hx = c - 17, hy = top + h / 2 - 8;
        boolean over = u.in(hx, hy, 12, 16); g.fill(hx, hy, hx + 12, hy + 16, over ? 0xFF9AAC7C : 0xFF6C7C54); g.fill(hx + 4, hy + 5, hx + 8, hy + 11, 0xFF2C3424); u.spot("home", hx, hy, 12, 16); if (u.tapped(hx, hy, 12, 16)) back();
    }
    private void back() { if (bare) { onClose(); return; } if (pocket != null) { pocket.closed(); pocket = null; } u.focus = null; }
    private String clock() { long t = minecraft.level.getDayTime() % 24000; int m = (int) ((t * 60 / 1000 + 360) % 1440); return String.format("%02d:%02d", m / 60, m % 60); }
    private void state(GuiGraphics g, int x1, int y, int col) {
        String c = clock(); u.end(c, x1 - 4, y, col); int x = x1 - 10 - font.width(c); int ping = minecraft.getConnection() == null ? 0 : minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID()) == null ? 0 : minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID()).getLatency(), bars = !Os.hello ? 0 : ping < 80 ? 4 : ping < 160 ? 3 : ping < 300 ? 2 : 1;
        for (int i = 0; i < 4; i++) g.fill(x - 14 + i * 3, y + 6 - i * 2, x - 12 + i * 3, y + 8, i < bars ? col : 0x50FFFFFF); x -= 20;
        if (!Os.freq.isEmpty()) { String f = Os.freq; u.end(f, x, y, Os.accent()); x -= font.width(f) + 8; }
        if (Cast.on || Cast.playing()) u.end("♪", x, y, Ui.AMBER);
    }
    private void icons(int x0, int y0, int cols, int cw, int ch, int s) {
        int i = 0;
        for (var e : Apps.seen(false)) {
            int x = x0 + i % cols * cw, y = y0 + i / cols * ch; i++; if (y > top + h) break;
            boolean over = u.in(x, y, cw - 2, ch - 1); if (over) u.soft(x, y, cw - 2, ch - 1, 0x38FFFFFF);
            u.icon(e.id(), x + (cw - 2 - s) / 2, y + 2, s); String n = Apps.name(e.id()); int tw = font.width(n); float k = Math.min(1, (cw - 3) / (float) tw); u.g.pose().pushMatrix(); u.g.pose().translate(x + (cw - 2) / 2f, y + s + 4); u.g.pose().scale(k, k); u.g.drawString(font, n, -tw / 2, 0, 0xFFF4FAF6, true); u.g.pose().popMatrix();
            int f = e.id().equals("chat") ? Os.unread() : 0; if (f > 0) { int bx = x + (cw - 2 + s) / 2 - 5; u.soft(bx, y, 6 + font.width("" + f), 10, Ui.RED); u.text("" + f, bx + 3, y + 1, 0xFFFFFFFF); }
            u.spot("app:" + e.id(), x, y, cw - 2, ch - 1); if (u.tapped(x, y, cw - 2, ch - 1)) run(e.id());
        }
    }
    private void pocket() {
        GuiGraphics g = u.g; g.fill(left, top, left + w, top + 12, 0xD00C1212);
        if (pocket == null) {
            u.text("МОНОЛИТ ОС", left + 4, top + 2, Os.accent()); state(g, left + w, top + 2, Ui.INK); int cols = Math.max(4, Math.min(7, w / 56)), rows = (Apps.seen(false).size() + cols - 1) / cols, ch = Math.min(56, (h - 16) / rows), s = Math.min(32, ch - 15); icons(left + 3, top + 14, cols, (w - 6) / cols, ch, s);
        } else {
            App a = pocket; boolean over = u.in(left, top, 60, 12); u.text("‹ " + a.title(), left + 4, top + 2, over ? Os.accent() : Ui.INK); u.spot("back", left, top, 60, 12); boolean leave = u.tapped(left, top, 90, 12); state(g, left + w, top + 2, Ui.INK);
            g.fill(left, top + 12, left + w, top + h, Ui.BACK); body(a, left, top + 12, w, h - 12, true); if (leave) back();
        }
    }
    private void body(App a, int x, int y, int w, int h, boolean live) {
        u.x = x; u.y = y; u.w = w; u.h = h; u.live = live; u.g.enableScissor(x, y, x + w, y + h);
        try { a.frame(u); } catch (RuntimeException e) { if (fell.size() < 40) fell.add(a.id + ": " + e + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : "?")); System.err.println("[monolith_f35b] app " + a.id); e.printStackTrace(); u.text("Ошибка: " + e.getClass().getSimpleName(), x + 6, y + 6, Ui.RED); }
        u.g.disableScissor(); u.live = true;
    }

    private static final int BAR = 16, HEAD = 13;
    private Win under(int mx, int my) { for (int i = WINS.size() - 1; i >= 0; i--) { Win o = WINS.get(i); if (o.full || mx >= left + o.x && my >= top + o.y && mx < left + o.x + o.w && my < top + o.y + o.h) return o; } return null; }
    private void desk() {
        GuiGraphics g = u.g; int bottom = top + h - BAR; boolean bar = u.my >= bottom, menu = start && u.mx < left + 124 && u.my >= bottom - 178;
        Win hot = bar || menu ? null : under(u.mx, u.my); if (hot != null && u.press && hot != WINS.get(WINS.size() - 1)) { WINS.remove(hot); WINS.add(hot); u.focus = null; }
        u.live = hot == null && !bar && !menu; int ch = Math.min(46, (h - BAR - 4) / Math.max(1, (h - BAR - 4) / 44)), rows = Math.max(1, (h - BAR - 4) / ch); int i = 0;
        for (var e : Apps.seen(true)) { int x = left + 3 + i / rows * 54, y = top + 3 + i % rows * ch; i++; boolean over = u.in(x, y, 52, ch - 2); if (over) u.soft(x, y, 52, ch - 2, 0x38FFFFFF); u.icon(e.id(), x + 12, y + 2, 28); String n = Apps.name(e.id()); int tw = font.width(n); float k = Math.min(1, 52f / tw); g.pose().pushMatrix(); g.pose().translate(x + 26, y + 32); g.pose().scale(k, k); g.drawString(font, n, -tw / 2, 0, 0xFFF4FAF6, true); g.pose().popMatrix(); if (e.id().equals("chat") && Os.fresh() > 0) { u.soft(x + 34, y, 6 + font.width("" + Os.fresh()), 10, Ui.RED); u.text("" + Os.fresh(), x + 37, y + 1, 0xFFFFFFFF); } u.spot("app:" + e.id(), x, y, 52, ch - 2); if (u.tapped(x, y, 52, ch - 2)) { run(e.id()); break; } }
        if (drag != null) { if (!held) drag = null; else if (grab == 0) { drag.x += (int) Math.round(u.dx); drag.y += (int) Math.round(u.dy); } else { drag.w += (int) Math.round(u.dx); drag.h += (int) Math.round(u.dy); } }
        Win gone = null; List<Win> all = List.copyOf(WINS);
        for (Win o : all) {
            o.w = Math.max(170, Math.min(w, o.w)); o.h = Math.max(110, Math.min(h - BAR, o.h)); o.x = Math.max(-o.w + 40, Math.min(w - 40, o.x)); o.y = Math.max(0, Math.min(h - BAR - HEAD, o.y));
            int x = left + (o.full ? 0 : o.x), y = top + (o.full ? 0 : o.y), ww = o.full ? w : o.w, hh = o.full ? h - BAR : o.h; boolean front = o == all.get(all.size() - 1), live = o == hot && drag == null; g.nextStratum(); u.live = live;
            if (!o.full) g.fill(x + 3, y + 3, x + ww + 3, y + hh + 3, 0x50000000); g.fill(x - 1, y - 1, x + ww + 1, y + hh + 1, front ? Ui.mix(0xFF2A3638, Os.accent(), 0.5f) : 0xFF2A3638); g.fill(x, y, x + ww, y + HEAD, front ? 0xFF223033 : 0xFF1A2224); u.icon(o.app.id, x + 2, y + 1, 11); u.text(o.app.title(), x + 16, y + 3, front ? Ui.INK : Ui.DIM, ww - 50);
            int cx = x + ww - 14; boolean over = u.in(cx, y, 14, HEAD); if (over) g.fill(cx, y, cx + 14, y + HEAD, Ui.RED); u.text("×", cx + 4, y + 2, Ui.INK); u.spot("close:" + o.app.id, cx, y, 14, HEAD); if (u.tapped(cx, y, 14, HEAD)) gone = o;
            boolean ov = u.in(cx - 14, y, 14, HEAD); if (ov) g.fill(cx - 14, y, cx, y + HEAD, 0xFF38484C); u.frame(cx - 10, y + 4, 6, 6, Ui.INK); u.spot("full:" + o.app.id, cx - 14, y, 14, HEAD); if (u.tapped(cx - 14, y, 14, HEAD)) o.full = !o.full;
            if (live && u.press && !o.full && u.my < y + HEAD && u.mx < cx - 14) { drag = o; grab = 0; } if (live && u.press && !o.full && u.mx > x + ww - 9 && u.my > y + hh - 9) { drag = o; grab = 1; }
            g.fill(x, y + HEAD, x + ww, y + hh, Ui.BACK); body(o.app, x, y + HEAD, ww, hh - HEAD, live && drag == null);
            if (!o.full) for (int k = 0; k < 3; k++) g.fill(x + ww - 2 - k * 2, y + hh - 2, x + ww - 1 - k * 2, y + hh - 1, 0x90FFFFFF);
        }
        if (gone != null) { gone.app.closed(); WINS.remove(gone); u.focus = null; }
        g.nextStratum(); u.live = bar || menu; g.fill(left, bottom, left + w, top + h, 0xFF101617); g.fill(left, bottom, left + w, bottom + 1, 0xFF2C3A3C);
        boolean so = u.in(left, bottom, 54, BAR); if (so || start) g.fill(left, bottom + 1, left + 54, top + h, 0xFF26393A); g.fill(left + 6, bottom + 4, left + 10, bottom + 13, 0xFF33484A); g.fill(left + 7, bottom + 5, left + 8, bottom + 12, Os.accent()); u.text(Os.L("Пуск", "Start"), left + 16, bottom + 5, Ui.INK); u.spot("start", left, bottom, 54, BAR); if (u.tapped(left, bottom, 54, BAR)) start = !start;
        int x = left + 58; for (Win o : List.copyOf(WINS)) { boolean f = o == WINS.get(WINS.size() - 1); if (x + 20 > left + w - 100) break; if (u.in(x, bottom + 1, 20, BAR - 1)) g.fill(x, bottom + 1, x + 20, top + h, 0xFF26393A); u.icon(o.app.id, x + 4, bottom + 3, 12); if (f) g.fill(x + 3, top + h - 1, x + 17, top + h, Os.accent()); if (u.tapped(x, bottom, 20, BAR)) { WINS.remove(o); WINS.add(o); } x += 21; }
        state(g, left + w, bottom + 5, Ui.INK);
        if (start) {
            int my0 = bottom - 176; g.fill(left, my0, left + 122, bottom, 0xFF141C1E); u.frame(left, my0, 122, 176, 0xFF2C3A3C); u.text(minecraft.player.getGameProfile().name(), left + 26, my0 + 8, Ui.INK, 90); var info = minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID()); if (info != null) net.minecraft.client.gui.components.PlayerFaceRenderer.draw(g, info.getSkin(), left + 6, my0 + 4, 16);
            int o = u.roll("start", left + 1, my0 + 24, 120, 132, Apps.seen(true).size() * 15), k = 0; for (var e : Apps.seen(true)) { int y = my0 + 24 + k++ * 15 - o; if (u.in(left + 1, y, 118, 15)) g.fill(left + 1, y, left + 119, y + 15, 0xFF26393A); u.icon(e.id(), left + 5, y + 1, 13); u.text(Apps.name(e.id()), left + 23, y + 4, Ui.INK); if (u.tapped(left + 1, y, 118, 15)) { run(e.id()); start = false; } } u.rolled();
            if (u.button(Os.L("Выключить", "Shut down"), left + 4, bottom - 17, 114, 14)) { home(); booted = 0; onClose(); }
            if (press || u.press && !menu && !bar) start = false;
        }
    }

    // ------------------------------------------------------------------ hands
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { px = e.x(); py = e.y(); downX = (int) px; downY = (int) py; moved = 0; press = held = true; u.right = e.button() == 1; if (u.focus != null) u.focus = null; return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { px = e.x(); py = e.y(); moved += Math.abs(dx) + Math.abs(dy); if (moved > 3) { ddx += dx; ddy += dy; } return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { px = e.x(); py = e.y(); held = false; tap = moved < 5; return true; }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { wheel += b; return true; }
    private App active() { return pda ? pocket : WINS.isEmpty() ? null : WINS.get(WINS.size() - 1).app; }
    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == 256) { if (u.focus != null) u.focus = null; else if (start) start = false; else if (pda && pocket != null) back(); else onClose(); return true; }
        if (u.focus != null) { App f = active(); if ((e.key() == 265 || e.key() == 264) && f != null && f.key(e)) return true; u.focus.key(e); return true; }          // up and down: what was written before, where a program remembers it
        if (com.monolith.f35b.client.KeyBinds.PDA.matches(e)) { onClose(); return true; }
        App a = active(); return a != null && a.key(e);
    }
    @Override public boolean charTyped(CharacterEvent e) { if (u.focus == null) return false; u.focus.e.setFocused(true); return u.focus.e.charTyped(e); }
    /** The one that is written in, for the tests and the drawing of the caret. */
    public Ui ui() { return u; }
    @Override public void onFilesDrop(List<Path> l) { AppsMedia.dropped(l); }
    @Override public void onClose() { if (bare) { bare = false; AppsStrike.beside = -1; if (pocket != null) pocket.closed(); pocket = null; } Os.save(); if (lone) { lone = false; var t = then; then = null; minecraft.setScreen(t); return; } super.onClose(); }
    @Override public boolean isPauseScreen() { return false; }
}
