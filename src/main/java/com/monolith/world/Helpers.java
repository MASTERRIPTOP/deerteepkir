package com.monolith.world;

import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * The people of the peaceful towns. Each stands at his post on the square, turns to whoever comes up, greets him,
 * and when spoken to (the use button) does his job: the commandant explains the world, the quartermaster hands out
 * the newcomer's kit, the dispatcher sends one to another peaceful town, the medic heals, the mechanic and the oilman
 * say where the nearest works, mines, oil and refineries are, and how far.
 */
public final class Helpers {
    private Helpers() { }
    private static final Map<UUID, Long> TALK = new HashMap<>();
    private static final Map<String, Long> GREET = new HashMap<>();
    private static final int GOLD = 0xF0B04A, GREEN = 0x4CD08C, RED = 0xE8605A, GREY = 0xB8BCC0;

    static void init() {
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (!(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl) || !WorldMod.on(sl) || !e.getTags().contains("mw_npc")) return InteractionResult.PASS;
            long now = System.currentTimeMillis(); Long last = TALK.put(sp.getUUID(), now);
            if (last == null || now - last > 600) { try { talk(sl, sp, e); } catch (Throwable t) { System.err.println("[monolith_world] helper: " + t); } }
            return InteractionResult.SUCCESS;
        });
    }

    static void make(MinecraftServer s, ServerLevel l, Site site, Mark m) {
        String role = m.get("role", "guide"), name = m.get("name", "Дежурный"), skin = m.get("skin", "steve");
        String at = String.format(Locale.ROOT, "%.1f %d %.1f", m.x + 0.5, m.y, m.z + 0.5);
        Brain.run(s, l, "summon minecraft:mannequin " + at + " {Rotation:[" + m.get("yaw", "0") + "f,0f],Invulnerable:1b,immovable:1b,PersistenceRequired:1b,CustomName:\"" + name + "\",CustomNameVisible:1b,description:\"ПКМ — поговорить\",Tags:[\"mw\",\"mw_npc\",\"mw_" + role + "\"],profile:{texture:\"minecraft:entity/player/wide/" + skin + "\"}}");
    }

    /** They turn to the one who is nearest and greet a newcomer. */
    static void tick(ServerLevel l) {
        long now = System.currentTimeMillis();
        for (ServerPlayer p : l.players()) {
            if (p.isSpectator() || !Peace.at(p.getBlockX(), p.getBlockZ())) continue;
            for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(7, 3, 7), q -> q.getTags().contains("mw_npc"))) {
                e.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
                String key = p.getStringUUID() + e.getStringUUID(); Long was = GREET.get(key);
                if ((was == null || now - was > 600_000L) && e.distanceToSqr(p) < 36) { GREET.put(key, now); say(p, e, hello(role(e))); }
            }
        }
        if (GREET.size() > 4000) GREET.clear();
    }

    private static String role(Entity e) { for (String t : e.getTags()) if (t.startsWith("mw_") && !t.equals("mw_npc")) return t.substring(3); return "guide"; }
    private static String name(Entity e) { Component c = e.getCustomName(); return c == null ? "Дежурный" : c.getString(); }
    private static void say(ServerPlayer p, Entity e, String text) { p.sendSystemMessage(Component.literal(name(e) + ": ").withColor(GOLD).append(Component.literal(text).withColor(0xFFFFFF))); }
    private static void line(ServerPlayer p, String text, int color) { p.sendSystemMessage(Component.literal("  " + text).withColor(color)); }
    private static String hello(String role) {
        return switch (role) {
            case "kit" -> "Новенький? Подойди, нажми на меня — выдам набор.";
            case "travel" -> "Рейсы в мирные города. Нажми на меня — покажу, куда летим.";
            case "medic" -> "Ранен? Нажми на меня — подлатаю.";
            case "mechanic" -> "Техника встала? Нажми — скажу, где брать запчасти и трофеи.";
            case "oilman" -> "Нефть — кровь войны. Нажми — скажу, где ближайшая скважина.";
            default -> "Здравия желаю. Нажми на меня — расскажу, что тут к чему.";
        };
    }

    /** The nearest place of a kind to a point, or null. */
    private static Site nearest(int x, int z, Predicate<Site> kind) { Site best = null; double bd = 1e18; for (Site s : Planet.get().layout.sites) if (kind.test(s)) { double d = Geo.dist(x, z, s.x, s.z); if (d < bd) { bd = d; best = s; } } return best; }
    /** "«Name»: 1240 blocks to the north-east (x z)", with a word on who holds it. */
    private static String way(ServerPlayer p, Site s) {
        if (s == null) return "таких мест нет";
        int x = p.getBlockX(), z = p.getBlockZ();
        return (s.name.indexOf('«') >= 0 ? s.name : "«" + s.name + "»") + ": " + (int) Geo.dist(x, z, s.x, s.z) + " блоков " + Cmd.side(Geo.delta(x, s.x), Geo.delta(z, s.z)) + " (" + s.x + " " + s.z + ")" + (s.hostile ? " — держат рейдеры" : s.peace ? " — мирный город" : " — свободно");
    }
    private static boolean is(Site s, String type) { return s.type.equals(type); }
    /** A field or a platform at sea that has oil under it. */
    public static boolean wet(Site s) { return s instanceof com.monolith.world.core.sites.OilField f && !f.dry || s instanceof com.monolith.world.core.sites.Rig r && !r.dry; }

    private static void talk(ServerLevel l, ServerPlayer p, Entity e) {
        String role = role(e); int x = p.getBlockX(), z = p.getBlockZ(); Site here = Planet.get().layout.at(x, z); String town = here == null ? "мирном городе" : "городе «" + here.name + "»";
        e.lookAt(EntityAnchorArgument.Anchor.EYES, p.getEyePosition());
        l.playSound(null, e.blockPosition(), SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.8f, 0.9f);
        switch (role) {
            case "kit" -> {
                String r = Cmd.giveKit(p);
                if (r == null) { say(p, e, "Набор ты уже получил, второй не положен."); line(p, "Патроны и запчасти — в ящиках на базах рейдеров, еда — на фермах.", GREY); line(p, "Ближайшая ферма: " + way(p, nearest(x, z, s -> is(s, "farm"))), GREY); }
                else { say(p, e, r); line(p, "Дальше — к Коменданту: он расскажет, как устроен мир.", GREY); }
            }
            case "travel" -> {
                long left = State.now.travel.getOrDefault(p.getStringUUID(), 0L) + Conf.now.travel_minutes * 60_000L - System.currentTimeMillis();
                say(p, e, left > 0 && !Peace.staff(p) ? "Следующий рейс для тебя через " + (left / 60_000 + 1) + " мин. Пока выбирай, куда:" : "Куда летим? Нажми на город в списке:");
                for (Site s : Planet.get().layout.sites) {
                    if (!s.peace || s == here) continue;
                    MutableComponent c = Component.literal("  ✈ " + s.name).withColor(GREEN).withStyle(st -> st.withClickEvent(new ClickEvent.RunCommand("/mw go " + s.name)).withHoverEvent(new HoverEvent.ShowText(Component.literal("Лететь в " + s.name))));
                    p.sendSystemMessage(c.append(Component.literal("  " + Geo.LAND_RU[s.land < 0 ? Geo.ISLES : s.land] + ", " + (int) Geo.dist(x, z, s.x, s.z) + " блоков " + Cmd.side(Geo.delta(x, s.x), Geo.delta(z, s.z))).withColor(GREY)));
                }
                line(p, "Технику рейсом не возят: её гонят своим ходом, по дорогам и мостам.", GREY);
            }
            case "medic" -> {
                long left = State.now.heal.getOrDefault(p.getStringUUID(), 0L) + Conf.now.medic_minutes * 60_000L - System.currentTimeMillis();
                p.setHealth(p.getMaxHealth()); p.getFoodData().setFoodLevel(20); p.clearFire(); p.removeAllEffects();
                if (left > 0) say(p, e, "Подлатал. Бинты выдам снова через " + (left / 60_000 + 1) + " мин.");
                else {
                    State.now.heal.put(p.getStringUUID(), System.currentTimeMillis()); State.dirty = true;
                    if (Brain.ARSENAL) { String n = p.getGameProfile().name(); Brain.run(l.getServer(), l, "give " + n + " monolith_f35b:bandage 2"); Brain.run(l.getServer(), l, "give " + n + " monolith_f35b:medkit 1"); say(p, e, "Подлатал, держи бинты и аптечку. Береги себя."); }
                    else { Brain.run(l.getServer(), l, "give " + p.getGameProfile().name() + " minecraft:golden_apple 1"); say(p, e, "Подлатал. Береги себя."); }
                }
                line(p, "Ближайший госпиталь — в любой столице, у площади.", GREY);
            }
            case "mechanic" -> {
                say(p, e, "Слушай сюда.");
                line(p, "Технику чинят ремкомплектом; запчасти лежат в ящиках на заводах и рудниках.", 0xFFFFFF);
                line(p, "Завод: " + way(p, nearest(x, z, s -> is(s, "factory"))), GREY);
                line(p, "Рудник: " + way(p, nearest(x, z, s -> is(s, "mine"))), GREY);
                line(p, "Трофеи: технику рейдеров можно угнать. Аэродром: " + way(p, nearest(x, z, s -> is(s, "airbase"))), GREY);
                line(p, "Лагерь: " + way(p, nearest(x, z, s -> is(s, "outpost"))), GREY);
                line(p, "Снаряды кончаются. Полные ящики стоят на арсеналах и батареях, или делай сам на снарядном прессе.", 0xFFFFFF);
                line(p, "Арсенал: " + way(p, nearest(x, z, s -> is(s, "depot"))), GREY);
                line(p, "Батарея: " + way(p, nearest(x, z, s -> is(s, "battery"))), GREY);
                line(p, "Гараж с верстаком и заправка — здесь, в " + town + ", рядом с площадью.", GREY);
            }
            case "oilman" -> {
                say(p, e, "Нефть качают качалками на промыслах и платформах, везут на НПЗ, там делают топливо.");
                line(p, "Ближайшая нефть: " + way(p, nearest(x, z, s -> wet(s))), GREY);
                line(p, "Без охраны: " + way(p, nearest(x, z, s -> wet(s) && !s.hostile)), GREY);
                line(p, "Нефть в этом мире есть только там, где качают: таких мест " + Planet.get().layout.sites.stream().filter(Helpers::wet).count() + ". Заброшенные промыслы и платформы стоят сухие.", GREY);
                line(p, "Платформа с нефтью: " + way(p, nearest(x, z, s -> wet(s) && is(s, "rig"))), GREY);
                line(p, "НПЗ: " + way(p, nearest(x, z, s -> is(s, "refinery"))), GREY);
                line(p, "Заправка есть в каждой столице. Кто держит нефть — тот держит войну.", GREY);
            }
            default -> {
                if (here != null && !here.peace) say(p, e, "Ты в " + town + ". Это вольный город: здесь стреляют. Мирных городов в мире " + Planet.get().layout.sites.stream().filter(s -> s.peace).count() + ", туда летает Диспетчер.");
                else say(p, e, "Ты в " + town + ". Это мирная зона: здесь не стреляют, не взрывают и не ломают.");
                line(p, "За столбами с зелёными огнями — война. Мир замкнут: идёшь в одну сторону — выходишь с другой.", 0xFFFFFF);
                line(p, "В центре моря — ЦИТАДЕЛЬ МОНОЛИТ (0 0), самая богатая база мира: гарнизон, флот, аэродром,", 0xFFFFFF);
                line(p, "хранилище под чёрной башней. Кто его вскроет — разделит " + Conf.now.vault_reward + " кр.", 0xFFFFFF);
                if (Conf.now.vault_keys > 0 && Events.bunker() != null) { line(p, "ПРОЙТИ МОНОЛИТ: у хранилища четыре замка, они в подвале чёрной башни. Ключи лежат в бункерах, по одному", 0xE8C36A); line(p, "на неделю сезона. Бункер открывается по часам, каждый раз другой. Ключ в руку и нажми на замок: он остаётся", 0xE8C36A); line(p, "там до конца сезона, приносить ключи могут разные люди. Что сейчас: /mw season", 0xE8C36A); for (String t : Events.season().split("\n")) line(p, t, GREY); }
                line(p, "Морские ворота Цитадели открывает рычаг в южной башне ворот. Мост к ней идёт с юга, подземный ход с запада.", GREY);
                if (Fresh.period() > 0) line(p, "Ящики, руда, нефть и урожай по всему миру обновляются раз в " + Fresh.hours() + " ч, по часам. Когда следующий раз: /mw fresh.", 0xFFFFFF);
                line(p, "Станция «Монолит» и мёртвые районы: " + way(p, nearest(x, z, s -> is(s, "station") || is(s, "ruins"))), GREY);
                line(p, "Подземелья (темно, нечисть и клады): " + way(p, nearest(x, z, s -> is(s, "catacombs"))), GREY);
                line(p, "Базы рейдеров (техника и ящики): " + way(p, nearest(x, z, s -> s.hostile && s.rank >= 1 && !is(s, "citadel"))), GREY);
                line(p, "Команды: /mw — где я, /mw places — города, /mw go <город> — рейс, /mw kit — набор.", GREY);
                line(p, "Интендант даст набор, Диспетчер отправит в другой город, Медик вылечит.", GREY);
            }
        }
    }
}
