package com.monolith.f35b.war;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AirPostEntity;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.relic.Scenes;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * «Тень Монолита»: a story in ten chapters, each with a few words over the radio, something to do and a few words after it. Every man has his own way through it; what is to be
 * done is what the mod can do anyway, an operation, a drone, a tower, a case, a rocket, so whoever has gone through it knows all of them.
 */
public final class Story {
    public enum Task { REACH, OP, DRONE, DEFEND, STRIKE, LAUNCH, WARDEN }
    public record Line(String who, String ru, String en) { }
    /** @param a kind of the operation  @param b how hard  @param arg what is driven off, or the name of the man  @param gifts what one gets to do it with  @param prizes and for having done it */
    public record Chapter(String ru, String en, Task task, int a, int b, String arg, int money, int xp, String[] gifts, String[] prizes, String doRu, String doEn, Line[] before, Line[] after) { }
    /** How many letters come in a tick, and how long the words of a line stay before the next. */
    public static final double PACE = 1.7; public static int ticks(String s) { return (int) Math.ceil(s.length() / PACE) + 34 + s.length() / 3; }
    private static final String RIP = "РИП", JAY = "Сойка", OLD = "Дед", FOE = "Фантом";
    private static Line l(String who, String ru, String en) { return new Line(who, ru, en); }
    private static final String[] NO = {};
    public static final Chapter[] ALL = {
        new Chapter("Позывной", "Call sign", Task.REACH, 0, 0, "", 1000, 80, NO, NO, "Дойди до отметки и постой у обломков три секунды", "Go to the mark and stand by the wreck for three seconds",
            new Line[]{l(JAY, "Есть контакт. Новенький на частоте отряда.", "Contact. Somebody new on the squad's frequency."), l(RIP, "Вижу. Слушай сюда, боец. Я РИП, командир «Монолита».", "I see him. Listen, soldier. I am RIP, I command Monolith."), l(RIP, "Ночью мы сбили их разведчика. Он упал недалеко от тебя.", "Last night we shot down their scout. It fell not far from you."), l(JAY, "В обломках карта памяти. Найди её раньше, чем они.", "There is a memory card in the wreck. Find it before they do."), l(RIP, "Отметка у тебя перед глазами. Двигай.", "The mark is before your eyes. Move.")},
            new Line[]{l(JAY, "Карта цела. Читаю… Это склад «Фантома», и он совсем рядом.", "The card is whole. Reading… It is a store of Phantom, and very near."), l(RIP, "С почином, боец.", "A good start, soldier.")}),
        new Chapter("Склад", "The store", Task.OP, Ops.RAID, 1, "", 2000, 150, NO, NO, "Взорви склад «Фантома» и уйди живым", "Blow up Phantom's store and get away alive",
            new Line[]{l(JAY, "Ящики с ракетами под открытым небом. Охраны немного.", "Crates of missiles under the open sky. Few guards."), l(OLD, "Заряд ставь прямо на ящики. Три секунды, и бегом.", "Set the charge right on the crates. Three seconds, then run."), l(RIP, "Шум поднимется до неба. Этого я и хочу.", "It will be heard all over. That is what I want.")},
            new Line[]{l(RIP, "Красиво горит. Теперь они знают, что мы есть.", "It burns well. Now they know that we exist.")}),
        new Chapter("Чужими руками", "Somebody else's keys", Task.OP, Ops.HEIST, 1, "btr82", 2000, 150, NO, NO, "Угони БТР из лагеря и приведи на отметку", "Drive the carrier out of the camp and bring it to the mark",
            new Line[]{l(OLD, "Техники у нас кот наплакал. А у них стоит под сеткой, и бак полный.", "We have next to no machines. They have one under a net, with a full tank."), l(RIP, "Значит, возьмём. Садись, заводи и уходи на отметку.", "So we take it. Get in, start it and make for the mark."), l(JAY, "Погоня будет сразу. Не стой на месте.", "They will be after you at once. Do not stand still.")},
            new Line[]{l(OLD, "Ай, хороша! Перекрашу, и родной завод не узнает.", "What a beauty! A coat of paint and its own factory will not know it.")}),
        new Chapter("Глаз в небе", "An eye in the sky", Task.DRONE, 0, 0, "", 2500, 180, new String[]{"terminal", "quad"}, NO, "Подними дрон с терминала и доведи его до отметки", "Fly a drone from the terminal to the mark",
            new Line[]{l(JAY, "В эфире новый голос. Он называет себя «Фантом».", "A new voice on the air. He calls himself Phantom."), l(FOE, "«Монолит». Я вас слышу. Идите домой, пока можете.", "Monolith. I hear you. Go home while you can."), l(RIP, "Вот и познакомились. Мне нужен его лагерь. Дед, дай бойцу дрон.", "So we have met. I want his camp. Old man, give the soldier a drone."), l(OLD, "Дрон на землю, терминал в руку. Взлетай и веди к отметке.", "The drone on the ground, the terminal in your hand. Take off and steer for the mark.")},
            new Line[]{l(JAY, "Есть картинка! Там штаб, а в палатке полковник.", "I have the picture! A headquarters, and a colonel in the tent.")}),
        new Chapter("Полковник", "The colonel", Task.OP, Ops.HUNT, 2, "Полковник Вран", 4000, 260, NO, NO, "Убей полковника Врана или возьми его живым", "Kill Colonel Vran or take him alive",
            new Line[]{l(RIP, "Полковник Вран, правая рука «Фантома». Он знает, где ключи от Цитадели.", "Colonel Vran, Phantom's right hand. He knows where the keys of the Citadel are."), l(RIP, "Живым он стоит дороже. Не выйдет живым, бей.", "He is worth more alive. If that does not work, shoot."), l(JAY, "Охраны больше, чем на складе. Возьми с собой друзей.", "More guards than at the store. Take friends with you.")},
            new Line[]{l(JAY, "У полковника карта с четырьмя отметками. Это ключи.", "The colonel had a map with four marks. Those are the keys."), l(RIP, "Теперь у нас с «Фантомом» одна гонка на двоих.", "Now Phantom and we run the same race.")}),
        new Chapter("Высота", "The hill", Task.OP, Ops.HOLD, 2, "", 4500, 280, NO, NO, "Займи высоту и удержи её до последней волны", "Take the hill and hold it to the last wave",
            new Line[]{l(JAY, "Через эту высоту идёт вся их связь. Заберём её, и они оглохнут.", "All their signals go over this hill. If we take it, they are deaf."), l(RIP, "Забрать просто. Удержать трудно. Они полезут волнами.", "Taking it is easy. Holding it is hard. They will come in waves."), l(OLD, "Ящики с патронами у мачты. Не жалей.", "Crates of ammunition by the mast. Do not spare them.")},
            new Line[]{l(FOE, "Вы начинаете мне мешать.", "You begin to disturb me."), l(RIP, "Мы только начали.", "We have only begun.")}),
        new Chapter("Тихое небо", "A quiet sky", Task.DEFEND, 6, 0, "", 5000, 320, new String[]{"smd", "round_zur1*6", "rosa"}, NO, "Поставь «Панцирь-СМД», заряди, включи и сбей шесть дронов", "Set up the Pantsir-SMD, load it, turn it on and shoot down six drones",
            new Line[]{l(JAY, "Воздушная тревога! Шесть дронов, идут прямо на тебя.", "Air raid! Six drones, coming straight for you."), l(OLD, "Лови «Панцирь» и «Росу». Поставь, заряди и включи.", "Catch: a Pantsir and a Rosa. Set them up, load, turn on."), l(RIP, "Вышка стреляет сама. Успей поставить её до того, как они долетят.", "The tower shoots by itself. Have it standing before they arrive.")},
            new Line[]{l(JAY, "Небо чистое!", "The sky is clear!"), l(OLD, "Вышку оставь себе. Пригодится.", "Keep the tower. You will need it.")}),
        new Chapter("Командный кейс", "The command case", Task.STRIKE, 3, 0, "", 6000, 380, new String[]{"command_case", "round_x101*3", "round_zircon"}, NO, "Открой кейс, ткни в отметку на карте и уничтожь батарею", "Open the case, touch the mark on the map and destroy the battery",
            new Line[]{l(RIP, "Их батарея бьёт по нашим. До неё полкилометра чистого поля.", "Their battery is firing at our men. Half a kilometre of open field before it."), l(RIP, "Пешком туда не надо. Открой кейс.", "No need to walk. Open the case."), l(OLD, "Выбираешь ракету, тычешь в карту, снимаешь предохранитель. Дед справился, и ты сможешь.", "Choose a missile, touch the map, take off the safety. If an old man can do it, so can you."), l(JAY, "Батарея отмечена на карте. Там три машины.", "The battery is marked on the map. Three machines.")},
            new Line[]{l(FOE, "Кто ты такой?..", "Who are you?.."), l(RIP, "Он из «Монолита».", "He is of Monolith.")}),
        new Chapter("Отсчёт", "The count", Task.LAUNCH, 0, 0, "", 10000, 600, new String[]{"launch_pad", "rocket_core", "rocket_side", "rocket_top", "sat_eye"}, NO, "Собери ракету на стартовом столе, залей 16 канистр керосина и запусти спутник", "Put the rocket together on its pad, fill in 16 cans of kerosene and launch the satellite",
            new Line[]{l(JAY, "Цитадель прячется. С земли её не найти, нужны глаза на орбите.", "The Citadel hides. It cannot be found from the ground, we need eyes in orbit."), l(OLD, "Сорок лет ждал, что скажу это. Собираем ракету!", "Forty years I have waited to say this. We are building a rocket!"), l(RIP, "Найди ровное место, девятнадцать на девятнадцать. И керосин.", "Find flat ground, nineteen by nineteen. And kerosene.")},
            new Line[]{l(JAY, "Спутник на орбите! Вижу её. Вижу Цитадель!", "The satellite is up! I see it. I see the Citadel!"), l(RIP, "Все по машинам.", "Everybody, mount up.")}),
        new Chapter("Сердце Монолита", "The heart of Monolith", Task.WARDEN, 0, 0, "", 50000, 2500, NO, new String[]{"suit_monolith", "suit_h_monolith"}, "Открой сокровищницу Цитадели и одолей Хранителя", "Open the vault of the Citadel and defeat the Warden",
            new Line[]{l(RIP, "Вот и всё, боец. Четыре ключа, одна дверь.", "This is it, soldier. Four keys, one door."), l(FOE, "Хранитель никого не пустит. Он не пустил даже меня.", "The Warden lets nobody in. He did not let even me."), l(RIP, "Ты пришёл один. А мы придём отрядом.", "You came alone. We come as a squad."), l(JAY, "Собери ключи и открой сокровищницу. Он ждёт внутри.", "Gather the keys and open the vault. He is waiting inside.")},
            new Line[]{l(JAY, "Сигнал пошёл… Его слышно везде.", "The signal is out… It is heard everywhere."), l(RIP, "Ты сделал то, чего не смог никто. Добро пожаловать в «Монолит», боец.", "You have done what nobody could. Welcome to Monolith, soldier."), l(FOE, "Это была только дверь.", "That was only the door."), l(RIP, "Он жив. Значит, увидимся.", "He is alive. So we shall meet.")})};

    public static final class Man { public int chapter, stage, x, y, z, got, wait, /** Up to which chapter he has seen the opening. */ seen; public boolean on, gifted; public List<String> things = new ArrayList<>(); }
    private static final class Book { Map<String, Man> men = new HashMap<>(); }
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create(); private static final Random RND = new Random(); private static final String TAG = "ml_story";
    private static Book book = new Book(); private static MinecraftServer server; private static boolean dirty;
    private Story() { }

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; book = new Book(); try { if (Files.isRegularFile(file())) { Book b = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), Book.class); if (b != null && b.men != null) book = b; } } catch (Exception e) { System.err.println("[monolith_f35b] monolith_story.json: " + e); } });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, f, g) -> save()); ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; });
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null && s.getTickCount() % 20 == 11) for (ServerPlayer p : s.getPlayerList().getPlayers()) second(p); });
        ServerPlayConnectionEvents.JOIN.register((h, x, s) -> s.execute(() -> { Man m = book.men.get(h.player.getStringUUID()); if (m != null && m.on) way(h.player, m); }));
        ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (server == null || !e.getTags().contains(TAG)) return; for (Man m : book.men.values()) if (m.things.contains(e.getStringUUID())) return; server.execute(e::discard); });
    }
    private static Path file() { return server.getWorldPath(LevelResource.ROOT).resolve("monolith_story.json"); }
    private static void save() { if (!dirty || server == null) return; try { Path f = file(), t = f.resolveSibling("monolith_story.json.new"); Files.writeString(t, GSON.toJson(book), StandardCharsets.UTF_8); Files.move(t, f, StandardCopyOption.REPLACE_EXISTING); dirty = false; } catch (Exception e) { System.err.println("[monolith_f35b] monolith_story.json: " + e); } }
    public static Man man(ServerPlayer p) { return book.men.computeIfAbsent(p.getStringUUID(), k -> new Man()); }
    private static Chapter now(Man m) { return m.chapter < ALL.length ? ALL[m.chapter] : null; }

    // ------------------------------------------------------------------ the program asks
    /** @return whether this was for us */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("story.") || server == null) return false; if (!Conf.main.story) { CompoundTag q = new CompoundTag(); q.putBoolean("off", true); OsServer.tell(p, "story", q); return true; } Man m = man(p);
        switch (op.substring(6)) {
            case "begin" -> begin(p, m);
            case "stop" -> { if (m.on) { drop(p, m); OsServer.note(p, "Глава отложена", "The chapter is put off"); } }
            case "again" -> { int c = t.getIntOr("c", 0); if (c >= 0 && c < m.chapter && c < ALL.length) scene(p, c, t.getBooleanOr("after", false), false); }
            default -> { }
        }
        tell(p); return true;
    }
    private static void tell(ServerPlayer p) { Man m = man(p); CompoundTag t = new CompoundTag(); t.putInt("c", m.chapter); t.putBoolean("on", m.on); t.putInt("st", m.stage); t.putInt("got", m.got); t.putInt("x", m.x); t.putInt("z", m.z); OsServer.tell(p, "story", t); }
    /** The words of a chapter as a film: black strips, the eye goes round the man, the lines come one after another. */
    private static void scene(ServerPlayer p, int c, boolean after, boolean first) {
        Chapter q = ALL[c]; CompoundTag t = new CompoundTag(); t.putInt("c", c); t.putBoolean("after", after); Line[] l = after ? q.after : q.before; boolean film = Scenes.calm(p) && !p.isPassenger();                                     // in a fight, or at the wheel, it comes over the radio
        t.putBoolean("air", !film); if (film && first) { int all = 110; for (Line w : l) all += Math.max(ticks(w.ru), ticks(w.en)); Scenes.watch(p, all); } OsServer.tell(p, "story.scene", t);
    }

    private static void begin(ServerPlayer p, Man m) {
        Chapter c = now(m); if (c == null || m.on) return; ServerLevel l = p.level(); if (l.dimension() != Level.OVERWORLD || Arena.here(l)) { OsServer.note(p, "Сюжет идёт только в обычном мире", "The story goes on in the overworld only"); return; }
        if (p.isPassenger() || !p.isAlive()) { OsServer.note(p, "Сначала выйди из техники", "Leave the machine first"); return; }
        m.stage = 0; m.got = 0; m.wait = 0; m.things.clear(); int[] at = null;
        switch (c.task) {
            case REACH, DRONE, STRIKE -> { double near = c.task == Task.REACH ? 130 : c.task == Task.DRONE ? 220 : 380; at = Ops.wide(l, p.getX(), p.getZ(), near, near + 110, c.task == Task.STRIKE ? 14 : 5); if (at == null) { OsServer.note(p, "Рядом нет подходящего места. Отойди подальше от воды и городов", "No fit place near here. Go away from water and towns"); return; } m.x = at[0]; m.z = at[1]; m.y = Boss.height(l, at[0], at[1]); }
            case OP -> { if (Ops.of(p) != null) { OsServer.note(p, "Ты уже в отряде другой операции", "You are in the squad of another operation"); return; } if (!Ops.story(p, c.a, c.b, c.ru, c.arg)) { OsServer.note(p, "Рядом нет подходящего места. Отойди подальше от воды и городов", "No fit place near here. Go away from water and towns"); return; } }
            default -> { m.x = p.getBlockX(); m.y = p.getBlockY(); m.z = p.getBlockZ(); }
        }
        m.on = true; dirty = true; if (!m.gifted) { m.gifted = true; give(p, c.gifts); } boolean first = m.seen <= m.chapter; m.seen = m.chapter + 1; scene(p, m.chapter, false, first); way(p, m);
    }
    private static void give(ServerPlayer p, String[] what) { for (String s : what) { int k = s.indexOf('*'), n = k < 0 ? 1 : Integer.parseInt(s.substring(k + 1)); BuiltInRegistries.ITEM.getOptional(MonolithF35B.id(k < 0 ? s : s.substring(0, k))).ifPresent(i -> { for (int left = n; left > 0; left -= i.getDefaultMaxStackSize()) { ItemStack q = new ItemStack(i, Math.min(left, i.getDefaultMaxStackSize())); if (!p.getInventory().add(q)) p.drop(q, false); } }); } }
    private static void way(ServerPlayer p, Man m) { Chapter c = now(m); if (c == null || c.task != Task.REACH && c.task != Task.DRONE && c.task != Task.STRIKE) return; CompoundTag t = new CompoundTag(); t.putInt("x", m.x); t.putInt("y", m.y); t.putInt("z", m.z); t.putString("ru", c.ru); t.putString("en", c.en); OsServer.tell(p, "ops.way", t); }
    private static void noway(ServerPlayer p) { CompoundTag t = new CompoundTag(); t.putBoolean("end", true); OsServer.tell(p, "ops.way", t); }
    /** Off without having done it. */
    private static void drop(ServerPlayer p, Man m) { Chapter c = now(m); m.on = false; dirty = true; clear(p.level(), m); if (c != null && c.task == Task.OP) Ops.quit(p); else noway(p); }
    private static void clear(ServerLevel l, Man m) { for (String s : m.things) { UUID u = OsServer.uuid(s); Entity e = u == null ? null : l.getEntity(u); if (e != null) { e.ejectPassengers(); e.discard(); } } m.things.clear(); }
    private static void done(ServerPlayer p, Man m) {
        Chapter c = now(m); if (c == null || !m.on) return; int was = m.chapter; m.on = false; m.gifted = false; m.chapter++; dirty = true; clear(p.level(), m); if (c.task != Task.OP) noway(p);
        Side.did(p, "story", "", 1); Jobs.pay(p, c.money); Jobs.xp(p, c.xp); give(p, c.prizes); War.card(p, "ГЛАВА " + (was + 1) + " ПРОЙДЕНА", "CHAPTER " + (was + 1) + " DONE", c.ru + ": +" + War.num(c.money) + " кр", c.en + ": +" + War.num(c.money) + " cr", 0xFFB03A); scene(p, was, true, true); tell(p); save();
        if (m.chapter == ALL.length) server.getPlayerList().broadcastSystemMessage(net.minecraft.network.chat.Component.literal(p.getGameProfile().name() + " прошёл сюжет «Тень Монолита» до конца").withColor(0xFFB03A), false);
    }
    private static void fail(ServerPlayer p, Man m, String ru, String en, boolean gifts) { m.on = false; if (gifts) m.gifted = false; dirty = true; clear(p.level(), m); noway(p); War.card(p, "НЕ ВЫШЛО", "IT WENT WRONG", ru, en, 0xE8605A); tell(p); }

    // ------------------------------------------------------------------ what happens elsewhere
    /** An operation of the story is over. */
    static void op(String who, boolean won) { ServerPlayer p = player(who); if (p == null) { Man m = book.men.get(who); if (m != null) { m.on = false; dirty = true; } return; } Man m = man(p); Chapter c = now(m); if (c == null || !m.on || c.task != Task.OP) return; if (won) done(p, m); else { m.on = false; dirty = true; tell(p); } }
    /** A rocket has brought a satellite up. */
    public static void launched(UUID who) { ServerPlayer p = who == null ? null : player(who.toString()); if (p == null) return; Man m = man(p); Chapter c = now(m); if (c != null && m.on && c.task == Task.LAUNCH) done(p, m); }
    /** The Warden has fallen: for everybody who had a hand in it. */
    public static void warden(ServerPlayer p) { if (server == null) return; Man m = man(p); Chapter c = now(m); if (c != null && m.on && c.task == Task.WARDEN) done(p, m); }
    private static ServerPlayer player(String id) { UUID u = OsServer.uuid(id); return u == null || server == null ? null : server.getPlayerList().getPlayer(u); }

    // ------------------------------------------------------------------ once a second
    private static void second(ServerPlayer p) {
        Man m = book.men.get(p.getStringUUID()); if (m == null || !m.on || !p.isAlive() || p.isSpectator() || p.level().dimension() != Level.OVERWORLD || Scenes.inside(p)) return; Chapter c = now(m); if (c == null) return; ServerLevel l = p.level();
        switch (c.task) {
            case REACH -> {
                if (m.stage == 0) { if (!l.hasChunk(m.x >> 4, m.z >> 4)) return; m.y = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m.x, m.z); Entity e = MonolithF35B.ORLAN.create(l, EntitySpawnReason.TRIGGERED); if (e != null) { e.setPos(m.x + 0.5, m.y + 0.1, m.z + 0.5); if (e instanceof DroneEntity d) { d.st.pos = new V3(m.x + 0.5, m.y + 0.3, m.z + 0.5); d.dud = true; } e.addTag(TAG); m.things.add(e.getStringUUID()); l.addFreshEntity(e); } m.stage = 1; dirty = true; way(p, m); }
                l.sendParticles(Fx.CAMPFIRE_SIGNAL_SMOKE, true, true, m.x + 0.5, m.y + 0.6, m.z + 0.5, 3, 0.2, 0.2, 0.2, 0.03); if (l.getGameTime() % 40 < 20) l.sendParticles(Fx.FLAME, m.x + 0.5, m.y + 0.4, m.z + 0.5, 6, 0.4, 0.2, 0.4, 0.01);
                if (Math.hypot(p.getX() - m.x - 0.5, p.getZ() - m.z - 0.5) < 5 && Math.abs(p.getY() - m.y) < 6) { m.got++; p.displayClientMessage(net.minecraft.network.chat.Component.literal(russian(p) ? "Ищу карту памяти  " + "■".repeat(m.got) + "□".repeat(3 - m.got) : "Looking for the card  " + "■".repeat(m.got) + "□".repeat(3 - m.got)), true); if (m.got >= 3) done(p, m); } else m.got = 0;
            }
            case DRONE -> { for (DroneEntity d : l.getEntitiesOfClass(DroneEntity.class, new AABB(m.x - 45, l.getMinY(), m.z - 45, m.x + 45, l.getMaxY(), m.z + 45), d -> d.flying() && mine(d, p))) { done(p, m); return; } }
            case DEFEND -> defend(l, p, m, c);
            case STRIKE -> strike(l, p, m, c);
            // the server was started anew, or the squad is no more: the chapter does not hang, it can be begun again
            case OP -> { if (Ops.of(p) == null) { m.on = false; dirty = true; noway(p); War.card(p, "ГЛАВА ПРЕРВАНА", "THE CHAPTER BROKE OFF", "Начни её ещё раз: КПК → «Сюжет»", "Begin it once more: pocket computer, Story", 0xF0B04A); tell(p); } }
            default -> { }
        }
    }
    /** His by name: whoever has died or come back since he sent it up is another man to the game and the same to us. */
    private static boolean mine(DroneEntity d, ServerPlayer p) { return d.owner() != null && d.owner().getUUID().equals(p.getUUID()) || Sides.player(p).equals(d.side()); }
    private static boolean russian(ServerPlayer p) { return !p.clientInformation().language().startsWith("en"); }
    /** The tower stands and is on: a quarter of a minute later they come. */
    private static void defend(ServerLevel l, ServerPlayer p, Man m, Chapter c) {
        if (m.stage == 0) {
            for (AirPostEntity e : l.getEntitiesOfClass(AirPostEntity.class, p.getBoundingBox().inflate(60), e -> !e.radar() && e.mode() != AirPostEntity.OFF && e.rounds() > 0 && e.ours(Sides.player(p)))) { m.stage = 1; m.wait = 15; m.x = e.getBlockX(); m.y = e.getBlockY(); m.z = e.getBlockZ(); m.things.clear(); m.got = 0; dirty = true; War.card(p, "ДРОНЫ НА ПОДХОДЕ", "DRONES ARE COMING", "15 секунд. Отойди от вышки", "15 seconds. Keep away from the tower", 0xE8605A); return; } return;
        }
        if (m.stage == 1) {
            if (--m.wait > 0) return; m.stage = 2; m.wait = 90; double a = RND.nextDouble() * Math.PI * 2;
            for (int i = 0; i < c.a; i++) { double b = a + (i - c.a / 2.0) * 0.16, far = 215 + i * 9; Entity made = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id("lucas")).map(q -> (Entity) q.create(l, EntitySpawnReason.TRIGGERED)).orElse(null); if (!(made instanceof DroneEntity d)) continue; double x = m.x + Math.cos(b) * far, z = m.z + Math.sin(b) * far, y = m.y + 38 + i * 2; d.setPos(x, y, z); d.st.pos = new V3(x, y, z); d.st.dir = new V3(m.x - x, 0, m.z - z).norm(); d.st.phase = 1; d.st.speed = 30; d.st.armed = true; d.auto = DroneEntity.ROUTE; d.program = new int[]{m.x, m.z}; d.cruise = 34; d.enlist(Sides.ENEMY); d.addTag(TAG); m.things.add(d.getStringUUID()); l.addFreshEntity(d); }
            dirty = true; OsServer.note(p, "Сойка: вижу шесть отметок, идут на вышку!", "Jay: six marks, heading for the tower!"); return;
        }
        int left = 0; for (String s : m.things) { UUID u = OsServer.uuid(s); Entity e = u == null ? null : l.getEntity(u); if (e instanceof DroneEntity d && d.isAlive() && d.flying()) left++; } m.got = c.a - left; boolean stands = !l.getEntitiesOfClass(AirPostEntity.class, new AABB(new BlockPos(m.x, m.y, m.z)).inflate(4), e -> !e.radar()).isEmpty();
        if (left == 0 || --m.wait <= 0) { if (stands) done(p, m); else fail(p, m, "Вышка уничтожена. Дед пришлёт новую", "The tower is gone. The old man will send another", true); }
    }
    /** Three machines on a field far away: they are there for a missile as much as for a man. */
    private static void strike(ServerLevel l, ServerPlayer p, Man m, Chapter c) {
        if (m.stage == 0) {
            if (m.wait++ % 10 == 0) Strikes.ticket(l, m.x, m.z); if (!l.isPositionEntityTicking(new BlockPos(m.x, 0, m.z)) || !l.isPositionEntityTicking(new BlockPos(m.x + 14, 0, m.z)) || !l.isPositionEntityTicking(new BlockPos(m.x - 14, 0, m.z))) return;
            String[] what = {"grad", "uragan", "grad"}; for (int i = 0; i < c.a; i++) { Entity e = machine(l, what[i % 3], m.x + (i - 1) * 9, m.z + (i == 1 ? -5 : 0)); if (e != null) { e.addTag(TAG); m.things.add(e.getStringUUID()); } } m.stage = 1; m.wait = 0; dirty = true; return;
        }
        if (!l.isPositionEntityTicking(new BlockPos(m.x, 0, m.z))) { m.wait = 0; return; } if (++m.wait < 3) return;                                   // the land is there, and what stands on it has had time to come
        int left = 0; for (String s : m.things) { UUID u = OsServer.uuid(s); Entity e = u == null ? null : l.getEntity(u); if (e != null && !e.isRemoved() && !(e instanceof com.monolith.f35b.entity.RigEntity r && r.damage >= 1)) left++; } m.got = c.a - left; if (left == 0) done(p, m);
    }
    private static Entity machine(ServerLevel l, String id, int x, int z) {
        Entity e = BuiltInRegistries.ENTITY_TYPE.getOptional(MonolithF35B.id(id)).map(t -> (Entity) t.create(l, EntitySpawnReason.TRIGGERED)).orElse(null); if (!(e instanceof Heavy h)) return null; int y = l.getMinY(); for (int a = -2; a <= 2; a += 2) for (int b = -4; b <= 4; b += 2) y = Math.max(y, l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + a, z + b));
        double at = y + Breakup.height(e) + 0.1; e.setPos(x + 0.5, at, z + 0.5); h.rigid().pos = new V3(x + 0.5, at, z + 0.5); h.rigid().q = Quat.fromYawPitchRoll(180, 0, 0); h.rigid().vel = V3.ZERO; l.addFreshEntity(e); return e;
    }
    /** For the trials. */
    public static void to(ServerPlayer p, int chapter) { Man m = man(p); if (m.on) drop(p, m); m.chapter = chapter; m.gifted = false; dirty = true; tell(p); }
}
