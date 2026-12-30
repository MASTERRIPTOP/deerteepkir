package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * Places that have come with the map 1.5.0: stores of shells, batteries, launchers against aircraft, lines of trenches, a garrison town, a proving ground, what has
 * fallen from the sky, dead districts and a power station the Monolith holds. No road leads to them, they are found from the air, by the smoke or on the map.
 */
public final class Forts {
    private Forts() { }
    private static void base(Site s, String type, String id, String name, int x, int z, int rot, int land, int y, int hu, int hv) { s.id = id; s.name = name; s.x = x; s.z = z; s.rot = rot; s.land = land; s.y = y; s.type = type; s.rank = 1; s.hostile = true; s.hu = hu; s.hv = hv; s.since = 3; s.doors = new int[0][]; s.war = Site.STEEL; }
    private static short top(int land) { return Base.dry(land) ? B.SAND : P.GRASS; } private static short under(int land) { return Base.dry(land) ? B.STONE : P.DIRT; }
    private static short[] flag(int land) { return land >= Geo.RU && land <= Geo.IL ? Civ.flag(land) : new short[]{P.BLACK, P.RED, P.BLACK}; }
    /** Room for men among the rubble. */
    private static void room(Canvas c, int u, int y, int v) { c.clear(u - 1, y, v - 1, u + 1, y + 2, v + 1); c.fill(u - 1, y - 1, v - 1, u + 1, y - 1, v + 1, P.CRACKED); }
    /** One of several, by the land. */
    private static String pick(int land, String east, String west, String china) { return land == Geo.CN ? china : land == Geo.US || land == Geo.DE || land == Geo.GB || land == Geo.FR || land == Geo.IL ? west : east; }

    // ================================================================== a store of shells
    public static final class Depot extends Site {
        final int seed;
        public Depot(String id, String name, int x, int z, int rot, int land, int y) { base(this, "depot", id, name, x, z, rot, land, y, 66, 66); seed = id.hashCode(); pad(-62, -62, 62, 62, 0, 24, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            c.fill(-4, 0, -46, 4, 0, 60, P.ASPHALT); c.fill(-40, 0, -52, 40, 0, -46, P.PLATE); c.fill(-40, 0, 14, 40, 0, 18, P.ASPHALT);
            for (int i = 0; i < 6; i++) { boolean w = i % 2 == 0; int v = -40 + i / 2 * 20, u0 = w ? -34 : 14, u1 = w ? -14 : 34; Mil.igloo(c, u0, v, u1, v + 11, w ? E : W, seed + i); c.fill(w ? -13 : 5, 0, v + 4, w ? -5 : 13, 0, v + 7, P.ASPHALT); for (int k = 0; k < 3; k++) { c.set(w ? u0 + 2 + k * 3 : u1 - 2 - k * 3, 1, v + 2, c.f(P.CRATE_AMMO, S)); if (k < 2) c.mark("loot", w ? u0 + 2 + k * 3 : u1 - 2 - k * 3, 1, v + 2).with("table", Base.rounds(land)); } }
            // a platform where lorries are loaded, a crane over it
            c.fill(-34, 1, -52, 34, 1, -48, P.CONC); c.fill(-34, 1, -47, 34, 1, -47, P.HAZARD); Kit.containers(c, -30, -52, -12, -49, 1, seed); Kit.containers(c, 12, -52, 30, -49, 1, seed + 3); for (int i = 0; i < 4; i++) c.set(-6 + i * 4, 2, -51, i % 2 == 0 ? P.DRUM_OLIVE : P.BOX_OLIVE);
            Base.barracks(c, -46, 28, -20, 42, 2, Base.home(land), seed, N); Base.staff(c, 18, 28, 36, 42, 1, Mil.office(), seed + 1, N, Forts.flag(land)); Base.men(c, -33, 1, 35, 12, 44); Base.men(c, 27, 1, 35, 8, 44);
            Base.garages(c, 40, 6, W, Forts.pick(land, "tigr", "humvee", "tigr"), "-"); Base.checkpoint(c, 0, 50, N); Kit.fenceBox(c, -58, -58, 58, 58, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); Kit.fenceBox(c, -61, -61, 61, 61, 0, 2, P.WIRE_FENCE, P.CONC_WALL); c.clear(-4, 1, 58, 4, 3, 61);
            for (int[] q : new int[][]{{-53, -53}, {53, -53}, {-53, 53}, {53, 53}}) Kit.watchtower(c, q[0], q[1], 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE); Mil.gunpit(c, -50, -4, 5, E); Base.machine(c, -50, 1, -4, "shilka", W, "aa"); Mil.gunpit(c, 50, -26, 5, W); Base.machine(c, 50, 1, -26, "tunguska", E, "aa");
            for (int v = 24; v <= 48; v += 12) { Kit.lamp(c, -8, v, 0, 6); Kit.lamp(c, 8, v - 40, 0, 6); } c.set(-10, 1, 50, c.f(P.MINE_SIGN, S)); c.set(10, 1, 56, c.f(P.MINE_SIGN, S));
        }
    }

    // ================================================================== guns that fire over the horizon
    public static final class Battery extends Site {
        final int seed;
        public Battery(String id, String name, int x, int z, int rot, int land, int y) { base(this, "battery", id, name, x, z, rot, land, y, 62, 56); seed = id.hashCode(); pad(-58, -52, 58, 52, 0, 26, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            String g = Forts.pick(land, "msta", land == Geo.US ? "paladin" : land == Geo.GB ? "as90" : "pzh2000", "plz05"); for (int i = 0; i < 4; i++) { int u = -42 + i * 28, v = -18 - (i == 1 || i == 2 ? 8 : 0); Base.gun(c, u, v, N, i == 3 ? "" + Forts.pick(land, "akatsiya", g, "type99sp") : g, land); }
            Base.trench(c, -54, -44, -20, -44, N); Base.trench(c, -16, -46, 16, -46, N); Base.trench(c, 20, -44, 54, -44, N); for (int u : new int[]{-37, 0, 37}) Base.steps(c, u, u == 0 ? -44 : -42, S); Mil.teeth(c, -56, -51, 56, -51, seed);
            Base.dugout(c, -30, 20, N); Base.dugout(c, 30, 20, N); Mil.igloo(c, -8, 6, 8, 22, S, seed); for (int k = 0; k < 2; k++) { c.set(-5 + k * 10, 1, 9, c.f(P.CRATE_AMMO, S)); c.mark("loot", -5 + k * 10, 1, 9).with("table", Base.rounds(land)); }
            for (int i = 0; i < 4; i++) Kit.tent(c, -46 + i * 26 - (i > 1 ? 6 : 0), 34, -38 + i * 26 - (i > 1 ? 6 : 0), 44, 0, i == 1 ? P.CANVAS_WHITE : Base.dry(land) ? P.CANVAS_SAND : P.CANVAS_OLIVE); c.set(-44, 1, 40, c.f(P.CRATE_FOOD, E)); c.mark("loot", -44, 1, 40).with("table", "food"); c.set(-18, 1, 40, c.f(P.CRATE_MED, E)); c.mark("loot", -18, 1, 40).with("table", "med");
            Base.men(c, 0, 1, 28, 14, 46); Kit.mast(c, 0, 40, 0, 24); c.set(4, 1, 40, c.f(P.RADIO, N)); c.set(-4, 1, 40, c.f(P.GENERATOR, N)); Base.machine(c, 48, 1, 34, Forts.pick(land, "btr82", "stryker", "btr82"), N, "armor"); Base.net(c, 42, 27, 54, 41, 5); Kit.nest(c, -54, 0, 0, 3, E); Kit.nest(c, 54, 0, 0, 3, W);
        }
    }

    // ================================================================== launchers against aircraft
    public static final class Sam extends Site {
        final int seed;
        public Sam(String id, String name, int x, int z, int rot, int land, int y) { base(this, "sam", id, name, x, z, rot, land, y, 62, 62); seed = id.hashCode(); pad(-58, -58, 58, 58, 0, 26, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            c.disc(0, 0, 0, 0, 17, P.PLATE); for (int k = 1; k <= 4; k++) c.disc(0, 0, k, k, 11 - k * 1.2, k == 4 ? P.PLATE : Base.dry(land) ? P.SANDC : B.b("coarse_dirt")); for (int k = 1; k <= 4; k++) { c.fill(-1, k, 11 - k, 1, k, 14 - k, c.f(P.CONC_STAIRS, N)); c.clear(-1, k + 1, 11 - k, 1, 7, 14 - k); } Kit.radome(c, 0, -1, 4, 5, 5);
            String[] v = {Forts.pick(land, "s400", "patriot", "s400"), Forts.pick(land, "buk", "patriot", "buk"), Forts.pick(land, "tor", "gepard", "tor"), Forts.pick(land, "pantsir", "gepard", "pantsir")}; int i = 0;
            for (int[] q : new int[][]{{-36, -34}, {36, -34}, {-36, 34}, {36, 34}}) { int s = q[1] < 0 ? S : N; c.fill(q[0] - 7, 0, q[1] - 10, q[0] + 7, 0, q[1] + 10, P.PLATE); Base.berm(c, q[0] - 9, q[1] - 12, q[0] + 9, q[1] + 12, 3, s); Base.machine(c, q[0], 1, q[1], v[i++], back(s), "aa"); c.set(q[0] - 6, 1, q[1], c.f(P.CRATE_AMMO, E)); c.mark("loot", q[0] - 6, 1, q[1]).with("table", Base.rounds(land)); c.set(q[0] + 6, 1, q[1], c.f(P.SHELL_RACK, W)); }
            for (int s = -1; s <= 1; s += 2) { int u = s * 34; c.fill(u - 4, 1, -5, u + 4, 3, -2, s < 0 ? P.BOX_OLIVE : P.OLIVE); c.fill(u - 3, 1, -4, u + 3, 2, -3, B.AIR); c.set(u, 1, -2, B.AIR); c.set(u, 2, -2, B.AIR); c.set(u - 2, 1, -4, c.f(P.COMPUTER, S)); c.set(u + 2, 1, -4, c.f(P.RACK, S)); c.set(u, 3, -4, P.SEA_LANTERN); c.set(u + 6, 1, -3, c.f(P.GENERATOR, S)); Base.net(c, u - 6, -7, u + 6, 1, 5); }
            Base.barracks(c, -12, 28, 12, 42, 1, Base.log(), seed, N); Base.men(c, 0, 1, 36, 12, 48); Base.dugout(c, 0, -34, N); Kit.fenceBox(c, -56, -56, 56, 56, 0, 3, P.WIRE_FENCE, P.CONC_WALL); c.clear(-3, 1, 56, 3, 3, 56); Base.checkpoint(c, 0, 50, N); for (int[] q : new int[][]{{-51, 0}, {51, 0}}) Kit.watchtower(c, q[0], q[1], 0, 10, P.IRON, P.STEEL_FLOOR, P.OLIVE); Kit.mast(c, 18, 14, 0, 30); c.fill(-3, 0, 14, 3, 0, 27, P.PLATE);
        }
    }

    // ================================================================== lines of trenches
    public static final class Line extends Site {
        final int seed;
        public Line(String id, String name, int x, int z, int rot, int land, int y) { base(this, "line", id, name, x, z, rot, land, y, 74, 58); seed = id.hashCode(); pad(-70, -54, 70, 54, 0, 28, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            Mil.teeth(c, -68, -50, 68, -50, seed); for (int u = -66; u <= 66; u += 3) if (Nz.rnd(u, 1, seed) > 0.12f) c.set(u, 1, -44 + (Nz.hash(u, 2, seed) >>> 9 & 1), c.f(P.BARBED, N)); for (int u = -60; u <= 60; u += 24) c.set(u, 1, -46, c.f(P.MINE_SIGN, N));
            // two lines that bend, ways between them
            for (int i = 0; i < 5; i++) { int u = -62 + i * 26, v = -32 + (i % 2) * 6; Base.trench(c, u, v, u + 20, v, N); Base.trench(c, u + 20, -32, u + 20, -25, i % 2 == 0 ? E : W); Base.trench(c, u, 4 - (i % 2) * 5, u + 20, 4 - (i % 2) * 5, N); Base.trench(c, u + 20, -1, u + 20, 5, W); }
            for (int u : new int[]{-52, 0, 52}) { Base.trench(c, u, -31, u, 5, -1); Base.steps(c, u, 6, S); }
            Base.dugout(c, -26, -16, N); Base.dugout(c, 26, -16, N); Kit.pillbox(c, -64, -20, 0, 5, S); Kit.pillbox(c, 64, -20, 0, 5, S); Base.dugIn(c, -40, 18, N, Forts.pick(land, "t72b3", land == Geo.DE ? "leopard2a7" : land == Geo.US ? "m1a2" : "challenger3", "type99a")); Base.dugIn(c, 40, 18, N, Forts.pick(land, "bmp2", "m2a3", "bmp2"));
            for (int s = -1; s <= 1; s += 2) { Mil.gunpit(c, s * 14, 18, 3, S); c.mark("entity", s * 14, 1, 18).with("id", "monolith_f35b:mortar82").with("yaw", c.yaw(N)); c.set(s * 14 + 6, 1, 20, c.f(P.CRATE_AMMO, W)); c.mark("loot", s * 14 + 6, 1, 20).with("table", Base.rounds(land)); }
            for (int i = 0; i < 3; i++) Kit.tent(c, -20 + i * 15, 34, -12 + i * 15, 46, 0, i == 1 ? P.CANVAS_WHITE : Base.dry(land) ? P.CANVAS_SAND : P.CANVAS_OLIVE); c.set(-3, 1, 40, c.f(P.CRATE_MED, E)); c.mark("loot", -3, 1, 40).with("table", "med"); c.set(-18, 1, 40, c.f(P.CRATE_WEAPON, E)); c.mark("loot", -18, 1, 40).with("table", "weapons");
            Base.men(c, 0, 1, 26, 14, 40); Base.men(c, -26, 1, -16, 8, 34); Base.men(c, 26, 1, -16, 8, 34); Base.hulk(c, -30, -39, S, seed); Base.hulk(c, 34, -40, W, seed + 5); Kit.flag(c, 0, 30, 0, 9, Forts.flag(land)[0], Forts.flag(land)[1], Forts.flag(land)[2]);
        }
    }

    // ================================================================== where a regiment lives
    public static final class Garrison extends Site {
        final int seed;
        public Garrison(String id, String name, int x, int z, int rot, int land, int y) { base(this, "garrison", id, name, x, z, rot, land, y, 112, 90); seed = id.hashCode(); war = PLANT; pad(-108, -86, 108, 86, 0, 32, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            for (int v : new int[]{-40, 36}) c.fill(-98, 0, v, 98, 0, v + 5, P.ASPHALT); for (int u : new int[]{-46, 0, 46}) c.fill(u, 0, -76, u + 5, 0, 76, P.ASPHALT); c.fill(0, 0, 77, 5, 0, 88, P.ASPHALT);
            Kit.Style h = Base.home(land); Base.barracks(c, -94, -30, -78, 28, 3, h, seed, E); Base.barracks(c, -70, -30, -54, 28, 3, Base.home(land), seed + 1, E); Base.men(c, -86, 1, 0, 14, 50); Base.men(c, -62, 1, 0, 12, 50);
            Base.parade(c, -36, -22, -8, 28, Forts.flag(land)); Base.staff(c, 12, -30, 40, -10, 3, Mil.office(), seed + 2, W, Forts.flag(land)); Base.men(c, 26, 1, -20, 12, 50); Base.mess(c, 12, 4, 40, 24, Base.home(land), seed + 3, W); Base.hospital(c, 58, 4, 84, 24, 2, seed + 4, W);
            String apc = Forts.pick(land, "btr82", "stryker", "btr82"), ifv = Forts.pick(land, "bmp3", "m2a3", "bmp2"), mbt = Forts.pick(land, "t90m", land == Geo.DE ? "leopard2a7" : "m1a2", "type99a"); Base.garages(c, -94, -62, S, apc, "-", ifv, "", mbt); Base.garages(c, 12, -62, S, "", "tigr", "-"); Base.fuel(c, 70, -56); Base.waterTower(c, 92, -60, 16);
            Kit.shed(c, 58, -28, 92, -12, 0, 8, P.OLIVE, P.STEEL_FLOOR, P.PLATE, 8, 7, 6); for (int i = 0; i < 5; i++) { c.set(66 + i * 5, 1, -14, c.f(i % 2 == 0 ? P.CRATE_WEAPON : P.CRATE_AMMO, N)); c.mark("loot", 66 + i * 5, 1, -14).with("table", i % 2 == 0 ? "weapons" : Base.rounds(land)); } c.set(90, 1, -26, P.CHEST); c.mark("loot", 90, 1, -26).with("table", "parts");
            Base.pitch(c, -96, 48, -56, 74); Base.course(c, -36, 74, 30); Base.range(c, 58, 76, 5, 30); Kit.chimney(c, 40, 56, 0, 24, 2.2); Kit.house(c, 14, 48, 34, 62, 0, 1, Base.brick(), seed + 7, N);
            Kit.fenceBox(c, -104, -82, 104, 82, 0, 3, P.CONC, P.CONC_WALL); for (int u = -104; u <= 104; u += 4) { c.set(u, 4, -82, c.f(P.BARBED, N)); c.set(u, 4, 82, c.f(P.BARBED, N)); } c.clear(-3, 1, 82, 8, 5, 82); Base.checkpoint(c, 2, 76, N);
            for (int[] q : new int[][]{{-99, -77}, {99, -77}, {-99, 77}, {99, 77}}) Kit.watchtower(c, q[0], q[1], 0, 10, P.IRON, P.STEEL_FLOOR, P.OLIVE); for (int u = -90; u <= 90; u += 18) { Kit.lamp(c, u, -34, 0, 6); Kit.lamp(c, u, 34, 0, 6); }
            for (int u = -100; u <= 100; u += 9) if (Nz.rnd(u, 5, seed) > 0.3f && Math.abs(u) > 12) Kit.tree(c, u, 44, 0, Civ.treeOf(land), seed + u); Mil.gunpit(c, 96, 40, 5, W); Base.machine(c, 96, 1, 40, Forts.pick(land, "tunguska", "gepard", "tunguska"), E, "aa");
        }
    }

    // ================================================================== a proving ground, nobody's
    public static final class Range extends Site {
        final int seed;
        public Range(String id, String name, int x, int z, int rot, int land, int y) { base(this, "range", id, name, x, z, rot, land, y, 122, 64); seed = id.hashCode(); hostile = false; pad(-118, -60, 118, 60, 0, 30, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            c.fill(-110, 0, -20, -84, 0, 20, P.PLATE); Kit.control(c, -100, 34, 0, 16, P.CONC, P.GLASS_CYAN); Base.staff(c, -112, 40, -86, 54, 1, Mil.office(), seed, N, Forts.flag(land)); Base.garages(c, -114, -54, S, "-", "", "-"); c.set(-84, 1, 0, P.HAZARD); for (int v = -18; v <= 18; v += 9) { c.fill(-83, 1, v, -83, 1, v + 4, P.SANDBAG); }
            // old machines to be shot at, farther and farther, a bank behind them; signs that say how far
            for (int i = 0; i < 9; i++) Base.hulk(c, -50 + i * 18, -30 + (Nz.hash(i, 3, seed) >>> 8) % 60, i % 4, seed + i * 3); for (int k = 0; k < 7; k++) c.fill(104 + k - 6 + 4, 1, -50, 116 - k, 1 + k, 50, k > 5 ? Forts.top(land) : Base.dry(land) ? P.SANDC : B.b("coarse_dirt")); for (int u = -40; u <= 100; u += 20) for (int v : new int[]{-40, 40}) { c.fill(u, 1, v, u, 3, v, P.IRON_BARS); c.set(u, 4, v, (u / 20 & 1) == 0 ? P.RED : P.WHITE); }
            for (int i = 0; i < 14; i++) Base.scorch(c, -40 + (Nz.hash(i, 5, seed) >>> 8) % 130, -44 + (Nz.hash(i, 6, seed) >>> 8) % 88, 2 + i % 3, seed + i); Base.range(c, -78, -24, 4, 30); Kit.fenceBox(c, -116, -58, 116, 58, 0, 2, P.CHAIN_FENCE, P.CONC_WALL); c.clear(-116, 1, -4, -116, 3, 4); c.set(-108, 1, 14, c.f(P.CRATE_AMMO, N)); c.mark("loot", -108, 1, 14).with("table", Base.rounds(land)); c.set(-104, 1, 14, c.f(P.CRATE_AMMO, N)); c.mark("loot", -104, 1, 14).with("table", Base.rounds(land)); c.set(-100, 1, 14, P.CHEST); c.mark("loot", -100, 1, 14).with("table", "common");
        }
    }

    // ================================================================== what has fallen from the sky or was left on the road
    public static final class Crash extends Site {
        final int seed, kind;
        public Crash(String id, String name, int x, int z, int rot, int land, int y, int kind) { base(this, "crash", id, name, x, z, rot, land, y, 30, 24); seed = id.hashCode(); this.kind = kind; rank = 0; war = FIELD; pad(-22, -14, 22, 14, 0, 20, Forts.top(land), Forts.under(land)); }
        @Override protected void build(Canvas c) {
            switch (kind) {
                case 0 -> { Base.plane(c, 0, 0, seed); Base.men(c, -4, 2, -1, 4, 20).with("crew", 0); }
                case 1 -> Base.copter(c, 0, 0, seed);
                default -> { Base.hulk(c, -14, -3, E, seed); Base.hulk(c, 0, 4, E, seed + 7); Base.car(c, 9, -6, true, seed); Base.hulk(c, 17, 1, S, seed + 4); c.set(-6, 1, -6, c.f(P.CRATE_AMMO, S)); c.mark("loot", -6, 1, -6).with("table", Base.rounds(land)); c.set(6, 1, 8, c.f(P.CRATE_WEAPON, N)); c.mark("loot", 6, 1, 8).with("table", "weapons"); c.set(-10, 1, 6, c.f(P.CRATE_FOOD, N)); c.mark("loot", -10, 1, 6).with("table", "food"); }
            }
        }
    }

    // ================================================================== a district nobody lives in any more
    public static final class Ruins extends Site {
        final int seed;
        public Ruins(String id, String name, int x, int z, int rot, int land, int y) { base(this, "ruins", id, name, x, z, rot, land, y, 112, 112); seed = id.hashCode(); pad(-108, -108, 108, 108, 0, 36, P.GRASS, P.DIRT); }
        private void block(Canvas c, int u0, int v0, int u1, int v1, int floors, Kit.Style st, int s, int door, double bad) { if (!c.near(u0 - 5, v0 - 5, u1 + 5, v1 + 5)) return; int top = Kit.house(c, u0, v0, u1, v1, 0, floors, st, s, door); Base.ruin(c, u0, v0, u1, v1, top, s, bad); }
        @Override protected void build(Canvas c) {
            for (int a : new int[]{-60, -4, 52}) { c.mix(-104, 0, a, 104, 0, a + 7, new short[]{P.ASPHALT_WORN, P.ASPHALT_WORN, P.ASPHALT, P.CRACKED, P.GRASS}, seed); c.mix(a, 0, -104, a + 7, 0, 104, new short[]{P.ASPHALT_WORN, P.ASPHALT_WORN, P.ASPHALT, P.CRACKED, P.GRASS}, seed + 1); }
            // tall slabs along the streets
            for (int i = 0; i < 3; i++) { block(c, -98 + i * 2, -100, -82 + i * 2 - 2, -66, 6 + i, Base.panel(), seed + i, E, 0.55); break; }
            block(c, -76, -100, -64, -66, 8, Base.panel(), seed + 2, W, 0.7); block(c, -48, -100, -10, -86, 9, Base.panel(), seed + 3, S, 0.5); block(c, 10, -100, 46, -86, 7, Base.panel(), seed + 4, S, 0.85); block(c, 66, -98, 80, -66, 9, Base.panel(), seed + 5, W, 0.6); block(c, 88, -98, 100, -66, 5, Base.panel(), seed + 6, W, 0.9);
            block(c, -100, -44, -84, -12, 5, Base.panel(), seed + 7, E, 0.75); block(c, -76, -46, -64, -10, 9, Base.panel(), seed + 8, E, 0.45); block(c, 64, 10, 100, 24, 9, Base.panel(), seed + 9, S, 0.65); block(c, -100, 66, -64, 80, 8, Base.panel(), seed + 10, N, 0.6); block(c, -100, 88, -70, 102, 5, Base.panel(), seed + 11, N, 0.95); block(c, 66, 66, 82, 100, 6, Base.panel(), seed + 12, W, 0.8);
            // the school, the shop, the house of culture
            Kit.Style sc = Base.brick(); sc.roofKind = 0; sc.roof = P.PLATE; block(c, -46, -48, -12, -28, 3, sc, seed + 13, S, 0.6); Kit.Style hall = Base.white(); hall.fh = 6; hall.furnished = false; block(c, 12, 66, 46, 98, 2, hall, seed + 14, N, 0.5); block(c, 10, -46, 44, -30, 1, Base.brick(), seed + 15, S, 0.4); block(c, -98, 12, -70, 30, 2, Base.brick(), seed + 16, N, 0.8);
            wheel(c, -28, 26); for (int i = 0; i < 6; i++) { int u = -44 + i * 6, v = 40; c.fill(u, 1, v, u + 2, 1, v + 1, i % 2 == 0 ? P.RUST : P.TERRA_LBLUE); }                     // the little cars of the fair
            for (int i = 0; i < 26; i++) { boolean alongU = i % 2 == 0; int lane = new int[]{-58, -2, 54}[i % 3] + (i % 4 < 2 ? 0 : 3), t = -100 + (Nz.hash(i, 7, seed) >>> 8) % 200; Base.car(c, alongU ? t : lane, alongU ? lane : t, alongU, seed + i); } Base.hulk(c, 30, 0, W, seed); Base.hulk(c, -2, -72, S, seed + 4); Base.copter(c, 34, 36, seed);
            for (int v = -104; v <= 104; v++) for (int u = -104; u <= 104; u++) { if (!c.in(u, v) || c.get(u, 1, v) != 0 || c.get(u, 0, v) != P.GRASS) continue; float r = Nz.rnd(u, v, seed + 40); if (r < 0.02f) c.set(u, 1, v, P.DEAD_BUSH); else if (r < 0.22f) c.set(u, 1, v, P.SHORT_GRASS); else if (r < 0.26f) c.set(u, 1, v, P.FERN); } for (int i = 0; i < 40; i++) { int u = -100 + (Nz.hash(i, 8, seed) >>> 8) % 200, v = -100 + (Nz.hash(i, 9, seed) >>> 8) % 200; if (c.near(u, v, u, v) && Math.abs(u + 28) > 22) Kit.tree(c, u, v, 0, i % 3, seed + i); }
            room(c, -28, 1, -38); room(c, 28, 1, 84); room(c, 72, 1, 17); Base.men(c, -28, 1, -38, 14, 48).with("army", "mono").with("drill", "max_hard"); Base.men(c, 28, 1, 84, 14, 48).with("army", "mono").with("drill", "max_hard"); Base.men(c, 72, 1, 17, 10, 44).with("army", "mono");
            int k = 0; for (int[] q : new int[][]{{-14, -46}, {42, -44}, {44, 96}, {-72, 28}, {98, 22}, {-66, 78}}) { c.clear(q[0], 1, q[1], q[0], 2, q[1]); String[] t = {"weapons", "food", "med", "parts", "rounds", "common"}, b = {P.CRATE_WEAPON, P.CRATE_FOOD, P.CRATE_MED, "chest[facing=%s,type=single]", P.CRATE_AMMO, "chest[facing=%s,type=single]"}; c.set(q[0], 1, q[1], c.f(b[k], N)); c.mark("loot", q[0], 1, q[1]).with("table", t[k++]); }
        }
        /** The big wheel that never turned. */
        private void wheel(Canvas c, int u, int v) {
            int R = 17, y = 20; if (!c.near(u - R - 3, v - 5, u + R + 3, v + 5)) return; c.fill(u - 10, 0, v - 4, u + 10, 0, v + 4, P.CONC); for (int s = -1; s <= 1; s += 2) for (int k = 0; k <= y; k++) { int o = (y - k) * 8 / y; c.set(u - o, k, v + s * 2, P.STEEL); c.set(u + o, k, v + s * 2, P.STEEL); } c.fill(u, y, v - 2, u, y, v + 2, P.IRON);
            for (int k = 0; k < 120; k++) { double a = k * Math.PI / 60; int x = (int) Math.round(Math.cos(a) * R), h = (int) Math.round(Math.sin(a) * R); c.set(u + x, y + h, v - 1, P.YELLOW_C); c.set(u + x, y + h, v + 1, P.YELLOW_C); } for (int k = 0; k < 12; k++) { double a = k * Math.PI / 6; for (int r = 1; r < R; r++) c.set(u + (int) Math.round(Math.cos(a) * r), y + (int) Math.round(Math.sin(a) * r), v, P.IRON_BARS); int x = u + (int) Math.round(Math.cos(a) * R), h = y + (int) Math.round(Math.sin(a) * R); if (Nz.rnd(k, 3, seed) < 0.15f) continue; c.fill(x - 1, h - 3, v - 1, x + 1, h - 3, v + 1, P.TERRA_YELLOW); c.fill(x - 1, h - 1, v - 1, x + 1, h - 1, v + 1, k % 2 == 0 ? P.TERRA_RED : P.TERRA_YELLOW); c.set(x, h - 2, v, P.IRON_BARS); }
        }
    }

    // ================================================================== the power station the Monolith holds
    public static final class Station extends Site {
        final int seed;
        public Station(String id, String name, int x, int z, int rot, int land, int y) { base(this, "station", id, name, x, z, rot, land, y, 176, 136); seed = id.hashCode(); war = PLANT; pad(-172, -132, 172, 132, 0, 40, P.GRASS, P.DIRT); dig(-160, 92, 40, 124, -6, P.CONC); }
        @Override protected void build(Canvas c) {
            c.fill(-166, 0, 76, 168, 0, 84, P.ASPHALT); c.fill(60, 0, -124, 68, 0, 130, P.ASPHALT); c.fill(-120, 0, -20, 60, 0, 76, P.PLATE);
            c.fill(-160, -5, 92, 40, -1, 124, B.WATER); c.walls(-161, 0, 91, 41, 1, 125, P.CONC); block(c, -84, true); block(c, 4, false);
            // the hall of the turbines runs before both blocks
            Kit.shed(c, -118, 30, 52, 66, 0, 18, P.LGRAY, P.STEEL_FLOOR, P.PLATE, 2 | 8, 13, 12); if (c.near(-118, 30, 52, 66)) for (int i = 0; i < 4; i++) { int u = -98 + i * 38; c.fill(u, 1, 42, u + 26, 1, 54, P.CONC); for (int x = 0; x <= 26; x++) { double r = x < 8 ? 3.2 : x < 18 ? 4.6 : 2.6; for (int y2 = -5; y2 <= 5; y2++) for (int z2 = -5; z2 <= 5; z2++) if (Math.hypot(y2, z2) <= r && y2 > -4) c.set(u + x, 6 + y2, 48 + z2, x % 9 == 8 ? P.STEEL : x > 18 ? P.TERRA_LBLUE : P.GREEN); } c.fill(u, 9, 40, u + 26, 9, 40, P.GRATE); }
            Kit.chimney(c, -40, -30, 0, 78, 5.5); Kit.cooling(c, 120, -80, 0, 56, 26); Kit.cooling(c, 120, -10, 0, 56, 26);
            // the yard of the transformers: posts, wires, humming boxes
            for (int i = 0; i < 4; i++) for (int j = 0; j < 2; j++) { int u = 80 + i * 20, v = 98 + j * 18; c.fill(u - 3, 1, v - 2, u + 3, 4, v + 2, P.OLIVE); for (int k = -2; k <= 2; k += 2) { c.fill(u + k, 5, v, u + k, 6, v, P.WHITE); c.set(u + k, 7, v, P.COPPER); } c.fill(u - 3, 1, v - 3, u + 3, 3, v - 3, P.IRON_BARS); } Kit.fenceBox(c, 72, 90, 150, 126, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); c.clear(72, 1, 106, 72, 3, 110); for (int i = 0; i < 3; i++) Kit.mast(c, 82 + i * 28, 88, 0, 26);
            Base.staff(c, 76, 36, 104, 58, 4, Mil.office(), seed, W, new short[]{P.BLACK, B.b("light_blue_concrete"), P.BLACK}); Base.mess(c, 114, 38, 142, 56, Base.white(), seed + 1, W); Base.garages(c, 74, -124, S, "t90m", "-", "btr82", "", "bmp3"); Base.garages(c, -166, -124, S, "-", "tigr", ""); Base.waterTower(c, 156, 66, 18); Base.fuel(c, -140, -96);
            // over the wreck of the second block a vault of steel stands, half drawn over it
            if (c.near(-20, -70, 70, 26)) for (int a = 0; a <= 64; a++) { double t = (a - 32) / 32.0; int h = (int) Math.round(58 * Math.sqrt(Math.max(0, 1 - t * t * t * t))), hn = a == 0 || a == 64 ? 0 : (int) Math.round(58 * Math.sqrt(Math.max(0, 1 - Math.pow((a + (a < 32 ? -1 : 1) - 32) / 32.0, 4)))); for (int v = -64; v <= -24; v++) c.fill(-4 + a, Math.min(h, hn + 1), v, -4 + a, h, v, a % 8 == 0 || Math.floorMod(v, 10) == 0 ? P.STEEL : P.STEEL_PLATES); }
            // walls and men
            for (int[] w : new int[][]{{-168, -128, 168, -126}, {-168, 128, 168, 130}, {-168, -128, -166, 130}, {166, -128, 168, 130}}) Mil.wall(c, w[0], w[1], w[2], w[3], 7); c.clear(59, 1, 127, 69, 7, 131); c.clear(59, 1, -129, 69, 7, -125); Base.checkpoint(c, 64, 118, N); Base.checkpoint(c, 64, -116, N); for (int[] q : new int[][]{{-164, -124}, {164, -124}, {-164, 126}, {164, 126}, {50, 128}, {78, 128}}) Mil.tower(c, q[0], q[1], 4, 3, seed, -1, 7);
            Mil.teeth(c, 40, 140, 90, 140, seed); for (int[] q : new int[][]{{-140, 20}, {-140, -50}, {156, 20}, {30, -110}}) { Mil.gunpit(c, q[0], q[1], 6, S); Base.machine(c, q[0], 1, q[1], q[1] > 0 ? "pantsir" : q[0] < 0 ? "tor" : "buk", N, "aa"); }
            Base.dugIn(c, -150, 60, W, "t90m"); Base.dugIn(c, 140, 76, S, "t90m");
            String[][] g = {{"-66", "2", "-44", "16"}, {"36", "2", "-10", "16"}, {"-60", "1", "36", "14"}, {"90", "1", "47", "14"}, {"46", "1", "-100", "12"}, {"-130", "1", "-20", "12"}}; int k = 0; room(c, 36, 2, -10); for (String[] q : g) { Mark m = Base.men(c, Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]), 48).with("army", "mono"); if (k++ == 0) m.with("warden", 1); }
            for (int u = -150; u <= 40; u += 24) { Kit.lamp(c, u, 74, 0, 8); Kit.lamp(c, u, 88, 0, 8); } for (int i = 0; i < 6; i++) Base.car(c, -100 + i * 22, 80, true, seed + i); Base.copter(c, -130, -60 + 30, seed);
        }
        /** A block of the station: the hall of the reactor in its tower, and for the one that stands whole a floor full of what is under it. */
        private void block(Canvas c, int u, boolean whole) {
            int u0 = u - 26, u1 = u + 26 + (whole ? 0 : 8), v0 = -62, v1 = 22, top = 42; if (!c.near(u0 - 5, v0 - 5, u1 + 5, v1 + 5)) return;
            c.fill(u0, 0, v0, u1, 0, v1, P.CONC); c.walls(u0, 1, v0, u1, 26, v1, P.LGRAY); c.walls(u0 + 1, 1, v0 + 1, u1 - 1, 26, v1 - 1, P.CONC); c.clear(u0 + 2, 1, v0 + 2, u1 - 2, 25, v1 - 2); c.fill(u0, 26, v0, u1, 26, v1, P.PLATE); c.walls(u0, 27, v0, u1, 27, v1, P.CONC);
            for (int y = 6; y < 26; y += 7) { for (int a = u0 + 4; a < u1 - 3; a += 6) { c.fill(a, y, v0, a + 2, y + 2, v0, P.PANE_BLUE); c.fill(a, y, v0 + 1, a + 2, y + 2, v0 + 1, B.AIR); } for (int a = v0 + 4; a < v1 - 3; a += 6) { c.fill(u0, y, a, u0, y + 2, a + 2, P.PANE_BLUE); c.fill(u0 + 1, y, a, u0 + 1, y + 2, a + 2, B.AIR); c.fill(u1, y, a, u1, y + 2, a + 2, P.PANE_BLUE); c.fill(u1 - 1, y, a, u1 - 1, y + 2, a + 2, B.AIR); } } c.walls(u0, 24, v0, u1, 25, v1, P.REDWHITE);
            // the higher part over the reactor
            c.walls(u0 + 6, 27, v0 + 4, u1 - 6, top, v0 + 48, P.LGRAY); c.fill(u0 + 7, 26, v0 + 5, u1 - 7, 26, v0 + 47, B.AIR); c.clear(u0 + 7, 27, v0 + 5, u1 - 7, top - 1, v0 + 47); c.fill(u0 + 6, top, v0 + 4, u1 - 6, top, v0 + 48, P.PLATE); for (int a = u0 + 10; a < u1 - 8; a += 7) c.fill(a, top - 5, v0 + 48, a + 3, top - 3, v0 + 48, P.PANE_BLUE);
            int cu = (u0 + u1) / 2, cv = v0 + 26;
            // the floor of the reactor: a round of coloured lids, a machine on rails over it
            c.fill(u0 + 2, 1, v0 + 2, u1 - 2, 1, v0 + 50, P.STEEL_FLOOR); for (int j = -13; j <= 13; j++) for (int i = -13; i <= 13; i++) if (Math.hypot(i, j) <= 13.2) c.set(cu + i, 1, cv + j, (Nz.hash(i / 1, j / 1, seed) >>> 8) % 7 == 0 ? P.YELLOW_C : (Nz.hash(i, j, seed + 1) >>> 8) % 5 == 0 ? P.TERRA_LBLUE : (Nz.hash(i, j, seed + 2) >>> 8) % 6 == 0 ? P.GREEN : P.LGRAY); c.ring(cu, cv, 1, 1, 15, 13.4, P.HAZARD);
            c.fill(u0 + 3, 18, cv - 1, u1 - 3, 18, cv + 1, P.STEEL); c.fill(u0 + 3, 19, cv - 2, u1 - 3, 19, cv - 2, P.YELLOW_C); c.fill(u0 + 3, 19, cv + 2, u1 - 3, 19, cv + 2, P.YELLOW_C); c.fill(cu - 2, 9, cv - 1, cu + 2, 17, cv + 1, P.STEEL_PLATES); for (int a = u0 + 6; a < u1 - 4; a += 9) for (int b = v0 + 6; b < v1 - 4; b += 9) if (b > v0 + 50 || a < u0 + 9 || a > u1 - 9) c.set(a, 25, b, P.SEA_LANTERN); for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) c.fill(cu + a * 18, 2, cv + b * 18, cu + a * 18, 25, cv + b * 18, P.BUNKER); for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) c.set(cu + a * 17, 8, cv + b * 18, P.SEA_LANTERN);
            // offices and the control room between the reactor and the turbines
            Kit.Style s = Mil.office(); s.furnished = false; s.roofKind = 3; Kit.house(c, u0 + 3, v1 - 18, u1 - 3, v1 - 3, 0, 3, s, seed + u, N); for (int a = u0 + 12; a < u1 - 6; a += 2) { c.set(a, 5, v1 - 5, c.f(a % 4 == 0 ? P.COMPUTER : P.RACK, N)); c.set(a, 9, v1 - 5, c.f(a % 4 == 0 ? P.DESK : P.RADIO, N)); } c.clear(cu - 3, 1, v1 - 1, cu + 3, 5, v1); c.clear(u0, 1, v0 + 54, u0 + 1, 5, v0 + 59); c.clear(u1 - 1, 1, v0 + 54, u1, 5, v0 + 59);
            if (whole) { c.set(u1 - 5, 2, v0 + 5, c.f(P.CRATE_WEAPON, S)); c.mark("loot", u1 - 5, 2, v0 + 5).with("table", "weapons"); c.set(u1 - 8, 2, v0 + 5, c.f(P.CRATE_AMMO, S)); c.mark("loot", u1 - 8, 2, v0 + 5).with("table", "rounds_mono"); c.set(u0 + 5, 2, v0 + 5, c.f("chest[facing=%s,type=single]", S)); c.mark("loot", u0 + 5, 2, v0 + 5).with("table", "vault"); c.set(u0 + 8, 2, v0 + 5, c.f("chest[facing=%s,type=single]", S)); c.mark("loot", u0 + 8, 2, v0 + 5).with("table", "command"); c.set(cu, 5, v1 - 8, c.f(P.MAP_TABLE, N)); }
            else { Base.ruin(c, u0, v0, u1, v0 + 60, top, seed + 3, 0.95); if (c.near(cu - 14, cv - 14, cu + 14, cv + 14)) for (int j = -13; j <= 13; j++) for (int i = -13; i <= 13; i++) { double d = Math.hypot(i, j); if (d > 12) continue; c.fill(cu + i, d < 6 ? -4 : -2, cv + j, cu + i, 1, cv + j, B.AIR); c.set(cu + i, d < 6 ? -5 : -3, cv + j, d < 6 ? B.b("magma_block") : B.b("coal_block")); if (d < 5 && Nz.rnd(i, j, seed) < 0.2f) c.set(cu + i, -4, cv + j, B.b("green_stained_glass")); } }
        }
    }
}
