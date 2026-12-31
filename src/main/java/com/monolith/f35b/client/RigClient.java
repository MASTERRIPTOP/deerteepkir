package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.MissileRenderer;
import com.monolith.f35b.client.mesh.RigRenderer;
import com.monolith.f35b.entity.MissileEntity;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.RigEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Rig;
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
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.entity.RigEntity.*;

/** Driving the big launchers: the Oreshnik's countdown, the Pantsir's radar, the TOS's ballistics. */
public final class RigClient {
    public static RigEntity rig;
    /** Oreshnik target: block x and z, at most one. */
    public static final List<int[]> TARGETS = new ArrayList<>();
    /** Oreshniks in the air that this player sent: x, z, ticks to impact. */
    public static final List<int[]> FLYING = new ArrayList<>();
    /** What the radar sees, and what it is locked on. */
    public static final List<Entity> CONTACTS = new ArrayList<>();
    public static Entity prey;
    public static int lock;
    public static final int LOCKED = 14;
    public static double range;
    public static boolean inReach;
    /** The S-400's own picture: id and place of everything in the air within 640 blocks, sent by the server. */
    public record Echo(int id, double x, double y, double z) { public Vec3 at() { return new Vec3(x, y, z); } }
    public static List<Echo> ECHOES = List.of();
    public static Echo echo;
    /** Snow on the scope: somebody jams this crew, 0..1. */
    public static float noise;
    /** S-400: the crew wants the containers up. */
    public static boolean deploy;
    public static Vec3 lookAt = Vec3.ZERO, boreHit = Vec3.ZERO;
    /** Last spot the TOS could reach: a salvo goes on into it when the wall under the crosshair is gone. */
    private static Vec3 spot;

    /** What I may do in it: move it, work the launcher. */
    public static boolean drives, guns;
    private static boolean raise, trigger;
    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, leaving, attackWas, fireWas, useWas;
    private static int seated, exitHeld, sent, afterShot, shotsSeen;

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.TOPOL, c -> new RigRenderer(c, Rig.TOPOL));
        EntityRendererRegistry.register(MonolithF35B.PANTSIR, c -> new RigRenderer(c, Rig.PANTSIR));
        EntityRendererRegistry.register(MonolithF35B.TOS, c -> new RigRenderer(c, Rig.TOS));
        EntityRendererRegistry.register(MonolithF35B.MISSILE, MissileRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.S400, c -> new RigRenderer(c, Rig.S400));
        EntityRendererRegistry.register(MonolithF35B.GEPARD, c -> new RigRenderer(c, Rig.GEPARD));
        EntityRendererRegistry.register(MonolithF35B.DOME, c -> new RigRenderer(c, Rig.DOME));
        EntityRendererRegistry.register(MonolithF35B.KRASUKHA, c -> new RigRenderer(c, Rig.KRASUKHA));
        EntityRendererRegistry.register(MonolithF35B.FUCHS, c -> new RigRenderer(c, Rig.FUCHS));
        for (Rig.Spec k : Rig.BONUS) EntityRendererRegistry.register(MonolithF35B.RIGS.get(k.id), c -> new RigRenderer(c, k));
        EntityRendererRegistry.register(MonolithF35B.BUKOVEL, com.monolith.f35b.client.mesh.BukovelRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Noise.TYPE, (p, ctx) -> { if (rig != null) noise = Math.max(noise, p.level()); else DroneClient.noise = Math.max(DroneClient.noise, p.level()); });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.RadarPicture.TYPE, (p, ctx) -> picture(p));
        RigHud.register();
        RigEntity.clientDrive = RigClient::drive;
        RigEntity.clientEffects = RigClient::effects;
        MissileEntity.clientEffects = RigClient::missile;
        ClientTickEvents.START_CLIENT_TICK.register(RigClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(RigClient::sounds);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> rig != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof RigEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof RigEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof RigEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void tick(Minecraft mc) {
        FLYING.removeIf(f -> --f[2] < -60);
        noise = noise < 0.03f ? 0 : noise * 0.94f;
        RigEntity t = mc.player != null && mc.player.getVehicle() instanceof RigEntity k && (k.getControllingPassenger() == mc.player || k.seats().acts(Seats.GUNNER) == mc.player) ? k : null;
        boolean mine = t != null && t.getControllingPassenger() == mc.player, gun = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (t != rig || mine != drives || gun != guns) {
            if (rig != null) {
                rig.locallyControlled = false;
                rig.eye = 0;
                if (t != rig) rig.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            boolean took = mine && (t != rig || !drives);
            rig = t; drives = mine; guns = gun; raise = trigger = false;
            prey = null; lock = 0; spot = null; TARGETS.clear(); CONTACTS.clear(); ECHOES = List.of(); echo = null;
            if (t != null) {
                t.locallyControlled = mine; if (took) t.heard(); t.viewer = mc.player;
                seated = exitHeld = sent = afterShot = 0; leaving = false; engine = t.st.engine > 0.5; shotsSeen = t.shots; attackWas = fireWas = true;
                deploy = (t.spec.far || t.spec.salvo) && t.st.el > 0.05;
                V3 d = t.spec.erects ? t.st.q.forward() : Rig.dir(t.spec, t.st);
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                mc.player.setXRot(4);
            }
        }
        if (t == null) { com.monolith.f35b.client.cabin.Under.gone(mc); boardLongHull(mc); return; }
        if (mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null, topol = t.spec.kin == Rig.TOPOL, radar = t.spec.radar, far = t.spec.far, salvo = t.spec.salvo;
        while (KeyBinds.ENGINE.consumeClick()) if (drives) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.FLARES.consumeClick()) if (com.monolith.f35b.client.cabin.Under.has(t, mc.player)) { com.monolith.f35b.client.cabin.Under.flip(); sound(t, MonolithF35B.SND_SERVO, 0.5f, 0.7f); }
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns && !topol) order(t, RELOAD_NOW, 0, 0);
        while (KeyBinds.VTOL.consumeClick()) {
            if (!guns) continue;
            if (hands && topol) mc.setScreen(new FireMapScreen(BOARD));
            if (far || salvo) { deploy = !deploy; sound(t, MonolithF35B.SND_SERVO, 0.5f, 1f); }
            if (t.spec.guards && !far || t.spec.jam) { order(t, DUTY, 0, 0); sound(t, MonolithF35B.SND_SERVO, 0.5f, 1.5f); }
        }
        while (KeyBinds.MOUSE_AIM.consumeClick()) if (guns && far && t.spec.guards) { order(t, DUTY, 0, 0); sound(t, MonolithF35B.SND_SERVO, 0.5f, 1.5f); }
        while (KeyBinds.YAW_RIGHT.consumeClick()) { if (sent == 0) TARGETS.clear(); prey = null; echo = null; lock = 0; }

        var c = t.in;
        boolean jam = Jam.on(t);
        if (drives) {
            c.drive = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.brake = hands && o.keyJump.isDown();
            t.solid().press = c.brake;
            if ((c.drive != 0 || c.turn != 0 && t.spec.tracked) && !engine && seated > 15) startStop(t, true);
            if (jam) { c.drive = c.turn = 0; }
            c.engineOn = engine && !jam;
        }
        boolean moving = drives ? c.drive != 0 : Math.abs(t.vis[SPEED]) > 0.6;       // the operator does not feel the pedals, only that it rolls
        if (afterShot > 0) afterShot--;
        if ((far || salvo) && moving) deploy = false;
        raise = guns && ((far || salvo) && deploy && !jam || topol && (afterShot > 0 || !TARGETS.isEmpty() && t.ammo > 0 && !moving));
        if (drives && guns) c.raise = raise;

        boolean aim = guns && hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); }
            else o.setCameraType(before);
        }
        double up = Math.sin(Math.toRadians(Math.max(0, -mc.player.getXRot()))) * (topol ? 23 : far ? 17 : 13);
        t.lift += ((o.getCameraType().isFirstPerson() ? 0 : up) - t.lift) * 0.5;
        Sight.tick(aim);
        com.monolith.f35b.client.cabin.Under.tick(mc, t);
        int seat = aim ? 2 : o.getCameraType().isFirstPerson() ? 0 : 1;
        if (seat != t.eye) { t.eye = seat; if (seated > 12) Sight.keepOn(mc.player, lookAt, t.eyeAt()); }

        while (KeyBinds.BRAKE.consumeClick()) { }
        boolean click = guns && hands && o.keyAttack.isDown(), fire = guns && hands && KeyBinds.BRAKE.isDown();
        trigger = false;
        if (topol) {
            if (click && !attackWas && seated > 10 && range > 0) mark((int) Math.floor(lookAt.x), (int) Math.floor(lookAt.z));
            if (fire && !fireWas) launch();
        } else if (salvo) { if (click && !attackWas && seated > 10) { deploy = true; MapClient.open(mc); } }
        else {
            trigger = !jam && seated > 10 && t.reload <= 0 && !far && !t.spec.jam && t.spec.kin != Rig.DOME && (radar ? click : (click || fire) && t.st.aligned && inReach);
            if (drives && guns) t.vis[TRIGGER] = trigger ? 1 : 0;
        }
        if (!guns) { }
        else if (far) {
            echoes(mc, t);
            if (fire && !fireWas && t.reload <= 0 && t.ammo > 0 && t.st.aligned && echo != null && lock >= LOCKED) order(t, MISSILE, echo.id, 0);
        } else if (t.spec.jam) echoes(mc, t);
        else if (radar) {
            radar(mc, t);
            if (fire && !fireWas && t.spec.sam && t.reload <= 0 && t.ammo > 0) order(t, MISSILE, lock >= LOCKED && prey != null ? prey.getId() : -1, 0);
        }
        attackWas = click; fireWas = fire;
        if (guns && !drives) {                                              // my launcher on somebody else's wheels: the server hears where it should look
            V3 a = jam ? null : lay(t);
            Vec3 at = a == null ? t.position() : t.position().add(a.x * 1000, a.y * 1000, a.z * 1000);
            ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, at.x, at.y, at.z, (jam ? 0 : Seats.LIVE) | (trigger ? Seats.FIRE : 0) | (raise ? Seats.THIRD : 0)));
            bore(t);
        }

        while (shotsSeen < t.shots) {
            shotsSeen++;
            if (!topol || TARGETS.isEmpty()) continue;
            int[] a = TARGETS.remove(0);
            FLYING.add(new int[]{a[0], a[1], (int) (20 * flightTime(distance(a[0], a[1])))});
            sent = 0; afterShot = 110;                                  // the empty container stays up until the exhaust is gone
        }
        if (sent > 0) sent--;

        boolean stopped = t.st.vel.len() < 0.8;
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (drives) {
            if (o.keyShift.isDown() && stopped && seated > 30) { leaving = true; engine = false; }
            if (!stopped) leaving = false;
            t.hatchWanted = leaving || seated < 14;
            if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
            else if (leaving && t.hatch > 0.92) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), false));
        } else if (seated > 30) {                                           // the operator just climbs out when it stands
            if (exitHeld == 12) ClientPlayNetworking.send(new ModNetwork.CrewSeat(t.getId(), -2));
            else if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
        }
    }

    /** Minecraft's own click box is a square around the middle; the cab of a twenty-metre truck is nowhere near it. */
    private static void boardLongHull(Minecraft mc) {
        boolean use = mc.options.keyUse.isDown(), edge = use && !useWas;
        useWas = use;
        if (!edge || mc.player == null || mc.level == null || mc.screen != null || mc.player.isPassenger()
                || mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.ENTITY) return;
        Vec3 eye = mc.player.getEyePosition(), to = eye.add(mc.player.getViewVector(1f).scale(5));
        for (RigEntity t : mc.level.getEntitiesOfClass(RigEntity.class, mc.player.getBoundingBox().inflate(14)))
            if (t.traceHull(eye, to) >= 0) { mc.gameMode.interact(mc.player, t, InteractionHand.MAIN_HAND); return; }
    }

    // ------------------------------------------------------------------ Oreshnik
    public static double distance(int x, int z) { return rig == null ? 0 : Math.hypot(x + 0.5 - rig.getX(), z + 0.5 - rig.getZ()); }

    public static boolean mark(int x, int z) {
        if (rig == null || sent > 0) return false;
        double d = distance(x, z);
        if (d < MIN_RANGE || d > MAX_RANGE) { sound(rig, MonolithF35B.SND_SERVO, 0.4f, 0.6f); return false; }
        TARGETS.clear();
        TARGETS.add(new int[]{x, z});
        sound(rig, MonolithF35B.SND_SERVO, 0.4f, 1.8f);
        return true;
    }

    public static boolean ready() { return rig != null && rig.spec.kin == Rig.TOPOL && rig.st.aligned && rig.ammo > 0 && !TARGETS.isEmpty() && sent == 0; }

    public static void launch() {
        if (!ready()) return;
        order(rig, LAUNCH, TARGETS.get(0)[0], TARGETS.get(0)[1]);
        sent = 40;
    }

    /** What the fire control map needs to know. */
    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public Entity vehicle() { return rig; }
        public V3 nose() { return rig.st.q.forward(); }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return MIN_RANGE; }
        public int max() { return MAX_RANGE; }
        public boolean add(int x, int z) { return mark(x, z); }
        public void fire(boolean all) { launch(); }
        public boolean ready() { return RigClient.ready(); }
        public boolean launching() { return sent > 0; }
        public double reload() { return rig.reload; }
        public Component ammo() { return Component.translatable("hud.monolith_f35b.oreshnik", rig.ammo); }
        public int rounds() { return rig.ammo; }
        public void swap() { }
        public boolean single() { return true; }
    };

    // ------------------------------------------------------------------ Pantsir
    static boolean airborne(Minecraft mc, Entity e) {
        if (e instanceof MonolithVehicle) return !(e instanceof com.monolith.f35b.entity.TankEntity || e instanceof com.monolith.f35b.entity.TruckEntity || e instanceof RigEntity) && clear(mc, e, 3);
        return e instanceof LivingEntity && !com.monolith.f35b.entity.Sides.mob(e) && !e.isPassenger() && !e.onGround() && !e.isInWater() && clear(mc, e, 4);      // a man in the air, never a bat or a ghast
    }
    private static boolean clear(Minecraft mc, Entity e, int n) {
        BlockPos p = BlockPos.containing(e.getX(), e.getBoundingBox().minY, e.getZ());
        for (int i = 1; i <= n; i++) if (!mc.level.getBlockState(p.below(i)).isAir()) return false;
        return true;
    }

    private static void radar(Minecraft mc, RigEntity t) {
        CONTACTS.clear();
        if (noise > 0.3f) { prey = null; lock = 0; return; }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        Entity best = null; double bestCos = Math.cos(Math.toRadians(Sight.zoomed ? 3 : 6));
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == t || e == mc.player || !e.isAlive() || e.distanceTo(t) > 400) continue;
            boolean air = airborne(mc, e);
            if (e instanceof com.monolith.f35b.entity.DroneEntity d && (hidden(mc, d, e.distanceTo(t)))) continue;
            if (e instanceof com.monolith.f35b.entity.HeliEntity h && e.distanceTo(t) > 400 * h.echo()) continue;
            if (air) CONTACTS.add(e);
            if (!air && (!(e instanceof MonolithVehicle) || com.monolith.f35b.entity.Sides.hidden(e))) continue;
            double cos = middle(e).subtract(eye).normalize().dot(look);
            if (cos > bestCos) { bestCos = cos; best = e; }
        }
        if (prey != null && (!prey.isAlive() || middle(prey).subtract(eye).normalize().dot(look) < Math.cos(Math.toRadians(11)))) { prey = null; lock = 0; }
        if (prey == null || lock < LOCKED && best != prey) { if (best != prey) lock = 0; prey = best; }
        if (prey != null && lock < LOCKED && ++lock == LOCKED) sound(t, MonolithF35B.SND_SERVO, 0.6f, 2f);
    }
    /** Ground clutter: a drone hugging the terrain shows up only from close by; flares blind the radar altogether. */
    private static boolean hidden(Minecraft mc, com.monolith.f35b.entity.DroneEntity d, double far) {
        double h = d.getY() - mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, d.getBlockX(), d.getBlockZ());
        return d.vis[com.monolith.f35b.entity.DroneEntity.DECOY] > 0 || far > 60 + Math.max(0, h) * 9;
    }
    public static Vec3 middle(Entity e) { return e.position().add(0, e instanceof MonolithVehicle ? 0.3 : e.getBbHeight() * 0.5, 0); }

    // ------------------------------------------------------------------ S-400
    private static void picture(ModNetwork.RadarPicture p) {
        if (rig == null || !rig.spec.far && !rig.spec.jam) return;
        List<Echo> l = new ArrayList<>();
        for (int i = 0; i < p.id().length; i++) l.add(new Echo(p.id()[i], rig.getX() + p.at()[i * 3], rig.getY() + p.at()[i * 3 + 1], rig.getZ() + p.at()[i * 3 + 2]));
        ECHOES = l;
    }
    /** The echo nearest to the crosshair, held for a moment, is a locked target. */
    private static void echoes(Minecraft mc, RigEntity t) {
        if (noise > 0.3f) { ECHOES = List.of(); echo = null; lock = 0; return; }
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        Echo best = null, held = null; double bestCos = Math.cos(Math.toRadians(Sight.zoomed ? 3 : 8));
        for (Echo e : ECHOES) {
            double cos = e.at().add(0, 1, 0).subtract(eye).normalize().dot(look);
            if (echo != null && e.id == echo.id && cos > Math.cos(Math.toRadians(14))) held = e;
            if (cos > bestCos) { bestCos = cos; best = e; }
        }
        if (held == null || lock < LOCKED && best != null && best.id != held.id) { held = best; lock = 0; }
        echo = held;
        if (echo == null) lock = 0;
        else if (lock < LOCKED && ++lock == LOCKED) sound(t, MonolithF35B.SND_SERVO, 0.6f, 2f);
    }

    // ------------------------------------------------------------------ inside the entity's own tick
    private static void drive(RigEntity t) {
        if (Minecraft.getInstance().player == null) return;
        if (t.seats().remote(Seats.GUNNER) != null) t.crewInputs();          // somebody else works the launcher
        else { V3 a = lay(t); if (!t.spec.erects) t.in.aim = a; }
        t.simulate();
        bore(t);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.RigState(t.getId(), t.getX(), t.getY(), t.getZ(),
                (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    /** Where the bore would hit; for the HUD. */
    private static void bore(RigEntity t) {
        if (t.spec.muzzles == null) return;
        V3 m = Rig.onMount(t.spec, t.st, gunAt(t.spec)), b = Rig.dir(t.spec, t.st);
        double len = Math.max(20, Math.min(300, range > 0 ? range : 300)), fly = len / ShellEntity.SPEED[t.spec.kin == Rig.GEPARD ? ShellEntity.FLAK : t.spec.kin == Rig.KLYATVA ? ShellEntity.SLUG : ShellEntity.CANNON];
        boreHit = new Vec3(m.x + b.x * len, m.y + b.y * len - 4.9 * fly * fly, m.z + b.z * len);
    }

    /** What my eyes ask of the launcher: the direction it has to take, or null if it does not turn (or is jammed). */
    private static V3 lay(RigEntity t) {
        var p = Minecraft.getInstance().player;
        V3 out = null;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(500));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(4)), far, t);
        lookAt = h == null ? far : h.at();
        range = h == null ? -1 : lookAt.distanceTo(eye);
        inReach = true;
        if (!t.spec.erects) {
            V3 from = Rig.onMount(t.spec, t.st, gunAt(t.spec));
            Vec3 at = lookAt;
            boolean solid = h != null;
            if (t.spec.kin == Rig.TOS && !solid && t.vis[TRIGGER] > 0.5f && spot != null) { at = spot; solid = true; }
            double v = ShellEntity.SPEED[t.spec.kin == Rig.TOS ? ShellEntity.THERMO : t.spec.kin == Rig.DOME ? ShellEntity.TAMIR : t.spec.kin == Rig.GEPARD ? ShellEntity.FLAK : t.spec.kin == Rig.KLYATVA ? ShellEntity.SLUG : ShellEntity.CANNON];
            if (t.spec.radar && prey != null && lock >= LOCKED) {             // the computer leads the target
                at = middle(prey);
                double time = Math.min(3, at.distanceTo(new Vec3(from.x, from.y, from.z)) / v);
                at = at.add(prey.getX() - prey.xo, 0, prey.getZ() - prey.zo).add(prey.position().subtract(prey.xo, prey.yo, prey.zo).scale(time * 20));
            }
            V3 to = new V3(at.x, at.y, at.z), arc = Rig.arc(from, to, v, 9.81), flat = new V3(look.x, 0, look.z).norm();
            if (t.spec.kin == Rig.TOS) {
                double d = Math.hypot(to.x - from.x, to.z - from.z);
                inReach = arc != null && solid && d > 25;
                if (inReach) spot = at;
                if (arc == null || !solid) arc = flat.add(new V3(0, 1, 0)).norm();            // sky: forty-five degrees
            } else if (arc == null || h == null && prey == null) arc = new V3(look.x, look.y, look.z);
            if (t.spec.kin == Rig.DOME && (prey == null || lock < LOCKED)) arc = new V3(look.x, 0, look.z).norm().mul(0.42).add(new V3(0, 0.9, 0));      // nothing to shoot at: tubes up
            if (t.spec.jam) {                                              // the antenna follows the eye, or the drone once it has been picked
                arc = new V3(look.x, look.y, look.z);
                if (echo != null && lock >= LOCKED) { Vec3 d = echo.at().subtract(t.horn()).normalize(); arc = new V3(d.x, d.y, d.z); }
            }
            out = Jam.on(t) ? null : arc;
        }
        return out;
    }

    /** The point the fire control computes from: between the muzzles, or the middle of the tubes. */
    private static V3 gunAt(Rig.Spec k) { return k.kin == Rig.TOS ? new V3(0, 2.4, -2.3) : k.muzzles != null ? new V3(0, k.muzzles[0].y, k.muzzles[0].z) : new V3(0, k.hingeY + 0.5, 0.7); }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(RigEntity t) {
        var level = t.level();
        var r = level.getRandom();
        float[] v = t.vis, w = t.visOld;
        Rig.Spec k = t.spec;
        if (t.tickCount > 10 && v[SHOTS] > w[SHOTS]) {
            V3 b = Rig.dir(k, t.st);
            if (k.kin == Rig.TOPOL) {
                sound(t, MonolithF35B.SND_ORESHNIK, 1f, 1f);
                V3 m = Rig.onMount(k, t.st, new V3(0, 3.02, -10.6));
                for (int i = 0; i < 170; i++) {                          // steam bursting from the mouth of the container
                    double a = r.nextDouble() * Math.PI * 2, s = 0.1 + r.nextDouble() * 0.7;
                    level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, true, m.x, m.y + r.nextDouble() * 2, m.z, Math.cos(a) * s, 0.15 + r.nextDouble() * 0.6, Math.sin(a) * s);
                }
                BlastClient.shake = Math.max(BlastClient.shake, near(t, 1.8f, 40));
            } else if (k.far) {                                 // thrown out by gas first, the engine lights above the launcher
                V3 m = Rig.onMount(k, t.st, k.tubes[k.tube(t.ammo + 1)]);
                sound(t, MonolithF35B.SND_LAUNCH, 1f, 0.8f);
                for (int i = 0; i < 120; i++) {
                    double a = r.nextDouble() * Math.PI * 2, s = 0.05 + r.nextDouble() * 0.45;
                    level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : i % 7 == 0 ? Fx.FLAME : Fx.CLOUD, true, m.x, m.y + r.nextDouble() * 2, m.z, Math.cos(a) * s, 0.1 + r.nextDouble() * 0.5, Math.sin(a) * s);
                }
                BlastClient.shake = Math.max(BlastClient.shake, near(t, 1.3f, 35));
            } else {
                int tube = k.tube(t.ammo + 1);
                V3 m = Rig.onMount(k, t.st, k.tubes[tube]), e = Rig.onMount(k, t.st, k.tubes[tube].add(new V3(0, 0, k.tube)));
                boolean tos = k.kin == Rig.TOS || k.salvo;
                Rig.kick(k, t.st, tos ? 11e3 : 4e3);
                sound(t, tos ? MonolithF35B.SND_LAUNCH : MonolithF35B.SND_ATGM, tos ? 0.8f : 1f, (tos ? 1.15f : 0.85f) + r.nextFloat() * 0.1f);
                for (int i = 0; i < (tos ? 42 : 26); i++) {
                    double s = 0.2 + r.nextDouble() * 1.1;
                    level.addAlwaysVisibleParticle(i % 4 == 0 ? Fx.FLAME : i % 4 == 1 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.CLOUD, true, e.x, e.y, e.z,
                            -b.x * s + r.nextGaussian() * 0.09, -b.y * s + r.nextGaussian() * 0.09, -b.z * s + r.nextGaussian() * 0.09);
                }
                for (int i = 0; i < 12; i++) level.addAlwaysVisibleParticle(Fx.FLAME, true, m.x, m.y, m.z, b.x * 0.4 + r.nextGaussian() * 0.08, b.y * 0.4 + r.nextGaussian() * 0.08, b.z * 0.4 + r.nextGaussian() * 0.08);
                BlastClient.shake = Math.max(BlastClient.shake, near(t, tos ? 0.7f : 0.3f, 16));
            }
        }
        if (k.muzzles != null && v[TRIGGER] > 0.5f && v[BELT] > (k.guards ? 1 : 0) && v[RELOAD] <= 0) {
            V3 b = Rig.dir(k, t.st);
            if (k.kin == Rig.KLYATVA) { if (t.tickCount % 2 == 0) sound(t, MonolithF35B.SND_RAIL, 0.6f, 1.5f + r.nextFloat() * 0.15f); BlastClient.shake = Math.max(BlastClient.shake, near(t, 0.25f, 14)); }
            else if (t.tickCount % 2 == 0) sound(t, MonolithF35B.SND_HELI_CANNON, 0.9f, (k.kin == Rig.GEPARD ? 0.82f : 1.1f) + r.nextFloat() * 0.08f);
            for (V3 mz : k.muzzles) {
                V3 m = Rig.onMount(k, t.st, mz.add(new V3(0, 0, -0.15)));
                level.addAlwaysVisibleParticle(k.kin == Rig.KLYATVA ? Fx.ELECTRIC_SPARK : Fx.FLAME, true, m.x, m.y, m.z, b.x * 0.35, b.y * 0.35, b.z * 0.35);
                if (r.nextInt(2) == 0) level.addAlwaysVisibleParticle(Fx.SMOKE, true, m.x, m.y, m.z, b.x * 0.1, b.y * 0.1 + 0.02, b.z * 0.1);
            }
            Rig.kick(k, t.st, (r.nextDouble() - 0.3) * 900);
        }
        if (t.radiates() && r.nextInt(5) == 0) { Vec3 e = t.horn(); level.addAlwaysVisibleParticle(Fx.ELECTRIC_SPARK, true, e.x + r.nextGaussian() * 0.5, e.y + r.nextGaussian() * 0.4, e.z + r.nextGaussian() * 0.5, 0, 0, 0); }
        float rpm = v[RPM], s = Math.abs(v[SPEED]);
        if (v[ENGINE] > 0.02f && r.nextFloat() < 0.15f + (rpm - w[RPM] > 0.01f ? 0.8f : 0) + rpm * 0.2f) {
            V3 e = t.at(k.exhaust);
            level.addParticle(rpm - w[RPM] > 0.01f ? Fx.LARGE_SMOKE : Fx.SMOKE, e.x, e.y, e.z, 0, 0.05, 0);
        }
        if (s > 2.5) for (int i = 0; i < (k.kin == Rig.TOPOL ? 4 : 2); i++) if (r.nextFloat() < s / 12f) {
            double z = v[SPEED] > 0 ? k.axle[k.axle.length - 1] + k.wheelR : k.axle[0] - k.wheelR;
            V3 g = t.at(new V3((i % 2 == 0 ? -1 : 1) * k.wheelX, 0.05, z)), back = t.st.q.forward().mul(v[SPEED] > 0 ? -0.07 : 0.07);
            var state = level.getBlockState(BlockPos.containing(g.x, g.y - 0.35, g.z));
            if (state.isAir()) continue;
            level.addParticle(new BlockParticleOption(Fx.BLOCK, state), g.x, g.y + 0.1, g.z, back.x * s, 0.17, back.z * s);
            if (r.nextInt(3) == 0) level.addParticle(Fx.POOF, g.x, g.y, g.z, back.x, 0.03, back.z);
        }
        if (v[JACK] >= 1 && w[JACK] < 1) for (double z : k.jackZ) for (int i = 0; i < 6; i++) {
            V3 g = t.at(new V3(i % 2 == 0 ? -k.jackX : k.jackX, 0.05, z));
            level.addParticle(Fx.POOF, g.x, g.y, g.z, r.nextGaussian() * 0.08, 0.02, r.nextGaussian() * 0.08);
        }
    }

    /** Fire and smoke under the climbing missile; the ground answers when the first stage lights. */
    private static void missile(MissileEntity m) {
        var level = m.level();
        var r = level.getRandom();
        V3 h = m.heading(m.tilt);
        double x = m.getX(), y = m.getY(), z = m.getZ();
        if (!m.burning()) {
            for (int i = 0; i < 8; i++) level.addAlwaysVisibleParticle(Fx.CLOUD, true, x + r.nextGaussian() * 0.5, y - r.nextDouble() * 2, z + r.nextGaussian() * 0.5, r.nextGaussian() * 0.05, -0.1, r.nextGaussian() * 0.05);
            return;
        }
        if (m.tickCount == MissileEntity.IGNITION) {
            int g = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z));
            for (int i = 0; i < 150; i++) {
                double a = r.nextDouble() * Math.PI * 2, s = 0.3 + r.nextDouble() * 0.9;
                level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : Fx.POOF, true, x + Math.cos(a) * 3, g + 0.4, z + Math.sin(a) * 3, Math.cos(a) * s, 0.04, Math.sin(a) * s);
            }
            for (int i = 0; i < 5; i++) level.addAlwaysVisibleParticle(Fx.EXPLOSION_EMITTER, true, x + r.nextGaussian(), y - 3 - i, z + r.nextGaussian(), 1, 0, 0);
            BlastClient.shake = Math.max(BlastClient.shake, near(m, 3.2f, 70));
        }
        if (m.tickCount % 4 == 0) BlastClient.shake = Math.max(BlastClient.shake, near(m, 1.1f, 60));
        double step = Math.max(1, m.position().subtract(m.xo, m.yo, m.zo).length());
        int n = (int) Math.min(34, 14 + step * 3);
        for (int i = 0; i < n; i++) {
            double f = i / (double) n * step;
            level.addAlwaysVisibleParticle(i % 4 == 0 ? Fx.CAMPFIRE_SIGNAL_SMOKE : i % 4 == 1 ? Fx.FLAME : i % 4 == 2 ? Fx.CLOUD : Fx.CAMPFIRE_COSY_SMOKE, true,
                    x - h.x * f + r.nextGaussian() * 0.6, y - h.y * f - 1 + r.nextGaussian() * 0.4, z - h.z * f + r.nextGaussian() * 0.6, r.nextGaussian() * 0.02 - h.x * 0.2, -0.25, r.nextGaussian() * 0.02 - h.z * 0.2);
        }
    }

    private static float near(Entity e, float k, float fall) {
        var p = Minecraft.getInstance().player;
        return p == null ? 0 : (float) (k * Math.exp(-p.distanceTo(e) / fall));
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
            if (e instanceof RigEntity t && !com.monolith.f35b.client.sound.Hum.has(t)) for (int i = 0; i < (t.spec.tracked ? 3 : 2); i++) com.monolith.f35b.client.sound.Hum.start(new RigSound(t, i));
    }

    private static void startStop(RigEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_TANK_START, 0.8f, t.spec.kin == Rig.TOPOL ? 0.8f : t.spec.kin == Rig.TOS ? 1f : 1.2f);
        engine = on;
    }
    private static void order(RigEntity t, int what, int a, int b) { ClientPlayNetworking.send(new ModNetwork.RigOrder(t.getId(), what, a, b)); }
    static void sound(Entity t, SoundEvent e, float vol, float pitch) { t.level().playLocalSound(t.getX(), t.getY() + 1, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false); }
    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }

    private RigClient() { }
}
