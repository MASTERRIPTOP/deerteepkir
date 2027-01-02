package com.monolith.f35b.test;

import com.monolith.f35b.client.os.Apps;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.client.os.OsScreen;
import com.monolith.f35b.client.os.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Every button of the pocket computer is pressed once and every command is typed once: what falls over, what gives no answer, what does not fit on the screen of a phone. */
final class Every {
    private Every() { }

    // ------------------------------------------------------------------ the pocket computer
    /** A phone lying on its side, as the game divides it. */
    private static void window(Trials a, int w, int h) { a.run(m -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(m.getWindow().handle(), w, h)); Autopilot.sleep(1200); }
    private static List<String> buttons(Trials a) {
        return a.get(m -> { Map<String, int[]> l = Ui.last; List<String> n = new ArrayList<>(l.keySet()); n.removeIf(s -> s.startsWith("#") || s.startsWith("app:") || s.startsWith("close:") || s.startsWith("full:") || s.equals("home") || s.equals("back")); n.sort(Comparator.comparingInt(s -> l.get(s)[1] * 4096 + l.get(s)[0])); return n; });
    }
    private static boolean in(Trials a) { return a.get(m -> m.screen instanceof OsScreen); }
    private static void open(Trials a, String id, boolean desk) {
        if (a.get(m -> !(m.screen instanceof OsScreen s) || s.pda == desk)) { a.run(m -> OsScreen.open(!desk)); Autopilot.sleep(1500); } else a.run(m -> OsScreen.home());
        a.run(m -> OsScreen.run(id)); Autopilot.sleep(450);
    }
    private static boolean tap(Trials a, String s) { int[] p = a.get(m -> Ui.last.get(s)); if (p == null) return false; a.tapUi(p[0], p[1]); return true; }
    /** Something else has come over the computer, or he sits in a film, or has been carried off: back to where he was. */
    private static String back(Trials a, int X) {
        String s = a.get(m -> m.screen == null ? "the game" : m.screen.getClass().getSimpleName()); a.run(m -> { if (m.screen != null) m.setScreen(null); com.monolith.f35b.client.SceneScreen.now = null; }); a.waitTicks(4);
        a.cmd("gamemode creative @a"); a.cmd("tp @a " + X + ".5 -60 6.5 180 0"); a.waitTicks(4); return s;
    }

    static void pda(Trials a, int part, int of) {
        final int X = 262000 + part * 2000; a.say("=== every button of the pocket computer, " + (part + 1) + " of " + of + " ==="); a.russian(); a.clean(X); a.sweep(); a.calm(); String me = a.get(m -> m.getUser().getName());
        a.cmd("gamemode creative @a"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); a.run(m -> { m.player.getInventory().setSelectedSlot(0); m.player.getAbilities().flying = false; }); a.waitTicks(20);
        a.srv(l -> { com.monolith.f35b.war.Rig.map(X, 0); return 0; }); for (String c : new String[]{"money set " + me + " 400000", "xp " + me + " 30000", "donate give " + me + " legend 30"}) a.cmd("monolith " + c); a.waitTicks(10);
        a.run(m -> { CompoundTag t = new CompoundTag(); t.putString("name", "Северная Застава"); t.putString("tag", "СЗ"); t.putInt("color", 3); t.putString("flag", "ru"); Os.send("w.found", t); }); a.waitTicks(20);
        window(a, 1108, 508); a.say("a screen of " + a.get(m -> m.getWindow().getGuiScaledWidth() + " by " + m.getWindow().getGuiScaledHeight())); List<String> ids = a.get(m -> new ArrayList<>(Apps.ALL.keySet())); int all = 0, fell = 0; Set<String> told = new LinkedHashSet<>();
        for (int i = part; i < ids.size(); i += of) {
            String id = ids.get(i); boolean desk = Apps.DESK.contains(id); int n = 0, pic = 0; Set<String> opens = new TreeSet<>(), deaf = new TreeSet<>(); a.run(m -> { OsScreen.fell.clear(); Ui.odd = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>()); });
            a.say("--- program " + id); open(a, id, desk); a.shot("e_" + id + "_0"); List<String> first = buttons(a); a.say(id + " has " + first.size() + " buttons: " + first);
            for (String s : first) {
                if (n++ >= 26) break; if (!in(a) || !a.get(m -> OsScreen.front() != null)) back(a, X); open(a, id, desk); if (!tap(a, s)) { deaf.add(s); continue; } Autopilot.sleep(260); all++;
                if (!in(a)) { opens.add(s + " -> " + back(a, X)); continue; }
                List<String> then = buttons(a); then.removeAll(first); if (then.size() > 1 && pic < 6) a.shot("e_" + id + "_" + ++pic);
                int k = 0; for (String t : then) { if (k++ >= 9) break; if (!tap(a, t)) continue; Autopilot.sleep(160); all++; if (!in(a)) { opens.add(s + ", " + t + " -> " + back(a, X)); break; } }
            }
            List<String> bad = a.get(m -> new ArrayList<>(OsScreen.fell)); fell += bad.size(); a.check(bad.isEmpty(), "the program " + id + " does not fall over, whatever is pressed: " + bad);
            if (!opens.isEmpty()) a.say(id + " leads out of the computer: " + opens); for (String o : a.get(m -> new TreeSet<>(Ui.odd))) a.say("ODD " + id + " " + o); if (!in(a)) back(a, X);
        }
        a.run(m -> { Ui.odd = null; if (m.screen != null) m.setScreen(null); }); window(a, 1280, 720); a.say("pressed " + all + " times, fallen over " + fell); a.cmd("gamemode creative @a"); a.sweep();
    }

    // ------------------------------------------------------------------ the terminal
    @SuppressWarnings("unchecked")
    private static List<String> term(Trials a, String line) {
        return a.get(m -> { Object t = OsScreen.front(); try { var run = t.getClass().getDeclaredMethod("run", String.class); run.setAccessible(true); List<String> out = (List<String>) Autopilot.part(t, "OUT"); int was = out.size(); run.invoke(t, line); return was <= out.size() ? new ArrayList<>(out.subList(was, out.size())) : new ArrayList<>(out); } catch (ReflectiveOperationException e) { return new ArrayList<>(List.of("FELL " + e.getCause())); } });
    }

    // ------------------------------------------------------------------ the commands
    static List<String> ask(Trials a, String line, String who) {
        return a.srv(l -> {
            List<String> out = new ArrayList<>(); var s = l.getServer(); CommandSource ear = new CommandSource() {
                @Override public void sendSystemMessage(Component c) { out.addAll(Arrays.asList(c.getString().split("\n"))); }
                @Override public boolean acceptsSuccess() { return true; } @Override public boolean acceptsFailure() { return true; } @Override public boolean shouldInformAdmins() { return false; }
            };
            ServerPlayer p = who.isEmpty() ? null : who.equals("me") ? a.first(l) : s.getPlayerList().getPlayerByName(who); CommandSourceStack st = (p == null ? s.createCommandSourceStack() : p.createCommandSourceStack()).withSource(ear); s.getCommands().performPrefixedCommand(st, line); return out;
        });
    }
    private static final String[] LOST = {"Неизвестная", "неизвестная", "Unknown", "непредвиденная", "unexpected", "Неверный", "Incorrect", "command.", "Ожидал", "Expected"};
    private static boolean lost(List<String> l) { for (String s : l) for (String w : LOST) if (s.contains(w)) return true; return false; }

    static void commands(Trials a) {
        final int X = 270000; a.say("=== every command ==="); a.russian(); a.clean(X); a.sweep(); a.calm(); String me = a.get(m -> m.getUser().getName()); a.cmd("gamemode creative @a"); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); a.waitTicks(10); a.srv(l -> { Mate.join(l, "Nobody", X + 3.5, -60, 4.5, 0); com.monolith.f35b.war.Rig.map(X, 0); return 0; }); a.waitTicks(20);
        a.each("what commands there are", () -> {
            for (String root : new String[]{"monolith", "army", "anim", "arena", "ransom", "c", "pay", "country", "claim", "commands", "команды", "life", "season", "rescue", "trailer"}) for (String u : a.srv(l -> { var d = l.getServer().getCommands().getDispatcher(); var n = d.getRoot().getChild(root); if (n == null) return List.of("IS MISSING"); return new ArrayList<>(Arrays.asList(d.getAllUsage(n, l.getServer().createCommandSourceStack(), false))); })) a.say("USAGE /" + root + " " + u);
        });
        a.run(m -> { CompoundTag t = new CompoundTag(); t.putString("name", "Проверка"); t.putString("tag", "ПРВ"); t.putInt("color", 3); t.putString("flag", "ru"); Os.send("w.found", t); }); a.waitTicks(20);
        a.each("the commands of the owner", () -> {
            List<String> l = new ArrayList<>(List.of("monolith", "monolith help", "команды", "commands", "monolith purse " + me, "monolith money set " + me + " 5000", "monolith money give " + me + " 1000", "monolith money take " + me + " 300", "monolith money info " + me, "monolith money info nobody_at_all", "monolith xp " + me + " 250", "monolith card " + me, "monolith card " + me + " all"));
            for (String k : new String[]{"money", "level", "kills", "ground", "air", "sea", "far", "trophy", "arena", "lands", "tiers"}) l.add("monolith board " + k); l.addAll(List.of("monolith heal", "monolith heal 20", "monolith heal all", "monolith heal status", "monolith heal auto 10", "monolith bag " + me, "monolith bag " + me + " ender", "monolith bag " + me + " snaps", "monolith bag " + me + " item 0", "monolith bag " + me + " mend", "monolith test", "monolith test", "monolith heal buildings false", "monolith inv", "monolith inv " + me, "monolith inv " + me + " 1", "monolith board money 3", "monolith board money 3 all", "monolith lead " + me + " 100 70 200 Встреча у моста", "monolith welcome " + me, "monolith skin clear " + me, "monolith skin bar " + me, "monolith skin free " + me, "monolith callsign clear " + me, "monolith voice mute " + me, "monolith voice mute " + me + " 5", "monolith voice unmute " + me, "monolith npc"));
            for (String[] k : new String[][]{{"raiders", "normal"}, {"monolith", "normal"}, {"own", "normal"}, {"numbers", "1.0"}, {"health", "1.0"}, {"aim", "1.0"}, {"sight", "1.0"}, {"reinforce_seconds", "60"}, {"grenades", "true"}, {"medics", "true"}, {"patrols", "true"}, {"officers", "true"}, {"heavies", "true"}, {"loot", "true"}, {"warden", "true"}, {"warden_health", "1.0"}}) l.add("monolith npc set " + k[0] + " " + k[1]);
            l.addAll(List.of("monolith npc set raiders nonsense", "monolith npc base 4 easy", "monolith npc base 3", "monolith npc base 4 hard warden", "monolith npc base 4 nonsense", "monolith trader arms", "monolith trader gear", "monolith trader tech", "monolith trader dealer", "monolith trader nonsense", "monolith trader away", "monolith warlord when", "monolith warlord event", "monolith warlord", "monolith warlord", "monolith warlord go", "monolith warlord go", "monolith shells", "monolith shells finite", "monolith shells endless", "monolith shells fill", "monolith war on", "monolith war off", "monolith war auto",
                    "monolith story " + me + " 3", "monolith country list", "monolith country gold 500 ПРВ", "monolith country leader " + me + " ПРВ", "monolith country gold 5 НЕТ", "monolith region clear", "monolith donate give " + me + " volunteer 30", "monolith donate give " + me + " legend 0 order17", "monolith donate give " + me + " legend 0 order17", "monolith donate info " + me, "monolith donate give " + me + " nonsense 3", "monolith donate take " + me, "monolith promo money TEST 500 10", "monolith promo tier TESTT guard 30 5", "monolith promo tier TESTX nonsense 30 5", "monolith promo kit TESTK nonsense 5", "monolith promo list", "monolith promo remove TEST", "monolith promo remove TEST", "monolith goal set 5000 Новый сервер", "monolith goal add 100", "monolith goal clear",
                    "monolith bridge", "monolith bridge status", "monolith bridge code", "monolith bridge block Вася Пупкин", "monolith bridge unblock Вася Пупкин", "monolith world status", "monolith world make 64", "monolith world stop", "monolith race", "monolith race new Проба", "monolith race ring", "monolith race ring 20", "monolith race undo", "monolith race save", "monolith race auto 6 300 Круг", "monolith race delete Круг", "monolith race delete Нет такой", "monolith race again", "monolith warmod money " + me + " 10", "monolith warmod rank " + me + " 2", "monolith scene keys " + me + " 3 4 " + X + " -60 0", "monolith reload", "monolith season end",
                    "army rank " + me + " general", "army rank " + me + " nonsense", "army look " + me + " flag ru", "army look " + me + " flag own", "army look " + me + " camo own", "army look " + me + " tech own", "army look " + me + " band red", "army look " + me + " band none", "army info " + me, "army flag remove " + me, "army flag file " + me + " nofile", "army chevron remove " + me, "army chevron forbid " + me, "army chevron allow " + me, "army chevron file " + me + " nofile", "life heal " + me, "life level " + me + " strength 3", "life level " + me + " nonsense 3", "life down Nobody", "life heal Nobody", "life reload", "monolith captive", "monolith captive free Nobody", "monolith captive free nobody_at_all", "monolith captive minutes 20", "season", "season set winter", "season set summer 10", "season set nonsense", "trailer"));
            int silent = 0; for (String s : l) { List<String> o = ask(a, s, s.contains("ring") || s.contains("race new") || s.contains("race undo") || s.contains("race save") || s.contains("warlord event") || s.contains("shells fill") || s.equals("команды") || s.equals("commands") ? "me" : ""); a.say("CMD /" + s + " => " + String.join(" ¦ ", o)); if (o.isEmpty()) { silent++; a.say("SILENT /" + s); } if (lost(o)) a.check(false, "the command is not understood: /" + s + " => " + o); a.waitTicks(3); }
            a.check(silent == 0, "every one of " + l.size() + " commands answers, silent " + silent); a.check(a.srv(q -> com.monolith.f35b.war.War.moneyOf(a.first(q).getStringUUID())) >= 0, "the purse is whole"); a.run(m -> { if (m.screen != null) m.setScreen(null); com.monolith.f35b.client.SceneScreen.now = null; });
        });
        a.each("the sums", () -> {
            ask(a, "monolith money set " + me + " 5000", ""); ask(a, "monolith money give " + me + " 1000", ""); ask(a, "monolith money take " + me + " 300", ""); long had = a.srv(l -> com.monolith.f35b.war.War.moneyOf(a.first(l).getStringUUID())); a.check(had == 5700, "set 5000, give 1000, take 300: " + had);
            ask(a, "monolith money take " + me + " 999999", ""); had = a.srv(l -> com.monolith.f35b.war.War.moneyOf(a.first(l).getStringUUID())); a.check(had == 0, "more than he has cannot be taken, he is left with nothing: " + had); ask(a, "monolith money set " + me + " 5000", "");
        });
        a.each("the commands of a player", () -> {
            ask(a, "monolith money set Nobody 1000", ""); for (String s : new String[]{"команды", "commands", "pay " + me + " 10", "pay nobody_at_all 10", "pay " + me + " 999999", "c привет", "country", "claim", "ransom", "arena", "arena leave", "anim", "anim list", "anim salute", "anim stop", "anim nonsense", "life", "season", "rescue"}) { List<String> o = ask(a, s, "Nobody"); a.say("PLAYER /" + s + " => " + String.join(" ¦ ", o)); if (lost(o)) a.check(false, "a player's command is not understood: /" + s + " => " + o); a.waitTicks(3); }
            long his = a.srv(l -> com.monolith.f35b.war.War.moneyOf(l.getServer().getPlayerList().getPlayerByName("Nobody").getStringUUID())), mine = a.srv(l -> com.monolith.f35b.war.War.moneyOf(a.first(l).getStringUUID())); a.check(his == 990 && mine == 5010, "ten crowns have changed hands, no more: " + his + ", " + mine);
            for (String s : new String[]{"monolith", "monolith help", "monolith money give Nobody 100000", "monolith xp Nobody 9999", "monolith race again", "monolith season end everything", "monolith donate give Nobody legend 0", "army rank Nobody general", "life heal Nobody", "season set winter", "trailer play"}) { List<String> o = ask(a, s, "Nobody"); a.check(lost(o), "a player is not let to the commands of the owner: /" + s + " => " + o); }
            his = a.srv(l -> com.monolith.f35b.war.War.moneyOf(l.getServer().getPlayerList().getPlayerByName("Nobody").getStringUUID())); a.check(his == 990, "and has got nothing by it: " + his);
            a.srv(l -> { for (var p : List.copyOf(Mate.ALL)) Mate.leave(p); return 0; });
        });
        a.each("the terminal", () -> {
            a.os("term"); for (String s : new String[]{"help", "помощь", "команды", "who", "кто", "pos", "где", "scan", "скан", "money", "деньги", "go 100 200", "маршрут -50 70 900", "go", "stop", "хватит", "ping", "связь", "time", "время", "calc 2+2*2", "счёт (7-3)*2,5", "calc 1/0", "say проверка", "скажи привет", "freq 145.5", "частота", "radio 101.7", "radio", "radio ?", "open nonsense", "matrix", "sudo", "nonsense"}) { List<String> o = term(a, s); a.say("TERM " + s + " => " + String.join(" ¦ ", o)); a.check(!o.isEmpty() && o.stream().noneMatch(x -> x.startsWith("FELL")) || s.equals("matrix"), "the terminal answers: " + s); if (s.equals("matrix")) { Autopilot.sleep(600); a.shot("e_term_matrix"); Autopilot.sleep(9000); } }
            a.check(term(a, "calc 2+2*2").toString().contains("= 6") && term(a, "счёт (7-3)*2,5").toString().contains("= 10"), "it counts right"); a.shot("e_term_said"); Object f = a.get(m -> Autopilot.part(OsScreen.front(), "in")); a.field(f); a.type("who"); a.enter(257); Autopilot.sleep(300); a.type("pos"); a.enter(257); Autopilot.sleep(300); a.enter(265); a.enter(265); a.check(a.get(m -> ((Ui.Field) f).get()).equals("who"), "two presses up bring back what was typed before the last: " + a.get(m -> ((Ui.Field) f).get())); a.enter(264); a.check(a.get(m -> ((Ui.Field) f).get()).equals("pos"), "and one down the last: " + a.get(m -> ((Ui.Field) f).get())); a.shot("e_term_back");
            term(a, "clear"); Autopilot.sleep(200); term(a, "open map"); Autopilot.sleep(600); a.check(a.get(m -> OsScreen.watching("map")), "open map opens the map"); a.shut(); a.os("term"); term(a, "open погода"); Autopilot.sleep(600); a.check(a.get(m -> OsScreen.watching("weather")), "and by its Russian name"); a.shut(); a.os("term"); term(a, "exit"); Autopilot.sleep(300); a.check(a.get(m -> m.screen == null), "exit puts it away");
        });
        a.each("the end of a season", () -> {
            for (String s : new String[]{"monolith season end land", "monolith country delete ПРВ", "monolith country list", "monolith season end everything"}) { List<String> o = ask(a, s, ""); a.say("CMD /" + s + " => " + String.join(" ¦ ", o)); a.check(!o.isEmpty() && !lost(o), "/" + s + " answers"); a.waitTicks(10); } a.sweep();
        });
    }
}
