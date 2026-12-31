package com.monolith.f35b.client.sound;

import com.monolith.f35b.MonolithF35B;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * One voice of one machine, its engine, its rotor or its tracks, as it comes to the ear: from where the machine was when it was made,
 * higher while it comes and lower when it goes, thinner with the distance and through a hull. Whoever flies faster than sound is heard only after he has passed.
 * A voice nobody can hear takes no channel.
 */
public abstract class Hum {
    private static final int N = 128;
    /** An engine goes on for minutes, a shot is over at once: it must leave the shots room, and one's own must not tire, seen from behind. */
    private static final double ALL_OF_IT = 0.8, OWN = 0.5;
    private static final List<Hum> ALL = new ArrayList<>();
    private static final java.util.Set<Entity> BODIES = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
    /** How many of them may sound at once: half of what the machine has, for shots must find room too. A telephone may have thirty. */
    private static int most = 60, asked;
    private static final java.util.regex.Pattern ROOM = java.util.regex.Pattern.compile("(\\d+)/(\\d+)");
    public static int most() { return most; }
    protected final Entity body;
    private final SoundEvent event;
    /** As loud as it gets within ref blocks, gone at far. */
    protected double ref = 7, far = 240;
    /** How quickly it follows the engine, in loudness and in height. */
    protected float quick = 0.25f, bend = 0.3f;
    private int part; private double from, to;
    private final double[] px = new double[N], py = new double[N], pz = new double[N]; private final float[] lo = new float[N], hi = new float[N]; private int n;
    private float loud, tone = 1, out, high = 1, cover = 1; private double x, y, z, late = -1; private Play now; private int idle, since; private boolean wall;

    protected Hum(Entity e, SoundEvent s) { body = e; event = s; }
    /** A sound that only this side of the game knows. */
    protected static SoundEvent own(String name) { return SoundEvent.createVariableRangeEvent(MonolithF35B.id(name)); }
    /** Heard only near by; between a and b it gives way to what it sounds like from afar. */
    protected final void near(double a, double b) { part = 1; from = a; to = b; }
    /** What is heard from afar, in the place of the near one. */
    protected final void afar(double a, double b) { part = 2; from = a; to = b; }

    /** Where the middle of it is now, and whether it is there no more. */
    protected Vec3 place() { return new Vec3(body.getX(), body.getY() + body.getBbHeight() * 0.4, body.getZ()); }
    protected boolean gone(Minecraft mc) { return body.isRemoved() || body.level() != mc.level; }

    /** Tell with says() how loud and how high it is just now beside the machine itself. */
    protected abstract void tick();
    protected final void says(float want, float note) { loud += (want - loud) * quick; tone += (note - tone) * bend; }
    protected final void hush() { loud = 0; }
    /** The listener sits in it: nothing of this comes late or from far. */
    protected boolean inside() { return false; }
    /** How much of it goes that way: from the machine to the ear, of length one. */
    protected double way(double dx, double dy, double dz) { return 1; }

    public static void start(Hum h) { ALL.add(h); if (h.body != null) BODIES.add(h.body); }
    /** Whether this very machine has its voices; one that has left and come back is another. */
    public static boolean has(Entity e) { return BODIES.contains(e); }
    /** For the trials: the loudest voice of this machine as it is heard now, how high, and how many ticks late. */
    public static float[] heard(int id) { float[] a = {0, 1, 0}; for (Hum h : ALL) if (h.id() == id && h.out > a[0]) { a[0] = h.out; a[1] = h.high; a[2] = (float) h.late; } return a; }
    protected int id() { return body.getId(); }
    /** For the trials: how many voices there are and how many of them take a channel. */
    public static int[] count() { int k = 0; for (Hum h : ALL) if (h.now != null) k++; return new int[]{ALL.size(), k}; }

    static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) { for (Hum h : ALL) h.now = null; ALL.clear(); BODIES.clear(); return; } if (mc.isPaused()) return;
        if (asked++ % 200 == 0) { var m = ROOM.matcher(mc.getSoundManager().getDebugString()); if (m.find()) most = Math.max(8, Math.min(120, Integer.parseInt(m.group(2)) / 2)); }
        int on = 0; for (Hum h : ALL) if (h.now != null) on++; Vec3 ear = mc.gameRenderer.getMainCamera().position(); double open = Ear.open(mc);
        for (var i = ALL.iterator(); i.hasNext(); ) {
            Hum h = i.next(); if (h.gone(mc)) { h.now = null; BODIES.remove(h.body); i.remove(); continue; }
            h.tick(); h.reach(mc, ear, open);
            if (h.now == null) { if (h.out > 0.004f + 0.02f * on / most && on < most) { h.now = new Play(h); mc.getSoundManager().play(h.now); h.idle = h.since = 0; on++; } }
            else if (h.out < 0.0015f ? ++h.idle > 40 : (h.idle = 0) > 0) h.now = null;
            else if (++h.since % 50 == 0 && !mc.getSoundManager().isActive(h.now)) h.now = null;            // the sound engine was started anew: it begins again
        }
        if (on < most) return; Hum loud = null, low = null;                                                         // no room left: the loudest that waits takes the place of the quietest that sounds
        for (Hum h : ALL) if (h.now == null) { if (h.out > 0.02f && (loud == null || h.out > loud.out)) loud = h; } else if (low == null || h.out < low.out) low = h;
        if (loud != null && low != null && low.out < loud.out * 0.7f) { low.now = null; loud.now = new Play(loud); loud.idle = loud.since = 0; mc.getSoundManager().play(loud.now); }
    }

    private double away(int i, Vec3 e) { int k = n - 1 - i & N - 1; double a = px[k] - e.x, b = py[k] - e.y, c = pz[k] - e.z; return Math.sqrt(a * a + b * b + c * c); }
    /** How many ticks ago it made what is heard now; -1: nothing of it has come yet, -2: it has not been here long enough to say. */
    private double ago(Vec3 e, int have) {
        double step = Ear.C / 20, was = away(0, e);
        for (int i = 1; i < have; i++) { double g = away(i, e) - step * i; if (g <= 0) return i - 1 + was / (was - g); was = g; }
        return have < N ? -2 : -1;
    }
    private void reach(Minecraft mc, Vec3 ear, double open) {
        int k = n & N - 1; n++; Vec3 at = place(); px[k] = at.x; py[k] = at.y; pz[k] = at.z; lo[k] = loud; hi[k] = tone; int have = Math.min(n, N);
        if (inside()) { x = px[k]; y = py[k]; z = pz[k]; late = -1; out += (loud * (1 - 0.6f * Ear.deaf) - out) * 0.5f; high += (Math.max(0.5f, Math.min(2, tone)) - high) * 0.6f; return; }
        double t = ago(ear, have); if (t == -1) { late = -1; out *= 0.5f; return; } boolean young = t == -2; if (young) t = have - 1;
        int i = (int) t; double f = t - i; int p = n - 1 - i & N - 1, q = i + 1 < have ? n - 2 - i & N - 1 : p; x = px[p] + (px[q] - px[p]) * f; y = py[p] + (py[q] - py[p]) * f; z = pz[p] + (pz[q] - pz[p]) * f;
        double dx = ear.x - x, dy = ear.y - y, dz = ear.z - z, d = Math.max(0.01, Math.sqrt(dx * dx + dy * dy + dz * dz)), rate = young || late < 0 ? 1 : Math.max(0.5, Math.min(2.2, 1 - (t - late))); late = young ? -1 : t;
        double g = Ear.reach(d, ref, far); if (part == 1) g *= Math.sqrt(1 - Ear.smooth(d, from, to)); else if (part == 2) g *= Math.sqrt(Ear.smooth(d, from, to)); if (g > 0) g *= way(dx / d, dy / d, dz / d) * (0.3 + 0.7 * open) * (body != null && mc.player.getVehicle() == body ? OWN : ALL_OF_IT);
        if ((n + (hashCode() & 7)) % 8 == 0) wall = g > 0 && Ear.behind(mc, ear, x, y, z); cover += ((wall ? 0.5f : 1) - cover) * 0.15f;
        float aim = (float) ((lo[p] + (lo[q] - lo[p]) * f) * g * cover * (1 - 0.8 * Ear.deaf)); out += (aim - out) * 0.4f; high += ((float) Math.max(0.5, Math.min(2, (hi[p] + (hi[q] - hi[p]) * f) * rate)) - high) * 0.5f;
    }

    /** What the game plays of it. */
    private static final class Play extends AbstractTickableSoundInstance {
        private final Hum h;
        Play(Hum h) { super(h.event, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom()); this.h = h; looping = true; delay = 0; attenuation = SoundInstance.Attenuation.NONE; follow(); }
        private void follow() { x = h.x; y = h.y; z = h.z; volume = Math.max(0.0001f, Math.min(1, h.out)); pitch = h.high; }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() { if (h.now != this) stop(); else follow(); }
    }
}
