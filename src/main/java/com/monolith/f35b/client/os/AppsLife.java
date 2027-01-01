package com.monolith.f35b.client.os;

import com.monolith.f35b.client.life.LifeClient;
import com.monolith.f35b.life.Almanac;
import com.monolith.f35b.life.Body;
import com.monolith.f35b.life.Farm;
import com.monolith.f35b.life.Life;
import com.monolith.f35b.life.Year;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.AMBER;
import static com.monolith.f35b.client.os.Ui.CARD;
import static com.monolith.f35b.client.os.Ui.DIM;
import static com.monolith.f35b.client.os.Ui.GREEN;
import static com.monolith.f35b.client.os.Ui.INK;
import static com.monolith.f35b.client.os.Ui.RED;

/** One's own body on the screen of the handheld: what is wounded and what to do about it, what training has given, and the time of the year. */
public final class AppsLife {
    public static final class Health extends App {
        private int tab, tick;
        public Health() { wide = 310; high = 204; Os.send("life.poll"); }
        @Override public void tick() { if (++tick % 40 == 0) Os.send("life.poll"); }
        private static void bar(Ui u, String name, String value, float k, int col, int x, int y, int w) {
            u.text(name, x, y, DIM); u.end(value, x + w, y, INK); u.box(x, y + 10, w, 4, 0xFF11181A); u.box(x, y + 10, Math.round(w * Math.max(0, Math.min(1, k))), 4, col);
        }
        @Override
        public void frame(Ui u) {
            tab = u.tabs(new String[]{L("Здоровье", "Health"), L("Форма", "Fitness"), L("Год", "The year")}, tab, u.x + 4, u.y + 3, u.w - 8, 15);
            int X = u.x + 6, Y = u.y + 23, W = u.w - 12; Body b = LifeClient.me; boolean live = Life.mine != null;
            if (tab == 0) {
                u.soft(X, Y, 84, 122, CARD); LifeClient.figure(u.g, b, X + 8, Y + 6, 3, System.currentTimeMillis());
                int x = X + 92, w = W - 92, y = Y;
                if (!live) { u.wrap(L("В творческом режиме тело не знает ни ран, ни усталости.", "In creative mode the body knows neither wounds nor tiredness."), x, y, w, DIM); return; }
                bar(u, L("Кровь", "Blood"), Math.round(b.blood) + "%", b.blood / 100, b.weak() == 2 ? RED : b.weak() == 1 ? AMBER : 0xFFC83030, x, y, w); y += 19;
                bar(u, L("Боль", "Pain"), b.numb > 0 ? L("под обезболом", "numbed") : b.pain() > 70 ? L("сильная", "severe") : b.pain() > 35 ? L("терпимо", "bearable") : L("нет", "none"), b.pain() / 100, AMBER, x, y, w); y += 19;
                bar(u, L("Дыхание", "Breath"), Math.round(LifeClient.wind()) + " / " + Math.round(b.windMax()), LifeClient.wind() / b.windMax(), b.winded ? RED : 0xFF9AD8E8, x, y, w); y += 22;
                int lines = 0;
                for (int z = 0; z < Body.ZONES && lines < 5; z++) {
                    if (b.bleed[z] == 0 && !b.broken[z] && !b.strap[z]) continue; lines++;
                    String s = L(LifeClient.ZONE_RU[z], LifeClient.ZONE_EN[z]) + ": ", todo;
                    if (b.bleed[z] > 0) s += new String[]{"", L("кровит слабо", "bleeds a little"), L("кровит", "bleeds"), L("сильно кровит", "bleeds heavily")}[b.bleed[z]] + (b.strap[z] ? L(", жгут", ", strapped") : " " + LifeClient.clock(b.closes(z))) + (b.broken[z] ? ", " : "");
                    if (b.broken[z]) s += b.splint[z] ? L("перелом в шине", "fracture, splinted") : L("перелом", "fracture");
                    todo = b.bleed[z] > 0 ? b.strap[z] ? L("перевяжи: жгут вернётся", "dress it: the strap comes back") : b.bleed[z] == Body.HEAVY ? Body.limb(z) ? L("сначала жгут, потом бинт", "a strap first, then a bandage") : L("два бинта или шприц", "two bandages or a syringe") : L("бинт", "a bandage") : b.broken[z] && !b.splint[z] ? L("наложи шину", "set it with a splint") : L("срастается", "knitting");
                    u.text(s, x, y, LifeClient.tone(b, z), w); u.text("→ " + todo, x + 6, y + 9, DIM, w - 6); y += 20;
                }
                if (lines == 0) u.wrap(b.whole() ? L("Цел и здоров.", "Whole and well.") : L("Ран нет. Кровь и силы вернутся быстрее, если хорошо поесть.", "No wounds. Blood and strength come back sooner after a good meal."), x, y, w, b.whole() ? GREEN : DIM);
                if (b.down) u.mid(L("ТЫ РАНЕН: осталось ", "DOWN: ") + (int) b.downLeft + L(" с", " s left"), X, Y + 130, W, RED);
                else u.wrap(L("Чужого игрока лечат так же: возьми в руку бинт, шину или шприц и держи кнопку использования на нём.", "Another player is treated the same way: take the bandage, splint or syringe in hand and hold the use key on him."), X, Y + 128, W, DIM);
                return;
            }
            if (tab == 1) {
                String[] gives = {L("удар, копание, груз", "blows, digging, loads"), L("запас дыхания", "breath"), L("шаг, прыжок, падение", "step, jump, falls"), L("холод, жара, здоровье", "cold, heat, health")};
                String[] how = {L("бой, шахта, турник, штанга, груша, тащить раненого", "fighting, mining, the bar, the barbell, the bag, dragging the wounded"), L("бег и плавание", "running and swimming"), L("прыжки, лестницы, бег, груша", "jumps, ladders, running, the bag"), L("холод и жара, которые терпишь", "cold and heat that you bear")};
                int y = Y;
                for (int s = 0; s < Body.STATS; s++) {
                    int l = b.level(s); u.soft(X, y, W, 34, CARD);
                    u.text(L(LifeClient.STAT_RU[s], LifeClient.STAT_EN[s]), X + 6, y + 4, INK); u.end(L("уровень ", "level ") + l + " / " + Body.TOP, X + W - 6, y + 4, l >= Body.TOP ? AMBER : INK);
                    u.box(X + 6, y + 15, W - 12, 4, 0xFF11181A); u.box(X + 6, y + 15, Math.round((W - 12) * b.towards(s)), 4, GREEN);
                    float weary = b.weary(s); u.text(weary > .6f ? L("мышцы устали: поспи", "the muscles are tired: sleep") : gives[s], X + 6, y + 22, weary > .6f ? AMBER : DIM, W / 2 - 8); u.end(how[s], X + W - 6, y + 22, DIM);
                    y += 37;
                }
                u.wrap(b.fed > 0 ? L("Сытный обед: ещё ", "A proper meal: for ") + b.fed / 60 + L(" мин тренировки дают в полтора раза больше.", " more minutes training gives half as much again.") : L("Каша, борщ и сухпаёк на 10 минут делают тренировку в полтора раза полезнее.", "Porridge, borscht and a ration make training half as useful again for 10 minutes."), X, y + 1, W, b.fed > 0 ? GREEN : DIM);
                return;
            }
            var mc = Minecraft.getInstance(); int y = Y;
            if (!Year.on || mc.level == null || mc.level.dimension() != Level.OVERWORLD) u.wrap(L("Здесь нет времён года.", "There are no seasons here."), X, y, W, DIM);
            else {
                double yr = Year.y, share = Almanac.dayShare(yr, Year.swing); int s = Almanac.season(yr);
                u.soft(X, y, W, 40, CARD); u.big(L(Almanac.RU[s], Almanac.EN[s]), X + 8, y + 6, 2, new int[]{0xFF8CE070, 0xFFF0D048, 0xFFE89040, 0xFFB8DCF0}[s]);
                u.end(L("день ", "day ") + Almanac.dayOf(yr, Year.seasonDays) + L(" из ", " of ") + Year.seasonDays, X + W - 8, y + 7, INK);
                u.end(L("светло ", "light ") + String.format("%.0f", Almanac.minutesOfLight(share)) + L(" мин, темно ", " min, dark ") + String.format("%.0f", 20 - Almanac.minutesOfLight(share)) + L(" мин", " min"), X + W - 8, y + 24, DIM);
                y += 45; u.text(L("Что растёт сейчас", "What grows now"), X + 2, y, DIM); y += 11; int n = Farm.CROPS.length, w = W / n;
                for (int i = 0; i < n; i++) {
                    double k = Almanac.plant(Farm.CROPS[i]).in(s); int a = X + i * w; u.soft(a, y, w - 2, 34, CARD); u.item(new ItemStack(Farm.of(Farm.YIELD[i])), a + (w - 2) / 2 - 8, y + 3);
                    u.mid(k >= 1 ? L("да", "yes") : k <= 0 ? L("нет", "no") : Math.round(k * 100) + "%", a, y + 22, w - 2, k >= 1 ? GREEN : k <= 0 ? RED : AMBER);
                }
                y += 39;
            }
            if (Life.mine != null) {
                int c = b.climate(); u.soft(X, y, W, 28, CARD);
                u.text(L("Воздух ", "Air ") + LifeClient.air + "°   " + L("ощущается как ", "feels like ") + LifeClient.feels + "°", X + 6, y + 4, INK);
                u.text(c == 0 ? L("Телу хорошо", "The body is fine") : c < 0 ? new String[]{"", L("Зябко: к огню, в дом или чаю", "Chilly: a fire, a roof or tea"), L("Холодно: движения скованы", "Cold: you are slowed"), L("Замерзаешь!", "Freezing!")}[-c] : new String[]{"", L("Жарко: в тень или в воду", "Hot: shade or water"), L("Перегрев: силы уходят", "Overheating: strength is going"), L("Тепловой удар!", "Heat stroke!")}[c], X + 6, y + 15, c == 0 ? GREEN : Math.abs(c) >= 3 ? RED : AMBER);
                y += 32;
            }
            u.wrap(L("Под крышей при свете растёт в любое время года. В тёплых краях зимы нет.", "Under a roof with light things grow all year. Warm lands have no winter."), X, y, W, DIM);
        }
    }
    private AppsLife() { }
}
