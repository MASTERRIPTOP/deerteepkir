package com.monolith.f35b.client.tech;

import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.client.os.Ui;
import com.monolith.f35b.client.os.UiScreen;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.tech.Machine;
import com.monolith.f35b.tech.Tech;
import com.monolith.f35b.tech.Unit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.AMBER;
import static com.monolith.f35b.client.os.Ui.CARD;
import static com.monolith.f35b.client.os.Ui.CARD2;
import static com.monolith.f35b.client.os.Ui.DIM;
import static com.monolith.f35b.client.os.Ui.GREEN;
import static com.monolith.f35b.client.os.Ui.INK;
import static com.monolith.f35b.client.os.Ui.RED;

/** The windows of the machines and of the system unit, and what the server last said about them, the radar and the calls. */
public final class TechClient {
    /** The desk that was opened last. */
    private static BlockPos desk;
    /** The desk whose screen is open now; null on the pocket computer. */
    public static BlockPos desk() { return Minecraft.getInstance().screen instanceof com.monolith.f35b.client.os.OsScreen s && !s.pda ? desk : null; }
    public static CompoundTag works, unit, radar, calls;
    /** Counts every answer about the radar: the scope draws its trails by it. */
    public static int radarNo;

    private TechClient() { }

    public static void init() {
        Tech.openMachine = p -> { works = null; Os.send("works.poll", "pos", p.asLong()); Minecraft.getInstance().setScreen(new WorksScreen(p.immutable())); };
        Tech.openUnit = p -> { unit = null; Os.send("unit.poll", "pos", p.asLong()); Minecraft.getInstance().setScreen(new UnitScreen(p.immutable())); };
        var d = OsBlocks.openDesk; OsBlocks.openDesk = p -> { desk = p.immutable(); unit = null; radar = null; d.accept(p); };
        BlockEntityRenderers.register(Tech.DISH, DishRenderer::new);
    }

    /** From the server. */
    public static void told(String op, CompoundTag t) {
        switch (op) {
            case "tech.works" -> works = t;
            case "tech.unit" -> unit = t;
            case "tech.radar" -> { radar = t; radarNo++; }
            case "tech.calls" -> calls = t;
            default -> { }
        }
    }

    public static String name(Item i) { return new ItemStack(i).getHoverName().getString(); }
    static Item item(String id) { return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElse(null); }
    public static String[] PART_RU = {"Процессор", "Память", "Накопитель", "Сетевая плата"}, PART_EN = {"Processor", "Memory", "Drive", "Network card"};
    /** What a part of this grade gives, in words. */
    public static String gives(int slot, int g) {
        return switch (slot) {
            case Tech.CPU -> g == 0 ? L("нет: радара нет", "none: no radar") : L("радар: ", "radar: ") + (Unit.REFRESH[g] >= 20 ? L("раз в ", "every ") + Unit.REFRESH[g] / 20 + L(" с", " s") : L("4 раза в секунду", "4 times a second"));
            case Tech.RAM -> g == 0 ? L("нет: целей не удержать", "none: no targets held") : L("целей сразу: ", "targets at once: ") + Unit.TRACKS[g];
            case Tech.SSD -> g == 0 ? L("нет: нечем помнить", "none: nothing is kept") : L("след: ", "trail: ") + Unit.TRAIL[g] + L(" · журнал: ", " · log: ") + Unit.KEEPS[g];
            default -> g == 0 ? L("нет: устройства не подключить", "none: no devices") : L("устройств: ", "devices: ") + Unit.DEVICES[g] + L(", до ", ", up to ") + Unit.REACH[g] + L(" м", " m");
        };
    }
    public static String kindName(String kind, String name) {
        String[] w = name.split(" ", 2);
        return switch (kind) {
            case Unit.SIREN -> L("Сирена", "Siren") + (w.length > 1 ? "  " + w[1] : "");
            case Unit.RADAR -> L("РЛС", "Radar station") + (w.length > 1 ? "  " + w[1] : "");
            case Unit.SET -> (w[0].equals("tv") ? L("Экран", "Screen") : L("Радио", "Radio")) + (w.length > 1 ? "  " + w[1] : "");
            default -> Os.vehicle(name);
        };
    }

    // ------------------------------------------------------------------ a machine
    static final class WorksScreen extends UiScreen {
        private final BlockPos at; private int tick, tab;
        /** The kinds of ammunition, for the press that makes them. */
        private static final String[] ROUND_RU = {"Снаряды", "Ленты", "Ракеты", "Бомбы", "Большие"}, ROUND_EN = {"Shells", "Belts", "Missiles", "Bombs", "Heavy"};
        WorksScreen(BlockPos at) { super("machine"); this.at = at; }
        @Override public void tick() { if (++tick % 10 == 0) Os.send("works.poll", "pos", at.asLong()); if (minecraft != null && minecraft.player != null && !minecraft.player.blockPosition().closerThan(at, 8)) onClose(); }
        private void ask(String op, Object... kv) { Object[] a = new Object[kv.length + 2]; a[0] = "pos"; a[1] = at.asLong(); System.arraycopy(kv, 0, a, 2, kv.length); Os.send("works." + op, a); }

        @Override
        protected void paint(Ui u) {
            int W = Math.min(width - 12, 340), H = Math.min(height - 12, 222), X = (width - W) / 2, Y = (height - H) / 2;
            u.soft(X, Y, W, H, Ui.BACK); u.frame(X, Y, W, H, 0xFF2A3638);
            CompoundTag t = works != null && works.getLongOr("pos", 0) == at.asLong() ? works : null;
            int kind = t == null ? 0 : t.getIntOr("kind", 0);
            String title = t == null ? "…" : name(Tech.item(Machine.ID[kind]));
            u.big(title.toUpperCase(java.util.Locale.ROOT), X + 8, Y + 7, 1.2f, INK);
            if (u.button("×", X + W - 20, Y + 5, 14, 13)) { onClose(); return; }
            if (t == null) { u.text(L("Жду ответа машины…", "Waiting for the machine…"), X + 8, Y + 30, DIM); return; }
            Map<Item, Integer> have = new HashMap<>(); int[] ids = t.getIntArray("ids").orElse(new int[0]), n = t.getIntArray("n").orElse(new int[0]);
            for (int i = 0; i < ids.length && i < n.length; i++) have.put(BuiltInRegistries.ITEM.byId(ids[i]), n[i]);
            boolean free = t.getBooleanOr("free", false), mine = t.getBooleanOr("mine", true); String job = t.getStringOr("job", ""), auto = t.getStringOr("auto", "");
            // what it is doing
            int y = Y + 24;
            u.soft(X + 6, y, W - 12, 22, CARD);
            Tech.Recipe now = Tech.RECIPES.get(job);
            if (now == null) u.text(auto.isEmpty() ? L("Стоит. Выбери, что делать.", "Idle. Choose what to make.") : L("Ждёт материал в сундуках рядом.", "Waiting for material in the chests beside it."), X + 12, y + 7, DIM);
            else {
                int total = Math.max(1, t.getIntOr("total", 1)), left = t.getIntOr("left", 0), more = t.getIntOr("times", 0);
                u.text(L("Делает: ", "Making: ") + name(now.out()) + (more > 0 ? L("  · ещё ", "  · then ") + more : ""), X + 12, y + 3, INK, W - 90); u.end((left + 19) / 20 + L(" с", " s"), X + W - 12, y + 3, AMBER);
                u.box(X + 12, y + 14, W - 24, 4, 0xFF11181A); u.box(X + 12, y + 14, (W - 24) * (total - left) / total, 4, Os.accent());
            }
            // what it can make
            List<Tech.Recipe> list = Tech.of(kind); int rowH = 40, top = y + 26, room = H - (top - Y) - 30;
            if (kind == Machine.PRESS) {
                String[] n5 = new String[ROUND_RU.length]; for (int i = 0; i < n5.length; i++) n5[i] = L(ROUND_RU[i], ROUND_EN[i]); tab = u.tabs(n5, tab, X + 6, top, W - 12, 14); top += 17; room -= 17;
                String want = com.monolith.f35b.ammo.Rounds.TABS.get(tab); list.removeIf(r -> { var q = com.monolith.f35b.ammo.Rounds.of(new ItemStack(r.out())); return q == null || !q.tab().equals(want); });
            }
            int roll = u.roll("works" + kind + "." + tab, X + 6, top, W - 12, room, list.size() * rowH);
            for (int i = 0; i < list.size(); i++) {
                Tech.Recipe r = list.get(i); int ry = top + i * rowH - roll;
                if (ry + rowH < top || ry > top + room) continue;
                u.soft(X + 6, ry, W - 16, rowH - 3, CARD);
                u.item(new ItemStack(r.out()), X + 10, ry + 3);
                u.text(name(r.out()) + (r.count() > 1 ? " ×" + r.count() : ""), X + 30, ry + 3, INK, W - 150); u.text(r.seconds() + L(" с", " s"), X + 30, ry + 13, DIM);
                int cx = X + 10, most = 64; boolean can = true;
                for (var e : r.cost().entrySet()) {
                    int got = have.getOrDefault(e.getKey(), 0); boolean ok = free || got >= e.getValue(); if (!ok) can = false; if (!free) most = Math.min(most, got / e.getValue());
                    u.g.pose().pushMatrix(); u.g.pose().translate(cx, ry + 24); u.g.pose().scale(0.75f, 0.75f); u.g.renderItem(new ItemStack(e.getKey()), 0, 0); u.g.pose().popMatrix();
                    String s = (free ? "∞" : Integer.toString(got)) + "/" + e.getValue(); u.text(s, cx + 13, ry + 27, ok ? DIM : RED); cx += 17 + u.font.width(s);
                }
                boolean idle = job.isEmpty(); int bx = X + W - 14 - 96;
                if (u.button("×1", bx, ry + 4, 28, 14, can && idle && mine, false)) ask("make", "id", r.id(), "n", 1);
                u.spot("make:" + r.id(), bx, ry + 4, 28, 14); u.spot("auto:" + r.id(), bx + 60, ry + 4, 34, 14);
                int many = Math.max(2, Math.min(8, most));
                if (u.button("×" + many, bx + 30, ry + 4, 28, 14, can && idle && mine && most >= 2, false)) ask("make", "id", r.id(), "n", many);
                if (u.button(L("авто", "auto"), bx + 60, ry + 4, 34, 14, mine, auto.equals(r.id()))) ask("auto", "id", r.id());
            }
            u.rolled();
            // what lies in it
            int fy = Y + H - 26; String out = t.getStringOr("out", ""); int cx = X + 8, inside = 0;
            for (String s : out.split(";")) { int e = s.lastIndexOf('='); if (e <= 0) continue; Item i = item(s.substring(0, e)); if (i == null) continue; u.item(new ItemStack(i), cx, fy + 2); u.text("×" + s.substring(e + 1), cx + 18, fy + 7, INK); cx += 24 + u.font.width("×" + s.substring(e + 1)); inside++; }
            if (inside == 0) { if (t.getBooleanOr("below", false)) u.text(L("Готовое уходит в сундук снизу.", "Finished goods go into the chest below."), X + 8, fy + 7, DIM, W - 16); else u.wrap(L("Сундук снизу примет готовое. «авто» берёт материал из сундуков рядом.", "A chest below takes the goods. \"auto\" feeds from the chests beside it."), X + 8, fy + 2, W - 16, DIM); }
            else if (u.button(L("Забрать", "Take"), X + W - 66, fy + 2, 58, 16, mine, false)) ask("take");
        }
    }

    // ------------------------------------------------------------------ the system unit
    static final class UnitScreen extends UiScreen {
        private final BlockPos at; private int tick;
        UnitScreen(BlockPos at) { super("unit"); this.at = at; }
        @Override public void tick() { if (++tick % 20 == 0) Os.send("unit.poll", "pos", at.asLong()); if (minecraft != null && minecraft.player != null && !minecraft.player.blockPosition().closerThan(at, 10)) onClose(); }

        @Override
        protected void paint(Ui u) {
            int W = Math.min(width - 12, 340), H = Math.min(height - 12, 222), X = (width - W) / 2, Y = (height - H) / 2;
            u.soft(X, Y, W, H, Ui.BACK); u.frame(X, Y, W, H, 0xFF2A3638);
            u.big(L("СИСТЕМНЫЙ БЛОК", "SYSTEM UNIT"), X + 8, Y + 7, 1.2f, INK);
            if (u.button("×", X + W - 20, Y + 5, 14, 13)) { onClose(); return; }
            CompoundTag t = unit != null && unit.getLongOr("pos", 0) == at.asLong() ? unit : null;
            if (t == null) { u.text(L("Жду ответа…", "Waiting…"), X + 8, Y + 30, DIM); return; }
            boolean mine = t.getBooleanOr("mine", true);
            hardware(u, t, X + 6, Y + 24, W - 12, at, mine);
            links(u, t, X + 6, Y + 24 + 2 * 38 + 4, W - 12, H - (24 + 2 * 38 + 4) - 22, at);
            if (!mine) u.text(L("Чужой блок", "Not yours") + (t.getStringOr("owner", "").isEmpty() ? "" : ": " + t.getStringOr("owner", "")) + L(". Менять его может хозяин, его страна и союзники.", ". Its owner, his country and allies may change it."), X + 8, Y + H - 18, AMBER, W - 16);
            else u.text(L("Кабель: сначала блок, потом радар, ПВО, сирена, радио или экран. Стол в двух блоках получает «Радар» и «Диспетчер».", "Cable: the unit first, then a radar, air defence, a siren, a radio or a screen. A desk within two blocks gets Radar and Dispatcher."), X + 8, Y + H - 18, DIM, W - 16);
        }
    }

    /** The four places of a unit. @param mine taps put parts in and take them out */
    public static void hardware(Ui u, CompoundTag t, int X, int Y, int W, BlockPos at, boolean mine) {
        int[] part = t.getIntArray("parts").orElse(new int[4]); int cw = (W - 4) / 2;
        var inv = Minecraft.getInstance().player.getInventory();
        for (int s = 0; s < 4; s++) {
            int x = X + s % 2 * (cw + 4), y = Y + s / 2 * 38, g = s < part.length ? part[s] : 0;
            boolean over = mine && u.in(x, y, cw, 35);
            u.soft(x, y, cw, 35, over ? CARD2 : CARD);
            Item it = Tech.part(s, g);
            if (it != null) u.item(new ItemStack(it), x + 4, y + 4); else u.frame(x + 4, y + 4, 16, 16, 0xFF39474A);
            u.text(L(PART_RU[s], PART_EN[s]) + (g > 0 ? " " + "I".repeat(g) : ""), x + 25, y + 4, g > 0 ? INK : DIM, cw - 30);
            u.text(gives(s, g), x + 25, y + 14, g > 0 ? GREEN : AMBER, cw - 30);
            if (mine) {
                int best = 0; for (int k = Tech.TOP; k >= 1 && best == 0; k--) if (inv.countItem(Tech.part(s, k)) > 0) best = k;
                u.text(g > 0 ? L("нажми: вынуть", "tap: take out") : best > 0 ? L("нажми: поставить ", "tap: put in ") + "I".repeat(best) : L("нет в карманах", "none in the pockets"), x + 25, y + 24, DIM, cw - 30);
                u.spot("part" + s, x, y, cw, 35);
                if ((g > 0 || best > 0) && u.tapped(x, y, cw, 35)) Os.send("unit.part", "pos", at.asLong(), "slot", s);
            }
        }
    }
    /** What is joined to a unit. */
    public static void links(Ui u, CompoundTag t, int X, int Y, int W, int H, BlockPos at) {
        ListTag l = t.getListOrEmpty("links"); int[] part = t.getIntArray("parts").orElse(new int[4]); int net = part.length > Tech.NET ? part[Tech.NET] : 0;
        u.text(L("Устройства: ", "Devices: ") + l.size() + " / " + Unit.DEVICES[net], X + 2, Y, INK);
        if (l.isEmpty()) { u.text(L("Пока ничего не подключено.", "Nothing is joined yet."), X + 2, Y + 14, DIM); return; }
        int roll = u.roll("links", X, Y + 12, W, H - 12, l.size() * 16);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompoundOrEmpty(i); int y = Y + 12 + i * 16 - roll; boolean on = c.getBooleanOr("on", false);
            u.soft(X, y, W - 4, 14, CARD); u.box(X + 4, y + 5, 4, 4, on ? GREEN : RED);
            u.text(kindName(c.getStringOr("kind", ""), c.getStringOr("name", "")), X + 12, y + 3, INK, W - 130); u.end(on ? c.getIntOr("far", 0) + L(" м", " m") : L("нет связи", "no link"), X + W - 62, y + 3, on ? DIM : RED);
            if (u.button(L("откл.", "drop"), X + W - 58, y + 1, 52, 12, t.getBooleanOr("mine", true), false)) Os.send("unit.unlink", "pos", at.asLong(), "i", i);
        }
        u.rolled();
    }
}
