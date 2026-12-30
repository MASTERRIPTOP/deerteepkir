package com.monolith.world.core.sites;

import com.monolith.world.core.*;
import static com.monolith.world.core.Canvas.*;

/** An airfield held by raiders: a runway, shelters with aircraft in them, a tower, barracks, guns round it. Take it and the machines are yours. */
public class AirBase extends Site {
    final int seed;
    public AirBase(String id, String name, int x, int z, int rot, int land, int y) {
        this.id = id; this.name = name; this.x = x; this.z = z; this.rot = rot; this.land = land; this.y = y; type = "airbase"; war = PLANT; rank = 1; hostile = true; hu = 300; hv = 116; seed = id.hashCode();
        boolean sand = land == Geo.WASTE || land == Geo.IL; pad(-292, -108, 292, 108, 0, 34, sand ? B.SAND : P.GRASS, sand ? B.STONE : P.DIRT); doors = new int[][]{{0, 112}};
    }
    @Override protected void build(Canvas c) {
        Kit.runway(c, -280, 280, -96, -66, 0);
        c.fill(-280, 0, -58, 280, 0, -50, P.ASPHALT); for (int u = -280; u <= 280; u++) if (Math.floorMod(u, 6) < 3) c.set(u, 0, -54, P.YELLOW_LINE); for (int u : new int[]{-270, 0, 270}) c.fill(u - 5, 0, -65, u + 5, 0, -59, P.ASPHALT);
        c.fill(-160, 0, -49, 160, 0, -12, P.PLATE);
        String[] jets = {"su25", "mig29", "", "su25"};
        for (int i = 0; i < 4; i++) { int u = -130 + i * 50; Mil.shelter(c, u - 14, -8, u + 14, 26, 11, N); if (!jets[i].isEmpty()) c.mark("vehicle", u, 1, 10).with("id", jets[i]).with("yaw", c.yaw(N)).with("group", "air"); }
        Kit.helipad(c, 110, -30, 0); c.mark("vehicle", 110, 2, -30).with("id", "mi24").with("yaw", c.yaw(N)).with("group", "air"); Kit.helipad(c, 140, -30, 0);
        Kit.house(c, 84, -4, 124, 14, 0, 2, Mil.office(), seed, N); Kit.control(c, 140, 6, 0, 24, P.CONC, P.GLASS_CYAN); c.mark("garrison", 104, 1, 5).with("size", 8).with("radius", 40).with("hostile", 1).with("army", "").with("kit", "black");
        Kit.house(c, -150, 46, -100, 62, 0, 2, Mil.barrack(), seed + 1, N); Kit.house(c, -84, 46, -34, 62, 0, 2, Mil.barrack(), seed + 2, N);
        c.mark("garrison", -125, 1, 54).with("size", 10).with("radius", 44).with("hostile", 1).with("army", "").with("kit", "black"); c.mark("garrison", -59, 1, 54).with("size", 10).with("radius", 44).with("hostile", 1).with("army", "").with("kit", "black");
        for (int i = 0; i < 3; i++) Kit.tank(c, 180 + i * 22, 20, 0, 8, 9, P.WHITE, P.YELLOW_C); Kit.fenceBox(c, 168, 8, 238, 32, 0, 2, P.CHAIN_FENCE, P.CONC_WALL);
        Kit.shed(c, 10, 40, 70, 70, 0, 9, P.OLIVE, P.STEEL_FLOOR, P.PLATE, 1, 11, 7); for (int i = 0; i < 4; i++) { c.set(14 + i * 4, 1, 66, c.f(i % 2 == 0 ? P.CRATE_WEAPON : P.CRATE_AMMO, N)); c.mark("loot", 14 + i * 4, 1, 66).with("table", i % 2 == 0 ? "weapons" : "ammo"); } c.set(60, 1, 66, P.CHEST); c.mark("loot", 60, 1, 66).with("table", "parts");
        Kit.radome(c, 250, 60, 0, 7, 6); Kit.mast(c, 270, 80, 0, 30);
        String[] aa = {"shilka", "tunguska", "strela10", "shilka"}; int k = 0;
        for (int[] q : new int[][]{{-270, 90}, {270, -30}, {-270, -30}, {200, 90}}) { Mil.gunpit(c, q[0], q[1], 5, q[1] > 0 ? N : S); c.mark("vehicle", q[0], 1, q[1]).with("id", aa[k++]).with("yaw", 0).with("group", "aa"); }
        c.mark("vehicle", -10, 1, 54).with("id", "t72b3").with("yaw", c.yaw(N)).with("group", "armor"); c.mark("vehicle", -200, 1, 54).with("id", "bmp2").with("yaw", c.yaw(N)).with("group", "armor");
        Kit.fenceBox(c, -290, -106, 290, 106, 0, 3, P.CHAIN_FENCE, P.CONC_WALL); c.clear(-4, 1, 106, 4, 4, 106); c.fill(-4, 0, 70, 4, 0, 110, P.ASPHALT);
        for (int[] q : new int[][]{{-284, -100}, {284, -100}, {-284, 100}, {284, 100}, {-12, 100}, {12, 100}}) Kit.watchtower(c, q[0], q[1], 0, 9, P.IRON, P.STEEL_FLOOR, P.OLIVE);
        for (int i = 0; i < 7; i++) c.set(-3 + i, 1, 96 - (i % 2) * 6, c.f(P.JERSEY, E));
        if (c.ed >= 3) more(c);
    }
    /** Since the map 1.5.0 an airfield is a town of its own: stores of bombs, a staff, a mess, a hospital, garages, launchers in their banks. */
    private void more(Canvas c) {
        short[] f = land >= Geo.RU && land <= Geo.IL ? Civ.flag(land) : new short[]{P.BLACK, P.RED, P.BLACK}; boolean west = land == Geo.US || land == Geo.DE || land == Geo.IL || land == Geo.GB || land == Geo.FR;
        for (int i = 0; i < 3; i++) { int v = -46 + i * 19; Mil.igloo(c, -254, v, -234, v + 11, E, seed + 20 + i); for (int k = 0; k < 2; k++) { c.set(-251 + k * 4, 1, v + 2, c.f(P.CRATE_AMMO, S)); c.mark("loot", -251 + k * 4, 1, v + 2).with("table", Base.rounds(land)); } c.fill(-233, 0, v + 4, -222, 0, v + 7, P.ASPHALT); } c.fill(-226, 0, -49, -221, 0, 20, P.ASPHALT); Kit.fenceBox(c, -259, -49, -228, 6, 0, 3, P.WIRE_FENCE, P.CONC_WALL); for (int i = 0; i < 3; i++) c.clear(-228, 1, -43 + i * 19, -228, 3, -38 + i * 19);
        Base.barracks(c, -254, 26, -206, 42, 2, Base.home(land), seed + 23, S); Base.mess(c, -196, 28, -168, 44, Base.home(land), seed + 24, S); Base.men(c, -230, 1, 34, 12, 44); Base.parade(c, -214, 64, -176, 92, f); Base.range(c, -254, 98, 4, 32); Kit.lamp(c, -200, 50, 0, 6); Kit.lamp(c, -164, 50, 0, 6);
        Base.staff(c, 84, 42, 112, 60, 3, Mil.office(), seed + 25, S, f); Base.men(c, 98, 1, 51, 12, 44); Base.hospital(c, 122, 42, 150, 60, 2, seed + 26, S); Base.garages(c, 96, 84, N, west ? "stryker" : "btr82", "", "-", "tigr", "-"); Base.waterTower(c, 162, 64, 16); Base.fuel(c, 188, 54); c.fill(82, 0, 66, 176, 0, 70, P.ASPHALT);
        c.fill(254, 0, -2, 270, 0, 22, P.PLATE); Base.berm(c, 253, -4, 271, 24, 3, S); Base.machine(c, 262, 1, 10, west ? "patriot" : "buk", N, "aa"); Base.berm(c, 222, -46, 240, -24, 3, E); c.fill(223, 0, -45, 239, 0, -25, P.PLATE); Base.machine(c, 231, 1, -35, west ? "patriot" : "s400", W, "aa");
        Base.dugIn(c, -36, 88, S, west ? "m1a2" : "t72b3"); Base.dugIn(c, 36, 88, S, west ? "m2a3" : "bmp3"); c.mark("vehicle", 140, 2, -30).with("id", west ? "uh60" : "mi8").with("yaw", c.yaw(N)).with("group", "air"); Base.trench(c, -60, 100, -24, 100, S); Base.trench(c, 24, 100, 60, 100, S); Base.steps(c, -42, 99, N); Base.steps(c, 42, 99, N);
    }
}
