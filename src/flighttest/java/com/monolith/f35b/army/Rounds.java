package com.monolith.f35b.army;

import com.monolith.f35b.entity.GarrisonEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import java.util.Locale;

/** Whether there is a way round a flag for its company and for its machines, looked for as the game itself would. */
public final class Rounds {
    public static void wake(ServerLevel l, int x, int z) { l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(x >> 4, z >> 4), 10); }
    private static Survey land(ServerLevel l, BlockPos o, int r) {
        for (int x = o.getX() - r >> 4; x <= o.getX() + r >> 4; x++) for (int z = o.getZ() - r >> 4; z <= o.getZ() + r >> 4; z++) l.getChunk(x, z);
        Survey s = new Survey(o.getX() - r, o.getZ() - r, o.getX() + r, o.getZ() + r); while (!s.read(l, 200_000)) if (s.done == 0) return null; return s;
    }
    private static String say(Beat.Way w) { return w == null ? "NONE" : String.format(Locale.ROOT, "%.0f blocks%s", w.length, w.shuttle ? ", there and back" : ""); }
    /** Every flag within so many blocks that has a company or machines on the round. */
    public static String near(ServerLevel l, int x, int z, int far) {
        StringBuilder b = new StringBuilder(); int flags = 0;
        for (var e : l.getAllEntities()) if (e instanceof GarrisonEntity g && Math.hypot(g.getX() - x, g.getZ() - z) < far) {
            flags++; if (g.marchers() <= 0 && !g.rides()) continue; BlockPos o = g.blockPosition(); int beat = Math.max(12, Math.min(96, g.beat() >= 12 ? g.beat() : g.radius() + 14)); Survey s = land(l, o, beat + 16); if (s != null) s.clean();
            String men = s == null ? "no land" : say(Beat.round(s, o.getX(), o.getY(), o.getZ(), beat)), ride = "";
            for (int k : new int[]{0, 14, -12}) { int r = Math.min(92, g.radius() + 24 + k); Survey q = land(l, o, r + 26); if (q == null) break; q.clean(); Survey w = q.wide(); w.clean(); String t = say(Beat.round(w, o.getX(), o.getY(), o.getZ(), r)); ride += (ride.isEmpty() ? "" : " / ") + t; if (!t.equals("NONE")) break; }
            b.append(String.format(Locale.ROOT, " | flag %d %d %d size %d radius %d company %d beat %d: men %s; machines %s %s", o.getX(), o.getY(), o.getZ(), g.size(), g.radius(), g.marchers(), beat, men, g.rides() ? "ride" : "stand", ride));
        }
        return flags + " flags" + b;
    }
    private Rounds() { }
}
