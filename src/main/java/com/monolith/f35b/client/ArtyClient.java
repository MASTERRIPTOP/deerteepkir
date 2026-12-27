package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.FleetTank;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.TankModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Fire missions of the howitzers: points on the map become a list of shots, the gun lays itself on each of them. */
public final class ArtyClient {
    public static final List<int[]> TARGETS = new ArrayList<>();
    /** x, z, guided, how many shells of the same burst are still to come. */
    private static final List<int[]> QUEUE = new ArrayList<>();
    private static FleetTank owner;

    private static FleetTank gun() { return TankClient.tank instanceof FleetTank f && f.kind().arty ? f : null; }
    public static boolean busy(TankEntity t) {
        if (!QUEUE.isEmpty() && (t != owner || t != TankClient.tank)) QUEUE.clear();
        return t == owner && !QUEUE.isEmpty();
    }
    public static int left() { return QUEUE.size(); }

    private static double distance(double x, double z, FleetTank t) { return Math.hypot(x + 0.5 - t.getX(), z + 0.5 - t.getZ()); }

    public static boolean add(int x, int z) {
        FleetTank t = gun();
        if (t == null || busy(t)) return false;
        double d = distance(x, z, t);
        if (d < FleetTank.NEAR || d > FleetTank.FAR) return false;
        if (TARGETS.size() >= 6) TARGETS.remove(0);
        TARGETS.add(new int[]{x, z});
        return true;
    }

    public static void fire(boolean burst) {
        FleetTank t = gun();
        if (t == null || TARGETS.isEmpty() || busy(t)) return;
        boolean guided = TankClient.shell() == ShellEntity.AP;
        int n = burst ? t.kind().burst : 1, have = guided ? t.ap : t.he;
        QUEUE.clear(); owner = t;
        for (int[] a : TARGETS) for (int i = 0; i < n && QUEUE.size() < have; i++) QUEUE.add(new int[]{a[0], a[1], guided ? 1 : 0, n - 1 - i});
    }

    /** Where the barrel has to point now. */
    static V3 lay(TankEntity t) {
        int[] a = QUEUE.get(0);
        double dx = a[0] + 0.5 - t.getX(), dz = a[1] + 0.5 - t.getZ(), d = Math.hypot(dx, dz), e = FleetTank.lift(d, a[3]);
        if (d < 2) { V3 b = com.monolith.f35b.physics.TankModel.bore(t.st); double h = Math.hypot(b.x, b.z); if (h < 0.05) { b = t.st.q.rot(new V3(0, 0, -1)); h = Math.max(1e-6, Math.hypot(b.x, b.z)); } dx = b.x / h; dz = b.z / h; d = 1; }      // its own place: the barrel only goes up
        return new V3(dx / d * Math.cos(e), Math.sin(e), dz / d * Math.cos(e)).mul(500);
    }

    /** Runs every tick of a mission; driving off or pulling the trigger ends it. */
    static void work(FleetTank t, boolean trigger) {
        if (t.in.drive != 0 || t.in.turn != 0) { QUEUE.clear(); return; }
        int[] a = QUEUE.get(0);
        if ((a[2] == 1 ? t.ap : t.he) <= 0) { QUEUE.clear(); return; }
        if (t.reload > 0 || t.st.vel.len() > 0.5 || TankModel.bore(t.st).dot(lay(t).norm()) < 0.99985) return;
        int wait = (int) Math.ceil(a[3] * t.spec().reload);
        double d = distance(a[0], a[1], t);
        ClientPlayNetworking.send(new ModNetwork.TruckOrder(t.getId(), a[2], new int[]{a[0], a[1], wait}));
        TankModel.fire(t.st);
        t.shots++;
        t.reload = t.fired();
        TruckClient.FLYING.add(new int[]{a[0], a[1], (int) (20 * (FleetTank.flight(d) + wait))});
        QUEUE.remove(0);
        if (QUEUE.isEmpty()) TARGETS.clear();
        t.level().playLocalSound(t.getX(), t.getY(), t.getZ(), MonolithF35B.SND_TANK_LOAD, net.minecraft.sounds.SoundSource.NEUTRAL, 0.7f, 0.9f, false);
    }

    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public net.minecraft.world.entity.Entity vehicle() { return gun(); }
        public V3 nose() { return TankModel.bore(gun().st); }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return FleetTank.NEAR; }
        public int max() { return FleetTank.FAR; }
        public boolean add(int x, int z) { return ArtyClient.add(x, z); }
        public void fire(boolean all) { ArtyClient.fire(all); }
        public boolean ready() { return gun() != null && !TARGETS.isEmpty() && !busy(gun()) && rounds() > 0 && gun().st.vel.len() < 0.5; }
        public boolean launching() { return busy(gun()); }
        public double reload() { return gun().reload; }
        private boolean guided() { return TankClient.shell() == ShellEntity.AP; }
        public Component ammo() { return Component.translatable("hud.monolith_f35b." + (guided() ? "arty_guided" : "arty_he"), rounds()); }
        public int rounds() { return guided() ? gun().ap : gun().he; }
        public void swap() { TankClient.cycle(); }
        public boolean single() { return false; }
        public String oneKey() { return "arty_one"; }
        public String allKey() { return "arty_all"; }
        public Component swapText() { return Component.translatable("hud.monolith_f35b.arty_swap"); }
    };
    private ArtyClient() { }
}
