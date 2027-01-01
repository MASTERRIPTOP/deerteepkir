package com.monolith.f35b.guard;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.client.mesh.Aside;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * A vehicle skin that lives sealed in the jar.
 *
 * <p>The picture is read when it is first drawn, and again when the key has changed since: a player who comes in
 * waits only for the machines he sees, not for the whole arsenal. With no key we hand back a plain locked panel
 * instead, so nothing ever crashes for want of a permit.</p>
 */
public final class SealedTexture extends ReloadableTexture implements Aside.Load {
    private final Identifier src;
    private int seen = Integer.MIN_VALUE, used;
    private long bytes;
    private CompletableFuture<TextureContents> coming;

    public SealedTexture(Identifier id, Identifier src) {
        super(id);
        this.src = src;
    }

    /** Somebody looks at it, or will soon. Until it has been read there is a picture without a dot, or the one that was there before. */
    public void ask() { fresh(); }
    private void fresh() {
        used = Aside.clock;
        int now = Guard.turn() * 31 + Aside.kind();
        if (seen == now) return;
        seen = now;
        ResourceManager rm = Minecraft.getInstance().getResourceManager(); boolean light = Aside.light();
        if (coming != null) coming.thenAccept(TextureContents::close);                                       // wanted in another way meanwhile
        coming = null;
        if (Aside.atOnce) { put(Aside.here(() -> contents(rm, light))); return; }
        if (texture == null) super.apply(nothing());
        coming = Aside.read(() -> contents(rm, light)); Aside.expect(this);
    }
    @Override public boolean take() {
        if (coming == null) return true;
        if (!coming.isDone()) return false;
        CompletableFuture<TextureContents> c = coming; coming = null;
        if (!c.isCompletedExceptionally()) put(c.join());
        return true;
    }
    private void put(TextureContents c) { bytes = 4L * c.image().getWidth() * c.image().getHeight(); super.apply(c); }
    @Override public long weight() { return bytes; }
    @Override public int used() { return used; }
    @Override public void drop() { super.apply(nothing()); bytes = 0; seen = Integer.MIN_VALUE; }
    private static TextureContents nothing() { return new TextureContents(new NativeImage(1, 1, true), null); }
    @Override public GpuTexture getTexture() { fresh(); return super.getTexture(); }
    @Override public GpuTextureView getTextureView() { fresh(); return super.getTextureView(); }
    @Override public GpuSampler getSampler() { fresh(); return super.getSampler(); }

    /** The game reads all its pictures anew when the resources change, every one of them at once. Ours wait until somebody looks. */
    @Override public TextureContents loadContents(ResourceManager rm) { return nothing(); }
    @Override public void apply(TextureContents c) { super.apply(c); bytes = 0; seen = Integer.MIN_VALUE; }

    private TextureContents contents(ResourceManager rm, boolean light) {
        try {
            Optional<Resource> r = rm.getResource(src);
            if (r.isEmpty()) return TextureContents.createMissing();
            byte[] raw = r.get().open().readAllBytes();
            byte[] png = Guard.plain(src.toString(), raw);
            if (png == null) return Guard.lockedPanel();
            NativeImage im = Skins.read(png);
            return new TextureContents(light ? half(im) : im, null);
        } catch (Exception e) {
            return TextureContents.createMissing();
        }
    }
    /** Half as large each way, a quarter of the room. What is mostly hole stays a hole. */
    private static NativeImage half(NativeImage im) {
        int w = im.getWidth() / 2, h = im.getHeight() / 2;
        if (w < 64 || h < 64) return im;
        NativeImage o = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int a = 0, r = 0, g = 0, b = 0, n = 0;
            for (int k = 0; k < 4; k++) { int c = im.getPixel(x * 2 + (k & 1), y * 2 + (k >> 1)); if (c >>> 24 == 0) continue; n++; a += c >>> 24; r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; }
            o.setPixel(x, y, n < 2 ? 0 : a / n << 24 | r / n << 16 | g / n << 8 | b / n);
        }
        im.close();
        return o;
    }
}
