package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.MeshRenderer;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.HashSet;
import java.util.Set;

public class F35BClient implements ClientModInitializer {

    /** The jet this player is flying, or null. Camera, HUD and sounds all look here. */
    public static AircraftEntity localJet;
    /** What I may do in it: fly it, work its weapons. */
    public static boolean flies, guns;
    public static boolean mouseAim, showHud = true;
    /** Where the player was looking when he strapped in; head movement is measured from it. */
    public static float headBase;

    private static double throttle, stickP, stickR, stickY;
    private static boolean vtol, gearUp, brake, engine, afterburner, leaving, limiterOff;
    private static int seated, exitHeld;

    @Override
    public void onInitializeClient() {
        KeyBinds.init();
        com.monolith.f35b.guard.GuardNetClient.registerClient();
        EntityRendererRegistry.register(MonolithF35B.F35B, ctx -> new MeshRenderer(ctx, "f35b", 1.8f));
        EntityRendererRegistry.register(MonolithF35B.SU57, ctx -> new MeshRenderer(ctx, "su57", 2.0f));
        EntityRendererRegistry.register(MonolithF35B.SU47, ctx -> new MeshRenderer(ctx, "su47", 2.15f));
        EntityRendererRegistry.register(MonolithF35B.A10, ctx -> new MeshRenderer(ctx, "a10", 1.95f));
        EntityRendererRegistry.register(MonolithF35B.B2, ctx -> new MeshRenderer(ctx, "b2", 3.05f));
        for (var k : com.monolith.f35b.entity.JetKind.ALL.values()) EntityRendererRegistry.register(MonolithF35B.JETS.get(k.id), ctx -> new MeshRenderer(ctx, k.id, k.cg));
        JetArmsClient.init();
        JetHud.register();
        CrewClient.init();
        com.monolith.f35b.client.act.ActClient.init();
        TankClient.init();
        HeliClient.init();
        LunClient.init();
        ShipClient.init();
        TruckClient.init();
        RigClient.init();
        PickupClient.init();
        JamClient.init();
        PhysClient.init();
        TracksClient.init();
        LapClient.init();
        DroneClient.init();
        ArmsClient.init();
        TerminalScreen.setup();
        com.monolith.f35b.client.suit.Visor.init();
        FactoryScreen.setup();
        HullClient.init();
        Land.init();
        FxClient.init();
        AircraftEntity.clientFly = F35BClient::fly;
        AircraftEntity.clientTouchdown = F35BClient::touchdown;
        AutoClient.init(); OilClient.init(); Optics.init(); com.monolith.f35b.client.menu.Menu.init(); com.monolith.f35b.client.os.Os.init(); Entry.init(); GunClient.init(); com.monolith.f35b.client.tech.TechClient.init(); com.monolith.f35b.client.kit.KitClient.init(); com.monolith.f35b.client.life.LifeClient.init();
        com.monolith.f35b.block.Army.CLEAR.forEach((b, glass) -> net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap.putBlock(b, glass ? net.minecraft.client.renderer.chunk.ChunkSectionLayer.TRANSLUCENT : net.minecraft.client.renderer.chunk.ChunkSectionLayer.CUTOUT));
        ClientTickEvents.START_CLIENT_TICK.register(F35BClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(com.monolith.f35b.client.cabin.Gauges::tick);
        ClientTickEvents.END_CLIENT_TICK.register(F35BClient::tickSounds);
        ClientTickEvents.END_CLIENT_TICK.register(KillCam::tick); ClientTickEvents.END_CLIENT_TICK.register(SceneScreen::step);
    }

    /** Before the world ticks: read the controls. The jet itself flies in its own entity tick. */
    private static void tick(Minecraft mc) {
        AircraftEntity jet = mc.player != null && mc.player.getVehicle() instanceof AircraftEntity j
                && (j.getControllingPassenger() == mc.player || j.seats().acts(Seats.GUNNER) == mc.player) ? j : null;
        boolean fl = jet != null && jet.getControllingPassenger() == mc.player, gu = jet != null && jet.seats().acts(Seats.GUNNER) == mc.player;
        if (jet == localJet && jet != null && (fl != flies || gu != guns)) {      // the same machine, another job: the hands stay where they are
            if (fl && !flies) {                                                   // I sit down at the controls of a machine that is already somewhere
                throttle = jet.st.onGround ? 0 : clamp(jet.st.n1, 0, 1); stickP = stickR = stickY = 0; vtol = false; afterburner = false; leaving = false; limiterOff = false;
                brake = jet.st.onGround; gearUp = jet.st.gear < 0.5; engine = jet.st.engine > 0.5; seated = 0; exitHeld = 0;
            }
            flies = fl; guns = gu;
            jet.locallyControlled = fl;
            JetArmsClient.leave(mc); JetArmsClient.enter();
        }
        if (jet != localJet) {
            if (localJet != null) { localJet.locallyControlled = false; JetArmsClient.leave(mc); }
            localJet = jet; flies = fl; guns = gu;
            if (jet == null) return;
            if (fl) jet.heard();                      // a machine that has only just come: as the server gave it
            jet.locallyControlled = fl;               // take over exactly what is there
            if (fl) AutoClient.adopt(jet);
            throttle = 0; stickP = stickR = stickY = 0; seated = 0; exitHeld = 0;
            vtol = false; afterburner = false; leaving = false; limiterOff = false;
            brake = true; gearUp = jet.st.gear < 0.5; engine = jet.st.engine > 0.5;
            JetArmsClient.enter();
            headBase = mc.player.getYRot();
            mc.player.setXRot(4f);
        }
        if (jet == null || mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        if (!flies) { officer(mc, jet, o); return; }

        while (KeyBinds.ENGINE.consumeClick()) {
            engine = !engine;
            if (engine) sound(jet, MonolithF35B.SND_START, 1f, 1f);
        }
        while (KeyBinds.GEAR.consumeClick()) if (!jet.st.onGround) { gearUp = !gearUp; servo(jet); } else if (jet instanceof com.monolith.f35b.entity.Holder c && c.hold() != null) { JetArmsClient.ramp = !JetArmsClient.ramp; servo(jet); }
        while (KeyBinds.BRAKE.consumeClick()) if (jet.st.onGround) brake = !brake;
        while (KeyBinds.AFTERBURNER.consumeClick()) { afterburner = !afterburner && jet.airframe().hasBurner(); if (afterburner || !jet.airframe().hasBurner()) throttle = 1; }
        while (KeyBinds.MOUSE_AIM.consumeClick()) { mouseAim = !mouseAim; }
        while (KeyBinds.HUD.consumeClick()) showHud = !showHud;
        while (KeyBinds.VTOL.consumeClick()) if (jet.canAuto()) AutoClient.key(mc, jet); else {
            vtol = !vtol; afterburner = false; servo(jet);
            if (!vtol) throttle = jet.st.onGround ? 0 : 1;       // flying away needs full power
        }
        limiterOff = KeyBinds.LIMITER.isDown();

        // one pair of keys: throttle in normal flight, climb and descend in the hover
        double lift = axis(KeyBinds.UP, KeyBinds.DOWN);
        if (jet.st.hoverMode || vtol) jet.ctl.climb = lift;
        else {
            jet.ctl.climb = 0;
            throttle = clamp(throttle + lift * 0.02, 0, 1);
            if (throttle < 0.98) afterburner = false;
        }

        double p, r, y = axis(KeyBinds.YAW_RIGHT, KeyBinds.YAW_LEFT);
        if (mouseAim && !jet.st.hoverMode) {
            double yr = Math.toRadians(mc.player.getYRot()), xr = Math.toRadians(mc.player.getXRot());
            V3 aim = jet.st.q.inv(new V3(-Math.sin(yr) * Math.cos(xr), -Math.sin(xr), Math.cos(yr) * Math.cos(xr)));
            double off = Math.atan2(aim.x, Math.max(0.02, aim.y + 0.12));       // bank towards the target
            double far = clamp(Math.hypot(aim.x, aim.y) * 6, 0, 1);
            p = clamp(aim.y * 3.0, -1, 1);
            r = clamp(off * 1.3 * far - Math.toRadians(jet.st.q.bankDeg()) * (1 - far), -1, 1);
            y += clamp(aim.x * 0.6, -0.4, 0.4);
            if (o.keyLeft.isDown() || o.keyRight.isDown()) r = axis(o.keyRight, o.keyLeft);
            if (limiterOff && (o.keyDown.isDown() || o.keyUp.isDown())) p = axis(o.keyDown, o.keyUp);      // a figure beyond the stall is pulled by hand, also by a pilot who flies by pointing
        } else {
            p = axis(o.keyDown, o.keyUp);                                       // S pulls, W pushes
            r = axis(o.keyRight, o.keyLeft);
        }
        // a key is all or nothing, a stick is not: move it over a fifth of a second
        stickP = slew(stickP, p); stickR = slew(stickR, r); stickY = slew(stickY, y);

        var c = jet.ctl;
        c.pitch = stickP; c.roll = stickR; c.yaw = clamp(stickY, -1, 1);
        c.throttle = throttle; c.afterburner = afterburner; c.engineOn = engine && !com.monolith.f35b.entity.Jam.on(jet);
        c.stovlLever = vtol ? 1 : 0; c.gearUp = gearUp && !vtol;
        c.brake = jet.st.onGround ? brake : KeyBinds.BRAKE.isDown();
        c.highAlpha = limiterOff; c.fcsOn = true;

        if (mouseAim) {                                                          // the head follows the aim, as far as a neck goes
            double yr = Math.toRadians(mc.player.getYRot()), xr = Math.toRadians(mc.player.getXRot());
            V3 look = jet.st.q.inv(new V3(-Math.sin(yr) * Math.cos(xr), -Math.sin(xr), Math.cos(yr) * Math.cos(xr)));
            jet.headY = (float) clamp(Math.toDegrees(Math.atan2(look.x, -look.z)), -82, 82); jet.headX = (float) clamp(-Math.toDegrees(Math.asin(clamp(look.y, -1, 1))), -65, 58);
        } else { jet.headY = net.minecraft.util.Mth.clamp(net.minecraft.util.Mth.wrapDegrees(mc.player.getYRot() - headBase), -82, 82); jet.headX = net.minecraft.util.Mth.clamp(mc.player.getXRot(), -65, 58); }
        if (AutoClient.tick(mc, jet, seated)) { stickP = stickR = stickY = 0; afterburner = false; vtol = false; }
        if (guns) JetArmsClient.tick(mc, jet, seated);
        else {                                                                   // the weapons officer has the stores: his doors, his choice
            Seats crew = jet.seats();
            while (KeyBinds.FLARES.consumeClick()) ClientPlayNetworking.send(new ModNetwork.TankFire(jet.getId(), AircraftEntity.FLARES));
            if (!jet.st.onGround || jet.st.vel.len() > 4) JetArmsClient.ramp = false;
            jet.vis[AircraftEntity.WEAPON] = Math.max(0, Math.min(2, crew.chosen(Seats.GUN)));
            JetArmsClient.weapon = (int) jet.vis[AircraftEntity.WEAPON];                  // my sight shows what he has picked: I fly the run
            jet.vis[AircraftEntity.GUNFIRE] = 0;
            jet.ctl.baysOpen = crew.held(Seats.GUN, Seats.THIRD) || JetArmsClient.ramp;
        }
        // parked in creative mode: the tanks fill up while the ground crew hangs new bombs
        if (jet.st.onGround && jet.st.vel.len() < 0.6 && mc.player.hasInfiniteMaterials()) jet.st.fuel = Math.min(jet.airframe().fuelMax, jet.st.fuel + jet.airframe().fuelMax * 0.01);
        // getting out: the sneak key stops being "vanish" and becomes "open up, then climb down"
        boolean stopped = jet.st.onGround && jet.st.tas < 1.0;
        if (o.keyShift.isDown() && stopped && seated > 30) { leaving = true; engine = false; vtol = false; throttle = 0; }
        boolean walk = jet.auto.on() && !jet.st.onGround && jet instanceof com.monolith.f35b.entity.Holder ch && ch.hold() != null;
        if (walk && o.keyShift.isDown() && seated > 30 && exitHeld == 12) { AutoClient.send(jet); ClientPlayNetworking.send(new ModNetwork.LeaveJet(jet.getId(), false)); }
        if (!stopped) leaving = false;
        c.canopyOpen = leaving || seated < 22;                   // closes over the pilot by itself
        if (seated == 22) servo(jet);
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(jet.getId(), true));    // 3 s: get out anywhere
        else if (leaving && jet.st.canopy > 0.92) ClientPlayNetworking.send(new ModNetwork.LeaveJet(jet.getId(), false));
    }

    /** The second seat: the stores, the sights and the map are mine, the flying is not. */
    private static void officer(Minecraft mc, AircraftEntity jet, Options o) {
        for (var k : new net.minecraft.client.KeyMapping[]{KeyBinds.ENGINE, KeyBinds.GEAR, KeyBinds.BRAKE, KeyBinds.AFTERBURNER, KeyBinds.MOUSE_AIM, KeyBinds.VTOL}) while (k.consumeClick()) { }
        while (KeyBinds.HUD.consumeClick()) showHud = !showHud;
        JetArmsClient.ramp = false;
        // the instruments in front of me: nobody flies it on this side, so they are read off what the aircraft does
        V3 v = new V3((jet.getX() - jet.xo) * 20, (jet.getY() - jet.yo) * 20, (jet.getZ() - jet.zo) * 20);
        jet.st.pos = new V3(jet.getX(), jet.getY(), jet.getZ()); jet.st.vel = v; jet.st.tas = v.len(); jet.st.vsi = v.y;
        jet.st.aglM = jet.getY() - jet.airframe().bellyClearance - mc.level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(jet.getX()), (int) Math.floor(jet.getZ()));
        throttle = clamp(jet.st.n1, 0, 1); engine = jet.st.engine > 0.5; afterburner = jet.ctl.afterburner;
        JetArmsClient.tick(mc, jet, seated);
        JetArmsClient.aim(jet);
        ClientPlayNetworking.send(new ModNetwork.CrewAim(jet.getId(), Seats.GUN, jet.getX(), jet.getY(), jet.getZ(), Seats.LIVE | (jet.ctl.baysOpen ? Seats.THIRD : 0) | JetArmsClient.weapon << 8));
        exitHeld = o.keyShift.isDown() ? exitHeld + 1 : 0;
        if (seated > 30) {
            if (exitHeld == 12) ClientPlayNetworking.send(new ModNetwork.CrewSeat(jet.getId(), -2));
            else if (exitHeld == 60) ClientPlayNetworking.send(new ModNetwork.LeaveJet(jet.getId(), true));
        }
    }

    /** Called from the entity tick of the jet we are flying. */
    private static void fly(AircraftEntity jet) {
        boolean air = !jet.st.onGround;
        boolean auto = jet.auto.on();
        if (auto) { jet.autoStep(); throttle = jet.ctl.throttle; gearUp = jet.ctl.gearUp; engine = true; brake = jet.ctl.brake && jet.st.onGround; }
        jet.simulate(0.05);
        if (auto) AutoClient.after(jet, true);
        JetArmsClient.aim(jet);
        if (air && jet.st.onGround) brake = false;               // never touch down with locked wheels
        ClientPlayNetworking.send(ModNetwork.JetState.of(jet));
    }

    // ------------------------------------------------------------------ sound
    private static final Set<Integer> SOUNDING = new HashSet<>();

    private static void tickSounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) { SOUNDING.clear(); return; }
        SOUNDING.removeIf(id -> !(mc.level.getEntity(id) instanceof AircraftEntity));
        for (AircraftEntity jet : mc.level.getEntitiesOfClass(AircraftEntity.class, mc.player.getBoundingBox().inflate(200)))
            {
            gunEffects(jet); vapour(jet);
            if (SOUNDING.add(jet.getId()))
                for (JetSound.Layer l : JetSound.Layer.values())
                    if ((l != JetSound.Layer.FAN || jet.airframe().hasLiftSystem()) && (l != JetSound.Layer.GATLING || jet.arms()[0].type() == com.monolith.f35b.entity.JetArms.GATLING)) mc.getSoundManager().play(new JetSound(jet, l));
            }
    }

    /** Flash, smoke and noise of a gun somebody is firing. */
    /** Pulled hard through the air, a wing makes its own cloud: over the roots, where the flow lets go, and in two threads off the tips. On every jet in sight, whoever flies it. */
    private static void vapour(AircraftEntity jet) {
        float steep = jet.vis[AircraftEntity.LEF];                                        // the leading edges go down with the angle the air meets the wing at, and every client is told of them
        double vx = jet.getX() - jet.xOld, vy = jet.getY() - jet.yOld, vz = jet.getZ() - jet.zOld, speed = Math.sqrt(vx * vx + vy * vy + vz * vz) * 20;
        if (steep < 0.8f || speed < 42 || speed > 400 || jet.st.onGround) return;
        var l = jet.level(); var r = l.getRandom(); var q = jet.st.q; double half = jet.airframe().span * 0.5, much = Math.min(1, (speed - 42) / 45) * (steep - 0.8) * 5;
        for (int i = 0, n = (int) Math.ceil(much * 7); i < n; i++) {
            V3 p = q.rot(new V3((i % 2 == 0 ? -1 : 1) * half * (0.16 + 0.3 * r.nextDouble()), 0.45 + 0.5 * r.nextDouble(), 0.4 + 2.2 * r.nextDouble())); double back = r.nextDouble();
            l.addAlwaysVisibleParticle(com.monolith.f35b.Fx.CLOUD, true, jet.getX() + p.x - vx * back, jet.getY() + p.y - vy * back, jet.getZ() + p.z - vz * back, vx * 0.55, vy * 0.55 + 0.01, vz * 0.55);
        }
        if (much > 0.3) for (int s = -1; s <= 1; s += 2) { V3 p = q.rot(new V3(s * half, 0.1, 1.2)); l.addAlwaysVisibleParticle(com.monolith.f35b.Fx.CLOUD, true, jet.getX() + p.x, jet.getY() + p.y, jet.getZ() + p.z, vx * 0.2, vy * 0.2, vz * 0.2); }
    }
    private static void gunEffects(AircraftEntity jet) {
        boolean fire = jet.vis[AircraftEntity.GUNFIRE] > 0.5f, was = jet.visOld[AircraftEntity.GUNFIRE] > 0.5f;
        boolean gatling = jet.arms()[0].type() == com.monolith.f35b.entity.JetArms.GATLING;
        if (gatling && was && !fire) sound(jet, MonolithF35B.SND_GAU8_END, 1f, 1f);
        if (!fire) return;
        V3 m = jet.mount(0, 0), v = jet.drift().mul(0.05), n = jet.st.q.forward();
        var l = jet.level(); var r = l.getRandom();
        if (jet.arms()[0].type() == com.monolith.f35b.entity.JetArms.SPRAY) {                          // a mist from the pipe behind the lower wing
            if (jet.tickCount % 12 == 0) sound(jet, MonolithF35B.SND_JET_WATER, 0.6f, 1.3f);
            V3 side = jet.st.q.right();
            for (int i = 0; i < 26; i++) { double s = (r.nextDouble() * 2 - 1) * 6.6; l.addAlwaysVisibleParticle(com.monolith.f35b.Fx.DROP, true, m.x + side.x * s, m.y + side.y * s, m.z + side.z * s, v.x * 0.75 + r.nextGaussian() * 0.03, v.y - 0.08, v.z * 0.75 + r.nextGaussian() * 0.03); }
            return;
        }
        if (!gatling && jet.tickCount % 2 == 0) sound(jet, MonolithF35B.SND_HELI_CANNON, 0.9f, 1.08f + r.nextFloat() * 0.08f);
        for (int i = 0; i < (gatling ? 4 : 1); i++)
            l.addAlwaysVisibleParticle(com.monolith.f35b.Fx.FLAME, m.x + n.x * i * 0.5, m.y + n.y * i * 0.5, m.z + n.z * i * 0.5, v.x + n.x * 0.3, v.y + n.y * 0.3, v.z + n.z * 0.3);
        for (int i = 0; i < (gatling ? 3 : 1); i++)
            l.addAlwaysVisibleParticle(gatling ? com.monolith.f35b.Fx.CAMPFIRE_COSY_SMOKE : com.monolith.f35b.Fx.SMOKE, true, m.x + r.nextGaussian() * 0.3, m.y - 0.3, m.z + r.nextGaussian() * 0.3, v.x * 0.5, v.y * 0.5 - 0.02, v.z * 0.5);
    }

    private static void touchdown(AircraftEntity jet) {
        float vs = jet.vis[AircraftEntity.TOUCH_VS];
        if (vs < 0.15f) return;
        if (vs < 3f) sound(jet, MonolithF35B.SND_TOUCH, 0.25f + vs * 0.2f, 1.05f);
        else sound(jet, MonolithF35B.SND_TOUCH_HARD, Math.min(1f, 0.5f + vs * 0.08f), 1f);
    }

    private static void servo(AircraftEntity jet) { sound(jet, MonolithF35B.SND_SERVO, 0.6f, 1f); }

    private static void sound(AircraftEntity jet, SoundEvent e, float vol, float pitch) {
        jet.level().playLocalSound(jet.getX(), jet.getY(), jet.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false);
    }

    private static double axis(KeyMapping plus, KeyMapping minus) { return (plus.isDown() ? 1 : 0) - (minus.isDown() ? 1 : 0); }
    private static double slew(double cur, double to) { return cur + clamp(to - cur, -0.25, 0.25); }
    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    public static boolean brakeOn() { return brake; }
    public static boolean vtolOn() { return vtol; }
    public static boolean engineOn() { return engine; }
    public static double throttle() { return throttle; }
}
