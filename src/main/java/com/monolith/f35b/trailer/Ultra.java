package com.monolith.f35b.trailer;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.SoldierEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.physics.Sprung;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.physics.V3;
import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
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
 * for whoever watches. This one brings on the cast of the field, puts everybody where {@link UltraScript} has him at every tick, and lets happen what it says.
 * Whatever the film changes on the field is told from the tick alone, never remembered: a shot shown alone finds the field as the whole film would have left it.
 */
public final class Ultra {
    /**
     * Whoever watches hangs here, over the top of the obelisk: the whole field is within his sight wherever the eye is, and none of it has to arrive after a cut.
     * No higher than that: a server shows a player only what is near enough to him, and the far end of the field must be.
     */
    static final V3 SEAT = new V3(Pitch.CX, 40, Pitch.CZ);
    /** Where the searchlights point: a place high over the obelisk. */
    private static final V3 APEX = new V3(Pitch.CX, 72, Pitch.CZ);

    static final class Cast {
        SoldierEntity man; final UltraScript.Man m = new UltraScript.Man();
        final boolean[] lit = new boolean[Pitch.N]; final Entity[] beam = new Entity[Pitch.N];
        /** The ticks of the film at which the pistol has been heard in this showing: at the sky, at the eye. */
        int sky = -1, eye = -1;
        final UltraWays.Car car = new UltraWays.Car();
        /** What the film has broken on the field so far in this showing, by its place in the list of what happens; and how many shells have been fired. */
        final boolean[] done = new boolean[UltraWays.EVENTS.size()]; int shells;
    }

    /** So many ticks before its first picture a part of the film begins, with nothing to be seen: what is in the air in that picture has to have been fired. */
    static int pre(Plan p, int first) { return 0; }

    static void cast(Trailer.Show s, ServerLevel l) {
        Cast c = s.ultra = new Cast();
        SoldierEntity m = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.COMMAND); m.addTag(Trailer.TAG); m.star();
        UltraScript.man(s.plan, s.pre, c.m); stand(m, c.m); c.man = m; l.addFreshEntity(m);
        s.dolly = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); s.dolly.addTag(Trailer.TAG); l.addFreshEntity(s.dolly);
        for (int k = 0; k < Pitch.N; k++) lamp(l, k, false);
        for (int u = 0; u < UltraScript.UNITS; u++) {
            Entity e = Trailer.make(l, UltraScript.UNIT[u]); if (!(e instanceof TankEntity t)) throw new IllegalStateException(UltraScript.UNIT[u] + " is no tank");
            t.rails = true; int k = UltraScript.LAND[u]; e.setAttached(Livery.TYPE, new Livery(k < 0 ? "mono" : FLAG[k], ""));               // its country's flag on its own paint; the three of MONOLITH carry the letter
            s.unit[u] = e; lead(s, u, s.pre); l.addFreshEntity(e);
        }
        for (int i = 0; i < c.done.length; i++) {                                                // what was broken before this part of the film begins is found broken
            double[] ev = UltraWays.EVENTS.get(i); if (ev[1] == UltraWays.BREAK_WALL && s.plan.beatAt(s.pre) > ev[0]) { c.done[i] = true; breach(s, l, (int) ev[2], UltraWays.tickAt(s.plan, ev[0]), false); }
        }
    }
    /** The flags of the eleven countries, as the mod names them, in the order of {@link Pitch}. */
    private static final String[] FLAG = {"gb", "de", "il", "it", "cn", "ru", "us", "ua", "fr", "kr", "jp"};
    /** Puts a machine where the script has it at a tick: its hull on its springs, its turret and gun where the script lays them, its gun as far back as its last shot has left it. */
    private static void lead(Trailer.Show s, int u, double n) {
        Cast c = s.ultra; TankEntity t = (TankEntity) s.unit[u]; UltraWays.unit(s.plan, n, u, c.car);
        t.st.turret = c.car.turret; t.st.gun = c.car.gun; t.st.recoil = UltraWays.recoil(u, c.car.since); t.shots = c.car.shots;
        Trailer.lead(s, t, u, n, c.car.pose);
    }
    /** What the game of whoever watches has to know of the cast. */
    static void tell(Trailer.Show s, CompoundTag t) { t.putInt("man", s.ultra.man.getId()); }
    private static void stand(SoldierEntity m, UltraScript.Man o) { if (o.shown) m.stand(o.x, o.y, o.z, o.yaw, SoldierEntity.STAR); else m.stand(Pitch.CX, -40, Pitch.CZ, 0, SoldierEntity.STAR); }

    static void place(Trailer.Show s, ServerLevel l, int n) {
        Cast c = s.ultra; Plan p = s.plan;
        if (c.man != null && !c.man.isRemoved()) { UltraScript.man(p, n, c.m); stand(c.man, c.m); }
        for (int u = 0; u < s.unit.length; u++) if (s.unit[u] != null && !s.unit[u].isRemoved()) lead(s, u, n);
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

    // ------------------------------------------------------------------ what happens
    /** Where the mouth of his pistol is when he fires at the sky from his pedestal, and when he fires at the eye from the armour: beside his right shoulder, as far as his arm and the pistol reach. */
    private static V3 muzzle(UltraScript.Man m, boolean up) { return up ? new V3(m.x - 0.44, m.y + 2.18, m.z + 0.06) : new V3(m.x - 0.34, m.y + 1.30, m.z + 0.88); }
    private static void shot(ServerLevel l, UltraScript.Man m, boolean up) {
        V3 at = muzzle(m, up), d = up ? new V3(0, 1, 0) : new V3(0, 0, 1);
        l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_RIFLE, SoundSource.PLAYERS, 3f, 0.72f);
        for (int i = 0; i < 3; i++) { V3 q = at.add(d.mul(0.1 + i * 0.12)); l.sendParticles(Fx.FLAME, true, true, q.x, q.y, q.z, 1, 0.01, 0.01, 0.01, 0.01); }
        l.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x + d.x * 0.2, at.y + d.y * 0.2, at.z + d.z * 0.2, 10, 0.05, 0.05, 0.05, 0.25);
        l.sendParticles(Fx.SMOKE, true, true, at.x + d.x * 0.3, at.y + d.y * 0.3, at.z + d.z * 0.3, 6, 0.04, 0.04, 0.04, 0.01);
        ItemEntity shell = new ItemEntity(l, at.x - 0.05, at.y - 0.15, at.z - 0.05, new ItemStack(Items.GOLD_NUGGET), -0.16, 0.24, up ? -0.05 : -0.1);      // the case, out to his right
        shell.setNeverPickUp(); shell.addTag(Trailer.TAG); l.addFreshEntity(shell);
    }
    static void events(Trailer.Show s, ServerLevel l, int n) {
        Cast c = s.ultra; Plan p = s.plan; double b = p.beatAt(n), was = p.beatAt(n - 1);
        double sky = UltraScript.shotSky(p), eye = UltraScript.shotEye(p);
        if (was < sky && b >= sky) { UltraScript.man(p, n, c.m); shot(l, c.m, true); c.sky = n; }
        if (was < eye && b >= eye) { UltraScript.man(p, n, c.m); shot(l, c.m, false); c.eye = n; }
        // the guns: a shell leaves on the tick its beat falls on; it harms nothing, and what it does where it arrives is written down with it
        for (UltraWays.Shot sh : UltraWays.SHOTS) {
            if (was < sh.beat && b >= sh.beat && s.unit[sh.unit] instanceof TankEntity t && !t.isRemoved()) {
                V3[] m = UltraWays.muzzle(p, n, sh.unit);
                ShellEntity.ghost(l, t, m[0], m[1].mul(sh.speed), ShellEntity.AP, (int) Math.ceil(sh.far / sh.speed)); c.shells++;
                Sprung body = s.body[sh.unit]; if (body != null) body.kick(UltraWays.SPEC[sh.unit].mass * 0.1, 2.0);
            }
        }
        for (int i = 0; i < c.done.length; i++) {
            double[] ev = UltraWays.EVENTS.get(i); if (c.done[i] || b < ev[0]) continue; c.done[i] = true; int u = (int) ev[2];
            if (ev[1] == UltraWays.DUST && was < ev[0]) dust(s, l, u);
            if (ev[1] == UltraWays.BREAK_WALL) breach(s, l, u, n, was < ev[0]);
        }
    }
    /** A tank has braked hard: the dust it was trailing goes on ahead of it. */
    private static void dust(Trailer.Show s, ServerLevel l, int u) {
        Cast c = s.ultra; UltraWays.unit(s.plan, s.done, u, c.car); if (!c.car.pose.shown) return; V3 f = c.car.pose.q.forward(), at = c.car.pose.pos;
        for (int i = 0; i < 26; i++) {
            double side = (l.random.nextDouble() - 0.5) * 3.4, on = l.random.nextDouble() * UltraWays.HALF[u] * 2 - UltraWays.HALF[u];
            l.sendParticles(Fx.CLOUD, true, true, at.x + f.x * on - f.z * side, at.y - UltraWays.SPEC[u].cg + 0.2, at.z + f.z * on + f.x * side, 0, f.x + l.random.nextGaussian() * 0.2, 0.18 + l.random.nextDouble() * 0.2, f.z + l.random.nextGaussian() * 0.2, 0.32);
        }
    }
    /** A machine goes through the old wall in the field: what of the wall is before its nose is thrown ahead of it, or, when that happened before this part of the film began, is simply gone. */
    private static void breach(Trailer.Show s, ServerLevel l, int u, double n, boolean seen) {
        Cast c = s.ultra; UltraWays.unit(s.plan, n, u, c.car); V3 f = c.car.pose.q.forward(), at = c.car.pose.pos.add(f.mul(UltraWays.HALF[u] + 1.5)); BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -6; x <= 6; x++) for (int z = -6; z <= 6; z++) for (int y = 0; y < Pitch.WALL_HIGH; y++) {
            m.set((int) Math.floor(at.x) + x, y, (int) Math.floor(at.z) + z); BlockState is = l.getBlockState(m);
            if (!is.is(Blocks.BRICKS) && !is.is(Blocks.MOSSY_STONE_BRICKS)) continue;
            double dx = m.getX() + 0.5 - at.x, dz = m.getZ() + 0.5 - at.z; if (Math.abs(dx * f.z - dz * f.x) > 3.3) continue;         // only as wide as the machine is
            if (!seen) { l.setBlock(m, Blocks.AIR.defaultBlockState(), 18); continue; }
            FallingBlockEntity b = FallingBlockEntity.fall(l, m.immutable(), is); b.disableDrop(); b.addTag(Trailer.TAG);
            long h = m.asLong() * 0x9E3779B97F4A7C15L; double a = ((h >>> 20 & 1023) / 1023.0 - 0.5), k = (h >>> 40 & 1023) / 1023.0;
            b.setDeltaMovement(f.x * (0.35 + 0.4 * k) - f.z * a * 0.5, 0.18 + 0.07 * y + 0.2 * k, f.z * (0.35 + 0.4 * k) + f.x * a * 0.5); b.hurtMarked = true;
        }
        if (seen) { l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.BLOCKS, 3f, 0.6f); l.sendParticles(Fx.CLOUD, true, true, at.x, 2, at.z, 60, 2.5, 1.6, 2.5, 0.08); }
    }
    /** The film is over or was stopped: the field is left dark. Its cast is swept away by the first director. */
    static void over(Trailer.Show s, ServerLevel l) { for (int k = 0; k < Pitch.N; k++) lamp(l, k, false); }

    // ------------------------------------------------------------------ for the test
    static int[] testShots(Trailer.Show s) { return s == null || s.ultra == null ? new int[]{-1, -1, 0, 0} : new int[]{s.ultra.sky, s.ultra.eye, lit(s.ultra), s.ultra.shells}; }
    private static int lit(Cast c) { int n = 0; for (int k = 0; k < Pitch.N; k++) if (c.lit[k] && c.beam[k] != null && !c.beam[k].isRemoved()) n++; return n; }
    private Ultra() { }
}
