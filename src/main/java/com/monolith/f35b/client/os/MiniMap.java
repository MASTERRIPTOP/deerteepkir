package com.monolith.f35b.client.os;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.FireMapScreen;
import com.monolith.f35b.entity.MonolithVehicle;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import static com.monolith.f35b.client.os.Os.L;
import static com.monolith.f35b.client.os.Ui.*;

/**
 * The upper left corner while one is on foot: a small map of the land one has seen, whose region this is, where one stands, and the purse. It is the pocket
 * computer that shows it, so it needs one in the pocket. A machine has instruments of its own, and there it is not drawn.
 */
final class MiniMap {
    static final int[] STEPS = {1, 2, 4};
    private static final int SPAN = 64, ROOM = 96;
    private static final Identifier ID = MonolithF35B.id("os_mini");
    private static DynamicTexture tex; private static int atX, atZ, step; private static long painted; private static Object world;
    /** For the trials: when it was last drawn. */
    static long shown;
    /** Where the line of the radio begins: beside the small map while it lies there. */
    static int beside() { return System.currentTimeMillis() - shown < 500 ? SPAN + 12 : 4; }

    private static void paint(int x, int z, int k) {
        long now = System.currentTimeMillis(); Object w = Minecraft.getInstance().level; int far = Math.max(Math.abs(x - atX), Math.abs(z - atZ)) / k;
        if (world == w && step == k && far < 12 && now - painted < 2000) return;
        if (tex == null) { tex = new DynamicTexture(() -> "monolith small map", ROOM, ROOM, false); Minecraft.getInstance().getTextureManager().register(ID, tex); }
        NativeImage im = tex.getPixels(); var seen = FireMapScreen.seen(); long key = Long.MIN_VALUE; int[] c = null; atX = Math.floorDiv(x, k) * k; atZ = Math.floorDiv(z, k) * k; step = k; world = w; painted = now;
        for (int j = 0; j < ROOM; j++) {
            int bz = atZ + (j - ROOM / 2) * k;
            for (int i = 0; i < ROOM; i++) {
                int bx = atX + (i - ROOM / 2) * k; long q = (long) (bx >> 4) << 32 | bz >> 4 & 0xFFFFFFFFL; if (q != key) { key = q; c = seen.get(q); }
                int col = c == null ? 0xFF000000 : c[(bz & 15) << 4 | bx & 15]; im.setPixel(i, j, col == 0xFF000000 ? ((bx >> 3) + (bz >> 3) & 1) == 0 ? 0xFF12191B : 0xFF162024 : col);
            }
        }
        tex.upload(); int a = Math.floorDiv(x, 512), b = Math.floorDiv(z, 512); for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) Atlas.read(a + i, b + j);
    }

    static void draw(GuiGraphics g, DeltaTracker d) {
        Minecraft mc = Minecraft.getInstance(); var p = mc.player;
        if (!Os.set.mini || p == null || mc.screen != null || mc.getDebugOverlay().showDebugScreen() || p.isSpectator() || p.getVehicle() instanceof MonolithVehicle || Lands.mine.getBooleanOr("old", false)) return;
        float pt = d.getGameTimeDeltaPartialTick(true); double px = p.getX(pt), pz = p.getZ(pt); int k = STEPS[Math.floorMod(Os.set.miniStep, STEPS.length)], S = g.guiHeight() < 230 ? 52 : SPAN; paint((int) Math.floor(px), (int) Math.floor(pz), k);
        // a phone's launcher lays a row of its own buttons over the top of the screen: the map lies under it
        int x = 5, y = Os.phone() ? Math.max(5, g.guiHeight() / 10 + 3) : 5; Lands.Nation own = Lands.ALL.get(Lands.me); int edge = own == null ? Os.accent() : own.rgb(); Ui u = new Ui(); u.g = g; u.pt = pt; shown = System.currentTimeMillis();
        g.fill(x - 1, y - 1, x + S + 1, y + S + 1, edge); float ox = (float) ((px - atX) / k + ROOM / 2.0 - S / 2.0), oz = (float) ((pz - atZ) / k + ROOM / 2.0 - S / 2.0);
        g.blit(RenderPipelines.GUI_TEXTURED, ID, x, y, ox, oz, S, S, ROOM, ROOM);
        g.enableScissor(x, y, x + S, y + S);
        if (Os.route != null) dot(u, x, y, S, k, Os.route[0] + .5 - px, Os.route[2] + .5 - pz, AMBER, true);
        String here = mc.level.dimension().identifier().toString(); for (CompoundTag m : Os.men) if (m.getStringOr("d", here).equals(here)) dot(u, x, y, S, k, m.getIntOr("x", 0) + .5 - px, m.getIntOr("z", 0) + .5 - pz, GREEN, false);
        AppsNet.Chart.arrow(u, x + S / 2, y + S / 2, p.getYRot(pt), INK); u.big(L("С", "N"), x + S / 2f - 2 < 0 ? x : x + S / 2 - 2, y + 2, .75f, 0xFFF4F0DC); g.disableScissor(); y += S + 4;
        CompoundTag e = Lands.entered; if (e != null) { Lands.Nation a = Lands.ALL.get(e.getStringOr("o", "")); line(u, e.getStringOr("c", "") + " " + (a == null ? L("ничья земля", "nobody's land") : a.name()), x, y, a == null ? INK : a.rgb()); y += 10; }
        line(u, p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), x, y, INK); y += 10;
        if (Lands.mineAt != 0) line(u, Lands.num(Lands.money()) + L(" кр · ур. ", " cr · lv ") + Lands.level(), x, y, AMBER);
    }
    /** Letters at their own size on a dark strip: they are to be read against the sky and against snow. */
    private static void line(Ui u, String s, int x, int y, int col) { String t = u.cut(s, 130); u.box(x - 1, y - 1, u.font.width(t) + 3, 10, 0xB0101416); u.g.drawString(u.font, t, x + 1, y, col, false); }
    /** A mark; one that is out of the picture lies on its edge, if it is the way one is going. */
    private static void dot(Ui u, int x, int y, int S, int k, double dx, double dz, int col, boolean edge) {
        double a = dx / k, b = dz / k, m = Math.max(Math.abs(a), Math.abs(b)), r = S / 2.0 - 3; if (m > r) { if (!edge) return; a *= r / m; b *= r / m; }
        int q = x + S / 2 + (int) Math.round(a), w = y + S / 2 + (int) Math.round(b); u.box(q - 2, w - 2, 5, 5, 0xFF101416); u.box(q - 1, w - 1, 3, 3, col);
    }
    private MiniMap() { }
}
