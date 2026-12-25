package com.monolith.f35b.client.os;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConfirmLinkScreen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.net.URI;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** Discord and Telegram: tie the own telephone with a code, and, for a commander or the leader of a country, join a group or a channel to a chat of the game. */
public final class AppLink extends App {
    /** What the server says about it: the two bots, the own ties, the joined chats. */
    public static CompoundTag state = new CompoundTag(), code; private static long till; private static Qr square; private static String drawn = ""; private static int tab, rooms;
    public AppLink() { wide = 344; high = 216; code = null; Os.send("link", "o", "get"); }
    static void leave() { state = new CompoundTag(); code = null; }
    static void hear(CompoundTag t) { CompoundTag c = code; int n = t.getListOrEmpty("rooms").size(); if (c != null && (c.getBooleanOr("room", false) ? n > rooms : !t.getCompoundOrEmpty("me").getStringOr(c.getStringOr("k", ""), "").isEmpty() && state.getCompoundOrEmpty("me").getStringOr(c.getStringOr("k", ""), "").isEmpty())) code = null; state = t; }
    static void coded(CompoundTag t) { code = t; till = System.currentTimeMillis() + t.getIntOr("s", 600) * 1000L; rooms = state.getListOrEmpty("rooms").size(); }
    private static final int BLUE = 0xFF3A98DC, VIOLET = 0xFF6A74EE;
    /** A little sign: where a line comes from. */
    static int badge(Ui u, String kind, int x, int y) { boolean tg = kind.equals("tg"); u.soft(x, y, 13, 9, tg ? BLUE : VIOLET); u.g.pose().pushMatrix(); u.g.pose().translate(x + 2, y + 2); u.g.pose().scale(0.72f, 0.72f); u.text(tg ? "TG" : "DS", 0, 0, 0xFFFFFFFF); u.g.pose().popMatrix(); return 16; }
    static int badges(Ui u, String kinds, int right, int y) { if (kinds.isEmpty()) return 0; int w = 0; for (String k : kinds.split(",")) { w += 15; badge(u, k.equals("Telegram") || k.equals("tg") ? "tg" : "dc", right - w, y); } return w; }
    private static CompoundTag bot(String k) { return state.getCompoundOrEmpty(k); }
    private static String name(String k) { return k.equals("tg") ? "Telegram" : "Discord"; }
    private static void open(String url) { try { URI q = URI.create(url); if ("https".equals(q.getScheme())) ConfirmLinkScreen.confirmLinkNow(Minecraft.getInstance().screen, q, false); } catch (IllegalArgumentException ignored) { } }

    @Override
    public void frame(Ui u) {
        int X = u.x + 5, W = u.w - 10, y = u.y + 4; if (code != null && System.currentTimeMillis() > till) code = null; if (code != null) { coded(u, X, y, W, u.h - 8); return; }
        tab = u.tabs(new String[]{L("Мой телефон", "My telephone"), L("Чаты сервера", "Chats of the server")}, tab, X, y, W, 15); y += 20; int H = u.y + u.h - y - 3; if (!bot("tg").getBooleanOr("set", false) && !bot("dc").getBooleanOr("set", false)) nobody(u, X, y, W, H); else if (tab == 0) mine(u, X, y, W); else chats(u, X, y, W, H);
    }
    private void nobody(Ui u, int X, int y, int W, int H) {
        u.icon("link", X + W / 2 - 24, y + 8, 48); boolean boss = state.getBooleanOr("boss", false); y += 64; y += u.wrap(L("Чат КПК, Discord и Telegram вместе: пишешь там, читают здесь, и наоборот. На телефон придут личные сообщения и тревоги.", "The chat of the pocket computers, Discord and Telegram in one: what is written there is read here and the other way round. Letters and alarms reach your telephone."), X + 6, y, W - 12, INK) + 6;
        if (boss && state.getBooleanOr("broken", false)) y += u.wrap(L("Файл monolith/bridge.json не читается: проверь кавычки и запятые.", "monolith/bridge.json cannot be read: look at its quotes and commas."), X + 6, y, W - 12, RED) + 4;
        u.wrap(boss ? L("Чтобы включить, впиши токены ботов в файл monolith/bridge.json и набери /monolith reload. По шагам: файл «DISCORD И TELEGRAM.txt» рядом.", "To switch it on, put the tokens of the bots into monolith/bridge.json and type /monolith reload. The file beside it tells how, step by step.") : L("На этом сервере ботов пока нет, включить их может командир.", "This server has no bots yet; its commander can switch them on."), X + 6, y, W - 12, DIM); invites(u, X, u.y + u.h - 22, W);
    }

    // ------------------------------------------------------------------ the own telephone
    private void mine(Ui u, int X, int y, int W) {
        CompoundTag me = state.getCompoundOrEmpty("me"); int w = (W - 5) / 2, i = 0; boolean any = false;
        for (String k : new String[]{"tg", "dc"}) {
            CompoundTag b = bot(k); String n = me.getStringOr(k, ""); int a = X + i++ * (w + 5); boolean on = b.getBooleanOr("on", false), tied = !n.isEmpty(); any |= tied; u.soft(a, y, w, 58, CARD); badge(u, k, a + 6, y + 6); u.text(name(k), a + 23, y + 7, INK);
            if (tied) { u.text(n.equals("+") ? L("привязан", "tied") : n, a + 6, y + 22, GREEN, w - 12); if (u.button(L("Отвязать", "Untie") + (k.equals("tg") ? "" : " "), a + 6, y + 37, w - 12, 15)) Os.send("link", "o", "untie", "k", k); }
            else if (!b.getBooleanOr("set", false)) u.wrap(L("на сервере нет такого бота", "the server has no such bot"), a + 6, y + 22, w - 12, DIM); else if (!on) u.wrap(why(b), a + 6, y + 22, w - 12, AMBER);
            else { u.text(L("не привязан", "not tied"), a + 6, y + 22, DIM); if (u.button(L("Привязать ", "Tie ") + name(k), a + 6, y + 37, w - 12, 15, true, true)) Os.send("link", "o", "tie", "k", k); }
        }
        y += 66; if (!any) { u.wrap(L("Привяжи аккаунт, и когда тебя нет в игре, на телефон придут личные сообщения и тревоги: напали на страну, угнали технику, чужой перед камерой. Ответить можно прямо оттуда.", "Tie an account, and while you are away your telephone gets letters and alarms: your country is attacked, a vehicle is stolen, a stranger stands before a camera. You can answer right there."), X + 2, y, W - 4, DIM); return; }
        u.text(L("Что присылать, когда меня нет в игре:", "What to send while I am away:"), X + 2, y, DIM, W); y += 13; int half = W / 2; String[][] t = {{"letters", L("личные сообщения", "letters")}, {"alarms", L("тревоги", "alarms")}, {"country", L("чат страны", "the country's chat")}, {"always", L("и когда я в игре", "while I play, too")}};
        for (int q = 0; q < 4; q++) { boolean v = me.getBooleanOr(t[q][0], false), z = u.check(t[q][1], v, X + 2 + q % 2 * half, y + q / 2 * 16); if (z != v) { me.putBoolean(t[q][0], z); Os.send("link", "o", "set", "k", t[q][0], "v", z); } } y += 36;
        if (u.button(L("Проверить", "Test it"), X + 2, y, 90, 15)) Os.send("link", "o", "test"); y += 21; u.wrap(L("Ответ на сообщение бота придёт в КПК. Написать первым: /msg Ник текст, своей стране: /c текст.", "What you answer to the bot arrives here. To write first: /msg Name text, to your country: /c text."), X + 2, y, W - 4, 0xFF7C8B86);
    }
    private static String why(CompoundTag b) { String s = L(b.getStringOr("ru", ""), b.getStringOr("en", "")); return s.isEmpty() ? L("подключается…", "connecting…") : s; }

    // ------------------------------------------------------------------ the chats of the server
    private void chats(Ui u, int X, int y, int W, int H) {
        boolean boss = state.getBooleanOr("boss", false), lead = state.getBooleanOr("lead", false); int end = y + H; if (boss) for (String k : new String[]{"tg", "dc"}) { CompoundTag b = bot(k); badge(u, k, X + 1, y); String n = b.getStringOr("n", ""), w = L(b.getStringOr("ru", ""), b.getStringOr("en", "")); boolean on = b.getBooleanOr("on", false); u.text(!b.getBooleanOr("set", false) ? L("нет токена", "no token") : on ? n + L(" работает", " works") + (w.isEmpty() ? "" : ". " + w) : why(b), X + 18, y + 1, !b.getBooleanOr("set", false) ? DIM : on && w.isEmpty() ? GREEN : AMBER, W - 20); y += 12; }
        if (boss) y = joins(u, L("Связать общий чат:", "Join the common chat:"), false, X, y + 2, W); if (lead) y = joins(u, L("Связать чат страны:", "Join the country's chat:"), true, X, y + 2, W); y += 3; ListTag l = state.getListOrEmpty("rooms"); boolean in = invites(u, X, end - 16, W); int h = end - y - (in ? 20 : 0);
        if (l.isEmpty()) { u.wrap(boss || lead ? L("Пока ни один чат не связан. Можно связать группу, тему, канал Telegram и каналы Discord, каждый на своём языке.", "No chat is joined yet. Groups, topics and channels will do, each in its own language.") : L("Пока ни один чат не связан с игрой.", "No chat is joined to the game yet."), X + 2, y + 4, W - 4, DIM); return; }
        int o = u.roll("rooms", X, y, W, h, l.size() * 35), at = y - o;
        for (int i = 0; i < l.size(); i++) {
            CompoundTag r = l.getCompoundOrEmpty(i); String id = r.getStringOr("id", ""), land = r.getStringOr("land", ""), n = r.getStringOr("n", ""), w = L(r.getStringOr("ru", ""), r.getStringOr("en", "")); boolean may = !id.isEmpty(); u.soft(X, at, W - 4, 32, CARD); badge(u, r.getStringOr("k", ""), X + 5, at + 4); u.text((n.isEmpty() ? L("чат", "chat") : n) + (land.isEmpty() ? "" : " · " + land) + (w.isEmpty() ? "" : " · " + w), X + 22, at + 5, w.isEmpty() ? INK : AMBER, W - 48); int x = X + 5;
            for (String[] k : new String[][]{{"chat", L("чат", "chat")}, {"news", L("новости", "news")}, {"joins", L("входы", "comings")}}) { boolean v = r.getBooleanOr(k[0], false); int bw = u.font.width(k[1]) + 10; if (may) { if (u.button(k[1], x, at + 16, bw, 13, true, v)) Os.send("link", "o", "room", "k", k[0], "i", r.getIntOr("i", -1), "id", id); x += bw + 3; } else if (v) { u.text(k[1], x + 1, at + 18, DIM); x += bw; } }
            String g = r.getStringOr("lang", ""); if (may) { if (u.button(g.isEmpty() ? L("язык: как есть", "as written") : g.equals("ru") ? L("язык: русский", "in Russian") : L("язык: английский", "in English"), x, at + 16, 96, 13, true, !g.isEmpty())) Os.send("link", "o", "room", "k", "lang", "i", r.getIntOr("i", -1), "id", id); if (u.button("×", X + W - 22, at + 4, 14, 13)) Os.send("link", "o", "drop", "i", r.getIntOr("i", -1), "id", id); } at += 35;
        }
        u.rolled();
    }
    private static int joins(Ui u, String s, boolean land, int X, int y, int W) { u.text(s, X + 1, y + 4, DIM); int x = X + W - 2; for (String k : new String[]{"dc", "tg"}) { boolean on = bot(k).getBooleanOr("on", false); x -= 70; if (u.button(name(k) + (land ? " " : ""), x, y, 67, 15, on, on)) Os.send("link", "o", "code", "k", k, "land", land); } return y + 17; }
    /** The doors to the groups of the server, for everybody. */
    private static boolean invites(Ui u, int X, int y, int W) { boolean any = false; int x = X; for (String k : new String[]{"dc", "tg"}) { String q = bot(k).getStringOr("url", ""); if (!q.startsWith("https://")) continue; any = true; if (u.button(L("Вступить: ", "Join: ") + name(k), x, y, (W - 5) / 2, 15)) { CompoundTag t = new CompoundTag(); t.putString("k", k); t.putString("url", q); t.putInt("s", 600); t.putBoolean("door", true); coded(t); } x += (W - 5) / 2 + 5; } return any; }

    // ------------------------------------------------------------------ a code
    private void coded(Ui u, int X, int y, int W, int H) {
        String k = code.getStringOr("k", ""), c = code.getStringOr("code", ""), url = code.getStringOr("url", ""), n = bot(k).getStringOr("n", ""); boolean room = code.getBooleanOr("room", false), door = code.getBooleanOr("door", false), tg = k.equals("tg"); if (!door && !room && !tg) { url = bot("dc").getStringOr("url", ""); }
        int q = 0; if (!url.isEmpty()) { if (!drawn.equals(url)) { square = Qr.of(url); drawn = url; } if (square != null) q = dots(u, square, X + W, y, Math.min(H - 20, W / 2 - 6)); } int w = W - (q > 0 ? q + 8 : 0), at = y;
        badge(u, k, X + 1, at + 1); u.text(door ? name(k) + L(" сервера", " of the server") : room ? L("Связать чат: ", "Join a chat: ") + name(k) : L("Привязать ", "Tie ") + name(k), X + 18, at + 2, INK, w - 18); at += 17;
        String s = door ? L("Наведи телефон на код или открой ссылку на этом устройстве.", "Point your telephone at the code, or open the link on this device.")
                : room ? tg ? L("1. Наведи телефон на код или открой ссылку здесь.\n2. Выбери группу: бот войдёт в неё и сразу свяжет.\n\nТема или канал: добавь бота админом и напиши там:", "1. Point your telephone at the code, or open the link here.\n2. Choose a group: the bot joins it and that is all.\n\nA topic or a channel: make the bot an administrator and write there:") : L("1. Пригласи бота: наведи телефон на код или открой ссылку здесь.\n2. В нужном канале набери:", "1. Invite the bot: point your telephone at the code, or open the link here.\n2. In the channel you want, type:")
                : tg ? L("1. Наведи телефон на код или открой ссылку здесь.\n2. Нажми «Старт».\n\nНе открылось? Найди бота ", "1. Point your telephone at the code, or open the link here.\n2. Press Start.\n\nIt does not open? Find the bot ") + n + L(" и пришли ему код:", " and send it the code:") : L("В Discord сервера набери:", "In the Discord of the server, type:");
        at += u.wrap(s, X + 2, at, w - 4, DIM) + 4; if (!door) { String z = tg && !room ? c.substring(0, 4) + " " + c.substring(4) : (room ? "/here " : "/link ") + c; int bw = (int) (u.font.width(z) * 1.3f) + 12; u.soft(X + 2, at, bw, 18, 0xFF0E1415); u.big(z, X + 8, at + 5, 1.3f, Os.accent()); u.spot("code", X + 2, at, bw, 18); at += 22; if (!tg && !room) at += u.wrap(L("или пришли этот код боту ", "or send the code to the bot ") + n + L(" в личные сообщения", " in a private message") + (url.isEmpty() ? "" : L(". Вход в Discord сервера: код справа.", ". The door to that Discord is on the right.")), X + 2, at, w - 4, DIM) + 4; }
        int by = y + H - 15, left = (int) Math.max(0, (till - System.currentTimeMillis()) / 1000), x = X; if (u.button(L("Назад", "Back"), x, by, 50, 15)) { code = null; return; } x += 53; if (!url.isEmpty()) { if (u.button(L("Открыть здесь", "Open it here"), x, by, 86, 15, true, true)) open(url); x += 89; } if (!door && u.button(L("Скопировать", "Copy"), x, by, 72, 15)) { Minecraft.getInstance().keyboardHandler.setClipboard((room ? "/here " : tg ? "" : "/link ") + c); Os.note(L("Скопировано", "Copied")); } if (!door) u.end(left / 60 + ":" + (left % 60 < 10 ? "0" : "") + left % 60, X + W, by + 4, DIM);
    }
    /** White with a rim, every dot the same size, or no camera reads it. */
    private static int dots(Ui u, Qr q, int right, int y, int room) { int k = Math.max(1, room / (q.n + 6)), s = (q.n + 6) * k, x = right - s; u.box(x, y, s, s, 0xFFFFFFFF); for (int b = 0; b < q.n; b++) for (int a = 0; a < q.n; a++) if (q.on[b][a]) { int e = a; while (e + 1 < q.n && q.on[b][e + 1]) e++; u.box(x + (a + 3) * k, y + (b + 3) * k, (e - a + 1) * k, k, 0xFF000000); a = e; } u.spot("qr", x, y, s, s); return s; }
}
