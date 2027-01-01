package com.monolith.f35b.entity;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.war.Npc;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * What a soldier does besides shooting: he takes cover when he is hit or his magazine is empty, dresses his wounds behind it, throws a grenade at whoever sits behind
 * a wall, goes round him, looks for him where he was last seen, shouts to his comrades, and walks his rounds when nothing happens. How much of it he can do says his
 * level, see {@link Npc}. Everything that asks the world many questions is paid out of one purse for the whole server, so that a battle of two hundred costs no more
 * thinking than one of twenty.
 */
final class Tactics {
    static final int HOLD = 0, COVER = 1, HEAL = 2, FLANK = 3, SEARCH = 4, HELP = 5, PATROL = 6, TEND = 7;
    private final SoldierEntity s;
    int state, until; private Vec3 goal, seen, lastAt; private int seenAt = -10_000, hurtAt = -10_000, still, nades = 3, nadeCd, kits = 1, rest = 100, stuck; private SoldierEntity patient;
    Tactics(SoldierEntity s) { this.s = s; nadeCd = 60 + s.getRandom().nextInt(160); rest = s.getRandom().nextInt(300); }

    // ================================================================== the purse
    private static long purseTick; private static int purse;
    /** Asks for so many looks through the world; false: this tick others have used them up. */
    private static boolean pay(ServerLevel l, int n) { long t = l.getGameTime(); if (t != purseTick) { purseTick = t; purse = 220; } if (purse < n) return false; purse -= n; return true; }

    private int now() { return s.tickCount; }
    private void go(int st, Vec3 to, int ticks, double speed) { state = st; goal = to; until = now() + ticks; stuck = 0; if (to != null) s.go(to, speed); }
    private void hold() { state = HOLD; goal = null; patient = null; s.stoop(0); }

    /** He sees somebody he has not been looking at. */
    void spotted(ServerLevel l, Entity e, Npc.Level k) {
        boolean fresh = now() - seenAt > 100; seen = e.position(); seenAt = now(); lastAt = seen; still = 0;
        if (fresh) { s.hush(Math.max(2, (int) (k.react() * (0.7 + 0.6 * s.getRandom().nextDouble())))); shout(l, e, k); }
    }
    /** So long as he has him in his eye. */
    void sees(Entity e) { seen = e.position(); seenAt = now(); if (lastAt == null || lastAt.distanceToSqr(seen) > 4) { lastAt = seen; still = 0; } else still++; }
    /** A comrade has called out where somebody is. */
    void hears(Vec3 at) { if (s.enemy() != null || now() - seenAt < 60) return; seen = at; seenAt = now() - 20; }
    void hurt() { hurtAt = now(); }
    /** Where his gun looks while there is nobody to be seen: where he saw the last one. */
    Vec3 mind() { return seen != null && now() - seenAt < 240 ? seen : null; }

    private void shout(ServerLevel l, Entity e, Npc.Level k) {
        int far = k.call(); if (far <= 0) return;
        for (SoldierEntity o : l.getEntitiesOfClass(SoldierEntity.class, s.getBoundingBox().inflate(far, 24, far), o -> o != s && o.isAlive() && s.friend(o))) o.mind().hears(e.position());
        if (k.flank() && s.home != null && l.getEntity(s.home) instanceof GarrisonEntity g) g.radio(l, e.position(), far * 2.2);
    }

    // ================================================================== one tick; true: he is somewhere on business of his own and does not mind his post
    boolean step(ServerLevel l, GarrisonEntity g, Npc.Level k, int beat) {
        Entity e = s.enemy(); float hp = s.getHealth() / s.getMaxHealth();
        if (nadeCd > 0) nadeCd--;
        if (k.nade() > 0 && Npc.now.grenades && beat % 10 == 3 && nadeCd == 0 && nades > 0 && seen != null && (g == null || l.getGameTime() >= g.nades) && toss(l, e)) { if (g != null) g.nades = l.getGameTime() + k.nade() / 2; return true; }      // one after another, not all of them at once
        boolean shotAt = now() - hurtAt < 30;
        boolean free = s.roams() || g == null && s.post == null;                          // whoever has no flag and no window comes out again and looks for the other side, or a fight would never end
        if (state == HOLD || state == PATROL || state == SEARCH) {
            boolean dry = s.reloading() && e != null, bad = hp < 0.45f && kits > 0 && Npc.now.medics;
            if (k.cover() && !s.heavy() && (bad && now() - hurtAt < 200 || shotAt && s.getRandom().nextInt(12) == 0 || dry && s.getRandom().nextInt(30) == 0)) {
                Vec3 c = cover(l, e != null ? e.getEyePosition() : seen != null ? seen.add(0, 1.6, 0) : null); if (c != null) { go(COVER, c, bad ? 160 : 70 + s.getRandom().nextInt(50), 1.4); return true; }
            }
            if (bad && e == null && now() - hurtAt > 80) { go(HEAL, null, 60, 1); return true; }
            if (e != null && k.flank() && free && still > 60 && beat % 20 == 7) { Vec3 c = flank(l, e); if (c != null) { go(FLANK, c, 260, 1.3); still = 0; return true; } }
            if (e == null && seen != null && free && now() - seenAt > 40 && now() - seenAt < 300 && near(g, seen, 34) && state != SEARCH) { go(SEARCH, seen, 260, 1.15); return true; }
            if (e == null && s.role == SoldierEntity.MEDIC && beat % 20 == 5 && Npc.now.medics) { patient = wounded(l); if (patient != null) { go(TEND, patient.position(), 200, 1.3); return true; } }
        }
        switch (state) {
            case COVER -> {
                double d = goal == null ? 0 : s.position().distanceToSqr(goal);
                if (d < 1.4) { s.getNavigation().stop(); s.stoop(0.55f); if (hp < 0.6f && kits > 0 && now() - hurtAt > 24 && Npc.now.medics) { go(HEAL, goal, 60, 1); return true; } }
                else if (beat % 10 == 0) s.go(goal, 1.4);
                if (now() > until || d >= 1.4 && ++stuck > 90) hold(); return state != HOLD;
            }
            case HEAL -> {
                s.getNavigation().stop(); s.stoop(0.55f);
                if ((until - now()) % 12 == 0) { s.heal(s.getMaxHealth() * 0.08f); s.dressed(); l.sendParticles(Fx.HAPPY_VILLAGER, s.getX(), s.getY() + 1, s.getZ(), 4, 0.3, 0.4, 0.3, 0); l.playSound(null, s.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 0.5f, 1.3f); }
                if (now() > until) { kits--; hold(); } return state != HOLD;
            }
            case FLANK, SEARCH, HELP -> {
                double d = goal == null ? 0 : s.position().distanceToSqr(goal);
                if (e != null && state != FLANK && s.distanceTo(e) < 30) { s.getNavigation().stop(); hold(); return true; }
                if (d < 3) { if (state == FLANK) { hold(); return true; } if (rest-- <= 0) { rest = 80; hold(); if (seen != null && now() - seenAt > 60) seen = null; } s.scan(); return true; }
                if (beat % 12 == 0) s.go(goal, state == FLANK ? 1.35 : 1.15);
                if (now() > until || s.getNavigation().isDone() && ++stuck > 30) { hold(); if (e == null) seen = null; } return state != HOLD;
            }
            case TEND -> {
                if (patient == null || !patient.isAlive() || patient.getHealth() > patient.getMaxHealth() * 0.9f || now() > until) { hold(); return false; }
                if (s.distanceToSqr(patient) > 5) { if (beat % 10 == 0) s.go(patient.position(), 1.3); }
                else { s.getNavigation().stop(); s.stoop(0.55f); s.lookTo(patient.getEyePosition()); if (beat % 12 == 0) { patient.heal(patient.getMaxHealth() * 0.07f); patient.dressed(); l.sendParticles(Fx.HAPPY_VILLAGER, patient.getX(), patient.getY() + 1, patient.getZ(), 4, 0.3, 0.4, 0.3, 0); l.playSound(null, s.blockPosition(), SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 0.5f, 1.2f); } }
                return true;
            }
            case PATROL -> {
                if (e != null || seen != null && now() - seenAt < 100) { hold(); return false; }
                double d = goal == null ? 0 : s.position().distanceToSqr(goal);
                if (d < 3 || s.getNavigation().isDone() && ++stuck > 20 || now() > until) { hold(); rest = 80 + s.getRandom().nextInt(240); return true; }
                if (beat % 20 == 0) s.go(goal, 0.75); return true;
            }
            default -> { }
        }
        // nothing happens: he who has no window to hold walks his rounds
        if (e == null && seen == null && s.roams() && g != null && Npc.now.patrols && !s.isPassenger()) {
            if (rest > 0) { rest--; return s.post != null && s.position().distanceTo(Vec3.atBottomCenterOf(s.post)) > 3; }
            BlockPos p = g.somewhere(s.getRandom()); if (p != null) { Vec3 to = Vec3.atBottomCenterOf(p); Path w = s.getNavigation().createPath(to.x, to.y, to.z, 1); if (w != null && w.canReach()) { go(PATROL, to, 700, 0.75); return true; } } rest = 100;
        }
        if (seen != null && now() - seenAt > 400) seen = null;
        return false;
    }

    // ================================================================== places
    private static boolean near(GarrisonEntity g, Vec3 at, double more) { return g == null || at.distanceToSqr(g.position()) < (g.radius() + more) * (g.radius() + more); }
    private static BlockPos stand(ServerLevel l, double x, double y, double z) { BlockPos p = BlockPos.containing(x, y + 0.1, z); for (int dy : new int[]{0, 1, -1, 2, -2, -3}) { BlockPos q = p.above(dy); if (Posts.stand(l, q)) return q; } return null; }
    private boolean shut(ServerLevel l, Vec3 from, Vec3 to) { return l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, s)).getType() != HitResult.Type.MISS; }
    /** Something solid between him and those eyes, a few steps away. */
    private Vec3 cover(ServerLevel l, Vec3 eyes) {
        if (eyes == null || !pay(l, 24)) return null; Vec3 best = null; double bs = 1e9, turn = s.getRandom().nextDouble() * 6.28;
        for (int i = 0; i < 24; i++) {
            double a = turn + i * 2.4, r = 1.5 + i * 0.36; BlockPos p = stand(l, s.getX() + Math.cos(a) * r, s.getY(), s.getZ() + Math.sin(a) * r); if (p == null) continue; Vec3 c = Vec3.atBottomCenterOf(p);
            if (!shut(l, eyes, c.add(0, 0.95, 0))) continue; double v = r + (shut(l, eyes, c.add(0, 1.7, 0)) ? 1.2 : 0) + (c.distanceToSqr(eyes) < 30 ? 6 : 0); if (v < bs) { bs = v; best = c; }
        }
        return best;
    }
    /** Round him, to a side he does not look to. */
    private Vec3 flank(ServerLevel l, Entity e) {
        if (!pay(l, 12)) return null; Vec3 d = s.position().subtract(e.position()); double len = Math.max(1, Math.hypot(d.x, d.z)); int side = (s.getId() & 1) == 0 ? 1 : -1;
        for (int i = 0; i < 6; i++) {
            double a = side * Math.toRadians(60 + 14 * i), r = Math.min(len, 13 + 1.5 * i), x = e.getX() + (d.x * Math.cos(a) - d.z * Math.sin(a)) / len * r, z = e.getZ() + (d.x * Math.sin(a) + d.z * Math.cos(a)) / len * r;
            BlockPos p = stand(l, x, e.getY(), z); if (p == null) continue; Path w = s.getNavigation().createPath(p, 1); if (w != null && w.canReach() && w.getNodeCount() < 60) return Vec3.atBottomCenterOf(p);
        }
        return null;
    }
    private SoldierEntity wounded(ServerLevel l) {
        SoldierEntity b = null; float low = 0.7f;
        for (SoldierEntity o : l.getEntitiesOfClass(SoldierEntity.class, s.getBoundingBox().inflate(26, 10, 26), o -> o != s && o.isAlive() && s.friend(o) && o.role != SoldierEntity.WARDEN)) { float h = o.getHealth() / o.getMaxHealth(); if (h < low) { low = h; b = o; } }
        return b;
    }

    // ================================================================== the grenade
    /** At somebody who sits behind something, or whom he has just lost. */
    private boolean toss(ServerLevel l, Entity e) {
        Vec3 at = e != null ? e.position() : seen; double d = at.distanceTo(s.position()); int ago = now() - seenAt; if (d < 9 || d > 30 || ago > 160) return false;
        if (e != null && still < 50 && s.getRandom().nextInt(4) != 0 || e == null && ago < 16) return false;
        for (LivingEntity o : l.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(6), o -> o != e && s.friend(o))) return false;
        Vec3 from = s.getEyePosition().add(0, 0.1, 0); if (!l.canSeeSky(s.blockPosition().above()) && d > 16) return false; if (!pay(l, 2)) return false;
        nades--; nadeCd = Math.max(40, (int) (s.drill().nade() * (0.75 + 0.5 * s.getRandom().nextDouble()))); throwAt(l, s, from, at, 0.05); return true;
    }
    /** A grenade out of the hand so that it comes down there. */
    static void throwAt(ServerLevel l, SoldierEntity by, Vec3 from, Vec3 at, double stray) {
        Vec3 d = at.subtract(from); double r = Math.hypot(d.x, d.z), t = 14 + r * 0.85, vx = d.x / t * 1.08, vz = d.z / t * 1.08, vy = d.y / t + GrenadeEntity.GRAVITY * t / 2 * 1.03;
        by.lookTo(at); by.swing(net.minecraft.world.InteractionHand.MAIN_HAND, true);
        GrenadeEntity.toss(l, by, from, new Vec3(vx + by.getRandom().nextGaussian() * stray * 0.5, vy, vz + by.getRandom().nextGaussian() * stray * 0.5), GrenadeEntity.HAND_FRAG, (int) t + 22);
        l.playSound(null, by.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.HOSTILE, 0.8f, 0.6f);
    }

    // ================================================================== what is said to him
    /** The flag has heard over the radio that another base is under attack. */
    /** Sent there by whoever leads the attack, whatever his trade is. */
    void march(Vec3 at) { if ((state == HOLD || state == PATROL) && s.enemy() == null && (goal == null || goal.distanceToSqr(at) > 1)) go(HELP, at, 900, 1.2); }
    void help(Vec3 at) { if (state == HOLD || state == PATROL) if (s.enemy() == null && s.roams()) go(HELP, at, 900, 1.2); }
    static List<Integer> states() { return List.of(HOLD, COVER, HEAL, FLANK, SEARCH, HELP, PATROL, TEND); }
}
