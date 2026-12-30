package com.monolith.f35b.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Lap;
import com.monolith.f35b.mixin.ChunkPacketAt;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Past the edge of the world, as the one sees it who goes there. The land on the other side is the same land, so he is not made to wait for it: what lies round him
 * is laid down again one lap on, out of what this game has already, and the server's own word replaces it when it comes. Until it is drawn again the last picture
 * from before melts away over the new one.
 */
public final class LapClient {
    /** Chunks round the player that are laid down at once. */
    private static final int NEAR = 5;
    private static final double MELT = 0.85;
    private static final Identifier SHOT = MonolithF35B.id("lap_shot");
    private static final RenderPipeline PIPE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_TEXTURED_SNIPPET).withLocation(MonolithF35B.id("pipeline/lap")).withFragmentShader(MonolithF35B.id("core/lap")).build());
    private static Shot shot;
    private static boolean taken;
    private static long melts;
    public static int laid;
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
        ClientPlayConnectionEvents.JOIN.register((h, s, m) -> { sky = Vec3.ZERO; melts = 0; taken = false; });
    }

    /** The server puts something to {@code to}. @return true if that is one lap on and has been done: nothing else about it changes */
    public static boolean jump(Entity e, Vec3 to) {
        V3 d = Lap.of(e, to);
        if (d == null) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        boolean me = p != null && (e == p || e.hasIndirectPassenger(p));
        Lap.shift(e, d);
        if (me) land(d);
        return true;
    }

    private static void land(V3 d) {
        Minecraft m = Minecraft.getInstance(); ClientLevel l = m.level; LocalPlayer p = m.player;
        if (l == null || m.getConnection() == null) return;
        Lap.cross(); sky = sky.subtract(d.x, 0, d.z);
        ClientChunkCache c = l.getChunkSource();
        int cx = Mth.floor(p.getX()) >> 4, cz = Mth.floor(p.getZ()) >> 4, sx = (int) d.x >> 4, sz = (int) d.z >> 4;
        List<ClientboundLevelChunkWithLightPacket> q = new ArrayList<>();
        for (int r = 0; r <= NEAR; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
            if (Math.max(Math.abs(i), Math.abs(j)) != r || !(c.getChunk(cx - sx + i, cz - sz + j, net.minecraft.world.level.chunk.status.ChunkStatus.FULL, false) instanceof LevelChunk k)) continue;
            try {
                var w = new ClientboundLevelChunkWithLightPacket(k, c.getLightEngine(), null, null);
                ((ChunkPacketAt) (Object) w).monolith$x(cx + i); ((ChunkPacketAt) (Object) w).monolith$z(cz + j);
                q.add(w);
            } catch (RuntimeException x) { System.out.println("[monolith_f35b] lap: " + x); }
        }
        boolean same = LapLand.carry(sx, sz);
        c.updateViewCenter(cx, cz);
        for (var w : q) m.getConnection().handleLevelChunkWithLight(w);
        for (int i = 0; i < 14; i++) l.pollLightUpdates();
        laid = q.size();
        if (same) { LapLand.clean(); return; }
        if (taken) melts = System.nanoTime();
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
