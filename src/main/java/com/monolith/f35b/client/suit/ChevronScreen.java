package com.monolith.f35b.client.suit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;

/** The drawing board for the own chevron: paint it, or take a photo by link, from the folder or dropped onto the window, and paint over that. */
public class ChevronScreen extends Screen {
    private static final Identifier BOARD = MonolithF35B.id("chevron_board");
    private static final int S = 152, W = 316;
    private static final int[] PAINT = {0xF4F4EE, 0xA8A8A4, 0x55575A, 0x141516, 0x6B4527, 0xC92C24, 0xE8752A, 0xF0C52C, 0x8CC63A, 0x2F8A3C, 0x22A4C6, 0x7FC4EE, 0x2F5FBE, 0x6B3FA0, 0xD6409F, 0xE8B48C};
    private DynamicTexture texture;
    /** For the sleeve, as the own flag or as that of a base, see Staff; N by M points on S by T. */
    private final int what, base, N, M, T;
    private final Runnable sewn;
    private final Screen back;
    private final ArrayDeque<int[]> undo = new ArrayDeque<>();
    private int[] rgb;
    private int colour = PAINT[5], brush = 4, file = -1;
    private boolean fill, busy, down;
    private String link = "";
    private Component note = Component.empty();

    public ChevronScreen(Screen back) { this(back, Staff.CHEVRON, 0, Minecraft.getInstance().player.getAttached(Look.CHEVRON), () -> { }); }
    public static ChevronScreen flag(Screen back, Runnable sewn) { return new ChevronScreen(back, Staff.FLAG, 0, Minecraft.getInstance().player.getAttached(Look.BANNER), sewn); }
    public static ChevronScreen base(Screen back, int id, byte[] now, Runnable sewn) { return new ChevronScreen(back, Staff.BASE, id, now, sewn); }
    private ChevronScreen(Screen back, int what, int base, byte[] p, Runnable sewn) {
        super(t(what == Staff.CHEVRON ? "chevron_title" : what == Staff.FLAG ? "flag_title" : "base_title")); this.back = back; this.what = what; this.base = base; this.sewn = sewn;
        N = what == Staff.CHEVRON ? Look.SIZE : Look.FLAG_W; M = what == Staff.CHEVRON ? Look.SIZE : Look.FLAG_H; T = S * M / N;
        rgb = p != null && p.length == N * M * 2 ? Chevrons.unpack(p) : Chevrons.plain(what == Staff.CHEVRON ? 0x4A5038 : PAINT[0], N * M);
    }
    private static Component t(String k, Object... a) { return Component.translatable("look.monolith_f35b." + k, a); }
    private int left() { return (width - W) / 2; }
    private int top() { return Math.max(2, (height - 216) / 2) + 26; }
    public int[] picture() { return rgb; }
    public String note() { return note.getString(); }

    @Override
    protected void init() {
        int x = left() + S + 6, y = top(), w = W - S - 6;
        if (texture == null) { texture = new DynamicTexture(() -> "monolith chevron board", N, M, false); Minecraft.getInstance().getTextureManager().register(BOARD, texture); }
        Chevrons.fill(texture, rgb, N);
        put(x, y + 44, 52, t("brush", brush / 2), () -> { brush = brush == 2 ? 4 : brush == 4 ? 8 : brush == 8 ? 16 : 2; fill = false; });
        put(x + 53, y + 44, 52, t(fill ? "fill_on" : "fill"), () -> fill = !fill);
        put(x + 106, y + 44, 52, t("undo"), () -> { if (!undo.isEmpty()) show(undo.pop()); });
        put(x, y + 65, 79, t("wipe"), () -> { keep(); show(Chevrons.plain(colour, N * M)); });
        put(x + 80, y + 65, 78, t("turn"), () -> { keep(); show(Chevrons.turned(rgb, N)); });
        EditBox e = addRenderableWidget(new EditBox(font, x + 1, y + 90, w - 62, 17, t("link")));
        e.setMaxLength(1024); e.setHint(t("link")); e.setValue(link); e.setResponder(v -> link = v);
        put(x + w - 59, y + 89, 59, t("load"), () -> load(link));
        put(x, y + 111, 79, t("from_folder"), this::next);
        put(x + 80, y + 111, 78, t("open_folder"), () -> { try { net.minecraft.util.Util.getPlatform().openPath(Chevrons.folder()); } catch (RuntimeException | LinkageError ignored) { } note = Component.literal("monolith_chevrons"); });
        put(x, y + 133, w, t(what == Staff.CHEVRON ? "sew" : "hoist"), this::sew).active = !Boolean.TRUE.equals(minecraft.player.getAttached(Look.BARRED));
        put(left(), y + S + 4, S, t(what == Staff.CHEVRON ? "take_off" : "take_flag_off"), () -> { ClientPlayNetworking.send(new ModNetwork.ChevronPick(what, base, new byte[0])); onClose(); });
        put(x, y + S + 4, w, t("done"), this::onClose);
    }
    private Button put(int x, int y, int w, Component c, Runnable r) { return addRenderableWidget(Button.builder(c, b -> { r.run(); if (minecraft.screen == this) rebuildWidgets(); }).bounds(x, y, w, 19).build()); }

    // ------------------------------------------------------------------ pictures
    private void show(int[] p) { rgb = p; if (texture != null) Chevrons.fill(texture, rgb, N); }
    private void keep() { undo.push(rgb.clone()); while (undo.size() > 24) undo.removeLast(); }
    private interface Source { int[] get() throws Exception; }
    private void take(Source s) {
        if (busy) return; busy = true; note = t("loading");
        Thread th = new Thread(() -> {
            int[] p = null; String why = null; try { p = s.get(); } catch (Exception | LinkageError e) { why = String.valueOf(e.getMessage()); }
            int[] got = p; String bad = why;
            Minecraft.getInstance().execute(() -> { busy = false; if (got == null) { note = t("no_picture"); System.err.println("[monolith_f35b] chevron: " + bad); } else { keep(); show(got); note = t("loaded"); } });
        }, "monolith-chevron"); th.setDaemon(true); th.start();
    }
    public void load(String url) { if (!url.isBlank()) take(() -> Chevrons.fetch(url, N, M)); }
    public void open(Path p) { take(() -> Chevrons.read(p, N, M)); }
    private void next() { List<Path> l = Chevrons.files(); if (l.isEmpty()) { note = t("folder_empty"); return; } file = (file + 1) % l.size(); open(l.get(file)); }
    @Override public void onFilesDrop(List<Path> l) { if (!l.isEmpty()) open(l.get(0)); }
    public void sew() { ClientPlayNetworking.send(new ModNetwork.ChevronPick(what, base, Chevrons.pack(rgb))); note = t(what == Staff.CHEVRON ? "sewn" : what == Staff.FLAG ? "flag_sewn" : "base_sewn"); sewn.run(); }

    // ------------------------------------------------------------------ painting
    /** At a point of the board, 0 to 64. */
    public void dab(double px, double py) {
        if (fill) {
            int x = (int) px, y = (int) py; if (x < 0 || y < 0 || x >= N || y >= M) return; int from = rgb[y * N + x]; if (from == colour) return;
            ArrayDeque<Integer> q = new ArrayDeque<>(); q.push(y * N + x);
            while (!q.isEmpty()) { int k = q.pop(); if (rgb[k] != from) continue; rgb[k] = colour; int i = k % N, j = k / N; if (i > 0) q.push(k - 1); if (i < N - 1) q.push(k + 1); if (j > 0) q.push(k - N); if (j < M - 1) q.push(k + N); }
        } else { int x = (int) Math.floor(px / brush) * brush, y = (int) Math.floor(py / brush) * brush; for (int j = Math.max(0, y); j < Math.min(M, y + brush); j++) for (int i = Math.max(0, x); i < Math.min(N, x + brush); i++) rgb[j * N + i] = colour; }
        Chevrons.fill(texture, rgb, N);
    }
    private double bx(double x) { return (x - left()) * N / S; }
    private double by(double y) { return (y - top()) * N / S; }
    private boolean on(double x, double y) { return bx(x) >= 0 && by(y) >= 0 && bx(x) < N && by(y) < M; }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (on(e.x(), e.y())) { keep(); down = true; dab(bx(e.x()), by(e.y())); setFocused(null); return true; }
        int x = left() + S + 6; for (int i = 0; i < PAINT.length; i++) { int cx = x + i % 8 * 20, cy = top() + i / 8 * 21; if (e.x() >= cx && e.x() < cx + 19 && e.y() >= cy && e.y() < cy + 19) { colour = PAINT[i]; return true; } }
        return super.mouseClicked(e, twice);
    }
    /** A quick stroke leaves no gaps. */
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!down) return super.mouseDragged(e, dx, dy);
        if (!fill) { int n = 1 + (int) (Math.hypot(dx, dy) * N / S / Math.max(1, brush / 2)); for (int i = 0; i < n; i++) dab(bx(e.x() - dx * i / n), by(e.y() - dy * i / n)); }
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e) { down = false; return super.mouseReleased(e); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        int l = left(), y = top(), x = l + S + 6;
        g.drawCenteredString(font, title, width / 2, y - 24, 0xFFE8E4D0);
        g.drawCenteredString(font, Boolean.TRUE.equals(minecraft.player.getAttached(Look.BARRED)) ? t("chevron_barred") : note.getString().isEmpty() ? t("chevron_hint") : note, width / 2, y - 12, 0xFFF0C04A);
        g.fill(l - 2, y - 2, l + S + 2, y + T + 2, 0xFF17191B);
        g.blit(RenderPipelines.GUI_TEXTURED, BOARD, l, y, 0f, 0f, S, T, S, T);
        for (int i = 0; i < PAINT.length; i++) { int cx = x + i % 8 * 20, cy = y + i / 8 * 21; g.fill(cx, cy, cx + 19, cy + 19, PAINT[i] == colour ? 0xFFF0C04A : 0xFF17191B); g.fill(cx + 2, cy + 2, cx + 17, cy + 17, 0xFF000000 | PAINT[i]); }
    }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return false; }
}
