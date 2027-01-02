package com.monolith.f35b.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ObjMesh;
import com.monolith.f35b.client.os.Pics;
import com.monolith.f35b.client.trailer.Film;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.TankEntity;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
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
            WorldRenderEvents.END_MAIN.register(c -> drawn++); WorldRenderEvents.BEFORE_ENTITIES.register(SkyFire::draw);
            // the mod's own film knows nothing of this one and must not tick for it: it sees itself switched off while the game ticks
            ClientTickEvents.START_CLIENT_TICK.register(m -> { if (place != null) Film.on = false; });
            ClientTickEvents.END_CLIENT_TICK.register(m -> { var p = place; if (p != null) { p.run(); Film.on = true; } });
        });
    }
    static void hold() { run(() -> { if (real == null) { real = Util.timeSource; now = Util.getNanos(); Util.timeSource = () -> now; } }); }
    static void free() { run(() -> { if (real != null) { Util.timeSource = real; real = null; } }); }
    /** The scene is over: both at once and between two ticks, or the mod's own film would look for a plan it has not got. */
    static void strike() { run(() -> { place = null; Film.on = false; }); }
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
        run(() -> { var o = mc.options; o.hideGui = true; o.setCameraType(CameraType.FIRST_PERSON); o.renderDistance().set(far); o.cloudStatus().set(CloudStatus.FANCY); o.cloudRange().set(128); o.entityDistanceScaling().set(5.0); o.framerateLimit().set(260); o.enableVsync().set(false); ObjMesh.whole = !which.equals("mono"); });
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
        StringBuilder b = new StringBuilder("kinds"); KINDS.entrySet().stream().sorted(Map.Entry.comparingByValue()).forEach(e -> b.append(' ').append(e.getValue()).append('=').append(e.getKey())); say(b.toString());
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
            strike();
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

    // ================================================================== the film itself
    /** The mod itself tells Iris of its glass and its soft smoke; the fire of the film is told of here. */
    static void tellIris() {
        run(() -> {
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi"), kinds = Class.forName("net.irisshaders.iris.api.v0.IrisProgram"); Object in = api.getMethod("getInstance").invoke(null);
                java.lang.reflect.Method m = null; for (var q : api.getMethods()) if (q.getName().equals("assignPipeline")) m = q; StringBuilder all = new StringBuilder(); for (Object k : kinds.getEnumConstants()) all.append(k).append(' '); say("iris knows " + all + (m == null ? "and takes no pipelines" : ""));
                if (m == null) return;
                for (int i = 0; i < SkyFire.KINDS.length; i++) m.invoke(in, SkyFire.PIPE[i], kind(kinds, SkyFire.KINDS[i], "ENTITIES"));
                say("iris has been told of the fire");
            } catch (Throwable e) { Throwable c = e; while (c.getCause() != null) c = c.getCause(); say("iris was told nothing: " + e + " / " + c); }
        });
    }
    private static Object kind(Class<?> kinds, String... names) { for (String n : names) for (Object k : kinds.getEnumConstants()) if (k.toString().equals(n)) return k; throw new IllegalArgumentException("none of " + String.join(" ", names)); }

    private static final Map<String, Entity> CAST = new HashMap<>(); private static final Map<String, String> ROLE = new HashMap<>();
    @SuppressWarnings("unchecked") private static final net.minecraft.network.syncher.EntityDataAccessor<Float>[][] SHELL = new net.minecraft.network.syncher.EntityDataAccessor[1][];
    private static Entity body(SkyScript.Act a) {
        Entity e = CAST.get(a.key); if (e != null && !e.isRemoved() && a.id.equals(ROLE.get(a.key))) return e;
        if (e != null) drop(e);
        String id = a.id.equals("rip") ? "soldier" : a.id.startsWith("shell:") ? "shell" : a.id; var t = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id(id)); e = t.create(mc.level, EntitySpawnReason.COMMAND); if (e == null) throw new IllegalStateException("no " + id);
        e.setId(number++); e.setPos(a.p.x, a.p.y, a.p.z); mc.level.addEntity(e); if (e instanceof AircraftEntity j) j.rails = true; if (a.coat != null) e.setAttached(com.monolith.f35b.suit.Livery.TYPE, new com.monolith.f35b.suit.Livery("none", a.coat)); if (e instanceof SoldierEntity m) { m.star(); m.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, bare()); } CAST.put(a.key, e); ROLE.put(a.key, a.id); return e;
    }
    /** A thing for the head that has no shape: whoever wears it is given no pilot's helmet, and his face is seen. */
    private static net.minecraft.world.item.ItemStack bare() {
        var i = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STONE);
        i.set(net.minecraft.core.component.DataComponents.EQUIPPABLE, net.minecraft.world.item.equipment.Equippable.builder(net.minecraft.world.entity.EquipmentSlot.HEAD).setAsset(net.minecraft.resources.ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, MonolithF35B.id("nothing"))).build()); return i;
    }
    private static void dismiss() { run(() -> { for (Entity e : CAST.values()) drop(e); CAST.clear(); ROLE.clear(); }); }
    private static java.lang.reflect.Field[] legs;
    /** Everything that is seen at this moment, where the script has it. */
    private static void put(SkyScript.Moment m) {
        Set<String> here = new HashSet<>(); List<SkyScript.Act> things = new ArrayList<>(); SkyFire.clear(); SkyFire.time = now / 1e9; wet(m);
        for (SkyScript.Act a : m.cast) {
            if (!a.on) continue; if (a.id.equals("missile")) { if (CAST.get("foe") instanceof AircraftEntity of) SkyFire.ARROWS.add(new SkyFire.Arrow(a.p, a.q, of)); continue; }
            if (a.id.startsWith("mesh:")) { things.add(a); continue; }
            here.add(a.key); Entity e = body(a); if (a.id.equals("il2")) Film.prop = (float) (a.walked % 360);
            if (e instanceof AircraftEntity j) {
                at(j, a.p, a.q); for (int i = 4; i < SkyScript.COUNT; i++) if (i < 29 || i > 31) vis(j, i, a.v[i]); if (j.vis[AircraftEntity.AB] > 0.02f) { SkyFire.LIT.put(j, j.vis[AircraftEntity.AB]); vis(j, AircraftEntity.AB, 0.45); } j.fanSpinPrev = j.fanSpin = (float) (now / 1e9 * 1400 * a.v[SkyScript.FAN] % 3600);
                if (j instanceof com.monolith.f35b.entity.JetEntity w) w.sweep = w.sweepOld = (float) a.sweep; j.wheelRoll = j.wheelRollOld = (float) (a.walked % 3600);
            } else if (e instanceof ShipEntity s && a.foot) { e.setPos(a.p.x, a.p.y, a.p.z); e.setOldPosAndRot(); s.prevQ = s.st.q = a.q; float[] q = {(float) a.q.x, (float) a.q.y, (float) a.q.z, (float) a.q.w}; for (int i = 0; i < 4; i++) s.vis[i] = s.visOld[i] = q[i]; for (var c : a.ch.entrySet()) if (c.getKey() >= 100) s.shield[c.getKey() - 100] = s.shieldOld[c.getKey() - 100] = c.getValue().floatValue(); else s.vis[c.getKey()] = s.visOld[c.getKey()] = c.getValue().floatValue(); }
            else if (e instanceof com.monolith.f35b.entity.Heavy h && a.foot) stand(h, e, a);
            else if (e instanceof ShipEntity s) { e.setPos(a.p.x, a.p.y, a.p.z); e.setOldPosAndRot(); s.prevQ = s.st.q = a.q; float[] q = {(float) a.q.x, (float) a.q.y, (float) a.q.z, (float) a.q.w}; for (int i = 0; i < 4; i++) s.vis[i] = s.visOld[i] = q[i]; s.vis[ShipEntity.ENGINE] = s.visOld[ShipEntity.ENGINE] = 1; s.vis[ShipEntity.SPEED] = s.visOld[ShipEntity.SPEED] = 14; }
            else if (e instanceof TankEntity k) { e.setPos(a.p.x, a.p.y, a.p.z); e.setOldPosAndRot(); k.prevQ = k.st.q = a.q; k.st.pos = a.p; }
            else if (e instanceof SoldierEntity r) {
                if (a.in != null) { Entity seat = CAST.get(a.in); if (seat != null && r.getVehicle() != seat) { r.startRiding(seat, true, false); sit(seat, r); } }
                else { e.setPos(a.p.x, a.p.y, a.p.z); e.setYRot((float) a.yaw); r.yBodyRot = r.yBodyRotO = r.yHeadRot = r.yHeadRotO = (float) a.yaw; e.setXRot(0); e.setOldPosAndRot(); stride(r, (float) (a.walked * 4.6), (float) Math.min(1, a.pace * 0.33)); }
            } else if (e instanceof ShellEntity) {
                if (SHELL[0] == null) try { var d = ShellEntity.class.getDeclaredField("D"); d.setAccessible(true); SHELL[0] = (net.minecraft.network.syncher.EntityDataAccessor<Float>[]) d.get(null); } catch (ReflectiveOperationException x) { throw new IllegalStateException(x); }
                e.setPos(a.p.x, a.p.y, a.p.z); e.setOldPosAndRot(); V3 f = a.q.forward().mul(Math.max(0.5, a.pace / 20)); var d = e.getEntityData(); d.set(SHELL[0][0], Float.parseFloat(a.id.substring(6))); d.set(SHELL[0][1], (float) f.x); d.set(SHELL[0][2], (float) f.y); d.set(SHELL[0][3], (float) f.z); if (e.tickCount < 5) e.tickCount = 5;
            } else { e.setPos(a.p.x, a.p.y, a.p.z); e.setOldPosAndRot(); }
        }
        if (feast()) {
            here.add("~ink"); Entity e = CAST.get("~ink"); if (e == null || e.isRemoved()) { e = net.minecraft.world.entity.EntityType.INTERACTION.create(mc.level, EntitySpawnReason.COMMAND); e.setId(number++); e.setPos(m.eye.x, m.eye.y, m.eye.z); mc.level.addEntity(e); CAST.put("~ink", e); ROLE.put("~ink", "~ink"); }
            e.setPos(m.eye.x, m.eye.y, m.eye.z); e.setOldPosAndRot(); SkyInk.light(m.ink); SkyInk.things = things; SkyInk.ink = m.ink; for (double[] g : m.glows) { int c = (int) g[4]; SkyFire.GLOWS.add(new float[]{(float) g[0], (float) g[1], (float) g[2], (float) g[3], (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, (float) g[5]}); }
        }
        List<Integer> others = null; for (Entity e : mc.level.entitiesForRendering()) if (e != mc.player && !CAST.containsValue(e)) { if (others == null) others = new ArrayList<>(); others.add(e.getId()); } if (others != null) for (int id : others) mc.level.removeEntity(id, Entity.RemovalReason.DISCARDED);                 // whoever else lives in that land is not in the picture
        for (var c : CAST.entrySet()) if (!here.contains(c.getKey())) { Entity e = c.getValue(); e.setPos(e.getX(), -4000, e.getZ()); e.setOldPosAndRot(); }
        Film.eye = new Vec3(m.eye.x, m.eye.y, m.eye.z); V3 f = m.look.forward(), u = m.look.up(); double yaw = Math.atan2(-f.x, f.z), h = Math.hypot(f.x, f.z), nose = Math.atan2(f.y, h);
        V3 right = new V3(-f.z, 0, f.x).norm(), up = right.cross(f).norm(); Film.yaw = (float) Math.toDegrees(yaw); Film.pitch = (float) -Math.toDegrees(nose); Film.roll = (float) Math.toDegrees(Math.atan2(-u.dot(right), u.dot(up))); Film.fov = (float) m.fov; Film.yaw += (float) (jx * m.fov / 1080); Film.pitch += (float) (jy * m.fov / 1080);                 // a fraction of a pixel to and fro, so that the moments of one picture smooth its edges
        Film.fog = m.fogTo > 0; Film.fogFrom = (float) m.fogFrom; Film.fogTo = (float) m.fogTo; Film.fogRgb = m.fogRgb; Film.fogOwn = (float) m.fogSky; hour(m.hour); mc.level.setRainLevel((float) m.rain); mc.options.particles().set(m.rain > 0 ? net.minecraft.server.level.ParticleStatus.MINIMAL : net.minecraft.server.level.ParticleStatus.ALL);       // what splashes on the road is drawn afterwards: the game's own drops are squares before a near eye
        lamps(m.lamps); lights(m.lights); Film.on = true;
    }
    /** Any machine as a puppet: on the ground the script gives it, with its levers where the script has them, everything else at rest. */
    private static void stand(com.monolith.f35b.entity.Heavy h, Entity e, SkyScript.Act a) {
        V3 c = a.p.add(a.q.rot(new V3(0, com.monolith.f35b.entity.Breakup.height(e), 0))); e.setPos(c.x, c.y, c.z); e.setOldPosAndRot(); float[] v = h.frozen(); v[0] = (float) a.q.x; v[1] = (float) a.q.y; v[2] = (float) a.q.z; v[3] = (float) a.q.w;
        if (e instanceof com.monolith.f35b.entity.PickupEntity) for (int i = com.monolith.f35b.entity.PickupEntity.SEAT; i < v.length; i++) v[i] = -1;
        if (a.gone != 0) { float g = (float) a.gone; if (e instanceof TankEntity) v[TankEntity.TRACK_L] = v[TankEntity.TRACK_R] = g; else if (e instanceof com.monolith.f35b.entity.RigEntity) v[com.monolith.f35b.entity.RigEntity.ROLL_L] = v[com.monolith.f35b.entity.RigEntity.ROLL_R] = g; else if (e instanceof com.monolith.f35b.entity.PickupEntity w) v[com.monolith.f35b.entity.PickupEntity.ROLL] = g / (float) w.spec.R; else if (e instanceof com.monolith.f35b.entity.TruckEntity) v[com.monolith.f35b.entity.TruckEntity.ROLL] = g / 0.6f; }
        for (var k : a.ch.entrySet()) if (k.getKey() < v.length) v[k.getKey()] = k.getValue().floatValue(); h.thaw(v, a.q, a.q); h.rigid().pos = c; h.rigid().vel = V3.ZERO;
        if (e instanceof com.monolith.f35b.entity.HeliEntity t) t.spin = t.spinOld = (float) (now / 1e9 * 32.4 * v[com.monolith.f35b.entity.HeliEntity.ROTOR] % 6283.1853);
    }
    /** The threads off the wing tips lie where the tips have been: the script is asked where that was. */
    private static void wet(SkyScript.Moment m) {
        double th = Math.PI * m.hour / 12000; SkyFire.sun = new org.joml.Vector3f((float) Math.cos(th), (float) Math.max(0.15, Math.sin(th)), 0.12f).normalize();
        for (var q : m.trails) SkyFire.THREADS.add(new SkyFire.Thread3(SkyFire.round(q.p()), (float) q.w0(), (float) q.w1(), (float) q.a()));
        for (double[] q : m.puffs) { float[] x = new float[q.length]; for (int i = 0; i < x.length; i++) x[i] = (float) q[i]; SkyFire.PUFFS.add(x); } SkyFire.FLARES.addAll(m.flares); SkyFire.FLASHES.addAll(m.flashes); SkyFire.PLATES.addAll(m.plates); SkyFire.plate = m.plateRgb;
        Map<String, SkyScript.Act> wet = new HashMap<>(); for (var a : m.cast) if (a.on && a.trail > 0) wet.put(a.key, a);
        if (!wet.isEmpty()) {
            int n = 19; double step = 0.037; Map<String, V3[][]> way = new HashMap<>(); for (String k : wet.keySet()) way.put(k, new V3[2][n]);
            for (int i = 0; i < n; i++) { var then = i == 0 ? m : film.within(shot, shown - i * step); for (var a : then.cast) { V3[][] w = way.get(a.key); if (w != null) for (int k = 0; k < 2; k++) w[k][i] = a.at((k == 0 ? -1 : 1) * wet.get(a.key).trail, 0.03, -1.7); } }
            for (var w : way.values()) for (V3[] t : w) { int have = 0; while (have < n && t[have] != null) have++; if (have > 1) SkyFire.THREADS.add(new SkyFire.Thread3(SkyFire.round(java.util.Arrays.copyOf(t, have)), 0.05f, 0.24f, 0.50f)); }
        }
        for (var a : m.cast) if (a.on && a.id.equals("missile")) { V3[] way = new V3[15]; int have = 0; for (int i = 0; i < way.length; i++) { var then = i == 0 ? m : film.within(shot, shown - i * 0.045); var b = then.get(a.key); if (b == null) break; way[have++] = b.at(0, 0, -1.9); } if (have > 1) SkyFire.THREADS.add(new SkyFire.Thread3(SkyFire.round(java.util.Arrays.copyOf(way, have)), 0.16f, 0.80f, 0.85f)); }
        java.util.Random r = new java.util.Random(now); for (var a : m.cast) if (a.on) {
            for (int i = 0; i < 26 * a.mist; i++) { double k = i % 2 == 0 ? 1 : -1; V3 p = a.at(k * a.trail * (0.14 + 0.52 * r.nextDouble()), 0.25 + 0.75 * r.nextDouble(), 0.6 - 4.6 * r.nextDouble()); SkyFire.PUFFS.add(new float[]{(float) p.x, (float) p.y, (float) p.z, (float) (0.55 + 0.95 * r.nextDouble()), (float) (0.13 + 0.12 * r.nextDouble())}); }
            if (a.cone > 0) SkyFire.CONES.add(new SkyFire.Cone(a.p, a.q, (float) a.cone, 1));
        }
    }
    private static void sit(Entity seat, Entity who) {
        try { var f = AircraftEntity.class.getDeclaredField("CREW"); f.setAccessible(true); var y = (com.monolith.f35b.entity.Seats.Sync) f.get(null); seat.getEntityData().set(y.who()[0], who.getId()); } catch (ReflectiveOperationException e) { say("WRONG: nobody can be seated: " + e); }
    }
    /** How far his legs have swung and how wide: the game keeps that to itself. Its numbers in their order: the pace a tick ago, the pace, the way. */
    private static void stride(SoldierEntity r, float way, float pace) {
        try {
            if (legs == null) { List<java.lang.reflect.Field> l = new ArrayList<>(); for (var f : r.walkAnimation.getClass().getDeclaredFields()) if (f.getType() == float.class && !java.lang.reflect.Modifier.isStatic(f.getModifiers())) { f.setAccessible(true); l.add(f); } legs = l.toArray(new java.lang.reflect.Field[0]); }
            legs[0].setFloat(r.walkAnimation, pace); legs[1].setFloat(r.walkAnimation, pace); legs[2].setFloat(r.walkAnimation, way);
        } catch (ReflectiveOperationException e) { say("WRONG: his legs: " + e); }
    }
    private static java.util.BitSet lit = new java.util.BitSet();
    /** The lamps along the strip: blocks of this side alone that burn or do not. */
    private static void lamps(java.util.BitSet want) {
        if (!at.equals("base") || want.equals(lit)) return;
        for (int i = 0; i < SkyShots.LAMPS; i++) if (want.get(i) != lit.get(i)) for (int k = -1; k <= 1; k += 2)
            mc.level.setBlock(lamp(i, k), net.minecraft.world.level.block.Blocks.REDSTONE_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT, want.get(i)), 19);
        lit = (java.util.BitSet) want.clone(); fresh = true;
    }
    private static final Map<net.minecraft.core.BlockPos, Integer> LIGHTS = new HashMap<>();
    /** Light without a lamp, where the script wants it: blocks of this side alone that nobody sees. */
    private static void lights(List<double[]> want) {
        Map<net.minecraft.core.BlockPos, Integer> now = new HashMap<>(); for (double[] w : want) now.put(net.minecraft.core.BlockPos.containing(w[0], w[1], w[2]), (int) w[3]); if (now.equals(LIGHTS)) return;
        for (var p : LIGHTS.keySet()) if (!now.containsKey(p)) mc.level.setBlock(p, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 19);
        for (var p : now.entrySet()) if (!p.getValue().equals(LIGHTS.get(p.getKey()))) mc.level.setBlock(p.getKey(), p.getValue() >= 100 ? net.minecraft.world.level.block.Blocks.OCHRE_FROGLIGHT.defaultBlockState() : net.minecraft.world.level.block.Blocks.LIGHT.defaultBlockState().setValue(net.minecraft.world.level.block.LightBlock.LEVEL, p.getValue()), 19);      // a hundred: a lamp that is seen
        LIGHTS.clear(); LIGHTS.putAll(now); fresh = true;
    }
    private static boolean fresh;
    private static net.minecraft.core.BlockPos lamp(int i, int side) { return net.minecraft.core.BlockPos.containing(SkyShots.BASE.x + 10 + i * SkyShots.LAMP_STEP, SkyShots.BASE.y + 0.1, side * SkyShots.LAMP_SIDE); }

    // ------------------------------------------------------------------ the places
    private static String at = "";
    private static final Set<String> BUILT = new HashSet<>();
    private static void order(String line) { var s = mc.getSingleplayerServer(); s.submit(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), line)).join(); }
    /** Land that is made while one waits: until no more of it has come for some seconds. */
    private static void grown(int most) { long end = System.currentTimeMillis() + most * 1000L; int was = -1, calm = 0, n = 0; while (System.currentTimeMillis() < end && calm < 20) { sleep(500); n = get(() -> mc.level.getChunkSource().getLoadedChunksCount()); calm = n == was && n > 400 ? calm + 1 : 0; was = n; } say("chunks here " + n); }
    private static void settle(int most) { long end = System.currentTimeMillis() + most * 1000L; int calm = 0; while (System.currentTimeMillis() < end && calm < 8) { sleep(250); calm = get(() -> mc.levelRenderer.hasRenderedAllSections()) ? calm + 1 : 0; } }
    /**
     * What the lamps give is reckoned beside the game. A piece of land that nobody stands near is put away again before its turn comes, and so some of it stayed
     * dark: now that it is here to stay every lamp is asked once more, and all the light is sent over again.
     */
    private static void relight(String set) {
        var srv = mc.getSingleplayerServer(); int[] b = new int[24]; int n = 0, go = 0; boolean dark = true;
        for (; go < 9 && dark; go++) {
            {                       // asking is not enough, and what is dark need not be where it is looked for: they are all taken out and put back, then the light has to begin anew
                var was = srv.submit(() -> { var l = srv.overworld(); var k = new java.util.HashMap<net.minecraft.core.BlockPos, net.minecraft.world.level.block.state.BlockState>(); for (var q : FeastLay.LAMPS) if (l.isLoaded(q)) { k.put(q, l.getBlockState(q)); l.setBlock(q, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 18); } return k; }).join();
                sleep(3000); for (int i = 0; i < 80 && srv.submit(() -> srv.overworld().getLightEngine().hasLightWork()).join(); i++) sleep(250); srv.submit(() -> was.forEach((q, s) -> srv.overworld().setBlock(q, s, 18))).join(); sleep(1000);
            }
            srv.submit(() -> { var l = srv.overworld(); for (var q : FeastLay.LAMPS) if (l.isLoaded(q)) l.getChunkSource().getLightEngine().checkBlock(q); }).join(); sleep(2500); for (int i = 0; i < 80 && srv.submit(() -> srv.overworld().getLightEngine().hasLightWork()).join(); i++) sleep(250); sleep(1000);
            n = srv.submit(() -> { var l = srv.overworld(); int k = 0; for (var p : l.players()) { var c = p.chunkPosition(); for (int x = -11; x <= 11; x++) for (int z = -11; z <= 11; z++) if (l.getChunkSource().getChunkNow(c.x + x, c.z + z) != null) { p.connection.send(new net.minecraft.network.protocol.game.ClientboundLightUpdatePacket(new net.minecraft.world.level.ChunkPos(c.x + x, c.z + z), l.getLightEngine(), null, null)); k++; } } return k; }).join(); sleep(2500);
            if (!set.equals("yard")) { dark = false; continue; }
            // along the table, and along the way the tank goes round the tree
            run(() -> { for (int i = 0; i < 8; i++) b[i] = bright(FeastSet.YARD.x - 7 + 2 * i, FeastSet.YARD.y + 1.2, FeastSet.YARD.z - 1); for (int i = 8; i < 24; i++) { double t = (i - 8) * Math.PI / 8; b[i] = bright(FeastSet.TREE.x + Math.cos(t) * 21.5, FeastSet.TREE.y + 2.2, FeastSet.TREE.z + Math.sin(t) * 21.5); } });
            dark = false; for (int q : b) dark |= q < 5;
        }
        say((dark ? "WRONG: it is dark in the yard: " : "") + "light sent once more for " + n + " chunks, asked " + go + " times; along the table and round the tree " + java.util.Arrays.toString(b));
    }
    private static int bright(double x, double y, double z) { return mc.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, net.minecraft.core.BlockPos.containing(x, y, z)); }
    /** Is this a place in the land that the game itself makes? */
    static boolean real(String set) { return set.equals("gorge") || set.equals("ridge") || set.equals("bend") || set.equals("south"); }
    private static void go(String set) {
        if (set.equals(at)) return; at = set; free(); strike(); dismiss(); lit = new java.util.BitSet(); LIGHTS.clear();
        V3 p = switch (set) { case "base" -> SkyShots.BASE.add(new V3(90, 26, 30)); case "sea" -> SkyShots.SEA.add(new V3(0, 40, 0)); case "field" -> SkyShots.FIELD.add(new V3(0, 60, 30)); case "gorge" -> SkyShots.GORGE; case "ridge" -> SkyShots.RIDGE; case "bend" -> SkyShots.BEND; case "south" -> SkyShots.SOUTH; case "yard" -> FeastSet.YARD.add(new V3(0, 14, 4)); case "hill" -> FeastSet.HILL.add(new V3(190, 50, 0)); case "feastsea" -> FeastShots.SEA.add(new V3(0, 40, 0)); case "mono" -> MonoSet.C.add(new V3(0, 90, 60)); case "zone" -> ZoneSet.C.add(new V3(0, 70, -10)); case "hall" -> ZoneSet.HALL.add(new V3(0, 20, 0)); default -> SkyShots.AIR.add(new V3(0, 230, 0)); };
        long t0 = System.currentTimeMillis(); int far = switch (set) { case "base", "field" -> 18; case "gorge", "ridge", "bend", "south" -> 24; case "sea" -> 30; case "yard" -> 10; case "hill" -> 20; case "feastsea" -> 24; case "mono" -> 24; case "zone" -> 22; case "hall" -> 8; default -> 22; }; run(() -> { mc.options.renderDistance().set(far); mc.options.broadcastOptions(); });                                    // the server sends as much land as it is asked for, and it has to be told
        if (BUILT.add(set)) { var srv = mc.getSingleplayerServer(); srv.submit(() -> { var l = srv.overworld(); switch (set) { case "base" -> { SkySet.base(l, (int) SkyShots.BASE.x, (int) SkyShots.BASE.z); for (int i = 0; i < SkyShots.LAMPS; i++) for (int k = -1; k <= 1; k += 2) l.setBlock(lamp(i, k), net.minecraft.world.level.block.Blocks.REDSTONE_LAMP.defaultBlockState(), 18); } case "sea" -> SkySet.sea(l, (int) SkyShots.SEA.x, (int) SkyShots.SEA.z, far + 3); case "field" -> SkySet.field(l, (int) SkyShots.FIELD.x, (int) SkyShots.FIELD.z); case "yard" -> FeastLay.lay(l, FeastSet::yard); case "hill" -> FeastLay.lay(l, FeastSet::hill); case "mono" -> FeastLay.lay(l, MonoSet::plain); case "zone" -> FeastLay.lay(l, ZoneSet::zone); case "hall" -> FeastLay.lay(l, ZoneSet::hall); case "feastsea" -> SkySet.sea(l, (int) FeastShots.SEA.x, (int) FeastShots.SEA.z, far + 3); case "air" -> SkySet.none(l, (int) SkyShots.AIR.x, (int) SkyShots.AIR.z, far + 3); default -> { } } return 0; }).join(); say("laid " + set + ", " + (System.currentTimeMillis() - t0) / 1000 + " s"); }
        if (set.equals("yard")) { int X = (int) FeastSet.YARD.x; for (int y = -64; y < 96; y += 80) order("fillbiome " + (X - 176) + " " + y + " -192 " + (X + 176) + " " + (y + 79) + " 144 minecraft:snowy_taiga"); }
        if (set.equals("zone")) { int X = (int) ZoneSet.C.x; order("gamerule max_block_modifications 90000000"); for (int y = -64; y < 96; y += 80) for (int x = X - 320; x < X + 320; x += 160) order("fillbiome " + x + " " + y + " -320 " + (x + 159) + " " + (y + 79) + " 320 minecraft:swamp"); }
        if (set.equals("mono")) { int X = (int) MonoSet.C.x; order("gamerule max_block_modifications 90000000"); for (int y = -64; y < 96; y += 80) for (int x = X - 352; x < X + 352; x += 176) order("fillbiome " + x + " " + y + " -352 " + (x + 175) + " " + (y + 79) + " 352 minecraft:desert"); }
        order(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f 90 20", p.x, p.y, p.z)); sleep(4000);
        if (real(set)) grown(420);
        if (set.equals("yard") || set.equals("hill") || set.equals("mono") || set.equals("zone") || set.equals("hall")) relight(set);
        settle(real(set) ? 420 : 120); say("the set " + set + " stands, " + (System.currentTimeMillis() - t0) / 1000 + " s, sections drawn " + get(() -> mc.levelRenderer.hasRenderedAllSections()));
    }

    // ------------------------------------------------------------------ one shot
    private static volatile double jx, jy; private static final double[][] JOG = {{-0.25, -0.125}, {0.25, 0.125}, {0.125, -0.25}, {-0.125, 0.25}};
    private static double shown;                      // the second of the shot that is on the screen
    private static SkyScript film; private static int shot;
    private static final SkyScript.Fx FX = (kind, p, v) -> {
        var t = switch (kind) { case "flame" -> Fx.FLAME; case "ball" -> Fx.BALL; case "great" -> Fx.GREAT_BALL; case "burst" -> Fx.EXPLOSION_EMITTER; case "thin" -> Fx.SMOKE; case "smoke" -> Fx.LARGE_SMOKE; case "soot" -> Fx.SOOT; case "cloud" -> Fx.GREAT_SOOT; case "haze" -> Fx.CAMPFIRE_COSY_SMOKE;
            case "column" -> Fx.CAMPFIRE_SIGNAL_SMOKE; case "dust" -> Fx.CLOUD; case "drop" -> Fx.DROP; case "ember" -> Fx.LAVA; case "spark" -> Fx.ELECTRIC_SPARK; case "flare" -> Fx.FIREWORK; case "splash" -> Fx.SPLASH; case "thread" -> net.minecraft.core.particles.ParticleTypes.POOF; default -> throw new IllegalArgumentException(kind); };
        mc.level.addAlwaysVisibleParticle(t, true, p.x, p.y, p.z, v.x, v.y, v.z);
    };
    /** Puts the shot at a second of it and draws that picture; the game's clock goes on by so much before the next. */
    private static void picture(double s, Runnable first) {
        frame(() -> { if (first != null) first.run(); shown = s; place = () -> put(film.within(shot, shown)); place.run(); });
        if (fresh) { fresh = false; for (int i = 0; i < 40; i++) { frame(() -> place.run()); if (get(() -> mc.levelRenderer.hasRenderedAllSections()) && i > 2) break; } }
        else for (int i = 0; i < 14 && !get(() -> mc.levelRenderer.hasRenderedAllSections()); i++) frame(() -> place.run());
        for (int i = 0; i < 400 && get(() -> com.monolith.f35b.client.suit.Liveries.busy()); i++) { sleep(10); frame(() -> place.run()); }      // the paint has to be dry                 // land that has just come into sight is drawn before the picture is taken
    }
    private static boolean ticking;
    private static void ticks() {
        if (ticking) return; ticking = true;
        run(() -> ClientTickEvents.END_CLIENT_TICK.register(m -> { if (place == null || film == null) return; var t = film.take(shot).tick(); if (t != null) t.at(shown, shown / SkyScript.BEAT, FX); }));
    }
    private static void pass(double seconds) { now += Math.round(seconds * 1e9); }

    /** Which film it is. */
    private static String which = "sky"; private static boolean feast() { return !which.equals("sky"); }
    private static void ready(boolean up) {
        hook(); options(16); ticks(); film = new SkyScript(up, which); SkyFire.local = feast(); if (feast()) run(SkyInk::mate); window(up ? 1080 : 1920, up ? 1920 : 1080);
        for (String g : new String[]{"advance_time false", "advance_weather false", "spawn_mobs false", "max_block_modifications 9000000"}) order("gamerule " + g); order("weather clear"); order("gamemode spectator @a"); tellIris();
    }
    /** Three pictures of every shot: how it looks. */
    static void stills(boolean up, String only) {
        ready(up); List<String> want = only == null || only.isEmpty() ? null : List.of(only.split(","));
        for (int i = 0; i < film.size(); i++) {
            var t = film.take(i); String asked = want == null ? t.name() : want.stream().filter(x -> x.equals(t.name()) || x.startsWith(t.name() + "@")).findFirst().orElse(null); if (asked == null) continue;
            try {
                go(t.set()); hold(); run(() -> mc.particleEngine.clearParticles()); shot = i; double len = t.beats() * SkyScript.BEAT; long t0 = System.nanoTime(); int n = 0; double s = -0.9; double[] marks = asked.contains("@") ? java.util.Arrays.stream(asked.split("@")[1].split("\\+")).mapToDouble(Double::parseDouble).toArray() : t.beats() <= 1 ? new double[]{0.5} : new double[]{0.04, 0.5, 0.96}; int k = 0;      // "noon@.25+.4": at these parts of it
                while (k < marks.length) { double to = marks[k] * len; if (to - s > 1.0) s = to - 1.0; while (s < to - 1e-6) { double d = Math.min(0.05, to - s); pass(d * t.pace()); s += d; picture(s, null); n++; } for (int j = 0; j < 4; j++) { pass(0.0005); picture(s, null); } still(String.format("st_%02d_%s_%d%s", i, t.name(), k, up ? "u" : ""), 92); k++; }
                free(); say(String.format(Locale.ROOT, "still %s: %d pictures, %.2f s each", t.name(), n, (System.nanoTime() - t0) / 1e9 / Math.max(1, n)));
            } catch (Throwable e) { free(); say("WRONG: shot " + t.name() + ": " + e); e.printStackTrace(); }
            strike();
        }
        window(1280, 720);
    }

    // ------------------------------------------------------------------ and as it goes into the film
    private static final int[] LIGHT = new int[256]; private static final byte[] DARK = new byte[4097];
    static { for (int i = 0; i < 256; i++) LIGHT[i] = (int) Math.round(Math.pow(i / 255.0, 2.2) * 65535); for (int i = 0; i <= 4096; i++) DARK[i] = (byte) Math.round(Math.pow(i / 4096.0, 1 / 2.2) * 255); }
    /** One picture of the film while the shutter is open: the light of all its moments together. */
    private static final class Open {
        final String name; final int of, fine; int have; int[] sum; int w, h;
        Open(String name, int of, int fine) { this.name = name; this.of = of; this.fine = fine; }
        synchronized boolean take(NativeImage im) {
            w = im.getWidth(); h = im.getHeight(); int n = w * h; if (sum == null) sum = new int[n * 3]; long at = im.getPointer();
            for (int i = 0, j = 0; i < n; i++) { int c = org.lwjgl.system.MemoryUtil.memGetInt(at + i * 4L); sum[j++] += LIGHT[c & 255]; sum[j++] += LIGHT[c >> 8 & 255]; sum[j++] += LIGHT[c >> 16 & 255]; }
            return ++have == of;
        }
        void write() throws java.io.IOException {
            NativeImage o = new NativeImage(w, h, false); try { long to = o.getPointer(); int n = w * h; double k = 4096.0 / 65535 / of; for (int i = 0, j = 0; i < n; i++) { int r = DARK[(int) (sum[j++] * k + 0.5)] & 255, g = DARK[(int) (sum[j++] * k + 0.5)] & 255, b = DARK[(int) (sum[j++] * k + 0.5)] & 255; org.lwjgl.system.MemoryUtil.memPutInt(to + i * 4L, 0xFF000000 | b << 16 | g << 8 | r); } Files.write(shots().resolve(name + ".jpg"), Pics.jpeg(o, fine)); } finally { o.close(); } sum = null;
        }
    }
    private static final AtomicInteger open = new AtomicInteger(); private static volatile int written;
    private static void expose(Open o, java.util.concurrent.ExecutorService pool) {
        open.incrementAndGet();
        Consumer<NativeImage> got = im -> { boolean full; try { full = o.take(im); } finally { im.close(); } if (full) pool.execute(() -> { try { o.write(); written++; } catch (Exception e) { say("WRONG: picture " + o.name + ": " + e); } finally { open.addAndGet(-o.of); } }); };
        Screenshot.takeScreenshot(mc.getMainRenderTarget(), 1, got);
    }
    /** @param moments how many moments make one picture, @param shutter how much of a picture's time it is open */
    static void roll(boolean up, String only, int w, int h, int fps, int often, double shutter, int fine) throws Exception {
        ready(up); window(w, h); Files.createDirectories(shots()); Map<String, Integer> want = new HashMap<>(); Map<String, int[]> piece = new HashMap<>(); for (String n : only.split(",")) { String[] c = n.split(":"), q = c[0].split("\\*"); want.put(q[0], q.length > 1 ? Integer.parseInt(q[1]) : often); if (c.length > 2) piece.put(q[0], new int[]{Integer.parseInt(c[1]), Integer.parseInt(c[2])}); } var pool = java.util.concurrent.Executors.newFixedThreadPool(2, r -> { Thread t = new Thread(r, "film pictures"); t.setDaemon(true); return t; });
        for (int i = 0; i < film.size(); i++) {
            var t = film.take(i); if (!want.containsKey(t.name())) continue; final int moments = want.get(t.name());
            go(t.set()); hold(); run(() -> mc.particleEngine.clearParticles()); shot = i; long t0 = System.nanoTime(); int a = (int) Math.round(film.start(i) * fps), b = (int) Math.round((film.start(i + 1) + (i + 1 == film.size() ? 1.3 : 0)) * fps); if (piece.containsKey(t.name())) { int[] c = piece.get(t.name()); b = Math.min(b, a + c[1]); a += c[0]; } double first = a / (double) fps - film.start(i), s = first - 1.0; written = 0;
            while (s < first - 0.011) { double d = Math.min(0.05, first - 0.01 - s); pass(d * t.pace()); s += d; picture(s, null); } for (int j = 0; j < 8; j++) { pass(0.0004); picture(first - 0.01, null); }
            Open[] last = {null};
            for (int f = a; f < b; f++) {
                Open o = new Open(String.format("%s_%05d", up ? "u" : "w", f), moments, fine);
                for (int k = 0; k < moments; k++) { double to = f / (double) fps - film.start(i) + k * shutter / moments / fps; pass((to - s) * t.pace()); s = to; if (moments > 1) { jx = JOG[k % 4][0]; jy = JOG[k % 4][1]; } Open was = last[0]; picture(s, was == null ? null : () -> expose(was, pool)); last[0] = o; }
                for (int j = 0; j < 6000 && open.get() > moments * 4; j++) sleep(5);
            }
            jx = jy = 0; Open was = last[0]; picture(s, () -> expose(was, pool)); picture(s, null); picture(s, null); for (int j = 0; j < 6000 && open.get() > 0; j++) { if (j % 100 == 99) picture(s, null); sleep(10); }
            free(); strike(); double took = (System.nanoTime() - t0) / 1e9; say(String.format(Locale.ROOT, "%s: rolled %s: %d pictures of %d, %.0f s, %.2f s a moment", written == b - a ? "ok" : "WRONG", t.name(), written, b - a, took, took / Math.max(1, (b - a) * moments)));
        }
        window(1280, 720);
    }
    /** The fire of the engines in every way there is to draw it, at night, at sunrise and over the clouds. */
    static void glow() {
        ready(false); String[] who = {"fire", "climb", "name2"}; double[] when = {0.9, 0.16, 0.3};
        for (int i = 0; i < who.length; i++) try {
            int k = film.index(who[i]); go(film.take(k).set()); hold(); shot = k;
            for (int way = 0; way <= SkyFire.KINDS.length; way++) { SkyFire.kind = way; for (int j = 0; j < 5; j++) { pass(0.004); picture(when[i], null); } still("glow_" + who[i] + "_" + way, 92); }
            free();
        } catch (Throwable e) { free(); say("WRONG: glow " + who[i] + ": " + e); e.printStackTrace(); }
        SkyFire.kind = 1; strike(); window(1280, 720);
    }
    /** Do the shots of this group want real land under them? */
    static boolean wild(String group) {
        if (group == null || !group.startsWith("sky")) return false; SkyScript f = new SkyScript(false);
        try (var in = Sky.class.getResourceAsStream("/sky.txt")) { for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) { String[] w = l.trim().split("\\s+"); if (w.length > 3 && w[0].equals(group)) for (String n : w[w.length - 1].split(",")) { String set = f.take(f.index(n.split("[*:]")[0])).set(); if (real(set)) return true; } } } catch (Exception e) { say("WRONG: the list: " + e); }
        return false;
    }
    /** What this machine is to do stands in a list beside the trials, a line for every group: "sky3 roll wide 60 4 swan,spirit". */
    static void play(String group) throws Exception {
        which = group.startsWith("feast") ? "feast" : group.startsWith("mono") ? "mono" : "sky";
        try (var in = Sky.class.getResourceAsStream("/" + which + ".txt")) {
            for (String l : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
                String[] w = l.trim().split("\\s+"); if (w.length < 3 || !w[0].equals(group)) continue; boolean up = w[2].equals("tall"); say("sky: " + l.trim());
                if (w[1].equals("glow")) glow(); else if (w[1].equals("stills")) stills(up, w.length > 3 ? w[3] : ""); else if (w[1].equals("roll")) roll(up, w[5], up ? 1080 : 1920, up ? 1920 : 1080, Integer.parseInt(w[3]), Integer.parseInt(w[4]), 0.6, 94); else if (w[1].equals("draft")) roll(up, w[5], up ? 405 : 720, up ? 720 : 405, Integer.parseInt(w[3]), Integer.parseInt(w[4]), 0.6, 88); return;
            }
        }
        throw new IllegalStateException("the list has no line for " + group);
    }
}
