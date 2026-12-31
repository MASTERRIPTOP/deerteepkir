package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.TankRenderer;
import com.monolith.f35b.entity.FleetTank;
import com.monolith.f35b.entity.BradleyEntity;
import com.monolith.f35b.entity.DestroyerEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.CenturionEntity;
import com.monolith.f35b.entity.PrigovorEntity;
import com.monolith.f35b.entity.RaskolEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.TankModel;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;


import static com.monolith.f35b.entity.TankEntity.*;

/** Driving, laying and firing the T-90M and the Bradley, and everything around it that smokes or makes a noise. */
public final class TankClient {
    public static TankEntity tank;
    /** Where the bore points and how far away that is; for the HUD. */
    public static Vec3 boreHit = Vec3.ZERO;
    private static Vec3 lookAt = Vec3.ZERO;
    public static double range;

    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, leaving;
    private static int seated, exitHeld, shell;
    private static boolean trigger;
    private static final net.minecraft.core.particles.DustParticleOptions VIOLET = new net.minecraft.core.particles.DustParticleOptions(0xC79BFF, 2.6f);

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.T90M, c -> new TankRenderer(c, TankRenderer.T90M));
        EntityRendererRegistry.register(MonolithF35B.M2A3, c -> new TankRenderer(c, TankRenderer.M2A3));
        EntityRendererRegistry.register(MonolithF35B.RASKOL, c -> new TankRenderer(c, TankRenderer.RASKOL));
        EntityRendererRegistry.register(MonolithF35B.PRIGOVOR, c -> new TankRenderer(c, TankRenderer.PRIGOVOR));
        EntityRendererRegistry.register(MonolithF35B.CENTURION, c -> new TankRenderer(c, TankRenderer.CENTURION));
        EntityRendererRegistry.register(MonolithF35B.JAGDTIGER, c -> new TankRenderer(c, TankRenderer.JAGDTIGER));
        EntityRendererRegistry.register(MonolithF35B.FV4005, c -> new TankRenderer(c, TankRenderer.FV4005));
        EntityRendererRegistry.register(MonolithF35B.SPRUT, c -> new TankRenderer(c, TankRenderer.SPRUT));
        for (var k : com.monolith.f35b.physics.Fleet.ALL) if (!k.ifv) EntityRendererRegistry.register(MonolithF35B.FLEET.get(k.id), c -> new TankRenderer(c, TankRenderer.of(k)));
        for (var k : com.monolith.f35b.physics.Fleet.ALL) if (k.ifv) EntityRendererRegistry.register(MonolithF35B.IFVS.get(k.id), c -> new TankRenderer(c, TankRenderer.of(k)));
        EntityRendererRegistry.register(MonolithF35B.IFVS.get("btr4"), c -> new TankRenderer(c, TankRenderer.BTR4));
        EntityRendererRegistry.register(MonolithF35B.SOLDIER, SoldierRenderer::new); EntityRendererRegistry.register(MonolithF35B.WARLORD, c -> (net.minecraft.client.renderer.entity.EntityRenderer) new SoldierRenderer(c));
        EntityRendererRegistry.register(MonolithF35B.SHELL, ShellRenderer::new);
        TankHud.register();
        TankEntity.clientDrive = TankClient::drive;
        TankEntity.clientEffects = TankClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(TankClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(TankClient::sounds);
        // the mouse buttons belong to the gun while sitting in a tank
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> tank != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof TankEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof TankEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof TankEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static int calm, seatNo = -1;
    /** What I may do in it: move it, lay the gun, give the commander's orders. */
    public static boolean drives, guns, commands;
    /** The commander's roof gun is mine; and whether I am pointing something out to the gunner. */
    public static boolean cupola, marking;
    /** Where the roof gun points right now; for the HUD. */
    public static Vec3 roofHit = Vec3.ZERO;
    private static double held;
    private static Vec3 spot = Vec3.ZERO;

    /** The rails filling up, whoever holds the trigger. */
    public static double charge(PrigovorEntity z) { return drives ? z.charge : held; }

    private static void tick(Minecraft mc) {
        TankEntity t = mc.player != null && mc.player.getVehicle() instanceof TankEntity k && k.seats().of(mc.player) >= 0 ? k : null;
        int s = t == null ? -1 : t.seats().of(mc.player);
        boolean d = t != null && t.getControllingPassenger() == mc.player, g = t != null && t.seats().acts(Seats.GUNNER) == mc.player;
        if (t != tank || s != seatNo || d != drives || g != guns) {
            boolean fresh = t != tank, took = d && (fresh || !drives);
            if (tank != null) {
                tank.locallyControlled = false;
                if (fresh) tank.viewer = null;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            tank = t; seatNo = s; drives = d; guns = g;
            if (t == null) { commands = cupola = marking = false; com.monolith.f35b.client.cabin.Under.tick(mc, null); return; }
            t.locallyControlled = d; if (took) t.heard();                           // a machine that has only just come is taken as the server gave it, not as machines are born
            t.viewer = mc.player; t.view = t.placeOf(mc.player);
            if (fresh) { seated = 0; exitHeld = 0; }
            leaving = false; marking = false; held = 0;
            engine = t.st.engine > 0.5; shell = fresh || !g ? t.shell : shell;
            V3 b = g ? TankModel.bore(t.st) : t.view == 2 && t.roofGun() != null ? t.roofDir() : t.st.q.forward();   // start by looking where the gun looks
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-b.x, b.z)));
            mc.player.setXRot((float) -Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, b.y)))));
        }
        if (t == null || mc.isPaused()) return;
        seated++;
        Seats crew = t.seats();
        commands = crew.acts(Seats.COMMANDER) == mc.player;
        cupola = t.cupola() && crew.at(Seats.COMMANDER) == mc.player;
        t.view = t.placeOf(mc.player);
        Options o = mc.options;
        boolean hands = mc.screen == null;
        boolean jam = Jam.on(t);

        while (KeyBinds.ENGINE.consumeClick()) if (drives) startStop(t, !engine);
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.FLARES.consumeClick()) if (com.monolith.f35b.client.cabin.Under.has(t, mc.player)) { com.monolith.f35b.client.cabin.Under.flip(); sound(t, MonolithF35B.SND_SERVO, 0.5f, 0.7f); }
        while (KeyBinds.AFTERBURNER.consumeClick()) if (guns) { shell = next(t, shell); sound(t, MonolithF35B.SND_SERVO, 0.3f, 1.4f); }

        while (KeyBinds.GEAR.consumeClick()) if (t instanceof BradleyEntity && commands) order(t, BradleyEntity.ORDER);

        while (KeyBinds.VTOL.consumeClick()) {
            if (t instanceof FleetTank a && a.kind().arty) { if (guns && hands) mc.setScreen(new FireMapScreen(ArtyClient.BOARD)); }
            else if (t instanceof FleetTank) { if (commands) order(t, FleetTank.SMOKE); }
            else if (t instanceof PrigovorEntity z) { if (guns && z.volleyCd <= 0) order(t, PrigovorEntity.VOLLEY); }
            else if (t instanceof RaskolEntity k && guns && k.waveCd <= 0 && k.charges > 0) order(t, RaskolEntity.WAVE);
        }
        while (KeyBinds.BRAKE.consumeClick()) {
            if (t instanceof FleetTank a && a.kind().arty && commands) order(t, FleetTank.SMOKE);
            if (t instanceof FleetTank f && f.kind().hydro > 0 && drives) { t.in.crouch = !t.in.crouch; sound(t, MonolithF35B.SND_SERVO, 0.7f, 0.6f); }
            if (t instanceof RaskolEntity k && commands && k.empCd <= 0) order(t, RaskolEntity.PULSE);
            if (t instanceof PrigovorEntity && commands) order(t, PrigovorEntity.HIDE);
            if (t instanceof CenturionEntity && commands) order(t, CenturionEntity.SHUTTERS);
        }
        while (KeyBinds.COAX.consumeClick()) if (!guns && crew.at(Seats.COMMANDER) == mc.player && hands) { marking = !marking; sound(t, MonolithF35B.SND_SERVO, 0.3f, marking ? 1.8f : 1.2f); }

        var c = t.in;
        Player other = crew.remote(Seats.GUNNER);
        if (drives) {
            c.drive = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.brake = hands && o.keyJump.isDown();
            t.solid().press = c.brake;
            if (c.drive != 0 && !engine && seated > 15) startStop(t, true);      // just drive off
            boolean sight = guns ? Sight.zoomed : other != null && crew.held(Seats.GUN, Seats.SIGHT);
            if (t.spec().yaw < 1 && sight && engine && c.drive == 0 && c.turn == 0 && t.st.vel.len() < 1) {     // no turret: the hull follows the sight, mine or the gunner's
                Vec3 to = crew.spot(Seats.GUN).subtract(t.position());
                double want = guns ? mc.player.getYRot() : Math.toDegrees(Math.atan2(-to.x, to.z));
                double off = net.minecraft.util.Mth.wrapDegrees(t.st.q.mcYaw() - want), lim = Math.toDegrees(t.spec().yaw) * 0.85;
                if (Math.abs(off) > lim) c.turn = Math.signum(off) * Math.min(1, 0.25 + (Math.abs(off) - lim) / 14);
            }
            if (jam) c.drive = c.turn = 0;
            c.engineOn = engine && !jam;
        }
        boolean cut = guns && t instanceof CenturionEntity && !jam && hands && KeyBinds.VTOL.isDown(), coax = guns && !jam && hands && KeyBinds.COAX.isDown();
        if (guns) {
            t.shell = shell;
            if (drives) { if (t instanceof CenturionEntity) t.vis[CenturionEntity.CUT] = cut ? 1 : 0; t.vis[MG] = coax ? 1 : 0; }
        }

        // hold the use key to look through the sight, from any camera
        boolean aim = hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); }
            else o.setCameraType(before);
            Sight.zoomed = aim;
        }
        boolean out = !o.getCameraType().isFirstPerson();
        if (out != t.outsideView) { t.outsideView = out; if (seated > 12 && (guns || cupola)) Sight.keepOn(mc.player, lookAt, t.eyeAt()); }
        Sight.tick(aim);
        com.monolith.f35b.client.cabin.Under.tick(mc, t);

        boolean pressed = guns && !jam && hands && o.keyAttack.isDown() && seated > 10;
        if (t instanceof PrigovorEntity z) {                                       // hold: the rails take their charge, then it goes by itself
            double q = charge(z);
            if (pressed && z.reload <= 0 && z.ap > 0) {
                if (q <= 0) sound(z, MonolithF35B.SND_RAIL_CHARGE, 1f, 1f);
                q += 1 / PrigovorEntity.CHARGE_TICKS;
                if (q >= 1) {
                    q = 0;
                    ClientPlayNetworking.send(new ModNetwork.TankFire(z.getId(), ShellEntity.AP));
                    kick(z);
                    z.reload = z.fired();
                }
            } else q = Math.max(0, q - 0.12);
            if (drives) z.charge = q; else held = q;
        } else if (t instanceof BradleyEntity b) {
            if (drives) b.towUp = Math.max(0, Math.min(1, b.towUp + (guns && shell == ShellEntity.ATGM && b.st.vel.len() < b.steady() * 0.8 && (b.tow > 0 || b.flying) ? 1 : -1) * (b.folds() ? 0.025 : 0.10)));
            if (shell == ShellEntity.ATGM) {
                if (pressed && !trigger && b.towUp >= 1 && b.tow > 0 && !b.flying) ClientPlayNetworking.send(new ModNetwork.TankFire(b.getId(), shell));
            } else if (pressed && b.reload <= 0 && (shell == ShellEntity.CANNON ? b.he : b.ap) > 0) {
                ClientPlayNetworking.send(new ModNetwork.TankFire(b.getId(), shell));
                kick(b);
                b.reload = b.spec().reload;
            }
        } else if (guns && ArtyClient.busy(t)) { ArtyClient.work((FleetTank) t, pressed);
        } else if (pressed && t instanceof FleetTank a && a.kind().arty && shell == ShellEntity.AP) { if (!trigger) mc.setScreen(new FireMapScreen(ArtyClient.BOARD));
        } else if (pressed && t.loadedUp() && (t instanceof DestroyerEntity e ? e.ammo(shell) : shell == ShellEntity.HE || shell == ShellEntity.HE152 ? t.he : t.ap) > 0) {
            ClientPlayNetworking.send(new ModNetwork.TankFire(t.getId(), shell));
            kick(t);
            t.reload = t.fired() * t.quick();
            if (!com.monolith.f35b.client.cabin.Under.inside || t.fired() * t.quick() < 0.8) sound(t, MonolithF35B.SND_TANK_LOAD, 0.7f, 1f);      // inside every step of it is heard by itself
        }
        trigger = pressed;

        // a station of my own while somebody else moves the hull: tell the server where I look
        if (guns && !drives) {
            boolean shut = com.monolith.f35b.client.cabin.Under.inside;                       // from inside he looks about: the gun obeys him only at the sight
            if (shut) rest(t); else sight(t, mc.player);
            boolean raw = ArtyClient.busy(t);
            Vec3 at = spot;
            if (raw) { V3 from = TankModel.onTurret(t.st, new V3(t.spec().turretX, t.spec().gunY, t.spec().gunZ)), dir = ArtyClient.lay(t); at = new Vec3(from.x + dir.x, from.y + dir.y, from.z + dir.z); }
            int bits = (shut && !raw ? 0 : Seats.LIVE) | (pressed ? Seats.FIRE : 0) | (coax ? Seats.SECOND : 0) | (Sight.zoomed ? Seats.SIGHT : 0) | (cut ? Seats.THIRD : 0) | (raw ? Seats.RAW : 0) | shell << 8;
            ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.GUN, at.x, at.y, at.z, bits));
            bore(t);
        } else if (!guns && crew.at(Seats.COMMANDER) == mc.player) {
            sight(t, mc.player);
            boolean fire = cupola && !jam && hands && o.keyAttack.isDown() && seated > 10;
            ClientPlayNetworking.send(new ModNetwork.CrewAim(t.getId(), Seats.CUPOLA, spot.x, spot.y, spot.z, Seats.LIVE | (fire ? Seats.FIRE : 0) | (marking ? Seats.SECOND : 0)));
            V3 m = t.roofMuzzle();
            if (m != null) { V3 r = t.roofDir(); double len = Math.max(20, spot.distanceTo(new Vec3(m.x, m.y, m.z))); roofHit = new Vec3(m.x + r.x * len, m.y + r.y * len, m.z + r.z * len); }
        }

        boolean stopped = t.st.vel.len() < 0.8;
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (drives || crew.at(Seats.DRIVER) == null && guns) {
            if (o.keyShift.isDown() && stopped && seated > 30) { if (!leaving) startStop(t, false); leaving = true; }
            if (!stopped) leaving = false;
            calm = pressed || t.reload > 0.5 ? 0 : calm + 1;                          // nobody stands in the hatch while the gun works
            if (drives) t.hatchWanted = leaving || seated < 14 || t.outsideView && calm > 30 && !(t instanceof PrigovorEntity);
            if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
            else if (leaving && (t.hatch > 0.92 || !drives && exitHeld == 12)) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), false));
        } else if (seated > 30) {                                                      // the others just climb out when it stands
            if (exitHeld == 12) ClientPlayNetworking.send(new ModNetwork.CrewSeat(t.getId(), -2));
            else if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
        }
    }

    private static void order(TankEntity t, int what) { ClientPlayNetworking.send(new ModNetwork.TankFire(t.getId(), what)); }

    /** My shot: the hull I move feels it at once; in somebody else's hull the server says when. */
    static void kick(TankEntity t) {
        if (drives) { TankModel.fire(t.st); t.shots++; }
    }

    public static int shell() { return shell; }
    static void cycle() { if (tank != null && guns) shell = next(tank, shell); }

    private static int next(TankEntity t, int now) {
        if (t instanceof PrigovorEntity) return ShellEntity.AP;
        if (t instanceof BradleyEntity) return now == ShellEntity.DART ? ShellEntity.CANNON : now == ShellEntity.CANNON ? ShellEntity.ATGM : ShellEntity.DART;
        if (t instanceof DestroyerEntity d) {
            int[] k = d.kinds();
            for (int i = 0; i < k.length; i++) if (k[i] == now) return k[(i + 1) % k.length];
            return k[0];
        }
        if (t instanceof RaskolEntity || t instanceof CenturionEntity) return now == ShellEntity.AP152 ? ShellEntity.HE152 : ShellEntity.AP152;
        return now == ShellEntity.AP ? ShellEntity.HE : ShellEntity.AP;
    }

    private static void startStop(TankEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_TANK_START, 0.9f, 1f);
        engine = on;
    }

    /** Nobody lays the gun: it looks where it looks, and that is where a shot would go. */
    private static void rest(TankEntity t) {
        V3 b = TankModel.bore(t.st), m = TankModel.muzzle(t.st); range = -1; spot = lookAt = new Vec3(m.x + b.x * 300, m.y + b.y * 300, m.z + b.z * 300);
    }

    /** The rangefinder measures what is under the crosshair. */
    private static void sight(TankEntity t, Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f);
        if (com.monolith.f35b.client.cabin.Under.inside && com.monolith.f35b.client.cabin.Under.eye(1f) != null) { var d = com.monolith.f35b.client.cabin.Under.ahead(1f); eye = com.monolith.f35b.client.cabin.Under.eye(1f); look = new Vec3(d.x, d.y, d.z); }
        Vec3 far = eye.add(look.scale(t instanceof PrigovorEntity ? 480 : 320));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(3)), far, t);
        Vec3 at = h == null ? far : h.at();
        range = h == null ? -1 : at.distanceTo(eye);
        lookAt = at;
        if (h != null && range < 12) at = eye.add(look.scale(12));    // too close to converge on
        spot = at;
    }

    /** Where the shell would land if it left the barrel now. */
    private static void bore(TankEntity t) {
        V3 b = TankModel.bore(t.st), m = TankModel.muzzle(t.st), from = TankModel.onTurret(t.st, new V3(t.spec().turretX, t.spec().gunY, t.spec().gunZ));
        double len = Math.max(20, spot.distanceTo(new Vec3(from.x, from.y, from.z)));
        double fly = t instanceof PrigovorEntity ? 0 : len / ShellEntity.SPEED[shell];
        boreHit = new Vec3(m.x + b.x * len + t.st.vel.x * fly, m.y + b.y * len - 0.5 * 9.81 * ShellEntity.DROP[shell] * fly * fly, m.z + b.z * len + t.st.vel.z * fly);
    }

    /** Runs inside the tank's own entity tick, so hull, gun and camera all move together. Only for the one who drives. */
    private static void drive(TankEntity t) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        Seats crew = t.seats();
        if (guns) {
            boolean shut = com.monolith.f35b.client.cabin.Under.inside;
            if (shut) rest(t); else sight(t, p);
            // the computer adds the drop and the tank's own movement
            t.in.aim = Jam.on(t) ? null : ArtyClient.busy(t) ? ArtyClient.lay(t) : shut ? null : t.lay(spot, shell);
        } else {                                                                    // the turret obeys the man at the sight
            boolean live = crew.remote(Seats.GUNNER) != null && crew.held(Seats.GUN, Seats.LIVE) && !Jam.on(t);
            Vec3 at = crew.spot(Seats.GUN);
            V3 from = TankModel.onTurret(t.st, new V3(t.spec().turretX, t.spec().gunY, t.spec().gunZ));
            t.in.aim = !live ? null : crew.held(Seats.GUN, Seats.RAW) ? new V3(at.x - from.x, at.y - from.y, at.z - from.z) : t.lay(at, crew.chosen(Seats.GUN));
        }
        t.simulate();
        if (guns) bore(t);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.TankState(t.getId(), t.getX(), t.getY(), t.getZ(),
                (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(TankEntity t) {
        var level = t.level();
        var r = level.getRandom();
        float[] v = t.vis, w = t.visOld;
        if (t instanceof PrigovorEntity z) {
            if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
                V3 m = TankModel.muzzle(t.st), b = TankModel.bore(t.st);
                sound(t, MonolithF35B.SND_RAIL, 1f, 0.97f + r.nextFloat() * 0.06f);
                if (t == tank) BlastClient.shake = Math.max(BlastClient.shake, 1.9f);
                for (int i = 0; i < 70; i++) {                                         // plasma torn off the rails
                    double k = 0.2 + r.nextDouble() * 1.6;
                    level.addAlwaysVisibleParticle(i % 3 == 0 ? VIOLET : i % 3 == 1 ? Fx.ELECTRIC_SPARK : Fx.CLOUD, true, m.x, m.y, m.z, b.x * k + r.nextGaussian() * 0.14, b.y * k + r.nextGaussian() * 0.14, b.z * k + r.nextGaussian() * 0.14);
                }
                for (int i = 0; i < 50; i++) { double a = r.nextDouble() * Math.PI * 2, s = 0.2 + r.nextDouble() * 0.4; level.addParticle(Fx.POOF, m.x + Math.cos(a), t.getY() - 0.8, m.z + Math.sin(a), Math.cos(a) * s, 0.02, Math.sin(a) * s); }
            }
            if (v[PrigovorEntity.BOLT] > w[PrigovorEntity.BOLT] + 0.3f && t.tickCount > 10) {    // a spiral that hangs along the line
                V3 m = TankModel.muzzle(t.st), b = TankModel.bore(t.st), a = b.cross(new V3(0, 1, 0)).norm(), c = a.cross(b).norm();
                double len = Math.min(260, v[PrigovorEntity.BEAM]);
                for (double d = 0; d < len; d += 0.55) {
                    double n = d * 1.1, q = 0.42; V3 p = m.add(b.mul(d)).add(a.mul(Math.cos(n) * q)).add(c.mul(Math.sin(n) * q));
                    level.addAlwaysVisibleParticle((int) (d * 2) % 3 == 0 ? Fx.END_ROD : VIOLET, true, p.x, p.y, p.z, (p.x - m.x - b.x * d) * 0.06, (p.y - m.y - b.y * d) * 0.06, (p.z - m.z - b.z * d) * 0.06);
                }
            }
            if (v[PrigovorEntity.CHARGE] > 0.05f) for (int i = 0; i < 1 + 5 * v[PrigovorEntity.CHARGE]; i++) {
                V3 p = TankModel.onTurret(t.st, new V3(r.nextGaussian() * 0.16, t.spec().gunY + r.nextGaussian() * 0.16, -1.2 - r.nextDouble() * 6));
                level.addParticle(i % 2 == 0 ? Fx.ELECTRIC_SPARK : VIOLET, p.x, p.y, p.z, r.nextGaussian() * 0.08, r.nextGaussian() * 0.08, r.nextGaussian() * 0.08);
            }
            if (z.cloak > 0.05 && z.cloak < 0.95) for (int i = 0; i < 14; i++) { V3 p = t.st.pos.add(t.st.q.rot(new V3(r.nextGaussian() * 1.4, r.nextDouble() * 1.6 - 0.5, r.nextGaussian() * 2.4))); level.addParticle(i % 2 == 0 ? Fx.ELECTRIC_SPARK : Fx.END_ROD, p.x, p.y, p.z, 0, 0.03, 0); }
            if (z.hidden()) return;                                                      // no smoke, no dust, no tracer
        } else if (t instanceof BradleyEntity b) {
            if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
                V3 m = TankModel.muzzle(t.st, -t.barrel()), d = TankModel.bore(t.st);
                com.monolith.f35b.client.light.Flashes.muzzle(t, m.x, m.y, m.z, false);
                sound(t, MonolithF35B.SND_BUSHMASTER, t == tank && !t.outsideView ? 0.7f : 1f, 0.96f + r.nextFloat() * 0.08f);
                for (int i = 0; i < 7; i++) {
                    double k = 0.1 + r.nextDouble() * 0.5;
                    level.addAlwaysVisibleParticle(i < 3 ? Fx.FLAME : i < 6 ? Fx.SMOKE : Fx.POOF, m.x, m.y, m.z, d.x * k + r.nextGaussian() * 0.02, d.y * k + r.nextGaussian() * 0.02, d.z * k + r.nextGaussian() * 0.02);
                }
            }
            if (v[MISSILE] > 0.5f && w[MISSILE] < 0.5f && t.tickCount > 10) {
                V3 m = b.tube(b.tow + 1), d = TankModel.bore(t.st);
                sound(t, MonolithF35B.SND_ATGM, 1f, 0.95f);
                for (int i = 0; i < 40; i++) {                    // flame out of the back of the tube
                    double k = -0.1 - r.nextDouble() * 0.7;
                    level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.FLAME : Fx.CLOUD, m.x - d.x * 1.9, m.y - d.y * 1.9, m.z - d.z * 1.9, d.x * k + r.nextGaussian() * 0.06, d.y * k + r.nextGaussian() * 0.06, d.z * k + r.nextGaussian() * 0.06);
                }
            }
        } else if (t.tickCount > 10 && v[SHOTS] != w[SHOTS]) {
            V3 m = TankModel.muzzle(t.st, -t.barrel()), b = TankModel.bore(t.st);
            boolean inside = t == tank && !t.outsideView;
            FleetTank ft = t instanceof FleetTank d ? d : null;
            DestroyerEntity td = ft == null && t instanceof DestroyerEntity d ? d : null;
            boolean big = t instanceof RaskolEntity || t instanceof CenturionEntity || td != null;
            if (t instanceof CenturionEntity) m = m.add(b.cross(new V3(0, 1, 0)).norm().mul(Math.round(v[SHOTS]) % 2 == 1 ? -CenturionEntity.BORE : CenturionEntity.BORE));
            com.monolith.f35b.client.light.Flashes.muzzle(t, m.x + b.x * 0.8, m.y + b.y * 0.8, m.z + b.z * 0.8, true);
            sound(t, big ? MonolithF35B.SND_RASKOL_SHOT : inside ? MonolithF35B.SND_TANK_SHOT_IN : MonolithF35B.SND_TANK_SHOT, big && inside ? 0.6f : 1f, (ft != null ? (float) (1.16 - 0.17 * ft.kind().punch) : td == null ? 0.97f : td.fv() ? 0.74f : td.jagd() ? 0.92f : 1.12f) + r.nextFloat() * 0.06f);
            if (big) {                                            // the brake throws two flames sideways
                if (t == tank) BlastClient.shake = Math.max(BlastClient.shake, td != null && td.fv() ? 2.6f : 1.2f);
                V3 side = b.cross(new V3(0, 1, 0)).norm();
                if (td != null && td.fv()) for (int i = 0; i < 90; i++) {           // 183 mm: a cloud that hides the tank
                    double k = 0.2 + r.nextDouble() * 1.3;
                    level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.CAMPFIRE_COSY_SMOKE : i % 3 == 1 ? Fx.FLAME : Fx.CLOUD, true, m.x, m.y, m.z, b.x * k + r.nextGaussian() * 0.12, b.y * k + r.nextGaussian() * 0.1, b.z * k + r.nextGaussian() * 0.12);
                }
                if (td == null || td.sprut()) for (int i = 0; i < 50; i++) {
                    double k = (i % 2 == 0 ? 1 : -1) * (0.15 + r.nextDouble() * 0.6), s = 0.05;
                    level.addAlwaysVisibleParticle(i % 5 < 3 ? Fx.FLAME : Fx.LARGE_SMOKE, m.x - b.x * 0.3, m.y - b.y * 0.3, m.z - b.z * 0.3, side.x * k + r.nextGaussian() * s, r.nextGaussian() * s, side.z * k + r.nextGaussian() * s);
                }
            }
            level.addAlwaysVisibleParticle(Fx.EXPLOSION, m.x + b.x, m.y + b.y, m.z + b.z, 0, 0, 0);
            for (int i = 0, n = t == tank && Sight.zoomed ? 20 : 46; i < n; i++) {
                double k = 0.15 + r.nextDouble() * 0.9, s = 0.10 * (1.3 - k);
                double x = b.x * k + r.nextGaussian() * s, y = b.y * k + r.nextGaussian() * s, z = b.z * k + r.nextGaussian() * s;
                level.addAlwaysVisibleParticle(i % 3 == 0 ? Fx.FLAME : i % 3 == 1 ? Fx.LARGE_SMOKE : Fx.CLOUD, m.x, m.y, m.z, x * 0.6, y * 0.6, z * 0.6);
            }
            for (int i = 0; i < 40; i++) {                        // the blast lifts dust under the barrel
                double a = r.nextDouble() * Math.PI * 2, s = 0.12 + r.nextDouble() * 0.25;
                level.addParticle(Fx.POOF, m.x + Math.cos(a), t.getY() - 0.8, m.z + Math.sin(a), Math.cos(a) * s, 0.02, Math.sin(a) * s);
            }
        }
        if (v[MG] > 0.5f && t.tickCount % 2 == 0) {
            V3 m = TankModel.onTurret(t.st, t.spec().mg);
            sound(t, MonolithF35B.SND_TANK_MG, 0.8f, 0.95f + r.nextFloat() * 0.1f);
            level.addParticle(Fx.SMOKE, m.x, m.y, m.z, 0, 0.02, 0);
        }
        if (v[CMD_FIRE] > 0.5f && t.tickCount % 2 == 0) {                       // the commander's own gun
            V3 m = t.roofMuzzle();
            if (m != null) {
                V3 d = t.roofDir();
                sound(t, MonolithF35B.SND_TANK_MG, 0.9f, 0.78f + r.nextFloat() * 0.08f);
                level.addParticle(Fx.FLAME, m.x, m.y, m.z, d.x * 0.3, d.y * 0.3, d.z * 0.3);
                level.addParticle(Fx.SMOKE, m.x, m.y, m.z, d.x * 0.1, 0.02, d.z * 0.1);
            }
        }
        if (t instanceof RaskolEntity k) JamClient.raskol(k, v, w);
        if (t instanceof FleetTank f) screen(f, v, w);
        if (t.swims()) for (int k = 0; k < 6; k++) {                        // bow wave and the wash of two water jets
            double s = v[SPEED_L], side = r.nextGaussian() * 0.9;
            V3 g = t.st.pos.add(t.st.q.rot(k < 3 ? new V3(side * 1.3, 0.25, -3.5) : new V3((k % 2 == 0 ? -0.9 : 0.9), 0.1, 3.7)));
            if (Math.abs(s) > 0.6 || k == 0) level.addParticle(k < 3 ? Fx.SPLASH : Fx.CLOUD, g.x, g.y, g.z, r.nextGaussian() * 0.05, 0.05, r.nextGaussian() * 0.05);
        }
        float rpm = v[RPM];
        if (v[ENGINE] > 0.02f) {
            V3 e = t.st.pos.add(t.st.q.rot(t instanceof DestroyerEntity d ? d.exhaust().sub(new V3(0, d.spec().cg, 0)) : t instanceof PrigovorEntity ? new V3(r.nextBoolean() ? 0.86 : -0.86, 0.86, 3.62) : t instanceof CenturionEntity ? new V3(r.nextBoolean() ? 0.55 : -0.55, 0.68, 3.62) : t instanceof BradleyEntity ? new V3(1.20, 1.15, -0.70) : new V3(-1.9, 0.30, 1.55))), out = t.st.q.rot(t instanceof BradleyEntity || t instanceof CenturionEntity || t instanceof DestroyerEntity ? new V3(0.03, 0.08, 0.02) : new V3(-0.09, 0.03, 0.02));
            boolean gulp = rpm - w[RPM] > 0.012f || v[ENGINE] < 1;    // a diesel smokes when it is asked for more
            if (gulp || r.nextFloat() < rpm * 0.35f)
                level.addParticle(gulp ? Fx.LARGE_SMOKE : Fx.SMOKE, e.x, e.y, e.z, out.x, out.y, out.z);
        }
        if (!t.swims()) for (int k = 0; k < 2; k++) {
            float s = Math.abs(v[SPEED_L + k]);
            if (s < 1.2f || r.nextFloat() > s / 7f) continue;
            V3 g = t.st.pos.add(t.st.q.rot(new V3((k == 0 ? -1 : 1) * (1.2 + r.nextDouble() * 0.5), -0.85, v[SPEED_L + k] > 0 ? 2.6 : -2.6)));
            BlockPos bp = BlockPos.containing(g.x, g.y - 0.35, g.z);
            var state = level.getBlockState(bp);
            if (state.isAir()) continue;
            V3 back = t.st.q.forward().mul(v[SPEED_L + k] > 0 ? -0.10 : 0.10);
            for (int i = 0; i < 2; i++)
                level.addParticle(new BlockParticleOption(Fx.BLOCK, state), g.x, g.y + 0.1, g.z, back.x * s, 0.18, back.z * s);
            if (s > 4 && r.nextInt(3) == 0) level.addParticle(Fx.POOF, g.x, g.y, g.z, back.x, 0.03, back.z);
        }
    }

    /** Smoke grenades: they arc out of the tubes, burst, and the wall they make hangs for twelve seconds. */
    private static void screen(FleetTank t, float[] v, float[] w) {
        var l = t.level(); var r = l.getRandom();
        if (t.tickCount > 10 && v[FleetTank.SALVOS] > w[FleetTank.SALVOS]) {
            t.screen = FleetTank.SCREEN; t.screenAt = t.cloud();
            for (int side = -1; side <= 1; side += 2) for (int i = 0; i < 5; i++) {
                V3 m = TankModel.onTurret(t.st, new V3(side * 1.4, t.spec().gunY + 0.3, 0.2)); Vec3 d = t.screenAt.subtract(m.x, m.y, m.z);
                double a = side * (0.25 + i * 0.28), c = Math.cos(a), s = Math.sin(a), k = 0.13;
                for (int j = 0; j < 6; j++) l.addAlwaysVisibleParticle(j == 0 ? Fx.FLAME : Fx.SMOKE, true, m.x, m.y, m.z, (d.x * c - d.z * s) * k * (1 - j * 0.1), 0.16, (d.x * s + d.z * c) * k * (1 - j * 0.1));
            }
        }
        if (t.screen <= 0) return;
        t.screen--;
        int age = FleetTank.SCREEN - t.screen, n = age > 9 && age < 16 ? 45 : t.screen > 60 ? 10 : 4;       // the grenades burst after half a second, then the wall is only kept up
        for (int i = 0; i < n; i++) {
            double a = r.nextDouble() * Math.PI * 2, q = Math.sqrt(r.nextDouble()) * 9.5;
            if (age < 10) break;
            l.addAlwaysVisibleParticle(i % 5 < 3 ? Fx.CAMPFIRE_COSY_SMOKE : WHITE, true, t.screenAt.x + Math.cos(a) * q, t.screenAt.y - 1.5 + r.nextDouble() * 4, t.screenAt.z + Math.sin(a) * q, r.nextGaussian() * 0.01, 0.006, r.nextGaussian() * 0.01);
        }
    }
    private static final net.minecraft.core.particles.DustParticleOptions WHITE = new net.minecraft.core.particles.DustParticleOptions(0xDADAD2, 4f);

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
            if (e instanceof TankEntity t && !com.monolith.f35b.client.sound.Hum.has(t)) for (TankSound.Layer l : TankSound.Layer.values()) com.monolith.f35b.client.sound.Hum.start(new TankSound(t, l));
    }

    private static void sound(TankEntity t, SoundEvent e, float vol, float pitch) {
        t.level().playLocalSound(t.getX(), t.getY() + 1, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false);
    }

    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }
    public static boolean engineOn() { return engine; }

    private TankClient() { }
}
