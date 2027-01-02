package com.monolith.f35b.client.os;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.platform.InputConstants;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.FireMapScreen;
import com.monolith.f35b.entity.Workshop;
import com.monolith.f35b.os.Media;
import com.monolith.f35b.os.OsBlocks;
import com.monolith.f35b.os.Wire;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The client side of the MONOLITH OS: what it knows, what it remembers on disk, and what it shows while it is in the pocket. */
public final class Os {
    /** Kept beside the game. */
    public static final class Settings {
        public int accent = 0; public String wall = "lines", photo = "", seen = ""; public boolean hudNotes = true, hudRoute = true, sounds = true, hudLand = true, mini = true, mapLand = true, mic = false, voiceHint = false, micAuto = true, /* the others come out of a loudspeaker and get into the microphone again */ aloud = String.valueOf(System.getProperty("os.version")).startsWith("Android"), vad = true, deaf = false; public String micName = ""; public float micGain = 0.5f, vadAt = 0.3f, voiceVolume = 0.65f; public int voiceTo = 0, voiceLoud = 1; public Map<String, Float> voices = new LinkedHashMap<>(); public transient boolean selfTest; public double freq = 101.7; public float volume = 0.6f; public boolean shuffle;
        public Map<String, String> notes = new LinkedHashMap<>(); public Map<String, Integer> best = new LinkedHashMap<>();
        /** How large the camera's photographs are: see Shots. */
        public int shot = 1;
        /** How much land the small map shows: see MiniMap. */
        public int miniStep = 0;
        /** The walkie-talkie: speaks to the country and not on the frequency; a press begins and another one ends; how loud; its breath of noise and the tone at the end; the frequencies kept in it. */
        /** The smoke that the key of it turns on, by its number in Smoke. */
        public int smoke = 0;
        /** Whether lamps, shots and blasts light up the land: not at all, close by, everywhere. See light.Shine. */
        public int shine = String.valueOf(System.getProperty("os.version")).startsWith("Android") ? 1 : 2;
        /** The picture as a film would show it: no, softly, wholly; and steel and glass that mirror the sky. See light.Gloss. */
        public int film = String.valueOf(System.getProperty("os.version")).startsWith("Android") ? 1 : 2; public boolean gloss = true;
        /** The pictures of the machines: whole, or half as large each way for a telephone that is short of memory. See mesh.Aside. */
        public int pics = 0;
        /** A blast at one's feet deafens for a moment. */
        public boolean earRing = true;
        /** In a tank: with the hatch shut, from inside. See cabin.Under. */
        public boolean under = false;
        public boolean radioLand = false, radioLock = false, radioHiss = true, radioBeep = true; public float radioVolume = 0.5f; public List<String> radioSlots = new ArrayList<>();
    }
    public static Settings set = new Settings();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static boolean unsaved;
    public static final int[] ACCENTS = {0xFF3FCB8A, 0xFF4C9DF0, 0xFFF09A3C, 0xFFE8605A, 0xFFB07CF0, 0xFFE8CF4C, 0xFFFFD257, 0xFFFF7CC0, 0xFF50D8D8, 0xFFE4ECE8};
    /** The first so many are for everybody, the rest are thanks. */
    public static final int FREE = 6;
    public static int accent() { int a = Math.floorMod(set.accent, ACCENTS.length); return ACCENTS[a >= FREE && !Lands.accents ? 0 : a]; }

    public static final class Msg { public long id, time; public String ch = "", who = "", by = "", text = "", pic = "", to = "", toname = "", lang = "", tr = "", via = "", far = ""; public boolean sos, raw, quiet; public long came = System.currentTimeMillis();
        /** A song or a film that came with it: the kind, its name there, its size there and its length in seconds; and once the server has made it ready, its sum, its name and its size here. */
        public String fk = "", fn = "", fh = "", fo = "", wrong = ""; public long fs, fz, asked; public int ft; public boolean kept;
        /** A sticker of the mod by its name, or one from outside, or a GIF: then the picture is the sheet of its moments, and this tells how they lie on it. */
        public String st = "", sign = ""; public com.monolith.f35b.os.Moving mv;
        public boolean moves() { return mv != null || !st.isEmpty() && com.monolith.f35b.os.Pack.all().containsKey(st); }
        /** A talk with myself: what I sent to the bot from my telephone. */
        public boolean self() { return !who.isEmpty() && who.equals(to); }
        public String file() { return fk.equals("voice") ? "🎙 " + L("Голосовое", "A voice message") + (ft > 0 ? " " + ft / 60 + ":" + (ft % 60 < 10 ? "0" : "") + ft % 60 : "") : (fk.equals("video") ? "🎬 " : "🎵 ") + fn; }
        /** Written in a language that is not mine. */
        public boolean foreign() { return !lang.isEmpty() && !own && !lang.equals(russian ? "ru" : "en"); }
        /** What stands in the bubble. */
        public String shown() { return text.startsWith("@p:") ? Phrases.say(text) : foreign() && !tr.isEmpty() && !raw ? tr : text; }
    }
    /** The player wants every word as it was written. */
    public static boolean own; /** The largest file this server takes into its talks, in bytes; 0 and it takes none. */ public static int clip; private static final List<Msg> WAIT = new ArrayList<>();
    public static final Map<String, List<Msg>> CHAT = new LinkedHashMap<>();
    public static final Map<String, Integer> FRESH = new LinkedHashMap<>();
    /** Everybody on my frequency, and everybody of my country who is in the game. */
    public static List<CompoundTag> wave = List.of(), landWave = List.of();
    public static List<CompoundTag> men = List.of(), marks = List.of(), fleet = List.of(), cams = List.of(), guns = List.of(), doors = List.of(), news = List.of(), ads = List.of(), sales = List.of();
    /** When the list of machines for sale last came. */
    public static long salesAt;
    public static List<Media.Station> stations = List.of();
    public static CompoundTag live = new CompoundTag();
    public static String freq = ""; public static boolean hidden, boss, hello;
    /** Where the arrow on the glass points. */
    public static int[] route; public static String routeName = "";
    public static String upload = ""; public static float uploaded = -1;
    /** What is in the air on my order: where it comes down and when. */
    public record Shot(String type, int x, int z, String dim, long at) { }
    public static final List<Shot> SHOTS = new ArrayList<>();
    private record Card(String title, String text, int colour, long till, int ms, String pic) { Card(String title, String text, int colour, long till, int ms) { this(title, text, colour, till, ms, ""); } }
    /** What was said to me. A card is on the glass for a few seconds and may be missed; this stays, and the chat shows it as the inbox. */
    public record Note(long n, long time, String title, String text, int colour, String ch, String pic) { }
    public static final List<Note> LOG = new ArrayList<>();
    /** Up to which one the inbox has been looked through: by their count, not by the clock, which a phone and a server seldom share. */
    public static long seenLog; private static long logged;
    /** The inbox is before my eyes. */
    static void seen() { seenLog = logged; }
    /** Set while things are read that came when I was away: they keep their own time and raise no card each. */
    private static long stamp;
    /** Up to when each talk has been read, as the server remembers it for me. */
    private static final Map<String, Long> READ = new java.util.HashMap<>();
    private static final ArrayDeque<Card> CARDS = new ArrayDeque<>();
    private static long fired; private static int salvo;
    private static int tick;

    /** One word in the language of the game. */
    public static String L(String ru, String en) { return russian ? ru : en; }
    private static boolean russian = true;
    private static final java.util.Set<String> RU = java.util.Set.of("ru_ru", "uk_ua", "be_by", "kk_kz", "rpr", "tt_ru", "ba_ru");

    public static void init() {
        load();
        OsBlocks.openPda = () -> {
            // a long launcher is touched by its hull, not by the small box in its middle: that ties it and must not open the screen
            var q = Minecraft.getInstance(); var eye = q.player.getEyePosition(); var to = eye.add(q.player.getViewVector(1f).scale(5)); for (var e : q.level.getEntitiesOfClass(com.monolith.f35b.entity.RigEntity.class, q.player.getBoundingBox().inflate(14))) if (e.remote() && !q.player.isPassenger() && e.traceHull(eye, to) >= 0) return;
            OsScreen.open(true);
        };
        AppsCase.init(); com.monolith.f35b.entity.MortarEntity.clientOpen = AppsStrike::mortar; com.monolith.f35b.entity.MortarEntity.clientEffects = MortarRenderer::shot;
        for (var t : List.of(MonolithF35B.MORTAR82, MonolithF35B.MORTAR120)) net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(t, MortarRenderer::new);
        com.monolith.f35b.os.Walls.openPoster = p -> Minecraft.getInstance().setScreen(new Gallery(p)); com.monolith.f35b.os.Walls.openGate = p -> Minecraft.getInstance().setScreen(new Gallery(p)); com.monolith.f35b.os.Walls.clientTick = WallRenderer::tick;
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(com.monolith.f35b.os.Walls.PANEL, WallRenderer::new);
        OsBlocks.openDesk = p -> OsScreen.open(false);
        // who carries no pocket computer has not been told of his cameras: one question first, and the answer opens the picture or says whose it is
        OsBlocks.openCam = p -> { CompoundTag c = camAt(p); if (c != null) { CamScreen.open(c); return; } camWanted = p; camAsked = System.currentTimeMillis(); send("cams"); };
        OsBlocks.openSet = c -> Minecraft.getInstance().setScreen(new SetScreen(c)); OsBlocks.clientTick = Cast::set;
        ClientPlayNetworking.registerGlobalReceiver(Wire.Tell.TYPE, (p, ctx) -> hear(p.op(), p.t()));
        ClientPlayNetworking.registerGlobalReceiver(com.monolith.f35b.os.Voice.Down.TYPE, (p, ctx) -> com.monolith.f35b.client.voice.Talker.hear(p));
        ClientTickEvents.END_CLIENT_TICK.register(Os::tick); ClientTickEvents.END_CLIENT_TICK.register(com.monolith.f35b.client.voice.Talker::tick);
        HudElementRegistry.addLast(MonolithF35B.id("os_hud"), Os::hud);
        net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(OsBlocks.CASTER, TvRenderer::new);
        com.monolith.f35b.war.Standard.clientTick = StandardRenderer::tick; net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(com.monolith.f35b.war.Standard.MAST, StandardRenderer::new);
        com.monolith.f35b.war.Standard.open = m -> { var p = Minecraft.getInstance().player; if (!carried()) { p.displayClientMessage(Component.literal(L("Карта фронта в КПК, а его у тебя нет", "The front is in the pocket computer, and you have none")), true); return; } OsScreen.open(true); AppsWar.Front.show(Lands.cell(m.getBlockPos().getX(), m.getBlockPos().getZ())); };
        Apps.init();
    }

    // ------------------------------------------------------------------ on disk
    private static Path file() { return Media.root().resolve("os.json"); }
    private static void load() {
        try { Files.createDirectories(Store.media()); if (Files.isRegularFile(file())) { Settings s = GSON.fromJson(Files.readString(file()), Settings.class); if (s != null) set = s; } } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] os.json: " + e); }
        if (set.notes == null) set.notes = new LinkedHashMap<>(); if (set.best == null) set.best = new LinkedHashMap<>(); if (set.voices == null) set.voices = new LinkedHashMap<>(); if (set.micName == null) set.micName = "";
        Cast.freq = set.freq; Cast.volume = set.volume; Cast.shuffle = set.shuffle;
        Media.guide("""
                Папка МОНОЛИТ ОС. Кладите файлы сюда:

                media  - своя музыка (ogg, mp3, wav), фото (png, jpg) и видео (avi: картинка MJPEG, звук MP3). Видно только вам.
                radio  - радиостанции. Каждая папка внутри - станция, например "radio/99.5 Моя волна/песня.mp3". Файлы прямо в radio станут станцией "Моё радио".
                tv     - телеканалы, так же, но с файлами avi.

                radio и tv работают там, где идёт мир: в своём мире - на этом устройстве, на сервере - в папке monolith самого сервера.
                """.getBytes(java.nio.charset.StandardCharsets.UTF_8), "ЧИТАЙ.txt", "READ ME.txt");
    }
    public static void changed() { unsaved = true; }
    static void save() {
        if (!unsaved) return; unsaved = false; set.freq = Cast.freq; set.volume = Cast.volume; set.shuffle = Cast.shuffle;
        try { Files.createDirectories(Media.root()); Files.writeString(file(), GSON.toJson(set)); } catch (IOException e) { System.err.println("[monolith_f35b] os.json: " + e); }
    }

    // ------------------------------------------------------------------ the wire
    /** The camera a hand was put on before this game had heard of it. */
    private static net.minecraft.core.BlockPos camWanted; private static long camAsked;
    private static CompoundTag camAt(net.minecraft.core.BlockPos p) { for (CompoundTag c : cams) if (c.getIntOr("x", 0) == p.getX() && c.getIntOr("y", 0) == p.getY() && c.getIntOr("z", 0) == p.getZ()) return c; return null; }
    public static void send(String op, CompoundTag t) { if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(Wire.Ask.TYPE)) ClientPlayNetworking.send(new Wire.Ask(op, t)); }
    public static void send(String op, Object... kv) {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i + 1 < kv.length; i += 2) { String k = (String) kv[i]; switch (kv[i + 1]) { case Integer v -> t.putInt(k, v); case Long v -> t.putLong(k, v); case Boolean v -> t.putBoolean(k, v); case Float v -> t.putFloat(k, v); case byte[] v -> t.putByteArray(k, v); default -> t.putString(k, String.valueOf(kv[i + 1])); } }
        send(op, t);
    }
    private static List<CompoundTag> list(CompoundTag t, String k) { ListTag l = t.getListOrEmpty(k); List<CompoundTag> o = new ArrayList<>(l.size()); for (int i = 0; i < l.size(); i++) o.add(l.getCompoundOrEmpty(i)); return o; }
    private static String me() { var p = Minecraft.getInstance().player; return p == null ? "" : p.getStringUUID(); }
    private static void hear(String op, CompoundTag t) {
        switch (op) {
            case "part" -> Store.part(t);
            case "tube" -> { if (t.contains("now")) { long q = t.getLongOr("now", 0) - System.currentTimeMillis(); if (Math.abs(q - Cast.offset) > 400) Cast.offset = q; } Tubes.hear(t); }
            case "stations" -> { Cast.offset = t.getLongOr("now", System.currentTimeMillis()) - System.currentTimeMillis(); stations = Media.read(t); }
            case "hello" -> {
                clip = t.getIntOr("clip", 0);
                int before = fresh(); hello = true; freq = t.getStringOr("freq", ""); hidden = t.getBooleanOr("hide", false); boss = t.getBooleanOr("boss", false); own = t.getBooleanOr("own", false); CHAT.clear(); for (CompoundTag m : list(t, "chat")) add(m);
                if (t.contains("read")) {                                                                  // the server knows what I have read: whatever came later is new, also what came when I was not here
                    CompoundTag r = t.getCompoundOrEmpty("read"); READ.clear(); for (String k : r.keySet()) READ.put(k, r.getLongOr(k, 0)); FRESH.clear(); String me = me();
                    List<Msg> missed = new ArrayList<>();
                    for (var e : CHAT.entrySet()) { long from = READ.getOrDefault(e.getKey(), READ.getOrDefault("*", 0L)); int n = 0; for (Msg m : e.getValue()) if (m.time > from && (!m.who.equals(me) || m.self())) { n++; if (!m.quiet && NOTED.add(m.id)) missed.add(m); } if (n > 0 && !(OsScreen.watching("chat") && AppsNet.Chat.open.equals(e.getKey()))) FRESH.put(e.getKey(), n); }
                    missed.sort(java.util.Comparator.comparingLong(m -> m.time));                              // written when I was not on the network: into the inbox with the time it was written, and no card for each
                    for (Msg m : missed) { stamp = Math.max(1, m.time); try { event(head(m), body(m), m.sos ? 0xFFE8605A : accent(), 0, m.ch, m.moves() ? "" : m.pic); } finally { stamp = 0; } }
                    if (!missed.isEmpty()) LOG.sort(java.util.Comparator.comparingLong(Note::time));
                }
                List<CompoundTag> away = list(t, "away"); for (CompoundTag a : away) { stamp = Math.max(1, a.getLongOr("time", 0)); try { hear(a.getStringOr("op", ""), a.getCompoundOrEmpty("t")); } finally { stamp = 0; } }
                int now = fresh(); if (now > before || !away.isEmpty()) show(L("Пока тебя не было на связи", "While you were off the network"), (now > before ? L("Новых сообщений: ", "New messages: ") + now : "") + (now > before && !away.isEmpty() ? "  ·  " : "") + (away.isEmpty() ? "" : L("Событий: ", "Events: ") + away.size()) + L(". Всё лежит в КПК: Чат → Входящие", ". All of it is in the pocket computer: Chat → Inbox"), accent(), 9000, "");
            }
            case "pic" -> PicUp.heard(t);
            case "file" -> { for (Msg m : CHAT.getOrDefault(t.getStringOr("ch", ""), List.of())) if (m.id == t.getLongOr("id", 0)) { m.wrong = t.getStringOr("e", ""); if (m.wrong.isEmpty()) { m.fh = t.getStringOr("h", ""); m.fo = t.getStringOr("n", m.fn); m.fz = t.getLongOr("z", 0); Saved.want(m); } else { m.asked = 0; note(Saved.why(m.wrong)); } Play.heard(m); } }
            case "clip" -> ClipUp.heard(t);
            case "msg" -> {
                Msg m = add(t); if (m.who.equals(me()) && !m.self()) return;                                // what I sent to the bot for myself is news to this computer
                if (!(OsScreen.watching("chat") && AppsNet.Chat.open.equals(m.ch))) { FRESH.merge(m.ch, 1, Integer::sum); if (m.quiet) return; if (m.foreign() && m.tr.isEmpty()) WAIT.add(m); else tell(m); }
            }
            case "tr" -> { List<Msg> l = CHAT.getOrDefault(t.getStringOr("ch", ""), List.of()); for (Msg m : l) if (m.id == t.getLongOr("id", 0)) { m.tr = t.getStringOr("tr", ""); if (WAIT.remove(m)) tell(m); } }
            case "sales" -> { sales = list(t, "l"); salesAt = System.currentTimeMillis(); }
            case "live" -> { live = t; men = list(t, "men"); marks = list(t, "marks"); fleet = list(t, "fleet"); cams = list(t, "cams"); doors = list(t, "doors"); wave = list(t, "wave"); landWave = list(t, "landwave"); }
            case "cams" -> {
                cams = list(t, "cams");
                if (camWanted != null) {
                    net.minecraft.core.BlockPos q = camWanted; camWanted = null;
                    if (System.currentTimeMillis() - camAsked < 4000 && Minecraft.getInstance().screen == null) { CompoundTag c = camAt(q); if (c != null) CamScreen.open(c); else note(L("Это чужая камера: её картинку видит хозяин и те, кто на его частоте", "Somebody else's camera: its owner and those on his frequency see its picture")); }
                }
            }
            case "guns" -> guns = list(t, "list"); case "case" -> AppsCase.told(t); case "orbit" -> AppSpace.told(t); case "orbit.shot" -> AppSpace.shot(t);
            case "arm.who" -> com.monolith.f35b.client.ArmsClient.who(t); case "arm.aimed" -> com.monolith.f35b.client.SeekerHud.aimed(t); case "arm.over" -> com.monolith.f35b.client.SeekerHud.over(t);
            case "shot" -> { Shot s = new Shot(t.getStringOr("type", ""), t.getIntOr("x", 0), t.getIntOr("z", 0), t.getStringOr("d", ""), System.currentTimeMillis() + (long) (t.getFloatOr("s", 5) * 1000)); SHOTS.add(s); long now = System.currentTimeMillis(); Card old = CARDS.peekLast(); boolean more = now - fired < 4000 && old != null && old.title.startsWith(L("ПУСК", "AWAY")); salvo = more ? salvo + 1 : 1; fired = now;
                // a salvo is one card that counts, not twenty of them
                if (more) { CARDS.pollLast(); CARDS.addLast(new Card(L("ПУСК ×", "AWAY ×") + salvo, L("Залп → ", "Salvo → ") + s.x + " / " + s.z, 0xFFE8605A, now + 6000, 6600)); } else show(L("ПУСК", "AWAY"), vehicle(s.type) + " → " + s.x + " / " + s.z, 0xFFE8605A, 6000, ""); }
            case "lost" -> card(L("СВЯЗЬ ПОТЕРЯНА", "LINK LOST"), L("Уничтожено: ", "Destroyed: ") + vehicle(t.getStringOr("name", "")), 0xFFE8605A);
            case "moved" -> card(t.getStringOr("n", ""), L("Движение перед камерой: ", "Somebody in front of the camera: ") + t.getStringOr("by", "?"), 0xFFE8605A);
            case "art" -> Gallery.answer(t);
            case "link" -> AppLink.hear(t); case "linkcode" -> AppLink.coded(t);
            case "code" -> Minecraft.getInstance().setScreen(new CodeScreen(net.minecraft.core.BlockPos.of(t.getLongOr("pos", 0))));
            case "board" -> { news = list(t, "news"); ads = list(t, "ads"); }
            case "linknote" -> { if (!OsScreen.watching("link")) note(L(t.getStringOr("ru", ""), t.getStringOr("en", ""))); }          // the program itself shows it, and the code on it is not to be covered
            case "replay" -> com.monolith.f35b.client.KillCam.play(t); case "relic.scene" -> com.monolith.f35b.client.SceneScreen.play(t); case "story" -> AppStory.told(t); case "story.scene" -> com.monolith.f35b.client.StoryScene.play(t);
            case "season" -> { AppSeason.data = t; AppSeason.at = System.currentTimeMillis(); } case "npc" -> AppNpc.data = t;
            case "scene" -> com.monolith.f35b.client.Scene.play(t); case "shake" -> com.monolith.f35b.client.BlastClient.shake = Math.max(com.monolith.f35b.client.BlastClient.shake, Math.min(6, t.getFloatOr("k", 0)));
            case "trailer" -> com.monolith.f35b.client.trailer.Film.told(t);
            case "charges" -> com.monolith.f35b.client.ChargeClient.told(t);
            case "tech.works", "tech.unit", "tech.radar", "tech.calls" -> com.monolith.f35b.client.tech.TechClient.told(op, t);
            case "mien" -> com.monolith.f35b.client.act.ActClient.told(t);
            case "life" -> com.monolith.f35b.client.life.LifeClient.life(t); case "down" -> com.monolith.f35b.client.life.LifeClient.down(t); case "year" -> com.monolith.f35b.client.life.LifeClient.year(t); case "fit" -> com.monolith.f35b.client.life.LifeClient.fit(t);
            case "kill" -> card(L("ПОДБИТ: ", "DESTROYED: ") + vehicle(t.getStringOr("type", "")), (t.getStringOr("who", "").isEmpty() ? "" : t.getStringOr("who", "") + "  ·  ") + t.getIntOr("far", 0) + L(" м", " m"), 0xFF4CD08C);
            case "trophy" -> card(L("ТРОФЕЙ: ", "TROPHY: ") + vehicle(t.getStringOr("type", "")), t.getStringOr("how", "").equals("stolen") ? L("Угнан у: ", "Taken from: ") + t.getStringOr("from", "?") : L("Поднят из обломков. Был у: ", "Raised from a wreck. Belonged to: ") + t.getStringOr("from", "?"), 0xFFF0B04A);
            case "trophies" -> AppsDuel.Hangar.data = t; case "arena" -> AppsDuel.Arena.data = t;
            case "note" -> note(named(L(t.getStringOr("ru", ""), t.getStringOr("en", ""))));
            case "shop" -> ShopScreen.hear(t);
            case "grave" -> { if (route == null) lead(t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0), L("Место гибели", "Where you died")); }
            case "lead" -> { int[] to = {t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0)}; if (route == null || !java.util.Arrays.equals(route, to)) lead(to[0], to[1], to[2], t.getStringOr("n", "")); }
            case "k.no" -> AppSkin.refused = L(t.getStringOr("ru", ""), t.getStringOr("en", ""));
            case "auction" -> AppAuction.hear(t);
            case "mines" -> com.monolith.f35b.client.MineClient.hear(t);
            case "ops", "ops.way" -> com.monolith.f35b.client.OpsClient.hear(op, t);
            case "race.all", "race.go", "race.beat" -> com.monolith.f35b.client.RaceClient.hear(op, t);
            case "wounded" -> wounded(t);
            case "burglar" -> card(L("СИГНАЛИЗАЦИЯ!", "CAR ALARM!"), vehicle(t.getStringOr("name", "")) + ", " + t.getStringOr("at", "") + (t.getStringOr("by", "").isEmpty() ? "" : ": " + t.getStringOr("by", "")), 0xFFE8605A);
            case "theft" -> card(L("УГОН!", "STOLEN!"), t.getStringOr("by", "?") + L(" уезжает на: ", " drives off in: ") + vehicle(t.getStringOr("name", "")), 0xFFE8605A);
            case "up" -> AppsMedia.uploadNext(t); case "shelf", "shelf.got" -> Lib.hear(op, t);
            default -> Lands.hear(op, t);
        }
    }
    /** A card for a message, in the language of whoever reads it. */
    private static void tell(Msg m) { String shot = m.moves() ? "" : m.pic; int ms = shot.isEmpty() ? m.ch.startsWith("d:") ? 8000 : 6000 : 11000, c = m.sos ? 0xFFE8605A : accent(); if (NOTED.add(m.id)) event(head(m), body(m), c, ms, m.ch, shot); else show(head(m), body(m), c, ms, shot); }
    private static String head(Msg m) { return (m.ch.startsWith("d:") ? "✉ " : m.ch.equals("all") ? "" : m.ch.startsWith("c:") ? (Lands.ALL.containsKey(m.ch.substring(2)) ? Lands.ALL.get(m.ch.substring(2)).tag() + " · " : "") : m.ch.substring(2) + " · ") + m.by; }
    private static String body(Msg m) { return m.moves() ? Stick.word(m) + (m.text.isEmpty() ? "" : " · " + m.shown()) : !m.fk.isEmpty() ? (m.file() + (m.text.isEmpty() ? "" : " · " + m.shown())) : m.text.isEmpty() ? L("Фото. Открой чат, чтобы рассмотреть", "A photo. Open the chat to look at it") : m.shown(); }
    /** Messages that lie in the inbox already, by their numbers. */
    private static final java.util.Set<Long> NOTED = new java.util.HashSet<>();
    /** A field of the news in the language of the reader. */
    static String T(CompoundTag c, String k) { String t = c.getStringOr(k + "_t", ""); return !t.isEmpty() && !own && !c.getStringOr("lang", "").equals(russian ? "ru" : "en") ? t : c.getStringOr(k, ""); }
    private static Msg add(CompoundTag t) {
        Msg m = new Msg(); m.id = t.getLongOr("id", 0); m.time = t.getLongOr("time", 0); m.ch = t.getStringOr("ch", "all"); m.who = t.getStringOr("who", ""); m.by = t.getStringOr("by", "?"); m.text = t.getStringOr("text", ""); m.pic = t.getStringOr("pic", ""); m.to = t.getStringOr("to", ""); m.toname = t.getStringOr("toname", ""); m.sos = t.getBooleanOr("sos", false); m.lang = t.getStringOr("lang", ""); m.tr = t.getStringOr("tr", ""); m.via = t.getStringOr("via", ""); m.far = t.getStringOr("far", ""); m.quiet = t.getBooleanOr("quiet", false);
        m.fk = t.getStringOr("fk", ""); m.fn = t.getStringOr("fn", ""); m.fs = t.getLongOr("fs", 0); m.ft = t.getIntOr("ft", 0); m.fh = t.getStringOr("fh", ""); m.fo = t.getStringOr("fo", ""); m.fz = t.getLongOr("fz", 0); if (!m.fh.isEmpty()) m.kept = Saved.has(m);
        m.st = t.getStringOr("st", ""); m.sign = t.getStringOr("ms", ""); if (!m.pic.isEmpty() && t.contains("mv")) m.mv = com.monolith.f35b.os.Moving.read(t.getStringOr("mv", ""));
        List<Msg> l = CHAT.computeIfAbsent(m.ch, k -> new ArrayList<>()); l.add(m); while (l.size() > 120) l.remove(0);
        return m;
    }
    public static int fresh() { int n = 0; for (int v : FRESH.values()) n += v; return n; }
    /** Things in the inbox that are not messages and have not been looked at. */
    public static int news() { int n = 0; for (Note q : LOG) if (q.ch().isEmpty() && q.n() > seenLog) n++; return n; }
    /** Everything that waits to be read. */
    public static int unread() { return fresh() + news(); }
    /** The talk is before my eyes: nothing in it is new any more, and the server is told up to where I have read. */
    static void read(String ch) {
        FRESH.remove(ch); List<Msg> l = CHAT.get(ch); if (l == null || l.isEmpty()) return; long at = l.get(l.size() - 1).time;
        if (at > READ.getOrDefault(ch, 0L)) { READ.put(ch, at); send("read", "ch", ch, "t", at); }
    }
    public static Media.Station station(String id) { if (id.startsWith("web/")) return Tubes.station(id); for (Media.Station s : stations) if (s.id().equals(id)) return s; return null; }
    public static String name(Media.Station s) { return L(s.name(), s.en()); }
    public static String title(Media.Track t) { int i = t.title().indexOf('|'); return i < 0 ? t.title() : L(t.title().substring(0, i), t.title().substring(i + 1)); }
    public static ItemStack icon(String type) { Workshop.Recipe r = Workshop.ALL.get(type); return r == null ? ItemStack.EMPTY : ICONS.computeIfAbsent(type, k -> new ItemStack(r.item())); }
    private static final Map<String, ItemStack> ICONS = new java.util.HashMap<>();
    public static String vehicle(String type) { return Component.translatable("entity.monolith_f35b." + type).getString(); }

    // ------------------------------------------------------------------ in the pocket
    public static boolean carried() { var p = Minecraft.getInstance().player; if (p == null) return false; for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(OsBlocks.PDA)) return true; return false; }
    private static boolean pocket;
    /** The server names what is not ours by its number, {minecraft:diamond}: the word for it is put here, in the language of the game. */
    public static String named(String s) { int a = s.indexOf('{'), b = s.indexOf('}', a + 1); if (a < 0 || b < 0) return s; var k = net.minecraft.resources.Identifier.tryParse(s.substring(a + 1, b)); return s.substring(0, a) + (k == null ? "?" : new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(k)).getHoverName().getString()) + named(s.substring(b + 1)); }
    public static void note(String s) { card("МОНОЛИТ ОС", s, accent(), 3500); }
    public static void card(String title, String text, int colour) { event(title, text, colour, 6000, "", ""); }
    private static void card(String title, String text, int colour, int ms) { if (ms > 4000) event(title, text, colour, ms, "", ""); else show(title, text, colour, ms, ""); }
    /** News from somebody else: shown, and kept in the inbox. @param ch the talk it belongs to, if it is a message @param pic a photograph that came with it */
    private static void event(String title, String text, int colour, int ms, String ch, String pic) {
        LOG.add(new Note(++logged, stamp != 0 ? stamp : Cast.now(), title, text, colour, ch, pic)); while (LOG.size() > 80) LOG.remove(0);
        if (stamp == 0) show(title, text, colour, ms, pic);
    }
    private static void show(String title, String text, int colour, int ms, String pic) {
        if (CARDS.size() > 4) CARDS.pollFirst(); CARDS.addLast(new Card(title, text, colour, System.currentTimeMillis() + ms, ms, pic)); sound(MonolithF35B.SND_OS_NOTE, 0.6f);
    }
    public static void sound(SoundEvent e, float v) { if (set.sounds) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(e, 1f, v)); }
    private static Object level;
    /** For how long he has been in this world. */
    private static int here;
    private static void tick(Minecraft mc) {
        SHOTS.removeIf(s -> System.currentTimeMillis() - s.at > 2500); Saved.tick(); Lib.tick();
        if (mc.level == null || mc.player == null) { here = 0; WelcomeScreen.leave(); Shots.film(false); if (hello || !stations.isEmpty() || level != null) { Cast.leave(); Store.leave(); Saved.leave(); Lib.leave(); Tubes.leave(); CHAT.clear(); FRESH.clear(); READ.clear(); LOG.clear(); NOTED.clear(); PicUp.leave(); ClipUp.leave(); VoiceNote.cancel(); Play.stop(); clip = 0; SHOTS.clear(); WAIT.clear(); Lands.leave(); AppLink.leave(); com.monolith.f35b.client.voice.Talker.leave(); guns = doors = men = marks = fleet = cams = news = ads = List.of(); stations = List.of(); live = new CompoundTag(); route = null; hello = false; freq = ""; CARDS.clear(); Atlas.leave(); level = null; save(); } return; }
        tick++; if (++here == 18) send("hi.here"); WelcomeScreen.tick(mc);
        Atlas.tick(tick);
        if (level != mc.level) { level = mc.level; russian = RU.contains(mc.getLanguageManager().getSelected()); }
        if (tick % 20 == 0) { pocket = carried(); russian = RU.contains(mc.getLanguageManager().getSelected()); if (pocket && !hello) send("hello"); if (tick == 40 && set.deaf) send("voice", "deaf", true); }
        if (pocket && tick % 40 == 0 && !(mc.screen instanceof FireMapScreen)) FireMapScreen.look(mc.player.getX(), mc.player.getZ(), tick / 40 * 20);
        if (pocket && tick % 60 == 0 && !(mc.screen instanceof OsScreen)) send("poll");
        while (com.monolith.f35b.client.KeyBinds.PDA.consumeClick()) if (carried()) OsScreen.open(true); else mc.player.displayClientMessage(Component.literal(L("Нужен КПК в инвентаре", "You need a pocket computer")), true);
        if (route != null && Math.hypot(route[0] + 0.5 - mc.player.getX(), route[2] + 0.5 - mc.player.getZ()) < 4) { note(L("Вы на месте: ", "You have arrived: ") + routeName); route = null; }
        if (!WAIT.isEmpty() && tick % 10 == 0) for (Msg m : List.copyOf(WAIT)) if (System.currentTimeMillis() - m.came > 3500) { WAIT.remove(m); tell(m); }
        if (tick % 200 == 0) save();
        Updates.tick(tick);
        Store.tick(); Pics.tick(); PicUp.tick(); ClipUp.tick(); Reel.tick(); Cast.tick(mc); Play.tick(mc); AppsMedia.tick(); Gallery.beat(); Shots.tick(mc);
    }
    private static final String[] WINDS_RU = {"к северу", "к северо-востоку", "к востоку", "к юго-востоку", "к югу", "к юго-западу", "к западу", "к северо-западу"}, WINDS_EN = {"north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"};
    /** Somebody of ours is down: how far and which way. In an ambulance it is a call, and the way there is laid out at once. */
    private static void wounded(CompoundTag t) {
        var p = Minecraft.getInstance().player; if (p == null) return; int x = t.getIntOr("x", 0), y = t.getIntOr("y", 0), z = t.getIntOr("z", 0); double dx = x + .5 - p.getX(), dz = z + .5 - p.getZ(); int far = (int) Math.hypot(dx, dz), k = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(dx, -dz)) / 45), 8); String n = t.getStringOr("n", "?");
        card(L("РАНЕН: ", "WOUNDED: ") + n, far + L(" м ", " m ") + L(WINDS_RU[k], WINDS_EN[k]) + ", " + x + " / " + z, 0xFFE8605A, 7000);
        if (t.getBooleanOr("doc", false) && route == null) lead(x, y, z, L("Раненый ", "Wounded ") + n);
    }
    public static void lead(int x, int y, int z, String name) { route = new int[]{x, y, z}; routeName = name; note(L("Маршрут: ", "Route: ") + name); }

    private static void hud(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance(); if (mc.player == null || mc.options.hideGui) return;
        if (Shots.filming() && !AppsMedia.Finder.open) { int s = Shots.seconds(); if (System.currentTimeMillis() / 500 % 2 == 0) g.fill(4, 5, 9, 10, 0xFFE84A3C); g.drawString(mc.font, s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60, 12, 4, 0xFFFFD8D2); }
        boolean screen = mc.screen instanceof OsScreen;
        if (!screen) { cards(g, g.guiWidth() - 4, mc.screen == null ? Lands.below(g.guiWidth()) : 4); if (mc.screen == null) Lands.hud(g, d); } AppVoice.hud(g);
        if (screen) return; var f = mc.font; if (!pocket) { shots(g, f); return; }
        MiniMap.draw(g, d);
        if (route != null && set.hudRoute && !com.monolith.f35b.client.RaceClient.on) {                       // in a race the rings and the clock stand there
            double dx = route[0] + 0.5 - mc.player.getX(), dz = route[2] + 0.5 - mc.player.getZ(); int m = (int) Math.hypot(dx, dz);
            float a = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
            String far = "  " + (m < 1000 ? m + L(" м", " m") : m / 100 / 10.0 + L(" км", " km")); int w = net.minecraft.util.Mth.clamp(f.width(routeName + far) + 12, 120, 190), room = w - 12 - f.width(far), x = g.guiWidth() / 2, y = 26; g.fill(x - w / 2, y, x + w / 2, y + 22, 0xA00C1414); g.fill(x - w / 2, y + 21, x + w / 2, y + 22, accent());
            int px = x + (int) (net.minecraft.util.Mth.clamp(a / 90f, -1, 1) * (w / 2 - 6)); g.fill(x, y + 2, x + 1, y + 5, 0x80FFFFFF);
            for (int i = 0; i < 4; i++) g.fill(px - i, y + 3 + i, px + i + 1, y + 4 + i, accent());
            g.drawCenteredString(f, (f.width(routeName) <= room ? routeName : f.plainSubstrByWidth(routeName, room - 6) + "…") + far, x, y + 11, 0xFFE8F0EC);
        }
        shots(g, f);
        if (Cast.on || Cast.playing()) { String s = "♪ " + (Cast.on ? Cast.near(Cast.freq) == null ? Cast.freq + " MHz" : name(Cast.near(Cast.freq)) : Cast.title(Cast.song)); s = f.plainSubstrByWidth(s, 130); g.drawString(f, s, MiniMap.beside(), 4, 0xB0D8F0E4); }
    }
    /** Seconds until it comes down, for whoever has fired. */
    private static void shots(GuiGraphics g, net.minecraft.client.gui.Font f) {
        long now = System.currentTimeMillis(); SHOTS.removeIf(s -> now - s.at > 2500); int y = 52;
        if (SHOTS.size() > 3) {                                               // many at once: one line for all of them
            long next = Long.MAX_VALUE; int fly = 0; boolean hit = false; for (Shot s : SHOTS) if (s.at > now) { fly++; next = Math.min(next, s.at - now); } else hit = true;
            String a = L("Залп: ", "Salvo: ") + (fly > 0 ? L("летит ", "flying ") + fly + "  " + String.format("%.1f", next / 1000.0) : L("УДАР", "IMPACT")); int w = f.width(a) + 14, x = g.guiWidth() / 2 - w / 2; g.fill(x, y, x + w, y + 13, hit ? 0xD0A82A1E : 0xB0241414); g.fill(x, y, x + 2, y + 13, 0xFFE8605A); g.drawString(f, a, x + 8, y + 3, 0xFFFFE0D8); return;
        }
        for (Shot s : SHOTS) { long left = s.at - now; String a = left > 0 ? vehicle(s.type) + "  " + String.format("%.1f", left / 1000.0) : vehicle(s.type) + L("  УДАР", "  IMPACT"); int w = f.width(a) + 14, x = g.guiWidth() / 2 - w / 2; g.fill(x, y, x + w, y + 13, left > 0 ? 0xB0241414 : 0xD0A82A1E); g.fill(x, y, x + 2, y + 13, 0xFFE8605A); g.drawString(f, a, x + 8, y + 3, 0xFFFFE0D8); y += 15; if (y > 100) break; }
    }
    private static Boolean phone;
    static boolean phone() { if (phone == null) phone = com.monolith.f35b.client.Layout.phone(); return phone; }
    static void cards(GuiGraphics g, int right, int y) {
        long now = System.currentTimeMillis(); CARDS.removeIf(c -> c.till < now); Minecraft mc = Minecraft.getInstance(); boolean inside = mc.screen instanceof OsScreen; if (!set.hudNotes && !inside) return;
        var f = mc.font;
        if (inside && OsScreen.watching("chat")) return;                                                   // the talk itself is before his eyes, with the inbox beside it: cards would only lie over what they tell of
        if (!inside && phone()) y = Math.max(y, g.guiHeight() / 10 + 3);          // a phone's launcher lays a row of its own buttons over the top of the screen: under it, a card cannot be read
        int wait = unread();
        if (wait > 0 && !inside && pocket) {                                                                 // stays until it is read: a card is gone in a few seconds, and in a fight nobody looks at the corner
            String s = "✉ " + wait + L(" · открой КПК", " · open the PDA"); int w = f.width(s) + 12, x = right - w; boolean lit = now / 700 % 2 == 0;
            g.fill(x, y, x + w, y + 13, 0xE4121A1C); g.fill(x, y, x + 2, y + 13, lit ? 0xFFFF6050 : accent()); g.drawString(f, s, x + 7, y + 3, lit ? 0xFFFFE8E0 : 0xFFDCE6E2); y += 16;
        }
        for (Card c : CARDS) {
            boolean photo = !c.pic.isEmpty() && !inside; int w = photo ? 176 : 156, in = (int) Math.min(w + 8, Math.min((c.till - now) / 2, (c.ms - (c.till - now)) / 2 + 20)); int x = right + 8 - in;
            var l = f.split(Component.literal(c.text), w - 14); int n = Math.min(3, l.size()), pw = w - 14, ph = photo ? pw * 9 / 16 : 0, h = 15 + n * 10 + (photo ? ph + 4 : 0);
            g.fill(x, y, x + w, y + h, 0xE4121A1C); g.fill(x, y, x + 2, y + h, c.colour); g.drawString(f, f.plainSubstrByWidth(c.title, w - 14), x + 7, y + 4, c.colour);
            for (int i = 0; i < n; i++) g.drawString(f, l.get(i), x + 7, y + 15 + i * 10, 0xFFDCE6E2);
            if (photo) {                                                                                      // what was sent is seen at once, without opening anything
                int px = x + 7, py = y + 15 + n * 10; g.fill(px, py, px + pw, py + ph, 0xFF0A0F10); Pics.Pic p = Pics.sent(c.pic);
                if (p != null && p.id != null) { Ui u = new Ui(); u.g = g; u.fit(p.id, p.w, p.h, px, py, pw, ph); } else { float k = Store.progress(c.pic); String s = k >= 0 ? L("загрузка ", "loading ") + (int) (k * 100) + "%" : L("загрузка…", "loading…"); g.drawString(f, s, px + (pw - f.width(s)) / 2, py + ph / 2 - 4, 0xFF73837D); }
            }
            y += h + 3;
        }
    }
    private Os() { }
}
