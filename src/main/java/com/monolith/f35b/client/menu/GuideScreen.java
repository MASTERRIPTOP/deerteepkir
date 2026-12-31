package com.monolith.f35b.client.menu;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.Optics;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * How things work, a page for each subject. It is opened from the menu in the middle of a game: there is a great deal in this mod that nobody
 * finds by pressing keys. The keys are written the way this player has bound them.
 */
public final class GuideScreen extends Screen {
    /** The pages, in the order of the list. Their words are in the language files: menu.monolith_f35b.guide.<name> and .text */
    public static final String[] PAGES = {"start", "tank", "plane", "auto", "heli", "hook", "cargo", "carrier", "strike", "defence", "space", "arms", "shells", "lock", "captive", "acts", "camera", "citadel", "base", "server"};
    private static int page;
    private final Screen back; private float shown, scroll, most; private boolean grab;

    public GuideScreen(Screen back) { super(Menu.t("guide")); this.back = back; }
    public static void open(int p) { page = Math.max(0, Math.min(PAGES.length - 1, p)); }
    public static int page() { return page; }

    @Override protected void init() {
        float left = Math.max(56, (width * (float) Menu.H / height) * 0.052f), pitch = Math.min(56, (Menu.H - 250 - 80) / (float) (PAGES.length + 1));
        for (int i = 0; i < PAGES.length; i++) { int k = i; addRenderableWidget(new Menu.Line(i, left, 236 + i * pitch, 400, pitch - 6, Math.min(32, pitch * 0.6f), Menu.t("guide." + PAGES[i]), null, () -> { page = k; scroll = 0; }, height)); }
        addRenderableWidget(new Menu.Line(PAGES.length, left, 236 + PAGES.length * pitch + 16, 400, pitch - 6, Math.min(32, pitch * 0.6f), CommonComponents.GUI_BACK, null, this::onClose, height));
    }
    @Override public boolean isPauseScreen() { return true; }
    @Override public void onClose() { minecraft.setScreen(back); }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { renderBlurredBackground(g); }

    private static String key(KeyMapping k) { return k == null ? "?" : k.getTranslatedKeyMessage().getString(); }
    /** The words of a page with the player's own keys in them. */
    public static String words(String name) {
        var o = net.minecraft.client.Minecraft.getInstance().options;
        return Menu.t("guide." + name + ".text").getString()
                .replace("{engine}", key(KeyBinds.ENGINE)).replace("{up}", key(KeyBinds.UP)).replace("{down}", key(KeyBinds.DOWN)).replace("{gear}", key(KeyBinds.GEAR)).replace("{brake}", key(KeyBinds.BRAKE))
                .replace("{burner}", key(KeyBinds.AFTERBURNER)).replace("{flares}", key(KeyBinds.FLARES)).replace("{coax}", key(KeyBinds.COAX)).replace("{auto}", key(KeyBinds.VTOL)).replace("{hook}", key(KeyBinds.UNHOOK)).replace("{seat}", key(KeyBinds.SEAT))
                .replace("{hud}", key(KeyBinds.HUD)).replace("{look}", key(KeyBinds.LOOK)).replace("{pda}", key(KeyBinds.PDA)).replace("{sneak}", key(o.keyShift)).replace("{use}", key(o.keyUse))
                .replace("{fwd}", key(o.keyUp)).replace("{back}", key(o.keyDown)).replace("{left}", key(o.keyLeft)).replace("{right}", key(o.keyRight))
                .replace("{fire}", key(o.keyAttack)).replace("{swap}", key(o.keySwapOffhand));
    }
    private float width(String s, float px) { return font.width(Component.literal(s).withStyle(q -> q.withFont(Optics.UI))) * px / 16f; }
    /** Broken into lines no wider than the column; an empty one between paragraphs. */
    private List<String> lines(String text, float px, float wide) {
        List<String> out = new ArrayList<>();
        for (String par : text.split("\\n|\n")) {
            StringBuilder l = new StringBuilder();
            for (String w : par.trim().split(" ")) {
                if (l.length() > 0 && width(l + " " + w, px) > wide) { out.add(l.toString()); l.setLength(0); }
                if (l.length() > 0) l.append(' ');
                l.append(w);
            }
            out.add(l.toString()); out.add("");
        }
        return out;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        shown = Math.min(1, shown + dt * 0.12f); float a = shown * (2 - shown);
        Menu.begin(g);
        int w = (int) Menu.wide(g) + 1, ink = (int) (a * 255) << 24; float left = Math.max(56, w * 0.052f);
        g.fill(0, 0, w, Menu.H, (int) (a * 150) << 24 | 0x040506); Menu.shade(g, 0, 900, false, (int) (a * 235) << 24 | 0x040506);
        float end = Menu.spread(g, "MONOLITH", 84, left - 4, 150, 3 + 14 * (1 - a), 0xF1EDE4 | ink);
        g.fill((int) left, 168, (int) (left + (end - left) * a), 171, 0xFFB03A | ink); Menu.spread(g, Menu.upper(Menu.t("guide")), 22, left, 202, 4, 0xFFC87A | ink);
        // the page: its name, then its words
        float x = Math.max(560, left + 470), wide = w - x - 60, px = wide < 700 ? 22 : 26, step = px * 1.42f, top = 150;
        Menu.head(g, Component.literal(Menu.upper(Menu.t("guide." + PAGES[page]))), 44, x, top, 0, 0xF4F1EA | ink);
        g.fill((int) x, (int) top + 16, (int) (x + 90 * a), (int) top + 19, 0xFFB03A | ink);
        List<String> l = lines(words(PAGES[page]), px, wide);
        float room = Menu.H - (top + 60) - 40; most = Math.max(0, l.size() * step - room); scroll = Math.max(0, Math.min(most, scroll));
        float y = top + 70 - scroll;
        for (String s : l) { if (!s.isEmpty() && y > top + 44 && y < Menu.H - 26) Menu.text(g, Component.literal(s), px, x, y, 0, 0xDAD6CC | ink); y += s.isEmpty() ? step * 0.45f : step; }      // what is above or below the page is left out
        if (most > 0) { float bar = room * room / (room + most), at = top + 60 + (room - bar) * (scroll / most); g.fill(w - 34, (int) at, w - 30, (int) (at + bar), 0x80FFB03A); }
        Menu.end(g);
        for (var c : children()) if (c instanceof Renderable r) r.render(g, mx, my, dt);
    }
    @Override public boolean mouseScrolled(double mx, double my, double h, double v) { scroll -= (float) v * 60; return true; }
    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) { if (super.mouseClicked(e, twice)) return true; grab = true; return true; }
    @Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { if (grab) scroll -= (float) dy * Menu.H / height; return true; }      // a finger on a phone drags the page
    @Override public boolean mouseReleased(MouseButtonEvent e) { grab = false; return super.mouseReleased(e); }
}
