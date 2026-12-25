package com.monolith.f35b.guard;

import com.mojang.blaze3d.platform.NativeImage;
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
 * <p>The game drives this exactly as it drives any texture: it calls {@link #loadContents} on the right
 * thread when the texture is first needed and whenever textures are reloaded. We read the sealed bytes,
 * open them with the key if we hold it, and hand back the picture; with no key we hand back a plain
 * locked panel instead, so nothing ever crashes for want of a permit.</p>
 */
public final class SealedTexture extends ReloadableTexture {
    private final Identifier src;

    public SealedTexture(Identifier id, Identifier src) {
        super(id);
        this.src = src;
    }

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
