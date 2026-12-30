package com.monolith.f35b.client.os;

import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.menu.GuideScreen;
import com.monolith.f35b.client.suit.LookScreen;
import com.monolith.f35b.client.suit.Visor;
import com.monolith.f35b.os.OsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** What meets a newcomer on a server: for whom he fights, a country of his own first and those that are there beside it; then his face; then what to begin with. */
public final class WelcomeScreen extends UiScreen {
    /** Comes up by itself; the trials answer for themselves. */
    public static boolean ask = true;
    private static CompoundTag news;
    private static final int W = 360, H = 206;
    final Founding form = new Founding(); private final CompoundTag word; private int step, tab; private AppSkin skin; private long sent, opened = System.currentTimeMillis(); private boolean founder, asked;

    private WelcomeScreen(CompoundTag t) { super("welcome"); word = t; if (!t.getBooleanOr("may", true)) tab = 1; }
    /** The server has asked for the window. */
    static void come(CompoundTag t) { news = t; Visor.askedAlready(); }
    static void leave() { news = null; }
    static void tick(Minecraft mc) {
        if (news == null || !ask || mc.player == null || !mc.player.isAlive() || mc.getOverlay() != null || mc.screen != null && !(mc.screen instanceof LookScreen)) return;
        mc.setScreen(new WelcomeScreen(news)); news = null;
    }
    public int step() { return step; }

    @Override
    protected void paint(Ui u) {
        int w = Math.min(W, width - 6), h = Math.min(H, height - 4), X = (width - w) / 2, Y = (height - h) / 2, x = X + 8, cw = w - 16, y = Y + 25;
        u.soft(X - 1, Y - 1, w + 2, h + 2, 0xFF35444A); u.soft(X, Y, w, h, BACK);
        String[] s = {L("Страна", "Country"), L("Скин", "Skin"), L("С чего начать", "First steps")}; int at = x;
        for (int i = 0; i < 3; i++) { boolean on = i == step, done = i < step; u.soft(at, Y + 6, 13, 13, on ? Os.accent() : done ? 0xFF1F5A40 : CARD2); u.mid(done ? "+" : "" + (i + 1), at, Y + 9, 13, on ? 0xFF101416 : INK); u.text(s[i], at + 17, Y + 9, on ? INK : DIM); at += 25 + u.font.width(s[i]); if (i < 2) { u.box(at - 3, Y + 12, 12, 1, 0xFF35444A); at += 14; } }
        String out = step == 2 ? L("Закрыть", "Close") : step == 1 ? L("Пропустить", "Skip") : L("Позже", "Later"); int ow = u.font.width(out) + 12; u.spot("later", X + w - ow - 6, Y + 5, ow, 15); if (u.button(out, X + w - ow - 6, Y + 5, ow, 15)) { if (step == 1) go(2); else { onClose(); return; } }
        if (step == 0 && !Lands.me.isEmpty()) go(1);
        switch (step) { case 0 -> country(u, x, y, cw, Y + h - 6 - y); case 1 -> face(u, x, y, cw, Y + h - 6 - y); default -> first(u, x, y, cw, Y + h - 6 - y); }
    }
    private void go(int n) { if (n == 1 && !word.getBooleanOr("skins", true)) n = 2; if (step == 1 && skin != null) { skin.closed(); skin = null; } step = n; u.focus = null; }

    private void country(Ui u, int x, int y, int w, int h) {
        u.big(L("За кого воюешь?", "Whom do you fight for?"), x, y, 1.35f, INK); y += 16; boolean may = word.getBooleanOr("may", true); int n = Lands.ALL.size();
        int t = u.tabs(new String[]{L("Своя страна", "A country of my own"), L("Вступить · ", "Join · ") + n}, tab, x, y, w, 16); if (t != tab) { tab = t; u.focus = null; } u.spot("own", x, y, w / 2, 16); u.spot("join", x + w / 2, y, w / 2, 16); y += 21; h -= 37;
        if (tab == 0 && !may) { u.wrap(L("Страны на этом сервере создаёт командир. Вступи в готовую.", "On this server the commander makes the countries. Join one that is there."), x, y + 20, w, AMBER); return; }
        if (tab == 0) { if (form.frame(u, x, y, w, Lands.mine.getIntOr("found", word.getIntOr("price", 0)), Lands.money()) && System.currentTimeMillis() - sent > 1500) { sent = System.currentTimeMillis(); founder = true; Os.send("w.found", form.form()); } }
        else { if (n == 0) u.wrap(L("Стран пока нет. Создай первую: это бесплатно.", "There are no countries yet. Found the first one: it is free."), x, y + h / 2 - 14, w, DIM); else AppsWar.countries(u, x, y, w, h - 12, true); }
        // what the server has said to it, if it did not like it
        Os.Note last = Os.LOG.isEmpty() ? null : Os.LOG.get(Os.LOG.size() - 1); String say = last != null && last.time() > opened && System.currentTimeMillis() - last.time() < 9000 ? last.text() : "";
        if (!say.isEmpty()) u.text(say, x, y + h - 8, AMBER, w); else if (tab == 1 && n > 0) u.text(L("Сменить страну можно потом: КПК → «Страна»", "The country can be changed later: PDA, Country"), x, y + h - 8, DIM, w);
    }
    private void face(Ui u, int x, int y, int w, int h) {
        if (skin == null) skin = new AppSkin(); int nx = x + w - 92; u.spot("next", nx, y + h - 17, 92, 17);
        if (u.button(L("Дальше", "Next"), nx, y + h - 17, 92, 17, true, true)) { go(2); return; }
        u.text(L("Поставь свой скин, его увидят все. Или нажми «Дальше».", "Put on a skin of your own, everybody will see it. Or press Next."), x, y + h - 12, DIM, w - 98);
        u.x = x - 4; u.y = y - 3; u.w = w + 8; u.h = h - 18; skin.frame(u);
    }
    private void first(Ui u, int x, int y, int w, int h) {
        Lands.Nation n = Lands.ALL.get(Lands.me); u.big(n == null ? L("Готово, поехали", "All set") : L("Ты за ", "You fight for ") + n.name(), x, y, 1.35f, n == null ? INK : n.rgb()); y += 18; String key = KeyBinds.PDA.getTranslatedKeyMessage().getString();
        if (founder) y = line(u, Lands.stack("standard"), L("Займи землю", "Take land"), L("Поставь «Штандарт области» под открытым небом, он уже у тебя. Область станет твоей.", "Put the region standard under the open sky, you have one. The region will be yours."), x, y, w);
        else if (n != null) y = line(u, Lands.stack("standard"), L("Твоя страна", "Your country"), L("Лидер ", "Led by ") + n.lead() + L(". Чат страны: КПК → «Чат».", ". The chat of the country: PDA, Chat."), x, y, w);
        else y = line(u, Lands.stack("standard"), L("Страна", "A country"), L("Создать или вступить можно позже: КПК → «Страна».", "Found or join one later: PDA, Country."), x, y, w);
        y = line(u, new ItemStack(OsBlocks.PDA), "КПК [" + key + "]", L("Карта, работа, магазин, чат и рация. Он уже в инвентаре.", "Map, work, market, chat and radio. It is in your inventory."), x, y, w);
        y = line(u, Lands.stack("minecraft:gold_ingot"), L("Первые деньги", "First money"), L("КПК → «Контракты»: бери задание, за него платят.", "PDA, Contracts: take a task, it pays."), x, y, w);
        y = line(u, Lands.stack("minecraft:book"), L("Как водить и летать", "How to drive and fly"), L("Коротко и по делу, с картинками.", "Short and to the point, with pictures."), x, y, w);
        int by = Y(h) - 17; u.spot("guide", x, by, 110, 17); if (u.button(L("Обучение", "The guide"), x, by, 110, 17)) { Os.send("hi.done"); minecraft.setScreen(new GuideScreen(null)); return; }
        u.spot("play", x + w - 140, by, 140, 17); if (u.button(L("Играть", "Play"), x + w - 140, by, 140, 17, true, true)) onClose();
    }
    private int Y(int h) { int all = Math.min(H, height - 4); return (height - all) / 2 + all - 6; }
    private static int line(Ui u, ItemStack i, String a, String b, int x, int y, int w) { u.soft(x, y, w, 27, CARD); u.item(i, x + 6, y + 5); u.text(a, x + 30, y + 4, AMBER, w - 34); u.wrap(b, x + 30, y + 15, w - 34, DIM); return y + 30; }

    @Override
    public void onClose() {
        if (skin != null) { skin.closed(); skin = null; } Os.send("hi.done"); super.onClose();
        if (Lands.me.isEmpty()) Os.note(L("Страну можно выбрать потом: КПК → «Страна»", "The country can wait: PDA, Country"));
    }
}
