package com.monolith.f35b.client.os;

import com.monolith.f35b.client.suit.OwnSkins;
import com.monolith.f35b.suit.OwnSkin;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/**
 * A skin of one's own: from the name of a licensed player, a link or a file beside the game. It is tried on in the mirror first, where only
 * the player sees it, and with "put on" it goes to the server and from there to everybody who sees him.
 */
public final class AppSkin extends App {
    private interface Source { byte[] get() throws IOException, InterruptedException; }
    private static int tab;
    /** The server's word when it will not take the sheet. */
    static volatile String refused;
    private final Ui.Field nick = new Ui.Field(L("ник, например Notch", "a name, Notch say"), 16), link = new Ui.Field("https://…", 400);
    private List<Path> files = List.of(); private long listed;
    private byte[] tried, sent, before; private String note = "", from = ""; private boolean bad, busy; private float turn = -25; private int drag = -1, turnOfWork; private long touched, sentTime;
    public AppSkin() { wide = 348; high = 206; refused = null; }
    @Override public void closed() { OwnSkins.trying = null; }

    private static String why(IOException e) {
        String m = String.valueOf(e.getMessage());
        if (m.equals("name")) return L("Ник: латинские буквы, цифры и _, от 2 до 16", "A name: Latin letters, digits and _, 2 to 16");
        if (m.equals("nobody")) return L("Лицензии с таким ником нет", "Nobody with a licence bears this name");
        if (m.equals("plain")) return L("У этого игрока обычный скин, своего нет", "This player wears a plain skin, none of his own");
        if (m.startsWith("size ")) return L("Это не скин: нужен PNG 64×64, а здесь ", "This is no skin: a PNG of 64×64 is needed, and this is ") + m.substring(5);
        if (m.equals("picture")) return L("Это не картинка", "This is no picture");
        if (m.equals("empty")) return L("На листе нет тела: это не скин", "There is no body on the sheet: this is no skin");
        if (m.equals("large")) return L("Файл слишком большой для скина", "The file is too large for a skin");
        if (m.equals("link")) return L("Это не ссылка: нужна вида https://…", "This is no link: one like https://… is needed");
        if (m.startsWith("status ")) return L("Там ответили отказом: ", "They refused there: ") + m.substring(7);
        return L("Не скачалось. Проверь интернет и попробуй ещё раз", "It did not come. Check the internet and try again");
    }
    private void take(Source s, String doing, String what) {
        if (busy) return;
        busy = true; bad = false; note = doing; int n = ++turnOfWork;
        Store.WORK.execute(() -> {
            byte[] b = null; String err = null;
            try { b = s.get(); } catch (IOException e) { err = why(e); } catch (InterruptedException e) { err = L("Прервано", "Interrupted"); Thread.currentThread().interrupt(); } catch (RuntimeException | LinkageError e) { err = L("Не получилось прочитать", "It could not be read"); }
            byte[] got = b; String no = err;
            Minecraft.getInstance().execute(() -> {
                if (n != turnOfWork) return;
                busy = false;
                if (got == null) { bad = true; note = no; return; }
                tried = got; from = what; OwnSkins.trying = got; note = L("Примерка: так тебя увидят. Нравится? Жми «Надеть»", "Trying on: this is how you will be seen. Like it? Press \"Put on\"");
            });
        });
    }

    @Override
    public void frame(Ui u) {
        var me = Minecraft.getInstance().player; if (me == null) return;
        int X = u.x + 4, Y = u.y + 3, W = u.w - 8, H = u.h - 6, side = 104;
        byte[] worn = me.getAttached(OwnSkin.TYPE); boolean barred = Boolean.TRUE.equals(me.getAttached(OwnSkin.BARRED));
        if (sent != null && worn != null && worn != before) { sent = null; tried = null; from = ""; OwnSkins.trying = null; bad = false; note = L("Надет. Его видят все, кто видит тебя", "It is on. Everybody who sees you sees it"); }
        String no = refused; if (no != null) { refused = null; if (sent != null) { sent = null; bad = true; note = no; } }
        if (sent != null && System.currentTimeMillis() - sentTime > 8000) { sent = null; bad = true; note = L("Сервер не ответил. Попробуй ещё раз", "The server did not answer. Try again"); }
        // the mirror: turned with a finger, or by itself
        u.soft(X, Y, side, H - 20, 0xFF161F22);
        if (u.press && u.in(X, Y, side, H - 20)) drag = u.mx; if (!u.held) drag = -1;
        if (drag >= 0) { turn += (u.mx - drag) * 2.2f; drag = u.mx; touched = System.currentTimeMillis(); } else if (System.currentTimeMillis() - touched > 2500) turn += 0.6f;
        AppStyle.doll(u.g, X + 2, Y + 2, X + side - 2, Y + H - 22, (H - 26) * 0.40f, turn, me);
        boolean slim = tried != null ? OwnSkin.slim(tried) : OwnSkin.slim(worn);
        if (u.button(slim ? L("Руки: тонкие", "Arms: thin") : L("Руки: обычные", "Arms: usual"), X, Y + H - 17, side, 16, tried != null && !busy, false)) { int[] a = OwnSkin.unpack(tried); if (a != null) { tried = OwnSkin.pack(a, !slim); OwnSkins.trying = tried; } }

        int x = X + side + 6, w = W - side - 6, y = Y;
        tab = u.tabs(new String[]{L("Ник", "Name"), L("Ссылка", "Link"), L("Файл", "File")}, tab, x, y, w, 15); y += 20;
        if (tab == 0) {
            u.wrap(L("Ник игрока с лицензией Minecraft. Возьму скин, который он носит сейчас.", "The name of a player with a Minecraft licence. The skin he wears now is taken."), x, y, w, DIM); y += 30;
            boolean go = u.field(nick, x, y, w - 64, 16) | u.button(L("Найти", "Find"), x + w - 60, y, 60, 16, !busy && !nick.get().isBlank(), false);
            if (go && !nick.get().isBlank()) { String n = nick.get().strip(); take(() -> OwnSkins.named(n), L("Ищу скин игрока ", "Looking for the skin of ") + n + "…", n); }
        } else if (tab == 1) {
            u.wrap(L("Ссылка на картинку скина: PNG 64×64. Скачаю её сам, другим уйдёт уже готовый скин.", "A link to the picture of a skin: a PNG of 64×64. I fetch it myself, the others get the finished skin."), x, y, w, DIM); y += 30;
            boolean go = u.field(link, x, y, w - 84, 16) | u.button(L("Загрузить", "Fetch"), x + w - 80, y, 80, 16, !busy && !link.get().isBlank(), false);
            if (go && !link.get().isBlank()) { String l = link.get().strip(); take(() -> OwnSkins.link(l), L("Скачиваю…", "Fetching…"), L("ссылка", "link")); }
        } else {
            if (System.currentTimeMillis() - listed > 1500) { listed = System.currentTimeMillis(); files = OwnSkins.files(); }
            u.wrap(L("Положи PNG скина в папку monolith_skins рядом с папкой mods, он появится здесь.", "Put the PNG of a skin into the folder monolith_skins beside the folder mods, and it appears here."), x, y, w, DIM); y += 30;
            int area = Y + H - 62 - y, o = u.roll("skins", x, y, w, area, files.size() * 16);
            for (int i = 0; i < files.size(); i++) {
                int at = y + i * 16 - o; if (at < y - 16 || at > y + area) continue;
                Path f = files.get(i); String n = f.getFileName().toString(); boolean on = tried != null && n.equals(from);
                u.soft(x, at, w - 4, 14, on ? mix(CARD, GREEN, 0.25f) : CARD); u.text(n, x + 5, at + 3, on ? GREEN : INK, w - 14); u.spot("skin:" + n, x, at, w - 4, 14);
                if (!busy && u.tapped(x, at, w - 4, 14)) take(() -> OwnSkins.file(f), L("Читаю ", "Reading ") + n + "…", n);
            }
            u.rolled(); if (files.isEmpty()) u.mid(L("В папке пока пусто", "The folder is empty so far"), x, y + area / 2 - 4, w, DIM);
        }
        int ny = Y + H - 58;
        if (barred) u.wrap(L("Свой скин тебе запретили. Спроси у администрации сервера.", "You have been barred from a skin of your own. Ask the staff of the server."), x, ny, w, RED);
        else if (!note.isEmpty()) u.wrap(note, x, ny, w, bad ? RED : busy ? AMBER : GREEN);
        else u.wrap(worn != null ? L("На тебе свой скин. Можно сменить или снять.", "You wear a skin of your own. It can be changed or taken off.") : L("Сейчас на тебе обычный скин игры.", "You wear the plain skin of the game now."), x, ny, w, DIM);
        int bw = (w - 4) / 2;
        if (u.button(L("Надеть", "Put on"), x, Y + H - 17, bw, 17, tried != null && !busy && !barred && sent == null, true)) { sent = tried; before = worn; sentTime = System.currentTimeMillis(); bad = false; note = L("Отправляю на сервер…", "Sending to the server…"); Os.send("k.set", "d", tried); }
        if (u.button(tried != null ? L("Убрать примерку", "Stop trying") : L("Снять скин", "Take it off"), x + bw + 4, Y + H - 17, w - bw - 4, 17, (worn != null || tried != null) && !busy, false)) {
            if (tried != null) { tried = null; sent = null; from = ""; OwnSkins.trying = null; note = ""; bad = false; }
            else { Os.send("k.off"); note = ""; }
        }
    }
}
