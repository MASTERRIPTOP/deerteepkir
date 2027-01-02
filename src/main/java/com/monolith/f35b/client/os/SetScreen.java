package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;

/** The knobs of a radio or a wall of screens in the world; everybody around hears what is chosen. A link goes in here too, and the screen shows what it leads to. */
public final class SetScreen extends UiScreen {
    private final BlockPos at; private final boolean tv; private final Ui.Field link; private String station; private boolean on; private float volume; private boolean dirty; private int tick; private String took = Tubes.mine; private long asked;
    public SetScreen(OsBlocks.Caster c) {
        super("set"); tv = c.tv(); at = tv ? c.root() : c.getBlockPos(); OsBlocks.Caster r = Minecraft.getInstance().level.getBlockEntity(at) instanceof OsBlocks.Caster q ? q : c; station = r.station; on = r.on; volume = r.volume; Tubes.no = ""; Os.send("stations");
        link = new Ui.Field(tv ? L("ссылка на видео", "a link to a film") : L("ссылка на радио", "a link to a radio"), 2000);
    }
    private void send() { dirty = false; Os.send("cast", "pos", at.asLong(), "s", station, "on", on, "v", volume); }
    private void put(String s) { s = s.strip(); if (s.isEmpty() || System.currentTimeMillis() - asked < 1200) return; asked = System.currentTimeMillis(); Tubes.no = ""; Os.send("tube", "u", s, "pos", at.asLong()); }
    @Override public void tick() {
        if (++tick % 6 == 0 && dirty) send(); Lib.ask(); var p = minecraft.player; if (p == null || !p.isAlive() || !at.closerToCenterThan(p.position(), 14)) { onClose(); return; }
        if (!Tubes.mine.equals(took)) { took = Tubes.mine; station = took; on = true; link.set(""); u.focus = null; }                            // the server has tuned the set to it already
    }
    @Override public void onClose() { if (dirty) send(); super.onClose(); }
    @Override
    protected void paint(Ui u) {
        int w = Math.min(262, width - 8), h = Math.min(212, height - 8), x = (width - w) / 2, y = (height - h) / 2; u.soft(x - 2, y - 2, w + 4, h + 4, tv ? 0xFF3A4246 : 0xFF5A6844); u.soft(x, y, w, h, Ui.BACK); u.icon(tv ? "tv" : "radio", x + 6, y + 5, 20); u.text(tv ? L("Экран", "Screen") : L("Радиостанция", "Radio set"), x + 32, y + 6, Ui.INK); Media.Station st = Os.station(station);
        u.text(st == null ? L("ничего не выбрано", "nothing chosen") : Os.name(st), x + 32, y + 17, on ? Os.accent() : Ui.DIM, w - 110);
        if (u.button(on ? L("Выключить", "Off") : L("Включить", "On"), x + w - 70, y + 7, 64, 16, true, on)) { if (st == null) for (Media.Station s : Os.stations) if (s.tv() == tv) { station = s.id(); break; } on = !on; send(); }
        // the link
        int ly = y + 31, go = 46; boolean enter = u.field(link, x + 5, ly, w - 10 - go * 2 - 6, 16);
        if (u.button(L("Вставить", "Paste"), x + w - 5 - go * 2 - 3, ly, go, 16)) { String s = minecraft.keyboardHandler.getClipboard(); if (s != null && !s.isBlank()) { link.put(s.strip()); if (s.strip().matches("(?is)https?://\\S+")) put(s); } }
        if (enter | u.button(L("Показать", "Show"), x + w - 5 - go, ly, go, 16, !link.get().isBlank(), true)) put(link.get());
        int top = ly + 20; Tubes.One me = Tubes.ALL.get(station); String say = Tubes.refused(); boolean bad = !say.isEmpty(); if (!bad && me != null && on && (!me.wrong.isEmpty() || !me.state.isEmpty())) { say = Tubes.says(me); bad = !me.wrong.isEmpty(); }
        if (!say.isEmpty()) top += u.wrap(say, x + 7, top + 1, w - 14, bad ? Ui.RED : Ui.AMBER) + 3; else if (me != null && on && me.card()) { top += u.wrap(Tubes.hint(me), x + 7, top + 1, w - 14, Ui.DIM) + 3; if (u.button(L("Открыть: ", "Open: ") + me.site, x + 5, top, w - 10, 18, true, true)) { Tubes.open(me); return; } top += 22; } else if (link.get().isBlank() && tv) top += u.wrap(L("Видео, трансляция, пост Телеграма, Дискорд, Яндекс и Google Диск. Ютуб и Тикток открываются кнопкой.", "A film, a broadcast, a Telegram post, Discord, Yandex and Google Drive. YouTube and TikTok open with a button."), x + 7, top + 1, w - 14, Ui.DIM) + 3;
        List<Media.Station> l = new ArrayList<>(); for (Tubes.One o : Tubes.ALL.values()) if (o.tv == tv && (o.id.equals(station) || Tubes.own(o) && o.wrong.isEmpty())) l.add(0, o.st); int web = l.size(); for (Media.Station s : Os.stations) if (s.tv() == tv) l.add(s);
        List<Lib.One> f = new ArrayList<>(Lib.list(tv, "")); f.removeIf(q -> q.id() == 0 || !q.wrong().isEmpty() && q.hash().isEmpty()); int room = y + h - 22 - top, o = u.roll("l", x + 4, top, w - 8, room, (l.size() + (f.isEmpty() ? 0 : f.size() + 1)) * 16), yy = top - o, i = 0;
        boolean first = me != null && on && me.card();                                            // it stays at home: what the chat has is offered before all the rest
        for (int part = 0; part < 2; part++) {
        if (part == 0 != first) for (Media.Station s : l) {
            if (yy > top - 16 && yy < top + room) {
                boolean it = s.id().equals(station), link = i < web; if (it) u.box(x + 4, yy, w - 12, 15, 0xFF22312F); else if (u.in(x + 4, yy, w - 12, 15)) u.box(x + 4, yy, w - 12, 15, 0xFF1C2527); u.text(link ? "►" : tv ? "" + (i - web + 1) : String.format(java.util.Locale.ROOT, "%.1f", s.freq()), x + 9, yy + 4, link ? 0xFFEC6096 : Ui.AMBER); int tx = x + (tv ? 28 : 44), tw = x + w - 14 - tx; boolean took = false;
                if (link) { Tubes.One q = Tubes.ALL.get(s.id()); if (q != null && Tubes.own(q)) { tw -= 16; u.spot("drop:" + s.id(), x + w - 24, yy + 1, 13, 13); if (u.button("×", x + w - 24, yy + 1, 13, 13)) { Os.send("tube", "del", s.id()); took = true; } } }
                u.text(Os.name(s), tx, yy + 4, Ui.INK, tw); u.spot("set:" + s.id(), x + 4, yy, w - 40, 15); if (!took && u.tapped(x + 4, yy, w - 30, 15)) { station = s.id(); on = true; send(); }
            }
            yy += 16; i++;
        }
        if (part == 0 != first) continue;
        if (!f.isEmpty()) { if (yy > top - 16 && yy < top + room) u.text(tv ? L("Ролики из «Медиа»", "Films of Media") : L("Песни из «Медиа»", "Songs of Media"), x + 8, yy + 5, Ui.DIM); yy += 16; }
        for (Lib.One q : f) {                                                                   // what everybody has put into the common chat
            if (yy > top - 16 && yy < top + room) {
                boolean can = !q.hash().isEmpty(); if (can && u.in(x + 4, yy, w - 12, 15)) u.box(x + 4, yy, w - 12, 15, 0xFF1C2527); String t = can ? q.secs() > 0 ? AppsMedia.time(q.secs() * 1000) : "" : L("готовится", "being made"); u.text("►", x + 9, yy + 4, can ? 0xFF5FB0E8 : Ui.DIM); int tx = x + (tv ? 28 : 44); u.text(q.name(), tx, yy + 4, can ? Ui.INK : Ui.DIM, x + w - 18 - u.font.width(t) - tx); u.text(t, x + w - 12 - u.font.width(t), yy + 4, Ui.DIM);
                u.spot("lib:" + q.id(), x + 4, yy, w - 40, 15); if (can && u.tapped(x + 4, yy, w - 14, 15) && System.currentTimeMillis() - asked > 1200) { asked = System.currentTimeMillis(); Tubes.no = ""; Os.send("tube", "lib", q.id(), "pos", at.asLong()); }
            }
            yy += 16;
        }
        }
        u.rolled(); if (l.isEmpty()) u.mid(L("Станций пока нет", "No stations yet"), x, top + room / 2 - 4, w, Ui.DIM);
        u.text(L("Громкость", "Volume"), x + 8, y + h - 15, Ui.DIM); float v = u.slide("v", volume, x + 70, y + h - 17, w - 82); if (v != volume) { volume = v; dirty = true; }
    }
}
