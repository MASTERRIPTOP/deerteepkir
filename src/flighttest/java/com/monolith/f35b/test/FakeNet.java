package com.monolith.f35b.test;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/** Telegram and Discord as their documents describe them, as far as the bridge needs them, on this very machine: nothing leaves it, and what the bots send is written down. */
public final class FakeNet {
    public static final String TG_TOKEN = "123456789:AAtestTESTtestTESTtestTESTtestTEST0", DC_TOKEN = "MTIzNDU2Nzg5MDEyMzQ1Njc4.Gtest1.testTESTtestTESTtestTESTtestTESTtest";
    /** What a bot has asked for: where, what with, and the picture if there was one. */
    public record Got(String how, String path, JsonObject body, byte[] pic, String id) { public String s(String k) { return body.has(k) ? body.get(k).isJsonPrimitive() ? body.get(k).getAsString() : body.get(k).toString() : ""; } @Override public String toString() { return how + " " + path + " " + body + (pic == null ? "" : " +" + pic.length); } }
    public final List<Got> got = new CopyOnWriteArrayList<>(); public final int port, gate; /** Another gateway than ours, say the real one. */ public volatile String gateway; public byte[] photo = new byte[0];
    /** Moods: too much at once, no webhooks, no words without the switch, thrown out. */
    public volatile int busy; public volatile boolean noHooks, noWords, closed, badToken; public volatile int connects, resumes, beats;
    private final HttpServer http; private final ServerSocket ws; private final LinkedBlockingQueue<JsonObject> updates = new LinkedBlockingQueue<>(); private int update = 500, message = 7000, seq; private volatile Wire wire; private volatile boolean hooked;

    public FakeNet() throws IOException {
        http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0); port = http.getAddress().getPort(); http.setExecutor(Executors.newCachedThreadPool(r -> { Thread t = new Thread(r, "fake-net"); t.setDaemon(true); return t; })); http.createContext("/", this::answer); http.start();
        ws = new ServerSocket(0, 20, InetAddress.getLoopbackAddress()); gate = ws.getLocalPort(); gateway = "ws://127.0.0.1:" + gate; Thread t = new Thread(() -> { while (!ws.isClosed()) try { Socket s = ws.accept(); Thread q = new Thread(() -> { try { new Wire(s).run(); } catch (IOException | RuntimeException e) { /* gone */ } }, "fake-gate"); q.setDaemon(true); q.start(); } catch (IOException e) { return; } }, "fake-gates"); t.setDaemon(true); t.start();
    }
    /** Files that lie at the stand-in Telegram, by their file_id. */
    public final java.util.Map<String, byte[]> files = new java.util.concurrent.ConcurrentHashMap<>();
    public String telegram() { return "http://127.0.0.1:" + port; } public String discord() { return "http://127.0.0.1:" + port + "/api/v10"; }
    public void close() { http.stop(0); try { ws.close(); } catch (IOException ignored) { } Wire w = wire; if (w != null) w.drop(); }
    public static JsonObject j(String s) { return JsonParser.parseString(s.replace('\'', '"')).getAsJsonObject(); }

    // ------------------------------------------------------------------ what happens over there
    public int say(String chat, String fields) { int n = ++message; JsonObject u = new JsonObject(); u.addProperty("update_id", ++update); JsonObject m = j(fields); m.addProperty("message_id", n); m.addProperty("date", System.currentTimeMillis() / 1000); m.add("chat", j(chat)); u.add("message", m); updates.add(u); return n; }
    public void event(String t, JsonObject d) { Wire w = wire; if (w != null) w.event(t, d); }
    public String write(String channel, String guild, String fields) { String id = "88" + ++message; JsonObject m = j(fields); m.addProperty("id", id); m.addProperty("channel_id", channel); if (!guild.isEmpty()) m.addProperty("guild_id", guild); if (!m.has("type")) m.addProperty("type", 0); if (noWords && !guild.isEmpty()) m.addProperty("content", ""); posts.put(id, m); event("MESSAGE_CREATE", m); return id; }
    /** Messages with files, for a bot that asks for one again. */
    private final java.util.Map<String, JsonObject> posts = new java.util.concurrent.ConcurrentHashMap<>();
    /** Discord has looked at the address in a message and knows now what stands there. */
    public void embed(String id, String what) { posts.get(id).add("embeds", JsonParser.parseString("[" + what.replace('\'', '"') + "]")); }
    /** The line breaks without a word. */
    public void cut() { Wire w = wire; if (w != null) w.drop(); }
    public Got wait(int seconds, Predicate<Got> p) { long till = System.currentTimeMillis() + seconds * 1000L; while (true) { for (Got g : got) if (p.test(g)) return g; if (System.currentTimeMillis() > till) return null; try { Thread.sleep(30); } catch (InterruptedException e) { return null; } } }
    public int count(Predicate<Got> p) { int n = 0; for (Got g : got) if (p.test(g)) n++; return n; }

    // ------------------------------------------------------------------ requests
    private void answer(HttpExchange x) throws IOException {
        try {
            String how = x.getRequestMethod(), path = x.getRequestURI().toString(), type = String.valueOf(x.getRequestHeaders().getFirst("Content-Type")); byte[] in = x.getRequestBody().readAllBytes(), pic = null; JsonObject b = new JsonObject();
            if (type.startsWith("multipart")) { Object[] p = parts(in, type.substring(type.indexOf("boundary=") + 9)); b = (JsonObject) p[0]; pic = (byte[]) p[1]; if (b.has("payload_json")) { JsonObject q = JsonParser.parseString(b.get("payload_json").getAsString()).getAsJsonObject(); for (String k : new String[]{"file_name", "file_field", "file_type"}) if (b.has(k)) q.add(k, b.get(k)); b = q; } }
            else if (in.length > 0) { JsonElement e = JsonParser.parseString(new String(in, StandardCharsets.UTF_8)); if (e.isJsonObject()) b = e.getAsJsonObject(); else b.add("list", e); }
            if (path.startsWith("/bot") || path.startsWith("/file/")) telegram(x, how, path, b, pic); else discord(x, how, path, b, pic);
        } catch (RuntimeException e) { e.printStackTrace(); out(x, 500, "{\"oops\":true}"); } finally { x.close(); }
    }
    private static void out(HttpExchange x, int code, String s) throws IOException { byte[] b = s.getBytes(StandardCharsets.UTF_8); x.getResponseHeaders().set("Content-Type", "application/json"); x.sendResponseHeaders(code, b.length == 0 ? -1 : b.length); if (b.length > 0) x.getResponseBody().write(b); }
    private static Object[] parts(byte[] in, String edge) {
        String s = new String(in, StandardCharsets.ISO_8859_1), cut = "--" + edge; JsonObject o = new JsonObject(); byte[] pic = null; int at = s.indexOf(cut);
        while (at >= 0) { int a = at + cut.length() + 2, e = s.indexOf(cut, a); if (e < 0) break; int h = s.indexOf("\r\n\r\n", a); String head = s.substring(a, h), body = s.substring(h + 4, e - 2), n = head.replaceAll("(?s).*?name=\"([^\"]*)\".*", "$1"); if (head.contains("filename=")) { pic = body.getBytes(StandardCharsets.ISO_8859_1); o.addProperty("file_name", new String(head.replaceAll("(?s).*?filename=\"([^\"]*)\".*", "$1").getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8)); o.addProperty("file_field", n); o.addProperty("file_type", head.replaceAll("(?s).*?Content-Type: *([^\r\n]+).*", "$1")); } else o.addProperty(n, new String(body.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.UTF_8)); at = e; } return new Object[]{o, pic};
    }
    private void telegram(HttpExchange x, String how, String path, JsonObject b, byte[] pic) throws IOException {
        if (path.startsWith("/file/bot" + TG_TOKEN + "/files/")) { byte[] d = files.get(path.substring(path.lastIndexOf('/') + 1)); if (d == null) { out(x, 404, "{\"ok\":false,\"error_code\":404,\"description\":\"Not Found\"}"); return; } x.sendResponseHeaders(200, d.length); x.getResponseBody().write(d); return; }
        if (path.startsWith("/file/bot" + TG_TOKEN + "/photos/")) { x.sendResponseHeaders(200, photo.length); x.getResponseBody().write(photo); return; } if (badToken || !path.startsWith("/bot" + TG_TOKEN + "/")) { out(x, 401, "{\"ok\":false,\"error_code\":401,\"description\":\"Unauthorized\"}"); return; } String m = path.substring(TG_TOKEN.length() + 5);
        if (m.equals("getUpdates")) { JsonArray a = new JsonArray(); try { JsonObject u = updates.poll(Math.min(3, b.get("timeout").getAsInt()), TimeUnit.SECONDS); while (u != null) { a.add(u); u = updates.poll(); } } catch (InterruptedException e) { return; } out(x, 200, "{\"ok\":true,\"result\":" + a + "}"); return; }
        if (m.startsWith("send") && busy > 0) { busy--; out(x, 429, "{\"ok\":false,\"error_code\":429,\"description\":\"Too Many Requests: retry after 1\",\"parameters\":{\"retry_after\":1}}"); return; } if (m.startsWith("send") && closed) { out(x, 403, "{\"ok\":false,\"error_code\":403,\"description\":\"Forbidden: bot was blocked by the user\"}"); return; }
        got.add(new Got(how, m, b, pic, String.valueOf(++message)));
        switch (m) {
            case "getMe" -> out(x, 200, "{\"ok\":true,\"result\":{\"id\":123456789,\"is_bot\":true,\"first_name\":\"Монолит\",\"username\":\"monolith_test_bot\",\"can_join_groups\":true,\"can_read_all_group_messages\":false}}");
            case "getFile" -> {
                String id = b.has("file_id") ? b.get("file_id").getAsString() : "";                         // songs and films by their names here; a file Telegram finds too large for a bot; anything else is the photograph
                if (files.containsKey(id)) out(x, 200, "{\"ok\":true,\"result\":{\"file_id\":\"" + id + "\",\"file_size\":" + files.get(id).length + ",\"file_path\":\"files/" + id + "\"}}");
                else if (id.startsWith("big")) out(x, 400, "{\"ok\":false,\"error_code\":400,\"description\":\"Bad Request: file is too big\"}");
                else out(x, 200, "{\"ok\":true,\"result\":{\"file_id\":\"p\",\"file_path\":\"photos/file_1.jpg\"}}");
            }
            case "sendMessage", "sendPhoto", "sendVoice", "sendAudio", "sendVideo", "sendDocument", "sendSticker", "sendAnimation" -> out(x, 200, "{\"ok\":true,\"result\":{\"message_id\":" + message + ",\"chat\":{\"id\":" + b.get("chat_id").getAsString() + "}}}");
            default -> out(x, 200, "{\"ok\":true,\"result\":true}");
        }
    }
    private void discord(HttpExchange x, String how, String path, JsonObject b, byte[] pic) throws IOException {
        if (path.startsWith("/stickers/")) { byte[] d = files.get(path.substring(1)); if (d == null) { out(x, 404, "{}"); return; } x.sendResponseHeaders(200, d.length); x.getResponseBody().write(d); return; }
        if (path.startsWith("/media/") && files.containsKey(path.substring(7))) { byte[] d = files.get(path.substring(7)); x.sendResponseHeaders(200, d.length); x.getResponseBody().write(d); return; }
        if (path.startsWith("/media/")) { x.sendResponseHeaders(200, photo.length); x.getResponseBody().write(photo); return; } path = path.replaceFirst("^/api/v10", ""); String key = String.valueOf(x.getRequestHeaders().getFirst("Authorization")); boolean open = path.startsWith("/webhooks/") || path.startsWith("/interactions/");
        if (!open && (badToken || !key.equals("Bot " + DC_TOKEN))) { out(x, 401, "{\"message\":\"401: Unauthorized\",\"code\":0}"); return; } if (!String.valueOf(x.getRequestHeaders().getFirst("User-Agent")).startsWith("DiscordBot (")) { out(x, 400, "{\"message\":\"no user agent\",\"code\":1}"); return; }
        if (path.startsWith("/webhooks/9") && how.equals("POST") && busy > 0) { busy--; out(x, 429, "{\"message\":\"You are being rate limited.\",\"retry_after\":0.7,\"global\":false}"); return; } if (path.startsWith("/webhooks/9001/") && !hooked) { out(x, 404, "{\"message\":\"Unknown Webhook\",\"code\":10015}"); return; } got.add(new Got(how, path, b, pic, "77" + ++message));
        if (how.equals("GET") && path.matches("/channels/\\d+/messages/\\d+") && posts.containsKey(path.substring(path.lastIndexOf('/') + 1))) out(x, 200, posts.get(path.substring(path.lastIndexOf('/') + 1)).toString()); else
        if (path.equals("/gateway/bot")) out(x, 200, "{\"url\":\"" + gateway + "\",\"shards\":1,\"session_start_limit\":{\"total\":1000,\"remaining\":999,\"reset_after\":0,\"max_concurrency\":1}}");
        else if (path.endsWith("/webhooks")) { if (noHooks) out(x, 403, "{\"message\":\"Missing Permissions\",\"code\":50013}"); else if (how.equals("GET")) out(x, 200, hooked ? "[{\"id\":\"9001\",\"token\":\"hook-token\",\"application_id\":\"42\",\"name\":\"MONOLITH\"}]" : "[{\"id\":\"1\",\"name\":\"foreign\",\"application_id\":null}]"); else { hooked = true; out(x, 200, "{\"id\":\"9001\",\"token\":\"hook-token\",\"application_id\":\"42\"}"); } }
        else if (path.startsWith("/webhooks/9001/hook-token")) { String u = b.has("username") ? b.get("username").getAsString().toLowerCase() : ""; if (u.contains("discord") || u.contains("clyde") || u.length() > 80) { out(x, 400, "{\"message\":\"Invalid Form Body\",\"code\":50035}"); return; } out(x, 200, "{\"id\":\"77" + message + "\",\"channel_id\":\"5005\"}"); }
        else if (path.endsWith("/messages") && path.startsWith("/channels/")) out(x, 200, "{\"id\":\"77" + message + "\"}");
        else if (path.equals("/users/@me/channels")) { if (closed) out(x, 403, "{\"message\":\"Cannot send messages to this user\",\"code\":50007}"); else out(x, 200, "{\"id\":\"60" + b.get("recipient_id").getAsString() + "\",\"type\":1}"); }
        else if (path.matches("/channels/\\d+")) out(x, 200, path.endsWith("5105") ? "{\"id\":\"5105\",\"type\":11,\"name\":\"штаб\",\"parent_id\":\"5005\"}" : "{\"id\":\"5005\",\"type\":0,\"name\":\"общий\"}");
        else if (path.contains("/callback") || path.contains("/reactions/") || how.equals("DELETE")) out(x, 204, ""); else out(x, 200, "{}");
    }
    /** The webhook is deleted by hand over there. */
    public void unhook() { hooked = false; }

    // ------------------------------------------------------------------ the gateway
    private final class Wire {
        final Socket s; final DataInputStream in; final OutputStream out;
        Wire(Socket s) throws IOException { this.s = s; in = new DataInputStream(s.getInputStream()); out = s.getOutputStream(); }
        void run() throws IOException {
            StringBuilder h = new StringBuilder(); while (h.length() < 4 || !h.substring(h.length() - 4).equals("\r\n\r\n")) { int c = in.read(); if (c < 0) return; h.append((char) c); } String key = h.toString().replaceAll("(?is).*sec-websocket-key: *([^\\r\\n]+).*", "$1"); if (!h.toString().contains("v=10&encoding=json")) { s.close(); return; }
            try { out.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: " + Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1").digest((key + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11").getBytes(StandardCharsets.US_ASCII))) + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII)); } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
            connects++; text("{\"op\":10,\"s\":null,\"t\":null,\"d\":{\"heartbeat_interval\":2000,\"_trace\":[]}}"); ByteArrayOutputStream all = new ByteArrayOutputStream();
            while (true) {
                int a = in.read(); if (a < 0) return; int l = in.read(), n = l & 127; if (n == 126) n = in.readUnsignedShort(); else if (n == 127) n = (int) in.readLong(); byte[] mask = new byte[4]; if ((l & 128) != 0) in.readFully(mask); byte[] d = new byte[n]; in.readFully(d); for (int i = 0; i < n; i++) d[i] ^= mask[i & 3]; int op = a & 15;
                if (op == 8) { drop(); return; } if (op == 9) { frame(0x8A, d); continue; } if (op == 1 || op == 0) { all.write(d); if ((a & 128) != 0) { hear(JsonParser.parseString(all.toString(StandardCharsets.UTF_8)).getAsJsonObject()); all.reset(); } }
            }
        }
        void hear(JsonObject m) throws IOException {
            int op = m.get("op").getAsInt(); if (op == 1) { beats++; text("{\"op\":11}"); return; }
            if (op == 2) { JsonObject d = m.getAsJsonObject("d"); got.add(new Got("WS", "identify", d, null, "")); if (badToken || !d.get("token").getAsString().equals(DC_TOKEN)) { shut(4004); return; } if (noWords && (d.get("intents").getAsInt() & 32768) != 0) { shut(4014); return; } wire = this; seq = 0; event("READY", j("{'v':10,'user':{'id':'42','username':'MONOLITH','discriminator':'0','bot':true},'guilds':[],'session_id':'sess-1','resume_gateway_url':'ws://127.0.0.1:" + gate + "','application':{'id':'42','flags':0}}")); }
            else if (op == 6) { resumes++; got.add(new Got("WS", "resume", m.getAsJsonObject("d"), null, "")); wire = this; event("RESUMED", new JsonObject()); } else got.add(new Got("WS", "op" + op, m.has("d") && m.get("d").isJsonObject() ? m.getAsJsonObject("d") : new JsonObject(), null, ""));
        }
        void event(String t, JsonObject d) { JsonObject o = new JsonObject(); o.addProperty("op", 0); o.addProperty("t", t); o.addProperty("s", ++seq); o.add("d", d); try { text(o.toString()); } catch (IOException e) { drop(); } }
        /** In two pieces, as long ones come. */
        void text(String t) throws IOException { byte[] b = t.getBytes(StandardCharsets.UTF_8); int k = b.length > 200 ? 100 : 0; synchronized (out) { if (k > 0) { frame(0x01, java.util.Arrays.copyOf(b, k)); frame(0x80, java.util.Arrays.copyOfRange(b, k, b.length)); } else frame(0x81, b); } }
        void frame(int a, byte[] d) throws IOException { synchronized (out) { ByteArrayOutputStream o = new ByteArrayOutputStream(); o.write(a); if (d.length < 126) o.write(d.length); else if (d.length < 65536) { o.write(126); o.write(d.length >> 8); o.write(d.length); } else { o.write(127); for (int i = 7; i >= 0; i--) o.write((int) ((long) d.length >> i * 8)); } o.write(d); out.write(o.toByteArray()); out.flush(); } }
        void shut(int code) throws IOException { frame(0x88, new byte[]{(byte) (code >> 8), (byte) code}); }
        void drop() { try { s.close(); } catch (IOException ignored) { } }
    }
}
