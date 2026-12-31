package com.monolith.world;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.world.core.Geo;
import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import com.mojang.math.Transformation;
import it.unimi.dsi.fastutil.ints.IntList;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * The turn of the year. From the twentieth of December to the fourteenth of January the first square is dressed for it: a tall fir behind the name, a row of
 * small ones along the way, the figures of the coming year over the letters, snow on every roof, and Father Frost with his granddaughter, who has a present
 * for everybody, once. At midnight by the clock of the owner's choosing the whole server counts the last seconds together, and then there are fireworks over
 * the square and round every player wherever he is, and an aircraft lets chests down on parachutes. When the new year comes to one of the capitals of the
 * map, its own sky lights up. Nothing here needs anything from the player's game: blocks, texts, rockets and sounds are the game's own.
 */
public final class NewYear {
    private NewYear() { }
    private static final int GOLD = 0xF0B04A, WHITE = 0xF4F4F0, GREY = 0xB0B8BC, RED = 0xE8605A, BLUE = 0x6FD0FF, GREEN = 0x4CD08C;
    private static final long SEC = 1000, MIN = 60_000, HOUR = 3_600_000, DAY = 86_400_000;
    private static final Random RND = new Random();

    // ------------------------------------------------------------------ the clock
    /** A trial may live at another hour than the world outside. */
    private static long shift;
    static long now() { return System.currentTimeMillis() + shift; }
    private static ZoneId zone() { try { return ZoneId.of(Conf.now.new_year_zone); } catch (RuntimeException e) { return ZoneId.of("Europe/Moscow"); } }
    /** The year this is about: the coming one before the holiday, the one that has begun after it. */
    static int year() { ZonedDateTime t = Instant.ofEpochMilli(now()).atZone(zone()); return t.getMonthValue() >= 7 ? t.getYear() + 1 : t.getYear(); }
    private static long midnight(ZoneId z) { return ZonedDateTime.of(year(), 1, 1, 0, 0, 0, 0, z).toInstant().toEpochMilli(); }
    static long midnight() { return midnight(zone()); }
    static boolean season() { if (!Conf.now.new_year) return false; long d = now() - midnight(); return d > -12 * DAY && d < 14 * DAY; }
    /** Where the new year comes at another hour: the capitals of the map by the clocks of their real ones. */
    private static final String[][] CLOCKS = {{"cn", "Asia/Shanghai", "в Китай"}, {"ru", "Europe/Moscow", "в Россию"}, {"il", "Asia/Jerusalem", "в Израиль"}, {"ua", "Europe/Kyiv", "в Украину"}, {"de", "Europe/Berlin", "в Германию"}, {"fr", "Europe/Paris", "во Францию"}, {"gb", "Europe/London", "в Британию"}, {"us", "America/New_York", "в США"}};

    // ------------------------------------------------------------------ what has been done, kept in the world's folder
    static final class Book {
        /** By chunk: 1 its part of the decoration stands, 2 snow lies on it. */
        Map<String, Integer> chunks = new HashMap<>();
        /** Who has had his present, and in which year. */
        Map<String, Integer> gifts = new HashMap<>();
        /** What has been shown: "2027" the great show, "2027.cn" that of a capital, "2027+3" the small one three hours after. */
        Set<String> shown = new HashSet<>();
        /** The chests from the sky: x, y, z and until when they lie. */
        List<long[]> crates = new ArrayList<>();
    }
    static Book book = new Book(); private static boolean dirty;
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static Path file(MinecraftServer s) { return State.dir(s).resolve("newyear.json"); }
    private static Site hub; private static int base, back;
    static void load(MinecraftServer s) {
        book = new Book(); dirty = false; plan = null; show = null; plane = null; falling.clear(); told.clear(); shift = 0; words.clear(); bigs.clear(); shells.clear(); strays.clear(); who[0] = who[1] = null;
        try { Path f = file(s); if (Files.isRegularFile(f)) { Book b = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Book.class); if (b != null) { if (b.chunks == null) b.chunks = new HashMap<>(); if (b.gifts == null) b.gifts = new HashMap<>(); if (b.shown == null) b.shown = new HashSet<>(); if (b.crates == null) b.crates = new ArrayList<>(); book = b; } } } catch (Exception e) { System.err.println("[monolith_world] newyear.json: " + e); }
        hub = Planet.get().layout.byId("hub"); if (hub != null) { int[] q = Cmd.arrive(hub); base = q[1] - 2; back = q.length > 3 ? q[3] : 0; }
    }
    static void save(MinecraftServer s) {
        if (!dirty) return; try { Path f = file(s); Files.createDirectories(f.getParent()); Files.writeString(f, GSON.toJson(book), StandardCharsets.UTF_8); dirty = false; } catch (Exception e) { System.err.println("[monolith_world] newyear.json: " + e); }
    }

    // ------------------------------------------------------------------ the decoration, block by block
    private record Put(int x, int y, int z, BlockState s) { }
    /** Chunk by chunk, in the order in which it is set: a pumpkin before the snow under it, or a snowman would come to life. */
    private static Map<Long, List<Put>> plan; private static final Set<BlockPos> BOXES = new HashSet<>(); private static final List<BlockPos> LIGHTS = new ArrayList<>();
    private static void put(int u, int y, int v, BlockState s) { int x = hub.wx(u, v), z = hub.wz(u, v); plan.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> new ArrayList<>()).add(new Put(x, base + y, z, s)); }
    private static void put(int u, int y, int v, Block b) { put(u, y, v, b.defaultBlockState()); }
    private static BlockState leaves() { return Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true); }
    private static int any(int a, int b, int c) { int h = a * 73856093 ^ b * 19349663 ^ c * 83492791; h ^= h >>> 13; h *= 0x5bd1e995; return (h ^ h >>> 15) & 0x7fffffff; }
    private static final String[] FIGURES = {"01110 10001 10001 10001 10001 10001 01110", "00100 01100 00100 00100 00100 00100 01110", "01110 10001 00001 00110 01000 10000 11111", "11110 00001 00001 01110 00001 00001 11110", "00010 00110 01010 10010 11111 00010 00010",
            "11111 10000 11110 00001 00001 10001 01110", "01110 10000 10000 11110 10001 10001 01110", "11111 00001 00010 00100 01000 01000 01000", "01110 10001 10001 01110 10001 10001 01110", "01110 10001 10001 01111 00001 00001 01110"};
    private static final String[] STAR = {"...#...", "...#...", "..###..", "#######", ".#####.", ".##.##.", "##...##"};
    private static final Block[] WRAPS = {Blocks.RED_GLAZED_TERRACOTTA, Blocks.WHITE_GLAZED_TERRACOTTA, Blocks.LIME_GLAZED_TERRACOTTA, Blocks.YELLOW_GLAZED_TERRACOTTA, Blocks.CYAN_GLAZED_TERRACOTTA, Blocks.MAGENTA_GLAZED_TERRACOTTA};

    private static void draw() {
        plan = new HashMap<>(); BOXES.clear(); if (hub == null) return;
        // the year over the name, bright on a black wall like the letters under it, and to be read from both sides
        String y = String.valueOf(year()); int[] at = {-19, -11, 7, 15};
        for (int side = -1; side <= 1; side += 2) for (int u = 5; u <= 21; u++) for (int h = 14; h <= 23; h++) put(side * u, h, 0, h == 23 ? Blocks.RED_CONCRETE : Blocks.BLACK_CONCRETE);
        for (int face = -1; face <= 1; face += 2) for (int n = 0; n < 4; n++) { String[] row = FIGURES[y.charAt(n) - '0'].split(" "); for (int r = 0; r < 7; r++) for (int k = 0; k < 5; k++) if (row[r].charAt(k) == '1') put(face * (at[n] + k), 21 - r, face, (r + k & 1) == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.GOLD_BLOCK); }
        // two tall firs, seen from where one arrives on either side of the wall, and low ones along the way, in the gaps between the stands
        LIGHTS.clear(); for (int side = -1; side <= 1; side += 2) { great(side * 41, -18, 34, 9); small(side * 9, 45, true); small(side * 8, 17, false); small(side * 8, 31, false); small(side * 9, 24, false); }
        for (int side = -1; side <= 1; side += 2) { put(side * 7, 3, 11, face(Blocks.CARVED_PUMPKIN, back + 180)); put(side * 7, 2, 11, Blocks.SNOW_BLOCK); put(side * 7, 1, 11, Blocks.SNOW_BLOCK); }
        // presents at the foot of the tall ones as well
        for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 12; k++) { double a = k * Math.PI * 2 / 12; int u = side * 41 + (int) Math.round(Math.cos(a) * 7.5), v = -18 + (int) Math.round(Math.sin(a) * 7.5); box(u, v, k); if (k % 3 == 0) put(u, 2, v, WRAPS[(k + 2) % WRAPS.length]); }
    }
    private static BlockState face(Block b, float yaw) { return b.defaultBlockState().setValue(net.minecraft.world.level.block.CarvedPumpkinBlock.FACING, net.minecraft.core.Direction.fromYRot(yaw)); }
    private static void box(int u, int v, int k) { put(u, 1, v, WRAPS[Math.floorMod(k, WRAPS.length)]); BOXES.add(new BlockPos(hub.wx(u, v), base + 1, hub.wz(u, v))); }
    /** The tall fir: skirts of branches one over another, two garlands winding up it, balls, and a star. */
    private static void great(int cu, int cv, int high, double wide) {
        for (int y = 1; y < high; y++) for (int d = -1; d <= 1; d++) { put(cu + d, y, cv, Blocks.SPRUCE_LOG); if (d != 0) put(cu, y, cv + d, Blocks.SPRUCE_LOG); }
        for (int y = 4; y <= high; y++) {
            double t = (y - 4) / (double) (high - 4), tier = (y - 4) % 6 / 6.0, r = Math.max(0.6, wide * (1 - t) * 0.84 + 2.3 * (1 - tier) * (1 - 0.65 * t)); int q = (int) Math.ceil(r);
            for (int dv = -q; dv <= q; dv++) for (int du = -q; du <= q; du++) {
                double d = Math.hypot(du, dv); if (d > r || Math.abs(du) + Math.abs(dv) <= 1 && y < high || d < r - 2.4 && (y - 4) % 6 != 0) continue; BlockState s = leaves();
                if (d > r - 1.05) {
                    double a = Math.atan2(dv, du) / (2 * Math.PI) + 0.5; boolean one = false, two = false; for (int n = 0; n < 6; n++) { if ((int) Math.floor(9 * (a + n)) == y - 4) one = true; if ((int) Math.floor(9 * (a + n + 0.5)) == y - 4) two = true; }
                    int h = any(du, y, dv) % 23; if (one || two) s = ((du + dv & 1) == 0 ? one ? Blocks.OCHRE_FROGLIGHT : Blocks.PEARLESCENT_FROGLIGHT : one ? Blocks.GOLD_BLOCK : Blocks.RED_CONCRETE).defaultBlockState(); else if (h == 0) s = Blocks.RED_CONCRETE.defaultBlockState(); else if (h == 1) s = Blocks.GOLD_BLOCK.defaultBlockState(); else if (h == 2) s = Blocks.SEA_LANTERN.defaultBlockState();
                }
                put(cu + du, y, cv + dv, s); if (!s.is(Blocks.SPRUCE_LEAVES)) LIGHTS.add(new BlockPos(hub.wx(cu + du, cv + dv), base + y, hub.wz(cu + du, cv + dv)));
            }
        }
        for (int r = 0; r < 7; r++) for (int k = 0; k < 7; k++) if (STAR[r].charAt(k) == '#') put(cu + k - 3, high + 7 - r, cv, (r + k & 1) == 0 ? Blocks.OCHRE_FROGLIGHT : Blocks.GOLD_BLOCK);
    }
    private static final double[] SMALL = {2.5, 2.1, 1.4, 1.9, 1.4, 1.0, 0.4}, LOW = {1.5, 1.0};
    /** A fir as high as a house, or one as high as a man, with presents round it. */
    private static void small(int cu, int cv, boolean tall) {
        double[] w = tall ? SMALL : LOW; put(cu, 1, cv, Blocks.SPRUCE_LOG);
        for (int i = 0; i < w.length; i++) for (int dv = -2; dv <= 2; dv++) for (int du = -2; du <= 2; du++) {
            double d = Math.hypot(du, dv); if (d > w[i]) continue; int h = any(cu + du, i, cv + dv) % 9; boolean rim = d > w[i] - 1.1;
            put(cu + du, 2 + i, cv + dv, d < 0.5 && i < w.length - 1 ? Blocks.SPRUCE_LOG.defaultBlockState() : rim && h == 0 ? Blocks.OCHRE_FROGLIGHT.defaultBlockState() : rim && h == 1 ? Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState() : rim && h == 2 ? Blocks.RED_CONCRETE.defaultBlockState() : leaves());
        }
        put(cu, 2 + w.length, cv, Blocks.OCHRE_FROGLIGHT); int k = any(cu, 1, cv);
        box(cu + 2, cv + 1, k); box(cu - 2, cv, k + 1); if (tall) box(cu, cv + 2, k + 2); box(cu + 1, cv - 2, k + 3);
    }

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static long looked;
    /** One chunk of the town after another, as they are loaded: dressed while the holiday lasts, as it was when it is over. */
    private static void dress(ServerLevel l, boolean on) {
        if (hub == null || !on && book.chunks.isEmpty()) return; if (plan == null) draw();
        int r = Math.max(hub.hu, hub.hv), n = 2 * (r >> 4) + 1, x0 = (hub.x - r) >> 4, z0 = (hub.z - r) >> 4;
        for (int tries = 0; tries < 24; tries++) {
            int k = (int) (looked++ % ((long) (n + 1) * (n + 1))), cx = x0 + k % (n + 1), cz = z0 + k / (n + 1); String key = cx + " " + cz; int has = book.chunks.getOrDefault(key, 0); if (on ? has == 3 : has == 0) continue;
            if (on && !plan.containsKey(ChunkPos.asLong(cx, cz)) && !town(cx, cz) || !Mend.ready(l, cx, cz)) continue;
            if (on) { if ((has & 1) == 0) for (Put p : plan.getOrDefault(ChunkPos.asLong(cx, cz), List.of())) { BlockPos at = new BlockPos(p.x, p.y, p.z); BlockState was = l.getBlockState(at); if (was.isAir() || was.is(Blocks.SNOW)) l.setBlock(at, p.s, FLAGS); } snow(l, cx, cz, true); book.chunks.put(key, 3); }
            else {
                for (Put p : plan.getOrDefault(ChunkPos.asLong(cx, cz), List.of())) { BlockPos at = new BlockPos(p.x, p.y, p.z); if (!l.getBlockState(at).is(p.s.getBlock())) continue; l.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS); if (l.getBlockState(at.above()).is(Blocks.SNOW)) l.setBlock(at.above(), Blocks.AIR.defaultBlockState(), FLAGS); }
                snow(l, cx, cz, false); book.chunks.remove(key); if (book.chunks.isEmpty()) plan = null;
            }
            dirty = true; return;
        }
    }
    private static boolean town(int cx, int cz) { for (int k = 0; k < 4; k++) if (hub.holds((cx << 4) + (k & 1) * 15, (cz << 4) + (k >> 1) * 15)) return true; return false; }
    /** What the town keeps clear: the ways over the square with the platform, and every street. */
    private static boolean bare(ServerLevel l, BlockPos at) {
        int u = hub.lu(Geo.delta(hub.x, at.getX()), Geo.delta(hub.z, at.getZ())), v = hub.lv(Geo.delta(hub.x, at.getX()), Geo.delta(hub.z, at.getZ())), a = Math.abs(u), b = Math.abs(v); if (a <= 8 && v >= 28 && v <= 43) return true; if (at.getY() != base + 1) return false;
        if (a <= 51 && b <= 51) { double q = Math.hypot(u, v); return a <= 5 && b > 9 || b <= 5 && a > 26 || q >= 29 && q < 30.6; }
        String k = BuiltInRegistries.BLOCK.getKey(l.getBlockState(at.below()).getBlock()).getPath(); return k.startsWith("asphalt") || k.equals("cyan_terracotta") || k.equals("gray_concrete") || k.equals("white_concrete") || k.equals("yellow_concrete");
    }
    /** A thin cover on whatever in the town has a whole top: lamps melt it away about themselves, as they do. */
    private static void snow(ServerLevel l, int cx, int cz, boolean on) {
        BlockState white = Blocks.SNOW.defaultBlockState();
        for (int k = 0; k < 256; k++) {
            int x = (cx << 4) + (k & 15), z = (cz << 4) + (k >> 4); if (!hub.holds(x, z)) continue; BlockPos at = new BlockPos(x, l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z); BlockState s = l.getBlockState(at);
            if (on) { if (s.isAir() && !bare(l, at) && l.getBlockState(at.below()).isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP) && white.canSurvive(l, at)) l.setBlock(at, white, FLAGS); } else if (s.is(Blocks.SNOW)) l.setBlock(at, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    // ------------------------------------------------------------------ who stands on the square, and what is written over it
    private static final String CLOCK = "mw_ny_clock", FROST = "mw_ny_frost", MAIDEN = "mw_ny_maiden", CALL = "mw_ny_call";
    private static final Map<String, Integer> gone = new HashMap<>();
    private static double wx(double u, double v) { return hub.x + 0.5 + switch (hub.rot) { case 0 -> u; case 1 -> -v; case 2 -> -u; default -> v; }; }
    private static double wz(double u, double v) { return hub.z + 0.5 + switch (hub.rot) { case 0 -> v; case 1 -> u; case 2 -> -v; default -> -u; }; }
    private static boolean near(ServerLevel l, double u, double v, double r) { double x = wx(u, v), z = wz(u, v); for (ServerPlayer p : l.players()) if (Geo.dist((int) x, (int) z, p.getX(), p.getZ()) < r) return true; return false; }
    /** The one that stands there under this name; more of them are taken away; null when it has not been there twice running. */
    private static Entity one(ServerLevel l, String tag, double x, double y, double z) {
        Entity a = null; for (Entity e : l.getEntities((Entity) null, new AABB(x - 6, y - 14, z - 6, x + 6, y + 14, z + 6), q -> q.getTags().contains(tag))) { if (a == null) a = e; else e.discard(); } if (a != null) gone.remove(tag); return a;
    }
    private static boolean missing(String tag) { return gone.merge(tag, 1, Integer::sum) >= 3; }
    private static final double[][] AT = {{-6.2, 24}, {6.2, 24}}; private static final Entity[] who = new Entity[2]; private static final float[] turned = new float[2];
    /** What clothes of leather do not have, in blocks of a man's size: of what, where it begins (left, up, forward), how large. The staff comes last and has its own light. */
    private static final Object[][][] TRIM = {
            {{"white_wool", -0.2, 1.17, 0.16, 0.4, 0.33, 0.18}, {"white_wool", -0.13, 1.0, 0.15, 0.26, 0.18, 0.15}, {"white_wool", -0.16, 1.555, 0.22, 0.32, 0.055, 0.13}, {"white_wool", -0.33, 1.745, -0.33, 0.66, 0.1, 0.66}, {"red_wool", -0.28, 1.845, -0.28, 0.56, 0.1, 0.56}, {"white_concrete", -0.42, 0.0, 0.17, 0.055, 2.2, 0.055}, {"sea_lantern", -0.485, 2.2, 0.105, 0.185, 0.185, 0.185}},
            {{"white_wool", -0.33, 1.745, -0.33, 0.66, 0.1, 0.66}, {"light_blue_wool", -0.28, 1.845, -0.28, 0.56, 0.14, 0.56}, {"white_wool", -0.17, 1.985, -0.17, 0.34, 0.07, 0.34}}};
    private static List<Entity> trim(ServerLevel l, int i) { double x = wx(AT[i][0], AT[i][1]), z = wz(AT[i][0], AT[i][1]); String t = i == 0 ? FROST : MAIDEN; return l.getEntities((Entity) null, new AABB(x - 3, base - 2, z - 3, x + 3, base + 6, z + 3), q -> q.getTags().contains(t + "_t")); }
    private static void people(MinecraftServer s, ServerLevel l, boolean on) {
        if (hub == null || !near(l, 0, 20, 90) || !l.isLoaded(BlockPos.containing(wx(0, 20), base, wz(0, 20)))) return;
        for (int i = 0; i < 2; i++) {
            String tag = i == 0 ? FROST : MAIDEN; double x = wx(AT[i][0], AT[i][1]), z = wz(AT[i][0], AT[i][1]), k = i == 0 ? 1.3 : 1; Entity e = one(l, tag, x, base + 1, z); List<Entity> t = trim(l, i); if (!on) { if (e != null) e.discard(); for (Entity q : t) q.discard(); who[i] = null; continue; }
            float yaw = back + 180 + (i == 0 ? -22 : 22); who[i] = e;
            if (e == null) { if (missing(tag)) { gone.remove(tag); int c = i == 0 ? 0xB3222C : 0x7FC8F0; String edge = ",\"minecraft:trim\":{pattern:\"minecraft:coast\",material:\"minecraft:quartz\"}"; StringBuilder q = new StringBuilder(); for (String[] w : new String[][]{{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) q.append(w[0]).append(":{id:\"minecraft:leather_").append(w[1]).append("\",count:1,components:{\"minecraft:dyed_color\":").append(c).append(edge).append("}},"); q.append("offhand:{id:\"minecraft:").append(i == 0 ? "firework_rocket" : "snowball").append("\",count:1}");
                Brain.run(s, l, String.format(Locale.ROOT, "summon minecraft:mannequin %.2f %d %.2f ", x, base + 1, z) + "{Rotation:[" + yaw + "f,0f],Invulnerable:1b,immovable:1b,PersistenceRequired:1b,CustomName:\"" + (i == 0 ? "Дед Мороз" : "Снегурочка") + "\",CustomNameVisible:1b,description:\"ПКМ: подарок\",Tags:[\"mw\",\"mw_ny\",\"" + tag + "\"],attributes:[{id:\"minecraft:scale\",base:" + k + "d}],profile:{texture:\"minecraft:entity/player/" + (i == 0 ? "wide/ari" : "slim/sunny") + "\"},equipment:{" + q + "}}"); turned[i] = yaw; }
                continue; }
            if (t.size() != TRIM[i].length) { for (Entity q : t) q.discard(); if (!missing(tag + "_t")) continue; gone.remove(tag + "_t");
                for (Object[] w : TRIM[i]) { double[] d = new double[6]; for (int n = 0; n < 6; n++) d[n] = (Double) w[n + 1] * k; Brain.run(s, l, String.format(Locale.ROOT, "summon minecraft:block_display %.2f %d %.2f {Tags:[\"mw\",\"mw_ny\",\"%s_t\"],Rotation:[%.1ff,0f],teleport_duration:4,%sblock_state:{Name:\"minecraft:%s\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[%.3ff,%.3ff,%.3ff],scale:[%.3ff,%.3ff,%.3ff]}}", x, base + 1, z, tag, turned[i], w[0].equals("sea_lantern") ? "brightness:{sky:15,block:15}," : "", w[0], d[0], d[1], d[2], d[3], d[4], d[5])); }
            } else gone.remove(tag + "_t");
        }
        text(l, on, CLOCK, wx(0, 2.3), base + 24.5, wz(0, 2.3), back + 180, 8f, sign());
        text(l, on, CALL, wx(AT[0][0], AT[0][1]), base + 4.9, wz(AT[0][0], AT[0][1]), Float.NaN, 1f, Component.literal("ПОДАРОК КАЖДОМУ\n").withColor(GOLD).append(Component.literal("нажми на меня или на коробку").withColor(WHITE)));
    }
    /** They look at whoever comes up to them, all of a piece. */
    private static void turn(ServerLevel l) {
        for (int i = 0; i < 2; i++) { Entity e = who[i]; if (e == null || e.isRemoved()) continue; ServerPlayer p = (ServerPlayer) l.getNearestPlayer(e.getX(), e.getY(), e.getZ(), 9, false); float yaw = p == null ? back + 180 + (i == 0 ? -22 : 22) : (float) Math.toDegrees(Math.atan2(-(p.getX() - e.getX()), p.getZ() - e.getZ())), d = net.minecraft.util.Mth.wrapDegrees(yaw - turned[i]);
            if (Math.abs(d) < 3) continue; float to = net.minecraft.util.Mth.wrapDegrees(turned[i] + Math.max(-24, Math.min(24, d))); turned[i] = to; e.setYRot(to); e.setXRot(0); e.setYHeadRot(to); e.setYBodyRot(to); for (Entity q : trim(l, i)) q.setYRot(to); }
    }
    private static final Map<String, String> SHOWN = new HashMap<>();
    /** Words in the air. Without a way to look they turn to whoever reads them. */
    private static void text(ServerLevel l, boolean on, String tag, double x, double y, double z, float yaw, float size, Component c) {
        Entity e = one(l, tag, x, y, z); if (!on) { if (e != null) e.discard(); return; } Display.TextDisplay t = e instanceof Display.TextDisplay d ? d : null; boolean fresh = t == null;
        if (fresh) { if (!missing(tag)) return; gone.remove(tag); t = EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (t == null) return; t.addTag("mw"); t.addTag("mw_ny"); t.addTag(tag); t.setPos(x, y, z); boolean turns = Float.isNaN(yaw); if (!turns) t.setYRot(yaw); t.setBillboardConstraints(turns ? Display.BillboardConstraints.CENTER : Display.BillboardConstraints.FIXED); t.setLineWidth(2000); t.setBackgroundColor(0); t.setFlags((byte) 1); t.setBrightnessOverride(Brightness.FULL_BRIGHT); t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf())); }
        String now = c.getString(); if (fresh || !now.equals(SHOWN.get(tag))) { t.setText(c); SHOWN.put(tag, now); } if (fresh) l.addFreshEntity(t);
    }
    private static Component sign() {
        long left = midnight() - now(); if (left <= 0) return Component.literal("С НОВЫМ ГОДОМ!").withColor(GOLD); long s = (left + 999) / 1000;
        return Component.literal("ДО НОВОГО ГОДА\n").withColor(WHITE).append(Component.literal(s >= 172800 ? s / 86400 + " дн" : String.format("%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)).withColor(GOLD));
    }

    // ------------------------------------------------------------------ the presents
    static void init() {
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> { if (hand != InteractionHand.MAIN_HAND || !(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl) || !BOXES.contains(hit.getBlockPos()) || !WorldMod.on(sl) || !season() || p.isSpectator()) return InteractionResult.PASS; if (!l.getBlockState(hit.getBlockPos()).is(net.minecraft.tags.BlockTags.TERRACOTTA) && !glazed(l.getBlockState(hit.getBlockPos()))) return InteractionResult.PASS; gift(sp); return InteractionResult.SUCCESS; });
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> { if (!(p instanceof ServerPlayer sp) || !(l instanceof ServerLevel sl) || !(e.getTags().contains(FROST) || e.getTags().contains(MAIDEN))) return InteractionResult.PASS; if (hand == InteractionHand.MAIN_HAND && season()) { sl.playSound(null, e.blockPosition(), SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 1f, 0.7f); gift(sp); } return InteractionResult.SUCCESS; });
        // the sky is full of rockets: none of them hurts anybody while they fly for the holiday
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((who, src, much) -> !src.is(DamageTypes.FIREWORKS) || show == null && (src.getDirectEntity() == null || !src.getDirectEntity().getTags().contains("mw_ny")));
        ServerPlayConnectionEvents.JOIN.register((h, out, s) -> joined.put(h.player.getUUID(), s.getTickCount() + 120));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e.getTags().contains("mw_ny") && !(e instanceof FireworkRocketEntity)) strays.add(e); });
    }
    /** What a server that stopped in the middle of the show has left in the saved land: an aircraft nobody leads, a chest that hangs in the air, letters in the sky. Looked at once, a while after it has come. */
    private static final List<Entity> strays = new ArrayList<>();
    private static void sweep() {
        for (Entity e : List.copyOf(strays)) {
            var t = e.getTags(); boolean known = e.isRemoved() || plane != null && (plane.e == e || plane.lamps.contains(e)); for (String k : new String[]{CLOCK, CALL, FROST, MAIDEN, FROST + "_t", MAIDEN + "_t"}) known |= t.contains(k); for (Fall f : falling) known |= f.e == e || f.e == e.getVehicle(); for (Word w : words) known |= w.e == e;
            if (!known) { System.out.println("[monolith_world] new year: something left of a show that was cut short is taken away, " + BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())); e.discard(); }
        }
        strays.clear();
    }
    private static boolean glazed(BlockState s) { for (Block b : WRAPS) if (s.is(b)) return true; return false; }
    private static final Map<java.util.UUID, Integer> joined = new HashMap<>(); private static final Map<java.util.UUID, Long> asked = new HashMap<>();
    /** His present, once a year: money of the MONOLITH mod, and what the owner has put on the list. */
    static void gift(ServerPlayer p) {
        long t = System.currentTimeMillis(); Long was = asked.put(p.getUUID(), t); if (was != null && t - was < 700) return; String id = p.getStringUUID();
        if (Integer.valueOf(year()).equals(book.gifts.get(id))) { p.sendSystemMessage(Component.literal("Свой подарок ты уже забрал. С праздником!").withColor(GREY)); return; }
        book.gifts.put(id, year()); dirty = true; ServerLevel l = (ServerLevel) p.level(); int n = 0;
        for (String line : Conf.now.new_year_gifts) { String[] w = line.trim().split("\\s+"); Identifier k = Identifier.tryParse(w[0]); var it = k == null ? null : BuiltInRegistries.ITEM.getOptional(k).orElse(null); if (it == null || it == Items.AIR) continue; int many = 1; try { if (w.length > 1) many = Math.max(1, Math.min(64, Integer.parseInt(w[1]))); } catch (NumberFormatException e) { many = 1; } ItemStack st = it == Items.FIREWORK_ROCKET ? rocket(many, 2) : new ItemStack(it, many); if (!p.getInventory().add(st)) p.drop(st, false); n++; }
        if (Brain.ARSENAL && Conf.now.new_year_money > 0) Brain.run(l.getServer(), l, "monolith money give " + p.getGameProfile().name() + " " + Conf.now.new_year_money);
        p.sendSystemMessage(Component.literal("С Новым " + year() + " годом! ").withColor(GOLD).append(Component.literal("Твой подарок" + (Brain.ARSENAL && Conf.now.new_year_money > 0 ? ": " + Conf.now.new_year_money + " кр и вещи в рюкзаке" : " в рюкзаке") + ". Ракеты запускай куда хочешь.").withColor(WHITE)));
        l.playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1f, 1.2f); l.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 1.2, p.getZ(), 40, 0.5, 0.7, 0.5, 0.12);
        System.out.println("[monolith_world] new year: a present for " + p.getGameProfile().name() + ", " + n + " things");
    }

    // ------------------------------------------------------------------ rockets
    private static final int[][] HUES = {{0xFFC83D, 0xFFF3C0}, {0xE8302A, 0xFFFFFF}, {0x3A7BFF, 0xFFFFFF}, {0x3FD96B, 0xFFC83D}, {0xB04CFF, 0xFF8AD8}, {0x35E0E0, 0xFFFFFF}, {0xFF7A1A, 0xFFC83D}, {0xFFFFFF, 0xC8E4FF}};
    static ItemStack rocket(int n, int flight) {
        int[] h = HUES[RND.nextInt(HUES.length)], g = HUES[RND.nextInt(HUES.length)]; FireworkExplosion.Shape[] all = {FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.LARGE_BALL, FireworkExplosion.Shape.BURST, FireworkExplosion.Shape.STAR}; FireworkExplosion.Shape sh = all[RND.nextInt(all.length)];
        List<FireworkExplosion> e = new ArrayList<>(); e.add(new FireworkExplosion(sh, IntList.of(h[0], h[1]), IntList.of(h[1]), RND.nextInt(3) > 0, RND.nextInt(3) > 0)); if (RND.nextInt(3) == 0) e.add(new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL, IntList.of(g[0]), IntList.of(g[1]), false, true));
        ItemStack s = new ItemStack(Items.FIREWORK_ROCKET, n); s.set(DataComponents.FIREWORKS, new Fireworks(flight, e)); return s;
    }
    /** One burst of one kind: a salvo is all of a piece. */
    private static ItemStack shell(int flight, FireworkExplosion... e) { ItemStack s = new ItemStack(Items.FIREWORK_ROCKET); s.set(DataComponents.FIREWORKS, new Fireworks(flight, List.of(e))); return s; }
    private static FireworkExplosion burst(FireworkExplosion.Shape shape, int[] hue, boolean trail, boolean twinkle) { return new FireworkExplosion(shape, IntList.of(hue[0], hue[1]), IntList.of(hue[1]), trail, twinkle); }
    static int fired;

    // ------------------------------------------------------------------ the show
    /** Where the sky is lit and for whom: before the wall of the square (1), over a capital (2), or before a player wherever he is (0); f is the way one looks there. */
    private record Seat(double x, double y, double z, int kind, double fx, double fz) { }
    /** One rocket to come: when, so far to the right and so far ahead; leaning so many degrees, or straight up. */
    private record Shot(int at, Seat s, double right, double ahead, double lean, ItemStack what) { }
    private static final class Show { int n, length, next, big = 14, turn; boolean great; List<Site> over = new ArrayList<>(); List<Seat> seats = new ArrayList<>(); List<Shot> shots = new ArrayList<>(); List<Object[]> words = new ArrayList<>(); }
    private static final class Word { Display.TextDisplay e; int n; float size; }
    private static final List<Word> words = new ArrayList<>();
    private static Show show;
    static boolean on() { return show != null; }
    static void begin(MinecraftServer s, boolean great, int seconds, List<Site> over) {
        Show w = new Show(); w.great = great; w.length = Math.max(20, seconds) * 20; w.over.addAll(over); show = w; System.out.println("[monolith_world] new year: a show of " + seconds + " s" + (great ? ", the great one" : "") + (over.isEmpty() ? "" : " over " + over.get(0).name));
        // what is written in the sky: the year, everybody who is there by his name, and a wish
        String y = String.valueOf(year()); if (!great) w.words.add(new Object[]{60, over.isEmpty() ? y : over.get(0).name.toUpperCase(Locale.ROOT) + "\n" + y, GOLD});
        else { List<Object[]> q = new ArrayList<>(); q.add(new Object[]{0, y, GOLD}); List<ServerPlayer> all = new ArrayList<>(s.getPlayerList().getPlayers()); java.util.Collections.shuffle(all, RND); for (int i = 0; i < Math.min(12, all.size()); i++) q.add(new Object[]{0, "С НОВЫМ ГОДОМ,\n" + all.get(i).getGameProfile().name() + "!", WHITE}); q.add(new Object[]{0, "МОНОЛИТ", RED}); q.add(new Object[]{0, "МИРНОГО\nНЕБА", BLUE}); q.add(new Object[]{0, y, GOLD});
            int last = w.length - 330, gap = Math.max(170, Math.min(620, (last - 70) / Math.max(1, q.size()))), t = 70; for (Object[] o : q) { if (t > last - 150) break; o[0] = t; w.words.add(o); t += gap; } w.words.add(new Object[]{last, "С НОВЫМ\nГОДОМ!", GOLD}); }
        if (great) { for (ServerPlayer p : s.getPlayerList().getPlayers()) { title(p, "С НОВЫМ ГОДОМ!", "MONOLITH ARSENAL, " + year(), GOLD, 10, 60, 20); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE), SoundSource.MASTER, p.getX(), p.getY(), p.getZ(), 1.4f, 1f, RND.nextLong())); } Events.all(s, "С Новым " + year() + " годом! Пусть небо горит только салютом.", GOLD); }
    }
    static void stop() { show = null; }
    private static void title(ServerPlayer p, String big, String under, int colour, int in, int stay, int out) { p.connection.send(new ClientboundSetTitlesAnimationPacket(in, stay, out)); p.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal(under).withColor(WHITE))); p.connection.send(new ClientboundSetTitleTextPacket(Component.literal(big).withColor(colour))); }
    private static void sound(ServerPlayer p, SoundEvent e, float loud, float pitch) { p.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(e), SoundSource.MASTER, p.getX(), p.getY(), p.getZ(), loud, pitch, RND.nextLong())); }

    private static void play(MinecraftServer s, ServerLevel l) {
        spell(); shells(l); Show w = show; if (w == null) return; int n = w.n++;
        if (n % 40 == 0) {
            // over the square if anybody is in the town, over the capitals whose hour it is, and before every other player or knot of players
            w.seats.clear(); if (hub != null && near(l, 0, 0, 170)) w.seats.add(new Seat(wx(0, 0), base, wz(0, 0), 1, wx(0, -1) - wx(0, 0), wz(0, -1) - wz(0, 0)));
            for (Site c : w.over) for (ServerPlayer p : l.players()) if (Geo.dist(c.x, c.z, p.getX(), p.getZ()) < 260) { w.seats.add(new Seat(c.x, Planet.get().ground(c.x, c.z), c.z, 2, 0, 1)); break; }
            for (ServerPlayer p : l.players()) { if (p.isSpectator() && !w.seats.isEmpty()) continue; boolean seen = false; for (Seat q : w.seats) if (Geo.dist((int) q.x, (int) q.z, p.getX(), p.getZ()) < (q.kind == 0 ? 60 : 150)) seen = true; if (!seen && w.seats.size() < 40) { double a = Math.toRadians(p.getYRot()); w.seats.add(new Seat(p.getX(), p.getY(), p.getZ(), 0, -Math.sin(a), Math.cos(a))); } }
        }
        boolean end = w.great && w.length - n < 500;
        if (n >= w.next && n < w.length - 30) { w.next = n + (end ? 17 : w.great ? 34 + RND.nextInt(10) : 46); for (Seat q : w.seats) salvo(w, q, n, end); }
        if (n >= w.big && n < w.length - 80) { w.big = n + (end ? 20 : w.great ? 40 + RND.nextInt(14) : 60); int k = PLAY[w.turn++ % PLAY.length]; boolean read = false; for (Word o : words) read |= o.n < 70; for (Object[] o : w.words) read |= (Integer) o[0] - n < 60;                       // letters are read in the middle: what is drawn meanwhile opens beside them
            for (Seat q : w.seats) lift(l, q, k, read ? (RND.nextBoolean() ? 1 : -1) * (0.46 + 0.2 * RND.nextDouble()) : (RND.nextDouble() * 2 - 1) * 0.6); }
        if (w.great && n == w.length - 76) for (Seat q : w.seats) for (int k = -2; k <= 2; k++) lift(l, q, k == 0 ? 0 : 2 + k & 3, k * 0.5);                 // and at the very end five at once
        for (var it = w.shots.iterator(); it.hasNext(); ) { Shot q = it.next(); if (q.at > n) continue; it.remove(); launch(l, q); }
        for (var it = w.words.iterator(); it.hasNext(); ) { Object[] o = it.next(); if ((Integer) o[0] > n) continue; it.remove(); for (Seat q : w.seats) word(l, q, (String) o[1], (Integer) o[2]); }
        if (w.great && n == 460 && Conf.now.new_year_crates > 0) { drop(s, l); for (Seat q : w.seats) if (q.kind == 0) lone(l, new double[]{q.x, q.z}); }
        if (n >= w.length) { show = null; if (w.great) Events.all(s, "Подарок у Деда Мороза на площади Мирного ждёт каждого до 14 января.", GREEN); }
    }
    /** Six figures of rockets, one after another by chance: pairs, a fan out of one point, a wave that runs across, a crown, a heavy shell, and stars on either side. */
    private static void salvo(Show w, Seat s, int n, boolean end) {
        int[] h = HUES[RND.nextInt(HUES.length)], g = HUES[RND.nextInt(HUES.length)]; double near = s.kind == 1 ? 8 : s.kind == 2 ? -30 : 26, deep = s.kind == 1 ? 26 : s.kind == 2 ? 60 : 24, wide = s.kind == 1 ? 46 : 36; var ball = FireworkExplosion.Shape.LARGE_BALL; var bead = FireworkExplosion.Shape.SMALL_BALL; var star = FireworkExplosion.Shape.STAR; var spray = FireworkExplosion.Shape.BURST; List<Shot> o = w.shots;
        switch (RND.nextInt(6)) {
            case 0 -> { double a = wide * (0.3 + 0.6 * RND.nextDouble()), f = near + RND.nextDouble() * deep; ItemStack q = shell(3, burst(star, h, false, true)), v = shell(3, burst(spray, g, true, false)); for (int side = -1; side <= 1; side += 2) { o.add(new Shot(n, s, side * a, f, Double.NaN, q.copy())); o.add(new Shot(n + 7, s, side * a * 0.45, f, Double.NaN, v.copy())); } }
            case 1 -> { for (int k = -3; k <= 3; k++) o.add(new Shot(n + Math.abs(k) * 2, s, 0, near + 4, k * 14, shell(1, burst(k % 2 == 0 ? bead : spray, k % 2 == 0 ? h : g, k % 2 != 0, true)))); }
            case 2 -> { int way = RND.nextBoolean() ? 1 : -1; for (int k = 0; k < 8; k++) o.add(new Shot(n + k * 3, s, way * wide * (k / 3.5 - 1), near + 6, Double.NaN, shell(3, burst(k % 2 == 0 ? bead : star, k % 2 == 0 ? h : g, false, true)))); }
            case 3 -> { for (int k = 0; k < 8; k++) { double a = k * Math.PI / 4; o.add(new Shot(n, s, Math.cos(a) * 21, near + 12 + Math.sin(a) * 12, Double.NaN, shell(3, burst(bead, k % 2 == 0 ? h : g, false, true)))); } o.add(new Shot(n + 9, s, 0, near + 12, Double.NaN, shell(3, burst(ball, h, false, true)))); }
            case 4 -> { ItemStack q = shell(3, burst(ball, h, true, false), burst(bead, g, false, true)); o.add(new Shot(n, s, (RND.nextDouble() * 2 - 1) * wide * 0.7, near + RND.nextDouble() * deep, Double.NaN, q)); }
            default -> { for (int side = -1; side <= 1; side += 2) for (int k = 0; k < 3; k++) o.add(new Shot(n + k * 5, s, side * (12 + k * 12), near + 5, Double.NaN, shell(3, burst(star, k % 2 == 0 ? h : g, false, true)))); }
        }
        if (end && RND.nextBoolean()) o.add(new Shot(n + 5, s, (RND.nextDouble() * 2 - 1) * wide, near + RND.nextDouble() * deep, Double.NaN, shell(3, burst(ball, g, false, true))));
    }
    // the great shells: made of squares of light that are nowhere but on the eyes of those who are near, each told where to fly, so they are three times as large as the game's own and may draw something
    private static final int[] PLAY = {0, 2, 4, 1, 3, 6, 0, 5, 2, 1, 3};
    private record Big(FireworkRocketEntity r, Seat s, int figure, int[] one, int[] two) { }
    private static final class Shell { int n, figure; List<Display.TextDisplay> e = new ArrayList<>(); List<double[]> at = new ArrayList<>(); List<ServerPlayer> to; }
    private static final List<Big> bigs = new ArrayList<>(); private static final List<Shell> shells = new ArrayList<>();
    static int opened;
    private static void lift(ServerLevel l, Seat s, int figure, double side) {
        int[] h = HUES[RND.nextInt(HUES.length)], g = HUES[RND.nextInt(HUES.length)]; if (g == h) g = HUES[7]; if (figure == 3) h = HUES[0];
        double near = s.kind == 1 ? 6 : s.kind == 2 ? -20 : 34, deep = s.kind == 1 ? 18 : s.kind == 2 ? 40 : 18, wide = s.kind == 1 ? 46 : 38; FireworkRocketEntity r = launch(l, new Shot(0, s, side * wide, near + RND.nextDouble() * deep, Double.NaN, shell(3, burst(FireworkExplosion.Shape.SMALL_BALL, h, false, true)))); if (r != null) bigs.add(new Big(r, s, figure, h, g));
    }
    private static void send(List<ServerPlayer> to, List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> q) { if (q.isEmpty()) return; var b = new net.minecraft.network.protocol.game.ClientboundBundlePacket(q); for (ServerPlayer p : to) if (!p.hasDisconnected()) p.connection.send(b); }
    private static void shells(ServerLevel l) {
        for (var it = bigs.iterator(); it.hasNext(); ) { Big b = it.next(); if (!b.r.isRemoved()) continue; it.remove(); open(l, b); }
        for (var it = shells.iterator(); it.hasNext(); ) {
            Shell q = it.next(); int n = q.n++; boolean drawn = q.figure >= 4; int fade = drawn ? 40 : 10, end = drawn ? 56 : 38; if (n != 2 && n != fade && n < end) continue; List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> out = new ArrayList<>();
            if (n >= end) { int[] ids = new int[q.e.size()]; for (int i = 0; i < ids.length; i++) ids[i] = q.e.get(i).getId(); out.add(new net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket(ids)); send(q.to, out); it.remove(); continue; }
            // flying out, or, later, sinking and going out
            for (int i = 0; i < q.e.size(); i++) { var t = q.e.get(i); double[] p = q.at.get(i); boolean last = n == fade; double k = last ? drawn ? 1.03 : 1.05 : drawn ? 1 : 0.88, drop = last ? drawn ? 1.5 : 3.6 : 0; float size = last ? drawn ? 1.8f : 1.2f : drawn ? 4.1f : 4.2f; t.setTransformationInterpolationDelay(-1); t.setTransformationInterpolationDuration(last ? end - fade : 8);
                if (last) t.setBackgroundColor((i % 4 == 0 ? 0xFFFFFF : (int) p[3]) & 0xFFFFFF | 0x14000000); set(t, p[0] * k, p[1] * k - drop, p[2] * k, size); out.add(new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(t.getId(), t.getEntityData().getNonDefaultValues())); }
            send(q.to, out);
        }
    }
    private static void set(Display.TextDisplay t, double x, double y, double z, float size) { t.setTransformation(new Transformation(new Vector3f((float) x, (float) y, (float) z), new Quaternionf(), new Vector3f(size, size, size), new Quaternionf())); }
    private static void open(ServerLevel l, Big b) {
        double cx = b.r.getX(), cy = b.r.getY(), cz = b.r.getZ(); Shell q = new Shell(); q.figure = b.figure; q.to = new ArrayList<>(); for (ServerPlayer p : l.players()) if (Geo.dist((int) cx, (int) cz, p.getX(), p.getZ()) < 230) q.to.add(p); if (q.to.isEmpty()) return; opened++;
        List<net.minecraft.network.protocol.Packet<? super net.minecraft.network.protocol.game.ClientGamePacketListener>> out = new ArrayList<>();
        for (double[] p : figure(b.figure, b.one, b.two)) {
            Display.TextDisplay t = EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (t == null) return; t.setPos(cx, cy, cz); t.setBillboardConstraints(Display.BillboardConstraints.CENTER); t.setText(Component.literal("  ")); t.setBackgroundColor(0xFF000000 | (int) p[3]); t.setBrightnessOverride(Brightness.FULL_BRIGHT); t.setViewRange(8f); set(t, p[0] * 0.07, p[1] * 0.07, p[2] * 0.07, 1.2f);
            q.e.add(t); q.at.add(p); out.add(new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(t, 0, t.blockPosition())); out.add(new net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket(t.getId(), t.getEntityData().getNonDefaultValues()));
        }
        send(q.to, out); shells.add(q); l.playSound(null, cx, cy, cz, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.MASTER, 7f, 0.6f + RND.nextFloat() * 0.15f);
    }
    private static void ball(List<double[]> o, int n, double r0, double r1, int[] hue) { double turn = RND.nextDouble() * 6; for (int i = 0; i < n; i++) { double y = 1 - 2 * (i + 0.5) / n, k = Math.sqrt(1 - y * y), a = i * 2.399963 + turn, r = r0 + RND.nextDouble() * (r1 - r0); o.add(new double[]{Math.cos(a) * k * r, y * r, Math.sin(a) * k * r, hue[i % 4 == 3 ? 1 : 0]}); } }
    private static void line(List<double[]> o, double[] q, double size, double gap, int colour) { for (int i = 0; i + 3 < q.length; i += 2) { double dx = q[i + 2] - q[i], dy = q[i + 3] - q[i + 1]; int n = Math.max(1, (int) Math.round(Math.hypot(dx, dy) * size / gap)); for (int k = 0; k < n; k++) o.add(new double[]{(q[i] + dx * k / n) * size, (q[i + 1] + dy * k / n) * size, 0, colour}); } }
    private static final double[] FIR = {0, 22, 6, 12, 3, 12, 10, 1, 5, 1, 14, -12, 2, -12, 2, -18, -2, -18, -2, -12, -14, -12, -5, 1, -10, 1, -3, 12, -6, 12, 0, 22};
    /** Where the sparks go: to the right, up, towards the depth, and the colour. */
    private static List<double[]> figure(int k, int[] a, int[] b) {
        List<double[]> o = new ArrayList<>();
        switch (k) {
            case 0 -> ball(o, 104, 19, 22, a);
            case 1 -> { ball(o, 52, 11, 12.5, a); double lean = 0.3 + RND.nextDouble() * 0.35; for (int i = 0; i < 54; i++) { double t = i * Math.PI * 2 / 54; o.add(new double[]{Math.cos(t) * 26, Math.sin(t) * 26 * Math.sin(lean), Math.sin(t) * 26 * Math.cos(lean), b[i & 1]}); } }
            case 2 -> { ball(o, 34, 9, 10, b); ball(o, 80, 20, 22.5, a); }
            case 3 -> { for (int i = 0; i < 13; i++) { double t = i * 2.399963, up = 0.15 + RND.nextDouble() * 1.05; for (int n = 3; n <= 9; n++) { double r = n * 2.9; o.add(new double[]{Math.cos(t) * Math.cos(up) * r, Math.sin(up) * r - r * r * 0.015, Math.sin(t) * Math.cos(up) * r, n > 7 ? 0xFFFFFF : a[n & 1]}); } } }
            case 4 -> { for (int ring = 0; ring < 2; ring++) { double[] q = new double[22]; for (int i = 0; i <= 10; i++) { double t = Math.PI / 2 + i * Math.PI / 5, r = i % 2 == 0 ? 1 : 0.42; q[2 * i] = Math.cos(t) * r; q[2 * i + 1] = Math.sin(t) * r; } line(o, q, ring == 0 ? 23 : 13, 1.9, ring == 0 ? a[0] : b[0]); } }
            case 5 -> { for (int ring = 0; ring < 2; ring++) for (int i = 0; i < (ring == 0 ? 60 : 34); i++) { double t = i * Math.PI * 2 / (ring == 0 ? 60 : 34), m = ring == 0 ? 1.32 : 0.78; o.add(new double[]{16 * Math.pow(Math.sin(t), 3) * m, (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) * m, 0, ring == 0 ? 0xFF3355 : 0xFF9AB8}); } }
            default -> { line(o, FIR, 1.1, 1.9, 0x3FE070); for (int i = 0; i < 22; i++) { double y = -11 + i * 1.35, half = (y < 1 ? (1 - y) * 0.66 + 4 : y < 12 ? (12 - y) * 0.6 + 2 : 1) * 0.7; o.add(new double[]{Math.sin(i * 2.1) * half * 1.1, y * 1.1, 0, i % 3 == 0 ? 0xFF4040 : i % 3 == 1 ? 0xFFC83D : 0x59B8FF}); } double[] q = new double[22]; for (int i = 0; i <= 10; i++) { double t = Math.PI / 2 + i * Math.PI / 5, r = i % 2 == 0 ? 1 : 0.42; q[2 * i] = Math.cos(t) * r; q[2 * i + 1] = Math.sin(t) * r; } int from = o.size(); line(o, q, 5, 1.2, 0xFFD84A); for (int i = from; i < o.size(); i++) o.get(i)[1] += 27; }
        }
        return o;
    }
    private static FireworkRocketEntity launch(ServerLevel l, Shot q) {
        Seat s = q.s; double x = s.x + s.fx * q.ahead - s.fz * q.right, z = s.z + s.fz * q.ahead + s.fx * q.right; if (!l.isLoaded(BlockPos.containing(x, 64, z))) return null; int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)); double y = s.kind == 0 && s.y > top + 40 ? s.y - 14 : top + 0.4; boolean leans = !Double.isNaN(q.lean);
        FireworkRocketEntity r = leans ? new FireworkRocketEntity(l, q.what, x, y, z, true) : new FireworkRocketEntity(l, x, y, z, q.what); if (leans) { double a = Math.toRadians(q.lean); r.shoot(-s.fz * Math.sin(a), Math.cos(a), s.fx * Math.sin(a), 1.7f, 0f); } r.addTag("mw_ny"); l.addFreshEntity(r); fired++; return r;
    }
    /** Letters that open in the sky, as wide as a street of houses, and turn to whoever looks at them. */
    private static void word(ServerLevel l, Seat s, String text, int colour) {
        double f = s.kind == 1 ? -5 : s.kind == 2 ? 0 : 52, up = s.kind == 0 ? 36 : s.kind == 1 ? 31 : 54, x = s.x + s.fx * f, z = s.z + s.fz * f; if (!l.isLoaded(BlockPos.containing(x, 64, z))) return; int wide = 1; for (String q : text.split("\n")) wide = Math.max(wide, q.length()); Word w = new Word(); w.size = s.kind == 0 ? Math.min(52, 300f / wide) : s.kind == 1 ? Math.min(34, 215f / wide) : Math.min(66, 400f / wide);
        Display.TextDisplay t = EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (t == null) return; t.addTag("mw_ny"); t.addTag("mw_ny_word"); t.setPos(x, s.y + up, z); t.setBillboardConstraints(Display.BillboardConstraints.CENTER); t.setLineWidth(4000); t.setBackgroundColor(0); t.setBrightnessOverride(Brightness.FULL_BRIGHT); t.setViewRange(8f); t.setText(Component.literal(text).withColor(colour)); size(t, w.size * 0.04f); w.e = t; l.addFreshEntity(t); words.add(w);
    }
    private static void size(Display.TextDisplay t, float k) { t.setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(k, k, k), new Quaternionf())); }
    private static void spell() {
        for (var it = words.iterator(); it.hasNext(); ) {
            Word w = it.next(); int n = w.n++; if (w.e.isRemoved()) { it.remove(); continue; }
            if (n == 2) { w.e.setTransformationInterpolationDelay(-1); w.e.setTransformationInterpolationDuration(9); size(w.e, w.size); } if (n == 12) { w.e.setTransformationInterpolationDelay(0); w.e.setTransformationInterpolationDuration(110); size(w.e, w.size * 1.08f); }
            if (n > 104 && n % 2 == 0) w.e.setTextOpacity((byte) Math.max(28, 255 - (n - 104) * 13)); if (n >= 122) { w.e.discard(); it.remove(); }
        }
    }

    // ------------------------------------------------------------------ the aircraft and its chests
    private static final class Plane { Entity e; Object st, ctl; List<Entity> lamps = new ArrayList<>(); List<double[]> at = new ArrayList<>(); int n; double from = 176, to = -230, step = 2.3; float yaw; }
    private static Plane plane; private static final class Fall { Entity e; double x, y, z; int floor; }
    private static final List<Fall> falling = new ArrayList<>(); private static int owed, spaced;
    static String flight = "none yet";
    private static Object get(Object o, String f) throws ReflectiveOperationException { return o.getClass().getField(f).get(o); }
    private static void set(Object o, String f, Object v) throws ReflectiveOperationException { Field q = o.getClass().getField(f); q.set(o, v); }
    /** The great load: an aircraft of the MONOLITH mod comes over the square with its ramp down; without the mod the chests come down all the same. */
    static void drop(MinecraftServer s, ServerLevel l) {
        if (hub == null || !near(l, 0, 0, 170)) return; int here = 0; for (ServerPlayer p : l.players()) if (!p.isSpectator() && Geo.dist(hub.x, hub.z, p.getX(), p.getZ()) < 200) here++;
        owed = Math.max(4, Math.min(24, Conf.now.new_year_crates * Math.max(1, here))); spaced = 0; if (plane != null) land(plane); plane = new Plane(); Plane a = plane; a.yaw = back;
        if (Brain.ARSENAL) try {
            var type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath("monolith_f35b", "il76")).orElseThrow(); a.e = type.create(l, EntitySpawnReason.COMMAND); a.st = get(a.e, "st"); a.ctl = get(a.e, "ctl"); set(a.e, "rails", true); a.e.addTag("mw_ny"); lead(a, a.from); l.addFreshEntity(a.e); flight = "il76"; dressed(l, a);
        } catch (Throwable e) { flight = "without an aircraft: " + e; System.err.println("[monolith_world] new year: " + flight); if (a.e != null) a.e.discard(); a.e = null; land(a); } else flight = "without the MONOLITH mod";
        for (ServerPlayer p : l.players()) if (Geo.dist(hub.x, hub.z, p.getX(), p.getZ()) < 200) p.sendSystemMessage(Component.literal("Смотри вверх: самолёт сбрасывает подарки! Ящиков " + owed + ", кто первый, того и добыча.").withColor(BLUE));
    }
    /** A dark machine is not seen in a dark sky: it wears a garland along its wings and its belly, so that one sees it come. */
    private static void dressed(ServerLevel l, Plane a) throws ReflectiveOperationException {
        Object f = a.e.getClass().getMethod("airframe").invoke(a.e); double half = f.getClass().getField("span").getDouble(f) / 2; int[] hue = {0xFF3B30, 0xFFC83D, 0x3FE070, 0x4AA8FF, 0xFFFFFF};
        for (int k = 1; k <= 9; k++) for (int side = -1; side <= 1; side += 2) a.at.add(new double[]{side * half * k / 9 * 0.98, 0.4, half * k / 9 * 0.44 - 2.5, hue[k % 5]}); for (int k = 0; k <= 10; k++) a.at.add(new double[]{0, k < 9 ? -2.6 : -2.6 + (k - 8) * 4.2, -half * 0.82 + k * half * 0.164, hue[(k + 2) % 5]});
        double v = a.from; for (double[] p : a.at) { Display.TextDisplay t = EntityType.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (t == null) return; t.addTag("mw_ny"); t.setPos(wx(p[0], v + p[2]), base + 66 + p[1], wz(p[0], v + p[2])); t.setBillboardConstraints(Display.BillboardConstraints.CENTER); t.setText(Component.literal("  ")); t.setBackgroundColor(0xFF000000 | (int) p[3]); t.setBrightnessOverride(Brightness.FULL_BRIGHT); t.setViewRange(8f); t.setPosRotInterpolationDuration(2); size(t, 4.4f); a.lamps.add(t); l.addFreshEntity(t); }
    }
    private static void land(Plane a) { for (Entity q : a.lamps) q.discard(); a.lamps.clear(); if (a.e != null) a.e.discard(); a.e = null; }
    /** Where it is and how it looks: wheels up, engines running, the ramp open while it is over the square. */
    private static void lead(Plane a, double v) throws ReflectiveOperationException {
        double x = wx(0, v), z = wz(0, v), y = base + 66; Class<?> v3 = Class.forName("com.monolith.f35b.physics.V3"), quat = Class.forName("com.monolith.f35b.physics.Quat"); var make = v3.getConstructor(double.class, double.class, double.class); double fx = wx(0, v - 1) - x, fz = wz(0, v - 1) - z;
        set(a.st, "pos", make.newInstance(x, y, z)); set(a.st, "vel", make.newInstance(fx * 60, 0d, fz * 60)); set(a.st, "omega", make.newInstance(0d, 0d, 0d)); set(a.st, "q", quat.getMethod("fromYawPitchRoll", double.class, double.class, double.class).invoke(null, (double) a.yaw, 0d, 0d));
        set(a.st, "onGround", false); set(a.st, "gear", 0d); set(a.st, "engine", 1d); set(a.st, "n1", 0.8); set(a.st, "bays", Math.max(0, Math.min(1, Math.min((120 - v) / 40, (v + 130) / 40)))); set(a.ctl, "gearUp", true); set(a.ctl, "engineOn", true); set(a.ctl, "throttle", 0.7); a.e.setPos(x, y, z);
    }
    private static void fly(MinecraftServer s, ServerLevel l) {
        Plane a = plane; if (a == null) return; double v = a.from - a.step * a.n++; if (v < a.to) { land(a); plane = null; return; }
        if (a.e != null) try { if (a.e.isRemoved()) land(a); else { lead(a, v); for (int i = 0; i < a.lamps.size(); i++) { double[] p = a.at.get(i); a.lamps.get(i).setPos(wx(p[0], v + p[2]), base + 66 + p[1], wz(p[0], v + p[2])); } } } catch (Throwable e) { land(a); flight = "lost: " + e; }
        if (v < 52 && v > -50 && owed > 0 && --spaced <= 0) { spaced = Math.max(1, (int) (102 / a.step / Math.max(1, Math.max(4, owed)) * 0.9)); for (int k = 0; k < 14; k++) { int u = RND.nextInt(80) - 40, w = (int) v + RND.nextInt(17) - 8; if (Math.abs(w) > 46) continue; if (chute(s, l, wx(u, w), base + 62, wz(u, w), base)) { owed--; break; } } }
    }
    /** One chest under its canopy; false if it could not land there. */
    private static boolean chute(MinecraftServer s, ServerLevel l, double x, double from, double z, int ground) {
        int bx = (int) Math.floor(x), bz = (int) Math.floor(z), top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz); if (ground > Integer.MIN_VALUE && (top < ground - 1 || top > ground + 3)) return false; BlockPos at = new BlockPos(bx, top, bz); BlockState b = l.getBlockState(at.below()); if (!b.getFluidState().isEmpty() || !b.isFaceSturdy(l, at.below(), net.minecraft.core.Direction.UP) || !(l.getBlockState(at).isAir() || l.getBlockState(at).is(Blocks.SNOW))) return false;
        String tag = "mw_ny_c" + Long.toHexString(RND.nextLong()); StringBuilder q = new StringBuilder(); String part = "{id:\"minecraft:block_display\",Tags:[\"mw_ny\"],view_range:4f,brightness:{sky:15,block:15},block_state:{Name:\"minecraft:%s\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[%.2ff,%.2ff,%.2ff],scale:[%.2ff,%.2ff,%.2ff]}}"; double[][] w = {{-1.7, 3.5, -1.7, 3.4, 0.35, 3.4}, {-1.15, 3.85, -1.15, 2.3, 0.3, 2.3}, {-1.5, 1, -1.5, 0.07, 2.5, 0.07}, {1.43, 1, -1.5, 0.07, 2.5, 0.07}, {-1.5, 1, 1.43, 0.07, 2.5, 0.07}, {1.43, 1, 1.43, 0.07, 2.5, 0.07}};
        for (int i = 0; i < w.length; i++) q.append(i == 0 ? "" : ",").append(String.format(Locale.ROOT, part, i == 0 ? "white_wool" : i == 1 ? "red_wool" : "white_concrete", w[i][0], w[i][1], w[i][2], w[i][3], w[i][4], w[i][5]));
        Brain.run(s, l, String.format(Locale.ROOT, "summon minecraft:block_display %.2f %.2f %.2f ", bx + 0.5, from, bz + 0.5) + "{Tags:[\"mw_ny\",\"" + tag + "\"],teleport_duration:3,view_range:4f,brightness:{sky:15,block:15},block_state:{Name:\"minecraft:red_glazed_terracotta\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[-0.5f,0f,-0.5f],scale:[1f,1f,1f]},Passengers:[" + q + "]}");
        for (Entity e : l.getEntities((Entity) null, new AABB(bx - 2, from - 2, bz - 2, bx + 3, from + 3, bz + 3), o -> o.getTags().contains(tag))) { Fall f = new Fall(); f.e = e; f.x = bx + 0.5; f.y = from; f.z = bz + 0.5; f.floor = top; falling.add(f); return true; } return false;
    }
    private static void fall(MinecraftServer s, ServerLevel l) {
        for (var it = falling.iterator(); it.hasNext(); ) {
            Fall f = it.next(); f.y -= 0.42; if (f.y > f.floor && !f.e.isRemoved()) { f.e.setPos(f.x, f.y, f.z); continue; } it.remove(); for (Entity p : List.copyOf(f.e.getPassengers())) p.discard(); f.e.discard();
            BlockPos at = new BlockPos((int) Math.floor(f.x), f.floor, (int) Math.floor(f.z)); if (!l.getBlockState(at).isAir() && !l.getBlockState(at).is(Blocks.SNOW)) continue; l.setBlock(at, Blocks.BARREL.defaultBlockState(), 3);
            Brain.run(s, l, "data merge block " + at.getX() + " " + at.getY() + " " + at.getZ() + " {CustomName:\"Новогодний ящик\",LootTable:\"monolith_world:chests/newyear" + (Brain.ARSENAL ? "" : "_plain") + "\"}"); book.crates.add(new long[]{at.getX(), at.getY(), at.getZ(), System.currentTimeMillis() + 15 * MIN}); dirty = true;
            l.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.MASTER, 2f, 1.4f); l.sendParticles(ParticleTypes.FIREWORK, f.x, f.floor + 0.6, f.z, 30, 0.4, 0.3, 0.4, 0.1);
        }
    }
    /** Whoever is far from the square at midnight has a chest come down near him. */
    private static void lone(ServerLevel l, double[] q) {
        for (int k = 0; k < 24; k++) { double a = RND.nextDouble() * Math.PI * 2, r = 9 + RND.nextInt(16); int x = (int) Math.floor(q[0] + Math.cos(a) * r), z = (int) Math.floor(q[1] + Math.sin(a) * r); if (!l.isLoaded(new BlockPos(x, 64, z))) continue; Site at = Planet.get().layout.at(x, z); if (at != null && !at.peace) continue; int top = l.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z); if (chute(l.getServer(), l, x, top + 46, z, Integer.MIN_VALUE)) return; }
    }
    /** An opened chest goes, and one that has lain for a quarter of an hour; till then a spark over it says where it is. */
    private static void crates(ServerLevel l) {
        for (var it = book.crates.iterator(); it.hasNext(); ) {
            long[] c = it.next(); BlockPos at = new BlockPos((int) c[0], (int) c[1], (int) c[2]); if (!l.isLoaded(at)) { if (System.currentTimeMillis() > c[3] + 3 * DAY) { it.remove(); dirty = true; } continue; }
            if (!l.getBlockState(at).is(Blocks.BARREL)) { it.remove(); dirty = true; continue; } boolean late = System.currentTimeMillis() > c[3]; if (l.getBlockEntity(at) instanceof RandomizableContainerBlockEntity b) { if (late || b.getLootTable() == null && ((Container) b).isEmpty()) { b.setLootTable(null); b.clearContent(); late = true; } }
            if (late) { l.setBlock(at, Blocks.AIR.defaultBlockState(), 3); it.remove(); dirty = true; } else l.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 2.2, at.getZ() + 0.5, 5, 0.05, 0.9, 0.05, 0.01);
        }
    }

    // ------------------------------------------------------------------ the song of the fir, 1905: L. Bekman to the words of R. Kudasheva
    private static final int[][] SONG = {{6, 15, 15, 13, 15, 11, 6, 6}, {6, 15, 15, 16, 13, 18}, {18 - 12, 8, 8, 16, 16, 15, 13, 11}, {6, 15, 15, 13, 15, 11}};
    private static int note = -1, line, rest; private static long sung;
    private static void sing(ServerLevel l) {
        if (note < 0) { if (System.currentTimeMillis() - sung < 4 * MIN || show != null || !near(l, 0, 20, 34)) return; note = 0; line = 0; rest = 0; }
        if (--rest > 0) return; int[] q = SONG[line]; BlockPos at = BlockPos.containing(wx(0, 20), base + 3, wz(0, 20)); float pitch = (float) Math.pow(2, (q[note] - 12) / 12.0); l.playSound(null, at, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.RECORDS, 1.6f, pitch); l.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.RECORDS, 0.5f, pitch);
        rest = 7; if (++note >= q.length) { note = 0; rest = 14; if (++line >= SONG.length) { note = -1; sung = System.currentTimeMillis(); } }
    }

    // ------------------------------------------------------------------ the hours
    private static final Set<String> told = new HashSet<>();
    private static void tell(MinecraftServer s, String key, String text, int colour) { if (!told.add(year() + key)) return; Events.all(s, text, colour); for (ServerPlayer p : s.getPlayerList().getPlayers()) sound(p, SoundEvents.BELL_BLOCK, 1.5f, 0.8f); System.out.println("[monolith_world] new year: said " + key); }
    static String span(long ms) { long m = (ms + MIN - 1) / MIN; return m >= 2880 ? m / 1440 + " дн" : m >= 60 ? m / 60 + " ч" + (m % 60 > 0 ? " " + m % 60 + " мин" : "") : m + " мин"; }

    static void tick(MinecraftServer s) {
        ServerLevel l = s.overworld(); int t = s.getTickCount(); boolean on = season();
        try {
            if (t % 100 == 50 && !strays.isEmpty()) sweep();
            if (on || !book.chunks.isEmpty()) dress(l, on); if (on && t % 4 == 2) turn(l); if (on && t % 3 == 0 && !LIGHTS.isEmpty() && hub != null && near(l, 0, 0, 120)) for (int k = 0; k < 7; k++) { BlockPos b = LIGHTS.get(RND.nextInt(LIGHTS.size())); l.sendParticles(ParticleTypes.END_ROD, true, true, b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 1, 0.5, 0.4, 0.5, 0.004); }
            if (t % 20 == 3) { people(s, l, on); if (!book.crates.isEmpty()) crates(l); }
            fly(s, l); if (!falling.isEmpty()) fall(s, l); play(s, l); if (!on) return;
            sing(l); if (t % 4 == 1 && hub != null) for (ServerPlayer p : l.players()) if (hub.holds(p.getBlockX(), p.getBlockZ())) l.sendParticles(p, ParticleTypes.SNOWFLAKE, false, false, p.getX(), p.getY() + 7, p.getZ(), 9, 11, 3.5, 11, 0.02);
            if (t % 5 == 0) hours(s, l);
        } catch (Throwable e) { if (t % 100 == 0 || on && t % 20 == 3) System.err.println("[monolith_world] new year: " + e); }
    }
    private static long struck = -1;
    private static void hours(MinecraftServer s, ServerLevel l) {
        long now = now(), at = midnight(), left = at - now; boolean anybody = !s.getPlayerList().getPlayers().isEmpty(); String y = String.valueOf(year());
        for (var it = joined.entrySet().iterator(); it.hasNext(); ) { var e = it.next(); if (s.getTickCount() < e.getValue()) continue; it.remove(); ServerPlayer p = s.getPlayerList().getPlayer(e.getKey()); if (p == null) continue; boolean had = Integer.valueOf(year()).equals(book.gifts.get(p.getStringUUID())); if (left > 0) p.sendSystemMessage(Component.literal("До Нового года " + span(left) + ". ").withColor(GOLD).append(Component.literal("В полночь салют и самолёт с подарками над площадью Мирного." + (had ? "" : " Свой подарок забери у Деда Мороза уже сейчас.")).withColor(WHITE))); else if (!had) p.sendSystemMessage(Component.literal("С Новым " + year() + " годом! ").withColor(GOLD).append(Component.literal("Подарок ждёт у Деда Мороза на площади Мирного.").withColor(WHITE))); }
        if (left > 0) {
            for (int[] q : new int[][]{{60, 6}, {30, 4}, {10, 2}, {5, 1}}) if (left <= q[0] * MIN && left > (q[0] - q[1]) * MIN) tell(s, "-" + q[0], q[0] == 60 ? "До Нового года час! В полночь салют, а над площадью Мирного самолёт сбросит подарки. Рейсы в Мирный у Диспетчера." : "До Нового года " + span(left) + "!", GOLD);
            if (left <= 3 * MIN) night(l);
            if (left <= 60 * SEC && left > 50 * SEC) tell(s, "-1", "Последняя минута года!", GOLD);
            long sec = (left + 999) / 1000; if (sec <= 12 && sec != struck) { struck = sec; for (ServerPlayer p : s.getPlayerList().getPlayers()) { title(p, String.valueOf(sec), sec > 6 ? "Старый год уходит" : "Загадывай желание", sec <= 3 ? RED : GOLD, 0, 22, 4); sound(p, SoundEvents.BELL_BLOCK, 2.5f, 0.55f); sound(p, SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 1f, 0.6f); } }
        } else if (left > -DAY && !book.shown.contains(y)) {
            // the great show: at the stroke, or, if nobody was there then, soon after the first of them comes
            if (!anybody) return; boolean late = left < -2 * MIN; if (late && !told.contains(y + "late")) { told.add(y + "late"); after = System.currentTimeMillis() + 75 * SEC; Events.all(s, "Новый год уже наступил, а салют ждал тебя. Начинаем через минуту!", GOLD); } if (late && System.currentTimeMillis() < after) return;
            book.shown.add(y); dirty = true; struck = -1; begin(s, true, Math.max(1, Conf.now.new_year_minutes) * 60, capitals(List.of("ru")));
        } else if (left > -26 * HOUR && left < -30 * MIN && anybody && show == null) { long h = -left / HOUR; if (h > 0 && -left % HOUR < 90 * SEC && book.shown.add(y + "+" + h)) { dirty = true; begin(s, false, 75, List.of()); } }
        if (show != null && show.great) night(l);
        // the capitals of the map, each at its own midnight
        if (show == null && anybody) { List<String> ids = new ArrayList<>(), to = new ArrayList<>(); for (String[] c : CLOCKS) { long gone; try { gone = now - midnight(ZoneId.of(c[1])); } catch (RuntimeException e) { continue; } if (gone < 0 || gone > 2 * MIN || book.shown.contains(y + "." + c[0]) || Math.abs(midnight(ZoneId.of(c[1])) - at) < MIN) continue; book.shown.add(y + "." + c[0]); dirty = true; ids.add(c[0]); to.add(c[2]); }
            if (!ids.isEmpty()) { List<Site> over = capitals(ids); StringBuilder b = new StringBuilder(); for (Site c : over) b.append(b.length() > 0 ? ", " : "").append(c.name).append(' ').append(c.x).append(' ').append(c.z); Events.all(s, "Новый год пришёл " + String.join(" и ", to) + "! Салют" + (b.length() > 0 ? ": " + b : "") + ".", GOLD); begin(s, false, 100, over); } }
    }
    private static long after;
    private static List<Site> capitals(List<String> ids) { List<Site> o = new ArrayList<>(); for (Site c : Planet.get().layout.sites) if (c.type.equals("capital") && ids.contains(c.id)) o.add(c); return o; }
    /** Rockets want a dark and clear sky: the hour before midnight is held till the show is over, then the night goes on. */
    private static void night(ServerLevel l) {
        long t = l.getDayTime(), d = Math.floorMod(t, 24000L); if (d < 13800 || d > 21500) l.setDayTime(t - d + (d > 21500 ? 24000 : 0) + 17000); else if (d > 19500) l.setDayTime(t - d + 17000);
        if (l.isRaining()) l.setWeatherParameters(24000, 0, false, false);
    }

    // ------------------------------------------------------------------ for the commands
    static String clock(String at) { shift = OffsetDateTime.parse(at.trim()).toInstant().toEpochMilli() - System.currentTimeMillis(); struck = -1; return "MWCLOCK " + at + ", " + state(); }
    static String state() {
        if (!Conf.now.new_year) return "Праздник выключен: new_year в monolith_world.json"; if (!season()) return "Праздник идёт с 20 декабря по 14 января"; long left = midnight() - now();
        return (left > 0 ? "До Нового года " + span(left) + " (часы " + Conf.now.new_year_zone + ")" : "С Новым " + year() + " годом!") + ". Подарков забрали: " + book.gifts.values().stream().filter(q -> q == year()).count() + (show != null ? ". Идёт салют" : "");
    }
    static String check() { if (plan == null && season()) draw(); int blocks = 0; if (plan != null) for (List<Put> q : plan.values()) blocks += q.size(); return "MWCHECK newyear season " + season() + " year " + year() + " chunks " + book.chunks.size() + " blocks " + blocks + " boxes " + BOXES.size() + " gifts " + book.gifts.size() + " shown " + book.shown + " fired " + fired + " opened " + opened + " crates " + book.crates.size() + " falling " + falling.size() + " flight " + flight; }
}
