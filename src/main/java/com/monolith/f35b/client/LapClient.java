package com.monolith.f35b.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Lap;
import com.monolith.f35b.mixin.ChunkPacketAt;
import com.monolith.f35b.physics.V3;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.ticks.LevelChunkTicks;

import java.util.ArrayList;
import java.util.List;

/**
 * Past the edge of the world, as the one sees it who goes there. The land on the other side is the same land, so he is not made to wait for it: what lies round him
 * is laid down again one lap on, out of what this game has already, and the server's own word replaces it when it comes. Until it is drawn again the last picture
 * from before melts away over the new one.
 */
public final class LapClient {
    /** Chunks round the player that are laid down at once. */
    private static final int NEAR = 4;
    private static final boolean SODIUM = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("sodium");
    private static final double MELT = 0.85;
    private static final Identifier SHOT = MonolithF35B.id("lap_shot");
    private static final RenderPipeline PIPE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(MonolithF35B.id("pipeline/lap")).withFragmentShader(MonolithF35B.id("core/lap")).build());
    private static Shot shot;
    private static boolean taken;
    private static long melts;
    public static int laid; public static double took;
    /** Where the clouds have this player, from where he is. */
    public static Vec3 sky = Vec3.ZERO;

    private static final class Shot extends AbstractTexture {
        final int w, h;
        Shot(int w, int h) {
            this.w = w; this.h = h;
            texture = RenderSystem.getDevice().createTexture(() -> "monolith lap", 5, TextureFormat.RGBA8, w, h, 1, 1);
            textureView = RenderSystem.getDevice().createTextureView(texture);
            sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        }
    }

    public static void init() {
        HudElementRegistry.addFirst(MonolithF35B.id("lap"), (g, dt) -> draw(g));
        ClientPlayConnectionEvents.JOIN.register((h, s, m) -> { sky = Vec3.ZERO; melts = 0; taken = false; OWN.clear(); });
        ClientTickEvents.END_CLIENT_TICK.register(LapClient::tick);
    }

    /** The server puts something to {@code to}. @return true if that is one lap on and has been done: nothing else about it changes */
    public static boolean jump(Entity e, Vec3 to) {
        V3 d = Lap.of(e, to);
        LocalPlayer p = Minecraft.getInstance().player;
        if (d == null) return e == p && !p.isPassenger() && Lap.fresh() && p.position().distanceToSqr(to) < 130 * 130 && Lap.machine(p) != null;      // he went over with the machine he walks about in: the server's word for him is a moment old
        boolean me = p != null && (e == p || e.hasIndirectPassenger(p));
        Heavy h = me ? Lap.machine(p) : null;
        Lap.shift(e, d);
        if (h != null && Lap.of(h.self(), p.position()) != null) Lap.whole(h, d);
        if (me) land(d);
        return true;
    }

    /** Whatever this player is in lives on over land that he has not been sent: it is not to stop under his feet. */
    public static boolean mine(Entity e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || p.level() != e.level()) return false;
        Heavy h = Lap.machine(p);
        return h != null && (h.self() == e || Lap.machine(e) == h);
    }

    /** The client's store of land, see LapStoreMixin. */
    public interface Store { void monolith$lay(LevelChunk c); }
    public static Store store;
    /** Land that has been laid down here and has not come from the server since. */
    private static final LongOpenHashSet OWN = new LongOpenHashSet();
    private static int stale;
    public static void came(int x, int z) { if (!OWN.isEmpty()) OWN.remove(ChunkPos.asLong(x, z)); }
    /** The server does not know of pieces that it has not sent: those it never sends, behind the player's back, are taken away here. */
    private static void tick(Minecraft m) {
        if (OWN.isEmpty() || m.getConnection() == null || m.level == null || --stale > 0) return;
        long[] l = OWN.toLongArray(); OWN.clear();
        for (long c : l) m.getConnection().handleForgetLevelChunk(new ClientboundForgetLevelChunkPacket(new ChunkPos(c)));
    }

    private static void land(V3 d) {
        Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; LocalPlayer p = m.player;
        if (l == null || m.getConnection() == null) return;
        long t0 = System.nanoTime();
        Lap.cross(); sky = sky.subtract(d.x, 0, d.z);
        int cx = Mth.floor(p.getX()) >> 4, cz = Mth.floor(p.getZ()) >> 4, sx = (int) d.x >> 4, sz = (int) d.z >> 4;
        boolean drawn = SODIUM ? LapSodium.carry(l, sx, sz) : LapLand.carry(sx, sz);
        if (drawn) { laid = move(l, cx, cz, sx, sz); if (SODIUM) LapSodium.mend(l, sx, sz); else LapLand.mend(l, sx, sz); }
        if (!drawn || laid == 0) {
            copy(m, l, cx, cz, sx, sz);
            if (taken) melts = System.nanoTime();
        }
        took = (System.nanoTime() - t0) / 1e6;
    }

    private record Twin(LevelChunk of, LevelChunk to, DataLayer[] sky, DataLayer[] block, List<BlockEntity> things, List<CompoundTag> tags) { }
    /** All the land that is there stands one lap on, with its light and with what stands on it. @return pieces */
    private static int move(ClientLevel l, int cx, int cz, int sx, int sz) {
        ClientChunkCache c = l.getChunkSource(); LevelLightEngine light = c.getLightEngine();
        int far = Minecraft.getInstance().options.getEffectiveRenderDistance() + 3, low = light.getMinLightSection(), n = light.getLightSectionCount();
        List<Twin> all = new ArrayList<>();
        for (int i = -far; i <= far; i++) for (int j = -far; j <= far; j++) {
            if (!(c.getChunk(cx - sx + i, cz - sz + j, ChunkStatus.FULL, false) instanceof LevelChunk k) || k.isEmpty()) continue;
            LevelChunk to = new LevelChunk(l, new ChunkPos(cx + i, cz + j), UpgradeData.EMPTY, new LevelChunkTicks<>(), new LevelChunkTicks<>(), k.getInhabitedTime(), k.getSections().clone(), null, null);
            for (var h : k.getHeightmaps()) to.setHeightmap(h.getKey(), h.getValue().getRawData());
            DataLayer[] a = new DataLayer[n], b = new DataLayer[n];
            for (int y = 0; y < n; y++) {
                SectionPos s = SectionPos.of(k.getPos(), low + y);
                DataLayer u = light.getLayerListener(LightLayer.SKY).getDataLayerData(s), v = light.getLayerListener(LightLayer.BLOCK).getDataLayerData(s);
                a[y] = u; b[y] = v;                                                  // nobody writes into these: the light engine makes a copy of its own before it does
            }
            List<BlockEntity> things = new ArrayList<>(k.getBlockEntities().values()); List<CompoundTag> tags = new ArrayList<>();
            for (BlockEntity e : things) { CompoundTag t = null; try { t = e.getUpdateTag(l.registryAccess()); } catch (RuntimeException x) { /* comes with the server's word */ } tags.add(t); }
            all.add(new Twin(k, to, a, b, things, tags));
        }
        Store st = store;
        if (st == null || all.isEmpty()) return 0;
        c.updateViewCenter(cx, cz); OWN.clear(); stale = 400;
        st.monolith$lay(all.get(0).to);
        ChunkPos first = all.get(0).to.getPos();
        if (c.getChunk(first.x, first.z, ChunkStatus.FULL, false) != all.get(0).to) return 0;              // this is not the store that is in use
        for (int i = 0; i < all.size(); i++) {
            Twin t = all.get(i); ChunkPos at = t.to.getPos();
            if (i > 0) st.monolith$lay(t.to);
            OWN.add(at.toLong());
            for (int y = 0; y < n; y++) {
                if (t.sky[y] != null) light.queueSectionData(LightLayer.SKY, SectionPos.of(at, low + y), t.sky[y]);
                if (t.block[y] != null) light.queueSectionData(LightLayer.BLOCK, SectionPos.of(at, low + y), t.block[y]);
            }
            light.setLightEnabled(at, true);
            for (int y = 0; y < t.to.getSectionsCount(); y++) light.updateSectionStatus(SectionPos.of(at, l.getSectionYFromSectionIndex(y)), t.to.getSection(y).hasOnlyAir());
            l.onChunkLoaded(at);
            for (int k = 0; k < t.things.size(); k++) {
                BlockEntity e = t.things.get(k), o = t.to.getBlockEntity(e.getBlockPos().offset(sx << 4, 0, sz << 4), LevelChunk.EntityCreationType.IMMEDIATE);
                if (o != null && o.getType() == e.getType() && t.tags.get(k) != null) try { o.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, l.registryAccess(), t.tags.get(k))); } catch (RuntimeException x) { /* as above */ }
            }
            Minecraft.getInstance().levelRenderer.onChunkReadyToRender(at);
        }
        return all.size();
    }

    /** The same for a renderer of its own: the pieces round the player come to this game once more, out of its own store. */
    private static void copy(Minecraft m, ClientLevel l, int cx, int cz, int sx, int sz) {
        ClientChunkCache c = l.getChunkSource();
        List<ClientboundLevelChunkWithLightPacket> q = new ArrayList<>();
        for (int r = 0; r <= NEAR; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != r || !(c.getChunk(cx - sx + i, cz - sz + j, ChunkStatus.FULL, false) instanceof LevelChunk k)) continue;
            try {
                var w = new ClientboundLevelChunkWithLightPacket(k, c.getLightEngine(), null, null);
                ((ChunkPacketAt) (Object) w).monolith$x(cx + i); ((ChunkPacketAt) (Object) w).monolith$z(cz + j);
                q.add(w);
            } catch (RuntimeException x) { System.out.println("[monolith_f35b] lap: " + x); }
        }
        c.updateViewCenter(cx, cz);
        for (var w : q) m.getConnection().handleLevelChunkWithLight(w);
        for (int i = 0; i < 14; i++) l.pollLightUpdates();
        laid = q.size();
    }

    private static void draw(GuiGraphics g) {
        Minecraft m = Minecraft.getInstance();
        LocalPlayer p = m.player;
        if (p == null) return;
        double t = melts == 0 ? 9 : (System.nanoTime() - melts) / 1e9;
        if (t < MELT && shot != null) {
            double k = Mth.clamp((t - 0.08) / (MELT - 0.08), 0, 1); int a = (int) (255 * (1 - k * k * (3 - 2 * k)));
            int w = g.guiWidth(), h = g.guiHeight();
            g.blit(PIPE, SHOT, 0, 0, 0f, h, w, h, w, -h, w, h, a << 24 | 0xFFFFFF);
            return;
        }
        melts = 0;
        double far = Math.max(Math.abs(p.getX()), Math.abs(p.getZ()));
        if (far < Lap.SIZE / 2.0 - 40 || far > Lap.SIZE / 2.0 + 200) { taken = false; if (shot != null && far < Lap.SIZE / 2.0 - 2000) { m.getTextureManager().release(SHOT); shot = null; } return; }
        RenderTarget r = m.getMainRenderTarget();                                                       // near the edge every picture is kept, before anything is written over it
        if (shot == null || shot.w != r.width || shot.h != r.height) { shot = new Shot(r.width, r.height); m.getTextureManager().register(SHOT, shot); }
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(r.getColorTexture(), shot.getTexture(), 0, 0, 0, 0, 0, r.width, r.height);
        taken = true;
    }
    private LapClient() { }
}
