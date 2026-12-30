package com.monolith.f35b.act;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.monolith.f35b.life.Life;
import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * What a man does with his body when he is told to: the drill of a parade ground, the gestures of a patrol, the poses of a fight.
 * One at a time, begun with /anim and its name, and everybody who sees him sees it. The server keeps who does what since when;
 * how it looks is the business of the side that draws.
 */
public final class Acts {
    /** Stays until he moves. Plays once. Goes with his steps. A turn on the spot. Repeats until he moves. */
    public static final int HOLD = 0, ONCE = 1, WALK = 2, TURN = 3, LOOP = 4;
    public static final int DRILL = 0, FIGHT = 1, SIGNS = 2, MORE = 3;
    /** @param ticks how long it plays, for those that end by themselves  @param turn degrees to the right, for a turn on the spot */
    public record Act(int n, String id, String ru, String en, int group, int kind, int ticks, int turn) { }
    public static final List<Act> ALL = new ArrayList<>();
    private static final Map<String, Act> BY = new HashMap<>();
    private static void a(String id, String ru, String en, int group, int kind, int ticks) { a(id, ru, en, group, kind, ticks, 0); }
    private static void a(String id, String ru, String en, int group, int kind, int ticks, int turn) { Act a = new Act(ALL.size() + 1, id, ru, en, group, kind, ticks, turn); ALL.add(a); BY.put(id, a); }
    static {
        a("smirno", "Смирно", "Attention", DRILL, HOLD, 0); a("volno", "Вольно", "At ease", DRILL, HOLD, 0); a("ravnyais", "Равняйсь", "Dress right", DRILL, HOLD, 0);
        a("napravo", "Направо", "Right face", DRILL, TURN, 26, 90); a("nalevo", "Налево", "Left face", DRILL, TURN, 26, -90); a("krugom", "Кругом", "About face", DRILL, TURN, 34, -180);
        a("marsh", "Шагом марш", "Forward march", DRILL, WALK, 0); a("begom", "Бегом марш", "Double time", DRILL, WALK, 0); a("stoy", "Стой", "Halt", DRILL, ONCE, 30); a("chest", "Честь", "Salute", DRILL, ONCE, 60);
        a("reload", "Заряжай", "Reload", FIGHT, ONCE, 50); a("ready", "К бою", "Ready", FIGHT, HOLD, 0); a("grenade", "Граната", "Grenade", FIGHT, ONCE, 34); a("cover", "В укрытие", "Take cover", FIGHT, HOLD, 0);
        a("wounded", "Ранен", "Wounded", FIGHT, HOLD, 0); a("death", "Смерть", "Death", FIGHT, HOLD, 0); a("inspect", "Осмотр", "Inspect", FIGHT, ONCE, 64); a("camo", "Маскировка", "Camouflage", FIGHT, HOLD, 0);
        a("order", "Приказ", "Order", SIGNS, ONCE, 44); a("halt", "Стой", "Stop", SIGNS, ONCE, 50); a("forward", "Вперёд", "Forward", SIGNS, ONCE, 44); a("silence", "Тихо", "Silence", SIGNS, ONCE, 50);
        a("ok", "ОК", "OK", SIGNS, ONCE, 40); a("yes", "Да", "Yes", SIGNS, ONCE, 32); a("no", "Нет", "No", SIGNS, ONCE, 32); a("handshake", "Рукопожатие", "Handshake", SIGNS, ONCE, 50);
        a("surrender", "Сдаюсь", "Surrender", MORE, WALK, 0); a("sit", "Сесть", "Sit", MORE, HOLD, 0); a("lie", "Лечь", "Lie down", MORE, HOLD, 0); a("kneel", "На колено", "Kneel", MORE, HOLD, 0);
        a("pushup", "Отжимания", "Push-ups", MORE, LOOP, 0); a("squat", "Приседания", "Squats", MORE, LOOP, 0); a("wave", "Привет", "Wave", MORE, ONCE, 50); a("clap", "Аплодисменты", "Applause", MORE, ONCE, 60);
        a("climb", "Подтянуться", "Pull up", MORE, ONCE, 16);                                               // begun by itself when a man takes hold of an edge
        a("film", "Съёмка", "Filming", MORE, WALK, 0);                                                         // begun by itself when a man films with the pocket computer in his hands
    }
    public static Act of(String id) { return BY.get(id); }
    public static Act of(int n) { return n < 1 || n > ALL.size() ? null : ALL.get(n - 1); }
    public static final int SURRENDER = of("surrender").n();

    // ------------------------------------------------------------------ the server
    private static final class Doing { Act act; long since; Vec3 at; }
    private static final Map<UUID, Doing> NOW = new HashMap<>();
    private static MinecraftServer server;
    static boolean dirty;
    private static final SuggestionProvider<CommandSourceStack> NAMES = (c, b) -> { List<String> l = new ArrayList<>(); for (Act a : ALL) l.add(a.id); l.add("stop"); l.add("stand"); l.add("list"); return SharedSuggestionProvider.suggest(l, b); };

    public static void init() {
        Captive.init();
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; NOW.clear(); Captive.load(s); Stance.begin(s); });
        ServerLifecycleEvents.BEFORE_SAVE.register((s, flush, force) -> Captive.save());
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { Captive.save(); server = null; NOW.clear(); Captive.forget(); Stance.forget(); });
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> s.execute(() -> { Captive.joined(h.player); dirty = true; }));
        ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> s.execute(() -> { NOW.remove(h.player.getUUID()); Captive.left(h.player); Stance.left(h.player); dirty = true; }));
        ServerTickEvents.END_SERVER_TICK.register(s -> { if (server != null) tick(); });
        net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((who, src, dealt, taken, blocked) -> Unseen.shot(src.getEntity()));      // a blow or a shot that lands gives an unseen man away
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("anim")
                .executes(c -> { list(c.getSource().getPlayerOrException()); return 1; })
                .then(argument("name", StringArgumentType.word()).suggests(NAMES).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); String n = StringArgumentType.getString(c, "name").toLowerCase(java.util.Locale.ROOT);
                    if (n.equals("stop") || n.equals("stand")) { stop(p); Stance.stand(p, false); return 1; } if (n.equals("list")) { list(p); return 1; }
                    Act a = of(n); if (a == null) { bar(p, "act.monolith_f35b.unknown", n); return 0; } return start(p, a) ? 1 : 0; }))));
    }
    private static void bar(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable(key, a), true); }
    private static void list(ServerPlayer p) {
        String[] head = {"act.monolith_f35b.group_drill", "act.monolith_f35b.group_fight", "act.monolith_f35b.group_signs", "act.monolith_f35b.group_more"};
        for (int g = 0; g < 4; g++) { StringBuilder b = new StringBuilder(); for (Act a : ALL) if (a.group == g) b.append(b.length() == 0 ? "" : ", ").append(a.id); p.sendSystemMessage(Component.translatable(head[g]).append(": " + b)); }
        p.sendSystemMessage(Component.translatable("act.monolith_f35b.how"));
    }

    /** What he is doing now, or null. */
    public static Act doing(ServerPlayer p) {
        Doing d = NOW.get(p.getUUID()); if (d != null) return d.act;
        int s = Stance.of(p); return s == Stance.SIT ? of("sit") : s == Stance.PRONE ? of("lie") : s == Stance.DEAD ? of("death") : null;
    }
    public static boolean handsUp(ServerPlayer p) { Act a = doing(p); return a != null && a.n == SURRENDER; }
    public static boolean start(ServerPlayer p, Act a) { return start(p, a, false); }
    /** @param quiet it follows from something else he does: nothing is written to him about it */
    public static boolean start(ServerPlayer p, Act a, boolean quiet) {
        if (p.isSpectator() || !p.isAlive()) return false;
        int stance = a.id.equals("sit") ? Stance.SIT : a.id.equals("lie") ? Stance.PRONE : a.id.equals("death") ? Stance.DEAD : Stance.NONE;
        if (stance != Stance.NONE) return Stance.ask(p, stance, quiet);                          // these three are more than a picture: the body is where it is drawn
        if (Captive.bound(p) || Captive.stunned(p)) { if (!quiet) bar(p, "act.monolith_f35b.no_bound"); return false; }
        if (Life.down(p)) { if (!quiet) bar(p, "act.monolith_f35b.no_down"); return false; }
        if (p.isPassenger()) { if (!quiet) bar(p, "act.monolith_f35b.no_riding"); return false; }
        // a sign of the hand can be made sitting, and a man films from where he lies; for anything else he gets up
        int has = Stance.of(p); if (has != Stance.NONE && !(has == Stance.SIT && a.group == SIGNS) && !(has != Stance.DEAD && a.id.equals("film"))) Stance.stand(p, true);
        Doing d = new Doing(); d.act = a; d.since = p.level().getGameTime(); d.at = p.position(); NOW.put(p.getUUID(), d); dirty = true;
        if (!quiet) bar(p, "act.monolith_f35b.begun", Component.translatable("act.monolith_f35b.name." + a.id));
        return true;
    }
    public static void stop(ServerPlayer p) { if (NOW.remove(p.getUUID()) != null) dirty = true; }

    private static void tick() {
        Captive.tick(server); Stance.tick();
        for (Iterator<Map.Entry<UUID, Doing>> i = NOW.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Doing> e = i.next(); Doing d = e.getValue(); ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            boolean over = p == null || !p.isAlive() || p.isPassenger() || p.hurtTime > 0 || Life.down(p) || Captive.bound(p) || Captive.stunned(p);
            if (!over) {
                long age = p.level().getGameTime() - d.since; int k = d.act.kind;
                if (k == ONCE || k == TURN) over = age >= d.act.ticks;
                else if (k == HOLD || k == LOOP) over = age > 8 && (p.position().subtract(d.at).horizontalDistanceSqr() > 0.2 || Math.abs(p.getY() - d.at.y) > 0.6);       // a step, and he is himself again
            }
            if (over) { i.remove(); dirty = true; }
        }
        if (dirty || server.getTickCount() % 100 == 0) { dirty = false; tell(null); }
    }

    /** Who does what and who is held, to everybody or to one. Small enough to send whole. */
    static void tell(ServerPlayer to) {
        List<int[]> rows = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Doing d = NOW.get(p.getUUID()); int bits = Captive.bits(p) | Stance.bits(p);
            if (d == null && bits == 0) continue;
            rows.add(new int[]{p.getId(), d == null ? 0 : d.act.n, d == null ? Stance.age(p) : (int) Math.min(Integer.MAX_VALUE, p.level().getGameTime() - d.since), bits});
        }
        CompoundTag t = new CompoundTag(); int n = rows.size(); int[] id = new int[n], act = new int[n], age = new int[n], bits = new int[n];
        for (int i = 0; i < n; i++) { int[] r = rows.get(i); id[i] = r[0]; act[i] = r[1]; age[i] = r[2]; bits[i] = r[3]; }
        t.putIntArray("id", id); t.putIntArray("act", act); t.putIntArray("age", age); t.putIntArray("bits", bits);
        if (to != null) OsServer.tell(to, "mien", t); else for (ServerPlayer p : server.getPlayerList().getPlayers()) OsServer.tell(p, "mien", t);
    }

    // ------------------------------------------------------------------ the side that draws
    /** Entity id -> {act, the tick of this side's world at which it began, bits of {@link Captive}}. Filled by the client, read by whoever poses a body. */
    public static final Map<Integer, long[]> HERE = new ConcurrentHashMap<>();
    public static long[] here(int id) { return HERE.get(id); }
    private Acts() { }
}
