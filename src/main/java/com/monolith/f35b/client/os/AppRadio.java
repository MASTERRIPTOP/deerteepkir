package com.monolith.f35b.client.os;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.voice.Talker;
import com.monolith.f35b.os.Voice;
import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Locale;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/**
 * The walkie-talkie: a wave, a large button to speak with, and who else is on it. What comes in is heard with the pocket computer shut as well, and so one can answer by the key;
 * the button is for those who have no keys, on a telephone above all.
 */
public final class AppRadio extends App {
    private static final int SLOTS = 6, GLASS = 0xFF0B1A12, LIT = 0xFF7CF0A8, FAINT = 0xFF2F5A42;
    private final Ui.Field number = new Ui.Field("145.5", 7); private boolean typing, latched, was;
    public AppRadio() { wide = 330; high = 214; }
    @Override public void closed() { latched = false; Talker.ptt = false; }
    /** The key that speaks with the pocket computer shut, by the letter that is printed on it here. */
    static String key() { String k = KeyBinds.RADIO.getTranslatedKeyMessage().getString(); return k.equals("`") ? L("Ё", k) : k; }
    private static boolean land() { return Os.set.radioLand && !Lands.me.isEmpty(); }
    private static void tune(String f) { Os.send("freq", "f", f); if (Os.set.radioLand) { Os.set.radioLand = false; Os.changed(); } if (Os.set.voiceTo == 2) { Os.set.voiceTo = 1; Os.changed(); } }
    /** Half a megahertz up or down. */
    private static String step(double by) { double v; try { v = Double.parseDouble(Os.freq); } catch (NumberFormatException e) { v = 145.5 - by; } v = Math.round((v + by) * 2) / 2.0; if (v < 1) v = 999.5; if (v > 999.5) v = 1; String s = String.format(Locale.ROOT, "%.1f", v); return s.endsWith(".0") ? s.substring(0, s.length() - 2) : s; }

    @Override
    public void frame(Ui u) {
        var s = Os.set; int X = u.x + 5, W = u.w - 10, y = u.y + 4; boolean land = land(), tuned = land || !Os.freq.isEmpty(), can = s.mic && tuned && Talker.trouble.isEmpty();
        if (was && !Talker.ptt) was = latched = false;                                            // it was put away in the meantime
        List<CompoundTag> with = land ? Os.landWave : Os.wave; int pw = Math.max(86, W * 30 / 100), gw = W - pw - 5, gh = 60, ph = gh + 21;

        // the glass
        u.soft(X, y, gw, gh, 0xFF39474A); u.soft(X + 1, y + 1, gw - 2, gh - 2, GLASS); String top = land ? Lands.ALL.containsKey(Lands.me) ? Lands.ALL.get(Lands.me).tag() : L("СТРАНА", "COUNTRY") : tuned ? Os.freq : L("ВЫКЛ", "OFF");
        float k = Math.min(3f, (gw - 60) / (float) Math.max(1, u.font.width(top))); u.big(top, X + 8, y + 8 + (int) ((24 - 8 * k) / 2), k, tuned ? LIT : FAINT); if (tuned && !land) u.text(L("МГц", "MHz"), X + 12 + (int) (u.font.width(top) * k), y + 24, FAINT);
        Talker.Speaker on = null; for (Talker.Speaker q : Talker.speakers()) if (q.mode == Voice.RADIO || q.mode == Voice.COUNTRY) on = q; boolean me = Talker.talking && (Talker.mode == Voice.RADIO || Talker.mode == Voice.COUNTRY);
        String line = !tuned ? L("выбери волну", "choose a wave") : me ? L("ТЫ В ЭФИРЕ", "YOU ARE ON THE AIR") : on == null ? L("эфир свободен", "nobody speaks") : (on.noise ? L("ПОМЕХИ: ", "JAMMED: ") : "► ") + on.name; u.text(line, X + 8, y + 37, me || on != null && on.noise ? AMBER : on != null ? LIT : FAINT, gw - 44);
        if (tuned) u.text(L("на волне: ", "on the wave: ") + Math.max(1, with.size()), X + 8, y + 48, FAINT, gw - 16);
        float loud = me ? Talker.level : on != null ? on.loud : 0; for (int i = 0; i < 7; i++) { int h = 4 + i * 2; u.box(X + gw - 36 + i * 4, y + 48 - h, 3, h, loud * 9 > i + 0.4f ? me ? AMBER : LIT : 0xFF1B3626); }

        // the large button
        int px = X + gw + 5; boolean down = false;
        if (!s.mic) { u.soft(px, y, pw, ph, CARD2); u.wrap(L("Микрофон выключен. Сервер ничего не записывает.", "The microphone is off. The server records nothing."), px + 6, y + 6, pw - 10, DIM); if (u.button(L("Включить", "Switch on"), px + 6, y + ph - 24, pw - 12, 18, true, true)) { s.mic = true; s.vad = false; Os.changed(); Os.note(L("Микрофон включён. Тебя слышно, только пока говоришь по кнопке. Разговор вблизи: «Голос»", "The microphone is on. You are heard only while you speak by the button. For talk nearby see Voice")); } latched = false; }
        else {
            if (s.radioLock) { if (u.tapped(px, y, pw, ph) && can) latched = !latched; if (!can) latched = false; down = latched; } else { latched = false; down = can && u.pushed(px, y, pw, ph); }
            int c = !can ? 0xFF1A2123 : down ? AMBER : 0xFF2C6E4C; u.soft(px, y, pw, ph, 0xFF101618); u.soft(px + 2, y + 2, pw - 4, ph - 4, c); int cx = px + pw / 2, cy = y + 26 + (down ? 1 : 0), ink = !can ? 0xFF5C6A66 : down ? 0xFF2A1C06 : 0xFFF0F6F2;
            u.box(cx - 6, cy - 6, 12, 24, ink); u.box(cx - 5, cy - 17, 2, 11, ink); u.box(cx - 4, cy - 3, 8, 6, c); for (int i = 0; i < 3; i++) u.box(cx - 3, cy + 7 + i * 3, 6, 1, c);              // a handset
            if (down) for (int i = 0; i < 3; i++) { int r = 11 + i * 5; u.box(cx + r, cy - 2 - i * 2, 2, 6 + i * 4, ink); u.box(cx - r - 2, cy - 2 - i * 2, 2, 6 + i * 4, ink); }
            u.mid(!can ? L("нет волны", "no wave") : down ? L("ГОВОРИ", "SPEAK") : L("ГОВОРИТЬ", "TALK"), px, y + ph - 27, pw, ink); u.mid(!can ? "" : s.radioLock ? down ? L("нажми: закончить", "tap: over") : L("нажми", "tap") : L("держи", "hold"), px, y + ph - 15, pw, can ? fade(ink, 0xB0) : ink); u.spot("ptt", px, y, pw, ph);
        }
        Talker.ptt = down; if (down != was) { was = down; Os.sound(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), down ? 0.4f : 0.2f); }
        y += gh + 4;

        // the wave
        if (typing) { int fw = gw - 78; if (u.field(number, X, y, fw, 17) | u.button("OK", X + fw + 3, y, 32, 17, true, true)) { String f = number.get().strip().replace(',', '.'); if (!f.isEmpty()) tune(f); typing = false; u.focus = null; } if (u.button("×", X + fw + 38, y, 40, 17)) { typing = false; u.focus = null; } }
        else { int b = (gw - 9) / 4; if (u.button("-0.5", X, y, b, 17)) tune(step(-0.5)); if (u.button("+0.5", X + b + 3, y, b, 17)) tune(step(0.5)); if (u.button(L("Набрать", "Dial"), X + 2 * (b + 3), y, b, 17)) { typing = true; number.set(""); u.focus = number; } if (u.button(L("Выкл", "Off"), X + 3 * (b + 3), y, b, 17, !Os.freq.isEmpty(), false)) tune(""); }
        y += 21;
        // what is kept: an empty place takes the wave that is on, the one that is on is wiped by another touch
        int sw = (W - (SLOTS - 1) * 3) / SLOTS; while (s.radioSlots.size() < SLOTS) s.radioSlots.add("");
        for (int i = 0; i < SLOTS; i++) { String f = s.radioSlots.get(i); boolean here = !f.isEmpty() && !land && f.equals(Os.freq); if (u.button(f.isEmpty() ? "+" : f, X + i * (sw + 3), y, sw, 16, !f.isEmpty() || !Os.freq.isEmpty(), here)) { if (f.isEmpty()) { if (!s.radioSlots.contains(Os.freq)) { s.radioSlots.set(i, Os.freq); Os.changed(); } } else if (here) { s.radioSlots.set(i, ""); Os.changed(); } else tune(f); } }
        y += 20;
        int half = W / 2 - 3; int ch = u.tabs(new String[]{L("Частота", "Frequency"), L("Моя страна", "My country")}, land ? 1 : 0, X, y, half, 16); if ((ch == 1) != land && (ch == 0 || !Lands.me.isEmpty())) { s.radioLand = ch == 1; if (s.voiceTo != 0) s.voiceTo = ch == 1 ? 2 : 1; Os.changed(); }
        u.text(L("Громкость", "Volume"), X + half + 8, y + 4, DIM); int vx = X + half + 14 + u.font.width(L("Громкость", "Volume")); float v = u.slide("rvol", s.radioVolume, vx, y + 2, X + W - vx); if (v != s.radioVolume) { s.radioVolume = v; Os.changed(); }
        y += 21;
        boolean q = u.check(L("Кнопка без удержания", "Button without holding"), s.radioLock, X, y); if (q != s.radioLock) { s.radioLock = q; Os.changed(); }
        boolean n = u.check(L("Шипение", "Hiss"), s.radioHiss, X + half + 8, y); if (n != s.radioHiss) { s.radioHiss = n; Os.changed(); } int bx = X + half + 40 + u.font.width(L("Шипение", "Hiss")); boolean e = u.check(L("Сигнал", "Tone"), s.radioBeep, bx, y); if (e != s.radioBeep) { s.radioBeep = e; Os.changed(); }
        y += 15; int room = u.y + u.h - y - 3; if (room < 12) return;
        // who hears it
        if (!Talker.trouble.isEmpty() && s.mic) { u.wrap(Talker.trouble, X, y, W, RED); return; }
        String mine = net.minecraft.client.Minecraft.getInstance().getUser().getName(); StringBuilder names = new StringBuilder(); for (CompoundTag c : with) if (!c.getStringOr("n", "?").equals(mine)) names.append(names.isEmpty() ? "" : ", ").append(c.getStringOr("n", "?"));
        int used = u.wrap(!tuned ? L("Возьми с друзьями одну частоту, и слышно будет на любом расстоянии. Канал страны слышат все её граждане.", "Take one frequency with your friends and distance is nothing. The channel of the country is heard by all of its citizens.")
                : (names.isEmpty() ? L("Пока на волне ты один", "You are alone on this wave") : L("Слышат: ", "Heard by: ") + names) + L(". С закрытым КПК держи [", ". With this shut hold [") + key() + "].", X, y, W, DIM);
        // who has spoken lately
        int at = y + used + 5; long now = System.currentTimeMillis();
        var heard = Talker.recent(); heard.removeIf(r -> r.mode != Voice.RADIO && r.mode != Voice.COUNTRY || now - r.last > 600_000); heard.sort((a, c) -> Long.compare(c.last, a.last));
        for (Talker.Speaker r : heard) {
            if (at + 13 > u.y + u.h) break; long ago = (now - r.last) / 1000; boolean talks = now - r.last < 350;
            u.soft(X, at, W, 12, CARD); u.box(X, at, 2, 12, talks ? LIT : FAINT); u.text(r.name, X + 7, at + 2, talks ? LIT : INK, W - 90); String when = talks ? L("говорит", "speaks") : ago < 60 ? ago + L(" с назад", " s ago") : ago / 60 + L(" мин назад", " min ago"); u.text(when, X + W - 6 - u.font.width(when), at + 2, talks ? LIT : DIM); at += 14;
        }
    }
}
