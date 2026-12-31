package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.ShipRenderer;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.LunEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.ShipEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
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
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

import static com.monolith.f35b.entity.ShipEntity.*;

/** The bridge of everything that floats. */
public final class ShipClient {
    /** What I may do aboard: steer, work the weapons. And the weapon I have picked. */
    public static boolean drives, guns;
    public static int pick;
    public static ShipEntity ship;
    public static Entity target;
    public static float lock;
    public static double range;
    public static Vec3 hitMark = Vec3.ZERO;
    private static Vec3 lookAt = Vec3.ZERO, spot;

    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, useWas, fireWas;
    private static int seated, exitHeld;
    private static final Set<Integer> SOUNDING = new HashSet<>();

    public static void init() {
        for (var t : MonolithF35B.SHIPS.values()) EntityRendererRegistry.register(t, ShipRenderer::new);
        ShipHud.register();
        DeckClient.init();
        ShipEntity.clientSail = ShipClient::sail;
        ShipEntity.clientEffects = ShipClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(ShipClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(ShipClient::sounds);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> ship != null && ship.spec().arms.length > 0);
        UseItemCallback.EVENT.register((p, w, h) -> aboard(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> aboard(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> aboard(p) ? InteractionResult.FAIL : InteractionResult.PASS);
    }
    /** Passengers of the small boats keep their hands free. */
    private static boolean aboard(Entity p) { return p.getVehicle() instanceof ShipEntity s && (s.getControllingPassenger() == p || s.spec().lever); }

    private static void tick(Minecraft mc) {
        ShipEntity t = mc.player != null && mc.player.getVehicle() instanceof ShipEntity k && (k.getControllingPassenger() == mc.player || k.seats().acts(Seats.GUNNER) == mc.player) ? k : null;
        boolean mine = t != null && t.getControllingPassenger() == mc.player, gun = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (t != ship || mine != drives || gun != guns) {
            if (ship != null) {
                ship.locallyControlled = false; ship.eye = 0;
                if (t != ship) ship.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            boolean fresh = t != ship, took = mine && (fresh || !drives);
            ship = t; target = null; lock = 0; drives = mine; guns = gun;
            if (t != null) {
                t.locallyControlled = mine; if (took) t.heard(); t.viewer = mc.player; fireWas = true; engine = t.st.engine > 0.5; pick = gun && !fresh ? t.arm() : 0;
                if (fresh) seated = exitHeld = 0;
                if (mine && gun) t.vis[ARM] = pick;
                mc.player.setYRot(t.st.q.mcYaw()); mc.player.setXRot(4);
            }
        }
        if (t == null) { ladder(mc); return; }
        if (mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        Ship.Spec k = t.spec();
        boolean hands = mc.screen == null;
        while (KeyBinds.ENGINE.consumeClick()) if (drives) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns && k.arms.length > 1) { pick = (pick + 1) % k.arms.length; if (drives) t.vis[ARM] = pick; target = null; lock = 0; sound(t, MonolithF35B.SND_SERVO, 0.4f, 1.3f); }
        while (KeyBinds.VTOL.consumeClick()) if (guns && hands && t.hasMap()) MapClient.open(mc);
        while (KeyBinds.GEAR.consumeClick()) if (drives && (k.type == Ship.CUSHION || k.net != null)) order(t, RAMP_KEY, -1, Vec3.ZERO);
        while (KeyBinds.LIMITER.consumeClick()) if (drives && guns(k)) { order(t, GUARD_KEY, -1, Vec3.ZERO); sound(t, MonolithF35B.SND_SERVO, 0.5f, 1.5f); }
        while (KeyBinds.YAW_RIGHT.consumeClick()) { target = null; lock = 0; }

        var c = t.in;
        boolean jam = Jam.on(t);
        if (drives) {
            c.throttle = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.climb = hands ? axis(KeyBinds.UP, KeyBinds.DOWN) : 0;
            c.brake = hands && KeyBinds.BRAKE.isDown();
            if (c.throttle != 0 && !engine && seated > 15) startStop(t, true);
            c.engineOn = engine && !jam;
        }

        boolean armed = guns && k.arms.length > 0, aim = hands && armed && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); } else o.setCameraType(before);
        }
        Sight.tick(aim);
        int seat = (k.bridge || !k.lever && k != Ship.RAPTOR) && o.getCameraType().isFirstPerson() && !aim ? 0 : 1;           // small boats: from the seat; ships with a bridge: from its wheel, through the glass; the sight looks from the top of the mast
        if (seat != t.eye) { t.eye = seat; if (seated > 12) Sight.keepOn(mc.player, lookAt, t.eyeAt()); }

        Ship.Arm a = !guns || k.arms.length == 0 ? null : k.arms[Math.min(pick, k.arms.length - 1)];
        if (a != null && a.what() == Ship.TORPEDO && !jam) seek(mc, t); else { target = null; lock = 0; }
        boolean trigger = hands && o.keyAttack.isDown() && seated > 10 && !jam && a != null;
        boolean fire = trigger && (a.what() == Ship.GUN || a.what() == Ship.SALVO || a.what() == Ship.WATER) && t.ammo[Math.min(pick, k.arms.length - 1)] > 0 && t.st.depth < 2;
        if (drives && guns) t.vis[GUNFIRE] = fire ? 1 : 0;
        if (guns && !drives) {                                              // my guns on somebody else's ship
            lay(t, mc.player, a);
            V3 d = t.aim;
            ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, t.getX() + d.x * 1000, t.getY() + d.y * 1000, t.getZ() + d.z * 1000, (jam ? 0 : Seats.LIVE) | (fire ? Seats.FIRE : 0) | pick << 8));
        }
        if (trigger && !fireWas) {
            if (a.what() == Ship.MAP) MapClient.open(mc);
            else if (a.what() == Ship.TORPEDO && t.arm() == pick && t.ammo[t.arm()] > 0) order(t, LAUNCH, target != null && lock >= 1 ? target.getId() : -1, target != null ? target.position() : lookAt);
        }
        fireWas = trigger;

        boolean slow = t.st.vel.len() < 3.5;
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
        else if (!drives) { if (exitHeld == 12 && seated > 30) ClientPlayNetworking.send(new ModNetwork.CrewSeat(t.getId(), -2)); }
        else if (exitHeld == (k.lever ? 12 : 3) && slow) { engine = false; ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), false)); }
    }

    static boolean guns(Ship.Spec k) { for (Ship.Turret t : k.turrets) if (t.guard()) return true; return false; }
    private static void startStop(ShipEntity t, boolean on) {
        if (on && !engine) sound(t, t.spec().type == Ship.CUSHION ? MonolithF35B.SND_START : MonolithF35B.SND_TANK_START, 1f, t.spec().lever ? 0.6f : 1.4f);
        engine = on;
    }
    private static void order(ShipEntity t, int what, int id, Vec3 p) { ClientPlayNetworking.send(new ModNetwork.LunOrder(t.getId(), what, id, p.x, p.y, p.z)); }

    /** A click anywhere on a long hull is a click on the ship. */
    private static void ladder(Minecraft mc) {
        boolean use = mc.options.keyUse.isDown(), edge = use && !useWas;
        useWas = use;
        if (!edge || HullClient.aim != null || mc.player == null || mc.level == null || mc.screen != null || mc.player.isPassenger()) return;
        if (mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        Vec3 eye = mc.player.getEyePosition(), to = eye.add(mc.player.getViewVector(1f).scale(7));
        if (com.monolith.f35b.entity.Matter.ray(mc.level, eye, to, null) != null) return;                  // the hull itself answers, see HullClient
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof ShipEntity t && t.distanceTo(mc.player) < 55 && t.traceHull(eye, to) >= 0) { order(t, BOARD, -1, Vec3.ZERO); return; }
    }

    // ------------------------------------------------------------------ torpedoes listen for hulls
    private static void seek(Minecraft mc, ShipEntity t) {
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        Entity best = null;
        double bc = Math.cos(Math.toRadians(Sight.zoomed ? 3 : 9));
        if (target != null && target.isAlive() && lock >= 1 && target.position().subtract(eye).normalize().dot(look) > Math.cos(Math.toRadians(16))) best = target;
        else for (Entity e : mc.level.entitiesForRendering()) {
            if (e == t || !e.isAlive() || !(e instanceof ShipEntity || e instanceof LunEntity || e instanceof MonolithVehicle && e.isInWater()) || e.isPassenger()) continue;
            Vec3 d = e.position().subtract(eye);
            double c = d.normalize().dot(look) + (e == target ? 0.0015 : 0);
            if (d.length() < 700 && c > bc) { bc = c; best = e; }
        }
        if (best != target) lock = 0;
        target = best;
        if (best == null) return;
        float was = lock;
        lock = Math.min(1, lock + 0.04f);
        if (lock >= 1 ? t.tickCount % 5 == 0 : (int) (was * 5) != (int) (lock * 5)) sound(t, MonolithF35B.SND_LOCK, 0.3f, lock >= 1 ? 1.1f : 0.7f);
    }

    // ------------------------------------------------------------------ sailing
    private static void sail(ShipEntity t) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        t.simulate();
        if (t.seats().remote(Seats.GUNNER) != null) t.crewInputs();          // somebody else lays the guns
        else lay(t, p, t.armed());
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.ShipState(t.getId(), t.getX(), t.getY(), t.getZ(), (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    /** What my eyes ask of the guns. */
    private static void lay(ShipEntity t, net.minecraft.world.entity.player.Player p, Ship.Arm a) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(500));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(2)), far, t);
        Vec3 at = h == null ? far : h.at();
        range = h == null ? -1 : at.distanceTo(eye);
        spot = h == null ? null : at;
        lookAt = at;
        if (a != null && a.turrets().length > 0) {
            int n = a.turrets()[0];
            for (int i : a.turrets()) if (t.bears(i, new V3(look.x, look.y, look.z))) { n = i; break; }
            V3 o = Ship.at(t.st, t.spec().turrets[n].at()), to = new V3(at.x, at.y, at.z), v = a.kind() == ShellEntity.THERMO ? V3.ZERO : t.st.vel;
            boolean wet = a.what() == Ship.WATER;
            double speed = wet ? com.monolith.f35b.entity.Works.JET * 1.2 : ShellEntity.SPEED[a.kind()], drop = 9.81 * (wet ? 1 : ShellEntity.DROP[a.kind()]), time = to.sub(o).len() / speed;
            V3 arc = Rig.arc(o, to.sub(v.mul(time)), speed, drop);
            t.aim = arc == null || h == null ? new V3(look.x, look.y, look.z) : arc.norm();
            V3 b = t.laid(n, t.aim);
            double x = Math.hypot(to.x - o.x, to.z - o.z), hz = Math.max(0.05, Math.hypot(b.x, b.z)) * speed; time = Math.min(20, x / hz);
            hitMark = new Vec3(o.x + (b.x * speed + v.x) * time, o.y + b.y * speed * time - drop / 2 * time * time, o.z + (b.z * speed + v.z) * time);
        } else t.aim = new V3(look.x, look.y, look.z);
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static final int[] FOAM = {0xFFFFFF, 0xF2F7FA, 0xDCE8EE, 0xC4D6DF};

    private static void add(Level l, ParticleOptions p, double x, double y, double z, double vx, double vy, double vz) {
        String few = Minecraft.getInstance().options.particles().get().name();
        if (few.equals("DECREASED") && l.getRandom().nextInt(2) != 0 || few.equals("MINIMAL") && l.getRandom().nextInt(5) != 0) return;
        l.addAlwaysVisibleParticle(p, true, x, y, z, vx, vy, vz);
    }
    private static void foam(Level l, V3 p, float size, double vx, double vy, double vz) {
        int k = l.getRandom().nextInt(8);
        if (k == 0) add(l, Fx.CAMPFIRE_COSY_SMOKE, p.x, p.y, p.z, vx * 0.5, 0.01 + vy * 0.3, vz * 0.5);
        else if (k < 4) add(l, size > 2 ? Fx.CLOUD : Fx.SPLASH, p.x, p.y, p.z, vx, vy, vz);
        else add(l, new DustParticleOptions(FOAM[l.getRandom().nextInt(4)], size), p.x, p.y, p.z, vx, vy, vz);
    }

    private static void effects(ShipEntity t) {
        Level l = t.level();
        var r = l.getRandom();
        float[] v = t.vis, w = t.visOld;
        Ship.Spec k = t.spec();
        t.spinOld = t.spin;
        t.spin += (k.type == Ship.CUSHION ? 0.9f * v[AIR] : 0) + 0.75f * v[THROTTLE] * v[ENGINE] + (k.type == Ship.CUSHION ? 0 : 0.05f * v[SPEED]);
        for (int i = 0; i < t.lids.length; i++) if (t.lids[i] > 0) t.lids[i] = Math.max(0, t.lids[i] - 0.012f);
        V3 f = t.st.q.forward(), s = t.st.q.right();
        if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
            int n = Math.round(v[SILO]);
            if (n >= 0 && v[SILO] != w[SILO] || n >= 0 && v[AMMO + Math.max(0, mapSlot(k))] != w[AMMO + Math.max(0, mapSlot(k))]) { if (n < t.lids.length) t.lids[n] = 1.4f; }
            else if (v[GUNFIRE] > 0.5f) {
                Ship.Arm a = t.armed();
                if (a != null && a.turrets().length > 0) {
                    V3 m = t.muzzle(a.turrets()[0], t.aim), b = t.laid(a.turrets()[0], t.aim);
                    boolean big = a.what() == Ship.GUN;
                    l.playLocalSound(m.x, m.y, m.z, big ? MonolithF35B.SND_TANK_SHOT : MonolithF35B.SND_ROCKET, SoundSource.NEUTRAL, big ? 0.7f : 1f, big ? 1.55f + r.nextFloat() * 0.06f : 0.8f, false);
                    for (int i = 0; i < 16; i++) { double q = 0.1 + r.nextDouble() * 0.6; l.addAlwaysVisibleParticle(i % 2 == 0 ? Fx.FLAME : Fx.SMOKE, true, m.x, m.y, m.z, b.x * q + r.nextGaussian() * 0.04, b.y * q + r.nextGaussian() * 0.04, b.z * q + r.nextGaussian() * 0.04); }
                }
            }
        }
        if (v[GUNFIRE] > 0.5f && t.armed() != null && t.armed().what() == Ship.WATER) {
            if (t.tickCount % 12 == 0) sound(t, MonolithF35B.SND_JET_WATER, 1f, 0.85f + r.nextFloat() * 0.1f);
            for (int n : t.armed().turrets()) if (t.bears(n, t.aim)) {
                V3 m = t.muzzle(n, t.aim), g = t.laid(n, t.aim).mul(com.monolith.f35b.entity.Works.JET * 1.2 / 20);
                for (int i = 0; i < 9; i++) { double q = r.nextDouble(); l.addAlwaysVisibleParticle(Fx.DROP, true, m.x + g.x * q, m.y + g.y * q, m.z + g.z * q, g.x + r.nextGaussian() * 0.02, g.y + r.nextGaussian() * 0.02, g.z + r.nextGaussian() * 0.02); }
            }
        }
        else if (v[GUNFIRE] > 0.5f && t.armed() != null && t.armed().pause() <= 2) for (int n : t.armed().turrets()) if (t.bears(n, t.aim)) {
            V3 m = t.muzzle(n, t.aim);
            if (t.tickCount % 2 == 0) l.playLocalSound(m.x, m.y, m.z, k.lever ? MonolithF35B.SND_HELI_CANNON : MonolithF35B.SND_HMG, SoundSource.NEUTRAL, 0.9f, 1.05f + r.nextFloat() * 0.08f, false);
            l.addAlwaysVisibleParticle(Fx.FLAME, m.x, m.y, m.z, 0, 0, 0);
        }
        if (v[ENGINE] > 0.3f && k.type != Ship.SUB && r.nextInt(k.lever ? 2 : 4) == 0) {
            V3 p = Ship.at(t.st, k.smoke != null ? new V3(k.smoke.x + r.nextGaussian() * 0.3, k.smoke.y, k.smoke.z) : k == Ship.KARAKURT ? new V3(r.nextGaussian() * 0.6, 13, 6) : k == Ship.ZUBR ? new V3((r.nextInt(3) - 1) * 7.4, 13, 18) : new V3(0, 0.3, k.tail));
            add(l, Fx.SMOKE, p.x, p.y, p.z, 0, 0.03, 0);
        }
        double speed = v[SPEED], q = Math.min(1.2, Math.abs(speed) / k.vMax);
        boolean wet = t.water(t.getX(), t.getZ());
        double top = t.surface(t.getX(), t.getZ()) + 0.12;
        if (k.type == Ship.CUSHION) {                                         // it stands in its own cloud, of water or of dust
            double blow = v[AIR] * (0.35 + 0.65 * q);
            for (int i = 0; i < 46 * blow; i++) {
                double u = r.nextDouble() * 2 - 1, side = r.nextBoolean() ? 1 : -1; boolean end = r.nextInt(4) == 0;
                double x = end ? u * k.half : side * k.half, z = end ? (r.nextBoolean() ? k.nose : k.tail) : k.nose + (u + 1) / 2 * k.length();
                V3 p = Ship.at(t.st, new V3(x, 0.2, z)); double out = 0.15 + r.nextDouble() * 0.35, ox = (s.x * x - f.x * z) / 30, oz = (s.z * x - f.z * z) / 30;
                double g = t.surface(p.x, p.z) + 0.1;
                if (t.water(p.x, p.z)) foam(l, new V3(p.x, g, p.z), 4f, ox * out * 2, 0.06 + r.nextDouble() * 0.24, oz * out * 2);
                else if (i % 2 == 0) add(l, i % 4 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.POOF, p.x, g, p.z, ox * out * 2, 0.03 + r.nextDouble() * 0.08, oz * out * 2);
            }
            return;
        }
        if (!wet || v[DEPTH] > 3) { if (wet && v[DEPTH] > 3 && r.nextInt(3) == 0) { V3 p = Ship.at(t.st, new V3(0, 0, k.tail)); add(l, Fx.BUBBLE_POP, p.x, p.y, p.z, 0, 0.1, 0); } return; }
        int n = (int) ((k.lever ? Math.max(24, Math.min(80, k.length() * 0.55)) : k == Ship.RAPTOR ? 26 : 14) * q);
        float size = k.lever ? 4f : k == Ship.RAPTOR ? 2.6f : 1.6f;
        for (int i = 0; i < n; i++) {                                          // the moustache at the bow, then the wake
            double side = r.nextBoolean() ? 1 : -1, u = r.nextDouble();
            if (i % 2 == 0) {
                double z = k.nose * (k.plane > 0 && q > 0.4 ? 0.25 : 0.9) + u * k.length() * 0.25;
                V3 p = Ship.at(t.st, new V3(side * k.half * (0.25 + 0.7 * u), 0, z));
                double out = side * (0.08 + r.nextDouble() * 0.30) * (0.4 + q);
                foam(l, new V3(p.x, top, p.z), size, s.x * out, (0.05 + r.nextDouble() * 0.20) * q * (k.lever ? 1.2 : 1), s.z * out);
            } else {
                V3 p = Ship.at(t.st, new V3((r.nextDouble() * 2 - 1) * k.half * 0.8, 0, k.tail + r.nextDouble() * 2));
                foam(l, new V3(p.x, top, p.z), size, -f.x * 0.05 + r.nextGaussian() * 0.03, 0.02 + r.nextDouble() * 0.06, -f.z * 0.05 + r.nextGaussian() * 0.03);
            }
        }
        if (k == Ship.JETSKI && v[THROTTLE] > 0.1f && v[ENGINE] > 0.8f) for (int i = 0; i < 6 * q + 2; i++) {             // the jet behind it
            V3 p = Ship.at(t.st, new V3(0, 0.1, 1.9));
            foam(l, p, 1.6f, -f.x * (0.2 + r.nextDouble() * 0.4) + r.nextGaussian() * 0.04, 0.12 + 0.25 * r.nextDouble() * q, -f.z * (0.2 + r.nextDouble() * 0.4) + r.nextGaussian() * 0.04);
        }
    }
    private static int mapSlot(Ship.Spec k) { for (int i = 0; i < k.arms.length; i++) if (k.arms[i].what() == Ship.MAP) return i; return -1; }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) { SOUNDING.clear(); return; }
        SOUNDING.removeIf(id -> !(mc.level.getEntity(id) instanceof ShipEntity));
        for (Entity e : mc.level.entitiesForRendering())
            if (e instanceof ShipEntity t && SOUNDING.add(t.getId())) for (boolean water : new boolean[]{false, true}) com.monolith.f35b.client.sound.Hum.start(new ShipSound(t, water));
    }

    private static void sound(ShipEntity t, SoundEvent e, float vol, float pitch) { t.level().playLocalSound(t.getX(), t.getY() + 3, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false); }
    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }

    private ShipClient() { }
}
