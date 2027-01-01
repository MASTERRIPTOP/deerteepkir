package com.monolith.f35b.war;

import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.suit.Look;
import com.monolith.f35b.suit.Staff;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/** Contracts, experience and the levels that open the kits. */
public final class Jobs {
    public static final class Job { public String kind = "", item = ""; public int need, have, money, xp; }
    public static final int[] LEVELS = {0, 100, 300, 700, 1500, 3000, 6000, 10000, 16000, 25000};
    private static final Random R = new Random();
    public static int level(int xp) { int l = 1; while (l < LEVELS.length && xp >= LEVELS[l]) l++; return l; }

    static void xp(ServerPlayer p, int n) {
        if (n <= 0) return; War.Man m = War.man(p); int was = level(m.xp); m.xp += bonus(n); War.dirty = true; int l = level(m.xp); if (l == was) return;
        War.card(p, "Уровень " + l, "Level " + l, "Открыты новые наборы: КПК → «Киты»", "New kits are open: pocket computer, Kits", 0xF0B04A); if (Conf.main.auto_ranks && Look.rank(p) < Math.min(Look.RANKS, l)) Staff.promote(p, Math.min(Look.RANKS, l));
    }
    static void pay(ServerPlayer p, long n) { War.man(p).money += bonus(n); War.dirty = true; }
    /** While the goal of the supporters is being celebrated everybody earns half as much again. */
    private static long bonus(long n) { return War.now() < War.st.bonus ? n + n / 2 : n; }
    private static int bonus(int n) { return (int) bonus((long) n); }

    // ------------------------------------------------------------------ contracts
    private static final String[][] WANTED = {{"minecraft:iron_ingot", "64", "192"}, {"minecraft:coal", "96", "256"}, {"can_diesel", "4", "10"}, {"can_gasoline", "4", "10"}, {"can_kerosene", "3", "8"}, {"part_steel", "16", "48"}, {"part_board", "8", "24"}, {"part_engine", "2", "6"}, {"part_gun", "2", "6"}, {"part_rocket", "4", "12"}, {"aluminium_ingot", "24", "64"}, {"titanium_ingot", "12", "32"}, {"minecraft:bread", "32", "96"}};
    private static Job make(War.Man m, ServerPlayer p) {
        Job j = new Job(); int l = level(m.xp), r = R.nextInt(100); boolean land = !m.nation.isEmpty();
        for (int i = 0; i < 12; i++) {
            if (r < 38) { String[] w = WANTED[R.nextInt(WANTED.length)]; Conf.Good g = Market.good(w[0]); if (g == null || !Conf.main.market) { r = 38 + R.nextInt(62); continue; } int a = Integer.parseInt(w[1]), b = Integer.parseInt(w[2]); j.kind = "sell"; j.item = w[0]; j.need = a + (b - a) * Math.min(9, l + R.nextInt(3)) / 10; j.money = (int) (g.price * j.need * 0.22) + 60; j.xp = 40 + (int) Math.min(120, g.price * j.need / 25); }
            else if (r < 56) { j.kind = "drive"; j.need = 2 + R.nextInt(3) + l / 2; j.money = 70 * j.need; j.xp = 18 * j.need; }
            else if (r < 72) { j.kind = "ore"; j.need = 12 + R.nextInt(3) * 6 + l * 2; j.money = 14 * j.need; j.xp = 3 * j.need; }
            else if (r < 82) { j.kind = "raid"; j.need = 4 + R.nextInt(3) * 2 + l / 2; j.money = 55 * j.need; j.xp = 14 * j.need; }
            else if (r < 85) { j.kind = "fish"; j.need = 20 + R.nextInt(3) * 10; j.money = 9 * j.need; j.xp = 2 * j.need; }
            else if (r < 90) { j.kind = "fuel"; j.need = 2 + R.nextInt(3); j.money = 90 * j.need; j.xp = 20 * j.need; }
            else if (r < 95 || !land) { j.kind = "photo"; j.need = 1; j.money = 150; j.xp = 40; }
            else { j.kind = "take"; j.need = 1; j.money = 500; j.xp = 150; }
            String k = j.kind, q = j.item; if (m.jobs.stream().noneMatch(o -> o.kind.equals(k) && o.item.equals(q))) return j; r = R.nextInt(100); j.item = "";
        }
        return j;
    }
    private static void fill(War.Man m, ServerPlayer p) { if (!Conf.main.contracts) { m.jobs.clear(); return; } while (m.jobs.size() < 3) { m.jobs.add(make(m, p)); War.dirty = true; } }

    /** Something has been done that may be in a contract. */
    public static void did(ServerPlayer p, String kind, String item, int n) {
        Side.did(p, kind, item, n); if (War.server == null || !Conf.main.contracts || n <= 0) return; War.Man m = War.man(p); fill(m, p);
        for (Job j : m.jobs) if (j.kind.equals(kind) && (j.item.isEmpty() || j.item.equals(item)) && j.have < j.need) { j.have = Math.min(j.need, j.have + n); War.dirty = true; if (j.have == j.need) War.card(p, "Контракт выполнен", "Contract done", "Забери награду: КПК → «Задания»", "Take the reward: pocket computer, Contracts", 0x4CD08C); return; }
    }
    static void hear(ServerPlayer p, CompoundTag t) {
        War.Man m = War.man(p); fill(m, p); int i = t.getIntOr("i", -1); if (i < 0 || i >= m.jobs.size()) return; Job j = m.jobs.get(i); long now = War.now();
        if (t.getBooleanOr("skip", false)) { if (j.have >= j.need) return; if (now - m.skipped < 2 * 60_000L) { War.note(p, "Менять контракт можно раз в 2 минуты", "A contract can be changed once in 2 minutes"); return; } m.skipped = now; m.jobs.set(i, make(m, p)); War.dirty = true; return; }
        if (j.have < j.need) return; long day = now / 86_400_000L; if (m.jobDay != day) { m.jobDay = day; m.jobsToday = 0; } int f = ++m.jobsToday > 12 ? 2 : 1; pay(p, j.money / f); xp(p, j.xp / f); War.note(p, "Награда: " + War.num(bonus((long) j.money / f)) + " кр", "Reward: " + War.num(bonus((long) j.money / f)) + " cr"); m.jobs.set(i, make(m, p)); War.dirty = true;
    }
    static void write(War.Man m, CompoundTag t) {
        fill(m, null); int l = level(m.xp); t.putInt("xp", m.xp); t.putInt("level", l); t.putInt("from", LEVELS[l - 1]); t.putInt("to", l < LEVELS.length ? LEVELS[l] : 0); t.putInt("taken", m.taken); t.putBoolean("bonus", War.now() < War.st.bonus); ListTag q = new ListTag();
        for (Job j : m.jobs) { CompoundTag c = new CompoundTag(); c.putString("k", j.kind); c.putString("i", j.item); c.putInt("n", j.need); c.putInt("h", j.have); c.putInt("m", j.money); c.putInt("x", j.xp); q.add(c); } t.put("jobs", q); Side.write(m, t);
    }

    // ------------------------------------------------------------------ on the road
    private static final Map<ServerPlayer, double[]> ROAD = new WeakHashMap<>();
    /** Once a second: how far everybody at a wheel has come. */
    static void roads() {
        for (ServerPlayer p : War.players()) {
            Entity v = p.getRootVehicle(); if (!(v instanceof Heavy) || v.getControllingPassenger() != p) { ROAD.remove(p); continue; } Vec3 a = v.position(); double[] r = ROAD.get(p); if (r == null || r[3] != v.getId()) { ROAD.put(p, new double[]{a.x, a.z, 0, v.getId()}); continue; }
            double d = Math.hypot(a.x - r[0], a.z - r[1]); r[0] = a.x; r[1] = a.z; if (d < 700) r[2] += d; if (r[2] >= 1000) { int k = (int) (r[2] / 1000); r[2] -= k * 1000; if (v instanceof com.monolith.f35b.entity.AircraftEntity || v instanceof com.monolith.f35b.entity.HeliEntity) Side.did(p, "fly", "", k); did(p, "drive", "", k); xp(p, k * 2); }
        }
    }
    private Jobs() { }
}
