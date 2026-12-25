package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.HeliRenderer;
import com.monolith.f35b.entity.HeliEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.HeliModel;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

import static com.monolith.f35b.entity.HeliEntity.*;

/** Flying and fighting the helicopters. The nose follows the view, the keys move the machine in any direction. */
public final class HeliClient {
    public static HeliEntity heli;
    public static Vec3 hitMark = Vec3.ZERO;
    private static Vec3 lookAt = Vec3.ZERO;
    public static double range;
    public static boolean manual, inArc;
    /** What the seeker of the chosen missile looks at, and how far the lock has got, 0..1. */
    public static Entity target;
    public static float lock;
    /** A missile is coming this way. */
    public static boolean incoming;
    /** What the radar above the mast of the AH-64 sees. */
    public static final java.util.List<Entity> CONTACTS = new java.util.ArrayList<>();
    /** Burning flares everybody can see: place, velocity, age. */
    private static final java.util.List<double[]> FLARES_LIT = new java.util.ArrayList<>();
    private static Vec3 spot;

    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, leaving;
    private static int seated, exitHeld, weapon, wait;
    private static final Set<Integer> SOUNDING = new HashSet<>();

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.KA52, HeliRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.MI24, HeliRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.AH64, HeliRenderer::new);
        for (var t : MonolithF35B.HELIS.values()) EntityRendererRegistry.register(t, HeliRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.RAH66, HeliRenderer::new);
        HeliHud.register();
        HeliEntity.clientFly = HeliClient::fly;
        HeliEntity.clientEffects = HeliClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(HeliClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(HeliClient::sounds);
        ClientTickEvents.END_CLIENT_TICK.register(HeliClient::flares);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> heli != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof HeliEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof HeliEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof HeliEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    /** What I do in it: fly it, work its weapons, or both when I am alone. */
    public static boolean flies, guns;

    private static void tick(Minecraft mc) {
        HeliEntity t = mc.player != null && mc.player.getVehicle() instanceof HeliEntity k ? k : null;
        boolean f = t != null && t.getControllingPassenger() == mc.player, g = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (!f && !g) t = null;                                                    // in the cabin there is nothing to work
        if (t != heli || f != flies || g != guns) {
            boolean fresh = t != heli;
            if (heli != null) {
                heli.locallyControlled = false;
                heli.eye = 0; heli.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            heli = t; flies = f; guns = g;
            target = null; lock = 0; incoming = false; CONTACTS.clear();
            if (t == null) return;
            t.locallyControlled = f;
            t.viewer = mc.player;
            if (fresh) { seated = exitHeld = 0; manual = false; }
            wait = 0; leaving = false; engine = t.st.engine > 0.5; weapon = Math.max(0, Math.min(2, t.weapon));
            if (fresh) { mc.player.setYRot(t.st.q.mcYaw()); mc.player.setXRot(4); }
        }
        if (t == null || mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null;
        while (KeyBinds.ENGINE.consumeClick()) if (flies) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns && t.spec().max[1] + t.spec().max[2] > 0) { do weapon = (weapon + 1) % 3; while (t.spec().max[weapon] == 0); sound(t, MonolithF35B.SND_SERVO, 0.3f, 1.5f); }
        while (KeyBinds.VTOL.consumeClick()) if (flies && !t.st.onGround) manual = !manual;
        while (KeyBinds.BRAKE.consumeClick()) if (t.flares > 0) send(t, FLARE);
        while (KeyBinds.GEAR.consumeClick()) if (flies && t.spec().doors()) send(t, ORDER);
        if (t.st.onGround) manual = false;

        boolean jam = Jam.on(t);
        if (flies) {
            var c = t.in;
            c.fwd = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.side = hands ? axis(o.keyRight, o.keyLeft) : 0;
            c.up = hands ? axis(KeyBinds.UP, KeyBinds.DOWN) : 0;
            c.yaw = manual && hands ? axis(KeyBinds.YAW_LEFT, KeyBinds.YAW_RIGHT) : 0;
            c.manual = manual;
            if (c.up > 0 && !engine && seated > 15) startStop(t, true);
            if (jam) c.up = 0;
            c.engineOn = engine && !jam;
            // hold Alt to look around without turning the machine
            if (!KeyBinds.COAX.isDown()) c.heading = Math.PI - Math.toRadians(mc.player.getYRot());
            double agl = t.getY() - t.spec().cg - t.ground(t.getX(), t.getZ());
            c.gearUp = t.spec().retracts && agl > 12 && t.st.vel.len() > 10 || c.gearUp && agl > 7;
        }

        boolean aim = hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); }
            else o.setCameraType(before);
        }
        Sight.tick(aim);
        int seat = aim ? 2 : o.getCameraType().isFirstPerson() ? 0 : 1;
        if (seat != t.eye) { t.eye = seat; if (seated > 12) Sight.keepOn(mc.player, lookAt, flies ? t.eyeAt() : new V3(mc.player.getX(), mc.player.getEyeY(), mc.player.getZ())); }
        if (guns) { t.weapon = weapon; seek(mc, t, jam); } else { target = null; lock = 0; }
        if (t.tickCount % 3 == 0) watch(mc, t);
        if (incoming && t.tickCount % 5 == 0) sound(t, MonolithF35B.SND_LOCK, 0.7f, 1.7f);
        if (flies) t.bay = Math.max(0, Math.min(1, t.bay + (t.spec().bays && t.weapon > 0 && !t.st.onGround ? 0.09 : -0.07)));

        if (wait > 0) wait--;
        boolean trigger = guns && !jam && hands && o.keyAttack.isDown() && seated > 10 && t.ammo[weapon] > 0;
        if (flies && guns) t.vis[GUNFIRE] = trigger && weapon == 0 ? 1 : 0;
        if (trigger && weapon > 0 && wait == 0 && !t.st.onGround) {
            int kind = t.spec().kinds[weapon];
            boolean held = target != null && lock >= 1;
            if ((kind != ShellEntity.SAM || held) && (!t.spec().bays || t.bay > 0.95) && (kind != ShellEntity.JAVELIN || held || spot != null && target == null)) {
                wait = kind == ShellEntity.ROCKET ? 2 : kind == ShellEntity.ATGM ? 26 : 12;
                if (flies) t.shots++;
                Vec3 s = spot == null ? lookAt : spot;
                ClientPlayNetworking.send(new ModNetwork.HeliFire(t.getId(), weapon, held ? target.getId() : -1, s.x, s.y, s.z));
                if (held) lock = 0.4f;                                       // the next one has to look for itself
            }
        }
        if (guns && !flies) {                                                 // my sight in somebody else's machine: the server is told where it looks
            Vec3 at = sight(t, mc.player);
            ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, at.x, at.y, at.z,
                    Seats.LIVE | (trigger && weapon == 0 ? Seats.FIRE : 0) | (Sight.zoomed ? Seats.SIGHT : 0) | weapon << 8));
        }

        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (flies) {
            boolean stopped = t.st.onGround && t.st.vel.len() < 0.8;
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

    /** What is under the crosshair, and where the chosen weapon would land if it were let go now. */
    private static Vec3 sight(HeliEntity t, net.minecraft.world.entity.player.Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(400));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(t.eye == 0 ? 4 : 1)), far, t);
        Vec3 at = h == null ? far : h.at();
        range = h == null ? -1 : at.distanceTo(eye);
        lookAt = at;
        spot = h == null ? null : at;
        if (h != null && range < 15) at = eye.add(look.scale(15));
        HeliModel.Spec k = t.spec();
        boolean dumb = weapon < 2 && k.kinds[weapon] != ShellEntity.SAM;
        V3 o = weapon == 0 ? HeliModel.at(t.st, k.gun) : weapon == 1 ? HeliModel.at(t.st, 0, k.rockets[0].y, k.rockets[0].z) : t.sightOrigin();
        V3 d = new V3(at.x - o.x, at.y - o.y, at.z - o.z), dir = t.solve(at, weapon);
        double fall = !dumb ? 0 : weapon == 0 ? 1 : 0.35, time = d.len() / ShellEntity.SPEED[k.kinds[weapon]];
        double[] arc = weapon == 0 ? k.gunArc : k.podArc;
        V3 b = HeliModel.limited(t.st, dir, arc[0], arc[1], arc[2]);
        inArc = !dumb ? dir.dot(t.st.q.forward()) > 0.75 : b.dot(dir) > 0.9999;       // a missile turns onto the beam by itself
        V3 m = o.add((!dumb ? dir : b).mul(d.len()));
        if (dumb) m = m.add(t.st.vel.mul(time)).add(new V3(0, -0.5 * 9.81 * fall * time * time, 0));
        hitMark = k.water ? com.monolith.f35b.entity.Works.falls(t) : new Vec3(m.x, m.y, m.z);
        if (k.water) inArc = true;
        return at;
    }

    private static void send(HeliEntity t, int what) { ClientPlayNetworking.send(new ModNetwork.HeliFire(t.getId(), what, -1, 0, 0, 0)); }

    public static Vec3 middle(Entity e) { return e.position().add(0, e.getBbHeight() * (e instanceof MonolithVehicle ? 0.3 : 0.5), 0); }

    private static boolean suits(int kind, Entity e, HeliEntity t) {
        if (e == t || !e.isAlive() || e.getVehicle() instanceof MonolithVehicle || t.friend(e)) return false;
        if (kind == ShellEntity.SAM) return Sides.air(e) || e instanceof Enemy && !e.onGround() && e.getDeltaMovement().lengthSqr() + (e.getY() - t.ground(t.getX(), t.getZ())) > 6;
        return Sides.armour(e) || e instanceof Enemy;
    }

    /** The seeker takes whatever is nearest to the crosshair and holds it. */
    private static void seek(Minecraft mc, HeliEntity t, boolean jam) {
        int kind = t.spec().kinds[weapon];
        if (kind != ShellEntity.SAM && kind != ShellEntity.JAVELIN || jam) { target = null; lock = 0; return; }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getLookAngle();
        Entity best = null;
        double far = kind == ShellEntity.SAM ? 300 : 380, bc = Math.cos(Math.toRadians(Sight.zoomed ? 1.6 : 7));
        if (target != null && target.isAlive() && lock >= 1 && middle(target).subtract(eye).normalize().dot(look) > Math.cos(Math.toRadians(12)) && target.distanceTo(t) < far + 20) best = target;
        else for (Entity e : mc.level.entitiesForRendering()) {
            if (!suits(kind, e, t)) continue;
            Vec3 d = middle(e).subtract(eye);
            double c = d.normalize().dot(look) + (e == target ? 0.0015 : 0);
            if (d.length() < far && d.length() > 12 && c > bc && Posts.sees(mc.level, mc.player, eye, middle(e))) { bc = c; best = e; }
        }
        if (best != target) lock = 0;
        target = best;
        if (best == null) return;
        float before = lock;
        lock = Math.min(1, lock + (t.spec().longbow ? 0.075f : 0.055f));
        if (lock >= 1 ? t.tickCount % 4 == 0 : (int) (before * 5) != (int) (lock * 5)) sound(t, MonolithF35B.SND_LOCK, 0.3f, lock >= 1 ? 1.35f : 0.9f);
    }

    /** Missile warning, and the radar picture of the Longbow. */
    private static void watch(Minecraft mc, HeliEntity t) {
        incoming = false;
        CONTACTS.clear();
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof ShellEntity s && (ShellEntity.homing(s.kind()) || s.kind() == ShellEntity.JAVELIN)) {
                Vec3 to = t.position().subtract(e.position()), v = s.flight();
                double d = to.length();
                if (d < 260 && d > 6 && s.tickCount > 5 && to.scale(1 / d).dot(v.normalize()) > 0.955) incoming = true;
            } else if (t.spec().longbow && e != t && e instanceof MonolithVehicle && e.isAlive() && e.distanceTo(t) < 320 * (e instanceof HeliEntity h ? h.echo() : 1) && CONTACTS.size() < 32) CONTACTS.add(e);
        }
    }

    private static void startStop(HeliEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_HELI_START, 0.9f, 1f);
        engine = on;
    }

    private static void fly(HeliEntity t) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        t.simulate();
        if (guns) t.aim = t.solve(sight(t, p), weapon);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.HeliState(t.getId(), t.getX(), t.getY(), t.getZ(),
                (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(HeliEntity t) {
        var level = t.level();
        var r = level.getRandom();
        float[] v = t.vis, w = t.visOld;
        if (t.spec().water) {
            if (v[GUNFIRE] > 0.5f && v[N30] > 0) {                                                 // three tonnes in five seconds
                if (t.tickCount % 12 == 0) sound(t, MonolithF35B.SND_JET_WATER, 1f, 0.55f + r.nextFloat() * 0.06f);
                for (int i = 0; i < 34; i++) { V3 m = HeliModel.at(t.st, (r.nextDouble() - 0.5) * 1.3, 0.2, t.spec().gun.z + (r.nextDouble() - 0.5) * 2.2); double f = r.nextDouble();
                    level.addAlwaysVisibleParticle(Fx.DROP, true, m.x + t.st.vel.x * 0.05 * f, m.y - f * 0.5, m.z + t.st.vel.z * 0.05 * f, t.st.vel.x / 20 + r.nextGaussian() * 0.05, t.st.vel.y / 20 - 0.12 - r.nextDouble() * 0.2, t.st.vel.z / 20 + r.nextGaussian() * 0.05); }
            }
        } else if (v[GUNFIRE] > 0.5f && v[N30] > 0 && t.tickCount % t.spec().gunEvery == 0) {
            V3 m = t.muzzle();
            if (t.tickCount % 2 == 0) sound(t, MonolithF35B.SND_HELI_CANNON, 0.9f, (t.spec().gunEvery == 1 ? 1.12f : 0.96f) + r.nextFloat() * 0.08f);
            level.addAlwaysVisibleParticle(Fx.FLAME, m.x, m.y, m.z, t.st.vel.x / 20, t.st.vel.y / 20, t.st.vel.z / 20);
            level.addParticle(Fx.SMOKE, m.x, m.y, m.z, 0, 0.02, 0);
        }
        if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
            boolean atgm = v[WEAPON] > 1.5f || t.spec().kinds[1] == ShellEntity.SAM;
            V3[] rack = v[WEAPON] > 1.5f ? t.spec().missiles : t.spec().rockets;
            sound(t, atgm ? MonolithF35B.SND_ATGM : MonolithF35B.SND_ROCKET, 1f, 0.95f + r.nextFloat() * 0.1f);
            for (int side = -1; side <= 1; side += 2) {
                V3 m = HeliModel.at(t.st, side * rack[0].x, rack[0].y, rack[0].z + (atgm ? 1.7 : 2.1)), back = t.st.q.forward().mul(-0.35);
                for (int i = 0; i < 5; i++) level.addParticle(Fx.CLOUD, m.x, m.y, m.z, back.x + r.nextGaussian() * 0.05, r.nextGaussian() * 0.05, back.z + r.nextGaussian() * 0.05);
            }
        }
        if (t.tickCount > 20 && v[TOUCHES] != w[TOUCHES] && v[TOUCH_VS] > 0.3f)
            sound(t, v[TOUCH_VS] > 3 ? MonolithF35B.SND_TOUCH_HARD : MonolithF35B.SND_TOUCH, Math.min(1, 0.2f + v[TOUCH_VS] * 0.15f), 0.9f);
        // downwash: a ring of dust running outwards along the ground
        double gy = t.ground(t.getX(), t.getZ()), agl = t.getY() - t.spec().cg - gy, blow = v[ROTOR] * v[ROTOR] * (0.3 + v[COLL]) * (1 - agl / 16);
        if (blow > 0.08) for (int i = 0; i < 9 * blow; i++) {
            double a = r.nextDouble() * Math.PI * 2, d = 4.5 + r.nextDouble() * 4, s = 0.35 * blow + 0.1;
            double x = t.getX() + Math.cos(a) * d, z = t.getZ() + Math.sin(a) * d;
            BlockPos bp = BlockPos.containing(x, gy - 0.5, z);
            var state = level.getBlockState(bp);
            if (state.isAir()) continue;
            if (i % 3 == 0) level.addParticle(Fx.POOF, x, gy + 0.15, z, Math.cos(a) * s, 0.03, Math.sin(a) * s);
            else level.addParticle(new BlockParticleOption(Fx.BLOCK, state), x, gy + 0.1, z, Math.cos(a) * s * 3, 0.15, Math.sin(a) * s * 3);
        }
        if (v[DECOY] > w[DECOY] + 10 && t.tickCount > 5) {
            sound(t, MonolithF35B.SND_ROCKET, 0.5f, 1.8f);
            for (int i = 0; i < 12; i++) {                                   // two fans to the sides, falling behind
                double side = i % 2 == 0 ? 1 : -1, sp = 0.35 + 0.12 * (i / 2);
                V3 p = HeliModel.at(t.st, side * 0.7, 2, 2.6), u = t.st.vel.mul(0.05).add(t.st.q.rot(new V3(side * sp, 0.10 + r.nextDouble() * 0.12, 0.25)));
                FLARES_LIT.add(new double[]{p.x, p.y, p.z, u.x, u.y, u.z, -(i / 2) * 2});
            }
        }
    }

    private static void flares(Minecraft mc) {
        if (mc.level == null) { FLARES_LIT.clear(); return; }
        if (mc.isPaused()) return;
        FLARES_LIT.removeIf(f -> f[6] > 62);
        for (double[] f : FLARES_LIT) {
            if (f[6]++ < 0) continue;
            f[3] *= 0.95; f[5] *= 0.95; f[4] = f[4] * 0.96 - 0.016;
            for (int i = 0; i < 3; i++) f[i] += f[i + 3];
            mc.level.addAlwaysVisibleParticle(Fx.END_ROD, true, f[0], f[1], f[2], f[3] * 0.5, f[4] * 0.5, f[5] * 0.5);
            mc.level.addAlwaysVisibleParticle(Fx.FLAME, true, f[0], f[1], f[2], 0, 0, 0);
            if (((int) f[6]) % 2 == 0) mc.level.addAlwaysVisibleParticle(Fx.CLOUD, true, f[0], f[1], f[2], 0, 0.01, 0);
        }
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) { SOUNDING.clear(); return; }
        SOUNDING.removeIf(id -> !(mc.level.getEntity(id) instanceof HeliEntity));
        for (HeliEntity t : mc.level.getEntitiesOfClass(HeliEntity.class, mc.player.getBoundingBox().inflate(160)))
            if (SOUNDING.add(t.getId())) for (boolean turbine : new boolean[]{false, true}) mc.getSoundManager().play(new HeliSound(t, turbine));
    }

    private static void sound(HeliEntity t, SoundEvent e, float vol, float pitch) {
        t.level().playLocalSound(t.getX(), t.getY(), t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false);
    }

    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }
    public static int weapon() { return guns || heli == null ? weapon : Math.max(0, Math.min(2, heli.weapon)); }

    private HeliClient() { }
}
