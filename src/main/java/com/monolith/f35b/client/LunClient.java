package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.LunRenderer;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.EkranoModel;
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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import com.monolith.f35b.Fx;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.monolith.f35b.entity.LunEntity.*;

/** The bridge of the Lun: throttle and rudder like a ship, missiles and turrets by eye or by map. */
public final class LunClient {
    /** What I may do aboard: fly it, work the weapons. */
    public static boolean drives, guns;
    public static LunEntity ship;
    /** True: missiles, false: the turrets. */
    public static boolean moskit;
    public static Entity target;
    public static float lock;
    public static double range;
    public static Vec3 hitMark = Vec3.ZERO;
    private static Vec3 lookAt = Vec3.ZERO, spot;
    /** The point marked on the map, at most one. */
    public static final List<int[]> MARK = new ArrayList<>();

    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, useWas, fireWas;
    private static int seated, exitHeld;
    private static final Set<Integer> SOUNDING = new HashSet<>();

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.LUN, LunRenderer::new);
        LunHud.register();
        LunEntity.clientSail = LunClient::sail;
        LunEntity.clientEffects = LunClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(LunClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(LunClient::sounds);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> ship != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof LunEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof LunEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof LunEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void tick(Minecraft mc) {
        LunEntity t = mc.player != null && mc.player.getVehicle() instanceof LunEntity k && (k.getControllingPassenger() == mc.player || k.seats().acts(Seats.GUNNER) == mc.player) ? k : null;
        boolean mine = t != null && t.getControllingPassenger() == mc.player, gun = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (t != ship || mine != drives || gun != guns) {
            if (ship != null) {
                ship.locallyControlled = false; ship.eye = 0;
                if (t != ship) ship.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            boolean fresh = t != ship;
            ship = t; target = null; lock = 0; MARK.clear(); drives = mine; guns = gun;
            if (t != null) {
                t.locallyControlled = mine; t.viewer = mc.player; if (fresh) seated = exitHeld = 0; moskit = false; fireWas = true; engine = t.st.engine > 0.5;
                mc.player.setYRot(t.st.q.mcYaw()); mc.player.setXRot(3);
            }
        }
        if (t == null) { ladder(mc); return; }
        if (mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null;
        while (KeyBinds.ENGINE.consumeClick()) if (drives) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns) { moskit = !moskit; sound(t, MonolithF35B.SND_SERVO, 0.4f, 1.3f); }
        while (KeyBinds.VTOL.consumeClick()) if (guns && hands) { moskit = true; mc.setScreen(new FireMapScreen(BOARD)); }
        while (KeyBinds.YAW_RIGHT.consumeClick()) { MARK.clear(); target = null; lock = 0; }

        var c = t.in;
        boolean jam = Jam.on(t);
        if (drives) {
            c.throttle = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.climb = hands ? axis(KeyBinds.UP, KeyBinds.DOWN) : 0;
            c.brake = hands && KeyBinds.BRAKE.isDown();
            if (c.throttle > 0 && !engine && seated > 15) startStop(t, true);
            c.engineOn = engine && !jam;
        }

        boolean aim = guns && hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); } else o.setCameraType(before);
        }
        Sight.tick(aim);
        int seat = o.getCameraType().isFirstPerson() && !aim ? 0 : 1;        // the periscope looks out above the engines
        if (seat != t.eye) { t.eye = seat; if (seated > 12) Sight.keepOn(mc.player, lookAt, t.eyeAt()); }

        boolean trigger = guns && hands && o.keyAttack.isDown() && seated > 10 && !jam, fire = trigger && !moskit && t.shells > 0;
        if (guns) {
            seek(mc, t, jam);
            if (drives) t.vis[GUNFIRE] = fire ? 1 : 0;
            else {                                                          // my guns in somebody else's machine
                lay(t, mc.player);
                V3 d = t.aim;
                ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, t.getX() + d.x * 1000, t.getY() + d.y * 1000, t.getZ() + d.z * 1000, (jam ? 0 : Seats.LIVE) | (fire ? Seats.FIRE : 0)));
            }
            if (trigger && !fireWas && moskit) launch();
        }
        fireWas = trigger;
        if (drives) BlastClient.shake = Math.max(BlastClient.shake, (float) (0.10 * t.st.blow * t.st.throttle * t.st.engine));

        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
        else if (!drives) { if (exitHeld == 12 && seated > 30) ClientPlayNetworking.send(new ModNetwork.CrewSeat(t.getId(), -2)); }
        else if (exitHeld == 12 && t.st.vel.len() < 2.5) { engine = false; ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), false)); }
    }

    private static void startStop(LunEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_START, 1f, 0.6f);
        engine = on;
    }

    /** The hull is seventy metres long: a click anywhere on it is a click on the ship. */
    private static void ladder(Minecraft mc) {
        boolean use = mc.options.keyUse.isDown(), edge = use && !useWas;
        useWas = use;
        if (!edge || HullClient.aim != null || mc.player == null || mc.level == null || mc.screen != null || mc.player.isPassenger()) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        Vec3 eye = mc.player.getEyePosition(), to = eye.add(mc.player.getViewVector(1f).scale(7));
        if (com.monolith.f35b.entity.Matter.ray(mc.level, eye, to, null) != null) return;                  // the hull itself answers, see HullClient
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof LunEntity t && t.distanceTo(mc.player) < 60 && t.traceHull(eye, to) >= 0) { ClientPlayNetworking.send(new ModNetwork.LunOrder(t.getId(), BOARD_HAND, -1, 0, 0, 0)); return; }
    }
    private static final int BOARD_HAND = LunEntity.BOARD;

    // ------------------------------------------------------------------ missiles
    private static void seek(Minecraft mc, LunEntity t, boolean jam) {
        if (!moskit || jam) { target = null; lock = 0; return; }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        Entity best = null;
        double bc = Math.cos(Math.toRadians(Sight.zoomed ? 2 : 7));
        if (target != null && target.isAlive() && lock >= 1 && HeliClient.middle(target).subtract(eye).normalize().dot(look) > Math.cos(Math.toRadians(12))) best = target;
        else for (Entity e : mc.level.entitiesForRendering()) {
            if (e == t || !e.isAlive() || e.getVehicle() instanceof MonolithVehicle || !(Sides.armour(e) || e instanceof Enemy)) continue;
            Vec3 d = HeliClient.middle(e).subtract(eye);
            double c = d.normalize().dot(look) + (e == target ? 0.0015 : 0);
            if (d.length() < 420 && d.length() > MIN_RANGE && c > bc && Posts.sees(mc.level, mc.player, eye, HeliClient.middle(e))) { bc = c; best = e; }
        }
        if (best != target) lock = 0;
        target = best;
        if (best == null) return;
        float was = lock;
        lock = Math.min(1, lock + 0.06f);
        if (lock >= 1 ? t.tickCount % 4 == 0 : (int) (was * 5) != (int) (lock * 5)) sound(t, MonolithF35B.SND_LOCK, 0.3f, lock >= 1 ? 1.35f : 0.9f);
    }

    /** At the locked target, else at the point from the map, else at the spot under the crosshair. */
    private static void launch() {
        LunEntity t = ship;
        if (t == null || t.missiles <= 0) return;
        if (target != null && lock >= 1) order(target.getId(), target.position());
        else if (!MARK.isEmpty()) {
            int[] m = MARK.get(0);
            int y = t.level().hasChunk(m[0] >> 4, m[1] >> 4) ? t.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, m[0], m[1]) : 64;
            order(-1, new Vec3(m[0] + 0.5, y, m[1] + 0.5));
        } else if (spot != null) order(-1, spot);
    }
    private static void order(int id, Vec3 p) { ClientPlayNetworking.send(new ModNetwork.LunOrder(ship.getId(), LunEntity.LAUNCH, id, p.x, p.y, p.z)); }

    public static double distance(double x, double z) { return ship == null ? 0 : Math.hypot(x - ship.getX(), z - ship.getZ()); }
    public static boolean mark(int x, int z) {
        if (ship == null) return false;
        double d = distance(x + 0.5, z + 0.5);
        if (d < MIN_RANGE || d > MAX_RANGE) { sound(ship, MonolithF35B.SND_SERVO, 0.4f, 0.6f); return false; }
        MARK.clear(); MARK.add(new int[]{x, z});
        sound(ship, MonolithF35B.SND_SERVO, 0.4f, 1.8f);
        return true;
    }

    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public Entity vehicle() { return ship; }
        public V3 nose() { return ship.st.q.forward(); }
        public List<int[]> targets() { return MARK; }
        public int min() { return MIN_RANGE; }
        public int max() { return MAX_RANGE; }
        public boolean add(int x, int z) { return mark(x, z); }
        public void fire(boolean all) { launch(); }
        public boolean ready() { return ship != null && !MARK.isEmpty() && ship.missiles > 0; }
        public boolean launching() { return ship.lid > 0; }
        public double reload() { return 0; }
        public Component ammo() { return Component.translatable("hud.monolith_f35b.moskit", ship.missiles); }
        public int rounds() { return ship.missiles; }
        public void swap() { }
        public boolean single() { return true; }
        public String fireKey() { return "fire_moskit"; }
    };

    // ------------------------------------------------------------------ sailing
    private static void sail(LunEntity t) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        t.simulate();
        if (t.seats().remote(Seats.GUNNER) != null) t.crewInputs(); else lay(t, p);          // somebody else may lay the guns
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.LunState(t.getId(), t.getX(), t.getY(), t.getZ(), (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    /** What my eyes ask of the turrets. */
    private static void lay(LunEntity t, net.minecraft.world.entity.player.Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(450));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(2)), far, t);
        Vec3 at = h == null ? far : h.at();
        range = h == null ? -1 : at.distanceTo(eye);
        spot = h == null ? null : at;
        lookAt = at;
        int n = t.turret(new V3(look.x, look.y, look.z));
        V3 o = EkranoModel.at(t.st, TURRET[n]), d = new V3(at.x - o.x, at.y - o.y, at.z - o.z), v = t.st.vel.mul(EkranoModel.worldScale(t.st.vel.len()));
        double time = d.len() / ShellEntity.SPEED[ShellEntity.CANNON];
        t.aim = d.sub(v.mul(time)).add(new V3(0, 0.5 * 9.81 * time * time, 0)).norm();
        V3 b = t.laid(n, t.aim), m = o.add(b.mul(d.len())).add(v.mul(time)).add(new V3(0, -0.5 * 9.81 * time * time, 0));
        hitMark = new Vec3(m.x, m.y, m.z);
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static final int[] FOAM = {0xFFFFFF, 0xF2F7FA, 0xDCE8EE, 0xC4D6DF};

    private static void add(Level l, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        String few = Minecraft.getInstance().options.particles().get().name();
        if (few.equals("DECREASED") && l.getRandom().nextInt(2) != 0 || few.equals("MINIMAL") && l.getRandom().nextInt(5) != 0) return;
        l.addAlwaysVisibleParticle(p, true, x, y, z, vx, vy, vz);
    }
    private static void foam(Level l, V3 p, double vx, double vy, double vz) {
        int k = l.getRandom().nextInt(8);
        if (k == 0) add(l, Fx.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, vx * 0.6, 0.02 + vy * 0.35, vz * 0.6);          // the mist that stays behind
        else if (k < 4) add(l, Fx.CLOUD, p.x, p.y, p.z, vx, vy, vz);
        else add(l, new DustParticleOptions(FOAM[l.getRandom().nextInt(4)], 4f), p.x, p.y, p.z, vx, vy, vz);
    }

    private static void effects(LunEntity t) {
        Level l = t.level();
        var r = l.getRandom();
        float[] v = t.vis, w = t.visOld;
        V3 f = t.st.q.forward(), s = t.st.q.right();
        double speed = v[SPEED];
        if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
            sound(t, MonolithF35B.SND_MOSKIT, 1f, 0.97f + r.nextFloat() * 0.06f);
            V3 m = t.container(Math.max(0, Math.round(v[MISSILES])));
            for (int i = 0; i < 60; i++) add(l, i % 3 == 0 ? Fx.FLAME : Fx.CAMPFIRE_COSY_SMOKE, m.x + r.nextGaussian() * 0.7, m.y + r.nextGaussian() * 0.7, m.z + r.nextGaussian() * 0.7, f.x * 0.2 + r.nextGaussian() * 0.12, 0.05 + r.nextGaussian() * 0.10, f.z * 0.2 + r.nextGaussian() * 0.12);
            V3 a = EkranoModel.at(t.st, new V3(0, 9, -10 + 12.5 * (Math.round(v[MISSILES]) / 2) + 6));
            for (int i = 0; i < 40; i++) add(l, Fx.CAMPFIRE_COSY_SMOKE, a.x + r.nextGaussian(), a.y, a.z + r.nextGaussian(), -f.x * 0.3 + r.nextGaussian() * 0.15, 0.03 + r.nextDouble() * 0.12, -f.z * 0.3 + r.nextGaussian() * 0.15);
        }
        if (v[GUNFIRE] > 0.5f && v[SHELLS] > 0) {
            V3 m = t.muzzle(t.turret(t.aim));
            if (t.tickCount % 2 == 0) l.playLocalSound(m.x, m.y, m.z, MonolithF35B.SND_HELI_CANNON, SoundSource.NEUTRAL, 0.9f, 1.05f + r.nextFloat() * 0.08f, false);
            l.addAlwaysVisibleParticle(Fx.FLAME, m.x, m.y, m.z, 0, 0, 0);
        }
        V3 mid = EkranoModel.at(t.st, new V3(0, 0, 0));
        if (!t.water(t.getX(), t.getZ())) return;
        double top = t.surface(t.getX(), t.getZ()) + 0.15;
        // the jets hammer the water in front of the wing and drive it out to both sides
        double jet = v[BLOW] * v[THROTTLE] * v[ENGINE] * Math.exp(-Math.max(0, v[HEIGHT]) / 5);
        for (int i = 0; i < 52 * jet; i++) {
            double side = r.nextBoolean() ? 1 : -1, x = side * (4 + r.nextDouble() * 17), z = -10 + r.nextDouble() * 14;
            V3 p = EkranoModel.at(t.st, new V3(x, 0, z));
            double out = side * (0.15 + r.nextDouble() * 0.5), back = 0.2 + r.nextDouble() * 0.5;
            foam(l, new V3(p.x, top + r.nextDouble() * 0.8, p.z), s.x * out - f.x * back, 0.12 + r.nextDouble() * 0.34, s.z * out - f.z * back);
        }
        // the bow wave and the wake of the planing hull
        double wake = v[WET] > 0.01f ? Math.min(1.3, Math.abs(speed) / 22) : v[HEIGHT] < 5 && speed > 40 ? 0.35 : 0;
        for (int i = 0; i < 36 * wake; i++) {
            double side = r.nextBoolean() ? 1 : -1, z = -20 + r.nextDouble() * 50;
            V3 p = EkranoModel.at(t.st, new V3(side * (1.5 + r.nextDouble() * 1.6), 0, z));
            double out = side * (0.10 + r.nextDouble() * 0.34) * (0.5 + wake);
            foam(l, new V3(p.x, top, p.z), s.x * out, 0.05 + r.nextDouble() * 0.26 * wake, s.z * out);
        }
        for (int e = -1; e <= 1; e += 2) if (speed > 12 && v[HEIGHT] < 2.2) {           // floats at the wing tips
            V3 p = EkranoModel.at(t.st, new V3(e * 21, 0.8, 8));
            for (int i = 0; i < 3; i++) foam(l, new V3(p.x, top, p.z), s.x * e * 0.1, 0.10 + r.nextDouble() * 0.15, s.z * e * 0.1);
        }
        if (v[ENGINE] > 0.3f && t.tickCount % 2 == 0) for (int e = -1; e <= 1; e += 2) {
            V3 p = EkranoModel.at(t.st, new V3(e * (3.8 + r.nextInt(4) * 1.86), 9.6, -15.5));
            add(l, Fx.SMOKE, p.x, p.y, p.z, -f.x * 0.4, 0.01, -f.z * 0.4);
        }
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) { SOUNDING.clear(); return; }
        SOUNDING.removeIf(id -> !(mc.level.getEntity(id) instanceof LunEntity));
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof LunEntity t && SOUNDING.add(t.getId())) for (boolean water : new boolean[]{false, true}) mc.getSoundManager().play(new LunSound(t, water));
    }

    private static void sound(LunEntity t, SoundEvent e, float vol, float pitch) { t.level().playLocalSound(t.getX(), t.getY() + 5, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false); }
    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }

    private LunClient() { }
}
