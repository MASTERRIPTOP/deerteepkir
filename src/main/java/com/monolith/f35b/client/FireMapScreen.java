package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.physics.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

import static com.monolith.f35b.client.TankHud.*;

/** Fire direction computer: a map of everything this client has seen, targets by click or by coordinates. */
public class FireMapScreen extends Screen {
    /** The launcher on whose behalf the map is open. */
    public interface Board {
        Entity vehicle();                      // null once the crew is out
        V3 nose();
        java.util.List<int[]> targets();
        int min(); int max();
        boolean add(int x, int z);
        void fire(boolean all);
        boolean ready(); boolean launching();
        double reload(); Component ammo(); int rounds();
        void swap();
        boolean single();                      // one missile, one target
        /** The points are one route, flown in order. */
        default boolean chain() { return false; }
        /** Height of the next points, and how many more drones could take the same route. */
        default int height() { return 0; }
        default void height(int h) { }
        default int others() { return 0; }
        default Component swapText() { return Component.translatable("hud.monolith_f35b.swap"); }
        /** An autopilot asks: fly the points, or land on the last of them. */
        default boolean plane() { return false; }
        /** Words on the two fire buttons. */
        default String oneKey() { return "fire_one"; }
        default String allKey() { return "fire_all"; }
        default String fireKey() { return "fire_oreshnik"; }
    }
    private final Board board;
    private static final int TEX = 256;
    private static final Identifier ID = MonolithF35B.id("fire_map");
    /** Colours of the chunks seen so far, one int per block. */
    static final Map<Long, int[]> SEEN = new HashMap<>();
    private static Object seenLevel;
    private static final double[] ZOOM = {0.5, 1, 2, 4, 8, 16, 32};      // blocks per map pixel
    private static int zoom = 1;

    private DynamicTexture texture;
    private double cx, cz;
    private int size, left, top, tick;
    private EditBox boxX, boxZ, boxH;
    private Button one, all, pod;
    private boolean dragged;

    public FireMapScreen(Board board) { super(Component.translatable("hud.monolith_f35b.map_title")); this.board = board; if (board.single() && zoom < 2) zoom = 2; }

    @Override
    protected void init() {
        Entity t = board.vehicle();
        if (t == null) { onClose(); return; }
        if (cx == 0 && cz == 0) { cx = t.getX(); cz = t.getZ(); }
        size = Math.min(height - 20, width - 150);
        left = (width - size - 126) / 2;
        top = (height - size) / 2;
        int x = left + size + 8, w = 116, y = top + 62;
        int bw = board.chain() ? 41 : 56;
        boxX = addRenderableWidget(new EditBox(font, x, y, bw, 16, Component.literal("X")));
        boxZ = addRenderableWidget(new EditBox(font, x + bw + 2 + (board.chain() ? 0 : 2), y, bw, 16, Component.literal("Z")));
        if (board.chain()) {
            boxH = addRenderableWidget(new EditBox(font, x + 86, y, 30, 16, Component.literal("H")));
            boxH.setMaxLength(3);
            boxH.setValue(String.valueOf(board.height()));
            boxH.setResponder(v -> { try { int h = Integer.parseInt(v.trim()); if (h >= 5) { board.height(h); pod.setMessage(board.swapText()); } } catch (NumberFormatException ignored) { } });
        }
        boxX.setHint(Component.literal("X")); boxZ.setHint(Component.literal("Z"));
        button("add", x, y + 20, w, b -> byNumbers());
        button("clear", x, y + 42, w, b -> board.targets().clear());
        pod = button("swap", x, y + 64, w, b -> { board.swap(); b.setMessage(board.swapText()); if (boxH != null) boxH.setValue(String.valueOf(board.height())); });
        one = button(board.oneKey(), x, top + size - 42, w, b -> { board.fire(false); onClose(); });
        all = button(board.allKey(), x, top + size - 20, w, b -> { board.fire(true); onClose(); });
        one.visible = !board.single() || board.chain();
        if (board.chain() && !board.plane()) one.setMessage(Component.translatable("hud.monolith_f35b.drone_swarm", board.others() + 1));
        pod.visible = !board.single() || board.chain();
        pod.setMessage(board.swapText());
        if (board.single()) all.setMessage(Component.translatable("hud.monolith_f35b." + board.fireKey()));
        if (texture == null) {
            texture = new DynamicTexture(() -> "monolith fire map", TEX, TEX, false);
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }
        look();
        paint();
    }

    private Button button(String key, int x, int y, int w, Button.OnPress p) {
        return addRenderableWidget(Button.builder(Component.translatable("hud.monolith_f35b." + key), p).bounds(x, y, w, 20).build());
    }

    private void byNumbers() {
        try {
            int x = Integer.parseInt(boxX.getValue().trim()), z = Integer.parseInt(boxZ.getValue().trim());
            if (board.add(x, z)) { cx = x; cz = z; paint(); }
        } catch (NumberFormatException ignored) { }
    }

    @Override
    public void tick() {
        if (board.vehicle() == null) { onClose(); return; }
        if (++tick % 20 == 0) { look(); paint(); }
        one.active = all.active = board.ready();
        if (board.chain() && !board.plane()) { int n = board.others(); one.active = n > 0 && !board.targets().isEmpty(); if (tick % 10 == 0) one.setMessage(Component.translatable("hud.monolith_f35b.drone_swarm", n + 1)); }
        pod.active = !board.launching();
    }

    // -------------------------------------------------------------------- map
    private void look() { look(board.vehicle().getX(), board.vehicle().getZ(), tick); }

    /** The chunks round a place, the nearest first. */
    private static final int[] ROUND = new int[35 * 35];
    static { Integer[] o = new Integer[35 * 35]; for (int i = 0; i < o.length; i++) o[i] = i; java.util.Arrays.sort(o, java.util.Comparator.comparingInt(i -> Math.max(Math.abs(i % 35 - 17), Math.abs(i / 35 - 17)))); for (int i = 0; i < o.length; i++) ROUND[i] = o[i]; }
    /** Nothing in it has a colour: it was read while the land was not there. */
    public static boolean blank(int[] c) { for (int v : c) if ((v & 0xFFFFFF) != 0) return false; return true; }
    /** Remembers the colours of the country around a place. */
    public static void look(double atX, double atZ, int tick) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        if (seenLevel != level) { SEEN.clear(); seenLevel = level; }
        int pcx = (int) Math.floor(atX) >> 4, pcz = (int) Math.floor(atZ) >> 4, fresh = 0, low = level.getMinY();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int o : ROUND) {
            int a = o % 35 - 17, b = o / 35 - 17, x0 = pcx + a, z0 = pcz + b;
            long key = (long) x0 << 32 | z0 & 0xFFFFFFFFL;
            int[] old = SEEN.get(key);
            // A client's world answers yes for every chunk, also for those the server has not sent: such a chunk was read as bottomless and painted black for
            // good, on the map and in what is kept of it on disk. The store of chunks is asked instead, and what was painted that way is thrown out.
            boolean empty = old != null && blank(old);
            if (!com.monolith.f35b.physics.Ahead.there(level, x0 << 4, z0 << 4)) { if (empty) SEEN.remove(key); continue; }
            if (old != null && !empty && (Math.abs(a) > 8 || Math.abs(b) > 8 || (tick / 20 + a + b & 3) != 0)) continue;
            if ((old == null || empty) && ++fresh > 90) continue;                       // a whole country at once is a stutter: the rest a second later
            int[] c = new int[256];
            for (int i = 0; i < 256; i++) {
                int x = (x0 << 4) + (i & 15), z = (z0 << 4) + (i >> 4), y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                BlockState s = level.getBlockState(p.set(x, y - 1, z));
                int col = s.getMapColor(level, p).col;
                for (int d = 2; col == 0 && d < 26 && y - d >= low; d++) col = level.getBlockState(p.set(x, y - d, z)).getMapColor(level, p).col;       // glass, a barrier, a light: what lies under it
                int up = com.monolith.f35b.physics.Ahead.there(level, x, z - 1) ? level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z - 1) : y;
                double k = 0.80 + Math.max(-0.22, Math.min(0.20, (y - up) * 0.09));
                c[i] = 0xFF000000 | (int) ((col >> 16 & 255) * k) << 16 | (int) ((col >> 8 & 255) * k) << 8 | (int) ((col & 255) * k);
            }
            if (blank(c)) SEEN.remove(key); else SEEN.put(key, c);
        }
    }

    public static Map<Long, int[]> seen() { return SEEN; }
    /** Colour of one block as last seen. */
    public static int colour(int x, int z) {
        int[] c = SEEN.get((long) (x >> 4) << 32 | z >> 4 & 0xFFFFFFFFL);
        return c == null || c[(z & 15) << 4 | x & 15] == 0xFF000000 ? 0xFF12181A : c[(z & 15) << 4 | x & 15];
    }

    private void paint() {
        NativeImage im = texture.getPixels();
        if (im == null) return;
        double s = ZOOM[zoom];
        int grid = s <= 1 ? 64 : s <= 4 ? 256 : 1024;
        for (int j = 0; j < TEX; j++) for (int i = 0; i < TEX; i++) {
            int x = (int) Math.floor(cx + (i - TEX / 2.0) * s), z = (int) Math.floor(cz + (j - TEX / 2.0) * s);
            int[] c = SEEN.get((long) (x >> 4) << 32 | z >> 4 & 0xFFFFFFFFL);
            if (c != null && c[(z & 15) << 4 | x & 15] == 0xFF000000) c = null;                 // nothing with a colour there: not seen
            int col = c == null ? 0xFF12181A : c[(z & 15) << 4 | x & 15];
            if (Math.floorMod(x, grid) < s || Math.floorMod(z, grid) < s) col = c == null ? 0xFF24383A : (col & 0xFEFEFE) >> 1 | 0xFF000000;
            im.setPixel(i, j, col);
        }
        texture.upload();
    }

    private double sx(double x) { return left + size / 2.0 + (x - cx) / ZOOM[zoom] * size / TEX; }
    private double sy(double z) { return top + size / 2.0 + (z - cz) / ZOOM[zoom] * size / TEX; }
    private double wx(double x) { return cx + (x - left - size / 2.0) * TEX / size * ZOOM[zoom]; }
    private double wz(double y) { return cz + (y - top - size / 2.0) * TEX / size * ZOOM[zoom]; }
    private boolean over(double x, double y) { return x >= left && y >= top && x < left + size && y < top + size; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        Entity t = board.vehicle();
        if (t == null) return;
        g.fill(left - 2, top - 2, left + size + 2, top + size + 2, 0xFF3FB07A);
        g.blit(RenderPipelines.GUI_TEXTURED, ID, left, top, 0f, 0f, size, size, size, size);
        g.enableScissor(left, top, left + size, top + size);
        circle(g, t.getX(), t.getZ(), board.min(), RED);
        circle(g, t.getX(), t.getZ(), board.max(), AMBER);
        int x0 = (int) sx(t.getX()), y0 = (int) sy(t.getZ());
        for (int i = 0; i < board.targets().size(); i++) {
            int[] a = board.targets().get(i);
            int x = (int) sx(a[0] + 0.5), y = (int) sy(a[1] + 0.5);
            int fx = x0, fy = y0;
            if (board.chain() && i > 0) { fx = (int) sx(board.targets().get(i - 1)[0] + 0.5); fy = (int) sy(board.targets().get(i - 1)[1] + 0.5); }
            for (int k = 0; k < 40; k += 2) dot(g, fx + (x - fx) * k / 40.0, fy + (y - fy) * k / 40.0, AMBER);
            if (board.chain() && i < board.targets().size() - 1) { ring(g, x, y, 4, GREEN); text(g, x + 7, y - 9, Component.literal((i + 1) + " ^" + a[2]), GREEN); continue; }
            g.fill(x - 6, y, x + 7, y + 1, RED); g.fill(x, y - 6, x + 1, y + 7, RED); ring(g, x, y, 5, RED);
            text(g, x + 8, y - 9, Component.literal(String.valueOf(i + 1)), RED);
        }
        var f = board.nose();
        for (int k = -4; k < 9; k++) g.fill((int) (x0 + f.x * k) - 1, (int) (y0 + f.z * k) - 1, (int) (x0 + f.x * k) + 1, (int) (y0 + f.z * k) + 1, GREEN);
        g.disableScissor();
        int x = left + size + 8;
        text(g, x, top, title, GREEN);
        text(g, x, top + 14, board.ammo(), board.rounds() > 0 ? GREEN : AMBER);
        text(g, x, top + 26, board.reload() > 0 ? t("reloading", (int) Math.ceil(board.reload())) : board.ready() ? t("ready_short") : t(board.targets().isEmpty() ? "click_map" : "laying"), AMBER);
        if (over(mx, my)) {
            int bx = (int) Math.floor(wx(mx)), bz = (int) Math.floor(wz(my));
            double d = Math.hypot(bx + 0.5 - t.getX(), bz + 0.5 - t.getZ());
            text(g, x, top + 40, Component.literal(bx + " / " + bz), GREEN);
            text(g, x, top + 50, t("range", (int) d), d >= board.min() && d <= board.max() ? GREEN : RED);
        }
    }

    private void circle(GuiGraphics g, double x, double z, double r, int c) {
        double px = r / ZOOM[zoom] * size / TEX;
        if (px < 3) return;
        int n = (int) Math.min(500, px * 3);
        for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n, u = sx(x) + Math.cos(a) * px, v = sy(z) + Math.sin(a) * px; if (over(u, v)) dot(g, u, v, c); }
    }

    /** Left click marks a target; dragging moves the map; the wheel zooms. */
    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        if (over(e.x(), e.y()) && !dragged && e.button() == 0) board.add((int) Math.floor(wx(e.x())), (int) Math.floor(wz(e.y())));
        if (dragged) { look(); paint(); }
        dragged = false;
        return super.mouseReleased(e);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (!over(e.x(), e.y())) return super.mouseDragged(e, dx, dy);
        if (Math.abs(dx) + Math.abs(dy) > 0.8) dragged = true;
        if (dragged) { cx -= dx * TEX / size * ZOOM[zoom]; cz -= dy * TEX / size * ZOOM[zoom]; paint(); }
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        int z = Math.max(0, Math.min(ZOOM.length - 1, zoom - (int) Math.signum(v)));
        if (z != zoom && over(x, y)) {
            double ax = wx(x), az = wz(y);
            zoom = z;
            cx += ax - wx(x); cz += az - wz(y);
            paint();
        }
        return true;
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void renderBackground(GuiGraphics g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xB0080C0E); }
}
