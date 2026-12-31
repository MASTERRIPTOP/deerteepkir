package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.war.Story;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * The words of a chapter. On his feet a man sees them as a film: the eye goes round him, one picture to a line, and who speaks stands beside the words. In a machine nobody takes
 * the controls away: there they come over the radio, in a corner of the screen.
 */
public final class StoryScene extends Screen {
    /** Read by CameraMixin. */
    public static StoryScene now;
    private record Film(int chapter, boolean after, boolean radio) { Story.Line[] lines() { Story.Chapter c = Story.ALL[chapter]; return after ? c.after() : c.before(); } }
    private static final Deque<Film> NEXT = new ArrayDeque<>(); private static int waits;
    /** Over the radio. */
    private static Film air; private static int airLine, airTick;
    private static final double[][] EYES = {{152, 3.1, 1.75, 1.55}, {-28, 2.3, 1.62, 1.5}, {214, 4.6, 0.7, 1.5}, {96, 3.4, 2.5, 1.35}, {-62, 2.7, 1.2, 1.55}, {180, 6.4, 3.4, 1.1}};

    private final Film film; private final boolean title; private int line, tick, all; private boolean hid; private final float yaw0; public Vec3 eye; public float yaw, pitch;

    public static void wire() { ClientTickEvents.END_CLIENT_TICK.register(StoryScene::step); HudElementRegistry.addLast(MonolithF35B.id("story_hud"), (g, dt) -> hud(g)); }
    public static void leave() { NEXT.clear(); air = null; waits = 0; }
    /** From the server. */
    public static void play(CompoundTag t) { int c = t.getIntOr("c", 0); if (c >= 0 && c < Story.ALL.length) { NEXT.add(new Film(c, t.getBooleanOr("after", false), t.getBooleanOr("air", false))); waits = 0; } }

    private static void step(Minecraft mc) {
        if (mc.level == null || mc.player == null) return; if (now != null) return;
        if (air != null) { Story.Line[] l = air.lines(); if (mc.isPaused()) return; airTick++; if (airTick == 2) blip(l[airLine].who(), true); if (airTick > time(l[airLine])) { airTick = 0; if (++airLine >= l.length) { air = null; Os.send("scene.done"); } } return; }
        if (NEXT.isEmpty()) return; waits++; if (NEXT.peek().radio) { air = NEXT.poll(); airLine = airTick = 0; waits = 0; return; } boolean busy = mc.player.getVehicle() != null || mc.player.isDeadOrDying() || !(mc.screen == null || mc.screen instanceof com.monolith.f35b.client.os.OsScreen) || Scene.now != null || SceneScreen.now != null || KillCam.now != null || DroneClient.drone != null;
        if (!busy && waits > 6) { mc.setScreen(new StoryScene(NEXT.poll())); waits = 0; } else if (busy && waits > 50) { air = NEXT.poll(); airLine = airTick = 0; waits = 0; }
    }
    /** For the trials: what is on the air. */
    public static int radio() { return air == null ? -1 : airLine; }

    private StoryScene(Film f) { super(Component.literal("story")); film = f; title = !f.after; yaw0 = Minecraft.getInstance().player.getYRot(); look(0); }
    private static String text(Story.Line l) { return Os.L(l.ru(), l.en()); }
    private static String who(Story.Line l) { return switch (l.who()) { case "Сойка" -> Os.L("Сойка", "Jay"); case "Дед" -> Os.L("Дед", "The old man"); case "Фантом" -> Os.L("Фантом", "Phantom"); default -> Os.L("РИП", "RIP"); }; }
    private static String face(Story.Line l) { return switch (l.who()) { case "Сойка" -> "jay"; case "Дед" -> "old"; case "Фантом" -> "foe"; default -> "rip"; }; }
    private static int hue(Story.Line l) { return switch (l.who()) { case "Сойка" -> 0xFF7CB4FF; case "Дед" -> 0xFFFFC46A; case "Фантом" -> 0xFFFF5A4C; default -> 0xFFF6C24E; }; }
    private static int typed(Story.Line l) { return (int) Math.ceil(text(l).length() / Story.PACE); }
    private static int time(Story.Line l) { return Story.ticks(text(l)); }
    private static void blip(String who, boolean first) { float p = who.equals("Сойка") ? 1.5f : who.equals("Дед") ? 0.75f : who.equals("Фантом") ? 0.5f : 1f; Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(first ? SoundEvents.NOTE_BLOCK_BIT.value() : SoundEvents.NOTE_BLOCK_HAT.value(), p * (first ? 1.3f : 0.9f), first ? 0.28f : 0.10f)); }

    /** Called for every picture. */
    public void look(float pt) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null) return; Vec3 p = mc.player.getPosition(pt); double[] e = EYES[(line + film.chapter * 2 + (film.after ? 3 : 0)) % EYES.length]; float s = tick + pt; double a = Math.toRadians(yaw0 + e[0] + s * 0.10), far = e[1] - Math.min(0.5, s * 0.004);
        Vec3 on = p.add(0, e[3], 0); eye = p.add(-Math.sin(a) * far, e[2], Math.cos(a) * far);
        if (mc.level != null) { var h = mc.level.clip(new ClipContext(on, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player)); if (h.getType() != HitResult.Type.MISS) eye = h.getLocation().add(on.subtract(eye).normalize().scale(0.3)); }
        Vec3 v = on.subtract(eye); yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)); pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.hypot(v.x, v.z)));
    }
    @Override protected void init() { if (now == null) hid = minecraft.options.hideGui; now = this; minecraft.options.hideGui = true; }
    @Override public void removed() { now = null; minecraft.options.hideGui = hid; Os.send("scene.done"); }
    @Override public void tick() {
        Story.Line[] l = film.lines(); if (minecraft.level == null || minecraft.player == null || minecraft.player.isDeadOrDying()) { onClose(); return; } all++; if (title && all < 60) { if (all == 2) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_BLOCK, 0.6f, 0.5f)); return; }
        tick++; if (tick == 1) blip(l[line].who(), true); else if (tick < typed(l[line]) && tick % 3 == 0) blip(l[line].who(), false); if (tick > time(l[line])) next();
    }
    private void next() { Story.Line[] l = film.lines(); if (title && all < 60) { all = 60; return; } if (tick < typed(l[line])) { tick = typed(l[line]); return; } tick = 0; if (++line >= l.length) { line = l.length - 1; onClose(); } }

    private static void say(GuiGraphics g, Font f, Story.Line l, float s, int x, int y, int w, float k) {
        int a = (int) (255 * k) << 24, p = 48; g.fill(x, y, x + w, y + p + 8, (int) (215 * k) << 24 | 0x0A1012); g.fill(x, y, x + 2, y + p + 8, a | hue(l) & 0xFFFFFF); g.pose().pushMatrix(); g.pose().translate(x + 6, y + 4); g.pose().scale(2f, 2f); g.blit(RenderPipelines.GUI_TEXTURED, MonolithF35B.id("textures/os/story/" + face(l) + ".png"), 0, 0, 0f, 0f, 24, 24, 24, 24, a | 0xFFFFFF); g.pose().popMatrix();
        g.drawString(f, who(l), x + p + 13, y + 6, a | hue(l) & 0xFFFFFF); boolean talks = s < typed(l); for (int i = 0; i < 5; i++) { int h = talks ? 2 + (int) (Math.abs(Mth.sin(s * 0.9f + i * 1.7f)) * 6) : 1; g.fill(x + p + 18 + f.width(who(l)) + i * 3, y + 13 - h, x + p + 20 + f.width(who(l)) + i * 3, y + 13, a | hue(l) & 0xFFFFFF); }
        String t = text(l); int n = Mth.clamp((int) (s * Story.PACE), 0, t.length()); List<net.minecraft.util.FormattedCharSequence> rows = f.split(Component.literal(t), w - p - 20); int left = n, yy = y + 19;
        for (var r : rows) { StringBuilder b = new StringBuilder(); r.accept((i, st, cp) -> { b.appendCodePoint(cp); return true; }); String q = b.toString(); if (left <= 0) break; g.drawString(f, q.substring(0, Math.min(q.length(), left)), x + p + 13, yy, a | 0xF2F6F4); left -= q.length() + 1; yy += 11; }
    }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { }
    @Override public void render(GuiGraphics g, int mx, int my, float pt) {
        float q = all + pt, in = Math.min(1, q / 8f); int h = (int) (Math.max(18, height / 11f) * in); g.fill(0, 0, width, h, 0xFF000000); g.fill(0, height - h, width, height, 0xFF000000); Story.Chapter c = Story.ALL[film.chapter]; Story.Line[] l = film.lines();
        if (title && all < 60) {
            float k = Mth.clamp(Math.min(q / 9f, (60 - q) / 8f), 0, 1); int a = Math.max(5, (int) (255 * k)) << 24; String s = Os.L("ГЛАВА ", "CHAPTER ") + (film.chapter + 1), n = Os.L(c.ru(), c.en()); float big = Math.min(3.4f, width * 0.7f / font.width(n)); double zoom = 1.04 + q * 0.0011; int pw = (int) Math.ceil(width * zoom), ph = pw / 3, top = height / 2 - ph / 2 - 6; g.fill(0, 0, width, height, 0xFF000000); g.enableScissor(0, height / 2 - width / 6 - 6, width, height / 2 + width / 6 - 6); g.blit(RenderPipelines.GUI_TEXTURED, MonolithF35B.id("textures/os/story/chapter_" + (film.chapter + 1) + ".png"), (width - pw) / 2, top, 0f, 0f, pw, ph, 240, 80, 240, 80, a | 0xFFFFFF);
            int foot = height / 2 + width / 6 - 6; g.fillGradient(0, foot - 74, width, foot, 0x00000000, (int) (225 * k) << 24); g.disableScissor(); int y = foot - 46;
            g.drawCenteredString(font, s, width / 2, y - 6, a | 0xFFB03A); g.pose().pushMatrix(); g.pose().translate(width / 2f, y + 8); g.pose().scale(big, big); g.drawString(font, n, -font.width(n) / 2, 0, a | 0xFFFFFF); g.pose().popMatrix(); return;
        }
        int w = Math.min(width - 16, 330), x = (width - w) / 2, y = height - Math.max(h, 10) - 62; float s = tick + pt; say(g, font, l[line], s, x, y, w, Math.min(1, s / 4f)); for (int i = 0; i < l.length; i++) g.fill(x + w - 8 - (l.length - i) * 7, y + 5, x + w - 4 - (l.length - i) * 7, y + 7, i <= line ? 0xFFF6C24E : 0xFF3A4A4C);
        String t = Os.L("Пропустить", "Skip"); int sw = font.width(t) + 12; boolean over = mx > width - sw - 6 && my < 22; g.fill(width - sw - 6, 4, width - 6, 20, over ? 0xC03A4A4C : 0x90182024); g.drawString(font, t, width - sw, 8, 0xFFE8F0EC);
    }
    private static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); if (air == null || mc.player == null || mc.options.hideGui) return; Story.Line l = air.lines()[airLine]; float s = airTick + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true); int w = Math.min(250, g.guiWidth() / 2); say(g, mc.font, l, s, (g.guiWidth() - w) / 2, 30, w, Math.min(1, Math.min(s / 4f, (time(l) + 1 - s) / 6f)));
    }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (e.x() > width - font.width(Os.L("Пропустить", "Skip")) - 18 && e.y() < 24) onClose(); else if (all > 8) next(); return true; }
    @Override public boolean keyPressed(KeyEvent e) { if (e.key() == 256) onClose(); else if (all > 8) next(); return true; }
    @Override public void onClose() { if (minecraft.screen == this) minecraft.setScreen(null); }
    @Override public boolean isPauseScreen() { return false; }
}
