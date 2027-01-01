package com.monolith.f35b.os;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.suit.Staff;
import com.monolith.f35b.war.Chart;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The pocket computers and the world outside: a bot in Discord and a bot in Telegram carry the common chat, the news of the war and letters to whoever is away.
 * The bots live here, on the server, so a player needs neither of the two to read and answer. Nobody's password is asked for anywhere: a player ties his account with a code he sends to the bot himself.
 * Nothing here knows the classes of java.net.http by name, so that a Java without them can still run the rest; they are met in {@link Tg} and {@link Dc}, which are asked for only when there is a key.
 * All that is in this class happens on the main thread of the server; the bots work in threads of their own and come in by {@link #hear}.
 */
public final class Bridge {
    /** monolith/bridge.json: written by the owner, read by nobody else. */
    public static final class Settings {
        public String telegram_token = "", discord_token = "", telegram_invite = "", discord_invite = "";
        public boolean game_chat = true, pictures = true, online_status = true;
        /** Voices, songs and films said in the pocket computers go out too, and those of Telegram go on to Discord and the other way round. The largest file Discord takes on this server, in megabytes: ten, unless it has been boosted. */
        public boolean files = true; public int discord_file_mb = 10;
        /** Who may put music on the radio by sending a sound file to the bot in Telegram: "ops" the operators of the server, "all" everybody who has tied his account, "off" nobody. */
        public String music = "ops";
        public String avatar = "https://mc-heads.net/avatar/{name}/96", proxy = "", telegram_api = "https://api.telegram.org", discord_api = "https://discord.com/api/v10";
    }
    /** A group, a topic or a channel that is joined to a chat of the game. */
    static final class Room { String kind = "", scope = "all", thread = "", lang = "", owner = ""; volatile String id = "", parent = "", name = "", hook = ""; volatile boolean chat = true, news = true, joins; transient volatile String[] trouble; }
    /** Somebody who has tied his Discord or Telegram to himself in the game. */
    static final class Friend { String name = "", lang = "ru", tg = "", tgn = "", dc = "", dcn = "", last = ""; boolean letters = true, alarms = true, country, always; }
    private static final class State { List<Room> rooms = new ArrayList<>(); Map<String, Friend> friends = new ConcurrentHashMap<>(); Map<String, String> blocked = new LinkedHashMap<>(); String commands = ""; }
    /** Something said, or something that has happened, on its way out. */
    static final class Line {
        final String sign, by, face, text, lang, en; final byte[] pic; /** A voice, a song or a film that goes out with it. */ Out file; private String to;
        Line with(Out f) { file = f; return this; } private String[] turned;
        /** @param face whose head it is in the game, or "" */
        Line(String sign, String by, String face, String text, String lang, String en, byte[] pic) { this.sign = sign; this.by = by; this.face = face; this.text = text; this.lang = lang; this.en = en; this.pic = pic; }
        Line(String sign, String ru, String en) { this(sign, "", "", ru, "", en, null); }
        /** The words for whoever reads this language, and what was said at first if they were translated. Takes its time: never on the main thread. */
        synchronized String[] in(String want) {
            if (en != null) return new String[]{want.equals("en") ? en : text, ""}; if (want.isEmpty() || lang.isEmpty() || lang.equals(want) || !com.monolith.f35b.war.Conf.main.translate) return new String[]{text, ""};
            if (!want.equals(to)) { to = want; String t = Talk.turn(text, lang); turned = t == null || t.equalsIgnoreCase(text) ? new String[]{text, ""} : new String[]{t, text}; } return turned;
        }
    }
    /** A file on its way out: what it is ("voice", "music", "video"), its name and its bytes. */
    /** @param data nothing when the file could not be had or made: then it is only named */
    record Out(String kind, String name, byte[] data, int secs, Out there) {
        Out(String kind, String name, byte[] data, int secs) { this(kind, name, data, secs, null); }
        /** Discord shows some things only in another shape than Telegram: a sticker that moves as a GIF. */
        Out discord() { return there == null ? this : there; }
        String mark() { return kind.equals("sticker") ? name : kind.equals("gif") ? "GIF" : (kind.equals("video") ? "🎬 " : kind.equals("voice") ? "🎙 " : "🎵 ") + name; }
        String mime() { String n = name.toLowerCase(Locale.ROOT); return n.endsWith(".mp4") ? "video/mp4" : n.endsWith(".avi") ? "video/x-msvideo" : n.endsWith(".mp3") ? "audio/mpeg" : n.endsWith(".ogg") || n.endsWith(".oga") ? "audio/ogg" : n.endsWith(".wav") ? "audio/wav" : n.endsWith(".m4a") ? "audio/mp4" : n.endsWith(".mov") ? "video/quicktime" : n.endsWith(".webm") ? "video/webm" : n.endsWith(".gif") ? "image/gif" : n.endsWith(".webp") ? "image/webp" : n.endsWith(".png") ? "image/png" : n.endsWith(".jpg") ? "image/jpeg" : "application/octet-stream"; }
    }
    interface Bot {
        /** Reaches the other side at the moment. */
        boolean on();
        String name();
        /** What is wrong with it, in both languages, or null. */
        String[] trouble();
        void begin(); void end(long ms);
        void say(Room r, Line l);
        /** To one person: about what, so that his answer finds its way. */
        void tell(String who, String lang, Line l, String about);
        /** Looks up what this room is called there. */
        void look(Room r);
        void crowd(int n);
        /** The address that opens the bot with this code, or brings it to a group. */
        String door(String code, boolean group);
        /** A file by what {@link File#ref} keeps of it. Says "big" when the other side does not hand out files of this size. */
        byte[] file(String ref, long most) throws IOException, InterruptedException;
    }
    /** Where an answer to a command goes. */
    interface Back { void say(String text, byte[] png); void ok(); void forget(); }
    /** Word from outside. {@code answer}: the number of our message it is an answer to. */
    record In(String kind, String chat, String thread, String title, boolean direct, boolean channel, String who, String by, String lang, String text, byte[] pic, File file, String answer, Back back, Motion motion) {
        In(String kind, String chat, String thread, String title, boolean direct, boolean channel, String who, String by, String lang, String text, byte[] pic, File file, String answer, Back back) { this(kind, chat, thread, title, direct, channel, who, by, lang, text, pic, file, answer, back, null); }
    }
    /**
     * A sticker or a GIF that came with a message. Unlike a song it is fetched at once: it is what was said.
     * @param m how it moves in the pocket computers  @param ref where the thing itself is, for whoever is to get it as it was: never shown to players  @param sign what it stands for, as one sign
     */
    record Motion(Moving m, String ref, String sign) { String mark() { return (sign.isEmpty() ? "" : sign + " ") + (m.sticker() ? "[стикер]" : "[гифка]"); } }
    /**
     * A song, a film or another file that came with a message. It is not fetched when the message comes: only when somebody in the game asks for it.
     * @param kind "music" or "video" @param ref where the bridge finds it again: never shown to players
     */
    record File(String kind, String name, long size, String ref, int secs) {
        String mark() { return (kind.equals("video") ? "🎬 " : "🎵 ") + name; }
    }
    /** The bytes of such a file. Takes its time: never on the main thread. */
    static byte[] fetch(String ref, long most) throws IOException, InterruptedException {
        synchronized (FETCHED) { byte[] k = FETCHED.get(ref); if (k != null) return k; }
        if (ref.startsWith("f:")) { Path f = OsServer.files().resolve(ref.substring(2)); if (!ref.substring(2).matches("[0-9a-f]{40}") || !Files.isRegularFile(f)) throw new IOException("gone"); return Files.readAllBytes(f); }          // made in the game itself
        Bot b = ref.startsWith("tg:") ? tg : ref.startsWith("dc:") ? dc : null; if (b == null || !b.on()) throw new IOException("off");
        byte[] d = b.file(ref.substring(3), most); have(ref, d); return d;
    }
    /** One of the bots has it in its hands already. */
    static void have(String ref, byte[] d) {
        synchronized (FETCHED) { FETCHED.put(ref, d); long all = 0; for (byte[] x : FETCHED.values()) all += x.length; for (var i = FETCHED.values().iterator(); all > 40L << 20 && FETCHED.size() > 1 && i.hasNext(); ) { byte[] x = i.next(); if (x == d) break; all -= x.length; i.remove(); } }
    }
    /** The last few of them: what has been passed on to the other messenger is not fetched anew for the first player who asks for it. */
    private static final Map<String, byte[]> FETCHED = new LinkedHashMap<>(16, 0.75f, true);

    static final String TG = "tg", DC = "dc"; private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    static volatile Settings set = new Settings(); private static volatile State st = new State(); private static volatile MinecraftServer server; private static Tg tg; private static Dc dc; private static boolean dirty, broken; private static int tick;

    // ------------------------------------------------------------------ beginning and end
    static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; read(); connect(); });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { lifts("🔴", "Сервер выключается", "The server goes down"); hang(2500); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { save(); server = null; st = new State(); ABOUT.clear(); CODES.clear(); TRIES.clear(); FLOOD.clear(); });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> { if (server != null) joined(h.player); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> { if (server != null) s.execute(() -> left(h.player)); });
    }
    private static Path file(String n) { return Media.root().resolve(n); }
    private static <T> T from(String n, Class<T> as, List<String> bad) { try { if (Files.isRegularFile(file(n))) return GSON.fromJson(Files.readString(file(n)), as); } catch (IOException | RuntimeException e) { bad.add(n); System.err.println("[monolith_f35b] " + n + ": " + e.getClass().getSimpleName()); } return null; }          // never the words of the file: there are keys in it
    private static List<String> read() {
        List<String> bad = new ArrayList<>(); Settings n = from("bridge.json", Settings.class, bad); broken = !bad.isEmpty(); if (n == null) { n = new Settings(); if (bad.isEmpty()) write("bridge.json", GSON.toJson(n)); }
        if (n.telegram_token == null) n.telegram_token = ""; if (n.discord_token == null) n.discord_token = ""; if (n.proxy == null) n.proxy = ""; if (n.avatar == null) n.avatar = ""; if (n.telegram_invite == null) n.telegram_invite = ""; if (n.discord_invite == null) n.discord_invite = ""; n.telegram_invite = link(n.telegram_invite); n.discord_invite = link(n.discord_invite); if (n.telegram_api == null || n.telegram_api.isBlank()) n.telegram_api = "https://api.telegram.org"; if (n.discord_api == null || n.discord_api.isBlank()) n.discord_api = "https://discord.com/api/v10"; set = n;
        State s = from("bridge-data.json", State.class, bad); if (s == null) { s = new State(); if (bad.contains("bridge-data.json")) try { Files.move(file("bridge-data.json"), file("bridge-data.bad"), StandardCopyOption.REPLACE_EXISTING); } catch (IOException ignored) { } }          // what cannot be read is kept, not written over
         s.rooms = new CopyOnWriteArrayList<>(s.rooms == null ? List.of() : s.rooms); s.rooms.removeIf(r -> r == null || r.id.isEmpty()); for (Room r : s.rooms) if (r.hook.equals("-")) r.hook = ""; s.friends = new ConcurrentHashMap<>(s.friends == null ? Map.of() : s.friends); if (s.blocked == null) s.blocked = new LinkedHashMap<>(); if (s.commands == null) s.commands = ""; st = s; dirty = false;
        Media.guide("/data/monolith_f35b/bridge_help.txt", "DISCORD И TELEGRAM.txt", "DISCORD AND TELEGRAM.txt");
        return bad;
    }
    private static String link(String s) { s = s.trim(); return s.isEmpty() || s.contains("://") ? s : "https://" + s; }
    /** Not longer than a line of the chat may be, and one sees that it went on. */
    private static String line(String s) { return s.length() > 480 ? OsServer.clean(s, 480) + "…" : OsServer.clean(s, 480); }
    private static void write(String n, String s) { try { Files.createDirectories(Media.root()); Path t = file(n + ".tmp"); Files.write(t, s.getBytes(StandardCharsets.UTF_8)); Files.move(t, file(n), StandardCopyOption.REPLACE_EXISTING); } catch (IOException e) { System.err.println("[monolith_f35b] " + n + ": " + e.getClass().getSimpleName()); } }
    private static void save() { if (dirty) { dirty = false; write("bridge-data.json", GSON.toJson(st)); } }
    /** Something the bots have learnt is to be kept. From any thread. */
    static void touch() { MinecraftServer s = server; if (s != null) s.execute(() -> { dirty = true; show(); }); }
    private static void connect() {
        try { if (!set.telegram_token.isBlank()) { tg = new Tg(set); tg.begin(); } if (!set.discord_token.isBlank()) { dc = new Dc(set); dc.begin(); } } catch (RuntimeException | LinkageError e) { System.err.println("[monolith_f35b] the bots do not start: " + e.getClass().getSimpleName()); }
        if (bot(TG) != null || bot(DC) != null) { crowd(server.getPlayerCount()); lifts("🟢", "Сервер запущен", "The server is up"); }
    }
    private static void hang(long ms) { long till = System.currentTimeMillis() + ms; Tg a = tg; Dc b = dc; tg = null; dc = null; if (a != null) a.end(ms); if (b != null) b.end(Math.max(300, till - System.currentTimeMillis())); }
    /** For /monolith reload: the names of the files that could not be read. */
    public static List<String> reload() { if (server == null) return List.of(); save(); hang(1200); List<String> bad = read(); connect(); show(); return bad; }
    /** Some Java of a telephone may come without the classes for pictures: then the photograph is only named. */
    /**
     * May the owner of this Telegram account put music on the radio? Asked from the thread of the bot, answered on the thread of the game.
     * @return his name in the game, or null
     */
    static String mayMusic(String who) {
        MinecraftServer s = server; if (s == null || set.music.equalsIgnoreCase("off")) return null;
        var e = friend(TG, who); if (e == null) return null;
        if (set.music.equalsIgnoreCase("all")) return e.getValue().name;
        try {
            java.util.UUID id = java.util.UUID.fromString(e.getKey()); String name = e.getValue().name;
            return s.submit(() -> s.getPlayerList().isOp(new net.minecraft.server.players.NameAndId(id, name)) || s.isSingleplayerOwner(new net.minecraft.server.players.NameAndId(id, name))).join() ? name : null;
        } catch (RuntimeException x) { return null; }
    }
    static byte[] small(byte[] b) { try { return Shrink.letter(b, OsServer.BIG, 1280); } catch (LinkageError e) { return null; } }
    private static Bot bot(String kind) { return kind.equals(TG) ? tg : dc; }
    static String commands() { return st.commands; } static void commands(String s) { st.commands = s; touch(); }
    static void tick() { if (server == null) return; if (++tick % 100 == 0) save(); if (tick % 1200 == 0) { long now = System.currentTimeMillis(); CODES.values().removeIf(c -> c.till < now); TRIES.values().removeIf(t -> t[1] < now); FLOOD.values().removeIf(t -> t[1] < now); crowd(server.getPlayerCount()); } }
    static String l(boolean ru, String a, String b) { return ru ? a : b; }

    // ------------------------------------------------------------------ out of the game
    private static boolean idle() { return server == null || tg == null && dc == null; }
    private static String called(ServerPlayer p) { String s = War.side(p); return (s.isEmpty() ? "" : "[" + War.tagOf(s) + "] ") + p.getGameProfile().name(); }
    private static void out(String scope, Line l, Room but) { for (Room r : st.rooms) if (r != but && r.chat && r.scope.equals(scope)) { Bot b = bot(r.kind); if (b != null) b.say(r, l); } }
    /** Is the common chat, or that of a country, read outside? */
    static boolean heardOutside(String scope) { if (idle()) return false; for (Room r : st.rooms) if (r.chat && r.scope.equals(scope) && bot(r.kind) != null) return true; return false; }
    /** Said in a pocket computer. */
    static void said(ServerPlayer p, String ch, CompoundTag m, byte[] pic) { said(p, ch, m, pic, null); }
    static void said(ServerPlayer p, String ch, CompoundTag m, byte[] pic, Out file) {
        if (idle() || !ch.equals("all") && !ch.startsWith("c:")) return; String t = m.getStringOr("text", ""), en = null; if (t.startsWith("@p:")) { en = Words.say(t, false); t = Words.say(t, true); }
        Line l = new Line(m.getBooleanOr("sos", false) ? "🆘" : "", called(p), p.getGameProfile().name(), t, m.getStringOr("lang", ""), en, pic.length > 0 ? pic : null).with(file); out(ch, l, null); if (ch.startsWith("c:")) country(ch.substring(2), l, p.getStringUUID());
    }
    private static void country(String land, Line l, String but) { Line q = new Line("🏳", l.by, l.face, l.text, l.lang, l.en, l.pic).with(l.file); for (var e : st.friends.entrySet()) if (e.getValue().country && !e.getKey().equals(but) && War.landOf(e.getKey()).equals(land)) phone(e.getKey(), e.getValue(), q, "c"); }
    /** Said in the ordinary chat of the game. */
    static void game(ServerPlayer p, String text) { if (!idle() && set.game_chat) out("all", new Line("", called(p), p.getGameProfile().name(), line(text), Talk.lang(text), null, null), null); }
    /** A line of the chronicle. */
    public static void news(String ru, String en) { if (idle()) return; Line l = new Line(sign(ru), ru, en); for (Room r : st.rooms) if (r.news) { Bot b = bot(r.kind); if (b != null) b.say(r, l); } }
    private static String sign(String s) { for (String[] w : new String[][]{{"атакует", "🚨"}, {"Пала столица", "👑"}, {"берёт область", "⚔️"}, {"занимает", "🚩"}, {"войну", "💥"}, {"Окно войны", "⏰"}, {"Союз", "🤝"}, {"Мир", "🕊"}, {"Появилась", "🏳"}, {"толица", "🏛"}, {"езон", "🏆"}}) if (s.contains(w[0])) return w[1]; return "📜"; }
    private static void lifts(String sign, String ru, String en) { if (idle()) return; Line l = new Line(sign, ru, en); for (Room r : st.rooms) if (r.joins && r.scope.equals("all")) { Bot b = bot(r.kind); if (b != null) b.say(r, l); } }
    private static void crowd(int n) { if (set.online_status) { if (tg != null) tg.crowd(n); if (dc != null) dc.crowd(n); } }
    private static void joined(ServerPlayer p) {
        Friend f = st.friends.get(p.getStringUUID()); String n = p.getGameProfile().name(), lang = Talk.tongue(p); if (f != null && (!f.name.equals(n) || !f.lang.equals(lang))) { f.name = n; f.lang = lang; dirty = true; } if (idle()) return; int n0 = others(p) + 1; crowd(n0); gate(p, true, n0); show(p);          // he is not in the list yet
       
        if (set.game_chat && heardOutside("all")) { String w = String.join(l(lang.equals("ru"), " и ", " and "), kinds("all")); p.sendSystemMessage(Component.literal(l(lang.equals("ru"), "Общий чат сервера виден в ", "The chat of this server is seen in ") + w).withStyle(ChatFormatting.GRAY)); }
    }
    private static int others(ServerPlayer p) { int n = 0; for (ServerPlayer o : server.getPlayerList().getPlayers()) if (o != p) n++; return n; }
    private static void left(ServerPlayer p) { if (idle()) return; int n = others(p); crowd(n); gate(p, false, n); }
    private static void gate(ServerPlayer p, boolean in, int n) { String land = War.side(p), who = called(p); Line l = new Line(in ? "➕" : "➖", who + (in ? " заходит. В игре: " : " выходит. В игре: ") + n, who + (in ? " comes in. Playing: " : " leaves. Playing: ") + n); for (Room r : st.rooms) if (r.joins && (r.scope.equals("all") || r.scope.equals("c:" + land))) { Bot b = bot(r.kind); if (b != null) b.say(r, l); } }
    private static List<String> kinds(String scope) { List<String> l = new ArrayList<>(); for (String[] k : new String[][]{{DC, "Discord"}, {TG, "Telegram"}}) for (Room r : st.rooms) if (r.chat && r.kind.equals(k[0]) && r.scope.equals(scope) && bot(r.kind) != null) { l.add(k[1]); break; } return l; }

    // ------------------------------------------------------------------ to one person, wherever he is
    /** Which of our messages was about what: an answer to it goes there. */
    private static final Map<String, String> ABOUT = java.util.Collections.synchronizedMap(new LinkedHashMap<>() { @Override protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 800; } });
    static void about(String kind, String chat, String id, String what) { if (!what.isEmpty()) ABOUT.put(kind + ":" + chat + ":" + id, what); }
    private static String phone(String uuid, Friend f, Line l, String about) {
        if (!f.always && server.getPlayerList().getPlayer(UUID.fromString(uuid)) != null) return ""; String to = ""; if (!f.tg.isEmpty() && tg != null) { tg.tell(f.tg, f.lang, l, about); to = TG; } if (!f.dc.isEmpty() && dc != null) { dc.tell(f.dc, f.lang, l, about); to = to.isEmpty() ? DC : to + "," + DC; } return to;
    }
    /** Does anybody outside get what is said in this channel, or this man's letters? Then a file is worth making ready for them. */
    static boolean carries(String ch, String to) { if (idle() || !set.files) return false; if (ch.startsWith("d")) return !far(to).isEmpty(); return heardOutside(ch) || ch.startsWith("c:") && calls(ch.substring(2), ""); }
    /** Where a letter to this man would be sent on to now: the same as {@link #letter} answers, without sending anything. */
    static String far(String to) { if (idle()) return ""; Friend f = st.friends.get(to); if (f == null || !f.letters || !f.always && server.getPlayerList().getPlayer(UUID.fromString(to)) != null) return ""; String w = !f.tg.isEmpty() && tg != null ? TG : ""; return f.dc.isEmpty() || dc == null ? w : w.isEmpty() ? DC : w + "," + DC; }
    static String letter(String from, String by, String to, String text, String lang, byte[] pic) { return letter(from, by, to, text, lang, pic, null); }
    /** A letter for somebody; where it was sent on to, if he is away and has tied a telephone. */
    static String letter(String from, String by, String to, String text, String lang, byte[] pic, Out file) {
        if (idle()) return ""; Friend f = st.friends.get(to); if (f == null || !f.letters || !calm("letter:" + from + to, 12, 15_000)) return ""; String en = null;          // nobody's telephone is to be rung without end
        if (text.startsWith("@p:")) { en = Words.say(text, false); text = Words.say(text, true); }
        String w = phone(to, f, new Line("✉️", by, by, text, lang, en, pic == null || pic.length == 0 ? null : pic).with(file), "d:" + from); if (!w.isEmpty() && !f.last.equals("d:" + from)) { f.last = "d:" + from; dirty = true; } return w;
    }
    /** Something is wrong at home. */
    public static void alarm(String uuid, String ru, String en) { if (idle()) return; Friend f = st.friends.get(uuid); if (f != null && f.alarms && calm("alarm:" + uuid, 6, 60_000)) phone(uuid, f, new Line("🚨", ru, en), ""); }
    /** Something is wrong with the whole country: its own rooms hear it, and everybody of it who is away. */
    public static void alarmLand(String land, String ru, String en) { if (idle() || land.isEmpty()) return; Line l = new Line("🚨", ru, en); for (Room r : st.rooms) if (r.scope.equals("c:" + land)) { Bot b = bot(r.kind); if (b != null) b.say(r, l); } for (var e : st.friends.entrySet()) if (e.getValue().alarms && War.landOf(e.getKey()).equals(land) && calm("alarm:" + e.getKey(), 6, 60_000)) phone(e.getKey(), e.getValue(), l, ""); }
    static boolean watched(String uuid) { if (idle()) return false; Friend f = st.friends.get(uuid); return f != null && f.alarms && (!f.tg.isEmpty() || !f.dc.isEmpty()); }
    /** The country is no more: neither are its rooms. */
    public static void gone(String land) { if (server != null && st.rooms.removeIf(r -> r.scope.equals("c:" + land))) { dirty = true; show(); } }

    /** He is of that country no more: the rooms he has joined to its chat hear nothing more of it. */
    public static void quit(String man, String land) { if (server != null && st.rooms.removeIf(r -> r.scope.equals("c:" + land) && man.equals(r.owner))) { dirty = true; show(); } }

    // ------------------------------------------------------------------ codes
    private record Code(String what, long till) { }
    private static final Map<String, Code> CODES = new HashMap<>(); private static final Map<String, long[]> TRIES = new HashMap<>(), FLOOD = new HashMap<>(); private static final SecureRandom DICE = new SecureRandom();
    static String issue(String what, int minutes) { CODES.values().removeIf(c -> c.what.equals(what)); String c; do c = String.valueOf(10_000_000 + DICE.nextInt(90_000_000)); while (CODES.containsKey(c)); CODES.put(c, new Code(what, System.currentTimeMillis() + minutes * 60_000L)); return c; }
    /** A code works once; whoever guesses is soon not listened to. */
    private static Code use(In m, String said) {
        long now = System.currentTimeMillis(); long[] t = TRIES.computeIfAbsent(m.kind + m.who, k -> new long[]{0, now + 600_000}); if (t[1] < now) { t[0] = 0; t[1] = now + 600_000; } if (t[0] >= 6) return null; Code c = CODES.get(said); if (c == null || c.till < now) { t[0]++; return null; } return c;
    }

    // ------------------------------------------------------------------ into the game
    /** From the threads of the bots. */
    static void hear(In m) { MinecraftServer s = server; if (s != null) s.execute(() -> { if (server == null) return; try { heard(m); } catch (RuntimeException e) { System.err.println("[monolith_f35b] from outside: " + e); } }); }
    /** Is there any use in fetching the photographs of this chat? */
    static boolean wanted(String kind, String chat, String thread, boolean direct, String who) { if (!set.pictures) return false; if (direct) return friend(kind, who) != null; Room r = room(kind, chat, thread); return r != null && r.chat; }
    /** The room of this very topic, or else the one of the whole group. */
    private static Room room(String kind, String chat, String thread) { Room w = null; for (Room r : st.rooms) if (r.kind.equals(kind) && r.id.equals(chat)) { if (r.thread.equals(thread)) return r; if (r.thread.isEmpty()) w = r; } return w; }
    private static Map.Entry<String, Friend> friend(String kind, String who) { for (var e : st.friends.entrySet()) if ((kind.equals(TG) ? e.getValue().tg : e.getValue().dc).equals(who)) return e; return null; }
    static void moved(String kind, String old, String now) { for (Room r : st.rooms) if (r.kind.equals(kind) && r.id.equals(old)) r.id = now; touch(); }
    /** He has closed the door on the bot. */
    static void refused(String kind, String who) { MinecraftServer s = server; if (s != null) s.execute(() -> { var e = friend(kind, who); if (e == null) return; untie(e.getKey(), e.getValue(), kind); show(); }); }

    private static final Map<String, String> CALLED = new LinkedHashMap<>() { @Override protected boolean removeEldestEntry(Map.Entry<String, String> e) { return size() > 300; } };
    private static void heard(In m) {
        String key = m.kind + ":" + m.who; if (st.blocked.containsKey(key)) return; String t = m.text.strip(); boolean ru = m.direct && friend(m.kind, m.who) != null ? friend(m.kind, m.who).getValue().lang.equals("ru") : tongue(m);
        if (t.startsWith("/") || t.startsWith("!") && t.length() > 2) { String[] w = t.substring(1).split("\\s+", 2); if (order(m, w[0].toLowerCase(Locale.ROOT), w.length > 1 ? w[1].strip() : "", ru)) return; if (t.startsWith("/")) { if (m.direct) m.back.say(help(m, ru), null); return; } }
        if (m.direct && t.replaceAll("[\\s-]", "").matches("\\d{8}")) { order(m, "link", t, ru); return; } if (!calm(key)) return; if (m.direct) { direct(m, t, ru); return; }
        Room r = room(m.kind, m.chat, m.thread); if (r == null || !r.chat || t.isEmpty() && m.pic == null && m.file == null && m.motion == null) return; var e = friend(m.kind, m.who); String by = e == null ? OsServer.clean(m.by, 24) : e.getValue().name, who = e == null ? key : e.getKey(); if (by.isEmpty()) by = "?"; CALLED.put(key, by);
        String text = line(t); if (text.startsWith("@p:")) text = "@ " + text.substring(1); OsServer.outside(r.scope, m.kind, who, by, text, m.pic, m.file, m.motion, set.game_chat && r.scope.equals("all")); if (m.file != null) text = (m.file.mark() + " " + text).strip(); if (m.motion != null) text = (m.motion.mark() + " " + text).strip();      // those who read it elsewhere get its name at least
        String full = by + (m.kind.equals(TG) ? " (Telegram)" : " (Discord)"), face = e == null ? "" : by, land = r.scope.startsWith("c:") ? r.scope.substring(2) : "", bare = line(t);
        java.util.function.Consumer<Line> go = l -> { out(r.scope, l, r); if (!land.isEmpty()) country(land, l, who); };
        if (m.motion != null) { if (set.files && (others(r) || !land.isEmpty() && calls(land, who))) bring(m.motion, f -> go.accept(new Line("", full, face, bare, Talk.lang(bare), null, null).with(f))); }
        else if (m.file != null && set.files && (others(r) || !land.isEmpty() && calls(land, who))) bring(m.file, f -> go.accept(new Line("", full, face, bare, Talk.lang(bare), null, m.pic).with(f))); else go.accept(new Line("", full, face, text, Talk.lang(text), null, m.pic));
        if (set.game_chat && r.scope.equals("all")) Talk.strange(server, Component.literal(m.kind.equals(TG) ? "[TG] " : "[DS] ").withColor(m.kind.equals(TG) ? 0x5AB4F0 : 0x9AA2F8).append(Component.literal(by + ": ").withColor(0xC8D4CE)).append(Component.literal(text.isEmpty() ? "[фото]" : text).withColor(0xFFFFFF)), text);
    }
    /** Is there another room of the same chat, in the other messenger or a second group? */
    private static boolean others(Room r) { for (Room o : st.rooms) if (o != r && o.chat && o.scope.equals(r.scope) && bot(o.kind) != null) return true; return false; }
    /** Fetches a file of one messenger for another beside the game and hands it to the game's own thread: a film no larger than all of them take, or, when it cannot be had, only its name. */
    static void bring(File f, java.util.function.Consumer<Out> to) {
        MinecraftServer s = server; OsServer.beside(() -> {
            byte[] b = null; try { b = fetch(f.ref, 20L << 20); } catch (IOException | RuntimeException e) { /* named, then */ } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
            byte[] d = b; Runnable r = () -> { Out o = d == null ? new Out(f.kind, f.name, null, f.secs) : Clips.shown(f.kind, f.name, d, f.secs); s.execute(() -> { if (server == s) to.accept(o); }); };
            if (f.kind.equals("video")) Clips.turn(r); else r.run();
        });
    }
    /** The same for a sticker or a GIF, each messenger getting it in the shape it shows. */
    static void bring(Motion q, java.util.function.Consumer<Out> to) { MinecraftServer s = server; OsServer.beside(() -> { Out o = shaped(q); s.execute(() -> { if (server == s) to.accept(o); }); }); }
    private static Out shaped(Motion q) {
        boolean st = q.m.sticker(); String kind = st ? "sticker" : "gif", sign = q.mark(); byte[] raw = null; try { raw = fetch(q.ref, 20L << 20); } catch (IOException | RuntimeException e) { /* as it is shown here, then */ } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        try {
            String in = raw == null ? null : Fit.moving(raw); boolean webp = raw != null && raw.length > 12 && raw[0] == 'R' && raw[8] == 'W' && raw[9] == 'E', gif = "gif".equals(in), png = raw != null && raw.length > 4 && (raw[0] & 255) == 0x89, zip = raw != null && raw.length > 2 && raw[0] == 0x1F && (raw[1] & 255) == 0x8B;
            if (st && (raw == null || zip)) { byte[] p = q.m.n() == 1 ? q.m.sheet() : null; Out d = new Out(kind, p == null ? sign : "sticker.png", p, 0); return zip ? new Out(kind, "sticker.tgs", raw, 0, d) : d; }          // a drawing in curves: Telegram shows it, the other one gets how it begins
            if (raw == null) return new Out(kind, sign, null, 0);
            if (webp) { byte[] p = Fit.turn(raw, "webp", "png"); return new Out(kind, "sticker.webp", raw, 0, new Out(kind, p == null ? "sticker.webp" : "sticker.png", p == null ? raw : p, 0)); }
            if (png) { byte[] w = Fit.turn(raw, "png", "webp"); return new Out(kind, w == null ? "sticker.png" : "sticker.webp", w == null ? raw : w, 0, new Out(kind, "sticker.png", raw, 0)); }
            if (gif) return new Out("gif", st ? "sticker.gif" : "animation.gif", raw, 0);
            if ("mkv".equals(in) || "mp4".equals(in) || "avi".equals(in)) {
                byte[] g = Fit.turn(raw, in, "gif"); if (g != null && g.length > Math.max(1, set.discord_file_mb) * 900_000L) g = null; byte[] v = in.equals("avi") ? Fit.turn(raw, in, "mp4") : raw; String end = in.equals("mkv") ? ".webm" : ".mp4"; if (v == null) return g == null ? new Out(kind, sign, null, 0) : new Out("gif", "animation.gif", g, 0);
                return new Out(st && in.equals("mkv") ? kind : "gif", (st ? "sticker" : "animation") + end, v, 0, g == null ? new Out("gif", "animation" + end, v, 0) : new Out("gif", "animation.gif", g, 0));
            }
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); } catch (RuntimeException e) { System.err.println("[monolith_f35b] a sticker for the messengers: " + e); }
        return new Out(kind, sign, null, 0);
    }
    /** Somebody of this country has asked for its words on his telephone. */
    private static boolean calls(String land, String but) { for (var e : st.friends.entrySet()) if (e.getValue().country && !e.getKey().equals(but) && War.landOf(e.getKey()).equals(land)) return true; return false; }
    private static boolean tongue(In m) { Room r = room(m.kind, m.chat, m.thread); return r != null && !r.lang.isEmpty() ? r.lang.equals("ru") : m.lang.isEmpty() || RU.contains(m.lang); }
    private static final java.util.Set<String> RU = java.util.Set.of("ru", "uk", "be", "kk", "tt", "ba", "uz", "ky", "hy", "tg");
    /** Five at once, then one in two seconds. */
    private static boolean calm(String who) { return calm(who, 5, 2000); }
    private static boolean calm(String who, int most, long every) { long now = System.currentTimeMillis(); long[] f = FLOOD.computeIfAbsent(who, k -> new long[2]); f[1] = now + most * every + 60_000; f[0] = Math.max(f[0], now - most * every) + every; if (f[0] <= now) return true; f[0] -= every; return false; }

    private static String how(String kind, boolean ru) { return l(ru, "Привяжи игру: КПК → «Связь» → «", "Tie the game first: pocket computer, Link, ") + (kind.equals(TG) ? "Telegram" : "Discord") + l(ru, "». Там код и QR, пришли код сюда.", ". It shows a code, send it here."); }
    private static String help(In m, boolean ru) {
        String b = l(ru, "/online кто в игре\n/front карта войны\n/top страны и бойцы", "/online who is playing\n/front the map of the war\n/top countries and fighters");
        if (!m.direct) return b; return (friend(m.kind, m.who) == null ? how(m.kind, ru) + "\n\n" : l(ru, "Ответь на сообщение, и ответ придёт в КПК.\n/msg Ник текст написать игроку\n/c текст написать в чат страны\n/unlink отвязать\n", "Answer a message and it arrives in the pocket computer.\n/msg Name text writes to a player\n/c text writes to your country\n/unlink unties\n")) + b;
    }
    private static boolean order(In m, String what, String rest, boolean ru) {
        switch (what) {
            case "start", "link", "here", "привязать", "тут" -> {
                String c = rest.replaceAll("\\D", ""); if (c.isEmpty()) { m.back.say(m.direct ? help(m, ru) : l(ru, "Код для этого чата: КПК → «Связь» → «Чаты сервера».", "The code for this chat: pocket computer, Link, Chats of the server."), null); return true; }
                Code k = use(m, c); if (k == null) { m.back.say(l(ru, "Код не подошёл или устарел. Возьми новый: КПК → «Связь».", "This code is wrong or too old. Take a new one: pocket computer, Link."), null); return true; }
                if (k.what.startsWith("tie:")) { if (m.kind.equals(TG) && !m.direct) { m.back.say(l(ru, "Это личный код. Пришли его мне в личные сообщения.", "This is a personal code. Send it to me in a private chat."), null); return true; } CODES.remove(c); tie(m, k.what.substring(4)); }
                else if (m.direct) m.back.say(l(ru, "Это код для группы или канала. Напиши его там: /here ", "This code is for a group or a channel. Write there: /here ") + c, null); else { CODES.remove(c); bind(m, k.what.substring(5), ru); m.back.forget(); } return true;
            }
            case "unlink", "отвязать" -> { var e = friend(m.kind, m.who); if (e == null) { m.back.say(how(m.kind, ru), null); return true; } untie(e.getKey(), e.getValue(), m.kind); m.back.say(l(ru, "Отвязано. Вернуть: КПК → «Связь».", "Untied. To tie it again: pocket computer, Link."), null); show(); return true; }
            case "online", "онлайн" -> { if (!known(m, ru)) return true; Room r = room(m.kind, m.chat, m.thread); String land = r != null && r.scope.startsWith("c:") ? r.scope.substring(2) : ""; List<ServerPlayer> all = server.getPlayerList().getPlayers(); StringBuilder b = new StringBuilder(l(ru, "В игре ", "Playing: ") + all.size() + l(ru, " из ", " of ") + server.getPlayerList().getMaxPlayers()); int n = 0; for (ServerPlayer p : all) if (land.isEmpty() || War.side(p).equals(land)) { if (n == 60) { b.append("…"); break; } b.append(n++ == 0 ? land.isEmpty() ? "\n" : l(ru, "\nСвои: ", "\nOurs: ") : ", ").append(called(p)); } m.back.say(b.toString(), null); return true; }
            case "front", "фронт", "map", "карта" -> { if (!known(m, ru)) return true; if (!Chart.on()) { m.back.say(l(ru, "Стран на этом сервере нет.", "There are no countries on this server."), null); return true; } if (!calm(m.kind + ":" + m.who)) return true; String h = Chart.hours(ru, false), w = Character.toUpperCase(h.charAt(0)) + h.substring(1) + "."; int i = ru ? 0 : 1; long now = System.currentTimeMillis(); if (DRAWN[i] == null || now - drawn[i] > 8000) { Paint a = Chart.draw(ru); drawn[i] = now; DRAWN[i] = CompletableFuture.supplyAsync(a::png); } DRAWN[i].thenAccept(b -> m.back.say(w, b)); return true; }
            case "top", "топ" -> { if (!known(m, ru)) return true; m.back.say(Chart.on() ? Chart.top(ru) : l(ru, "Стран на этом сервере нет.", "There are no countries on this server."), null); return true; }
            case "help", "помощь" -> { if (known(m, ru)) m.back.say(help(m, ru), null); return true; }
            case "msg", "лс" -> { var e = friend(m.kind, m.who); String[] w = rest.split("\\s+", 2); if (e == null) { m.back.say(how(m.kind, ru), null); return true; } boolean less = w[0].isEmpty() || w.length < 2 && m.file == null && m.pic == null && m.motion == null; String to = less ? null : War.uuidOf(w[0]); if (to == null) { m.back.say(less ? "/msg " + l(ru, "Ник текст", "Name text") : l(ru, "Такого игрока здесь не было: ", "No such player: ") + w[0], null); return true; } if (calm(m.kind + ":" + m.who)) { OsServer.letter(e.getKey(), e.getValue().name, to, w.length < 2 ? "" : line(w[1]), m.pic, m.kind, m.file, m.motion); e.getValue().last = "d:" + to; dirty = true; m.back.ok(); } return true; }
            case "c", "с", "страна" -> { var e = friend(m.kind, m.who); if (e == null) { m.back.say(how(m.kind, ru), null); return true; } if (calm(m.kind + ":" + m.who)) land(m, e, rest, ru); return true; }
            default -> { return false; }
        }
    }
    @SuppressWarnings("unchecked") private static final CompletableFuture<byte[]>[] DRAWN = new CompletableFuture[2]; private static final long[] drawn = new long[2];
    private static boolean known(In m, boolean ru) { if (m.direct || room(m.kind, m.chat, m.thread) != null) return true; m.back.say(l(ru, "Этот чат не связан с сервером. Командир берёт код в КПК → «Связь» → «Чаты сервера».", "This chat is not joined to the server. Its commander takes a code from the pocket computer: Link, Chats of the server."), null); return false; }
    /** A private line to the bot: an answer to whom it was about, or to whoever wrote last. */
    private static void direct(In m, String t, boolean ru) {
        var e = friend(m.kind, m.who); if (e == null) { m.back.say(how(m.kind, ru), null); return; } if (t.isEmpty() && m.pic == null && m.file == null && m.motion == null) return; Friend f = e.getValue(); String to = m.answer.isEmpty() ? null : ABOUT.get(m.kind + ":" + m.chat + ":" + m.answer); boolean talk = to != null || m.file != null && m.file.kind.equals("voice"); if (to == null) to = f.last;
        boolean known = to.startsWith("d:") || to.equals("c");                                        // a voice goes on in the talk like a written word; a song or a film only as an answer to somebody, otherwise it is for himself
        if (m.file != null ? !talk || !known : (m.pic != null || m.motion != null) && !known) {
            OsServer.own(e.getKey(), f.name, line(t), m.pic, m.kind, m.file, m.motion); if (m.motion != null) { m.back.ok(); return; }
            m.back.say(m.file == null ? l(ru, "Фото лежит в КПК: «Чат» → «Мои файлы».", "The photo is in the pocket computer: Chat, My files.") : l(ru, "Лежит в КПК: «Чат» → «Мои файлы». Нажми там «Скачать», и " + (m.file.kind().equals("video") ? "видео" : m.file.kind().equals("voice") ? "голосовое" : "песня") + " будет в «Плеере».", "It is in the pocket computer: Chat, My files. Press Download there and it goes into the Player."), null); return;
        }
        if (to.startsWith("d:")) { OsServer.letter(e.getKey(), f.name, to.substring(2), line(t), m.pic, m.kind, m.file, m.motion); m.back.ok(); } else if (to.equals("c")) land(m, e, t, ru); else m.back.say(l(ru, "Кому это? Напиши так: /msg Ник текст, или /c текст для своей страны.", "For whom? Write: /msg Name text, or /c text for your country."), null);
    }
    private static void land(In m, Map.Entry<String, Friend> e, String t, boolean ru) {
        String c = War.landOf(e.getKey()), s = line(t); if (c.isEmpty()) { m.back.say(l(ru, "Ты пока без страны.", "You have no country yet."), null); return; } if (s.isEmpty() && m.pic == null && m.file == null && m.motion == null) return; OsServer.outside("c:" + c, m.kind, e.getKey(), e.getValue().name, s, m.pic, m.file, m.motion, false);
        String n = e.getValue().name, id = e.getKey(); java.util.function.Consumer<Line> go = l -> { out("c:" + c, l, null); country(c, l, id); };
        if (m.motion != null && set.files) bring(m.motion, f -> go.accept(new Line("", n, n, s, Talk.lang(s), null, null).with(f))); else if (m.file != null && set.files) bring(m.file, f -> go.accept(new Line("", n, n, s, Talk.lang(s), null, m.pic).with(f))); else go.accept(new Line("", n, n, m.file == null ? s : (m.file.mark() + " " + s).strip(), Talk.lang(s), null, m.pic)); e.getValue().last = "c"; dirty = true; m.back.ok();
    }

    // ------------------------------------------------------------------ tying
    private static void tie(In m, String uuid) {
        for (var e : st.friends.entrySet()) if (!e.getKey().equals(uuid)) { Friend o = e.getValue(); if (m.kind.equals(TG) && o.tg.equals(m.who)) o.tg = o.tgn = ""; if (m.kind.equals(DC) && o.dc.equals(m.who)) o.dc = o.dcn = ""; }
        st.friends.values().removeIf(o -> o.tg.isEmpty() && o.dc.isEmpty()); ServerPlayer p = server.getPlayerList().getPlayer(UUID.fromString(uuid)); Friend f = st.friends.computeIfAbsent(uuid, k -> new Friend()); if (p != null) { f.name = p.getGameProfile().name(); f.lang = Talk.tongue(p); } String n = OsServer.clean(m.by, 32); if (m.kind.equals(TG)) { f.tg = m.who; f.tgn = n; } else { f.dc = m.who; f.dcn = n; } dirty = true; boolean ru = f.lang.equals("ru");
        m.back.say(l(ru, "Готово, " + f.name + "! Когда тебя нет в игре, сюда придут личные сообщения и тревоги. Чтобы ответить, просто ответь на сообщение.\n\n", "Done, " + f.name + "! While you are not playing, letters and alarms come here. To answer, answer the message.\n\n") + help(m, ru), null); if (p != null) { news(p, (m.kind.equals(TG) ? "Telegram" : "Discord") + " привязан: " + n, (m.kind.equals(TG) ? "Telegram" : "Discord") + " is tied: " + n); show(p); }
    }
    private static void news(ServerPlayer p, String ru, String en) { CompoundTag t = new CompoundTag(); t.putString("ru", ru); t.putString("en", en); OsServer.tell(p, "linknote", t); }
    private static void untie(String uuid, Friend f, String kind) { if (kind.equals(TG)) f.tg = f.tgn = ""; else f.dc = f.dcn = ""; if (f.tg.isEmpty() && f.dc.isEmpty()) st.friends.remove(uuid); dirty = true; }
    private static void bind(In m, String what, boolean ru) {
        int i = what.indexOf('|'); String scope = what.substring(0, i), by = what.substring(i + 1); boolean land = scope.startsWith("c:"); String thread = m.thread; st.rooms.removeIf(r -> r.kind.equals(m.kind) && r.id.equals(m.chat) && r.thread.equals(thread)); int same = 0; for (Room r : st.rooms) if (r.scope.equals(scope)) same++;
        if (same >= (land ? 2 : 12)) { m.back.say(l(ru, "Связанных чатов уже слишком много, лишний убери в КПК.", "Too many chats are joined already; remove one in the pocket computer."), null); return; } Room r = new Room(); r.kind = m.kind; r.id = m.chat; r.thread = thread; r.scope = scope; r.owner = by; r.name = OsServer.clean(m.title, 40); if (m.channel) r.chat = false; if (land) r.news = false; st.rooms.add(r); dirty = true; Bot b = bot(m.kind); if (b != null) b.look(r);
        String where = land ? l(ru, "чатом страны ", "the chat of ") + War.nameOf(scope.substring(2)) : l(ru, "общим чатом сервера", "the common chat of the server"); m.back.say(m.channel ? l(ru, "Готово: новости войны будут здесь.", "Done: the news of the war will be here.") : l(ru, "Готово: этот чат связан с ", "Done: this chat is joined to ") + where + ".\n" + help(m, ru), null);
        ServerPlayer p = by.isEmpty() ? null : server.getPlayerList().getPlayer(UUID.fromString(by)); if (p != null) news(p, "Чат связан: " + r.name, "Joined: " + r.name); show();
    }

    // ------------------------------------------------------------------ what the pocket computers see of it
    private static boolean may(ServerPlayer p, Room r) { return Staff.commander(p) || r.scope.startsWith("c:") && r.scope.equals("c:" + War.side(p)) && War.role(p) >= War.OFFICER; }
    static void order(ServerPlayer p, CompoundTag t) {
        String id = p.getStringUUID(), k = t.getStringOr("k", ""); Friend f = st.friends.get(id); Bot b = bot(k); int i = t.getIntOr("i", -1); Room r = i >= 0 && i < st.rooms.size() && st.rooms.get(i).id.equals(t.getStringOr("id", "")) && may(p, st.rooms.get(i)) ? st.rooms.get(i) : null;
        switch (t.getStringOr("o", "")) {
            case "tie" -> { if (b == null || !b.on()) return; String c = issue("tie:" + id, 10); CompoundTag a = new CompoundTag(); a.putString("k", k); a.putString("code", c); a.putString("url", b.door(c, false)); a.putInt("s", 600); OsServer.tell(p, "linkcode", a); return; }
            case "code" -> { if (b == null || !b.on()) return; String s = Staff.commander(p) && !t.getBooleanOr("land", false) ? "all" : War.role(p) >= War.OFFICER && !War.side(p).isEmpty() ? "c:" + War.side(p) : ""; if (s.isEmpty()) return; String c = issue("room:" + s + "|" + id, 15); CompoundTag a = new CompoundTag(); a.putString("k", k); a.putString("code", c); a.putBoolean("room", true); a.putString("url", b.door(c, true)); a.putInt("s", 900); OsServer.tell(p, "linkcode", a); return; }
            case "untie" -> { if (f != null) untie(id, f, k); }
            case "set" -> { if (f == null) return; boolean v = t.getBooleanOr("v", false); switch (k) { case "letters" -> f.letters = v; case "alarms" -> f.alarms = v; case "country" -> f.country = v; case "always" -> f.always = v; default -> { } } dirty = true; }
            case "test" -> { if (f == null || idle()) return; boolean was = f.always; f.always = true; phone(id, f, new Line("🔔", "Проверка связи: сюда придут сообщения из игры.", "A test: messages from the game come here."), ""); f.always = was; OsServer.note(p, "Отправлено, смотри телефон", "Sent, look at your telephone"); }
            case "room" -> { if (r == null) return; switch (k) { case "chat" -> r.chat = !r.chat; case "news" -> r.news = !r.news; case "joins" -> r.joins = !r.joins; case "lang" -> r.lang = r.lang.isEmpty() ? "ru" : r.lang.equals("ru") ? "en" : ""; default -> { } } dirty = true; show(); return; }
            case "drop" -> { if (r == null) return; st.rooms.remove(r); dirty = true; show(); return; }
            default -> { }
        }
        show(p);
    }
    /** To everybody who has the program open, and the signs in the chat. */
    private static void show() { if (server != null) for (ServerPlayer p : server.getPlayerList().getPlayers()) show(p); }
    static void show(ServerPlayer p) {
        CompoundTag t = new CompoundTag(), me = new CompoundTag(); boolean boss = Staff.commander(p); Friend f = st.friends.get(p.getStringUUID());
        for (String k : new String[]{TG, DC}) { Bot b = bot(k); CompoundTag c = new CompoundTag(); c.putBoolean("set", b != null); c.putBoolean("on", b != null && b.on()); c.putString("n", b == null ? "" : b.name()); String[] w = b == null ? null : b.trouble(); if (w != null) { c.putString("ru", w[0]); c.putString("en", w[1]); } c.putString("url", k.equals(TG) ? set.telegram_invite : set.discord_invite); t.put(k, c); }
        if (f != null) { me.putString("tg", f.tgn.isEmpty() && !f.tg.isEmpty() ? "+" : f.tgn); me.putString("dc", f.dcn.isEmpty() && !f.dc.isEmpty() ? "+" : f.dcn); me.putBoolean("letters", f.letters); me.putBoolean("alarms", f.alarms); me.putBoolean("country", f.country); me.putBoolean("always", f.always); } t.put("me", me);
        ListTag l = new ListTag(); int i = 0; for (Room r : st.rooms) { int at = i++; boolean mine = r.scope.equals("c:" + War.side(p)); if (!r.scope.equals("all") && !mine && !boss) continue; CompoundTag c = new CompoundTag(); c.putInt("i", at); c.putString("k", r.kind); c.putString("n", r.name); c.putString("land", r.scope.equals("all") ? "" : War.nameOf(r.scope.substring(2))); c.putString("lang", r.lang); c.putBoolean("chat", r.chat); c.putBoolean("news", r.news); c.putBoolean("joins", r.joins); if (may(p, r)) c.putString("id", r.id); String[] w = r.trouble; if (w != null) { c.putString("ru", w[0]); c.putString("en", w[1]); } l.add(c); }
        t.put("rooms", l); t.putBoolean("boss", boss); t.putBoolean("broken", broken); t.putBoolean("lead", !War.side(p).isEmpty() && War.role(p) >= War.OFFICER); t.putString("all", String.join(",", kinds("all"))); t.putString("land", War.side(p).isEmpty() ? "" : String.join(",", kinds("c:" + War.side(p)))); OsServer.tell(p, "link", t);
    }

    // ------------------------------------------------------------------ for the console
    public static String status() {
        StringBuilder b = new StringBuilder(broken ? "monolith/bridge.json не читается: проверь кавычки и запятые\n" : ""); for (String[] k : new String[][]{{TG, "Telegram"}, {DC, "Discord"}}) { Bot x = bot(k[0]); b.append(k[1]).append(": ").append(x == null ? "нет токена в monolith/bridge.json" : x.on() ? "работает, " + x.name() : "не на связи"); if (x != null && x.trouble() != null) b.append(" (").append(x.trouble()[0]).append(')'); b.append('\n'); }
        for (Room r : st.rooms) b.append("  ").append(r.kind.equals(TG) ? "TG " : "DS ").append(r.name.isEmpty() ? r.id : r.name).append(r.scope.equals("all") ? "" : ", страна " + War.nameOf(r.scope.substring(2))).append(r.trouble == null ? "" : " (" + r.trouble[0] + ")").append('\n'); return b.append("Привязано игроков: ").append(st.friends.size()).toString();
    }
    public static String code() {
        if (idle()) return "Сначала впиши токены в monolith/bridge.json и напиши /monolith reload"; String c = issue("room:all|", 15); StringBuilder b = new StringBuilder("Код на 15 минут. Напиши в группе Telegram или в канале Discord:\n/here " + c); if (tg != null && tg.on()) b.append("\nДобавить бота в группу Telegram: ").append(tg.door(c, true)); if (dc != null && dc.on()) b.append("\nПригласить бота в Discord: ").append(dc.door(c, true)); return b.toString();
    }
    /** So that somebody from outside is not heard here any more. */
    public static String block(String name, boolean yes) {
        if (!yes) { boolean had = st.blocked.values().removeIf(v -> v.equalsIgnoreCase(name)); dirty |= had; return had ? name + " снова слышно" : "такого в списке нет" + (st.blocked.isEmpty() ? ", он пуст" : ". Сейчас не слышно: " + String.join(", ", st.blocked.values())); }
        String k = null; for (var e : CALLED.entrySet()) if (e.getValue().equalsIgnoreCase(name)) k = e.getKey(); if (k == null) return "никто с таким именем не писал из Discord или Telegram с запуска сервера"; st.blocked.put(k, CALLED.get(k)); dirty = true; return CALLED.get(k) + " больше не слышно";
    }
    private Bridge() { }
}
