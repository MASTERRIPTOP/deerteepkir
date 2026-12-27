package com.monolith.f35b.client.os;

import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.FireMapScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;

import static com.monolith.f35b.client.os.Ui.mix;

/** The land as it has been seen, to push about and to zoom. Every program with a map has one of its own. */
final class MapView {
    static final int T = 512;
    static final double[] ZOOM = {0.25, 0.5, 1, 2, 4, 8, 16, 32, 64};
    private final Identifier id; private DynamicTexture tex; private Object world; private long painted; private double pcx, pcz; private int pz = -1, pw, ph;
    double cx, cz; int zoom = 2; boolean follow = true;
    /** Of the last picture. */
    int X, Y, w, h; double s = 1;
    MapView(String name) { id = MonolithF35B.id(name); }

    void look(double x, double z) { cx = x; cz = z; follow = false; world = Minecraft.getInstance().level; }
    private void paint() {
        long now = System.currentTimeMillis(); if (pz == zoom && pcx == cx && pcz == cz && pw == w && ph == h && now - painted < 1500) return; painted = now; pcx = cx; pcz = cz; pz = zoom; pw = w; ph = h;
        if (tex == null) { tex = new DynamicTexture(() -> "monolith map", T, T, false); Minecraft.getInstance().getTextureManager().register(id, tex); }
        NativeImage im = tex.getPixels(); int grid = s <= 1 ? 64 : s <= 4 ? 256 : 1024; var seen = FireMapScreen.seen(); long key = Long.MIN_VALUE; int[] c = null;
        for (int j = 0; j < h; j++) {
            int z = (int) Math.floor(cz + (j - h / 2.0) * s);
            for (int i = 0; i < w; i++) {
                int x = (int) Math.floor(cx + (i - w / 2.0) * s); long k = (long) (x >> 4) << 32 | z >> 4 & 0xFFFFFFFFL; if (k != key) { key = k; c = seen.get(k); }
                boolean none = c == null || c[(z & 15) << 4 | x & 15] == 0xFF000000;             // nothing with a colour there: not seen
                int col = none ? ((x >> 3) + (z >> 3) & 1) == 0 ? 0xFF12191B : 0xFF141C1E : c[(z & 15) << 4 | x & 15];
                if (Math.floorMod(x, grid) < s || Math.floorMod(z, grid) < s) col = mix(col, 0xFF7FB8A4, none ? 0.18f : 0.22f);
                im.setPixel(i, j, col);
            }
        }
        tex.upload();
        int r = (int) (Math.max(w, h) / 2.0 * s) >> 9, ax = (int) Math.floor(cx) >> 9, az = (int) Math.floor(cz) >> 9; if (r < 9) for (int a = -r - 1; a <= r + 1; a++) for (int b = -r - 1; b <= r + 1; b++) Atlas.read(ax + a, az + b);
    }
    /** Is the pointer on the three buttons in the corner? */
    boolean tools(Ui u) { return u.in(X + w - 20, Y + 2, 18, 78); }
    /** Draws the land and takes the finger; follows {@code fx, fz} until somebody pushes it away. */
    void land(Ui u, int X, int Y, int w, int h, double fx, double fz) {
        this.X = X; this.Y = Y; this.w = Math.min(T, w); this.h = Math.min(T, h); if (world != Minecraft.getInstance().level) { world = Minecraft.getInstance().level; follow = true; } if (follow) { cx = fx; cz = fz; } s = ZOOM[zoom];
        if (!tools(u) && u.held && u.live && u.downX >= X && u.downY >= Y && u.downX < X + this.w && u.downY < Y + this.h && (u.dx != 0 || u.dy != 0)) { cx -= u.dx * s; cz -= u.dy * s; follow = false; }
        if (u.wheel != 0 && u.in(X, Y, this.w, this.h)) { zoom(u.wheel > 0 ? -1 : 1, (u.mx - X - this.w / 2.0) * s, (u.my - Y - this.h / 2.0) * s); u.wheel = 0; s = ZOOM[zoom]; }
        paint(); u.g.blit(RenderPipelines.GUI_TEXTURED, id, X, Y, 0f, 0f, this.w, this.h, T, T);
    }
    /** Plus, minus, back to the middle, and the scale. */
    void knobs(Ui u) {
        if (u.button("+", X + w - 20, Y + 3, 17, 17)) zoom(-1, 0, 0); if (u.button("−", X + w - 20, Y + 22, 17, 17)) zoom(1, 0, 0); if (u.button("◎", X + w - 20, Y + 41, 17, 17, true, follow)) follow = true;
        int bar = 40; u.box(X + 5, Y + h - 6, bar, 1, 0xFFE8F0EC); u.box(X + 5, Y + h - 9, 1, 4, 0xFFE8F0EC); u.box(X + 4 + bar, Y + h - 9, 1, 4, 0xFFE8F0EC); u.g.drawString(u.font, AppsNet.dist(bar * s), X + 9 + bar, Y + h - 11, 0xFFE8F0EC);
    }
    void zoom(int d, double ox, double oz) { int z = Math.max(0, Math.min(ZOOM.length - 1, zoom + d)); if (z == zoom) return; double k = ZOOM[z] / ZOOM[zoom]; cx += ox * (1 - k); cz += oz * (1 - k); zoom = z; }
    int x(double wx) { return X + (int) (w / 2.0 + (wx - cx) / s); }
    int y(double wz) { return Y + (int) (h / 2.0 + (wz - cz) / s); }
    int x(CompoundTag t) { return x(t.getIntOr("x", 0) + 0.5); }
    int y(CompoundTag t) { return y(t.getIntOr("z", 0) + 0.5); }
    int wx(int mx) { return (int) Math.floor(cx + (mx - X - w / 2.0) * s); }
    int wz(int my) { return (int) Math.floor(cz + (my - Y - h / 2.0) * s); }
    /** A dotted ring of so many blocks. */
    void ring(Ui u, double wx, double wz, double r, int col) { double q = r / s; if (q < 4 || q > 6000) return; int n = (int) Math.max(24, Math.min(900, q * 1.1)), a0 = x(wx), b0 = y(wz); for (int i = 0; i < n; i++) { double a = i * 2 * Math.PI / n; int a1 = a0 + (int) (Math.cos(a) * q), b1 = b0 + (int) (Math.sin(a) * q); if (a1 >= X && b1 >= Y && a1 < X + w && b1 < Y + h) u.box(a1, b1, 1, 1, col); } }
    void dots(Ui u, int a, int b, int c, int d, int col, int step) { int n = (int) Math.min(300, Math.hypot(c - a, d - b) / step); for (int i = 0; i <= n; i++) u.box(a + (c - a) * i / Math.max(1, n), b + (d - b) * i / Math.max(1, n), 2, 2, col); }
}
