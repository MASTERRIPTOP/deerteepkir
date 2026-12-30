package com.monolith.world;

import com.monolith.world.core.Mark;
import com.monolith.world.core.Planet;
import com.monolith.world.core.Site;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gates that really move: two leaves of steel that slide apart into the wall, a block every few ticks. The Sea Gate of the Citadel
 * is one, fifty-six blocks wide, from the bottom of the channel to well over the water. A gate does not shut on a ship or a man.
 */
public final class Gates {
    private Gates() { }
    public static final class Leaf { int x0, y0, z0, x1, y1, z1, dx, dz, steps, sea; }
    public static final class Gate {
        public String id = "", name = "", site = ""; public final List<Leaf> leaves = new ArrayList<>(); public final List<BlockPos> levers = new ArrayList<>(); public int max; public boolean startOpen; public BlockPos vault; int wait;
        public int[] st() { return State.now.gates.computeIfAbsent(id, k -> new int[]{startOpen ? max : 0, startOpen ? max : 0}); }
        public boolean open() { return st()[1] > 0; }
        public boolean moving() { int[] s = st(); return s[0] != s[1]; }
        public BlockPos middle() { Leaf a = leaves.get(0); return new BlockPos((a.x0 + a.x1) / 2, Math.max(a.y0, Math.min(a.y1, a.sea + 4)), (a.z0 + a.z1) / 2); }
    }
    public static final Map<String, Gate> ALL = new LinkedHashMap<>();
    private static final Map<BlockPos, Gate> LEVERS = new java.util.HashMap<>();

    static void load() {
        ALL.clear(); LEVERS.clear();
        for (Site s : Planet.get().layout.sites) {
            if (!s.gated) continue;
            for (Mark m : s.marks()) if (m.kind.equals("gate")) {
                Gate g = ALL.computeIfAbsent(s.id + "." + m.get("id", "gate"), k -> { Gate n = new Gate(); n.id = k; n.site = s.id; return n; }); g.name = m.get("name", g.id); g.startOpen = m.num("open", 0) == 1;
                String[] b = m.get("box", "0,0,0,0,0,0").split(","); Leaf f = new Leaf(); f.x0 = Integer.parseInt(b[0]); f.y0 = Integer.parseInt(b[1]); f.z0 = Integer.parseInt(b[2]); f.x1 = Integer.parseInt(b[3]); f.y1 = Integer.parseInt(b[4]); f.z1 = Integer.parseInt(b[5]);
                f.dx = m.num("dx", 0); f.dz = m.num("dz", 0); f.steps = m.num("steps", 1); f.sea = m.num("sea", 62); g.leaves.add(f); g.max = Math.max(g.max, f.steps);
            }
            for (Mark m : s.marks()) if (m.kind.equals("lever") || m.kind.equals("vault")) { Gate g = ALL.get(s.id + "." + m.get("gate", "")); if (g == null) continue; BlockPos p = new BlockPos(m.x, m.y, m.z); if (m.kind.equals("vault")) g.vault = p; if (!g.levers.contains(p)) g.levers.add(p); LEVERS.put(p, g); }
        }
    }
    public static Gate at(BlockPos lever) { return LEVERS.get(lever); }
    public static Gate find(String id) { Gate g = ALL.get(id); if (g != null) return g; for (Gate q : ALL.values()) if (q.id.endsWith("." + id) || q.name.equalsIgnoreCase(id)) return q; return null; }
    /** 1 open, 0 shut, -1 the other way. */
    public static void set(Gate g, int want) { int[] s = g.st(); s[1] = want < 0 ? (s[1] > 0 ? 0 : g.max) : want > 0 ? g.max : 0; State.dirty = true; }

    static void tick(MinecraftServer s) {
        if (s.getTickCount() % 3 != 0) return; ServerLevel l = s.overworld(); if (!WorldMod.on(l)) return;
        for (Gate g : ALL.values()) {
            int[] st = g.st(); if (st[0] == st[1]) continue; int dir = st[1] > st[0] ? 1 : -1, to = st[0] + dir;
            // everything must be there, and nothing in the way
            boolean ready = true, clear = true;
            for (Leaf f : g.leaves) {
                int k = Math.min(st[0], f.steps), k2 = Math.min(to, f.steps); if (k == k2) continue;
                int ax = f.x0 + f.dx * Math.min(k, k2), az = f.z0 + f.dz * Math.min(k, k2), bx = f.x1 + f.dx * Math.max(k, k2), bz = f.z1 + f.dz * Math.max(k, k2);
                for (int cx = Math.min(ax, bx) >> 4; cx <= Math.max(ax, bx) >> 4; cx++) for (int cz = Math.min(az, bz) >> 4; cz <= Math.max(az, bz) >> 4; cz++) { if (!l.hasChunk(cx, cz) || !Mend.ready(l, cx, cz)) ready = false; if (s.getTickCount() % 60 == 0 || !ready) l.getChunkSource().addTicketWithRadius(TicketType.PORTAL, new ChunkPos(cx, cz), 1); }
                if (!ready) continue;
                // the slice the leaf is about to move into
                int mx = f.dx * (k2 - k), mz = f.dz * (k2 - k); int nx0 = f.x0 + f.dx * k2, nx1 = f.x1 + f.dx * k2, nz0 = f.z0 + f.dz * k2, nz1 = f.z1 + f.dz * k2;
                AABB lead = mx > 0 ? new AABB(nx1, f.y0, nz0, nx1 + 1, f.y1 + 1, nz1 + 1) : mx < 0 ? new AABB(nx0, f.y0, nz0, nx0 + 1, f.y1 + 1, nz1 + 1) : mz > 0 ? new AABB(nx0, f.y0, nz1, nx1 + 1, f.y1 + 1, nz1 + 1) : new AABB(nx0, f.y0, nz0, nx1 + 1, f.y1 + 1, nz0 + 1);
                if (!l.getEntities((Entity) null, lead, e -> e.isAlive() && !e.isSpectator() && (e instanceof net.minecraft.world.entity.player.Player || !(e instanceof net.minecraft.world.entity.LivingEntity) && !(e instanceof ItemEntity) && e.isPickable())).isEmpty()) clear = false;
            }
            if (!ready) continue;
            if (!clear) { if (g.wait++ % 20 == 0) l.playSound(null, g.middle(), SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 3f, 0.5f); continue; }
            g.wait = 0;
            for (Leaf f : g.leaves) { int k = Math.min(st[0], f.steps), k2 = Math.min(to, f.steps); if (k != k2) shift(l, f, k, k2 - k); }
            if (st[0] == 0 || st[0] == g.max || s.getTickCount() % 12 == 0) l.playSound(null, g.middle(), SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 6f, 0.5f);
            st[0] = to; State.dirty = true;
            if (st[0] == st[1]) l.playSound(null, g.middle(), SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 8f, 0.5f);
        }
    }

    /** Moves a leaf that stands k steps out by one step more (by = 1) or less (by = -1), block for block, and lets water or air into the room it leaves. */
    private static void shift(ServerLevel l, Leaf f, int k, int by) {
        int mx = f.dx * by, mz = f.dz * by, x0 = f.x0 + f.dx * k, x1 = f.x1 + f.dx * k, z0 = f.z0 + f.dz * k, z1 = f.z1 + f.dz * k;
        BlockPos.MutableBlockPos a = new BlockPos.MutableBlockPos(), b = new BlockPos.MutableBlockPos(); BlockState water = Blocks.WATER.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int y = f.y0; y <= f.y1; y++) {
            for (int i = 0; i <= x1 - x0; i++) for (int j = 0; j <= z1 - z0; j++) {
                int x = mx > 0 ? x1 - i : x0 + i, z = mz > 0 ? z1 - j : z0 + j;            // the leading face first
                BlockState s = l.getBlockState(a.set(x, y, z)); b.set(x + mx, y, z + mz); if (l.getBlockState(b) != s) l.setBlock(b, s, 18);
            }
            // the last slice is left behind empty
            BlockState fill = y <= f.sea ? water : air;
            if (mx != 0) { int x = mx > 0 ? x0 : x1; for (int z = z0; z <= z1; z++) l.setBlock(a.set(x, y, z), fill, 18); }
            else { int z = mz > 0 ? z0 : z1; for (int x = x0; x <= x1; x++) l.setBlock(a.set(x, y, z), fill, 18); }
        }
    }
}
