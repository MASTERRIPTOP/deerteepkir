package com.monolith.f35b.war;

import com.monolith.f35b.oil.PlantEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * How much of everything that is traded there is in this world: in the bags and the ender chests of those who play (of the others, as they were last seen), in the
 * chests of the land people live on, and in the tanks of pumps and refineries. The market sets its prices by it. A few chunks a tick, so that nobody feels it.
 */
final class Census {
    private static final int ROUND = 1200, AROUND = 7;
    private record Spot(ServerLevel l, int x, int z) { }
    private static final ArrayDeque<Spot> TODO = new ArrayDeque<>(); private static final Map<Long, Map<String, Integer>> LAND = new HashMap<>(); private static final Map<Item, String> WHAT = new HashMap<>();
    private static Map<String, Integer> all = new HashMap<>(); private static int each = 1, clock;

    /** So many of it there are in the world, as far as anybody has looked. */
    static int of(String good) { return all.getOrDefault(good, 0); }
    static void clear() { TODO.clear(); LAND.clear(); WHAT.clear(); all = new HashMap<>(); clock = 0; }

    private static void count(Container c, Map<String, Integer> to) { for (int i = 0; i < c.getContainerSize(); i++) { ItemStack s = c.getItem(i); if (s.isEmpty()) continue; String g = WHAT.get(s.getItem()); if (g != null) to.merge(g, s.getCount(), Integer::sum); } }

    static void tick(MinecraftServer s) {
        if (clock-- <= 0) { round(s); clock = ROUND; }
        for (int i = 0; i < each && !TODO.isEmpty(); i++) {
            Spot q = TODO.poll(); LevelChunk c = q.l.getChunkSource().getChunkNow(q.x, q.z); if (c == null) continue; Map<String, Integer> m = new HashMap<>();
            for (BlockEntity b : c.getBlockEntities().values()) if (b instanceof Container k && !(b instanceof RandomizableContainerBlockEntity r && r.getLootTable() != null)) count(k, m);      // a chest nobody has opened yet is nobody's stock
            long key = key(q.l, q.x, q.z); if (m.isEmpty()) LAND.remove(key); else if (LAND.size() < 60_000 || LAND.containsKey(key)) LAND.put(key, m);
        }
    }
    private static long key(ServerLevel l, int x, int z) { return ((long) x & 0x3FFFFFF) << 30 ^ (long) z & 0x3FFFFFF ^ (long) l.dimension().identifier().hashCode() << 56; }

    /** Adds up what has been seen and sends the counters out again. */
    private static void round(MinecraftServer s) {
        WHAT.clear(); for (Conf.Good g : Conf.goods) { Item i = Market.item(g.item); if (i != null) WHAT.put(i, g.item); }
        Map<String, Integer> sum = new HashMap<>(); for (Map<String, Integer> m : LAND.values()) m.forEach((k, v) -> sum.merge(k, v, Integer::sum));
        Set<Long> seen = new HashSet<>(); Set<UUID> plants = new HashSet<>(); TODO.clear();
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            War.Man m = War.man(p); if (!p.isCreative() && !p.isSpectator()) { Map<String, Integer> has = new HashMap<>(); count(p.getInventory(), has); count(p.getEnderChestInventory(), has); m.has = has; }
            ServerLevel l = p.level(); int cx = p.getBlockX() >> 4, cz = p.getBlockZ() >> 4; for (int a = -AROUND; a <= AROUND; a++) for (int b = -AROUND; b <= AROUND; b++) if (seen.add(key(l, cx + a, cz + b))) TODO.add(new Spot(l, cx + a, cz + b));
            for (PlantEntity e : l.getEntitiesOfClass(PlantEntity.class, p.getBoundingBox().inflate(110))) if (plants.add(e.getUUID())) { sum.merge("can_oil", e.stock(0), Integer::sum); sum.merge("can_gasoline", e.stock(1), Integer::sum); sum.merge("can_diesel", e.stock(2), Integer::sum); sum.merge("can_kerosene", e.stock(3), Integer::sum); }
        }
        for (War.Man m : War.st.men.values()) if (m.has != null) m.has.forEach((k, v) -> sum.merge(k, v, Integer::sum));
        each = Math.max(1, TODO.size() / (ROUND - 100) + 1); all = sum;
    }
    private Census() { }
}
