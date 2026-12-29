package com.monolith.f35b.client.suit;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Camo;
import com.monolith.f35b.suit.Hide;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Look;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/** The paint shop for what one is driving: a strip along the lower edge, the vehicle itself is the picture. Three boards: flag, ready camouflage, one's own. */
public class PaintScreen extends Screen {
    /** As many rows of cells as the ready camouflages need, and one cell more for the own one; the strip is as high for all three boards, so that nothing jumps under the finger. */
    private static final int W = 384, CELL = 18, HIGH = 13, SW = 28, SH = 18, ROWS = Math.max(4, (Camo.NAMES.size() + 11) / 11), H = 39 + ROWS * HIGH;
    public static final int FLAG = 0, CAMO = 1, OWN = 2;
    /** Paint in tins: light, middle, dark, and a row of signal paint for those who want to be seen. */
    private static final int[] TINS = {0xd8dad6, 0xb8babb, 0xcab896, 0xb8a278, 0x8c8a5a, 0x6b833c, 0x93a7b4, 0x6e93b2, 0xd0512c, 0xeacf78, 0xe07a9a,
            0x878b8d, 0x565b5e, 0x927d58, 0x7a5f3c, 0x6c6b41, 0x48602e, 0x62788a, 0x40658c, 0xa02c22, 0xc69f33, 0x7b4fa0,
            0x2d3033, 0x1a1b1c, 0x5e4431, 0x3e2d20, 0x45492c, 0x28381f, 0x3f5464, 0x243850, 0x5a1c18, 0x6d5116, 0x27a6c8,
            0xf4f5f2, 0x0c0d0e, 0xf08a1c, 0xf4d21f, 0x9bd61f, 0x1faa4b, 0x21c7c0, 0x2a5fd8, 0xe0281e, 0xe8479a, 0x8a3fd0};
    private static int tab = CAMO, slot;
    private final Entity v;
    private final CameraType before;
    private final boolean gui, still;
    private final float yaw, pitch;
    private int age, due;
    /** The view as it was, given back a few ticks after closing: a tank turns the head of its driver itself when the camera changes, and must be done with that first. */
    private static int wait; private static float yawBack, pitchBack;
    static void after(net.minecraft.client.player.LocalPlayer p) { if (wait > 0 && --wait == 0 && p.isPassenger()) { p.setYRot(yawBack); p.setXRot(pitchBack); } }
    private String flag, camo;
    private float[][] ground;

    public PaintScreen(Entity v) {
        super(t("paint")); this.v = v; Livery l = v.getAttachedOrElse(Livery.TYPE, new Livery("", "")); flag = l.flag(); camo = l.camo();
        var o = Minecraft.getInstance().options; before = o.getCameraType(); o.setCameraType(CameraType.THIRD_PERSON_BACK); gui = o.hideGui; o.hideGui = true;                       // no instruments over the picture
        var p = Minecraft.getInstance().player; yaw = p.getYRot(); pitch = p.getXRot(); still = v.position().distanceToSqr(v.xo, v.yo, v.zo) < 1e-4;
        wait = 0; ground = Hide.around(v.level(), v);
    }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }
    /** Seen at once on this screen; the server hears of it when the finger has come to rest. */
    public void choose(String f, String c) {
        flag = f; camo = c; v.setAttached(Livery.TYPE, new Livery(f, c)); due = 7; if (Camo.isOwn(c) && !c.equals(own)) { own = c; keep(); } rebuildWidgets();
    }
    /** The same for everything that belongs to the player. */
    public void all() { due = 0; send(tab == FLAG ? 1 : 2); }
    private void send(int all) { ClientPlayNetworking.send(new ModNetwork.PaintPick(v.getId(), flag, camo, all)); }
    public void board(int n) { tab = n; rebuildWidgets(); }

    // ------------------------------------------------------------------ the own one
    private static String own; private static final Path KEPT = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("monolith_f35b_camo.txt");
    private static String own() { if (own == null) { try { own = Files.readString(KEPT).trim(); } catch (Exception e) { own = ""; } if (!Camo.isOwn(own)) own = ""; } return own; }
    private static void keep() { try { Files.writeString(KEPT, own); } catch (Exception e) { /* then it is gone next time */ } }
    /** What is on the drawing board: the paint of the vehicle, taken apart; or the last own one. */
    private Camo board() { Camo c = Camo.of(camo); if (c == null) c = Camo.of(own()); if (c == null) c = Camo.of("splinter"); return c.style() < Camo.STYLES ? c : new Camo(LIKE[c.style() - Camo.STYLES], c.colours(), c.size()); }
    /** A ready camouflage whose pattern is not for sale in tins comes to the drawing board as the nearest one that is: its colours stay. */
    private static final int[] LIKE = {Camo.LINES, Camo.LINES, Camo.TIGER, Camo.FLECK, Camo.DIGITAL, Camo.PATCH, Camo.LAYERS, Camo.PATCH};
    private void draw(int style, int size, int[] c) { choose(flag, Camo.own(style, size, c)); }
    private void tin(int rgb) { Camo b = board(); int[] c = b.colours().clone(); c[slot] = rgb; draw(b.style(), b.sizeStep(), c); }
    private void chance() { Random r = new Random(); int[] c = new int[4]; for (int i = 0; i < 4; i++) c[i] = TINS[r.nextInt(TINS.length)]; draw(r.nextInt(Camo.STYLES), 2 + r.nextInt(3), c); }

    // ------------------------------------------------------------------ samples
    private static final Identifier CARD = MonolithF35B.id("paint_samples"), MINE = MonolithF35B.id("paint_sample_own");
    private static DynamicTexture card, mine; private static String shown = "";
    private static void samples() {
        if (card != null) return; int n = Camo.NAMES.size();
        NativeImage im = new NativeImage(SW * 11, SH * ROWS, true); for (int i = 1; i < n; i++) lay(im, i % 11 * SW, i / 11 * SH, Camo.NAMES.get(i));
        Minecraft.getInstance().getTextureManager().register(CARD, card = new DynamicTexture(() -> "monolith paint samples", im));
        Minecraft.getInstance().getTextureManager().register(MINE, mine = new DynamicTexture(() -> "monolith own paint", new NativeImage(SW, SH, true)));
    }
    private static void lay(NativeImage im, int x, int y, String c) { int[] p = Paint.swatch(c, SW, SH); for (int i = 0; i < p.length; i++) im.setPixel(x + i % SW, y + i / SW, p[i]); }
    private static void mine(String c) { if (c.equals(shown)) return; shown = c; lay(mine.getPixels(), 0, 0, c); mine.upload(); }

    // ------------------------------------------------------------------ the strip
    /** How far down the camera looks to lift the picture over the strip, radians. */
    public static float tilt() { var m = Minecraft.getInstance(); return m.screen instanceof PaintScreen s && s.still && s.age > 3 && s.height > 0 ? (float) Math.atan(Math.min(.42f, (H + 2f) / s.height) * Math.tan(Math.toRadians(m.options.fov().get() / 2.0))) : 0; }
    private int left() { return Math.max(2, (width - W) / 2); }
    private int top() { return height - H - 2; }
    @Override
    protected void init() {
        samples(); int x = left() + 4, y = top() + 34, r = x + 11 * CELL + 6;
        String[] names = {"tab_flag", "tab_camo", "tab_own"}; int[] wide = {50, 78, 50}; for (int i = 0, bx = x; i < 3; bx += wide[i++] + 2) { int n = i; Button b = Button.builder(t(names[i]), q -> board(n)).bounds(bx, top() + 3, wide[i], 16).build(); b.active = tab != i; addRenderableWidget(b); }
        put(left() + W - 172, top() + 3, 110, 16, t("everything"), this::all).setTooltip(Tooltip.create(t(tab == FLAG ? "everything_flag" : "everything_camo"))); put(left() + W - 60, top() + 3, 56, 16, t("done"), this::onClose);
        for (int i = 0, all = cells(); i < all; i++) {
            Button b;
            if (tab == FLAG) { String f = i == Look.FLAGS.size() ? Look.CUSTOM : Look.FLAGS.get(i); b = cell(x, y, i, t("flag_" + f), () -> choose(f, camo)); b.active = !f.equals(Look.CUSTOM) || minecraft.player.hasAttached(Look.BANNER); }
            else if (tab == CAMO) { String c = i == Camo.NAMES.size() ? own() : Camo.NAMES.get(i); b = cell(x, y, i, (i == Camo.NAMES.size() ? t("camo_mine") : name(c)).copy().append(c.isEmpty() ? Component.empty() : t("hides", Math.round(Hide.fits(ground, c) * 100))), () -> choose(flag, c)); b.active = i < Camo.NAMES.size() || !c.isEmpty(); }
            else { int c = TINS[i]; cell(x, y, i, null, () -> tin(c)); }
        }
        if (tab == FLAG) put(r, y, 170, 19, t("flag_none"), () -> choose(Look.NONE, camo));
        else if (tab == CAMO) {
            int n = Camo.NAMES.size(), k = Camo.NAMES.indexOf(camo); put(r, y, 20, 19, Component.literal("<"), () -> choose(flag, Camo.NAMES.get((k + n - 1) % n))); put(r + 150, y, 20, 19, Component.literal(">"), () -> choose(flag, Camo.NAMES.get((k + 1) % n)));
            put(r, y + 20, 84, 19, t("suits_here"), () -> choose(flag, Hide.best(v.level(), v))).setTooltip(Tooltip.create(t("suits_here_tip"))); put(r + 86, y + 20, 84, 19, t("factory"), () -> choose(flag, ""));
        } else {
            Camo b = board(); for (int i = 0; i < 4; i++) { int n = i; put(r + i * 33, y, 32, 19, Component.empty(), () -> { slot = n; rebuildWidgets(); }); }
            put(r, y + 20, 74, 19, t("pattern_" + b.style()), () -> draw((b.style() + 1) % Camo.STYLES, b.sizeStep(), b.colours())).setTooltip(Tooltip.create(t("pattern")));
            put(r + 75, y + 20, 36, 19, Component.literal("×" + b.sizeStep()), () -> draw(b.style(), b.sizeStep() % Camo.SIZES + 1, b.colours())).setTooltip(Tooltip.create(t("size"))); put(r + 112, y + 20, 58, 19, t("chance"), this::chance);
        }
    }
    /** Cells on this board: the flags and the own one, the ready camouflages and the own one, the tins. */
    private static int cells() { return tab == FLAG ? Look.FLAGS.size() + 1 : tab == CAMO ? Camo.NAMES.size() + 1 : TINS.length; }
    private Button cell(int x, int y, int i, Component tip, Runnable r) { Button b = put(x + i % 11 * CELL, y + i / 11 * HIGH, CELL, HIGH, Component.empty(), r); if (tip != null) b.setTooltip(Tooltip.create(tip)); return b; }
    private Button put(int x, int y, int w, int h, Component c, Runnable r) { return addRenderableWidget(Button.builder(c, b -> r.run()).bounds(x, y, w, h).build()); }
    private static Component name(String c) { return Camo.isOwn(c) ? t("camo_mine") : t("camo_" + (c.isEmpty() ? "factory" : c)); }

    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(left(), top(), left() + W, height - 2, 0xB0101312); }
    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int x = left() + 4, y = top() + 34, r = x + 11 * CELL + 6;
        g.drawString(font, v.getDisplayName().copy().append(": ").append(tab == FLAG ? flag.isEmpty() ? t("flag_none") : t("flag_" + flag) : name(camo)), x, top() + 23, 0xFFE8E4D0);
        if (Liveries.busy()) g.drawString(font, t("drying"), r, top() + 23, 0xFFF0C04A);
        else if (!camo.isEmpty()) { int k = Math.round(Hide.fits(ground, camo) * 100); g.drawString(font, t("hidden", k), r, top() + 23, k > 65 ? 0xFF7FD07A : k > 30 ? 0xFFF0C04A : 0xFFE07A60); }
        for (int i = 0, all = cells(); i < all; i++) {
            int fx = x + i % 11 * CELL, fy = y + i / 11 * HIGH; boolean last = i == all - 1;
            if (tab == FLAG) {
                if ((last ? Look.CUSTOM : Look.FLAGS.get(i)).equals(flag)) g.fill(fx, fy, fx + CELL, fy + HIGH, 0xFFF0C04A);
                if (!last) g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, fx + 2, fy + 2, i % 8 * 12 + 1f, Marks.v(i) + 1f, CELL - 4, HIGH - 4, 10, Marks.ROWS[i], Marks.SW, Marks.SH);
                else { var pic = Chevrons.texture(minecraft.player.getAttached(Look.BANNER)); if (pic != null) g.blit(RenderPipelines.GUI_TEXTURED, pic, fx + 2, fy + 2, 0f, 0f, CELL - 4, HIGH - 4, CELL - 4, HIGH - 4); }
            } else if (tab == CAMO) {
                if (last ? Camo.isOwn(camo) : Camo.NAMES.get(i).equals(camo)) g.fill(fx, fy, fx + CELL, fy + HIGH, 0xFFF0C04A);
                if (i == 0) { g.fill(fx + 2, fy + 2, fx + CELL - 2, fy + HIGH - 2, 0xFF2A2D2A); g.drawCenteredString(font, "–", fx + CELL / 2, fy + 3, 0xFFE8E4D0); }
                else if (!last) g.blit(RenderPipelines.GUI_TEXTURED, CARD, fx + 2, fy + 2, i % 11 * SW, i / 11 * SH, CELL - 4, HIGH - 4, SW, SH, SW * 11, SH * ROWS);
                else if (!own().isEmpty()) { mine(own()); g.blit(RenderPipelines.GUI_TEXTURED, MINE, fx + 2, fy + 2, 0f, 0f, CELL - 4, HIGH - 4, SW, SH, SW, SH); }
            } else { if (TINS[i] == board().colours()[slot]) g.fill(fx, fy, fx + CELL, fy + HIGH, 0xFFF0C04A); g.fill(fx + 2, fy + 2, fx + CELL - 2, fy + HIGH - 2, 0xFF000000 | TINS[i]); }
        }
        if (tab == CAMO) { g.fill(r + 21, y, r + 149, y + 19, 0x90000000); g.drawCenteredString(font, name(camo), r + 85, y + 6, 0xFFFFFFFF); }
        if (tab == OWN) {
            Camo b = board(); for (int i = 0; i < 4; i++) { if (i == slot) g.fill(r + i * 33, y, r + i * 33 + 32, y + 19, 0xFFF0C04A); g.fill(r + i * 33 + 3, y + 3, r + i * 33 + 29, y + 16, 0xFF000000 | b.colours()[i]); }
            mine(Camo.isOwn(camo) ? camo : Camo.own(b.style(), b.sizeStep(), b.colours())); g.blit(RenderPipelines.GUI_TEXTURED, MINE, r + 134, y, 0f, 0f, 36, 19, SW, SH, SW, SH);
        }
    }
    @Override public void tick() {
        if (++age == 4 && still) { minecraft.player.setYRot(yaw + 118); minecraft.player.setXRot(14); }         // standing: from the side, where the flag is; on the move the view belongs to the driver
        if (due > 0 && --due == 0) send(0); if (age % 20 == 0) ground = Hide.around(v.level(), v);
        if (v.isRemoved() || minecraft.player == null || minecraft.player.getVehicle() != v) onClose(); }
    /** Pull at the picture to walk round it. */
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent e, double dx, double dy) {
        if (e.y() > top() || !still) return super.mouseDragged(e, dx, dy);
        minecraft.player.setYRot(minecraft.player.getYRot() + (float) dx); minecraft.player.setXRot(Math.max(-20, Math.min(70, minecraft.player.getXRot() + (float) dy * .6f))); return true;
    }
    @Override public void removed() { if (due > 0) { due = 0; send(0); } var m = Minecraft.getInstance(); m.options.setCameraType(before); m.options.hideGui = gui; if (still) { wait = 4; yawBack = yaw; pitchBack = pitch; } }
    @Override public boolean isPauseScreen() { return false; }
}
