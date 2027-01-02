package com.monolith.f35b.suit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A camouflage for vehicles: a pattern, four colours and how large its patches are. Nothing of the game in here.
 * Written down it is one word: the name of a ready one, or "c" pattern "." size "." four colours for one that somebody has put together himself, as in c3.2.5b6b3c2f4a2c8c8a5a22301f.
 */
public record Camo(int style, int[] colours, float size) {
    public static final int PATCH = 0, DIGITAL = 1, TIGER = 2, SPLINTER = 3, DAZZLE = 4, HEX = 5, FLECK = 6, WASH = 7, LAYERS = 8, LINES = 9, STYLES = 10, SIZES = 5, WEAVE = 10, CIRCUIT = 11, FLAME = 12, STARS = 13, BLOCKS = 14, SPOTS = 15, WAVES = 16, ACID = 17;
    private static final float[] SCALE = {.45f, .7f, 1, 1.5f, 2.3f};
    private static final Map<String, Camo> READY = new LinkedHashMap<>();
    private static void add(String n, int style, float size, int a, int b, int c, int d) { READY.put(n, new Camo(style, new int[]{a, b, c, d}, size)); }
    static {
        add("emr", DIGITAL, .75f, 0x5c6040, 0x3b4430, 0x25291f, 0x7a7250); add("multi", PATCH, 1f, 0x80775a, 0x5f6446, 0x4a3f2f, 0xa3987a); add("mm14", DIGITAL, .8f, 0x857f62, 0x67674b, 0x46422f, 0xa19a7e); add("fleck", FLECK, .9f, 0x565c3e, 0x36432c, 0x5c4232, 0x20241a);
        add("mtp", PATCH, 1.15f, 0x7d7552, 0x4f5c38, 0x4b3b28, 0xa99e76); add("cce", PATCH, 1.3f, 0x8a7a59, 0x5c5d3d, 0x56402e, 0xa69673); add("xing", DIGITAL, .7f, 0x6c6b4a, 0x4c4e36, 0x3b3428, 0x8d8762); add("autumn", PATCH, .9f, 0x5e4e38, 0x40352a, 0x2a2820, 0x75654a);
        add("gray", DIGITAL, 1.1f, 0x4b4f53, 0x3a3e42, 0x292c2f, 0x5d6266); add("night", PATCH, 1.1f, 0x2b323a, 0x20262d, 0x171b20, 0x38414b); add("black", PATCH, 1.2f, 0x26282b, 0x1d1f22, 0x17181a, 0x2f3236); add("olive", PATCH, 1.6f, 0x5a5c3c, 0x52543a, 0x484a30, 0x646644);
        add("tan", PATCH, 1.3f, 0xa08a62, 0x8a7550, 0x6e5c3e, 0xb8a278); add("snow", PATCH, 1.1f, 0xc9ccc8, 0xa9adab, 0x6d7270, 0xe2e4e0);
        // for vehicles only
        add("nato", PATCH, 1.7f, 0x4c5b36, 0x5e4431, 0x1f211d, 0x55643c); add("tiger", TIGER, 1f, 0x6d6b41, 0x3f4a2a, 0x1c1e17, 0x8a8357); add("splinter", SPLINTER, .8f, 0x5b6b3c, 0x2f4a2c, 0x8c8a5a, 0x22301f); add("jungle", LAYERS, 1.1f, 0x40592c, 0x28401b, 0x574426, 0x6b833c);
        add("redforest", FLECK, 1.1f, 0x7b4c2b, 0x4c3222, 0x9c5f2f, 0x2f261e); add("steppe", LAYERS, 1.3f, 0x87834a, 0x696838, 0x9d955d, 0x4f4d2d); add("desert", DIGITAL, .8f, 0xb39d76, 0x927d58, 0x725e41, 0xcab896); add("ambush", FLECK, .8f, 0x988350, 0x5b5b34, 0x6b4029, 0xb6a26a);
        add("arctic", DIGITAL, .9f, 0xd4d8d9, 0xaeb7bc, 0x7a868d, 0xeceff0); add("wash", WASH, 1f, 0x5b6046, 0x454a35, 0x373b2c, 0xe0e3df); add("city", SPLINTER, .7f, 0x878b8d, 0x565b5e, 0x2d3033, 0xb4b8ba); add("sea", DAZZLE, 1.2f, 0x62788a, 0x3f5464, 0x27343f, 0x93a7b4);
        add("aggressor", SPLINTER, 1f, 0x40658c, 0x6e93b2, 0x243850, 0xa4bccd); add("zebra", DAZZLE, 1f, 0xdcdcd4, 0x26282a, 0x1a1b1c, 0xc4c6c0); add("monolith", LINES, .9f, 0x181a1e, 0x21252b, 0x101215, 0x27a6c8); add("ember", LINES, .8f, 0x1a1a1b, 0x2a1713, 0x101010, 0xd0512c); add("gold", HEX, .7f, 0xc69f33, 0x98731f, 0x6d5116, 0xeacf78);
        // 9.10: for the snow and for the cities
        add("frost", SPLINTER, .9f, 0xe4e9ec, 0xbccad4, 0x8fa2b0, 0xf7f9fa); add("blizzard", FLECK, 1f, 0xe1e5e6, 0xf4f6f6, 0xa3acaf, 0x575e61); add("tundra", PATCH, 1.25f, 0xd3d7d2, 0x8d8769, 0x5c5b45, 0xf0f2ee); add("irbis", SPOTS, 1f, 0xd2d6d5, 0xa3a8a8, 0x2f3437, 0xf0f2f1);
        add("zone", PATCH, 1.5f, 0xa3a6a1, 0x6b7071, 0x34393c, 0xcfd1cb); add("concrete", PATCH, 1.2f, 0x8c8f8d, 0x717573, 0x565a58, 0xa6a9a7); add("berlin", BLOCKS, 1f, 0x8b8e90, 0x5d4b3c, 0x2f3133, 0xd9d9d3); add("asphalt", HEX, .8f, 0x3b3e41, 0x2c2f32, 0x202224, 0x4f5356); add("brick", BLOCKS, .55f, 0x7c4a3a, 0x673d30, 0x8f8a84, 0x4a352e);
    }
    /** Of the names, those that uniforms are made in too come first; "" is the paint of the factory. */
    public static final List<String> NAMES; static { NAMES = new ArrayList<>(READY.keySet()); NAMES.add(0, ""); }
    /** Thanks for those who support the server: patterns the drawing board does not have. */
    public static final List<String> EXTRA; static {
        int n = READY.size(); add("carbon", WEAVE, .8f, 0x1c1e22, 0x2b2e35, 0x101114, 0xc9a13a); add("circuit", CIRCUIT, .9f, 0x0f2a22, 0x143a2e, 0x0a1c17, 0x46e39a); add("neon", CIRCUIT, .8f, 0x16122a, 0x241b44, 0x0e0b1c, 0xff4fc8); add("royal", WEAVE, 1f, 0x2e1b4e, 0x43296f, 0x1a0f2e, 0xe0b84a); add("inferno", FLAME, 1.2f, 0x17181a, 0xa3261a, 0xe8722a, 0xffd257); add("galaxy", STARS, 1f, 0x10142e, 0x2b2360, 0x5f3190, 0xf4f0ff);
        add("toxic", ACID, 1f, 0x131613, 0x245c1b, 0x7fdc2e, 0xe9ff6a); add("aurora", WAVES, 1f, 0x081a24, 0x0e5a63, 0x35d6b8, 0xd6fff2);
        EXTRA = List.copyOf(new ArrayList<>(READY.keySet()).subList(n, READY.size()));
    }
    private static final Map<String, Camo> OWN = new ConcurrentHashMap<>();

    public static String own(int style, int size, int[] c) { return String.format(java.util.Locale.ROOT, "c%d.%d.%06x%06x%06x%06x", style, size, c[0] & 0xFFFFFF, c[1] & 0xFFFFFF, c[2] & 0xFFFFFF, c[3] & 0xFFFFFF); }
    public static boolean isOwn(String s) { return s.length() == 29 && s.matches("c[0-9]\\.[1-5]\\.[0-9a-f]{24}"); }
    public static boolean known(String s) { return s.isEmpty() || READY.containsKey(s) || isOwn(s); }
    /** Null for the paint of the factory and for nonsense. */
    public static Camo of(String s) {
        Camo r = READY.get(s); if (r != null || !isOwn(s)) return r;
        if (OWN.size() > 500) OWN.clear();
        return OWN.computeIfAbsent(s, k -> { int[] c = new int[4]; for (int i = 0; i < 4; i++) c[i] = Integer.parseInt(k.substring(5 + i * 6, 11 + i * 6), 16); return new Camo(k.charAt(1) - '0', c, SCALE[k.charAt(3) - '1']); });
    }
    /** What the drawing board starts from. */
    public int sizeStep() { int b = 0; for (int i = 0; i < SIZES; i++) if (Math.abs(SCALE[i] - size) < Math.abs(SCALE[b] - size)) b = i; return b + 1; }

    // ------------------------------------------------------------------ the mean colour, for hiding
    private static final Map<String, float[]> MEAN = new ConcurrentHashMap<>();
    /** Red, green, blue, and how calm it is: glaring stripes and shining lines draw the eye whatever their colour. */
    public static float[] mean(String s) {
        Camo k = of(s); if (k == null) return null; if (MEAN.size() > 500) MEAN.clear();
        return MEAN.computeIfAbsent(s, q -> { float[] m = new float[4], o = new float[3]; float l = 0, q2 = 0;
            for (int i = 0; i < 900; i++) { k.at(i % 30 * .37f, i / 30 * .41f, i * .013f, i % 3, o); for (int d = 0; d < 3; d++) m[d] += o[d] / 900; float g = .3f * o[0] + .59f * o[1] + .11f * o[2]; l += g / 900; q2 += g * g / 900; }
            m[3] = (k.style == LINES ? .55f : 1) * Math.max(.3f, Math.min(1, 1 - ((float) Math.sqrt(Math.max(0, q2 - l * l)) - 42) / 60)); return m;
        });
    }

    /** How the colour of a block on a map really looks from a distance: maps are far too bright and gaudy. */
    public static float[] ground(int map) {
        if (map == 0x007C00) return new float[]{60, 80, 42}; if (map == 0x4040FF) return new float[]{66, 92, 112}; if (map == 0xFFFFFF) return new float[]{192, 196, 198};     // leaves and grass, water, snow
        float r = map >> 16 & 255, g = map >> 8 & 255, b = map & 255, l = .3f * r + .59f * g + .11f * b; return new float[]{(l + (r - l) * .6f) * .62f, (l + (g - l) * .6f) * .62f, (l + (b - l) * .6f) * .62f};
    }
    /** 1: the same colour to the eye; 0: stands out like a flag. */
    public static float like(float[] a, float[] b) { float r = a[0] - b[0], g = a[1] - b[1], c = a[2] - b[2]; return Math.max(0, Math.min(1, 1 - ((float) Math.sqrt(r * r + g * g + c * c) - 14) / 70)); }

    // ------------------------------------------------------------------ patterns
    private static void set(float[] o, int c) { o[0] = c >> 16 & 255; o[1] = c >> 8 & 255; o[2] = c & 255; }
    private static void lay(float[] o, int c, float a) { if (a <= 0) return; o[0] += ((c >> 16 & 255) - o[0]) * a; o[1] += ((c >> 8 & 255) - o[1]) * a; o[2] += ((c & 255) - o[2]) * a; }
    private static float step(float x, float at, float soft) { return Math.max(0, Math.min(1, (x - at) / soft + .5f)); }
    /** The colour at a point, in patches of this camouflage. side: which way the surface looks, 0 along x, 1 up, 2 along z; flat patterns lie in the plane of the other two. */
    public void at(float x, float y, float z, int side, float[] o) {
        int[] c = colours; float a = side == 2 ? x : z, b = side == 1 ? x : y; set(o, c[0]);
        switch (style) {
            case DIGITAL -> { float q = .147f; soft(cell(x, q), cell(y, q), cell(z, q), .001f, o); }
            case TIGER -> {
                float w = .55f * noise(a * .9f, b * .9f, 3.3f, 21), n = noise(a * .42f, b * 2.3f + w * 2.2f, side * 5.1f, 22), m = noise(a * .5f + 9, b * 2.0f + w * 1.6f, side * 3.7f, 23);
                lay(o, c[3], step(noise(a * .7f, b * 1.1f, 8.8f, 24), .35f, .08f)); lay(o, c[1], step(-Math.abs(m), -.20f, .03f)); lay(o, c[2], step(-Math.abs(n), -.15f, .03f));
            }
            case SPLINTER -> { float h = near(x * 1.05f, y * 1.25f, z * 1.05f, 31); set(o, h < .40f ? c[0] : h < .66f ? c[1] : h < .85f ? c[2] : c[3]); }
            case DAZZLE -> {
                float h = near(a * .42f, b * .5f, side * 3.1f, 41), t = h * 6.283f, w = (float) (Math.cos(t) * a + Math.sin(t) * b) * 1.55f; boolean on = w - Math.floor(w) < .5; int pair = (int) (h * 97) % 3;
                set(o, pair == 0 ? on ? c[0] : c[2] : pair == 1 ? on ? c[3] : c[1] : on ? c[0] : c[1]);
            }
            case HEX, LINES -> {
                float s = style == HEX ? 3.1f : 2.3f, qx = a * s, qy = b * s * 1.1547f, r = qy, q = qx - qy * .5f; float rx = Math.round(q), rz = Math.round(r), ry = Math.round(-q - r), dx = Math.abs(rx - q), dy = Math.abs(ry + q + r), dz = Math.abs(rz - r); if (dx > dy && dx > dz) rx = -ry - rz; else if (dz >= dy) rz = -rx - ry;
                float h = rnd((int) rx, (int) rz, side, 51), v = .62f * noise((rx + rz * .5f) * .23f, rz * .23f, side * 2.7f, 52) + .75f * (h - .5f);
                if (style == HEX) { set(o, v < .02f ? c[0] : v < .26f ? c[1] : v < .42f ? c[2] : c[3]); break; }
                set(o, h < .5f ? c[0] : h < .8f ? c[1] : c[2]); float ex = q - rx, ez = r - rz, ey = -ex - ez, e = Math.max(Math.abs(ex - ez), Math.max(Math.abs(ez - ey), Math.abs(ey - ex)));
                if (noise(a * .5f, b * .5f, side * 4.4f, 53) > .05f) lay(o, c[3], step(e, .91f, .05f));
            }
            case FLECK -> { float p = x * .83f + y * .47f + z * .29f, r = y * .85f - x * .41f + z * .33f, t = z * .87f - y * .39f - x * .3f; x = p; y = r; z = t; float l = .5f * noise(x, y, z, 61); lay(o, c[1], step(noise(x * 2.3f, y * 2.5f, z * 2.3f, 62) + l, .12f, .05f)); lay(o, c[2], step(noise(x * 2.6f + 7, y * 2.8f, z * 2.6f, 63) - l, .42f, .05f)); lay(o, c[3], step(noise(x * 3.1f, y * 3.3f + 5, z * 3.1f, 64) + .3f * l, .50f, .05f)); }
            case WASH -> { lay(o, c[1], step(noise(x, y, z, 71), .1f, .05f)); lay(o, c[2], step(noise(x + 9, y, z, 72), .45f, .05f)); float n = .8f * noise(x * .8f, y * .8f, z * .8f, 73) + .55f * noise(a * 5.5f, b * (side == 1 ? 5.5f : .7f), side * 6f, 74) + .25f * noise(a * 14, b * 3, side, 75); lay(o, c[3], .93f * step(n, -.18f, .55f)); }
            case LAYERS -> { float n = noise(x * .75f, y * 1.0f, z * .75f, 81) + .35f * noise(x * 2.1f, y * 2.3f, z * 2.1f, 82); int k = Math.floorMod((int) Math.floor(n * 3.6f + 20), 4); set(o, c[new int[]{0, 1, 3, 2}[k]]); }
            case WEAVE -> {
                float q = .13f; int i = (int) Math.floor(a / q), j = (int) Math.floor(b / q); boolean up = Math.floorMod(i + j, 4) < 2; float f = up ? a / q - i : b / q - j; set(o, up ? c[1] : c[0]); lay(o, c[2], .6f * (1 - (float) Math.sin(f * Math.PI)));
                float w = (a * .42f + b * 1.05f + .22f * noise(a * .35f, b * .35f, side * 3.3f, 91)) * .85f, k = w - (float) Math.floor(w); lay(o, c[3], step(-Math.abs(k - .45f), -.045f, .012f)); lay(o, c[3], .75f * step(-Math.abs(k - .56f), -.012f, .008f));
            }
            case CIRCUIT -> {
                float s = 3.1f, u = a * s, v = b * s, d = 9; int i = (int) Math.floor(u), j = (int) Math.floor(v); float fu = u - i - .5f, fv = v - j - .5f; lay(o, c[1], step(noise(a * .9f, b * .9f, side * 2.2f, 93), .08f, .05f)); lay(o, c[2], step(noise(a * 1.1f + 7, b * 1.1f, side * 2.2f, 94), .4f, .05f));
                if (fu > 0 ? rnd(i, j, side, 95) < .5f : rnd(i - 1, j, side, 95) < .5f) d = Math.min(d, Math.abs(fv)); if (fv > 0 ? rnd(i, j, side, 96) < .4f : rnd(i, j - 1, side, 96) < .4f) d = Math.min(d, Math.abs(fu)); lay(o, c[3], .95f * step(-d, -.05f, .035f));
                if (rnd(i, j, side, 97) < .26f) { float r = (float) Math.sqrt(fu * fu + fv * fv); lay(o, c[0], step(-r, -.2f, .03f)); lay(o, c[3], step(-Math.abs(r - .2f), -.055f, .03f)); }
            }
            case FLAME -> {
                if (side == 1) { lay(o, c[1], .8f * step(noise(a * 1.2f, b * 1.2f, 3, 98), .42f, .12f)); break; }
                float n = .55f * noise(a * 1.5f, b * .8f, side * 4f, 98) + .28f * noise(a * 3.4f, b * 1.9f, side * 4f, 99), t = b * .62f - n - .16f * (float) Math.abs(Math.sin(a * 2.2f)); lay(o, c[1], step(-t, -.92f, .06f)); lay(o, c[2], step(-t, -.52f, .06f)); lay(o, c[3], step(-t, -.12f, .06f));
            }
            case BLOCKS -> {                                              // straight-edged slabs laid in courses, the paint of a city brigade; small, they read as brickwork
                float v = b * 1.9f; int j = (int) Math.floor(v); float u = a * 1.15f + rnd(j, 7, side, 111) * 5f; int i = (int) Math.floor(u);
                float h = rnd(i, j, side, 112); if (rnd(i, j, side, 113) < .35f && v - j > .5f) h = rnd(i, j + 97, side, 114);                 // now and then a slab is of two halves
                set(o, h < .36f ? c[0] : h < .62f ? c[1] : h < .84f ? c[2] : c[3]);
            }
            case SPOTS -> {                                               // rosettes of a big cat: a dark ring round a grey heart, on fur that is lighter in clouds
                lay(o, c[3], step(noise(a * .8f, b * .8f, side * 2.9f, 121), .1f, .3f)); float q = 1.05f, u = a * q, v = b * q, best = 9, turn = 0, wob = 1 + .3f * noise(a * 2.3f, b * 2.3f, side * 1.7f, 127); int i = (int) Math.floor(u), j = (int) Math.floor(v);
                for (int di = -1; di <= 1; di++) for (int dj = -1; dj <= 1; dj++) {
                    int ci = i + di, cj = j + dj; if (rnd(ci, cj, side, 122) < .22f) continue;
                    float px = ci + .28f + .44f * rnd(ci, cj, side, 123), py = cj + .28f + .44f * rnd(ci, cj, side, 124), r = .27f + .16f * rnd(ci, cj, side, 125), dx = u - px, dy = (v - py) * 1.2f, d = (float) Math.sqrt(dx * dx + dy * dy) / r * wob;
                    if (d < best) { best = d; turn = (float) Math.atan2(dy, dx) + 6.283f * rnd(ci, cj, side, 126); }
                }
                float open = step((float) Math.cos(turn), .72f, .2f);                                                  // the ring is open on one side, as on the animal
                lay(o, c[2], step(-best, -1f, .14f) * (1 - open)); lay(o, c[1], step(-best, -.5f, .14f)); lay(o, c[2], .8f * step(-best, -.16f, .1f) * step(rnd(i, j, side, 128), .5f, .01f));
            }
            case WAVES -> {                                               // curtains of the northern lights: a wide glow, a brighter band in it and a thin line of light
                float n = noise(a * .55f, b * .35f, side * 3.1f, 131), w = b * 1.6f + 1.4f * n + .35f * noise(a * 1.9f, b * .6f, side, 132), k = Math.abs(w - (float) Math.floor(w) - .5f);
                lay(o, c[1], step(-k, -.34f, .2f)); lay(o, c[2], step(-k, -.16f, .12f)); lay(o, c[3], .85f * step(-k, -.035f, .03f));
            }
            case ACID -> {                                                // splashes of acid: a dark pool, a bright one in it, a burning edge and drops flung about
                float n = noise(x * .8f, y * 1.0f, z * .8f, 141) + .38f * noise(x * 2.3f, y * 2.5f, z * 2.3f, 142); lay(o, c[1], step(n, .06f, .07f)); lay(o, c[2], step(n, .3f, .05f)); lay(o, c[3], .9f * step(-Math.abs(n - .3f), -.03f, .03f));
                float q = 3.4f, u = a * q, v = b * q; int i = (int) Math.floor(u), j = (int) Math.floor(v); float h = rnd(i, j, side, 143);
                if (h > .8f && n < .02f) { float du = u - i - .3f - .4f * rnd(i, j, side, 144), dv = v - j - .3f - .4f * rnd(i, j, side, 145), d = (float) Math.sqrt(du * du + dv * dv) / (.1f + .55f * (h - .8f)); lay(o, c[2], step(-d, -1f, .25f)); lay(o, c[3], .8f * step(-d, -.45f, .25f)); }
            }
            case STARS -> {
                float n = noise(x * .7f, y * .9f, z * .7f, 100) + .4f * noise(x * 1.9f, y * 2.1f, z * 1.9f, 101), q = 8.5f; lay(o, c[1], step(n, -.02f, .55f)); lay(o, c[2], .9f * step(n, .45f, .5f)); int i = (int) Math.floor(a * q), j = (int) Math.floor(b * q); float h = rnd(i, j, side, 102);
                if (h > .95f) { float fu = a * q - i - .5f, fv = b * q - j - .5f; lay(o, c[3], step(-(float) Math.sqrt(fu * fu + fv * fv), -(.14f + 6 * (h - .95f)), .16f)); }
            }
            default -> soft(x, y, z, .03f, o);
        }
    }
    private void soft(float x, float y, float z, float s, float[] o) {
        y *= 1.5f; float u = noise(x, y, z, 1) + .45f * noise(x * 2.7f, y * 2.7f, z * 2.7f, 2), v = noise(x + 31, y + 7, z + 11, 3) + .45f * noise(x * 2.7f + 5, y * 2.7f, z * 2.7f, 4);
        lay(o, colours[1], step(u, .08f, s)); lay(o, colours[2], step(v, .46f, s)); lay(o, colours[3], step(-v, .62f, s));
    }
    private static float cell(float x, float q) { return (float) Math.floor(x / q) * q; }
    private static int mash(int x, int y, int z, int s) { int h = x * 374761393 + y * 668265263 + z * 2147483647 + s * 974634777; h = (h ^ h >>> 13) * 1274126177; return h ^ h >>> 16; }
    private static float rnd(int x, int y, int z, int s) { return (mash(x, y, z, s) & 0xFFFF) / 65535f; }
    private static float hash(int x, int y, int z, int s) { return (mash(x, y, z, s) & 0xFFFF) / 32767.5f - 1; }
    /** A number from 0 to 1 for the nearest of many scattered points: straight-edged splinters. */
    private static float near(float x, float y, float z, int s) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z), h = 0; float bd = 1e9f;
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) for (int c = -1; c <= 1; c++) {
            int m = mash(i + a, j + b, k + c, s); float px = i + a + (m & 1023) / 1023f - x, py = j + b + (m >>> 10 & 1023) / 1023f - y, pz = k + c + (m >>> 20 & 1023) / 1023f - z, d = px * px + py * py + pz * pz; if (d < bd) { bd = d; h = m; }
        }
        return (h * 48271 >>> 12 & 0xFFFF) / 65535f;
    }
    private static float noise(float x, float y, float z, int s) {
        int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z); float a = x - i, b = y - j, c = z - k; a = a * a * (3 - 2 * a); b = b * b * (3 - 2 * b); c = c * c * (3 - 2 * c);
        float p = hash(i, j, k, s) * (1 - a) + hash(i + 1, j, k, s) * a, q = hash(i, j + 1, k, s) * (1 - a) + hash(i + 1, j + 1, k, s) * a, r = hash(i, j, k + 1, s) * (1 - a) + hash(i + 1, j, k + 1, s) * a, t = hash(i, j + 1, k + 1, s) * (1 - a) + hash(i + 1, j + 1, k + 1, s) * a;
        return ((p * (1 - b) + q * b) * (1 - c) + (r * (1 - b) + t * b) * c) * 1.7f;
    }
}
