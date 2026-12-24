package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.JetEntity;
import com.monolith.f35b.entity.MapFire;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** The map of whoever sits in something that shoots over the horizon: bombers, ships, rocket artillery. */
public final class MapClient {
    private static final List<int[]> TARGETS = new ArrayList<>();
    private static Entity last;

    static MapFire gun() {
        var p = Minecraft.getInstance().player;
        return p != null && p.getVehicle() instanceof MapFire m ? m : null;
    }

    public static void open(Minecraft mc) {
        if (gun() == null) return;
        if (last != gun()) { last = (Entity) gun(); TARGETS.clear(); }
        mc.setScreen(new FireMapScreen(BOARD));
    }

    private static void fire(boolean all) {
        MapFire g = gun();
        if (g == null || TARGETS.isEmpty() || !BOARD.ready()) return;
        int n = all ? Math.min(g.mapRounds(), 40) : 1;
        int[] xz = new int[n * 2];
        for (int i = 0; i < n; i++) { int[] t = TARGETS.get(i % TARGETS.size()); xz[i * 2] = t[0]; xz[i * 2 + 1] = t[1]; }
        ClientPlayNetworking.send(new ModNetwork.TruckOrder(((Entity) g).getId(), n, xz));
        if (g instanceof JetEntity j) JetArmsClient.doors(60 + n * j.arms()[Math.max(0, j.mapSlot())].pause());
        if (all) TARGETS.clear(); else TARGETS.remove(0);
        Entity e = (Entity) g;
        e.level().playLocalSound(e.getX(), e.getY(), e.getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.NEUTRAL, 0.7f, 0.9f, false);
    }

    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public Entity vehicle() { return (Entity) gun(); }
        public V3 nose() { return gun().mapNose(); }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return gun().mapMin(); }
        public int max() { return gun().mapMax(); }
        public boolean add(int x, int z) {
            Entity e = vehicle();
            double d = e == null ? -1 : Math.hypot(x - e.getX(), z - e.getZ());
            if (d < min() || d > max() || TARGETS.size() >= 40) return false;
            return TARGETS.add(new int[]{x, z});
        }
        public void fire(boolean all) { MapClient.fire(all); }
        public boolean ready() { return gun() != null && !TARGETS.isEmpty() && gun().mapReady() && gun().mapRounds() > 0 && gun().mapReload() <= 0; }
        public boolean launching() { return false; }
        public double reload() { return gun() == null ? 0 : gun().mapReload(); }
        public Component ammo() { return Component.translatable("hud.monolith_f35b." + gun().mapAmmo()).append(": " + gun().mapRounds()); }
        public int rounds() { return gun() == null ? 0 : gun().mapRounds(); }
        public void swap() { }
        public boolean single() { return false; }
        public Component swapText() { return ammo(); }
    };

    private MapClient() { }
}
