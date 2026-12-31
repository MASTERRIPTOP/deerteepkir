package com.monolith.f35b.war;

import com.monolith.f35b.entity.WarlordEntity;
import com.monolith.f35b.os.OsServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The hours of the warlord: now and then he comes by himself, in the open, some hundreds of steps from somebody who plays. Everybody is told where, some minutes before; the
 * place is marked on every map. He himself is there only once somebody has come near, so there is never a bar of life without a man under it.
 */
public final class Boss {
    /** NONE: his hour has not come. TOLD: the place is known. THERE: he waits for somebody. MET: he is in the world. */
    public static final int NONE = 0, TOLD = 1, THERE = 2, MET = 3;
    private static final Random RND = new Random();
    private Boss() { }

    public static int stage() { return War.st.bossStage; }
    public static int[] at() { return new int[]{War.st.bossX, War.st.bossZ}; }
    private static ServerLevel level() { return War.server.overworld(); }
    private static List<ServerPlayer> about() { List<ServerPlayer> l = new ArrayList<>(); for (ServerPlayer p : War.players()) if (p.level() == level() && p.isAlive() && !p.isSpectator()) l.add(p); return l; }

    /** Once in a second. */
    static void second() {
        if (War.server == null || Conf.main.warlord_hours <= 0 && stage() == NONE) return; War.State s = War.st; long now = War.now();
        switch (s.bossStage) {
            case NONE -> { if (s.bossNext == 0) { s.bossNext = now + 40 * 60_000L; War.dirty = true; } if (now < s.bossNext) return; List<ServerPlayer> p = about(); if (p.isEmpty()) return; if (!tell(p.get(RND.nextInt(p.size())), Conf.main.warlord_warning_minutes)) { s.bossNext = now + 90_000L; War.dirty = true; } }
            case TOLD -> { if (now < s.bossTill) return; s.bossStage = THERE; s.bossTill = now + Math.max(5, Conf.main.warlord_stays_minutes) * 60_000L; War.dirty = true; all("☠ Военачальник на месте: " + s.bossX + " " + s.bossZ + ". Ждёт " + Math.max(5, Conf.main.warlord_stays_minutes) + " минут", 0xE8605A); }
            case THERE -> {
                if (now > s.bossTill) { all("Военачальник ушёл: никто не пришёл", 0xB0B4B8); over(); return; } ServerLevel l = level();
                for (ServerPlayer p : about()) if (Math.hypot(p.getX() - s.bossX, p.getZ() - s.bossZ) < 100 && l.isPositionEntityTicking(new BlockPos(s.bossX, p.getBlockY(), s.bossZ))) {
                    Vec3 v = WarlordEntity.ground(l, s.bossX, s.bossZ, 20); if (v == null) { all("Военачальник ушёл: там ему не встать", 0xB0B4B8); over(); return; }
                    WarlordEntity w = WarlordEntity.call(l, v); if (w == null) return; w.addTag(TAG); s.bossStage = MET; s.bossTill = now + 90 * 60_000L; War.dirty = true; return;
                }
            }
            default -> { if (now > s.bossTill) over(); }
        }
    }
    public static final String TAG = "ml_hour";
    /** He is dead, or he has gone: the clock starts again. */
    public static void over() { War.State s = War.st; s.bossStage = NONE; s.bossNext = War.now() + Math.max(6 * 60_000L, (long) (Conf.main.warlord_hours * 3_600_000L)); War.dirty = true; if (War.server != null) OsServer.beacon(null, 0, 0, 0, 0); }

    /** Finds him a place about this man and tells everybody. */
    public static boolean tell(ServerPlayer p, int minutes) {
        ServerLevel l = level(); if (p.level() != l) return false; int half = half(l); War.State s = War.st;
        for (int i = 0; i < 60; i++) {
            double a = RND.nextDouble() * Math.PI * 2, r = 170 + RND.nextDouble() * 200; int x = (int) Math.round(p.getX() + Math.cos(a) * r), z = (int) Math.round(p.getZ() + Math.sin(a) * r); if (half > 0 && Math.max(Math.abs(x), Math.abs(z)) > half - 80) continue;
            if (built(x, z) || !open(l, x, z)) continue;
            s.bossX = x; s.bossZ = z; s.bossStage = TOLD; s.bossTill = War.now() + Math.max(0, minutes) * 60_000L; War.dirty = true; String in = minutes <= 0 ? "сейчас" : "через " + minutes + " мин";
            all("☠ Военачальник придёт " + in + ": " + x + " " + z + ". Место отмечено на карте КПК, идите группой", 0xE8605A); War.log("Военачальник придёт " + in + ": " + x + " " + z, "The warlord comes " + (minutes <= 0 ? "now" : "in " + minutes + " min") + ": " + x + " " + z);
            for (ServerPlayer q : War.players()) War.card(q, "☠ ВОЕНАЧАЛЬНИК", "☠ THE WARLORD", "Придёт " + in + ": " + x + " " + z, "Comes " + (minutes <= 0 ? "now" : "in " + minutes + " min") + ": " + x + " " + z, 0xE8605A);
            OsServer.beacon("Военачальник", x, height(l, x, z), z, 0); return true;
        }
        return false;
    }
    private static void all(String s, int colour) { War.server.getPlayerList().broadcastSystemMessage(Component.literal(s).withColor(colour), false); }
    static int height(ServerLevel l, int x, int z) { return l.getChunkSource().getGenerator().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, l, l.getChunkSource().randomState()); }
    /** Dry and nearly level, as the land is made; what has been built there since is seen when he comes. */
    static boolean open(ServerLevel l, int x, int z) {
        var g = l.getChunkSource().getGenerator(); var r = l.getChunkSource().randomState(); int lo = 1 << 20, hi = -lo;
        for (int[] q : new int[][]{{0, 0}, {7, 0}, {-7, 0}, {0, 7}, {0, -7}}) { int a = g.getBaseHeight(x + q[0], z + q[1], Heightmap.Types.OCEAN_FLOOR_WG, l, r), b = g.getBaseHeight(x + q[0], z + q[1], Heightmap.Types.WORLD_SURFACE_WG, l, r); if (a != b) return false; lo = Math.min(lo, a); hi = Math.max(hi, a); }
        return hi - lo <= 4 && lo > l.getMinY() + 1;
    }
    /** How far it is from the middle of a looped map to its edge; 0 for a world without one. */
    /** The bottom of the water and its surface, or twice the ground where there is none. */
    static int[] floors(ServerLevel l, int x, int z) { var g = l.getChunkSource().getGenerator(); var r = l.getChunkSource().randomState(); return new int[]{g.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, l, r), g.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, l, r)}; }
    static int half(ServerLevel l) { try { return l.getChunkSource().getGenerator().getClass().getName().equals("com.monolith.world.LoopGenerator") ? Class.forName("com.monolith.world.core.Geo").getField("HALF").getInt(null) : 0; } catch (ReflectiveOperationException e) { return 0; } }
    /** On the map of the world: is there a town, a base or a road's end about it? He keeps to the open. */
    static boolean built(int x, int z) {
        try {
            Object planet = Class.forName("com.monolith.world.core.Planet").getMethod("get").invoke(null), layout = planet.getClass().getField("layout").get(planet); var at = layout.getClass().getMethod("at", int.class, int.class);
            for (int[] q : new int[][]{{0, 0}, {60, 0}, {-60, 0}, {0, 60}, {0, -60}, {42, 42}, {-42, 42}, {42, -42}, {-42, -42}}) if (at.invoke(layout, x + q[0], z + q[1]) != null) return true; return false;
        } catch (ReflectiveOperationException | LinkageError e) { return false; }
    }
    static String status() {
        War.State s = War.st; if (Conf.main.warlord_hours <= 0) return "сам не приходит: warlord_hours 0 в server.json"; long now = War.now();
        return switch (s.bossStage) { case TOLD -> "придёт через " + Math.max(0, (s.bossTill - now) / 60_000) + " мин: " + s.bossX + " " + s.bossZ; case THERE -> "ждёт: " + s.bossX + " " + s.bossZ + ", ещё " + Math.max(0, (s.bossTill - now) / 60_000) + " мин"; case MET -> "в бою у " + s.bossX + " " + s.bossZ; default -> "придёт сам через " + Math.max(0, (s.bossNext - now) / 60_000) + " мин"; };
    }
}
