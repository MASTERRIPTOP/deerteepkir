package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Looks out of a camera on the wall; the eye of the game goes there, the player stays where he is. */
public final class CamScreen extends Screen {
    /** Read by CameraMixin. */
    public static CamScreen now;
    private CompoundTag cam; private final Screen back; public Vec3 eye = Vec3.ZERO; public float yaw, pitch; private int tick;
    static void open(CompoundTag c) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new CamScreen(c, mc.screen)); }
    private CamScreen(CompoundTag c, Screen back) { super(Component.literal("camera")); this.back = back; take(c); }
    private void take(CompoundTag c) { cam = c; float r = c.getFloatOr("r", 0); double a = Math.toRadians(r); eye = new Vec3(c.getIntOr("x", 0) + 0.5 - Math.sin(a) * 0.42, c.getIntOr("y", 0) + 0.62, c.getIntOr("z", 0) + 0.5 + Math.cos(a) * 0.42); yaw = r; pitch = 12; }
    private boolean hid;
    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { now = null; minecraft.options.hideGui = hid; }
    @Override public void tick() { tick++; if (minecraft.player == null || !minecraft.player.isAlive() || !AppsNet.Cams.near(cam)) onClose(); }
    private void next(int d) { List<CompoundTag> l = Os.cams.stream().filter(AppsNet.Cams::near).toList(); if (l.isEmpty()) return; int i = 0; for (int k = 0; k < l.size(); k++) if (l.get(k).getLongOr("id", 0) == cam.getLongOr("id", 0)) i = k; take(l.get(Math.floorMod(i + d, l.size()))); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        for (int y = 0; y < height; y += 3) g.fill(0, y, width, y + 1, 0x16000000); g.fill(0, 0, width, 16, 0x90000000); g.fill(0, height - 18, width, height, 0x90000000);
        if (tick / 10 % 2 == 0) g.fill(6, 5, 12, 11, 0xFFFF5040); g.drawString(font, "REC  " + cam.getStringOr("n", ""), 16, 4, 0xFFF0F4F0); long t = minecraft.level.getDayTime() % 24000; String s = String.format("%02d:%02d   %d / %d / %d", (int) ((t / 1000 + 6) % 24), (int) (t % 1000 * 60 / 1000), cam.getIntOr("x", 0), cam.getIntOr("y", 0), cam.getIntOr("z", 0)); g.drawString(font, s, width - 6 - font.width(s), 4, 0xFFF0F4F0);
        int c = 0x90FFFFFF, x = width / 2, y = height / 2; g.fill(x - 8, y, x - 3, y + 1, c); g.fill(x + 4, y, x + 9, y + 1, c); g.fill(x, y - 8, x + 1, y - 3, c); g.fill(x, y + 4, x + 1, y + 9, c);
        g.drawString(font, "‹ " + Os.L("Назад", "Back"), 8, height - 13, 0xFFF0F4F0); g.drawCenteredString(font, Os.L("Потяни, чтобы повернуть", "Drag to turn"), x, height - 13, 0xB0F0F4F0); s = Os.L("Следующая ›", "Next ›"); g.drawString(font, s, width - 8 - font.width(s), height - 13, 0xFFF0F4F0);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (e.y() > height - 20) { if (e.x() < 70) onClose(); else if (e.x() > width - 90) next(1); } return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { float r = cam.getFloatOr("r", 0); yaw = r + Mth.clamp(yaw - (float) dx * 0.35f - r, -80, 80); pitch = Mth.clamp(pitch - (float) dy * 0.35f, -30, 70); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 256) { onClose(); return true; } if (e.key() == 262 || e.key() == 263) next(e.key() == 262 ? 1 : -1); return true; }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
