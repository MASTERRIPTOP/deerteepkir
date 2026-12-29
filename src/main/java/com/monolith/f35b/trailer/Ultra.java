package com.monolith.f35b.trailer;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Breakup;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.FleetTank;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.PrigovorEntity;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.Tracks;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.Sprung;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.suit.Livery;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The director of the second film. The first film's director, {@link Trailer}, keeps the house: the world of the studio, the orders, the clock, the way back
 * for whoever watches. This one brings on the cast of the field, puts everybody where {@link UltraScript} and {@link UltraWays} have him at every tick, and lets
 * happen what they say. Whatever the film changes on the field is told from the tick alone, never remembered: a shot shown alone finds the field as the whole
 * film would have left it. Nothing on the field is hurt by chance: the machines are led and cannot be harmed, the shells are shells of the film.
 */
public final class Ultra {
    /**
     * Whoever watches hangs here, over the top of the obelisk: the whole field is within his sight wherever the eye is, and none of it has to arrive after a cut.
     * No higher than that: a server shows a player only what is near enough to him, and the far end of the field must be.
     */
    static final V3 SEAT = new V3(Pitch.CX, 40, Pitch.CZ);
    /** Where the searchlights point: a place high over the obelisk. */
    private static final V3 APEX = new V3(Pitch.CX, 72, Pitch.CZ);
    /** The flags of the eleven countries, as the mod names them, in the order of {@link Pitch}. */
    private static final String[] FLAG = {"gb", "de", "il", "it", "cn", "ru", "us", "ua", "fr", "kr", "jp"};

    static final class Cast {
        SoldierEntity man; final UltraScript.Man m = new UltraScript.Man();
        /** The one in the air, and where the script has it. */
        com.monolith.f35b.entity.AircraftEntity jet; final com.monolith.f35b.trailer.Script.Pose air = new com.monolith.f35b.trailer.Script.Pose();
        final boolean[] lit = new boolean[Pitch.N]; final Entity[] beam = new Entity[Pitch.N];
        /** The ticks of the film at which the pistol has been heard in this showing: at the sky, at the eye. */
        int sky = -1, eye = -1;
        final UltraWays.Car car = new UltraWays.Car();
        /** What has happened on the field so far in this showing, by its place in the list; how many shells have been fired; which machines are wrecks, and where. */
        final boolean[] done = new boolean[UltraWays.EVENTS.size()]; int shells; final V3[] wreck = new V3[UltraScript.UNITS]; final Entity[] hulk = new Entity[UltraScript.UNITS];
        /**
         * Every shot of the film reckoned once: the tick it is fired on, how many ticks of the game its shell flies, the tick of the film on which that is over, where it leaves
         * the gun, which way, how far it flies. A shell that was fired in this showing says itself when it is there; one fired before this part of the film began goes by the tick.
         */
        int[] fire, life, arrive; V3[] from, dir; double[] far; Entity[] shell; boolean[] hit;
        /** How many cases his pistol has thrown out; and, once the showing is over, how many machines were left then and how many of them had a track off. */
        int cases, alive = -1, off;
        /** How the game went while the film ran slow, and while it stood still: ticks of the film gone by then, and ticks of the game. */
        long gameAt = -1; int slowFilm, slowGame, stillFilm, stillGame;
    }
    /** Told once a tick of the game, after the film's ticks of it are done: how many those were, and whether the film runs slow or stands still just now. */
    static void paced(Trailer.Show s, long game, boolean slow, boolean still, int steps) {
        Cast c = s.ultra; if (c == null) return;
        if (c.gameAt >= 0) { int moved = (int) (game - c.gameAt); if (slow) { c.slowFilm += steps; c.slowGame += moved; } if (still) { c.stillFilm += steps; c.stillGame += moved; } }
        c.gameAt = game;
    }
    /** What the last showing was like, kept when it is over: whoever asks afterwards is not racing its end. */
    private static Cast last;

    /** So many ticks before its first picture a part of the film begins, with nothing to be seen: what is in the air in that picture has to have been fired. */
    static int pre(Plan p, int first) { return first > 0 ? 12 : 0; }

    static void cast(Trailer.Show s, ServerLevel l) {
        Cast c = s.ultra = last = new Cast(); Plan p = s.plan; double b0 = p.beatAt(s.pre);
        SoldierEntity m = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.COMMAND); m.addTag(Trailer.TAG); m.star();
        UltraScript.man(p, s.pre, c.m); stand(m, c.m); c.man = m; l.addFreshEntity(m);
        s.dolly = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); s.dolly.addTag(Trailer.TAG); l.addFreshEntity(s.dolly);
        for (int k = 0; k < Pitch.N; k++) lamp(l, k, false);
        for (int u = 0; u < UltraScript.UNITS; u++) {
            Entity e = Trailer.make(l, UltraScript.UNIT[u]); if (!(e instanceof TankEntity t)) throw new IllegalStateException(UltraScript.UNIT[u] + " is no tank");
            t.rails = true; int k = UltraScript.LAND[u]; e.setAttached(Livery.TYPE, new Livery(k < 0 ? "mono" : FLAG[k], ""));               // its country's flag on its own paint; the three of MONOLITH carry the letter
            if (t instanceof PrigovorEntity g && UltraWays.cloaked(b0)) { g.hide = true; g.cloak = 1; }
            s.unit[u] = e; lead(s, u, s.pre); l.addFreshEntity(e);
            if (b0 >= UltraWays.lost(u)) lose(s, l, u, UltraWays.tickAt(p, UltraWays.lost(u)), false);                                   // lost before this part of the film begins: it is a wreck already
        }
        // the one in the air: there for the showings that reach its beats, led like the rest
        if (p.beatAt(s.last) > UltraScript.JET_ON && b0 < UltraScript.JET_OFF && Trailer.make(l, "su57") instanceof com.monolith.f35b.entity.AircraftEntity a) {
            a.rails = true; a.setAttached(Livery.TYPE, new Livery("mono", "")); c.jet = a; fly(c, p, s.pre); l.addFreshEntity(a);
        }
        // every shot, reckoned once
        int n = UltraWays.SHOTS.size(); c.fire = new int[n]; c.life = new int[n]; c.arrive = new int[n]; c.from = new V3[n]; c.dir = new V3[n]; c.far = new double[n]; c.shell = new Entity[n]; c.hit = new boolean[n];
        for (int i = 0; i < n; i++) {
            UltraWays.Shot sh = UltraWays.SHOTS.get(i); c.fire[i] = (int) Math.ceil(UltraWays.tickAt(p, sh.beat) - 1e-6);
            V3[] mz = UltraWays.muzzle(p, c.fire[i], sh.unit); c.from[i] = mz[0]; c.dir[i] = mz[1]; double far = sh.far;
            if (far <= 0 && sh.at >= 0) { UltraWays.unit(p, c.fire[i], sh.at, c.car); far = Math.max(2, c.car.pose.pos.sub(mz[0]).len() + sh.far); }
            c.far[i] = far; c.life[i] = Math.max(1, (int) Math.ceil(far / sh.speed));
            c.arrive[i] = (int) Math.ceil(UltraScript.film(p, UltraScript.world(p, c.fire[i]) + c.life[i]) - 1e-6);            // where the film runs slow, the shell is longer on its way by the film's clock
        }
        // what was broken before this part of the film begins is found broken
        for (int i = 0; i < c.done.length; i++) {
            double[] ev = UltraWays.EVENTS.get(i); if (b0 <= ev[0]) continue; c.done[i] = true; double at = UltraWays.tickAt(p, ev[0]);
            if (ev[1] == UltraWays.BREAK_WALL) breach(s, l, (int) ev[2], at, false);
            if (ev[1] == UltraWays.SMASH) smash(l, (int) ev[2], false);
            if (ev[1] == UltraWays.RAIL) hole(l, false);
        }
        for (int i = 0; i < n; i++) {
            UltraWays.Shot sh = UltraWays.SHOTS.get(i); if (c.arrive[i] >= s.pre) continue; c.hit[i] = true;
            if (sh.effect == UltraWays.COLUMN) column(l, sh.arg, false);
            if (sh.effect == UltraWays.TRACK && b0 < UltraWays.MENDED && s.unit[sh.at] instanceof TankEntity t) Tracks.snap(l, t, sh.arg);
        }
    }
    /** What the game of whoever watches has to know of the cast. */
    static void tell(Trailer.Show s, CompoundTag t) { t.putInt("man", s.ultra.man.getId()); t.putInt("jet", s.ultra.jet == null ? -1 : s.ultra.jet.getId()); }
    /** The one in the air at a tick: where it is, how it lies, burners lit, wheels up; its nose flaps out while it stands on its tail. */
    private static void fly(Cast c, Plan p, double n) {
        com.monolith.f35b.entity.AircraftEntity a = c.jet; UltraScript.jet(p, n, c.air); com.monolith.f35b.trailer.Script.Pose o = c.air;
        a.st.pos = o.pos; a.st.q = o.q; a.st.vel = new V3(0, 0, o.speed); a.st.omega = V3.ZERO; a.st.onGround = false; a.st.gear = 0; a.st.canopy = 0; a.st.engine = 1; a.st.n1 = 1;
        a.st.strut[0] = a.st.strut[1] = a.st.strut[2] = 0; a.st.elevator = o.el > 4 && o.el < 111 ? 1 : 0; a.st.lef = o.el > 20 ? 1 : 0;
        a.ctl.afterburner = o.shown; a.ctl.throttle = 1; a.ctl.gearUp = true; a.ctl.engineOn = true;
        a.setPos(o.pos.x, o.pos.y, o.pos.z);
        if (!(a.level() instanceof ServerLevel l) || !o.shown) return;
        // In the dark a dark machine is not seen: as it rears up it lets its decoys go, and the air over its wings turns white while it stands on its tail.
        // The decoys are the film's own, tick for tick: the machine's own salvo would burn on for as long as it likes, whenever the showing began.
        double b = p.beatAt(n);
        if (b >= UltraScript.JET_UP + 0.6 && b < UltraScript.JET_UP + 2.5 && (int) Math.round(n) % 3 == 0) for (int k = -1; k <= 1; k += 2) {
            V3 at = o.pos.add(o.q.rot(new V3(k * 1.4, -0.8, 4)));
            for (int i = 0; i < 3; i++) l.sendParticles(Fx.FIREWORK, true, true, at.x, at.y - i * 0.4, at.z, 6, 0.3, 0.3, 0.3, 0.12);
            l.sendParticles(Fx.FLAME, true, true, at.x, at.y, at.z, 14, 0.5, 0.5, 0.5, 0.10); l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y, at.z, 4, 0.4, 0.4, 0.4, 0.02);
        }
        if (o.el > 35) { V3 right = o.q.rot(new V3(1, 0, 0)), back = o.q.rot(new V3(0, 0.6, 2.5)); for (int k = -1; k <= 1; k += 2) { V3 w = o.pos.add(right.mul(k * 3.2)).add(back); l.sendParticles(Fx.CLOUD, true, true, w.x, w.y, w.z, 4, 0.9, 0.25, 0.9, 0.015); } }
    }
    private static void stand(SoldierEntity m, UltraScript.Man o) { if (o.shown) m.stand(o.x, o.y, o.z, o.yaw, SoldierEntity.STAR); else m.stand(Pitch.CX, -40, Pitch.CZ, 0, SoldierEntity.STAR); }

    /** Puts a machine where the script has it at a tick: its hull on its springs, its turret and gun where the script lays them, its gun as far back as its last shot has left it. */
    private static void lead(Trailer.Show s, int u, double n) {
        Cast c = s.ultra; TankEntity t = (TankEntity) s.unit[u]; UltraWays.unit(s.plan, n, u, c.car); double b = s.plan.beatAt(n);
        t.st.turret = c.car.turret; t.st.gun = c.car.gun; t.st.recoil = UltraWays.recoil(u, c.car.since); t.shots = c.car.shots;
        if (t instanceof PrigovorEntity g) { g.hide = UltraWays.cloaked(b); g.charge = UltraWays.charging(b); }
        if (t instanceof CenturionEntity g) { g.fortWanted = UltraWays.shut(b) > 0.5; g.fort = UltraWays.shut(b); g.vis[CenturionEntity.CUT] = UltraWays.cutting(b) ? 1 : 0; g.cell = 1; g.hot = false; }
        if (t instanceof RaskolEntity g) g.charges = RaskolEntity.MAX_CHARGES;
        Trailer.lead(s, t, u, n, c.car.pose);
    }

    static void place(Trailer.Show s, ServerLevel l, int n) {
        Cast c = s.ultra; Plan p = s.plan;
        if (c.man != null && !c.man.isRemoved()) { UltraScript.man(p, n, c.m); stand(c.man, c.m); }
        for (int u = 0; u < s.unit.length; u++) if (s.unit[u] != null && !s.unit[u].isRemoved()) lead(s, u, n);
        if (c.jet != null && !c.jet.isRemoved()) fly(c, p, n);
        for (int k = 0; k < Pitch.N; k++) {
            boolean want = UltraScript.lit(p, n, k); if (want == c.lit[k]) continue;
            c.lit[k] = want; lamp(l, k, want);
            if (c.beam[k] != null) { c.beam[k].discard(); c.beam[k] = null; }
            if (want) c.beam[k] = beam(l, k);
        }
    }

    // ------------------------------------------------------------------ the searchlights
    private static void lamp(ServerLevel l, int k, boolean on) { int[] a = Pitch.lamp(k); l.setBlock(new BlockPos(a[0] + Pitch.OX, a[1], a[2]), Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, on), 18); }
    /** A beam is a long thin piece of glass, as bright by night as by day, from the lamp to a place over the obelisk: eleven of them make a tent of light over the field. */
    private static Entity beam(ServerLevel l, int k) {
        int[] a = Pitch.lamp(k); V3 from = new V3(a[0] + Pitch.OX + 0.5, a[1] + 1.0, a[2] + 0.5), d = APEX.sub(from); float len = (float) d.len(), wide = 0.55f; V3 u = d.norm();
        Display.BlockDisplay e = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); if (e == null) return null;
        Quaternionf turn = new Quaternionf().rotationTo(0, 1, 0, (float) u.x, (float) u.y, (float) u.z);
        Vector3f off = turn.transform(new Vector3f(-wide / 2, 0, -wide / 2));
        e.setBlockState(Blocks.WHITE_STAINED_GLASS.defaultBlockState()); e.setTransformation(new Transformation(off, turn, new Vector3f(wide, len, wide), new Quaternionf()));
        e.setBrightnessOverride(new Brightness(15, 15)); e.setViewRange(8f); e.setPos(from.x, from.y, from.z); e.addTag(Trailer.TAG); l.addFreshEntity(e); return e;
    }

    // ------------------------------------------------------------------ the pistol
    /** Where the mouth of his pistol is when he fires at the sky from his pedestal, and when he fires at the eye from the armour: beside his right shoulder, as far as his arm and the pistol reach. */
    private static V3 muzzle(UltraScript.Man m, boolean up) { return up ? new V3(m.x - 0.44, m.y + 2.18, m.z + 0.06) : new V3(m.x - 0.34, m.y + 1.30, m.z + 0.88); }
    private static void shot(Cast c, ServerLevel l, UltraScript.Man m, boolean up) {
        V3 at = muzzle(m, up), d = up ? new V3(0, 1, 0) : new V3(0, 0, 1); c.cases++;
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_RIFLE, SoundSource.PLAYERS, 3f, 0.72f);
        for (int i = 0; i < 4; i++) { V3 q = at.add(d.mul(0.08 + i * 0.1)); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, q.x, q.y, q.z, 3, 0.02, 0.02, 0.02, 0.02); }       // the flash: bright and gone in half a second, not a torch
        l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x + d.x * 0.2, at.y + d.y * 0.2, at.z + d.z * 0.2, 10, 0.05, 0.05, 0.05, 0.25);
        l.sendParticles(Fx.SMOKE, true, true, at.x + d.x * 0.3, at.y + d.y * 0.3, at.z + d.z * 0.3, 6, 0.04, 0.04, 0.04, 0.01);
        ItemEntity shell = new ItemEntity(l, at.x - 0.05, at.y - 0.15, at.z - 0.05, new ItemStack(Items.GOLD_NUGGET), -0.16, 0.24, up ? -0.05 : -0.1);      // the case, out to his right
        shell.setNeverPickUp(); shell.addTag(Trailer.TAG); l.addFreshEntity(shell);
    }

    // ------------------------------------------------------------------ what happens
    static void events(Trailer.Show s, ServerLevel l, int n) {
        Cast c = s.ultra; Plan p = s.plan; double b = p.beatAt(n), was = p.beatAt(n - 1);
        double sky = UltraScript.shotSky(p), eye = UltraScript.shotEye(p);
        if (was < sky && b >= sky) { UltraScript.man(p, n, c.m); shot(c, l, c.m, true); c.sky = n; }
        if (was < eye && b >= eye) { UltraScript.man(p, n, c.m); shot(c, l, c.m, false); c.eye = n; }
        // the guns: a shell leaves on the tick its beat falls on; it harms nothing, and what it does where it arrives is written down with it
        for (int i = 0; i < c.fire.length; i++) {
            UltraWays.Shot sh = UltraWays.SHOTS.get(i);
            if (n == c.fire[i] && s.unit[sh.unit] instanceof TankEntity t && !t.isRemoved()) {
                c.shell[i] = ShellEntity.ghost(l, t, c.from[i], c.dir[i].mul(sh.speed), sh.unit == UltraWays.RASKOL || sh.unit == UltraWays.CENTURION ? ShellEntity.AP152 : ShellEntity.AP, c.life[i]); c.shells++;
                Sprung body = s.body[sh.unit]; if (body != null) body.kick(UltraWays.SPEC[sh.unit].mass * 0.1, 2.0);
            }
            if (c.shell[i] != null && !c.shell[i].isRemoved() && c.far[i] >= 20 && sh.speed >= 4.5) {                                         // a salvo is seen from afar by the lines its shells leave
                V3 at = new V3(c.shell[i].getX(), c.shell[i].getY(), c.shell[i].getZ()); int k = (int) Math.ceil(sh.speed / 1.5);
                for (int j = 0; j < k; j++) { V3 q = at.sub(c.dir[i].mul(sh.speed * j / k)); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0); }
            }
            boolean there = c.shell[i] != null ? c.shell[i].isRemoved() || c.shell[i].tickCount >= c.life[i] : n == c.arrive[i];
            if (there && !c.hit[i]) { c.hit[i] = true; c.shell[i] = null; arrive(s, l, sh, c.from[i].add(c.dir[i].mul(c.far[i])), c.dir[i]); }
        }
        // the machines that are lost: the turret off and up, the hull a wreck, and smoke over it for the rest of the film
        for (int u = 0; u < UltraScript.UNITS; u++) {
            if (was < UltraWays.lost(u) && b >= UltraWays.lost(u)) lose(s, l, u, n, true);
            if (c.hulk[u] != null && !c.hulk[u].isRemoved()) c.wreck[u] = new V3(c.hulk[u].getX(), c.hulk[u].getY(), c.hulk[u].getZ());       // what is left of it may roll on a little
            if (c.wreck[u] != null && n % 3 == 0) { V3 w = c.wreck[u]; l.sendParticles(Fx.CAMPFIRE_SIGNAL_SMOKE, true, true, w.x, w.y + 1.6, w.z, 0, 0.02, 0.09, 0.02, 1.0); if (n % 6 == 0) l.sendParticles(Fx.FLAME, true, true, w.x, w.y + 1.2, w.z, 2, 0.9, 0.3, 0.9, 0.01); }
        }
        for (int i = 0; i < c.done.length; i++) {
            double[] ev = UltraWays.EVENTS.get(i); int kind = (int) ev[1], u = (int) ev[2];
            if (kind == UltraWays.MISSILE) { missile(s, l, n, (int) Math.ceil(UltraWays.tickAt(p, ev[0]) - 1e-6), u, ev[3] > 0.5, i); continue; }
            if (c.done[i] || b < ev[0]) continue; c.done[i] = true; boolean seen = was < ev[0];
            switch (kind) {
                case UltraWays.DUST -> { if (seen) dust(s, l, u); }
                case UltraWays.BREAK_WALL -> breach(s, l, u, n, seen);
                case UltraWays.SMOKE -> { if (seen) smoke(s, l, u); }
                case UltraWays.MEND -> { if (s.unit[u] instanceof TankEntity t) Tracks.fit(t, (int) ev[3]); }
                case UltraWays.SMASH -> smash(l, u, seen);
                case UltraWays.RAIL -> { hole(l, seen); if (seen && s.unit[u] instanceof PrigovorEntity g && !g.isRemoved()) { g.reload = 0; g.ap = Math.max(1, g.ap); g.trigger(ShellEntity.AP); } }
                case UltraWays.WAVE -> { if (seen && s.unit[u] instanceof RaskolEntity g && !g.isRemoved()) { g.waveCd = 0; g.charges = RaskolEntity.MAX_CHARGES; g.trigger(RaskolEntity.WAVE); } }
                case UltraWays.PULSE -> { if (seen) pulse(s, l, u); }
                case UltraWays.DROP -> { if (seen) drop(l, u); }
                default -> { }
            }
        }
    }
    private static void burst(ServerLevel l, V3 at, float loud) {
        l.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 3, 0.5, 0.4, 0.5, 0); l.sendParticles(Fx.CLOUD, true, true, at.x, at.y, at.z, 30, 0.8, 0.6, 0.8, 0.09); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 24, 0.3, 0.3, 0.3, 0.7);
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_BLAST, SoundSource.BLOCKS, loud, 1.25f);
    }
    private static void sparks(ServerLevel l, V3 at) {
        l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 46, 0.25, 0.25, 0.25, 0.9); l.sendParticles(Fx.SMOKE, true, true, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.02);
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.BLOCKS, 2.5f, 0.95f);
    }
    /** A shell of the film is where it was sent: what the script says happens there, happens. */
    private static void arrive(Trailer.Show s, ServerLevel l, UltraWays.Shot sh, V3 at, V3 dir) {
        switch (sh.effect) {
            case UltraWays.SPARKS -> sparks(l, at);
            case UltraWays.GLANCE -> { sparks(l, at); V3 off = new V3(dir.x * 0.55 - dir.z * 0.35, 0.62, dir.z * 0.55 + dir.x * 0.35).norm(); ShellEntity.ghost(l, null, at, off.mul(5), ShellEntity.AP, 12); }       // off the turret and away over the roofs
            case UltraWays.TRACK -> { sparks(l, at); if (s.unit[sh.at] instanceof TankEntity t && !t.isRemoved()) Tracks.snap(l, t, sh.arg); }
            case UltraWays.MET -> { burst(l, at, 2.5f); l.sendParticles(Fx.CLOUD, true, true, at.x, at.y, at.z, 50, 1.4, 1.0, 1.4, 0.16); }
            case UltraWays.COLUMN -> column(l, sh.arg, true);
            case UltraWays.BURST -> { burst(l, at, 4f); l.sendParticles(Fx.EXPLOSION_EMITTER, true, true, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0); }
            case UltraWays.SHIELD -> { l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 60, 0.5, 0.9, 0.5, 0.5); l.sendParticles(Fx.END_ROD, true, true, at.x, at.y, at.z, 14, 0.6, 1.0, 0.6, 0.05); l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_REPULSE, SoundSource.BLOCKS, 1.6f, 1.5f); }
            default -> { }
        }
    }
    /** A machine is lost: its turret flies up, what is left of it stands and burns. Seen: with the blast; not seen: it was so before this part of the film began. */
    private static void lose(Trailer.Show s, ServerLevel l, int u, double n, boolean seen) {
        Cast c = s.ultra; if (!(s.unit[u] instanceof TankEntity t) || t.isRemoved()) return;
        UltraWays.unit(s.plan, n, u, c.car); V3 at = c.car.pose.pos; c.wreck[u] = at;
        if (seen) { burst(l, at.add(new V3(0, 1.2, 0)), 5f); l.sendParticles(Fx.EXPLOSION_EMITTER, true, true, at.x, at.y + 1.5, at.z, 1, 0, 0, 0, 0); l.sendParticles(Fx.FLAME, true, true, at.x, at.y + 1.5, at.z, 24, 1.2, 0.8, 1.2, 0.05); }
        long h = u * 0x9E3779B97F4A7C15L; c.hulk[u] = Breakup.of(t, new V3(((h >>> 11 & 255) / 255.0 - 0.5) * 3, seen ? 11.5 + (h >>> 21 & 3) : 2, ((h >>> 31 & 255) / 255.0 - 0.5) * 3)); t.discard();
    }
    /** A tank has braked hard: the dust it was trailing goes on ahead of it. */
    private static void dust(Trailer.Show s, ServerLevel l, int u) {
        Cast c = s.ultra; UltraWays.unit(s.plan, s.done, u, c.car); if (!c.car.pose.shown) return; V3 f = c.car.pose.q.forward(), at = c.car.pose.pos;
        for (int i = 0; i < 26; i++) {
            double side = (l.random.nextDouble() - 0.5) * 3.4, on = l.random.nextDouble() * UltraWays.HALF[u] * 2 - UltraWays.HALF[u];
            l.sendParticles(Fx.CLOUD, true, true, at.x + f.x * on - f.z * side, at.y - UltraWays.SPEC[u].cg + 0.2, at.z + f.z * on + f.x * side, 0, f.x + l.random.nextGaussian() * 0.2, 0.18 + l.random.nextDouble() * 0.2, f.z + l.random.nextGaussian() * 0.2, 0.32);
        }
    }
    /**
     * A machine puts smoke before its gun. The film's own smoke, not the machine's screen: that one hangs for twelve seconds, and four seconds on another shot is taken at the
     * same crossroads. This one is thick while the shot lasts and has blown away before the next comes there.
     */
    private static void smoke(Trailer.Show s, ServerLevel l, int u) {
        Cast c = s.ultra; V3 bore = UltraWays.muzzle(s.plan, s.done, u)[1], d = new V3(bore.x, 0, bore.z); UltraWays.unit(s.plan, s.done, u, c.car); if (!c.car.pose.shown || d.len() < 1e-3) return;
        V3 at = c.car.pose.pos.add(d.norm().mul(6));
        // grey, as a screen is: a wall of haze with pale dust in it and a little dark at its foot; nothing black over the whole picture
        l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, true, true, at.x, at.y + 1.5, at.z, 150, 3.4, 1.5, 3.4, 0.012); l.sendParticles(Fx.CLOUD, true, true, at.x, at.y + 1.0, at.z, 70, 3.2, 1.2, 3.2, 0.05);
        l.sendParticles(Fx.LARGE_SMOKE, true, true, at.x, at.y + 0.9, at.z, 24, 3.0, 0.8, 3.0, 0.02);
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_ATGM, SoundSource.BLOCKS, 0.9f, 1.7f);
    }
    /** The pulse of the second of MONOLITH: its ring is seen, and the five that stand before it go dark. The game's own pulse would put out everything on the field, the other two of MONOLITH with it. */
    private static void pulse(Trailer.Show s, ServerLevel l, int u) {
        if (!(s.unit[u] instanceof RaskolEntity g) || g.isRemoved()) return; g.pulses++;
        l.playSound(null, g.getX(), g.getY(), g.getZ(), MonolithF35B.SND_EMP, SoundSource.NEUTRAL, 3f, 1f);
        for (Entity e : s.unit) if (e instanceof TankEntity t && !t.isRemoved() && t != g && !(t instanceof PrigovorEntity) && !(t instanceof CenturionEntity) && t.distanceTo(g) < 42 && t.getX() < g.getX() - 4 && Math.abs(t.getZ() - g.getZ()) < 8) Jam.hit(l, t, 110);
    }
    /** A turret out of the sky, down beside the man as he walks: one that was blown off somewhere behind him. */
    /**
     * A turret torn off somewhere comes down beside the man as he walks to his machine: behind him and to the side the eye before him looks past, on the paving by the basin.
     * It is let go seventeen blocks up and is down two beats later; then the dust of it. He does not look round.
     */
    private static void drop(ServerLevel l, int down) {
        V3 at = new V3(Pitch.CX - 2.4, Pitch.ground(Pitch.CX - 2.4, Pitch.CZ + 7.2), Pitch.CZ + 7.2);
        if (down == 0) Breakup.piece(l, "tiger2", "turret", new V3(at.x - 0.3, at.y + 17, at.z - 0.2), Quat.fromYawPitchRoll(200, 25, 15), new V3(0.3, -10, 0.2), new V3(0.9, 0.4, 0.6));
        else { l.sendParticles(Fx.CLOUD, true, true, at.x, at.y + 0.9, at.z, 46, 1.5, 0.25, 1.5, 0.11); l.sendParticles(Fx.LARGE_SMOKE, true, true, at.x, at.y + 1.2, at.z, 18, 1.2, 0.4, 1.2, 0.02); }
    }

    // ------------------------------------------------------------------ what the film breaks on the field
    private static void fling(ServerLevel l, BlockPos at, BlockState is, V3 v) { FallingBlockEntity b = FallingBlockEntity.fall(l, at, is); b.disableDrop(); b.addTag(Trailer.TAG); b.setDeltaMovement(v.x, v.y, v.z); b.hurtMarked = true; }
    private static double part(BlockPos m, int shift) { long h = m.asLong() * 0x9E3779B97F4A7C15L; return (h >>> shift & 1023) / 1023.0; }
    /** A machine goes through the old wall in the field: what of the wall is before its nose is thrown ahead of it, or, when that happened before this part of the film began, is simply gone. */
    private static void breach(Trailer.Show s, ServerLevel l, int u, double n, boolean seen) {
        Cast c = s.ultra; UltraWays.unit(s.plan, n, u, c.car); V3 f = c.car.pose.q.forward(), at = c.car.pose.pos.add(f.mul(UltraWays.HALF[u] + 1.5)); BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = 0; y < Pitch.WALL_HIGH; y++) {
            m.set((int) Math.floor(at.x) + x, y, (int) Math.floor(at.z) + z); BlockState is = l.getBlockState(m);
            if (!is.is(Blocks.BRICKS) && !is.is(Blocks.MOSSY_STONE_BRICKS)) continue;
            double dx = m.getX() + 0.5 - at.x, dz = m.getZ() + 0.5 - at.z; if (Math.abs(dx * f.z - dz * f.x) > 3.3) continue;         // only as wide as the machine is
            if (!seen) { l.setBlock(m, Blocks.AIR.defaultBlockState(), 18); continue; }
            double a = part(m, 20) - 0.5, k = part(m, 40);
            fling(l, m.immutable(), is, new V3(f.x * (0.35 + 0.4 * k) - f.z * a * 0.5, 0.18 + 0.07 * y + 0.2 * k, f.z * (0.35 + 0.4 * k) + f.x * a * 0.5));
        }
        if (seen) { l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.BLOCKS, 3f, 0.6f); l.sendParticles(Fx.CLOUD, true, true, at.x, 2, at.z, 60, 2.5, 1.6, 2.5, 0.08); }
    }
    /** A piece of the town comes down: the corner of a house a tank drives through (0), or the house the cutter has gone through (1). One block in five is seen to fall; the rest is gone in the dust. */
    private static void smash(ServerLevel l, int which, boolean seen) {
        int[] box = which == 0 ? Pitch.CORNER : Pitch.CUT_HOUSE; V3 push = which == 0 ? new V3(-0.42, 0, 0.26) : new V3(0.30, 0, -0.10); BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = box[5]; y >= box[2]; y--) for (int x = box[0]; x <= box[3]; x++) for (int z = box[1]; z <= box[4]; z++) {
            m.set(x + Pitch.OX, y, z); BlockState is = l.getBlockState(m); if (is.isAir()) continue;
            if (seen && part(m, 12) < 0.2) fling(l, m.immutable(), is, new V3(push.x * (0.6 + part(m, 22)) + (part(m, 32) - 0.5) * 0.25, 0.05 + 0.3 * part(m, 42), push.z * (0.6 + part(m, 22)) + (part(m, 52) - 0.5) * 0.25));
            else l.setBlock(m, Blocks.AIR.defaultBlockState(), 18);
        }
        if (!seen) return; double cx = (box[0] + box[3]) / 2.0 + Pitch.OX + 0.5, cz = (box[1] + box[4]) / 2.0 + 0.5, wide = (box[3] - box[0]) / 2.0 + 1, deep = (box[4] - box[1]) / 2.0 + 1, high = which == 0 ? 3 : 6;
        l.sendParticles(Fx.CLOUD, true, true, cx, high, cz, which == 0 ? 90 : 260, wide, high, deep, 0.07); l.sendParticles(Fx.LARGE_SMOKE, true, true, cx, high, cz, which == 0 ? 20 : 80, wide, high, deep, 0.02);
        l.playSound(null, cx, 3, cz, MonolithF35B.SND_BLAST, SoundSource.BLOCKS, which == 0 ? 3f : 5f, 0.7f); l.playSound(null, cx, 3, cz, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3f, 0.6f);
    }
    /** The rail has gone through the barricade across the north street: a hole as wide as a tank, its edges thrown up the street. */
    private static void hole(ServerLevel l, boolean seen) {
        int[] box = Pitch.RAIL_WALL; BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -2; x <= 2; x++) for (int z = box[1]; z <= box[4]; z++) for (int y = box[5]; y >= box[2]; y--) {
            m.set(x + Pitch.OX, y, z); BlockState is = l.getBlockState(m); if (is.isAir()) continue;
            if (seen && part(m, 14) < 0.5) fling(l, m.immutable(), is, new V3((part(m, 24) - 0.5) * 0.5, 0.25 + 0.3 * part(m, 34), -0.5 - 0.5 * part(m, 44))); else l.setBlock(m, Blocks.AIR.defaultBlockState(), 18);
        }
    }
    /** A column of the square is hit and falls outwards. */
    private static void column(ServerLevel l, int i, boolean seen) {
        int[] at = Pitch.column(i); double a = Math.toRadians(Pitch.COLUMN_0 + i * 360.0 / Pitch.COLUMNS); BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 6; y >= 1; y--) {
            m.set(at[0] + Pitch.OX, y, at[1]); BlockState is = l.getBlockState(m); if (is.isAir()) continue;
            if (seen) fling(l, m.immutable(), is, new V3(Math.sin(a) * (0.08 + 0.07 * y), 0.1 + 0.02 * y, -Math.cos(a) * (0.08 + 0.07 * y))); else l.setBlock(m, Blocks.AIR.defaultBlockState(), 18);
        }
        if (seen) { V3 p = new V3(at[0] + Pitch.OX + 0.5, 3, at[1] + 0.5); burst(l, p, 3f); l.sendParticles(Fx.CLOUD, true, true, p.x, p.y, p.z, 50, 0.8, 2.2, 0.8, 0.06); }
    }

    // ------------------------------------------------------------------ the missiles of the first of MONOLITH
    /**
     * One of its six: up out of its back, over, and down on a machine. Twelve ticks up, then as long down as the way is far. It is met in the air above a machine
     * that has active protection, and bursts beside one that has none: nobody is lost by it.
     */
    private static void missile(Trailer.Show s, ServerLevel l, int n, int t0, int prey, boolean met, int i) {
        if (n < t0 || n > t0 + 90 || !(s.unit[UltraWays.PRIGOVOR] instanceof TankEntity g) || g.isRemoved()) return; Cast c = s.ultra; Plan p = s.plan;
        UltraWays.unit(p, t0, UltraWays.PRIGOVOR, c.car); int side = i % 2 == 0 ? -1 : 1; V3 from = c.car.pose.at(side * 0.9, 1.6, -1.6);
        UltraWays.unit(p, t0 + 12, prey, c.car); V3 to = c.car.pose.pos.add(new V3(met ? 0 : side * 4.5, met ? 13 : -0.4, met ? 0 : 3.5));      // met high over the roofs, where it can be seen from the square
        V3 flat = new V3(to.x - from.x, 0, to.z - from.z), up = flat.norm().mul(0.32).add(new V3(0, 0.95, 0)).norm(), top = from.add(up.mul(2.3 * 12)), down = to.sub(top); int fall = Math.max(4, (int) Math.ceil(down.len() / 3.2));
        if (n == t0) { ShellEntity.ghost(l, g, from, up.mul(2.3), ShellEntity.JAVELIN, 12); l.sendParticles(Fx.CLOUD, true, true, from.x, from.y, from.z, 16, 0.2, 0.2, 0.2, 0.12); l.playSound(null, from.x, from.y, from.z, MonolithF35B.SND_ATGM, SoundSource.NEUTRAL, 3f, 1f); }
        if (n == t0 + 12) ShellEntity.ghost(l, g, top, down.norm().mul(down.len() / fall), ShellEntity.JAVELIN, fall);
        if (n == t0 + 12 + fall) { if (met) { burst(l, to, 3f); l.sendParticles(Fx.CLOUD, true, true, to.x, to.y, to.z, 60, 1.6, 1.0, 1.6, 0.18); } else { burst(l, to.add(new V3(0, 0.8, 0)), 4f); l.sendParticles(Fx.EXPLOSION_EMITTER, true, true, to.x, to.y + 1, to.z, 1, 0, 0, 0, 0); } }
    }

    /** The film is over or was stopped: the field is left dark. Its cast is swept away by the first director. */
    static void over(Trailer.Show s, ServerLevel l) {
        for (int k = 0; k < Pitch.N; k++) lamp(l, k, false);
        Cast c = s.ultra; c.alive = 0; c.off = 0;
        for (Entity e : s.unit) if (e instanceof TankEntity t && !t.isRemoved()) { c.alive++; if (Tracks.of(t) != null && (Tracks.of(t).off(0) || Tracks.of(t).off(1))) c.off++; }
    }

    // ------------------------------------------------------------------ for the test
    /**
     * The tick his pistol went off at the sky, and at the eye; searchlights burning; shells fired; wrecks; machines with a track off; cases thrown out; machines left;
     * ticks of the film and of the game while it ran slow; the same while it stood still. Of the showing that is on, or of the last one.
     */
    static int[] testShots(Trailer.Show s) {
        Cast c = s != null && s.ultra != null ? s.ultra : last; if (c == null) return new int[]{-1, -1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0}; int lit = 0, wrecks = 0, off = c.off, alive = c.alive;
        for (int k = 0; k < Pitch.N; k++) if (c.lit[k] && c.beam[k] != null && !c.beam[k].isRemoved()) lit++;
        for (V3 w : c.wreck) if (w != null) wrecks++;
        if (s != null && s.ultra == c && c.alive < 0) { alive = 0; for (Entity e : s.unit) if (e instanceof TankEntity t && !t.isRemoved()) { alive++; if (Tracks.of(t) != null && (Tracks.of(t).off(0) || Tracks.of(t).off(1))) off++; } }
        return new int[]{c.sky, c.eye, lit, c.shells, wrecks, off, c.cases, alive, c.slowFilm, c.slowGame, c.stillFilm, c.stillGame};
    }
    private Ultra() { }
}
