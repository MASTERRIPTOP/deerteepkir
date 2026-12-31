package com.monolith.f35b.war;

import com.monolith.f35b.os.OsServer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Elections within a country and treaties between two. Any citizen may call an election, once in so many days, or at once when the leader has not been seen for long; whoever
 * wants to lead says what he promises, everybody has one vote and may change it until the end. A treaty is a truce that nobody can break before its time, money paid day by day,
 * or open trade; it holds when both leaders have agreed to it.
 */
public final class Politics {
    private Politics() { }
    public static final int DAY = 86_400_000, HOUR = 3_600_000, AWAY = 5;
    /** runs: who wants to lead, and what he promises; votes: who gave his voice to whom. */
    public static final class Poll { public long from, till; public String by = ""; public Map<String, String> runs = new LinkedHashMap<>(), votes = new HashMap<>(); }
    /** kind: truce, tribute or trade; payer: the country that pays the sum every day; next: when it pays again. */
    public static final class Deal { public String kind = "", payer = "", from = ""; public long sum, till, next; public int days; }
    private static final List<String> KINDS = List.of("truce", "tribute", "trade", "swap");
    private static String ru(String k) { return k.equals("truce") ? "перемирие" : k.equals("tribute") ? "дань" : k.equals("swap") ? "обмен пленными" : "торговый договор"; }
    private static String en(String k) { return k.equals("truce") ? "a truce" : k.equals("tribute") ? "tribute" : k.equals("swap") ? "an exchange of prisoners" : "a trade treaty"; }

    // ------------------------------------------------------------------ elections
    private static int people(War.Nation n) { long old = War.now() - 14L * DAY; int k = 0; for (War.Man m : War.st.men.values()) if (m.nation.equals(n.id) && m.seen > old) k++; return k; }
    private static boolean gone(War.Nation n) { War.Man l = War.st.men.get(n.leader); return l == null || War.online(n.leader) == null && l.seen < War.now() - (long) AWAY * DAY; }
    /** Why nobody can call one now, or null; how long to wait. */
    private static String[] whyNot(War.Nation n) {
        if (!Conf.main.elections) return new String[]{"Выборы на этом сервере выключены", "There are no elections on this server"}; if (n.poll != null) return new String[]{"Выборы уже идут", "An election is on already"};
        if (people(n) < Conf.main.election_from) return new String[]{"Для выборов нужно " + Conf.main.election_from + " гражданина", "An election needs " + Conf.main.election_from + " citizens"};
        long left = n.polled + (long) Conf.main.election_days * DAY - War.now(); if (left > 0 && !gone(n)) return new String[]{"Следующие выборы через " + span(left, true), "The next election in " + span(left, false)}; return null;
    }
    static String span(long ms, boolean ru) { long h = Math.max(1, (ms + HOUR - 1) / HOUR); return h >= 48 ? (h + 12) / 24 + (ru ? " дн" : " days") : h + (ru ? " ч" : " h"); }

    private static void poll(ServerPlayer p, String op, CompoundTag t) {
        War.Man m = War.man(p); War.Nation n = War.st.nations.get(m.nation); String me = p.getStringUUID(); if (n == null) return;
        switch (op) {
            case "poll.call" -> {
                String[] no = whyNot(n); if (no != null) { War.note(p, no[0], no[1]); return; } Poll q = n.poll = new Poll(); q.from = War.now(); q.till = q.from + (long) (Conf.main.election_hours * HOUR); q.by = me; if (War.st.men.containsKey(n.leader) && !gone(n)) q.runs.put(n.leader, "");
                War.log("Выборы в стране " + n.name + ": голосуют " + span(q.till - q.from, true), "An election in " + n.name + ": " + span(q.till - q.from, false) + " to vote");
                for (var e : War.st.men.entrySet()) if (e.getValue().nation.equals(n.id)) tell(e.getKey(), "ВЫБОРЫ", "ELECTION", m.name + " объявляет выборы лидера. КПК, «Страна», «Выборы»", m.name + " calls an election. PDA, Country, Election", War.COLOURS[n.color]);
            }
            case "poll.run" -> { if (n.poll == null) return; if (War.now() > n.poll.from + (n.poll.till - n.poll.from) / 2 && !n.poll.runs.containsKey(me)) { War.note(p, "Выдвигаться можно в первой половине выборов", "One can stand in the first half only"); return; } if (n.poll.runs.size() >= 12 && !n.poll.runs.containsKey(me)) return; boolean fresh = !n.poll.runs.containsKey(me); n.poll.runs.put(me, OsServer.clean(t.getStringOr("say", ""), 90)); if (fresh) War.note(n.id, m.name + " идёт в лидеры", m.name + " wants to lead"); }
            case "poll.quit" -> { if (n.poll != null && n.poll.runs.remove(me) != null) { n.poll.votes.values().removeIf(me::equals); War.note(n.id, m.name + " снимается с выборов", m.name + " stands no more"); } }
            case "poll.vote" -> { String who = t.getStringOr("id", ""); if (n.poll != null && n.poll.runs.containsKey(who)) { n.poll.votes.put(me, who); War.note(p, "Голос принят: " + War.st.men.get(who).name, "Your vote is counted: " + War.st.men.get(who).name); } }
            default -> { }
        }
        War.dirty = true;
    }
    /** A card now, or as soon as he comes. */
    private static void tell(String id, String ru, String en, String ru2, String en2, int colour) { ServerPlayer p = War.online(id); if (p != null) War.card(p, ru, en, ru2, en2, colour); else try { OsServer.later(OsServer.id(id), ru, en, ru2, en2, colour); } catch (IllegalArgumentException e) { /* a man who was never here */ } }
    /** Whoever leaves the country stands and votes no more. */
    static void left(War.Nation n, String id) { if (n.poll == null) return; n.poll.runs.remove(id); n.poll.votes.remove(id); n.poll.votes.values().removeIf(id::equals); }
    static Map<String, Integer> count(Poll q) { Map<String, Integer> c = new LinkedHashMap<>(); for (String r : q.runs.keySet()) c.put(r, 0); for (String v : q.votes.values()) c.computeIfPresent(v, (k, x) -> x + 1); return c; }
    /** The most votes win; at a draw the one who leads now, then whoever has served longer. */
    static String winner(War.Nation n) {
        Map<String, Integer> c = count(n.poll); String best = null; for (String r : c.keySet()) { War.Man m = War.st.men.get(r); if (m == null || !m.nation.equals(n.id)) continue; if (best == null) { best = r; continue; } int a = c.get(r), b = c.get(best); if (a > b || a == b && !best.equals(n.leader) && (r.equals(n.leader) || m.xp > War.st.men.get(best).xp)) best = r; }
        return best != null && c.get(best) == 0 && n.poll.votes.isEmpty() && c.size() > 1 ? c.containsKey(n.leader) ? n.leader : best : best;
    }
    static void close(War.Nation n) {
        Poll q = n.poll; if (q == null) return; String w = winner(n); int all = q.votes.size(); Integer got = w == null ? 0 : count(q).get(w); n.poll = null; n.polled = War.now(); War.dirty = true; if (w == null) { War.log("Выборы в стране " + n.name + " не состоялись", "The election in " + n.name + " came to nothing"); return; }
        War.Man m = War.st.men.get(w), old = War.st.men.get(n.leader); boolean same = w.equals(n.leader); if (!same) { if (old != null && old.nation.equals(n.id)) old.role = War.OFFICER; m.role = War.LEADER; n.leader = w; }
        War.log("Выборы в стране " + n.name + ": " + (same ? "лидером остаётся " : "новый лидер ") + m.name + ", голосов " + got + " из " + all, "The election in " + n.name + ": " + m.name + (same ? " goes on leading, " : " leads it now, ") + got + " votes of " + all);
        for (var e : War.st.men.entrySet()) if (e.getValue().nation.equals(n.id)) tell(e.getKey(), e.getKey().equals(w) ? same ? "Ты остаёшься лидером" : "ТЫ ЛИДЕР" : m.name, e.getKey().equals(w) ? same ? "You go on leading" : "YOU LEAD" : m.name, "Выборы закончены: " + got + " из " + all + " голосов", "The election is over: " + got + " of " + all + " votes", War.COLOURS[n.color]);
        War.changed();
    }

    // ------------------------------------------------------------------ treaties
    private static Deal deal(War.Pact q, String kind) { if (q != null && q.deals != null) for (Deal d : q.deals) if (d.kind.equals(kind) && d.till > War.now()) return d; return null; }
    /** Nobody may declare war while it lasts; how long still, 0: there is none. */
    static long truce(String a, String b) { Deal d = deal(War.pact(a, b), "truce"); return d == null ? 0 : d.till - War.now(); }
    /** How many countries his own trades openly with: each makes selling a little better. */
    static int partners(String nation) { if (nation.isEmpty()) return 0; int k = 0; for (War.Nation o : War.st.nations.values()) if (!o.id.equals(nation) && deal(War.pact(nation, o.id), "trade") != null) k++; return k; }
    /** Added to what the market pays, in parts of one: five hundredths for each partner, no more than a fifth. */
    static double bonus(ServerPlayer p) { return Math.min(0.20, 0.05 * partners(War.man(p).nation)); }

    private static void treaty(ServerPlayer p, String op, CompoundTag t) {
        War.Man m = War.man(p); War.Nation a = War.st.nations.get(m.nation), b = War.st.nations.get(t.getStringOr("id", "")); if (a == null || b == null || a == b) return; if (m.role != War.LEADER) { War.note(p, "Договоры подписывает только лидер", "Only the leader signs treaties"); return; } War.Pact q = War.pactOf(a.id, b.id); if (q.deals == null) q.deals = new ArrayList<>();
        switch (op) {
            case "deal.bid" -> {
                Deal d = new Deal(); d.kind = t.getStringOr("kind", ""); if (!KINDS.contains(d.kind)) return; d.days = Mth.clamp(t.getIntOr("days", 7), 1, 30); d.from = a.id; if (War.fighting(a.id, b.id) && !d.kind.equals("tribute") && !d.kind.equals("swap")) { War.note(p, "Сначала мир", "Peace first"); return; } if (deal(q, d.kind) != null) { War.note(p, "Такой договор уже есть", "There is such a treaty already"); return; }
                if (d.kind.equals("tribute")) { d.sum = Mth.clamp(t.getLongOr("n", 0), 0, 1_000_000); d.payer = t.getBooleanOr("we", true) ? a.id : b.id; if (d.sum < 10) { War.note(p, "Сумма от 10 кр в день", "10 cr a day or more"); return; } }
                q.bid = d; tell(b.leader, "Предложение", "An offer", a.name + ": " + words(d, b.id, true), a.name + ": " + words(d, b.id, false), War.COLOURS[a.color]); War.note(p, "Отправлено: " + ru(d.kind), "Sent: " + en(d.kind));
            }
            case "deal.yes" -> {
                Deal d = q.bid; if (d == null || d.from.equals(a.id)) return; q.bid = null; if (d.kind.equals("swap")) { int k = Prison.swap(a.id, b.id); War.log(a.name + " и " + b.name + " обменялись пленными: " + k, a.name + " and " + b.name + " have exchanged " + k + " prisoners"); break; } if (d.kind.equals("tribute")) { War.Nation y = War.st.nations.get(d.payer); if (y == null || y.gold < d.sum) { War.note(p, "В казне плательщика нет и одного взноса", "The payer cannot pay even once"); return; } } d.till = War.now() + (long) d.days * DAY; d.next = War.now(); q.deals.removeIf(x -> x.kind.equals(d.kind)); q.deals.add(d); if (d.kind.equals("truce") && q.state == War.ENEMY) { q.state = War.NEUTRAL; q.at = 0; }
                War.log(a.name + " и " + b.name + " подписали " + ru(d.kind) + " на " + d.days + " дн", a.name + " and " + b.name + " have signed " + en(d.kind) + " for " + d.days + " days"); for (String i : new String[]{a.id, b.id}) for (ServerPlayer x : War.citizens(i)) War.card(x, "ДОГОВОР", "A TREATY", (i.equals(a.id) ? b.name : a.name) + ": " + words(d, i, true), (i.equals(a.id) ? b.name : a.name) + ": " + words(d, i, false), 0x4CD08C); if (d.kind.equals("tribute")) pay(q, d);
            }
            case "deal.no" -> { if (q.bid != null) { boolean own = q.bid.from.equals(a.id); q.bid = null; if (!own) tell(b.leader, "Отказ", "Refused", a.name + " не согласна на договор", a.name + " does not agree to the treaty", 0xE8605A); } }
            case "deal.end" -> { Deal d = deal(q, t.getStringOr("kind", "")); if (d == null) return; if (d.kind.equals("truce")) { War.note(p, "Перемирие держится до конца срока", "A truce holds to its last day"); return; } q.deals.remove(d); broken(a, b, d); }
            default -> { }
        }
        War.dirty = true;
    }
    private static void broken(War.Nation a, War.Nation b, Deal d) { War.log(a.name + " разрывает " + ru(d.kind) + " с " + b.name, a.name + " breaks " + en(d.kind) + " with " + b.name); War.note(b.id, a.name + " разрывает " + ru(d.kind), a.name + " breaks " + en(d.kind)); }
    /** What it means for this side. */
    private static String words(Deal d, String side, boolean ru) {
        String s = d.kind.equals("tribute") ? d.payer.equals(side) ? ru ? "мы платим " + War.num(d.sum) + " кр в день" : "we pay " + War.num(d.sum) + " cr a day" : ru ? "нам платят " + War.num(d.sum) + " кр в день" : "we are paid " + War.num(d.sum) + " cr a day" : ru ? ru(d.kind) : en(d.kind); if (d.kind.equals("swap")) return s; return s + (ru ? ", " + d.days + " дн" : ", " + d.days + " days");
    }
    /** One day's money; false: there was not enough, and the treaty is over. */
    private static boolean pay(War.Pact q, Deal d) {
        War.Nation from = War.st.nations.get(d.payer), to = null; for (War.Nation n : War.st.nations.values()) if (n != from && War.pact(d.payer, n.id) == q) to = n; if (from == null || to == null) return false; if (from.gold < d.sum) { q.deals.remove(d); War.log(from.name + " не смогла заплатить дань: " + to.name, from.name + " could not pay its tribute to " + to.name); War.note(to.id, from.name + " больше не платит", from.name + " pays no more"); War.note(from.id, "В казне нет денег на дань. Договор сорван", "No money for the tribute. The treaty is broken"); return false; }
        from.gold -= d.sum; to.gold += d.sum; d.next += DAY; War.note(from.id, "Дань: −" + War.num(d.sum) + " кр, " + to.name, "Tribute: −" + War.num(d.sum) + " cr, " + to.name); War.note(to.id, "Дань: +" + War.num(d.sum) + " кр, " + from.name, "Tribute: +" + War.num(d.sum) + " cr, " + from.name); return true;
    }

    // ------------------------------------------------------------------ the clock, the ear and the pen
    static void minute() {
        long now = War.now(); for (War.Nation n : List.copyOf(War.st.nations.values())) if (n.poll != null && now >= n.poll.till) close(n);
        for (War.Pact q : List.copyOf(War.st.pacts.values())) { if (q.deals == null || q.deals.isEmpty()) continue; for (Deal d : List.copyOf(q.deals)) { if (now >= d.till) { q.deals.remove(d); War.dirty = true; } else if (d.kind.equals("tribute") && now >= d.next) { pay(q, d); War.dirty = true; } } }
    }
    static boolean hear(ServerPlayer p, String op, CompoundTag t) { if (op.startsWith("poll.")) { poll(p, op, t); return true; } if (op.startsWith("deal.")) { treaty(p, op, t); return true; } return false; }
    static void write(War.Nation n, String me, CompoundTag c) {
        CompoundTag t = new CompoundTag(); String[] no = whyNot(n); if (no != null) { t.putString("noru", no[0]); t.putString("noen", no[1]); } t.putInt("hours", (int) Math.round(Conf.main.election_hours)); t.putInt("people", people(n));
        if (n.poll != null) { t.putLong("left", Math.max(1, n.poll.till - War.now())); t.putBoolean("open", War.now() <= n.poll.from + (n.poll.till - n.poll.from) / 2); t.putInt("given", n.poll.votes.size()); t.putString("mine", n.poll.votes.getOrDefault(me, "")); ListTag l = new ListTag(); for (var e : n.poll.runs.entrySet()) { War.Man m = War.st.men.get(e.getKey()); if (m == null) continue; CompoundTag q = new CompoundTag(); q.putString("id", e.getKey()); q.putString("n", m.name); q.putString("say", e.getValue()); q.putInt("l", Jobs.level(m.xp)); q.putBoolean("lead", e.getKey().equals(n.leader)); l.add(q); } t.put("runs", l); }
        c.put("poll", t);
    }
    static void write(War.Pact x, String side, CompoundTag q) {
        ListTag l = new ListTag(); if (x.deals != null) for (Deal d : x.deals) if (d.till > War.now()) l.add(tag(d, side)); q.put("deals", l); if (x.bid != null) q.put("bid", tag(x.bid, side));
    }
    private static CompoundTag tag(Deal d, String side) { CompoundTag t = new CompoundTag(); t.putString("kind", d.kind); t.putInt("days", d.days); t.putLong("sum", d.sum); t.putBoolean("we", d.payer.equals(side)); t.putBoolean("our", d.from.equals(side)); t.putLong("left", Math.max(0, d.till - War.now())); return t; }
}
