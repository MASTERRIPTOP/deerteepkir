package com.monolith.f35b.trailer;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.SoldierEntity;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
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
    }

    /** So many ticks before its first picture a part of the film begins, with nothing to be seen: what is in the air in that picture has to have been fired. */
    static int pre(Plan p, int first) { return 0; }

    static void cast(Trailer.Show s, ServerLevel l) {
        Cast c = s.ultra = new Cast();
        SoldierEntity m = MonolithF35B.SOLDIER.create(l, EntitySpawnReason.COMMAND); m.addTag(Trailer.TAG); m.star();
        UltraScript.man(s.plan, s.pre, c.m); stand(m, c.m); c.man = m; l.addFreshEntity(m);
        s.dolly = EntityType.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND); s.dolly.addTag(Trailer.TAG); l.addFreshEntity(s.dolly);
        for (int k = 0; k < Pitch.N; k++) lamp(l, k, false);
    }
    /** What the game of whoever watches has to know of the cast. */
    static void tell(Trailer.Show s, CompoundTag t) { t.putInt("man", s.ultra.man.getId()); }
    private static void stand(SoldierEntity m, UltraScript.Man o) { if (o.shown) m.stand(o.x, o.y, o.z, o.yaw, SoldierEntity.STAR); else m.stand(Pitch.CX, -40, Pitch.CZ, 0, SoldierEntity.STAR); }

    static void place(Trailer.Show s, ServerLevel l, int n) {
        Cast c = s.ultra; Plan p = s.plan;
        if (c.man != null && !c.man.isRemoved()) { UltraScript.man(p, n, c.m); stand(c.man, c.m); }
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
        for (int i = 0; i < 7; i++) { V3 q = at.add(d.mul(0.08 + i * 0.07)); l.sendParticles(Fx.FLAME, true, true, q.x, q.y, q.z, 2, 0.02, 0.02, 0.02, 0.012); }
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
    }
    /** The film is over or was stopped: the field is left dark. Its cast is swept away by the first director. */
    static void over(Trailer.Show s, ServerLevel l) { for (int k = 0; k < Pitch.N; k++) lamp(l, k, false); }

    // ------------------------------------------------------------------ for the test
    static int[] testShots(Trailer.Show s) { return s == null || s.ultra == null ? new int[]{-1, -1, 0} : new int[]{s.ultra.sky, s.ultra.eye, lit(s.ultra)}; }
    private static int lit(Cast c) { int n = 0; for (int k = 0; k < Pitch.N; k++) if (c.lit[k] && c.beam[k] != null && !c.beam[k].isRemoved()) n++; return n; }
    private Ultra() { }
}
