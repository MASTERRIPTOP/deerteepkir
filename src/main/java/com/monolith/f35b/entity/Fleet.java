package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The server side of the terminal: which drones a player has, and what he wants of them. */
public final class Fleet {
    /** Orders. POLL only asks for the picture. */
    public static final int POLL = 0, ROUTE = 1, LOITER = 2, HOME = 3, CAMERA = 4, DESTROY = 5;
    /** Reach of the radio for drones waiting on the ground: from the hand, from the station with its mast. In the air they hear it anywhere. */
    public static final int HAND = 96, STATION = 256, MOST = 40;
    private static final Set<DroneEntity> ALL = new LinkedHashSet<>();

    static void see(DroneEntity d) { ALL.add(d); }
    static void forget() { ALL.clear(); }

    /** 0: no terminal at hand. */
    private static int reach(ServerPlayer p) {
        if (p.isPassenger() || !p.isAlive()) return 0;
        if (!p.level().getEntitiesOfClass(TerminalEntity.class, p.getBoundingBox().inflate(8)).isEmpty()) return STATION;
        return p.getMainHandItem().is(MonolithF35B.TERMINAL_ITEM) || p.getOffhandItem().is(MonolithF35B.TERMINAL_ITEM) ? HAND : 0;
    }

    private static List<DroneEntity> of(ServerPlayer p, int reach) {
        ALL.removeIf(DroneEntity::isRemoved);
        List<DroneEntity> l = new ArrayList<>();
        for (DroneEntity d : ALL) if (d.level() == p.level() && d.obeys(p) && (d.st.phase != DroneModel.RAIL || d.st.armed || d.distanceTo(p) <= reach)) l.add(d);
        l.sort(java.util.Comparator.comparingInt(DroneEntity::getId));
        return l.size() > MOST ? l.subList(0, MOST) : l;
    }

    public static void ask(ServerPlayer p, int what, int[] ids, int[] way) {
        int reach = reach(p);
        if (reach == 0 || way.length % 3 != 0) return;
        List<DroneEntity> mine = of(p, reach);
        for (int i = 2; i < way.length; i += 3) way[i] = Math.max(5, Math.min(400, way[i]));
        int n = 0;
        if (what != POLL) for (int id : ids) for (DroneEntity d : mine) if (d.getId() == id && !d.isRemoved() && order(p, d, what, way, n)) { n++; break; }
        if (what != CAMERA) picture(p, reach);
    }

    private static boolean order(ServerPlayer p, DroneEntity d, int what, int[] way, int n) {
        if (!d.getPassengers().isEmpty()) return false;                                     // somebody has the stick
        boolean air = d.flying(), ground = d.st.phase == DroneModel.RAIL;
        switch (what) {
            case ROUTE -> { if (d.spec.hunter() || way.length < 3 || !air && !ground) return false; d.send(p, way, n); }
            case LOITER -> {
                if (d.spec.hunter() || !air && (!ground || way.length < 3)) return false;
                d.ownedBy(p);
                d.program = new int[0];
                d.restart();
                if (way.length >= 3) { d.hold(way[way.length - 3] + 0.5, way[way.length - 2] + 0.5); d.cruise = way[way.length - 1] + n * 6; } else d.hold(d.getX(), d.getZ());
                d.go(n);
            }
            case HOME -> { if (!air || !d.spec.plane() && !d.spec.chute()) return false; d.comeBack(); }
            case CAMERA -> { if (n > 0 || !air && !ground) return false; d.ownedBy(p); Operators.take(p, d); }
            case DESTROY -> { if (!air) return false; d.breakUp((ServerLevel) d.level()); }
            default -> { return false; }
        }
        return true;
    }

    private static void picture(ServerPlayer p, int reach) {
        List<ModNetwork.Row> l = new ArrayList<>();
        for (DroneEntity d : of(p, reach)) {
            V3 v = d.st.dir;
            boolean gone = d.auto != DroneEntity.ROUTE;
            l.add(new ModNetwork.Row(d.getId(), DroneModel.index(d.spec), (float) d.getX(), (float) d.getY(), (float) d.getZ(), (float) Math.atan2(v.x, -v.z), (float) d.st.speed,
                    d.st.phase, d.waiting() || d.st.phase == DroneModel.RAIL && d.st.armed, d.auto, d.leg, d.arms, (float) (d.hp / d.spec.hp()),
                    d.auto == DroneEntity.LOITER ? new int[]{(int) Math.floor(d.ax), (int) Math.floor(d.az), (int) d.cruise} : gone ? new int[0] : d.program));
        }
        ServerPlayNetworking.send(p, new ModNetwork.FleetPicture(l));
    }

    private Fleet() { }
}
