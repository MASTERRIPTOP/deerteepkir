package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Art;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.Walls;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** Chooses what hangs on a wall or stands on a door: ready pictures and the player's own, frame, lock and all the rest. */
public final class Gallery extends UiScreen {
    private static final String[] READY = {"monolith", "stop", "mines", "exit", "base", "night", "trench", "ship", "c17", "refinery", "lines"};
    public static final String[] STYLES = {"steel", "dark", "olive", "rust", "hazard", "wood"};
    private final BlockPos at; private final boolean gate, may; private final String owner; private final int wide, high;
    /** Names in the store, or "file:" and a path that has not been sent yet. */
    private final List<String> pick = new ArrayList<>(); private List<Path> own = List.of();
    private int fit, frame, style, mode, lock; private float sec, auto; private boolean glow; private final Field pin = new Field(L("3–6 цифр", "3–6 digits"), 6), name = new Field(L("Название", "Name"), 24); private boolean busy;

    public Gallery(Walls.Panel p) {
        super("gallery"); at = p.getBlockPos(); gate = p.gate(); CompoundTag s = p.set; may = p.owns(Minecraft.getInstance().player); owner = s.getStringOr("whon", "?"); p.measure(); wide = p.wide; high = p.high; for (String h : p.pics()) pick.add(h);
        fit = s.getIntOr("fit", 0); frame = s.getIntOr("frame", 0); style = s.getIntOr("style", 0); mode = s.getIntOr("mode", 0); lock = s.getIntOr("lock", 0); sec = s.getIntOr("sec", 8) / 60f; auto = s.getIntOr("auto", 0) / 60f; glow = s.getBooleanOr("glow", false); name.set(s.getStringOr("name", "")); if (s.getBooleanOr("haspin", false)) pin.e.setHint(net.minecraft.network.chat.Component.literal("••••")); own = AppsMedia.files(Media.PICTURE, true);
    }
    @Override public void tick() { if (minecraft.player == null || !at.closerToCenterThan(minecraft.player.position(), 16)) onClose(); if (minecraft.level.getGameTime() % 60 == 0) own = AppsMedia.files(Media.PICTURE, true); }
    private static Pics.Pic shown(String k) { return k.startsWith("file:") ? Pics.file(Path.of(k.substring(5)), 200) : Pics.sent(k); }

    @Override
    protected void paint(Ui u) {
        int w = Math.min(width - 6, 420), h = Math.min(height - 6, 232), x = (width - w) / 2, y = (height - h) / 2; u.soft(x - 2, y - 2, w + 4, h + 4, 0xFF3A4246); u.soft(x, y, w, h, BACK); u.icon(gate ? "doors" : "media", x + 5, y + 4, 16); u.text((gate ? L("Дверь ", "Door ") : L("Картина ", "Picture ")) + wide + "×" + high, x + 26, y + 8, INK);
        if (!may) { u.wrap(L("Это повесил " + owner + ". Менять может только он.", "This belongs to " + owner + ". Only he can change it."), x + 20, y + h / 2 - 10, w - 40, AMBER); if (u.button(L("Закрыть", "Close"), x + w / 2 - 30, y + h - 24, 60, 16)) onClose(); return; }
        // pictures
        int gw = w * 11 / 20, gx = x + 5, gy = y + 24, gh = h - 30, cols = Math.max(2, gw / 60), cw = gw / cols, ch = cw * 3 / 4; List<String> all = new ArrayList<>(); all.add(""); for (Path p : own) all.add("file:" + p.toAbsolutePath()); for (String k : pick) if (!k.startsWith("res:") && !all.contains(k)) all.add(1, k); for (String r : READY) all.add("res:art/" + r + ".png");
        u.end(L("Свои фото: папка monolith/media", "Your own: folder monolith/media"), x + w - 6, y + 8, 0xFF6F807A); int o = u.roll("pics", gx, gy, gw, gh, (all.size() + cols - 1) / cols * ch);
        for (int i = 0; i < all.size(); i++) {
            int a = gx + i % cols * cw, b = gy + i / cols * ch - o; if (b < gy - ch || b > gy + gh) continue; String k = all.get(i); u.box(a, b, cw - 3, ch - 3, 0xFF0A0F10); int n = pick.indexOf(k);
            if (k.isEmpty()) u.mid(L("Пусто", "Nothing"), a, b + ch / 2 - 5, cw - 3, DIM); else { Pics.Pic p = shown(k); if (p != null && p.id != null) u.fit(p.id, p.w, p.h, a + 1, b + 1, cw - 5, ch - 5); else u.mid(p != null && p.bad ? "×" : "…", a, b + ch / 2 - 5, cw - 3, DIM); }
            boolean on = k.isEmpty() ? pick.isEmpty() : n >= 0; if (on) { u.frame(a, b, cw - 3, ch - 3, Os.accent()); if (pick.size() > 1) { u.soft(a + 2, b + 2, 10, 10, Os.accent()); u.mid("" + (n + 1), a + 2, b + 3, 10, 0xFF0C1412); } } else if (u.in(a, b, cw - 3, ch - 3)) u.frame(a, b, cw - 3, ch - 3, 0xFF7A8C86); u.spot("art:" + (k.startsWith("file:") ? Path.of(k.substring(5)).getFileName() : k), a, b, cw - 3, ch - 3);
            if (u.tapped(a, b, cw - 3, ch - 3)) { if (k.isEmpty()) pick.clear(); else if (n >= 0) pick.remove(n); else { if (gate) pick.clear(); if (pick.size() < 8) pick.add(k); } }
        }
        u.rolled();
        int rx = gx + gw + 6, rw = x + w - 6 - rx, ry = gy; fit = u.tabs(new String[]{L("Целиком", "Whole"), L("Залить", "Fill"), L("Растянуть", "Stretch")}, fit, rx, ry, rw, 14); ry += 18;
        if (gate) {
            for (int i = 0; i < STYLES.length; i++) { int a = rx + i * Math.min(24, rw / 6); u.image(com.monolith.f35b.MonolithF35B.id("textures/block/gate_" + STYLES[i] + ".png"), a, ry, 20, 20); if (style == i) u.frame(a - 1, ry - 1, 22, 22, Os.accent()); u.spot("style:" + STYLES[i], a, ry, 20, 20); if (u.tapped(a, ry, 20, 20)) style = i; } ry += 25;
            mode = u.tabs(new String[]{L("В стороны", "Apart"), L("Вверх", "Up"), L("Вбок", "Aside")}, mode, rx, ry, rw, 14); ry += 19; u.text(L("Кто открывает", "Who may open"), rx, ry, DIM); ry += 10; lock = u.tabs(new String[]{L("Все", "All"), L("Код", "Code"), L("Я", "Me"), L("Свои", "Mates")}, lock, rx, ry, rw, 14); ry += 18;
            if (lock == Walls.CODE) { u.text(L("Код", "Code"), rx, ry + 4, DIM); u.field(pin, rx + 30, ry, rw - 30, 15); ry += 19; } u.field(name, rx, ry, rw, 15); ry += 20; int s = Math.round(auto * 60); u.text(s == 0 ? L("Сама не закрывается", "Stays open") : L("Закроется через ", "Shuts after ") + s + L(" с", " s"), rx, ry, DIM); ry += 11; auto = u.slide("auto", auto, rx, ry, rw);
        } else {
            u.text(L("Рамка", "Frame"), rx, ry + 3, DIM); ry += 13; String[] f = {L("Нет", "None"), L("Дерево", "Wood"), L("Золото", "Gold"), L("Чёрная", "Black"), L("Сталь", "Steel")}; for (int i = 0; i < 5; i++) if (u.button(f[i], rx + i % 3 * (rw / 3), ry + i / 3 * 17, rw / 3 - 2, 15, true, frame == i)) frame = i; ry += 38;
            glow = u.check(L("Светится ночью", "Glows at night"), glow, rx, ry); ry += 18; if (pick.size() > 1) { u.text(L("Слайд-шоу, каждые ", "Slide show, every ") + Math.max(2, Math.round(sec * 60)) + L(" с", " s"), rx, ry, DIM); ry += 11; sec = u.slide("sec", sec, rx, ry, rw); ry += 16; } else { ry += u.wrap(L("Выбери несколько картинок, и они будут сменяться.", "Choose several pictures and they will take turns."), rx, ry, rw, 0xFF6F807A); }
            u.wrap(L("Ставь блоки рядом, и картина станет больше: до 12×8.", "Put blocks side by side and the picture grows: up to 12×8."), rx, ry + 4, rw, 0xFF6F807A);
        }
        if (u.button(busy ? L("Отправляю…", "Sending…") : L("Готово", "Done"), rx, y + h - 22, rw, 16, !busy, true)) save();
    }

    // ------------------------------------------------------------------ to the server
    private void save() { busy = true; go(at, new ArrayList<>(pick), this::done); }
    private void done(List<String> l) {
        busy = false; if (l == null) return;
        Os.send("panel", "pos", at.asLong(), "pics", String.join(",", l), "fit", fit, "frame", frame, "style", style, "mode", mode, "lock", lock, "sec", Math.max(2, Math.round(sec * 60)), "auto", Math.round(auto * 60), "glow", glow, "name", name.get(), "pin", pin.get()); if (Minecraft.getInstance().screen == this) onClose();
    }
    private interface Then { void with(List<String> l); }
    private static final Map<String, byte[]> UP = new LinkedHashMap<>(); private static List<String> names; private static Then then; private static long heard;
    /** Makes letters of the files, sends those the server does not have yet, then goes on. */
    private static void go(BlockPos at, List<String> l, Then t) {
        if (then != null && System.currentTimeMillis() - heard < 15_000) { Os.note(L("Сначала закончу прошлую картинку", "The last picture first")); t.with(null); return; }
        UP.clear(); names = new ArrayList<>(); then = t; heard = System.currentTimeMillis();
        Store.WORK.execute(() -> {
            Map<String, byte[]> m = new LinkedHashMap<>(); List<String> n = new ArrayList<>(); String bad = null;
            for (String k : l) { if (!k.startsWith("file:")) { n.add(k); continue; } try { byte[] b = fold(Files.readAllBytes(Path.of(k.substring(5)))); String h = Media.hash(b); m.put(h, b); n.add(h); } catch (IOException | RuntimeException | LinkageError e) { bad = Path.of(k.substring(5)).getFileName().toString(); } }
            String no = bad; Minecraft.getInstance().execute(() -> { if (no != null) Os.note(L("Не открывается: ", "Cannot open: ") + no); names = n; UP.putAll(m); next(); });
        });
    }
    /** A small PNG goes as it is, because it may have holes; everything else as a JPEG. */
    private static byte[] fold(byte[] f) throws IOException { if (f.length < Art.MOST / 2 && f.length > 60 && (f[0] & 255) == 0x89) try (var i = Pics.load(f, 4096)) { if (Math.max(i.getWidth(), i.getHeight()) <= 1024) return f; } return Pics.letter(f, Art.MOST, 960, 84); }
    private static void next() { if (then == null) return; if (UP.isEmpty()) { Then t = then; then = null; t.with(names); return; } piece(UP.keySet().iterator().next(), 0); }
    private static void piece(String h, int at) { byte[] b = UP.get(h); heard = System.currentTimeMillis(); Os.send("art", "h", h, "all", b.length, "o", at, "d", java.util.Arrays.copyOfRange(b, at, Math.min(b.length, at + 28000))); }
    static void answer(CompoundTag t) { String h = t.getStringOr("h", ""); if (then == null || !UP.containsKey(h)) return; if (t.getBooleanOr("ok", false)) { UP.remove(h); next(); } else piece(h, t.getIntOr("o", 0)); }
    static void beat() { if (then != null && !UP.isEmpty() && System.currentTimeMillis() - heard > 15_000) { Then t = then; then = null; UP.clear(); Os.note(L("Сервер не принял картинку", "The server did not take the picture")); t.with(null); } }
}
