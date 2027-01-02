package com.monolith.f35b.client.os;

import com.monolith.f35b.os.Media;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.monolith.f35b.client.os.Os.L;

/** What has been put on by links: each is a station of its own that begins when somebody has put it on, and grows while the server makes the rest of it. */
public final class Tubes {
    /** One of them, as the server tells it. {@code state}: "look", "load", "make", or nothing once it plays; {@code wrong}: why there will be none. */
    public static final class One { public String id = "", title = "", by = "", who = "", state = "", wrong = "", what = ""; public boolean tv, live; public float part = -1; public Media.Station st; }
    public static final Map<String, One> ALL = new LinkedHashMap<>();
    /** The last one the server has taken from me, and its last word when it took none. */
    public static String mine = "", no = ""; private static long noAt; private static final Map<String, Long> SEEN = new HashMap<>();

    static void hear(CompoundTag t) {
        if (t.contains("yes")) { mine = t.getStringOr("yes", ""); no = ""; return; } if (t.contains("no")) { no = t.getStringOr("no", "net"); noAt = System.currentTimeMillis(); return; }
        String gone = t.getStringOr("gone", ""); if (!gone.isEmpty()) { ALL.remove(gone); SEEN.remove(gone); return; }
        One o = new One(); o.id = t.getStringOr("id", ""); if (o.id.isEmpty()) return; o.title = t.getStringOr("name", "?"); o.by = t.getStringOr("by", ""); o.who = t.getStringOr("who", ""); o.state = t.getStringOr("st", ""); o.wrong = t.getStringOr("e", ""); o.what = t.getStringOr("w", ""); o.tv = t.getBooleanOr("tv", true); o.live = t.getBooleanOr("live", false); o.part = t.getFloatOr("p", -1);
        List<Media.Track> l = new ArrayList<>(); ListTag k = t.getListOrEmpty("tracks"); for (int i = 0; i < k.size(); i++) { CompoundTag q = k.getCompoundOrEmpty(i); l.add(new Media.Track(o.title, q.getStringOr("h", ""), q.getLongOr("n", 0), Math.max(200, q.getIntOr("ms", 500)), null)); }
        o.st = new Media.Station(o.id, o.title, o.title, 0, o.tv, l, Math.max(1, t.getLongOr("from", 1)), t.getBooleanOr("open", false)); One was = ALL.put(o.id, o);
        if (o.id.equals(mine) && !o.wrong.isEmpty() && (was == null || was.wrong.isEmpty()) && !(Minecraft.getInstance().screen instanceof SetScreen)) Os.note(why(o.wrong, o.what));
    }
    static Media.Station station(String id) { One o = ALL.get(id); return o == null ? null : o.st; }
    static boolean own(One o) { var p = Minecraft.getInstance().player; return Os.boss || p != null && o.who.equals(p.getStringUUID()); }
    /** Somebody looks at it: the server hears of that once a minute, else it would take it for forgotten. */
    static void seen(Media.Station s) { if (s.start() <= 0) return; long now = System.currentTimeMillis(); Long t = SEEN.get(s.id()); if (t != null && now - t < 60_000) return; SEEN.put(s.id(), now); Os.send("tube", "on", s.id()); }
    /** The piece after this one is fetched while this one still plays. */
    static void ahead(Media.Station s, Cast.Spot p) { if (s.start() <= 0 || p == null || p.ms() < 400) return; int n = s.tracks().size(), i = p.index() + 1; if (i >= n) { if (s.open() || n < 2) return; i = 0; } String h = s.tracks().get(i).hash(); if (s.tv() && p.track().ms() - p.ms() < 7000) Reel.film(h); else Store.get(h); }
    static void leave() { ALL.clear(); SEEN.clear(); mine = no = ""; }

    /** What a screen without a picture says of itself; nothing when it has one. */
    public static String says(One o) {
        if (!o.wrong.isEmpty()) return why(o.wrong, o.what); String n = o.part >= 0 ? " " + Math.round(o.part * 100) + "%" : "";
        return switch (o.state) { case "look" -> L("Открываю ссылку…", "Opening the link…"); case "load" -> L("Скачиваю", "Fetching") + (n.isEmpty() ? "…" : n); case "make" -> L("Готовлю показ…", "Making it ready…"); default -> L("Настраиваюсь…", "Tuning in…"); };
    }
    /** The last refusal, for as long as it is news. */
    static String refused() { return no.isEmpty() || System.currentTimeMillis() - noAt > 9000 ? "" : why(no, ""); }
    static String why(String e, String what) {
        return switch (e) {
            case "site" -> what + L(" видео файлом не отдаёт и скачивать запрещает. Кинь ролик файлом в наш чат в Телеграме или Дискорде, он появится в «Медиа».", " does not give its films as files and forbids to take them. Send the film itself into our chat in Telegram or Discord, and it appears in Media.");
            case "page" -> L("На этой странице открытого видео нет. Нужна ссылка на сам файл или на трансляцию m3u8.", "There is no open film on this page. A link to the file itself or to an m3u8 broadcast is needed.");
            case "post" -> L("В этом посте видео не открыто всем. Перешли его нашему боту.", "The film of this post is not open to everybody. Forward it to our bot.");
            case "discord" -> L("Это ссылка на сообщение. Нажми на само видео и выбери «Копировать ссылку».", "This is a link to a message. Press the film itself and choose Copy link.");
            case "closed" -> L("Туда не пускают: открой доступ по ссылке.", "They let nobody in: open it for everybody with the link.");
            case "gone" -> L("По этой ссылке уже ничего нет.", "There is nothing behind this link any more.");
            case "big" -> L("Файл слишком большой для показа.", "The file is too large to be shown.");
            case "kind", "bad", "long" -> L("Это не видео, не музыка и не картинка.", "This is no film, no music and no picture.");
            case "drm" -> L("Эта трансляция зашифрована, её не показать.", "This broadcast is locked and cannot be shown.");
            case "tool" -> L("На сервере нет ffmpeg. Команда для сервера: apt install -y ffmpeg", "The server has no ffmpeg. For its console: apt install -y ffmpeg");
            case "busy" -> L("Сейчас готовится другое. Подожди минуту.", "Something else is being made ready. Wait a minute.");
            case "much" -> L("Слишком много ссылок за час.", "Too many links within an hour.");
            case "off" -> L("Ссылки на этом сервере ставит только администрация.", "Only the staff puts links on here.");
            case "far" -> L("Подойди ближе к экрану.", "Come nearer to the screen.");
            case "link", "nohost", "inside" -> L("Такого адреса нет. Нужна ссылка вида https://…", "There is no such address. A link like https://… is needed.");
            case "adult" -> L("Такое здесь не показывают.", "That is not shown here.");
            case "over" -> L("Трансляция закончилась.", "The broadcast is over.");
            default -> L("Не открылось. Проверь ссылку и попробуй ещё раз.", "It did not open. Check the link and try again.");
        };
    }
    private Tubes() { }
}
