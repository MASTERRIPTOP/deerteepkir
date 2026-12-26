package com.monolith.f35b.entity;

import com.mojang.serialization.Codec;
import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.block.Army;
import com.monolith.f35b.physics.Tyres;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Tyres in the world. Bullets, blades, blasts and spikes let the air out, driving on a flat one takes the rubber off its rim, hands put on another, see garage/Garage.
 * What it does to the ride is told in {@link Tyres}; the state lies with the machine, four bytes a wheel, for as long as anything about it is not as usual.
 */
public final class Wheels {
    /** Kind, air and rubber in hundredths, hundredths of the air it loses in a second; at the end the wheel on the jack plus one and how far that is up. */
    public static final AttachmentType<byte[]> TYPE = AttachmentRegistry.create(MonolithF35B.id("wheels"), b -> b
            .persistent(Codec.BYTE_BUFFER.xmap(Wheels::bytes, ByteBuffer::wrap)).syncWith(ByteBufCodecs.byteArray(512), AttachmentSyncPredicate.all()));
    /** Metres a flat tyre lasts on its rim, by kind. */
    private static final double[] LASTS = {1, 320, 420, 320, 4000};
    private static final Map<EntityType<?>, Object> SETS = new IdentityHashMap<>();
    private static final Object NOTHING = new Object();

    private static byte[] bytes(ByteBuffer b) { byte[] a = new byte[b.remaining()]; b.get(a); return a; }
    private Wheels() { }
    public static void init() { }

    // ================================================================== state
    private static synchronized Tyres.Set set(Entity e) {
        Object o = SETS.computeIfAbsent(e.getType(), t -> { Tyres.Set s = Tyres.of(EntityType.getKey(t).getPath()); return s == null ? NOTHING : s; });
        return o instanceof Tyres.Set s ? s : null;
    }
    /** The tyres of a machine, null for whatever has none. */
    public static Tyres of(Heavy h) {
        if (h instanceof WreckEntity) return null;
        var r = h.rigid();
        if (r.tyres == null) { Tyres.Set s = set(h.self()); if (s == null) return null; r.tyres = new Tyres(s); }
        return r.tyres;
    }
    /** The bytes as {@link Tyres} has them; null: everything as usual. */
    public static void read(Tyres t, byte[] b) {
        t.raw = b;
        if (b == null || b.length < t.n * 4 + 2) { t.whole(); return; }
        for (int i = 0; i < t.n; i++) { t.kind[i] = (byte) Math.max(0, Math.min(Tyres.KINDS - 1, b[i * 4])); t.air[i] = b[i * 4 + 1] / 100f; t.rubber[i] = b[i * 4 + 2] / 100f; t.leak[i] = b[i * 4 + 3] / 100f; }
        t.jacked = Math.min(t.n, b[t.n * 4]) - 1; t.up = b[t.n * 4 + 1] / 100f;
        t.look();
    }
    private static void write(Heavy h, Tyres t) {
        Entity e = h.self();
        t.look();
        h.solid().stir();
        if (!t.changed) { e.removeAttached(TYPE); t.raw = null; return; }
        byte[] b = new byte[t.n * 4 + 2];
        for (int i = 0; i < t.n; i++) { b[i * 4] = t.kind[i]; b[i * 4 + 1] = (byte) Math.ceil(t.air[i] * 100); b[i * 4 + 2] = (byte) Math.ceil(t.rubber[i] * 100); b[i * 4 + 3] = (byte) Math.min(100, Math.ceil(t.leak[i] * 100)); }
        b[t.n * 4] = (byte) (t.up > 0 ? t.jacked + 1 : 0); b[t.n * 4 + 1] = (byte) Math.round(t.up * 100);
        e.setAttached(TYPE, b); t.raw = b;
    }

    /** Every tick, both sides, before the machine moves. */
    static void tick(Heavy h, boolean client) {
        Tyres t = of(h);
        if (t == null) return;
        Entity e = h.self();
        byte[] b = e.getAttached(TYPE);
        if (client) { if (b != t.raw) read(t, b); return; }
        if (b != null && t.raw == null) { read(t, b); t.up = 0; t.jacked = -1; t.look(); }              // fresh from the disk: nobody is at work on it any more
        ServerLevel l = (ServerLevel) e.level();
        double v = h.rigid().vel.len();
        if (v > 0.4 && (e.tickCount & 1) == 0) road(l, h, t); else if (v <= 0.4) t.rolled = false;
        if (!t.changed && !t.leaks()) return;
        boolean tell = false;
        for (int i = 0; i < t.n; i++) {
            if (t.kind[i] == Tyres.NONE) continue;
            if (t.leak[i] > 0 && t.air[i] > 0) {
                float was = t.air[i]; t.air[i] = Math.max(0, was - t.leak[i] * 0.05f); tell |= (int) (was * 25) != (int) (t.air[i] * 25) || t.air[i] == 0;
                if (e.tickCount % 12 == 0) sound(l, h, t, i, MonolithF35B.SND_TYRE_HISS, 0.5f, 0.8f + t.air[i] * 0.4f);
            }
            if (t.air[i] < 0.12f && t.rubber[i] > 0 && v > 2.5) {
                float was = t.rubber[i]; t.rubber[i] = (float) Math.max(0, was - v * 0.05 / LASTS[t.kind[i]]); boolean step = (int) (was * 12) != (int) (t.rubber[i] * 12);
                tell |= step || t.rubber[i] == 0;
                if (step) scraps(l, h, t, i, 6);
                if (t.rubber[i] == 0) { scraps(l, h, t, i, 40); sound(l, h, t, i, MonolithF35B.SND_TYRE_BURST, 0.7f, 0.55f); }
            }
        }
        if (t.jacked >= 0) {
            float was = t.up; t.up = Math.max(0, Math.min(1, was + (e.tickCount - t.worked < 5 && v < 0.6 ? 0.08f : -0.06f)));
            if (t.up == 0) t.jacked = -1;
            tell |= was != t.up;
        }
        if (tell) write(h, t);
    }

    // ================================================================== what is wrong with them
    /** Where the hub of a wheel is, in the frame of the mesh. */
    private static V3 hub(Tyres t, int i) { Tyres.Wheel w = t.set.at[i]; return new V3(w.x(), w.r(), w.z()); }
    public static V3 at(Heavy h, Tyres t, int i) { Matter.Form f = Matter.form(h); return f == null || f.now == null ? Matter.v(h.self().position()) : f.body().out(hub(t, i)); }
    private static void sound(ServerLevel l, Heavy h, Tyres t, int i, SoundEvent s, float vol, float pitch) { V3 p = at(h, t, i); l.playSound(null, p.x, p.y, p.z, s, SoundSource.PLAYERS, vol, pitch); }
    private static void scraps(ServerLevel l, Heavy h, Tyres t, int i, int n) { V3 p = at(h, t, i); double r = t.set.at[i].r() * 0.6; l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE.defaultBlockState()), true, true, p.x, p.y, p.z, n, r * 0.6, r, r * 0.6, 0.12); }

    /** A bullet, a blade or a spike meets a tyre. @param dmg as strong as the blow would be to a man: 7 a pistol, 9 a rifle, 42 half an inch, from 120 on a shell */
    public static void hit(ServerLevel l, Heavy h, int i, double dmg, Vec3 at) {
        Tyres t = of(h);
        if (t == null || i < 0 || i >= t.n) return;
        int k = t.kind[i];
        if (dmg >= 120) { h.harm(0.08); tear(l, h, i); return; }
        if (k == Tyres.NONE || t.rubber[i] <= 0) {                                       // steel: it rings, and what is behind it feels it
            h.harm(dmg / 1100);
            l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.3f, 1.8f);
            l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 5, 0.04, 0.04, 0.04, 0.25);
            return;
        }
        boolean army = k == Tyres.ARMY; float was = t.air[i];
        if (was > 0) {
            if (army) t.air[i] = Math.max(0, was - (float) dmg * 0.012f); else if (dmg >= 25) t.air[i] = 0; else { t.leak[i] = Math.min(0.7f, t.leak[i] + 0.10f + (float) dmg * 0.012f); t.air[i] = Math.max(0, was - 0.04f); }
            boolean first = was > 0.97f, gone = t.air[i] == 0;
            if (first || gone) { sound(l, h, t, i, MonolithF35B.SND_TYRE_BURST, gone ? 1.1f : 0.7f, gone ? 0.8f : 1.25f); l.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y, at.z, gone ? 16 : 6, 0.08, 0.08, 0.08, 0.06); }
        }
        t.rubber[i] = Math.max(0, t.rubber[i] - (float) dmg * (army ? 0.0028f : 0.0065f) * (t.air[i] <= 0 ? 2 : 1));
        l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_CONCRETE.defaultBlockState()), true, true, at.x, at.y, at.z, 5, 0.04, 0.04, 0.04, 0.08);
        l.playSound(null, at.x, at.y, at.z, SoundEvents.WOOL_HIT, SoundSource.PLAYERS, 1f, 0.6f);
        if (t.rubber[i] == 0) { t.air[i] = 0; scraps(l, h, t, i, 40); }
        write(h, t);
    }
    /** Off with the whole wheel. */
    public static void tear(ServerLevel l, Heavy h, int i) {
        Tyres t = of(h);
        if (t == null || t.kind[i] == Tyres.NONE) return;
        scraps(l, h, t, i, 30); sound(l, h, t, i, MonolithF35B.SND_TYRE_BURST, 1.2f, 0.6f); sound(l, h, t, i, MonolithF35B.SND_TANK_HIT, 0.8f, 0.7f);
        t.kind[i] = Tyres.NONE; t.air[i] = t.rubber[i] = t.leak[i] = 0;
        write(h, t);
    }

    /** The wave of an explosion. @param cover something solid stands between */
    static void shock(ServerLevel l, Heavy h, Vec3 at, double radius, boolean cover) {
        Tyres t = of(h); Matter.Form f = t == null ? null : Matter.form(h);
        if (f == null || f.now == null || radius < 1) return;
        V3 c = f.body().in(Matter.v(at)); boolean some = false;
        for (int i = 0; i < t.n; i++) {
            if (t.kind[i] == Tyres.NONE) continue;
            double far = Math.max(0, c.sub(hub(t, i)).len() - t.set.at[i].r() * 0.6), reach = radius * (t.kind[i] == Tyres.ARMY ? 0.62 : 1.05) * (cover ? 0.4 : 1);
            if (far > reach) continue;
            some = true;
            if (radius > 2.9 && far < reach * 0.32) { tear(l, h, i); continue; }
            if (far < reach * 0.75) { t.air[i] = 0; t.rubber[i] = Math.max(0, t.rubber[i] - (float) (0.6 * (1 - far / reach) + 0.1)); } else t.leak[i] = Math.min(0.7f, t.leak[i] + 0.2f);
        }
        if (!some) return;
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TYRE_BURST, SoundSource.PLAYERS, 1f, 0.7f);
        write(h, t);
    }

    /** What the wheels have rolled over since they were asked last: spikes and barbed wire. */
    private static void road(ServerLevel l, Heavy h, Tyres t) {
        Matter.Form f = Matter.form(h);
        if (f == null || f.now == null) return;
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        boolean some = false;
        for (int i = 0; i < t.n; i++) {
            Tyres.Wheel w = t.set.at[i];
            V3 p = f.body().out(new V3(w.x(), 0.08, w.z()));
            double x0 = t.rolled ? t.px[i] : p.x, z0 = t.rolled ? t.pz[i] : p.z, d = Math.hypot(p.x - x0, p.z - z0);
            t.px[i] = p.x; t.pz[i] = p.z;
            if (t.kind[i] == Tyres.NONE || t.air[i] <= 0 || d > 12) continue;
            int n = Math.max(1, (int) Math.ceil(d / 0.4));
            for (int k = 1; k <= n && t.air[i] > 0; k++) {
                double u = k / (double) n; Block b = null;
                for (int y = 0; y < 2 && b == null; y++) { Block o = l.getBlockState(q.set((int) Math.floor(x0 + (p.x - x0) * u), (int) Math.floor(p.y + 0.1) - y, (int) Math.floor(z0 + (p.z - z0) * u))).getBlock(); if (o instanceof Army.Spikes || o instanceof Army.Wire) b = o; }
                if (b == null) continue;
                boolean army = t.kind[i] == Tyres.ARMY;
                if (b instanceof Army.Wire) { if (army || t.leak[i] >= 0.15f) continue; t.leak[i] = 0.15f; sound(l, h, t, i, MonolithF35B.SND_TYRE_BURST, 0.6f, 1.3f); some = true; continue; }
                if (army) { if (t.leak[i] >= 0.12f) continue; t.leak[i] = 0.12f; t.air[i] = Math.max(0, t.air[i] - 0.25f); } else { t.air[i] = 0; t.rubber[i] = Math.max(0.1f, t.rubber[i] - 0.12f); }
                sound(l, h, t, i, MonolithF35B.SND_TYRE_BURST, 1f, army ? 1.1f : 0.8f); some = true;
            }
        }
        t.rolled = true;
        if (some) write(h, t);
    }

    // ================================================================== lines
    /** @param f the machine @param i which wheel @param t how far along the line */
    public record Strike(Matter.Form f, int i, double t) { }
    /** The first wheel on a line, unless the hull is met well before it. @param far how far the line has got already, as a share of its length @param hit what it has met there */
    public static Strike first(Level l, Vec3 from, Vec3 to, Predicate<Entity> which, double far, Entity hit) {
        double len = from.distanceTo(to);
        if (len < 1e-3) return null;
        Strike r = null;
        V3 a = Matter.v(from), d = Matter.v(to).sub(a);
        for (Matter.Form f : Matter.forms(l)) {
            Entity e = f.h.self();
            if (f.now == null || e.isRemoved()) continue;
            V3 c = Matter.v(e.position());
            double k = Math.max(0, Math.min(1, c.sub(a).dot(d) / Math.max(1e-9, d.lenSq())));
            if (a.add(d.mul(k)).sub(c).lenSq() > (f.hull.reach + 1) * (f.hull.reach + 1)) continue;
            Tyres t = of(f.h);
            if (t == null || !which.test(e)) continue;
            double[] at = {9}; int i = ray(t, f.body().in(a), f.body().in(a.add(d)), at);
            if (i < 0 || at[0] > far + (hit != null && (hit == e || hit.getVehicle() == e) ? 0.35 / len : 0) || r != null && r.t <= at[0]) continue;
            Matter.Hit s = Matter.ray(f, from, to);
            if (s != null && at[0] > s.t() + 0.16 / len) continue;                               // a mudguard or the bumper comes first
            r = new Strike(f, i, at[0]);
        }
        return r;
    }
    /** Which wheel a segment in the frame of the mesh meets first; at: how far along it. */
    private static int ray(Tyres t, V3 a, V3 b, double[] at) {
        V3 d = b.sub(a); int r = -1;
        for (int i = 0; i < t.n; i++) {
            Tyres.Wheel w = t.set.at[i];
            double R = t.kind[i] == Tyres.NONE ? w.rim() * 0.55 : t.rubber[i] <= 0 ? w.rim() : w.r(), x0 = w.x() - w.w(), x1 = w.x() + w.w(), t0 = 0, t1 = 1;
            if (Math.abs(d.x) < 1e-9) { if (a.x < x0 || a.x > x1) continue; }
            else { double p = (x0 - a.x) / d.x, q = (x1 - a.x) / d.x; t0 = Math.max(t0, Math.min(p, q)); t1 = Math.min(t1, Math.max(p, q)); if (t0 > t1) continue; }
            double y = a.y - w.r(), z = a.z - w.z(), A = d.y * d.y + d.z * d.z, B = y * d.y + z * d.z, C = y * y + z * z - R * R;
            if (A < 1e-12) { if (C > 0) continue; }
            else { double D = B * B - A * C; if (D < 0) continue; D = Math.sqrt(D); t0 = Math.max(t0, (-B - D) / A); t1 = Math.min(t1, (-B + D) / A); if (t0 > t1) continue; }
            if (t0 < at[0]) { at[0] = t0; r = i; }
        }
        return r;
    }
    /** The wheel nearest to a place on the hull, of those that somebody asks for. */
    public static int nearest(Tyres t, V3 at, double within, java.util.function.IntPredicate which) {
        int r = -1; double best = within;
        for (int i = 0; i < t.n; i++) { double d = hub(t, i).sub(at).len() - t.set.at[i].r(); if (d < best && which.test(i)) { best = d; r = i; } }
        return r;
    }

    /** Somebody with a knife in his hand: true when he was at a wheel. */
    static boolean slashed(Heavy h, DamageSource src, float amount) {
        if (!src.is(DamageTypes.PLAYER_ATTACK) || !(src.getDirectEntity() instanceof Player p) || !com.monolith.f35b.garage.Garage.blade(p.getMainHandItem()) || !(p.level() instanceof ServerLevel l)) return false;
        Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(5));
        Strike s = first(l, from, to, e -> e == h.self(), 1, null);
        if (s != null) { hit(l, h, s.i, 14, from.lerp(to, s.t)); com.monolith.f35b.garage.Keys.stir(h.self(), p); return true; }
        Tyres t = of(h); Matter.Hit m = t == null ? null : Matter.ray(l, from, to, p);                // the arm finds its way round a mudguard
        int i = m == null || m.h() != h ? -1 : nearest(t, m.at(), 0.35, k -> t.kind[k] != Tyres.NONE && t.air[k] > 0);
        if (i < 0) return false;
        hit(l, h, i, 14, m.where()); com.monolith.f35b.garage.Keys.stir(h.self(), p);
        return true;
    }

    // ================================================================== hands
    /** Somebody is at work on this wheel right now: the jack goes up under it. */
    public static void work(Heavy h, int i) { Tyres t = of(h); if (t == null) return; if (t.jacked != i) { if (t.up > 0 && t.jacked >= 0) return; t.jacked = i; t.up = 0.02f; h.solid().stir(); } t.worked = h.self().tickCount; t.changed = true; }
    /** Another tyre, full of air. */
    public static void fit(Heavy h, int i, int kind) { set(h, i, kind, 1, 1); }
    public static void set(Heavy h, int i, int kind, double air, double rubber) { Tyres t = of(h); if (t == null) return; t.kind[i] = (byte) kind; t.air[i] = kind == Tyres.NONE ? 0 : (float) air; t.rubber[i] = kind == Tyres.NONE ? 0 : (float) rubber; t.leak[i] = 0; write(h, t); }
    /** Plugs in the holes, air in the tyre. */
    public static void patch(Heavy h, int i) { Tyres t = of(h); if (t == null || t.kind[i] == Tyres.NONE) return; t.air[i] = 1; t.leak[i] = 0; t.rubber[i] = Math.max(0.35f, t.rubber[i]); write(h, t); }
    /** Wheels and tracks that want seeing to. */
    public static int bad(Entity e) {
        Tracks.Pair p = Tracks.of(e); if (p != null) return (p.off(0) ? 1 : 0) + (p.off(1) ? 1 : 0);
        Tyres t = e instanceof Heavy h ? of(h) : null; int n = 0; if (t != null) for (int i = 0; i < t.n; i++) if (!t.fine(i)) n++; return n;
    }
    /** What a workshop does in a second; true if there was anything to do. */
    public static boolean mend(Entity e) {
        if (!(e instanceof Heavy h) || h instanceof WreckEntity) return false;
        Tyres t = of(h);
        if (t == null || !t.changed) return false;
        for (int i = 0; i < t.n; i++) {
            if (t.kind[i] == Tyres.NONE) { t.kind[i] = (byte) t.set.stock; t.air[i] = t.rubber[i] = 0.2f; write(h, t); return true; }
            if (t.air[i] >= 0.995f && t.rubber[i] >= 0.995f) continue;
            t.leak[i] = 0; t.air[i] = Math.min(1, t.air[i] + 0.25f); t.rubber[i] = Math.min(1, t.rubber[i] + 0.25f); write(h, t); return true;
        }
        return false;
    }
}
