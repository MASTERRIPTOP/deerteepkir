package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.TruckRenderer;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.TruckEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.TruckModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import com.monolith.f35b.Fx;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.monolith.f35b.entity.TruckEntity.*;

/** Driving the HIMARS and running its fire missions. */
public final class TruckClient {
    /** What I may do in it: move it, work the launcher. */
    public static boolean drives, guns;
    public static TruckEntity truck;
    /** Fire mission: block x and z. Survives leaving the seat. */
    public static final List<int[]> TARGETS = new ArrayList<>();
    /** Rockets in the air that this player sent: x, z, ticks to impact. */
    public static final List<int[]> FLYING = new ArrayList<>();
    public static double range;
    public static Vec3 lookAt = Vec3.ZERO;

    private static final List<int[]> ordered = new ArrayList<>();
    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, leaving, attackWas, fireWas;
    private static int seated, exitHeld, fireHeld, shotsSeen;
    private static final Set<Integer> SOUNDING = new HashSet<>();

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.HIMARS, TruckRenderer::new);
        TruckHud.register();
        BlastClient.init();
        TruckEntity.clientDrive = TruckClient::drive;
        TruckEntity.clientEffects = TruckClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(TruckClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TruckClient::sounds);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> truck != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof TruckEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof TruckEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof TruckEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void tick(Minecraft mc) {
        FLYING.removeIf(f -> --f[2] < -10);
        TruckEntity t = mc.player != null && mc.player.getVehicle() instanceof TruckEntity k && (k.getControllingPassenger() == mc.player || k.seats().acts(Seats.GUNNER) == mc.player) ? k : null;
        boolean mine = t != null && t.getControllingPassenger() == mc.player, gun = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (t != truck || mine != drives || gun != guns) {
            if (truck != null) {
                truck.locallyControlled = false;
                truck.eye = 0;
                if (t != truck) truck.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            boolean took = mine && (t != truck || !drives);
            truck = t; drives = mine; guns = gun;
            if (t == null) return;
            t.locallyControlled = mine; if (took) t.heard(); t.viewer = mc.player; t.in.target = null;
            seated = exitHeld = fireHeld = 0; leaving = false; engine = t.st.engine > 0.5; shotsSeen = t.shots;
            ordered.clear();
            mc.player.setYRot(t.st.q.mcYaw());
            mc.player.setXRot(6);
        }
        if (t == null || mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null;
        while (KeyBinds.ENGINE.consumeClick()) if (drives) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns) swapPod();
        while (KeyBinds.VTOL.consumeClick()) if (guns && hands) mc.setScreen(new FireMapScreen(BOARD));
        while (KeyBinds.YAW_RIGHT.consumeClick()) if (guns) TARGETS.clear();

        var c = t.in;
        boolean jam = Jam.on(t);
        if (drives) {
            c.drive = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.brake = hands && o.keyJump.isDown();
            t.solid().press = c.brake;
            if (c.drive != 0 && !engine && seated > 15) startStop(t, true);
            if (jam) { c.drive = c.turn = 0; }
            c.engineOn = engine && !jam;
        }
        // the launcher works while the truck stands; touching the pedals stows it
        boolean busy = !ordered.isEmpty();
        if (guns) {
            if (!TARGETS.isEmpty() && (!drives || c.drive == 0) && t.st.vel.len() < 0.6 || busy && c.target != null) {
                if (!TARGETS.isEmpty()) {
                    int[] a = TARGETS.get(0);
                    c.target = new V3(a[0] + 0.5 - t.getX(), 0, a[1] + 0.5 - t.getZ());
                }
            } else c.target = null;
            if (!drives) {                                                  // my launcher on somebody else's wheels
                view(t);
                V3 to = jam ? null : c.target;
                ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, t.getX() + (to == null ? 0 : to.x), t.getY(), t.getZ() + (to == null ? 0 : to.z), Seats.LIVE | (to != null ? Seats.SECOND : 0)));
            }
        }

        boolean aim = guns && hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); }
            else o.setCameraType(before);
        }
        Sight.tick(aim);
        int seat = aim ? 2 : o.getCameraType().isFirstPerson() ? 0 : 1;
        if (seat != t.eye) { t.eye = seat; if (seated > 12) Sight.keepOn(mc.player, lookAt, t.eyeAt()); }

        boolean click = guns && hands && o.keyAttack.isDown();
        if (click && !attackWas && seated > 10 && range > 0) addTarget((int) Math.floor(lookAt.x), (int) Math.floor(lookAt.z));
        attackWas = click;

        while (KeyBinds.BRAKE.consumeClick()) { }
        boolean fire = guns && hands && KeyBinds.BRAKE.isDown();              // tap: one rocket per target; hold: the whole pod
        if (fire) { if (++fireHeld == 14) fire(6); }
        else { if (fireWas && fireHeld < 14) fire(TARGETS.size()); fireHeld = 0; }
        fireWas = fire;

        while (shotsSeen < t.shots) {
            shotsSeen++;
            if (ordered.isEmpty()) continue;
            int[] a = ordered.remove(0);
            FLYING.add(new int[]{a[0], a[1], (int) (20 * flightTime(Math.hypot(a[0] - t.getX(), a[1] - t.getZ()), t.kind))});
            if (ordered.isEmpty()) TARGETS.clear();
        }
        if (busy && t.ammo == 0) { ordered.clear(); TARGETS.clear(); }

        boolean stopped = t.st.vel.len() < 0.8;
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (drives) {
            if (o.keyShift.isDown() && stopped && seated > 30) { leaving = true; engine = false; }
            if (!stopped) leaving = false;
            t.hatchWanted = leaving || seated < 14;
            if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
            else if (leaving && t.hatch > 0.92) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), false));
        } else if (seated > 30) {
            if (exitHeld == 12) ClientPlayNetworking.send(new ModNetwork.CrewSeat(t.getId(), -2));
            else if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
        }
    }

    public static double distance(int x, int z) { return truck == null ? 0 : Math.hypot(x + 0.5 - truck.getX(), z + 0.5 - truck.getZ()); }

    public static boolean addTarget(int x, int z) {
        if (truck == null || !ordered.isEmpty()) return false;
        double d = distance(x, z);
        if (d < MIN_RANGE || d > MAX_RANGE[truck.kind]) { sound(truck, MonolithF35B.SND_SERVO, 0.4f, 0.6f); return false; }
        if (TARGETS.size() >= 6) TARGETS.remove(0);
        TARGETS.add(new int[]{x, z});
        sound(truck, MonolithF35B.SND_SERVO, 0.4f, 1.8f);
        return true;
    }

    public static void swapPod() {
        if (truck != null && ordered.isEmpty()) ClientPlayNetworking.send(new ModNetwork.TruckOrder(truck.getId(), -1 - (1 - truck.kind), new int[0]));
    }

    public static boolean ready() { return truck != null && truck.st.aligned && truck.ammo > 0 && !TARGETS.isEmpty() && ordered.isEmpty(); }

    public static void fire(int rounds) {
        if (!ready() || rounds <= 0) return;
        int[] xz = new int[TARGETS.size() * 2];
        for (int i = 0; i < TARGETS.size(); i++) { xz[i * 2] = TARGETS.get(i)[0]; xz[i * 2 + 1] = TARGETS.get(i)[1]; }
        for (int i = 0; i < Math.min(rounds, truck.ammo); i++) ordered.add(TARGETS.get(i % TARGETS.size()));
        ClientPlayNetworking.send(new ModNetwork.TruckOrder(truck.getId(), rounds, xz));
    }

    /** What the fire control map needs to know. */
    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public net.minecraft.world.entity.Entity vehicle() { return truck; }
        public V3 nose() { return truck.st.q.forward(); }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return MIN_RANGE; }
        public int max() { return MAX_RANGE[truck.kind]; }
        public boolean add(int x, int z) { return addTarget(x, z); }
        public void fire(boolean all) { TruckClient.fire(all ? 6 : TARGETS.size()); }
        public boolean ready() { return TruckClient.ready(); }
        public boolean launching() { return TruckClient.launching(); }
        public double reload() { return truck.reload; }
        public net.minecraft.network.chat.Component ammo() { return net.minecraft.network.chat.Component.translatable("hud.monolith_f35b." + (truck.kind == 0 ? "gmlrs" : "atacms"), truck.ammo); }
        public int rounds() { return truck.ammo; }
        public void swap() { swapPod(); }
        public boolean single() { return false; }
    };

    private static void startStop(TruckEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_TANK_START, 0.7f, 1.25f);
        engine = on;
    }

    private static void drive(TruckEntity t) {
        if (Minecraft.getInstance().player == null) return;
        if (t.seats().remote(Seats.GUNNER) != null) t.crewInputs();          // somebody else works the launcher
        t.simulate();
        view(t);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.TruckState(t.getId(), t.getX(), t.getY(), t.getZ(),
                (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    /** What is under my crosshair. */
    private static void view(TruckEntity t) {
        var p = Minecraft.getInstance().player;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(500));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(3)), far, t);
        lookAt = h == null ? far : h.at();
        range = h == null ? -1 : lookAt.distanceTo(eye);
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(TruckEntity t) {
        var level = t.level();
        var r = level.getRandom();
        float[] v = t.vis, w = t.visOld;
        if (t.tickCount > 10 && v[SHOTS] > w[SHOTS]) {
            V3 b = TruckModel.podDir(t.st), m = t.tubeMouth(Math.max(0, POD[t.kind] - t.ammo - 1)), e = TruckModel.onPod(t.st, 0, TruckModel.POD_Y, TruckModel.POD_BACK + 0.2);
            boolean big = t.kind == ATACMS;
            TruckModel.kick(t.st, big ? 26e3 : 13e3);
            sound(t, MonolithF35B.SND_LAUNCH, 1f, big ? 0.72f : 0.95f + r.nextFloat() * 0.1f);
            for (int i = 0; i < (big ? 160 : 90); i++) {                  // exhaust hits the ground and rolls outwards
                double s = 0.4 + r.nextDouble() * (big ? 2.2 : 1.5), q = 0.16;
                double x = -b.x * s + r.nextGaussian() * q, y = -b.y * s + r.nextGaussian() * q, z = -b.z * s + r.nextGaussian() * q;
                level.addAlwaysVisibleParticle(i % 5 == 0 ? Fx.FLAME : i % 5 < 3 ? Fx.CLOUD : Fx.CAMPFIRE_COSY_SMOKE, true, e.x, e.y, e.z, x * 0.7, y * 0.7, z * 0.7);
                double a = r.nextDouble() * Math.PI * 2, d = 0.3 + r.nextDouble() * 0.6;
                if (i % 2 == 0) level.addAlwaysVisibleParticle(Fx.POOF, true, e.x - b.x * 1.5, t.getY() - 1.1, e.z - b.z * 1.5, Math.cos(a) * d - b.x * 0.3, 0.05, Math.sin(a) * d - b.z * 0.3);
            }
            for (int i = 0; i < 26; i++) level.addAlwaysVisibleParticle(Fx.FLAME, true, m.x, m.y, m.z, b.x * 0.5 + r.nextGaussian() * 0.12, b.y * 0.5 + r.nextGaussian() * 0.12, b.z * 0.5 + r.nextGaussian() * 0.12);
            var p = Minecraft.getInstance().player;
            if (p != null) BlastClient.shake = Math.max(BlastClient.shake, (float) ((big ? 2.2 : 1.0) * Math.exp(-p.distanceTo(t) / 25)));
        }
        float rpm = v[RPM];
        if (v[ENGINE] > 0.02f && r.nextFloat() < 0.12f + (rpm - w[RPM] > 0.01f ? 0.8f : 0) + rpm * 0.2f) {
            V3 e = t.at(new V3(1.05, 3.12, -1.18));
            level.addParticle(rpm - w[RPM] > 0.01f ? Fx.LARGE_SMOKE : Fx.SMOKE, e.x, e.y, e.z, 0, 0.05, 0);
        }
        float s = Math.abs(v[SPEED]);
        if (s > 3) for (int k = 0; k < 2; k++) if (r.nextFloat() < s / 14f) {
            V3 g = t.at(new V3((k == 0 ? -1 : 1) * 1.0, 0.05, v[SPEED] > 0 ? 3.1 : -2.9)), back = t.st.q.forward().mul(v[SPEED] > 0 ? -0.06 : 0.06);
            var state = level.getBlockState(BlockPos.containing(g.x, g.y - 0.35, g.z));
            if (state.isAir()) continue;
            level.addParticle(new BlockParticleOption(Fx.BLOCK, state), g.x, g.y + 0.1, g.z, back.x * s, 0.15, back.z * s);
            if (r.nextInt(3) == 0) level.addParticle(Fx.POOF, g.x, g.y, g.z, back.x, 0.03, back.z);
        }
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) { SOUNDING.clear(); return; }
        SOUNDING.removeIf(id -> !(mc.level.getEntity(id) instanceof TruckEntity));
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
            if (e instanceof TruckEntity t && SOUNDING.add(t.getId())) for (boolean servo : new boolean[]{false, true}) com.monolith.f35b.client.sound.Hum.start(new TruckSound(t, servo));
    }

    static void sound(TruckEntity t, SoundEvent e, float vol, float pitch) {
        t.level().playLocalSound(t.getX(), t.getY() + 1, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false);
    }

    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }
    public static boolean launching() { return !ordered.isEmpty(); }

    private TruckClient() { }
}
