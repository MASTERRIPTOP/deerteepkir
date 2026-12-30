import com.monolith.world.core.*;
import java.awt.image.BufferedImage; import java.io.File; import java.util.*; import java.util.stream.IntStream;

/**
 * Looks at the generated world without the game.
 *   java View cam out.png x z up yaw pitch [range] [fov]   a camera up blocks over the ground at x z; yaw as in the game (0 south, 90 west, 180 north, -90 east)
 *   java View top out.png x z size [blocksPerPixel]        straight down on real blocks
 *   java View map out.png [pixels]                          the whole world from the plan
 */
public class View {
    static final String[][] T = {
            {"mil_concrete", "b4b6ae"}, {"olive_concrete", "66704a"}, {"sand_concrete", "cdbd92"}, {"cracked_concrete", "9a9c94"}, {"rebar_concrete", "8f918c"}, {"bunker_concrete", "70746f"}, {"bunker_olive", "525c3e"}, {"concrete_plate", "a6a8a2"}, {"concrete_tiles", "9c9e98"},
            {"hazard_concrete", "d6b21e"}, {"redwhite_concrete", "d05a4c"}, {"bunker_wall", "5c605c"}, {"armor_steel", "7f868c"}, {"armor_olive", "58633f"}, {"armor_plates", "767c82"}, {"armor_rust", "8a5a3c"}, {"era_block", "6a7060"}, {"steel_floor", "84898e"}, {"steel_grate", "6f7478"},
            {"armor_glass", "9fc0cc"}, {"asphalt_line", "d8d8d0"}, {"asphalt_zebra", "c8c8c0"}, {"asphalt_yellow", "d8b830"}, {"asphalt_worn", "4a4c50"}, {"asphalt", "3c3e42"}, {"runway_light", "f0f0d0"}, {"chain_fence", "9aa0a4"}, {"wire_fence", "8a9094"}, {"steel_bars", "80868a"},
            {"dragon_teeth", "a8aaa4"}, {"hedgehog", "6a5a4a"}, {"sandbags_olive", "6f7650"}, {"sandbags_snow", "e0e4e4"}, {"sandbags", "b8a67a"}, {"hesco", "a8946a"}, {"trench_planks", "7a5c3a"}, {"canvas_olive", "5f6a42"}, {"canvas_sand", "c8b88a"}, {"canvas_white", "e4e6e4"},
            {"camo_forest", "4f6238"}, {"camo_desert", "c0a870"}, {"camo_winter", "dfe3e3"}, {"camo_urban", "8c8e8c"}, {"camo_navy", "3c5270"}, {"camo_night", "2a2e34"}, {"camo_net", "566a3c"}, {"container_olive", "5a6640"}, {"container_blue", "33598c"}, {"container_red", "a03a2c"},
            {"drum_olive", "5a6640"}, {"drum_blue", "2f5a94"}, {"drum_rust", "8a5a3a"}, {"drum_red", "b03020"}, {"alarm_lamp", "e03020"}, {"line_belt", "50545a"}, {"line_arm", "d08020"}, {"crate", "8a6a3c"}, {"searchlight", "f4f4e0"}, {"bunker_lamp", "f0e8c0"}, {"siren", "c03020"}, {"embrasure", "686c68"},
            {"jersey_barrier", "b0b2ac"}, {"po2_fence", "a8aaa4"}, {"barbed_coil", "8a8e92"}, {"shell_rack", "6a6e5a"}, {"radio", "4a5a3a"}, {"command_desk", "5a5e62"}, {"server_rack", "3a3e44"}, {"generator", "c0a020"}, {"map_table", "8a6a3c"}, {"target", "e0d0c0"}, {"mine_sign", "d0c020"}, {"computer", "c8ccd0"}, {"tv_panel", "101418"}, {"camera", "e0e0e0"}, {"helipad", "c8b430"}, {"bunker_door", "5a6066"},
            {"grass_block", "7fa84f"}, {"dirt_path", "94794a"}, {"coarse_dirt", "77553b"}, {"podzol", "6b4a22"}, {"farmland", "6b4527"}, {"mud_brick", "89684f"}, {"mud", "3c393c"}, {"dirt", "866043"}, {"wheat[age=7]", "c9ad55"}, {"wheat", "5f8a2c"}, {"carrots", "4f8a2c"}, {"potatoes", "5a9238"}, {"beetroots", "4f7a34"}, {"sunflower", "e8c42a"},
            {"short_grass", "86ac55"}, {"fern", "6f8a48"}, {"dead_bush", "8a6a3a"}, {"water", "3f6f9f"}, {"packed_ice", "9ab8e8"}, {"ice", "a8c8f0"}, {"snow", "f4f8f8"}, {"polished_andesite", "8a8d8a"}, {"andesite", "868686"}, {"gravel", "837f7e"}, {"red_sandstone", "ba6320"}, {"red_sand", "be6621"}, {"smooth_sandstone", "dfd3a6"}, {"cut_sandstone", "d9cc9f"}, {"sandstone", "d8cb9b"}, {"sand", "dbcfa3"},
            {"clay", "a0a6b3"}, {"calcite", "e0e1dd"}, {"tuff", "6c6d66"}, {"diorite", "bdbdbf"}, {"granite", "956756"}, {"moss", "5a6e2d"}, {"lime_concrete", "5ea818"}, {"white_concrete", "cfd5d6"}, {"light_gray_concrete", "7d7d73"}, {"gray_concrete", "373a3e"}, {"black_concrete", "08090d"}, {"red_concrete", "8e2020"}, {"blue_concrete", "2c2e8f"}, {"green_concrete", "495b24"}, {"yellow_concrete", "f1af15"}, {"cyan_concrete", "157788"}, {"orange_concrete", "e06100"},
            {"white_terracotta", "d1b1a1"}, {"light_blue_terracotta", "716c89"}, {"cyan_terracotta", "565b5b"}, {"yellow_terracotta", "ba8523"}, {"orange_terracotta", "a15325"}, {"light_gray_terracotta", "876a61"}, {"gray_terracotta", "392a23"}, {"brown_terracotta", "4d3323"}, {"green_terracotta", "4c532a"}, {"red_terracotta", "8f3d2e"}, {"blue_terracotta", "4a3c5b"}, {"black_terracotta", "251610"}, {"glazed", "8a8a6a"}, {"terracotta", "985e43"},
            {"red_nether", "45070a"}, {"nether_bricks", "2c161a"}, {"stone_brick", "7a7979"}, {"deepslate_brick", "464646"}, {"deepslate_tile", "363637"}, {"polished_deepslate", "484849"}, {"deepslate", "505052"}, {"polished_blackstone", "353038"}, {"blackstone", "2a2329"}, {"quartz", "ece6df"}, {"bricks", "966153"}, {"brick", "966153"}, {"dark_prismarine", "335b4b"}, {"prismarine", "63ab9e"}, {"smooth_stone", "9e9e9e"}, {"mossy_cobblestone", "6e7a5e"}, {"cobblestone", "7f7f7f"}, {"bedrock", "555555"}, {"obsidian", "100c1c"}, {"basalt", "48484e"}, {"end_stone", "dadda0"}, {"purpur", "a97da9"}, {"dripstone", "866b5c"}, {"amethyst", "8561bf"},
            {"dark_oak_log", "3c2e1a"}, {"dark_oak_leaves", "3c5a1e"}, {"dark_oak", "422b14"}, {"spruce_leaves", "35502f"}, {"spruce_log", "3a2510"}, {"stripped_spruce", "73552f"}, {"spruce", "72542f"}, {"birch_leaves", "6b8a45"}, {"birch_log", "d8d7d2"}, {"birch", "c0af79"}, {"jungle_leaves", "3a8a1e"}, {"jungle_log", "554419"}, {"cherry_leaves", "f0a8c8"}, {"cherry_log", "36212a"}, {"azalea", "70793f"}, {"oak_leaves", "4d7a24"}, {"oak", "a2824e"}, {"bamboo", "5d8a1c"}, {"cactus", "55802a"},
            {"tinted_glass", "2c2a30"}, {"black_stained_glass", "202024"}, {"cyan_stained_glass", "4a8ea0"}, {"light_blue_stained_glass", "7aa8d8"}, {"light_gray_stained_glass", "a0a8a8"}, {"glass", "b4d4e2"}, {"sea_lantern", "d8eae0"}, {"glowstone", "f0c060"}, {"redstone_lamp", "f0b060"}, {"froglight", "f0e8f0"}, {"shroomlight", "f09040"}, {"lantern", "f0c040"}, {"end_rod", "f4f0e0"}, {"beacon", "80f0f0"}, {"torch", "f0c040"},
            {"iron_bars", "888b88"}, {"iron_chain", "33394d"}, {"iron_trapdoor", "c8c8c8"}, {"iron_block", "d8d8d8"}, {"iron_door", "c0c0c0"}, {"gold", "f6d03d"}, {"diamond", "62ede4"}, {"emerald", "2abb58"}, {"lapis", "1e438c"}, {"redstone_block", "ab1a09"}, {"netherite", "433d3f"}, {"coal", "101010"}, {"oxidized_copper", "52a284"}, {"copper", "c06b4f"}, {"lightning_rod", "c06b4f"}, {"hay", "a68b0c"}, {"white_wool", "e9ecec"}, {"red_wool", "a12722"}, {"green_wool", "546d1b"}, {"blue_wool", "35399d"}, {"gray_wool", "3e4447"}, {"black_wool", "141519"}, {"carpet", "8a2a2a"},
            {"poppy", "b02a20"}, {"cornflower", "466aeb"}, {"dandelion", "fff024"}, {"tulip", "c0302a"}, {"rose", "8a2a2a"}, {"ladder", "8a6a3a"}, {"chest", "8a5a20"}, {"barrel", "7a5a30"}, {"crafting", "8a5a30"}, {"furnace", "6a6a6a"}, {"anvil", "404040"}, {"bookshelf", "a2824e"}, {"scaffolding", "c8a860"}, {"tnt", "d03020"}, {"campfire", "e08020"}, {"lava", "f06010"}, {"stone", "7d7d7d"}};
    static int[] col = new int[0]; static boolean[] thin = new boolean[0], clear = new boolean[0];
    static synchronized void learn() {
        List<String> nm = B.names(); if (nm.size() == col.length) return; int[] c = new int[nm.size()]; boolean[] t = new boolean[c.length], g = new boolean[c.length];
        for (int i = 0; i < c.length; i++) { String s = nm.get(i); c[i] = 0xb050b0; for (String[] a : T) if (s.contains(a[0])) { c[i] = Integer.parseInt(a[1], 16); break; }
            t[i] = s.contains("short_grass") || s.contains("poppy") || s.contains("cornflower") || s.contains("dandelion") || s.contains("tulip") || s.contains("fern") || s.contains("bush") || s.contains("ladder") || s.contains("iron_chain") || s.contains("runway_light") || s.contains("end_rod") || s.contains("lightning_rod") || s.contains("carpet") || s.contains("torch");
            g[i] = s.contains("glass") || s.contains("_fence") || s.contains("iron_bars") || s.contains("steel_bars") || s.contains("camo_net"); }
        col = c; thin = t; clear = g;
    }
    static short[][] ch; static int x0, z0, S; static Planet w;
    static short at(int x, int y, int z) { int a = (x - x0) >> 4, c = (z - z0) >> 4; if (a < 0 || c < 0 || a >= S || c >= S || y < Geo.MIN_Y || y >= Geo.MAX_Y) return 0; short[] q = ch[c * S + a]; return q == null ? 0 : q[(y - Geo.MIN_Y) << 8 | (z & 15) << 4 | (x & 15)]; }
    static void load(int cx, int cz, int size) {
        S = size / 16 + 1; x0 = ((cx >> 4) - S / 2) * 16; z0 = ((cz >> 4) - S / 2) * 16; ch = new short[S * S][]; long t0 = System.nanoTime();
        IntStream.range(0, S * S).parallel().forEach(k -> ch[k] = w.chunk((x0 >> 4) + k % S, (z0 >> 4) + k / S)); System.out.printf("%d chunks, %.2f ms each%n", S * S, (System.nanoTime() - t0) / 1e6 / (S * S)); learn();
    }
    public static void main(String[] a) throws Exception {
        w = Planet.get();
        switch (a[0]) {
            case "cam" -> cam(a); case "top" -> top(a); case "batch" -> { for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of(a[1]))) { line = line.trim(); if (line.isEmpty() || line.startsWith("#")) continue; String[] q = line.split("\\s+"); if (q[0].equals("cam")) cam(q); else top(q); } } default -> MapView.main(Arrays.copyOfRange(a, 1, a.length));
        }
    }
    static void top(String[] a) throws Exception {
        int cx = Integer.parseInt(a[2]), cz = Integer.parseInt(a[3]), size = Integer.parseInt(a[4]); int k = a.length > 5 ? Integer.parseInt(a[5]) : 1; load(cx, cz, size + 32);
        int n = size / k; BufferedImage im = new BufferedImage(n, n, 1);
        for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) {
            int x = cx - size / 2 + i * k, z = cz - size / 2 + j * k, y = Geo.MAX_Y - 1; while (y > Geo.MIN_Y && (at(x, y, z) == 0 || thin[at(x, y, z)])) y--;
            int b = at(x, y, z), c = col[b]; boolean water = B.name(b).equals("water"); if (water) { int d = y; while (d > Geo.MIN_Y && B.name(at(x, d, z)).equals("water")) d--; c = sh(c, 1 - Math.min(0.5, (y - d) / 40.0)); }
            int yw = Geo.MAX_Y - 1; while (yw > Geo.MIN_Y && (at(x - k, yw, z - k) == 0 || thin[at(x - k, yw, z - k)])) yw--;
            double s = water ? 1 : 1 + Math.max(-0.35, Math.min(0.3, (y - yw) * 0.07)) + Math.min(0.25, (y - 64) / 300.0); im.setRGB(i, j, sh(c, s));
        }
        javax.imageio.ImageIO.write(im, "png", new File(a[1]));
    }
    static void cam(String[] a) throws Exception {
        int cx = Integer.parseInt(a[2]), cz = Integer.parseInt(a[3]); double up = Double.parseDouble(a[4]), yawD = Double.parseDouble(a[5]), pitD = Double.parseDouble(a[6]); int range = a.length > 7 ? Integer.parseInt(a[7]) : 320; double fov = a.length > 8 ? Double.parseDouble(a[8]) : 0.8;
        double yaw = Math.toRadians(yawD), pit = Math.toRadians(pitD); double fxh = -Math.sin(yaw), fzh = Math.cos(yaw);
        load((int) (cx + fxh * range * 0.45), (int) (cz + fzh * range * 0.45), range * 2);
        double ex = cx + 0.5, ez = cz + 0.5, ey = Math.max(Geo.SEA, w.ground(cx, cz)) + up; int W = 1280, H = 720; BufferedImage im = new BufferedImage(W, H, 1);
        double cp = Math.cos(pit), fy = -Math.sin(pit), fx = fxh * cp, fz = fzh * cp, rx = -Math.cos(yaw), rz = -Math.sin(yaw), ux = -fy * fxh, uz = -fy * fzh, uy = cp;
        final double far = range * 1.6;
        IntStream.range(0, H).parallel().forEach(v -> { for (int u = 0; u < W; u++) {
            double sx = (u - W / 2.) / (W / 2.) * fov, sy = -(v - H / 2.) / (W / 2.) * fov, dx = fx + rx * sx + ux * sy, dy = fy + uy * sy, dz = fz + rz * sx + uz * sy, n = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= n; dy /= n; dz /= n;
            int x = (int) Math.floor(ex), y = (int) Math.floor(ey), z = (int) Math.floor(ez), sX = dx > 0 ? 1 : -1, sY = dy > 0 ? 1 : -1, sZ = dz > 0 ? 1 : -1;
            double ix = Math.abs(1 / dx), iy = Math.abs(1 / dy), iz = Math.abs(1 / dz), tx = ((dx > 0 ? x + 1 : x) - ex) / dx, ty = ((dy > 0 ? y + 1 : y) - ey) / dy, tz = ((dz > 0 ? z + 1 : z) - ez) / dz, dist = 0; int f = 1, c = -1; double tint = 0; int tc = 0;
            while (dist < far) {
                if (tx < ty && tx < tz) { dist = tx; tx += ix; x += sX; f = 0; } else if (ty < tz) { dist = ty; ty += iy; y += sY; f = 1; } else { dist = tz; tz += iz; z += sZ; f = 2; }
                if (y < Geo.MIN_Y || y >= Geo.MAX_Y && dy > 0) break; int b = at(x, y, z); if (b == 0) continue;
                if (thin[b] && (x * 7 + z * 13 + y * 5) % 3 != 0) continue;
                if (clear[b]) { if (tint < 0.45) { tc = col[b]; tint += 0.22; } continue; }
                if (B.name(b).equals("water")) { if (tint < 0.75) { tc = col[b]; tint = Math.min(0.78, tint + 0.5); } continue; }
                c = col[b]; break;
            }
            if (c < 0) { int sky = sh(0xa8c4e8, 1 - dy * .3); im.setRGB(u, v, tint > 0 ? mix(sky, tc, tint) : sky); continue; }
            double s = f == 1 ? dy < 0 ? 1 : .5 : f == 0 ? .74 : .87; s *= .95 + .05 * ((x * 73856093 ^ y * 19349663 ^ z * 83492791) >>> 5 & 7) / 4.; double fog = Math.min(.8, dist / far); int q = sh(c, s); if (tint > 0) q = mix(q, tc, tint); im.setRGB(u, v, mix(q, 0xb4cce6, fog * fog));
        } });
        javax.imageio.ImageIO.write(im, "png", new File(a[1]));
    }
    static int sh(int c, double s) { int r = 0; for (int k = 16; k >= 0; k -= 8) r |= (int) Math.max(0, Math.min(255, (c >> k & 255) * s)) << k; return r; }
    static int mix(int a, int b, double t) { int r = 0; for (int k = 16; k >= 0; k -= 8) r |= (int) ((a >> k & 255) * (1 - t) + (b >> k & 255) * t) << k; return r; }
}
