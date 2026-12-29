package com.monolith.f35b.trailer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The sets of the trailer, block by block: the wall with its gate, the road past it, the pass, the wood with its clearing and the base of the others.
 * All of it is worked out anew from the same numbers every time, so the same call builds it, mends what a salvo has left of it and takes it away again:
 * every place in the lot is compared with what should stand there and put right where it differs. That takes a few seconds and is spread over them.
 */
public final class Studio {
    private static final int W = 2 * Lot.HALF + 1, H = Lot.HIGH - Lot.LOW + 1;
    /** Two lots, each with the blocks it is made of: the first film's and the field of the second, which stands {@link Pitch#OX} blocks east of it. */
    @SuppressWarnings("unchecked") private static final List<BlockState>[] PALS = new List[]{new ArrayList<BlockState>(), new ArrayList<BlockState>()};
    private static List<BlockState> PAL = PALS[0];
    static int p(BlockState s) { int i = PAL.indexOf(s); if (i < 0) { PAL.add(s); i = PAL.size() - 1; } return i + 1; }
    /** What the world is made of where nothing was built: as the description of the dimension lays it. */
    private static BlockState natural(int y) { return y >= 0 ? Blocks.AIR.defaultBlockState() : y == -1 ? Blocks.GRASS_BLOCK.defaultBlockState() : y >= -4 ? Blocks.DIRT.defaultBlockState() : Blocks.STONE.defaultBlockState(); }

    // ------------------------------------------------------------------ the drawing board
    static final class Board {
        final byte[] c = new byte[W * W * H];
        void set(int x, int y, int z, int what) { if (x < -Lot.HALF || x > Lot.HALF || z < -Lot.HALF || z > Lot.HALF || y < Lot.LOW || y > Lot.HIGH) return; c[x + Lot.HALF + W * (z + Lot.HALF + W * (y - Lot.LOW))] = (byte) what; }
        int get(int x, int y, int z) { if (x < -Lot.HALF || x > Lot.HALF || z < -Lot.HALF || z > Lot.HALF || y < Lot.LOW || y > Lot.HIGH) return 0; return c[x + Lot.HALF + W * (z + Lot.HALF + W * (y - Lot.LOW))] & 255; }
        void box(int x0, int y0, int z0, int x1, int y1, int z1, int what) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, what); }
        /** A picture of rows of letters, the first row on top; X is paint. On a wall that looks south: x to the right when seen from the south. */
        void stencil(int x0, int yTop, int z, String[] rows, int paint) { for (int r = 0; r < rows.length; r++) for (int i = 0; i < rows[r].length(); i++) if (rows[r].charAt(i) == 'X') set(x0 + i, yTop - r, z, paint); }
    }
    private static final String[] M5 = {"X...X", "XX.XX", "X.X.X", "X...X", "X...X"};
    private static final String[] M13 = {"XXX.......XXX", "XXXX.....XXXX", "XXXXX...XXXXX", "XXX.XX.XX.XXX", "XXX..XXX..XXX", "XXX...X...XXX", "XXX.......XXX"};

    private static final byte[][] cells = new byte[2][];
    /** A whole lot as it should stand. Worked out once and kept: a few megabytes. */
    private static synchronized byte[] cells(int lot) {
        if (cells[lot] != null) return cells[lot];
        PAL = PALS[lot]; PAL.clear(); Board b = new Board();
        if (lot == 0) { wall(b); wood(b); pass(b); base(b); } else Pitch.draw(b);
        b.set(0, Lot.LOW, 0, p(Blocks.GOLD_BLOCK.defaultBlockState()));                           // the sign that it stands
        return cells[lot] = b.c;
    }

    // ------------------------------------------------------------------ the wall, the gate, the road
    private static void wall(Board b) {
        int grey = p(Blocks.GRAY_CONCRETE.defaultBlockState()), light = p(Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()), red = p(Blocks.RED_CONCRETE.defaultBlockState()), cope = p(Blocks.POLISHED_ANDESITE.defaultBlockState()),
                wire = p(Blocks.IRON_BARS.defaultBlockState()), snow = p(Blocks.SNOW.defaultBlockState()), white = p(Blocks.WHITE_CONCRETE.defaultBlockState()), pave = p(Blocks.SMOOTH_STONE.defaultBlockState()),
                gravel = p(Blocks.GRAVEL.defaultBlockState()), drift = p(Blocks.SNOW_BLOCK.defaultBlockState()), dark = p(Blocks.POLISHED_BLACKSTONE.defaultBlockState()), iron = p(Blocks.IRON_BLOCK.defaultBlockState()),
                beacon = p(Blocks.BEACON.defaultBlockState()), cloth = p(Blocks.BLACK_WOOL.defaultBlockState()), redCloth = p(Blocks.RED_WOOL.defaultBlockState()),
                arm = p(Blocks.SMOOTH_STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP)), lamp = p(Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)),
                glow = p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15)), alarm = p(Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true)), air = p(Blocks.AIR.defaultBlockState());
        int z0 = Lot.WALL_Z0, z1 = Lot.WALL_Z1, top = Lot.WALL_TOP; Random r = new Random(71);
        for (int x = -Lot.HALF; x <= Lot.HALF; x++) {
            boolean gate = Math.abs(x) <= Lot.GATE + 1;
            for (int z = z0; z <= z1; z++) { for (int y = gate ? top : 0; y <= top; y++) b.set(x, y, z, y < 2 ? grey : light); b.set(x, top + 1, z, cope); b.set(x, top + 2, z, z == z0 + 1 ? wire : snow); }
            // what lies before it: the pavement, the road with its broken line, the verge under snow
            for (int z = Lot.WALK_Z0; z <= Lot.WALK_Z1; z++) { b.set(x, -1, z, pave); if (z == Lot.WALK_Z0 && r.nextInt(100) < 45 && !gate) b.set(x, 0, z, snow); }
            for (int z = Lot.ROAD_Z0; z <= Lot.ROAD_Z1; z++) b.set(x, -1, z, grey);
            if (Math.floorMod(x, 8) < 3) b.set(x, -1, Lot.ROAD_Z0 + 4, white);
            b.set(x, -1, Lot.ROAD_Z1 + 1, gravel); b.set(x, -1, Lot.ROAD_Z1 + 2, gravel);
            for (int z = Lot.ROAD_Z1 + 3; z <= Lot.ROAD_Z1 + 8; z++) { b.set(x, -1, z, drift); if (r.nextInt(100) < 70) b.set(x, 0, z, snow); }
            if (Math.floorMod(x, 5) == 2) { b.set(x, 4, Lot.ROAD_Z0 + 2, glow); b.set(x, 4, Lot.ROAD_Z1 - 2, glow); b.set(x, 4, Lot.WALK_Z0 + 2, glow); }   // the night is lit where the column goes, from nowhere one could point at
        }
        // pillars with a lamp on an arm, and between every two of them the letter in red
        for (int x = -102; x <= 102; x += 12) {
            if (Math.abs(x) < 20) continue;
            for (int y = 0; y <= top; y++) b.set(x, y, z1 + 1, grey); b.set(x, top - 2, z1 + 2, arm); b.set(x, top - 3, z1 + 2, lamp);
        }
        for (int x = -96; x <= 96; x += 12) if (Math.abs(x) >= 24) b.stencil(x - 2, 6, z1, M5, red);
        // two towers, the leaves of the gate between them with the letter over their whole height, a lamp that winks over it
        for (int s = -1; s <= 1; s += 2) {
            int a = Lot.TOWER_IN * s, o = Lot.TOWER_OUT * s, mid = (a + o) / 2;
            b.box(a, 0, z0 - 2, o, Lot.TOWER_TOP, z1 + 2, grey); b.box(a, Lot.TOWER_TOP + 1, z0 - 2, o, Lot.TOWER_TOP + 1, z1 + 2, cope); b.box(a + s, Lot.TOWER_TOP + 1, z0 - 1, o - s, Lot.TOWER_TOP + 1, z1 + 1, air);
            b.box(mid - 1, Lot.TOWER_TOP, z0, mid + 1, Lot.TOWER_TOP, z1, iron); b.set(mid, Lot.TOWER_TOP + 1, z0 + 1, beacon);               // a beam straight up out of each
            b.box(mid - 2, 3, z1 + 2, mid + 2, 11, z1 + 2, cloth); b.stencil(mid - 2, 10, z1 + 2, M5, redCloth);
        }
        b.box(-Lot.GATE - 1, 0, z0 + 1, Lot.GATE + 1, top - 1, z0 + 1, dark); b.stencil(-6, 7, z0 + 1, M13, red);
        for (int x = -1; x <= 1; x++) { b.set(x, top + 2, z0 + 1, alarm); b.set(x, top + 2, z0 + 2, air); }          // three red lamps over the gate, see wink
        // the two ends: a wall across with a mouth the column comes out of and goes into
        for (int s = -1; s <= 1; s += 2) for (int x = 109; x <= 111; x++) for (int z = z1 + 1; z <= Lot.ROAD_Z1 + 6; z++) for (int y = 0; y <= top; y++) b.set(x * s, y, z, z >= Lot.ROAD_Z0 && z <= Lot.ROAD_Z1 && y <= 6 ? air : y < 2 ? grey : light);
    }
    /** The lamps over the gate: the outer two take turns, the middle one burns. The only blocks of the lot that change while a film runs. */
    static void wink(ServerLevel l, boolean on) {
        for (int x = -1; x <= 1; x += 2) l.setBlock(new BlockPos(x, Lot.WALL_TOP + 2, Lot.WALL_Z0 + 1), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, on == x < 0), 18);
    }

    /** The searchlights of the gate towers: a lid over the lamp puts its beam out, and with the lid off it burns again. From the pass, the clearing and the base they would be two lines across a sky that nobody there is lighting. */
    static void beams(ServerLevel l, boolean on) {
        for (int s = -1; s <= 1; s += 2) {
            BlockPos at = new BlockPos((Lot.TOWER_IN * s + Lot.TOWER_OUT * s) / 2, Lot.TOWER_TOP + 2, Lot.WALL_Z0 + 1);
            if (l.getBlockState(at).isAir() != on) l.setBlock(at, on ? Blocks.AIR.defaultBlockState() : Blocks.BLACK_CONCRETE.defaultBlockState(), 18);
        }
    }

    // ------------------------------------------------------------------ the wood and the clearing
    private static void wood(Board b) {
        int log = p(Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)), leaf = p(Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)),
                podzol = p(Blocks.PODZOL.defaultBlockState()), coarse = p(Blocks.COARSE_DIRT.defaultBlockState()), gravel = p(Blocks.GRAVEL.defaultBlockState()),
                glow = p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 13)), post = p(Blocks.IRON_BARS.defaultBlockState()), lamp = p(Blocks.SEA_LANTERN.defaultBlockState());
        Random r = new Random(1941);
        for (int x = -111; x <= -17; x++) for (int z = -67; z <= 49; z++) {
            boolean in = Lot.glade(x + .5, z + .5), track = Math.abs(x + .5 - Lot.GLADE_X) < 3.6 && z < Lot.GLADE_Z - Lot.GLADE_RZ + 6 && z > Lot.ROAD_Z1 + 2;
            if (track) b.set(x, -1, z, r.nextInt(3) == 0 ? gravel : coarse);
            else if (in) { if (r.nextInt(100) < 14) b.set(x, -1, z, coarse); }
            else if (Lot.wood(x + .5, z + .5)) { int k = r.nextInt(100); if (k < 55) b.set(x, -1, z, podzol); else if (k < 70) b.set(x, -1, z, coarse); }
        }
        for (int z = (int) Lot.ROAD_Z1 + 9; z <= -67; z++) for (int x = (int) Lot.GLADE_X - 3; x <= (int) Lot.GLADE_X + 3; x++) b.set(x, -1, z, r.nextInt(3) == 0 ? gravel : coarse);   // the track from the road
        for (int gx = -110; gx <= -19; gx += 4) for (int gz = -66; gz <= 46; gz += 4) {
            int x = gx + r.nextInt(3), z = gz + r.nextInt(3), h = 7 + r.nextInt(8); boolean skip = r.nextInt(100) < 20;
            if (skip || !Lot.wood(x + .5, z + .5)) continue;
            for (int y = 0; y < h; y++) b.set(x, y, z, log);
            for (int y = 2; y <= h + 1; y++) {                                                     // a spruce: rings that grow downwards, every second one drawn in
                double rad = Math.min(3.2, (h + 1.5 - y) * 0.42) - (y % 2 == 0 ? 0 : 0.8); int n = (int) Math.ceil(rad);
                for (int dx = -n; dx <= n; dx++) for (int dz = -n; dz <= n; dz++) if ((dx != 0 || dz != 0 || y >= h) && dx * dx + dz * dz <= rad * rad + 0.3 && b.get(x + dx, y, z + dz) == 0) b.set(x + dx, y, z + dz, leaf);
            }
        }
        for (double[] q : Lot.RAMPS) { com.monolith.f35b.physics.V3 at = Lot.stand(q[0] + 1, q[1], 0); for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) b.set((int) Math.floor(at.x) + dx, -1, (int) Math.floor(at.z) + dz, gravel); }
        for (int x = (int) (Lot.GLADE_X - Lot.GLADE_RX); x <= Lot.GLADE_X + Lot.GLADE_RX; x += 7) for (int z = (int) (Lot.GLADE_Z - Lot.GLADE_RZ); z <= Lot.GLADE_Z + Lot.GLADE_RZ; z += 7) if (Lot.glade(x, z)) b.set(x, 9, z, glow);
        for (double[] q : new double[][]{{30, 8}, {-2, -33}, {-33, 0}, {-16, 31}}) { com.monolith.f35b.physics.V3 at = Lot.stand(q[0], q[1], 0); int x = (int) Math.floor(at.x), z = (int) Math.floor(at.z); for (int y = 0; y < 5; y++) b.set(x, y, z, post); b.set(x, 5, z, lamp); }
    }

    // ------------------------------------------------------------------ the pass
    private static void pass(Board b) {
        int stone = p(Blocks.STONE.defaultBlockState()), dirt = p(Blocks.DIRT.defaultBlockState()), grass = p(Blocks.GRASS_BLOCK.defaultBlockState()), rock = p(Blocks.ANDESITE.defaultBlockState()),
                road = p(Blocks.SMOOTH_STONE.defaultBlockState()), half = p(Blocks.SMOOTH_STONE_SLAB.defaultBlockState()), cobble = p(Blocks.COBBLESTONE.defaultBlockState()), kerb = p(Blocks.STONE_BRICK_WALL.defaultBlockState()),
                log = p(Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y)), leaf = p(Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true)),
                glow = p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 9));
        Random r = new Random(1812);
        for (int x = Lot.PASS_X0; x <= Lot.PASS_X1; x++) for (int z = Lot.PASS_Z0; z <= Lot.PASS_Z1; z++) {
            double h = Lot.hill(x + .5, z + .5); double[] n = Lot.nearPass(x + .5, z + .5); boolean way = n[0] <= Lot.ROAD_HALF;
            if (h < 0.26 && !way) continue;
            int full = (int) Math.floor(h + 0.25); boolean slab = h - full >= 0.25 && way;        // a road in half steps, so that a wheel is never far from it
            if (!way) full = (int) Math.round(h);
            double steep = Math.abs(Lot.hill(x + 1.5, z + .5) - Lot.hill(x - .5, z + .5)) + Math.abs(Lot.hill(x + .5, z + 1.5) - Lot.hill(x + .5, z - .5));
            for (int y = 0; y < full; y++) b.set(x, y, z, y < full - 3 ? stone : y < full - 1 ? (way ? stone : dirt) : way ? road : steep > 2.3 ? (r.nextInt(3) == 0 ? cobble : rock) : n[0] < Lot.ROAD_HALF + 1.6 ? cobble : grass);
            if (full == 0 && way) b.set(x, -1, z, road);
            if (slab) b.set(x, full, z, half);
            if (way && n[0] > Lot.ROAD_HALF - 1.1 && (int) n[2] % 3 == 0 && Lot.slope(x + .5, z + .5) < n[1] - 0.8 && !slab) b.set(x, full, z, kerb);   // stones along the edge that looks down
            if (way && Math.floorMod(x + z * 3, 11) == 0 && b.get(x, full + 5, z) == 0) b.set(x, full + 5, z, glow);
        }
        for (int gx = Lot.PASS_X0 + 2; gx <= Lot.PASS_X1 - 3; gx += 5) for (int gz = Lot.PASS_Z0 + 2; gz <= Lot.PASS_Z1 - 3; gz += 5) {
            int x = gx + r.nextInt(4), z = gz + r.nextInt(4); double[] n = Lot.nearPass(x + .5, z + .5); double hh = Lot.hill(x + .5, z + .5);
            if (n[0] < Lot.ROAD_HALF + 7 || hh < 0.6 || r.nextInt(100) < 68) continue;                 // a few on the banks: the road is what is to be seen
            int y0 = (int) Math.round(hh), h = 6 + r.nextInt(6);
            for (int y = 0; y < h; y++) b.set(x, y0 + y, z, log);
            for (int y = 2; y <= h + 1; y++) { double rad = Math.min(2.6, (h + 1.5 - y) * 0.42) - (y % 2 == 0 ? 0 : 0.7); int m = (int) Math.ceil(rad); for (int dx = -m; dx <= m; dx++) for (int dz = -m; dz <= m; dz++) if ((dx != 0 || dz != 0 || y >= h) && dx * dx + dz * dz <= rad * rad + 0.3 && b.get(x + dx, y0 + y, z + dz) == 0) b.set(x + dx, y0 + y, z + dz, leaf); }
        }
    }

    // ------------------------------------------------------------------ the base of the others
    /** Where its things stand, for whoever aims at them: hangars, the tower, the radar, three tanks of fuel. */
    public static final int[][] HANGARS = {{40, 42}, {60, 42}, {80, 42}};
    public static final int[] TOWER = {102, 66}, RADAR = {44, 100};
    public static final int[][] TANKS = {{62, 102}, {74, 102}, {86, 102}};
    private static void base(Board b) {
        int apron = p(Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState()), yellow = p(Blocks.YELLOW_CONCRETE.defaultBlockState()), bars = p(Blocks.IRON_BARS.defaultBlockState()), grey = p(Blocks.GRAY_CONCRETE.defaultBlockState()),
                white = p(Blocks.WHITE_CONCRETE.defaultBlockState()), red = p(Blocks.RED_CONCRETE.defaultBlockState()), glass = p(Blocks.GLASS.defaultBlockState()), lamp = p(Blocks.SEA_LANTERN.defaultBlockState()),
                iron = p(Blocks.IRON_BLOCK.defaultBlockState()), brick = p(Blocks.STONE_BRICKS.defaultBlockState()), warm = p(Blocks.OCHRE_FROGLIGHT.defaultBlockState()), glow = p(Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 12)),
                alarm = p(Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
        int[] paint = {p(Blocks.BLUE_CONCRETE.defaultBlockState()), p(Blocks.GREEN_CONCRETE.defaultBlockState()), p(Blocks.ORANGE_CONCRETE.defaultBlockState()), red};
        int x0 = Lot.BASE_X0, x1 = Lot.BASE_X1, z0 = Lot.BASE_Z0, z1 = Lot.BASE_Z1; Random r = new Random(404);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
            b.set(x, -1, z, !edge && (Math.floorMod(x - x0, 19) == 0 || Math.floorMod(z - z0, 24) == 0) ? yellow : apron);
            if (edge && !(z == z0 && Math.abs(x - 72) <= 4)) { b.box(x, 0, z, x, 2, z, bars); if ((x + z) % 6 == 0) b.box(x, 0, z, x, 3, z, grey); }
            if (!edge && Math.floorMod(x - x0, 10) == 5 && Math.floorMod(z - z0, 10) == 5 && b.get(x, 7, z) == 0) b.set(x, 7, z, glow);
        }
        // three hangars with round roofs, open to the south
        for (int[] q : HANGARS) for (int u = 0; u < 16; u++) {
            int top = (int) Math.round(3 + 6.2 * Math.sqrt(Math.max(0, 1 - Math.pow((u - 7.5) / 8.2, 2))));
            int next = u == 15 ? 0 : (int) Math.round(3 + 6.2 * Math.sqrt(Math.max(0, 1 - Math.pow((u + 1 - 7.5) / 8.2, 2)))), prev = u == 0 ? 0 : (int) Math.round(3 + 6.2 * Math.sqrt(Math.max(0, 1 - Math.pow((u - 1 - 7.5) / 8.2, 2))));
            int low = Math.min(top, Math.min(next, prev) + 1);
            for (int z = q[1]; z <= q[1] + 20; z++) { for (int y = u == 0 || u == 15 ? 0 : low; y <= top; y++) b.set(q[0] + u, y, z, z % 5 == 0 ? white : apron); if (z == q[1]) for (int y = 0; y < top; y++) b.set(q[0] + u, y, z, grey); }
            if (u == 7) for (int z = q[1] + 3; z <= q[1] + 18; z += 5) b.set(q[0] + u, top - 1, z, lamp);
        }
        // the tower: a shaft, a room of glass on top, a mast with a red light
        b.box(TOWER[0] - 2, 0, TOWER[1] - 2, TOWER[0] + 2, 13, TOWER[1] + 2, grey); b.box(TOWER[0] - 3, 14, TOWER[1] - 3, TOWER[0] + 3, 14, TOWER[1] + 3, apron); b.box(TOWER[0] - 3, 15, TOWER[1] - 3, TOWER[0] + 3, 17, TOWER[1] + 3, glass);
        b.box(TOWER[0] - 2, 15, TOWER[1] - 2, TOWER[0] + 2, 17, TOWER[1] + 2, p(Blocks.AIR.defaultBlockState())); b.set(TOWER[0], 15, TOWER[1], warm); b.box(TOWER[0] - 3, 18, TOWER[1] - 3, TOWER[0] + 3, 18, TOWER[1] + 3, grey);
        b.box(TOWER[0], 19, TOWER[1], TOWER[0], 23, TOWER[1], bars); b.set(TOWER[0], 24, TOWER[1], alarm);
        // the radar: a mast and a dish that looks north-west, where the clearing lies
        b.box(RADAR[0], 0, RADAR[1], RADAR[0], 8, RADAR[1], iron);
        for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) if (dy * dy + dz * dz <= 10) b.set(RADAR[0] - 1 - (dy * dy + dz * dz <= 3 ? 0 : 1), 12 + dy, RADAR[1] + dz, dy * dy + dz * dz <= 10 && dy * dy + dz * dz > 6 ? bars : white);
        b.box(RADAR[0], 9, RADAR[1], RADAR[0], 12, RADAR[1], iron);
        // fuel: three white drums with a red hoop
        for (int[] q : TANKS) { for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) { int d = dx * dx + dz * dz; if (d <= 17) { for (int y = 0; y <= 6; y++) b.set(q[0] + dx, y, q[1] + dz, y == 4 ? red : white); if (d <= 10) b.set(q[0] + dx, 7, q[1] + dz, white); } } }
        // two long huts with lit windows, and boxes on the apron
        for (int k = 0; k < 2; k++) { int bz = 70 + k * 12; b.box(40, 0, bz, 58, 3, bz + 7, brick); b.box(41, 0, bz + 1, 57, 3, bz + 6, p(Blocks.AIR.defaultBlockState())); b.box(40, 4, bz, 58, 4, bz + 7, grey); for (int x = 43; x <= 55; x += 4) { b.set(x, 2, bz + 7, glass); b.set(x, 2, bz, glass); b.set(x, 1, bz + 4, warm); } }
        for (int i = 0; i < 8; i++) { int cx = 62 + r.nextInt(16), cz = 86 + r.nextInt(8), c = paint[r.nextInt(paint.length)]; boolean turn = r.nextBoolean(); b.box(cx, 0, cz, cx + (turn ? 2 : 5), 2, cz + (turn ? 5 : 2), c); }
        // four masts with floodlights in the corners
        for (int sx = 0; sx < 2; sx++) for (int sz = 0; sz < 2; sz++) { int x = sx == 0 ? x0 + 3 : x1 - 3, z = sz == 0 ? z0 + 3 : z1 - 3; b.box(x, 0, z, x, 11, z, bars); b.box(x - 1, 12, z, x + 1, 12, z, lamp); }
    }

    // ------------------------------------------------------------------ putting it there
    /** The work that is still to be done on the lot: a place in the list of all places, and what is wanted there. */
    static final class Job {
        final ServerLevel level; final boolean build; final int lot, ox, x0, z0, x1, z1; int at; int changed; final java.util.function.IntConsumer done;
        Job(ServerLevel l, int lot, boolean build, int[] box, java.util.function.IntConsumer done) { level = l; this.lot = lot; ox = lot == 0 ? 0 : Pitch.OX; this.build = build; this.done = done; x0 = box == null ? -Lot.HALF : box[0]; z0 = box == null ? -Lot.HALF : box[1]; x1 = box == null ? Lot.HALF : box[2]; z1 = box == null ? Lot.HALF : box[3]; }
        int all() { return (x1 - x0 + 1) * (z1 - z0 + 1) * H; }
        float part() { return at / (float) all(); }
    }
    static Job job;
    /** The part of the lot that the film itself breaks: the base and what lies around it. Put right before every showing. */
    static final int[] BROKEN = {Lot.BASE_X0 - 22, Lot.BASE_Z0 - 22, Lot.HALF, Lot.HALF};
    /** @param box x and z of two corners, null for the whole lot  @param done is told how many blocks had to be changed */
    static void begin(ServerLevel l, boolean build, int[] box, java.util.function.IntConsumer done) { begin(l, 0, build, box, done); }
    /** @param lot 0: the lot of the first film, 1: the field of the second; a box is given in the lot's own measure */
    static void begin(ServerLevel l, int lot, boolean build, int[] box, java.util.function.IntConsumer done) { job = new Job(l, lot, build, box, done); }
    /** So many places a tick are looked at, so many are changed at most: the server stays awake over it. */
    static void work() {
        Job j = job; if (j == null) return;
        byte[] c = j.build ? cells(j.lot) : null; List<BlockState> pal = PALS[j.lot]; int looked = 0, set = 0, all = j.all(), wide = j.x1 - j.x0 + 1, deep = j.z1 - j.z0 + 1; BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        while (j.at < all && looked < 260_000 && set < 7000) {
            int i = j.at++, x = i % wide + j.x0, z = i / wide % deep + j.z0, y = i / (wide * deep) + Lot.LOW; looked++;
            int cell = c == null ? 0 : c[x + Lot.HALF + W * (z + Lot.HALF + W * (y - Lot.LOW))] & 255;
            BlockState want = cell == 0 ? natural(y) : pal.get(cell - 1);
            m.set(x + j.ox, y, z); BlockState is = j.level.getBlockState(m);
            if (is != want) { j.level.setBlock(m, want, 18); set++; j.changed++; }
        }
        if (j.at >= all) { job = null; if (j.done != null) j.done.accept(j.changed); }
    }
    /** Nothing is being shown and nothing built: the drawing of the lot need not be kept. */
    static synchronized void forget() { if (job == null) cells[0] = cells[1] = null; }
    /** Whether the lot stands in this world. */
    static boolean stands(ServerLevel l) { return stands(l, 0); }
    static boolean stands(ServerLevel l, int lot) { return l.getBlockState(new BlockPos(lot == 0 ? 0 : Pitch.OX, Lot.LOW, 0)).is(Blocks.GOLD_BLOCK); }

    private Studio() { }
}
