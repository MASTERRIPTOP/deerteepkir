package com.monolith.f35b.guard;

import com.monolith.f35b.MonolithF35B;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.PublicKey;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The game's side of the lock.
 *
 * <p>Holds the one key {@code K} once a permit has handed it over, and lets the renderers read the
 * locked shapes and skins through it. On a jar that was never sealed (a plain build), every asset is
 * read straight through untouched, so the key never gets in the way during development; only a sealed
 * jar, the one the owner hands out, actually needs a permit.</p>
 *
 * <p>Everything here is the client's work — meshes and textures live on the client. A server holds the
 * key only to pass it down (see {@link GuardNet}); it renders nothing and reads nothing through here.</p>
 */
public final class Guard {
    private Guard() { }

    private static volatile byte[] key;           // K, or null while locked
    private static volatile boolean fromOwner;     // key came from the owner's own permit (keep it across servers)
    private static PublicKey ownerPk;

    private static final Map<Identifier, Boolean> IS_SEALED = new ConcurrentHashMap<>();
    private static final Map<Identifier, Identifier> DYN = new ConcurrentHashMap<>();

    // ---------------------------------------------------------------- key, from a permit

    public static boolean open() { return key != null; }
    public static boolean ownerHeld() { return fromOwner; }

    /** The owner's own key: kept whatever server he is on, and through single player. */
    public static void giveOwnerKey(byte[] k) { key = k; fromOwner = true; refresh(); }

    /** A key handed down by a server: good for this visit only. */
    public static void giveSessionKey(byte[] k) { if (!fromOwner) { key = k; refresh(); } }

    /** Leaving a server drops a session key; an owner key stays. */
    public static void dropSessionKey() { if (!fromOwner && key != null) { key = null; refresh(); } }

    /** Test only: point the lock at a throw-away owner key, or null to go back to the baked one. */
    public static void testOwnerPub(PublicKey pk) { ownerPk = pk; }

    /** The owner's public half, baked into the jar, against which every permit is checked. */
    public static PublicKey ownerPub() {
        if (ownerPk == null) {
            try (InputStream in = Guard.class.getResourceAsStream("/assets/monolith_f35b/guard/owner.pub")) {
                ownerPk = GuardCrypto.readSigningPub(in.readAllBytes());
            } catch (Exception e) {
                throw new IllegalStateException("owner.pub missing from the jar", e);
            }
        }
        return ownerPk;
    }

    // ---------------------------------------------------------------- reading a locked thing

    /** Turn raw bytes from the jar into what the game wants: plain through if unsealed, opened if we hold the key, null if locked. */
    public static byte[] plain(String path, byte[] raw) {
        if (!GuardCrypto.sealed(raw)) return raw;
        byte[] k = key;
        if (k == null) return null;
        try {
            return GuardCrypto.unseal(path, raw, k);
        } catch (Exception e) {
            return null;
        }
    }

    /** An input stream of a mesh or cabin, opened if need be. Throws when locked, which the loaders read as "draw nothing". */
    public static InputStream read(Identifier id) throws IOException {
        Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(id);
        if (r.isEmpty()) throw new IOException("no such resource " + id);
        byte[] raw = r.get().open().readAllBytes();
        byte[] p = plain(id.toString(), raw);
        if (p == null) throw new IOException("locked " + id);
        return new ByteArrayInputStream(p);
    }

    /** Is there a resource here at all (the decal check leans on this). */
    public static boolean has(Identifier id) {
        return Minecraft.getInstance().getResourceManager().getResource(id).isPresent();
    }

    private static boolean sealedId(Identifier id) {
        Boolean b = IS_SEALED.get(id);
        if (b != null) return b;
        try {
            Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(id);
            if (r.isEmpty()) return false;                       // resources not ready yet — decide later, don't cache a wrong answer
            try (InputStream in = r.get().open()) {
                boolean s = GuardCrypto.sealed(in.readNBytes(GuardCrypto.SEAL.length));
                IS_SEALED.put(id, s);
                return s;
            }
        } catch (Exception ignored) {
            return false;
        }
    }

    // ---------------------------------------------------------------- textures

    /**
     * The texture to bind for a vehicle skin. On a plain build this is the file itself, loaded by the game
     * as always. On a sealed build it is a stand-in id backed by {@link SealedTexture}, which opens the
     * skin when the key is in hand and shows a locked panel when it is not.
     */
    public static Identifier texture(Identifier src) {
        if (!sealedId(src)) return src;
        Identifier dyn = DYN.get(src);
        if (dyn != null) return dyn;
        dyn = MonolithF35B.id("guarded/" + src.getPath().replace('/', '_'));
        DYN.put(src, dyn);
        register(dyn, src);
        return dyn;
    }

    private static void register(Identifier dyn, Identifier src) {
        Minecraft mc = Minecraft.getInstance();
        Runnable r = () -> mc.getTextureManager().registerAndLoad(dyn, new SealedTexture(dyn, src));
        if (mc.isSameThread()) r.run(); else mc.execute(r);
    }

    /** The key changed: load every guarded texture again, now locked or now open. */
    private static void refresh() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) return;
        mc.execute(() -> DYN.forEach(Guard::register));
    }

    /** A plain, wordless panel shown in place of a skin while locked. */
    public static TextureContents lockedPanel() {
        NativeImage img = new NativeImage(16, 16, false);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            boolean edge = x == 0 || y == 0 || x == 15 || y == 15;
            img.setPixel(x, y, 0xFF000000 | (edge ? 0x00205030 : 0x00121212));
        }
        return new TextureContents(img, null);
    }
}
