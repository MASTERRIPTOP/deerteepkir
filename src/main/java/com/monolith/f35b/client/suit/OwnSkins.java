package com.monolith.f35b.client.suit;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.suit.OwnSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/** A player's own skin on this side: read from a file, a link or the skin of a licensed name, put on the graphics card, and shown instead of the game's. */
public final class OwnSkins {
    private static final int MOST = 1 << 20;
    /** What the player is trying on in the pocket computer: he alone sees it, on himself. */
    public static volatile byte[] trying;

    // ------------------------------------------------------------------ on the card
    private static final class Shown { Identifier id; ClientAsset.Texture body; PlayerModelType model; long used; PlayerSkin over, made; }
    private static final Map<byte[], Long> KEY = new WeakHashMap<>();
    private static final Map<Long, Shown> SHOWN = new HashMap<>();
    private static int count;

    /** The skin the game would show, with the player's own sheet and arms instead of the game's; the cape stays. The same object if he has none. */
    public static PlayerSkin dress(AbstractClientPlayer p, PlayerSkin game) {
        if (p == null || game == null) return game;
        byte[] b = trying != null && p == Minecraft.getInstance().player ? trying : p.getAttached(OwnSkin.TYPE);
        return b == null ? game : over(b, game);
    }
    /** The same for a line of the list of players, where only the number of the player is known. */
    public static PlayerSkin dress(UUID id, PlayerSkin game) {
        var l = Minecraft.getInstance().level; if (l == null || id == null || game == null) return game;
        return l.getPlayerByUUID(id) instanceof AbstractClientPlayer p ? dress(p, game) : game;
    }
    private static PlayerSkin over(byte[] b, PlayerSkin game) {
        long now = System.currentTimeMillis();
        Shown s = SHOWN.computeIfAbsent(KEY.computeIfAbsent(b, a -> { long h = 1125899906842597L; for (byte v : a) h = 31 * h + v; return h * 31 + a.length; }), k -> new Shown());
        s.used = now;
        if (s.id == null) {
            int[] a = OwnSkin.unpack(b); if (a == null) return game;
            s.id = MonolithF35B.id("skin/" + count++);
            DynamicTexture t = new DynamicTexture(() -> "monolith skin", OwnSkin.W, OwnSkin.W, false); NativeImage m = t.getPixels();
            for (int i = 0; i < a.length; i++) m.setPixel(i % OwnSkin.W, i / OwnSkin.W, a[i]);
            t.upload(); Minecraft.getInstance().getTextureManager().register(s.id, t);
            s.body = new ClientAsset.ResourceTexture(s.id, s.id); s.model = OwnSkin.slim(b) ? PlayerModelType.SLIM : PlayerModelType.WIDE;
            if (SHOWN.size() > 64) for (Iterator<Shown> i = SHOWN.values().iterator(); i.hasNext(); ) { Shown o = i.next(); if (o != s && o.id != null && now - o.used > 60_000) { Minecraft.getInstance().getTextureManager().release(o.id); i.remove(); } }
        }
        if (game.body() == s.body) return game;                               // dressed already: the list of players has done it, and the player asks the list
        if (s.over != game || s.made == null) { s.over = game; s.made = new PlayerSkin(s.body, game.cape(), game.elytra(), s.model, false); }
        return s.made;
    }
    /** Does this player wear a sheet of his own now (or try one on). */
    public static boolean own(AbstractClientPlayer p) { return p != null && (p.getAttached(OwnSkin.TYPE) != null || trying != null && p == Minecraft.getInstance().player); }

    // ------------------------------------------------------------------ from outside
    /** The folder beside the game where skins can be put. */
    public static Path folder() { Path p = Minecraft.getInstance().gameDirectory.toPath().resolve("monolith_skins"); try { Files.createDirectories(p); } catch (IOException ignored) { } return p; }
    public static List<Path> files() {
        try (var s = Files.list(folder())) { return s.filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png")).sorted().limit(200).toList(); } catch (IOException e) { return List.of(); }
    }
    public static byte[] file(Path p) throws IOException { if (Files.size(p) > MOST) throw new IOException("large"); return sheet(Files.readAllBytes(p), null); }

    /** Fetched by the one who gave the link; the others get the finished sheet from the server and never touch the address. */
    public static byte[] link(String link) throws IOException, InterruptedException { return sheet(get(link.trim(), "image/png,image/*"), null); }

    /** The skin a licensed player of this name wears now: asked of Mojang by the one who wants it, as the game itself would. */
    public static byte[] named(String name) throws IOException, InterruptedException {
        name = name.trim(); if (!name.matches("[A-Za-z0-9_]{2,16}")) throw new IOException("name");
        String id = null; IOException last = null;
        for (String at : new String[]{"https://api.mojang.com/users/profiles/minecraft/", "https://api.minecraftservices.com/minecraft/profile/lookup/name/"}) {
            try { JsonObject o = JsonParser.parseString(new String(get(at + name, "application/json"), StandardCharsets.UTF_8)).getAsJsonObject(); if (o.has("id")) { id = o.get("id").getAsString(); break; } }
            catch (Status e) { if (e.code == 404 || e.code == 204) throw new IOException("nobody"); last = e; }
            catch (IOException e) { last = e; }                               // the other address may answer
            catch (RuntimeException e) { last = new IOException("bad"); }
        }
        if (id == null) throw last != null ? last : new IOException("nobody");
        if (!id.matches("[0-9a-fA-F-]{32,36}")) throw new IOException("bad");
        try {
            JsonObject pr = JsonParser.parseString(new String(get("https://sessionserver.mojang.com/session/minecraft/profile/" + id, "application/json"), StandardCharsets.UTF_8)).getAsJsonObject();
            for (var e : pr.getAsJsonArray("properties")) {
                JsonObject q = e.getAsJsonObject(); if (!"textures".equals(q.get("name").getAsString())) continue;
                JsonObject tx = JsonParser.parseString(new String(Base64.getDecoder().decode(q.get("value").getAsString()), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("textures");
                if (tx == null || !tx.has("SKIN")) throw new IOException("plain");
                JsonObject sk = tx.getAsJsonObject("SKIN"); String url = sk.get("url").getAsString(); boolean slim = sk.has("metadata") && sk.getAsJsonObject("metadata").has("model") && "slim".equals(sk.getAsJsonObject("metadata").get("model").getAsString());
                if (!url.matches("https?://textures\\.minecraft\\.net/texture/[0-9a-fA-F]{10,80}")) throw new IOException("bad");
                return sheet(get(url.replaceFirst("^http://", "https://"), "image/png"), slim);
            }
            throw new IOException("plain");
        } catch (RuntimeException e) { throw new IOException("bad"); }
    }
    private static final class Status extends IOException { final int code; Status(int c) { super("status " + c); code = c; } }
    private static byte[] get(String link, String accept) throws IOException, InterruptedException {
        URI u; try { u = URI.create(link); } catch (IllegalArgumentException e) { throw new IOException("link"); }
        if (u.getScheme() == null || !u.getScheme().matches("(?i)https?") || u.getHost() == null) throw new IOException("link");
        HttpClient c = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<java.io.InputStream> r = c.send(HttpRequest.newBuilder(u).timeout(Duration.ofSeconds(20)).header("User-Agent", "Mozilla/5.0 MonolithArsenal").header("Accept", accept).build(), HttpResponse.BodyHandlers.ofInputStream());
        try (var in = r.body()) {
            if (r.statusCode() != 200) throw new Status(r.statusCode());
            byte[] b = in.readNBytes(MOST + 1); if (b.length > MOST) throw new IOException("large");
            return b;
        }
    }

    /**
     * Any picture file into a packed sheet. A skin is 64 by 64; the old ones are 64 by 32 and get their left arm and leg from the right ones, as the
     * game does it; one drawn twice or four times as fine is taken point for point from every second or fourth. Anything else is no skin.
     * @param slim the thin arms if known; otherwise read from the sheet: where the fourth column of the right arm is empty, the arms are thin
     */
    public static byte[] sheet(byte[] file, Boolean slim) throws IOException {
        ByteBuffer raw = MemoryUtil.memAlloc(file.length), px = null;
        try (MemoryStack st = MemoryStack.stackPush()) {
            raw.put(file).flip();
            IntBuffer w = st.mallocInt(1), h = st.mallocInt(1), n = st.mallocInt(1);
            if (!STBImage.stbi_info_from_memory(raw, w, h, n)) throw new IOException("picture");
            int W = w.get(0), H = h.get(0), k = W / 64;
            if (W < 64 || W > 256 || W % 64 != 0 || (k & k - 1) != 0 || H != W && H * 2 != W) throw new IOException("size " + W + "x" + H);
            px = STBImage.stbi_load_from_memory(raw, w, h, n, 4);
            if (px == null) throw new IOException("picture");
            int[] a = new int[OwnSkin.POINTS]; boolean old = H != W;
            for (int y = 0; y < (old ? 32 : 64); y++) for (int x = 0; x < 64; x++) { int i = (y * k * W + x * k) * 4; a[y * 64 + x] = (px.get(i + 3) & 255) << 24 | (px.get(i) & 255) << 16 | (px.get(i + 1) & 255) << 8 | px.get(i + 2) & 255; }
            if (old) {
                // an old sheet with no hole anywhere in its right half was drawn before holes were known, and its hat is a black box: the game hides that hat, so do we
                boolean holes = false; for (int i = 0; i < 32 * 64 && !holes; i++) holes = i % 64 >= 32 && a[i] >>> 24 < 128;
                if (!holes) for (int y = 0; y < 16; y++) for (int x = 32; x < 64; x++) a[y * 64 + x] &= 0xFFFFFF;
                // the left leg and arm are the right ones seen in a mirror
                flip(a, 4, 16, 8, 20, 20, 48); flip(a, 8, 16, 12, 20, 24, 48); flip(a, 8, 20, 12, 32, 16, 52); flip(a, 4, 20, 8, 32, 20, 52); flip(a, 0, 20, 4, 32, 24, 52); flip(a, 12, 20, 16, 32, 28, 52);
                flip(a, 44, 16, 48, 20, 36, 48); flip(a, 48, 16, 52, 20, 40, 48); flip(a, 48, 20, 52, 32, 32, 52); flip(a, 44, 20, 48, 32, 36, 52); flip(a, 40, 20, 44, 32, 40, 52); flip(a, 52, 20, 56, 32, 44, 52);
            }
            if (!OwnSkin.drawn(a)) throw new IOException("empty");
            boolean thin = slim != null ? slim : !old && a[20 * 64 + 54] >>> 24 == 0 && a[31 * 64 + 55] >>> 24 == 0;
            OwnSkin.solid(a);
            return OwnSkin.pack(a, thin);
        } finally { MemoryUtil.memFree(raw); if (px != null) STBImage.stbi_image_free(px); }
    }
    /** A block of the sheet copied to another place, left and right changed about. */
    private static void flip(int[] a, int x0, int y0, int x1, int y1, int tx, int ty) { int w = x1 - x0; for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) a[(ty + y - y0) * 64 + tx + w - 1 - (x - x0)] = a[y * 64 + x]; }

    private OwnSkins() { }
}
