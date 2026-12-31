package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.FactoryRenderer;
import com.monolith.f35b.entity.FactoryEntity;
import com.monolith.f35b.entity.Workshop;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.TankHud.*;

/** The console of the assembly shop: kinds on the left, machines in the middle, the chosen one turning on the right with what it takes. */
public class FactoryScreen extends Screen {
    private static final String[] TABS = {"tanks", "guns", "jets", "helis", "navy", "cars", "drones", "space", "arms", "armor", "parts"};
    private static final String[] ICONS = {"leopard2a7", "patriot", "f22", "ka52", "karakurt", "kaban", "quad", "launch_pad", "javelin", "suit_monolith", "part_engine"};
    private static final int CELL = 24, TAB = 22;
    private static final Map<Item, ItemStack> STACKS = new LinkedHashMap<>();
    /** Remembered between openings. */
    private static int tab;
    public static String chosen = "leopard2a7";

    public final FactoryEntity shop;
    /** The last answer of the server. */
    public static Map<Item, Integer> have = Map.of();
    public static List<ModNetwork.FactoryJob> jobs = List.of();
    private static int source;
    /** The shop whose console this is; the assembly line has the same console and builds other things. */
    private static FactoryEntity open;

    private int left, top, w, h, gx, gy, cols, rows, px, pw, view, qy, tick, scroll;
    private double turn = 35, pull;
    private boolean dragged, spun;
    private Button build, more;

    public static void setup() {
        EntityRendererRegistry.register(MonolithF35B.FACTORY, FactoryRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.LINE, com.monolith.f35b.client.mesh.LineRenderer::new);
        FactoryEntity.clientOpen = f -> { var mc = Minecraft.getInstance(); if (mc.player != null && !mc.player.isPassenger()) mc.setScreen(new FactoryScreen(f)); };
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.FactoryPicture.TYPE, (p, ctx) -> {
            Map<Item, Integer> m = new LinkedHashMap<>();
            for (int i = 0; i < p.items().length && i < p.counts().length; i++) m.put(BuiltInRegistries.ITEM.byId(p.items()[i]), p.counts()[i]);
            have = m; jobs = p.jobs(); source = p.entity();
        });
    }

    public FactoryScreen(FactoryEntity f) {
        super(Component.translatable(f.credit() ? "gui.monolith_f35b.line.title" : "gui.monolith_f35b.factory.title"));
        shop = f; open = f;
        if (Workshop.ALL.containsKey(chosen) && !f.makes(Workshop.ALL.get(chosen))) for (var r : Workshop.ALL.values()) if (f.makes(r)) { chosen = r.id(); break; }
        if (source != f.getId()) { have = Map.of(); jobs = List.of(); }
    }

    private static MutableComponent t(String k, Object... a) { return Component.translatable("gui.monolith_f35b.factory." + k, a); }
    private static ItemStack stack(Item i) { return STACKS.computeIfAbsent(i, ItemStack::new); }
    private static List<Workshop.Recipe> shelf() { List<Workshop.Recipe> l = new ArrayList<>(); for (var r : Workshop.ALL.values()) if (r.tab().equals(TABS[tab]) && (open == null || open.makes(r))) l.add(r); return l; }
    private static boolean free() { var p = Minecraft.getInstance().player; return p != null && p.hasInfiniteMaterials(); }
    private static boolean can(Workshop.Recipe r, int n) { return free() || open != null && open.credit() || Workshop.plan(have, r, n).ok(); }
    private boolean bulk() { return TABS[tab].equals("parts") || TABS[tab].equals("arms"); }

    @Override
    protected void init() {
        w = Math.min(width - 8, 460); h = Math.min(height - 8, 270);
        left = (width - w) / 2; top = (height - h) / 2;
        pw = Math.max(134, Math.min(176, w * 2 / 5));
        px = left + w - pw;
        gx = left + TAB + 6; gy = top + 14;
        cols = Math.max(2, (px - 8 - gx) / CELL);
        qy = top + h - 24;
        rows = Math.max(2, (qy - 6 - gy) / CELL);
        view = Math.max(52, h - 14 - 24 - 3 * 19 - 32);
        build = addRenderableWidget(Button.builder(t("build"), b -> order(1)).bounds(px, top + h - 20, pw, 20).build());
        more = addRenderableWidget(Button.builder(t("build_n", 8), b -> order(8)).bounds(px + pw - 52, top + h - 20, 52, 20).build());
        for (int i = 0; i < TABS.length; i++) if (Workshop.ALL.containsKey(chosen) && Workshop.ALL.get(chosen).tab().equals(TABS[i])) tab = i;
        send(FactoryEntity.POLL, "", 0);
        buttons();
    }

    private void send(int what, String id, int n) { ClientPlayNetworking.send(new ModNetwork.FactoryAsk(shop.getId(), what, id, n)); }
    public void order(int n) { if (Workshop.ALL.containsKey(chosen)) send(FactoryEntity.BUILD, chosen, n); }
    /** Shows this one, on the page where it belongs. */
    public void choose(String id) {
        Workshop.Recipe r = Workshop.ALL.get(id);
        if (r == null) return;
        chosen = id;
        for (int i = 0; i < TABS.length; i++) if (TABS[i].equals(r.tab())) tab = i;
        int at = shelf().indexOf(r) / cols;
        if (at < scroll) scroll = at; else if (at >= scroll + rows) scroll = at - rows + 1;
        buttons();
    }

    private void buttons() {
        Workshop.Recipe r = Workshop.ALL.get(chosen);
        boolean many = bulk(), room = jobs.size() < FactoryEntity.QUEUE;
        build.setWidth(many ? pw - 54 : pw);
        more.visible = many;
        build.active = r != null && room && can(r, 1);
        more.active = many && r != null && room && can(r, 8);
        build.setMessage(room ? t("build") : t("full"));
    }

    @Override
    public void tick() {
        var p = Minecraft.getInstance().player;
        if (p == null || shop.isRemoved() || !shop.getBoundingBox().inflate(8.5).contains(p.position())) { onClose(); return; }
        if (++tick % 10 == 0) send(FactoryEntity.POLL, "", 0);
        buttons();
    }

    // ------------------------------------------------------------------ drawing
    private static void frame(GuiGraphics g, int x, int y, int w, int h, int c) { g.fill(x, y, x + w, y + 1, c); g.fill(x, y + h - 1, x + w, y + h, c); g.fill(x, y, x + 1, y + h, c); g.fill(x + w - 1, y, x + w, y + h, c); }
    private void cut(GuiGraphics g, int x, int y, Component c, int col, int room) { text(g, x, y, font.width(c) <= room ? c : Component.literal(font.plainSubstrByWidth(c.getString(), Math.max(0, room - 6)) + "…"), col); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        cut(g, left, top + 1, title.copy().append(" · ").append(t("tab." + TABS[tab])), GREEN, px - left - 6);
        Component tip = null;
        int step = Math.min(CELL, (qy - 4 - gy) / TABS.length);
        for (int i = 0; i < TABS.length; i++) {                                                // kinds
            int y = gy + i * step;
            boolean in = mx >= left && mx < left + TAB && my >= y && my < y + step - 1;
            g.fill(left, y, left + TAB, y + step - 1, i == tab ? 0xC01F6B4A : in ? 0xA0243832 : 0x90141E1C);
            if (i == tab) g.fill(left, y, left + 2, y + step - 1, GREEN);
            Workshop.Recipe r = Workshop.ALL.get(ICONS[i]);
            if (r != null) g.renderItem(stack(r.item()), left + 4, y + (step - 17) / 2);
            if (in) tip = t("tab." + TABS[i]);
        }
        var shelf = shelf();
        if (shelf.isEmpty()) cut(g, gx + 2, gy + 6, Component.translatable(com.monolith.f35b.entity.LineEntity.BUILT.contains(TABS[tab]) ? "gui.monolith_f35b.line.there" : "gui.monolith_f35b.line.shop"), DIM, px - gx - 10);   // who builds these
        int lines = (shelf.size() + cols - 1) / cols;
        scroll = Math.max(0, Math.min(scroll, lines - rows));
        for (int i = 0; i < rows * cols && i + scroll * cols < shelf.size(); i++) {             // machines
            var r = shelf.get(i + scroll * cols);
            int x = gx + i % cols * CELL, y = gy + i / cols * CELL;
            boolean in = mx >= x && mx < x + CELL - 1 && my >= y && my < y + CELL - 1, on = r.id().equals(chosen);
            g.fill(x, y, x + CELL - 1, y + CELL - 1, on ? 0xC01F6B4A : in ? 0xA0243832 : 0x90141E1C);
            if (on) frame(g, x, y, CELL - 1, CELL - 1, GREEN);
            g.renderItem(stack(r.item()), x + 3, y + 3);
            if (can(r, 1)) g.fill(x + CELL - 5, y + 2, x + CELL - 3, y + 4, GREEN);
            if (in) tip = stack(r.item()).getHoverName();
        }
        if (lines > rows) { int all = rows * CELL, len = Math.max(8, all * rows / lines), at = gy + (all - len) * scroll / (lines - rows); g.fill(gx + cols * CELL + 1, at, gx + cols * CELL + 3, at + len, DIM); }
        Component q = queue(g, mx, my);
        if (q != null) tip = q;
        Workshop.Recipe r = Workshop.ALL.get(chosen);
        if (r != null) { Component c = card(g, r, mx, my, pt); if (c != null) tip = c; }
        if (tip != null) g.setTooltipForNextFrame(tip, mx, my);
    }

    /** Orders: the first is on the table, a tap takes one back. */
    private Component queue(GuiGraphics g, int mx, int my) {
        Component tip = null;
        int room = (px - 8 - left) / FactoryEntity.QUEUE, cell = Math.min(room, 30);
        for (int i = 0; i < FactoryEntity.QUEUE; i++) {
            int x = left + i * cell, y = qy;
            g.fill(x, y, x + cell - 2, y + 24, 0x90141E1C);
            if (i >= jobs.size()) continue;
            var j = jobs.get(i);
            Workshop.Recipe r = Workshop.ALL.get(j.id());
            if (r == null) continue;
            boolean in = mx >= x && mx < x + cell - 2 && my >= y && my < y + 24;
            g.renderItem(stack(r.item()), x + (cell - 18) / 2, y + 2);
            if (j.times() * r.count() > 1) text(g, x + 2, y + 11, Component.literal("x" + j.times() * r.count()), 0xFFFFFFFF);
            float done = i == 0 ? Math.max(1 - j.left() / (float) Math.max(1, j.total()), shop.shown.equals(j.id()) ? shop.done : 0) : 0;
            g.fill(x, y + 21, x + cell - 2, y + 24, 0xFF22302C);
            g.fill(x, y + 21, x + (int) ((cell - 2) * done), y + 24, AMBER);
            if (in) { frame(g, x, y, cell - 2, 24, RED); tip = t("cancel", stack(r.item()).getHoverName(), time(j.left())); }
        }
        if (jobs.isEmpty()) cut(g, left + 4, qy + 8, t("queue"), DIM, FactoryEntity.QUEUE * cell - 8);
        return tip;
    }
    private static String time(int ticks) { int s = (ticks + 19) / 20; return s < 60 ? s + " s" : s < 3600 ? s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60 : s / 3600 + ":" + (s / 60 % 60 < 10 ? "0" : "") + s / 60 % 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60; }

    private Component card(GuiGraphics g, Workshop.Recipe r, int mx, int my, float pt) {
        int y = top + 14;
        g.fill(px, y, px + pw, y + view, 0xA00B1412);
        for (int i = 1; i < 8; i++) { g.fill(px + pw * i / 8, y, px + pw * i / 8 + 1, y + view, 0x18508870); if (i < 5) g.fill(px, y + view * i / 5, px + pw, y + view * i / 5 + 1, 0x18508870); }
        frame(g, px, y, pw, view, 0xFF2A5C48);
        cut(g, px, top + 1, stack(r.item()).getHoverName().copy().append(r.count() > 1 ? " x" + r.count() : ""), 0xFFFFFFFF, pw - 34);
        String s = time(shop.ticks(r, free()));
        text(g, px + pw - font.width(s), top + 1, Component.literal(s), AMBER);
        FactoryRenderer.State it = FactoryRenderer.picture(r.id());
        if (it != null) {
            var b = it.box;
            float a = (float) Math.toRadians(turn + (spun ? 0 : (tick + pt) * 1.4)), wide = b.across(), tall = b.tall() + wide * 0.30f;
            float scale = Math.min((pw - 14) / wide, (view - 12) / tall);
            Quaternionf q = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-20)).rotateY(a);
            Vector3f c = b.middle().rotate(q).negate();
            g.submitEntityRenderState(it, scale, c, q, null, px + 1, y + 1, px + pw - 1, y + view - 1);
        }
        if (shop instanceof com.monolith.f35b.entity.LineEntity line) {                            // what this hull asks of the line, and whether the line has it
            float[] hull = com.monolith.f35b.entity.LineEntity.hull(line.level(), r.id());
            int[] feet = com.monolith.f35b.entity.LineEntity.beside(hull);
            int cells = com.monolith.f35b.entity.LineEntity.cells(line.level(), r.id()), deep = com.monolith.f35b.entity.LineEntity.deep(hull);
            cut(g, px + 3, y + view - 21, Component.translatable("gui.monolith_f35b.line.needs", cells, deep), line.belt() >= cells && line.back() >= deep ? GREEN : AMBER, pw - 6);
            cut(g, px + 3, y + view - 11, Component.translatable("gui.monolith_f35b.line.needs2", feet[0], feet[1]), line.crew(r.id()) > 0 ? GREEN : AMBER, pw - 6);
        }
        // what it takes
        Component tip = null;
        Workshop.Plan plan = Workshop.plan(have, r, 1);
        int i = 0, cw = pw / 3, cy = y + view + 4;
        for (var e : r.cost().entrySet()) {
            int x = px + i % 3 * cw, v = cy + i / 3 * 19, n = have.getOrDefault(e.getKey(), 0);
            i++;
            int col = free() || n >= e.getValue() ? GREEN : plan.ok() ? AMBER : RED;           // amber: will be made on the way
            g.renderItem(stack(e.getKey()), x, v);
            text(g, x + 18, v + 5, Component.literal(n > 999 || free() ? "" + e.getValue() : n + "/" + e.getValue()), col);
            if (mx >= x && mx < x + cw && my >= v && my < v + 18) tip = stack(e.getKey()).getHoverName();
        }
        int ly = top + h - 31;
        if (free()) cut(g, px, ly, t("free"), DIM, pw);
        else if (plan.ok()) cut(g, px, ly, t("ready"), GREEN, pw);
        else if (shop.credit()) { cut(g, px, ly - 11, Component.translatable("gui.monolith_f35b.line.bring"), AMBER, pw); cut(g, px, ly, Component.translatable("gui.monolith_f35b.line.bring2"), DIM, pw); }   // the line takes the order and waits for its parts
        else {                                                                                  // what to go and dig
            int x = px;
            if (i <= 6) ly -= 17;                                                               // room for two lines
            text(g, x, ly, t("need"), RED); x += font.width(t("need")) + 3;
            for (var e : plan.missing().entrySet()) {
                String k = String.valueOf(e.getValue());
                if (x + 18 + font.width(k) > px + pw) { if (ly + 17 > top + h - 31) { text(g, px + pw - 6, ly, Component.literal("…"), RED); break; } ly += 17; x = px; }
                g.renderItem(stack(e.getKey()), x, ly - 5); text(g, x + 17, ly, Component.literal(k), RED);
                if (mx >= x && mx < x + 18 + font.width(k) && my >= ly - 5 && my < ly + 11) tip = stack(e.getKey()).getHoverName();
                x += 21 + font.width(k);
            }
        }
        return tip;
    }

    // ------------------------------------------------------------------- mouse
    private boolean onCard(double x, double y) { return x >= px && x < px + pw && y >= top + 14 && y < top + 14 + view; }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        boolean was = dragged;
        dragged = false; pull = 0;
        if (!was && e.button() == 0) {
            double x = e.x(), y = e.y();
            int step = Math.min(CELL, (qy - 4 - gy) / TABS.length), i = (int) Math.floor((y - gy) / step);
            if (x >= left && x < left + TAB && i >= 0 && i < TABS.length) { tab = i; scroll = 0; var l = shelf(); if (!l.isEmpty() && l.stream().noneMatch(r -> r.id().equals(chosen))) chosen = l.get(0).id(); click(); }
            int a = (int) Math.floor((x - gx) / CELL), b = (int) Math.floor((y - gy) / CELL), n = (b + scroll) * cols + a;
            if (a >= 0 && a < cols && b >= 0 && b < rows && n < shelf().size()) { chosen = shelf().get(n).id(); spun = false; click(); }
            int cell = Math.min((px - 8 - left) / FactoryEntity.QUEUE, 30), k = (int) Math.floor((x - left) / cell);
            if (y >= qy && y < qy + 24 && k >= 0 && k < jobs.size()) { send(FactoryEntity.CANCEL, jobs.get(k).id(), k); click(); }
            buttons();
        }
        return super.mouseReleased(e);
    }
    private static void click() { var p = Minecraft.getInstance().player; if (p != null) p.playSound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 0.25f, 1.2f); }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (Math.abs(dx) + Math.abs(dy) > 0.8) dragged = true;
        if (onCard(e.x(), e.y())) { if (!spun) { turn += tick * 1.4; spun = true; } turn += dx * 1.5; return true; }
        if (e.x() >= gx && e.x() < px && e.y() >= gy && e.y() < qy) { pull -= dy; while (Math.abs(pull) >= CELL) { scroll += (int) Math.signum(pull); pull -= Math.signum(pull) * CELL; } return true; }
        return super.mouseDragged(e, dx, dy);
    }

    @Override public boolean mouseScrolled(double x, double y, double a, double v) { scroll -= (int) Math.signum(v); return true; }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xE4070C0C); }
}
