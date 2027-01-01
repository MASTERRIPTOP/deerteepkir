package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What an app draws with. Everything is drawn and asked anew in every picture: a button is a call that says whether it has just been pressed. */
public final class Ui {
    public static final int INK = 0xFFE4ECE8, DIM = 0xFF8FA09A, BACK = 0xFF141B1D, CARD = 0xFF1E282B, CARD2 = 0xFF283538, RED = 0xFFE8605A, AMBER = 0xFFF0B04A, GREEN = 0xFF4CD08C;
    public GuiGraphics g; public final Font font = Minecraft.getInstance().font;
    /** Where the pointer is, and what has happened since the last picture. */
    public int mx, my; public double dx, dy, wheel; public boolean tap, press, held, right; int downX, downY;
    /** The room of the app. */
    public int x, y, w, h; public boolean live, pda; public float pt;
    public Field focus;
    /** For the tests: every button of the last picture by its words. */
    public static Map<String, int[]> spots = new HashMap<>(), last = new HashMap<>();
    private final Map<String, double[]> rolls = new HashMap<>(); private String rolling;

    public boolean in(int a, int b, int c, int d) { return live && mx >= a && my >= b && mx < a + c && my < b + d && g.containsPointInScissor(mx, my); }
    private boolean began(int a, int b, int c, int d) { return downX >= a && downY >= b && downX < a + c && downY < b + d; }
    /** A finger or the mouse has touched this and let go again. */
    public boolean tapped(int a, int b, int c, int d) { if (tap && in(a, b, c, d) && began(a, b, c, d)) { tap = false; Os.sound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.25f); return true; } return false; }
    /** A finger or the mouse is on this and has not let go yet, even if it has slid aside a little. */
    public boolean pushed(int a, int b, int c, int d) { return live && held && began(a, b, c, d); }
    public void spot(String s, int a, int b, int c, int d) { spots.put(s, new int[]{a + c / 2, b + d / 2}); }

    // ------------------------------------------------------------------ drawing
    public static int mix(int a, int b, float k) { int o = 0; for (int s = 0; s < 32; s += 8) o |= (int) ((a >>> s & 255) + ((b >>> s & 255) - (a >>> s & 255)) * k) << s; return o; }
    public static int fade(int c, int alpha) { return c & 0xFFFFFF | alpha << 24; }
    public void box(int a, int b, int c, int d, int col) { g.fill(a, b, a + c, b + d, col); }
    /** With the corners taken off. */
    public void soft(int a, int b, int c, int d, int col) { if (c < 4 || d < 4) { box(a, b, c, d, col); return; } g.fill(a + 1, b, a + c - 1, b + 1, col); g.fill(a, b + 1, a + c, b + d - 1, col); g.fill(a + 1, b + d - 1, a + c - 1, b + d, col); }
    public void frame(int a, int b, int c, int d, int col) { g.fill(a, b, a + c, b + 1, col); g.fill(a, b + d - 1, a + c, b + d, col); g.fill(a, b + 1, a + 1, b + d - 1, col); g.fill(a + c - 1, b + 1, a + c, b + d - 1, col); }
    /** For the trials, null otherwise: words that had to be cut short, that stick out of the window or stand below its edge. */
    public static java.util.Set<String> odd; private int rolled;
    public void text(String s, int a, int b, int col) { if (odd != null && rolled == 0 && !s.isBlank()) { if (a + font.width(s) > x + w + 2 || a < x - 2) odd.add("out " + s); if (b + 7 > y + h && b < y + h + 60) odd.add("low " + s); } g.drawString(font, s, a, b, col, false); }
    public String cut(String s, int room) { if (font.width(s) <= room) return s; if (odd != null) odd.add("cut " + s + " in " + room); return font.plainSubstrByWidth(s, Math.max(0, room - font.width("…"))) + "…"; }
    public void text(String s, int a, int b, int col, int room) { if (!squeezed(s, a, b, col, room)) text(cut(s, room), a, b, col); }
    public void mid(String s, int a, int b, int c, int col) { if (squeezed(s, a, b, col, c)) return; s = cut(s, c); text(s, a + (c - font.width(s)) / 2, b, col); }
    /** What is only a little too long is written smaller and not cut short: on a phone every name would lose its end. */
    private boolean squeezed(String s, int a, int b, int col, int room) { int wide = font.width(s); if (wide <= room || room < wide * 0.6f) return false; float k = room / (float) wide; g.pose().pushMatrix(); g.pose().translate(a, b + 4 * (1 - k)); g.pose().scale(k, k); g.drawString(font, s, 0, 0, col, false); g.pose().popMatrix(); return true; }
    public void end(String s, int a, int b, int col) { text(s, a - font.width(s), b, col); }
    /** Several lines; how high they were. */
    public int wrap(String s, int a, int b, int room, int col) { List<FormattedCharSequence> l = font.split(Component.literal(s), Math.max(20, room)); for (int i = 0; i < l.size(); i++) g.drawString(font, l.get(i), a, b + i * 10, col, false); return l.size() * 10; }
    public int lines(String s, int room) { return font.split(Component.literal(s), Math.max(20, room)).size(); }
    public void big(String s, int a, int b, float k, int col) { g.pose().pushMatrix(); g.pose().translate(a, b); g.pose().scale(k, k); g.drawString(font, s, 0, 0, col, false); g.pose().popMatrix(); }
    public void image(Identifier id, int a, int b, int c, int d) { g.blit(RenderPipelines.GUI_TEXTURED, id, a, b, 0f, 0f, c, d, c, d); }
    /** As large as it fits, in the middle. */
    public int[] fit(Identifier id, int iw, int ih, int a, int b, int c, int d) { double k = Math.min(c / (double) Math.max(1, iw), d / (double) Math.max(1, ih)); int q = Math.max(1, (int) Math.round(iw * k)), r = Math.max(1, (int) Math.round(ih * k)), x0 = a + (c - q) / 2, y0 = b + (d - r) / 2; image(id, x0, y0, q, r); return new int[]{x0, y0, q, r}; }
    /** Fills the room and lets the rest hang over. */
    public void cover(Identifier id, int iw, int ih, int a, int b, int c, int d) { double k = Math.max(c / (double) Math.max(1, iw), d / (double) Math.max(1, ih)); int q = (int) Math.ceil(iw * k), r = (int) Math.ceil(ih * k); g.enableScissor(a, b, a + c, b + d); image(id, a + (c - q) / 2, b + (d - r) / 2, q, r); g.disableScissor(); }
    public void icon(String n, int a, int b, int s) { image(MonolithF35B.id("textures/os/icon/" + n + ".png"), a, b, s, s); }
    public void item(net.minecraft.world.item.ItemStack i, int a, int b) { if (!i.isEmpty()) g.renderItem(i, a, b); }

    // ------------------------------------------------------------------ things to press
    public boolean button(String s, int a, int b, int c, int d) { return button(s, a, b, c, d, true, false); }
    public boolean button(String s, int a, int b, int c, int d, boolean can, boolean on) {
        boolean over = can && in(a, b, c, d); int acc = Os.accent();
        soft(a, b, c, d, on ? can ? acc : mix(0xFF1A2123, acc, 0.22f) : over ? mix(CARD2, acc, held && began(a, b, c, d) ? 0.55f : 0.28f) : can ? CARD2 : 0xFF1A2123);
        mid(s, a + 2, b + (d - 8) / 2, c - 4, on && can ? 0xFF0C1412 : can ? INK : 0xFF5C6A66); spot(s, a, b, c, d);
        return can && tapped(a, b, c, d);
    }
    /** One of several. */
    public int tabs(String[] n, int on, int a, int b, int c, int d) { int k = c / n.length; for (int i = 0; i < n.length; i++) if (button(n[i], a + i * k, b, k - 1, d, true, i == on)) on = i; return on; }
    public boolean check(String s, boolean on, int a, int b) { int acc = Os.accent(); soft(a, b, 20, 10, on ? acc : 0xFF39474A); soft(a + (on ? 11 : 1), b + 1, 8, 8, 0xFFF0F6F2); text(s, a + 26, b + 1, INK); spot(s, a, b, 20, 10); return tapped(a, b - 2, 28 + font.width(s), 14) != on; }
    /** Something to pull from 0 to 1. */
    public float slide(String key, float v, int a, int b, int c) {
        int acc = Os.accent(); box(a, b + 4, c, 3, 0xFF39474A); box(a, b + 4, (int) (c * v), 3, acc); int k = a + (int) ((c - 6) * v); soft(k, b, 6, 11, 0xFFF0F6F2); spot(key, a, b, c, 11);
        if (live && (held || tap) && began(a - 3, b - 3, c + 6, 17)) { if (tap) tap = false; return Math.max(0, Math.min(1, (mx - a - 3) / (float) (c - 6))); }
        return v;
    }
    /** A list that is longer than its window: wheel or finger. Between this and {@link #rolled} everything is cut to it. */
    public int roll(String key, int a, int b, int c, int d, int all) {
        double[] r = rolls.computeIfAbsent(key, k -> new double[2]); int most = Math.max(0, all - d);
        if (live && press && began(a, b, c, d)) rolling = key;
        if (!held) { if (key.equals(rolling)) rolling = null; } else if (key.equals(rolling)) r[0] -= dy;
        if (in(a, b, c, d) && wheel != 0) { r[0] -= wheel * 26; wheel = 0; }
        if (r[1] > 0 && all > r[1] && r[0] >= r[1] - d - 3 && key.endsWith("!")) r[0] = most;                           // "!": stays at the end when something is added there
        if (r[1] == 0 && key.endsWith("!")) r[0] = most;
        r[1] = all; r[0] = Math.max(0, Math.min(most, r[0]));
        if (most > 0) { int len = Math.max(12, d * d / all); box(a + c - 2, b + (int) ((d - len) * r[0] / most), 2, len, 0x80A8BCB4); }
        g.enableScissor(a, b, a + c, b + d); rolled++; return (int) r[0];
    }
    public void rolled() { g.disableScissor(); rolled = Math.max(0, rolled - 1); }
    public void rollTo(String key, int v) { rolls.computeIfAbsent(key, k -> new double[2])[0] = v; }

    // ------------------------------------------------------------------ writing
    /** A line to write in; lives as long as the app does. */
    public static final class Field {
        final EditBox e = new EditBox(Minecraft.getInstance().font, 0, 0, 100, 12, Component.empty()); public boolean enter;
        public Field(String hint, int most) { e.setMaxLength(most); e.setBordered(false); e.setHint(Component.literal(hint).withColor(0xFF6F807A)); e.setTextColor(INK); e.setTextShadow(false); }
        public String get() { return e.getValue(); }
        public void set(String s) { e.setValue(s); e.moveCursorToEnd(false); }
        /** Written by the program and not by a hand: it is shown from its beginning. */
        public void put(String s) { e.setValue(s); e.moveCursorToStart(false); }
        public boolean key(KeyEvent k) { if (k.key() == 257 || k.key() == 335) { enter = true; return true; } return e.keyPressed(k); }
    }
    /** True when the writer has finished the line. */
    public boolean field(Field f, int a, int b, int c, int d) {
        boolean on = focus == f; soft(a, b, c, d, 0xFF0E1415); frame(a, b, c, d, on ? Os.accent() : 0xFF35444A);
        if (tapped(a, b, c, d)) { focus = f; f.e.onClick(new net.minecraft.client.input.MouseButtonEvent(mx, my, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false); }
        f.e.setX(a + 4); f.e.setY(b + (d - 8) / 2); f.e.setWidth(c - 8); f.e.setFocused(focus == f); f.e.render(g, mx, my, pt); spot("#" + System.identityHashCode(f), a, b, c, d);
        boolean e = f.enter; f.enter = false; return e;
    }
}
