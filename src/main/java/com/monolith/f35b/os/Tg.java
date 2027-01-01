package com.monolith.f35b.os;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.os.Bridge.Back;
import com.monolith.f35b.os.Bridge.In;
import com.monolith.f35b.os.Bridge.Line;
import com.monolith.f35b.os.Bridge.Room;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;

/** The bot in Telegram, by its open Bot API. It asks for news by a request that waits, so the server opens no port for it. */
final class Tg implements Bridge.Bot {
    private static final Gson G = new Gson(); private static final int LONGEST = 3900, UNDER = 1000;
    private final String token, base; private final HttpClient net; private final Post out = new Post(); private Thread ear; private volatile boolean stop, on; private volatile String name = ""; private volatile String[] trouble, lacks; private boolean lost;
    Tg(Bridge.Settings s) { token = s.telegram_token.replaceAll("[\\s\"'<>]", ""); base = s.telegram_api.trim().replaceAll("/+$", ""); net = Mail.net(s); }

    @Override public boolean on() { return on; }
    @Override public String name() { return name.isEmpty() ? "" : "@" + name; }
    @Override public String[] trouble() { return trouble != null ? trouble : lacks; }
    @Override public void begin() { if (!token.matches("\\d{5,}:[\\w-]{20,}")) { trouble = new String[]{"токен выглядит не так, как у @BotFather", "the token does not look like one from @BotFather"}; return; } out.start(); ear = new Thread(this::listen, "monolith-telegram"); ear.setDaemon(true); ear.start(); }
    @Override public void end(long ms) { stop = true; if (ear != null) ear.interrupt(); out.end(ms); try { if (out.isAlive()) out.join(ms + 300); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } on = false; out.interrupt(); net.shutdownNow(); }
    @Override public void crowd(int n) { }
    @Override public void look(Room r) { }
    @Override public String door(String code, boolean group) { return "https://t.me/" + name + (group ? "?startgroup=" + code + "&admin=delete_messages" : "?start=" + code); }

    // ------------------------------------------------------------------ asking
    static JsonObject of(Object... kv) { JsonObject o = new JsonObject(); for (int i = 0; i < kv.length; i += 2) { Object v = kv[i + 1]; if (v == null || v.equals("")) continue; if (v instanceof JsonElement e) o.add((String) kv[i], e); else if (v instanceof Number n) o.addProperty((String) kv[i], n); else if (v instanceof Boolean b) o.addProperty((String) kv[i], b); else o.addProperty((String) kv[i], v.toString()); } return o; }
    static String s(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonPrimitive() ? o.get(k).getAsString() : ""; }
    static JsonObject in(JsonObject o, String k) { return o != null && o.has(k) && o.get(k).isJsonObject() ? o.getAsJsonObject(k) : null; }
    static boolean is(JsonObject o, String k) { return s(o, k).equals("true"); }
    private JsonElement ask(String method, JsonObject body, int seconds) throws IOException, InterruptedException { return ask(method, HttpRequest.BodyPublishers.ofString(G.toJson(body)), "application/json", seconds); }
    private JsonElement ask(String method, HttpRequest.BodyPublisher body, String type, int seconds) throws IOException, InterruptedException {
        HttpResponse<String> a = net.send(HttpRequest.newBuilder(URI.create(base + "/bot" + token + "/" + method)).timeout(Duration.ofSeconds(seconds)).header("Content-Type", type).POST(body).build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)); JsonObject o;
        try { o = JsonParser.parseString(a.body()).getAsJsonObject(); } catch (RuntimeException e) { throw new IOException("not an answer of Telegram: " + a.statusCode()); } if (is(o, "ok")) return o.get("result");
        JsonObject p = in(o, "parameters"); String moved = s(p, "migrate_to_chat_id"), wait = s(p, "retry_after"); throw new Mail.Refused(o.has("error_code") ? o.get("error_code").getAsInt() : a.statusCode(), moved.isEmpty() ? s(o, "description") : "moved:" + moved, wait.isEmpty() ? 0 : Long.parseLong(wait) * 1000 + 250);
    }
    /** A request of several parts, one of them a picture. */
    static byte[] parts(String edge, JsonObject o, String field, String file, byte[] pic) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream(pic.length + 1024); for (var e : o.entrySet()) b.write(("--" + edge + "\r\nContent-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n" + (e.getValue().isJsonPrimitive() ? "" : "Content-Type: application/json\r\n") + "\r\n" + (e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : G.toJson(e.getValue())) + "\r\n").getBytes(StandardCharsets.UTF_8));
        b.write(("--" + edge + "\r\nContent-Disposition: form-data; name=\"" + field + "\"; filename=\"" + file + "\"\r\nContent-Type: " + (file.endsWith("png") ? "image/png" : "image/jpeg") + "\r\n\r\n").getBytes(StandardCharsets.UTF_8)); b.write(pic); b.write(("\r\n--" + edge + "--\r\n").getBytes(StandardCharsets.UTF_8)); return b.toByteArray();
    }
    /** A request of several parts, one of them a file of any kind. */
    static byte[] parts(String edge, JsonObject o, String field, Bridge.Out f) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream(f.data().length + 1024); for (var e : o.entrySet()) b.write(("--" + edge + "\r\nContent-Disposition: form-data; name=\"" + e.getKey() + "\"\r\n" + (e.getValue().isJsonPrimitive() ? "" : "Content-Type: application/json\r\n") + "\r\n" + (e.getValue().isJsonPrimitive() ? e.getValue().getAsString() : G.toJson(e.getValue())) + "\r\n").getBytes(StandardCharsets.UTF_8));
        b.write(("--" + edge + "\r\nContent-Disposition: form-data; name=\"" + field + "\"; filename=\"" + f.name().replaceAll("[\"\\r\\n\\\\]", "_") + "\"\r\nContent-Type: " + f.mime() + "\r\n\r\n").getBytes(StandardCharsets.UTF_8)); b.write(f.data()); b.write(("\r\n--" + edge + "--\r\n").getBytes(StandardCharsets.UTF_8)); return b.toByteArray();
    }
    static String edge() { return "monolith" + Long.toHexString(System.nanoTime()) + "x"; }
    static String file(byte[] pic) { return pic.length > 4 && (pic[0] & 255) == 0x89 ? "photo.png" : "photo.jpg"; }

    // ------------------------------------------------------------------ hearing
    private void listen() {
        long wait = 2000, next = 0;
        while (!stop) try {
            if (!on || lost && lacks != null) greet(); lost = false;
            JsonArray a = ask("getUpdates", of("offset", next, "timeout", 50, "allowed_updates", JsonParser.parseString("[\"message\",\"channel_post\"]")), 65).getAsJsonArray(); wait = 2000; if (trouble != null) { trouble = null; Bridge.touch(); }
            for (JsonElement e : a) { JsonObject u = e.getAsJsonObject(); next = Math.max(next, u.get("update_id").getAsLong() + 1); try { hear(u); } catch (IOException | RuntimeException x) { System.err.println("[monolith_f35b] telegram: " + x.getClass().getSimpleName()); } }
        } catch (Mail.Refused e) {
            if (stop) return; if (e.code == 401 || e.code == 404) { on = false; trouble("токен не подходит, возьми новый у @BotFather", "the token is refused, take a new one from @BotFather"); System.err.println("[monolith_f35b] telegram: " + trouble[1]); return; }
            if (e.code == 409 && e.why.contains("webhook")) { try { ask("deleteWebhook", new JsonObject(), 15); } catch (IOException x) { nap(5000); } catch (InterruptedException x) { return; } continue; }
            if (e.code == 409) trouble("этот бот уже запущен в другом месте", "this bot is already running somewhere else"); if (!nap(Math.max(e.wait, e.code == 409 ? 12_000 : wait))) return; wait = Math.min(60_000, wait * 2);
        } catch (IOException e) {
            lost = true; if (stop) return; if (wait >= 4000 || !on) trouble("нет связи с Telegram: проверь, пускает ли туда хостинг", "Telegram cannot be reached: does the hosting let it through?"); if (!nap(wait)) return; wait = Math.min(60_000, wait * 2);
        } catch (InterruptedException e) { return; } catch (RuntimeException e) { System.err.println("[monolith_f35b] telegram: " + e.getClass().getSimpleName()); if (!nap(10_000)) return; }
    }
    private void trouble(String ru, String en) { String[] w = trouble; trouble = new String[]{ru, en}; if (w == null || !w[0].equals(ru)) Bridge.touch(); }
    private static boolean nap(long ms) { try { Thread.sleep(ms); return true; } catch (InterruptedException e) { return false; } }
    private void greet() throws IOException, InterruptedException {
        JsonObject me = ask("getMe", new JsonObject(), 20).getAsJsonObject(); name = s(me, "username");
        if (!is(me, "can_read_all_group_messages")) try { ask("setMySettings", of("can_read_all_group_messages", true), 15); } catch (Mail.Refused e) { /* then it hears a group only as an administrator of it, and the guide says so */ }
        for (String[] l : new String[][]{{"", "Who is playing", "The map of the war", "Countries and fighters", "Write to a player", "Write to your country", "Untie the game"}, {"ru", "Кто в игре", "Карта войны", "Страны и бойцы", "Написать игроку", "Написать в чат страны", "Отвязать игру"}}) try {
            JsonArray c = new JsonArray(); String[] n = {"online", "front", "top", "msg", "c", "unlink"}; for (int i = 0; i < n.length; i++) c.add(of("command", n[i], "description", l[i + 1])); ask("setMyCommands", of("commands", c, "language_code", l[0]), 15);
        } catch (Mail.Refused ignored) { }
        JsonObject gate = in(me, "monolith"); lacks = gate == null || !s(gate, "files").isEmpty() ? null : new String[]{"бот общего чата не носит музыку, видео и голосовые: запусти svyaz.sh на сервере сайта", "the bot of the common chat carries no songs, films or voices: run svyaz.sh on the server of the site"};          // a bot that stands in for Telegram says what it can do
        on = true; trouble = null; System.out.println("[monolith_f35b] Telegram: @" + name); Bridge.touch();
    }
    private void hear(JsonObject u) throws IOException, InterruptedException {
        JsonObject m = in(u, "message"); if (m == null) m = in(u, "channel_post"); if (m == null) return; JsonObject chat = in(m, "chat"), from = in(m, "from"), as = in(m, "sender_chat"); String id = s(chat, "id"), type = s(chat, "type"); if (!s(m, "migrate_to_chat_id").isEmpty()) { Bridge.moved(Bridge.TG, id, s(m, "migrate_to_chat_id")); return; }
        if (from == null && as == null || as == null && is(from, "is_bot")) return; boolean direct = type.equals("private"), channel = type.equals("channel"); long age = System.currentTimeMillis() / 1000 - (m.has("date") ? m.get("date").getAsLong() : 0); if (age > 180 && !direct) return;      // what was said while the server was down is over; letters are not
        String who = s(as != null ? as : from, "id"), by = as != null ? s(as, "title") : (s(from, "first_name") + " " + s(from, "last_name")).strip(), thread = is(m, "is_topic_message") ? s(m, "message_thread_id") : "", text = m.has("text") ? s(m, "text") : s(m, "caption"), num = s(m, "message_id"); JsonObject re = in(m, "reply_to_message");
        if (text.startsWith("/")) { int e = 0; while (e < text.length() && !Character.isWhitespace(text.charAt(e))) e++; int at = text.indexOf('@'); if (at > 0 && at < e) { if (!text.substring(at + 1, e).equalsIgnoreCase(name)) return; text = text.substring(0, at) + text.substring(e); } }
        JsonObject tune = tune(m); boolean wanted = Bridge.wanted(Bridge.TG, id, thread, direct, who); Bridge.Motion moves = wanted ? moves(m) : null; Bridge.File file = wanted && moves == null ? sent(m, num) : null;
        if (tune != null && direct && Bridge.mayMusic(who) != null) music(tune, who, id, thread, num, m.has("caption") ? s(m, "caption") : "");      // an operator's song goes on the air as before, and into his own files besides, like anybody's
        byte[] pic = null; String thing = file != null || moves != null ? "" : thing(m); JsonObject shot = shot(m); if (shot != null) { if (wanted) pic = photo(shot); if (pic == null) thing = "[фото]"; } if (!thing.isEmpty()) text = text.isEmpty() ? thing : thing + " " + text; if (text.isBlank() && pic == null && file == null && moves == null) return;
        String ans = re == null ? "" : s(re, "message_id"); Bridge.hear(new In(Bridge.TG, id, thread, direct ? "" : s(chat, "title"), direct, channel, who, by, s(from, "language_code").toLowerCase(Locale.ROOT).split("-")[0], text, pic, file, ans, new Back() {
            @Override public void say(String t, byte[] png) { out.put("a:" + id, new Answer(id, thread, num, t, png)); }
            @Override public void ok() { JsonArray r = new JsonArray(); r.add(of("type", "emoji", "emoji", "👍")); out.put("a:" + id, new Raw("setMessageReaction", of("chat_id", id, "message_id", Long.parseLong(num), "reaction", r))); }
            @Override public void forget() { out.put("a:" + id, new Raw("deleteMessage", of("chat_id", id, "message_id", Long.parseLong(num)))); }
        }, moves));
    }
    /** The last of them as they move in the game: the same few go round all day. */
    private final java.util.Map<String, Moving> drawn = new java.util.LinkedHashMap<>(16, .75f, true) { @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, Moving> e) { return size() > 60; } };
    /** A sticker or a GIF. A drawing in curves cannot be drawn here: what it begins with comes instead, and sways a little. */
    private Bridge.Motion moves(JsonObject m) throws InterruptedException {
        JsonObject k = in(m, "sticker"), a = in(m, "animation"), d = in(m, "document"); if (k == null && a == null && d != null && s(d, "mime_type").equals("image/gif")) a = d; JsonObject f = k != null ? k : a; if (f == null || s(f, "file_id").isEmpty() || f.has("file_size") && f.get("file_size").getAsLong() > 12L << 20) return null;
        boolean curves = k != null && is(k, "is_animated"); JsonObject small = curves ? in(k, "thumbnail") : f; if (small == null) return null; String id = s(f, "file_unique_id"), ref = s(small, "file_id"); if (id.isEmpty()) id = s(f, "file_id");
        try { Moving v = drawn.get(id); if (v == null) { byte[] raw = file(ref, 12L << 20); Bridge.have("tg:" + ref, raw); v = Moving.of(raw, k != null, curves); if (v != null) drawn.put(id, v); } return v == null ? null : new Bridge.Motion(v, "tg:" + s(f, "file_id"), k != null ? s(k, "emoji") : ""); } catch (IOException | RuntimeException e) { return null; }
    }
    /** What cannot be shown in the pocket computer is at least named. */
    private static String thing(JsonObject m) { if (m.has("sticker")) return s(in(m, "sticker"), "emoji") + " [стикер]"; for (String[] w : new String[][]{{"voice", "[голосовое]"}, {"video_note", "[видеосообщение]"}, {"animation", "[гифка]"}, {"video", "[видео]"}, {"audio", "[музыка]"}, {"location", "[место на карте]"}, {"poll", "[опрос]"}, {"contact", "[контакт]"}}) if (m.has(w[0])) return w[1]; JsonObject d = in(m, "document"); return d != null && !s(d, "mime_type").startsWith("image/") ? "[файл " + s(d, "file_name") + "]" : ""; }
    private static final String SONG = "(?i).*\\.(mp3|ogg|oga|opus|wav|m4a|aac|flac|wma|aiff?)", FILM = "(?i).*\\.(mp4|m4v|mov|mkv|webm|avi|3gp)";
    /** A song or a film that came with the message. It stays where it is until somebody in the game presses Download. */
    private static Bridge.File sent(JsonObject m, String num) {
        for (String k : new String[]{"audio", "voice", "video", "animation", "video_note", "document"}) {
            JsonObject f = in(m, k); if (f == null) continue; String mime = s(f, "mime_type"), name = s(f, "file_name");
            String kind = k.equals("voice") ? "voice" : k.equals("audio") ? "music" : !k.equals("document") ? "video" : mime.startsWith("audio/") || name.matches(SONG) ? "music" : mime.startsWith("video/") || name.matches(FILM) ? "video" : null;
            if (kind == null || s(f, "file_id").isEmpty()) return null;
            if (name.isEmpty()) {
                String t = (s(f, "performer") + " " + s(f, "title")).strip(), end = !kind.equals("video") ? mime.contains("ogg") ? ".ogg" : mime.contains("wav") ? ".wav" : mime.contains("mp4") || mime.contains("m4a") || mime.contains("aac") ? ".m4a" : mime.contains("flac") ? ".flac" : ".mp3" : mime.contains("webm") ? ".webm" : mime.contains("quicktime") ? ".mov" : mime.contains("matroska") ? ".mkv" : ".mp4";
                name = (t.isEmpty() ? (k.equals("voice") ? "voice " : kind.equals("music") ? "track " : "video ") + num : t) + end;
            }
            name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(); int dot = name.lastIndexOf('.'); if (name.length() > 90) name = name.substring(0, 80) + (dot > 80 ? name.substring(dot) : "");
            return new Bridge.File(kind, name, f.has("file_size") ? f.get("file_size").getAsLong() : 0, "tg:" + s(f, "file_id"), f.has("duration") && f.get("duration").isJsonPrimitive() ? f.get("duration").getAsInt() : 0);
        }
        return null;
    }
    @Override public byte[] file(String ref, long most) throws IOException, InterruptedException {
        JsonObject f; try { f = ask("getFile", of("file_id", ref), 20).getAsJsonObject(); } catch (Mail.Refused e) { throw new IOException(String.valueOf(e.getMessage()).contains("too big") ? "big" : "gone"); }
        String p = s(f, "file_path"); if (f.has("file_size") && f.get("file_size").getAsLong() > most) throw new IOException("big"); if (p.isEmpty()) throw new IOException("gone");
        HttpResponse<byte[]> a = net.send(HttpRequest.newBuilder(URI.create(base + "/file/bot" + token + "/" + p)).timeout(Duration.ofSeconds(180)).build(), HttpResponse.BodyHandlers.ofByteArray());
        if (a.statusCode() != 200) throw new IOException("net"); if (a.body().length > most) throw new IOException("big"); return a.body();
    }
    /** A sound file: sent as music, or as a file whose name says so. */
    private static JsonObject tune(JsonObject m) { JsonObject a = in(m, "audio"); if (a != null) return a; JsonObject d = in(m, "document"); return d != null && (s(d, "mime_type").startsWith("audio/") || s(d, "file_name").matches(Media.SOUND)) ? d : null; }
    /** A song sent to the bot goes into a folder of the radio: the station is named by the caption, or it is "Telegram". */
    private void music(JsonObject f, String who, String chat, String thread, String num, String caption) throws InterruptedException {
        String name = Bridge.mayMusic(who), say;
        if (name == null) say = "Музыку на радио через бота ставят операторы сервера, привязавшие Telegram к игре. / Music goes on the radio from operators of the server who have tied Telegram to the game.";
        else try {
            long size = f.has("file_size") ? f.get("file_size").getAsLong() : 0; String file = s(f, "file_name"), title = (s(f, "performer") + " " + s(f, "title")).strip();
            if (file.isEmpty()) file = (title.isEmpty() ? "track " + num : title) + (s(f, "mime_type").contains("ogg") ? ".ogg" : s(f, "mime_type").contains("wav") ? ".wav" : ".mp3");
            file = file.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(); if (file.length() > 90) file = file.substring(0, 80) + file.substring(file.lastIndexOf('.'));
            String station = caption.lines().findFirst().orElse("").replaceAll("[\\\\/:*?\"<>|.\\p{Cntrl}]", " ").strip(); if (station.isEmpty() || station.length() > 40) station = "Telegram";
            if (!file.matches(Media.SOUND)) say = "Нужен файл mp3, ogg или wav. / The file has to be mp3, ogg or wav.";
            else if (size > 20_000_000) say = "Файл больше 20 МБ: таких Telegram ботам не отдаёт. Положи его в папку monolith/radio на сервере. / Over 20 MB: Telegram does not give such files to bots. Put it into monolith/radio on the server.";
            else {
                String p = s(ask("getFile", of("file_id", s(f, "file_id")), 15).getAsJsonObject(), "file_path");
                HttpResponse<byte[]> a = net.send(HttpRequest.newBuilder(URI.create(base + "/file/bot" + token + "/" + p)).timeout(Duration.ofSeconds(90)).build(), HttpResponse.BodyHandlers.ofByteArray());
                if (a.statusCode() != 200 || a.body().length > 24_000_000 || Media.millis(a.body()) < 500) say = "Не получилось прочитать этот файл как музыку. / This file cannot be read as music.";
                else {
                    java.nio.file.Path dir = Media.place(Media.radio(), station), to = Media.place(dir, file); java.nio.file.Files.createDirectories(dir); java.nio.file.Files.write(to, a.body());
                    System.out.println("[monolith_f35b] radio: " + name + " has put \"" + file + "\" on " + station);
                    say = "На радио: «" + Media.title(to) + "», станция «" + station + "». В игре появится, когда кто-нибудь откроет «Радио». Подпись к файлу задаёт станцию. / On the air: \"" + Media.title(to) + "\", station \"" + station + "\".";
                }
            }
        } catch (IOException | RuntimeException e) { say = "Не вышло забрать файл у Telegram, попробуй ещё раз. / Could not fetch the file from Telegram, try again."; }
        out.put("a:" + chat, new Answer(chat, thread, num, say, null));
    }
    private static JsonObject shot(JsonObject m) { if (m.has("photo") && m.get("photo").isJsonArray()) { JsonObject best = null; for (JsonElement e : m.getAsJsonArray("photo")) { JsonObject o = e.getAsJsonObject(); if (best == null || Math.max(o.get("width").getAsInt(), o.get("height").getAsInt()) <= 1280) best = o; } return best; } JsonObject d = in(m, "document"); return d != null && s(d, "mime_type").startsWith("image/") && d.has("file_size") && d.get("file_size").getAsLong() < 8_000_000 ? d : null; }
    private byte[] photo(JsonObject f) throws InterruptedException {
        try { String p = s(ask("getFile", of("file_id", s(f, "file_id")), 15).getAsJsonObject(), "file_path"); HttpResponse<byte[]> a = net.send(HttpRequest.newBuilder(URI.create(base + "/file/bot" + token + "/" + p)).timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofByteArray()); return a.statusCode() == 200 && a.body().length < 12_000_000 ? Bridge.small(a.body()) : null; } catch (IOException | RuntimeException e) { return null; }
    }

    // ------------------------------------------------------------------ speaking
    private static final class Said extends Mail.Job { final Room room; final Line line; Said(Room r, Line l) { room = r; line = l; } }
    private static final class Told extends Mail.Job { final String who, lang, about; final Line line; Told(String w, String g, Line l, String a) { who = w; lang = g; line = l; about = a; } }
    private static final class Answer extends Mail.Job { final String chat, thread, to, text; final byte[] png; Answer(String c, String h, String n, String t, byte[] p) { chat = c; thread = h; to = n; text = t; png = p; } }
    private static final class Raw extends Mail.Job { final String method; final JsonObject body; Raw(String m, JsonObject b) { method = m; body = b; } }
    @Override public void say(Room r, Line l) { out.put(r.id, new Said(r, l)); }
    @Override public void tell(String who, String lang, Line l, String about) { out.put(who, new Told(who, lang, l, about)); }

    private final class Post extends Mail {
        Post() { super("monolith-telegram-out"); }
        @Override
        Sent send(List<Job> q) throws IOException, InterruptedException {
            if (!on) throw new Refused(503, "not yet", 1500);
            switch (q.get(0)) {
                case Raw r -> { try { ask(r.method, r.body, 15); } catch (Refused e) { if (e.wait > 0) throw e; } return new Sent(1, 40); }          // a thumb up more or less
                case Answer a -> { JsonObject o = of("chat_id", a.chat, "message_thread_id", a.thread.isEmpty() ? null : Long.parseLong(a.thread), "reply_parameters", of("message_id", Long.parseLong(a.to), "allow_sending_without_reply", true)); send(o, a.text, null, a.png); return new Sent(1, 400); }
                case Told t -> { StringBuilder b = new StringBuilder(); JsonArray e = new JsonArray(); write(t.line, t.lang, b, e); JsonObject m = t.line.file != null ? carry(of("chat_id", t.who), b.toString(), e, t.line.file) : send(of("chat_id", t.who), b.toString(), e, t.line.pic); Bridge.about(Bridge.TG, t.who, s(m, "message_id"), t.about); return new Sent(1, 1050); }
                case Said w -> {
                    Room r = w.room; StringBuilder b = new StringBuilder(); JsonArray e = new JsonArray(); int n = 0; byte[] pic = null; Bridge.Out file = null;
                    for (Job j : q) { if (!(j instanceof Said x) || x.room != r || n > 0 && (x.line.pic != null || x.line.file != null || b.length() > 2400)) break; if (n++ > 0) b.append('\n'); write(x.line, r.lang, b, e); if (x.line.file != null) { file = x.line.file; break; } if (x.line.pic != null) { pic = x.line.pic; break; } }          // what has gathered goes out as one
                    JsonObject to = of("chat_id", r.id, "message_thread_id", r.thread.isEmpty() ? null : Long.parseLong(r.thread)); if (file != null) carry(to, b.toString(), e, file); else send(to, b.toString(), e, pic); if (r.trouble != null) { r.trouble = null; Bridge.touch(); } return new Sent(n, r.id.startsWith("-") ? 3100 : 1050);
                }
                default -> { return new Sent(1, 0); }
            }
        }
        /** "Name: words", the name in bold, below them what was said at first. Telegram counts in the same units as Java. */
        private void write(Line l, String lang, StringBuilder b, JsonArray e) {
            String[] w = l.in(lang); if (!l.sign.isEmpty()) b.append(l.sign).append(' '); if (!l.by.isEmpty()) { e.add(of("type", "bold", "offset", b.length(), "length", l.by.length())); b.append(l.by).append(w[0].isEmpty() ? "" : ": "); } b.append(w[0]); if (!w[1].isEmpty()) { b.append('\n'); e.add(of("type", "italic", "offset", b.length(), "length", w[1].length())); b.append(w[1]); }
        }
        /** With a file: a voice is a voice there, a song a song, a film plays where it stands; what Telegram would not know how to show goes as a document. When it takes none of it, the words go alone. */
        private JsonObject carry(JsonObject o, String text, JsonArray e, Bridge.Out f) throws IOException, InterruptedException {
            if (f.kind().equals("sticker") && f.data() != null && f.name().matches(".*\\.(webp|webm|tgs)")) {          // a sticker carries no words: whose it is goes before it
                JsonObject said = send(o.deepCopy(), text.isEmpty() ? f.mark() : text, e, null), c = o.deepCopy(); String at = s(said, "message_id"), edge = edge(); if (!at.isEmpty()) c.add("reply_parameters", of("message_id", Long.parseLong(at), "allow_sending_without_reply", true));
                try { ask("sendSticker", HttpRequest.BodyPublishers.ofByteArray(parts(edge, c, "sticker", f)), "multipart/form-data; boundary=" + edge, 60); } catch (Refused x) { if (x.code != 400 && x.code != 413) throw x; } return said;
            }
            if ((f.kind().equals("gif") || f.kind().equals("sticker") && f.name().endsWith(".gif")) && f.data() != null) {
                JsonObject c = o.deepCopy(); String cap = text.length() > UNDER ? text.substring(0, UNDER) + "…" : text, edge = edge(); c.addProperty("caption", cap); if (e != null && !e.isEmpty() && text.length() <= UNDER) c.add("caption_entities", e);
                try { return taken(ask("sendAnimation", HttpRequest.BodyPublishers.ofByteArray(parts(edge, c, "animation", f)), "multipart/form-data; boundary=" + edge, 120)); } catch (Refused x) { if (x.wait > 0 || x.code != 400 && x.code != 413 || x.why.startsWith("moved:")) throw x; }
            }
            if (f.kind().equals("sticker") && f.data() != null) return send(o, text, e, f.data());          // no tool here that makes a sticker of it: a picture, then
            String n = f.name().toLowerCase(Locale.ROOT); boolean film = f.kind().equals("video") && n.endsWith(".mp4"), voice = f.kind().equals("voice") && n.endsWith(".ogg"), song = f.kind().equals("music") && n.endsWith(".mp3"); String field = film ? "video" : voice ? "voice" : song ? "audio" : "document", how = film ? "sendVideo" : voice ? "sendVoice" : song ? "sendAudio" : "sendDocument";
            JsonObject c = o.deepCopy(); String cap = text.length() > UNDER ? text.substring(0, UNDER) + "…" : text; c.addProperty("caption", cap); if (e != null && !e.isEmpty() && text.length() <= UNDER) c.add("caption_entities", e); if (film) c.addProperty("supports_streaming", true); if (f.secs() > 0 && !field.equals("document")) c.addProperty("duration", f.secs());
            if (f.data() != null && f.data().length <= 49 << 20) try { String edge = edge(); return taken(ask(how, HttpRequest.BodyPublishers.ofByteArray(parts(edge, c, field, f)), "multipart/form-data; boundary=" + edge, 240)); } catch (Refused x) { if (x.wait > 0 || x.code != 400 && x.code != 413 || x.why.startsWith("moved:")) throw x; }
            return send(o, text + (text.isEmpty() || text.endsWith(": ") ? "" : "\n") + f.mark(), e, null);
        }
        /** A bot that stands in for Telegram may know words and pictures only: it says yes to a file and shows nobody anything. Then it goes by its name, as any other refusal. */
        private static JsonObject taken(JsonElement e) throws Refused { if (e != null && e.isJsonObject()) return e.getAsJsonObject(); throw new Refused(400, "a file is not carried there", 0); }
        private JsonObject send(JsonObject o, String text, JsonArray e, byte[] pic) throws IOException, InterruptedException {
            int most = pic == null ? LONGEST : UNDER; if (text.length() > most) { text = text.substring(0, most) + "…"; JsonArray k = new JsonArray(); if (e != null) for (JsonElement x : e) { JsonObject y = x.getAsJsonObject(); if (y.get("offset").getAsInt() + y.get("length").getAsInt() <= most) k.add(y); } e = k; }
            if (pic == null) { o.addProperty("text", text); if (e != null && !e.isEmpty()) o.add("entities", e); o.add("link_preview_options", of("is_disabled", true)); return ask("sendMessage", o, 20).getAsJsonObject(); }
            o.addProperty("caption", text); if (e != null && !e.isEmpty()) o.add("caption_entities", e); String edge = edge(); return ask("sendPhoto", HttpRequest.BodyPublishers.ofByteArray(parts(edge, o, "photo", file(pic), pic)), "multipart/form-data; boundary=" + edge, 40).getAsJsonObject();
        }
        @Override
        int refused(List<Job> q, Refused e) {
            Job j = q.get(0); String y = e.why.toLowerCase(Locale.ROOT);
            if (e.why.startsWith("moved:") && j instanceof Said s) { Bridge.moved(Bridge.TG, s.room.id, e.why.substring(6)); for (Job x : q) if (x instanceof Said k) put(e.why.substring(6), new Said(k.room, k.line)); return q.size(); }
            if (j instanceof Told t) { if (e.code == 403 || y.contains("chat not found") || y.contains("deactivated")) { Bridge.refused(Bridge.TG, t.who); return q.size(); } return 1; }
            if (j instanceof Said s) { boolean out = e.code == 403 || y.contains("chat not found"); s.room.trouble = out ? new String[]{"бота нет в этом чате или ему нельзя писать", "the bot is not in this chat or may not write"} : y.contains("thread") || y.contains("topic") ? new String[]{"тема закрыта или удалена", "the topic is closed or gone"} : new String[]{e.why, e.why}; Bridge.touch(); return out ? q.size() : 1; } return 1;
        }
    }
}
