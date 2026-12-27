package com.monolith.world.core;

/**
 * The shape of the world before anybody builds on it: where the lands and seas are, how high the ground stands,
 * how warm it is. Everything repeats after {@link #SIZE} blocks both ways, so the world has no edge: it is a ring east to west
 * and a ring north to south. The geography is the same on every server: it is one drawn map, not a roll of the dice.
 */
public final class Geo {
    private Geo() { }
    public static final int SIZE = 16384, HALF = SIZE / 2, MIN_Y = -64, HEIGHT = 384, MAX_Y = MIN_Y + HEIGHT, SEA = 63;

    /** Into -HALF..HALF-1. */
    public static int wrap(int v) { return ((v + HALF) & (SIZE - 1)) - HALF; }
    public static double wrap(double v) { v = (v + HALF) % SIZE; if (v < 0) v += SIZE; return v - HALF; }
    /** The short way from a to b round the world. */
    public static double delta(double a, double b) { return wrap(b - a); }
    public static double dist(double x0, double z0, double x1, double z1) { double dx = delta(x0, x1), dz = delta(z0, z1); return Math.sqrt(dx * dx + dz * dz); }

    // ------------------------------------------------------------------ the lands
    public static final int SEA_LAND = -1, RU = 0, US = 1, UA = 2, DE = 3, GB = 4, FR = 5, CN = 6, IL = 7, WASTE = 8, ARCTIC = 9, TROPIC = 10, CITADEL = 11, HUB = 12, ISLES = 13;
    public static final String[] LAND = {"ru", "us", "ua", "de", "gb", "fr", "cn", "il", "waste", "arctic", "tropic", "citadel", "hub", "isles"};
    public static final String[] LAND_RU = {"Северная держава", "Западный союз", "Вольная степь", "Железный рейх", "Туманный остров", "Южная республика", "Восточная империя", "Земля песков", "Пустошь", "Ледяной пояс", "Тропики", "Остров Монолит", "Мирный", "Острова"};
    /** How much warmer and how much wetter than the latitude alone would make it. */
    private static final double[][] CLIMATE = {{-0.22, 0.10}, {0.05, -0.05}, {0.02, -0.05}, {-0.05, 0.25}, {0.25, 0.40}, {-0.15, 0.10}, {0.10, 0.30}, {0.45, -0.60}, {0.75, -0.80}, {-0.9, 0.0}, {0.55, 0.60}, {-0.2, 0.0}, {-0.15, 0.1}, {0.0, 0.1}};

    /** x, z, radius along x, radius along z, turn in degrees, land. */
    private static final double[][] BLOBS = {
            // the northern continent: the steppe in the south-west, the forests of the west, the great cold country over them all
            {700, -5050, 3300, 1500, 4, RU}, {3000, -5700, 1700, 1100, -12, RU}, {-1900, -5300, 1700, 1000, 8, RU}, {900, -3700, 1300, 900, 0, RU}, {300, -2500, 620, 900, 6, RU},
            {-2700, -3500, 1350, 1000, -8, UA}, {-1500, -2700, 800, 620, 20, UA},
            {-5000, -3300, 1500, 1250, 10, DE}, {-3900, -3900, 900, 700, 0, DE},
            {-5700, -700, 1250, 1300, -6, FR}, {-5500, -2000, 760, 800, 0, FR}, {-4500, 300, 800, 600, 25, FR},
            {-7450, -5300, 800, 1050, 12, GB}, {-7250, -6500, 520, 520, 0, GB},
            // the western continent
            {-3200, 4900, 2500, 1700, -6, US}, {-5300, 3900, 1500, 1200, 14, US}, {-900, 3300, 1100, 900, -20, US}, {-250, 2150, 520, 800, 0, US}, {-1600, 6400, 1300, 800, 10, US},
            // the east
            {5600, -300, 1700, 2300, 5, CN}, {4500, -2700, 1300, 1000, -18, CN}, {6600, 2100, 1100, 900, 12, CN}, {4300, -4300, 900, 800, 0, CN},
            // the sands and the waste behind them
            {2500, 3000, 1150, 850, -10, IL}, {3300, 2300, 600, 520, 0, IL},
            {2900, 5700, 2100, 1250, 6, WASTE}, {2500, 4300, 620, 700, 0, WASTE}, {5000, 6100, 900, 800, -15, WASTE},
            // ice and palms
            {-2600, -7900, 1500, 520, 3, ARCTIC}, {2200, 8050, 1300, 480, -4, ARCTIC}, {6200, -7700, 1000, 520, 6, ARCTIC}, {-6500, 7900, 900, 430, 0, ARCTIC},
            {6500, 4500, 760, 560, 20, TROPIC}, {7500, 5900, 520, 420, -10, TROPIC}, {5600, 3500, 380, 330, 0, TROPIC}, {-7600, 1900, 600, 520, 15, TROPIC},
            // the middle of the world
            {-40, 0, 780, 800, 0, CITADEL},
            {-1900, -700, 620, 560, 15, HUB},
            {2100, -1300, 430, 360, -20, ISLES}, {1700, 900, 330, 400, 30, ISLES}, {-2900, 1300, 420, 330, 10, ISLES}, {-7000, 4800, 500, 420, 0, ISLES}, {7300, -3500, 450, 520, 0, ISLES}, {-600, -7000, 500, 330, 0, ISLES}};
    private static final double[][] B = new double[BLOBS.length][];
    static { for (int i = 0; i < BLOBS.length; i++) { double a = StrictMath.toRadians(BLOBS[i][4]); B[i] = new double[]{BLOBS[i][0], BLOBS[i][1], 1 / BLOBS[i][2], 1 / BLOBS[i][3], StrictMath.cos(a), StrictMath.sin(a), BLOBS[i][5]}; } }

    /** Mountain chains: from x, z to x, z, how wide, how high. */
    private static final double[][] RANGES = {
            {1900, -6300, 2300, -4300, 520, 105},          // the Belt, across the northern country
            {-900, -5900, 300, -6200, 420, 70},
            {-5700, -2700, -4500, -2500, 430, 90},         // the Iron mountains between the forests and the south
            {-6500, -5900, -7300, -4700, 260, 60},
            {-5600, 3300, -4800, 5400, 520, 120},          // the western wall
            {-2400, 5800, -1200, 6500, 360, 70},
            {6300, -1700, 5900, 900, 620, 135},            // the Roof of the east
            {4700, -3300, 4300, -4500, 380, 80},
            {3600, 6100, 2000, 6300, 420, 75},             // the burnt hills
            {2900, 2500, 3400, 2200, 240, 50},
            {6500, 4400, 6700, 4700, 220, 70}};

    /** What a place is. Filled by {@link #at}. */
    public static final class Spot {
        public double c;            // above 0 land, below sea
        public int land;            // whose land, or the land nearest to this water
        public double mount;        // 0..1 under a mountain chain
        public double river;        // 0 in the bed .. 1 away from any river
        public double height;       // the natural ground, blocks
        public double temp, wet;    // -1..1
    }

    private static double blob(double[] b, double x, double z) {
        double dx = delta(b[0], x), dz = delta(b[1], z), u = (dx * b[4] + dz * b[5]) * b[2], v = (-dx * b[5] + dz * b[4]) * b[3];
        return 1 - Math.sqrt(u * u + v * v);
    }

    /** Land and sea only: quick, for the first look at a place. */
    public static double continent(double x, double z, int[] land) {
        double wx = x + 430 * Nz.fbm(x, z, 2048, 3, 11) + 120 * Nz.fbm(x, z, 512, 3, 12), wz = z + 430 * Nz.fbm(x, z, 2048, 3, 21) + 120 * Nz.fbm(x, z, 512, 3, 22);
        double best = -9, sum = 0; int who = SEA_LAND;
        for (double[] b : B) {
            boolean fort = b[6] == CITADEL || b[6] == HUB;
            double v = fort ? blob(b, x + (wx - x) * 0.25, z + (wz - z) * 0.25) : blob(b, wx, wz);
            if (v > best) { best = v; who = (int) b[6]; }
            if (v > -0.6) { double e = Math.exp(v * 9); sum += e; }
        }
        if (land != null) land[0] = who;
        double c = sum > 0 ? Math.log(sum) / 9 : best;                 // lands that touch grow together
        if (who != CITADEL && who != HUB) c += 0.17 * Nz.fbm(x, z, 1024, 5, 31) + 0.06 * Nz.fbm(x, z, 256, 4, 32);
        return c;
    }

    private static double mountains(double x, double z) {
        double m = 0, ox = x; x += 230 * Nz.fbm(ox, z, 1024, 3, 85); z += 230 * Nz.fbm(ox, z, 1024, 3, 86);
        for (double[] r : RANGES) {
            double ax = delta(r[0], x), az = delta(r[1], z), bx = delta(r[0], r[2]), bz = delta(r[1], r[3]), t = Nz.clamp((ax * bx + az * bz) / (bx * bx + bz * bz), 0, 1), dx = ax - bx * t, dz = az - bz * t;
            double d = Math.sqrt(dx * dx + dz * dz) / r[4], end = Math.min(1, Math.min(t, 1 - t) * 4 + 0.45);
            if (d < 1) { double f = (1 - d * d); m = Math.max(m, f * f * r[5] / 135.0 * end); }
        }
        return m;
    }

    /** Zero along the rivers. */
    private static double rv(double x, double z) { return Nz.fbm(x, z, 4096, 2, 91) + 0.16 * Nz.fbm(x, z, 512, 2, 92) + 0.05 * Nz.fbm(x, z, 128, 1, 94) - 0.04; }

    public static Spot at(double x, double z, Spot s) {
        if (s == null) s = new Spot();
        int[] land = new int[1]; double c = continent(x, z, land); s.c = c; s.land = land[0];
        double lat = Math.cos((delta(900, z)) * (2 * Math.PI / SIZE));                       // warm about z = 900, cold where north meets south
        double[] cl = CLIMATE[s.land < 0 ? ISLES : s.land]; double near = Nz.smooth(-0.35, 0.05, c);
        s.temp = Nz.clamp(lat * 0.62 + cl[0] * near + 0.24 * Nz.fbm(x, z, 2048, 4, 41), -1.2, 1.2);
        s.wet = Nz.clamp(cl[1] * near + 0.55 * Nz.fbm(x, z, 2048, 3, 51) + 0.08, -1.2, 1.2);
        s.mount = 0; s.river = 1;
        if (c <= 0) {
            double deep = Nz.smooth(0, 0.22, -c);
            s.height = SEA - 2.5 - 33 * deep - 5 * deep * Nz.fbm(x, z, 256, 3, 61) - 1.5 * Nz.fbm(x, z, 32, 2, 62);
            return s;
        }
        boolean fort = s.land == CITADEL || s.land == HUB;
        double inland = Nz.smooth(0, 0.30, c), shore = Nz.smooth(0, 0.035, c);
        double m = fort ? 0 : mountains(x, z) * Nz.smooth(0.03, 0.22, c); s.mount = m;
        double roll = Nz.fbm(x, z, 512, 4, 71), detail = Nz.fbm(x, z, 64, 3, 72);
        double hilly = Nz.smooth(-0.2, 0.5, Nz.fbm(x, z, 2048, 2, 73));                         // some counties are flat, some are not
        double h = SEA + 1.2 + 2.2 * shore + 7.5 * inland + (roll * (3.5 + 9 * hilly) + detail * (1.0 + 2.2 * hilly)) * inland;
        if (s.temp > 0.35 && s.wet < -0.25) h += 2.5 * Math.abs(Nz.fbm(x, z, 128, 2, 74)) * inland;      // dunes
        if (m > 0) { double rg = Nz.ridged(x, z, 256, 5, 81), big = Nz.fbm(x, z, 1024, 2, 82); h += m * (38 + 92 * rg + 22 * big) * (0.55 + 0.45 * Nz.smooth(0, 0.6, m)); }
        // rivers: the zero line of a slow noise, cut to the level of the sea
        if (!fort) {
            double e = 6, n0 = rv(x, z), nx = rv(x + e, z), nz = rv(x, z + e);
            double g = Math.sqrt((nx - n0) * (nx - n0) + (nz - n0) * (nz - n0)) / e, d = Math.abs(n0) / Math.max(g, 1e-5);       // blocks to the middle of the stream
            double high = Nz.smooth(0.10, 0.34, m);                                                                                // no river climbs a mountain
            double wide = 9 + 5 * Nz.fbm(x, z, 512, 1, 93);
            if (d < 90 && high < 1) {
                double bed = Nz.smooth(wide, wide + 38, d); bed = bed + (1 - bed) * high; s.river = Nz.smooth(wide - 3, wide + 1, d) + (1 - Nz.smooth(wide - 3, wide + 1, d)) * high;
                double floor = SEA - 4.2 + 1.2 * Nz.smooth(0, wide, d);
                h = floor + (h - floor) * bed;
            }
        }
        s.height = h;
        s.temp -= Math.max(0, h - 95) / 110.0;
        return s;
    }

    // ------------------------------------------------------------------ what grows there
    public static final int OCEAN = 0, DEEP_OCEAN = 1, COLD_OCEAN = 2, FROZEN_OCEAN = 3, WARM_OCEAN = 4, BEACH = 5, SNOWY_BEACH = 6, PLAINS = 7, FOREST = 8, BIRCH = 9, TAIGA = 10, SNOWY_TAIGA = 11, SNOWY_PLAINS = 12,
            DESERT = 13, SAVANNA = 14, JUNGLE = 15, SWAMP = 16, MEADOW = 17, PEAKS = 18, RIVER = 19, FROZEN_RIVER = 20, SUNFLOWER = 21, HILLS = 22, PINES = 23, BADLANDS = 24, BAMBOO = 25, CHERRY = 26, FROZEN_PEAKS = 27, GROVE = 28, STONY_SHORE = 29;
    public static final String[] BIOMES = {"ocean", "deep_ocean", "cold_ocean", "frozen_ocean", "lukewarm_ocean", "beach", "snowy_beach", "plains", "forest", "birch_forest", "taiga", "snowy_taiga", "snowy_plains",
            "desert", "savanna", "sparse_jungle", "swamp", "meadow", "stony_peaks", "river", "frozen_river", "sunflower_plains", "windswept_hills", "old_growth_pine_taiga", "badlands", "bamboo_jungle", "cherry_grove", "frozen_peaks", "grove", "stony_shore"};

    public static int biome(Spot s, double x, double z) {
        double t = s.temp, w = s.wet;
        if (s.c <= 0) {
            if (t < -0.5) return FROZEN_OCEAN; boolean deep = s.height < SEA - 22;
            if (t < -0.25) return COLD_OCEAN; if (t > 0.5) return WARM_OCEAN; return deep ? DEEP_OCEAN : OCEAN;
        }
        if (s.river < 0.5) return t < -0.6 ? FROZEN_RIVER : RIVER;
        double h = s.height;
        if (s.mount > 0.12 && h > 118) return t < -0.2 ? FROZEN_PEAKS : PEAKS;
        if (s.mount > 0.10 && h > 96) return t < -0.35 ? GROVE : t < 0.3 ? MEADOW : HILLS;
        if (s.c < 0.022 && h < SEA + 3.2) return t < -0.55 ? SNOWY_BEACH : BEACH;
        if (s.land == CITADEL) return PLAINS;
        double patch = Nz.fbm(x, z, 512, 3, 101), fine = Nz.fbm(x, z, 128, 2, 102);
        if (t < -0.62) return w + patch * 0.5 > 0.12 ? SNOWY_TAIGA : SNOWY_PLAINS;
        if (t < -0.28) return w + patch * 0.6 > 0.25 ? PINES : w + patch * 0.6 > -0.25 ? TAIGA : PLAINS;
        if (t > 0.42) {
            if (w < -0.3) return s.land == US && patch > 0.1 ? BADLANDS : DESERT;
            if (w < 0.18) return SAVANNA;
            return s.land == CN || s.land == TROPIC && fine > 0 ? BAMBOO : JUNGLE;
        }
        if (w > 0.5 && h < SEA + 5 && patch > 0.05) return SWAMP;
        if (s.land == UA && patch > -0.05) return fine > 0.12 ? SUNFLOWER : PLAINS;
        if (s.land == CN && patch > 0.22) return CHERRY;
        double tree = w + patch * 0.9;
        if (tree > 0.32) return fine > 0.18 || s.land == RU ? BIRCH : FOREST;
        if (tree > 0.02 && fine > 0.05) return FOREST;
        return PLAINS;
    }
}
