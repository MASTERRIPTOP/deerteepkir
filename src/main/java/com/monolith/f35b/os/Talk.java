package com.monolith.f35b.os;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Everybody reads the chat in his own language. The translating is done by the server, away from its main thread, and nothing leaves it: see {@link Tongue}. */
public final class Talk {
    /** Those who read Russian; the rest get English. */
    private static final Set<String> RU = Set.of("ru_ru", "uk_ua", "be_by", "kk_kz", "rpr", "tt_ru", "ba_ru");
    private static final ThreadPoolExecutor WORK = new ThreadPoolExecutor(1, 1, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>(200), r -> { Thread t = new Thread(r, "monolith-tongue"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY); return t; }, new ThreadPoolExecutor.DiscardPolicy());
    static { WORK.allowCoreThreadTimeOut(true); }
    private static Tongue ruen, enru; private static volatile long used; private static boolean broken;
    private static final Map<String, String> KNOWN = new LinkedHashMap<>(64, 0.75f, true) { @Override protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 600; } };

    public static String tongue(ServerPlayer p) { return RU.contains(p.clientInformation().language().toLowerCase(Locale.ROOT)) ? "ru" : "en"; }
    /** What a line is written in: "ru", "en", or "" when there is nothing to translate. */
    public static String lang(String s) { int r = 0, e = 0; for (int i = 0; i < s.length(); i++) { char c = Character.toLowerCase(s.charAt(i)); if (c >= 'а' && c <= 'я' || c == 'ё' || c == 'і' || c == 'ї' || c == 'є' || c == 'ў') r++; else if (c >= 'a' && c <= 'z') e++; } return r + e < 2 ? "" : r * 3 >= e ? "ru" : "en"; }

    // ------------------------------------------------------------------ how people really write
    private static final Map<String, String> R = words("го=пошли;спс=спасибо;пасиб=спасибо;пасибо=спасибо;пж=пожалуйста;плз=пожалуйста;плиз=пожалуйста;пжл=пожалуйста;хз=не знаю;кст=кстати;ща=сейчас;щас=сейчас;щаc=сейчас;че=что;чё=что;чо=что;норм=нормально;кд=перезарядка;хп=здоровье;лан=ладно;чел=парень;крч=короче;прив=привет;ку=привет;тп=телепорт;афк=отошёл от компьютера;мб=может быть;пон=понятно;сёдня=сегодня;седня=сегодня;ваще=вообще;оч=очень;инфа=информация;комп=компьютер;изи=легко;имба=очень круто;катка=игра;сорян=извини;сорри=извини;дэс=смерть;вертак=вертолёт;верт=вертолёт;солярка=дизель;соляра=дизель;солярку=дизель;соляры=дизеля;комон=давай;гг=хорошая игра;бро=друг;тя=тебя;мя=меня;чтоб=чтобы;ток=только;тока=только;скок=сколько;нету=нет;мож=может"),
            E = words("lol=ha ha;lmao=ha ha ha;brb=I will be right back;gg=good game;ty=thank you;thx=thanks;tysm=thank you very much;pls=please;plz=please;idk=I don't know;afk=away;omw=I am on my way;np=no problem;u=you;ur=your;r=are;wtf=what the hell;gj=good job;nvm=never mind;btw=by the way;rn=right now;tp=teleport;hp=health;bro=friend;bruh=oh come on;sry=sorry;wanna=want to;gonna=going to;gotta=have to;cya=see you;gl=good luck;hf=have fun;asap=as soon as possible;ppl=people;yo=hey;heli=helicopter;im=I'm;dont=don't;cant=can't;whats=what's;wheres=where's;lets=let's;ez=easy;nah=no;yep=yes;yeah=yes;k=ok");
    private static Map<String, String> words(String s) { Map<String, String> m = new java.util.HashMap<>(); for (String w : s.split(";")) { int i = w.indexOf('='); m.put(w.substring(0, i), w.substring(i + 1)); } return m; }
    private static final Pattern WORD = Pattern.compile("[\\p{L}']+");
    private static String plain(String s, Map<String, String> d) { Matcher m = WORD.matcher(s); StringBuilder b = new StringBuilder(); while (m.find()) { String w = d.get(m.group().toLowerCase(Locale.ROOT)); if (w != null && Character.isUpperCase(m.group().charAt(0))) w = Character.toUpperCase(w.charAt(0)) + w.substring(1); m.appendReplacement(b, Matcher.quoteReplacement(w == null ? m.group() : w)); } return m.appendTail(b).toString(); }

    // ------------------------------------------------------------------ the work itself
    private static Tongue load(String n) throws IOException { InputStream a = Talk.class.getResourceAsStream("/data/monolith_f35b/tongue/" + n + ".bin.gz"), b = Talk.class.getResourceAsStream("/data/monolith_f35b/tongue/" + n + ".spm.gz"); if (a == null || b == null) throw new IOException("no " + n); return new Tongue(a, b); }
    /** In this thread; null when it cannot be done. */
    static synchronized String turn(String text, String from) {
        String key = from + text, had; synchronized (KNOWN) { had = KNOWN.get(key); } if (had != null) return had; if (broken) return null;
        try {
            boolean ru = from.equals("ru"); if (ru && ruen == null) ruen = load("ruen"); if (!ru && enru == null) enru = load("enru"); used = System.currentTimeMillis(); String s = plain(text, ru ? R : E); int up = 0, all = 0; for (int i = 0; i < s.length(); i++) if (Character.isLetter(s.charAt(i))) { all++; if (Character.isUpperCase(s.charAt(i))) up++; } boolean loud = all > 4 && up * 10 > all * 7; if (loud) s = s.toLowerCase(Locale.ROOT);
            StringBuilder o = new StringBuilder(); for (String q : s.split("(?<=[.!?…])\\s+")) { if (q.isBlank()) continue; String t = lang(q).isEmpty() ? q : (ru ? ruen : enru).say(q); if (!o.isEmpty()) o.append(' '); o.append(t); } String r = o.toString().strip(); if (loud) r = r.toUpperCase(Locale.ROOT); char a = text.isEmpty() ? 0 : text.charAt(0); if (Character.isLowerCase(a) && !r.isEmpty() && !loud && !(r.startsWith("I ") || r.startsWith("I'"))) r = Character.toLowerCase(r.charAt(0)) + r.substring(1); String z = text.strip(); char l = z.charAt(z.length() - 1); if (".!?…,;:".indexOf(l) < 0 && r.endsWith(".")) r = r.substring(0, r.length() - 1);
            if (r.isEmpty()) return null; synchronized (KNOWN) { KNOWN.put(key, r); } return r;
        } catch (IOException | RuntimeException | OutOfMemoryError e) { broken = e instanceof IOException || e instanceof Error; System.err.println("[monolith_f35b] translation: " + e); return null; }
    }
    /** Later, on the main thread of the server; nothing happens when it cannot be done. */
    static void later(MinecraftServer s, String text, String from, Consumer<String> then) { WORK.execute(() -> { String r = turn(text, from); if (r != null && !r.equalsIgnoreCase(text)) s.execute(() -> then.accept(r)); }); }
    /** Nobody has asked for ten minutes: the networks may go. */
    static void minute() { if (used != 0 && System.currentTimeMillis() - used > 600_000) { used = 0; WORK.execute(() -> { synchronized (Talk.class) { if (used == 0) ruen = enru = null; } }); } }

    /** The ordinary chat of the game: a line in grey below for those who would not understand it. */
    static void game(MinecraftServer s, String text, ServerPlayer by) {
        if (!com.monolith.f35b.war.Conf.main.translate_game_chat || text.length() > 256) return; String from = lang(text); if (from.isEmpty()) return; if (s.getPlayerList().getPlayers().stream().noneMatch(p -> p != by && !tongue(p).equals(from) && OsServer.translates(p))) return;
        later(s, text, from, r -> { for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) if (p != by && !tongue(p).equals(from) && OsServer.translates(p)) p.sendSystemMessage(Component.literal("  ↳ " + r).withStyle(ChatFormatting.GRAY)); });
    }
    /** A line from outside for the ordinary chat: who reads its language gets it at once, the others a moment later together with what it means. */
    static void strange(MinecraftServer s, Component line, String text) {
        String from = lang(text); List<ServerPlayer> slow = new java.util.ArrayList<>(); s.sendSystemMessage(line); for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) if (from.isEmpty() || tongue(p).equals(from) || !OsServer.translates(p) || !com.monolith.f35b.war.Conf.main.translate_game_chat) p.sendSystemMessage(line); else slow.add(p);
        if (!slow.isEmpty()) WORK.execute(() -> { String r = turn(text, from); s.execute(() -> { for (ServerPlayer p : slow) if (!p.hasDisconnected()) { p.sendSystemMessage(line); if (r != null && !r.equalsIgnoreCase(text)) p.sendSystemMessage(Component.literal("  ↳ " + r).withStyle(ChatFormatting.GRAY)); } }); });
    }
    /** Puts beside every one of these words of a letter what they are in the other language. */
    static void both(MinecraftServer s, CompoundTag t, Runnable then, String... keys) { for (String k : keys) { String v = t.getStringOr(k, ""), from = lang(v); if (from.isEmpty()) continue; t.putString("lang", from); later(s, v, from, r -> { t.putString(k + "_t", r); then.run(); }); } }
    private Talk() { }
}
