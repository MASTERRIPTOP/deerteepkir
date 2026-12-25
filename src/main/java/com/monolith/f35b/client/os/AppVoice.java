package com.monolith.f35b.client.os;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.voice.Talker;
import com.monolith.f35b.os.Voice;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** The voice chat: microphone, where to speak, how loud the others are; and the little signs over the game. */
public final class AppVoice extends App {
    private static int tab; private List<String> devices = List.of();
    public AppVoice() { wide = 330; high = 214; devices = Talker.devices(); }
    @Override public void closed() { if (Os.set.selfTest) Os.set.selfTest = false; }
    private static String where(int to) { return to == 1 ? Os.freq.isEmpty() ? L("рация", "radio") : L("рация ", "radio ") + Os.freq : to == 2 ? Lands.ALL.containsKey(Lands.me) ? Lands.ALL.get(Lands.me).name() : L("страна", "country") : L("рядом", "nearby"); }

    @Override
    public void frame(Ui u) {
        var s = Os.set; int X = u.x + 5, W = u.w - 10, y = u.y + 4; tab = u.tabs(new String[]{L("Микрофон", "Microphone"), L("Кого слышно", "Who is heard")}, tab, X, y, W, 15); y += 20; if (tab == 1) { people(u, X, y, W, u.y + u.h - y - 2); return; }
        if (!s.mic) { u.wrap(L("Рядом тебя слышно голосом, далеко по рации через КПК. Микрофон включается только здесь и только тобой, сервер ничего не записывает.", "Nearby people hear your voice, far away it goes by the radio of the pocket computer. The microphone is switched on only here and only by you; the server records nothing."), X, y, W, INK); y += 36; if (u.button(L("Включить микрофон", "Switch the microphone on"), X + W / 2 - 75, y, 150, 20, true, true)) { s.mic = true; Os.changed(); } y += 28; boolean d = u.check(L("Слышать других", "Hear the others"), !s.deaf, X, y); if (d == s.deaf) { s.deaf = !d; Os.changed(); Os.send("voice", "deaf", s.deaf); } return; }
        int bw = (W - 6) / 3; String[] to = {L("Рядом", "Nearby"), L("Рация", "Radio"), L("Страна", "Country")}; u.text(L("Куда говорить", "Speak to"), X, y, DIM); boolean al = u.check(L("без наушников", "no headphones"), s.aloud, X + W - 28 - u.font.width(L("без наушников", "no headphones")), y - 1); if (al != s.aloud) { s.aloud = al; Os.changed(); } y += 11; for (int i = 0; i < 3; i++) if (u.button(to[i], X + i * (bw + 3), y, bw, 17, i == 0 || i == 1 && !Os.freq.isEmpty() || i == 2 && !Lands.me.isEmpty(), s.voiceTo == i)) { s.voiceTo = i; Os.changed(); } y += 21;
        u.text(L("Как говорить", "How"), X, y + 4, DIM); int k = u.tabs(new String[]{L("По голосу", "By voice"), L("По кнопке", "By key")}, s.vad ? 0 : 1, X + 78, y, (W - 78) / 2, 15); if ((k == 0) != s.vad) { s.vad = k == 0; Os.changed(); } int l = u.tabs(new String[]{L("Шёпот", "Whisper"), L("Голос", "Voice"), L("Крик", "Shout")}, s.voiceLoud, X + 82 + (W - 78) / 2, y, (W - 86) / 2, 15); if (l != s.voiceLoud) { s.voiceLoud = l; Os.changed(); } y += 20;
        // how loud it is, and from where on it counts
        float v = Math.min(1, Talker.level); u.soft(X, y, W, 9, 0xFF0E1415); u.box(X + 1, y + 1, (int) ((W - 2) * v), 7, Talker.talking ? GREEN : 0xFF4C6660); if (s.vad) { int m = X + 1 + (int) ((W - 2) * s.vadAt * s.vadAt); u.box(m, y - 1, 2, 11, AMBER); } y += 12; u.text(Talker.trouble.isEmpty() ? Talker.talking ? L("Тебя слышно: ", "You are heard: ") + name(Talker.mode) : s.vad ? L("Говори, и чат включится сам", "Speak and it switches itself on") : L("Держи клавишу: ", "Hold the key: ") + KeyBinds.VOICE.getTranslatedKeyMessage().getString() + L(", рация: ", ", radio: ") + KeyBinds.RADIO.getTranslatedKeyMessage().getString() : Talker.trouble, X, y, Talker.trouble.isEmpty() ? Talker.talking ? GREEN : DIM : RED, W); y += 13;
        int half = W / 2 - 4; if (s.vad) { u.text(L("Порог", "Threshold"), X, y, DIM); float q = u.slide("vad", s.vadAt, X, y + 9, half); if (q != s.vadAt) { s.vadAt = Math.max(0.03f, q); Os.changed(); } } u.text(L("Усиление", "Gain"), X + W / 2, y, DIM); float g = u.slide("gain", s.micGain, X + W / 2, y + 9, half); if (g != s.micGain) { s.micGain = Math.max(0.05f, g); Os.changed(); } y += 23;
        u.text(L("Громкость голосов", "Volume of the voices"), X, y, DIM); float o = u.slide("vvol", s.voiceVolume, X, y + 9, half); if (o != s.voiceVolume) { s.voiceVolume = o; Os.changed(); } String d = s.micName == null || s.micName.isEmpty() ? L("обычный", "default") : s.micName; if (u.button(u.cut(L("Микрофон: ", "Mic: ") + d, half - 8), X + W / 2, y + 4, half, 15, !devices.isEmpty(), false)) { int i = devices.indexOf(s.micName) + 1; s.micName = i >= devices.size() ? "" : devices.get(i); Os.changed(); } y += 24;
        if (u.button(s.selfTest ? L("Хватит, спасибо", "Enough, thanks") : L("Проверка: слышать себя", "Test: hear myself"), X, y, 140, 16, true, s.selfTest)) s.selfTest = !s.selfTest; if (u.button(L("Выключить микрофон", "Switch it off"), X + W - 128, y, 128, 16)) { s.mic = false; s.selfTest = false; Os.changed(); }
    }
    static String name(int m) { return switch (m & 15) { case Voice.WHISPER -> L("шёпотом", "in a whisper"); case Voice.SHOUT -> L("криком", "in a shout"); case Voice.RADIO -> where(1); case Voice.COUNTRY -> where(2); case Voice.SELF -> L("только себе", "by yourself only"); case Voice.CREW -> L("экипажу", "the crew"); default -> L("рядом", "nearby"); }; }
    private void people(Ui u, int X, int y, int W, int H) {
        var s = Os.set; boolean d = u.check(L("Слышать других", "Hear the others"), !s.deaf, X, y); if (d == s.deaf) { s.deaf = !d; Os.changed(); Os.send("voice", "deaf", s.deaf); } y += 17; H -= 17; var c = Minecraft.getInstance().getConnection(); List<net.minecraft.client.multiplayer.PlayerInfo> l = new ArrayList<>(c.getOnlinePlayers()); String me = Minecraft.getInstance().player.getGameProfile().name(); l.removeIf(i -> i.getProfile().name().equals(me)); var now = Talker.speakers(); l.sort((a, b) -> Boolean.compare(now.stream().anyMatch(q -> q.name.equals(b.getProfile().name())), now.stream().anyMatch(q -> q.name.equals(a.getProfile().name()))));
        if (l.isEmpty()) { u.mid(L("Пока ты здесь один", "You are alone here"), X, y + H / 2 - 8, W, DIM); return; } int o = u.roll("voices", X, y, W, H, l.size() * 21), at = y - o;
        for (var i : l) { String n = i.getProfile().name(); float v = s.voices.getOrDefault(n, 1f); boolean on = now.stream().anyMatch(q -> q.name.equals(n)); u.soft(X, at, W - 4, 19, on ? mix(CARD, GREEN, 0.25f) : CARD); PlayerFaceRenderer.draw(u.g, i.getSkin(), X + 5, at + 5, 9); u.text(n, X + 19, at + 6, on ? GREEN : INK, W - 180); float q = u.slide("v:" + n, v / 2, X + W - 152, at + 4, 90); if (Math.abs(q * 2 - v) > 0.01f) { s.voices.put(n, q * 2); Os.changed(); } if (u.button(v <= 0.01f ? L("Вернуть", "Unmute") : L("Заглушить", "Mute"), X + W - 58, at + 2, 52, 15, true, v <= 0.01f)) { s.voices.put(n, v <= 0.01f ? 1f : 0f); Os.changed(); } at += 21; } u.rolled();
    }

    // ------------------------------------------------------------------ over the game
    /** Who is speaking, and whether I am. */
    static void hud(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance(); var f = mc.font; int y = g.guiHeight() - 142; if (Os.set.mic && Talker.trouble.isEmpty() || Talker.talking) { int x = g.guiWidth() / 2 + 98, b = g.guiHeight() - 20; boolean on = Talker.talking; int c = on ? Voice.wired(Talker.mode) ? 0xFFF0B04A : 0xFF4CD08C : 0x90C8D4CE; mic(g, x, b, c); if (on) { int h = (int) (12 * Math.min(1, Talker.level)); g.fill(x + 11, b + 12 - h, x + 13, b + 12, c); g.drawString(f, name(Talker.mode), x + 17, b + 2, c); } }
        for (Talker.Speaker s : Talker.speakers()) { boolean wire = Voice.wired(s.mode); int c = s.noise ? 0xFFE8605A : wire ? 0xFFF0B04A : 0xFF4CD08C, w = f.width(s.name) + 26; g.fill(4, y, 4 + w, y + 13, 0x90101618); if (wire) { g.fill(8, y + 4, 13, y + 11, c); g.fill(12, y + 1, 13, y + 4, c); g.fill(9, y + 5, 12, y + 7, 0xFF101618); } else for (int i = 0; i < 3; i++) { int h = 2 + (int) (7 * Math.min(1, s.loud * (0.6f + 0.4f * (float) Math.sin(System.currentTimeMillis() / 70.0 + i * 1.7)))); g.fill(8 + i * 2, y + 11 - h, 9 + i * 2, y + 11, c); } g.drawString(f, s.name, 19, y + 3, 0xFFF0F6F2); y -= 15; if (y < 26) break; }
    }
    private static void mic(GuiGraphics g, int x, int y, int c) { g.fill(x + 3, y, x + 6, y + 7, c); g.fill(x + 1, y + 4, x + 2, y + 8, c); g.fill(x + 7, y + 4, x + 8, y + 8, c); g.fill(x + 2, y + 8, x + 7, y + 9, c); g.fill(x + 4, y + 9, x + 5, y + 11, c); g.fill(x + 2, y + 11, x + 7, y + 12, c); if (!Talker.talking && !Os.set.vad) g.fill(x, y + 5, x + 9, y + 6, 0xB0101618); }
}
