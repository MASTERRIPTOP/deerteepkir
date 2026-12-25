package com.monolith.f35b.client.os;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A small window drawn with {@link Ui}: gathers what the hand does and hands it over once in every picture. */
public abstract class UiScreen extends Screen {
    protected final Ui u = new Ui(); private boolean tap, press, held, right; private double px, py, moved, wheel, dx, dy; private int downX, downY;
    protected UiScreen(String n) { super(Component.literal(n)); }
    protected abstract void paint(Ui u);
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x70060A0A); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); Ui.last = Ui.spots; Ui.spots = new java.util.HashMap<>(); boolean q = tap || press || held;
        u.g = g; u.pt = pt; u.mx = q ? (int) px : mx; u.my = q ? (int) py : my; u.tap = tap; u.press = press; u.held = held; u.right = right; u.wheel = wheel; u.dx = dx; u.dy = dy; u.downX = downX; u.downY = downY; u.live = true; tap = press = false; wheel = dx = dy = 0; paint(u);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { px = e.x(); py = e.y(); downX = (int) px; downY = (int) py; moved = 0; press = held = true; right = e.button() == 1; u.focus = null; return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { px = e.x(); py = e.y(); moved += Math.abs(a) + Math.abs(b); if (moved > 3) { dx += a; dy += b; } return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { px = e.x(); py = e.y(); held = false; tap = moved < 5; return true; }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { wheel += b; return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 256) { if (u.focus != null) u.focus = null; else onClose(); return true; } if (u.focus != null) { u.focus.key(e); return true; } return typed(e); }
    protected boolean typed(KeyEvent e) { return false; }
    @Override public boolean charTyped(CharacterEvent e) { if (u.focus == null) return false; u.focus.e.setFocused(true); return u.focus.e.charTyped(e); }
    @Override public boolean isPauseScreen() { return false; }
}
