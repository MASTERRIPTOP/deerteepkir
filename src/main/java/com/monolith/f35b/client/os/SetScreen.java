package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.List;

/** The knobs of a radio or a wall of screens in the world; everybody around hears what is chosen. */
public final class SetScreen extends Screen {
    private final BlockPos at; private final boolean tv; private final Ui u = new Ui(); private boolean tap, press, held; private double px, py, moved, wheel, dy; private int downX, downY;
    private String station; private boolean on; private float volume; private boolean dirty; private int tick;
    public SetScreen(OsBlocks.Caster c) {
        super(Component.literal("set")); tv = c.tv(); at = tv ? c.root() : c.getBlockPos(); OsBlocks.Caster r = Minecraft.getInstance().level.getBlockEntity(at) instanceof OsBlocks.Caster q ? q : c; station = r.station; on = r.on; volume = r.volume; Os.send("stations");
    }
    private void send() { dirty = false; Os.send("cast", "pos", at.asLong(), "s", station, "on", on, "v", volume); }
    @Override public void tick() { if (++tick % 6 == 0 && dirty) send(); var p = minecraft.player; if (p == null || !p.isAlive() || !at.closerToCenterThan(p.position(), 14)) onClose(); }
    @Override public void onClose() { if (dirty) send(); super.onClose(); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0x60060A0A); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt); Ui.last = Ui.spots; Ui.spots = new java.util.HashMap<>(); u.g = g; u.pt = pt; boolean q = tap || press || held; u.mx = q ? (int) px : mx; u.my = q ? (int) py : my; u.tap = tap; u.press = press; u.held = held; u.wheel = wheel; u.dy = dy; u.downX = downX; u.downY = downY; u.live = true; tap = press = false; wheel = dy = 0;
        int w = Math.min(230, width - 8), h = Math.min(168, height - 8), x = (width - w) / 2, y = (height - h) / 2; u.soft(x - 2, y - 2, w + 4, h + 4, tv ? 0xFF3A4246 : 0xFF5A6844); u.soft(x, y, w, h, Ui.BACK); u.icon(tv ? "tv" : "radio", x + 6, y + 5, 20); u.text(tv ? Os.L("Экран", "Screen") : Os.L("Радиостанция", "Radio set"), x + 32, y + 6, Ui.INK); Media.Station st = Os.station(station); u.text(st == null ? Os.L("ничего не выбрано", "nothing chosen") : Os.name(st), x + 32, y + 17, on ? Os.accent() : Ui.DIM, w - 110);
        if (u.button(on ? Os.L("Выключить", "Off") : Os.L("Включить", "On"), x + w - 70, y + 7, 64, 16, true, on)) { if (st == null) for (Media.Station s : Os.stations) if (s.tv() == tv) { station = s.id(); break; } on = !on; send(); }
        List<Media.Station> l = Os.stations.stream().filter(s -> s.tv() == tv).toList(); int o = u.roll("l", x + 4, y + 32, w - 8, h - 54, l.size() * 16), yy = y + 32 - o;
        for (Media.Station s : l) { boolean me = s.id().equals(station); if (me) u.box(x + 4, yy, w - 12, 15, 0xFF22312F); else if (u.in(x + 4, yy, w - 12, 15)) u.box(x + 4, yy, w - 12, 15, 0xFF1C2527); u.text(tv ? "" + (l.indexOf(s) + 1) : String.format(java.util.Locale.ROOT, "%.1f", s.freq()), x + 9, yy + 4, Ui.AMBER); u.text(Os.name(s), x + (tv ? 28 : 44), yy + 4, Ui.INK, w - 60); u.spot("set:" + s.id(), x + 4, yy, w - 12, 15); if (u.tapped(x + 4, yy, w - 12, 15)) { station = s.id(); on = true; send(); } yy += 16; } u.rolled(); if (l.isEmpty()) u.mid(Os.L("Станций пока нет", "No stations yet"), x, y + h / 2, w, Ui.DIM);
        u.text(Os.L("Громкость", "Volume"), x + 8, y + h - 15, Ui.DIM); float v = u.slide("v", volume, x + 70, y + h - 17, w - 82); if (v != volume) { volume = v; dirty = true; }
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { px = e.x(); py = e.y(); downX = (int) px; downY = (int) py; moved = 0; press = held = true; return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double a, double b) { px = e.x(); py = e.y(); moved += Math.abs(a) + Math.abs(b); if (moved > 3) dy += b; return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { px = e.x(); py = e.y(); held = false; tap = moved < 5; return true; }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { wheel += b; return true; }
    @Override public boolean isPauseScreen() { return false; }
}
