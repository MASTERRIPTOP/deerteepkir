package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The counter of a trader: what he has, for how much, how much of it is left. */
public final class ShopScreen extends UiScreen {
    private static final int W = 372, H = 222, ROW = 25; private CompoundTag t; private String on = ""; private int many = 1;
    private ShopScreen(CompoundTag t) { super("shop"); this.t = t; }
    /** The server shows the counter, or what it looks like after a deal. */
    static void hear(CompoundTag t) { Minecraft mc = Minecraft.getInstance(); if (mc.screen instanceof ShopScreen s && s.t.getStringOr("id", "").equals(t.getStringOr("id", ""))) s.t = t; else if (t.getBooleanOr("open", true) && mc.player != null) mc.setScreen(new ShopScreen(t)); }
    public List<CompoundTag> list() { return Lands.list(t, "list"); }

    @Override
    protected void paint(Ui u) {
        int w = Math.min(W, width - 6), h = Math.min(H, height - 4), X = (width - w) / 2, Y = (height - h) / 2, x = X + 7, cw = w - 14, y = Y + 6; long money = t.getLongOr("money", 0);
        u.soft(X - 1, Y - 1, w + 2, h + 2, 0xFF35444A); u.soft(X, Y, w, h, BACK); u.box(X + 1, Y + 1, w - 2, 1, AMBER);
        u.big(L(t.getStringOr("ru", ""), t.getStringOr("en", "")), x, y, 1.5f, INK); int cx = X + w - 20; u.spot("close", cx, y - 1, 15, 15); if (u.button("×", cx, y - 1, 15, 15)) { onClose(); return; } u.end(Lands.num(money) + L(" кр", " cr"), cx - 6, y + 3, AMBER); y += 16;
        u.text(L(t.getStringOr("sr", ""), t.getStringOr("se", "")), x, y, DIM, cw); y += 13;
        int foot = Y + h - 24, room = foot - y - 3; List<CompoundTag> l = list(); int cols = cw > 300 ? 2 : 1, rw = (cw - 4) / cols, o = u.roll("shop", x, y, cw, room, (l.size() + cols - 1) / cols * ROW), i = 0; CompoundTag pick = null;
        for (CompoundTag c : l) {
            int a = x + i % cols * rw, b = y + i / cols * ROW - o; i++; String id = c.getStringOr("i", ""), key = "offer:" + id; int left = c.getIntOr("s", 0), price = c.getIntOr("p", 0), n = c.getIntOr("n", 1); boolean me = id.equals(on); if (me) pick = c; if (b > y + room || b < y - ROW) continue;
            u.soft(a, b, rw - 3, ROW - 2, me ? 0xFF2C3A30 : u.in(a, b, rw - 3, ROW - 2) ? CARD2 : CARD); if (me) u.box(a, b + 2, 2, ROW - 6, AMBER); u.item(Lands.stack(id), a + 5, b + 3); u.text(Lands.name(id) + (n > 1 ? " ×" + n : ""), a + 25, b + 3, left > 0 ? INK : 0xFF6F807A, rw - 32);
            u.text(Lands.num(price) + L(" кр", " cr"), a + 25, b + 13, money >= price ? AMBER : RED); u.end(left > 0 ? L("есть ", "left ") + left : L("раскупили", "sold out"), a + rw - 8, b + 13, left > 0 ? DIM : RED); u.spot(key, a, b, rw - 3, ROW - 2); if (u.tapped(a, b, rw - 3, ROW - 2)) { on = id; pick = c; }
        } u.rolled();
        if (pick == null) { u.text(L("Выбери товар", "Choose something"), x, foot + 7, DIM, cw); return; }
        int left = pick.getIntOr("s", 0), price = pick.getIntOr("p", 0), n = pick.getIntOr("n", 1); int[] q = {1, 4, 16}; int k = many == 4 ? 1 : many == 16 ? 2 : 0; k = u.tabs(new String[]{"×1", "×4", "×16"}, k, x, foot + 1, 90, 17); many = q[k]; int take = (int) Math.max(1, Math.min(Math.min(many, Math.max(1, left)), Math.max(1, money / Math.max(1, price))));
        String s = left <= 0 ? L("Раскупили, зайди позже", "Sold out, come later") : money < price ? L("Не хватает ", "Short of ") + Lands.num(price - money) + L(" кр", " cr") : L("Купить ", "Buy ") + (take * n) + ": −" + Lands.num((long) take * price) + L(" кр", " cr"); u.spot("buy", x + 96, foot + 1, cw - 96, 17);
        if (u.button(s, x + 96, foot + 1, cw - 96, 17, left > 0 && money >= price, true)) Os.send("shop.buy", "k", pick.getIntOr("k", 0), "x", take);
    }
}
