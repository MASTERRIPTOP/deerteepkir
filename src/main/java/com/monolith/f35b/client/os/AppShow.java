package com.monolith.f35b.client.os;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.show.AirShow;
import com.monolith.f35b.show.Smoke;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The air show: the colour of the smoke behind one's machine, its lamps, and the team of five that comes when one sends for it. */
public final class AppShow extends App {
    public AppShow() { wide = 330; high = 214; }
    private static int[] tones(int i) {
        String w = Smoke.ALL.get(i).word(); if (w.equals("rainbow")) return new int[]{0xFFF02A22, 0xFFFFE01E, 0xFF2FD24C, 0xFF2A8BFF, 0xFF9A3CFF}; if (w.isEmpty()) { Lands.Nation n = Lands.ALL.get(Lands.me); int c = n == null ? 0xFF2A6BFF : n.rgb(); return new int[]{0xFFF4F6F8, c, 0xFFF4F6F8}; }
        String[] q = w.split("/"); int[] o = new int[q.length]; for (int k = 0; k < o.length; k++) o[k] = 0xFF000000 | Integer.parseInt(q[k], 16); return o;
    }

    @Override
    public void frame(Ui u) {
        var s = Os.set; var mc = Minecraft.getInstance(); Entity e = mc.player == null ? null : mc.player.getVehicle(); boolean flies = e != null && Smoke.fit(e) && e.getControllingPassenger() == mc.player, on = flies && !Smoke.of(e).isEmpty(); int X = u.x + 5, W = u.w - 10, y = u.y + 4, acc = Os.accent();
        s.smoke = Math.max(0, Math.min(Smoke.ALL.size() - 1, s.smoke));

        // the colours
        u.text(L("Дым за самолётом и вертолётом", "Smoke behind an aircraft or a helicopter"), X, y, DIM); y += 12; int in = 6, cw = (W - (in - 1) * 3) / in, ch = 27;
        for (int i = 0; i < Smoke.ALL.size(); i++) {
            int a = X + i % in * (cw + 3), b = y + i / in * (ch + 3); boolean here = i == s.smoke; u.soft(a, b, cw, ch, here ? acc : CARD2); u.soft(a + 1, b + 1, cw - 2, ch - 2, here ? CARD : CARD2); int[] c = tones(i); int bw = cw - 8; for (int k = 0; k < c.length; k++) u.box(a + 4 + bw * k / c.length, b + 4, bw * (k + 1) / c.length - bw * k / c.length, 8, c[k]);
            u.mid(L(Smoke.ALL.get(i).ru(), Smoke.ALL.get(i).en()), a + 1, b + 15, cw - 2, here ? INK : DIM); if (u.tapped(a, b, cw, ch)) { s.smoke = i; Os.changed(); if (on) Os.send("show", "what", "smoke", "n", i); }
        }
        y += 2 * (ch + 3) + 1;
        String key = KeyBinds.SMOKE.getTranslatedKeyMessage().getString(); int half = W / 2 - 2;
        if (u.button(on ? L("Выключить дым", "Smoke off") : L("Включить дым", "Smoke on"), X, y, half, 18, flies, on)) Os.send("show", "what", "smoke", "n", on ? -1 : s.smoke); u.spot("smoke", X, y, half, 18);
        if (flies) { int m = Smoke.lamps(e), q = u.tabs(new String[]{L("Огни: авто", "Lamps: auto"), L("Всегда", "Always"), L("Нет", "None")}, m, X + half + 4, y, half, 18); if (q != m) Os.send("show", "what", "lamps", "n", q); } else u.text(L("Сядь за штурвал", "Take the pilot's seat"), X + half + 10, y + 5, DIM, half - 12); y += 21;
        y += u.wrap(flies ? L("В полёте дым включает клавиша [", "In flight the smoke is on the key [") + key + L("]. Нить висит в небе полминуты, петлёй можно рисовать. Огни в «авто» горят у земли и с дымом.", "]. The thread hangs in the sky for half a minute, a loop draws a ring. Lamps on auto burn near the ground and with smoke.") : L("Дым и огни включает пилот. Клавиша [", "Smoke and lamps belong to the pilot. The key is [") + key + "].", X, y, W, DIM) + 5;

        // the team
        int h = u.y + u.h - y - 4; if (h < 40) return; u.soft(X, y, W, h, CARD); u.box(X, y + 3, 2, h - 6, RED); u.text(L("Пилотажная группа «Монолит»", "The aerobatic team of MONOLITH"), X + 8, y + 5, INK); int bw = 104;
        u.wrap(L("Пять Су-57, минута программы: клин, фонтан, сердце со стрелой, радужное кольцо и проход над головой. Встань лицом туда, где хочешь это видеть.", "Five Su-57, a minute: a wedge, a fountain, a heart with an arrow, a ring of five colours and a pass over your head. Face the place where you want it."), X + 8, y + 17, W - bw - 20, DIM);
        if (u.button(Os.boss ? L("Вызвать", "Send for it") : L("Заказать", "Order"), X + W - bw - 5, y + 6, bw, 20)) Os.send("show", "what", "team"); u.spot("team", X + W - bw - 5, y + 6, bw, 20); u.mid(Os.boss ? L("для админа бесплатно", "free for staff") : AirShow.PRICE + L(" кр", " cr"), X + W - bw - 5, y + 30, bw, AMBER);
        if (Os.boss && h > 56 && u.button(L("Остановить", "Stop it"), X + W - bw - 5, y + h - 20, bw, 16)) Os.send("show", "what", "stop");
    }
}
