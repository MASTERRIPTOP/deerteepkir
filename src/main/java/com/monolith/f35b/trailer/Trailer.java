package com.monolith.f35b.trailer;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.MissileEntity;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.Strikes;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.physics.Sprung;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCameraPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * The trailer: one order and the game plays a film of its own, in a world of its own, and whoever gave the order only has to record his screen.
 * Here is the director: he builds the sets, brings the cast on, counts the ticks and lets happen what the script says. The eye is the player's own game,
 * which counts the same ticks. Nothing outside the studio is touched, and whoever watches gets back where he was, as he was.
 */
public final class Trailer {
    public static final ResourceKey<Level> WORLD = ResourceKey.create(Registries.DIMENSION, MonolithF35B.id("studio"));
    public static final String TAG = "monolith_trailer";
    /** A shot shown alone begins so many ticks before its first picture, with nothing to be seen: what was fired in the shots before it has to be in the air. */
    private static int pre(Plan p, int shot) {
        if (shot == Plan.I) return Math.max(40, p.start[Plan.I] - Script.topol(p, 3) + 4);        // the big ones that come up through the clouds were sent in the salvo
        if (shot == Plan.J) return Math.max(70, p.start[Plan.J] - firstHit(p) + 4);               // and what falls on the base is three seconds on its way
        return 0;
    }
    /** The tick at which the first rocket for the base is ordered, see events. */
    private static int firstHit(Plan p) { int big = p.start[Plan.K] - 28, span = Math.max(HITS.length - 1, big - 3 - (p.start[Plan.J] + 12)); return big - 3 - span - 60; }
    private static final int BUILD = 0, RUN = 1, ASK = 2;
    private static final String HELP = "Трейлер MONOLITH: ARSENAL\n/trailer build: построить студию\n/trailer play [vertical] [flip] [safe] [nomusic]: показать весь ролик. vertical: кадр лежит на боку, запись экрана потом повернуть на 90° по часовой стрелке; flip: на другой бок; safe: кадр не повёрнут, важное в полосе 9:16 по центру; nomusic: без музыки\n/trailer shot <кадр> [то же]: один кадр (A1 A2 B C D E E2 E3 F G H I J K)\n/trailer stop: остановить и вернуться\n/trailer clear: убрать студию\n/trailer status: длины кадров и что со студией\nМузыка: свой файл monolith_trailer.mp3 (или .ogg, .wav) в папке config игры, с которой идёт запись. Числа: config/monolith_trailer.json\nВторой фильм, «Бой танков всех стран»: то же со словом ultra. /trailer build ultra, /trailer play ultra [vertical] [nomusic] [from <кадр>] [to <кадр>], /trailer shot ultra <кадр>. Музыка: monolith_ultra.mp3, числа: config/monolith_trailer_ultra.json";

    static final class Show {
        UUID who; Plan plan; int stage = BUILD, only = -1, first, last, pre, done, wait; boolean upright, flip, music, safe;
        /** The second film has a director of its own, {@link Ultra}: what he keeps of this showing. */
        Ultra.Cast ultra;
        /** Where the film is, in its own ticks and parts of them, and when that was last reckoned. */
        double clock; long stamp;
        /** The second film: somebody else sets the pace of the game (who records it picture by picture), and the film keeps step with the game; the film has stopped the game. */
        boolean paced, froze, held;
        Entity dolly; final Entity[] unit; final SoldierEntity[] man = new SoldierEntity[Script.MEN];
        final DroneEntity[] geran = new DroneEntity[Lot.RAMPS.length], quad = new DroneEntity[2], flight = new DroneEntity[Script.FLIGHT]; final RigEntity[] gun = new RigEntity[2];
        final Script.Pose pose = new Script.Pose(); final Script.Man m = new Script.Man(); final Script.Cam cam = new Script.Cam();
        int steps, late;
        /** The hull of every unit on its springs, and what is needed to see how it is led: when and where it last was, how fast, how many rockets it had sent, where its front wheels point. */
        final Sprung[] body; final double[] bodyAt, steer; final V3[] bodyPos, bodyVel; final int[] bodyShots; double rocked;
        Show(int units) { unit = new Entity[units]; body = new Sprung[units]; bodyAt = new double[units]; steer = new double[units]; bodyPos = new V3[units]; bodyVel = new V3[units]; bodyShots = new int[units]; }
    }
    private static MinecraftServer server;
    private static Show show;
    private static final Map<ServerPlayer, Integer> BACK = new WeakHashMap<>();
    /** What the last showing was like, for whoever wants to know afterwards: ticks shown, ticks that came late. */
    public static String last = "";
    /** How many ticks a showing stays on after its last tick has been staged. */
    private static final int TAIL = 8;
    /**
     * The tick of the film the showing is at on this side, or -1e9 when nothing is shown: for whoever wants to know whether both sides keep step.
     * A showing that goes by the clock on the wall is told as of this moment, not as of the server's last tick, which on a busy machine may be a while ago.
     */
    public static double clock() { Show s = show; return s == null || s.stage != RUN ? -1e9 : s.plan.ultra() && !s.paced ? s.clock + (System.nanoTime() - s.stamp) / 5.0e7 : s.clock; }

    public static boolean here(Level l) { return l != null && l.dimension() == WORLD; }
    public static boolean showing() { return show != null; }
    /** The films are shot in a world of one's own. A server that players live on has no such command at all, unless whoever starts it says so: java -Dmonolith.trailer=true. */
    private static final boolean ON_SERVERS = Boolean.getBoolean("monolith.trailer");
    private static boolean may(CommandSourceStack s) { return !(s.getEntity() instanceof ServerPlayer p) || Staff.commander(p); }
    private static int say(CommandSourceStack s, String t) { s.sendSuccess(() -> Component.literal(t), false); return 1; }
    private static int no(CommandSourceStack s, String t) { s.sendFailure(Component.literal(t)); return 0; }
    private static void say(ServerPlayer p, String t) { if (p != null) p.sendSystemMessage(Component.literal(t)); }
    private static ServerPlayer player(UUID id) { return server == null ? null : server.getPlayerList().getPlayer(id); }

    public static void init() {
        SuggestionProvider<CommandSourceStack> shots = (c, b) -> SharedSuggestionProvider.suggest(Plan.SHOTS, b), how = (c, b) -> SharedSuggestionProvider.suggest(List.of("vertical", "vertical nomusic", "nomusic", "vertical flip", "safe"), b),
                shots2 = (c, b) -> SharedSuggestionProvider.suggest(Plan.ULTRA_SHOTS, b), how2 = (c, b) -> SharedSuggestionProvider.suggest(List.of("vertical", "vertical nomusic", "nomusic", "to D8", "from D1", "safe"), b);
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> { if (env == net.minecraft.commands.Commands.CommandSelection.DEDICATED && !ON_SERVERS) return; d.register(literal("trailer").requires(Trailer::may).executes(c -> say(c.getSource(), HELP))
                .then(literal("build").executes(c -> build(c.getSource(), 0)).then(literal(Plan.ULTRA).executes(c -> build(c.getSource(), 1))))
                .then(literal("play").executes(c -> play(c.getSource(), "", -1, ""))
                        .then(literal(Plan.ULTRA).executes(c -> play(c.getSource(), Plan.ULTRA, -1, "")).then(argument("how", StringArgumentType.greedyString()).suggests(how2).executes(c -> play(c.getSource(), Plan.ULTRA, -1, StringArgumentType.getString(c, "how")))))
                        .then(argument("how", StringArgumentType.greedyString()).suggests(how).executes(c -> play(c.getSource(), "", -1, StringArgumentType.getString(c, "how")))))
                .then(literal("shot")
                        .then(literal(Plan.ULTRA).then(argument("shot", StringArgumentType.word()).suggests(shots2).executes(c -> shot(c.getSource(), Plan.ULTRA, StringArgumentType.getString(c, "shot"), ""))
                                .then(argument("how", StringArgumentType.greedyString()).suggests(how2).executes(c -> shot(c.getSource(), Plan.ULTRA, StringArgumentType.getString(c, "shot"), StringArgumentType.getString(c, "how"))))))
                        .then(argument("shot", StringArgumentType.word()).suggests(shots).executes(c -> shot(c.getSource(), "", StringArgumentType.getString(c, "shot"), ""))
                                .then(argument("how", StringArgumentType.greedyString()).suggests(how).executes(c -> shot(c.getSource(), "", StringArgumentType.getString(c, "shot"), StringArgumentType.getString(c, "how"))))))
                .then(literal("go").executes(c -> go(c.getSource())))
                .then(literal("stop").executes(c -> stop(c.getSource())))
                .then(literal("clear").executes(c -> clear(c.getSource())))
                .then(literal("status").executes(c -> status(c.getSource())))); });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { end(false); for (ServerPlayer p : List.copyOf(s.getPlayerList().getPlayers())) home(p); });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { server = null; show = null; Studio.job = null; BACK.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> tick());
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> { if (Files.exists(file(s, h.player.getUUID()))) BACK.put(h.player, 40); });
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(() -> { if (show != null && show.who.equals(h.player.getUUID())) end(false); }));
    }

    // ------------------------------------------------------------------ the world of the studio
    /**
     * A flat, empty world of its own, put up when it is first wanted: a server that never films never has it. What is built in it stays on the disk,
     * so after a restart it only has to be put up again, from the same description.
     */
    private static ServerLevel world() {
        MinecraftServer s = server; if (s == null) return null;
        if (s.getLevel(WORLD) != null) return s.getLevel(WORLD);
        try (java.io.InputStream in = Trailer.class.getResourceAsStream("/data/monolith_f35b/trailer/studio.json")) {
            var json = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
            var stem = net.minecraft.world.level.dimension.LevelStem.CODEC.parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, s.registryAccess()), json).getOrThrow();
            var a = (com.monolith.f35b.mixin.WorldsMixin) s; var d = s.getWorldData();
            ServerLevel l = new ServerLevel(s, a.monolith$executor(), a.monolith$storage(), new net.minecraft.world.level.storage.DerivedLevelData(d, d.overworldData()), WORLD, stem, d.isDebugWorld(),
                    net.minecraft.world.level.biome.BiomeManager.obfuscateSeed(d.worldGenOptions().seed()), List.of(), false, s.overworld().getRandomSequences());
            a.monolith$levels().put(WORLD, l);
            net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents.LOAD.invoker().onWorldLoad(s, l);
            if (show == null) { force(l, false); force(l, 1, false); }                            // a showing that a crash cut short may have left the lot awake
            return l;
        } catch (Exception e) { System.err.println("[monolith_f35b] trailer: no world for the studio: " + e); return null; }
    }
    /** The whole lot and a ring around it stay awake while something is shown: what stands far from the eye has to go on living. */
    private static void force(ServerLevel l, boolean on) { for (int x = -9; x <= 8; x++) for (int z = -9; z <= 8; z++) l.setChunkForced(x, z, on); }
    /** The same for one of the two lots: 0 the first film's, 1 the field of the second. */
    private static void force(ServerLevel l, int lot, boolean on) { if (lot == 0) { force(l, on); return; } for (int x = -9; x <= 8; x++) for (int z = -9; z <= 8; z++) l.setChunkForced(x + Pitch.OX / 16, z, on); }
    /** The studio is the film's alone: whatever is in it that is not a player belongs to a showing, this one or one that was cut short. */
    private static void sweep(ServerLevel l) { List<Entity> rest = new ArrayList<>(); for (Entity e : l.getAllEntities()) if (!(e instanceof Player)) rest.add(e); rest.forEach(Entity::discard); }

    // ------------------------------------------------------------------ the orders
    private static int build(CommandSourceStack src, int lot) {
        if (show != null) return no(src, "Идёт показ: сначала /trailer stop");
        if (Studio.job != null) return no(src, "Студия уже строится: " + (int) (Studio.job.part() * 100) + "%");
        ServerLevel l = world(); if (l == null) return no(src, "Мир студии не поднялся: смотри журнал сервера");
        force(l, lot, true);
        Studio.begin(l, lot, true, null, n -> { if (show == null) force(l, lot, false); Studio.forget(); src.sendSuccess(() -> Component.literal(lot == 1 ? "Поле стоит: обелиск, площадь с бассейном, город, река с 11 мостами, рубеж, 11 капониров с прожекторами и флагами. Поставлено блоков: " + n + ". Дальше: /trailer play ultra" : "Студия стоит: стена с воротами, дорога, серпантин, лес с поляной, база. Поставлено блоков: " + n + ". Дальше: /trailer play"), true); });
        if (lot == 1) return say(src, "Строю поле второго фильма в мире студии, это несколько секунд…");
        return say(src, "Строю студию в её собственном мире, это несколько секунд…");
    }
    private static int clear(CommandSourceStack src) {
        if (show != null) return no(src, "Идёт показ: сначала /trailer stop");
        if (Studio.job != null) return no(src, "Студия сейчас строится, подожди");
        ServerLevel l = world(); if (l == null) return no(src, "Мира студии нет: убирать нечего");
        force(l, true); sweep(l);
        Studio.begin(l, false, null, n -> {
            force(l, false);
            if (!Studio.stands(l, 1)) { Studio.forget(); src.sendSuccess(() -> Component.literal("Студия убрана: снято блоков " + n + ", актёров и техники не осталось"), true); return; }
            force(l, 1, true); Studio.begin(l, 1, false, null, m -> { force(l, 1, false); Studio.forget(); src.sendSuccess(() -> Component.literal("Студия и поле убраны: снято блоков " + (n + m) + ", актёров и техники не осталось"), true); });
        });
        return say(src, "Убираю студию…");
    }
    private static int status(CommandSourceStack src) {
        Plan p = Plan.read(FabricLoader.getInstance().getConfigDir()); StringBuilder b = new StringBuilder("Трейлер: " + String.format(java.util.Locale.ROOT, "%.2f", p.total() / 20.0) + " с, bpm " + p.bpm + ", t_drop " + p.drop + ", музыка с " + p.offset + " с");
        for (int i = 0; i < Plan.SHOTS.length; i++) b.append(i == 0 ? "\n" : "  ").append(Plan.SHOTS[i]).append(' ').append(String.format(java.util.Locale.ROOT, "%.2f", p.seconds(i)));
        if (!p.note.isEmpty()) b.append("\n").append(p.note);
        ServerLevel l = server == null ? null : server.getLevel(WORLD);
        b.append("\nСтудия: ").append(l == null ? "мир не поднят" : Studio.stands(l) ? "стоит" : "не построена").append(show == null ? "" : ", идёт показ").append(last.isEmpty() ? "" : "\nПрошлый показ: " + last);
        Plan u = Plan.read(FabricLoader.getInstance().getConfigDir(), Plan.ULTRA);
        b.append("\nВторой фильм (ultra): ").append(String.format(java.util.Locale.ROOT, "%.2f", u.total() / 20.0)).append(" с, ").append(u.names.length).append(" кадров, bpm ").append(u.bpm).append(", t_drop ").append(u.drop).append(", t_drop2 ").append(u.drop2)
                .append(u.note.isEmpty() ? "" : " (" + u.note + ")").append(". Поле: ").append(l == null ? "мир не поднят" : Studio.stands(l, 1) ? "стоит" : "не построено");
        return say(src, b.toString());
    }
    private static int shot(CommandSourceStack src, String film, String name, String how) { Plan p = new Plan(film); int k = p.shot(name); return k < 0 ? no(src, "Нет такого кадра: " + name + ". Есть: " + String.join(" ", p.names)) : play(src, film, k, how); }
    private static int play(CommandSourceStack src, String film, int only, String how) {
        if (!(src.getEntity() instanceof ServerPlayer p)) return no(src, "Показ идёт для игрока, который пишет экран: дай команду из игры");
        if (show != null) return no(src, "Показ уже идёт: /trailer stop");
        if (p.isDeadOrDying() || p.isSleeping()) return no(src, "Сначала встань на ноги");
        if (com.monolith.f35b.war.Arena.here(p.level())) return no(src, "С арены показ не начать: сначала /arena leave");
        if (Studio.job != null) return no(src, "Студия сейчас строится: " + (int) (Studio.job.part() * 100) + "%, подожди");
        ServerLevel l = world(); if (l == null) return no(src, "Мир студии не поднялся: смотри журнал сервера");
        Plan plan = Plan.read(FabricLoader.getInstance().getConfigDir(), film); boolean u = plan.ultra(); int lot = u ? 1 : 0;
        Show s = new Show(u ? UltraScript.UNITS : Script.UNITS); s.who = p.getUUID(); s.plan = plan; s.only = only;
        String h = " " + how.toLowerCase(java.util.Locale.ROOT) + " "; s.safe = h.contains(" safe "); s.upright = h.contains(" vertical ") || s.safe; s.flip = h.contains(" flip "); s.music = !h.contains(" nomusic ");
        s.first = only < 0 ? 0 : s.plan.start[only]; s.last = only < 0 ? s.plan.total() : s.plan.start[only + 1];
        if (u && only < 0) {                                                                     // a part of the second film: from one shot to another
            String[] w = how.trim().split("\\s+");
            for (int i = 0; i + 1 < w.length; i++) { int k = plan.shot(w[i + 1]); if (k >= 0 && w[i].equalsIgnoreCase("from")) s.first = plan.start[k]; if (k >= 0 && w[i].equalsIgnoreCase("to")) s.last = plan.start[k + 1]; }
            if (s.last <= s.first) return no(src, "Кадр после to стоит раньше кадра после from");
        }
        s.pre = s.first - (u ? Ultra.pre(plan, s.first) : only < 0 ? 0 : pre(s.plan, only));
        show = s; force(l, lot, true); boolean stands = Studio.stands(l, lot);
        int far = server.getPlayerList().getViewDistance();
        if (far < 8) say(p, "Дальность прорисовки сервера " + far + " чанков: для трейлера нужно 8 и больше (view-distance в server.properties), иначе края кадра будут пустыми");
        else if (far < 16 && server.isDedicatedServer()) say(p, "Дальность прорисовки сервера " + far + " чанков. Для чистых склеек лучше 16 (view-distance в server.properties) или снимать в одиночном мире: иначе после дальней склейки земля на краю кадра может дорисовываться");
        Studio.begin(l, lot, true, stands && !u ? Studio.BROKEN : null, n -> { Studio.forget(); if (u) ask(s, l); else roll(s, l); });
        if (u) return say(src, stands ? "Готовлю поле к показу…" : "Поля ещё нет: строю, показ начнётся сам…");
        return say(src, stands ? "Готовлю студию к показу…" : "Студии ещё нет: строю, показ начнётся сам…");
    }
    private static int stop(CommandSourceStack src) {
        if (show == null) { if (src.getEntity() instanceof ServerPlayer p && Files.exists(file(server, p.getUUID()))) { home(p); return say(src, "Показа нет; ты возвращён туда, где был"); } return no(src, "Показа нет"); }
        end(false); return say(src, "Показ остановлен");
    }

    /**
     * The second film needs a game that knows it: one that does not would take its plan for the first film's. So the game of whoever watches is asked first,
     * and answers with an order of its own; if no answer comes, the showing is called off and he is told why.
     */
    private static void ask(Show s, ServerLevel l) {
        ServerPlayer p = player(s.who); if (show != s || p == null) { if (show == s) end(false); return; }
        s.stage = ASK; s.wait = 100; CompoundTag t = new CompoundTag(); t.putString("do", "can"); t.putString("film", s.plan.film); OsServer.tell(p, "trailer", t);
    }
    private static int go(CommandSourceStack src) {
        Show s = show; if (s == null || s.stage != ASK || !(src.getEntity() instanceof ServerPlayer p) || !p.getUUID().equals(s.who)) return 0;
        ServerLevel l = server.getLevel(WORLD); if (l == null) { end(false); return 0; }
        s.stage = BUILD; roll(s, l); return 1;
    }

    // ------------------------------------------------------------------ the showing
    /** The sets stand: the cast comes on, whoever watches is taken into the studio, and the clock is set. */
    private static void roll(Show s, ServerLevel l) {
        ServerPlayer p = player(s.who);
        if (show != s || p == null) { if (show == s) end(false); return; }
        if (!keep(p)) { say(p, "Не удалось записать, где ты стоишь: показ не начат"); end(false); return; }
        if (s.plan.ultra()) {
            // The second film slows the game down in four of its shots and stops it for a beat. That is done to the whole game: with others playing on this server it is left out,
            // and so it is when the plan says so (slow_rate 1). When the game is already running at somebody's pace, he is recording: the film touches nothing and keeps step.
            var pace = server.tickRateManager(); s.held = pace.isFrozen(); s.paced = Math.abs(pace.tickrate() - 20f) > 0.05f || s.held;
            if (!s.paced && s.plan.slow < 0.999 && server.getPlayerList().getPlayerCount() > 1) { s.plan.slow = 1; say(p, "На сервере есть другие игроки: замедление и стоп-кадр пропущены, чтобы их игра не тормозила"); }
        }
        sweep(l);
        try { cast(s, l); } catch (RuntimeException e) { System.err.println("[monolith_f35b] trailer: the cast could not come on: " + e); say(p, "Актёры не вышли: " + e.getMessage()); end(false); return; }
        place(s, l, s.pre);
        V3 at = seat(s, s.first);
        p.stopRiding(); p.closeContainer();
        p.teleportTo(l, at.x, at.y, at.z, Set.of(), s.cam.yaw(), s.cam.pitch(), true); p.setGameMode(GameType.SPECTATOR);
        s.clock = s.pre - Plan.LEAD; s.stamp = System.nanoTime(); s.done = s.pre - 1; s.stage = RUN;
        CompoundTag t = new CompoundTag(); t.putString("do", "play"); t.put("plan", s.plan.tag()); t.putInt("first", s.first); t.putInt("last", s.last); t.putInt("at", s.pre); t.putInt("in", Plan.LEAD);
        t.putBoolean("upright", s.upright); t.putBoolean("flip", s.flip); t.putBoolean("music", s.music); t.putBoolean("safe", s.safe); t.putInt("only", s.only); t.putBoolean("paced", s.paced);
        int[] u = new int[s.unit.length]; for (int i = 0; i < u.length; i++) u[i] = s.unit[i] == null ? -1 : s.unit[i].getId(); t.putIntArray("units", u);
        int[] f = new int[s.flight.length]; for (int i = 0; i < f.length; i++) f[i] = s.flight[i] == null ? -1 : s.flight[i].getId(); t.putIntArray("flight", f);
        if (s.ultra != null) Ultra.tell(s, t);
        OsServer.tell(p, "trailer", t);
    }

    private static void tick() {
        if (server == null) return;
        Studio.work();
        for (var it = BACK.entrySet().iterator(); it.hasNext(); ) { var e = it.next(); if (e.getValue() > 0) { e.setValue(e.getValue() - 1); continue; } it.remove(); if (!e.getKey().isRemoved() && (show == null || !show.who.equals(e.getKey().getUUID()))) home(e.getKey()); }
        Show s = show;
        if (s != null && s.stage == ASK && --s.wait < 0) { say(player(s.who), "Твоей игре нужна версия мода с ультра-трейлером: обнови мод у себя и дай команду снова"); end(false); return; }
        if (s == null || s.stage != RUN) return;
        ServerPlayer p = player(s.who); ServerLevel l = server.getLevel(WORLD);
        if (p == null || l == null || p.level() != l) { end(false); return; }                    // gone, or somebody has called him away
        if (p.getCamera() != s.dolly) p.setCamera(s.dolly);
        if (server.getTickCount() % 20 == 0) p.connection.send(new ClientboundSetCameraPacket(s.dolly));      // said again: the first time his game may not have known the thing yet
        // the film goes by the clock on the wall, because the music does; but when the game itself is told to run slower or faster (/tick rate), it keeps step with the game
        long now = System.nanoTime(); int due = 1, trick = 0;
        if (s.plan.ultra()) {
            // The second film sets the pace itself where it runs slow, and goes by the clock on the wall all the same: four of its ticks to one of the game's.
            // When somebody else sets the pace, it counts the game's ticks, and in its slow shots four of its own for each.
            var pace = server.tickRateManager(); double k = 1 / UltraScript.pace(s.plan, Math.max(s.pre, s.clock)); due = (int) Math.ceil(k);
            if (s.paced) s.clock += k;
            else { s.clock += (now - s.stamp) / 5.0e7; float want = (float) (20 * UltraScript.pace(s.plan, Math.max(s.pre, s.clock))); if (Math.abs(pace.tickrate() - want) > 0.05f) pace.setTickRate(want); }
            // nothing is slow and nothing stands still in the dark before a part of the film: that dark is not a piece of the shot before it
            boolean still = s.clock >= s.pre && UltraScript.still(s.plan, s.clock), was = s.froze; if (still != s.froze) { pace.setFrozen(still || s.held); s.froze = still; }
            trick = (k > 1.01 ? 1 : 0) | (was && still ? 2 : 0);
        } else { boolean paced = Math.abs(server.tickRateManager().tickrate() - 20f) > 0.05f; s.clock += paced ? 1 : (now - s.stamp) / 5.0e7; }
        s.stamp = now;
        int n = (int) Math.min(s.last, Math.floor(s.clock)), more = 0;
        if (server.getTickCount() % 10 == 0) { CompoundTag t = new CompoundTag(); t.putString("do", "sync"); t.putDouble("at", s.clock); OsServer.tell(p, "trailer", t); }   // twice a second: where the film is here. A game that heard of the film late, having stood still while the studio arrived, finds its place by it
        while (s.done < n && more++ < 40) { step(s, l, ++s.done); s.steps++; }                   // a server that has slept catches up: the music does not wait
        if (more > due) s.late += more - due;
        if (s.plan.ultra() && s.clock < s.last + 1) Ultra.paced(s, server.overworld().getGameTime(), (trick & 1) != 0, (trick & 2) != 0, Math.min(more, 40));      // while there is film left to stage: the wait after its last tick is not counted as a slow shot
        // The last tick has been staged; whoever watches may be a few ticks behind (his game shows what it has been sent, and that takes a moment), so the end waits for him:
        // his picture stands on the last one meanwhile.
        if (s.clock >= s.last + TAIL) end(true);
    }
    private static void step(Show s, ServerLevel l, int n) {
        place(s, l, n); events(s, l, n); seat(s, Math.max(n, s.first));
    }
    /** Carries whoever watches to where this tick wants him: with the eye, or where the script seats him. */
    private static V3 seat(Show s, int n) {
        if (s.plan.ultra()) { UltraScript.cam(s.plan, n, s.upright, s.cam); V3 at = Ultra.SEAT; s.dolly.snapTo(at.x, at.y, at.z, s.cam.yaw(), s.cam.pitch()); return at; }
        Script.cam(s.plan, n, s.upright, s.cam); V3 at = Script.seat(s.plan, n); if (at == null) at = s.cam.eye;
        s.dolly.snapTo(at.x, at.y, at.z, s.cam.yaw(), s.cam.pitch()); return at;
    }
    /** Over: everybody off, whoever watched goes back. */
    private static void end(boolean whole) {
        Show s = show; show = null; if (s == null || server == null) return;
        if (s.stage == BUILD) Studio.job = null;
        ServerPlayer p = player(s.who); ServerLevel l = server.getLevel(WORLD);
        last = "тики с " + s.pre + " по " + s.done + " из " + s.last + ", нагонять пришлось " + s.late + (whole ? "" : ", остановлен");
        if (p != null) { CompoundTag t = new CompoundTag(); t.putString("do", "stop"); OsServer.tell(p, "trailer", t); home(p); if (whole) say(p, "Показ окончен: " + String.format(java.util.Locale.ROOT, "%.2f", (s.last - s.first) / 20.0) + " с"); }
        if (s.plan.ultra() && s.stage == RUN) { var pace = server.tickRateManager(); if (s.froze) pace.setFrozen(s.held); if (!s.paced && Math.abs(pace.tickrate() - 20f) > 0.05f) pace.setTickRate(20f); }      // the game has its own pace again
        if (l != null && s.plan.ultra()) { if (s.ultra != null) Ultra.over(s, l); sweep(l); force(l, 1, false); }
        else if (l != null) { Studio.wink(l, true); Studio.beams(l, true); sweep(l); force(l, false); }
        Studio.forget();
    }

    // ------------------------------------------------------------------ the cast
    static Entity make(ServerLevel l, String id) {
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(MonolithF35B.id(id))) throw new IllegalStateException("the game knows no " + id);
        Entity e = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(id)).create(l, EntitySpawnReason.COMMAND); e.addTag(TAG); return e;
    }
    private static void cast(Show s, ServerLevel l) {
        if (s.plan.ultra()) { Ultra.cast(s, l); return; }
        Look black = new Look(Look.CUSTOM, "black", 0, 7);
        for (int u = 0; u < s.unit.length; u++) {
            Entity e = make(l, Lot.UNITS[u]);
            if (e instanceof RigEntity r) r.rails = true; else if (e instanceof TankEntity t) t.rails = true;
            e.setAttached(Livery.TYPE, new Livery(Look.CUSTOM, "black")); e.setAttached(Look.BANNER, Emblem.flag(u + 1));        // black, the letter, and its number on its side
            s.unit[u] = e; drive(s, e, u, s.plan, s.pre, s.pose); l.addFreshEntity(e);
        }
        for (int i = 0; i < s.man.length; i++) {
            SoldierEntity m = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.COMMAND); m.addTag(TAG);
            m.stage(black, i == 0 ? Look.RANKS : 2 + i % 3, i == 0); m.setAttached(Look.CHEVRON, Emblem.chevron()); m.setAttached(Look.BANNER, Emblem.flag());
            if (i == 0) m.setAttached(com.monolith.f35b.suit.Style.TYPE, "peaked.3");                                      // the general: an officer's cap, black
            Script.man(s.plan, s.pre, i, s.m); m.stand(s.m.x, s.m.y, s.m.z, s.m.yaw, s.m.act); s.man[i] = m; l.addFreshEntity(m);
        }
        for (int i = 0; i < s.geran.length; i++) { DroneEntity d = (DroneEntity) make(l, "geran2"); d.onRail(Lot.stand(Lot.RAMPS[i][0], Lot.RAMPS[i][1], 0), (float) Lot.FIRE_YAW); s.geran[i] = d; l.addFreshEntity(d); }
        for (int i = 0; i < s.quad.length; i++) { DroneEntity d = (DroneEntity) make(l, "quad"); V3 at = Script.lifter(i).add(Lot.FIRE.mul(0.55)); d.onRail(new V3(at.x, 2.05, at.z), (float) Lot.FIRE_YAW); s.quad[i] = d; l.addFreshEntity(d); }
        for (int i = 0; i < s.flight.length; i++) { DroneEntity d = (DroneEntity) make(l, "geran2"); d.stage(new V3(-60 + i * 6, -46, 90), Lot.FIRE, 0, 0); s.flight[i] = d; l.addFreshEntity(d); }
        for (int i = 0; i < s.gun.length; i++) {                                                 // what the base has against the sky
            RigEntity g = (RigEntity) make(l, "shilka"); g.rails = true; s.gun[i] = g;
            g.st.pos = new V3(i == 0 ? 52.5 : 84.5, g.spec.cg, i == 0 ? 68.5 : 68.5); g.st.q = Quat.fromYawPitchRoll(Lot.FIRE_YAW + 180 + (i == 0 ? 14 : -12), 0, 0); g.st.el = 1.0; g.st.engine = 1; g.applyToEntity(); l.addFreshEntity(g);
        }
        s.dolly = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); s.dolly.addTag(TAG); l.addFreshEntity(s.dolly);
    }
    /**
     * Puts one of the column where the script has it at this tick. Where it goes is the script's; what its hull does on the way is its own:
     * it rides on its springs (see {@link Sprung}), squats and dives, leans out of the bends, rocks when a rocket leaves it, and its front wheels are turned into the bend.
     */
    private static void drive(Show s, Entity e, int u, Plan plan, double n, Script.Pose o) { Script.unit(plan, n, u, o); lead(s, e, u, n, o); }
    /** Leads a machine to where a script has it at a tick, on its springs: for either film. */
    static void lead(Show s, Entity e, int u, double n, Script.Pose o) {
        V3 v = o.q.forward().mul(o.speed);
        Sprung b = s.body[u];
        if (b == null) b = s.body[u] = e instanceof RigEntity r ? Sprung.of(r.spec) : e instanceof TankEntity t ? Sprung.of(t.st.sp) : null;
        double steer = 0;
        if (b != null) {
            double dt = (n - s.bodyAt[u]) / 20; V3 was = s.bodyPos[u];
            // led on from where it was, or put somewhere else by a cut: then it stands there as if it had always stood there
            boolean led = o.shown && was != null && dt > 0 && dt <= 0.25 && o.pos.sub(was).len() < 0.6 + 3 * dt * Math.max(o.speed, s.bodyVel[u].len());
            if (!led) { b.rest(); s.steer[u] = 0; }
            else {
                V3 a = v.sub(s.bodyVel[u]).mul(1 / dt), f = o.q.forward(), fl = new V3(f.x, 0, f.z).norm(), right = new V3(-fl.z, 0, fl.x);
                // what the script asks of a lorry in a hairpin no lorry could take: its hull feels no more than its tyres could hold. Only the heavy ones stand on legs to fire
                double left = Math.max(-3, Math.min(3, -a.dot(right))), bend = -a.dot(right);
                b.step(dt, Math.max(-4, Math.min(4, a.dot(fl))), left, o.speed, o.speed > 0.2 ? ROUGH : 0, e instanceof RigEntity r && r.spec.mass > 20000 ? o.jack : 0);
                if (o.speed < 0.05 && e instanceof RigEntity r && r.shots > 0 && r.spec.mass <= 20000) s.rocked = Math.max(s.rocked, Math.abs(Math.toDegrees(b.pitch)));
                if (e instanceof RigEntity r && !r.spec.tracked && o.speed > 0.5) steer = Math.max(-r.spec.lock, Math.min(r.spec.lock, Math.atan(r.spec.base * bend / (o.speed * o.speed))));
                s.steer[u] += Math.max(-1.1 * dt, Math.min(1.1 * dt, steer - s.steer[u]));
                if (e instanceof RigEntity r && r.shots > s.bodyShots[u] && !r.spec.heavy) b.kick(KICK * (r.shots - s.bodyShots[u]), r.spec.hingeZ);
            }
            s.bodyAt[u] = n; s.bodyPos[u] = o.pos; s.bodyVel[u] = v; if (e instanceof RigEntity r) s.bodyShots[u] = r.shots;
        }
        V3 pos = b == null ? o.pos : o.pos.add(o.q.up().mul(b.heave));
        Quat q = b == null ? o.q : o.q.mul(Quat.axisAngle(new V3(1, 0, 0), b.pitch)).mul(Quat.axisAngle(new V3(0, 0, 1), b.roll)).normalize();
        if (e instanceof RigEntity r) {
            Rig.State st = r.st; st.pos = pos; st.q = q; st.vel = v; st.omega = V3.ZERO; st.engine = 1; st.steer = s.steer[u];
            st.rpm = o.speed > 0.2 ? 0.5 : o.el > 0.01 && o.el < 0.99 ? 0.55 : 0.3; st.rollL += o.speed / 20; st.rollR += o.speed / 20;
            st.jack = o.jack; st.el = o.el * r.spec.elMax; st.lid = o.lid; st.aligned = o.el >= 1 && o.lid >= 1;
            if (b != null) for (int i = 0; i < Math.min(st.wheel.length, b.travel.length); i++) st.wheel[i] = b.travel[i];
            r.applyToEntity();
        } else if (e instanceof TankEntity t) {
            TankModel.State st = t.st; st.pos = pos; st.q = q; st.vel = v; st.omega = V3.ZERO; st.engine = 1; st.rpm = o.speed > 0.2 ? 0.55 : 0.3;
            st.trackL += o.speed / 20; st.trackR += o.speed / 20; st.speedL = st.speedR = o.speed;
            if (b != null) for (int i = 0; i < Math.min(st.wheel.length, b.travel.length); i++) st.wheel[i] = b.travel[i];
            t.applyToEntity();
        }
    }
    /** How rough the studio's roads are for the springs (1: a good road), and the push of one rocket leaving a light launcher, N s: what its flame and its rail give the lorry, a small part of what the rocket itself gets. */
    private static final double ROUGH = 1.3, KICK = 1500;
    private static void place(Show s, ServerLevel l, int n) {
        if (s.plan.ultra()) { Ultra.place(s, l, n); return; }
        for (int u = 0; u < s.unit.length; u++) if (s.unit[u] != null && !s.unit[u].isRemoved()) drive(s, s.unit[u], u, s.plan, n, s.pose);
        for (int i = 0; i < s.man.length; i++) if (s.man[i] != null && !s.man[i].isRemoved()) { Script.man(s.plan, n, i, s.m); s.man[i].stand(s.m.x, s.m.y, s.m.z, s.m.yaw, s.m.act); }
        boolean over = n >= s.plan.start[Plan.I] - 2 && n <= s.plan.start[Plan.J];
        for (int i = 0; i < s.flight.length; i++) if (s.flight[i] != null && !s.flight[i].isRemoved()) {
            if (over) s.flight[i].stage(Script.flight(s.plan, n, i), Lot.FIRE, Script.CRUISE, 0.06 * Math.sin(n * 0.09 + i)); else if (n == s.pre || n == s.plan.start[Plan.J] + 1) s.flight[i].stage(new V3(-60 + i * 6, -46, 90), Lot.FIRE, 0, 0);
        }
    }

    // ------------------------------------------------------------------ what happens
    /** Where the rockets come down on the base, one after another: from its far end towards the eye. */
    private static final double[][] HITS = {{44, 46}, {52, 58}, {47, 52}, {60, 44}, {56, 66}, {66, 50}, {71, 58}, {64, 62}, {78, 46}, {84, 54}, {74, 66}, {90, 48}};
    private static final int[][] GERANS = {{46, 54}, {51, 45}, {57, 61}, {44, 63}};
    private static void rocket(Show s, ServerLevel l, int u) {
        if (!(s.unit[u] instanceof RigEntity r) || r.isRemoved() || r.ammo <= 0) return; Rig.Spec k = r.spec;
        ShellEntity.climb(l, r, null, Rig.onMount(k, r.st, k.tubes[r.nextTube()]), Rig.dir(k, r.st), k.heavy ? ShellEntity.ATACMS : ShellEntity.GMLRS); r.ammo--; r.shots++;
    }
    /** The events of the film, by its ticks. What flies and what explodes is the game's own: the film only says when. */
    private static void events(Show s, ServerLevel l, int n) {
        if (s.plan.ultra()) { Ultra.events(s, l, n); return; }
        Plan p = s.plan; int beat = (int) Math.round(p.beat());
        if (n < p.start[Plan.E3] && n % 6 == 0) Studio.wink(l, n / 6 % 2 == 0);
        Studio.beams(l, n < p.start[Plan.E3] - 3);                                               // the towers' beams belong to the wall: put out a moment before the eye leaves it
        // the little ones go up from the hands of their men
        int g = p.start[Plan.G]; for (int i = 0; i < s.quad.length; i++) if (n == g + (int) Math.round((2 + 2 * i) * p.beat()) && alive(s.quad[i])) { V3 at = Script.lifter(i).add(Lot.FIRE.mul(0.55)); s.quad[i].send(null, new int[]{(int) Math.floor(at.x), (int) Math.floor(at.z), 8 + i * 2}, 0); }
        // the salvo
        int h = p.start[Plan.H]; int[] cu = Script.cuts(p, Plan.H);
        int grads = h + cu[Script.H_GRADS] + 2; if (n >= grads && n < h + cu[Script.H_ISKANDER]) rocket(s, l, 6 + (n - grads) % 3);
        int kat = h + cu[Script.H_KATYUSHA] + 1; if (n >= kat && n < h + cu[Script.H_ISKANDER] + 6) rocket(s, l, 9);
        int isk = h + cu[Script.H_ISKANDER] + 3; if (n == isk || n == isk + beat) rocket(s, l, 2);
        for (int u = 3; u <= 5; u++) if (n == Script.topol(p, u) && s.unit[u] instanceof RigEntity r && !r.isRemoved()) {
            MissileEntity.launch(l, Rig.onMount(r.spec, r.st, r.spec.tubes[0]), Lot.FIRE); r.ammo = 0; r.shots++;
        }
        int ger = h + cu[Script.H_GERAN];                                                         // a flying bomb leaves its rail a second and a half after it is told to: its engine has to run up
        for (int i = 0; i < s.geran.length; i++) if (n == ger + 1 + i * 3 - 29 && alive(s.geran[i])) s.geran[i].send(null, new int[]{GERANS[i][0], GERANS[i][1], 36}, 0);
        if (n == ger) for (int i = 0; i < s.quad.length; i++) if (alive(s.quad[i])) s.quad[i].send(null, new int[]{(int) Lot.BASE.x - 20 + i * 30, (int) Lot.BASE.z, 30}, 0);
        // one comes back, and the air defence takes it
        int pat = h + cu[Script.H_PATRIOT];
        if (n == pat - 14) { V3 from = Lot.stand(170, 22, 152), to = Lot.stand(-6, 10, 0); ShellEntity.fall(l, s.gun[0], null, from, to.sub(from), ShellEntity.GMLRS); }
        if (s.unit[10] instanceof RigEntity r && !r.isRemoved()) { boolean want = n >= pat - 1 && n < pat + 30; if (r.duty() != want) r.order(null, RigEntity.DUTY, 0, 0); }
        // the base
        int j = p.start[Plan.J];
        if (n == j) l.playSound(null, s.cam.eye.x, s.cam.eye.y, s.cam.eye.z, MonolithF35B.SND_SIREN, SoundSource.BLOCKS, 3f, 1f);
        if (n >= j - 6 && n < p.start[Plan.K] - 6 && n % 2 == 0) for (RigEntity gun : s.gun) if (alive(gun) && gun.spec.muzzles != null) {
            V3 up = Lot.FIRE.mul(-0.75).add(new V3(0, 1.1, 0)).add(new V3(l.random.nextGaussian(), l.random.nextGaussian(), l.random.nextGaussian()).mul(0.07)).norm();
            ShellEntity.launch(l, gun, Rig.onMount(gun.spec, gun.st, gun.spec.muzzles[(n / 2) % gun.spec.muzzles.length]), up, ShellEntity.CANNON, V3.ZERO);
        }
        // what falls on it is counted back from the end of the shot, which is white: the rockets one after another up to the big one, the big one 28 ticks before the cut. Everything is three seconds on its way.
        int big = p.start[Plan.K] - 28, span = Math.max(HITS.length - 1, big - 3 - (j + 12));
        for (int i = 0; i < HITS.length; i++) if (n == big - 3 - (int) Math.round((HITS.length - 1 - i) * span / (HITS.length - 1.0)) - 60 && alive(s.unit[6 + i % 3])) Strikes.schedule(l, s.unit[6 + i % 3], HITS[i][0], HITS[i][1], 12, 3.0);
        if (n == big - 8 - 60 && alive(s.unit[2])) Strikes.schedule(l, s.unit[2], 67, 52, 1, 3.0);
        if (n == big - 60 && alive(s.unit[4])) Strikes.oreshnik(l, s.unit[4], 78.5, 58.5, 3.0);
    }
    private static boolean alive(Entity e) { return e != null && !e.isRemoved(); }

    // ------------------------------------------------------------------ where he was
    private static Path file(MinecraftServer s, UUID id) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith").resolve("trailer").resolve(id + ".dat"); }
    /** Written before he is taken anywhere, and read back, so that a crash in the middle of the film costs him nothing. What he carries is never touched. */
    private static boolean keep(ServerPlayer p) {
        try {
            Path f = file(server, p.getUUID()); if (Files.exists(f)) return true;                // he is still away from an earlier showing: where he was then is where he goes back to
            CompoundTag t = new CompoundTag(); t.putString("dim", p.level().dimension().identifier().toString()); t.putDouble("x", p.getX()); t.putDouble("y", p.getY()); t.putDouble("z", p.getZ());
            t.putFloat("yaw", p.getYRot()); t.putFloat("pitch", p.getXRot()); t.putInt("mode", p.gameMode().getId()); t.putBoolean("fly", p.getAbilities().flying);
            Files.createDirectories(f.getParent()); Path n = f.resolveSibling(f.getFileName() + ".new"); NbtIo.writeCompressed(t, n);
            if (!NbtIo.readCompressed(n, NbtAccounter.unlimitedHeap()).getStringOr("dim", "").equals(t.getStringOr("dim", "?"))) return false;
            Files.move(n, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); return true;
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] trailer: where " + p.getGameProfile().name() + " stands cannot be written: " + e); return false; }
    }
    /** Back where he came from, in the mode he had. */
    private static void home(ServerPlayer p) {
        if (server == null) return; Path f = file(server, p.getUUID()); if (!Files.exists(f)) return;
        try {
            CompoundTag t = NbtIo.readCompressed(f, NbtAccounter.unlimitedHeap());
            ServerLevel l = null; for (ServerLevel o : server.getAllLevels()) if (o.dimension().identifier().equals(Identifier.parse(t.getStringOr("dim", "minecraft:overworld")))) l = o; if (l == null) l = server.overworld();
            p.setCamera(p); p.stopRiding();
            p.teleportTo(l, t.getDoubleOr("x", 0), t.getDoubleOr("y", 80), t.getDoubleOr("z", 0), Set.of(), t.getFloatOr("yaw", 0), t.getFloatOr("pitch", 0), true);
            p.setGameMode(GameType.byId(t.getIntOr("mode", 0)));
            if (t.getBooleanOr("fly", false) && p.getAbilities().mayfly) { p.getAbilities().flying = true; p.onUpdateAbilities(); }
            p.fallDistance = 0; Files.delete(f);
        } catch (IOException | RuntimeException e) { System.err.println("[monolith_f35b] trailer: " + p.getGameProfile().name() + " could not be taken back, " + f + " stays: " + e); say(p, "Не удалось вернуть тебя на место: скажи админу"); }
    }

    // ------------------------------------------------------------------ for the test
    public static int[] testIds() { Show s = show; if (s == null) return new int[0]; int[] a = new int[s.unit.length]; for (int i = 0; i < a.length; i++) a[i] = s.unit[i] == null ? -1 : s.unit[i].getId(); return a; }
    public static int testTick() { return show == null ? Integer.MIN_VALUE : show.done; }
    /** For the trial: how many hulls ride on their springs, and the most any wheel has come in or out (m), any hull nods and leans (degrees), any front wheel is turned (degrees); and the most a light launcher has nodded after its first rocket, in this showing. */
    public static double[] testSprings() {
        Show s = show; double[] a = new double[6]; if (s == null) return a; a[5] = s.rocked;
        for (int u = 0; u < s.body.length; u++) { Sprung b = s.body[u]; if (b == null || s.unit[u] == null || s.unit[u].getY() < -20) continue; a[0]++; for (double t : b.travel) a[1] = Math.max(a[1], Math.abs(t)); a[2] = Math.max(a[2], Math.abs(Math.toDegrees(b.pitch))); a[3] = Math.max(a[3], Math.abs(Math.toDegrees(b.roll))); a[4] = Math.max(a[4], Math.abs(Math.toDegrees(s.steer[u]))); }
        return a;
    }
    /** The sets stand and nobody is working on them. */
    public static boolean built() { ServerLevel l = server == null ? null : server.getLevel(WORLD); return l != null && Studio.job == null && Studio.stands(l); }
    /** The same for one of the two lots; and what the second film's director has let happen in this showing: the tick of the pistol's shot at the sky and of the one at the eye, and how many searchlights burn. */
    public static boolean built(int lot) { ServerLevel l = server == null ? null : server.getLevel(WORLD); return l != null && Studio.job == null && Studio.stands(l, lot); }
    public static int[] testUltra() { return Ultra.testShots(show); }
    public static boolean kept(ServerPlayer p) { return server != null && Files.exists(file(server, p.getUUID())); }
    private Trailer() { }
}
