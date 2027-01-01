package com.monolith.f35b.client.mesh;

import com.monolith.f35b.guard.SealedTexture;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntityType;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

/**
 * Reads the large files of the machines beside the game.
 *
 * <p>A model, its picture and its cabin weigh some ten megabytes, and whoever came round a corner upon a column of them stood still for a second. Now a machine that comes
 * into the neighbourhood is read at once on another thread, and is there when it comes into view. What nobody has looked at for a while is put away again when there is too much
 * of it, and read anew when it is wanted: the arsenal does not fit into a telephone all at once.</p>
 */
public final class Aside {
    private Aside() { }

    /** Something large that was read aside, or can be put away again. */
    public interface Load {
        /** Puts up what has come, on the thread of the game. False: it is not here yet. */
        boolean take();
        /** How many bytes it holds now. */
        long weight();
        /** When somebody looked at it last, by the clock of this class. */
        int used();
        void drop();
    }
    /** A renderer that knows which files a machine needs. id: the name of its kind. */
    public interface Warm { void warm(String id); }
    /** Let the files of this kind come, somebody will look at it soon. */
    public static void warm(EntityType<?> t) {
        if (atOnce || t == null) return;
        EntityRenderState ask = new EntityRenderState(); ask.entityType = t;
        if (Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(ask) instanceof Warm w) w.warm(EntityType.getKey(t).getPath());
    }

    /** Everything on the spot, as it used to be: for whoever takes a picture a moment after he has put something there, and for measuring. */
    public static boolean atOnce;
    /** Ticks of this game since it was started. */
    public static int clock;
    /** How much may lie ready, in bytes: pictures in the memory of the card, models in that of the game. */
    public static long pictures = (phone() ? 400L : 1200L) << 20, models = Math.min(900L << 20, Runtime.getRuntime().maxMemory() / 5);
    /** Unused for so many ticks before it may go. */
    public static int idle = 400;

    private static boolean phone() { return String.valueOf(System.getProperty("os.version")).startsWith("Android"); }
    private static final AtomicInteger BUSY = new AtomicInteger();
    private static final ExecutorService HANDS = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors() > 3 ? 2 : 1, r -> { Thread t = new Thread(r, "Monolith reader"); t.setDaemon(true); t.setPriority(Thread.MIN_PRIORITY + 1); return t; });
    private static final List<Load> COMING = new ArrayList<>();
    private static final Set<Load> PICTURES = new LinkedHashSet<>(), MODELS = new LinkedHashSet<>();
    private static int news, gone, kind;
    private static boolean met;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { tick(); if (mc.level != null && !met) { met = true; ObjMesh.later("stores"); ObjMesh.later("sams"); com.monolith.f35b.client.cabin.CabinMesh.of("crew"); } });      // whoever fires first must not wait for the shell
        ClientEntityEvents.ENTITY_LOAD.register((e, level) -> { if (!atOnce && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(e) instanceof Warm w) w.warm(EntityType.getKey(e.getType()).getPath()); });
    }

    public static <T> CompletableFuture<T> read(Supplier<T> what) {
        BUSY.incrementAndGet();
        return CompletableFuture.supplyAsync(() -> { try { return what.get(); } finally { BUSY.decrementAndGet(); } }, HANDS);
    }
    /** For how long the game itself has stood still for reading, in nanoseconds: nothing but in those cases where it cannot wait. */
    public static long stood;
    public static <T> T here(Supplier<T> what) { long t = System.nanoTime(); try { return what.get(); } finally { if (Minecraft.getInstance().isSameThread()) stood += System.nanoTime() - t; } }
    /** Goes up whenever something has come: whoever keeps a picture of a machine draws it again then. */
    public static int news() { return news; }
    public static void came() { news++; }
    /** Is nothing being read, and everything that was read put up? */
    public static boolean quiet() { return BUSY.get() == 0 && COMING.isEmpty(); }
    /** How often something was put away. */
    public static int gone() { return gone; }

    /** A picture that waits to be sent to the card. */
    public static void expect(Load l) { if (!COMING.contains(l)) COMING.add(l); PICTURES.add(l); }
    public static void keep(Load model) { MODELS.add(model); }
    /** Let this picture come, somebody will look at it soon. */
    public static void touch(Identifier tex) { if (tex != null && tex.getPath().startsWith("guarded/") && Minecraft.getInstance().getTextureManager().getTexture(tex) instanceof SealedTexture t) t.ask(); }

    /** Changes when the pictures are wanted in another size. */
    public static int kind() { return kind; }
    public static boolean light() { return com.monolith.f35b.client.os.Os.set.pics == 1; }
    public static void resized() { kind++; }

    private static void tick() {
        clock++;
        for (int i = 0; i < COMING.size(); i++) if (COMING.get(i).take()) { COMING.remove(i); news++; break; }                      // one in a tick: its way to the card takes some milliseconds
        if (clock % 40 == 0) { thin(PICTURES, light() ? pictures / 2 : pictures, idle); thin(MODELS, models, idle * 3); com.monolith.f35b.client.cabin.CabinMesh.thin(phone() ? 14 : 40, idle); }
    }
    public static long weight(boolean models) { long all = 0; for (Load l : models ? MODELS : PICTURES) all += l.weight(); return all; }
    private static void thin(Collection<Load> of, long room, int idle) {
        long all = 0; for (Load l : of) all += l.weight();
        while (all > room) {
            Load old = null; for (Load l : of) if (l.weight() > 0 && clock - l.used() > idle && (old == null || l.used() < old.used())) old = l;
            if (old == null) return;
            all -= old.weight(); old.drop(); gone++;
        }
    }
}
