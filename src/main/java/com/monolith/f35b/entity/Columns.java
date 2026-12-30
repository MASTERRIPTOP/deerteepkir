package com.monolith.f35b.entity;

import com.monolith.f35b.physics.Rigid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;

/**
 * The tops of the columns round a machine, each looked for once a tick. A column is looked down from a little above the plane the machine stands on, so that a
 * bridge over it, a gate or a tunnel is not taken for the ground; and that plane lies on the hill as the machine does, so that a long one finds the land before
 * its nose on a slope as well as on the flat. Where the look begins inside the ground, as before a hill that rises faster than that, it goes up to the top of it.
 */
public final class Columns {
    /** Height that a block carries wheels at, NaN if they go through it. */
    public interface Stand { double top(BlockPos.MutableBlockPos p, BlockState s); }

    private static final int UP = 9, DOWN = 13;
    private final double[] tops = new double[1024];
    private final int[] atX = new int[1024], atZ = new int[1024];
    private final boolean[] known = new boolean[1024];
    private final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
    private double x, z, base, slopeX, slopeZ;

    /** A new tick. @param from height the look begins at under the middle of the machine */
    public void begin(Rigid r, double from) {
        Arrays.fill(known, false);
        x = r.pos.x; z = r.pos.z; base = from; slopeX = r.road.slopeX(); slopeZ = r.road.slopeZ();
    }

    public double at(Level l, double px, double pz, Stand s) {
        int cx = (int) Math.floor(px), cz = (int) Math.floor(pz), k = cx & 31 | (cz & 31) << 5;
        if (!known[k] || atX[k] != cx || atZ[k] != cz) { tops[k] = look(l, cx, cz, s); known[k] = true; atX[k] = cx; atZ[k] = cz; }
        return tops[k];
    }

    private double look(Level l, int cx, int cz, Stand s) {
        int from = (int) Math.floor(base + (cx + 0.5 - x) * slopeX + (cz + 0.5 - z) * slopeZ);
        double t = s.top(p.set(cx, from, cz), l.getBlockState(p));
        if (t == t) {
            for (int y = from + 1; y <= from + UP; y++) { double u = s.top(p.set(cx, y, cz), l.getBlockState(p)); if (u != u) break; t = u; }
            return t;
        }
        for (int y = from - 1; y >= from - DOWN; y--) { t = s.top(p.set(cx, y, cz), l.getBlockState(p)); if (t == t) return t; }
        return from - DOWN - 1;
    }

    /** The usual block: as high as it is for somebody who walks on it. */
    public static double shape(Level l, BlockPos p, BlockState s) {
        var b = s.getCollisionShape(l, p);
        return b.isEmpty() ? Double.NaN : p.getY() + b.max(Direction.Axis.Y);
    }
}
