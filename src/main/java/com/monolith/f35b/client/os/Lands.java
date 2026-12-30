package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.suit.Chevrons;
import com.monolith.f35b.client.suit.Marks;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.war.War;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.monolith.f35b.client.os.Os.L;

/** What this side knows of the countries, the front, the market and of oneself, and what is drawn of it over the game. */
public final class Lands {
    public record Nation(String id, String name, String tag, String lead, String flag, String motto, int colour, int join, int capital, int men, int on, int held, int taken, boolean full) { public int rgb() { return 0xFF000000 | War.COLOURS[Math.floorMod(colour, War.COLOURS.length)]; } }
    public record Cell(int cell, String own, String by, float prog, int st, long at, int shield) { }
    public static final Map<String, Nation> ALL = new LinkedHashMap<>(); private static final Map<String, byte[]> CLOTH = new HashMap<>();
    public static String me = "";
    public static CompoundTag mine = new CompoundTag(), front = new CompoundTag(), market = new CompoundTag();
    public static final Map<Integer, Cell> CELLS = new HashMap<>(); public static byte[] kinds = new byte[0]; public static int n = 0, size = 512, cx, cz; public static long frontAt, mineAt, marketAt;
    public static final List<String[]> TALK = new ArrayList<>(); static int[] talkAt;

    public static List<CompoundTag> list(CompoundTag t, String k) { ListTag l = t.getListOrEmpty(k); List<CompoundTag> o = new ArrayList<>(l.size()); for (int i = 0; i < l.size(); i++) o.add(l.getCompoundOrEmpty(i)); return o; }
    public static List<String> words(CompoundTag t, String k) { ListTag l = t.getListOrEmpty(k); List<String> o = new ArrayList<>(l.size()); for (int i = 0; i < l.size(); i++) o.add(l.getStringOr(i, "")); return o; }
    static CompoundTag home() { return mine.getCompoundOrEmpty("in"); }
    static int role() { return mine.getIntOr("role", 0); }
    static int level() { return mine.getIntOr("level", 1); }
    static long money() { return mine.getLongOr("money", 0); }
    static String tier() { return mine.getStringOr("tier", ""); }
    static String call() { return mine.getStringOr("call", ""); }
    /** Asked in every picture, so it is kept. */
    static boolean accents;
    static boolean perk(String k) { return words(mine, "perks").contains(k); }
    static void ask(String what) { Os.send("w.open", "w", what); }
    static void leave() { ALL.clear(); CLOTH.clear(); CELLS.clear(); TALK.clear(); me = ""; mine = new CompoundTag(); front = new CompoundTag(); market = new CompoundTag(); kinds = new byte[0]; n = 0; frontAt = mineAt = marketAt = 0; zone = entered = null; talkAt = null; accents = false; }

    static boolean hear(String op, CompoundTag t) {
        switch (op) {
            case "nations" -> { ALL.clear(); for (CompoundTag c : list(t, "list")) ALL.put(c.getStringOr("id", ""), new Nation(c.getStringOr("id", ""), c.getStringOr("n", "?"), c.getStringOr("t", "?"), c.getStringOr("lead", "?"), c.getStringOr("f", ""), c.getStringOr("m", ""), c.getIntOr("c", 0), c.getIntOr("j", 0), c.getIntOr("cap", -1), c.getIntOr("men", 0), c.getIntOr("on", 0), c.getIntOr("held", 0), c.getIntOr("taken", 0), c.getBooleanOr("full", false))); me = t.getStringOr("me", ""); }
            case "welcome" -> WelcomeScreen.come(t);
            case "cloth" -> CLOTH.put(t.getStringOr("id", ""), t.getByteArray("d").orElse(new byte[0]));
            case "mine" -> { mine = t; mineAt = System.currentTimeMillis(); me = t.getStringOr("nation", ""); accents = perk("accents"); }
            case "market" -> { market = t; marketAt = System.currentTimeMillis(); }
            case "front" -> { front = t; frontAt = System.currentTimeMillis(); n = t.getIntOr("n", 0); size = Math.max(1, t.getIntOr("size", 512)); cx = t.getIntOr("cx", 0); cz = t.getIntOr("cz", 0); kinds = t.getByteArray("kinds").orElse(new byte[0]); CELLS.clear(); for (CompoundTag c : list(t, "cells")) CELLS.put(c.getIntOr("c", 0), new Cell(c.getIntOr("c", 0), c.getStringOr("o", ""), c.getStringOr("b", ""), c.getFloatOr("p", 0), c.getIntOr("st", 0), c.getLongOr("at", 0), c.getIntOr("sh", 0))); }
            case "card" -> { Os.card(L(t.getStringOr("ru", ""), t.getStringOr("en", "")), L(t.getStringOr("ru2", ""), t.getStringOr("en2", "")), t.getIntOr("c", -1)); }
            case "deal" -> { Os.note(L(t.getStringOr("ru", ""), t.getStringOr("en", "")) + ": " + name(t.getStringOr("i", "")) + " ×" + t.getIntOr("n", 0) + L(" за ", " for ") + num(t.getLongOr("v", 0)) + L(" кр", " cr")); Os.sound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.4f); }
            case "shock" -> Os.card(L("Биржа", "Market"), (t.getBooleanOr("up", true) ? L("Дефицит, цена растёт: ", "Short, the price goes up: ") : L("Большой завоз, цена падает: ", "Plenty, the price falls: ")) + name(t.getStringOr("i", "")), t.getBooleanOr("up", true) ? 0xFFF0B04A : 0xFF5AA8F4);
            case "alarm" -> { Os.card(L("АТАКА НА ОБЛАСТЬ ", "UNDER ATTACK: ") + t.getStringOr("c", ""), t.getStringOr("by", "?") + " · " + t.getIntOr("x", 0) + " / " + t.getIntOr("z", 0), 0xFFE8605A); Os.sound(SoundEvents.RAID_HORN.value(), 1f); Os.lead(t.getIntOr("x", 0), t.getIntOr("y", 64), t.getIntOr("z", 0), L("Область ", "Region ") + t.getStringOr("c", "")); }
            case "zone" -> { zone = t; zoneAt = System.currentTimeMillis(); }
            case "enter" -> { entered = t; enteredAt = System.currentTimeMillis(); }
            case "duty" -> { TALK.add(new String[]{"", fill(L(t.getStringOr("ru", ""), t.getStringOr("en", "")))}); while (TALK.size() > 60) TALK.remove(0); talkAt = t.contains("x") ? new int[]{t.getIntOr("x", 0), t.getIntOr("z", 0)} : null; }
            default -> { return false; }
        }
        return true;
    }
    public static String num(long v) { return String.format(java.util.Locale.ROOT, "%,d", v).replace(',', ' '); }
    private static final Map<String, ItemStack> STACKS = new HashMap<>();
    static ItemStack stack(String id) { return STACKS.computeIfAbsent(id, k -> { Identifier i = k.indexOf(':') < 0 ? MonolithF35B.id(k) : Identifier.tryParse(k); return i == null ? ItemStack.EMPTY : BuiltInRegistries.ITEM.getOptional(i).map(ItemStack::new).orElse(ItemStack.EMPTY); }); }
    static String name(String id) { ItemStack s = stack(id); return s.isEmpty() ? id : s.getHoverName().getString(); }
    private static final Pattern TOKEN = Pattern.compile("\\{([^}]+)\\}");
    private static String fill(String s) { Matcher m = TOKEN.matcher(s); StringBuilder b = new StringBuilder(); while (m.find()) { String k = m.group(1); m.appendReplacement(b, Matcher.quoteReplacement(k.startsWith("k:") ? "[" + (k.equals("k:gear") ? com.monolith.f35b.client.KeyBinds.GEAR : com.monolith.f35b.client.KeyBinds.AFTERBURNER).getTranslatedKeyMessage().getString().toUpperCase(java.util.Locale.ROOT) + "]" : k.startsWith("v:") ? com.monolith.f35b.entity.Workshop.ALL.containsKey(k.substring(2)) && !stack(k.substring(2)).isEmpty() ? name(k.substring(2)) : Os.vehicle(k.substring(2)) : name(k))); } return m.appendTail(b).toString(); }

    // ------------------------------------------------------------------ flags
    /** The picture of a flag and what of it: texture, u, v, width, height, sheet width, sheet height; null for a plain cloth in the colour of the country. */
    record Pic(Identifier id, float u, float v, int w, int h, int sw, int sh) { }
    static Pic flag(String nation) {
        Nation a = ALL.get(nation); if (a == null) return null; if (a.flag.equals(Look.CUSTOM)) { Identifier i = Chevrons.texture(CLOTH.get(nation)); return i == null ? null : new Pic(i, 0, 0, Look.FLAG_W, Look.FLAG_H, Look.FLAG_W, Look.FLAG_H); }
        int f = Look.FLAGS.indexOf(a.flag); return f < 0 ? null : new Pic(Marks.SHEET, f % 8 * 12 + 1f, Marks.v(f) + 1f, 10, Marks.ROWS[f], Marks.SW, Marks.SH);
    }
    static void flag(GuiGraphics g, String nation, int x, int y, int w, int h) {
        Nation a = ALL.get(nation); Pic p = flag(nation); if (p != null) g.blit(RenderPipelines.GUI_TEXTURED, p.id, x, y, p.u, p.v, w, h, p.w, p.h, p.sw, p.sh); else if (a != null) { g.fill(x, y, x + w, y + h, a.rgb()); if (h >= 9) { var f = Minecraft.getInstance().font; String s = f.plainSubstrByWidth(a.tag, w - 2); g.drawString(f, s, x + (w - f.width(s)) / 2 + 1, y + (h - 7) / 2, 0xFF101416, false); } }
        else g.fill(x, y, x + w, y + h, 0xFF4A5458);
    }

    // ------------------------------------------------------------------ the regions on a map
    static int cell(double x, double z) { int a = (int) Math.floor((x - cx) / size) + n / 2, b = (int) Math.floor((z - cz) / size) + n / 2; return a < 0 || b < 0 || a >= n || b >= n ? -1 : b * n + a; }
    static double west(int cell) { return cx + (cell % n - n / 2) * (double) size; }
    static double north(int cell) { return cz + (cell / n - n / 2) * (double) size; }
    static int kind(int cell) { return cell < 0 || cell >= kinds.length ? 0 : kinds[cell]; }
    static final String[] KIND = {"Поля", "Металл", "Нефть", "Город", "Завод"}, KINDS = {"Fields", "Metal", "Oil", "City", "Plant"}, SIGN = {"minecraft:wheat", "part_steel", "can_oil", "minecraft:emerald", "part_engine"};
    static String kindName(int k) { return L(KIND[k], KINDS[k]); }
    private static String own(int a, int b) { if (a < 0 || b < 0 || a >= n || b >= n) return ""; Cell c = CELLS.get(b * n + a); return c == null ? "" : c.own; }
    /** Colours of the countries over the land of a map, borders, signs of what the land gives. */
    static void draw(Ui u, MapView v, boolean signs, int chosen) {
        if (n == 0) return; int a0 = Math.max(0, (int) Math.floor((v.cx - v.w / 2.0 * v.s - cx) / size) + n / 2), a1 = Math.min(n - 1, (int) Math.floor((v.cx + v.w / 2.0 * v.s - cx) / size) + n / 2), b0 = Math.max(0, (int) Math.floor((v.cz - v.h / 2.0 * v.s - cz) / size) + n / 2), b1 = Math.min(n - 1, (int) Math.floor((v.cz + v.h / 2.0 * v.s - cz) / size) + n / 2); int px = (int) (size / v.s); boolean many = (a1 - a0 + 1) * (b1 - b0 + 1) > 160; long now = System.currentTimeMillis();
        for (int b = b0; b <= b1; b++) for (int a = a0; a <= a1; a++) {
            int i = b * n + a; Cell c = CELLS.get(i); int x = v.x(west(i)), y = v.y(north(i)), w = v.x(west(i) + size) - x, h = v.y(north(i) + size) - y; String o = c == null ? "" : c.own; Nation q = ALL.get(o);
            if (q != null) { int r = q.rgb(); u.box(x, y, w, h, Ui.fade(r, 0x60)); int e = Ui.fade(r, 0xE0); if (!own(a - 1, b).equals(o)) u.box(x, y, 1, h, e); if (!own(a + 1, b).equals(o)) u.box(x + w - 1, y, 1, h, e); if (!own(a, b - 1).equals(o)) u.box(x, y, w, 1, e); if (!own(a, b + 1).equals(o)) u.box(x, y + h - 1, w, 1, e); }
            else { u.box(x, y, w, 1, 0x30C8D8D0); u.box(x, y, 1, h, 0x30C8D8D0); }
            if (c != null && !c.by.isEmpty()) { Nation e = ALL.get(c.by); int r = e == null ? 0xFFFFFFFF : e.rgb(), k = (int) (h * c.prog); if (now / 350 % 2 == 0) u.frame(x, y, w, h, r); u.box(x, y + h - k, w, k, Ui.fade(r, 0x90)); }
            if (i == chosen) { u.frame(x, y, w, h, 0xFFFFFFFF); u.frame(x + 1, y + 1, w - 2, h - 2, 0x80FFFFFF); }
            if (q != null && px >= 14 && q.capital == i) star(u, x + w / 2, y + (px >= 40 ? 9 : h / 2), 0xFFFFE27A);
            if (signs && px >= 22 && !many) { float k = Math.min(1, px / 44f); int z = (int) (16 * k); u.g.pose().pushMatrix(); u.g.pose().translate(x + w - z - 2, y + h - z - 2); u.g.pose().scale(k, k); u.item(stack(SIGN[kind(i)]), 0, 0); u.g.pose().popMatrix(); }
            if (signs && px >= 40) u.g.drawString(u.font, War.code(i, n), x + 3, y + 3, q == null ? 0xB0E4ECE8 : 0xFFFFFFFF);
            if (c != null && c.at != 0 && px >= 26) { BlockPos p = BlockPos.of(c.at); int fx = v.x(p.getX() + 0.5), fy = v.y(p.getZ() + 0.5); u.box(fx, fy - 9, 1, 10, 0xFFF0F4F0); flag(u.g, c.own.isEmpty() ? c.by : c.own, fx + 1, fy - 9, 9, 6); }
        }
        int x0 = v.x(west(0)), y0 = v.y(north(0)), side = (int) (n * (double) size / v.s); u.frame(x0, y0, side, side, 0xFFE8605A);
    }
    static void star(Ui u, int x, int y, int c) { u.box(x, y - 4, 1, 9, 0xFF101416); u.box(x - 1, y - 2, 3, 5, c); u.box(x - 3, y - 1, 7, 2, c); u.box(x, y - 3, 1, 1, c); u.box(x - 2, y + 2, 2, 2, c); u.box(x + 1, y + 2, 2, 2, c); }

    // ------------------------------------------------------------------ over the game
    static CompoundTag zone, entered; private static long zoneAt, enteredAt;
    /** The bar of a region somebody is taking, and the name of the country one comes into. */
    private static int top() { return Os.route != null && Os.carried() ? 52 : 26; }
    /** Where the notices may begin on a narrow screen: under the bar of the region. */
    static int below(int wide) { boolean bar = zone != null && System.currentTimeMillis() - zoneAt < 2500; return bar && wide < 590 ? top() + 31 : 4; }
    static void hud(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance(); long now = System.currentTimeMillis(); var f = mc.font; int mid = g.guiWidth() / 2;
        if (zone != null && now - zoneAt < 2500) {
            CompoundTag z = zone; Nation own = ALL.get(z.getStringOr("o", "")), by = ALL.get(z.getStringOr("b", "")); int st = z.getIntOr("st", 0); float p = z.getFloatOr("p", 0); String why = z.getStringOr("why", ""), s = z.getStringOr("c", "");
            String a = switch (why) { case "hours" -> L("Окно войны закрыто", "Not the hours of war"); case "shield" -> L("Область под защитой: ", "The region is shielded: ") + time(z.getIntOr("s", 0)); case "far" -> L("Не граничит с твоей страной", "It does not border on your country"); case "peace" -> L("С этой страной нет войны", "You are not at war with them"); default -> st == War.CONTESTED ? L("БОЙ: ", "CONTESTED: ") + z.getIntOr("a", 0) + L(" на ", " against ") + z.getIntOr("d", 0) : st == War.RISING ? (own == null ? L("Поднимаем флаг: ", "Raising the flag: ") : L("Захват: ", "Capturing: ")) + time(z.getIntOr("s", 0)) : L("Флаг опускается", "The flag comes down"); };
            int w = Math.max(190, f.width(s + " · " + a) + (own != null || by != null ? 54 : 20)), x = mid - w / 2, y = top(), c = by == null ? 0xFF8FA09A : by.rgb(); g.fill(x, y, x + w, y + 27, 0xC0101618); g.fill(x, y, x + 3, y + 27, own == null ? 0xFF8FA09A : own.rgb()); if (own != null) flag(g, own.id, x + 7, y + 4, 13, 8); if (by != null) flag(g, by.id, x + w - 20, y + 4, 13, 8);
            g.drawCenteredString(f, s + " · " + a, mid, y + 5, st == War.CONTESTED ? 0xFFF0B04A : why.isEmpty() ? 0xFFF0F6F2 : 0xFFE8A09A); g.fill(x + 7, y + 18, x + w - 7, y + 23, 0xFF2A3638); g.fill(x + 7, y + 18, x + 7 + (int) ((w - 14) * p), y + 23, st == War.CONTESTED && now / 250 % 2 == 0 ? 0xFFF0B04A : c);
        } else if (entered != null && now - enteredAt < 3500 && Os.set.hudLand) {
            Nation a = ALL.get(entered.getStringOr("o", "")); int r = entered.getIntOr("r", 0), k = entered.getIntOr("k", 0); String s = a == null ? L("Ничья земля", "Nobody's land") : a.name, t = entered.getStringOr("c", "") + " · " + kindName(k) + (a == null ? "" : r == War.ENEMY ? L(" · ВРАГ", " · ENEMY") : a.id.equals(me) ? L(" · своя", " · ours") : r == War.ALLY ? L(" · союзник", " · ally") : ""); float q = Math.min(1, Math.min(now - enteredAt, 3500 - (now - enteredAt)) / 350f); int al = Math.max(8, (int) (255 * q)), y = 40, w = Math.max(f.width(s) + (a == null ? 0 : 22), f.width(t)) + 20;
            g.fill(mid - w / 2, y - 4, mid + w / 2, y + 22, (int) (0xA0 * q) << 24 | 0x101618); g.fill(mid - w / 2, y + 21, mid + w / 2, y + 22, al << 24 | (a == null ? 0x8FA09A : a.rgb() & 0xFFFFFF)); int sw = f.width(s); if (a != null && q > 0.9f) flag(g, a.id, mid - sw / 2 - 11, y - 1, 15, 9); g.drawString(f, s, mid - sw / 2 + (a == null ? 0 : 9), y, al << 24 | 0xF4FAF6); g.drawCenteredString(f, t, mid, y + 11, al << 24 | (r == War.ENEMY ? 0xE8807A : 0xA8B8B2));
        }
    }
    static String time(int s) { return s < 0 ? "—" : s >= 3600 ? s / 3600 + ":" + String.format("%02d:%02d", s / 60 % 60, s % 60) : s / 60 + ":" + String.format("%02d", s % 60); }
    static String span(long ms) { long m = Math.max(0, ms / 60_000), h = m / 60, d = h / 24; return d > 0 ? d + L(" дн ", " d ") + h % 24 + L(" ч", " h") : h > 0 ? h + L(" ч ", " h ") + m % 60 + L(" мин", " min") : m > 0 ? m + L(" мин", " min") : L("меньше минуты", "less than a minute"); }
    private Lands() { }
}
