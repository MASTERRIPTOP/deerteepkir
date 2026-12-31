package com.monolith.f35b.army;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.war.Conf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A company that marches round a base, day and night: an officer before it, the flag behind him, then the ranks, all in step. It goes on whether anybody looks or not;
 * the men themselves are there only while there is somebody to see them, so that a hundred bases cost the server nothing. Met with fire it breaks up, takes cover and fights,
 * and when it is quiet again it falls in and marches on.
 */
public final class Company {
    public static final int MOST = 32, MARCH = 0, HALT = 1, FIGHT = 2, GATHER = 3;
    /** Blocks in a tick; two steps in a second. */
    public static final double PACE = 0.09;
    /** What the soldiers do with themselves, see the renderer: in the ranks, with the flag, at the head, standing, saluting. */
    public static final int RANK = 4, COLOURS = 5, LEAD = 6, EASE = 7, SALUTE = 8;
    private static final double SEEN = 88, LOST = 118; private static final int FRESH = 20 * 60;
    private static final Set<Company> ALL = ConcurrentHashMap.newKeySet();

    public final GarrisonEntity base;
    /** How many there should be, how many are left, how far along the way the officer is, and how far from the flag the way goes. */
    public int want, left, beat; public double at;
    private Beat.Way way; private Survey survey; private CompletableFuture<Beat.Way> job; private int again, fresh, state, since, calm; private double stop = -1;
    private final List<SoldierEntity> men = new ArrayList<>();

    public Company(GarrisonEntity g) { base = g; }

    // ------------------------------------------------------------------ all of them
    public static void init() {
        ServerTickEvents.END_WORLD_TICK.register(l -> { if (ALL.isEmpty()) return; for (Company c : ALL) if (c.base.level() == l) try { if (c.base.isRemoved()) { c.dismiss(); ALL.remove(c); } else c.tick(l); } catch (RuntimeException e) { System.err.println("[monolith_f35b] a company at " + c.base.blockPosition() + ": " + e); c.dismiss(); c.way = null; c.again = 1200; } });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (Company c : ALL) c.dismiss(); ALL.clear(); });
    }
    /** The base is there and has a company: from now on it lives. */
    public void enlist() { if (want > 0) ALL.add(this); }
    private static int afoot() { int n = 0; for (Company c : ALL) n += c.men.size(); return n; }

    /** From the menu, from a command or from the map. */
    public void order(int n, int round) {
        n = Math.max(0, Math.min(MOST, n)); round = Math.max(12, Math.min(96, round)); boolean moved = round != beat; dismiss(); if (n > want || want == 0) left = n; want = n; left = Math.min(left, want); if (moved) { beat = round; way = null; survey = null; job = null; again = 0; }
        if (want > 0) ALL.add(this); else { ALL.remove(this); way = null; }
    }
    /** Walks somewhere else than round its base: through these places in turn. */
    public void route(ServerLevel l, List<BlockPos> places) { dismiss(); way = null; survey = null; job = null; through = places.size() < 2 ? null : new ArrayList<>(places); again = 0; }
    private List<BlockPos> through;

    public List<SoldierEntity> men() { return men; }
    public int state() { return state; }
    public Beat.Way way() { return way; }
    public boolean marches() { return !men.isEmpty(); }

    // ------------------------------------------------------------------ the ground it walks on
    /** Is there anybody within so many blocks? */
    static boolean watched(ServerLevel l, BlockPos o, double far) { for (ServerPlayer p : l.players()) if (Math.hypot(p.getX() - o.getX(), p.getZ() - o.getZ()) < far) return true; return false; }
    private static final TicketType LOOKING = Registry.register(BuiltInRegistries.TICKET_TYPE, MonolithF35B.id("looking"), new TicketType(100, TicketType.FLAG_LOADING));
    /** Reads on; the land that is not there is sent for, so that the way is known before anybody has come so close that he would see men appear. */
    static boolean read(ServerLevel l, Survey s, BlockPos o) { int was = s.done; if (s.read(l, 3000)) return true; if (s.done == was) l.getChunkSource().addTicketWithRadius(LOOKING, new ChunkPos(o), Math.min(8, (s.w / 2 >> 4) + 1)); return false; }
    private void plan(ServerLevel l) {
        if (again > 0) { again--; return; }
        if (job != null) { if (!job.isDone()) return; Beat.Way w; try { w = job.join(); } catch (RuntimeException e) { w = null; } job = null; if (w == null) { again = 20 * 180; return; } way = w; at = at > 0 ? at % way.length : away(l); return; }
        BlockPos o = base.blockPosition(); if (!watched(l, o, beat + 130)) { again = 40; return; }
        if (survey == null) {
            int x0 = o.getX() - beat - 16, x1 = o.getX() + beat + 16, z0 = o.getZ() - beat - 16, z1 = o.getZ() + beat + 16;
            if (through != null) { x0 = z0 = Integer.MAX_VALUE; x1 = z1 = Integer.MIN_VALUE; for (BlockPos p : through) { x0 = Math.min(x0, p.getX() - 18); x1 = Math.max(x1, p.getX() + 18); z0 = Math.min(z0, p.getZ() - 18); z1 = Math.max(z1, p.getZ() + 18); } if ((long) (x1 - x0) * (z1 - z0) > 400_000) { through = null; return; } }
            survey = new Survey(x0, z0, x1, z1);
        }
        if (!read(l, survey, o)) { again = 5; return; }
        Survey s = survey; survey = null; List<BlockPos> t = through; job = CompletableFuture.supplyAsync(() -> {
            s.clean(); if (t == null) return Beat.round(s, o.getX(), o.getY(), o.getZ(), beat);
            List<int[]> q = new ArrayList<>(); for (BlockPos p : t) { int y = s.at(p.getX(), p.getZ(), p.getY()); if (y != Beat.Ground.NONE) q.add(new int[]{p.getX(), y, p.getZ()}); } return Beat.through(s, q);
        });
    }

    /** Nobody has seen it yet: it begins where it is farthest from everybody. */
    private double away(ServerLevel l) {
        double best = 0, bd = -1; double[] q = new double[7];
        for (int i = 0; i < 24; i++) { double s = way.length * i / 24, d = 1e9; way.at(s, q); for (ServerPlayer p : l.players()) d = Math.min(d, Math.hypot(p.getX() - q[0], p.getZ() - q[2])); if (d > bd) { bd = d; best = s; } } return best;
    }

    // ------------------------------------------------------------------ life
    private final double[] o = new double[7];
    private void tick(ServerLevel l) {
        if (want <= 0) { dismiss(); ALL.remove(this); return; } if (beat < 12) beat = Math.max(16, base.radius() + 14); if (way == null) { dismiss(); plan(l); return; }
        for (SoldierEntity s : men) if (s.isRemoved() && !fallen(s)) { dismiss(); return; }          // the land under some of them has gone to sleep: they are away, not dead
        men.removeIf(Company::fallen); if (!men.isEmpty()) left = men.size();
        if (left < want && ++fresh >= FRESH) { fresh = 0; if (state != FIGHT) { left++; if (!men.isEmpty()) join(l); } }
        way.at(at, o); double hx = o[0], hz = o[2], near = 1e9; for (ServerPlayer p : l.players()) near = Math.min(near, Math.hypot(p.getX() - hx, p.getZ() - hz));
        if (men.isEmpty()) {
            at = (at + PACE) % way.length;                                                         // nobody sees it, and it marches on
            if (near < SEEN && left > 0 && l.getGameTime() % 20 == Math.floorMod(base.getId(), 20) && afoot() + left <= Conf.main.companies_men) muster(l);
            return;
        }
        if (near > LOST) { dismiss(); return; }
        since++; int files = Beat.files(men.size());
        boolean foe = false; for (SoldierEntity s : men) if (s.enemy() != null || s.wary()) { foe = true; break; }
        if (foe) { calm = 0; if (state != FIGHT) { state = FIGHT; since = 0; for (SoldierEntity s : men) s.scatter(); } } else calm++;
        switch (state) {
            case FIGHT -> { if (calm > 260) { state = GATHER; since = 0; SoldierEntity f = men.get(0); at = way.nearest(f.getX(), f.getZ()); } }
            case GATHER -> { if (far(files, 2.4) < Math.max(1, men.size() / 6) || since > 400) { state = MARCH; since = 0; } }
            case HALT -> { if (since > 170) { state = MARCH; since = 0; stop = at + 60 + l.random.nextInt(80); } }
            default -> {
                double lag = 0; for (int i = 0; i < men.size(); i++) { Beat.place(way, at, i, files, o); lag += Math.min(6, Math.hypot(men.get(i).getX() - o[0], men.get(i).getZ() - o[2])); } lag /= men.size();
                at += PACE * Math.max(0, Math.min(1, 1.35 - lag / 2.2)); if (stop < 0) stop = at + 40 + l.random.nextInt(60); if (at > stop) { state = HALT; since = 0; } if (at >= way.length) { at -= way.length; stop -= way.length; }
                if (l.getGameTime() % 10 == 0 && lag < 1.6) { SoldierEntity m = men.get(men.size() / 2); l.playSound(null, m.getX(), m.getY(), m.getZ(), MonolithF35B.SND_MARCH, SoundSource.NEUTRAL, 0.35f + 0.02f * men.size(), 0.95f + l.random.nextFloat() * 0.1f); }
            }
        }
        for (int i = 0; i < men.size(); i++) { SoldierEntity s = men.get(i); s.unit = i; }
    }
    private int far(int files, double d) { int n = 0; for (int i = 0; i < men.size(); i++) { Beat.place(way, at, i, files, o); if (Math.hypot(men.get(i).getX() - o[0], men.get(i).getZ() - o[2]) > d) n++; } return n; }

    /** Where this man belongs now: x, y, z and the way he is to look. The way on, too: how fast his place itself moves. */
    public void place(SoldierEntity s, double[] out) {
        int files = Beat.files(men.size()), i = Math.max(0, s.unit); Beat.place(way, at, i, files, out);
        if (state != HALT || i == 0) return;                                                      // halted, the files look outward and the last row back
        int col = (i - 1) % files, rows = (men.size() - 2) / files, row = (i - 1) / files; double dx = out[3], dz = out[4];
        if (row == rows && rows > 0) { out[3] = -dx; out[4] = -dz; } else if (col == 0) { out[3] = dz; out[4] = -dx; } else if (col == files - 1) { out[3] = -dz; out[4] = dx; }
    }

    private SoldierEntity make(ServerLevel l, int i) {
        SoldierEntity s = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.TRIGGERED); if (s == null) return null;
        s.home = base.getUUID(); s.side = base.side(); s.unit = i; s.company = this;
        s.role = i == 0 || i == 1 ? SoldierEntity.RIFLE : i % 9 == 4 ? SoldierEntity.MG : i == 6 ? SoldierEntity.TANK_HUNTER : i == 12 ? SoldierEntity.AIR_DEFENCE : i == 9 || i == 20 ? SoldierEntity.SNIPER : SoldierEntity.RIFLE;
        return s;
    }
    private void muster(ServerLevel l) {
        int files = Beat.files(left); for (int i = 0; i < left; i += Math.max(1, left - 1)) { Beat.place(way, at, i, files, o); if (!l.isPositionEntityTicking(BlockPos.containing(o[0], o[1], o[2]))) return; }
        for (int i = 0; i < left; i++) {
            Beat.place(way, at, i, files, o); SoldierEntity s = make(l, i); if (s == null) return; float yaw = (float) Math.toDegrees(Math.atan2(-o[3], o[4]));
            s.setPos(o[0], ground(l, o), o[2]); s.setYRot(yaw); s.setYBodyRot(yaw); s.setYHeadRot(yaw); l.addFreshEntity(s); men.add(s);
        }
        state = MARCH; since = 0; calm = 0; stop = -1;
    }
    /** A fresh man comes from the flag and runs after the others. */
    private void join(ServerLevel l) {
        BlockPos p = base.blockPosition(); if (!l.isPositionEntityTicking(p)) { left--; return; } SoldierEntity s = make(l, men.size()); if (s == null) return;
        s.setPos(base.getX() + 0.4, base.getY() + 0.1, base.getZ() + 1.2); l.addFreshEntity(s); men.add(s);
    }
    private static double ground(ServerLevel l, double[] o) { BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); int y = (int) Math.round(o[1]); for (int k = 2; k >= -3; k--) { p.set((int) Math.floor(o[0]), y + k - 1, (int) Math.floor(o[2])); double h = Survey.high(l, p); if (h > 0.4) return p.getY() + h + 0.01; } return o[1]; }
    /** One of them has given himself up: nobody waits for him. */
    public void lose(SoldierEntity s) { men.remove(s); if (!men.isEmpty()) left = men.size(); else left = 0; }
    /** They are gone, their number is remembered. */
    public void dismiss() { if (men.isEmpty()) return; left = 0; for (SoldierEntity s : men) if (!fallen(s)) { left++; if (!s.isRemoved()) s.discard(); } men.clear(); state = MARCH; since = 0; }
    /** Dead, and not only out of sight. */
    private static boolean fallen(SoldierEntity s) { return s.getHealth() <= 0 || s.getRemovalReason() == net.minecraft.world.entity.Entity.RemovalReason.KILLED; }

}
