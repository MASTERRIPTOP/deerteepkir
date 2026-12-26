package com.monolith.f35b.tech;

import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Calls for help and the people who answer them. Anybody calls from his pocket computer: a medic, a pick-up, fire on a place, supplies, a tow.
 * Everybody of his country hears it; whoever sits at a desk with a system unit runs the list: takes a call himself or sends a man to it.
 * A man who goes down calls for a medic without being asked. Nothing here is kept after the server stops.
 */
public final class Dispatch {
    public static final String[] KINDS = {"medic", "evac", "fire", "supply", "tow"};
    public static final int OPEN = 0, TAKEN = 1, DONE = 2;
    /** Ticks a call lives when nobody closes it, and between two calls of one man. */
    private static final int LIFE = 20 * 60 * 10, GAP = 20 * 15;

    public static final class Call {
        public int id, kind, state; public UUID who, taker; public String name = "", takerName = "", land = "", text = "", world = "";
        public double x, y, z; public long born, closed;
    }
    private static final List<Call> CALLS = new ArrayList<>();
    private static final Map<UUID, Long> LAST = new HashMap<>();
    private static int next = 1; private static MinecraftServer server; private static long now;

    private Dispatch() { }

    static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; CALLS.clear(); LAST.clear(); next = 1; });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { server = null; CALLS.clear(); LAST.clear(); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { now = s.getTickCount(); if (now % 100 == 0) CALLS.removeIf(c -> c.state == DONE ? now - c.closed > LIFE * 3L : now - c.born > LIFE); });
    }
    public static List<Call> calls() { return List.copyOf(CALLS); }

    /** The same country, or the same man when he has none. */
    private static boolean hears(ServerPlayer p, Call c) { return p.getUUID().equals(c.who) || !c.land.isEmpty() && c.land.equals(War.side(p)) || c.land.isEmpty() && War.side(p).isEmpty(); }
    private static String ru(int kind) { return new String[]{"нужен медик", "нужна эвакуация", "нужен огонь", "нужно снабжение", "нужен тягач"}[kind]; }
    private static String en(int kind) { return new String[]{"medic needed", "pick-up needed", "fire wanted", "supplies needed", "tow needed"}[kind]; }

    /** @return the call, or null when he has called a moment ago */
    public static Call raise(ServerPlayer p, int kind, String text, boolean byHand) {
        if (server == null || kind < 0 || kind >= KINDS.length) return null;
        Long last = LAST.get(p.getUUID());
        if (byHand && last != null && now - last < GAP) { OsServer.note(p, "Вызов уже ушёл, подожди немного", "The call has gone out, wait a little"); return null; }
        for (Call o : CALLS) if (o.state != DONE && o.who.equals(p.getUUID()) && o.kind == kind) { o.x = p.getX(); o.y = p.getY(); o.z = p.getZ(); o.born = now; if (byHand) o.text = clean(text); return o; }   // the same call again only moves it
        LAST.put(p.getUUID(), now);
        Call c = new Call();
        c.id = next++; c.kind = kind; c.who = p.getUUID(); c.name = p.getGameProfile().name(); c.land = War.side(p); c.text = clean(text); c.world = p.level().dimension().identifier().toString();
        c.x = p.getX(); c.y = p.getY(); c.z = p.getZ(); c.born = now;
        CALLS.add(c);
        for (ServerPlayer q : server.getPlayerList().getPlayers()) if (q != p && hears(q, c)) {
            int far = q.level() == p.level() ? (int) Math.round(q.distanceTo(p)) : -1;
            if (byHand) OsServer.note(q, "ВЫЗОВ: " + ru(kind) + ". " + c.name + (far >= 0 ? ", " + far + " м" : ""), "CALL: " + en(kind) + ". " + c.name + (far >= 0 ? ", " + far + " m" : ""));
            show(q);
        }
        show(p);
        return c;
    }
    private static String clean(String s) { s = s == null ? "" : s.replaceAll("[\\p{Cntrl}]", " ").strip(); return s.length() > 80 ? s.substring(0, 80) : s; }
    /** A man has gone down: his body calls by itself. Those who can come to him get the card of {@link OsServer#wounded}, everybody else finds the call in the list. */
    public static void down(ServerPlayer p) { raise(p, 0, "", false); }
    /** He is on his feet again or gone: nobody need come. */
    public static void up(ServerPlayer p) { for (Call c : CALLS) if (c.state != DONE && c.kind == 0 && c.who.equals(p.getUUID()) && c.text.isEmpty()) close(c); }
    private static void close(Call c) { c.state = DONE; c.closed = now; tellAll(c); }
    private static void tellAll(Call c) { if (server != null) for (ServerPlayer q : server.getPlayerList().getPlayers()) if (hears(q, c)) show(q); }

    /** The calls this man may see, the open ones first and the newest on top. */
    static void show(ServerPlayer p) {
        ListTag l = new ListTag();
        List<Call> mine = new ArrayList<>(); for (Call c : CALLS) if (hears(p, c)) mine.add(c);
        mine.sort((a, b) -> a.state != b.state ? Integer.compare(a.state, b.state) : Long.compare(b.born, a.born));
        for (Call c : mine) {
            if (l.size() >= 500) break;
            CompoundTag t = new CompoundTag();
            t.putInt("id", c.id); t.putInt("kind", c.kind); t.putInt("state", c.state); t.putString("name", c.name); t.putString("taker", c.takerName); t.putString("text", c.text);
            t.putInt("x", (int) Math.floor(c.x)); t.putInt("y", (int) Math.floor(c.y)); t.putInt("z", (int) Math.floor(c.z)); t.putInt("age", (int) ((now - c.born) / 20)); t.putBoolean("mine", c.who.equals(p.getUUID())); t.putBoolean("here", c.world.equals(p.level().dimension().identifier().toString()));
            l.add(t);
        }
        CompoundTag o = new CompoundTag(); o.put("calls", l);
        ListTag men = new ListTag();
        if (server != null) for (ServerPlayer q : server.getPlayerList().getPlayers()) if (War.side(q).equals(War.side(p))) { CompoundTag m = new CompoundTag(); m.putString("name", q.getGameProfile().name()); m.putInt("x", q.getBlockX()); m.putInt("z", q.getBlockZ()); men.add(m); }
        o.put("men", men);
        OsServer.tell(p, "tech.calls", o);
    }

    static void hear(ServerPlayer p, String op, CompoundTag t) {
        if (server == null) return;
        if (op.equals("new")) { if (!OsServer.linked(p)) return; raise(p, t.getIntOr("kind", -1), t.getStringOr("text", ""), true); show(p); return; }
        if (op.equals("poll")) { show(p); return; }
        Call c = null; int id = t.getIntOr("id", 0);
        for (Call o : CALLS) if (o.id == id && hears(p, o)) c = o;
        if (c == null || c.state == DONE) { show(p); return; }
        ServerPlayer caller = server.getPlayerList().getPlayer(c.who);
        switch (op) {
            case "take" -> { if (c.who.equals(p.getUUID())) break; c.state = TAKEN; c.taker = p.getUUID(); c.takerName = p.getGameProfile().name(); answer(caller, c, p); }
            case "send" -> {                                                          // from a desk: another man is sent
                if (Unit.of(p, t) == null) break;
                ServerPlayer man = server.getPlayerList().getPlayerByName(t.getStringOr("man", ""));
                if (man == null || !hears(man, c) || man.getUUID().equals(c.who)) break;
                c.state = TAKEN; c.taker = man.getUUID(); c.takerName = man.getGameProfile().name();
                OsServer.note(man, String.format(Locale.ROOT, "ДИСПЕТЧЕР: к %s, %s. Место: %d %d %d", c.name, ru(c.kind), (int) c.x, (int) c.y, (int) c.z), String.format(Locale.ROOT, "DISPATCH: go to %s, %s. Place: %d %d %d", c.name, en(c.kind), (int) c.x, (int) c.y, (int) c.z));
                answer(caller, c, man);
            }
            case "done" -> { if (c.who.equals(p.getUUID()) || p.getUUID().equals(c.taker) || Unit.of(p, t) != null) close(c); }
            default -> { }
        }
        tellAll(c);
    }
    private static void answer(ServerPlayer caller, Call c, ServerPlayer man) {
        if (caller == null) return;
        int far = caller.level() == man.level() ? (int) Math.round(caller.distanceTo(man)) : -1;
        OsServer.note(caller, "К тебе идёт " + c.takerName + (far >= 0 ? ", " + far + " м" : ""), c.takerName + " is on the way" + (far >= 0 ? ", " + far + " m" : ""));
    }
}
