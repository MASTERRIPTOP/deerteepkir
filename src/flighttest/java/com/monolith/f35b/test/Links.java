package com.monolith.f35b.test;

import com.monolith.f35b.client.os.Cast;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.client.os.Reel;
import com.monolith.f35b.client.os.SetScreen;
import com.monolith.f35b.client.os.Tubes;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import com.sun.net.httpserver.HttpServer;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** A screen that shows what a link leads to, with a small site of its own beside the game; and how a detector is held, and the holes in the floors of the carrier. */
final class Links {
    private static Path make(Path d, String name, String... how) throws Exception {
        List<String> c = new ArrayList<>(List.of("ffmpeg", "-hide_banner", "-loglevel", "error", "-y")); c.addAll(List.of(how)); c.add(name); Process p = new ProcessBuilder(c).directory(d.toFile()).inheritIO().start(); if (p.waitFor() != 0) throw new IllegalStateException("ffmpeg made no " + name); return d.resolve(name);
    }
    private static long began; private static int icy;
    /** Pages, films, lists and a radio that never ends. */
    private static int site(Path d) throws Exception {
        HttpServer w = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0); w.setExecutor(java.util.concurrent.Executors.newCachedThreadPool(r -> { Thread t = new Thread(r); t.setDaemon(true); return t; })); int port = w.getAddress().getPort();
        w.createContext("/", x -> {
            try (x) {
                String p = x.getRequestURI().getPath(); byte[] b = null; String type = "application/octet-stream"; int code = 200;
                if (p.equals("/page")) { type = "text/html; charset=utf-8"; b = "<html><head><title>x</title><meta property=\"og:title\" content=\"Страница с роликом\"><meta property=\"og:video\" content=\"/clip.mp4\"></head></html>".getBytes(StandardCharsets.UTF_8); }
                else if (p.equals("/empty")) { type = "text/html"; b = "<html><body>nothing</body></html>".getBytes(StandardCharsets.UTF_8); }
                else if (p.equals("/news")) { type = "text/html; charset=utf-8"; b = "<html><head><title>x</title><meta property=\"og:title\" content=\"Новость без ролика: &quot;как мы строили авианосец&quot; | длинный заголовок, который не влезает в одну строку\"><meta property=\"og:image\" content=\"/pic.png\"></head></html>".getBytes(StandardCharsets.UTF_8); }
                else if (p.equals("/away")) { x.getResponseHeaders().add("Location", "/clip.mp4"); x.sendResponseHeaders(302, -1); return; }
                else if (p.equals("/radio")) { x.getResponseHeaders().add("Content-Type", "audio/mpeg"); x.getResponseHeaders().add("icy-name", "Test FM"); x.sendResponseHeaders(200, 0); byte[] s = Files.readAllBytes(d.resolve("song.mp3")); int n = s.length / 60; OutputStream o = x.getResponseBody(); for (int i = 0; i < 400; i++) { o.write(s, i % 60 * n, n); o.flush(); Thread.sleep(i < 10 ? 10 : 980); } return; }
                else if (p.equals("/live.m3u8")) { type = "application/vnd.apple.mpegurl"; long t = (System.currentTimeMillis() - began) / 4000, a = Math.max(0, t); StringBuilder s = new StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n#EXT-X-TARGETDURATION:4\n#EXT-X-MEDIA-SEQUENCE:" + a + "\n"); for (long k = a; k < t + 5; k++) s.append("#EXT-X-DISCONTINUITY\n#EXTINF:4.0,\nvod").append(k % 5).append(".ts\n"); b = s.toString().getBytes(StandardCharsets.UTF_8); }
                else { Path f = d.resolve(p.substring(1)).normalize(); if (f.startsWith(d) && Files.isRegularFile(f)) { b = Files.readAllBytes(f); type = p.endsWith(".m3u8") ? "application/vnd.apple.mpegurl" : p.endsWith(".mp4") ? "video/mp4" : p.endsWith(".ts") ? "video/mp2t" : p.endsWith(".png") ? "image/png" : p.endsWith(".mp3") ? "audio/mpeg" : type; } else code = 404; }
                x.getResponseHeaders().add("Content-Type", type); x.sendResponseHeaders(code, b == null ? -1 : b.length); if (b != null) x.getResponseBody().write(b);
            } catch (InterruptedException e) { /* over */ }
        });
        w.start(); var old = new java.net.ServerSocket(0, 5, java.net.InetAddress.getByName("127.0.0.1")); icy = old.getLocalPort(); Thread t = new Thread(() -> { while (true) try (var c = old.accept()) { var in = c.getInputStream(); int nl = 0; for (int b; nl < 2 && (b = in.read()) >= 0; ) if (b == '\n') nl++; else if (b != '\r') nl = 0; var o = c.getOutputStream(); o.write("ICY 200 OK\r\nicy-name:".getBytes(StandardCharsets.US_ASCII)); o.write("Старая волна".getBytes(java.nio.charset.Charset.forName("windows-1251"))); o.write("\r\ncontent-type:audio/mpeg\r\n\r\n".getBytes(StandardCharsets.US_ASCII)); byte[] s = Files.readAllBytes(d.resolve("song.mp3")); int n = s.length / 60; for (int i = 0; i < 300; i++) { o.write(s, i % 60 * n, n); o.flush(); Thread.sleep(i < 20 ? 10 : 980); } } catch (Exception e) { /* the next one, then */ } }, "old-radio"); t.setDaemon(true); t.start(); return port;
    }
    private static String say(Autopilot a, String id) { return a.get(m -> { Tubes.One o = Tubes.ALL.get(id); return o == null ? "none" : o.title + " | " + o.state + " | " + o.wrong + " " + o.what + " | " + o.st.tracks().size() + " parts, " + o.st.length() / 1000 + " s"; }); }
    private static boolean plays(Autopilot a, String id, int seconds) { return a.wait(seconds, m -> { Tubes.One o = Tubes.ALL.get(id); return o != null && Reel.of(id).id != null && Cast.spot(o.st, Cast.now()) != null; }); }

    static void tube(Autopilot a) {
        final int X = 266000; a.say("=== a link on a screen ==="); a.russian(); a.clean(X); a.sweep(); a.calm(); a.cmd("gamemode creative @a"); a.cmd("clear @a"); a.cmd("time set 6000"); System.setProperty("monolith.tv.here", "true"); int[] port = {0}; BlockPos tv = new BlockPos(X - 3, -59, -5), set = new BlockPos(X + 7, -60, -4);
        a.each("a site of its own", () -> {
            Path d = Files.createTempDirectory("site"); make(d, "clip.mp4", "-f", "lavfi", "-i", "testsrc2=s=1280x720:r=30:d=80", "-f", "lavfi", "-i", "sine=f=440:d=80", "-c:v", "libx264", "-preset", "ultrafast", "-g", "60", "-pix_fmt", "yuv420p", "-c:a", "aac", "-shortest"); make(d, "vod.m3u8", "-i", "clip.mp4", "-t", "20", "-c", "copy", "-f", "hls", "-hls_time", "4", "-hls_list_size", "0"); make(d, "song.mp3", "-f", "lavfi", "-i", "sine=f=330:d=60", "-c:a", "libmp3lame"); make(d, "pic.png", "-f", "lavfi", "-i", "testsrc=s=800x600:d=1", "-frames:v", "1");
            port[0] = site(d); a.say("the site listens at " + port[0]); a.cmd("tp @a " + X + " -58 8 180 5"); a.waitTicks(50); a.cmd("fill " + (X - 9) + " -60 -6 " + (X + 9) + " -54 -6 stone_bricks"); a.cmd("fill " + (X - 3) + " -59 -5 " + (X + 2) + " -57 -5 monolith_f35b:tv_panel[facing=south]"); a.cmd("setblock " + (X + 7) + " -60 -4 monolith_f35b:radio[facing=south]"); a.waitTicks(25);
            a.check(a.srv(l -> l.getBlockEntity(tv) instanceof OsBlocks.Caster), "a wall of panels stands"); a.check(a.srv(l -> com.monolith.f35b.os.Fit.ffmpeg()), "the tool is here");
        });
        String B = "http://127.0.0.1:"; String[] id = {""};
        a.each("a film by a link, as a player does it", () -> {
            a.at(X, -58, 4, X, -57.5, -5); a.run(m -> m.setScreen(new SetScreen((OsBlocks.Caster) m.level.getBlockEntity(tv)))); Autopilot.sleep(700); a.shot("tube_01_menu"); a.run(m -> m.keyboardHandler.setClipboard(B + port[0] + "/clip.mp4")); a.key("Вставить"); a.check(a.wait(6, m -> !Tubes.mine.isEmpty()), "the server takes it"); id[0] = a.get(m -> Tubes.mine); Autopilot.sleep(900); a.shot("tube_02_taken"); a.say(say(a, id[0])); a.run(m -> m.screen.onClose()); a.shot("tube_03_wall_waits");
            long t = System.currentTimeMillis(); a.check(plays(a, id[0], 60), "the picture comes after " + (System.currentTimeMillis() - t) / 1000 + " s: " + say(a, id[0])); Autopilot.sleep(2500); a.shot("tube_04_wall_plays"); a.check(a.get(m -> Cast.sets()) >= 1, "and it is heard: " + a.get(m -> Cast.sets())); a.check(a.srv(l -> l.getBlockEntity(tv) instanceof OsBlocks.Caster c && c.on && c.station.equals(id[0])), "the set is tuned to it");
            a.check(a.wait(40, m -> { Tubes.One o = Tubes.ALL.get(id[0]); return o != null && !o.st.open() && o.st.tracks().size() == 3; }), "all of it is made: " + say(a, id[0])); a.check(a.get(m -> Math.abs(Tubes.ALL.get(id[0]).st.length() - 80_000)) < 1500, "eighty seconds of it");
            // over the seam between two pieces: does the picture stand, is there a hole
            a.wait(40, m -> { var s = Tubes.ALL.get(id[0]).st; var p = Cast.spot(s, Cast.now()); return p != null && p.track().ms() - p.ms() < 2500 && p.track().ms() > 20_000; }); int holes = 0, seen = 0; String was = ""; for (int i = 0; i < 100; i++) { String h = a.get(m -> { var p = Cast.spot(Tubes.ALL.get(id[0]).st, Cast.now()); return p == null ? "-" : p.index() + (Reel.film(p.track().hash()) == null ? "!" : ""); }); if (h.endsWith("!") || h.equals("-")) holes++; if (!h.equals(was)) { seen++; was = h; } Autopilot.sleep(50); }
            a.check(holes < 4 && seen >= 2, "from one piece into the next: " + holes + " of 100 looks found nothing, pieces met " + seen);
        });
        a.each("places that give nothing", () -> {
            String[][] q = {{"https://www.youtube.com/watch?v=abc", "gone"}, {B + port[0] + "/empty", "page"}, {B + port[0] + "/nothing.mp4", "gone"}}; for (int i = 0; i < q.length; i++) { String u = q[i][0], was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", u, "pos", tv.asLong())); a.wait(6, m -> !Tubes.mine.equals(was)); String n = a.get(m -> Tubes.mine), want = q[i][1]; a.check(a.wait(20, m -> Tubes.ALL.containsKey(n) && Tubes.ALL.get(n).wrong.equals(want)), u.replaceFirst(":\\d+", "") + ": " + say(a, n)); Autopilot.sleep(600); if (i == 0) a.shot("tube_05_gone"); }
            System.clearProperty("monolith.tv.here"); String was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", B + port[0] + "/clip.mp4", "pos", tv.asLong())); a.wait(6, m -> !Tubes.mine.equals(was)); String n = a.get(m -> Tubes.mine); a.check(a.wait(10, m -> Tubes.ALL.containsKey(n) && Tubes.ALL.get(n).wrong.equals("inside")), "the machine's own network stays shut: " + say(a, n)); System.setProperty("monolith.tv.here", "true");
        });
        a.each("a film that stays at home: its cover and a button", () -> {
            for (String u : new String[]{B + port[0] + "/news", "https://youtube.com/shorts/gmiguLXyr7A"}) {
                String was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", u, "pos", tv.asLong())); a.wait(6, m -> !Tubes.mine.equals(was)); String n = a.get(m -> Tubes.mine); boolean own = u.contains("/news"); a.check(a.wait(40, m -> Tubes.ALL.containsKey(n) && Tubes.ALL.get(n).card() && Tubes.ALL.get(n).state.isEmpty() && Reel.of(n).id != null), (own ? "a page without a film" : "a film of YouTube") + " gives its cover: " + say(a, n) + a.get(m -> Tubes.ALL.containsKey(n) ? " " + Tubes.ALL.get(n).where() + " " + Tubes.ALL.get(n).link : "")); Autopilot.sleep(900); a.shot("tube_12_card_" + (own ? "page" : "site"));
                a.run(m -> m.setScreen(new SetScreen((OsBlocks.Caster) m.level.getBlockEntity(tv)))); Autopilot.sleep(600); a.shot("tube_13_menu_" + (own ? "page" : "site")); a.check(a.key("Открыть: " + a.get(m -> Tubes.ALL.get(n).site)), "the menu has the button"); Autopilot.sleep(400); a.check(a.get(m -> m.screen instanceof net.minecraft.client.gui.screens.ConfirmLinkScreen), "and the game asks before it opens it: " + a.get(m -> String.valueOf(m.screen))); a.shot("tube_14_asks"); a.run(m -> m.setScreen(null));
            }
        });
        a.each("a film out of the common chat on the wall", () -> {
            String h = a.get(m -> Tubes.ALL.get(id[0]).st.tracks().get(0).hash()); long z = a.get(m -> Tubes.ALL.get(id[0]).st.tracks().get(0).size()); a.srv(l -> { try { var t = new net.minecraft.nbt.CompoundTag(); t.putString("fk", "video"); t.putString("fn", "Наш_ролик из чата.avi"); t.putString("fo", "Наш ролик из чата.avi"); t.putString("fh", h); t.putLong("fz", z); t.putInt("s", 30); t.putString("by", "РИП"); var q = Class.forName("com.monolith.f35b.os.Shelf").getDeclaredMethod("said", net.minecraft.nbt.CompoundTag.class); q.setAccessible(true); q.invoke(null, t); } catch (ReflectiveOperationException e) { System.out.println("JETTEST WRONG: " + e); } return 0; });
            String was = a.get(m -> Tubes.mine); a.run(m -> m.setScreen(new SetScreen((OsBlocks.Caster) m.level.getBlockEntity(tv)))); a.check(a.wait(12, m -> com.monolith.f35b.client.os.Lib.all.stream().anyMatch(q -> q.film() && q.hash().equals(h))), "the shelf is told of"); Autopilot.sleep(600); a.shot("tube_16_shelf"); long n = a.get(m -> com.monolith.f35b.client.os.Lib.all.stream().filter(q -> q.hash().equals(h)).findFirst().get().id()); a.check(a.key("lib:" + n), "it stands in the list of the screen"); a.check(a.wait(8, m -> !Tubes.mine.equals(was)), "the screen takes it"); String w = a.get(m -> Tubes.mine); a.run(m -> m.screen.onClose()); a.check(plays(a, w, 40), "and it plays: " + say(a, w)); a.check(a.srv(l -> l.getBlockEntity(tv) instanceof OsBlocks.Caster c && c.on && c.station.equals(w)), "the set is tuned to it"); Autopilot.sleep(800); a.shot("tube_17_shelf_plays");
            a.run(m -> Os.send("tube", "del", w)); a.wait(5, m -> !Tubes.ALL.containsKey(w)); a.check(a.srv(l -> java.nio.file.Files.isRegularFile(l.getServer().getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("monolith_os").resolve("files").resolve(h))), "taken off the wall it still lies on the shelf");
        });
        a.each("lists, pictures, broadcasts", () -> {
            for (String u : new String[]{"/vod.m3u8", "/pic.png", "/song.mp3", "/away"}) { String was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", B + port[0] + u, "pos", tv.asLong())); a.wait(6, m -> !Tubes.mine.equals(was)); String n = a.get(m -> Tubes.mine); a.check(plays(a, n, 60), u + ": " + say(a, n)); Autopilot.sleep(1500); a.shot("tube_06" + u.replace('/', '_').replace('.', '_')); if (u.equals("/away")) a.wait(40, m -> !Tubes.ALL.get(n).st.open()); }
            began = System.currentTimeMillis(); String was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", B + port[0] + "/live.m3u8", "pos", tv.asLong())); a.wait(6, m -> !Tubes.mine.equals(was)); String n = a.get(m -> Tubes.mine); a.check(plays(a, n, 60), "a broadcast: " + say(a, n)); int holes = 0; for (int i = 0; i < 80; i++) { if (a.get(m -> Cast.spot(Tubes.ALL.get(n).st, Cast.now()) == null)) holes++; Autopilot.sleep(500); } a.check(a.get(m -> Tubes.ALL.get(n).live) && holes < 8, "forty seconds of it: " + holes + " of 80 looks found nothing yet, " + say(a, n)); a.shot("tube_07_live");
            a.run(m -> Os.send("tube", "del", n)); a.check(a.wait(5, m -> !Tubes.ALL.containsKey(n)), "taken away by him who put it on"); String w2 = a.get(m -> Tubes.mine); a.at(X + 7, -58.5, 0, X + 7, -59.5, -4); a.run(m -> Os.send("tube", "u", B + port[0] + "/radio", "pos", set.asLong())); a.wait(6, m -> !Tubes.mine.equals(w2)); String r = a.get(m -> Tubes.mine); a.check(a.wait(40, m -> Tubes.ALL.containsKey(r) && Cast.spot(Tubes.ALL.get(r).st, Cast.now()) != null), "a radio by a link: " + say(a, r)); a.check(a.get(m -> !Tubes.ALL.get(r).tv), "it is a radio and no television");
            a.run(m -> m.setScreen(new SetScreen((OsBlocks.Caster) m.level.getBlockEntity(set)))); Autopilot.sleep(900); a.shot("tube_08_radio"); a.run(m -> m.screen.onClose()); a.run(m -> Os.send("tube", "del", r)); a.wait(5, m -> !Tubes.ALL.containsKey(r)); a.run(m -> Os.send("tube", "u", B + icy + "/;stream", "pos", set.asLong())); a.wait(6, m -> !Tubes.mine.equals(r)); String y = a.get(m -> Tubes.mine); a.check(a.wait(40, m -> Tubes.ALL.containsKey(y) && Cast.spot(Tubes.ALL.get(y).st, Cast.now()) != null) && a.get(m -> Tubes.ALL.get(y).title).equals("Старая волна"), "one that answers in the old way: " + say(a, y)); a.check(a.wait(6, m -> Cast.sets() >= 1), "and the set sounds"); a.run(m -> Os.send("tube", "del", y));
        });
        a.each("out in the world", () -> {                                                    // whether they stand there today is not ours to say: what comes of them is only told
            List<String> l = new ArrayList<>(List.of("https://test-streams.mux.dev/x36xhzz/x36xhzz.m3u8", "https://download.blender.org/durian/trailer/sintel_trailer-480p.mp4", "https://archive.org/details/BigBuckBunny_124", "https://devstreaming-cdn.apple.com/videos/streaming/examples/img_bipbop_adv_example_fmp4/master.m3u8", "http://ice1.somafm.com/groovesalad-128-mp3", "https://www.youtube.com/watch?v=aqz-KE-bpKQ", "https://www.tiktok.com/@scout2015/video/6718335390845095173", "https://vimeo.com/76979871", "https://vk.com/vk", "https://t.me/telegram/1", "https://ru.wikipedia.org/wiki/Minecraft"));
            try { var c = java.net.http.HttpClient.newBuilder().followRedirects(java.net.http.HttpClient.Redirect.NORMAL).build(); String h = c.send(java.net.http.HttpRequest.newBuilder(java.net.URI.create("https://t.me/s/telegram")).timeout(java.time.Duration.ofSeconds(20)).build(), java.net.http.HttpResponse.BodyHandlers.ofString()).body(); String[] posts = h.split("data-post=\""); for (int i = posts.length - 1; i > 0; i--) if (posts[i].contains("tgme_widget_message_video") && posts[i].contains("<video")) { l.add(0, "https://t.me/" + posts[i].substring(0, posts[i].indexOf('"'))); break; } } catch (Exception e) { a.say("t.me: " + e); }
            a.at(X, -58, 4, X, -57.5, -5); int i = 0; for (String u : l) { String was = a.get(m -> Tubes.mine); a.run(m -> Os.send("tube", "u", u, "pos", tv.asLong())); if (!a.wait(6, m -> !Tubes.mine.equals(was))) { a.say("not taken: " + u + " " + a.get(m -> Tubes.no)); continue; } String n = a.get(m -> Tubes.mine); boolean on = a.wait(70, m -> { Tubes.One o = Tubes.ALL.get(n); return o == null || !o.wrong.isEmpty() || o.card() && o.state.isEmpty() || Reel.of(n).id != null && Cast.spot(o.st, Cast.now()) != null; }); a.say("  " + u + ": " + on + ", " + say(a, n) + a.get(m -> Tubes.ALL.containsKey(n) && Tubes.ALL.get(n).card() ? " CARD " + Tubes.ALL.get(n).where() : "")); Autopilot.sleep(1700); a.shot("tube_w" + ++i); a.run(m -> Os.send("tube", "del", n)); Autopilot.sleep(300); }
        });
        a.each("in the pocket computer", () -> {
            a.cmd("item replace entity @a hotbar.0 with monolith_f35b:pda"); a.waitTicks(10); a.os("tv"); Autopilot.sleep(600); a.shot("tube_09_pda"); a.check(a.key("Ссылка"), "there is a place for a link"); Autopilot.sleep(500); a.shot("tube_10_pda_link"); String was = a.get(m -> Tubes.mine); a.run(m -> m.keyboardHandler.setClipboard("Смотри " + B + port[0] + "/page")); a.key("Вставить"); Autopilot.sleep(300); if (a.get(m -> Tubes.mine).equals(was)) a.key("Показать"); a.check(a.wait(6, m -> !Tubes.mine.equals(was)), "a link out of a message is understood"); String n = a.get(m -> Tubes.mine);
            a.check(plays(a, n, 60), "it plays in the hand: " + say(a, n)); Autopilot.sleep(1500); a.shot("tube_11_pda_plays"); a.key("Ссылка"); Autopilot.sleep(300); a.run(m -> m.keyboardHandler.setClipboard(B + port[0] + "/news")); a.key("Вставить"); a.check(a.wait(40, m -> !Tubes.mine.equals(n) && Tubes.ALL.containsKey(Tubes.mine) && Tubes.ALL.get(Tubes.mine).card() && Reel.of(Tubes.mine).id != null), "a cover in the hand"); Autopilot.sleep(900); a.shot("tube_15_pda_card"); a.check(a.key("Открыть: 127.0.0.1"), "its button is there"); Autopilot.sleep(300); a.run(m -> m.setScreen(null)); a.say(a.srv(l -> { try { var t = Class.forName("com.monolith.f35b.os.Tube").getDeclaredMethod("told"); t.setAccessible(true); return (String) t.invoke(null); } catch (ReflectiveOperationException e) { return e.toString(); } }));
        });
        a.each("a detector in the hands", () -> {
            int Y = X + 60; a.cmd("tp @a " + Y + " -60 0 0 10"); a.waitTicks(40); a.cmd("item replace entity @a hotbar.0 with monolith_f35b:mine_detector"); a.run(m -> { m.player.getAbilities().flying = false; m.player.onUpdateAbilities(); m.options.hideGui = false; }); a.waitTicks(30); a.view(CameraType.FIRST_PERSON); a.shot("det_1_own_eyes"); a.face(0, 40); a.waitTicks(10); a.shot("det_2_looking_down"); a.view(CameraType.THIRD_PERSON_FRONT); a.face(0, 8); a.waitTicks(10); a.shot("det_3_from_before"); a.view(CameraType.FIRST_PERSON);
            var foe = a.srv(l -> Mate.join(l, "John", Y + .5, -60, 5.5, 90)); a.srv(l -> { foe.setItemInHand(InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(com.monolith.f35b.block.Mines.DETECTOR)); return 0; }); a.cmd("item replace entity @p[name=!John] hotbar.0 with air"); a.cmd("tp @p[name=!John] " + (Y + .5) + " -60 2.2 0 18"); a.waitTicks(40); a.shot("det_4_another"); a.cmd("tp @p[name=!John] " + (Y - 2.2) + " -60 3.4 -50 16"); a.waitTicks(20); a.shot("det_5_another"); a.cmd("tp @p[name=!John] " + (Y + 3) + " -59.6 7.6 128 20"); a.waitTicks(20); a.shot("det_6_behind"); a.srv(l -> { foe.discard(); return 0; });
        });
    }
    /** The edges of the floors where the stairs go through them, seen by one who stands there. */
    static void holes(Autopilot a) {
        final int X = 187200; a.russian(); a.sea(X); a.each("the stairs of the carrier", () -> {
            a.calm(); int s = a.put("admiral", X + .5, -41, 14, Autopilot.NORTH, V3.ZERO); a.cmd("tp @a " + (X + 24) + " -20 40 130 20"); a.waitTicks(90); a.cmd("gamemode creative @a"); a.view(CameraType.FIRST_PERSON); a.run(m -> m.options.hideGui = true);
            double[][] v = {{12.35, 13.9, 9.9, 12.6, 12.6, 5}, {12.9, 14.84, 12.2, 12.4, 13.2, 9}, {13.6, 14.3, 11.2, 12.3, 13.2, 8.5}, {12.35, 12.6, 8.9, 12.35, 13.1, 6}, {16.05, 17.4, 6.3, 16.1, 19.5, 4.2}, {15.75, 22.2, 3.8, 14.9, 22.5, 5.5}, {14.3, 21.0, 0, 16, 22.6, 3}};
            for (int i = 0; i < v.length; i++) { double[] q = v[i]; V3 e = a.srv(l -> Ship.at(((ShipEntity) l.getEntity(s)).st, new V3(q[0], q[1], q[2]))), t = a.srv(l -> Ship.at(((ShipEntity) l.getEntity(s)).st, new V3(q[3], q[4], q[5]))); a.run(m -> { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); }); a.at(e.x, e.y - 1.62, e.z, t.x, t.y, t.z); a.waitTicks(25); a.shot("hole_" + (i + 1)); } a.run(m -> m.options.hideGui = false);
        });
    }
    /** From behind and from the decks: nowhere does one look through a machine into the sky. */
    static void sterns(Autopilot a) {
        final int X = 269000, S = 187200; a.russian(); a.clean(X); a.calm(); a.cmd("gamemode creative @a"); Object[][] v = {{"f22", 0., 3.4, 15., 0., 2.2, 6.5}, {"j20", 0., 3.4, 15., 0., 2.2, 6.8}, {"su47", 0., 3.7, 14., 0., 2.4, 5.5}, {"f15", 0., 3.5, 13., 0., 2.3, 5.}, {"f18", .5, 3.3, 14., 0., 2.1, 6.}, {"fantom", 0., 1.2, 13., 0., 1.9, 5.}, {"tu22m", .7, 5.6, 24., 0., 3.8, 12.5}, {"mig31", 0., 3.9, 15., 0., 2.8, 6.}, {"sprut", 5., 2.3, 7.5, 1.1, 1.1, 2.6}, {"jagdtiger", 4.5, 2.4, 7.5, .8, 1., 3.}, {"centurion", 4.5, 1.9, 7.5, 1.1, .9, 2.8}, {"kolos", 2.2, 3.4, 4.6, .5, 1.3, 1.7}, {"il76", -5., 2.6, 15., -1.95, 1.95, 8.}, {"zubr", 4., 9.4, 26., 0., 7.4, 18.2}};
        a.each("the sterns of them", () -> { a.view(CameraType.FIRST_PERSON); a.run(m -> m.options.hideGui = true); for (Object[] q : v) { a.sweep(); look(a, q, X + .5, -58, 0, 70, "stern_"); } a.run(m -> m.options.hideGui = false); a.sweep(); });
        Object[][] w = {{"gorshkov", 6.15, 6.95, 31., 6., 5.5, 18.}, {"karakurt", 5.05, 5.2, 11., 5., 3.5, 0.}, {"lazur", 3.75, 5.35, -5.6, 2.8, 3.6, -10.}}; a.sea(S);
        a.each("the decks of them", () -> { a.view(CameraType.FIRST_PERSON); a.run(m -> m.options.hideGui = true); for (Object[] q : w) { a.sweep(); look(a, q, S + .5, -41, 14, 110, "deck_"); } a.run(m -> m.options.hideGui = false); a.sweep(); });
    }
    private static void look(Autopilot a, Object[] q, double x, double y, double z, int ticks, String name) {
        int s = a.put((String) q[0], x, y, z, Autopilot.NORTH, V3.ZERO); a.cmd("tp @a " + (x + 30) + " " + (y + 9) + " " + (z + 30)); a.waitTicks(ticks); double[] w = new double[6]; for (int i = 0; i < 6; i++) w[i] = (Double) q[i + 1];
        double[] e = a.srv(l -> { var f = l.getEntity(s) instanceof com.monolith.f35b.entity.Heavy h ? com.monolith.f35b.entity.Matter.form(h) : null; if (f == null) return null; V3 p = f.body().out(new V3(w[0], w[1], w[2])), t = f.body().out(new V3(w[3], w[4], w[5])); return new double[]{p.x, p.y, p.z, t.x, t.y, t.z}; }); if (e == null) { a.say("no body: " + q[0]); return; }
        a.run(m -> { m.player.getAbilities().flying = true; m.player.onUpdateAbilities(); }); a.at(e[0], e[1] - 1.62, e[2], e[3], e[4], e[5]); a.waitTicks(30); a.shot(name + q[0]);
    }
    /** From within a hold one sees its ramp and its doors from behind, and never the sky through them. */
    static void holds(Autopilot a) {
        final int X = 268000; a.russian(); a.clean(X); a.calm(); a.cmd("gamemode creative @a"); a.each("holds and cabins from inside", () -> {
            a.view(CameraType.FIRST_PERSON); a.run(m -> m.options.hideGui = true); Object[][] v = {{"mi26", 0., 2.4, 3., 0., 1.4, 9., "ramp"}, {"c17", 0., 3.6, 14., 0., 1.6, 20., "ramp"}, {"ch47", 0., 2.1, 1., 0., 1.6, 7., "ramp"}, {"zubr", 9.2, 4.7, 21., 10.4, 3.2, 24.4, "corner"}, {"pantsir", -.72, 2.42, -3.92, -1.6, 2.5, -4.4, "door"}, {"bizon", -.4, 1.15, .16, .25, .65, .73, "back"}, {"ka50", 0., 2.5, -2.35, .56, 1.85, -2.87, "sill"}};
            for (Object[] q : v) { a.sweep(); int s = a.put((String) q[0], X + .5, -58, 0, Autopilot.NORTH, V3.ZERO); a.cmd("tp @a " + (X + 30) + " -50 30"); a.waitTicks(70); double[] w = new double[6]; for (int i = 0; i < 6; i++) w[i] = (Double) q[i + 1];
                double[] e = a.srv(l -> { var f = l.getEntity(s) instanceof com.monolith.f35b.entity.Heavy y ? com.monolith.f35b.entity.Matter.form(y) : null; V3 p = f == null ? null : f.body().out(new V3(w[0], w[1], w[2])), t = f == null ? null : f.body().out(new V3(w[3], w[4], w[5])); return p == null ? null : new double[]{p.x, p.y, p.z, t.x, t.y, t.z}; }); if (e == null) { a.say("no body: " + q[0]); continue; } a.at(e[0], e[1] - 1.62, e[2], e[3], e[4], e[5]); a.waitTicks(25); a.shot("hold_" + q[0] + "_" + q[7]); }
            a.run(m -> m.options.hideGui = false); a.sweep();
        });
    }
    private Links() { }
}
