package com.monolith.world;

import com.mojang.math.Transformation;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What is written in the world: the signs over the stands of the first square, its four boards (what to begin with, what goes on just now, where to go,
 * how the Monolith is passed) and the plates of the locks before the vault. The words are the game's own floating text, set against a wall; those that
 * change are written anew while somebody is there to read them, and one that has been lost is put up again.
 */
public final class Boards {
    private Boards() { }
    private static final int GOLD = 0xF0B04A, WHITE = 0xF4F4F0, GREY = 0xB0B8BC, RED = 0xE8605A, GREEN = 0x4CD08C, BLUE = 0x6FD0FF;
    private static final Map<UUID, String> SHOWN = new HashMap<>();
    /** The height of a board's face, and how many letters of the game's own face go into its width at scale one. */
    private static final double FACE = 6, WIDE = 9;

    private static String tag(Site s, Mark m) { return "mw_t_" + s.id + "_" + m.get("id", "text"); }
    /** Everything that is written at the places near somebody, now and then. */
    static void tick(ServerLevel l) {
        for (Site s : Planet.get().layout.sites) {
            if (!s.id.equals("hub") && !s.type.equals("citadel")) continue; boolean near = false; for (ServerPlayer p : l.players()) if (Geo.dist(s.x, s.z, p.getX(), p.getZ()) < Math.hypot(s.hu, s.hv) + 40) near = true; if (!near) continue;
            String done = State.now.done.getOrDefault(s.id, ""); List<Mark> ms = s.marks();
            for (int i = 0; i < ms.size(); i++) { Mark m = ms.get(i); if (m.kind.equals("text") && i < done.length() && done.charAt(i) == '1' && l.isLoaded(new net.minecraft.core.BlockPos(m.x, m.y, m.z)) && l.getNearestPlayer(m.x + .5, m.y, m.z + .5, 48, false) != null) write(l, s, m); }
        }
        if (SHOWN.size() > 400) SHOWN.clear();
    }
    /** Puts the words up, or writes them anew where they have changed. */
    static void write(ServerLevel l, Site s, Mark m) {
        String tag = tag(s, m); Display.TextDisplay t = null;
        for (var e : l.getEntitiesOfClass(Display.TextDisplay.class, new AABB(m.x - 1, m.y - 2, m.z - 1, m.x + 2, m.y + 8, m.z + 2), q -> q.getTags().contains(tag))) { if (t == null) t = e; else e.discard(); }
        boolean fresh = t == null; Component c = words(s, m); String now = c.getString(); if (!fresh && now.equals(SHOWN.get(t.getUUID()))) return;
        if (fresh) { t = EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (t == null) return; t.addTag("mw"); t.addTag("mw_text"); t.addTag(tag); }
        float yaw = Float.parseFloat(m.get("yaw", "0")); double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a); String[] row = now.split("\n", -1); int longest = 1; for (String q : row) longest = Math.max(longest, wide(q));
        boolean board = !m.get("board", "").isEmpty(); float k = m.num("scale", 1); double y = m.y;
        if (board) { k = (float) Math.min(1.9, Math.min((WIDE - .7) / (longest * .025), (FACE - .6) / (row.length * .25))); y = m.y - 1 + (FACE - row.length * .25 * k) / 2 + .1; } else if (m.get("id", "").startsWith("lock")) k = .55f;
        t.setPos(m.x + .5 - fx * .44, y, m.z + .5 - fz * .44); t.setYRot(yaw); t.setXRot(0);
        t.setBillboardConstraints(Display.BillboardConstraints.FIXED); t.setLineWidth(2000); t.setBackgroundColor(0); t.setFlags((byte) 1); t.setBrightnessOverride(Brightness.FULL_BRIGHT); t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(k, k, k), new Quaternionf())); t.setText(c);
        if (fresh) l.addFreshEntity(t); SHOWN.put(t.getUUID(), now);
    }
    /** The width of a line in the points of the game's own letters, near enough. */
    private static int wide(String s) { int n = 0; for (int i = 0; i < s.length(); i++) { char c = s.charAt(i); n += c == ' ' ? 4 : "il.,:;|!'".indexOf(c) >= 0 ? 3 : "ЖШЩЮЫФжшщюыфмМ—".indexOf(c) >= 0 ? 7 : 6; } return n; }

    private static MutableComponent line(String s, int col) { return Component.literal(s).withColor(col); }
    private static Component words(Site s, Mark m) {
        if (m.num("lock", 0) > 0) return Locks.plate(m.num("lock", 1));
        return switch (m.get("board", "")) {
            case "start" -> line("С ЧЕГО НАЧАТЬ\n", GOLD).append(line("1. Набор новичка: Интендант, справа впереди\n2. Своя страна: КПК, «Страна»\n3. КПК открывает клавиша F7\n4. Деньги: КПК, «Контракты»\n5. Дом: /sethome, вернуться: /home\n", WHITE)).append(line("Здесь никого не ранят.\nЗа зелёными огнями война.", GREEN));
            case "now" -> now();
            case "rules" -> where();
            case "keys" -> line("КАК ПРОЙТИ МОНОЛИТ\n", GOLD).append(line("1. Бункер открывается по часам, каждый раз другой.\n    В его хранилище лежит ключ недели.\n2. Ключей четыре, по одному на неделю сезона.\n3. Замки: Цитадель, подвал чёрной башни.\n    Возьми ключ в руку и нажми на замок.\n4. Вставленный ключ остаётся в замке до конца сезона.\n    Приносить ключи могут разные люди.\n", WHITE)).append(line("Награда за хранилище: " + num(Conf.now.vault_reward) + " кр на всех, кто принёс ключи", GREEN));
            default -> Component.literal(m.get("text", "")).withColor(s.type.equals("citadel") ? GOLD : WHITE);
        };
    }
    private static String num(long v) { return String.format(java.util.Locale.ROOT, "%,d", v).replace(',', ' '); }
    private static String about(long ms) { long m = Math.max(1, (ms + 59_999) / 60_000); return m >= 120 ? m / 60 + " ч " + (m % 60 / 10 * 10 > 0 ? m % 60 / 10 * 10 + " мин" : "") : m > 20 ? (m + 4) / 5 * 5 + " мин" : m + " мин"; }
    /** What goes on in the world at this moment. */
    private static Component now() {
        long now = System.currentTimeMillis(); Site b = Events.bunker(); MutableComponent c = line("СЕЙЧАС В МИРЕ\n", GOLD); int w = Events.week();
        c.append(line("Сезон: день " + Events.day() + ", в игре ключей " + w + " из 4\n", WHITE));
        if (b != null && Conf.now.bunker_minutes > 0) { boolean open = State.now.bunkerUntil > now; c.append(line(b.name + "\n", open ? RED : WHITE)).append(line("  " + b.x + " " + b.z + (open ? ": ОТКРЫТ, ещё " + about(State.now.bunkerUntil - now) : State.now.bunkerNext > now ? ": откроется через " + about(State.now.bunkerNext - now) : ": скоро откроется") + "\n", open ? RED : GREY)); }
        if (State.now.dropAt != null && State.now.dropUntil > now) c.append(line("Груз лежит: " + State.now.dropAt[0] + " " + State.now.dropAt[2] + ", ещё " + about(State.now.dropUntil - now) + "\n", BLUE)); else if (Conf.now.drop_minutes > 0 && State.now.dropNext > now) c.append(line("Груз упадёт через " + about(State.now.dropNext - now) + "\n", GREY));
        c.append(line("Замки хранилища: " + (Locks.done() && Locks.need() > 0 ? "открыты" : Locks.filled() + " из " + Locks.need()) + "\n", WHITE));
        return c.append(line(State.now.won > 0 ? "В этом сезоне хранилище уже вскрыто" : "Хранилище Цитадели ещё никто не вскрыл", State.now.won > 0 ? GREY : GREEN));
    }
    private static String site(Site s) { return s.name.replace("Бункер ", "").replace("Катакомбы ", "") + " " + s.x + " " + s.z; }
    /** Where to go: the great places with their coordinates. */
    private static Component where() {
        MutableComponent c = line("КУДА ИДТИ\n", GOLD).append(line("Цитадель Монолит: 0 0, самая трудная и богатая\n", RED)); StringBuilder a = new StringBuilder(), b = new StringBuilder(); int n = 0, k = 0;
        for (Site s : Planet.get().layout.sites) { if (s.type.equals("bunker")) a.append(n++ == 0 ? "" : n % 2 == 1 ? "\n  " : ", ").append(site(s)); if (s.type.equals("catacombs")) b.append(k++ == 0 ? "" : k % 2 == 1 ? "\n  " : ", ").append(site(s)); }
        c.append(line("Бункеры:\n  " + a + "\n", WHITE)).append(line("Катакомбы:\n  " + b + "\n", WHITE));
        return c.append(line("Второй мирный город: Диспетчер отправит туда.\nГде ты сейчас: /mw", GREY));
    }
}
