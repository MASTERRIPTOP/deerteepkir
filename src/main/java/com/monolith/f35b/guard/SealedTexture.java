package com.monolith.f35b.guard;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.ByteArrayInputStream;
import java.util.Optional;

/**
 * A vehicle skin that lives sealed in the jar.
 *
 * <p>The picture is read when it is first drawn, and again when the key has changed since: a player who comes in
 * waits only for the machines he sees, not for the whole arsenal. With no key we hand back a plain locked panel
 * instead, so nothing ever crashes for want of a permit.</p>
 */
public final class SealedTexture extends ReloadableTexture {
    private final Identifier src;
    private int seen = Integer.MIN_VALUE;

    public SealedTexture(Identifier id, Identifier src) {
        super(id);
        this.src = src;
    }

    private void fresh() {
        int now = Guard.turn();
        if (seen == now) return;
        seen = now;
        apply(loadContents(Minecraft.getInstance().getResourceManager()));
    }
    @Override public GpuTexture getTexture() { fresh(); return super.getTexture(); }
    @Override public GpuTextureView getTextureView() { fresh(); return super.getTextureView(); }
    @Override public GpuSampler getSampler() { fresh(); return super.getSampler(); }

    @Override
    public TextureContents loadContents(ResourceManager rm) {
        try {
            Optional<Resource> r = rm.getResource(src);
            if (r.isEmpty()) return TextureContents.createMissing();
            byte[] raw = r.get().open().readAllBytes();
            byte[] png = Guard.plain(src.toString(), raw);
            if (png == null) return Guard.lockedPanel();
            return new TextureContents(NativeImage.read(new ByteArrayInputStream(png)), null);
        } catch (Exception e) {
            return TextureContents.createMissing();
        }
    }
}
