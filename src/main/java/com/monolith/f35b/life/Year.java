package com.monolith.f35b.life;

import com.monolith.f35b.os.OsServer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * The year as the game lives it. The clock of the overworld runs slower by day in summer and by night in winter, so the light lasts as long as the season says;
 * in winter rain is snow and still water freezes, in spring both melt; plants grow when their season has come. {@link Almanac} holds the numbers.
 */
public final class Year {
    /** Where in the year the overworld is, 0..1; kept by the server every tick, by a client from its own clock and what the server told it. */
    public static volatile double y = .3;
    public static volatile boolean on, frost;
    public static volatile int seasonDays = 7; public static volatile long shift; public static volatile double swing = .15;
    private static double owed; private static int told = -1, season = -1;

    static void init() { ServerTickEvents.END_SERVER_TICK.register(Year::tick); net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(s -> know(s.registryAccess())); }
    static void loaded() { owed = 0; told = -1; season = -1; on = false; frost = false; }

    /** The same reckoning on both sides. */
    public static double of(long dayTime) { return Almanac.year(Math.floorDiv(dayTime, 24000L), Math.floorMod(dayTime, 24000L) / 24000.0, seasonDays, shift); }
    public static int season() { return Almanac.season(y); }

    static void tick(MinecraftServer s) {
        if (Life.server == null) return;
        Life.Conf c = Life.conf; ServerLevel o = s.overworld(); boolean want = c.enabled && c.seasons;
        if (!want) { if (on) { on = false; frost = false; told = -1; for (ServerPlayer p : s.getPlayerList().getPlayers()) tell(p); } return; }
        long t = o.getDayTime(); seasonDays = c.season_days; shift = Life.st.shift; swing = c.day_swing; on = true;
        y = of(t); frost = c.snow_in_winter && Almanac.frost(y);
        if (c.day_swing > 0 && s.tickRateManager().runsNormally() && Boolean.TRUE.equals(o.getGameRules().get(GameRules.ADVANCE_TIME))) {
            owed += Almanac.clockSpeed(Math.floorMod(t, 24000L), Almanac.dayShare(y, c.day_swing)) - 1; long whole = (long) owed;
            if (whole != 0) { o.setDayTime(t + whole); owed -= whole; }
        }
        int now = Almanac.season(y);
        if (season >= 0 && now != season) {
            for (ServerPlayer p : s.getPlayerList().getPlayers()) p.sendSystemMessage(Component.translatable("life.monolith_f35b.season_" + Almanac.ID[now]));
            if (now == Almanac.WINTER && c.first_snow && c.snow_in_winter && !o.isRaining()) o.setWeatherParameters(0, 5000 + o.getRandom().nextInt(4000), true, false);
        }
        season = now;
        int state = Almanac.step(y) * 2 + (frost ? 1 : 0);
        if (state != told || s.getTickCount() % 1200 == 0) { told = state; for (ServerPlayer p : s.getPlayerList().getPlayers()) tell(p); }
    }
    static void tell(ServerPlayer p) {
        CompoundTag t = new CompoundTag(); t.putBoolean("on", on); t.putBoolean("frost", frost); t.putInt("days", seasonDays); t.putLong("shift", shift); t.putDouble("swing", swing);
        OsServer.tell(p, "year", t);
    }
    /** Another time of the year at once: the owner's command. */
    public static void set(int season, int day) {
        ServerLevel o = Life.server.overworld(); long today = Math.floorDiv(o.getDayTime(), 24000L), n = 4L * Life.conf.season_days, want = (long) season * Life.conf.season_days + Math.max(0, Math.min(Life.conf.season_days - 1, day - 1));
        Life.st.shift = Math.floorMod(want - today, n); Life.dirty = true; told = -1; Year.season = -1;
    }

    // ------------------------------------------------------------------ what the game asks
    /** What a land knows of itself: whether it is a desert, the only kind that has no year. */
    public interface Land { void monolith$desert(boolean on); boolean monolith$desert(); }
    /** Every land of this world is told once; the game of a player has its own copies of them. */
    public static void know(net.minecraft.core.RegistryAccess r) { r.lookup(net.minecraft.core.registries.Registries.BIOME).ifPresent(l -> l.listElements().forEach(h -> { if ((Object) h.value() instanceof Land a) a.monolith$desert(h.key().identifier().getPath().contains("desert")); })); }
    static boolean sand(Biome b) { return (Object) b instanceof Land a && a.monolith$desert(); }
    /** How warm the land is when it has a year: none of them hotter than a warm plain, so that its winter is a winter. */
    static double base(Biome b) { return sand(b) ? b.getBaseTemperature() : Math.min(b.getBaseTemperature(), .95); }
    /** The dry lands, savannas and canyons, have rain too, and in winter snow; their summer stays dry. */
    public static boolean wet() { return on && season() != Almanac.SUMMER; }
    /** Snow instead of rain and ice on still water. */
    public static boolean frosty(float base, boolean sand) { return frost && !sand && base >= .15f; }
    /** The colour of grass or leaves now; the desert keeps its own. */
    public static int tint(int rgb, boolean leaf, boolean sand) { return on && !sand ? Almanac.tint(rgb, leaf, y) : rgb; }
    /** Whether a plant may take its turn to grow. */
    public static boolean grows(ServerLevel l, BlockPos at, BlockState s, RandomSource r) {
        if (!on || !Life.conf.crops_by_season || l.dimension() != Level.OVERWORLD) return true;
        boolean roof = l.getHeight(Heightmap.Types.WORLD_SURFACE, at.getX(), at.getZ()) > at.getY() + 1;
        double k = Almanac.growth(BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), y, sand(l.getBiome(at).value()) ? 2 : .8, roof);
        return k >= 1 || r.nextDouble() < k;
    }
    /** Spring: the snow of the winter goes and the ice opens, one column at a time, where the land itself is a warm one. */
    public static void melt(ServerLevel l, BlockPos column) {
        if (!on || frost || y > .3 || !Life.conf.snow_in_winter || l.dimension() != Level.OVERWORLD) return;
        BlockPos top = l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column), under = top.below(); Biome b = l.getBiome(top).value();
        if (!b.warmEnoughToRain(top, l.getSeaLevel())) return;
        for (BlockPos at : new BlockPos[]{top, under}) {
            BlockState s = l.getBlockState(at);
            if (s.is(Blocks.SNOW)) { int n = s.getValue(SnowLayerBlock.LAYERS); if (n > 2) l.setBlockAndUpdate(at, s.setValue(SnowLayerBlock.LAYERS, n - 2)); else l.removeBlock(at, false); return; }
            if (s.is(Blocks.ICE)) { l.setBlockAndUpdate(at, Blocks.WATER.defaultBlockState()); return; }
        }
    }
    /** The air around a player, in degrees. */
    public static double air(ServerPlayer p) {
        ServerLevel l = p.level(); BlockPos at = p.blockPosition();
        if (l.dimension() == Level.NETHER) return 44; if (l.dimension() == Level.END) return 3;
        Biome b = l.getBiome(at).value(); long t = Math.floorMod(l.getDayTime(), 24000L); double sun = Math.cos(2 * Math.PI * (t - 6000) / 24000.0);
        boolean roof = !l.canSeeSky(at.above()), deep = roof && at.getY() < l.getSeaLevel() - 10, wet = l.isRaining() && b.hasPrecipitation();
        return Almanac.air(base(b), on && l.dimension() == Level.OVERWORLD ? y : .3, at.getY() - l.getSeaLevel(), sun, wet, wet && l.isThundering(), roof, deep);
    }
    /** The same out in the open, for the weather in the pocket computer. */
    public static double degrees(Level l, BlockPos at, boolean rain, boolean storm) {
        if (l.dimension() == Level.NETHER) return 44; if (l.dimension() == Level.END) return 3; long t = Math.floorMod(l.getDayTime(), 24000L);
        return Almanac.air(base(l.getBiome(at).value()), on && l.dimension() == Level.OVERWORLD ? y : .3, at.getY() - l.getSeaLevel(), Math.cos(2 * Math.PI * (t - 6000) / 24000.0), rain, storm, false, false);
    }
    private Year() { }
}
