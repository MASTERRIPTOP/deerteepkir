package com.monolith.f35b.entity;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Panes;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.ByteBuffer;
import java.util.function.Predicate;

/**
 * Windows of machines. A bullet that comes in through a window reaches whoever sits behind it; thin glass lets every bullet through, thick glass holds
 * small ones until it is worn. A window that has had enough falls out. Bullets of any mod come here: they all ask the game which entity a line meets.
 */
public final class Glass {
    /** One byte a window for its wear, 0 whole .. 100 out; then eight bytes a hole: x, y, z in half centimetres, window, kind. */
    public static final AttachmentType<byte[]> TYPE = AttachmentRegistry.create(MonolithF35B.id("glass"), b -> b
            .persistent(Codec.BYTE_BUFFER.xmap(Glass::bytes, ByteBuffer::wrap)).syncWith(ByteBufCodecs.byteArray(4096), AttachmentSyncPredicate.all()));
    public static final int OUT = 100, HOLE = 0, WEB = 1, DENT = 2, THICK = 3, MOST = 40;
    /** By {@link Panes#armour}: how strong a bullet the whole window stops, and how much of them it takes until it falls out. */
    private static final double[] STOP = {0, 13, 45}, LAST = {30, 170, 700};
    /** The walls of a car: a pistol stays in them, a rifle comes through with less than half of what it had. */
    private static final double SHEET = 8.5, SHEET_LEFT = 0.42;

    /** A line that has just been asked about, until the blow that follows it. Server thread only. */
    private static final class Shot { Heavy h; Panes w; Panes.Hit g; LivingEntity man; Entity by; long tick; double k = -1; boolean sheet, inside; }
    private static Shot last;

    private static byte[] bytes(ByteBuffer b) { byte[] a = new byte[b.remaining()]; b.get(a); return a; }
    private Glass() { }
    public static void init() { }

    /** 0 whole .. 100 out. */
    public static int wear(byte[] s, int pane) { return s == null || pane >= s.length ? 0 : s[pane]; }
    private static Panes of(Heavy h) { Matter.Form f = Matter.form(h); return f == null ? null : Panes.ALL.get(f.id); }

    // ================================================================== lines
    /** What a line from a gun, a bow or a bullet really meets, after the game has found the nearest entity. @param which whom the asker lets count */
    public static EntityHitResult meet(ServerLevel l, Entity by, Vec3 from, Vec3 to, Predicate<Entity> which, EntityHitResult r) {
        last = null;
        Panels.flush(l, by, from, r == null ? to : r.getLocation());
        if (by instanceof LivingEntity && by.getVehicle() instanceof Heavy h) leave(l, h, by, from, r == null ? to : r.getLocation());
        if (r == null || !(r.getEntity() instanceof Heavy h) || h == by) return r;
        return enter(l, h, by, from, to, which, r);
    }

    private static EntityHitResult enter(ServerLevel l, Heavy h, Entity by, Vec3 from, Vec3 to, Predicate<Entity> which, EntityHitResult r) {
        Matter.Form f = Matter.form(h);
        Panes w = f == null || f.now == null ? null : Panes.ALL.get(f.id);
        if (w == null) return r;
        V3 a = f.body().in(Matter.v(from)), b = f.body().in(Matter.v(to)), d = b.sub(a);
        double len = d.len(), t0 = r.getLocation().distanceTo(from) / Math.max(1e-6, len);
        if (len < 1e-3 || t0 > 1) return r;
        Shot s = new Shot();
        s.h = h; s.w = w; s.by = by; s.tick = l.getGameTime();
        s.g = w.ray(a, b, Math.max(0, t0 - 0.35 / len));
        if (s.g != null && (s.g.t() - t0) * len > 0.8) s.g = null;                       // there is something in front of that window
        s.sheet = s.g == null;
        if (s.sheet && !(h instanceof PickupEntity && w.armour == 0)) return r;
        double t = s.sheet ? t0 : s.g.t();
        double[] at = {9, 0};
        s.man = !s.sheet && w.panes[s.g.pane()].lamp ? null : man(h, f, a, d, t, which, at);
        if (s.man == null && s.sheet) return r;
        last = s;
        if (s.man == null) return new EntityHitResult(h.self(), Matter.v(f.body().out(s.g.at())));
        Vec3 p = from.lerp(to, at[0]);
        double eye = s.man.getEyeY();
        return new EntityHitResult(s.man, new Vec3(p.x, at[1] > 0 ? eye : Math.min(p.y, eye - 0.4), p.z));           // guns tell a head by the height of the eyes
    }

    /** Where the head of somebody on board is, in the world. */
    public static V3 head(Heavy h, Entity p) {
        int seat = h instanceof Seats.Host o ? o.seats().of(p) : h instanceof PickupEntity k ? k.seatOf(p) : -1;
        return seat < 0 ? Matter.v(p.getEyePosition()) : h instanceof Seats.Host o ? o.place(seat) : ((PickupEntity) h).place(seat);
    }
    /** Whoever sits on this line behind the window. */
    private static LivingEntity man(Heavy h, Matter.Form f, V3 a, V3 d, double from, Predicate<Entity> which, double[] at) {
        LivingEntity r = null;
        for (Entity e : h.self().getPassengers()) {
            if (!(e instanceof LivingEntity p) || !p.isAlive() || which != null && !which.test(p)) continue;
            V3 k = f.body().in(head(h, p));
            double t = box(a, d, k.x - 0.16, k.y - 0.17, k.z - 0.17, k.x + 0.16, k.y + 0.17, k.z + 0.17), u = box(a, d, k.x - 0.28, k.y - 0.85, k.z - 0.25, k.x + 0.28, k.y - 0.17, k.z + 0.28);
            boolean head = t >= 0 && (u < 0 || t <= u + 0.3 / d.len());
            double n = head ? t : u;
            if (n >= from - 1e-6 && n < at[0]) { at[0] = n; at[1] = head ? 1 : 0; r = p; }
        }
        return r;
    }
    private static double box(V3 a, V3 d, double x0, double y0, double z0, double x1, double y1, double z1) {
        double t0 = 0, t1 = 1; double[] o = {a.x, a.y, a.z}, v = {d.x, d.y, d.z}, l = {x0, y0, z0}, h = {x1, y1, z1};
        for (int i = 0; i < 3; i++) {
            if (Math.abs(v[i]) < 1e-12) { if (o[i] < l[i] || o[i] > h[i]) return -1; continue; }
            double p = (l[i] - o[i]) / v[i], q = (h[i] - o[i]) / v[i];
            t0 = Math.max(t0, Math.min(p, q)); t1 = Math.min(t1, Math.max(p, q));
        }
        return t0 > t1 ? -1 : t0;
    }

    /** A passenger shoots out of a car: the window he shoots through gets its hole from inside. Out of an armoured one he shoots through the port beside it. */
    private static void leave(ServerLevel l, Heavy h, Entity by, Vec3 from, Vec3 to) {
        Matter.Form f = Matter.form(h);
        Panes w = f == null || f.now == null ? null : Panes.ALL.get(f.id);
        if (w == null || w.armour > 0) return;
        V3 a = f.body().in(Matter.v(from)), b = f.body().in(Matter.v(to));
        Panes.Hit g = w.ray(a, b, 0);
        if (g == null || g.t() * b.sub(a).len() > 5) return;
        Shot s = new Shot(); s.h = h; s.w = w; s.g = g; s.by = by; s.tick = l.getGameTime(); s.inside = true;
        blow(l, s, 9);
    }

    /** For a round of ours: the same as for everybody else's, but it knows its own strength. Whoever sits behind the window gets the rest. @return true when a window took it */
    public static boolean round(ServerLevel l, Heavy h, Entity by, Entity gunner, Vec3 at, Vec3 fly, DamageSource src, float strength, float amount) {
        Vec3 d = fly.normalize(), from = at.subtract(d.scale(1.2)), to = at.add(d.scale(7));
        last = null;
        EntityHitResult r = enter(l, h, by, from, to, e -> e != gunner, new EntityHitResult(h.self(), at));
        Shot s = last;
        if (s == null) return false;
        double k = share(s, strength);
        last = null;
        if (r.getEntity() == s.man && k > 0) { s.man.invulnerableTime = 0; s.man.hurtServer(l, src, (float) (amount * k * (r.getLocation().y >= s.man.getEyeY() - 0.01 ? 2 : 1))); }
        return s.g != null;
    }

    // ================================================================== blows
    private static Shot mine(Entity e, DamageSource src) {
        Shot s = last;
        if (s == null || s.tick != e.level().getGameTime() || src.is(DamageTypeTags.IS_EXPLOSION) || src.getEntity() != s.by && src.getDirectEntity() != s.by) return null;
        return s;
    }
    private static double share(Shot s, float amount) { if (s.k < 0) s.k = blow((ServerLevel) s.h.self().level(), s, amount); return s.k; }

    /** How much of a blow is left for this one after the window, 1 if none was in the way. */
    public static float left(LivingEntity e, DamageSource src, float amount) {
        Shot s = mine(e, src);
        return s == null || s.man != e ? 1 : (float) share(s, amount);
    }
    /** The machine itself: true when a window took the blow. */
    public static boolean took(Heavy h, DamageSource src, float amount) {
        Shot s = mine(h.self(), src);
        if (s == null || s.man != null || s.h != h || s.g == null) return false;
        share(s, amount);
        return true;
    }

    /** What this window, or this door, leaves of a bullet. */
    private static double blow(ServerLevel l, Shot s, double amount) {
        Entity e = s.h.self();
        if (s.sheet) {
            if (s.h instanceof PickupEntity c) c.vis[PickupEntity.DAMAGE] += (float) (amount / 260);
            V3 p = Matter.v(e.position());
            l.playSound(null, p.x, p.y + 1, p.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.25f, 1.7f);
            return amount < SHEET ? 0 : SHEET_LEFT;
        }
        Panes.Pane g = s.w.panes[s.g.pane()];
        byte[] was = e.getAttached(TYPE);
        int n = s.w.panes.length, holes = was == null ? 0 : (was.length - n) / 8, wear = was == null || was.length < n ? 0 : was[s.g.pane()];
        if (wear >= OUT) return 1;                                                       // nothing there any more
        int c = s.w.armour;
        double stop = STOP[c] * (1 - 0.6 * wear / OUT), size = Math.max(0.5, Math.min(1.8, Math.sqrt(g.area / 0.5)));
        boolean through = s.inside || amount > stop;
        wear = Math.min(OUT, wear + (int) Math.ceil(amount / (LAST[c] * size) * OUT));
        boolean out = wear >= OUT;
        // the window's new state
        int keep = 0;
        byte[] now = new byte[n + (Math.min(MOST, holes + 1)) * 8];
        if (was != null) System.arraycopy(was, 0, now, 0, n);
        now[s.g.pane()] = (byte) wear;
        for (int i = Math.max(0, holes + 1 - MOST); i < holes; i++) if (!out || was[n + i * 8 + 6] != (byte) s.g.pane()) { System.arraycopy(was, n + i * 8, now, n + keep * 8, 8); keep++; }
        if (!out) {
            ByteBuffer b = ByteBuffer.wrap(now, n + keep * 8, 8);
            b.putShort((short) Math.round(s.g.at().x * 200)).putShort((short) Math.round(s.g.at().y * 200)).putShort((short) Math.round(s.g.at().z * 200)).put((byte) s.g.pane()).put((byte) (c == 0 ? amount > 25 ? WEB : HOLE : through ? THICK : DENT));
            keep++;
        }
        e.setAttached(TYPE, java.util.Arrays.copyOf(now, n + keep * 8));
        s.h.harm(0.004);                                                               // so that whoever repairs machines finds something to repair
        // what one sees and hears of it
        Matter.Form f = Matter.form(s.h);
        V3 p = f.body().out(s.g.at()), q = f.body().q().rot(s.g.n());
        var bits = new BlockParticleOption(ParticleTypes.BLOCK, (c == 0 ? Blocks.GLASS : Blocks.LIGHT_GRAY_STAINED_GLASS).defaultBlockState());
        l.sendParticles(bits, true, true, p.x + q.x * 0.05, p.y + q.y * 0.05, p.z + q.z * 0.05, through ? 10 : 5, 0.06, 0.06, 0.06, 0.06);
        if (out) {
            int m = (int) Math.min(26, 8 + g.area * 14);
            for (int i = 0; i < m; i++) { int k = l.random.nextInt(g.q.length / 3) * 3; V3 o = f.body().out(new V3(g.q[k], g.q[k + 1], g.q[k + 2]).add(g.mid.sub(new V3(g.q[k], g.q[k + 1], g.q[k + 2])).mul(l.random.nextDouble()))); l.sendParticles(bits, true, true, o.x, o.y, o.z, 3, 0.08, 0.08, 0.08, 0.05); }
            l.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6f, c == 0 ? 0.85f : 0.6f);
        } else if (through) l.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.5f + l.random.nextFloat() * 0.3f);
        else { l.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.2f, 0.6f + l.random.nextFloat() * 0.15f); l.playSound(null, p.x, p.y, p.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.18f, 1.9f); }
        return !through ? 0 : c == 0 ? 0.92 : Math.max(0.3, 1 - stop / amount * 0.8);
    }

    // ================================================================== as good as new
    /** Once a second or so: a machine without a scratch has whole windows. */
    static void tick(Heavy h) {
        Entity e = h.self();
        if ((e.tickCount + e.getId()) % 20 != 0 || !e.hasAttached(TYPE)) return;
        if (Matter.damage(h) < 0.002) { e.removeAttached(TYPE); if (e.level() instanceof ServerLevel l) l.playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.8f, 1f); }
    }
}
