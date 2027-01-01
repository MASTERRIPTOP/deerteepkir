package com.monolith.f35b.war;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.LongArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.stream.Stream;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** /monolith for the owner, for the console and for the shop that sells the thanks. */
final class Commands {
    private static final SuggestionProvider<CommandSourceStack> NAMES = (c, b) -> SharedSuggestionProvider.suggest(War.players().stream().map(p -> p.getGameProfile().name()), b), TIERS = (c, b) -> SharedSuggestionProvider.suggest(Conf.donate.tiers.stream().map(t -> t.id), b),
            LANDS = (c, b) -> SharedSuggestionProvider.suggest(War.st.nations.values().stream().map(n -> n.tag), b), KITS = (c, b) -> SharedSuggestionProvider.suggest(Conf.kits.stream().map(k -> k.id), b);
    private static RequiredArgumentBuilder<CommandSourceStack, String> who() { return argument("who", StringArgumentType.word()).suggests(NAMES); }
    private static String s(CommandContext<CommandSourceStack> c, String k) { return StringArgumentType.getString(c, k); }
    /** For the bot that reads the console: a line an answer, and nothing of it into the chat of the operators. */
    private static int lines(CommandContext<CommandSourceStack> c, List<String> l) { for (String s : l) c.getSource().sendSuccess(() -> Component.literal(s), false); return l.size(); }
    private static int say(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendSuccess(() -> Component.literal(s), true); return 1; }
    private static int own(CommandContext<CommandSourceStack> c, String s) { c.getSource().sendSuccess(() -> Component.literal(s), false); return 1; }
    /** The warlord twenty-odd steps before whoever calls him, on the ground; or away with him. */
    private static int warlord(CommandContext<CommandSourceStack> c, boolean go) {
        net.minecraft.server.level.ServerLevel l = c.getSource().getLevel(); int n = 0; for (var e : l.getAllEntities()) if (e instanceof com.monolith.f35b.entity.WarlordEntity w && w.isAlive()) { n++; if (go) w.discard(); }
        if (go) return say(c, n == 0 ? "Военачальника здесь нет" : "Военачальник отозван"); if (n > 0) return say(c, "Военачальник уже здесь. Отозвать: /monolith warlord go");
        var at = c.getSource().getPosition(); double a = Math.toRadians(c.getSource().getRotation().y), x = at.x - Math.sin(a) * 22, z = at.z + Math.cos(a) * 22; int y = l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return say(c, com.monolith.f35b.entity.WarlordEntity.call(l, new net.minecraft.world.phys.Vec3(x, y, z)) == null ? "Не вышло" : "Военачальник идёт");
    }
    private static int man(CommandContext<CommandSourceStack> c, Function<War.Man, String> f) { String id = War.idOf(s(c, "who")); if (id == null) { c.getSource().sendFailure(Component.literal("такого игрока здесь не было: " + s(c, "who"))); return 0; } War.Man m = War.st.men.get(id); String r = f.apply(m); War.dirty = true; ServerPlayer p = War.online(id); if (p != null) War.mine(p); return say(c, m.name + ": " + r); }
    private static War.Nation land(String s) { for (War.Nation n : War.st.nations.values()) if (n.tag.equalsIgnoreCase(s) || n.id.equals(s) || n.name.equalsIgnoreCase(s)) return n; return null; }
    private static int land(CommandContext<CommandSourceStack> c, Function<War.Nation, String> f) { War.Nation n = land(s(c, "land")); if (n == null) { c.getSource().sendFailure(Component.literal("нет такой страны: " + s(c, "land"))); return 0; } String r = f.apply(n); War.changed(); return say(c, r); }

    static void init() {
        // whoever is held buys himself free with it: the words in his chat say it for him
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("ransom").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Prison.pay(p, p.getStringUUID(), false); return 1; })));
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("arena").executes(c -> { var p = c.getSource().getPlayerOrException(); Arena.join(p, Arena.TANKS.get(0)); return 1; }).then(literal("leave").executes(c -> { Arena.leave(c.getSource().getPlayerOrException()); return 1; }))));
        // what the players of the old war mod are used to, where that mod is gone
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> { if (OldWar.there()) return;
            d.register(literal("c").then(argument("text", StringArgumentType.greedyString()).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); if (War.side(p).isEmpty()) return own(c, "Ты пока ни за кого. Окно выбора страны: /country"); com.monolith.f35b.os.OsServer.speak(p, "c", s(c, "text")); return own(c, "[" + War.nation(p).tag + "] " + p.getGameProfile().name() + ": " + s(c, "text")); })));
            d.register(literal("pay").then(who().then(argument("n", LongArgumentType.longArg(1)).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); var t = new net.minecraft.nbt.CompoundTag(); t.putString("to", s(c, "who")); t.putLong("n", LongArgumentType.getLong(c, "n")); Market.hear(p, "pay", t); War.mine(p); return 1; }))));
            d.register(literal("country").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); return Greet.meet(p, true) ? 1 : own(c, "Твоя страна: " + War.nameOf(War.side(p)) + ". Всё о ней: КПК, «Страна»"); }));
            d.register(literal("claim").executes(c -> own(c, "Землю занимает «Штандарт области»: поставь его под открытым небом. Собрать на верстаке: 2 броневых листа, 4 белой шерсти, 3 военных бетона")));
        });
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("monolith").requires(Commands::may)
                .then(literal("reload").executes(c -> { List<String> bad = Conf.load(); Shops.load(); War.tags(); War.changed(); bad.addAll(com.monolith.f35b.os.Bridge.reload()); return say(c, bad.isEmpty() ? "настройки прочитаны" : "ошибка в файлах: " + String.join(", ", bad) + " (взяты обычные значения)"); }))
                .then(literal("purse").then(who().executes(c -> { String id = War.idOf(s(c, "who")); if (id == null) { c.getSource().sendFailure(Component.literal("такого игрока здесь не было: " + s(c, "who"))); return 0; }
                    War.Man m = War.st.men.get(id); ServerPlayer p = War.online(id); long war = -1; int rank = -1; try { java.util.UUID u = java.util.UUID.fromString(id); war = OldWar.money(u); rank = OldWar.rank(u); } catch (IllegalArgumentException ignored) { }
                    return say(c, "purse " + m.name + " bank=" + m.money + " level=" + Jobs.level(m.xp) + " war=" + war + " warrank=" + rank + " army=" + (p == null ? -1 : com.monolith.f35b.suit.Look.rank(p)) + " online=" + (p != null)); })))
                .then(literal("welcome").then(who().executes(c -> { ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(s(c, "who")); return say(c, p == null ? "игрока нет в игре: " + s(c, "who") : Greet.meet(p, true) ? "окно показано: " + s(c, "who") : s(c, "who") + " уже в стране " + War.nameOf(War.side(p))); })))
                // shows him the way: an arrow on his screen and a mark on his map, as if he had set it himself in the pocket computer
                .then(literal("lead").then(who().then(argument("x", IntegerArgumentType.integer()).then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer()).then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                    ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(s(c, "who")); if (p == null) return say(c, "игрока нет в игре: " + s(c, "who")); var t = new net.minecraft.nbt.CompoundTag();
                    t.putInt("x", IntegerArgumentType.getInteger(c, "x")); t.putInt("y", IntegerArgumentType.getInteger(c, "y")); t.putInt("z", IntegerArgumentType.getInteger(c, "z")); t.putString("n", s(c, "name")); com.monolith.f35b.os.OsServer.tell(p, "lead", t); return say(c, "маршрут показан: " + s(c, "who")); })))))))
                // two short pictures: all the keys of the Monolith are in one hand; the vault opens. The map mod asks for them
                .then(literal("scene").then(literal("keys").then(who().then(argument("have", IntegerArgumentType.integer(0, 15)).then(argument("need", IntegerArgumentType.integer(1, 4)).then(argument("x", IntegerArgumentType.integer()).then(argument("y", IntegerArgumentType.integer()).then(argument("z", IntegerArgumentType.integer()).executes(c -> {
                            ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(s(c, "who")); if (p == null) return say(c, "игрока нет в игре: " + s(c, "who"));
                            com.monolith.f35b.relic.Scenes.keys(p, IntegerArgumentType.getInteger(c, "have"), IntegerArgumentType.getInteger(c, "need"), IntegerArgumentType.getInteger(c, "x"), IntegerArgumentType.getInteger(c, "y"), IntegerArgumentType.getInteger(c, "z")); return say(c, "сцена с ключами: " + s(c, "who")); }))))))))
                        .then(literal("vault").then(argument("reach", IntegerArgumentType.integer(8, 400)).then(argument("data", net.minecraft.commands.arguments.CompoundTagArgument.compoundTag()).executes(c -> {
                            var t = net.minecraft.commands.arguments.CompoundTagArgument.getCompoundTag(c, "data"); int[] at = t.getIntArray("d").orElse(null); if (at == null || at.length < 3) return say(c, "где дверь?");
                            return say(c, "сцену с хранилищем видят: " + com.monolith.f35b.relic.Scenes.vault(c.getSource().getLevel(), new net.minecraft.world.phys.Vec3(at[0] + 0.5, at[1] + 0.5, at[2] + 0.5), IntegerArgumentType.getInteger(c, "reach"), t.copy())); })))))
                .then(literal("skin").then(argument("what", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.List.of("clear", "bar", "free"), b)).then(who().executes(c -> {
                    ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(s(c, "who")); return say(c, p == null ? "игрока нет в игре: " + s(c, "who") : com.monolith.f35b.suit.OwnSkin.staff(p, s(c, "what"))); }))))
                .then(literal("board").then(argument("what", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Board.KINDS, b)).executes(c -> lines(c, Board.board(s(c, "what"), 10, false)))
                        .then(argument("n", IntegerArgumentType.integer(1, 20)).executes(c -> lines(c, Board.board(s(c, "what"), IntegerArgumentType.getInteger(c, "n"), false))).then(literal("all").executes(c -> lines(c, Board.board(s(c, "what"), IntegerArgumentType.getInteger(c, "n"), true)))))))
                .then(literal("card").then(who().executes(c -> lines(c, Board.card(s(c, "who"), false))).then(literal("all").executes(c -> lines(c, Board.card(s(c, "who"), true))))))
                .then(literal("warmod").then(literal("money").then(who().then(argument("n", LongArgumentType.longArg()).executes(c -> old(c, u -> OldWar.move(u, LongArgumentType.getLong(c, "n")) ? War.num(OldWar.money(u)) + " ₵" : null)))))
                        .then(literal("rank").then(who().then(argument("rank", IntegerArgumentType.integer(0, 99)).executes(c -> old(c, u -> OldWar.rank(u, War.online(u.toString()), IntegerArgumentType.getInteger(c, "rank")) ? "звание " + OldWar.rank(u) : null))))))
                .then(literal("warlord").executes(c -> warlord(c, false)).then(literal("go").executes(c -> warlord(c, true))).then(literal("when").executes(c -> say(c, "Военачальник " + Boss.status()))).then(literal("event").executes(c -> say(c, c.getSource().getPlayer() == null ? "Набери это в игре: место ищется около тебя" : Boss.stage() != Boss.NONE ? "Военачальник " + Boss.status() : Boss.tell(c.getSource().getPlayer(), 1) ? "Объявлено: " + Boss.at()[0] + " " + Boss.at()[1] : "Рядом нет ровного сухого места"))))
                .then(literal("world").then(literal("make").then(argument("blocks", IntegerArgumentType.integer(64, 16000)).executes(c -> say(c, Pregen.start(c.getSource(), IntegerArgumentType.getInteger(c, "blocks")))))).then(literal("all").executes(c -> say(c, Pregen.all(c.getSource())))).then(literal("status").executes(c -> say(c, Pregen.status()))).then(literal("stop").executes(c -> say(c, Pregen.stop()))))
                .then(literal("npc").executes(c -> say(c, Npc.all())).then(literal("base").then(argument("men", IntegerArgumentType.integer(1, 28)).executes(c -> base(c, "", false)).then(argument("level", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Npc.LEVELS.stream().map(Npc.Level::id), b))
                        .executes(c -> base(c, s(c, "level"), false)).then(literal("warden").executes(c -> base(c, s(c, "level"), true))))))
                        .then(literal("set").then(argument("knob", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Npc.KNOBS, b)).then(argument("value", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(Npc.values(s(c, "knob")), b))
                                .executes(c -> { String r = Npc.set(s(c, "knob"), s(c, "value")); if (r != null) return say(c, r); c.getSource().sendFailure(Component.literal("нет такой настройки или такого значения: " + s(c, "knob") + " " + s(c, "value"))); return 0; })))))
                .then(literal("shells").executes(c -> say(c, Conf.main.finite_shells ? "снаряды конечные" : "снаряды бесконечные")).then(literal("finite").executes(c -> { Conf.main.finite_shells = true; Conf.keep(); return say(c, "снаряды конечные: у каждой пушки и ракеты свои, их надо привозить"); }))
                        .then(literal("endless").executes(c -> { Conf.main.finite_shells = false; Conf.keep(); return say(c, "снаряды бесконечные"); }))
                        .then(literal("fill").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); var v = p.getRootVehicle(); if (v == p || !com.monolith.f35b.entity.Shells.fill(v)) { c.getSource().sendFailure(Component.literal("сядь в машину, у которой есть оружие")); return 0; } return say(c, "боекомплект полный"); })))
                .then(literal("war").then(literal("on").executes(c -> window(c, "on"))).then(literal("off").executes(c -> window(c, "off"))).then(literal("auto").executes(c -> window(c, "auto"))))
                .then(literal("story").then(who().then(argument("chapter", IntegerArgumentType.integer(1, Story.ALL.length)).executes(c -> { ServerPlayer p = c.getSource().getServer().getPlayerList().getPlayerByName(s(c, "who")); if (p == null) return say(c, "игрока нет в игре: " + s(c, "who")); int k = IntegerArgumentType.getInteger(c, "chapter"); Story.to(p, k - 1); return say(c, s(c, "who") + ": теперь глава " + k + " «" + Story.ALL[k - 1].ru() + "»"); }))))
                .then(literal("trader").then(argument("kind", StringArgumentType.word()).suggests((c, b) -> net.minecraft.commands.SharedSuggestionProvider.suggest(java.util.stream.Stream.concat(Shops.kinds().stream(), java.util.stream.Stream.of("away")).toList(), b)).executes(c -> {
                    var at = c.getSource().getPosition(); var l = c.getSource().getLevel(); String k = s(c, "kind"); if (k.equals("away")) return say(c, "торговцев убрано: " + Shops.away(l, at, 6));
                    return say(c, Shops.place(l, k, at.x, at.y, at.z, c.getSource().getRotation().y) ? "торговец на месте: " + k + ". Что он продаёт: shops.json. Убрать: /monolith trader away" : "не вышло. Кто бывает: " + String.join(", ", Shops.kinds())); })
                        .then(argument("x", DoubleArgumentType.doubleArg()).then(argument("y", DoubleArgumentType.doubleArg()).then(argument("z", DoubleArgumentType.doubleArg()).then(argument("yaw", DoubleArgumentType.doubleArg()).executes(c ->
                                say(c, Shops.place(c.getSource().getLevel(), s(c, "kind"), DoubleArgumentType.getDouble(c, "x"), DoubleArgumentType.getDouble(c, "y"), DoubleArgumentType.getDouble(c, "z"), (float) DoubleArgumentType.getDouble(c, "yaw")) ? "торговец на месте" : "не вышло"))))))))
                .then(literal("money").then(literal("give").then(who().then(argument("n", LongArgumentType.longArg()).executes(c -> man(c, m -> { m.money = Math.max(0, m.money + LongArgumentType.getLong(c, "n")); return War.num(m.money) + " кр"; }))))).then(literal("info").then(who().executes(c -> man(c, m -> War.num(m.money) + " кр")))))
                .then(literal("xp").then(who().then(argument("n", IntegerArgumentType.integer()).executes(c -> man(c, m -> { m.xp = Math.max(0, m.xp + IntegerArgumentType.getInteger(c, "n")); return "опыт " + m.xp + ", уровень " + Jobs.level(m.xp); })))))
                .then(literal("country").then(literal("delete").then(argument("land", StringArgumentType.greedyString()).suggests(LANDS).executes(c -> land(c, n -> { War.end(n); return "страны больше нет: " + n.name; }))))
                        .then(literal("gold").then(argument("n", LongArgumentType.longArg()).then(argument("land", StringArgumentType.greedyString()).suggests(LANDS).executes(c -> land(c, n -> { n.gold = Math.max(0, n.gold + LongArgumentType.getLong(c, "n")); return n.name + ": " + War.num(n.gold) + " кр"; })))))
                        .then(literal("leader").then(who().then(argument("land", StringArgumentType.greedyString()).suggests(LANDS).executes(c -> land(c, n -> { String id = War.idOf(s(c, "who")); if (id == null) return "нет такого игрока"; if (!War.st.men.get(id).nation.equals(n.id)) { War.leave(id, false); War.enter(id, n); } War.Man old = War.st.men.get(n.leader); if (old != null) old.role = War.OFFICER; War.st.men.get(id).role = War.LEADER; n.leader = id; return n.name + ": лидер " + War.st.men.get(id).name; })))))
                        .then(literal("list").executes(c -> { StringBuilder b = new StringBuilder(); for (War.Nation n : Seasons.order()) b.append(n.tag).append(' ').append(n.name).append(": областей ").append(War.held(n.id)).append(", казна ").append(War.num(n.gold)).append('\n'); return say(c, b.isEmpty() ? "стран нет" : b.toString().strip()); })))
                .then(literal("bridge").executes(c -> say(c, com.monolith.f35b.os.Bridge.status())).then(literal("status").executes(c -> say(c, com.monolith.f35b.os.Bridge.status()))).then(literal("code").executes(c -> { String s = com.monolith.f35b.os.Bridge.code(); c.getSource().sendSuccess(() -> Component.literal(s), false); return 1; }))
                        .then(literal("block").then(argument("name", StringArgumentType.greedyString()).executes(c -> say(c, com.monolith.f35b.os.Bridge.block(s(c, "name"), true))))).then(literal("unblock").then(argument("name", StringArgumentType.greedyString()).executes(c -> say(c, com.monolith.f35b.os.Bridge.block(s(c, "name"), false))))))
                .then(literal("callsign").then(literal("clear").then(who().executes(c -> { String w = s(c, "who"); for (War.Man m : War.st.men.values()) if (m.name.equalsIgnoreCase(w)) { m.call = ""; War.dirty = true; } War.tags(); return say(c, w + ": позывной убран"); }))))
                .then(literal("voice").then(literal("mute").then(who().executes(c -> mute(c, 0)).then(argument("minutes", IntegerArgumentType.integer(1)).executes(c -> mute(c, IntegerArgumentType.getInteger(c, "minutes")))))).then(literal("unmute").then(who().executes(c -> { com.monolith.f35b.os.Voice.MUTED.remove(s(c, "who").toLowerCase(Locale.ROOT)); return say(c, s(c, "who") + " снова может говорить"); }))))
                .then(literal("region").then(literal("clear").executes(c -> { var e = c.getSource().getPosition(); int k = War.cell(e.x, e.z); War.Region r = War.region(k); if (r == null) return say(c, "область и так ничья"); War.st.regions.remove(k); War.show(r, true); War.changed(); return say(c, "область " + War.code(k) + " теперь ничья"); })))
                .then(literal("season").then(literal("end").executes(c -> say(c, "Это закончит сезон " + War.st.season + ": земли станут ничьими, казна обнулится. Напиши /monolith season end land, а чтобы стереть ещё деньги, уровни и страны, /monolith season end everything")).then(literal("land").executes(c -> say(c, Seasons.end(false)))).then(literal("everything").executes(c -> say(c, Seasons.end(true))))))
                .then(literal("donate").then(literal("give").then(who().then(argument("tier", StringArgumentType.word()).suggests(TIERS).then(argument("days", IntegerArgumentType.integer(0)).executes(c -> say(c, Donors.give(s(c, "who"), s(c, "tier"), IntegerArgumentType.getInteger(c, "days"), ""))).then(argument("order", StringArgumentType.word()).executes(c -> say(c, Donors.give(s(c, "who"), s(c, "tier"), IntegerArgumentType.getInteger(c, "days"), s(c, "order")))))))))
                        .then(literal("take").then(who().executes(c -> say(c, Donors.take(s(c, "who")))))).then(literal("info").then(who().executes(c -> say(c, Donors.info(s(c, "who")))))))
                .then(literal("promo").then(literal("tier").then(argument("code", StringArgumentType.word()).then(argument("tier", StringArgumentType.word()).suggests(TIERS).then(argument("days", IntegerArgumentType.integer(0)).then(argument("uses", IntegerArgumentType.integer(1)).executes(c -> promo(c, p -> { p.tier = s(c, "tier"); p.days = IntegerArgumentType.getInteger(c, "days"); return Donors.tierOf(p.tier) != null; })))))))
                        .then(literal("money").then(argument("code", StringArgumentType.word()).then(argument("n", LongArgumentType.longArg(1)).then(argument("uses", IntegerArgumentType.integer(1)).executes(c -> promo(c, p -> { p.money = LongArgumentType.getLong(c, "n"); return true; }))))))
                        .then(literal("kit").then(argument("code", StringArgumentType.word()).then(argument("kit", StringArgumentType.word()).suggests(KITS).then(argument("uses", IntegerArgumentType.integer(1)).executes(c -> promo(c, p -> { p.kit = s(c, "kit"); return Conf.kits.stream().anyMatch(k -> k.id.equals(p.kit)); }))))))
                        .then(literal("remove").then(argument("code", StringArgumentType.word()).executes(c -> { boolean had = Donors.book.promos.remove(s(c, "code").toUpperCase(Locale.ROOT)) != null; Donors.save(); return say(c, had ? "код удалён" : "такого кода нет"); })))
                        .then(literal("list").executes(c -> { StringBuilder b = new StringBuilder(); Donors.book.promos.values().forEach(p -> b.append(p.code).append(": осталось ").append(p.left).append('\n')); return say(c, b.isEmpty() ? "кодов нет" : b.toString().strip()); })))
                .then(literal("goal").then(literal("set").then(argument("need", DoubleArgumentType.doubleArg(0)).then(argument("name", StringArgumentType.greedyString()).executes(c -> { Donors.Goal g = new Donors.Goal(); g.need = DoubleArgumentType.getDouble(c, "need"); g.name = s(c, "name"); Donors.book.goal = g; Donors.save(); for (ServerPlayer p : War.players()) War.mine(p); return say(c, "цель: " + g.name + ", " + (long) g.need); }))))
                        .then(literal("add").then(argument("n", DoubleArgumentType.doubleArg()).executes(c -> say(c, Donors.goal(DoubleArgumentType.getDouble(c, "n")))))).then(literal("clear").executes(c -> { Donors.book.goal = null; Donors.save(); return say(c, "цель убрана"); })))));
    }
    private static int mute(CommandContext<CommandSourceStack> c, int minutes) { com.monolith.f35b.os.Voice.MUTED.put(s(c, "who").toLowerCase(Locale.ROOT), minutes == 0 ? 0 : War.now() + minutes * 60_000L); return say(c, s(c, "who") + " молчит" + (minutes == 0 ? ", пока не разрешишь" : " " + minutes + " мин")); }
    private static int base(CommandContext<CommandSourceStack> c, String level, boolean warden) {
        if (!level.isEmpty() && Npc.find(level) == null) { c.getSource().sendFailure(Component.literal("уровни: easy, normal, hard, hardcore")); return 0; }
        var at = c.getSource().getPosition(); var g = com.monolith.f35b.entity.Warden.summon(c.getSource().getLevel(), net.minecraft.core.BlockPos.containing(at.x, at.y + 0.2, at.z), c.getSource().getRotation().y, IntegerArgumentType.getInteger(c, "men"), level, warden);
        return say(c, g == null ? "не вышло" : "база Монолита: бойцов " + g.alive() + (warden ? ", с ними Хранитель" : "") + ". Убрать: сломать флаг или взять его себе");
    }
    private static int window(CommandContext<CommandSourceStack> c, String s) { War.st.window = s; War.dirty = true; return say(c, s.equals("on") ? "война открыта, пока не скажешь иначе" : s.equals("off") ? "война закрыта, пока не скажешь иначе" : "война по расписанию"); }
    private static int promo(CommandContext<CommandSourceStack> c, Function<Donors.Promo, Boolean> f) {
        Donors.Promo p = new Donors.Promo(); p.code = s(c, "code").toUpperCase(Locale.ROOT); p.left = IntegerArgumentType.getInteger(c, "uses"); if (!f.apply(p)) { c.getSource().sendFailure(Component.literal("нет такого статуса или набора")); return 0; } Donors.book.promos.put(p.code, p); Donors.save(); return say(c, "промокод " + p.code + " на " + p.left + " активаций");
    }
    /** The purse and the rank of the war mod that came before this one, where it is installed. */
    private static int old(CommandContext<CommandSourceStack> c, Function<java.util.UUID, String> f) {
        String id = War.idOf(s(c, "who")); if (id == null) { c.getSource().sendFailure(Component.literal("такого игрока здесь не было: " + s(c, "who"))); return 0; }
        if (!OldWar.there()) { c.getSource().sendFailure(Component.literal("мода «Война» на этом сервере нет")); return 0; }
        String r; try { r = f.apply(java.util.UUID.fromString(id)); } catch (IllegalArgumentException e) { r = null; }
        if (r == null) { c.getSource().sendFailure(Component.literal("не вышло: столько денег у него нет, или такого звания нет")); return 0; }
        return say(c, War.st.men.get(id).name + ": " + r);
    }
    private static boolean may(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || Staff.commander(p); }
    private Commands() { }
}
