package com.monolith.fix;

import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.WeakHashMap;

/** Holds what falls. Main thread of the server only. */
public final class Net {
    private static final Map<Entity, Long> REST = new WeakHashMap<>();
    private static final long PAUSE = 10_000;
    private static int written;
    private Net() { }

    public static boolean resting(Entity e) { if (REST.isEmpty()) return false; Long till = REST.get(e); if (till == null) return false; if (System.currentTimeMillis() < till) return true; REST.remove(e); return false; }

    /** @return was it something the server can live with? A player's own trouble is not hidden, nor is a memory that has run out. */
    public static boolean caught(Entity e, Throwable t) {
        Throwable root = t; while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        if (e instanceof Player || !(e.level() instanceof ServerLevel) || root instanceof OutOfMemoryError || root instanceof ThreadDeath) return false;
        REST.put(e, System.currentTimeMillis() + PAUSE);
        System.err.println("[monolith_fix] " + e.getType() + " at " + e.blockPosition().toShortString() + " rests for " + PAUSE / 1000 + " s: " + root.getClass().getName() + ": " + root.getMessage());
        if (written++ < 20) try {
            CrashReport r = CrashReport.forThrowable(root, "Held by monolith_fix, the server went on"); CrashReportCategory c = r.addCategory("Entity being ticked"); e.fillCrashReportCategory(c);
            Path p = Path.of("crash-reports", "held-" + System.currentTimeMillis() + ".txt"); Files.createDirectories(p.getParent()); r.saveToFile(p, ReportType.CRASH);
        } catch (Throwable x) { System.err.println("[monolith_fix] not written down: " + x); }
        return true;
    }
}
