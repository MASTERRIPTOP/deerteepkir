package com.monolith.f35b.client.menu;

import com.mojang.blaze3d.platform.InputConstants;
import com.monolith.f35b.client.Layout;
import com.monolith.f35b.client.os.Cast;
import com.monolith.f35b.client.os.Os;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import static com.monolith.f35b.client.os.Os.L;

/**
 * All settings in one place, the game's own and those of the mod: the picture, the screen, the hands, the sound, the radio. Rows are as high as a thumb is wide, every number has a
 * minus and a plus beside its bar, and a search finds a row by any of its words. The first page sets everything at once for a weak telephone, a strong one or a computer.
 */
public final class SetupScreen extends Screen {
    private static final int ROW = 84, HEAD = 46, TABS = 8, FAST = 0, PICTURE = 1, DISPLAY = 2, HANDS = 3, SOUND = 4, RADIO = 5, MACHINES = 6, MORE = 7;
    private static final int[] SIGN = {16, 5, 17, 18, 19, 20, 21, 22};
    private static int tab; private final Screen back; private final Pad pad = new Pad(); private final List<Row> rows = new ArrayList<>(); private float shown, off, want, high, listX, listY, listW, listH; private String find = ""; private boolean typing, dragging, moved; private Row held; private double grabY, grabOff; private KeyMapping waits; private long sure;
    public SetupScreen(Screen back) { super(Component.literal("Настройки")); this.back = back; }
    public static SetupScreen at(Screen back, int page) { tab = Math.floorMod(page, TABS); return new SetupScreen(back); }
    private static String name(int t) { return switch (t) { case FAST -> L("Быстро", "Quick"); case PICTURE -> L("Графика", "Picture"); case DISPLAY -> L("Экран", "Screen"); case HANDS -> L("Управление", "Controls"); case SOUND -> L("Звук", "Sound"); case RADIO -> L("Голос и рация", "Voice and radio"); case MACHINES -> L("Техника", "Machines"); default -> L("Ещё", "More"); }; }

    // ------------------------------------------------------------------ what a row can be
    private abstract static class Row {
        String name = "", note = ""; int tab; Runnable reset = () -> { };
        int tall() { return ROW; } abstract void draw(SetupScreen s, GuiGraphics g, float x, float y, float w); void drag(SetupScreen s, float ux) { }
    }
    private static final class Title extends Row { Title(String n) { name = n; } @Override int tall() { return HEAD; } @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { float e = Pad.wide(Pad.c(name.toUpperCase(Locale.ROOT)), 20, true); Menu.head(g, Pad.c(name.toUpperCase(Locale.ROOT)), 20, x + 4, y + 34, 0, 0xFFB03A | s.pad.ink(1)); g.fill((int) (x + e + 20), (int) y + 27, (int) (x + w), (int) y + 28, 0xFFB03A | s.pad.ink(0.22f)); } }
    private static final class Switch extends Row {
        final BooleanSupplier get; final Consumer<Boolean> set; float at = -1; Switch(BooleanSupplier get, Consumer<Boolean> set) { this.get = get; this.set = set; }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { boolean on = get.getAsBoolean(); at = at < 0 ? on ? 1 : 0 : at + ((on ? 1 : 0) - at) * Math.min(1, s.pad.dt * 0.5f + 0.1f); s.pad.hit("sw:" + name, x, y, w, ROW - 6, () -> { set.accept(!get.getAsBoolean()); s.touched(); }); float bx = x + w - 122, by = y + 17; int c = Menu.mix(0x2A2F33, 0xE08A1E, at); g.fill((int) bx, (int) by, (int) bx + 100, (int) by + 44, c | s.pad.ink(1)); g.fill((int) (bx + 4 + 50 * at), (int) by + 4, (int) (bx + 46 + 50 * at), (int) by + 40, Menu.mix(0x8C9094, 0xFFF4DC, at) | s.pad.ink(1)); Menu.text(g, Pad.c(on ? L("Вкл", "On") : L("Выкл", "Off")), 20, bx - 14, y + 46, 1, (on ? 0xFFC87A : 0x8E8B83) | s.pad.ink(1)); }
    }
    private static final class Slide extends Row {
        final DoubleSupplier get; final DoubleConsumer set; final double lo, hi, step; final java.util.function.DoubleFunction<String> say; float bx, bw; Slide(double lo, double hi, double step, DoubleSupplier get, DoubleConsumer set, java.util.function.DoubleFunction<String> say) { this.lo = lo; this.hi = hi; this.step = step; this.get = get; this.set = set; this.say = say; }
        void put(SetupScreen s, double v) { v = Mth.clamp(Math.round((v - lo) / step) * step + lo, lo, hi); if (Math.abs(v - get.getAsDouble()) > step * 0.01) { set.accept(v); s.touched(); } }
        @Override void drag(SetupScreen s, float ux) { put(s, lo + (hi - lo) * Mth.clamp((ux - bx) / bw, 0, 1)); }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) {
            double v = get.getAsDouble(); float k = (float) Mth.clamp((v - lo) / (hi - lo), 0, 1), cw = Math.min(430, w * 0.5f), cx = x + w - cw - 14; s.pad.knob(g, "minus:" + name, cx, y + 12, 54, -1, "−", v > lo + step * 0.01, () -> put(s, get.getAsDouble() - step)); s.pad.knob(g, "plus:" + name, cx + cw - 54, y + 12, 54, -1, "+", v < hi - step * 0.01, () -> put(s, get.getAsDouble() + step)); bx = cx + 68; bw = cw - 136;
            g.fill((int) bx, (int) y + 46, (int) (bx + bw), (int) y + 54, 0x2A2F33 | s.pad.ink(1)); g.fill((int) bx, (int) y + 46, (int) (bx + bw * k), (int) y + 54, 0xE08A1E | s.pad.ink(1)); g.fill((int) (bx + bw * k) - 7, (int) y + 38, (int) (bx + bw * k) + 7, (int) y + 62, 0xFFF4DC | s.pad.ink(1)); Pad.fit(g, say.apply(v), 21, bx + bw / 2, y + 30, 0.5f, bw, false, 0xFFC87A | s.pad.ink(1));
        }
    }
    private static final class Pick extends Row {
        final IntSupplier get; final IntConsumer set; final String[] of; Pick(IntSupplier get, IntConsumer set, String... of) { this.get = get; this.set = set; this.of = of; }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { int n = Math.floorMod(get.getAsInt(), of.length); float cw = Math.min(430, w * 0.5f), cx = x + w - cw - 14; s.pad.knob(g, "prev:" + name, cx, y + 12, 54, -1, "‹", true, () -> { set.accept(Math.floorMod(n - 1, of.length)); s.touched(); }); s.pad.knob(g, "next:" + name, cx + cw - 54, y + 12, 54, -1, "›", true, () -> { set.accept((n + 1) % of.length); s.touched(); }); g.fill((int) cx + 58, (int) y + 12, (int) (cx + cw - 58), (int) y + 66, 0x1C2023 | s.pad.ink(0.9f)); Pad.fit(g, of[n], 22, cx + cw / 2, y + 47, 0.5f, cw - 136, false, 0xFFC87A | s.pad.ink(1)); for (int i = 0; i < of.length && of.length < 12; i++) g.fill((int) (cx + cw / 2 + (i - of.length / 2f) * 14), (int) y + 58, (int) (cx + cw / 2 + (i - of.length / 2f) * 14) + 10, (int) y + 61, (i == n ? 0xFFB03A : 0x4A5054) | s.pad.ink(1)); }
    }
    private static final class Go extends Row {
        final Runnable go; final String word; Go(String word, Runnable go) { this.go = go; this.word = word; }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { float bw = Math.max(170, Pad.pillWide(word, -1) + 20), k = s.pad.hit("go:" + name, x, y, w, ROW - 6, go); g.fill((int) (x + w - bw - 14), (int) y + 12, (int) (x + w - 14), (int) y + 66, Menu.mix(0x2A2F33, 0xE08A1E, k) | s.pad.ink(1)); Pad.fit(g, word, 22, x + w - 14 - bw / 2, y + 46, 0.5f, bw - 20, false, Menu.mix(0xFFC87A, 0x14100A, k) | s.pad.ink(1)); }
    }
    private static final class Key extends Row {
        final KeyMapping k; String more = ""; Key(KeyMapping k) { this.k = k; name = Component.translatable(k.getName()).getString(); int cut = name.length() > 34 ? name.indexOf(" / ") : -1; if (cut > 0) { more = name.substring(cut + 3); name = name.substring(0, cut); } reset = () -> k.setKey(k.getDefaultKey()); }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { boolean me = s.waits == k; float bw = 230, q = s.pad.hit("key:" + name, x, y, w, ROW - 6, () -> s.waits = me ? null : k); boolean two = false; for (KeyMapping o : Minecraft.getInstance().options.keyMappings) if (o != k && !k.isUnbound() && o.same(k) && o.getCategory() == k.getCategory()) two = true; g.fill((int) (x + w - bw - 14), (int) y + 12, (int) (x + w - 14), (int) y + 66, (me ? 0xE08A1E : Menu.mix(0x1C2023, 0x3A3020, q)) | s.pad.ink(1)); g.fill((int) (x + w - bw - 14), (int) y + 63, (int) (x + w - 14), (int) y + 66, (two ? 0xE8605A : 0xFFB03A) | s.pad.ink(0.6f)); Pad.fit(g, me ? L("нажми клавишу", "press a key") : k.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT), 22, x + w - 14 - bw / 2, y + 46, 0.5f, bw - 20, false, (me ? 0x14100A : 0xFFC87A) | s.pad.ink(1)); }
    }
    /** Five plates that set everything at once. */
    private static final class Kits extends Row {
        @Override int tall() { return 262; }
        @Override void draw(SetupScreen s, GuiGraphics g, float x, float y, float w) { String[] n = {L("Слабый телефон", "Weak telephone"), L("Телефон", "Telephone"), L("Мощный телефон", "Strong telephone"), L("Компьютер", "Computer"), L("Всё на максимум", "Everything at the top")}, t = {L("Главное, чтобы не тормозило", "Above all it runs"), L("Ровные кадры, видно хорошо", "Even frames, a good view"), L("Дальше видно, больше деталей", "A longer view, more detail"), L("Красиво и быстро", "Handsome and fast"), L("Для сильной видеокарты", "For a strong card")}; int[] ic = {23, 23, 16, 17, 13}; int now = s.kit(); float cw = (w - 20) / 3; for (int i = 0; i < 5; i++) { float pw = i < 3 ? cw : (w - 10) / 2, px = x + i % 3 * (pw + 10), py = y + i / 3 * 128; int k = i; g.fill((int) px, (int) py, (int) (px + pw), (int) py + 116, 0x3A4248 | s.pad.ink(0.5f)); s.pad.tile(g, "kit" + i, px, py, pw, 116, ic[i], n[i], t[i], () -> s.apply(k)); if (now == i) { g.fill((int) px, (int) py, (int) (px + pw), (int) py + 4, 0xFFB03A | s.pad.ink(1)); } } }
    }

    // ------------------------------------------------------------------ the rows
    private Row add(int tab, String ru, String en, String nru, String nen, Row r) { r.tab = tab; r.name = L(ru, en); r.note = L(nru, nen); rows.add(r); return r; }
    private void title(int tab, String ru, String en) { Row r = new Title(L(ru, en)); r.tab = tab; rows.add(r); }
    private Row bool(int tab, String ru, String en, String nru, String nen, OptionInstance<Boolean> o, boolean normal) { Row r = add(tab, ru, en, nru, nen, new Switch(o::get, o::set)); r.reset = () -> o.set(normal); return r; }
    private Row own(int tab, String ru, String en, String nru, String nen, BooleanSupplier get, Consumer<Boolean> set, boolean normal) { Row r = add(tab, ru, en, nru, nen, new Switch(get, v -> { set.accept(v); Os.changed(); })); r.reset = () -> { set.accept(normal); Os.changed(); }; return r; }
    private Row whole(int tab, String ru, String en, String nru, String nen, OptionInstance<Integer> o, int lo, int hi, int step, int normal, java.util.function.DoubleFunction<String> say) { Row r = add(tab, ru, en, nru, nen, new Slide(lo, hi, step, () -> o.get(), v -> o.set((int) Math.round(v)), say)); r.reset = () -> o.set(normal); return r; }
    private Row part(int tab, String ru, String en, String nru, String nen, OptionInstance<Double> o, double lo, double hi, double step, double normal, java.util.function.DoubleFunction<String> say) { Row r = add(tab, ru, en, nru, nen, new Slide(lo, hi, step, () -> o.get(), o::set, say)); r.reset = () -> o.set(normal); return r; }
    private static String hundred(double v) { return Math.round(v * 100) + "%"; }

    private void fill() {
        rows.clear(); Minecraft mc = minecraft; Options o = mc.options; Os.Settings s = Os.set; boolean phone = Layout.phone();
        add(FAST, "Настроить всё сразу", "Set everything at once", "", "", new Kits()); title(FAST, "Чаще всего меняют", "Changed most often"); sight(FAST, o); scale(FAST, o); feel(FAST, o); loud(FAST, o); fov(FAST, o); far(FAST); corner(FAST);

        title(PICTURE, "Скорость", "Speed"); sight(PICTURE, o); whole(PICTURE, "Кадры в секунду, не больше", "Frames a second, at most", "На телефоне 60 берегут батарею", "On a telephone 60 spares the battery", o.framerateLimit(), 30, 260, 10, phone ? 60 : 120, v -> v >= 260 ? L("без предела", "no limit") : (int) v + ""); if (mc.hasSingleplayerServer() || mc.level == null) whole(PICTURE, "Дальность мира в одиночной игре", "How far the world lives, alone", "Дальше этого всё замирает", "Beyond it everything stands still", o.simulationDistance(), 5, 16, 1, phone ? 6 : 10, v -> (int) v + L(" чанков", " chunks")); far(PICTURE);
        part(PICTURE, "Дальность людей и вещей", "How far people and things are drawn", "Меньше: быстрее в толпе", "Less is faster in a crowd", o.entityDistanceScaling(), 0.5, 5, 0.25, phone ? 0.75 : 1, SetupScreen::hundred); bool(PICTURE, "Ждать экран (V-Sync)", "Wait for the screen (V-Sync)", "Картинка не рвётся, кадров не больше, чем у экрана", "No tearing, no more frames than the screen has", o.enableVsync(), !phone);
        title(PICTURE, "Красота", "Beauty"); if (Menu.has("iris")) add(PICTURE, "Шейдеры", "Shaders", "Свет, тени и вода. На телефоне снижают кадры вдвое и больше", "Light, shadows and water. On a telephone they halve the frames or worse", new Go(L("Выбрать", "Choose"), () -> mc.setScreen(Menu.shaders(this))));
        skins(PICTURE);
        Row kino = add(PICTURE, "Кинокартинка", "The picture of a film", "Свечение огней, цвет, контраст и блики солнца", "Lights that glow, colour, contrast and the sun in the glass", new Pick(() -> s.film, v -> { s.film = v; com.monolith.f35b.client.light.Proof.again(); Os.changed(); }, L("нет", "none"), L("мягко", "soft"), L("кино", "film"))); kino.reset = () -> { s.film = phone ? 1 : 2; Os.changed(); };
        own(PICTURE, "Блеск стали и стекла", "The gloss of steel and glass", "В технике и стволах отражается небо, видны клёпки и швы, в дождь всё мокрое", "Machines and guns mirror the sky, rivets and seams stand out, rain makes all of it wet", () -> s.gloss, v -> { s.gloss = v; com.monolith.f35b.client.light.Proof.again(); }, true);
        Row lit = add(PICTURE, "Свет фар и вспышек", "Light of lamps and flashes", "Фары, выстрелы и взрывы освещают землю", "Lamps, shots and blasts light up the land", new Pick(() -> s.shine, v -> { s.shine = v; Os.changed(); }, L("нет", "none"), L("рядом", "close by"), L("везде", "everywhere"))); lit.reset = () -> { s.shine = phone ? 1 : 2; Os.changed(); };
        Row p = add(PICTURE, "Частицы", "Particles", "Искры, дым, брызги", "Sparks, smoke, splashes", new Pick(() -> o.particles().get().ordinal(), v -> o.particles().set(ParticleStatus.values()[v]), L("все", "all"), L("меньше", "fewer"), L("почти нет", "hardly any"))); p.reset = () -> o.particles().set(phone ? ParticleStatus.DECREASED : ParticleStatus.ALL); Row c = add(PICTURE, "Облака", "Clouds", "", "", new Pick(() -> o.cloudStatus().get().ordinal(), v -> o.cloudStatus().set(CloudStatus.values()[v]), L("нет", "none"), L("плоские", "flat"), L("объёмные", "solid"))); c.reset = () -> o.cloudStatus().set(phone ? CloudStatus.OFF : CloudStatus.FANCY);
        bool(PICTURE, "Мягкие тени в углах", "Soft shadows in the corners", "Почти ничего не стоят", "They cost next to nothing", o.ambientOcclusion(), true); bool(PICTURE, "Тени под людьми", "Shadows under people", "", "", o.entityShadows(), !phone); bool(PICTURE, "Прозрачная листва", "See-through leaves", "Выключи, если тормозит в лесу", "Switch it off if a wood is slow", o.cutoutLeaves(), !phone); whole(PICTURE, "Плавность цвета травы", "Blend of the grass", "", "", o.biomeBlendRadius(), 0, 7, 1, 2, v -> v == 0 ? L("нет", "none") : (int) (v * 2 + 1) + "×" + (int) (v * 2 + 1)); part(PICTURE, "Яркость", "Brightness", "Ночь и подвалы", "Nights and cellars", o.gamma(), 0, 1, 0.05, 0.5, SetupScreen::hundred);

        title(DISPLAY, "Размер и вид", "Size and view"); scale(DISPLAY, o); fov(DISPLAY, o); part(DISPLAY, "Приближение при беге", "Widening when running", "Ноль: угол не меняется", "Nought: the angle never changes", o.fovEffectScale(), 0, 1, 0.1, 1, SetupScreen::hundred); bool(DISPLAY, "Покачивание при ходьбе", "Swaying when walking", "", "", o.bobView(), true); part(DISPLAY, "Рывок камеры от удара", "Jolt of the view when hit", "", "", o.damageTiltStrength(), 0, 1, 0.1, 1, SetupScreen::hundred); bool(DISPLAY, "Без вспышек молний", "No flashes of lightning", "", "", o.hideLightningFlash(), false);
        title(DISPLAY, "Подсказки мода", "What the mod shows"); corner(DISPLAY); own(DISPLAY, "Мини-карта", "Small map", "В углу экрана, когда с собой КПК", "In the corner while the PDA is with you", () -> s.mini, v -> s.mini = v, true); own(DISPLAY, "Стрелка маршрута", "Arrow of the route", "Куда идти и сколько метров", "Which way and how many metres", () -> s.hudRoute, v -> s.hudRoute = v, true); own(DISPLAY, "Сообщения КПК поверх игры", "Messages over the game", "Чат, вызовы, тревоги", "Chat, calls, alarms", () -> s.hudNotes, v -> s.hudNotes = v, true); own(DISPLAY, "Деньги и область в углу", "Money and region in the corner", "", "", () -> s.hudLand, v -> s.hudLand = v, true);
        title(DISPLAY, "Чат", "Chat"); part(DISPLAY, "Размер чата", "Size of the chat", "", "", o.chatScale(), 0.3, 1, 0.05, 1, SetupScreen::hundred); part(DISPLAY, "Ширина чата", "Width of the chat", "", "", o.chatWidth(), 0, 1, 0.05, 1, v -> Math.round(40 + 280 * v) + ""); bool(DISPLAY, "Субтитры звуков", "Subtitles of sounds", "Пишет, что и с какой стороны звучит", "Tells what sounds and from where", o.showSubtitles(), false);

        title(HANDS, "Обзор", "Looking"); feel(HANDS, o); bool(HANDS, "Перевернуть обзор по вертикали", "Turn up and down round", "", "", o.invertMouseY(), false); bool(HANDS, "Касания вместо мыши", "Touch in place of a mouse", "Для окон на сенсорном экране", "For windows on a touch screen", o.touchscreen(), false); title(HANDS, "Ходьба", "Walking"); bool(HANDS, "Прыгать на блок самому", "Jump up a block by itself", "На телефоне удобно", "Handy on a telephone", o.autoJump(), phone); bool(HANDS, "Бег одним нажатием", "Run with one press", "Нажал: бежишь, нажал ещё раз: идёшь", "One press to run, another to walk", o.toggleSprint(), phone); bool(HANDS, "Присесть одним нажатием", "Crouch with one press", "", "", o.toggleCrouch(), phone); Row hd = add(HANDS, "Главная рука", "Main hand", "", "", new Pick(() -> o.mainHand().get().ordinal(), v -> o.mainHand().set(net.minecraft.world.entity.HumanoidArm.values()[v]), L("левая", "left"), L("правая", "right"))); hd.reset = () -> o.mainHand().set(net.minecraft.world.entity.HumanoidArm.RIGHT);
        title(HANDS, "Клавиши мода: нажми на строку и на клавишу", "Keys of the mod: press the row, then the key"); for (KeyMapping k : o.keyMappings) if (k.getName().startsWith("key.monolith")) { Key r = new Key(k); r.tab = HANDS; String was = k.isDefault() ? "" : L("было: ", "was: ") + k.getDefaultKey().getDisplayName().getString(); r.note = r.more.isEmpty() || was.isEmpty() ? r.more + was : r.more + ", " + was; rows.add(r); } add(HANDS, "Все клавиши игры", "All keys of the game", "Ходьба, руки, инвентарь и другие моды", "Walking, hands, the bag and other mods", new Go(L("Открыть", "Open"), () -> mc.setScreen(new KeyBindsScreen(this, o))));

        title(SOUND, "Громкость", "Volume"); loud(SOUND, o); volume(SOUND, "Музыка игры", "Music of the game", SoundSource.MUSIC, o); volume(SOUND, "Техника и её пушки", "Machines and their guns", SoundSource.NEUTRAL, o); volume(SOUND, "Взрывы и блоки", "Blasts and blocks", SoundSource.BLOCKS, o); volume(SOUND, "Игроки", "Players", SoundSource.PLAYERS, o); volume(SOUND, "Враги", "Foes", SoundSource.HOSTILE, o); volume(SOUND, "Погода", "Weather", SoundSource.WEATHER, o); volume(SOUND, "Окружение", "Surroundings", SoundSource.AMBIENT, o);
        title(SOUND, "Радио и КПК", "Radio and the PDA"); Row v = add(SOUND, "Радио, ТВ и музыка в КПК", "Radio, TV and music in the PDA", "", "", new Slide(0, 1, 0.05, () -> Cast.volume, q -> { Cast.volume = (float) q; Os.changed(); }, SetupScreen::hundred)); v.reset = () -> { Cast.volume = 0.6f; Os.changed(); }; own(SOUND, "Звуки КПК", "Sounds of the PDA", "Щелчки, сообщения, звонки", "Clicks, messages, calls", () -> s.sounds, q -> s.sounds = q, true); own(SOUND, "Звон в ушах от взрыва", "Ears ring after a blast", "Рванёт рядом: на пару секунд слышно хуже", "One close by and for a moment you hear less", () -> s.earRing, q -> s.earRing = q, true); bool(SOUND, "Звук вокруг (наушники)", "Sound all round (headphones)", "Слышно, что сзади и сверху", "You hear what is behind and above", o.directionalAudio(), false);

        title(RADIO, "Микрофон", "Microphone"); own(RADIO, "Микрофон включён", "The microphone is on", "Рядом с тобой слышно, что ты говоришь", "Those near you hear you", () -> s.mic, q -> s.mic = q, false); own(RADIO, "Говорить без кнопки", "Speak without a key", "Включается сам от голоса", "Your voice switches it on", () -> s.vad, q -> s.vad = q, true); own(RADIO, "Громкость микрофона сама", "The microphone finds its own volume", "", "", () -> s.micAuto, q -> s.micAuto = q, true); own(RADIO, "Играю через динамик", "I play through a loudspeaker", "Глушит эхо от голосов других", "Keeps the others' voices out of your microphone", () -> s.aloud, q -> s.aloud = q, phone); own(RADIO, "Не слышать никого", "Hear nobody", "", "", () -> s.deaf, q -> s.deaf = q, false);
        title(RADIO, "Рация", "Walkie-talkie"); Row rv = add(RADIO, "Громкость рации", "Volume of the walkie-talkie", "", "", new Slide(0, 1, 0.05, () -> s.radioVolume, q -> { s.radioVolume = (float) q; Os.changed(); }, SetupScreen::hundred)); rv.reset = () -> { s.radioVolume = 0.5f; Os.changed(); }; own(RADIO, "Кнопка с фиксацией", "The key locks", "Нажал: говоришь, нажал ещё раз: замолчал", "One press to speak, another to stop", () -> s.radioLock, q -> s.radioLock = q, phone); own(RADIO, "Шипение в эфире", "Hiss of the air", "", "", () -> s.radioHiss, q -> s.radioHiss = q, true); own(RADIO, "Писк в конце", "Tone at the end", "", "", () -> s.radioBeep, q -> s.radioBeep = q, true); add(RADIO, "Проверить микрофон", "Try the microphone", "Окно «Голос» в КПК: слышно себя", "The Voice window of the PDA: you hear yourself", new Go(L("Открыть", "Open"), () -> app("voice")));

        title(MACHINES, "Приборы", "Instruments"); corner(MACHINES); far(MACHINES); own(MACHINES, "Танк: вид изнутри", "Tank: the view from inside", "Люк закрыт: боевое отделение и приборы. В танке то же делает клавиша ловушек", "The hatch is shut: the crew's room and its instruments. In a tank the key of the flares does the same", () -> s.under, on -> s.under = on, false); String[] paint = com.monolith.f35b.show.Smoke.ALL.stream().map(q -> L(q.ru(), q.en())).toArray(String[]::new); Row sm = add(MACHINES, "Цвет дыма самолёта", "Colour of the aircraft's smoke", "Включается клавишей в полёте", "Its key turns it on in flight", new Pick(() -> s.smoke, q -> { s.smoke = q; Os.changed(); }, paint)); sm.reset = () -> { s.smoke = 0; Os.changed(); };
        if (Menu.has("monolith_physics")) add(MACHINES, "Физика тела и вещей", "Physics of bodies and things", "Падения, перенос, вещи на земле", "Falls, carrying, things on the ground", new Go(L("Открыть", "Open"), () -> { try { mc.setScreen((Screen) Class.forName("com.monolith.physics.client.SettingsScreen").getDeclaredConstructor().newInstance()); } catch (ReflectiveOperationException | LinkageError | ClassCastException e) { System.err.println("[monolith_f35b] physics settings: " + e); } }));

        title(MORE, "Игра", "The game"); add(MORE, "Язык", "Language", mc.getLanguageManager().getSelected(), mc.getLanguageManager().getSelected(), new Go(L("Выбрать", "Choose"), () -> mc.setScreen(new LanguageSelectScreen(this, o, mc.getLanguageManager())))); add(MORE, "Скин", "Skin", "Свой скин с картинки или по ссылке", "Your own skin from a picture or a link", new Go(L("Открыть", "Open"), () -> app("skin"))); add(MORE, "Обучение", "The guide", "Как всё работает, по шагам", "How everything works, step by step", new Go(L("Открыть", "Open"), () -> mc.setScreen(new GuideScreen(this)))); own(MORE, "Живое главное меню", "A living first screen", "Машина на стенде. Выключи на слабом телефоне", "A machine on its stand. Off for a weak telephone", () -> Menu.live, q -> { Menu.live = q; Menu.keep("live_menu", q); }, true); if (Menu.has("modmenu")) add(MORE, "Другие моды", "Other mods", "", "", new Go(L("Список", "The list"), () -> mc.setScreen(Menu.mods(this)))); add(MORE, "Настройки самой игры", "Settings of the game itself", "Обычное окно Minecraft: ресурсы, доступность, сеть", "The ordinary window: resources, accessibility, network", new Go(L("Открыть", "Open"), () -> mc.setScreen(new OptionsScreen(this, o)))); add(MORE, "Вернуть всё как было", "Put everything back", "Все вкладки сразу, кроме клавиш", "Every page at once, but not the keys", new Go(L("Сбросить", "Reset"), () -> { if (System.currentTimeMillis() - sure > 4000) { sure = System.currentTimeMillis(); return; } sure = 0; for (Row r : rows) if (!(r instanceof Key)) r.reset.run(); touched(); }));
    }
    private void sight(int t, Options o) { whole(t, "Дальность прорисовки", "How far you see", "Главное для скорости: убавь первым", "What costs most: lower it first", o.renderDistance(), 2, 32, 1, Layout.phone() ? 8 : 14, v -> (int) v + L(" чанков, ", " chunks, ") + (int) v * 16 + L(" м", " m")); }
    private void scale(int t, Options o) { int most = Math.max(1, minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode())); Row r = add(t, "Размер кнопок и надписей", "Size of buttons and writing", "Больше: легче попасть пальцем", "Larger is easier for a thumb", new Slide(0, most, 1, () -> Math.min(most, o.guiScale().get()), v -> { o.guiScale().set((int) v); minecraft.resizeDisplay(); }, v -> v < 0.5 ? L("сам", "auto") : (int) v + "")); r.reset = () -> { o.guiScale().set(0); minecraft.resizeDisplay(); }; }
    private void feel(int t, Options o) { part(t, "Чувствительность обзора", "Speed of looking", "Прицел ходит слишком быстро: убавь", "Lower it if the sight runs away", o.sensitivity(), 0, 1, 0.02, 0.5, v -> Math.round(v * 200) + "%"); }
    private void loud(int t, Options o) { volume(t, "Общая громкость", "Volume of everything", SoundSource.MASTER, o); }
    private void volume(int t, String ru, String en, SoundSource s, Options o) { part(t, ru, en, "", "", o.getSoundSourceOptionInstance(s), 0, 1, 0.05, 1, SetupScreen::hundred); }
    private void fov(int t, Options o) { whole(t, "Поле зрения", "Field of view", "Больше: видно по бокам, цели мельче", "More to the sides, smaller targets", o.fov(), 30, 110, 1, 70, v -> (int) v + "°"); }
    private void far(int t) { Row r = add(t, "Подробные модели техники", "Whole models of machines", "Как далеко техника видна во всех деталях", "How far off machines keep all their detail", new Pick(Menu::detail, Menu::detailed, L("рядом", "near"), L("обычно", "as meant"), L("далеко", "far"))); r.reset = () -> Menu.detailed(Layout.phone() ? 0 : 1); }
    private static void pics(int v) { if (Os.set.pics == v) return; Os.set.pics = v; com.monolith.f35b.client.mesh.Aside.resized(); Os.changed(); }
    private void skins(int t) { Row r = add(t, "Картинки техники", "Pictures of the machines", "Лёгкие занимают вчетверо меньше памяти", "The light ones take a quarter of the memory", new Pick(() -> Os.set.pics, SetupScreen::pics, L("чёткие", "sharp"), L("лёгкие", "light"))); r.reset = () -> pics(0); }
    private void corner(int t) { Row r = add(t, "Где стоят приборы техники", "Where the instruments stand", "Слева на телефоне их закрывают кнопки", "On a telephone the left side is under the buttons", new Pick(() -> Layout.side, Menu::sided, L("слева", "left"), L("справа", "right"), L("справа внизу", "right, low"), L("сверху", "top"))); r.reset = () -> Menu.sided(Layout.phone() ? Layout.RIGHT : Layout.LEFT); }
    private void app(String id) { Minecraft mc = minecraft; if (mc.player == null) { Pad.sound(true, 0.6f, 0.4f); said = L("Это окно открывается в игре", "This window opens in the game"); saidAt = System.currentTimeMillis(); return; } com.monolith.f35b.client.os.OsScreen.alone(id, this); }
    private String said = ""; private long saidAt;

    // ------------------------------------------------------------------ everything at once
    /** How far one sees, frames, how far the world lives, people, particles, clouds, leaves, shadows, whole models, blend, pictures of the machines. */
    private static final int[][] KIT = {{5, 60, 5, 50, 2, 0, 0, 0, 0, 0, 1}, {8, 60, 6, 75, 1, 0, 0, 0, 0, 1, 0}, {12, 120, 8, 100, 0, 1, 1, 1, 1, 2, 0}, {16, 260, 10, 125, 0, 2, 1, 1, 1, 2, 0}, {28, 260, 12, 300, 0, 2, 1, 1, 2, 5, 0}};
    private int[] now() { Options o = minecraft.options; return new int[]{o.renderDistance().get(), o.framerateLimit().get(), o.simulationDistance().get(), (int) Math.round(o.entityDistanceScaling().get() * 100), o.particles().get().ordinal(), o.cloudStatus().get().ordinal(), o.cutoutLeaves().get() ? 1 : 0, o.entityShadows().get() ? 1 : 0, Menu.detail(), o.biomeBlendRadius().get(), Os.set.pics}; }
    private int kit() { int[] n = now(); for (int i = 0; i < KIT.length; i++) if (java.util.Arrays.equals(KIT[i], n)) return i; return -1; }
    private void apply(int i) {
        Options o = minecraft.options; int[] k = KIT[i]; o.renderDistance().set(k[0]); o.framerateLimit().set(k[1]); o.simulationDistance().set(k[2]); o.entityDistanceScaling().set(k[3] / 100.0); o.particles().set(ParticleStatus.values()[k[4]]); o.cloudStatus().set(CloudStatus.values()[k[5]]); o.cutoutLeaves().set(k[6] == 1); o.entityShadows().set(k[7] == 1); Menu.detailed(k[8]); o.biomeBlendRadius().set(k[9]); pics(k[10]); Os.set.film = i == 0 ? 0 : i < 3 ? 1 : 2; Os.set.gloss = i > 0; com.monolith.f35b.client.light.Proof.again(); Os.changed(); o.ambientOcclusion().set(true); if (i < 3) { o.autoJump().set(true); Menu.live = i > 0; Menu.keep("live_menu", Menu.live); } touched(); said = L("Готово. Дальше подправь под себя", "Done. Now trim it to your taste"); saidAt = System.currentTimeMillis();
    }
    private void touched() { minecraft.options.save(); }

    // ------------------------------------------------------------------ the picture
    @Override protected void init() { fill(); }
    @Override public void onClose() { waits = null; minecraft.options.save(); minecraft.setScreen(back); }
    @Override public boolean isPauseScreen() { return true; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float dt) { if (minecraft.level == null) Menu.quiet(g); else renderBlurredBackground(g); }
    private float unit() { return Menu.H / (float) height; }
    private List<Row> seen() { String q = find.trim().toLowerCase(Locale.ROOT); List<Row> l = new ArrayList<>(); if (q.isEmpty()) { for (Row r : rows) if (r.tab == tab) l.add(r); return l; } for (Row r : rows) if (!(r instanceof Title) && !(r instanceof Kits) && (r.name + " " + r.note + " " + name(r.tab)).toLowerCase(Locale.ROOT).contains(q) && l.stream().noneMatch(o -> o.name.equals(r.name))) l.add(r); return l; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float dt) {
        shown = Math.min(1, shown + dt * 0.12f); float a = shown * (2 - shown); Menu.begin(g); int w = (int) Menu.wide(g) + 1; g.fill(0, 0, w, Menu.H, (int) (a * 0xC4) << 24 | 0x07090B); pad.begin(mx * unit(), my * unit(), dt, a); float left = Math.max(34, w * 0.024f), right = w - left;
        Menu.spread(g, L("НАСТРОЙКИ", "SETTINGS"), 52, left, 66, 3, 0xF1EDE4 | pad.ink(1)); float sw = Math.min(440, w * 0.3f), sx = right - 236 - sw; float k = pad.hit("find", sx, 22, sw, 56, () -> { typing = true; waits = null; }); g.fill((int) sx, 22, (int) (sx + sw), 78, Menu.mix(0x14181B, 0x262019, typing ? 1 : k) | pad.ink(0.95f)); g.fill((int) sx, 75, (int) (sx + sw), 78, 0xFFB03A | pad.ink(typing ? 1 : 0.35f)); Menu.icon(g, 29, sx + 14, 36, 28, 0xFFB03A | pad.ink(1)); String cur = typing && System.currentTimeMillis() / 500 % 2 == 0 ? "|" : ""; Pad.fit(g, find.isEmpty() && !typing ? L("Поиск: дым, громкость, карта…", "Search: smoke, volume, map…") : find + cur, 22, sx + 56, 58, 0, sw - 116, false, (find.isEmpty() && !typing ? 0x8E8B83 : 0xF4F1EA) | pad.ink(1)); if (!find.isEmpty()) pad.knob(g, "clear", sx + sw - 50, 28, 44, -1, "×", true, () -> { find = ""; typing = false; off = want = 0; });
        pad.primary(g, "done", right - 216, 22, 216, 56, -1, L("Готово", "Done"), null, this::onClose);

        float tw = Math.min(300, w * 0.2f), ty = 100, th = Math.min(84, (Menu.H - ty - 30) / TABS - 6); boolean asks = !find.trim().isEmpty();
        for (int i = 0; i < TABS; i++) { int t = i; float y = ty + i * (th + 6), q = pad.hit("tab" + i, left, y, tw, th, () -> { tab = t; find = ""; typing = false; waits = null; off = want = 0; }); boolean me = tab == i && !asks; g.fill((int) left, (int) y, (int) (left + tw), (int) (y + th), (me ? 0xE08A1E : Menu.mix(0x101214, 0x262019, q)) | pad.ink(me ? 1 : 0.8f)); int c = me ? 0x14100A : Menu.mix(0xC9C5BB, 0xFFFFFF, q); Menu.icon(g, SIGN[i], left + 18, y + th / 2 - 17, 34, c | pad.ink(1)); Pad.fit(g, name(i), 25, left + 66, y + th / 2 + 9, 0, tw - 78, true, c | pad.ink(1)); }

        listX = left + tw + 22; listY = ty; listW = right - listX - 18; listH = Menu.H - ty - 60; List<Row> l = seen(); high = 0; for (Row r : l) high += r.tall(); want = Mth.clamp(want, 0, Math.max(0, high - listH)); off += (want - off) * Math.min(1, dt * 0.6f + 0.15f); if (Math.abs(want - off) < 0.5f) off = want;
        float s = g.guiHeight() / (float) Menu.H; g.enableScissor((int) (listX), (int) (listY), (int) (listX + listW + 18), (int) (listY + listH)); pad.top = listY; pad.low = listY + listH; float y = listY - off;
        if (l.isEmpty()) Menu.text(g, Pad.c(L("Ничего не нашлось. Попробуй другое слово", "Nothing found. Try another word")), 24, listX + 10, listY + 50, 0, 0x8E8B83 | pad.ink(1));
        for (Row r : l) {
            int t = r.tall(); if (y + t > listY && y < listY + listH) { if (!(r instanceof Title) && !(r instanceof Kits)) { boolean on = pad.ux >= listX && pad.ux < listX + listW && pad.uy >= y && pad.uy < y + ROW - 6 && pad.uy >= listY && pad.uy < listY + listH; g.fill((int) listX, (int) y, (int) (listX + listW), (int) y + ROW - 6, (on ? 0x20242A : 0x14181B) | pad.ink(0.92f)); float room = listW - Math.min(430, listW * 0.5f) - 50; boolean two = !r.note.isEmpty() || asks; Pad.fit(g, r.name, 26, listX + 20, y + (two ? 36 : 48), 0, room, false, 0xF4F1EA | pad.ink(1)); String note = asks ? name(r.tab) + (r.note.isEmpty() ? "" : " · " + r.note) : r.note; if (two) Pad.fit(g, note, 18, listX + 20, y + 61, 0, room, false, 0x9A978F | pad.ink(1)); } r.draw(this, g, listX, y, listW); } y += t;
        }
        g.disableScissor(); pad.top = -1e9f; pad.low = 1e9f; if (high > listH) { float bh = Math.max(50, listH * listH / high), by = listY + (listH - bh) * off / (high - listH); g.fill((int) (listX + listW + 10), (int) listY, (int) (listX + listW + 14), (int) (listY + listH), 0x2A2F33 | pad.ink(0.8f)); g.fill((int) (listX + listW + 8), (int) by, (int) (listX + listW + 16), (int) (by + bh), 0xFFB03A | pad.ink(0.9f)); }
        boolean ask = System.currentTimeMillis() - sure < 4000, tell = System.currentTimeMillis() - saidAt < 4000; float fy = Menu.H - 26; Pad.fit(g, waits != null ? L("Нажми клавишу. Esc: убрать клавишу", "Press a key. Esc: take the key away") : tell ? said : L("Всё сохраняется сразу", "Everything is kept at once"), 20, listX + 4, fy, 0, listW * 0.6f, false, (waits != null || tell ? 0xFFC87A : 0x8E8B83) | pad.ink(1));
        if (!asks && tab != MORE) { String z = ask ? L("Точно сбросить?", "Reset, sure?") : L("Сбросить вкладку", "Reset this page"); pad.pill(g, "reset", listX + listW - Pad.pillWide(z, 30), Menu.H - 54, 44, 30, z, ask, () -> { if (System.currentTimeMillis() - sure > 4000) { sure = System.currentTimeMillis(); return; } sure = 0; for (Row r : rows) if (r.tab == tab) r.reset.run(); KeyMapping.resetMapping(); fill(); touched(); }); }
        Menu.end(g);
    }

    // ------------------------------------------------------------------ hands
    private boolean inside(float x, float y) { return x >= listX && x < listX + listW + 18 && y >= listY && y < listY + listH; }
    private Slide bar(float x, float y) { if (!inside(x, y)) return null; float t = listY - off; for (Row r : seen()) { if (y >= t && y < t + r.tall()) return r instanceof Slide s && x >= s.bx - 10 && x <= s.bx + s.bw + 10 ? s : null; t += r.tall(); } return null; }
    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        float x = (float) e.x() * unit(), y = (float) e.y() * unit(); if (waits != null && e.button() != 0) { waits.setKey(InputConstants.Type.MOUSE.getOrCreate(e.button())); waits = null; KeyMapping.resetMapping(); fill(); touched(); return true; } boolean had = typing; typing = false; held = bar(x, y); if (held != null) { held.drag(this, x); return true; } dragging = inside(x, y); moved = false; grabY = y; grabOff = want; if (!dragging) { if (!pad.click(x, y) && had) typing = false; } return true;
    }
    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { float x = (float) e.x() * unit(), y = (float) e.y() * unit(); if (held != null) { held.drag(this, x); return true; } if (dragging) { if (Math.abs(y - grabY) > 12) moved = true; if (moved) { want = Mth.clamp((float) (grabOff - (y - grabY)), 0, Math.max(0, high - listH)); off = want; } } return true; }
    @Override
    public boolean mouseReleased(MouseButtonEvent e) { float x = (float) e.x() * unit(), y = (float) e.y() * unit(); if (held != null) { held = null; touched(); return true; } if (dragging && !moved) pad.click(x, y); dragging = false; return true; }
    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) { want = Mth.clamp(want - (float) sy * ROW, 0, Math.max(0, high - listH)); return true; }
    @Override public boolean charTyped(CharacterEvent e) { if (waits != null) return true; if (!typing) return false; String s = e.codepointAsString(); if (find.length() < 24 && !s.isBlank() | s.equals(" ")) { find += s; off = want = 0; } return true; }
    @Override
    public boolean keyPressed(KeyEvent e) {
        if (waits != null) { waits.setKey(e.key() == GLFW.GLFW_KEY_ESCAPE ? InputConstants.UNKNOWN : InputConstants.getKey(e)); waits = null; KeyMapping.resetMapping(); fill(); touched(); return true; }
        if (typing) { if (e.key() == GLFW.GLFW_KEY_BACKSPACE) { if (!find.isEmpty()) find = find.substring(0, find.offsetByCodePoints(find.length(), -1)); off = want = 0; return true; } if (e.key() == GLFW.GLFW_KEY_ENTER || e.key() == GLFW.GLFW_KEY_ESCAPE) { typing = false; return true; } return true; }
        switch (e.key()) { case GLFW.GLFW_KEY_DOWN -> want += ROW; case GLFW.GLFW_KEY_UP -> want -= ROW; case GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_RIGHT -> { tab = (tab + 1) % TABS; off = want = 0; } case GLFW.GLFW_KEY_LEFT -> { tab = Math.floorMod(tab - 1, TABS); off = want = 0; } default -> { return super.keyPressed(e); } } return true;
    }

    /** For the trials: what can be pressed now, pressing it by its name, and how many settings there are. */
    public String names() { StringBuilder b = new StringBuilder(); for (Pad.Hit h : pad.hits) b.append(h.id()).append('|'); return b.toString(); }
    public boolean press(String id) { return pad.press(id); }
    public float[] where(String id) { for (Pad.Hit h : pad.hits) if (h.id().equals(id)) return new float[]{h.x(), h.y(), h.x() + h.w(), h.y() + h.h()}; return null; }
    public int count() { int n = 0; for (Row r : rows) if (!(r instanceof Title)) n++; return n; }
    public void search(String s) { find = s; off = want = 0; } public void page(int t) { tab = t; find = ""; off = want = 0; } public void scroll(float d) { want += d; }
}
