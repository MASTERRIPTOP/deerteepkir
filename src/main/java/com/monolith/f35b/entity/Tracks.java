package com.monolith.f35b.entity;

import com.mojang.serialization.Codec;
import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;

/**
 * Tracks. A round low in the flank, a mine or a blast beside them takes one off: with one the machine only crawls in a circle round the dead side, with none it stands.
 * What ran off lies where it fell until somebody with a repair kit, or a workshop on wheels, pulls it on again. How it moves then is told in {@link TankModel}.
 */
public final class Tracks {
    /** How whole the two are, in hundredths, then for each that is off where the machine stood when it lost it: x y z, x y z w of its attitude. */
    public static final AttachmentType<byte[]> TYPE = AttachmentRegistry.create(MonolithF35B.id("tracks"), b -> b
            .persistent(Codec.BYTE_BUFFER.xmap(q -> { byte[] a = new byte[q.remaining()]; q.get(a); return a; }, ByteBuffer::wrap)).syncWith(ByteBufCodecs.byteArray(128), AttachmentSyncPredicate.all()));

    /** The two of one machine, left first. */
    public static final class Pair {
        public final float[] whole = {1, 1};
        /** Where one ran off, null while it is on; the client keeps the lie of the land under it here as well. */
        public final V3[] at = new V3[2]; public final Quat[] q = new Quat[2]; public final float[][] land = new float[2][];
        private byte[] raw; private int work;
        public boolean off(int side) { return whole[side] <= 0; }
        public boolean fine() { return whole[0] >= 1 && whole[1] >= 1; }
        int bits() { return (off(0) ? 1 : 0) | (off(1) ? 2 : 0); }
    }

    private Tracks() { }
    public static void init() { }
    /** The tracks of a machine, null for whatever runs on wheels or legs. */
    public static Pair of(Entity e) { return e instanceof TankEntity t && !t.spec().wheeled && !(t instanceof FleetTank f && f.kind().legs) ? t.tracks : null; }

    // ================================================================== state
    private static void read(Pair p, byte[] b) {
        p.raw = b;
        for (int i = 0; i < 2; i++) { p.whole[i] = 1; p.at[i] = null; p.q[i] = null; }
        if (b == null || b.length < 2) return;
        ByteBuffer d = ByteBuffer.wrap(b);
        for (int i = 0; i < 2; i++) p.whole[i] = d.get() / 100f;
        for (int i = 0; i < 2; i++) if (p.off(i) && d.remaining() >= 40) { p.at[i] = new V3(d.getDouble(), d.getDouble(), d.getDouble()); p.q[i] = new Quat(d.getFloat(), d.getFloat(), d.getFloat(), d.getFloat()); p.land[i] = null; }
    }
    private static void write(TankEntity t, Pair p) {
        t.st.off = p.bits(); t.solid().stir();
        if (p.fine()) { t.removeAttached(TYPE); p.raw = null; return; }
        ByteBuffer d = ByteBuffer.allocate(2 + 40 * Integer.bitCount(p.bits()));
        for (int i = 0; i < 2; i++) d.put((byte) Math.ceil(p.whole[i] * 100));
        for (int i = 0; i < 2; i++) if (p.off(i)) { if (p.at[i] == null) lay(t, p, i); d.putDouble(p.at[i].x).putDouble(p.at[i].y).putDouble(p.at[i].z).putFloat((float) p.q[i].x).putFloat((float) p.q[i].y).putFloat((float) p.q[i].z).putFloat((float) p.q[i].w); }
        t.setAttached(TYPE, d.array()); p.raw = d.array();
    }
    private static void lay(TankEntity t, Pair p, int i) { p.at[i] = new V3(t.getX(), t.getY(), t.getZ()); p.q[i] = t.st.q; p.land[i] = null; }

    /** Every tick, both sides, before the machine moves. */
    static void tick(Entity e) {
        Pair p = of(e);
        if (p == null) return;
        TankEntity t = (TankEntity) e;
        byte[] b = t.getAttached(TYPE);
        if (b != p.raw) { read(p, b); t.st.off = p.bits(); }
    }

    // ================================================================== where they are
    /** Half as wide as the band in which they run, how high it reaches, how far it goes beyond the first and the last wheel. */
    private static final double HALF = 0.36, HIGH = 1.0, OVER = 0.95;
    /** Which of the two lies here, -1 for neither. @param at in the frame of the hull, its middle being the zero */
    private static int side(TankEntity t, V3 at, double slack) {
        TankModel.Spec s = t.spec();
        double y = at.y + s.cg, x = Math.abs(at.x);
        if (y < -0.2 || y > HIGH + slack || x < s.trackX - HALF - slack || at.z < s.wheelZ[0] - OVER - slack || at.z > s.wheelZ[s.wheelZ.length - 1] + OVER + slack) return -1;
        return at.x < 0 ? 0 : 1;
    }
    private static V3 in(TankEntity t, Vec3 p) { return t.st.q.inv(new V3(p.x - t.getX(), p.y - t.getY(), p.z - t.getZ())); }
    /** Where a segment meets one of them: the share of its length, or -1. The plates of the hull end above them, so that they are asked for themselves. */
    static double meet(TankEntity t, Vec3 from, Vec3 to) {
        if (of(t) == null) return -1;
        TankModel.Spec s = t.spec(); V3 a = in(t, from), b = in(t, to), d = b.sub(a); double best = -1;
        for (int i = 0; i < 2; i++) {
            if (t.tracks.off(i)) continue;
            double c = i == 0 ? -s.trackX : s.trackX, t0 = 0, t1 = 1; double[] lo = {c - HALF, -s.cg, s.wheelZ[0] - OVER}, hi = {c + HALF, HIGH * 0.6 - s.cg, s.wheelZ[s.wheelZ.length - 1] + OVER}, p = {a.x, a.y, a.z}, v = {d.x, d.y, d.z};
            for (int k = 0; k < 3 && t0 <= t1; k++) {
                if (Math.abs(v[k]) < 1e-9) { if (p[k] < lo[k] || p[k] > hi[k]) t0 = 2; continue; }
                double m = (lo[k] - p[k]) / v[k], n = (hi[k] - p[k]) / v[k]; t0 = Math.max(t0, Math.min(m, n)); t1 = Math.min(t1, Math.max(m, n));
            }
            if (t0 <= t1 && (best < 0 || t0 < best)) best = t0;
        }
        return best;
    }
    /** Which one is meant by somebody who looks at this place on the hull, of those that are off; -1: none. */
    public static int wanted(TankEntity t, Vec3 at) {
        Pair p = of(t);
        if (p == null || p.bits() == 0) return -1;
        V3 v = in(t, at); int i = v.x < 0 ? 0 : 1;
        if (p.off(i) && v.y + t.spec().cg < 1.25) return i;
        return -1;
    }

    // ================================================================== what is wrong with them
    /** What a hit takes off them, by kind of round; from 400 on every track gives way at once. */
    private static double power(int kind) {
        return switch (kind) {
            case ShellEntity.MG -> 0;
            case ShellEntity.HMG -> 9;
            case ShellEntity.FLAK, ShellEntity.CANNON, ShellEntity.GAU -> 62;
            case ShellEntity.DART -> 48;
            case ShellEntity.ROCKET -> 420;
            default -> 1200;
        };
    }
    /** How much one of them stands: heavy machines have heavy links. */
    private static double strength(TankEntity t) { return 150 + t.spec().mass * 0.0058; }

    /** A round has met the hull. */
    static void round(ServerLevel l, TankEntity t, Vec3 at, int kind) {
        Pair p = of(t);
        int i = p == null ? -1 : side(t, in(t, at), 0.14);
        if (i >= 0) worn(l, t, i, power(kind) / strength(t));
    }
    /** Something under it goes off, or it is meant to come off: nothing holds then. */
    public static void snap(ServerLevel l, TankEntity t, int i) { if (of(t) != null) worn(l, t, i, 9); }
    /** The one nearest to a place, for mines. */
    public static void mine(ServerLevel l, Entity e, Vec3 at) { if (of(e) != null) snap(l, (TankEntity) e, in((TankEntity) e, at).x < 0 ? 0 : 1); }

    /** The wave of an explosion. @param cover something solid stands between */
    static void shock(ServerLevel l, Entity e, Vec3 at, double radius, boolean cover) {
        Pair p = of(e);
        if (p == null || radius < 2 || cover) return;
        TankEntity t = (TankEntity) e; TankModel.Spec s = t.spec(); V3 c = in(t, at);
        for (int i = 0; i < 2; i++) {
            if (p.off(i)) continue;
            double x = i == 0 ? -s.trackX : s.trackX, dx = Math.max(0, Math.abs(c.x - x) - HALF), dy = Math.max(0, Math.max(-s.cg - c.y, c.y + s.cg - HIGH)), dz = Math.max(0, Math.max(s.wheelZ[0] - OVER - c.z, c.z - s.wheelZ[s.wheelZ.length - 1] - OVER)), far = Math.sqrt(dx * dx + dy * dy + dz * dz), reach = radius * 0.42;
            if (far < reach) worn(l, t, i, radius * radius * 46 * (1 - far / reach) / strength(t));
        }
    }

    private static void worn(ServerLevel l, TankEntity t, int i, double share) {
        Pair p = t.tracks;
        if (share <= 0 || p.off(i) || t.rails && share < 9) return;                               // a tank led by a script loses a track only when the script snaps it
        int was = (int) Math.ceil(p.whole[i] * 100);
        p.whole[i] = Math.max(0, p.whole[i] - (float) share);
        if (p.whole[i] < 0.02f) p.whole[i] = 0;
        if (!p.off(i)) { if ((int) Math.ceil(p.whole[i] * 100) != was) write(t, p); return; }
        lay(t, p, i);
        write(t, p);
        V3 c = t.st.q.rot(new V3(i == 0 ? -t.spec().trackX : t.spec().trackX, 0.3 - t.spec().cg, 0)).add(new V3(t.getX(), t.getY(), t.getZ()));
        l.playSound(null, c.x, c.y, c.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 1.3f, 0.62f); l.playSound(null, c.x, c.y, c.z, SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1.6f, 0.5f);
        l.sendParticles(Fx.ELECTRIC_SPARK, true, true, c.x, c.y, c.z, 40, 0.3, 0.2, t.spec().wheelZ[5] * 0.5, 0.5); l.sendParticles(Fx.SMOKE, true, true, c.x, c.y, c.z, 14, 0.4, 0.2, 0.8, 0.02);
        for (Entity e : t.getPassengers()) if (e instanceof Player q) q.displayClientMessage(Component.translatable("hud.monolith_f35b.track_" + (i == 0 ? "left" : "right")), true);
    }

    // ================================================================== hands
    /** Pulled on again. */
    public static void fit(TankEntity t, int i) { Pair p = of(t); if (p == null) return; p.whole[i] = 1; p.at[i] = null; p.q[i] = null; p.land[i] = null; write(t, p); }
    /** What a workshop does in a second; true if there was anything to do. */
    static boolean mend(Entity e) {
        Pair p = e instanceof WreckEntity ? null : of(e);
        if (p == null || p.fine()) return false;
        TankEntity t = (TankEntity) e;
        for (int i = 0; i < 2; i++) if (!p.off(i) && p.whole[i] < 1) { p.whole[i] = Math.min(1, p.whole[i] + 0.25f); write(t, p); return true; }
        if (++p.work < 5) return true;
        p.work = 0; fit(t, p.off(0) ? 0 : 1);
        return true;
    }
}
