package com.monolith.f35b.client;

import com.monolith.f35b.mixin.LapAreaAt;
import com.monolith.f35b.mixin.LapViewAt;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/**
 * The land that is drawn already goes one lap on with the player: the same pieces stand in another place of the world, nothing is drawn anew, and the picture after
 * the edge of the world is the picture before it. Each piece stays until the land under it has come from the server and has been drawn again.
 */
public final class LapLand {
    /** A piece of drawn land. */
    public interface Piece { void monolith$move(int x, int y, int z); }
    public interface Graph { void monolith$wait(); }

    /** Columns that came along, and until when they may stand without land of their own. */
    private static volatile LongOpenHashSet kept;
    private static volatile long until;
    /** What is seen has to be found out before the next picture and not after it. */
    public static boolean fresh;

    /** @return false if the land is drawn by something this does not know */
    static boolean carry(int sx, int sz) {
        Minecraft m = Minecraft.getInstance(); LevelRenderer r = m.levelRenderer;
        ViewArea a = ((LapViewAt) r).monolith$area();
        if (a == null || a.getViewDistance() < 2 || m.level == null) return false;
        LapAreaAt g = (LapAreaAt) a; int nx = g.monolith$nx(), ny = g.monolith$ny(), nz = g.monolith$nz(), low = m.level.getMinSectionY();
        ((Graph) r.getSectionOcclusionGraph()).monolith$wait();                              // it reads what is moved here
        SectionRenderDispatcher.RenderSection[] was = a.sections, now = new SectionRenderDispatcher.RenderSection[was.length];
        LongOpenHashSet k = new LongOpenHashSet();
        for (SectionRenderDispatcher.RenderSection s : was) {
            long n = s.getSectionNode(); int x = SectionPos.x(n) + sx, y = SectionPos.y(n), z = SectionPos.z(n) + sz;
            now[(Math.floorMod(z, nz) * ny + y - low) * nx + Math.floorMod(x, nx)] = s;
            if (s.getSectionMesh() != CompiledSectionMesh.UNCOMPILED) k.add(SectionPos.asLong(x, 0, z));
        }
        for (SectionRenderDispatcher.RenderSection s : now) if (s == null) return false;
        for (SectionRenderDispatcher.RenderSection s : was) { long n = s.getSectionNode(); ((Piece) (Object) s).monolith$move(SectionPos.x(n) + sx, SectionPos.y(n), SectionPos.z(n) + sz); }
        a.sections = now;
        SectionPos eye = a.getCameraSectionPos(); g.monolith$eye(SectionPos.of(eye.x() + sx, eye.y(), eye.z() + sz));
        kept = k; until = System.nanoTime() + 15_000_000_000L; fresh = true;
        r.getSectionOcclusionGraph().invalidate();
        return true;
    }
    /** What stands on the land as more than a block does, a chest, a flag, is drawn from the things themselves: from those over there. */
    static void mend(ClientLevel l, int sx, int sz) {
        ViewArea a = ((LapViewAt) Minecraft.getInstance().levelRenderer).monolith$area(); if (a == null) return;
        for (SectionRenderDispatcher.RenderSection s : a.sections) {
            List<BlockEntity> t = s.getSectionMesh().getRenderableBlockEntities(); if (t.isEmpty()) continue;
            try { t.replaceAll(e -> { BlockEntity o = l.getBlockEntity(e.getBlockPos().offset(sx << 4, 0, sz << 4)); return o == null ? e : o; }); }
            catch (UnsupportedOperationException x) { s.setDirty(false); }
        }
    }

    private static final ThreadLocal<Boolean> ASKS = ThreadLocal.withInitial(() -> false);
    /** The question is whether the land itself is there. */
    public static boolean asks() { return kept != null && ASKS.get(); }
    public static boolean kept(long node) {
        LongOpenHashSet k = kept;
        if (k == null) return false;
        if (System.nanoTime() > until) { kept = null; return false; }
        return k.contains(SectionPos.asLong(SectionPos.x(node), 0, SectionPos.z(node)));
    }
    /** The land under it or beside it has not come: drawn now it would be a hole. */
    public static boolean empty(SectionRenderDispatcher.RenderSection s) { ASKS.set(true); try { return !s.hasAllNeighbors(); } finally { ASKS.set(false); } }
    private LapLand() { }
}
