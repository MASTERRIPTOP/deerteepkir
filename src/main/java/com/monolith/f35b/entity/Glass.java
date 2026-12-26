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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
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
    private static final class Shot { Heavy h; Panes w; Panes.Hit g, /* where it leaves again when nobody is in the way */ out; LivingEntity man; Entity by; long tick; double k = -1; boolean sheet, inside; /* a tyre instead of a window */ int wheel = -1; Vec3 at; }
    private static Shot last;

    private static byte[] bytes(ByteBuffer b) { byte[] a = new byte[b.remaining()]; b.get(a); return a; }
    private Glass() { }
    public static void init() { net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> settle()); }
    /** A shot whose blow never came, because whom it met cannot be hurt just now: the glass between them breaks all the same. Only guns and arrows, others may ask what lies on a line without shooting. */
    private static void settle() {
        Shot s = last;
        last = null;
        if (s != null && s.k < 0 && (s.g != null || s.wheel >= 0) && !s.h.self().isRemoved() && (Panels.armed(s.by) || s.by.getType().is(EntityTypeTags.ARROWS))) share(s, 7);
    }

    /** 0 whole .. 100 out. */
    public static int wear(byte[] s, int pane) { return s == null || pane >= s.length ? 0 : s[pane]; }
    private static Panes of(Heavy h) { Matter.Form f = Matter.form(h); return f == null ? null : Panes.ALL.get(f.id); }

    // ================================================================== lines
    /** @param f the machine @param g where the line comes in */
    public record Way(Matter.Form f, Panes.Hit g) { }
    /**
     * The first window on a line, unless the hull is met before it. The columns the hull is made of have gaps where a pane lies aslant, so windows are asked for themselves.
     * @param far how far the line has got already, as a share of its length @param hit what it has met there: a window of that machine may lie a hand behind its hull
     */
    public static Way first(Level l, Vec3 from, Vec3 to, Predicate<Entity> which, double far, Entity hit) {
        double len = from.distanceTo(to), near = 0.35 / Math.max(1e-6, len);
        Way r = null;
        V3 a = Matter.v(from), d = Matter.v(to).sub(a);
        for (Matter.Form f : Matter.forms(l)) {
            Entity e = f.h.self();
            Panes w = Panes.ALL.get(f.id);
            if (w == null || f.now == null || e.isRemoved() || e instanceof WreckEntity) continue;
            V3 c = Matter.v(e.position());
            double k = Math.max(0, Math.min(1, c.sub(a).dot(d) / Math.max(1e-9, d.lenSq())));
            if (a.add(d.mul(k)).sub(c).lenSq() > (f.hull.reach + 1) * (f.hull.reach + 1) || !which.test(e)) continue;
            Panes.Hit g = w.ray(f.body().in(a), f.body().in(a.add(d)), 0);
            if (g == null || g.t() > far + (hit != null && (hit == e || hit.getVehicle() == e) ? near : 0) || r != null && r.g.t() <= g.t()) continue;
            Matter.Hit s = Matter.ray(f, from, to);
            if (s != null && g.t() > s.t() + near) continue;                                      // sheet metal comes first
            r = new Way(f, g);
        }
        return r;
    }

    /** What a line from a gun, a bow or a bullet really meets, after the game has found the nearest entity. @param which whom the asker lets count */
    public static EntityHitResult meet(ServerLevel l, Entity by, Vec3 from, Vec3 to, Predicate<Entity> which, EntityHitResult r) {
        settle();
        if (by instanceof Projectile && !by.getType().is(EntityTypeTags.ARROWS) && BuiltInRegistries.ENTITY_TYPE.getKey(by.getType()).getNamespace().equals("minecraft")) return r;      // no window minds a snowball
        Panels.flush(l, by, from, r == null ? to : r.getLocation());
        Entity own = by.getVehicle(), hit = r == null ? null : r.getEntity();
        if (by instanceof LivingEntity && own instanceof Heavy h) leave(l, h, by, from, r == null ? to : r.getLocation());
        double len = from.distanceTo(to);
        if (len < 1e-3) return r;
        double far = r == null ? 1 : r.getLocation().distanceTo(from) / len;
        Way w = first(l, from, to, e -> e != by && e != own && which.test(e), far, hit);
        Wheels.Strike t = Wheels.first(l, from, to, e -> e != by && e != own && which.test(e), w == null ? far : Math.min(far, w.g.t()), hit);
        if (t != null) { Shot s = new Shot(); s.h = t.f().h; s.by = by; s.tick = l.getGameTime(); s.wheel = t.i(); s.at = from.lerp(to, t.t()); last = s; return new EntityHitResult(s.h.self(), s.at); }
        if (w != null) return through(l, w.f, by, from, to, which, w.g, w.g.t());
        Heavy h = hit instanceof Heavy k ? k : hit != null && hit.getVehicle() instanceof Heavy k && !open(hit) ? k : null;
        if (h == null || h.self() == by || h.self() == own) return r;
        Matter.Form f = Matter.form(h);
        if (f == null || f.now == null) return r;
        Panes p = Panes.ALL.get(f.id);
        if (h instanceof PickupEntity && p != null && p.armour == 0) { EntityHitResult q = through(l, f, by, from, to, which, null, far); return q == null ? r : q; }
        return hit == h.self() ? r : new EntityHitResult(h.self(), r.getLocation());                 // a head that sticks out of the roof only as far as the game knows
    }

    /** Into the machine. @param g the window, null: through the sheet metal of a car @param t how far along the line that is */
    private static EntityHitResult through(ServerLevel l, Matter.Form f, Entity by, Vec3 from, Vec3 to, Predicate<Entity> which, Panes.Hit g, double t) {
        Shot s = new Shot();
        s.h = f.h; s.w = Panes.ALL.get(f.id); s.by = by; s.tick = l.getGameTime(); s.g = g; s.sheet = g == null;
        V3 a = f.body().in(Matter.v(from)), d = f.body().in(Matter.v(to)).sub(a);
        double[] at = {9, 0};
        s.man = g != null && s.w.panes[g.pane()].lamp ? null : man(f.h, f, a, d, t, which, at);
        if (s.man == null && s.sheet) return null;
        if (s.man == null && s.w.armour == 0) { Panes.Hit o = s.w.ray(a, a.add(d), Math.min(1, t + 0.3 / Math.max(0.3, d.len()))); if (o != null) s.out = o; }
        last = s;
        if (s.man == null) return new EntityHitResult(f.h.self(), Matter.v(f.body().out(g.at())));
        Vec3 p = from.lerp(to, at[0]);
        double eye = s.man.getEyeY();
        return new EntityHitResult(s.man, new Vec3(p.x, at[1] > 0 ? eye : Math.min(p.y, eye - 0.4), p.z));           // guns tell a head by the height of the eyes
    }

    /** Where the head of somebody on board is, in the world. */
    public static V3 head(Heavy h, Entity p) {
        int seat = h instanceof Seats.Host o ? o.seats().of(p) : h instanceof PickupEntity k ? k.seatOf(p) : -1;
        return seat < 0 ? Matter.v(p.getEyePosition()) : h instanceof Seats.Host o ? o.place(seat) : ((PickupEntity) h).place(seat);
    }
    private static final java.util.Map<String, Boolean> OPEN = new java.util.HashMap<>();
    /** On a bike, in an open jeep, at the gun in the back of a pickup: no roof over his head, so rounds that fly there find him as if he stood on the ground. */
    public static boolean open(Entity p) {
        if (!(p.getVehicle() instanceof Heavy h) || !(h instanceof PickupEntity || h instanceof ShipEntity)) return false;
        Matter.Form f = Matter.form(h);
        int seat = h instanceof Seats.Host o ? o.seats().of(p) : ((PickupEntity) h).seatOf(p);
        if (f == null || f.now == null || seat < 0) return false;
        return OPEN.computeIfAbsent(f.id + seat, k -> { V3 e = head(h, p), u = f.body().q().rot(new V3(0, 1, 0)); return Matter.ray(f, Matter.v(e.add(u.mul(0.3))), Matter.v(e.add(u.mul(2.4)))) == null; });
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

    /** For a round of ours that has met a window: the same as for everybody else's bullet, but it knows its own strength. Whoever sits behind the window gets the rest. @return true when a window took it */
    public static boolean round(ServerLevel l, Heavy h, Entity by, Entity gunner, Vec3 at, Vec3 fly, DamageSource src, float strength, float amount) {
        Vec3 d = fly.normalize(), from = at.subtract(d.scale(1.2)), to = at.add(d.scale(7));
        Wheels.Strike t = Wheels.first(l, from, to, e -> e == h.self(), 1.55 / 8.2, null);
        if (t != null) { Wheels.hit(l, h, t.i(), strength, from.lerp(to, t.t())); return true; }
        Matter.Form f = Matter.form(h);
        Panes w = f == null || f.now == null ? null : Panes.ALL.get(f.id);
        if (w == null) return false;
        Way g = first(l, from, to, e -> e == h.self(), 1.2 / 8.2, h.self());
        if (g == null && !(h instanceof PickupEntity && w.armour == 0)) return false;
        last = null;
        EntityHitResult r = through(l, f, by, from, to, e -> e != gunner && e.isAlive() && !e.isSpectator(), g == null ? null : g.g, g == null ? 1.2 / 8.2 : g.g.t());
        Shot s = last;
        last = null;
        if (r == null || s == null) return false;
        double k = share(s, strength);
        if (s.man != null && k > 0) { s.man.invulnerableTime = 0; s.man.hurtServer(l, src, (float) (amount * k * (r.getLocation().y >= s.man.getEyeY() - 0.01 ? 2 : 1))); }
        return g != null;
    }

    // ================================================================== blows
    private static Shot mine(Entity e, DamageSource src) {
        Shot s = last;
        if (s == null || s.tick != e.level().getGameTime() || src.is(DamageTypeTags.IS_EXPLOSION) || src.getEntity() != s.by && src.getDirectEntity() != s.by) return null;
        return s;
    }
    private static double share(Shot s, float amount) {
        if (s.k < 0) {
            ServerLevel l = (ServerLevel) s.h.self().level();
            if (s.wheel >= 0) { s.k = 0; Wheels.hit(l, s.h, s.wheel, Math.min(60, amount), s.at); return 0; }
            s.k = blow(l, s, amount);
            if (s.k > 0 && s.out != null) { Shot o = new Shot(); o.h = s.h; o.w = s.w; o.g = s.out; o.by = s.by; o.tick = s.tick; o.inside = true; blow(l, o, amount * s.k); }      // in at one window and out at another
        }
        return s.k;
    }

    /** How much of a blow is left for this one after the window, 1 if none was in the way. */
    public static float left(LivingEntity e, DamageSource src, float amount) {
        Shot s = mine(e, src);
        return s == null || s.man != e ? 1 : (float) share(s, amount);
    }
    /** The machine itself: true when a window took the blow. */
    public static boolean took(Heavy h, DamageSource src, float amount) {
        Shot s = mine(h.self(), src);
        if (s == null) return Wheels.slashed(h, src, amount);
        if (s.man != null || s.h != h || s.g == null && s.wheel < 0) return false;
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
        int c = g.lamp ? 0 : s.w.armour;
        double stop = STOP[c] * (1 - 0.6 * wear / OUT), size = Math.max(0.5, Math.min(1.8, Math.sqrt(g.area / 0.5)));
        boolean through = s.inside || amount > stop;
        wear = g.lamp ? OUT : Math.min(OUT, wear + (int) Math.ceil(amount / (LAST[c] * size) * OUT));        // a lamp takes one bullet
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
            com.monolith.f35b.garage.Keys.stir(e, s.by);
        } else if (through) l.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.8f, 1.5f + l.random.nextFloat() * 0.3f);
        else { l.playSound(null, p.x, p.y, p.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 1.2f, 0.6f + l.random.nextFloat() * 0.15f); l.playSound(null, p.x, p.y, p.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.18f, 1.9f); }
        return !through ? 0 : c == 0 ? 0.92 : Math.max(0.3, 1 - stop / amount * 0.8);
    }

    private static final double[] SHOCK = {2.6, 0.9, 0.5};
    /** The wave of an explosion: thin windows fall out far around it, thick ones only close by. @param cover something solid stands between */
    static void shock(ServerLevel l, Heavy h, Vec3 at, double radius, boolean cover) {
        Matter.Form f = Matter.form(h);
        Panes w = f == null || f.now == null || h instanceof WreckEntity ? null : Panes.ALL.get(f.id);
        if (w == null) return;
        Entity e = h.self();
        double reach = radius * (cover ? 0.4 : 1);
        V3 c = f.body().in(Matter.v(at)), last = null;
        byte[] was = e.getAttached(TYPE), now = null;
        int n = w.panes.length, broke = 0;
        for (int i = 0; i < n; i++) {
            Panes.Pane g = w.panes[i];
            V3 d = c.sub(g.mid);
            double k = reach * SHOCK[g.lamp ? 0 : w.armour] * (g.look.dot(d) > 0 ? 1 : 0.8), far = d.len();                 // the wave goes round a car
            int old = wear(was, i), add = far > k ? 0 : far < k * 0.7 ? OUT : (int) (OUT * (k - far) / (k * 0.3) * (0.5 + l.random.nextDouble()));
            if (add <= 0 || old >= OUT) continue;
            if (now == null) now = was == null ? new byte[n] : was.clone();
            now[i] = (byte) Math.min(OUT, old + add);
            if (now[i] < OUT) continue;
            broke++; last = f.body().out(g.mid);
            if (broke < 9) l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (w.armour == 0 ? Blocks.GLASS : Blocks.LIGHT_GRAY_STAINED_GLASS).defaultBlockState()), true, true, last.x, last.y, last.z, 12, 0.25, 0.2, 0.25, 0.08);
        }
        if (now == null) return;
        int keep = n;                                                                    // holes in glass that is gone go with it
        for (int o = n; o + 8 <= now.length; o += 8) if (now[now[o + 6] & 255] < OUT) { System.arraycopy(now, o, now, keep, 8); keep += 8; }
        e.setAttached(TYPE, java.util.Arrays.copyOf(now, keep));
        h.harm(0.004);
        if (last != null) l.playSound(null, last.x, last.y, last.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.8f, w.armour == 0 ? 0.8f : 0.55f);
    }

    /** How many windows are gone. */
    public static int out(Heavy h) { Panes w = of(h); byte[] s = h.self().getAttached(TYPE); int n = 0; if (w != null && s != null) for (int i = 0; i < w.panes.length; i++) if (!w.panes[i].lamp && wear(s, i) >= OUT) n++; return n; }
    /** Lamps that are shot out: 1 and 2 the headlights, left and right, 4 and 8 the ones at the back. */
    public static int dark(Heavy h) {
        byte[] s = h.self().getAttached(TYPE); Panes w = s == null ? null : of(h); int r = 0;
        if (w != null) for (int i = 0; i < w.panes.length; i++) if (w.panes[i].lamp && wear(s, i) >= OUT) { V3 m = w.panes[i].mid; r |= (Math.abs(m.x) < 0.12 ? 3 : m.x < 0 ? 1 : 2) << (m.z < 0 ? 0 : 2); }
        return r;
    }
    /** Has it windows that a stone would break? */
    public static boolean thin(Heavy h) { Panes w = of(h); return w != null && w.armour == 0; }

    // ================================================================== as good as new
    /** The window with a scratch on this line, or the nearest one to where the line meets the hull; -1: none. @param at in the frame of the mesh, may be null */
    public static int broken(Heavy h, Vec3 from, Vec3 to, V3 at) {
        Matter.Form f = Matter.form(h); Panes w = of(h); byte[] s = h.self().getAttached(TYPE);
        if (f == null || f.now == null || w == null || s == null) return -1;
        V3 a = f.body().in(Matter.v(from)), b = f.body().in(Matter.v(to)); Panes.Hit g = w.ray(a, b, 0);
        if (g != null && wear(s, g.pane()) > 0) return g.pane();
        V3 c = g != null ? g.at() : at; int r = -1; double best = 1.6;
        if (c != null) for (int i = 0; i < w.panes.length; i++) if (wear(s, i) > 0) { double d = w.panes[i].mid.sub(c).len(); if (d < best) { best = d; r = i; } }
        return r;
    }
    /** A new pane in this one frame. */
    public static void glaze(Heavy h, int pane) {
        Entity e = h.self(); Panes w = of(h); byte[] s = e.getAttached(TYPE);
        if (w == null || s == null || pane < 0 || pane >= w.panes.length) return;
        int n = w.panes.length, keep = n; byte[] now = s.clone(); now[pane] = 0;
        for (int o = n; o + 8 <= s.length; o += 8) if ((s[o + 6] & 255) != pane) { System.arraycopy(s, o, now, keep, 8); keep += 8; }
        boolean any = false; for (int i = 0; i < n; i++) any |= now[i] > 0;
        if (any) e.setAttached(TYPE, java.util.Arrays.copyOf(now, keep)); else e.removeAttached(TYPE);
    }
    /** Once a second or so: a machine without a scratch has whole windows. */
    static void tick(Heavy h) {
        Entity e = h.self();
        if ((e.tickCount + e.getId()) % 20 != 0 || !e.hasAttached(TYPE)) return;
        if (Matter.damage(h) < 0.002) { e.removeAttached(TYPE); if (e.level() instanceof ServerLevel l) l.playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 0.8f, 1f); }
    }
}
