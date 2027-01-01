package com.monolith.f35b.os;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.monolith.f35b.os.Bridge.Back;
import com.monolith.f35b.os.Bridge.In;
import com.monolith.f35b.os.Bridge.Line;
import com.monolith.f35b.os.Bridge.Room;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/** The bot in Discord: hears by the gateway, a connection it opens itself, and speaks by ordinary requests; a player's words come out under his own name by a webhook. */
final class Dc implements Bridge.Bot {
    private static final Gson G = new Gson(); private static final String AGENT = "DiscordBot (https://github.com/MASTERRIPTOP/deerteepkir, 5.5.0)";
    /** Messages in channels, private ones, and the words in them. */
    private static final int PLAIN = 1 << 9 | 1 << 12, WORDS = 1 << 15;
    /** See, write, write in threads, react, embed, attach, read back, and make a webhook. */
    private static final long MAY = 1L << 10 | 1L << 11 | 1L << 38 | 1L << 6 | 1L << 14 | 1L << 15 | 1L << 16 | 1L << 29;
    private final String token, api, avatar; private final HttpClient net; private final Post out = new Post(); private Thread ear; private volatile boolean stop, on; private volatile String name = "", app = "", me = ""; private volatile String[] trouble; private volatile int crowd = -1; private final Map<String, String> doors = new ConcurrentHashMap<>();
    Dc(Bridge.Settings s) { token = s.discord_token.replaceAll("[\\s\"'<>]", "").replaceFirst("^Bot", ""); api = s.discord_api.trim().replaceAll("/+$", ""); avatar = s.avatar.trim(); net = Mail.net(s); var home = java.util.regex.Pattern.compile("(https?://(?:127\\.0\\.0\\.1|localhost)(?::\\d+)?)(?:/.*)?").matcher(api); cdn = home.matches() ? home.group(1) : "https://media.discordapp.net"; }

    @Override public boolean on() { return on; }
    @Override public String name() { return name; }
    @Override public String[] trouble() { return trouble; }
    @Override public void begin() { if (!token.matches("[\\w.-]{40,}")) { trouble = new String[]{"токен выглядит не так, как на странице Bot", "the token does not look like the one on the Bot page"}; return; } out.start(); ear = new Thread(this::listen, "monolith-discord"); ear.setDaemon(true); ear.start(); }
    @Override public void end(long ms) { out.end(ms); try { if (out.isAlive()) out.join(ms + 300); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } stop = true; on = false; if (ear != null) { ear.interrupt(); try { ear.join(600); } catch (InterruptedException e) { Thread.currentThread().interrupt(); } } out.interrupt(); net.shutdownNow(); }
    @Override public void crowd(int n) { crowd = n; }
    @Override public String door(String code, boolean group) { return group ? "https://discord.com/oauth2/authorize?client_id=" + app + "&scope=bot&permissions=" + MAY : ""; }
    private static String s(JsonObject o, String k) { return Tg.s(o, k); }
    private static JsonObject in(JsonObject o, String k) { return Tg.in(o, k); }
    private static JsonObject of(Object... kv) { return Tg.of(kv); }

    // ------------------------------------------------------------------ asking
    /** Says how long the place it wrote to wants to rest now. */
    private record Reply(JsonElement body, long rest) { }
    private HttpRequest.Builder to(String path, boolean mine) { HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(api + path)).timeout(Duration.ofSeconds(25)).header("User-Agent", AGENT); return mine ? b.header("Authorization", "Bot " + token) : b; }
    private Reply rest(String how, String path, JsonElement body, byte[] pic, boolean mine) throws IOException, InterruptedException { return rest(how, path, body, pic, null, mine); }
    private Reply rest(String how, String path, JsonElement body, byte[] pic, Bridge.Out file, boolean mine) throws IOException, InterruptedException {
        HttpRequest.Builder b = to(path, mine); if (file != null) { String edge = Tg.edge(); b.timeout(Duration.ofSeconds(240)).header("Content-Type", "multipart/form-data; boundary=" + edge).method(how, HttpRequest.BodyPublishers.ofByteArray(Tg.parts(edge, of("payload_json", G.toJson(body)), "files[0]", file))); } else
        if (pic != null) { String edge = Tg.edge(); b.header("Content-Type", "multipart/form-data; boundary=" + edge).method(how, HttpRequest.BodyPublishers.ofByteArray(Tg.parts(edge, of("payload_json", G.toJson(body)), "files[0]", Tg.file(pic), pic))); }
        else if (body != null) b.header("Content-Type", "application/json").method(how, HttpRequest.BodyPublishers.ofString(G.toJson(body))); else b.method(how, HttpRequest.BodyPublishers.noBody());
        HttpResponse<String> a = net.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)); int c = a.statusCode(); long rest = a.headers().firstValue("x-ratelimit-remaining").orElse("1").equals("0") ? seconds(a.headers().firstValue("x-ratelimit-reset-after").orElse("1")) : 0;
        if (c >= 200 && c < 300) return new Reply(a.body().isBlank() ? JsonNull.INSTANCE : JsonParser.parseString(a.body()), rest); JsonObject o = null; try { o = JsonParser.parseString(a.body()).getAsJsonObject(); } catch (RuntimeException ignored) { } if (o == null && c != 429 && c != 401 && c < 500) throw new IOException("not an answer of Discord: " + c);
        throw new Mail.Refused(c, s(o, "code") + " " + s(o, "message"), c == 429 ? Math.max(300, seconds(s(o, "retry_after"))) : 0);
    }
    private static long seconds(String v) { try { return (long) (Double.parseDouble(v) * 1000) + 60; } catch (NumberFormatException e) { return 1000; } }

    // ------------------------------------------------------------------ hearing
    private final class Ear implements WebSocket.Listener {
        private final StringBuilder part = new StringBuilder(); final ConcurrentLinkedQueue<JsonObject> in = new ConcurrentLinkedQueue<>(); volatile int closed;
        @Override public CompletionStage<?> onText(WebSocket w, CharSequence d, boolean last) { part.append(d); if (last) { String t = part.toString(); part.setLength(0); try { in.add(JsonParser.parseString(t).getAsJsonObject()); } catch (RuntimeException ignored) { } wake(); } w.request(1); return null; }
        @Override public CompletionStage<?> onClose(WebSocket w, int code, String why) { closed = code == 0 ? 1005 : code; wake(); return null; }
        @Override public void onError(WebSocket w, Throwable e) { closed = 1006; wake(); }
    }
    private final Object bell = new Object(); private void wake() { synchronized (bell) { bell.notifyAll(); } }
    private void listen() {
        String session = "", back = "", gate = ""; long seq = -1, wait = 2000; int wants = PLAIN | WORDS;
        while (!stop) {
            WebSocket w = null; Ear e = new Ear(); boolean good = false;
            try {
                if (gate.isEmpty()) gate = s(rest("GET", "/gateway/bot", null, null, true).body.getAsJsonObject(), "url"); String at = session.isEmpty() || back.isEmpty() ? gate : back;
                w = net.newWebSocketBuilder().connectTimeout(Duration.ofSeconds(15)).buildAsync(URI.create(at.replaceAll("/+$", "") + "/?v=10&encoding=json"), e).get(20, TimeUnit.SECONDS);
                long every = 0, beat = 0, shown = 0; boolean heard = true; int crowded = -1;
                while (!stop && e.closed == 0) {
                    JsonObject m = e.in.poll(); long now = System.currentTimeMillis();
                    if (m == null) {
                        if (every > 0 && now >= beat) { if (!heard) break; heard = false; send(w, 1, seq < 0 ? JsonNull.INSTANCE : new com.google.gson.JsonPrimitive(seq)); beat = now + every; }
                        if (on && crowd >= 0 && crowd != crowded && now - shown > 15_000) { crowded = crowd; shown = now; send(w, 3, presence(crowded)); }
                        synchronized (bell) { if (e.in.isEmpty() && e.closed == 0) bell.wait(every > 0 ? Math.max(5, Math.min(1000, beat - now)) : 1000); } if (every == 0 && System.currentTimeMillis() - now > 60_000) break; continue;
                    }
                    if (m.has("s") && !m.get("s").isJsonNull()) seq = m.get("s").getAsLong(); int op = m.has("op") ? m.get("op").getAsInt() : -1; JsonObject d = in(m, "d");
                    if (op == 10) { every = d.get("heartbeat_interval").getAsLong(); beat = now + (long) (every * ThreadLocalRandom.current().nextDouble()); if (session.isEmpty()) send(w, 2, of("token", token, "intents", wants, "properties", of("os", "linux", "browser", "monolith", "device", "monolith"))); else send(w, 6, of("token", token, "session_id", session, "seq", seq)); }
                    else if (op == 11) heard = true; else if (op == 1) { send(w, 1, seq < 0 ? JsonNull.INSTANCE : new com.google.gson.JsonPrimitive(seq)); }
                    else if (op == 7) break; else if (op == 9) { if (!Tg.is(m, "d")) { session = ""; seq = -1; } if (!nap(1000 + ThreadLocalRandom.current().nextInt(4000))) return; break; }
                    else if (op == 0) {
                        String t = s(m, "t"); good = true; wait = 2000;
                        if (t.equals("READY")) { session = s(d, "session_id"); back = s(d, "resume_gateway_url"); me = s(in(d, "user"), "id"); name = s(in(d, "user"), "username"); app = s(in(d, "application"), "id"); if (app.isEmpty()) app = me; on = true; trouble = (wants & WORDS) != 0 ? null : new String[]{"включи Message Content Intent на странице Bot, иначе не видно, что пишут", "switch Message Content Intent on, on the Bot page, or nothing written is seen"}; crowded = -1; shown = 0; System.out.println("[monolith_f35b] Discord: " + name); out.put("commands", new Commands()); Bridge.touch(); }
                        else if (t.equals("RESUMED")) { on = true; if ((wants & WORDS) != 0 && trouble != null) { trouble = null; Bridge.touch(); } }
                        else try { if (t.equals("MESSAGE_CREATE")) message(d); else if (t.equals("INTERACTION_CREATE")) command(d); } catch (RuntimeException x) { System.err.println("[monolith_f35b] discord: " + x.getClass().getSimpleName()); }
                    }
                }
                int c = e.closed; if (stop) return;
                if (c == 4004) { fatal("токен не подходит, возьми новый на странице Bot", "the token is refused, take a new one on the Bot page"); return; } if (c == 4014 || c == 4013) { if ((wants & WORDS) == 0) { fatal("Discord не принимает этого бота", "Discord does not take this bot"); return; } wants = PLAIN; session = ""; seq = -1; continue; }
                if (c == 4007 || c == 4009 || c == 1000 || c == 1001) { session = ""; seq = -1; } if (c >= 4010 && c <= 4012) { fatal("Discord отказал: " + c, "Discord refused: " + c); return; }
            } catch (Mail.Refused x) { if (x.code == 401) { fatal("токен не подходит, возьми новый на странице Bot", "the token is refused, take a new one on the Bot page"); return; } wait = Math.max(wait, x.wait); }
            catch (InterruptedException x) { return; }
            catch (IOException | java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException | RuntimeException x) { if (wait >= 4000 || !on) trouble("нет связи с Discord: проверь, пускает ли туда хостинг", "Discord cannot be reached: does the hosting let it through?"); gate = ""; }
            finally { if (w != null) { if (stop) try { w.sendClose(1000, "").get(400, TimeUnit.MILLISECONDS); } catch (InterruptedException | java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException | RuntimeException ignored) { } w.abort(); } }
            if (!nap(good ? 1000 : wait)) return; if (!good) wait = Math.min(60_000, wait * 2);
        }
    }
    private void send(WebSocket w, int op, JsonElement d) throws InterruptedException, java.util.concurrent.ExecutionException, java.util.concurrent.TimeoutException { JsonObject o = new JsonObject(); o.addProperty("op", op); o.add("d", d); com.google.gson.Gson g = new com.google.gson.GsonBuilder().serializeNulls().create(); w.sendText(g.toJson(o), true).get(10, TimeUnit.SECONDS); }
    private static JsonObject presence(int n) { JsonArray a = new JsonArray(); a.add(of("name", "MONOLITH", "type", 4, "state", "В игре: " + n)); JsonObject o = of("activities", a, "status", "online", "afk", false); o.add("since", JsonNull.INSTANCE); return o; }
    private void fatal(String ru, String en) { on = false; trouble(ru, en); System.err.println("[monolith_f35b] discord: " + en); }
    private void trouble(String ru, String en) { String[] w = trouble; trouble = new String[]{ru, en}; if (w == null || !w[0].equals(ru)) Bridge.touch(); }
    private static boolean nap(long ms) { try { Thread.sleep(ms); return true; } catch (InterruptedException e) { return false; } }

    private final String cdn;
    /** Addresses of films that go round and round, as they are put into a message by themselves. */
    private static final java.util.regex.Pattern GIFS = java.util.regex.Pattern.compile("(?i)https?://(?:[\\w-]+\\.)*(tenor\\.com|giphy\\.com|klipy\\.com)/\\S+");
    /** Only what Discord itself keeps or passes on is fetched: nobody sends this server to a place of his own choosing. */
    private boolean ours(String u) { try { URI x = URI.create(u); String h = x.getHost(); return h != null && ("https".equals(x.getScheme()) && (h.endsWith(".discordapp.net") || h.endsWith(".discordapp.com") || h.endsWith(".discord.com")) || !cdn.startsWith("https://media.discordapp.net") && u.startsWith(cdn + "/")); } catch (IllegalArgumentException e) { return false; } }
    /** The same message a moment later, when Discord has seen what stands at the address in it. */
    private void later(JsonObject m, String chat, String id) {
        OsServer.beside(() -> { try { Thread.sleep(1600); JsonObject n = rest("GET", "/channels/" + chat + "/messages/" + id, null, null, true).body.getAsJsonObject(); if (n.has("embeds")) m.add("embeds", n.get("embeds")); } catch (InterruptedException e) { return; } catch (IOException | RuntimeException e) { /* then only the address */ } message(m, true); });
    }
    private void message(JsonObject m) { message(m, false); }
    private void message(JsonObject m, boolean again) {
        JsonObject a = in(m, "author"); int type = m.has("type") ? m.get("type").getAsInt() : 0; if (a == null || Tg.is(a, "bot") || m.has("webhook_id") || type != 0 && type != 19) return; String chat = s(m, "channel_id"), id = s(m, "id"), who = s(a, "id"); boolean direct = s(m, "guild_id").isEmpty(); if (direct) doors.put(who, chat);
        String by = s(in(m, "member"), "nick"); if (by.isEmpty()) by = s(a, "global_name"); if (by.isEmpty()) by = s(a, "username"); String text = plain(m), shot = ""; String gif = ""; StringBuilder more = new StringBuilder(); Bridge.File sent = null; boolean wanted = Bridge.wanted(Bridge.DC, chat, "", direct, who);
        if (m.has("attachments")) for (JsonElement e : m.getAsJsonArray("attachments")) { JsonObject f = e.getAsJsonObject(); String mime = s(f, "content_type"), name = s(f, "filename"), kind = mime.startsWith("audio/") || name.matches("(?i).*\\.(mp3|ogg|oga|opus|wav|m4a|aac|flac)") ? "music" : mime.startsWith("video/") || name.matches("(?i).*\\.(mp4|m4v|mov|mkv|webm|avi)") ? "video" : "";
            boolean spoken = f.has("waveform") || f.has("duration_secs") && kind.equals("music") && name.startsWith("voice-message"); if (spoken) kind = "voice"; int secs = f.has("duration_secs") && f.get("duration_secs").isJsonPrimitive() ? (int) Math.ceil(f.get("duration_secs").getAsDouble()) : 0;
            if (sent == null && wanted && !kind.isEmpty() && !s(f, "id").isEmpty()) { sent = new Bridge.File(kind, name.isEmpty() ? kind + " " + id : name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", " ").strip(), f.has("size") && f.get("size").isJsonPrimitive() ? f.get("size").getAsLong() : 0, "dc:" + chat + "/" + id + "/" + s(f, "id"), secs); continue; }      // a song or a film: fetched when somebody in the game asks for it
            if (gif.isEmpty() && wanted && s(f, "content_type").equals("image/gif") && ours(s(f, "url"))) { gif = s(f, "url"); continue; } if (shot.isEmpty() && s(f, "content_type").startsWith("image/")) shot = small(f); else more.append(s(f, "content_type").startsWith("video/") ? "[видео] " : s(f, "content_type").startsWith("audio/") ? "[голосовое] " : "[файл " + s(f, "filename") + "] "); }
        // a sticker, a GIF, or the address of one with its film beside it
        String go = sent == null ? gif : "", sign = ""; boolean stuck = false; if (wanted && shot.isEmpty() && sent == null) {
            if (m.has("sticker_items")) for (JsonElement e : m.getAsJsonArray("sticker_items")) { JsonObject k = e.getAsJsonObject(); String kind = s(k, "format_type"); if (go.isEmpty() && !kind.equals("3") && s(k, "id").matches("\\d+")) { go = cdn + "/stickers/" + s(k, "id") + (kind.equals("4") ? ".gif" : ".png"); stuck = true; sign = s(k, "name"); } }
            if (go.isEmpty() && m.has("embeds")) for (JsonElement e : m.getAsJsonArray("embeds")) { JsonObject b = e.getAsJsonObject(), v = in(b, "video"); if (go.isEmpty() && s(b, "type").equals("gifv") && v != null) { String u = s(v, "proxy_url"); if (ours(u)) { go = u; if (!s(b, "url").isEmpty()) text = text.replace(s(b, "url"), "").strip(); } } }
        }
        if (go.isEmpty() && m.has("sticker_items")) for (JsonElement e : m.getAsJsonArray("sticker_items")) more.append("[стикер ").append(s(e.getAsJsonObject(), "name")).append("] ");
        if (go.isEmpty() && wanted && !again && shot.isEmpty() && sent == null && GIFS.matcher(text).matches()) { later(m, chat, id); return; }          // Discord looks at the address first and only then knows what stands there
        Bridge.File file = sent;
        if (text.isBlank() && more.isEmpty() && shot.isEmpty() && file == null && go.isEmpty()) { if (!direct && Bridge.wanted(Bridge.DC, chat, "", false, who)) trouble("включи Message Content Intent на странице Bot, иначе не видно, что пишут", "switch Message Content Intent on, on the Bot page, or nothing written is seen"); return; }
        text = (more + text).strip(); String ans = s(in(m, "message_reference"), "message_id"), lang = "", said = text, n = by; Back back = new Back() {
            @Override public void say(String t, byte[] png) { out.put(chat, new Answer(chat, id, t, png)); }
            @Override public void ok() { out.put(chat, new Raw("PUT", "/channels/" + chat + "/messages/" + id + "/reactions/%E2%9C%85/@me")); }
            @Override public void forget() { }                                                              // the code in it is worth nothing any more
        };
        if (!go.isEmpty()) {
            boolean st = stuck; String at = go, name = sign; net.sendAsync(HttpRequest.newBuilder(URI.create(at)).timeout(Duration.ofSeconds(25)).header("User-Agent", AGENT).build(), HttpResponse.BodyHandlers.ofByteArray()).handle((r, x) -> r != null && r.statusCode() == 200 && r.body().length < 12_000_000 ? r.body() : null).thenAccept(b -> OsServer.beside(() -> {
                Bridge.Motion q = null; if (b != null) try { Bridge.have("dc:" + at, b); Moving v = Moving.of(b, st, false); if (v != null) q = new Bridge.Motion(v, "dc:" + at, ""); } catch (InterruptedException e) { return; }
                Bridge.hear(new In(Bridge.DC, chat, "", "", direct, false, who, n, lang, q != null ? said : ((st ? "[стикер " + name + "] " : "[гифка] ") + said).strip(), null, null, ans, back, q));
            })); return;
        }
        if (shot.isEmpty() || !wanted) { Bridge.hear(new In(Bridge.DC, chat, "", "", direct, false, who, n, lang, shot.isEmpty() ? said : ("[фото] " + said).strip(), null, file, ans, back)); return; }
        net.sendAsync(HttpRequest.newBuilder(URI.create(shot)).timeout(Duration.ofSeconds(15)).header("User-Agent", AGENT).build(), HttpResponse.BodyHandlers.ofByteArray()).handle((r, x) -> r != null && r.statusCode() == 200 && r.body().length < 12_000_000 ? Bridge.small(r.body()) : null).thenAccept(p -> Bridge.hear(new In(Bridge.DC, chat, "", "", direct, false, who, n, lang, p != null ? said : ("[фото] " + said).strip(), p, file, ans, back)));
    }
    /** The addresses Discord gives to files grow old in a day, so the message is asked for again and the file taken by the address of this hour. */
    @Override public byte[] file(String ref, long most) throws IOException, InterruptedException {
        if (ref.startsWith("http")) { if (!ours(ref)) throw new IOException("gone"); HttpResponse<byte[]> a = net.send(HttpRequest.newBuilder(URI.create(ref)).timeout(Duration.ofSeconds(60)).header("User-Agent", AGENT).build(), HttpResponse.BodyHandlers.ofByteArray()); if (a.statusCode() != 200) throw new IOException("gone"); if (a.body().length > most) throw new IOException("big"); return a.body(); }
        String[] w = ref.split("/"); if (w.length != 3) throw new IOException("gone");
        Reply r = rest("GET", "/channels/" + w[0] + "/messages/" + w[1], null, null, true); if (r.body == null || !r.body.isJsonObject() || !r.body.getAsJsonObject().has("attachments")) throw new IOException("gone");
        for (JsonElement e : r.body.getAsJsonObject().getAsJsonArray("attachments")) {
            JsonObject f = e.getAsJsonObject(); if (!s(f, "id").equals(w[2])) continue; if (f.has("size") && f.get("size").isJsonPrimitive() && f.get("size").getAsLong() > most) throw new IOException("big");
            URI u; try { u = URI.create(s(f, "url")); } catch (IllegalArgumentException x) { throw new IOException("gone"); } if (!"https".equals(u.getScheme()) && !"http".equals(u.getScheme())) throw new IOException("gone");
            HttpResponse<byte[]> a = net.send(HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(180)).header("User-Agent", AGENT).build(), HttpResponse.BodyHandlers.ofByteArray());
            if (a.statusCode() != 200) throw new IOException("net"); if (a.body().length > most) throw new IOException("big"); return a.body();
        }
        throw new IOException("gone");
    }
    /** Discord makes the picture small itself, if it is asked to. */
    private static String small(JsonObject f) { String u = s(f, "proxy_url"); if (u.isEmpty()) return s(f, "url"); int w = f.has("width") && f.get("width").isJsonPrimitive() ? f.get("width").getAsInt() : 0, h = f.has("height") && f.get("height").isJsonPrimitive() ? f.get("height").getAsInt() : 0; if (w < 1 || h < 1) return u; double k = Math.min(1, 720.0 / Math.max(w, h)); return u + (u.contains("?") ? u.endsWith("&") || u.endsWith("?") ? "" : "&" : "?") + "format=jpeg&width=" + Math.max(1, (int) (w * k)) + "&height=" + Math.max(1, (int) (h * k)); }
    /** Names in place of numbers, and no signs for thick and thin. */
    private static String plain(JsonObject m) {
        String t = s(m, "content"); if (m.has("mentions")) for (JsonElement e : m.getAsJsonArray("mentions")) { JsonObject u = e.getAsJsonObject(); String n = s(in(u, "member"), "nick"); if (n.isEmpty()) n = s(u, "global_name"); if (n.isEmpty()) n = s(u, "username"); t = t.replaceAll("<@!?" + s(u, "id") + ">", java.util.regex.Matcher.quoteReplacement("@" + n)); }
        return t.replaceAll("<a?:(\\w+):\\d+>", ":$1:").replaceAll("<#\\d+>", "#канал").replaceAll("<@&\\d+>", "@роль").replaceAll("<t:\\d+(:\\w)?>", "[время]").replaceAll("\\|\\|.+?\\|\\|", "[скрыто]").replaceAll("```(?:\\w+\\n)?|\\*\\*|__|~~", "").strip();
    }
    /** One of our commands with a slash. It is answered within three seconds that we are thinking, and then in earnest. */
    private void command(JsonObject d) {
        if (!s(d, "type").equals("2")) return; JsonObject data = in(d, "data"), user = in(d, "user"), member = in(d, "member"); if (user == null) user = in(member, "user"); String id = s(d, "id"), key = s(d, "token"), what = s(data, "name"), chat = s(d, "channel_id"), who = s(user, "id"); boolean direct = s(d, "guild_id").isEmpty(), quiet = !List.of("online", "front", "top").contains(what);
        net.sendAsync(to("/interactions/" + id + "/" + key + "/callback", false).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(G.toJson(of("type", 5, "data", quiet ? of("flags", 64) : new JsonObject())))).build(), HttpResponse.BodyHandlers.discarding());
        StringBuilder t = new StringBuilder("/" + what); if (data.has("options")) for (JsonElement e : data.getAsJsonArray("options")) t.append(' ').append(s(e.getAsJsonObject(), "value")); String by = s(member, "nick"); if (by.isEmpty()) by = s(user, "global_name"); if (by.isEmpty()) by = s(user, "username"); String title = s(in(d, "channel"), "name");
        Bridge.hear(new In(Bridge.DC, chat, "", title.isEmpty() ? "" : "#" + title, direct, false, who, by, s(d, "locale").toLowerCase(Locale.ROOT).split("-")[0], t.toString(), null, null, "", new Back() {
            @Override public void say(String s, byte[] png) { out.put("i:" + id, new Late(key, s, png)); }
            @Override public void ok() { say("✅", null); }
            @Override public void forget() { }
        }));
    }

    // ------------------------------------------------------------------ speaking
    private boolean fits(Bridge.Out f) { return f != null && f.data() != null && f.data().length < (long) Math.max(1, Bridge.set.discord_file_mb) * 1_000_000L; }
    private static final class Said extends Mail.Job { final Room room; final Line line; boolean named; Said(Room r, Line l) { room = r; line = l; } }
    private static final class Told extends Mail.Job { final String who, lang, about; final Line line; Told(String w, String g, Line l, String a) { who = w; lang = g; line = l; about = a; } }
    private static final class Answer extends Mail.Job { final String chat, to, text; final byte[] png; Answer(String c, String n, String t, byte[] p) { chat = c; to = n; text = t; png = p; } }
    private static final class Late extends Mail.Job { final String key, text; final byte[] png; Late(String k, String t, byte[] p) { key = k; text = t; png = p; } }
    private static final class Raw extends Mail.Job { final String how, path; Raw(String h, String p) { how = h; path = p; } }
    private static final class Look extends Mail.Job { final Room room; Look(Room r) { room = r; } }
    private static final class Commands extends Mail.Job { }
    @Override public void say(Room r, Line l) { out.put(r.id, new Said(r, l)); }
    @Override public void tell(String who, String lang, Line l, String about) { out.put("u:" + who, new Told(who, lang, l, about)); }
    @Override public void look(Room r) { out.put(r.id, new Look(r)); }

    /** Nobody is called by what a player writes, no matter what he writes. */
    private static JsonObject silent() { JsonObject o = new JsonObject(); o.add("parse", new JsonArray()); return o; }
    /** A star stays a star. */
    static String safe(String t) { return t.replaceAll("([\\\\*_~`|<>#\\[\\]])", "\\\\$1").replaceAll("(?m)^(\\d+)\\.", "$1\\\\.").replaceAll("(?m)^-", "\\\\-"); }
    /** Discord takes no webhook with its own name in it. */
    static String called(String n) { n = n.replaceAll("(?i)discord", "DS").replaceAll("(?i)clyde", "Cl-yde").strip(); return n.isEmpty() ? "MONOLITH" : n.length() > 80 ? n.substring(0, 80) : n; }
    private static String cut(String t) { return t.length() > 1950 ? t.substring(0, 1950) + "…" : t; }
    private static String words(String[] w) { return safe(w[0]) + (w[1].isEmpty() ? "" : "\n-# " + safe(w[1])); }

    private final class Post extends Mail {
        Post() { super("monolith-discord-out"); }
        @Override
        Sent send(List<Job> q) throws IOException, InterruptedException {
            if (!on) throw new Refused(503, "not yet", 1500);
            switch (q.get(0)) {
                case Raw r -> { try { rest(r.how, r.path, null, null, true); } catch (Refused e) { if (e.wait > 0) throw e; } return new Sent(1, 300); }
                case Late a -> { try { rest("PATCH", "/webhooks/" + app + "/" + a.key + "/messages/@original", of("content", cut(a.text), "allowed_mentions", silent()), a.png, false); } catch (Refused e) { if (e.code != 404 || ++a.tries > 5) throw e; return new Sent(0, 500); } return new Sent(1, 0); }          // our "thinking" may still be on its way
                case Answer a -> { return new Sent(1, 250 + rest("POST", "/channels/" + a.chat + "/messages", of("content", cut(a.text), "allowed_mentions", silent(), "message_reference", of("message_id", a.to, "fail_if_not_exists", false)), a.png, true).rest); }
                case Look l -> { look(l.room); return new Sent(1, 50); }
                case Commands c -> { commands(); return new Sent(1, 0); }
                case Told t -> {
                    String at = doors.get(t.who); if (at == null) { at = s(rest("POST", "/users/@me/channels", of("recipient_id", t.who), null, true).body.getAsJsonObject(), "id"); doors.put(t.who, at); } String[] w = t.line.in(t.lang);
                    Reply r = rest("POST", "/channels/" + at + "/messages", of("content", cut((t.line.sign.isEmpty() ? "" : t.line.sign + " ") + (t.line.by.isEmpty() ? "" : "**" + safe(t.line.by) + "**: ") + words(w) + (t.line.file == null || fits(t.line.file.discord()) ? "" : " " + safe(t.line.file.discord().mark()))), "allowed_mentions", silent(), "flags", 4), t.line.pic, t.line.file != null && fits(t.line.file.discord()) ? t.line.file.discord() : null, true); Bridge.about(Bridge.DC, at, s(r.body.getAsJsonObject(), "id"), t.about); return new Sent(1, 900 + r.rest);
                }
                case Said x -> { return room(x, q); }
                default -> { return new Sent(1, 0); }
            }
        }
        /** It is larger than this server of Discord takes: from now on only its name goes. */
        private void fallen(Said x) { x.named = true; }
        private Sent room(Said x, List<Job> q) throws IOException, InterruptedException {
            Room r = x.room; if (r.hook.isEmpty()) hook(r); boolean hook = !r.hook.equals("-"); int all = 0; for (Job j : q) if (j instanceof Said) all++; boolean crowd = all > 6 || !hook;              // when much has gathered, or without a webhook, several people go into one message
            StringBuilder b = new StringBuilder(); byte[] pic = null; Bridge.Out file = null; int n = 0; String by = x.line.by; for (Job j : q) { if (!(j instanceof Said k) || k.room != r || n > 0 && (k.line.pic != null || k.line.file != null || !crowd && !k.line.by.equals(by) || b.length() > 1200)) break; if (n++ > 0) b.append('\n'); String[] w = k.line.in(r.lang); if (!k.line.sign.isEmpty()) b.append(k.line.sign).append(' '); if (crowd && !k.line.by.isEmpty()) b.append("**").append(safe(k.line.by)).append("**: "); b.append(words(w)); if (k.line.file != null) { if (fits(k.line.file.discord()) && !k.named) file = k.line.file.discord(); else b.append(b.length() == 0 || b.charAt(b.length() - 1) == ' ' ? "" : " ").append(safe(k.line.file.mark())); break; } if (k.line.pic != null) { pic = k.line.pic; break; } }
            JsonObject o = of("content", cut(b.toString()), "allowed_mentions", silent(), "flags", 4); Reply a;
            if (hook) {
                String face = x.line.face; o.addProperty("username", crowd || by.isEmpty() ? "MONOLITH" : called(by)); if (!crowd && !avatar.isEmpty() && face.matches("\\w{2,16}")) o.addProperty("avatar_url", avatar.replace("{name}", face));
                try { a = rest("POST", "/webhooks/" + r.hook + "?wait=true" + (r.parent.isEmpty() ? "" : "&thread_id=" + r.id), o, pic, file, false); } catch (Refused e) { if (e.code == 413 && file != null) { fallen(x); return new Sent(0, 300); } if (e.code != 404) throw e; r.hook = ""; if (++x.tries > 2) throw e; return new Sent(0, 500); }          // somebody has deleted it
            } else a = rest("POST", "/channels/" + r.id + "/messages", o, pic, file, true);
            if (r.trouble != null) { r.trouble = null; Bridge.touch(); } return new Sent(n, 350 + a.rest);
        }
        private void look(Room r) throws IOException, InterruptedException { JsonObject c = rest("GET", "/channels/" + r.id, null, null, true).body.getAsJsonObject(); if (List.of("10", "11", "12").contains(s(c, "type"))) r.parent = s(c, "parent_id"); if (!s(c, "name").isEmpty()) r.name = "#" + s(c, "name"); r.hook = ""; Bridge.touch(); }
        private void hook(Room r) throws IOException, InterruptedException {
            String c = "/channels/" + (r.parent.isEmpty() ? r.id : r.parent) + "/webhooks";
            try { for (JsonElement e : rest("GET", c, null, null, true).body.getAsJsonArray()) { JsonObject w = e.getAsJsonObject(); if (s(w, "application_id").equals(app) && !s(w, "token").isEmpty()) { r.hook = s(w, "id") + "/" + s(w, "token"); Bridge.touch(); return; } } JsonObject w = rest("POST", c, of("name", "MONOLITH"), null, true).body.getAsJsonObject(); r.hook = s(w, "id") + "/" + s(w, "token"); }
            catch (Refused e) { if (e.wait > 0 || e.code >= 500) throw e; r.hook = "-"; } Bridge.touch();
        }
        /** The commands with a slash. They are told to Discord only when they have changed. */
        private void commands() throws IOException, InterruptedException {
            JsonArray a = new JsonArray(); a.add(cmd("online", "Who is playing now", "Кто сейчас в игре")); a.add(cmd("front", "The map of the war", "Карта войны")); a.add(cmd("top", "The best countries and fighters", "Лучшие страны и бойцы")); a.add(cmd("help", "What this bot can do", "Что умеет бот"));
            a.add(cmd("link", "Tie your account to the game", "Привязать аккаунт к игре", opt("code", "The code from the pocket computer", "Код из КПК"))); a.add(cmd("unlink", "Untie your account", "Отвязать аккаунт от игры")); a.add(cmd("msg", "Write to a player", "Написать игроку", opt("player", "Name in the game", "Ник в игре"), opt("text", "What to say", "Что сказать"))); a.add(cmd("c", "Write to your country", "Написать в чат своей страны", opt("text", "What to say", "Что сказать")));
            JsonObject h = cmd("here", "Join this channel to the chat of the server", "Связать этот канал с чатом сервера", opt("code", "The code from the pocket computer", "Код из КПК")); h.addProperty("default_member_permissions", "32"); JsonArray g = new JsonArray(); g.add(0); h.add("contexts", g); a.add(h);
            String sum = app + ":" + Integer.toHexString(G.toJson(a).hashCode()); if (Bridge.commands().equals(sum)) return; rest("PUT", "/applications/" + app + "/commands", a, null, true); Bridge.commands(sum);
        }
        private static JsonObject cmd(String n, String en, String ru, JsonObject... o) { JsonObject c = of("name", n, "type", 1, "description", en, "description_localizations", of("ru", ru)); JsonArray w = new JsonArray(); w.add(0); w.add(1); c.add("contexts", w); if (o.length > 0) { JsonArray a = new JsonArray(); for (JsonObject x : o) a.add(x); c.add("options", a); } return c; }
        private static JsonObject opt(String n, String en, String ru) { return of("type", 3, "name", n, "description", en, "description_localizations", of("ru", ru), "required", true); }
        @Override
        int refused(List<Job> q, Refused e) {
            Job j = q.get(0); if (j instanceof Told t) { if (e.code == 403 || e.code == 404) { Bridge.refused(Bridge.DC, t.who); return q.size(); } return 1; }
            if (j instanceof Said s) { boolean out = e.code == 403 || e.code == 404; s.room.trouble = out ? new String[]{"бота нет в этом канале или ему нельзя писать", "the bot is not in this channel or may not write"} : new String[]{e.why, e.why}; Bridge.touch(); return out ? q.size() : 1; } return 1;
        }
    }
}
