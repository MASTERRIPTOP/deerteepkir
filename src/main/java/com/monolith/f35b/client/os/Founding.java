package com.monolith.f35b.client.os;

import com.monolith.f35b.client.suit.ChevronScreen;
import com.monolith.f35b.client.suit.Chevrons;
import com.monolith.f35b.client.suit.Marks;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.war.War;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/**
 * The form for a country of one's own. It is filled in from the start, a name, a tag, two colours and a flag that nobody else has, so that one press is
 * enough; every part of it can be changed, and what the others will see is shown at once.
 */
final class Founding {
    /** The second colour of a flag. */
    private static final int[] SECOND = {0xF4F4F0, 0x15191B, 0xF2C230, 0xC8342C, 0x2C5FB8, 0x2E8B4A, 0x58B8E8, 0xE07A2A, 0x7A4AA8, 0x8A949A};
    static final int DESIGNS = 12;
    private static final Random DICE = new Random();
    final Ui.Field name = new Ui.Field(L("Название", "Name"), 24), tag = new Ui.Field(L("Метка", "Tag"), 4);
    int colour, second, design; String ready = ""; boolean drawn;
    private boolean list; private String auto = "", seen = ""; private int made = -1; private byte[] cloth;

    Founding() { dice(); }

    // ------------------------------------------------------------------ a suggestion
    private static final String[] RU1 = {"Северная", "Южная", "Стальная", "Вольная", "Чёрная", "Полярная", "Огненная", "Тёмная", "Золотая", "Каменная", "Железная", "Степная", "Морская", "Горная", "Ночная", "Новая", "Дикая", "Грозовая", "Янтарная", "Лесная", "Туманная", "Медная"},
            RU2 = {"Республика", "Империя", "Федерация", "Орда", "Лига", "Застава", "Коммуна", "Держава", "Крепость", "Артель", "Стая", "Гвардия", "Земля", "Вольница", "Династия", "Армада"},
            EN1 = {"Northern", "Southern", "Steel", "Free", "Black", "Polar", "Fiery", "Dark", "Golden", "Stone", "Iron", "Steppe", "Marine", "Highland", "Night", "New", "Wild", "Thunder", "Amber", "Forest", "Misty", "Copper"},
            EN2 = {"Republic", "Empire", "Federation", "Horde", "League", "Outpost", "Commune", "Realm", "Citadel", "Guild", "Pack", "Guard", "Land", "Freehold", "Dynasty", "Armada"};
    private static boolean named(String s) { for (Lands.Nation n : Lands.ALL.values()) if (n.name().equalsIgnoreCase(s)) return true; return false; }
    private static boolean tagged(String s) { for (Lands.Nation n : Lands.ALL.values()) if (n.tag().equalsIgnoreCase(s)) return true; return false; }
    /** A colour that is another country's already; when all sixteen are taken they may be shared. */
    static boolean taken(int c) { java.util.Set<Integer> u = new java.util.HashSet<>(); for (Lands.Nation n : Lands.ALL.values()) u.add(Math.floorMod(n.colour(), War.COLOURS.length)); return u.size() < War.COLOURS.length && u.contains(c); }
    void dice() {
        String s = ""; for (int i = 0; i < 40 && (s.isEmpty() || named(s)); i++) s = L(RU1[DICE.nextInt(RU1.length)] + " " + RU2[DICE.nextInt(RU2.length)], EN1[DICE.nextInt(EN1.length)] + " " + EN2[DICE.nextInt(EN2.length)]);
        name.put(s); tag.put(auto = tagFor(s)); seen = s; for (int i = 0; i < 80; i++) { colour = DICE.nextInt(War.COLOURS.length); if (!taken(colour)) break; }
        do second = DICE.nextInt(SECOND.length); while (near(War.COLOURS[colour], SECOND[second])); design = DICE.nextInt(DESIGNS); ready = ""; drawn = false;
    }
    private static boolean near(int a, int b) { return Math.abs((a >> 16 & 255) - (b >> 16 & 255)) + Math.abs((a >> 8 & 255) - (b >> 8 & 255)) + Math.abs((a & 255) - (b & 255)) < 170; }
    /** The first tag made of the letters of a name that nobody has. */
    static String tagFor(String s) {
        List<String> w = new ArrayList<>(); for (String q : s.toUpperCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) if (!q.isEmpty()) w.add(q); if (w.isEmpty()) return "";
        List<String> c = new ArrayList<>(); String a = w.get(0), b = w.size() > 1 ? w.get(1) : "";
        if (!b.isEmpty()) { c.add(cut(a, 1) + cut(b, 2)); c.add(cut(a, 2) + cut(b, 1)); c.add(cut(a, 2) + cut(b, 2)); } c.add(cut(a, 3)); c.add(cut(a, 4)); if (!b.isEmpty()) { c.add(cut(b, 3)); c.add(cut(b, 4)); } for (int i = 1; i < 10; i++) c.add(cut(a, 2) + i);
        for (String q : c) if (q.length() >= 2 && !tagged(q)) return q; return c.get(0);
    }
    private static String cut(String s, int n) { return s.substring(0, Math.min(n, s.length())); }

    // ------------------------------------------------------------------ the flag
    /** Which paint lies at this point of a pattern: 0 the colour of the country, 1 the second colour, 2 and 3 the same two darker. */
    static int at(int d, double x, double y) {
        double r = x - .5, q = y - .5;
        return switch (d) {
            case 0 -> y < 1 / 3.0 ? 0 : y < 2 / 3.0 ? 1 : 2;
            case 1 -> y < .5 ? 1 : 0;
            case 2 -> x < .3 || x > .7 ? 0 : 1;
            case 3 -> Math.abs(x - .36) < .07 || Math.abs(q) < .115 ? 1 : 0;
            case 4 -> x + y < .92 ? 0 : x + y > 1.08 ? 2 : 1;
            case 5 -> Math.abs(x - y) < .1 || Math.abs(x + y - 1) < .1 ? 1 : 0;
            case 6 -> { double k = r * r * 2.78 + q * q; yield k < .05 ? 0 : k < .1 ? 1 : 0; }
            case 7 -> star(r * 5 / 3, q, .34) ? 1 : 0;
            case 8 -> x < .42 * (1 - Math.abs(q) * 2) ? 1 : y < .5 ? 0 : 2;
            case 9 -> x < .4 && y < .5 ? star((x - .2) * 5 / 3, y - .25, .17) ? 1 : 2 : (int) (y * 6) % 2 == 0 ? 0 : 1;
            case 10 -> x < .5 == y < .5 ? 0 : 1;
            default -> { double w = .035 + .05 * y; yield Math.abs(r) < w && y > .14 && y < .86 ? 1 : y > .86 ? 3 : Math.abs(r) < w + .05 && y > .08 ? 0 : 2; }                  // the Monolith
        };
    }
    /** A star with five points, its middle at nought. */
    private static boolean star(double x, double y, double r) {
        double a = Math.atan2(x, -y), l = Math.hypot(x, y); a = Math.abs(a % (Math.PI * .4)); if (a > Math.PI * .2) a = Math.PI * .4 - a;
        double inner = r * .382, k = inner * Math.sin(Math.PI * .2), h = r - inner * Math.cos(Math.PI * .2); return l * Math.cos(a) * k + l * Math.sin(a) * h < r * k;
    }
    private static int paint(int k, int a, int b) { return k == 0 ? a : k == 1 ? b : mix(k == 2 ? a : b, 0x101416, .42f) & 0xFFFFFF; }
    /** The whole cloth, as it is sewn onto sleeves and hoisted on poles. */
    static byte[] sew(int design, int a, int b) {
        int[] p = new int[Look.FLAG_W * Look.FLAG_H]; for (int y = 0; y < Look.FLAG_H; y++) for (int x = 0; x < Look.FLAG_W; x++) p[y * Look.FLAG_W + x] = paint(at(design, (x + .5) / Look.FLAG_W, (y + .5) / Look.FLAG_H), a, b);
        return Chevrons.pack(p);
    }
    private static void small(Ui u, int d, int a, int b, int X, int Y, int w, int h) {
        for (int y = 0; y < h; y++) for (int x = 0, from = 0; x < w; x++) { int k = at(d, (x + .5) / w, (y + .5) / h); if (x + 1 < w && at(d, (x + 1.5) / w, (y + .5) / h) == k) continue; u.box(X + from, Y + y, x + 1 - from, 1, 0xFF000000 | paint(k, a, b)); from = x + 1; }
    }
    private static void ready(Ui u, String f, int x, int y, int w, int h) { int i = Look.FLAGS.indexOf(f); if (i >= 0) u.g.blit(RenderPipelines.GUI_TEXTURED, Marks.SHEET, x, y, i % 8 * 12 + 1f, Marks.v(i) + 1f, w, h, 10, Marks.ROWS[i], Marks.SW, Marks.SH); }
    private byte[] cloth() {
        if (drawn) { byte[] b = Minecraft.getInstance().player.getAttached(Look.BANNER); if (b != null && b.length == Look.FLAG_BYTES) return b; }
        int k = (colour * SECOND.length + second) * DESIGNS + design; if (k != made || cloth == null) { made = k; cloth = sew(design, War.COLOURS[colour], SECOND[second]); } return cloth;
    }

    // ------------------------------------------------------------------ the form
    static final int HIGH = 128;
    /** Draws it; true in the moment the country is founded. */
    boolean frame(Ui u, int X, int y, int W, int price, long money) {
        if (!name.get().equals(seen)) { boolean own = !tag.get().equals(auto); seen = name.get(); if (!own) tag.put(auto = tagFor(seen)); }                        // the tag follows the name until he writes one himself
        int rgb = War.COLOURS[colour], fw = 80, fh = 48, rx = X + fw + 8, rw = W - fw - 8;
        u.box(X - 1, y - 1, fw + 2, fh + 2, 0xFF35444A); if (!ready.isEmpty()) ready(u, ready, X, y, fw, fh); else { Identifier i = Chevrons.texture(cloth()); if (i != null) u.image(i, X, y, fw, fh); }
        u.field(name, rx, y, rw - 58, 16); u.spot("another", rx + rw - 54, y, 54, 16); if (u.button(L("Другая", "Another"), rx + rw - 54, y, 54, 16)) dice();
        u.field(tag, rx, y + 20, 50, 16); String t = tag.get().strip().toUpperCase(Locale.ROOT); u.text("[" + (t.isEmpty() ? "?" : t) + "] ", rx + 57, y + 24, 0xFF000000 | rgb); u.text(Minecraft.getInstance().player.getGameProfile().name(), rx + 57 + u.font.width("[" + (t.isEmpty() ? "?" : t) + "] "), y + 24, INK, rw - 60 - u.font.width("[" + t + "] "));
        String no = !named(name.get().strip()) ? tagged(t) ? L("Метка занята: " + t, "This tag is taken: " + t) : "" : L("Такая страна уже есть", "There is such a country"); u.text(no.isEmpty() ? L("так тебя увидят в чате и над головой", "this is how the others will see you") : no, rx, y + 40, no.isEmpty() ? DIM : RED, rw);
        y += fh + 6;
        for (int i = 0; i < 16; i++) { int x = X + i * 15; boolean busy = taken(i) && i != colour; u.soft(x, y, 13, 12, busy ? mix(0xFF000000 | War.COLOURS[i], BACK, .72f) : 0xFF000000 | War.COLOURS[i]); if (i == colour) u.frame(x - 1, y - 1, 15, 14, INK); if (!busy && u.tapped(x - 1, y - 1, 15, 14)) { colour = i; if (!list) { ready = ""; drawn = false; } } }
        u.text(L("цвет страны", "colour"), X + 246, y + 2, DIM, W - 246); y += 16;
        for (int i = 0; i < SECOND.length; i++) { int x = X + i * 15; u.soft(x, y, 13, 12, 0xFF4A5A5E); u.box(x + 1, y + 1, 11, 10, 0xFF000000 | SECOND[i]); if (i == second) u.frame(x - 1, y - 1, 15, 14, INK); if (u.tapped(x - 1, y - 1, 15, 14)) { second = i; ready = ""; drawn = false; } }
        u.text(L("второй цвет флага", "second colour of the flag"), X + 156, y + 2, DIM, W - 156); y += 17;
        if (list) { int k = 16, cw = Math.min(21, W / k); for (int i = 0; i < Look.FLAGS.size(); i++) { int x = X + i % k * cw, q = y + i / k * 12; String f = Look.FLAGS.get(i); if (f.equals(ready)) u.box(x - 1, q - 1, cw - 1, 12, INK); ready(u, f, x, q, cw - 3, 10); if (u.tapped(x, q - 1, cw, 12)) { ready = f; drawn = false; } } }
        else { int cw = Math.min(28, W / DESIGNS); for (int i = 0; i < DESIGNS; i++) { int x = X + i * cw; boolean on = i == design && ready.isEmpty() && !drawn; if (on) u.box(x - 1, y - 1, cw - 1, 17, INK); small(u, i, rgb, SECOND[second], x, y, cw - 3, 15); u.spot("pattern:" + i, x, y, cw - 3, 15); if (u.tapped(x, y - 1, cw, 17)) { design = i; ready = ""; drawn = false; } } }
        y += 25;
        u.spot("ready", X, y, 74, 17); if (u.button(list ? L("Узоры", "Patterns") : L("Готовые", "Ready ones"), X, y, 62, 17)) list = !list; if (u.button(L("Нарисовать", "Draw"), X + 65, y, 66, 17, true, drawn)) { var back = Minecraft.getInstance().screen; Minecraft.getInstance().setScreen(ChevronScreen.flag(back, () -> { drawn = true; ready = ""; })); }
        boolean can = no.isEmpty() && money >= price && name.get().strip().length() >= 3 && t.matches("[\\p{L}\\p{N}]{2,4}"); int bx = X + 137, bw = W - 137; u.spot("found", bx, y, bw, 17);
        return u.button(price <= 0 ? L("Создать страну · бесплатно", "Found it · free") : L("Создать за ", "Found it for ") + Lands.num(price) + L(" кр", " cr") + (money < price ? L(" · у тебя ", " · you have ") + Lands.num(money) : ""), bx, y, bw, 17, can, true);
    }
    /** What goes to the server. */
    CompoundTag form() {
        CompoundTag t = new CompoundTag(); t.putString("name", name.get().strip()); t.putString("tag", tag.get().strip()); t.putInt("color", colour); if (!ready.isEmpty()) t.putString("flag", ready); else t.putByteArray("cloth", cloth()); return t;
    }
}
