package com.monolith.f35b.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.TerminalRenderer;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.Fleet;
import com.monolith.f35b.entity.TerminalEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.DroneModel;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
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

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.monolith.f35b.client.TankHud.*;

/** All the drones of one player on one map: pick some, mark points, send them off, change their minds in the air. */
public class TerminalScreen extends Screen {
    /** The server's last picture and what the operator has marked; they outlive the screen. */
    public static List<ModNetwork.Row> rows = List.of();
    public static final Set<Integer> CHOSEN = new LinkedHashSet<>();
    public static final List<int[]> POINTS = new ArrayList<>();
    private static int level = 45, zoom = 2;

    private static final int TEX = 256, ROW = 19, PANEL = 150;
    private static final Identifier ID = MonolithF35B.id("terminal_map");
    private static final double[] ZOOM = {0.5, 1, 2, 4, 8, 16, 32};
    private DynamicTexture texture;
    private double cx, cz;
    private int size, left, top, tick, listTop, listRows, scroll, sure;
    private boolean dragged, centred;
    private EditBox boxX, boxZ, boxH;
    private Button go, loiter, back, camera, destroy, wipe;

    public static void setup() {
        EntityRendererRegistry.register(MonolithF35B.TERMINAL, TerminalRenderer::new);
        TerminalEntity.clientOpen = () -> { var mc = Minecraft.getInstance(); if (mc.player != null && !mc.player.isPassenger()) mc.setScreen(new TerminalScreen()); };
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.FleetPicture.TYPE, (p, ctx) -> { rows = p.rows(); CHOSEN.removeIf(id -> rows.stream().noneMatch(r -> r.id() == id)); });
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { rows = List.of(); CHOSEN.clear(); POINTS.clear(); });
    }

    /** What a drone was told to fly, for the operator who takes its stick. */
    static List<int[]> routeOf(int id) {
        List<int[]> l = new ArrayList<>();
        for (var r : rows) if (r.id() == id && r.auto() == DroneEntity.ROUTE) for (int i = 0; i + 2 < r.way().length; i += 3) l.add(new int[]{r.way()[i], r.way()[i + 1], r.way()[i + 2]});
        return l;
    }

    public TerminalScreen() { super(Component.translatable("hud.monolith_f35b.term_title")); }

    @Override
    protected void init() {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        if (!centred) { centred = true; cx = p.getX(); cz = p.getZ(); ask(Fleet.POLL); }
        size = Math.min(height - 12, width - PANEL - 20);
        left = (width - size - PANEL - 8) / 2;
        top = (height - size) / 2;
        int x = left + size + 8, w = PANEL, half = w / 2 - 1, y = height - top;
        destroy = button("term_destroy", x + half + 2, y - 18, half, b -> { if (sure == 0) { sure = 40; b.setMessage(t("term_sure")); } else { ask(Fleet.DESTROY); sure = 0; } });
        back = button("term_home", x, y - 18, half, b -> ask(Fleet.HOME));
        camera = button("term_camera", x + half + 2, y - 37, half, b -> { if (CHOSEN.isEmpty()) return; ask(Fleet.CAMERA); onClose(); });
        loiter = button("term_loiter", x, y - 37, half, b -> { ask(Fleet.LOITER); });
        go = button("term_route", x, y - 56, w, b -> launch());
        wipe = button("term_clear", x, y - 75, w - 40, b -> POINTS.clear());
        button("term_all", x + w - 38, y - 75, 38, b -> { if (CHOSEN.size() == rows.size()) CHOSEN.clear(); else for (var r : rows) CHOSEN.add(r.id()); });
        boxX = box(x, y - 93, 44, "X", 7); boxZ = box(x + 46, y - 93, 44, "Z", 7); boxH = box(x + 92, y - 93, 28, "H", 3);
        boxH.setValue(String.valueOf(level));
        boxH.setResponder(v -> { try { int h = Integer.parseInt(v.trim()); if (h >= 5) level = Math.min(400, h); } catch (NumberFormatException ignored) { } });
        button("term_add", x + 122, y - 93, 28, b -> { try { int a = Integer.parseInt(boxX.getValue().trim()), c = Integer.parseInt(boxZ.getValue().trim()); if (mark(a, c)) { cx = a; cz = c; paint(); } } catch (NumberFormatException ignored) { } });
        listTop = top + 24;
        listRows = Math.max(2, (y - 97 - listTop) / ROW);
        if (texture == null) {
            texture = new DynamicTexture(() -> "monolith terminal map", TEX, TEX, false);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }
        FireMapScreen.look(p.getX(), p.getZ(), 0);
        paint();
        buttons();
    }

    private EditBox box(int x, int y, int w, String hint, int max) {
        EditBox b = addRenderableWidget(new EditBox(font, x, y, w, 16, Component.literal(hint)));
        b.setHint(Component.literal(hint)); b.setMaxLength(max);
        return b;
    }
    private Button button(String key, int x, int y, int w, Button.OnPress p) { return addRenderableWidget(Button.builder(t(key, 0), p).bounds(x, y, w, 17).build()); }

    // ------------------------------------------------------------------ orders
    public static void ask(int what) {
        if (what == Fleet.CAMERA && Minecraft.getInstance().player != null) DroneClient.remember(Minecraft.getInstance().player.position());
        int[] way = new int[POINTS.size() * 3];
        for (int i = 0; i < POINTS.size(); i++) System.arraycopy(POINTS.get(i), 0, way, i * 3, 3);
        ClientPlayNetworking.send(new ModNetwork.FleetAsk(what, what == Fleet.POLL ? new int[0] : CHOSEN.stream().limit(60).mapToInt(Integer::intValue).toArray(), way));
    }
    public static boolean mark(int x, int z) { return POINTS.size() < DroneClient.POINTS && POINTS.add(new int[]{x, z, level}); }
    public static void height(int h) { level = h; }
    public static void launch() { if (!POINTS.isEmpty() && !CHOSEN.isEmpty()) ask(Fleet.ROUTE); }

    private static DroneModel.Spec spec(ModNetwork.Row r) { return DroneModel.ALL[Math.max(0, Math.min(DroneModel.ALL.length - 1, r.kind()))]; }
    private static boolean air(ModNetwork.Row r) { return r.phase() == DroneModel.FLY; }

    private void buttons() {
        int can = 0, flying = 0, home = 0;
        for (var r : rows) if (CHOSEN.contains(r.id())) {
            if (!spec(r).hunter() && (air(r) || r.phase() == DroneModel.RAIL)) can++;
            if (air(r)) flying++;
            if (air(r) && (spec(r).plane() || spec(r).chute())) home++;
        }
        go.active = can > 0 && !POINTS.isEmpty();
        go.setMessage(t(flying > 0 && flying >= can ? "term_retarget" : "term_route", can));
        loiter.active = can > 0 && (!POINTS.isEmpty() || flying > 0);
        back.active = home > 0;
        camera.active = CHOSEN.size() == 1;
        destroy.active = flying > 0;
        wipe.active = !POINTS.isEmpty();
        if (sure > 0 && --sure == 0 || !destroy.active) { sure = 0; destroy.setMessage(t("term_destroy")); }
    }

    @Override
    public void tick() {
        var p = Minecraft.getInstance().player;
        if (p == null || p.isPassenger()) { onClose(); return; }
        if (++tick % 8 == 0) ask(Fleet.POLL);
        if (tick % 20 == 0) { FireMapScreen.look(p.getX(), p.getZ(), tick); paint(); }
        buttons();
    }

    // --------------------------------------------------------------------- map
    private void paint() {
        NativeImage im = texture.getPixels();
        if (im == null) return;
        double s = ZOOM[zoom];
        int grid = s <= 1 ? 64 : s <= 4 ? 256 : 1024;
        for (int j = 0; j < TEX; j++) for (int i = 0; i < TEX; i++) {
            int x = (int) Math.floor(cx + (i - TEX / 2.0) * s), z = (int) Math.floor(cz + (j - TEX / 2.0) * s);
            int[] c = FireMapScreen.SEEN.get((long) (x >> 4) << 32 | z >> 4 & 0xFFFFFFFFL);
            int col = 0xFF0D1B19;
            if (c != null) { int k = c[(z & 15) << 4 | x & 15], r = k >> 16 & 255, g = k >> 8 & 255, b = k & 255; col = 0xFF000000 | r * 5 / 8 << 16 | Math.min(255, g * 3 / 4 + 8) << 8 | b * 5 / 8; }   // a screen, not a window
            if (Math.floorMod(x, grid) < s || Math.floorMod(z, grid) < s) col = c == null ? 0xFF1E3B36 : (col & 0xFEFEFE) >> 1 | 0xFF000000;
            im.setPixel(i, j, col);
        }
        texture.upload();
    }
    private double sx(double x) { return left + size / 2.0 + (x - cx) / ZOOM[zoom] * size / TEX; }
    private double sy(double z) { return top + size / 2.0 + (z - cz) / ZOOM[zoom] * size / TEX; }
    private double wx(double x) { return cx + (x - left - size / 2.0) * TEX / size * ZOOM[zoom]; }
    private double wz(double y) { return cz + (y - top - size / 2.0) * TEX / size * ZOOM[zoom]; }
    private boolean over(double x, double y) { return x >= left && y >= top && x < left + size && y < top + size; }
    private void line(GuiGraphics g, double x0, double y0, double x1, double y1, int c) {
        int n = (int) Math.min(120, Math.hypot(x1 - x0, y1 - y0) / 4) + 1;
        for (int i = 0; i < n; i++) { double u = x0 + (x1 - x0) * i / n, v = y0 + (y1 - y0) * i / n; if (over(u, v)) dot(g, u, v, c); }
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        g.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF3FB07A);
        g.blit(RenderPipelines.GUI_TEXTURED, ID, left, top, 0f, 0f, size, size, size, size);
        g.enableScissor(left, top, left + size, top + size);
        int px = (int) sx(p.getX()), pz = (int) sy(p.getZ());
        g.fill(px - 3, pz, px + 4, pz + 1, 0xFFFFFFFF); g.fill(px, pz - 3, px + 1, pz + 4, 0xFFFFFFFF);
        double fx = px, fz = pz;
        for (var r : rows) if (CHOSEN.contains(r.id())) { fx = sx(r.x()); fz = sy(r.z()); break; }
        for (var r : rows) {                                                              // what they are flying now
            double x = sx(r.x()), y = sy(r.z());
            boolean on = CHOSEN.contains(r.id());
            for (int i = Math.max(0, r.auto() == DroneEntity.ROUTE ? r.leg() : 0) * 3; i + 2 < r.way().length; i += 3) { double a = sx(r.way()[i] + 0.5), b = sy(r.way()[i + 1] + 0.5); line(g, x, y, a, b, on ? GREEN : DIM); x = a; y = b; }
            if (r.way().length > 0) ring(g, (int) x, (int) y, 4, r.auto() == DroneEntity.LOITER ? GREEN : RED);
        }
        for (int i = 0; i < POINTS.size(); i++) {
            int[] a = POINTS.get(i);
            double x = sx(a[0] + 0.5), y = sy(a[1] + 0.5);
            line(g, fx, fz, x, y, AMBER);
            fx = x; fz = y;
            boolean last = i == POINTS.size() - 1;
            int u = (int) x, v = (int) y, c = last ? RED : AMBER;
            ring(g, u, v, last ? 6 : 4, c);
            if (last) { g.fill(u - 8, v, u + 9, v + 1, c); g.fill(u, v - 8, u + 1, v + 9, c); }
            text(g, u + 8, v - 10, Component.literal((i + 1) + " ^" + a[2]), c);
        }
        for (int n = 0; n < rows.size(); n++) {
            var r = rows.get(n);
            int x = (int) Math.max(left + 4, Math.min(left + size - 5, sx(r.x()))), y = (int) Math.max(top + 4, Math.min(top + size - 5, sy(r.z())));
            int c = CHOSEN.contains(r.id()) ? GREEN : air(r) ? AMBER : 0xFFB8C8C0;
            double sin = Math.sin(r.heading()), cos = -Math.cos(r.heading());
            for (int k = -3; k <= 5; k++) { int w = k < 0 ? 1 : k < 3 ? 2 : 1; g.fill((int) (x + sin * k) - w + 1, (int) (y + cos * k) - w + 1, (int) (x + sin * k) + w, (int) (y + cos * k) + w, c); }
            for (int k = -4; k <= 4; k++) g.fill((int) (x + cos * k), (int) (y - sin * k), (int) (x + cos * k) + 1, (int) (y - sin * k) + 1, c);
            text(g, x + 6, y + 3, Component.literal(String.valueOf(n + 1)), c);
        }
        for (int i = 0; i < 2; i++) {                                                     // for screens without a wheel
            int bx = left + size - 18, by = top + size - 37 + i * 19;
            g.fill(bx, by, bx + 16, by + 17, 0xC0101C1A); g.fill(bx + 4, by + 8, bx + 12, by + 9, GREEN); if (i == 0) g.fill(bx + 8, by + 4, bx + 9, by + 13, GREEN);
        }
        if (over(mx, my)) {
            int bx = (int) Math.floor(wx(mx)), bz = (int) Math.floor(wz(my));
            text(g, left + 4, top + size - 11, Component.literal(bx + " / " + bz), GREEN);
        }
        g.disableScissor();
        int x = left + size + 8;
        text(g, x, top, title, GREEN);
        cut(g, x, top + 11, CHOSEN.isEmpty() ? t("term_step1") : POINTS.isEmpty() ? t("term_step2") : t("term_step3", POINTS.size()), AMBER, PANEL);
        if (rows.isEmpty()) { int y = listTop + 6; for (var l : font.split(t("term_none"), PANEL - 4)) { g.drawString(font, l, x, y, DIM); y += 10; } }
        scroll = Math.max(0, Math.min(scroll, rows.size() - listRows));
        for (int i = 0; i < listRows && i + scroll < rows.size(); i++) row(g, rows.get(i + scroll), i + scroll, x, listTop + i * ROW, p, mx, my);
        if (rows.size() > listRows) { int all = listRows * ROW, len = Math.max(8, all * listRows / rows.size()), at = listTop + (all - len) * scroll / Math.max(1, rows.size() - listRows); g.fill(x + PANEL + 1, at, x + PANEL + 3, at + len, DIM); }
    }

    private void row(GuiGraphics g, ModNetwork.Row r, int n, int x, int y, net.minecraft.world.entity.player.Player p, int mx, int my) {
        boolean on = CHOSEN.contains(r.id());
        g.fill(x, y, x + PANEL, y + ROW - 1, on ? 0xC01F6B4A : mx >= x && mx < x + PANEL && my >= y && my < y + ROW - 1 ? 0xA0243832 : 0x90141E1C);
        g.fill(x, y, x + 2, y + ROW - 1, r.hp() > 0.6 ? GREEN : r.hp() > 0.3 ? AMBER : RED);
        Component state = state(r);
        int sw = font.width(state);
        cut(g, x + 5, y + 1, Component.literal((n + 1) + " ").append(Component.translatable("entity.monolith_f35b." + spec(r).id())), on ? 0xFFFFFFFF : GREEN, PANEL - 8);
        text(g, x + 5, y + 10, state, air(r) ? AMBER : DIM);
        Component far = spec(r).hunter() && r.phase() == DroneModel.RAIL ? t("term_hunter") : t("st_line", (int) Math.hypot(r.x() - p.getX(), r.z() - p.getZ()), (int) r.y());
        if (r.arms() > 0) far = t("st_arms", r.arms()).append(Component.literal("  " + (int) Math.hypot(r.x() - p.getX(), r.z() - p.getZ())));
        int room = PANEL - sw - 14;
        cut(g, x + PANEL - 3 - Math.min(room, font.width(far)), y + 10, far, DIM, room);
    }

    private static Component state(ModNetwork.Row r) {
        if (r.phase() == DroneModel.CHUTE) return t("st_chute");
        if (r.phase() == DroneModel.ROLL) return t("st_land");
        if (r.phase() == DroneModel.RAIL) return t(r.starting() ? "st_start" : "st_ready");
        return switch (r.auto()) {
            case DroneEntity.ROUTE -> t("st_route", Math.min(r.leg() + 1, r.way().length / 3), r.way().length / 3);
            case DroneEntity.SPOT, DroneEntity.CHASE -> t("st_attack");
            case DroneEntity.HOME -> t("st_home");
            case DroneEntity.LOITER -> t("st_loiter");
            default -> t("st_hand");
        };
    }

    private static net.minecraft.network.chat.MutableComponent t(String key, Object... a) { return Component.translatable("hud.monolith_f35b." + key, a); }
    /** Cut to the width there is. */
    private void cut(GuiGraphics g, int x, int y, Component c, int col, int w) {
        if (font.width(c) <= w) TankHud.text(g, x, y, c, col);
        else TankHud.text(g, x, y, Component.literal(font.plainSubstrByWidth(c.getString(), Math.max(0, w))), col);
    }

    // ------------------------------------------------------------------- mouse
    private static void toggle(int id) { if (!CHOSEN.remove(id)) CHOSEN.add(id); }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (over(e.x(), e.y()) && !dragged && e.button() == 0) {
            if (e.x() > left + size - 20 && e.y() > top + size - 40) { mouseScrolled(left + size / 2.0, top + size / 2.0, 0, e.y() < top + size - 20 ? 1 : -1); return super.mouseReleased(e); }
            for (var r : rows) if (Math.hypot(sx(r.x()) - e.x(), sy(r.z()) - e.y()) < 6) { toggle(r.id()); return super.mouseReleased(e); }
            mark((int) Math.floor(wx(e.x())), (int) Math.floor(wz(e.y())));
        }
        int x = left + size + 8, n = (int) Math.floor((e.y() - listTop) / ROW);
        if (!dragged && e.button() == 0 && e.x() >= x && e.x() < x + PANEL && e.y() >= listTop && n < listRows && n + scroll < rows.size()) toggle(rows.get(n + scroll).id());
        if (dragged) paint();
        dragged = false;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!over(e.x(), e.y())) return super.mouseDragged(e, dx, dy);
        if (Math.abs(dx) + Math.abs(dy) > 0.8) dragged = true;
        if (dragged) { cx -= dx * TEX / size * ZOOM[zoom]; cz -= dy * TEX / size * ZOOM[zoom]; paint(); }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        if (!over(x, y)) { scroll -= (int) Math.signum(v); return true; }
        int z = Math.max(0, Math.min(ZOOM.length - 1, zoom - (int) Math.signum(v)));
        if (z != zoom) { double ax = wx(x), az = wz(y); zoom = z; cx += ax - wx(x); cz += az - wz(y); paint(); }
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xC8060A0A); }
}
