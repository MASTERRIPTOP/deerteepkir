package com.monolith.world.core;

import static com.monolith.world.core.B.*;

/** What the land is made of, from the bedrock to the grass. */
final class Ground {
    private Ground() { }
    private static final short[] BANDS = {TERRACOTTA, ORANGE_TERRACOTTA, TERRACOTTA, YELLOW_TERRACOTTA, BROWN_TERRACOTTA, ORANGE_TERRACOTTA, WHITE_TERRACOTTA, TERRACOTTA, RED_SANDSTONE, ORANGE_TERRACOTTA};

    static void column(short[] b, int i, int j, int x, int z, Layout.Col c, int slope) {
        int h = Math.max(Geo.MIN_Y + 4, Math.min(Geo.MAX_Y - 70, c.top)), k = j << 4 | i, bio = c.biome;
        int rock = h;                                       // the highest block that is plain rock
        short top, under; int depth = 3;
        boolean sea = h < Geo.SEA - 1 && !c.dry;
        float r = Nz.rnd(x, z, 7);
        if (c.cover != 0) { top = c.cover; under = c.under != 0 ? c.under : STONE; depth = c.under != 0 ? 3 : 0; }
        else if (sea || c.river < 0.5f) {
            double p = Nz.fbm(x, z, 64, 2, 201);
            top = h > Geo.SEA - 7 ? (p > 0.25 ? GRAVEL : c.temp > 0.3 || p < -0.1 ? SAND : r < 0.25f ? CLAY : SAND) : p > 0.3 ? SAND : p < -0.35 ? CLAY : GRAVEL; under = top == CLAY ? GRAVEL : top; depth = 2;
            if (bio == Geo.FROZEN_OCEAN && h > Geo.SEA - 5) { top = GRAVEL; under = GRAVEL; }
        } else switch (bio) {
            case Geo.BEACH -> { top = SAND; under = SAND; depth = 4; }
            case Geo.SNOWY_BEACH -> { top = r < 0.3f ? GRAVEL : SAND; under = SAND; depth = 3; }
            case Geo.STONY_SHORE -> { top = STONE; under = STONE; depth = 0; }
            case Geo.DESERT -> { top = SAND; under = SAND; depth = 5; if (slope >= 3) { top = SANDSTONE; under = SANDSTONE; } }
            case Geo.BADLANDS -> { top = slope >= 2 || h > Geo.SEA + 16 ? BANDS[Math.floorMod(h + (int) (2 * Nz.fbm(x, z, 128, 1, 203)), BANDS.length)] : RED_SAND; under = top == RED_SAND ? RED_SAND : top; depth = 0; }
            case Geo.PEAKS, Geo.FROZEN_PEAKS -> { double p = Nz.fbm(x, z, 32, 2, 204); top = bio == Geo.FROZEN_PEAKS && slope < 3 ? SNOW : p > 0.3 ? ANDESITE : p < -0.35 ? CALCITE : STONE; under = top == SNOW ? SNOW : STONE; depth = top == SNOW ? 2 : 0; }
            case Geo.HILLS, Geo.GROVE, Geo.MEADOW -> { if (slope >= 3) { top = STONE; under = STONE; depth = 0; } else if (bio == Geo.GROVE) { top = SNOW; under = DIRT; depth = 3; } else { top = r < 0.06f && bio == Geo.HILLS ? GRAVEL : GRASS; under = DIRT; } }
            case Geo.TAIGA, Geo.PINES, Geo.SNOWY_TAIGA -> { double p = Nz.fbm(x, z, 32, 2, 205); top = slope >= 4 ? STONE : p > 0.28 ? PODZOL : p < -0.42 ? COARSE : GRASS; under = top == STONE ? STONE : DIRT; }
            case Geo.SWAMP -> { top = r < 0.12f ? MUD : GRASS; under = DIRT; }
            case Geo.SAVANNA -> { top = slope >= 4 ? STONE : Nz.fbm(x, z, 32, 2, 206) > 0.4 ? COARSE : GRASS; under = top == STONE ? STONE : DIRT; }
            case Geo.BAMBOO, Geo.JUNGLE -> { top = slope >= 4 ? STONE : Nz.fbm(x, z, 32, 2, 207) > 0.45 ? PODZOL : GRASS; under = top == STONE ? STONE : DIRT; }
            default -> { top = slope >= 4 ? STONE : GRASS; under = top == STONE ? STONE : DIRT; }
        }
        // the rock
        b[k] = BEDROCK;
        for (int y = Geo.MIN_Y + 1; y <= h; y++) {
            int a = (y - Geo.MIN_Y) << 8 | k; short s;
            if (y <= Geo.MIN_Y + 4 && Nz.rnd(x, y, z, 3) * 5 > y - Geo.MIN_Y) s = BEDROCK;
            else if (y == h) s = top;
            else if (y >= h - depth) s = under == SAND && y < h - 2 ? SANDSTONE : under == RED_SAND && y < h - 1 ? RED_SANDSTONE : under;
            else if (y < 8 && y - Nz.rnd(x, y, z, 5) * 8 < 0) s = DEEP;
            else s = STONE;
            b[a] = s;
        }
        // the water over it
        if (!c.dry) for (int y = h + 1; y < Geo.SEA; y++) b[(y - Geo.MIN_Y) << 8 | k] = WATER;
    }
}
