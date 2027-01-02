package com.monolith.f35b.client.trailer;

import com.monolith.f35b.client.os.Cast;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.trailer.Emblem;
import com.monolith.f35b.trailer.Lot;
import com.monolith.f35b.trailer.Pitch;
import com.monolith.f35b.trailer.Plan;
import com.monolith.f35b.trailer.Script;
import com.monolith.f35b.trailer.UltraScript;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The eye of the trailer. The server stages the film; this side looks at it: the camera goes along the keys of the script, the hand and everything written
 * on the screen are gone, the keys of the player move nothing, the hour and the weather are those of the shot, and the titles are laid over the picture.
 * It counts the same ticks as the server and puts the column exactly where the script has it, so that what the camera follows does not tremble.
 */
public final class Film {
    /** A film is on: the camera, the lens and the sky are the script's. */
    public static boolean on;
    public static Vec3 eye = Vec3.ZERO;
    /** Degrees; the roll is a quarter turn for an upright film. */
    public static float yaw, pitch, roll, fov = 70;
    /** How far the propeller of the old one on the plinth has turned, in degrees. */
    public static float prop;
    private static float white, black;
    /** The mist of the shot, for the mixin that makes it: whether there is any, where it begins and where nothing is seen any more, its colour and how much of that is its own. */
    public static boolean fog; public static float fogFrom, fogTo, fogOwn; public static int fogRgb;
    /** The second film: the man it is about, as the server numbers him. */
    private static int man = -1, jet = -1;
    public static int first() { return first; }
    public static int last() { return last; }
    public static boolean ultra() { return on && plan != null && plan.ultra(); }

    private static Plan plan;
    private static int first, last, only;
    private static boolean upright, flip, music;
    /** The other way to an upright film: the picture stays as it is and only its middle is meant, a strip nine wide and sixteen high. */
    private static boolean safe;
    /** This game's ticks, and the one on which the film's tick 0 falls. */
    private static long ticks, zero;
    /**
     * The second film runs slow in places: there a tick of the game is worth several of the film. What the film is ahead of the game's ticks by that, the worth of the last
     * tick, and whether somebody else sets the pace of the game (then the film's plan says where it is slow; otherwise the pace the game is running at says it).
     */
    private static double extra, worth = 1; private static boolean paced, held;
    /** The tick of the film the server begins to stage at: nothing before it is slow or stands still. How often this side was put back because it had run ahead of the server. */
    private static int pre, pulled;
    /** The tick of the film this side is at. */
    private static double now() { return ticks - zero + extra; }
    /** The clock on the wall when this side was told of the film, and how many ticks it has had to skip since to keep up with it. */
    private static long toldAt; private static int skipped;
    private static double time;
    private static int[] units = {}, flight = {};
    private static final Script.Cam CAM = new Script.Cam();
    private static final Script.Pose POSE = new Script.Pose(), WAS = new Script.Pose();
    private static final java.util.Random RANDOM = new java.util.Random();

    /** What the player had set, to be put back afterwards. */
    private static Integer hadDistance; private static Boolean hadHide; private static CameraType hadView; private static CloudStatus hadClouds; private static ParticleStatus hadParticles; private static Double hadEntities, hadGamma;
    private static net.minecraft.client.PrioritizeChunkUpdates hadBuilder;
    /** The tick of the film at which this side was told of it: the dark before the first picture begins here. */
    private static double begun;
    /** The music: read from the player's own disk while the screen is still dark. */
    private static volatile byte[] score; private static volatile String scoreNote = ""; private static boolean scored; private static int drift;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Film::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> mc.execute(() -> stop(mc, false)));
    }
    public static boolean upright() { return on && upright && !safe; }
    /** The tick of the film that is on the screen, and the shot it belongs to: for whoever takes pictures of it. */
    public static double time() { return time; }
    public static int shot() { return !on || plan == null ? -1 : plan.at((int) Math.floor(time)); }
    public static Plan plan() { return plan; }
    public static String note() { return scoreNote; }
    public static int drift() { return drift; }
    /** How many ticks this side has skipped to keep up with the clock: for whoever tests it. */
    public static int skipped() { return skipped; }
    /** How many ticks this side was put back because it had run ahead of the server: nought when all is well. */
    public static int pulled() { return pulled; }

    /** From the server: a film begins, or it is over. */
    public static void told(CompoundTag t) {
        Minecraft mc = Minecraft.getInstance();
        if (t.getStringOr("do", "").equals("sync")) {
            // The server says where the film is. Its word is a moment old when it gets here, never early: so this side may be behind it, but must not be behind by more than the wire takes.
            // If the server is ahead of this side's clock by a tick or more, this side was told of the film late (it stood still while the studio arrived) and moves up.
            if (on && byClock(mc)) {
                // The film goes by the clock on the wall: then the server's word is held against this side's own clock, not against its count of ticks. That count stands still
                // while the game does (a heavy picture, land arriving) and is made up a moment later; moved up for such a halt as well, this side would be ahead by the length
                // of every halt for the rest of the film. Its clock is only ever behind the server's by what the first word took to get here: that is what is made good, once.
                double ahead = t.getDoubleOr("at", -1e9) - (begun + (System.nanoTime() - toldAt) / 5.0e7);
                if (ahead >= 1 && ahead < 400) toldAt -= (long) (Math.floor(ahead) * 5.0e7);     // the clock moves up; the ticks follow it on their next
            } else if (on) {
                double ahead = t.getDoubleOr("at", -1e9) - now() - Math.max(0, worth - 1);      // where a tick is worth four, being three behind is being in step
                if (ahead >= 1 && ahead < 400) { int k = (int) Math.floor(ahead); zero -= k; skipped += k; toldAt -= (long) (k * 5.0e7); }
                // When somebody else sets the pace of the game, both sides count its ticks and nothing but this word holds them together: then this side must not be ahead either.
                // In step it is at the server's tick or one of its own ticks before it, never more than a tick of the film past it; two more than a whole tick of its own is out of step.
                else if (paced) { double lead = now() - t.getDoubleOr("at", 1e9); if (lead >= Math.max(1, worth) + 2 && lead < 400) { int k = (int) Math.floor(lead); zero += k; pulled += k; } }
            }
            return;
        }
        if (t.getStringOr("do", "").equals("can")) {                                             // the server asks whether this game knows a film: it answers for the ones it knows, and says nothing for the others
            if (Plan.ULTRA.equals(t.getStringOr("film", "")) && mc.player != null) mc.player.connection.sendCommand("trailer go");
            return;
        }
        if (!t.getStringOr("do", "").equals("play")) { stop(mc, true); return; }
        if (on) stop(mc, true);
        plan = Plan.of(t.getCompoundOrEmpty("plan")); first = t.getIntOr("first", 0); last = t.getIntOr("last", plan.total()); only = t.getIntOr("only", -1);
        upright = t.getBooleanOr("upright", false); flip = t.getBooleanOr("flip", false); music = t.getBooleanOr("music", true); safe = t.getBooleanOr("safe", false); if (safe) upright = true;
        pre = t.getIntOr("at", first); zero = ticks + t.getIntOr("in", Plan.LEAD) - pre; extra = 0; worth = 1; paced = t.getBooleanOr("paced", false); held = false; time = first - 1; begun = ticks - zero; toldAt = System.nanoTime(); skipped = 0; pulled = 0;
        units = t.getIntArray("units").orElse(new int[0]); flight = t.getIntArray("flight").orElse(new int[0]); man = t.getIntOr("man", -1); jet = t.getIntOr("jet", -1);
        var o = mc.options;
        hadHide = o.hideGui; hadView = o.getCameraType(); hadDistance = o.renderDistance().get(); hadClouds = o.cloudStatus().get(); hadParticles = o.particles().get(); hadEntities = o.entityDistanceScaling().get(); hadGamma = o.gamma().get(); hadBuilder = o.prioritizeChunkUpdates().get();
        o.hideGui = true; o.setCameraType(CameraType.FIRST_PERSON);
        if (hadDistance < 16) o.renderDistance().set(16);                                       // the whole lot, from wherever the eye stands in it: then no piece of land has to be drawn anew after a cut
        if (hadClouds == CloudStatus.OFF) o.cloudStatus().set(CloudStatus.FANCY);
        if (hadParticles != ParticleStatus.ALL) o.particles().set(ParticleStatus.ALL);
        if (hadEntities < 2.0) o.entityDistanceScaling().set(2.0);
        if (hadGamma < 1.0) o.gamma().set(1.0);                                                 // night is night, but what moves in it has to be seen on a phone
        o.broadcastOptions();
        Cast.stop(); Cast.unscore(); score = null; scored = false; scoreNote = ""; drift = 0;
        if (music) {
            Path named = FabricLoader.getInstance().getConfigDir().resolve(plan.music); String stem = plan.music.replaceFirst("\\.[A-Za-z0-9]+$", "");
            for (String end : new String[]{".mp3", ".ogg", ".wav"}) if (!Files.isRegularFile(named) && Files.isRegularFile(named.resolveSibling(stem + end))) named = named.resolveSibling(stem + end);   // whatever kind of file it is, as long as it bears the name
            Path f = named;
            Thread reader = new Thread(() -> {
                try { if (!Files.isRegularFile(f)) { scoreNote = "нет файла " + f.getFileName() + " в папке config"; return; } if (Files.size(f) > 64L << 20) { scoreNote = "файл музыки больше 64 МБ"; return; } score = Files.readAllBytes(f); }
                catch (java.io.IOException | RuntimeException e) { scoreNote = "музыка не читается: " + e.getMessage(); }
            }, "monolith trailer music");
            reader.setDaemon(true); reader.start();
        }
        on = true;
    }

    private static void stop(Minecraft mc, boolean told) {
        if (!on) return;
        on = false; Cast.unscore(); white = black = 0; fog = false; man = -1; jet = -1;
        var o = mc.options;
        if (hadHide != null) o.hideGui = hadHide; if (hadView != null) o.setCameraType(hadView);
        if (hadDistance != null && !hadDistance.equals(o.renderDistance().get())) o.renderDistance().set(hadDistance);
        if (hadBuilder != null && hadBuilder != o.prioritizeChunkUpdates().get()) o.prioritizeChunkUpdates().set(hadBuilder);
        if (hadClouds != null && hadClouds != o.cloudStatus().get()) o.cloudStatus().set(hadClouds);
        if (hadParticles != null && hadParticles != o.particles().get()) o.particles().set(hadParticles);
        if (hadEntities != null && !hadEntities.equals(o.entityDistanceScaling().get())) o.entityDistanceScaling().set(hadEntities);
        if (hadGamma != null && !hadGamma.equals(o.gamma().get())) o.gamma().set(hadGamma);
        hadGamma = null; hadHide = null; hadView = null; hadDistance = null; hadClouds = null; hadParticles = null; hadEntities = null; hadBuilder = null;
        if (mc.player != null) { o.broadcastOptions(); if (music && !scoreNote.isEmpty()) mc.player.displayClientMessage(Component.literal("Трейлер шёл без музыки: " + scoreNote), false); }
    }
    /** The player wants out: the server is asked to take him back, and the picture is his again at once. */
    private static void quit(Minecraft mc) { if (mc.player != null) mc.player.connection.sendCommand("trailer stop"); stop(mc, false); }

    /** Whether the film goes by the clock on the wall: the second one always, unless somebody else sets the pace of the game; the first one while the game runs at its own pace. */
    private static boolean byClock(Minecraft mc) {
        if (plan == null || mc.level == null) return false; var pace = mc.level.tickRateManager();
        return plan.ultra() ? !paced : pace.runsNormally() && Math.abs(pace.tickrate() - 20f) < 0.05f;
    }
    private static void tick(Minecraft mc) {
        ticks++;
        if (!on) return;
        if (mc.level == null || mc.player == null) { stop(mc, false); return; }
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen || mc.screen instanceof net.minecraft.client.gui.screens.ChatScreen) { mc.setScreen(null); quit(mc); return; }   // Esc, or a word to say: the film is over
        // The server stages by the clock on the wall and the music plays by it. This side counts its own ticks, and a game that has stood still for a moment (the land of the studio
        // arriving, a heavy picture) has lost some for good: everything would be seen late to the music from then on. So what was lost is skipped. A game told to run slower or faster is left alone.
        var pace = mc.level.tickRateManager();
        if (plan.ultra()) {
            // What this tick of the game is worth in ticks of the film. Before the tick the server begins to stage at, nothing is slow: the dark before a part of the film is not
            // a piece of the shot before it. And a game that stands still goes on ticking twenty times a second on this side whatever pace it was told to keep, while the server
            // counts at that pace: then a tick of this side is worth only so much of one of the film.
            boolean stood = held; held = !pace.runsNormally();
            double slow = UltraScript.pace(plan, Math.max(pre, now() - 1)); worth = paced ? 1 / slow : plan.slow < 0.999 && Math.abs(pace.tickrate() - 20 * plan.slow) < 0.05f ? 1 / plan.slow : 1;
            if (held) worth *= pace.tickrate() / 20;
            extra += worth - 1;
            if (stood && !held) extra += Math.rint(now()) - now();                               // it runs again: back on whole ticks, where the cuts are
        }
        // The second film goes by the clock on the wall all the way through, its slow shots and the beat that stands still included, unless somebody else sets the pace of the game:
        // otherwise what this side gains or loses while the pace changes under it (up to three ticks each time) would stay with it to the end, and the picture would be ahead of the music.
        if (byClock(mc)) {
            double late = begun + (System.nanoTime() - toldAt) / 5.0e7 - now() + Math.max(0, worth - 1);        // where a tick is worth four, its count is three ahead of the clock when it is in step
            if (late >= 2) { int k = (int) Math.floor(late - 1); zero -= k; skipped += k; }
            // After a short halt the game makes up for the ticks it missed, all at once, a moment later: with what was skipped for them this side would be ahead of the clock, the
            // picture ahead of the music and of what the server stages, by a tick or two more after every halt. So what it is ahead by is held back again.
            else if (late <= -2) { int k = (int) Math.floor(-late - 1); zero += k; skipped -= k; }
        } else toldAt = System.nanoTime() - (long) ((now() - begun) * 5.0e7);                    // while it is paced the wall clock is set by the ticks, so that nothing is skipped when it runs normally again
        int n = (int) Math.floor(now());
        if (n > last + 60) { stop(mc, false); return; }                                          // the server has not said that it is over: then it is over anyway
        mc.options.hideGui = true; if (mc.options.getCameraType() != CameraType.FIRST_PERSON) mc.options.setCameraType(CameraType.FIRST_PERSON);
        // Where the server lets this side see less than the whole lot (a dedicated server with a short view distance), land that comes back into view after a cut is drawn at once
        // if it is next to the eye, not a few pictures late. Where the whole lot is in view, all of it was drawn in the dark before the first picture, and the game's own way is left
        // alone: drawing at once would hold the picture up while the base is torn apart next to the eye.
        if (hadBuilder != null && n >= begun + 20) {
            var want = mc.options.getEffectiveRenderDistance() < 16 ? net.minecraft.client.PrioritizeChunkUpdates.NEARBY : hadBuilder;
            if (mc.options.prioritizeChunkUpdates().get() != want) mc.options.prioritizeChunkUpdates().set(want);
        }
        ClientLevel l = mc.level;
        if (plan.ultra()) UltraFilm.place(l, plan, now(), worth, units, man, jet);
        else for (int u = 0; u < units.length && u < Script.UNITS; u++) {
            Entity e = l.getEntity(units[u]); if (e == null) continue;
            // What is drawn until the next tick lies between tick n - 1 and tick n of the film, and a cut may fall exactly on tick n. A machine drawn between its place in the old picture
            // and its place in the new one would be seen sliding away for a twentieth of a second before every cut. So both ends are those of the picture that tick n - 1 belongs to.
            Script.unit(plan, n - 1, u, WAS); Script.unit(plan, n - 0.001, u, POSE); if (!POSE.shown || !WAS.shown) continue;
            if (e instanceof RigEntity r) { r.prevQ = WAS.q; r.st.pos = POSE.pos; r.st.q = POSE.q; } else if (e instanceof TankEntity k) { k.prevQ = WAS.q; k.st.pos = POSE.pos; k.st.q = POSE.q; }
            e.setPos(POSE.pos.x, POSE.pos.y, POSE.pos.z); e.xo = e.xOld = WAS.pos.x; e.yo = e.yOld = WAS.pos.y; e.zo = e.zOld = WAS.pos.z;
        }
        if (!plan.ultra() && n > plan.start[Plan.I] && n <= plan.start[Plan.J]) for (int i = 0; i < flight.length; i++) {
            Entity e = l.getEntity(flight[i]); if (e == null) continue;
            V3 was = Script.flight(plan, n - 1, i), at = Script.flight(plan, n - 0.001, i); e.setPos(at.x, at.y, at.z); e.xo = e.xOld = was.x; e.yo = e.yOld = was.y; e.zo = e.zOld = was.z;
        }
        sky(l);
        int shot = plan.at(Math.max(n, first));
        if (!plan.ultra() && shot >= 0 && shot < Plan.SHOTS.length && Script.snows(shot) && n >= first - 40) {
            Vec3 by = eye; if (n < first) { Script.cam(plan, first, upright, CAM); by = new Vec3(CAM.eye.x, CAM.eye.y, CAM.eye.z); }      // before the first picture it already snows where that picture will be taken
            for (int i = 0; i < 12; i++) l.addParticle(ParticleTypes.SNOWFLAKE, true, true, by.x + (RANDOM.nextDouble() - 0.5) * 30, Math.max(0.5, by.y - 2) + RANDOM.nextDouble() * 9, by.z + (RANDOM.nextDouble() - 0.5) * 30, -0.03 + RANDOM.nextGaussian() * 0.01, -0.05, 0.015);
        }
        if (music && !scored && n >= first) {
            scored = true; byte[] b = score;
            if (b != null && !Cast.score(b, (int) Math.round((plan.offset + n / 20.0) * 1000) + plan.shift, 1f)) scoreNote = "музыка не играет: формат не разобран";
            else if (b == null && scoreNote.isEmpty()) scoreNote = "музыка не успела прочитаться";
        }
        if (scored && Cast.scoreAt() >= 0 && n % 20 == 0) drift = Cast.scoreAt() - plan.shift - (int) Math.round((plan.offset + n / 20.0) * 1000);
        if (scored) Cast.scoreLoud((last - n) / 16f);                                             // the music is not cut off: it dies away under the last picture
        if (n % 20 == 0) mc.getMusicManager().stopPlaying();
    }
    /** The hour and the weather of the shot. Called every tick and again whenever the server says what time it is: the film's hour stands. */
    public static void sky(ClientLevel l) {
        if (!on || plan == null) return;
        if (plan.ultra()) { UltraFilm.sky(l, plan, Math.max(first, now())); return; }
        int shot = Math.max(0, Math.min(Plan.SHOTS.length - 1, plan.at((int) Math.max(first, ticks - zero))));
        l.getLevelData().setDayTime(Script.hour(shot)); l.setRainLevel(0); l.setThunderLevel(0);
    }

    /** Once a picture, before it is drawn: where the eye is now. */
    public static void frame(float pt) {
        if (!on || plan == null) return;
        time = now() - worth + pt * worth;
        if (time < first - 8 && time >= begun) {
            // In the dark before the first picture the eye stands high over the middle of the lot and looks all the way round it, and once straight down:
            // the game draws a piece of land when it is first looked at, and what is drawn now is not drawn late after a cut. Nothing of it is seen, and what is heard does not jump about.
            int step = (int) Math.floor((time - begun) / 4.0) % 13;
            eye = plan.ultra() ? new Vec3(Pitch.CX, 72, Pitch.CZ) : new Vec3(0.5, 72, 0.5); yaw = step == 12 ? 0 : step * 30; pitch = step == 12 ? 89 : 24; roll = 0; fov = 108; black = 1; white = 0;
            return;
        }
        if (plan.ultra()) { UltraScript.cam(plan, Math.max(first, Math.min(last - 0.001, time)), upright, CAM); if (CAM.follow != 0) UltraFilm.follow(Minecraft.getInstance().level, pt, CAM); }
        else Script.cam(plan, Math.max(first, Math.min(last - 0.001, time)), upright, CAM);
        black = time < first ? 1 : (float) CAM.black; white = time < first ? 0 : (float) CAM.white;
        double a = CAM.shake, t = time / 20.0;
        float sx = (float) (a * (Math.sin(t * 43.1) + 0.6 * Math.sin(t * 71.7 + 1.3)) * 0.6), sy = (float) (a * (Math.sin(t * 37.9 + 0.7) + 0.5 * Math.sin(t * 83.3)) * 0.45), sr = (float) (a * Math.sin(t * 29.3 + 2.1) * 0.4);
        eye = new Vec3(CAM.eye.x, CAM.eye.y, CAM.eye.z); yaw = CAM.yaw() + sy; pitch = Math.max(-89.5f, Math.min(89.5f, CAM.pitch() + sx)); roll = (upright && !safe ? flip ? 90 : -90 : 0) + sr;
        double lens = safe ? Math.toDegrees(2 * Math.atan(Math.tan(Math.toRadians(CAM.fov / 2)) * 16 / 9)) : CAM.fov;          // the strip in the middle is to show what the upright picture would
        fov = (float) Math.max(10, Math.min(safe ? 120 : 110, lens));
    }

    // ------------------------------------------------------------------ what is written over the picture
    static void text(GuiGraphics g, Font f, String s, float x, float y, float scale, int colour) {
        var m = g.pose(); m.pushMatrix(); m.translate(x, y); m.scale(scale, scale); g.drawString(f, s, 0, 0, colour, false); m.popMatrix();
    }
    static int shade(float a, int rgb) { return Math.max(0, Math.min(255, Math.round(a * 255))) << 24 | rgb & 0xFFFFFF; }
    /** The letter, built of small squares. */
    static void letter(GuiGraphics g, float x, float y, float size, int colour) {
        int n = 44; float c = size / n; var m = g.pose(); m.pushMatrix(); m.translate(x, y); m.scale(c, c);
        for (int j = 0; j < n; j++) { int from = -1; for (int i = 0; i <= n; i++) { boolean in = i < n && Emblem.letter((i + 0.5) / n, (j + 0.5) / n, 0.2); if (in && from < 0) from = i; if (!in && from >= 0) { g.fill(from, j, i, j + 1, colour); from = -1; } } }
        m.popMatrix();
    }
    public static void draw(GuiGraphics g) {
        if (!on || plan == null) return;
        Minecraft mc = Minecraft.getInstance(); Font f = mc.font; int w = g.guiWidth(), h = g.guiHeight();
        if (white > 0.003f) g.fill(0, 0, w, h, shade(white, 0xFFFFFF));
        if (black > 0.003f) g.fill(0, 0, w, h, shade(black, 0x000000));
        var m = g.pose(); m.pushMatrix(); float cw = w, ch = h;
        if (safe) { cw = h * 9 / 16f; m.translate((w - cw) / 2f, 0); }                              // written into the strip in the middle
        else if (upright) { m.translate(w / 2f, h / 2f); m.rotate((float) (flip ? Math.PI / 2 : -Math.PI / 2)); cw = h; ch = w; m.translate(-cw / 2f, -ch / 2f); }   // written lying down, so that it stands when the picture is turned
        float u = Math.min(cw, ch) / 180f;
        if (time < first) {                                                                     // dark before the first picture: a small clock for whoever cuts the recording
            int left = (int) Math.ceil((first - time) / 20.0); String s = "MONOLITH: ARSENAL  " + left; float k = 1.0f * u;
            text(g, f, s, (cw - f.width(s) * k) / 2, ch / 2 - 4 * k, k, 0xFF3A3A3E);
        } else if (plan.ultra()) {
            UltraFilm.titles(g, f, plan, time, cw, ch, u, upright, mc.getLanguageManager().getSelected().startsWith("ru"));
        } else if (shot() == Plan.K) {
            float t = (float) ((time - plan.start[Plan.K]) / 20.0), in = Math.min(1, t / 0.35f), size = 58 * u, x = (cw - size) / 2, y = ch / 2 - size * 0.86f;
            letter(g, x, y, size, shade(in, Emblem.RED));
            String a = "MONOLITH: ARSENAL", b = "discord.gg/monolitharsenal"; float ka = Math.min(2.6f * u, cw * 0.86f / f.width(a)), kb = Math.min(1.25f * u, cw * 0.8f / f.width(b)), in2 = Math.max(0, Math.min(1, (t - 0.35f) / 0.4f));
            if (in2 > 0.02f) { text(g, f, a, (cw - f.width(a) * ka) / 2, y + size + 12 * u, ka, shade(in2, 0xF2F2F0)); g.fill((int) (cw / 2 - 22 * u), (int) (y + size + 12 * u + 9.5f * ka + 4 * u), (int) (cw / 2 + 22 * u), (int) (y + size + 12 * u + 9.5f * ka + 5 * u), shade(in2, Emblem.RED)); text(g, f, b, (cw - f.width(b) * kb) / 2, y + size + 12 * u + 9.5f * ka + 10 * u, kb, shade(in2 * 0.85f, 0xB8B8B4)); }
        } else {
            int unit = Script.named(plan, time);
            if (unit >= 0) {                                                                     // which machine this is: its number in the column and its name
                boolean ru = mc.getLanguageManager().getSelected().startsWith("ru"); String no = Script.pair(plan, time) ? "12–13" : Script.number(unit), name = (ru ? Lot.NAMES_RU : Lot.NAMES_EN)[unit];
                // in the wide picture it stands at the bottom; in the upright one a quarter of the way up, above what the apps that show such films write over their lower edge, and inside 9:16 on a screen that is longer than that
                float k1 = 3.3f * u, k2 = 1.7f * u, x = 13 * u, y = upright ? ch * 0.74f - 8 * k1 : ch - 40 * u;
                g.fill((int) (x - 3 * u), (int) (y - 3 * u), (int) (x + 6 * u + f.width(no) * k1 + 6 * u + f.width(name) * k2 + 5 * u), (int) (y + 8 * k1 + 2 * u), 0x8C000000);    // a dark plate under it: what is written on the machines themselves must not show through the letters
                g.fill((int) x, (int) y, (int) (x + 2.2f * u), (int) (y + 8 * k1), 0xFF000000 | Emblem.RED);
                text(g, f, no, x + 6 * u + 0.6f * u, y + 0.6f * u, k1, 0xB0000000); text(g, f, no, x + 6 * u, y, k1, 0xFFF4F4F2);
                float nx = x + 6 * u + f.width(no) * k1 + 6 * u, ny = y + 8 * k1 - 8 * k2;
                text(g, f, name, nx + 0.5f * u, ny + 0.5f * u, k2, 0xB0000000); text(g, f, name, nx, ny, k2, 0xFF000000 | Emblem.RED);
            }
        }
        m.popMatrix();
    }
    private Film() { }
}
