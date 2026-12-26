package com.monolith.f35b.life;

/** The year: four seasons, how long the day is, how warm the air, what colour the leaves and what grows. Arithmetic only; {@link Year} asks it on behalf of the game. */
public final class Almanac {
    public static final int SPRING = 0, SUMMER = 1, AUTUMN = 2, WINTER = 3;
    public static final String[] ID = {"spring", "summer", "autumn", "winter"}, RU = {"Весна", "Лето", "Осень", "Зима"}, EN = {"Spring", "Summer", "Autumn", "Winter"};
    /** The colour of the leaves changes in this many steps a year; chunks are drawn anew at each. */
    public static final int STEPS = 32;

    /** 0..1 through the year, 0 being the first morning of spring. {@code day}: whole days since the world began; {@code frac}: how much of today has passed; {@code shift}: what the owner added. */
    public static double year(long day, double frac, int seasonDays, long shift) { long n = 4L * Math.max(1, seasonDays); return (Math.floorMod(day + shift, n) + Math.max(0, Math.min(.9999, frac))) / n; }
    public static int season(double y) { return (int) Math.max(0, Math.min(3, Math.floor(y * 4))); }
    public static int step(double y) { return (int) Math.floor(y * STEPS) % STEPS; }
    /** Which day of its season this is, from 1. */
    public static int dayOf(double y, int seasonDays) { return (int) Math.floor((y * 4 - season(y)) * Math.max(1, seasonDays)) + 1; }
    /** The share of the 24000 ticks during which the sun is up: half at the equinoxes, most when summer begins, least when winter does. */
    public static double dayShare(double y, double swing) { return .5 + Math.max(0, Math.min(.3, swing)) * Math.sin(2 * Math.PI * y); }
    /** How fast the clock must run at this tick of the day (0..23999) for the light half to last its share of the twenty minutes. */
    public static double clockSpeed(long tick, double share) { return tick < 12000 ? .5 / share : .5 / (1 - share); }
    /** Minutes of light and of dark in a day of twenty. */
    public static double minutesOfLight(double share) { return 20 * share; }
    /** Degrees added to the air: warmest in the middle of summer, coldest in the middle of winter. */
    public static double warmth(double y) { return 14 * Math.cos(2 * Math.PI * (y - .375)) - 8; }
    /** Frost: snow instead of rain and ice on still water, where the land is not a hot one. */
    public static boolean frost(double y) { return season(y) == WINTER; }

    /**
     * Air in degrees. {@code base}: the game's own number for the land (0.8 plains, 0 snow, 2 desert); {@code height}: blocks above the sea;
     * {@code sun}: -1 midnight .. 1 noon; {@code roof}: nothing of the sky overhead; {@code deep}: under the ground.
     */
    public static double air(double base, double y, double height, double sun, boolean rain, boolean storm, boolean roof, boolean deep) {
        boolean hot = base > 1; double t = hot ? 24 + (base - 1) * 14 : 30 * base - 6;
        t += warmth(y) * (hot ? .5 : 1);
        t += (hot ? 1.6 : 1) * (sun > 0 ? 3 * sun : 5 * sun);
        if (!roof) t -= storm ? 5 : rain ? 3 : 0;
        t -= Math.max(0, height) * .08;
        if (deep) t = t + (12 - t) * .8; else if (roof) t = t + (16 - t) * .5;
        return t;
    }

    // ------------------------------------------------------------------ colours
    /** Around the year: where, grass towards what and how far, leaves towards what and how far. */
    private static final double[] AT = {0, .125, .28, .46, .54, .64, .745, .80, .93, 1};
    private static final int[] GRASS = {0x9AA85A, 0x7FD24E, 0x7FD24E, 0x8FB04A, 0xA8A848, 0xB09840, 0x9A8850, 0xB9C2B4, 0xB9C2B4, 0x9AA85A};
    private static final double[] GRASS_K = {.40, .28, 0, 0, .25, .45, .55, .55, .55, .40};
    private static final int[] LEAF = {0x8A8468, 0x86D650, 0x86D650, 0x9AB03C, 0xD8B030, 0xD07020, 0x9A5A28, 0x8A7E6A, 0x8A7E6A, 0x8A8468};
    private static final double[] LEAF_K = {.55, .30, 0, 0, .50, .78, .80, .70, .70, .55};
    /** The colour of grass ({@code leaf} false) or of leaves at this time of the year; {@code rgb} is what the land gives in summer. */
    public static int tint(int rgb, boolean leaf, double y) {
        y = (step(y) + .5) / STEPS;                                                         // the same for a whole step, so one drawing of the chunks is right until the next
        int i = 0; while (i < AT.length - 2 && y >= AT[i + 1]) i++;
        double f = (y - AT[i]) / (AT[i + 1] - AT[i]); int[] c = leaf ? LEAF : GRASS; double[] k = leaf ? LEAF_K : GRASS_K;
        double a = k[i] + (k[i + 1] - k[i]) * f; if (a <= .001) return rgb;
        int to = mix(c[i], c[i + 1], f); return rgb & 0xFF000000 | mix(rgb & 0xFFFFFF, to, a);
    }
    static int mix(int a, int b, double f) {
        int r = (int) Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * f), g = (int) Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * f), bl = (int) Math.round((a & 255) + ((b & 255) - (a & 255)) * f);
        return r << 16 | g << 8 | bl;
    }

    // ------------------------------------------------------------------ what grows when
    /** How well a plant does in each season, 0 not at all .. 1 as the game has it; under a roof with light it does not know the season. */
    public record Plant(String id, double spring, double summer, double autumn, double winter) {
        public double in(int season) { return switch (season) { case SPRING -> spring; case SUMMER -> summer; case AUTUMN -> autumn; default -> winter; }; }
    }
    /** The plants of the game itself, and everything nobody has named. */
    public static final Plant USUAL = new Plant("", 1, 1, .6, 0);
    public static final Plant[] PLANTS = {
            new Plant("flax", 1, 1, .4, 0), new Plant("tea", .5, 1, .5, 0), new Plant("buckwheat", .6, 1, .5, 0), new Plant("tomato", .4, 1, .4, 0), new Plant("cucumber", .5, 1, .3, 0),
            new Plant("cabbage", 1, .6, 1, .15), new Plant("onion", 1, 1, .8, 0), new Plant("herb", 1, 1, .5, 0),
            new Plant("wheat", 1, 1, .7, 0), new Plant("potatoes", 1, 1, .8, 0), new Plant("carrots", 1, 1, .8, 0), new Plant("beetroots", 1, .8, 1, .1), new Plant("sweet_berry_bush", .6, 1, 1, 0),
            new Plant("pumpkin_stem", .4, 1, 1, 0), new Plant("melon_stem", .4, 1, .6, 0)};
    public static Plant plant(String id) { for (Plant p : PLANTS) if (p.id.equals(id)) return p; return USUAL; }
    /**
     * The chance that a plant's turn to grow is taken. {@code base}: the land's own number, as in {@link #air}: where it never freezes the year does not matter;
     * {@code glass}: under a roof and lit, a greenhouse.
     */
    public static double growth(String id, double y, double base, boolean glass) {
        if (base >= .9) return 1;
        double k = plant(id).in(season(y)); if (glass) k = Math.max(k, .7);
        return k;
    }
    private Almanac() { }
}
