package com.monolith.f35b.client.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.KeyBinds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/** What the mod itself has brought: the third page of the news. It comes with the jar and not from the server; a card tells of it once. */
public final class Updates {
    /** The page the player has been told of is remembered by this name. */
    public static final String NOW = "9.0";
    /** The thing whose picture stands beside it, then title and text in both languages. {down}, {stereo} and {lamp} are the keys that have these jobs on this keyboard. */
    private record Entry(String item, String ru, String en, String ruText, String enText) { }
    private static final Entry[] ALL = {
            new Entry("vega", "Ещё 117 машин", "Another 117 machines", "Танки, БМП, ПВО, вертолёты, самолёты, корабли, легковые, рабочие машины и питбайки. Вся техника теперь в пикселях.", "Tanks, infantry carriers, air defence, helicopters, aircraft, ships, cars, work machines and pit bikes. Everything is in pixels now."),
            new Entry("line", "Сборочная линия", "The assembly line", "Всё, у чего есть мотор, собирают роборуки в полный размер: пульт, лента за ним и руки по бокам. Цех делает детали, оружие и дроны.", "Everything with an engine is built in full size by robot arms: a console, the belt behind it and arms beside it. The workshop makes parts, weapons and drones."),
            new Entry("tyre_army", "Колёса и гусеницы", "Wheels and tracks", "Шину пробивают пуля, шипы и колючка, снаряд в борт сбивает гусеницу. Спущенное колесо тянет вбок, танк без гусеницы крутится на месте. Шины бывают дорожные, грязевые, зимние и армейские.", "A bullet, spikes or barbed wire go through a tyre, a round in the side takes off a track. A flat pulls to its side, a tank without a track turns on the spot. Tyres are for road, mud, winter and the army."),
            new Entry("wheel_wrench", "Гараж", "The garage", "Держи нажатым: ключ снимает колесо, жгуты заделывают прокол, ремкомплект чинит корпус и гусеницу, автостекло ставит окно, шланг сливает топливо в канистру. На подъёмнике вдвое быстрее.", "Hold the button: the wrench takes a wheel off, plugs mend a puncture, the repair kit mends the hull and a track, car glass puts a window in, the hose draws fuel off into a canister. On the lift it goes twice as fast."),
            new Entry("car_alarm", "Замок и сигнализация", "Lock and alarm", "КПК → «Техника»: закрой машину для себя или своей страны. Чужой полезет через разбитое окно или с ломом, а тебе придёт тревога.", "Pocket computer, Vehicles: shut a machine for yourself or your country. A stranger comes through a broken window or with a crowbar, and you get the alarm."),
            new Entry("car_glass", "Стёкла и фары", "Glass and lamps", "Пуля проходит в окно и достаёт того, кто за ним. Бронестекло держит автомат, пока его не измочалили. Фары бьются по одной.", "A bullet goes through a window and gets whoever sits behind it. Armoured glass holds a rifle until it is worn out. Lamps break one by one."),
            new Entry("extinguisher", "Пожар", "Fire", "Сильно побитая машина слабеет, горит и через двадцать секунд взрывается. Туши огнетушителем, водой или пожарной машиной.", "A badly battered car loses strength, burns and blows up twenty seconds later. Put it out with an extinguisher, water or the fire engine."),
            new Entry("command_desk", "Авторынок", "Machines for sale", "КПК → «Техника» → «Продать»: назначь цену, и машину купит тот, кто к ней подойдёт. Ключи и деньги перейдут сами.", "Pocket computer, Vehicles, Sell: name a price, and whoever walks up to the machine can buy it. Keys and money change hands by themselves."),
            new Entry("medkit", "Раны и эвакуация", "Wounds and evacuation", "Упавший лежит и ждёт помощи: останови кровь и подними. С раненым на руках нажми на любую машину и вези, «Санитар» поставит его на ноги на ходу, а тебе премия. За рулём «Санитара» приходят вызовы.", "Whoever falls lies and waits for help: stop the blood and get him up. With him on your hands use any machine and drive; the ambulance gets him up on the way, and you are paid. At its wheel you get the calls."),
            new Entry("tyre_winter", "Времена года", "Seasons", "Зимой снег, лёд и короткий день, осенью желтеют листья, весной сеют. Что растёт и какой день: КПК → «Тело» → «Год».", "Snow, ice and short days in winter, yellow leaves in autumn, sowing in spring. What grows and which day it is: pocket computer, Body, Year."),
            new Entry("radar_station", "Электроника и радар", "Electronics and radar", "Три станка делают чипы, из них собирают компьютер. Системный блок у стола даёт радар, диспетчера и сирены, а позвать медика или подмогу можно из КПК → «Вызов».", "Three machines make chips, and chips make a computer. A system unit beside a desk gives it a radar, a dispatcher and sirens, and a medic or help is called from the pocket computer, Call."),
            new Entry("parachute", "Парашют, акваланг, фонарь", "Parachute, aqualung, headlamp", "Лежат в карманах и работают сами. Прыгай из самолёта и жми прыжок: купол летит туда, куда смотришь. С аквалангом дышишь под водой, фонарь светит и там, клавиша [{lamp}].", "They work from your pockets. Leap from an aircraft and press jump: the canopy flies where you look. With the aqualung you breathe under water, and the lamp shines there too, key [{lamp}]."),
            new Entry("laptop", "Залп одной кнопкой", "A salvo with one button", "КПК → «Удар»: отметь до 20 установок, и каждая отправит весь свой пакет.", "Pocket computer, Strike: tick up to 20 launchers, and each sends off its whole pack."),
            new Entry("c4", "С-4 и «Липучка»", "C-4 and the sticky grenade", "Лепи заряд на броню, башню или стену и подрывай пультом. Липкая граната идёт в «Бульдог».", "Stick a charge on armour, a turret or a wall and set it off from afar. The sticky grenade goes into the Bulldog."),
            new Entry("radio", "Магнитола", "The car radio", "Сидя в технике, жми [{stereo}]: музыка на всю машину и на улицу вокруг. Свои песни кладут на сервер, в папку monolith/radio. Станцию выбирают и в КПК → «Радио».", "Sitting in a machine, press [{stereo}]: music for the whole car and the street around. Songs of your own go to the server, into the folder monolith/radio. The station can be picked in the pocket computer too: Radio."),
            new Entry("komar", "Питбайки", "Pit bikes", "Держи [{down}] и едь на заднем колесе, а в прыжке крути сальто и вертушки.", "Hold [{down}] to ride on the back wheel, and in the air turn flips and spins."),
            new Entry("t90m", "Арена, трофеи и повтор", "Arena, trophies and replay", "/arena: бой командами, вещи не теряются. Подбитую машину можно утащить в ангар. После гибели видно, как летел снаряд. Выход из игры под огнём технику не спасёт: она останется в бою.", "/arena: a fight of two teams, nothing of yours is lost. A knocked out machine can be towed to your hangar. After death you see how the round came. Leaving the game under fire saves no machine: it stays in the fight."),
    };

    private Updates() { }
    private static ItemStack icon(Entry e) { return new ItemStack(BuiltInRegistries.ITEM.getValue(MonolithF35B.id(e.item))); }
    private static String text(Entry e) { return L(e.ruText, e.enText).replace("{down}", KeyBinds.DOWN.getTranslatedKeyMessage().getString()).replace("{stereo}", KeyBinds.STEREO.getTranslatedKeyMessage().getString()).replace("{lamp}", KeyBinds.LAMP.getTranslatedKeyMessage().getString()); }
    private static int high(Ui u, Entry e, int w) { return Math.max(27, 20 + u.lines(text(e), w - 38) * 10); }

    /** The page. */
    static void frame(Ui u, int X, int Y, int w, int H) {
        int all = 14; for (Entry e : ALL) all += high(u, e, w);
        int o = u.roll("updates", X - 2, Y, w + 4, H, all), y = Y - o;
        u.text(L("Что нового в моде ", "What is new in the mod ") + NOW, X + 2, y + 2, DIM); y += 14;
        for (Entry e : ALL) {
            int h = high(u, e, w); if (y + h > Y && y < Y + H) { u.soft(X, y, w - 4, h - 4, CARD); u.box(X, y + 1, 2, h - 6, Os.accent()); u.item(icon(e), X + 8, y + 4); u.text(L(e.ru, e.en), X + 30, y + 5, INK, w - 38); u.wrap(text(e), X + 30, y + 16, w - 38, 0xFFB4C2BC); }
            y += h;
        }
        u.rolled();
        if (!NOW.equals(Os.set.seen)) { Os.set.seen = NOW; Os.changed(); }
    }
    /** A while after he has come in: one card, once for this page. */
    static void tick(int tick) {
        if (tick != 300 || NOW.equals(Os.set.seen)) return;
        Os.set.seen = NOW; Os.changed();
        Os.card(L("МОНОЛИТ ", "MONOLITH ") + NOW, L("Ещё 117 машин, гараж, раны, времена года, радар и сборочная линия. Всё новое: КПК → «Новости» → «Обновления»", "Another 117 machines, the garage, wounds, seasons, a radar and the assembly line. All of it: pocket computer, News, Updates"), Os.accent());
    }
}
