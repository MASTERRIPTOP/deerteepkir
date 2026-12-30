package com.monolith.f35b.client;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ReferenceMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.joml.Vector3d;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * The drawn land of players who draw it with Sodium goes one lap on as well, see {@link LapLand}. Sodium keeps it in pieces of eight by eight by four sections; a lap
 * is a whole number of those both ways, so every piece stays what it is on the graphics card and only gets another place in the world. Nothing here is Sodium's own
 * code, it is asked by name, and if a name is not there the player gets the last picture melting away instead.
 */
final class LapSodium {
    private static final String C = "net.caffeinemc.mods.sodium.client.render.";
    private static boolean tried, able;
    private static Method renderer, tracker, job, setJob, cancel, built, flags, wait_, busy, queued, add, dirty, place, level, culled, global;
    private static Field manager, eye, byPlace, regions, regionMap, tree, sorting, distance, builder, sx, sz, rx, rz, status, ready, load, unload;
    private static Constructor<?> newTree, newSorting;
    private static int first, again, draws;

    private static Field f(Class<?> c, String n) throws ReflectiveOperationException { Field x = c.getDeclaredField(n); x.setAccessible(true); return x; }
    private static Method m(Class<?> c, String n, Class<?>... a) throws ReflectiveOperationException { Method x = c.getMethod(n, a); x.setAccessible(true); return x; }

    private static boolean able() {
        if (tried) return able;
        tried = true;
        try {
            Class<?> w = Class.forName(C + "SodiumWorldRenderer"), g = Class.forName(C + "chunk.RenderSectionManager"), s = Class.forName(C + "chunk.RenderSection"), r = Class.forName(C + "chunk.region.RenderRegion"),
                    rm = Class.forName(C + "chunk.region.RenderRegionManager"), t = Class.forName(C + "chunk.map.ChunkTracker"), b = Class.forName(C + "chunk.compile.executor.ChunkBuilder"), j = Class.forName(C + "chunk.compile.executor.ChunkJob"),
                    u = Class.forName(C + "chunk.ChunkUpdateTypes"), k = Class.forName(C + "chunk.RenderSectionFlags");
            renderer = m(w, "instanceNullable"); manager = f(w, "renderSectionManager"); eye = f(w, "lastCameraPos");
            byPlace = f(g, "sectionByPosition"); regions = f(g, "regions"); tree = f(g, "renderableSectionTree"); sorting = f(g, "sortTriggering"); distance = f(g, "renderDistance"); builder = f(g, "builder"); dirty = m(g, "markGraphDirty");
            regionMap = f(rm, "regions"); rx = f(r, "x"); rz = f(r, "z"); sx = f(s, "chunkX"); sz = f(s, "chunkZ");
            job = m(s, "getRunningJob"); setJob = m(s, "setRunningJob", j); cancel = m(j, "setCancelled"); built = m(s, "isBuilt"); place = m(s, "getPosition"); level = m(r, "getY"); flags = m(s, "getFlags"); wait_ = m(s, "setPendingUpdate", int.class, long.class); culled = m(s, "getCulledBlockEntities"); global = m(s, "getGlobalBlockEntities");
            busy = m(b, "getBusyThreadCount"); queued = m(b, "getScheduledJobCount");
            newTree = tree.getType().getConstructor(float.class); add = m(tree.getType(), "add", s); newSorting = sorting.getType().getConstructor();
            tracker = m(Class.forName(C + "chunk.map.ChunkTrackerHolder"), "get", ClientLevel.class); status = f(t, "chunkStatus"); ready = f(t, "chunkReady"); load = f(t, "loadQueue"); unload = f(t, "unloadQueue");
            first = f(u, "INITIAL_BUILD").getInt(null); again = f(u, "REBUILD").getInt(null); draws = f(k, "MASK_NEEDS_RENDER").getInt(null);
            able = r.getField("REGION_WIDTH").getInt(null) == 8 && r.getField("REGION_LENGTH").getInt(null) == 8 && byPlace.getType() == Long2ReferenceMap.class && status.getType() == Long2IntOpenHashMap.class;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) { System.out.println("[monolith_f35b] lap: this Sodium is not known, " + e); }
        return able;
    }

    @SuppressWarnings("unchecked")
    static boolean carry(ClientLevel l, int dx, int dz) {
        if (!able()) return false;
        boolean begun = false;
        try {
            Object w = renderer.invoke(null), g = w == null ? null : manager.get(w);
            if (g == null) return false;
            Long2ReferenceMap<Object> all = (Long2ReferenceMap<Object>) byPlace.get(g);
            List<Object> pieces = new ArrayList<>(all.values());
            long now = System.nanoTime();
            for (Object s : pieces) {                                                        // what is being drawn right now is drawn once more afterwards: its land is read by its place
                Object j = job.invoke(s);
                if (j != null) { cancel.invoke(j); setJob.invoke(s, (Object) null); wait_.invoke(s, (boolean) built.invoke(s) ? again : first, now); }
            }
            Object b = builder.get(g);
            while ((int) busy.invoke(b) > 0 || (int) queued.invoke(b) > 0) { if (System.nanoTime() - now > 60_000_000L) return false; Thread.onSpinWait(); }
            begun = true;
            Object t = newTree.newInstance((float) distance.getInt(g));
            all.clear();
            for (Object s : pieces) {
                int x = sx.getInt(s) + dx, z = sz.getInt(s) + dz;
                sx.setInt(s, x); sz.setInt(s, z);
                SectionPos p = (SectionPos) place.invoke(s);
                all.put(p.asLong(), s);
                if (!(boolean) built.invoke(s) || ((int) flags.invoke(s) & draws) != 0) add.invoke(t, s);
            }
            Long2ReferenceMap<Object> rs = (Long2ReferenceMap<Object>) regionMap.get(regions.get(g));
            List<Object> parts = new ArrayList<>(rs.values());
            rs.clear();
            for (Object r : parts) { int x = rx.getInt(r) + dx / 8, z = rz.getInt(r) + dz / 8; rx.setInt(r, x); rz.setInt(r, z); rs.put(SectionPos.asLong(x, (int) level.invoke(r), z), r); }
            tree.set(g, t);
            if (sorting.get(g) != null) sorting.set(g, newSorting.newInstance());
            Vector3d v = (Vector3d) eye.get(w); if (v != null) v.add(dx * 16.0, 0, dz * 16.0);
            Object k = tracker.invoke(null, l);
            Long2IntOpenHashMap st = (Long2IntOpenHashMap) status.get(k), had = st.clone(); st.clear();
            for (var e : had.long2IntEntrySet()) st.put(on(e.getLongKey(), dx, dz), e.getIntValue());
            for (Field q : new Field[]{ready, load, unload}) { LongSet a = (LongSet) q.get(k); LongOpenHashSet o = new LongOpenHashSet(a); a.clear(); for (long c : o) a.add(on(c, dx, dz)); }
            dirty.invoke(g);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            System.out.println("[monolith_f35b] lap: " + e + " " + e.getCause()); able = false;
            if (begun) Minecraft.getInstance().levelRenderer.allChanged();                       // half of it has been moved: everything is drawn anew
            return false;
        }
    }
    private static long on(long c, int dx, int dz) { return ChunkPos.asLong(ChunkPos.getX(c) + dx, ChunkPos.getZ(c) + dz); }

    static void mend(ClientLevel l, int dx, int dz) {
        if (!able) return;
        try {
            Object w = renderer.invoke(null), g = w == null ? null : manager.get(w); if (g == null) return;
            for (Object s : ((Long2ReferenceMap<?>) byPlace.get(g)).values()) for (Method q : new Method[]{culled, global}) {
                BlockEntity[] t = (BlockEntity[]) q.invoke(s); if (t == null) continue;
                for (int i = 0; i < t.length; i++) { BlockEntity o = l.getBlockEntity(t[i].getBlockPos().offset(dx << 4, 0, dz << 4)); if (o != null) t[i] = o; }
            }
        } catch (ReflectiveOperationException | RuntimeException e) { System.out.println("[monolith_f35b] lap: " + e); }
    }
    private LapSodium() { }
}
