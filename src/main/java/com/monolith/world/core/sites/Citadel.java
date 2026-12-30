package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/**
 * The Citadel of MONOLITH in the middle of the world: a fortress a kilometre across on its own island. A walled harbour behind
 * the Sea Gate, an airfield under the north wall, works and stores in the south-west, and the black tower over the vault in the south-east.
 * It is the richest place there is, and somebody already lives in it.
 */
public class Citadel extends Site {
    /** The inner face of the wall, its thickness and height. */
    static final int W = 500, T = 6, H = 12;
    /** The Sea Gate: the opening along v. */
    static final int SG0 = -288, SG1 = -233;
    /** The gate of the airfield along u, and the land gates. */
    static final int NG0 = -268, NG1 = -232, LG = 7;

    public Citadel() {
        id = "citadel"; name = "ЦИТАДЕЛЬ МОНОЛИТ"; type = "citadel"; x = 0; z = 0; rot = 0; y = Geo.SEA + 4; hu = 600; hv = 660; rank = 3; war = CITY; land = Geo.CITADEL; gated = true; hostile = true; doors = new int[][]{{0, 524}};
        pad(-585, -640, 585, -507, 0, 30, P.GRASS, P.DIRT);                    // the airfield under the north wall
        pad(-512, -512, 512, 512, 0, 36, P.GRASS, P.DIRT);                     // the fortress
        pad(-720, -8, -512, 8, 0, 10, P.GRAVEL, B.STONE);                      // the way down to the western landing
        basin(70, -440, 470, -110, 15);                                        // the harbour
        basin(84, -110, 104, -26, 13); basin(116, -110, 136, -26, 13);         // the pens of the submarines
        dig(250, -106, 452, -62, -17, P.CONC);                                 // the dry dock
        basin(470, SG0, 548, SG1, 15);                                         // the way through the Sea Gate
        channel(575, -260.5, 1180, -260.5, 28, 15, 30);
        pad(512, SG0 - 13, 800, SG0 - 3, -1, 4, P.PLATE, B.STONE); pad(512, SG1 + 3, 800, SG1 + 13, -1, 4, P.PLATE, B.STONE);     // the moles
    }

    /** Four regions meet in the middle of the Citadel: the harbour and the keep are cities, the works a plant, the airfield with its fuel is oil. */
    @Override public int warAt(int wx, int wz) { int dx = (int) Geo.delta(x, wx), dz = (int) Geo.delta(z, wz); return dz < 0 ? (dx < 0 ? OIL : CITY) : (dx < 0 ? PLANT : CITY); }

    @Override protected void build(Canvas c) {
        streets(c); walls(c); harbour(c); airfield(c); works(c); keep(c); outside(c);
        if (c.ed >= 2) { under(c); locks(c); }
    }

    // ------------------------------------------------------------------ under the fortress
    /** The mazes under the Citadel: twenty cells each way, two levels, their first cell here. */
    private static final int MN = 20, MU = -80, MV = -80, D1 = -30, D2 = -40, VF = -17, IN = 19;
    private final Maze upper = new Maze(MN, MN, 77001, 26), lower = new Maze(MN, MN, 77002, 16);
    private static int cu(int i) { return MU + i * Crypt.CELL + Crypt.MID; }
    private static int cv(int j) { return MV + j * Crypt.CELL + Crypt.MID; }
    /**
     * The other way into the vault: from a hut by the western landing, outside the wall, a stair and a long passage under the wall lead into a maze under
     * the middle of the Citadel; one must go down to its lower level and come up again in another corner to find the passage that ends before the locks.
     */
    private void under(Canvas c) {
        Crypt.Look a = Crypt.stone(), b = Crypt.black(); a.lights = 4; a.posts = 4; a.squad = 5; a.army = "mono"; a.kit = "black"; a.cages = 5; a.beasts = new String[]{"minecraft:husk", "minecraft:skeleton", "minecraft:zombie"}; a.chests = 45; a.loot = "crypt";
        b.lights = 5; b.posts = 4; b.squad = 6; b.army = "mono"; b.kit = "black"; b.cages = 4; b.beasts = new String[]{"minecraft:wither_skeleton", "minecraft:stray", "minecraft:husk"}; b.chests = 70; b.loot = "crypt_deep";
        // the hut on the way from the landing, and the stair in it
        if (c.near(-548, 9, -528, 26)) {
            c.fill(-546, 0, 10, -530, 0, 24, P.CONC); c.fill(-546, -3, 10, -530, -1, 24, P.BUNKER); c.walls(-546, 1, 10, -530, 5, 24, P.BUNKER); c.clear(-545, 1, 11, -531, 4, 23); c.fill(-546, 5, 10, -530, 5, 24, P.PLATE); c.clear(-540, 1, 10, -537, 3, 10); c.set(-538, 4, 9, c.f(P.LAMP, N)); c.set(-545, 4, 15, P.SEA_LANTERN);
            c.set(-545, 1, 23, P.DRUM_RUST); c.set(-544, 1, 23, P.DRUM_OLIVE); c.set(-545, 1, 11, P.BARREL); c.mark("garrison", -534, 1, 13).with("size", 5).with("radius", 22).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0);
        }
        int n = Crypt.flight(c, -543, IN, E, 1, D1, a, 77003, false); int foot = -543 + n; Crypt.passage(c, foot, IN, MU - 1, IN, D1, a, 77004);
        for (int u = -460; u < MU - 20; u += 90) if (c.near(u - 8, IN - 7, u + 8, IN + 7)) { Crypt.hall(c, u - 5, IN - 4, u + 5, IN + 4, D1, 5, a, 77005 + u); c.walls(u - 6, D1 - 1, IN - 5, u + 6, D1 + 4, IN + 5, P.STONE_BRICKS); c.clear(u - 6, D1, IN - 1, u - 6, D1 + 2, IN + 1); c.clear(u + 6, D1, IN - 1, u + 6, D1 + 2, IN + 1); c.set(u - 4, D1, IN - 4, P.BARREL); c.set(u + 4, D1, IN + 4, P.BARREL); c.set(u, D1 + 4, IN, P.SEA_LANTERN); c.mark("garrison", u, D1, IN + 2).with("size", 6).with("radius", 20).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0); }
        // the mazes; the passage comes in at the west, in the row of cells whose middle it runs along
        int in = (IN - Crypt.MID - MV) / Crypt.CELL; int[] s1 = {17, 2}, s2 = {2, 17};
        a.rooms = new int[][]{{s1[0], s1[1], s1[0], s1[1]}, {0, in, 0, in}}; b.rooms = new int[][]{{s1[0], s1[1], s1[0], s1[1]}, {8, 8, 11, 11}, {MN - 1, s2[1], MN - 1, s2[1]}};
        Crypt.maze(c, upper, MU, MV, D1, a, 77010); Crypt.maze(c, lower, MU, MV, D2, b, 77011);
        if (c.near(MU - 2, cv(in) - 2, MU + 4, cv(in) + 2)) c.clear(MU - 1, D1, cv(in) - 1, cu(0), D1 + 2, cv(in) + 1);
        for (int[] s : new int[][]{s1}) { int u = MU + s[0] * Crypt.CELL, v = MV + s[1] * Crypt.CELL; c.clear(u, D1, v, u + 6, D1 + 3, v + 6); c.clear(u, D2, v, u + 6, D2 + 3, v + 6); Crypt.winding(c, cu(s[0]), cv(s[1]), D2, D1, b, 77012); }
        // the hall of the guard in the middle of the lower level
        int h0 = MU + 8 * Crypt.CELL + 1, h1 = MU + 12 * Crypt.CELL - 2; if (c.near(h0 - 1, h0 - 1, h1 + 1, h1 + 1)) {
            Crypt.hall(c, h0, h0, h1, h1, D2, 7, b, 77013); Crypt.upper(c, h0, h0, h1, h1, D2 + 4, D2 + 6, b, 77013); int m = (h0 + h1) / 2;
            for (int u = h0 + 6; u <= h1 - 6; u += 9) for (int v = h0 + 6; v <= h1 - 6; v += 9) c.fill(u, D2, v, u + 1, D2 + 6, v + 1, P.BLACKSTONE); c.fill(m - 1, D2, m - 1, m + 1, D2, m + 1, P.GOLD); c.set(m, D2 + 1, m, c.f("chest[facing=%s,type=single]", S)); c.mark("loot", m, D2 + 1, m).with("table", "crypt_deep");
            c.mark("garrison", m, D2, m + 5).with("size", 14).with("radius", 26).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0);
        }
        // from the far corner of the lower level under the black tower, round its foot, and by a long stair up into the hall of the locks through its southern wall
        int gu = MU + MN * Crypt.CELL, gv = cv(s2[1]); Crypt.passage(c, gu, gv, 224, gv, D2, b, 77014); Crypt.passage(c, 224, gv, 224, 293, D2, b, 77015); Crypt.passage(c, 224, 293, 243, 293, D2, b, 77016);
        if (c.near(gu - 6, gv - 2, gu + 1, gv + 2)) c.clear(cu(MN - 1), D2, gv - 1, gu, D2 + 2, gv + 1); if (c.near(221, gv - 2, 226, gv + 2)) c.clear(221, D2, gv - 1, 225, D2 + 2, gv + 1); if (c.near(222, 289, 227, 295)) c.clear(223, D2, 289, 226, D2 + 2, 294);
        if (c.near(239, 264, 247, 296)) {
            c.mix(241, VF - 1, 265, 245, VF + 6, 268, b.wall, 77017); Crypt.flight(c, 243, 268, S, VF + 1, D2, b, 77018, true); c.clear(242, VF + 1, 265, 244, VF + 4, 267); c.fill(242, VF, 265, 244, VF, 267, P.POLISHED_DEEP); c.set(243, VF + 5, 267, Crypt.SOUL);
        }
    }
    /**
     * The hall before the vault: four sockets, one for each key of the Monolith, in a row before the door. A key is put into its socket with the hand; what
     * is in stays in until the season ends, whoever has brought it, and when all are there the door goes.
     */
    private void locks(Canvas c) {
        if (!c.near(226, 257, 250, 267)) return; int fy = VF;
        c.clear(229, fy + 1, 260, 244, fy + 5, 264); c.clear(229, fy + 1, 265, 241, fy + 5, 265); c.fill(229, fy, 260, 246, fy, 265, P.POLISHED_DEEP); c.fill(229, fy, 262, 244, fy, 262, P.RED); c.fill(229, fy + 6, 260, 244, fy + 6, 265, P.BLACKSTONE); for (int u = 231; u <= 243; u += 4) c.set(u, fy + 6, 262, P.SEA_LANTERN);
        c.clear(241, fy + 1, 259, 244, fy + 4, 259); c.fill(240, fy + 5, 259, 245, fy + 5, 259, P.HAZARD);
        for (int k = 0; k < 4; k++) {
            int u = 231 + k * 3; c.set(u, fy + 1, 264, Crypt.GILDED); c.set(u, fy + 2, 264, c.f("end_portal_frame[eye=false,facing=%s]", N)); c.fill(u, fy + 1, 265, u, fy + 5, 265, P.OBSIDIAN); c.fill(u - 1, fy + 1, 265, u - 1, fy + 5, 265, P.BLACKSTONE); if (k == 3) c.fill(u + 1, fy + 1, 265, u + 1, fy + 5, 265, P.BLACKSTONE);
            c.mark("lock", u, fy + 2, 264).with("k", k + 1).with("yaw", c.yaw(N)); c.mark("text", u, fy + 4, 264).with("id", "lock_" + (k + 1)).with("yaw", c.yaw(N)).with("scale", 1).with("text", "ЗАМОК " + new String[]{"I", "II", "III", "IV"}[k]).with("lock", k + 1);
        }
        c.mark("text", 242, fy + 6, 257).with("id", "vault").with("yaw", c.yaw(S)).with("scale", 1).with("text", "ХРАНИЛИЩЕ МОНОЛИТА");
    }

    // ------------------------------------------------------------------ the wall and its gates
    private void walls(Canvas c) {
        int a = W, b = W + T;
        // north, with the gate of the airfield
        Mil.wall(c, -b, -b, NG0 - 1, -a, H); Mil.wall(c, NG1 + 1, -b, b, -a, H);
        // south, with the land gate
        Mil.wall(c, -b, a, -LG - 1, b, H); Mil.wall(c, LG + 1, a, b, b, H); c.fill(-LG, 10, a, LG, H, b, P.BUNKER); c.fill(-LG, H, a, LG, H, b, P.PLATE);
        // west
        Mil.wall(c, -b, -b, -a, -LG - 1, H); Mil.wall(c, -b, LG + 1, -a, b, H); c.fill(-b, 10, -LG, -a, H, LG, P.BUNKER); c.fill(-b, H, -LG, -a, H, LG, P.PLATE);
        // east, with the Sea Gate
        Mil.wall(c, a, -b, b, SG0 - 1, H); Mil.wall(c, a, SG1 + 1, b, b, H);
        // towers: the corners, and along the walls
        int[] at = {-334, -167, 0, 167, 334};
        for (int s = -1; s <= 1; s += 2) for (int t = -1; t <= 1; t += 2) tower(c, s * (a + 3), t * (a + 3), 9, 6, s > 0 ? W : E, "c" + s + t);
        for (int p : at) {
            if (Math.abs(p - (NG0 + NG1) / 2) > 60) tower(c, p, -(a + 3), 8, 5, S, "n" + p);
            if (p != 0) tower(c, p, a + 3, 8, 5, N, "s" + p);
            if (p != 0) tower(c, -(a + 3), p, 8, 5, E, "w" + p);
            if (Math.abs(p - (SG0 + SG1) / 2) > 90) tower(c, a + 3, p, 8, 5, W, "e" + p);
        }
        // ---- the south gate
        landGate(c, "south", "Южные ворота", true, a + 2, S);
        landGate(c, "west", "Западные ворота", false, -(a + 4), W);
        // ---- the gate of the airfield: wide and high, under a steel beam between two towers
        if (c.near(NG0 - 40, -b - 12, NG1 + 40, -a + 12)) {
            tower(c, NG0 - 10, -(a + 3), 8, 6, S, "ng0"); tower(c, NG1 + 10, -(a + 3), 8, 6, S, "ng1");
            c.fill(NG0, 16, -b, NG1, 18, -a, P.STEEL); c.fill(NG0, 19, -b, NG1, 19, -a, P.STEEL_FLOOR); c.fill(NG0, 20, -b, NG1, 20, -b, P.STEEL_BARS); c.fill(NG0, 20, -a, NG1, 20, -a, P.STEEL_BARS);
            for (int u = NG0 + 4; u < NG1; u += 7) { c.set(u, 15, -a - 3, P.SEA_LANTERN); c.set(u, 16, -b, P.HAZARD); c.set(u, 16, -a, P.HAZARD); }
            c.fill(NG0, 0, -b, NG1, 0, -a, P.ASPHALT); c.fill(NG0, 0, -a - 3, NG1, 0, -a - 3, P.HAZARD);
            Mil.slideGate(c, "air", "Ворота аэродрома", true, NG0, NG1, -a - 4, -a - 2, 1, 14, P.STEEL, "monolith_f35b:armor_steel|iron_block", new int[]{NG1 + 4, 2, -a + 6}, false);
            Mil.lever(c, NG1 + 4, 2, -a + 6, S);
        }
        // ---- the Sea Gate
        seaGate(c);
    }

    private void tower(Canvas c, int u, int v, int r, int floors, int door, String key) {
        if (!c.near(u - r - 3, v - r - 3, u + r + 3, v + r + 3)) return;
        int top = Mil.tower(c, u, v, r, floors, key.hashCode(), door, H);
        // every other tower has men in it
        if ((key.hashCode() & 1) == 0 || key.startsWith("c") || key.startsWith("ng")) c.mark("garrison", u + 2, top + 1, v + 2).with("size", key.startsWith("c") ? 6 : 4).with("radius", 12).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0);
        if (key.startsWith("c")) { c.walls(u - 3, top, v - 3, u + 3, top, v + 3, P.HAZARD); c.mark("vehicle", u, top + 1, v).with("id", key.hashCode() % 2 == 0 ? "pantsir" : "tor").with("yaw", 0).with("group", "aa"); }
    }

    /** A gate for vehicles: fifteen wide, nine high, with two towers and a room over the way. */
    private void landGate(Canvas c, String gid, String gname, boolean alongU, int line, int out) {
        // line: the middle of the wall across; the opening is -LG..LG along the wall
        boolean hit = alongU ? c.near(-40, line - 30, 40, line + 30) : c.near(line - 30, -40, line + 30, 40); if (!hit) return;
        int in = back(out);
        if (alongU) { tower(c, -LG - 11, line + 1, 8, 5, in, gid + "a"); tower(c, LG + 11, line + 1, 8, 5, in, gid + "b"); }
        else { tower(c, line + 1, -LG - 11, 8, 5, in, gid + "a"); tower(c, line + 1, LG + 11, 8, 5, in, gid + "b"); }
        int a0 = out == S ? W : -W - T, a1 = out == S ? W + T : -W;
        // the roadway through, the lintel lamps, the hazard stripes
        if (alongU) { c.fill(-LG, 0, a0 - 14, LG, 0, a1 + 14, P.ASPHALT); c.clear(-LG, 1, a0, LG, 9, a1); for (int u = -LG + 1; u <= LG; u += 4) c.set(u, 10, (a0 + a1) / 2, P.SEA_LANTERN); c.fill(-LG, 0, a0, LG, 0, a0, P.HAZARD); c.fill(-LG, 0, a1, LG, 0, a1, P.HAZARD); }
        else { c.fill(a0 - 14, 0, -LG, a1 + 14, 0, LG, P.ASPHALT); c.clear(a0, 1, -LG, a1, 9, LG); for (int v = -LG + 1; v <= LG; v += 4) c.set((a0 + a1) / 2, 10, v, P.SEA_LANTERN); c.fill(a0, 0, -LG, a0, 0, LG, P.HAZARD); c.fill(a1, 0, -LG, a1, 0, LG, P.HAZARD); }
        int t0 = (a0 + a1) / 2 - 1, t1 = (a0 + a1) / 2 + 1;
        int lu = alongU ? LG + 5 : (out == W ? -W + 6 : W - 6), lv = alongU ? (out == S ? W - 6 : -W + 6) : LG + 5;
        Mil.slideGate(c, gid, gname, alongU, -LG, LG, t0, t1, 1, 9, P.STEEL, "monolith_f35b:armor_steel|iron_block", new int[]{lu, 2, lv}, gid.equals("south"));
        Mil.lever(c, lu, 2, lv, in);
        // the guard room over the way
        if (alongU) { c.fill(-LG - 2, H + 1, a0, LG + 2, H + 5, a1, P.BUNKER); c.clear(-LG - 1, H + 1, a0 + 1, LG + 1, H + 4, a1 - 1); for (int u = -LG; u <= LG; u += 3) { c.set(u, H + 2, a0, c.f(P.EMBRASURE, out == S ? N : S)); c.set(u, H + 2, a1, c.f(P.EMBRASURE, out == S ? S : N)); } c.clear(-LG - 2, H + 1, (a0 + a1) / 2, -LG - 2, H + 2, (a0 + a1) / 2); c.clear(LG + 2, H + 1, (a0 + a1) / 2, LG + 2, H + 2, (a0 + a1) / 2); c.set(0, H + 5, (a0 + a1) / 2, P.SEA_LANTERN); }
        else { c.fill(a0, H + 1, -LG - 2, a1, H + 5, LG + 2, P.BUNKER); c.clear(a0 + 1, H + 1, -LG - 1, a1 - 1, H + 4, LG + 1); for (int v = -LG; v <= LG; v += 3) { c.set(a0, H + 2, v, c.f(P.EMBRASURE, W)); c.set(a1, H + 2, v, c.f(P.EMBRASURE, E)); } c.clear((a0 + a1) / 2, H + 1, -LG - 2, (a0 + a1) / 2, H + 2, -LG - 2); c.clear((a0 + a1) / 2, H + 1, LG + 2, (a0 + a1) / 2, H + 2, LG + 2); c.set((a0 + a1) / 2, H + 5, 0, P.SEA_LANTERN); }
        c.mark("garrison", alongU ? 0 : (a0 + a1) / 2, H + 1, alongU ? (a0 + a1) / 2 : 0).with("size", 8).with("radius", 26).with("hostile", 1).with("army", "mono").with("kit", "black");
        // blocks across the road outside
        for (int k = 0; k < 3; k++) { int d = 26 + k * 14, side = k % 2 == 0 ? -1 : 1; for (int i = 0; i < 9; i++) { int p = side * (LG - i); if (alongU) c.set(p, 1, out == S ? W + T + d : -W - T - d, c.f(P.JERSEY, E)); else c.set(out == W ? -W - T - d : W + T + d, 1, p, c.f(P.JERSEY, N)); } }
    }

    private void seaGate(Canvas c) {
        int a = W, u0 = 486, u1 = 524;
        if (!c.near(u0 - 30, SG0 - 50, u1 + 30, SG1 + 50)) return;
        int floor = -20;                                                      // the bottom of the channel
        Kit.Style st = Mil.bunker(); st.fh = 4;
        for (int s = 0; s < 2; s++) {
            int v0 = s == 0 ? SG0 - 34 : SG1 + 1, v1 = s == 0 ? SG0 - 1 : SG1 + 34;
            c.fill(u0, floor - 2, v0, u1, 0, v1, P.BUNKER);
            int top = Kit.house(c, u0, v0, u1, v1, 0, 13, st, 70 + s, s == 0 ? N : S);
            // the look of it: dark corners, a lit slit down the face to the sea and the face to the harbour, a crown
            for (int[] q : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}}) c.fill(q[0] - (q[0] == u0 ? 1 : -1), floor, q[1] - (q[1] == v0 ? 1 : -1), q[0], top + 4, q[1], P.BLACK);
            int mv = (v0 + v1) / 2; c.fill(u1, 6, mv - 1, u1, top - 4, mv, P.SEA_LANTERN); c.fill(u0, 6, mv - 1, u0, top - 4, mv, P.SEA_LANTERN); c.fill(u1 + 1, 4, mv - 3, u1 + 1, top - 2, mv - 2, P.BLACK); c.fill(u1 + 1, 4, mv + 1, u1 + 1, top - 2, mv + 2, P.BLACK);
            c.walls(u0, top + 1, v0, u1, top + 2, v1, P.BUNKER); for (int u = u0; u <= u1; u += 2) { c.set(u, top + 3, v0, P.BLACK); c.set(u, top + 3, v1, P.BLACK); } for (int v = v0; v <= v1; v += 2) { c.set(u0, top + 3, v, P.BLACK); c.set(u1, top + 3, v, P.BLACK); }
            // a light for ships on the corner over the channel, a searchlight, room for a launcher
            int lv = s == 0 ? v1 - 3 : v0 + 3; c.fill(u1 - 4, top + 1, lv - 1, u1 - 2, top + 9, lv + 1, P.BUNKER); c.fill(u1 - 4, top + 10, lv - 1, u1 - 2, top + 11, lv + 1, s == 0 ? P.LAMP_ON : P.SEA_LANTERN); c.fill(u1 - 5, top + 12, lv - 2, u1 - 1, top + 12, lv + 2, P.BLACK);
            c.walls((u0 + u1) / 2 - 4, top, mv - 4, (u0 + u1) / 2 + 4, top, mv + 4, P.HAZARD); c.mark("vehicle", (u0 + u1) / 2, top + 1, mv).with("id", s == 0 ? "pantsir" : "tor").with("yaw", -90).with("group", "aa");
            c.set(u1 - 8, top + 1, s == 0 ? v0 + 3 : v1 - 3, c.f(P.SEARCHLIGHT, E)); c.set(u0 + 6, top + 1, s == 0 ? v1 - 3 : v0 + 3, c.f(P.SIREN, W));
            c.mark("garrison", u0 + 8, 1, s == 0 ? v0 + 8 : v1 - 8).with("size", 10).with("radius", 30).with("hostile", 1).with("army", "mono").with("kit", "black");
            c.mark("garrison", u0 + 10, top + 1, mv).with("size", 6).with("radius", 20).with("hostile", 1).with("army", "mono").with("kit", "black");
        }
        // the quay walls of the passage, down to the bottom
        c.fill(a - 30, floor, SG0 - 1, u0 - 1, 0, SG0 - 1, P.BUNKER); c.fill(a - 30, floor, SG1 + 1, u0 - 1, 0, SG1 + 1, P.BUNKER);
        // the gate itself: two leaves of steel from the bottom of the channel to well over the water
        int[] lever = {u0 + 6, 18, SG1 + 2};
        Mil.slideGate(c, "sea", "Морские ворота", false, SG0, SG1, 503, 507, floor + 1, 14, P.STEEL, "monolith_f35b:armor_steel|iron_block", lever, false);
        // rust and hazard bands on the leaves, lamps on top
        c.fill(503, Mil.sea(c) + 1, SG0, 503, Mil.sea(c) + 1, SG1, P.RUST); c.fill(507, Mil.sea(c) + 1, SG0, 507, Mil.sea(c) + 1, SG1, P.RUST);
        // the control room of the gate, in the south tower, with a window on the channel
        int cv = SG1 + 1; c.fill(u0 + 8, 18, cv, u0 + 14, 19, cv, P.ARMOR_GLASS); Mil.lever(c, u0 + 6, 18, cv + 1, S); c.set(u0 + 8, 17, cv + 2, c.f(P.DESK, N)); c.set(u0 + 10, 17, cv + 2, c.f(P.COMPUTER, N)); c.set(u0 + 4, 17, cv + 2, c.f(P.RADIO, N));
    }

    // ------------------------------------------------------------------ streets
    private void streets(Canvas c) {
        road(c, -8, 20, 8, W - 1); road(c, -8, -20, 8, -486);            // the avenue north to south
        road(c, -W + 1, -8, -20, 8); road(c, 20, -8, 470, 8);          // and east to west
        road(c, -486, 474, 486, 486); road(c, -486, 20, -474, 474); road(c, 474, 20, 486, 474);            // the ring behind the walls
        road(c, -486, -486, 60, -474); road(c, -486, -474, -474, -20);
        // the square in the middle
        if (c.near(-44, -44, 44, 44)) {
            c.fill(-40, 0, -40, 40, 0, 40, P.TILES); c.walls(-40, 0, -40, 40, 0, 40, P.PLATE); c.fill(-8, 0, -40, 8, 0, 40, P.ASPHALT); c.fill(-40, 0, -8, 40, 0, 8, P.ASPHALT);
            c.fill(-9, 0, -9, 9, 0, 9, P.TILES); c.disc(0, 0, 1, 1, 6.5, P.BLACKSTONE); c.disc(0, 0, 2, 2, 4.5, P.BLACKSTONE);
            c.fill(-1, 3, -1, 1, 30, 1, P.BLACK); c.fill(0, 31, 0, 0, 36, 0, P.BLACK); c.fill(0, 6, -1, 0, 28, -1, P.SEA_LANTERN); c.fill(0, 6, 1, 0, 28, 1, P.SEA_LANTERN); c.set(0, 37, 0, P.BEACON);
            for (int[] q : new int[][]{{-30, -30}, {30, -30}, {-30, 30}, {30, 30}}) { Kit.flag(c, q[0], q[1], 0, 14, P.BLACK, P.YELLOW_C, P.BLACK); for (int i = -6; i <= 6; i += 4) for (int j = -6; j <= 6; j += 4) if (Math.abs(i) + Math.abs(j) > 4) Kit.tree(c, q[0] + i, q[1] + j, 0, 2, 5); }
            for (int[] q : new int[][]{{-14, -14}, {14, -14}, {-14, 14}, {14, 14}}) Kit.lamp(c, q[0], q[1], 0, 6);
            c.mark("plaza", 0, 1, 12).with("name", name);
        }
    }
    private void road(Canvas c, int u0, int v0, int u1, int v1) {
        if (u0 > u1) { int t = u0; u0 = u1; u1 = t; } if (v0 > v1) { int t = v0; v0 = v1; v1 = t; }
        if (!c.touches(u0 - 3, v0 - 3, u1 + 3, v1 + 3)) return;
        boolean alongU = u1 - u0 >= v1 - v0;
        if (alongU) { c.fill(u0, 0, v0 - 2, u1, 0, v1 + 2, P.PLATE); Kit.street(c, u0, v0, u1, v1, 0, true); for (int u = u0 + 12; u < u1; u += 28) { Kit.lamp(c, u, v0 - 2, 0, 6); Kit.lamp(c, u + 14, v1 + 2, 0, 6); } }
        else { c.fill(u0 - 2, 0, v0, u1 + 2, 0, v1, P.PLATE); Kit.street(c, u0, v0, u1, v1, 0, true); for (int v = v0 + 12; v < v1; v += 28) { Kit.lamp(c, u0 - 2, v, 0, 6); Kit.lamp(c, u1 + 2, v + 14, 0, 6); } }
    }

    // ------------------------------------------------------------------ the harbour
    private void harbour(Canvas c) {
        if (!c.near(40, -500, 500, -18)) return;
        int sea = Mil.sea(c);
        // the quays
        c.fill(46, 0, -464, 494, 0, -441, P.PLATE); c.fill(46, 0, -464, 69, 0, -86, P.PLATE); c.fill(471, 0, -464, 494, 0, SG0 - 1, P.PLATE); c.fill(471, 0, SG1 + 1, 494, 0, -86, P.PLATE); c.fill(46, 0, -109, 249, 0, -18, P.PLATE); c.fill(453, 0, -109, 494, 0, -18, P.PLATE); c.fill(250, 0, -61, 452, 0, -18, P.PLATE);
        c.fill(69, 0, -441, 470, 0, -441, P.HAZARD); c.fill(69, 0, -441, 69, 0, -110, P.HAZARD); c.fill(471, 0, -441, 471, 0, SG0 - 1, P.HAZARD); c.fill(471, 0, SG1 + 1, 471, 0, -110, P.HAZARD); c.fill(69, 0, -109, 471, 0, -109, P.HAZARD);
        for (int u = 80; u <= 460; u += 14) { c.set(u, 1, -442, P.IRON); c.set(u, 1, -108, P.IRON); }
        for (int v = -430; v <= -120; v += 14) { c.set(68, 1, v, P.IRON); if (v < SG0 - 4 || v > SG1 + 4) c.set(472, 1, v, P.IRON); }
        for (int u = 60; u <= 480; u += 30) { Kit.lamp(c, u, -452, 0, 9); }
        for (int v = -420; v <= -120; v += 30) { Kit.lamp(c, 58, v, 0, 9); }
        // two piers from the western quay
        for (int v0 : new int[]{-342, -242}) { c.fill(70, -20, v0, 200, 0, v0 + 14, P.CONC); c.fill(70, 0, v0, 200, 0, v0 + 14, P.PLATE); c.walls(70, 0, v0, 200, 0, v0 + 14, P.HAZARD); for (int u = 84; u <= 196; u += 14) { c.set(u, 1, v0, P.IRON); c.set(u, 1, v0 + 14, P.IRON); } for (int u = 90; u <= 190; u += 25) Kit.lamp(c, u, v0 + 7, 0, 7); }
        // the long northern quay: sheds, cranes, fuel for ships
        for (int i = 0; i < 3; i++) Kit.shed(c, 90 + i * 84, -498, 150 + i * 84, -470, 0, 9, i == 1 ? P.TERRA_CYAN : P.CONC, P.STEEL_FLOOR, P.PLATE, 4, 9, 6);
        for (int i = 0; i < 3; i++) Kit.crane(c, 120 + i * 110, 138 + i * 110, -448, 0, 22, 16);
        for (int i = 0; i < 3; i++) Kit.tank(c, 372 + i * 26, -484, 0, 8, 11, P.WHITE, i == 1 ? P.RED : P.BLUE);
        Kit.containers(c, 345, -466, 360, -444, 0, 3);
        // the pens of the submarines: a bunker over two wet docks
        if (c.near(74, -112, 146, -14)) {
            c.fill(78, 1, -110, 142, 11, -18, P.BUNKER); c.fill(78, 7, -110, 142, 7, -18, P.BUNKER_OLIVE); c.fill(76, 12, -112, 144, 12, -16, P.BUNKER);
            for (int u0 : new int[]{84, 116}) { c.clear(u0 - 1, 1, -110, u0 + 21, 7, -22); c.clear(u0, sea + 1, -110, u0 + 20, 0, -26); c.fill(u0 - 1, 8, -110, u0 + 21, 8, -110, P.HAZARD); for (int v = -104; v <= -30; v += 9) { c.set(u0 + 10, 8, v, P.SEA_LANTERN); } }
            c.clear(106, 1, -109, 113, 6, -22);
            c.clear(110, 1, -18, 111, 3, -18); c.fill(105, 0, -110, 115, 0, -18, P.STEEL_FLOOR);
            c.fill(100, 13, -80, 120, 13, -50, P.BUNKER_OLIVE); c.fill(106, 14, -70, 114, 14, -60, P.BUNKER);
            c.mark("garrison", 110, 1, -40).with("size", 8).with("radius", 34).with("hostile", 1).with("army", "mono").with("kit", "black");
        }
        // the dry dock: seventeen deep, with a steel caisson to the harbour, steps down and blocks for a keel
        if (c.near(246, -112, 456, -58)) {
            c.fill(250, -17, -109, 452, 0, -107, P.STEEL); c.fill(250, 0, -109, 452, 0, -107, P.HAZARD); c.fill(250, -4, -108, 452, -4, -108, P.RUST);
            for (int k = 0; k < 6; k++) { c.fill(250, -17, -106 + k, 452, -17 + (5 - k) * 2, -106 + k, P.CONC); c.fill(250, -17, -62 - k, 452, -17 + (5 - k) * 2, -62 - k, P.CONC); }
            for (int u = 262; u <= 440; u += 9) { c.fill(u, -16, -86, u + 1, -15, -82, P.SPRUCE_LOG); }
            for (int i = 0; i < 16; i++) { c.fill(250 + i, -17, -100, 250 + i, -2 - i, -100, P.CONC); c.set(250 + i, -1 - i, -100, c.f(P.CONC_STAIRS, W)); }
            for (int u = 270; u <= 440; u += 34) { c.set(u, 1, -111, P.SEA_LANTERN); c.set(u, 1, -60, P.SEA_LANTERN); }
            // a hull on the blocks: half built
            for (int u = 290; u <= 410; u++) { double t = (u - 350) / 60.0, hw = 9 * Math.sqrt(Math.max(0, 1 - t * t * t * t)); int w = (int) Math.round(hw); if (w < 1) continue; for (int y = -14; y <= -3; y++) { int ww = Math.max(1, (int) Math.round(w * (0.55 + 0.45 * (y + 14) / 11.0))); c.set(u, y, -84 - ww, P.RUST); c.set(u, y, -84 + ww, P.RUST); if (y == -14) c.fill(u, y, -84 - ww, u, y, -84 + ww, P.RUST); if (u % 10 == 0) c.fill(u, y, -84 - ww, u, y, -84 + ww, y % 4 == 0 ? P.STEEL : B.AIR); } }
            Kit.crane(c, 300, 316, -60, 0, 24, 20); Kit.crane(c, 380, 396, -60, 0, 24, 20);
        }
        // the office of the port and its tower, workshops
        Kit.house(c, 400, -54, 462, -26, 0, 3, Mil.office(), 31, S); c.mark("garrison", 430, 1, -40).with("size", 8).with("radius", 34).with("hostile", 1).with("army", "mono").with("kit", "black");
        Kit.control(c, 480, -66, 0, 26, P.CONC, P.GLASS_CYAN);
        Kit.shed(c, 160, -58, 240, -28, 0, 9, P.CONC, P.STEEL_FLOOR, P.PLATE, 1 | 4, 9, 6); Kit.shed(c, 262, -52, 380, -26, 0, 8, P.TERRA_CYAN, P.STEEL_FLOOR, P.PLATE, 1, 9, 6);
        Kit.containers(c, 475, -430, 492, -300, 0, 8); Kit.containers(c, 475, -220, 492, -100, 0, 9);
        c.mark("vehicle", 60, 1, -300).with("id", "tigr").with("yaw", 0); c.mark("vehicle", 60, 1, -200).with("id", "btr82").with("yaw", 0).with("group", "armor");
    }

    // ------------------------------------------------------------------ the airfield and the air sector
    private void airfield(Canvas c) {
        // outside the wall: the runway, a taxiway along it, an apron for the heavy ones
        if (c.near(-590, -645, 590, -505)) {
            Kit.runway(c, -540, 540, -604, -564, 0);
            c.fill(-540, 0, -548, 540, 0, -538, P.ASPHALT); for (int u = -540; u <= 540; u++) if (Math.floorMod(u, 6) < 3) c.set(u, 0, -543, P.YELLOW_LINE);
            for (int u : new int[]{-530, -250, 0, 250, 530}) c.fill(u - 6, 0, -563, u + 6, 0, -549, P.ASPHALT);
            c.fill(-120, 0, -537, 480, 0, -512, P.PLATE); c.fill(NG0, 0, -537, NG1, 0, -507, P.ASPHALT);
            for (int u = -100; u <= 460; u += 80) { c.fill(u, 0, -530, u + 40, 0, -530, P.YELLOW_LINE); c.fill(u + 20, 0, -536, u + 20, 0, -514, P.YELLOW_LINE); }
            for (int u = -520; u <= 520; u += 40) { c.set(u, 1, -537, P.LIGHT_BLUE); c.set(u, 1, -549, P.LIGHT_BLUE); }
            Kit.fence(c, -582, -636, 582, -636, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); Kit.fence(c, -582, -636, -582, -508, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); Kit.fence(c, 582, -636, 582, -508, 0, 3, P.CHAIN_FENCE, P.CONC_WALL);
            for (int u : new int[]{-560, -280, 280, 560}) { Kit.watchtower(c, u, -624, 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE); }
            for (int u : new int[]{-420, -140, 140, 420}) { Mil.gunpit(c, u, -620, 5, S); c.mark("vehicle", u, 1, -620).with("id", u < 0 ? "shilka" : "tunguska").with("yaw", 180).with("group", "aa"); }
            // the wind and the lights of the approach
            Kit.mast(c, 0, -628, 0, 16); for (int k = 1; k <= 3; k++) { c.set(-540 - k * 9, 1, -584, P.LIGHT_RED); c.set(540 + k * 9, 1, -584, P.LIGHT_RED); }
            c.mark("garrison", -560, 10, -624).with("size", 3).with("radius", 8).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0); c.mark("garrison", 560, 10, -624).with("size", 3).with("radius", 8).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0);
        }
        if (!c.near(-500, -500, -18, -18)) return;
        // inside: the apron and the shelters
        c.fill(-466, 0, -442, -40, 0, -358, P.PLATE); c.clear(NG0, 1, -499, NG1, 9, -443); c.fill(NG0, 0, -499, NG1, 0, -443, P.ASPHALT); for (int v = -499; v <= -360; v++) if (Math.floorMod(v, 6) < 3) c.set(-250, 0, v, P.YELLOW_LINE);
        for (int u = -460; u <= -50; u += 6) if (Math.floorMod(u, 12) < 6) c.set(u, 0, -400, P.YELLOW_LINE);
        int[] sh = {-440, -388, -336, -284, -180, -128, -76}; String[] jets = {"su57", "su35", "", "su57", "mig31", "", "su34"};
        for (int i = 0; i < sh.length; i++) { Mil.shelter(c, sh[i] - 15, -352, sh[i] + 15, -316, 12, N); if (!jets[i].isEmpty()) c.mark("vehicle", sh[i], 1, -332).with("id", jets[i]).with("yaw", 180).with("group", "air"); }
        // workshops for aircraft, the pads of the helicopters
        Kit.shed(c, -468, -300, -396, -246, 0, 15, P.CONC, P.STEEL_FLOOR, P.PLATE, 2, 31, 12); Kit.shed(c, -468, -236, -396, -182, 0, 15, P.OLIVE, P.STEEL_FLOOR, P.PLATE, 2, 31, 12);
        c.fill(-395, 0, -300, -330, 0, -182, P.PLATE);
        String[] helis = {"ka52", "mi28", "mi8", "ka52", "", "mi24"}; int n = 0;
        for (int v : new int[]{-286, -236}) for (int u : new int[]{-160, -110, -60}) { Kit.helipad(c, u, v, 0); if (!helis[n].isEmpty()) c.mark("vehicle", u, 2, v).with("id", helis[n]).with("yaw", 180).with("group", "air"); n++; }
        // the tower, the radar, the fuel
        Kit.house(c, -64, -470, -24, -448, 0, 2, Mil.office(), 41, S); Kit.control(c, -44, -459, 8, 30, P.CONC, P.GLASS_CYAN); c.mark("garrison", -50, 1, -458).with("size", 8).with("radius", 30).with("hostile", 1).with("army", "mono").with("kit", "black");
        Kit.radome(c, -430, -120, 0, 9, 10); Kit.house(c, -452, -96, -408, -78, 0, 1, Mil.bunker(), 42, E); Kit.mast(c, -400, -140, 0, 40);
        for (int[] q : new int[][]{{-380, -90}, {-440, -50}, {-360, -150}}) { Mil.gunpit(c, q[0], q[1], 6, E); }
        c.mark("vehicle", -380, 1, -90).with("id", "s400").with("yaw", 0).with("group", "aa"); c.mark("vehicle", -440, 1, -50).with("id", "buk").with("yaw", 0).with("group", "aa");
        for (int i = 0; i < 4; i++) Kit.tank(c, -180 + i * 30, -150, 0, 9, 9, P.WHITE, P.YELLOW_C); Kit.fenceBox(c, -196, -166, -74, -134, 0, 2, P.CHAIN_FENCE, P.CONC_WALL);
        // the airmen
        Kit.house(c, -330, -170, -286, -152, 0, 3, Mil.barrack(), 43, S); Kit.house(c, -330, -140, -286, -122, 0, 3, Mil.barrack(), 44, N); Kit.house(c, -270, -170, -214, -140, 0, 2, Mil.office(), 45, S);
        c.mark("garrison", -308, 1, -161).with("size", 8).with("radius", 34).with("hostile", 1).with("army", "mono").with("kit", "black");
        for (int u = -330; u <= -210; u += 12) Kit.tree(c, u, -108, 0, 1, 7);
    }

    // ------------------------------------------------------------------ the works: oil, power, the factory, the tanks, the powder
    private void works(Canvas c) {
        if (!c.near(-500, 18, -18, 500)) return;
        // --- the refinery
        if (c.near(-470, 30, -244, 240)) {
            c.fill(-466, 0, 34, -246, 0, 236, P.PLATE);
            int[] hgt = {30, 36, 26, 34, 28};
            for (int i = 0; i < 5; i++) { int u = -450 + i * 22, v = 52; c.disc(u, v, 1, hgt[i], 3.2, i % 2 == 0 ? P.WHITE : P.LGRAY); c.ring(u, v, hgt[i] / 2, hgt[i] / 2, 4.4, 3.2, P.STEEL_FLOOR); c.ring(u, v, hgt[i], hgt[i], 4.4, 3.2, P.STEEL_FLOOR); c.set(u, hgt[i] + 1, v, P.ALARM); for (int y = 1; y <= hgt[i]; y++) c.set(u + 4, y, v, c.f("ladder[facing=%s]", E)); }
            // pipes on racks
            for (int v : new int[]{66, 70}) { c.fill(-456, 6, v, -330, 6, v, P.IRON); c.fill(-456, 7, v, -330, 7, v, v == 66 ? P.COPPER_OX : P.RUST); for (int u = -456; u <= -330; u += 9) c.fill(u, 1, v, u, 5, v, P.IRON_BARS); }
            for (int i = 0; i < 5; i++) c.fill(-450 + i * 22, 7, 55, -450 + i * 22, 7, 66, P.RUST);
            Kit.chimney(c, -262, 52, 0, 50, 2.6); c.set(-262, 52, 52, P.CAMPFIRE); c.set(-262, 51, 52, P.NETHER_BRICKS);
            Kit.shed(c, -340, 40, -290, 64, 0, 8, P.CONC, P.STEEL_FLOOR, P.PLATE, 4, 7, 5); Kit.house(c, -456, 84, -420, 100, 0, 2, Mil.office(), 51, S);
            for (int j = 0; j < 2; j++) for (int i = 0; i < 4; i++) Kit.tank(c, -440 + i * 34, 140 + j * 38, 0, 12, 13, (i + j) % 2 == 0 ? P.WHITE : P.LGRAY, P.RED);
            Kit.sphere(c, -292, 140, 0, 8, P.WHITE); Kit.sphere(c, -270, 140, 0, 8, P.WHITE); Kit.sphere(c, -292, 178, 0, 8, P.WHITE);
            for (int i = 0; i < 4; i++) c.fill(-440 + i * 34, 1, 153, -440 + i * 34, 1, 165, P.RUST);
            c.fill(-456, 1, 112, -256, 1, 112, P.RUST); Kit.fenceBox(c, -464, 36, -248, 234, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); c.clear(-250, 1, 100, -246, 3, 110);
            // where the fuel is poured: two works of the mod stand here already
            c.fill(-286, 0, 196, -252, 0, 230, P.ASPHALT); c.fill(-284, 6, 200, -254, 6, 226, P.STEEL_FLOOR); for (int[] q : new int[][]{{-284, 200}, {-254, 200}, {-284, 226}, {-254, 226}}) c.fill(q[0], 1, q[1], q[0], 5, q[1], P.IRON);
            c.mark("entity", -276, 1, 213).with("id", "monolith_f35b:refinery").with("yaw", 0).with("stock", 48); c.mark("entity", -262, 1, 213).with("id", "monolith_f35b:refinery").with("yaw", 0).with("stock", 48);
            c.mark("garrison", -438, 1, 92).with("size", 8).with("radius", 30).with("hostile", 1).with("army", "mono").with("kit", "black");
            for (int i = 0; i < 6; i++) { c.set(-300 + i * 2, 1, 222, i % 2 == 0 ? P.DRUM_RED : P.DRUM_OLIVE); }
        }
        // --- the power station
        if (c.near(-236, 30, -24, 216)) {
            c.fill(-232, 0, 34, -28, 0, 212, P.PLATE);
            Kit.shed(c, -222, 46, -132, 84, 0, 16, P.CONC, P.STEEL_FLOOR, P.PLATE, 4, 9, 6); Kit.chimney(c, -112, 58, 0, 62, 4.2); Kit.chimney(c, -88, 58, 0, 62, 4.2);
            Kit.cooling(c, -190, 150, 0, 42, 20); Kit.cooling(c, -136, 150, 0, 42, 20);
            for (int i = 0; i < 4; i++) for (int j = 0; j < 3; j++) { int u = -96 + i * 14, v = 110 + j * 30; c.fill(u, 1, v, u + 3, 3, v + 5, P.LGRAY); c.set(u + 1, 4, v + 1, P.IRON_BARS); c.set(u + 2, 4, v + 4, P.IRON_BARS); c.set(u + 1, 5, v + 1, P.LIGHTNING_ROD); c.set(u + 2, 5, v + 4, P.LIGHTNING_ROD); c.set(u - 1, 1, v + 2, c.f(P.GENERATOR, W)); }
            Kit.fenceBox(c, -104, 100, -36, 200, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); for (int v = 104; v <= 196; v += 23) { c.fill(-40, 1, v, -40, 14, v, P.IRON_BARS); c.fill(-44, 14, v, -36, 14, v, P.IRON_BARS); }
            c.fill(-170, 1, 85, -170, 1, 128, P.RUST); c.fill(-150, 1, 85, -150, 1, 128, P.RUST);
        }
        // --- the factory: two halls where machines are put together
        if (c.near(-470, 246, -250, 390)) {
            c.fill(-466, 0, 250, -254, 0, 386, P.PLATE);
            for (int k = 0; k < 2; k++) { int v0 = 256 + k * 66; Kit.shed(c, -460, v0, -270, v0 + 50, 0, 14, k == 0 ? P.CONC : P.TERRA_CYAN, P.STEEL_FLOOR, P.PLATE, 2 | 8, 15, 9);
                for (int u = -440; u <= -290; u++) { c.set(u, 1, v0 + 18, P.LINE_BELT); c.set(u, 1, v0 + 32, P.LINE_BELT); } for (int u = -430; u <= -300; u += 22) { c.set(u, 1, v0 + 14, P.LINE_ARM); c.set(u + 11, 1, v0 + 36, P.LINE_ARM); c.fill(u, 12, v0 + 2, u, 12, v0 + 48, P.YELLOW_C); }
                c.fill(-455, 1, v0 + 3, -448, 3, v0 + 8, P.IRON); c.fill(-455, 1, v0 + 42, -448, 2, v0 + 47, P.COPPER); c.set(-446, 1, v0 + 25, c.f(P.DESK, E)); c.set(-446, 1, v0 + 23, c.f(P.COMPUTER, E)); }
            c.fill(-460, 1, 308, -420, 3, 320, P.COAL); c.fill(-410, 1, 308, -380, 2, 320, P.IRON); Kit.containers(c, -370, 308, -280, 320, 0, 12);
            c.mark("garrison", -360, 1, 262).with("size", 8).with("radius", 40).with("hostile", 1).with("army", "mono").with("kit", "black");
            c.mark("loot", -452, 4, 4 + 256).with("table", "parts"); c.set(-452, 4, 260, P.CHEST); c.mark("loot", -452, 4, 4 + 322).with("table", "parts"); c.set(-452, 4, 326, P.CHEST);
        }
        // --- the powder: stores under turf behind a bank
        if (c.near(-470, 392, -250, 472)) {
            for (int j = 0; j < 2; j++) for (int i = 0; i < 6; i++) Mil.igloo(c, -458 + i * 34, 400 + j * 36, -438 + i * 34, 424 + j * 36, j == 0 ? S : N, 90 + i + j * 7);
            c.fill(-462, 0, 427, -258, 0, 433, P.GRAVEL); Kit.fenceBox(c, -466, 394, -254, 468, 0, 3, P.WIRE_FENCE, P.CONC_WALL); c.clear(-254, 1, 428, -254, 3, 432);
            Kit.watchtower(c, -260, 400, 0, 8, P.IRON, P.STEEL_FLOOR, P.OLIVE);
        }
        // --- the tanks: garages round a yard, a workshop, fuel
        if (c.near(-236, 226, -24, 470)) {
            c.fill(-230, 0, 230, -30, 0, 466, P.PLATE); c.fill(-214, 0, 268, -46, 0, 424, P.ASPHALT);
            String[] ids = {"t90m", "t14", "t90m", "bmp3", "t80bvm", "t72b3", "bmp3", "terminator", "tos", "msta", "pantsir", "t90m", "tigr", "tigr", "btr82", "himars"};
            for (int k = 0; k < 2; k++) for (int i = 0; i < 8; i++) {
                int u0 = -220 + i * 22, v0 = k == 0 ? 236 : 440, v1 = v0 + 18;
                c.fill(u0, 0, v0, u0 + 18, 7, v1, P.CONC); c.clear(u0 + 1, 1, v0 + (k == 0 ? 1 : 0), u0 + 17, 6, v1 - (k == 0 ? 0 : 1)); c.fill(u0, 7, v0, u0 + 18, 7, v1, P.OLIVE); c.fill(u0 + 1, 7, k == 0 ? v1 : v0, u0 + 17, 7, k == 0 ? v1 : v0, P.HAZARD); c.set(u0 + 9, 6, (v0 + v1) / 2, P.SEA_LANTERN);
                c.set(u0 + 9, 4, k == 0 ? v0 : v1, P.BLACK); String id = ids[k * 8 + i]; if ((i + k) % 3 != 2) c.mark("vehicle", u0 + 9, 1, (v0 + v1) / 2).with("id", id).with("yaw", k == 0 ? 0 : 180).with("group", "armor");
            }
            Kit.shed(c, -220, 300, -150, 340, 0, 10, P.OLIVE, P.STEEL_FLOOR, P.PLATE, 2, 13, 7); Kit.tank(c, -60, 300, 0, 6, 8, P.WHITE, P.RED); Kit.tank(c, -60, 320, 0, 6, 8, P.WHITE, P.YELLOW_C);
            c.fill(-100, 0, 330, -70, 0, 350, P.ASPHALT); c.fill(-98, 5, 332, -72, 5, 348, P.STEEL_FLOOR); for (int[] q : new int[][]{{-98, 332}, {-72, 332}, {-98, 348}, {-72, 348}}) c.fill(q[0], 1, q[1], q[0], 4, q[1], P.IRON);
            c.mark("entity", -85, 1, 340).with("id", "monolith_f35b:refinery").with("yaw", 0).with("stock", 32);
            Kit.house(c, -140, 360, -70, 378, 0, 2, Mil.barrack(), 61, N); c.mark("garrison", -105, 1, 369).with("size", 12).with("radius", 44).with("hostile", 1).with("army", "mono").with("kit", "black");
            Kit.house(c, -220, 360, -160, 378, 0, 2, Mil.barrack(), 62, N); c.mark("garrison", -190, 1, 369).with("size", 10).with("radius", 44).with("hostile", 1).with("army", "mono").with("kit", "black");
        }
    }

    // ------------------------------------------------------------------ the black tower, the vault under it, the barracks
    private void keep(Canvas c) {
        if (!c.near(18, 18, 500, 500)) return;
        monolith(c);
        // the parade ground and the barracks round it
        if (c.near(30, 30, 230, 200)) {
            c.fill(60, 0, 60, 200, 0, 170, P.ASPHALT); c.walls(60, 0, 60, 200, 0, 170, P.WHITE_LINE); for (int u = 80; u <= 180; u += 20) c.fill(u, 0, 80, u, 0, 150, P.WHITE_LINE);
            c.fill(118, 0, 40, 142, 2, 56, P.TILES); c.fill(118, 3, 40, 142, 3, 44, P.TILES); for (int i = 0; i < 3; i++) Kit.flag(c, 122 + i * 8, 42, 3, 12, P.BLACK, i == 1 ? P.YELLOW_C : P.BLACK, P.BLACK);
            for (int u = 64; u <= 196; u += 22) { Kit.lamp(c, u, 58, 0, 8); Kit.lamp(c, u, 172, 0, 8); }
        }
        for (int i = 0; i < 4; i++) {
            int v0 = 210 + i * 34; if (!c.near(36, v0 - 2, 190, v0 + 20)) continue;
            Kit.house(c, 40, v0, 104, v0 + 16, 0, 3, Mil.barrack(), 200 + i, E); Kit.house(c, 120, v0, 184, v0 + 16, 0, 3, Mil.barrack(), 210 + i, W);
            if (i % 2 == 0) { c.mark("garrison", 72, 1, v0 + 8).with("size", 10).with("radius", 40).with("hostile", 1).with("army", "mono").with("kit", "black"); c.mark("garrison", 152, 1, v0 + 8).with("size", 10).with("radius", 40).with("hostile", 1).with("army", "mono").with("kit", "black"); }
            for (int u = 44; u <= 180; u += 9) if (u < 106 || u > 118) Kit.tree(c, u, v0 + 24, 0, 2, 11);
        }
        // mess, hospital with its own pad, the armoury, the comms
        Kit.house(c, 40, 360, 110, 392, 0, 1, Mil.office(), 221, N); Kit.house(c, 130, 360, 184, 392, 0, 2, Mil.office(), 222, N);
        if (c.near(326, 36, 474, 150)) {
            Kit.Style w = new Kit.Style().wall(P.WHITE, P.RED).win(2, 3, P.PANE).inside(P.TILES, P.SEA_LANTERN, P.CONC_STAIRS).trim(P.WHITE); w.roof = P.PLATE;
            int top = Kit.house(c, 340, 44, 410, 72, 0, 4, w, 223, S); c.fill(372, top - 5, 73, 378, top - 3, 73, P.RED); c.fill(374, top - 7, 73, 376, top - 1, 73, P.RED);
            Kit.helipad(c, 440, 58, 0); c.mark("vehicle", 440, 2, 58).with("id", "mi8").with("yaw", 180).with("group", "air");
            Kit.house(c, 340, 96, 392, 118, 0, 2, Mil.office(), 224, N); for (int u = 344; u <= 466; u += 10) Kit.tree(c, u, 84, 0, 0, 12);
        }
        if (c.near(326, 156, 474, 200)) {   // the armoury: a bunker full of crates
            c.fill(340, 0, 160, 400, 7, 196, P.BUNKER); c.clear(343, 1, 163, 397, 5, 193); c.fill(340, 7, 160, 400, 7, 196, P.BUNKER_OLIVE); c.clear(340, 1, 177, 342, 3, 179); c.fill(340, 4, 177, 340, 4, 179, P.HAZARD);
            for (int u = 346; u <= 394; u += 4) for (int v : new int[]{165, 191}) { boolean w = (u / 4) % 2 == 0; c.set(u, 1, v, c.f(w ? P.CRATE_WEAPON : P.CRATE_AMMO, v == 165 ? S : N)); c.mark("loot", u, 1, v).with("table", w ? "weapons" : "ammo"); }
            for (int u = 350; u <= 390; u += 10) { c.set(u, 6, 178, P.SEA_LANTERN); c.set(u, 1, 178, c.f(P.SHELL_RACK, N)); }
            c.mark("garrison", 368, 1, 178).with("size", 8).with("radius", 30).with("hostile", 1).with("army", "mono").with("kit", "black");
        }
        if (c.near(400, 380, 474, 470)) { Kit.house(c, 410, 400, 460, 430, 0, 2, Mil.bunker(), 225, W); Kit.mast(c, 440, 450, 0, 66); Kit.radome(c, 420, 452, 0, 6, 5); c.mark("garrison", 435, 1, 415).with("size", 6).with("radius", 30).with("hostile", 1).with("army", "mono").with("kit", "black"); }
        // homes of the officers: four houses in a garden
        for (int i = 0; i < 4; i++) { int u0 = 340 + i * 34; if (!c.near(u0 - 2, 218, u0 + 28, 250)) continue; Kit.Style h = new Kit.Style().wall(P.BRICKS, P.SMOOTH).win(2, 3, P.PANE).door(Kit.DARK_DOOR).roof(1, P.DEEP_TILES, "deepslate_tile_stairs[facing=%s]"); Kit.house(c, u0, 224, u0 + 20, 238, 0, 2, h, 230 + i, S); Kit.tree(c, u0 + 24, 244, 0, 1, 13); Kit.tree(c, u0 - 4, 228, 0, 0, 14); }
    }

    /** The Monolith: a black slab of a tower a hundred and ten high on a stepped base, the command of the Citadel on top, the vault under it. */
    private void monolith(Canvas c) {
        int u0 = 228, u1 = 272, v0 = 236, v1 = 264;
        if (!c.near(196, 204, 304, 296)) return;
        // the base: three steps
        c.fill(204, 1, 212, 296, 3, 288, P.BUNKER); c.fill(210, 4, 218, 290, 6, 282, P.BLACKSTONE); c.fill(216, 7, 224, 284, 8, 276, P.BLACK);
        c.fill(204, 3, 212, 296, 3, 288, P.PLATE); c.fill(210, 6, 218, 290, 6, 282, P.POLISHED_DEEP);
        // stairs up to the door on the south side
        for (int i = 0; i < 8; i++) { c.fill(244, 1 + i, 296 - i, 256, 1 + i, 296 - i, c.f(P.BUNKER_STAIRS, N)); c.clear(244, 2 + i, 296 - i, 256, 12, 296 - i); c.fill(244, 1, 295 - i, 256, i, 295 - i, P.BUNKER); }
        c.fill(244, 4, 277, 256, 7, 289, P.BLACKSTONE); c.clear(244, 9, 265, 256, 12, 288); c.fill(244, 8, 265, 256, 8, 289, P.POLISHED_DEEP);
        Kit.Style st = new Kit.Style().wall(P.BLACK, P.BLACKSTONE).win(3, 4, P.TINTED).inside(P.POLISHED_DEEP, P.SEA_LANTERN, "polished_blackstone_stairs[facing=%s]").trim(P.BLACK); st.fh = 5; st.roof = P.BLACK; st.furnished = false;
        int top = Kit.house(c, u0, v0, u1, v1, 8, 22, st, 300, S);
        c.clear(248, 9, v1, 252, 12, v1);                                              // a wide door
        // the sign of MONOLITH: a slit of light down both broad faces
        c.fill(249, 20, v0, 251, top - 6, v0, P.SEA_LANTERN); c.fill(249, 20, v1, 251, top - 6, v1, P.SEA_LANTERN); c.fill(246, 16, v0 - 1, 247, top - 2, v0 - 1, P.BLACK); c.fill(253, 16, v0 - 1, 254, top - 2, v0 - 1, P.BLACK); c.fill(246, 16, v1 + 1, 247, top - 2, v1 + 1, P.BLACK); c.fill(253, 16, v1 + 1, 254, top - 2, v1 + 1, P.BLACK);
        // the crown
        for (int[] q : new int[][]{{u0, v0}, {u1, v0}, {u0, v1}, {u1, v1}}) { c.fill(q[0], top + 1, q[1], q[0], top + 9, q[1], P.BLACK); c.set(q[0], top + 10, q[1], P.ALARM); }
        Kit.mast(c, 236, 250, top, 26); Kit.helipad(c, 258, 250, top);
        // the rooms of the command on the top floor
        int cy = 8 + 21 * 5 + 1; c.set(262, cy, 240, c.f(P.DESK, S)); c.set(264, cy, 240, c.f(P.COMPUTER, S)); c.set(266, cy, 240, c.f(P.RADIO, S)); for (int v = 244; v <= 258; v += 2) c.set(270, cy, v, c.f(P.RACK, W)); c.set(252, cy, 240, c.f(P.MAP_TABLE, S)); c.set(240, cy + 1, 263, c.f(P.TV, N));
        c.set(258, cy, 262, P.CHEST); c.mark("loot", 258, cy, 262).with("table", "command");
        for (int k : new int[]{0, 7, 14, 21}) c.mark("garrison", 250, 8 + k * 5 + 1, 250).with("size", 12).with("radius", 26).with("hostile", 1).with("army", "mono").with("kit", "black");
        if (c.ed >= 3) throne(c);
        // ---- the vault: down a long stair from the hall, behind a steel door that only the top floor opens
        int fy = -17;                                                                  // its floor
        c.fill(226, fy - 3, 226, 274, fy + 9, 266, P.BUNKER); c.fill(228, fy - 1, 228, 272, fy + 8, 259, P.OBSIDIAN);
        for (int i = 0; i <= 24; i++) { int u = 269 - i, y = 8 - i; c.fill(u, y - 1, 260, u, y, 263, P.BLACK); c.set(u, y, 261, c.f("polished_blackstone_stairs[facing=%s]", E)); c.set(u, y, 262, c.f("polished_blackstone_stairs[facing=%s]", E)); c.clear(u, y + 1, 261, u, y + 4, 262); if (i % 6 == 3) c.set(u, y + 5, 261, P.SEA_LANTERN); }
        c.clear(240, fy + 1, 261, 244, fy + 4, 262); c.fill(240, fy, 260, 246, fy, 263, P.POLISHED_DEEP); c.set(242, fy + 5, 261, P.SEA_LANTERN);     // the landing before the door
        c.clear(231, fy + 1, 231, 269, fy + 6, 256); c.fill(231, fy, 231, 269, fy, 256, P.POLISHED_DEEP);
        Mil.slideGate(c, "vault", "Хранилище", true, 241, 244, 258, 258, fy + 1, fy + 4, P.NETHERITE, "netherite_block", new int[]{262, cy + 1, v0 + 1}, false, -999);     // a cellar below the level of the sea, and dry: its door must not let water in as the sea gate does
        c.clear(241, fy + 1, 257, 244, fy + 4, 257); c.clear(241, fy + 1, 259, 244, fy + 4, 260); c.fill(240, fy + 5, 257, 245, fy + 5, 259, P.HAZARD);
        Mil.lever(c, 262, cy + 1, v0 + 1, S); c.mark("vault", 262, cy + 1, v0 + 1).with("gate", "vault");
        // what lies in it
        for (int v = 234; v <= 254; v += 10) for (int u = 236; u <= 266; u += 10) c.set(u, fy + 6, v, P.SEA_LANTERN);
        for (int k = 0; k < 4; k++) c.fill(234 + k, fy + 1, 234 + k, 246 - k, fy + 1 + k, 240 - k, P.GOLD);
        for (int k = 0; k < 3; k++) c.fill(254 + k, fy + 1, 234 + k, 264 - k, fy + 1 + k, 239 - k, P.GOLD);
        c.fill(249, fy + 1, 233, 251, fy + 1, 235, P.BLACKSTONE); c.set(250, fy + 2, 234, P.NETHERITE); c.set(248, fy + 1, 238, P.DIAMOND); c.set(252, fy + 1, 238, P.DIAMOND); c.set(250, fy + 1, 240, P.EMERALD);
        for (int i = 0; i < 6; i++) { c.set(232, fy + 1, 244 + i * 2, c.f("chest[facing=%s,type=single]", E)); c.mark("loot", 232, fy + 1, 244 + i * 2).with("table", "vault"); c.set(268, fy + 1, 244 + i * 2, c.f("chest[facing=%s,type=single]", W)); c.mark("loot", 268, fy + 1, 244 + i * 2).with("table", "vault"); }
        for (int i = 0; i < 4; i++) { c.set(252 + i * 4, fy + 1, 255, c.f(P.CRATE_WEAPON, N)); c.mark("loot", 252 + i * 4, fy + 1, 255).with("table", "weapons"); }
        c.fill(236, fy + 1, 252, 238, fy + 2, 254, P.DIAMOND); c.fill(262, fy + 1, 248, 264, fy + 1, 250, P.EMERALD); c.set(250, fy + 1, 246, P.BEACON); c.fill(249, fy, 245, 251, fy, 247, P.IRON);
    }

    /** Since the map 1.5.0 the ground floor of the tower is the hall of the Warden: whoever wants to the vault from above goes past him. Two storeys high in the middle, columns with blue fire, a red way from the door to his seat. */
    private void throne(Canvas c) {
        if (!c.near(228, 236, 272, 264)) return; int y = 9; c.clear(240, 13, 241, 262, 17, 258); c.walls(239, 14, 240, 263, 14, 259, P.IRON_BARS); c.walls(239, 13, 240, 263, 13, 259, P.BLACKSTONE);
        for (int u = 242; u <= 260; u += 6) for (int v = 243; v <= 256; v += 13) { c.fill(u, y, v, u, 17, v, P.BLACKSTONE); c.set(u, y, v - 1, P.OBSIDIAN); c.set(u, y, v + 1, P.OBSIDIAN); c.set(u - 1, y, v, P.OBSIDIAN); c.set(u + 1, y, v, P.OBSIDIAN); c.set(u - 1, y + 1, v, P.SOUL_LANTERN); c.set(u + 1, y + 1, v, P.SOUL_LANTERN); c.set(u, 17, v, P.SEA_LANTERN); }
        c.fill(249, 8, 243, 251, 8, 264, P.RED); c.fill(248, 8, 243, 248, 8, 264, P.GOLD); c.fill(252, 8, 243, 252, 8, 264, P.GOLD);
        c.fill(244, y, 238, 256, y, 241, P.POLISHED_DEEP); c.fill(246, y + 1, 238, 254, y + 1, 239, P.POLISHED_DEEP); c.fill(248, y + 2, 237, 252, 16, 237, P.OBSIDIAN); c.fill(250, y + 3, 237, 250, 15, 237, P.SEA_LANTERN); c.set(250, y + 2, 239, c.f("polished_blackstone_stairs[facing=%s]", N)); c.fill(249, y + 2, 239, 249, y + 3, 239, P.NETHERITE); c.fill(251, y + 2, 239, 251, y + 3, 239, P.NETHERITE);
        for (int s = -1; s <= 1; s += 2) { c.set(250 + s * 5, y + 1, 240, P.SOUL_LANTERN); c.set(250 + s * 8, y, 239, c.f("chest[facing=%s,type=single]", S)); c.mark("loot", 250 + s * 8, y, 239).with("table", s < 0 ? "command" : "weapons"); c.set(250 + s * 10, y, 239, c.f(P.CRATE_AMMO, S)); c.mark("loot", 250 + s * 10, y, 239).with("table", "rounds_mono"); }
        c.mark("text", 250, 17, 241).with("id", "warden").with("yaw", c.yaw(S)).with("scale", 1).with("text", "ЗАЛ ХРАНИТЕЛЯ"); c.mark("garrison", 250, y, 246).with("size", 6).with("radius", 22).with("hostile", 1).with("army", "mono").with("kit", "black").with("crew", 0).with("warden", 1);
    }

    // ------------------------------------------------------------------ outside the walls
    private void outside(Canvas c) {
        // lights on the heads of the moles
        for (int v : new int[]{SG0 - 8, SG1 + 8}) if (c.near(700, v - 8, 810, v + 8)) { c.disc(794, v, 0, 9, 2.6, v < -260 ? P.RED : P.GREEN); c.disc(794, v, 10, 11, 1.6, P.SEA_LANTERN); c.disc(794, v, 12, 12, 2.6, P.BLACK); for (int u = 520; u <= 780; u += 26) Kit.lamp(c, u, v, -1, 5); }
        // guns that look out to sea
        int[][] pits = {{-560, -300}, {-560, 300}, {560, 200}, {560, 420}, {-300, 560}, {300, 560}, {560, -420}, {-560, 0}};
        for (int[] q : pits) if (c.near(q[0] - 12, q[1] - 12, q[0] + 12, q[1] + 12)) { int g = Mil.groundAbove(c, q[0], q[1]) - 1; if (g < -3) continue; c.disc(q[0], q[1], g - 2, g, 8.5, P.BUNKER); c.ring(q[0], q[1], g + 1, g + 2, 8.5, 7, P.BUNKER); c.ring(q[0], q[1], g + 3, g + 3, 8.5, 7, P.SANDBAG); c.disc(q[0], q[1], g + 1, g + 1, 2.5, P.STEEL); }
        // teeth on the beaches of the west and the south
        Mil.teeth(c, -548, -470, -548, -40, 1); Mil.teeth(c, -548, 40, -548, 470, 2); Mil.teeth(c, -470, 548, -40, 548, 3); Mil.teeth(c, 40, 548, 470, 548, 4);
        // the western landing: a jetty for boats
        if (c.near(-760, -14, -700, 14)) { c.fill(-756, -1, -6, -712, 0, 6, P.SPRUCE); for (int u = -752; u <= -716; u += 9) { c.fill(u, -12, -6, u, 1, -6, P.SPRUCE_LOG); c.fill(u, -12, 6, u, 1, 6, P.SPRUCE_LOG); } Kit.lamp(c, -714, 8, 0, 5); }
    }
}
