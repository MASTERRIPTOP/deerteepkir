package com.monolith.f35b.client.menu;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Every machine of the mod on a turntable: turn it with the mouse, read what it can do, take it if the game allows. */
public final class ArsenalScreen extends Screen {
    private static final int ROW = 40, TOP = 176, FOOT = 92;
    private static String group = "tank"; private static final java.util.Map<String, String> PICK = new java.util.HashMap<>();
    private final Screen back;
    private float yaw = 0.62f, turn, zoom = 1, scroll, scrollTo, came = 1, tab; private boolean grab; private long idle;
    private Component said; private long saidAt;

    private Catalog.Entry seen;
    public ArsenalScreen(Screen back) { super(Menu.t("arsenal")); this.back = back; }

    // for tests as well
    public void open(String g, String id) { group = g; if (id != null) PICK.put(g, id); came = 0; }
    public static Catalog.Entry picked() { List<Catalog.Entry> l = Catalog.of(group); String id = PICK.get(group); for (var e : l) if (e.id.equals(id)) return e; return l.isEmpty() ? null : l.get(0); }

    @Override protected void init() { }
    @Override public boolean isPauseScreen() { return true; }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { }

    private float unit() { return Menu.H / (float) height; }
    private float wide() { return width * unit(); }
    private int rows() { return (Menu.H - TOP - FOOT) / ROW; }
    /** Left edge of a group in the row of groups, and its width. */
    private float[] place(int i) { float x = 330, w; for (int k = 0; ; k++) { w = nameWidth(k); if (k == i) return new float[]{x, w}; x += w + 34 * squeeze(); } }
    private float nameWidth(int k) { return font.width(Component.literal(Menu.upper(Menu.t("group." + Catalog.GROUPS[k]))).withStyle(s -> s.withFont(com.monolith.f35b.client.Optics.HEAD))) * 24 / 16f * squeeze(); }
    private float squeeze; private float squeeze() { return squeeze; }
    private void fit() { squeeze = 1; float all = 0; for (int k = 0; k < Catalog.GROUPS.length; k++) all += nameWidth(k) + 34; squeeze = Math.min(1, (wide() - 330 - 40) / all); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        fit();
        Menu.hall(g, 0.10f);
        Catalog.Entry e = picked(); float t = Menu.time();
        if (e != null && e != seen) { seen = e; List<Catalog.Entry> k = Catalog.of(group); int i = k.indexOf(e); for (int d = -1; d <= 2; d++) if (d != 0) com.monolith.f35b.client.mesh.Aside.warm(BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(k.get(Math.floorMod(i + d, k.size())).id))); }      // the ones beside it: he will leaf on
        came = Math.min(1, came + dt * 0.09f); float in = 1 - (1 - came) * (1 - came);
        if (!grab && System.nanoTime() - idle > 1_500_000_000L) turn += (0.012f - turn) * 0.05f; else if (!grab) turn *= 0.94f;
        if (!grab) yaw += turn * dt * 1.6f;
        if (e != null) {
            g.nextStratum();
            g.guiRenderState.submitPicturesInPictureState(new Showcase.Shown(e, yaw + (1 - in) * 1.4f, zoom * (0.9f + 0.1f * in), t, width, height));
        }
        g.nextStratum();
        Menu.begin(g);
        int w = (int) wide() + 1; float ux = mx * unit(), uy = my * unit();
        Menu.shade(g, 0, 560, false, 0xE0040506); Menu.shade(g, w - 760, 760, true, 0xF4040506); g.fillGradient(0, 0, w, 210, 0xF4040506, 0x00040506); g.fillGradient(0, Menu.H - 120, w, Menu.H, 0x00040506, 0xD0040506);
        Menu.sparks(g, 14, 0.35f);
        Menu.head(g, Component.literal(Menu.upper(Menu.t("arsenal"))), 52, 44, 84, 0, Menu.WHITE); g.fill(44, 100, 226, 103, Menu.AMBER);
        for (int i = 0; i < Catalog.GROUPS.length; i++) {                                             // classes
            float[] p = place(i); boolean on = Catalog.GROUPS[i].equals(group), over = uy > 48 && uy < 104 && ux > p[0] - 14 && ux < p[0] + p[1] + 14;
            Menu.head(g, Component.literal(Menu.upper(Menu.t("group." + Catalog.GROUPS[i]))), 24 * squeeze, p[0], 82, 0, on ? Menu.WHITE : over ? 0xFFFFC87A : Menu.GREY);
            if (on) { tab += (p[0] - tab) * (tab == 0 ? 1 : Math.min(1, dt * 0.4f + 0.05f)); g.fill((int) tab, 98, (int) (tab + p[1]), 103, Menu.AMBER); }
        }
        List<Catalog.Entry> l = Catalog.of(group); int n = rows();                                    // machines of the class
        scrollTo = Mth.clamp(scrollTo, 0, Math.max(0, l.size() - n)); scroll += (scrollTo - scroll) * Math.min(1, dt * 0.4f + 0.06f);
        for (int i = 0; i < l.size(); i++) {
            float y = TOP + (i - scroll) * ROW; if (y < TOP - 8 || y > TOP + (n - 1) * ROW + 8) continue;
            Catalog.Entry c = l.get(i); boolean on = c == e, over = ux > 30 && ux < 340 && uy > y && uy < y + ROW;
            if (on) { g.fill(44, (int) y + 5, 48, (int) y + ROW - 5, Menu.AMBER); }
            Component name = c.brief(); float k = Math.min(1, 270 / Math.max(1, font.width(name.copy().withStyle(s -> s.withFont(com.monolith.f35b.client.Optics.UI))) * 24 / 16f));
            Menu.text(g, name, 24 * k, on ? 62 : over ? 56 : 48, y + 28, 0, on ? Menu.WHITE : over ? 0xFFFFC87A : 0xFFBDB9AF);
        }
        if (l.size() > n) { int all = n * ROW, len = all * n / l.size(), y = TOP + (int) ((all - len) * scroll / (l.size() - n)); g.fill(24, TOP, 26, TOP + all, 0x30FFFFFF); g.fill(23, y, 27, y + len, Menu.AMBER); }
        if (e != null) card(g, e, w, in);
        if (com.monolith.f35b.guard.Guard.locked()) Menu.head(g, Menu.t("locked"), 30, w / 2f, Menu.H / 2f, 0.5f, 0xFFFFC87A);
        Menu.text(g, Menu.t("arsenal_keys"), 19, w / 2f, Menu.H - 28, 0.5f, 0xB0C9C5BB);
        button(g, Menu.t("back"), 44, Menu.H - 66, 170, over(ux, uy, 44, Menu.H - 66, 170), true);
        if (canTake()) button(g, Menu.t("take"), w - 314, Menu.H - 74, 270, over(ux, uy, w - 314, Menu.H - 74, 270), true);
        if (said != null && System.currentTimeMillis() - saidAt < 2600) Menu.head(g, said, 26, w / 2f, Menu.H - 74, 0.5f, 0xFFFFC87A);
        Menu.end(g);
    }
    private static boolean over(float x, float y, float bx, float by, float bw) { return x >= bx && x <= bx + bw && y >= by && y <= by + 46; }
    private void button(GuiGraphics g, Component c, int x, int y, int w, boolean over, boolean on) {
        g.fill(x, y, x + w, y + 46, over ? 0xF0FFB03A : 0x90101214); g.fill(x, y + 44, x + w, y + 46, Menu.AMBER);
        Menu.head(g, Component.literal(Menu.upper(c)), 23, x + w / 2f, y + 31, 0.5f, over ? 0xFF14100A : Menu.WHITE);
    }

    /** The right side: name, figures, weapons. */
    private void card(GuiGraphics g, Catalog.Entry e, int w, float in) {
        int x1 = w - 44, y = 214; float s = 40 * (1 - in); int a = (int) (in * 255) << 24;
        Component name = Component.literal(Menu.upper(e.name())); float fw = font.width(name.copy().withStyle(q -> q.withFont(com.monolith.f35b.client.Optics.HEAD))) * 46 / 16f, k = Math.min(1, 470 / Math.max(1, fw));
        Menu.head(g, name, 46 * k, x1 + s, y, 1, 0xF4F1EA | a); Menu.text(g, Menu.t("group." + e.group), 22, x1 + s, y + 32, 1, 0xFFB03A | a); y += 84;
        if (e.mass > 0) y = figure(g, x1 + s, y, a, Menu.t("mass"), e.mass >= 1000 ? Menu.t("tons", e.mass % 1000 == 0 || e.mass > 100000 ? String.valueOf(e.mass / 1000) : String.format(java.util.Locale.ROOT, "%.1f", e.mass / 1000f)) : Menu.t("kilos", e.mass), (float) Math.min(1, Math.log10(e.mass) / 6));
        if (e.kmh > 0) y = figure(g, x1 + s, y, a, Menu.t("speed"), Menu.t("kmh", e.kmh), Math.min(1, e.kmh / (e.group.equals("heli") || e.group.equals("drone") || e.group.equals("sea") ? 500f : 180f)));
        else y = figure(g, x1 + s, y, a, Menu.t("span"), Menu.t("metres", String.format(java.util.Locale.ROOT, "%.1f", e.box[3] - e.box[0])), Math.min(1, (e.box[3] - e.box[0]) / 74));
        if (e.seats > 0) y = figure(g, x1 + s, y, a, Menu.t("seats"), Component.literal(String.valueOf(e.seats)), Math.min(1, e.seats / 26f));
        y = figure(g, x1 + s, y, a, Menu.t("length"), Menu.t("metres", String.format(java.util.Locale.ROOT, "%.1f", e.box[5] - e.box[2])), Math.min(1, (e.box[5] - e.box[2]) / 75));
        if (e.arms.isEmpty()) return;
        y += 22; Menu.head(g, Component.literal(Menu.upper(Menu.t("arms"))), 22, x1 + s, y, 1, 0xFFB03A | a); y += 34;
        for (var q : e.arms) { Menu.text(g, Component.literal(q.text()), 25, x1 + s, y, 1, 0xDAD6CC | a); y += 33; }
    }
    private int figure(GuiGraphics g, float x, int y, int a, Component what, Component much, float k) {
        Menu.text(g, what, 20, x - 270, y, 0, 0xA9A69D | a); Menu.head(g, much, 27, x, y, 1, 0xF4F1EA | a);
        g.fill((int) x - 270, y + 10, (int) x, y + 13, (a >>> 24) / 6 << 24 | 0xFFFFFF); g.fill((int) x - 270, y + 10, (int) (x - 270 + 270 * k * (a >>> 24) / 255f), y + 13, 0xFFB03A | a); return y + 46;
    }

    // ------------------------------------------------------------------ hands
    private boolean canTake() { return minecraft.player != null && minecraft.player.hasInfiniteMaterials() && picked() != null; }
    private void take() {
        var item = BuiltInRegistries.ITEM.getValue(MonolithF35B.id(picked().id)); if (item == Items.AIR) return;
        ItemStack s = new ItemStack(item); int slot = minecraft.player.getInventory().getSelectedSlot();
        minecraft.player.getInventory().setItem(slot, s); minecraft.gameMode.handleCreativeModeItemAdd(s, 36 + slot);
        said = Menu.t("taken", picked().name()); saidAt = System.currentTimeMillis(); click(0.9f);
    }
    private void click(float pitch) { minecraft.getSoundManager().play(SimpleSoundInstance.forUI(MonolithF35B.SND_SERVO, pitch, 0.5f)); }
    private void choose(Catalog.Entry e) { if (e != picked()) { PICK.put(group, e.id); came = 0; zoom = 1; click(1.6f); } }
    private void step(int by) {
        List<Catalog.Entry> l = Catalog.of(group); if (l.isEmpty()) return;
        int i = Math.floorMod(l.indexOf(picked()) + by, l.size()); choose(l.get(i));
        if (i < scrollTo) scrollTo = i; else if (i >= scrollTo + rows()) scrollTo = i - rows() + 1;
    }
    private void group(int by) { int i = java.util.Arrays.asList(Catalog.GROUPS).indexOf(group); open(Catalog.GROUPS[Math.floorMod(i + by, Catalog.GROUPS.length)], null); scroll = scrollTo = 0; zoom = 1; click(1.3f); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        float x = (float) e.x() * unit(), y = (float) e.y() * unit(), w = wide(); fit();
        if (over(x, y, 44, Menu.H - 66, 170)) { onClose(); return true; }
        if (canTake() && over(x, y, w - 314, Menu.H - 74, 270)) { take(); return true; }
        if (y > 48 && y < 112) for (int i = 0; i < Catalog.GROUPS.length; i++) { float[] p = place(i); if (x > p[0] - 14 && x < p[0] + p[1] + 14) { if (!Catalog.GROUPS[i].equals(group)) { open(Catalog.GROUPS[i], null); scroll = scrollTo = 0; zoom = 1; click(1.3f); } return true; } }
        if (x < 340 && y > TOP && y < TOP + rows() * ROW) { int i = (int) ((y - TOP) / ROW + scroll + 0.01f); List<Catalog.Entry> l = Catalog.of(group); if (i >= 0 && i < l.size()) choose(l.get(i)); return true; }
        grab = true; return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (grab) { float d = (float) dx * unit() * 0.0052f; yaw += d; turn = d * 0.6f; idle = System.nanoTime(); } return true; }
    @Override public boolean mouseReleased(MouseButtonEvent e) { grab = false; idle = System.nanoTime(); return true; }
    @Override public boolean mouseScrolled(double x, double y, double h, double v) { if (x * unit() < 340) scrollTo -= (float) v * 2; else zoom = Mth.clamp(zoom * (1 + 0.07f * (float) v), 0.6f, 1.7f); return true; }
    @Override
    public boolean keyPressed(KeyEvent e) {
        switch (e.key()) {
            case org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN, org.lwjgl.glfw.GLFW.GLFW_KEY_S -> step(1); case org.lwjgl.glfw.GLFW.GLFW_KEY_UP, org.lwjgl.glfw.GLFW.GLFW_KEY_W -> step(-1);
            case org.lwjgl.glfw.GLFW.GLFW_KEY_RIGHT, org.lwjgl.glfw.GLFW.GLFW_KEY_D, org.lwjgl.glfw.GLFW.GLFW_KEY_TAB -> group(1); case org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT, org.lwjgl.glfw.GLFW.GLFW_KEY_A -> group(-1);
            case org.lwjgl.glfw.GLFW.GLFW_KEY_ENTER, org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE -> { if (canTake()) take(); }
            default -> { return super.keyPressed(e); }
        }
        return true;
    }
}
