package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * Where everybody begins: the square of the first town. One appears on a lit platform and has the Monolith before one's eyes, a black slab with a red
 * beam over it that stands in its own name for the letter in the middle; on the way to it wait those who help a newcomer, each at a stand with a sign,
 * and beside the platform stand two boards: what to begin with, and what is going on in the world just now. The avenues of the town end at its edge,
 * and the street round it carries the traffic.
 */
final class Arrival {
    private Arrival() { }
    /** The square reaches so far from the middle: the kerb of the street round it lies one block on. */
    static final int Q = 51;
    /** Where one appears: the middle of the platform, a block over the paving. */
    static final int PV = 36;
    private static final String[][] LETTERS = {
            {"10001", "11011", "10101", "10101", "10001", "10001", "10001"}, {"01110", "10001", "10001", "10001", "10001", "10001", "01110"}, {"10001", "10001", "10001", "11111", "10001", "10001", "10001"},
            {"00111", "01001", "01001", "01001", "01001", "01001", "10001"}, {"10001", "10001", "10011", "10101", "11001", "10001", "10001"}, {"11111", "00100", "00100", "00100", "00100", "00100", "00100"}};
    private static final int[] LETTER_AT = {-21, -15, -9, 5, 11, 17};

    static void draw(Canvas c, Town t) {
        if (!c.near(-Q, -Q, Q, Q)) return;
        paving(c); name(c); platform(c); stands(c, t); boards(c); edge(c, t);
    }

    private static void paving(Canvas c) {
        if (!c.collecting()) for (int v = -Q; v <= Q; v++) for (int u = -Q; u <= Q; u++) {
            if (!c.in(u, v)) continue; double r = Math.hypot(u, v); int a = Math.abs(u), b = Math.abs(v); short k;
            if (a == Q || b == Q) k = P.BLACKSTONE;
            else if (a <= 5 && b > 9) k = a == 5 ? P.QUARTZ : a == 0 && Math.floorMod(v, 6) < 3 ? P.RED : P.POLISHED_DEEP;                                     // the way to the platform and out to the north
            else if (b <= 5 && a > 26) k = b == 5 ? P.QUARTZ : P.POLISHED_DEEP;
            else if (r >= 29 && r < 30.6) k = P.RED;
            else if (r < 29) k = (Math.floorDiv(u, 3) + Math.floorDiv(v, 3) & 1) == 0 ? P.DEEP_TILES : P.POLISHED_DEEP;
            else k = Math.floorMod(u, 6) == 0 || Math.floorMod(v, 6) == 0 ? P.SMOOTH : P.ANDESITE_P;
            for (int y = 1; y <= 5; y++) if (c.get(u, y, v) != 0) c.set(u, y, v, B.AIR);                                                                       // the lamps of the avenues that ran here
            c.set(u, 0, v, k); c.set(u, -1, v, P.STONE);
        }
    }

    /** The name, letters seven blocks high; for the middle one stands the slab itself. */
    private static void name(Canvas c) {
        if (!c.near(-26, -8, 26, 12)) return;
        c.fill(-25, 1, -3, 25, 1, 3, P.POLISHED_DEEP); c.fill(-24, 2, -2, 24, 2, 2, P.BLACKSTONE); c.fill(-6, 1, -6, 6, 1, 6, P.POLISHED_DEEP); c.fill(-5, 2, -5, 5, 2, 5, P.BLACKSTONE); c.fill(-4, 3, -3, 4, 3, 3, P.BLACK);
        // a black wall that bears it on both its faces, bright on dark, between two red lines
        c.fill(-23, 3, 0, 23, 12, 0, P.BLACK); c.fill(-23, 13, 0, 23, 13, 0, P.RED); c.fill(-24, 3, 0, -24, 13, 0, P.BLACKSTONE); c.fill(24, 3, 0, 24, 13, 0, P.BLACKSTONE); c.fill(-23, 3, -1, 23, 3, 1, P.RED);
        for (int face = -1; face <= 1; face += 2) for (int n = 0; n < LETTERS.length; n++) for (int row = 0; row < 7; row++) for (int k = 0; k < 5; k++) if (LETTERS[n][row].charAt(k) == '1') c.set(face * (LETTER_AT[n] + k), 11 - row, face, (row + k & 1) == 0 ? P.SEA_LANTERN : P.QUARTZ);
        for (int s = -1; s <= 1; s += 2) c.fill(s * 3, 4, -1, s * 3, 12, 1, P.RED);
        c.fill(-2, 4, -1, 2, 38, 1, P.BLACK); c.fill(0, 5, -1, 0, 34, -1, P.SEA_LANTERN); c.fill(0, 5, 1, 0, 34, 1, P.SEA_LANTERN);
        c.fill(-1, 37, -1, 1, 37, 1, P.IRON); c.set(0, 38, 0, P.BEACON); c.set(0, 39, 0, B.b("red_stained_glass")); c.set(-2, 39, 0, P.ALARM); c.set(2, 39, 0, P.ALARM);
        // two pools before it, that give the letters back
        for (int s = -1; s <= 1; s += 2) { c.fill(s * 8, 0, 6, s * 23, 0, 10, P.BLACKSTONE); c.fill(s * 9, 0, 7, s * 22, 0, 9, P.WATER); c.fill(s * 9, -1, 7, s * 22, -1, 9, P.SEA_LANTERN); }
    }

    private static void platform(Canvas c) {
        if (!c.near(-8, PV - 8, 8, PV + 9)) return; int r = 6;
        c.fill(-r, 1, PV - r, r, 1, PV + r, P.QUARTZ); c.walls(-r, 1, PV - r, r, 1, PV + r, P.SEA_LANTERN); c.walls(-r + 2, 1, PV - r + 2, r - 2, 1, PV + r - 2, P.BLACK); c.fill(-1, 1, PV - 1, 1, 1, PV + 1, P.RED);
        c.fill(-3, 1, PV - r - 1, 3, 1, PV - r - 1, c.f("quartz_stairs[facing=%s]", S));
        for (int s = -1; s <= 1; s += 2) { c.fill(s * r, 2, PV + r, s * r, 7, PV + r, P.BLACK); c.set(s * r, 8, PV + r, P.SEA_LANTERN); c.set(s * r, 2, PV - r, P.SEA_LANTERN); c.fill(s * (r + 1), 1, PV - 2, s * (r + 1), 1, PV + 2, c.f("quartz_stairs[facing=%s]", s < 0 ? E : W)); }
        c.fill(-r, 2, PV + r, r, 5, PV + r, P.BLACK); c.fill(-r + 1, 6, PV + r, r - 1, 6, PV + r, P.BLACKSTONE);                                              // a wall at one's back: one goes forward
        c.mark("spawn", 0, 2, PV).with("yaw", c.yaw(N)); c.mark("text", 0, 4, PV + r - 1).with("id", "back").with("yaw", c.yaw(N)).with("scale", 3).with("text", "ДОБРО ПОЖАЛОВАТЬ\nВ МОНОЛИТ");
    }

    /** Six stands along the way, three on a side, each open to it. */
    private static void stands(Canvas c, Town t) {
        String[][] who = {{"guide", "Комендант", "steve", "КАК ТУТ ЖИТЬ"}, {"kit", "Интендант", "alex", "НАБОР НОВИЧКА"}, {"travel", "Диспетчер", "kai", "РЕЙСЫ В ГОРОДА"}, {"medic", "Медик", "sunny", "ЛЕЧЕНИЕ"}, {"mechanic", "Механик", "efe", "ТЕХНИКА"}, {"oilman", "Нефтяник", "makena", "НЕФТЬ"}};
        for (int i = 0; i < 6; i++) {
            int s = i % 2 == 0 ? -1 : 1, u = s * 17, v = 28 - i / 2 * 7; if (!c.near(u - 5, v - 4, u + 5, v + 4)) continue;
            short cloth = i % 3 == 0 ? P.WOOL_RED : i % 3 == 1 ? P.WOOL_BLACK : P.WOOL_WHITE; int in = s < 0 ? E : W;                                      // open to the way
            c.fill(u - 3, 0, v - 2, u + 3, 0, v + 2, P.BLACKSTONE); c.fill(u + s * 3, 1, v - 2, u + s * 3, 4, v + 2, P.BLACK); c.set(u + s * 3, 3, v, P.SEA_LANTERN);
            for (int q : new int[]{-2, 2}) { c.fill(u - s * 3, 1, v + q, u - s * 3, 4, v + q, P.DEEP_BRICKS); c.set(u + s, 1, v + q, P.BARREL); c.set(u + s * 2, 1, v + q, P.BARREL); }
            for (int k = -3; k <= 3; k++) c.fill(u + k, 5, v - 2, u + k, 5, v + 2, (k & 1) == 0 ? cloth : P.WOOL_BLACK); c.fill(u - s * 3, 6, v - 2, u - s * 3, 7, v + 2, P.BLACK); c.fill(u - s * 4, 5, v - 2, u - s * 4, 5, v + 2, B.b("black_stained_glass"));
            c.fill(u - s * 3, 1, v - 1, u - s * 3, 1, v + 1, B.b("polished_blackstone_slab[type=bottom]")); c.set(u, 0, v, P.SEA_LANTERN);
            c.mark("npc", u - s, 1, v).with("role", who[i][0]).with("name", who[i][1]).with("skin", who[i][2]).with("yaw", c.yaw(in)).with("land", t.land);
            c.mark("text", u - s * 4, 7, v).with("id", "stand_" + who[i][0]).with("yaw", c.yaw(in)).with("scale", 2).with("text", who[i][3]);
        }
    }

    /** On either side of the platform a board that looks at it, what to begin with and what goes on in the world just now; two more at the edge of the dark floor, the rules and the keys. */
    private static void boards(Canvas c) { board(c, -13, PV, E, "start"); board(c, 13, PV, W, "now"); board(c, -29, 10, E, "rules"); board(c, 29, 10, W, "keys"); }
    /** A black board nine wide and six high that looks to one side. */
    private static void board(Canvas c, int u, int v, int face, String id) {
        if (!c.near(u - 2, v - 6, u + 2, v + 6)) return;
        c.fill(u, 1, v - 4, u, 6, v + 4, P.BLACK); c.fill(u, 1, v - 5, u, 7, v - 5, P.BLACKSTONE); c.fill(u, 1, v + 5, u, 7, v + 5, P.BLACKSTONE); c.fill(u, 7, v - 4, u, 7, v + 4, P.RED); c.set(u, 8, v - 5, P.SEA_LANTERN); c.set(u, 8, v + 5, P.SEA_LANTERN);
        c.mark("text", u + du(face), 2, v).with("id", "board_" + id).with("yaw", c.yaw(face)).with("scale", 1).with("text", "").with("board", id);
    }

    /** The rim: trees in the corners, flags of the Monolith along the north, lamps, benches, posts across the ends of the avenues. */
    private static void edge(Canvas c, Town t) {
        for (int su = -1; su <= 1; su += 2) for (int sv = -1; sv <= 1; sv += 2) {
            int u0 = Math.min(su * 33, su * 47), u1 = Math.max(su * 33, su * 47), v0 = Math.min(sv * 33, sv * 47), v1 = Math.max(sv * 33, sv * 47); if (!c.near(u0 - 3, v0 - 3, u1 + 3, v1 + 3)) continue;
            c.fill(u0 - 1, 0, v0 - 1, u1 + 1, 0, v1 + 1, P.BLACKSTONE); c.fill(u0, 0, v0, u1, 0, v1, P.GRASS); Civ.garden(c, u0, v0, u1, v1, t.land, t.seed + su * 3 + sv);
        }
        for (int u = -30; u <= 30; u += 12) { if (Math.abs(u) < 6) continue; Kit.flag(c, u, -40, 0, 14, P.WOOL_BLACK, P.WOOL_RED, P.WOOL_BLACK); }
        for (int s = -1; s <= 1; s += 2) {
            for (int v = -24; v <= 44; v += 17) { if (v == 10) continue; Kit.lamp(c, s * 30, v, 0, 6); if (c.near(s * 32, v + 4, s * 32, v + 8)) c.fill(s * 32, 1, v + 5, s * 32, 1, v + 7, c.f("dark_oak_stairs[facing=%s]", s < 0 ? W : E)); }
            for (int k = -4; k <= 4; k += 2) { c.set(s * (Q - 1), 1, k, P.CONC_WALL); c.set(k, 1, s * (Q - 1), P.CONC_WALL); }
        }
        // men of the town on guard, who shoot at nobody
        c.mark("garrison", 0, 1, -30).with("size", 6).with("radius", 26).with("hostile", 0).with("army", Civ.army(t.land)).with("kit", "").with("crew", 0);
    }
}
