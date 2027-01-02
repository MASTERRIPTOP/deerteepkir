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

/**
 * Looks out of a camera: one on a wall, one on a vehicle, one on a tripod. The eye of the game goes there, the player stays where he is, and is in the
 * picture himself if he stands before it. Photographs and films are taken out of it; a film goes on after the picture is put away.
 */
public final class CamScreen extends Screen {
    /** Read by CameraMixin. */
    public static CamScreen now;
    private CompoundTag cam; private final Screen back; public Vec3 eye = Vec3.ZERO; public float yaw, pitch; private int tick; private boolean tripod, shoot; private long flash;
    long id() { return cam.getLongOr("id", 0); }
    /** On a vehicle: it has no place of its own to film from once its picture is put away. */
    boolean rides() { return ride != null; }
    /** A tripod turns all the way round: its lens is always before its head. */
    private void stand() { double a = Math.toRadians(yaw); eye = new Vec3(cam.getIntOr("x", 0) + 0.5 - Math.sin(a) * 0.3, cam.getIntOr("y", 0) + 1.53, cam.getIntOr("z", 0) + 0.5 + Math.cos(a) * 0.3); cam.putFloat("ay", yaw); cam.putFloat("ap", pitch); }
    static void open(CompoundTag c) { Minecraft mc = Minecraft.getInstance(); mc.setScreen(new CamScreen(c, mc.screen)); }
    private CamScreen(CompoundTag c, Screen back) { super(Component.literal("camera")); this.back = back; take(c); }
    private net.minecraft.world.entity.Entity ride; private float turn, zoom = 1; private static boolean night;
    public static float zoom() { return now == null ? 1 : now.zoom; }
    /** Called for every picture: a camera on a vehicle goes along with it. */
    public void follow(float pt) { if (ride == null) return; double h = ride.getBbHeight(), back = 0; float r = net.minecraft.util.Mth.rotLerp(pt, ride.yRotO, ride.getYRot()); eye = ride.getPosition(pt).add(0, h + 0.6, back); yaw = r + turn; }
    private void take(CompoundTag c) { if (cam != null) keep(); cam = c; beam = false; turn = 0; zoom = 1; tripod = c.getBooleanOr("t", false); ride = c.contains("ent") ? AppsNet.Cams.entity(c.getStringOr("ent", "")) : null; if (ride != null) { yaw = ride.getYRot(); pitch = 8; follow(1); return; } float r = c.getFloatOr("r", 0); if (tripod) { yaw = c.getFloatOr("ay", r); pitch = c.getFloatOr("ap", 0); stand(); return; } double a = Math.toRadians(r); eye = new Vec3(c.getIntOr("x", 0) + 0.5 - Math.sin(a) * 0.42, c.getIntOr("y", 0) + 0.62, c.getIntOr("z", 0) + 0.5 + Math.cos(a) * 0.42); yaw = c.getFloatOr("ay", r); pitch = c.getFloatOr("ap", 12); }
    /** It stays as it was turned: the next to look through it sees the same. */
    private void keep() { if (ride != null || tripod) return; float r = cam.getFloatOr("r", 0); if (Math.abs(Mth.wrapDegrees(yaw - cam.getFloatOr("ay", r))) + Math.abs(pitch - cam.getFloatOr("ap", 12)) < 0.3f) return; cam.putFloat("ay", yaw); cam.putFloat("ap", pitch); CompoundTag t = new CompoundTag(); t.putLong("id", id()); t.putFloat("yaw", yaw); t.putFloat("pitch", pitch); Os.send("cam.turn", t); }
    private boolean hid;
    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { keep(); Shots.aimed(this); boolean on = Shots.filming() && Shots.from() == id() && !rides(); now = null; dark(false); minecraft.options.hideGui = hid; if (on) Os.note(Os.L("Камера снимает дальше сама: можно войти в кадр. Остановить: открой её картинку и нажми «Стоп»", "The camera films on by itself: walk into the shot. To stop: open its picture and press Stop")); }
    /** Night vision on this side alone: nobody else knows of it. */
    private void dark(boolean on) { var p = minecraft.player; if (p == null) return; if (on) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, true, false)); else if (lit) p.removeEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION); lit = on; }
    private boolean lit;
    /** The searchlights near this camera go where it looks: switched by the lamp key, told to the server when it turns. */
    private boolean beam; private float saidYaw, saidPitch; private int saidAt;
    private void shine(boolean first) { if (ride != null) return; saidYaw = yaw; saidPitch = pitch; saidAt = tick; CompoundTag t = new CompoundTag(); t.putLong("id", id()); t.putBoolean("on", beam); t.putBoolean("first", first); t.putFloat("yaw", yaw); t.putFloat("pitch", pitch); Os.send("cam.light", t); }
    @Override public void tick() { tick++; if (beam && tick - saidAt >= 3 && Math.abs(Mth.wrapDegrees(yaw - saidYaw)) + Math.abs(pitch - saidPitch) > 0.4f) shine(false); if (night && !lit && !minecraft.player.hasEffect(net.minecraft.world.effect.MobEffects.NIGHT_VISION) || lit && tick % 100 == 0) dark(true); if (!night && lit) dark(false); if (minecraft.player == null || !minecraft.player.isAlive() || !AppsNet.Cams.near(cam)) onClose(); }
    private void next(int d) { List<CompoundTag> l = AppsNet.Cams.eyes().stream().filter(AppsNet.Cams::near).toList(); if (l.isEmpty()) return; int i = 0; for (int k = 0; k < l.size(); k++) if (l.get(k).getLongOr("id", 0) == cam.getLongOr("id", 0)) i = k; take(l.get(Math.floorMod(i + d, l.size()))); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (shoot) { shoot = false; flash = System.currentTimeMillis(); Os.sound(com.monolith.f35b.MonolithF35B.SND_OS_SHUTTER, 0.8f); Shots.photo(AppsMedia.Finder::keep); }
        java.util.function.Consumer<com.mojang.blaze3d.platform.NativeImage> plain = Shots.plain();
        if (plain != null) { net.minecraft.client.Screenshot.takeScreenshot(minecraft.getMainRenderTarget(), plain); return; }     // the world is drawn by now, the glass over it is not
        Shots.frame(minecraft);
        for (int y = 0; y < height; y += 3) g.fill(0, y, width, y + 1, 0x16000000); g.fill(0, 0, width, 16, 0x90000000); g.fill(0, height - 18, width, height, 0x90000000);
        if (night) g.fill(0, 16, width, height - 18, 0x2430E070); boolean rec = Shots.filming(); int kx = width - 26, ky = height / 2 - 62 - 10; String[] kn = {"+", "×" + (zoom == (int) zoom ? "" + (int) zoom : "" + zoom), "−", Os.L("Ночь", "Night"), Os.L("Фото", "Photo"), rec ? Os.L("Стоп", "Stop") : Os.L("Видео", "Film"), Os.L("Свет", "Light")};
        for (int i = 0; i < (ride != null ? 6 : 7); i++) { g.fill(kx - 18, ky + i * 21, kx + 20, ky + i * 21 + 19, i == 3 && night || i == 6 && beam ? 0xC030A060 : i == 5 && rec ? 0xD0C02A20 : 0x90000000); g.drawCenteredString(font, kn[i], kx + 1, ky + i * 21 + 6, 0xFFF0F4F0); }
        if (rec) { if (tick / 10 % 2 == 0) g.fill(6, 5, 12, 11, 0xFFFF5040); int sec = Shots.seconds(); g.drawString(font, "REC " + sec / 60 + ":" + (sec % 60 < 10 ? "0" : "") + sec % 60 + "  " + cam.getStringOr("n", ""), 16, 4, 0xFFF0F4F0); } else { g.fill(6, 5, 12, 11, 0xFF58D070); g.drawString(font, cam.getStringOr("n", ""), 16, 4, 0xFFF0F4F0); } long t = minecraft.level.getDayTime() % 24000; String s = String.format("%02d:%02d   %d / %d / %d", (int) ((t / 1000 + 6) % 24), (int) (t % 1000 * 60 / 1000), cam.getIntOr("x", 0), cam.getIntOr("y", 0), cam.getIntOr("z", 0)); g.drawString(font, s, width - 6 - font.width(s), 4, 0xFFF0F4F0);
        int c = 0x90FFFFFF, x = width / 2, y = height / 2; g.fill(x - 8, y, x - 3, y + 1, c); g.fill(x + 4, y, x + 9, y + 1, c); g.fill(x, y - 8, x + 1, y - 3, c); g.fill(x, y + 4, x + 1, y + 9, c);
        long fl = System.currentTimeMillis() - flash; if (fl < 220) g.fill(0, 0, width, height, Ui.fade(0xFFFFFF, (int) (200 * (1 - fl / 220f))));
        g.drawString(font, "‹ " + Os.L("Назад", "Back"), 8, height - 13, 0xFFF0F4F0); g.drawCenteredString(font, Os.L("Потяни, чтобы повернуть", "Drag to turn"), x, height - 13, 0xB0F0F4F0); s = Os.L("Следующая ›", "Next ›"); g.drawString(font, s, width - 8 - font.width(s), height - 13, 0xFFF0F4F0);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (e.y() > height - 20) { if (e.x() < 70) onClose(); else if (e.x() > width - 90) next(1); return true; } double y = e.y() - (height / 2.0 - 72); if (e.x() > width - 46 && y >= 0 && y < 147) { int i = (int) (y / 21); if (i == 0) zoom = Math.min(8, zoom + 1); else if (i == 2) zoom = Math.max(1, zoom - 1); else if (i == 3) night = !night; else if (i == 4) shoot = true; else if (i == 5) Shots.film(!Shots.filming(), this); else if (i == 6 && ride == null) { beam = !beam; shine(true); } } return true; }
    @Override public boolean mouseScrolled(double x, double y, double a, double b) { zoom = Mth.clamp(zoom + (float) Math.signum(b), 1, 8); return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { dx /= zoom; dy /= zoom; if (ride != null) { turn -= (float) dx * 0.35f; pitch = Mth.clamp(pitch - (float) dy * 0.35f, -40, 80); return true; } if (tripod) { yaw = Mth.wrapDegrees(yaw - (float) dx * 0.35f); pitch = Mth.clamp(pitch - (float) dy * 0.35f, -55, 65); stand(); Shots.aimed(this); return true; } float r = cam.getFloatOr("r", 0); yaw = r + Mth.clamp(yaw - (float) dx * 0.35f - r, -80, 80); pitch = Mth.clamp(pitch - (float) dy * 0.35f, -30, 70); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 256) { onClose(); return true; } if (e.key() == 32 || e.key() == 257) { shoot = true; return true; } if (e.key() == 262 || e.key() == 263) next(e.key() == 262 ? 1 : -1); return true; }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
