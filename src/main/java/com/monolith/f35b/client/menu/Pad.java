package com.monolith.f35b.client.menu;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.Optics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What a screen of the menu is pressed with: large plates for a thumb, drawn in units of 1/864 of the height. A screen begins it before every picture and hands it every click. */
final class Pad {
    record Hit(String id, float x, float y, float w, float h, Runnable go) { boolean has(float px, float py) { return px >= x && px < x + w && py >= y && py < y + h; } }
    final List<Hit> hits = new ArrayList<>(); private final Map<String, Float> hot = new HashMap<>();
    /** Where the hand is, how much time has passed, how far the screen has come, and which of the plates the arrow keys stand on. */
    float ux, uy, dt, a = 1; int focus = -1; private boolean open = true;
    /** Plates that lie outside this strip can not be pressed. */
    float top = -1e9f, low = 1e9f;

    void begin(float ux, float uy, float dt, float a) { this.ux = ux; this.uy = uy; this.dt = dt; this.a = a; hits.clear(); top = -1e9f; low = 1e9f; open = a > 0.5f; }
    int ink(float k) { return (int) (Mth.clamp(a * k, 0, 1) * 255) << 24; }
    static float wide(Component c, float px, boolean head) { return Minecraft.getInstance().font.width(c.copy().withStyle(q -> q.withFont(head ? Optics.HEAD : Optics.UI))) * px / 16f; }
    static Component c(String s) { return Component.literal(s); }
    /** Writes it as large as asked, or as much smaller as the room wants it. */
    static void fit(GuiGraphics g, String s, float px, float x, float y, float align, float room, boolean head, int col) { Component t = c(s); float w = wide(t, px, head), k = Math.min(1, room / Math.max(1, w)); if (head) Menu.head(g, t, px * k, x, y, align, col); else Menu.text(g, t, px * k, x, y, align, col); }

    /** Remembers a place that can be pressed and says how much it glows. */
    float hit(String id, float x, float y, float w, float h, Runnable go) {
        int n = hits.size(); float t = Math.max(y, top), b = Math.min(y + h, low); if (b <= t) return 0; Hit q = new Hit(id, x, t, w, b - t, go); hits.add(q); boolean on = open && (q.has(ux, uy) || focus == n); float k = hot.getOrDefault(id, 0f);
        if (on && k < 0.02f && q.has(ux, uy)) sound(true, 1.9f, 0.10f); k += ((on ? 1 : 0) - k) * Math.min(1, dt * 0.35f + 0.08f); hot.put(id, k); return k;
    }
    static void sound(boolean soft, float pitch, float loud) { Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(soft ? MonolithF35B.SND_LOCK : MonolithF35B.SND_SERVO, pitch, loud)); }
    boolean click(float x, float y) { for (int i = hits.size() - 1; i >= 0; i--) if (hits.get(i).has(x, y)) { focus = -1; press(i); return true; } return false; }
    void press(int i) { sound(false, 1.5f, 0.55f); hits.get(i).go.run(); }
    boolean press(String id) { for (int i = 0; i < hits.size(); i++) if (hits.get(i).id.equals(id)) { press(i); return true; } return false; }

    /** The one that matters most: amber all over. */
    void primary(GuiGraphics g, String id, float x, float y, float w, float h, int icon, String big, String small, Runnable go) {
        float k = hit(id, x, y, w, h, go), grow = 4 * k; int i = ink(1); g.fillGradient((int) (x - grow), (int) (y - grow), (int) (x + w + grow), (int) (y + h + grow), Menu.mix(0xFFB03A, 0xFFC860, k) | i, Menu.mix(0xE08A1E, 0xFFB03A, k) | i); g.fill((int) (x - grow), (int) (y + h + grow - 5), (int) (x + w + grow), (int) (y + h + grow), 0xB06A10 | i);
        float s = Math.min(54, h - 30), px = Math.min(50, h * 0.5f), tx = icon < 0 ? x + 26 : x + 34 + s; if (icon >= 0) Menu.icon(g, icon, x + 20, y + h / 2 - s / 2, s, 0x14100A | i); boolean two = small != null && !small.isEmpty();
        fit(g, big.toUpperCase(java.util.Locale.ROOT), px, tx, y + h / 2 + (two ? px * 0.14f : px * 0.36f), 0, w - (tx - x) - 24, true, 0x14100A | i); if (two) fit(g, small, 19, tx + 2, y + h / 2 + px * 0.14f + 26, 0, w - (tx - x) - 24, false, 0x3A2A10 | i);
    }
    /** A plate with a sign, a name and a word about it. */
    void tile(GuiGraphics g, String id, float x, float y, float w, float h, int icon, String name, String note, Runnable go) {
        float k = hit(id, x, y, w, h, go); g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Menu.mix(0x101214, 0x262019, k) | ink(0.76f + 0.16f * k)); g.fill((int) x, (int) (y + h * (0.5f - 0.5f * k)), (int) x + 4, (int) (y + h * (0.5f + 0.5f * k)), 0xFFB03A | ink(1)); g.fill((int) x, (int) (y + h - 2), (int) (x + w), (int) (y + h), 0xFFFFFF | ink(0.07f));
        float s = Math.min(40, h - 30), tx = x + 32 + s + 4 * k, room = w - (tx - x) - 12; Menu.icon(g, icon, x + 18 + 4 * k, y + h / 2 - s / 2, s, Menu.mix(0xC9C5BB, 0xFFB03A, k) | ink(1)); boolean two = note != null && !note.isEmpty();
        fit(g, name.toUpperCase(java.util.Locale.ROOT), 25, tx, y + h / 2 + (two ? -1 : 9), 0, room, true, Menu.mix(0xDAD6CC, 0xFFFFFF, k) | ink(1)); if (two) fit(g, note, 17, tx, y + h / 2 + 21, 0, room, false, Menu.mix(0x8E8B83, 0xFFC87A, k) | ink(1));
    }
    /** A small one; returns its width. */
    float pill(GuiGraphics g, String id, float x, float y, float h, int icon, String s, boolean lit, Runnable go) {
        float w = pillWide(s, icon), k = hit(id, x, y, w, h, go); if (lit) g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Menu.mix(0xE08A1E, 0xFFC860, k) | ink(1)); else { g.fill((int) x, (int) y, (int) (x + w), (int) (y + h), Menu.mix(0x101214, 0x262019, k) | ink(0.76f)); g.fill((int) x, (int) (y + h - 2), (int) (x + w), (int) (y + h), 0xFFB03A | ink(0.28f + 0.7f * k)); }
        int c = lit ? 0x14100A : Menu.mix(0xC9C5BB, 0xFFFFFF, k); if (icon >= 0) Menu.icon(g, icon, x + 14, y + h / 2 - 11, 22, (lit ? 0x14100A : Menu.mix(0xA9A69D, 0xFFB03A, k)) | ink(1)); Menu.text(g, c(s), 20, x + (icon >= 0 ? 46 : 18), y + h / 2 + 7, 0, c | ink(1)); return w;
    }
    static float pillWide(String s, int icon) { return wide(c(s), 20, false) + (icon >= 0 ? 62 : 36); }
    /** A square with a sign in it. */
    void knob(GuiGraphics g, String id, float x, float y, float s, int icon, String sign, boolean live, Runnable go) {
        float k = live ? hit(id, x, y, s, s, go) : 0; g.fill((int) x, (int) y, (int) (x + s), (int) (y + s), Menu.mix(0x1C2023, 0x3A3020, k) | ink(live ? 0.95f : 0.4f)); g.fill((int) x, (int) (y + s - 3), (int) (x + s), (int) (y + s), 0xFFB03A | ink((live ? 0.35f : 0.1f) + 0.6f * k)); int c = (live ? Menu.mix(0xDAD6CC, 0xFFB03A, k) : 0x5A5C5E) | ink(1);
        if (icon >= 0) Menu.icon(g, icon, x + s * 0.24f, y + s * 0.24f, s * 0.52f, c); else Menu.head(g, c(sign), s * 0.62f, x + s / 2, y + s * 0.71f, 0.5f, c);
    }
}
