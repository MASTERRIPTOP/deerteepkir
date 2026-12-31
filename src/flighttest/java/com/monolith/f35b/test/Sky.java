package com.monolith.f35b.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.os.Pics;
import com.monolith.f35b.client.trailer.Film;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Util;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;

import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.IntStream;

/**
 * The film about aircraft, shot in the game by the trial client: nothing of it goes into the mod. The aircraft are puppets of this side alone, the eye is the
 * one of the mod's own films, and the clock of the game is turned by hand, so that every picture shows exactly the moment it is meant to show, however long
 * the machine takes to draw it.
 */
final class Sky {
    private Sky() { }
    private static final Minecraft mc = Minecraft.getInstance();
    static void say(String s) { System.out.println("JETTEST " + s); }
    static <T> T get(Supplier<T> f) { return mc.submit(f).join(); }
    static void run(Runnable f) { mc.submit(f).join(); }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) { throw new IllegalStateException(e); } }
    static void cmd(String line) { run(() -> { if (mc.player != null) mc.player.connection.sendCommand(line); }); }

    // ------------------------------------------------------------------ the clock
    /** Pictures drawn since the game began. */
    static volatile int drawn;
    /** The game's own clock, stopped: it stands at this many billionths of a second until it is moved on. */
    static volatile long now;
    private static net.minecraft.util.TimeSource.NanoTimeSource real;
    /** What has to be put in its place again after a tick of the game, before the picture is drawn. */
    static volatile Runnable place;
    private static boolean hooked;
    static void hook() {
        if (hooked) return; hooked = true;
        run(() -> {
            WorldRenderEvents.END_MAIN.register(c -> drawn++);
            // the mod's own film knows nothing of this one and must not tick for it: it sees itself switched off while the game ticks
            ClientTickEvents.START_CLIENT_TICK.register(m -> { if (place != null) Film.on = false; });
            ClientTickEvents.END_CLIENT_TICK.register(m -> { var p = place; if (p != null) { p.run(); Film.on = true; } });
        });
    }
    static void hold() { run(() -> { if (real == null) { real = Util.timeSource; now = Util.getNanos(); Util.timeSource = () -> now; } }); }
    static void free() { run(() -> { if (real != null) { Util.timeSource = real; real = null; } }); }
    /** One picture: the task is done just before it is drawn, and this comes back when it has been drawn. */
    static void frame(Runnable before) {
        int was = get(() -> { before.run(); return drawn; });
        for (int i = 0; i < 60000 && drawn == was; i++) sleep(2);
    }

    // ------------------------------------------------------------------ the eye
    static void eye(V3 at, V3 to, double roll, double fov) {
        double dx = to.x - at.x, dy = to.y - at.y, dz = to.z - at.z, h = Math.hypot(dx, dz);
        Film.eye = new Vec3(at.x, at.y, at.z); Film.yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)); Film.pitch = (float) -Math.toDegrees(Math.atan2(dy, h)); Film.roll = (float) roll; Film.fov = (float) fov;
    }
    static void hour(long t) { if (mc.level != null) { mc.level.getLevelData().setDayTime(t); mc.level.setRainLevel(0); mc.level.setThunderLevel(0); } }

    // ------------------------------------------------------------------ the puppets
    private static int number = 1_900_000_000;
    /** An aircraft that is on this side only: the server knows nothing of it. */
    static AircraftEntity jet(String id) {
        var t = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(id)); Entity e = t.create(mc.level, EntitySpawnReason.COMMAND);
        e.setId(number++); mc.level.addEntity(e); AircraftEntity a = (AircraftEntity) e; a.rails = true; return a;
    }
    static void at(AircraftEntity a, V3 p, Quat q) { a.setPos(p.x, p.y, p.z); a.setOldPosAndRot(); a.prevPos = a.position(); a.led(q, q); }
    static void vis(AircraftEntity a, int i, double v) { a.vis[i] = a.visOld[i] = (float) v; }
    /** Nose this many degrees east of north, this many up, rolled to the right. */
    static Quat lie(double heading, double up, double bank) {
        return Quat.axisAngle(new V3(0, 1, 0), -Math.toRadians(heading)).mul(Quat.axisAngle(new V3(1, 0, 0), Math.toRadians(up))).mul(Quat.axisAngle(new V3(0, 0, 1), -Math.toRadians(bank)));
    }
    static void drop(Entity e) { if (e != null) mc.level.removeEntity(e.getId(), Entity.RemovalReason.DISCARDED); }

    // ------------------------------------------------------------------ pictures
    static Path shots() { return mc.gameDirectory.toPath().resolve("screenshots"); }
    private static final AtomicInteger due = new AtomicInteger();
    static void still(String name, int fine) {
        due.incrementAndGet();
        Consumer<NativeImage> got = im -> { try (im) { Files.createDirectories(shots()); Files.write(shots().resolve(name + ".jpg"), Pics.jpeg(im, fine)); } catch (Exception e) { say("WRONG: picture " + name + ": " + e); } finally { due.decrementAndGet(); } };
        run(() -> Screenshot.takeScreenshot(mc.getMainRenderTarget(), 1, got));
        for (int i = 0; i < 3000 && due.get() > 0; i++) sleep(20);
    }
    static void window(int w, int h) {
        run(() -> org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().handle(), w, h)); sleep(2500);
        say("the window is " + get(() -> mc.getWindow().getWidth() + "x" + mc.getWindow().getHeight()));
    }
    static void options(int far) {
        run(() -> { var o = mc.options; o.hideGui = true; o.setCameraType(CameraType.FIRST_PERSON); o.renderDistance().set(far); o.cloudStatus().set(CloudStatus.FANCY); o.cloudRange().set(128); o.entityDistanceScaling().set(5.0); o.framerateLimit().set(260); o.enableVsync().set(false); ObjMesh.whole = true; });
    }

    // ------------------------------------------------------------------ shaders, when Iris is there
    static String shader(String pack) {
        return get(() -> {
            try {
                Class<?> iris = Class.forName("net.irisshaders.iris.Iris"); Object conf = iris.getMethod("getIrisConfig").invoke(null);
                conf.getClass().getMethod("setShaderPackName", String.class).invoke(conf, pack); conf.getClass().getMethod("setShadersEnabled", boolean.class).invoke(conf, pack != null); conf.getClass().getMethod("save").invoke(conf); iris.getMethod("reload").invoke(null);
                Object api = Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("getInstance").invoke(null); return "in use " + Class.forName("net.irisshaders.iris.api.v0.IrisApi").getMethod("isShaderPackInUse").invoke(api);
            } catch (Throwable e) { Throwable c = e; while (c.getCause() != null) c = c.getCause(); return "none: " + e + " / " + c; }
        });
    }
    static List<String> packs() { try (var d = Files.list(mc.gameDirectory.toPath().resolve("shaderpacks"))) { return d.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".zip")).sorted().toList(); } catch (Exception e) { return List.of(); } }

    // ================================================================== the land, looked for
    private static final ConcurrentHashMap<String, Integer> KINDS = new ConcurrentHashMap<>();
    private record Land(NoiseBasedChunkGenerator gen, BiomeSource kinds, RandomState noise, LevelHeightAccessor tall) { }
    private static Land land(long seed) {
        var reg = mc.getSingleplayerServer().registryAccess(); Holder<NoiseGeneratorSettings> set = reg.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
        BiomeSource b = MultiNoiseBiomeSource.createFromPreset(reg.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
        return new Land(new NoiseBasedChunkGenerator(b, set), b, RandomState.create(set.value(), reg.lookupOrThrow(Registries.NOISE), seed), LevelHeightAccessor.create(-64, 384));
    }
    /** Heights and kinds of land on a square, a point every so many blocks: red and the high bit of green are the height above -64, the rest of green is the kind. */
    private static int[] survey(Land l, int cx, int cz, int n, int step) {
        int[] px = new int[n * n];
        IntStream.range(0, n).parallel().forEach(j -> { for (int i = 0; i < n; i++) {
            int x = cx + (i - n / 2) * step, z = cz + (j - n / 2) * step, y = l.gen.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, l.tall, l.noise);
            Holder<Biome> b = l.kinds.getNoiseBiome(x >> 2, y >> 2, z >> 2, l.noise.sampler()); String id = b.unwrapKey().map(k -> k.identifier().getPath()).orElse("?");
            int kind = KINDS.computeIfAbsent(id, k -> KINDS.size()), h = Math.max(0, Math.min(511, y + 64)); px[j * n + i] = 0xFF000000 | (h >> 1) << 16 | (h & 1) << 15 | (kind & 127) << 8;
        } });
        return px;
    }
    private static void png(String name, int[] px, int n) {
        try { BufferedImage im = new BufferedImage(n, n, BufferedImage.TYPE_INT_RGB); im.setRGB(0, 0, n, n, px, 0, n); Files.createDirectories(shots()); javax.imageio.ImageIO.write(im, "png", shots().resolve(name + ".png").toFile()); } catch (Exception e) { say("WRONG: map " + name + ": " + e); }
    }
    static void scout() {
        long t0 = System.nanoTime(); record Spot(double worth, long seed, int x, int z) { } List<Spot> best = new ArrayList<>();
        for (long seed = 1; seed <= 36; seed++) {
            Land l = land(seed); int n = 128, step = 64; int[] px = survey(l, 0, 0, n, step); png(String.format("land_%03d", seed), px, n);
            int snow = -1, jag = -1, frozen = -1, stony = -1; for (var e : KINDS.entrySet()) { String k = e.getKey(); int v = e.getValue(); if (k.equals("snowy_slopes")) snow = v; if (k.equals("jagged_peaks")) jag = v; if (k.equals("frozen_peaks")) frozen = v; if (k.equals("stony_peaks")) stony = v; }
            // a square of a mile: how much of it is a peak, how much the heights differ from one point to the next, and whether there is open water beside it
            int w = 20; Spot top = null;
            for (int j = 0; j + w <= n; j += 4) for (int i = 0; i + w <= n; i += 4) {
                int peaks = 0, sea = 0, high = 0; double rough = 0;
                for (int b = j; b < j + w; b++) for (int a = i; a < i + w; a++) { int p = px[b * n + a], h = (p >> 16 & 255) * 2 + (p >> 15 & 1) - 64, k = p >> 8 & 127; if (k == snow || k == jag || k == frozen || k == stony) peaks++; if (h <= 62) sea++; if (h > 150) high++; if (a > i) { int q = px[b * n + a - 1], g = (q >> 16 & 255) * 2 + (q >> 15 & 1) - 64; rough += Math.abs(h - g); } }
                double worth = Math.min(peaks, 160) + Math.min(high, 120) * 1.5 + rough / 60 + Math.min(sea, 70); if (top == null || worth > top.worth) top = new Spot(worth, seed, (i + w / 2 - n / 2) * step, (j + w / 2 - n / 2) * step);
            }
            best.add(top); say(String.format(Locale.ROOT, "land %d: best square %.0f at %d %d, %.0f s", seed, top.worth, top.x, top.z, (System.nanoTime() - t0) / 1e9));
            if ((System.nanoTime() - t0) / 1e9 > 900) break;
        }
        best.sort((a, b) -> Double.compare(b.worth, a.worth));
        for (int i = 0; i < Math.min(6, best.size()); i++) { Spot s = best.get(i); if ((System.nanoTime() - t0) / 1e9 > 2400) break; png(String.format("near_%d_%d_%d_%d", i, s.seed, s.x, s.z), survey(land(s.seed), s.x, s.z, 256, 12), 256); say(String.format(Locale.ROOT, "near %d: seed %d at %d %d worth %.0f, %.0f s", i, s.seed, s.x, s.z, s.worth, (System.nanoTime() - t0) / 1e9)); }
        StringBuilder b = new StringBuilder("kinds"); KINDS.entrySet().stream().sorted(java.util.Map.Entry.comparingByValue()).forEach(e -> b.append(' ').append(e.getValue()).append('=').append(e.getKey())); say(b.toString());
    }

    // ================================================================== how it looks: every shader there is, and none
    static void look() {
        hook(); options(12); window(1920, 1080);
        cmd("gamerule advance_time false"); cmd("gamerule advance_weather false"); cmd("gamerule spawn_mobs false"); cmd("weather clear"); cmd("gamemode spectator @a"); cmd("tp @a 200000 236 0 90 0"); sleep(4000);
        for (int i = 0; i < 8; i++) cmd("fill " + (199900 + i * 25) + " -61 -100 " + (199924 + i * 25) + " -61 100 water"); cmd("fill 199960 -60 -16 200040 -60 16 light_gray_concrete"); cmd("fill 199960 -60 0 200040 -60 0 yellow_concrete"); for (int i = -4; i <= 4; i++) { cmd("setblock " + (200000 + i * 10) + " -59 -15 sea_lantern"); cmd("setblock " + (200000 + i * 10) + " -59 15 sea_lantern"); }
        AircraftEntity[] a = new AircraftEntity[3]; run(() -> { a[0] = jet("su57"); a[1] = jet("f22"); a[2] = jet("tu160"); });
        List<String> all = new ArrayList<>(); all.add(null); all.addAll(packs()); say("packs " + all);
        for (String pack : all) {
            try {
                long t0 = System.nanoTime(); String s = pack == null && all.size() == 1 ? "vanilla" : shader(pack); sleep(1500); String key = pack == null ? "none" : pack.replaceAll("[^A-Za-z0-9]", ""); say(String.format(Locale.ROOT, "shader %s: %s, %.1f s", key, s, (System.nanoTime() - t0) / 1e9));
                hold(); scene(key, "a_rim", a, 12850, new V3(-13, 1.6, 7), 58); scene(key, "b_lit", a, 12850, new V3(12, 3.5, 9), 58); scene(key, "c_noon", a, 5000, new V3(-13, 5, 10), 64); ground(key, a); free();
            } catch (Throwable e) { say("WRONG: shader " + pack + ": " + e); e.printStackTrace(); free(); }
            place = null; run(() -> Film.on = false);
        }
        window(1280, 720);
    }
    /** Over the clouds: a pair and a big white one behind them, all heading west, towards the evening sun. */
    private static void scene(String key, String name, AircraftEntity[] a, long hour, V3 from, double fov) {
        long t0 = System.nanoTime(); int n = 0;
        for (int i = 0; i < 14; i++) {
            double t = i / 60.0; now += 16_666_667L; V3 c = new V3(200000 - 90 * t, 236, 0);
            place = () -> {
                hour(hour); Quat q = lie(270, 2, 12); at(a[0], c, q); at(a[1], c.add(new V3(17, 3, -14)), lie(270, 2, 9)); at(a[2], c.add(new V3(70, -9, -46)), lie(272, 1, 0));
                for (var j : a) { vis(j, AircraftEntity.GEAR, 0); vis(j, AircraftEntity.ENGINE, 1); vis(j, AircraftEntity.N1, 1); vis(j, AircraftEntity.AB, j == a[2] ? 0 : 1); vis(j, AircraftEntity.LEF, 0.4); }
                eye(c.add(from), c.add(new V3(-1, 0.4, 0)), 0, fov); Film.fog = false;
            };
            frame(() -> { place.run(); Film.on = true; }); if (i == 3) t0 = System.nanoTime(); if (i > 3) n++;
        }
        double each = (System.nanoTime() - t0) / 1e9 / Math.max(1, n); still("look_" + key + "_" + name, 92); say(String.format(Locale.ROOT, "look %s %s: %.2f s a picture", key, name, each));
    }
    /** On the ground before dawn, lamps along the strip. */
    private static void ground(String key, AircraftEntity[] a) {
        long t0 = System.nanoTime(); int n = 0;
        for (int i = 0; i < 14; i++) {
            double t = i / 60.0; now += 16_666_667L;
            place = () -> {
                hour(22900); at(a[0], new V3(200000, -56.75, 0), lie(250, 0, 0)); at(a[1], new V3(200022, -56.95, 4), lie(262, 0, 0)); at(a[2], new V3(200060, -54.3, -30), lie(250, 0, 0));
                for (var j : a) { vis(j, AircraftEntity.GEAR, 1); vis(j, AircraftEntity.AB, 0); vis(j, AircraftEntity.LEF, 0); }
                eye(new V3(199984 + t, -58.2, 9), new V3(200000, -57, 0), 0, 50); Film.fog = false;
            };
            frame(() -> { place.run(); Film.on = true; }); if (i == 3) t0 = System.nanoTime(); if (i > 3) n++;
        }
        double each = (System.nanoTime() - t0) / 1e9 / Math.max(1, n); still("look_" + key + "_d_ground", 92); say(String.format(Locale.ROOT, "look %s ground: %.2f s a picture", key, each));
    }
}
