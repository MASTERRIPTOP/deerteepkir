package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.DroneRenderer;
import com.monolith.f35b.client.mesh.RampRenderer;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.RampEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.DroneModel;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import com.monolith.f35b.Fx;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.monolith.f35b.entity.DroneEntity.*;

/** The operator's console: the drone flies where he looks, or by itself. */
public final class DroneClient {
    public static DroneEntity drone;
    /** Map target, at most one. */
    public static final List<int[]> TARGETS = new ArrayList<>();
    public static final List<Entity> CONTACTS = new ArrayList<>();
    public static Entity prey;
    public static int lock;
    public static final int LOCKED = 8;
    public static double throttle = 1, range, signal = 1;
    public static Vec3 lookAt = Vec3.ZERO, home = Vec3.ZERO;
    /** Ticks of snow left on the screen after the picture is gone. */
    public static int lost;
    /** Snow from a jammer, 0..1. */
    public static float noise;
    /** Ticks of the white flash after a photo; name of the last one. */
    public static int flash;
    public static Component note = Component.empty();
    private static int shutter, noteLeft;
    private static void tell(Component m) { note = m; noteLeft = 70; }

    /** Heat picture, a missile or an interceptor on the way, drones ready to go along. */
    public static boolean thermal, incoming;
    public static int others;
    private static boolean attackWas, fireWas, held, lit;
    private static double nudge;
    private static Vec3 stand = Vec3.ZERO, post;
    private static long posted;
    private static int kept;
    /** The operator asks for the camera of a drone that may be far away: this is where he stays. */
    static void remember(Vec3 at) { post = at; posted = System.currentTimeMillis(); }

    private static int seated, exitHeld;
    private static CameraType before = CameraType.FIRST_PERSON, own = CameraType.FIRST_PERSON;

    public static void init() {
        for (var k : MonolithF35B.DRONES.values()) EntityRendererRegistry.register(k, DroneRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.RAMP, RampRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.CATAPULT, com.monolith.f35b.client.mesh.CatapultRenderer::new);
        SpaceClient.init(); EntityRendererRegistry.register(MonolithF35B.SMD, com.monolith.f35b.client.mesh.AirPostRenderer::new); EntityRendererRegistry.register(MonolithF35B.ROSA, com.monolith.f35b.client.mesh.AirPostRenderer::new);
        DroneHud.register();
        DroneEntity.clientFly = DroneClient::fly;
        DroneEntity.clientEffects = DroneClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(DroneClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(DroneClient::sounds);
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> drone != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof DroneEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof DroneEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof DroneEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static void tick(Minecraft mc) {
        if (lost > 0) lost--;
        if (mc.player != null && mc.player.getVehicle() == null) stand = mc.player.position();
        noise = noise < 0.03f ? 0 : noise * 0.93f;
        if (flash > 0) flash--;
        if (noteLeft > 0 && --noteLeft == 0) note = Component.empty();
        if (shutter > 0) shoot(mc);
        DroneEntity t = mc.player != null && mc.player.getVehicle() instanceof DroneEntity k && k.getControllingPassenger() == mc.player ? k : null;
        if (t != drone) {
            if (drone != null) {
                drone.locallyControlled = false;
                if (drone.st.phase == DroneModel.FLY) lost = 26;
                Sight.zoomed = false; thermal = incoming = held = false; nudge = 0;
                night(mc, false);
                mc.options.setCameraType(own);
            }
            drone = t;
            prey = null; lock = 0; CONTACTS.clear(); TARGETS.clear();
            if (t != null) {
                boolean air = t.tickCount < 3 || t.st.phase != DroneModel.RAIL;
                t.meet();
                air &= t.st.phase == DroneModel.FLY;
                if (System.currentTimeMillis() - posted < 5000) stand = post;
                t.locallyControlled = true;
                t.home = new V3(t.getX(), t.getY(), t.getZ()); t.st.drift = null;
                note = Component.empty();
                own = mc.options.getCameraType();
                seated = exitHeld = 0; throttle = 1; attackWas = fireWas = true; home = stand.distanceTo(t.position()) < 40 ? t.position() : stand; signal = 1; lost = 0;
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(-t.st.dir.x, t.st.dir.z)));
                mc.player.setXRot(t.spec.copter() ? 10 : air ? 12 : -6);
                TARGETS.addAll(TerminalScreen.routeOf(t.getId()));                                  // the program goes on where the terminal left it
                t.program = flat();
                if (!t.spec.civil() && t.auto == ROUTE && TARGETS.isEmpty()) t.auto = t.spec.plane() ? HOME : HAND;
            }
        }
        if (t == null || mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null, rail = t.st.phase == DroneModel.RAIL, hunter = t.spec.hunter(), civil = t.spec.civil(), copter = t.spec.copter();
        if (hands && !copter) throttle = Math.max(0, Math.min(1, throttle + (o.keyUp.isDown() ? 0.04 : 0) - (o.keyDown.isDown() ? 0.04 : 0)));
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.VTOL.consumeClick()) if (hands && !hunter) mc.setScreen(new FireMapScreen(BOARD));
        while (KeyBinds.YAW_RIGHT.consumeClick()) { TARGETS.clear(); if (civil) program(true, false); t.auto = HAND; t.leg = 0; prey = null; lock = 0; }
        // height: by hand it leans the nose, with the program running it changes the program
        double lift = !hands || rail || copter ? 0 : (KeyBinds.UP.isDown() || o.keyJump.isDown() ? 1 : 0) - (KeyBinds.DOWN.isDown() ? 1 : 0);
        nudge = lift;
        if (lift != 0 && t.auto == ROUTE) { t.cruise = Math.max(LOW, Math.min(HIGH, t.cruise + lift * (t.cruise > 60 ? 1.5 : 0.6))); held = true; if (seated % 6 == 0) height(t.cruise); }
        else if (held) { held = false; height(t.cruise); }
        while (KeyBinds.LIMITER.consumeClick()) { thermal = !thermal; RigClient.sound(t, MonolithF35B.SND_SERVO, 0.4f, 1.5f); }
        while (KeyBinds.AFTERBURNER.consumeClick()) if (t.arms > 0 && range > 0) ClientPlayNetworking.send(new ModNetwork.DroneShot(t.getId(), 0, lookAt.x, lookAt.y, lookAt.z));
        while (KeyBinds.COAX.consumeClick()) ClientPlayNetworking.send(new ModNetwork.DroneShot(t.getId(), 1, 0, 0, 0));
        incoming = false;
        for (ShellEntity m : mc.level.getEntitiesOfClass(ShellEntity.class, t.getBoundingBox().inflate(150), m -> m.kind() == ShellEntity.SAM)) {
            Vec3 to = t.position().subtract(m.position());
            if (to.normalize().dot(m.flight().normalize()) > 0.9) incoming = true;
        }
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof DroneEntity d && d != t && d.spec.hunter() && d.auto == CHASE && (int) d.ax == t.getId()) incoming = true;
        if (incoming && seated % 5 == 0) RigClient.sound(t, MonolithF35B.SND_SERVO, 0.9f, 1.9f);
        night(mc, thermal);
        if (t.spec.plane()) while (KeyBinds.GEAR.consumeClick()) if (t.st.phase == DroneModel.FLY) { if (t.auto == HOME) t.auto = HAND; else t.comeBack(); RigClient.sound(t, MonolithF35B.SND_SERVO, 0.7f, 1.4f); }
        if (copter && hands && t.auto != HAND && t.st.phase == DroneModel.FLY && t.st.age > 1.5 && (o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown())) t.auto = HAND;   // a push on the stick takes over
        if (copter) while (KeyBinds.GEAR.consumeClick()) if (t.st.phase == DroneModel.FLY) { t.auto = t.auto == HOME ? HAND : HOME; RigClient.sound(t, MonolithF35B.SND_SERVO, 0.7f, 1.4f); }
        while (KeyBinds.GEAR.consumeClick()) if (t.spec.chute() && t.st.phase == DroneModel.FLY && t.st.age > 2) { t.st.phase = DroneModel.CHUTE; t.auto = HAND; RigClient.sound(t, MonolithF35B.SND_SERVO, 1f, 0.6f); }

        boolean aim = hands && o.keyUse.isDown() && seated > 10;
        if (aim != Sight.zoomed) { if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); } else o.setCameraType(before); }
        Sight.tick(aim);
        t.eye = o.getCameraType().isFirstPerson() ? 0 : 1;

        while (KeyBinds.BRAKE.consumeClick()) { }
        boolean click = hands && o.keyAttack.isDown() && !attackWas && seated > 10, fire = hands && KeyBinds.BRAKE.isDown() && !fireWas && seated > 10;
        attackWas = hands && o.keyAttack.isDown(); fireWas = hands && KeyBinds.BRAKE.isDown();
        if (civil && click && !(rail && !t.spec.farm())) { if (t.spec.farm()) field(); else photo(); }
        if (rail && (click && !t.spec.farm() || hands && o.keyJump.isDown() && seated > 10)) start(t);
        if (seated % 20 == 0) others = civil ? 0 : swarmSize();
        if (t.spec.seeker()) armour(mc, t);
        if (hunter) {
            seek(mc, t);
            if (!rail && (click || fire)) { if (t.auto == CHASE) t.auto = HAND; else if (prey != null && lock >= LOCKED) { t.auto = CHASE; t.ax = prey.getId(); t.az = 0; RigClient.sound(t, MonolithF35B.SND_SERVO, 0.7f, 2f); } }
        } else if (civil) {
            if (fire) route();
        } else {
            if (fire) route();
            else if (click && !rail && t.st.phase == DroneModel.FLY) {                          // hit what is under the crosshair
                if (t.auto == SPOT || t.auto == CHASE) t.auto = HAND;
                else if (t.spec.plane()) { if (t.arms > 0 && range > 0) ClientPlayNetworking.send(new ModNetwork.DroneShot(t.getId(), 0, lookAt.x, lookAt.y, lookAt.z)); }
                else if (t.spec.seeker() && prey != null) { t.auto = CHASE; t.ax = prey.getId(); t.az = 0; RigClient.sound(t, MonolithF35B.SND_SERVO, 0.7f, 2f); }
                else if (range > 0) { t.auto = SPOT; t.ax = lookAt.x; t.ay = lookAt.y; t.az = lookAt.z; RigClient.sound(t, MonolithF35B.SND_SERVO, 0.7f, 1.7f); }
            }
        }
        signal = Math.max(0, 1 - Math.hypot(t.getX() - home.x, t.getZ() - home.z) / t.spec.range());
        exitHeld = o.keyShift.isDown() && seated > 15 ? exitHeld + 1 : 0;
        if (exitHeld == 9 || signal <= 0 && seated % 20 == 0) ClientPlayNetworking.send(new ModNetwork.LeaveJet(t.getId(), true));
    }

    /** The night channel of the camera, for this screen only; a real potion is left alone. */
    private static void night(Minecraft mc, boolean on) {
        if (mc.player == null) return;
        var fx = net.minecraft.world.effect.MobEffects.NIGHT_VISION;
        if (on && (lit ? seated % 100 == 0 : !mc.player.hasEffect(fx))) { mc.player.addEffect(new net.minecraft.world.effect.MobEffectInstance(fx, 600, 0, false, false, false)); lit = true; }
        else if (!on && lit) { mc.player.removeEffect(fx); lit = false; }
    }

    private static void start(DroneEntity t) {
        if (t.st.armed) return;
        t.st.armed = true;
        RigClient.sound(t, MonolithF35B.SND_SERVO, 0.8f, 0.8f);
    }

    // ------------------------------------------------------------------ peaceful work
    /** A clean picture of what the camera sees: the screen is wiped first, then the shutter goes. */
    public static void photo() { if (shutter == 0 && !Minecraft.getInstance().options.hideGui) { shutter = 5; Minecraft.getInstance().options.hideGui = true; } }

    private static void shoot(Minecraft mc) {
        if (--shutter > 0) return;
        net.minecraft.client.Screenshot.grab(mc.gameDirectory, mc.getMainRenderTarget(), m -> mc.execute(() -> tell(m)));
        mc.options.hideGui = false;
        flash = 5;
        if (drone != null) RigClient.sound(drone, MonolithF35B.SND_TANK_LOAD, 0.5f, 2f);
    }

    /** Looks for a bed around the farm drone, lays rows over it and goes. A second click stops the work. */
    public static void field() {
        DroneEntity t = drone;
        if (t.auto == ROUTE) { t.auto = HAND; return; }
        List<int[]> cells = new ArrayList<>();
        var p = new net.minecraft.core.BlockPos.MutableBlockPos();
        for (int x = t.getBlockX() - 48; x <= t.getBlockX() + 48; x++) for (int z = t.getBlockZ() - 48; z <= t.getBlockZ() + 48; z++) {
            if (!t.level().hasChunk(x >> 4, z >> 4)) continue;
            p.set(x, t.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, x, z), z);
            if (t.level().getBlockState(p).is(net.minecraft.tags.BlockTags.CROPS)) cells.add(new int[]{x, z});
        }
        int[] way = com.monolith.f35b.physics.Field.plan(cells, t.getX(), t.getZ(), 120);
        if (way.length == 0) {
            tell(Component.translatable("hud.monolith_f35b.no_field"));
            RigClient.sound(t, MonolithF35B.SND_SERVO, 0.4f, 0.6f); return; }
        TARGETS.clear();
        for (int i = 0; i < way.length; i += 2) TARGETS.add(new int[]{way[i], way[i + 1], (int) t.spec.cruise()});
        t.cruise = t.spec.cruise();
        program(true, false);
        t.auto = ROUTE;
        start(t);
    }

    /** Heights the program can be given, metres above ground. */
    private static final int[] HEIGHTS = {8, 15, 30, 60, 100, 160, 250};
    public static final int LOW = 5, HIGH = 400;
    public static final int POINTS = 10;

    /** Hands the program to the drone, here and on the server. */
    private static int[] flat() {
        int[] way = new int[TARGETS.size() * 3];
        for (int i = 0; i < TARGETS.size(); i++) System.arraycopy(TARGETS.get(i), 0, way, i * 3, 3);
        return way;
    }
    private static void program(boolean fromStart, boolean swarm) {
        DroneEntity t = drone;
        int[] way = flat();
        t.program = way;
        if (fromStart) t.restart();
        t.ay = Double.NaN;
        ClientPlayNetworking.send(new ModNetwork.DroneRoute(t.getId(), swarm, way.clone()));
    }

    /** Drones of this player's that would go along: strike drones on their rails within 48 blocks. */
    public static int swarmSize() {
        if (drone == null) return 0;
        return drone.level().getEntitiesOfClass(DroneEntity.class, drone.getBoundingBox().inflate(48), d -> d != drone && !d.spec.hunter() && d.st.phase == DroneModel.RAIL && !d.st.armed && d.getPassengers().isEmpty()).size();
    }
    public static void swarm() {
        if (drone == null || TARGETS.isEmpty() || drone.spec.hunter()) return;
        if (drone.auto != ROUTE) route();
        program(false, true);
    }

    /** Height for the next points; while the program runs, for everything still ahead. */
    public static void height(double h) {
        if (drone == null) return;
        drone.cruise = Math.max(LOW, Math.min(HIGH, h));
        if (drone.auto != ROUTE) return;
        for (int i = Math.min(drone.leg, TARGETS.size()); i < TARGETS.size(); i++) TARGETS.get(i)[2] = (int) Math.round(drone.cruise);
        program(false, false);
    }

    /** Off to fly the program by itself, straight from the rail if need be; the same key gives the controls back. */
    public static void route() {
        DroneEntity t = drone;
        if (t == null || t.spec.hunter() || t.st.phase == DroneModel.CHUTE) return;
        if (t.auto == ROUTE) { t.auto = HAND; return; }
        if (TARGETS.isEmpty()) return;
        program(t.leg >= TARGETS.size() - (t.spec.copter() ? 1 : 0), false);
        t.auto = ROUTE;
        start(t);
    }

    /** Adds a point to the program. The total length is limited by the fuel, not by the radio. */
    public static boolean mark(int x, int z) {
        if (drone == null) return false;
        double way = 0, px = home.x, pz = home.z;
        for (int[] a : TARGETS) { way += Math.hypot(a[0] - px, a[1] - pz); px = a[0]; pz = a[1]; }
        if (TARGETS.size() >= POINTS || way + Math.hypot(x - px, z - pz) > drone.spec.range() * 2.0) { RigClient.sound(drone, MonolithF35B.SND_SERVO, 0.4f, 0.6f); return false; }
        TARGETS.add(new int[]{x, z, (int) Math.round(drone.cruise)});
        if (drone.auto == ROUTE) program(false, false);
        RigClient.sound(drone, MonolithF35B.SND_SERVO, 0.4f, 1.8f);
        return true;
    }

    /** Seconds until the target at the present speed. */
    public static int seconds() {
        if (drone == null || TARGETS.isEmpty()) return 0;
        double way = 0, px = drone.getX(), pz = drone.getZ();
        for (int i = Math.min(drone.leg, TARGETS.size() - 1); i < TARGETS.size(); i++) { way += Math.hypot(TARGETS.get(i)[0] - px, TARGETS.get(i)[1] - pz); px = TARGETS.get(i)[0]; pz = TARGETS.get(i)[1]; }
        return (int) (way / Math.max(drone.spec.vMin(), drone.st.phase == DroneModel.FLY ? drone.st.speed : drone.spec.vMax()));
    }

    public static final FireMapScreen.Board BOARD = new FireMapScreen.Board() {
        public Entity vehicle() { return drone; }
        public V3 nose() { return drone.st.dir; }
        public List<int[]> targets() { return TARGETS; }
        public int min() { return 0; }
        public int max() { return drone.spec.range() * 2; }
        public boolean add(int x, int z) { return mark(x, z); }
        public void fire(boolean all) { if (!all) swarm(); else if (drone.auto != ROUTE) route(); }
        public int height() { return (int) Math.round(drone.cruise); }
        public void height(int h) { DroneClient.height(h); }
        public int others() { return swarmSize(); }
        public boolean ready() { return !TARGETS.isEmpty() && drone.auto != ROUTE; }
        public boolean launching() { return false; }
        public double reload() { return 0; }
        public Component ammo() { return drone.getName(); }
        public int rounds() { return 1; }
        public void swap() {
            int i = 0;
            while (i < HEIGHTS.length && HEIGHTS[i] <= drone.cruise) i++;
            DroneClient.height(HEIGHTS[i % HEIGHTS.length]);
        }
        public boolean single() { return true; }
        public boolean chain() { return true; }
        public Component swapText() { return Component.translatable("hud.monolith_f35b.drone_cruise", (int) drone.cruise); }
        public String fireKey() { return "drone_send"; }
    };

    private static boolean clear(Minecraft mc, Vec3 from, Vec3 to) {
        var h = mc.level.clip(new net.minecraft.world.level.ClipContext(from, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
        return h.getType() == net.minecraft.world.phys.HitResult.Type.MISS || h.getLocation().distanceTo(to) < 4;
    }

    /** The seeker of a loitering munition: the vehicle, soldier or creature closest to the crosshair. */
    private static void armour(Minecraft mc, DroneEntity t) {
        if (t.auto == CHASE) { prey = mc.level.getEntity((int) t.ax); return; }
        Entity was = prey;
        prey = null;
        if (t.st.phase != DroneModel.FLY) return;
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        double bestCos = Math.cos(Math.toRadians(Sight.zoomed ? 2 : 5));
        for (Entity e : mc.level.entitiesForRendering()) {
            boolean car = e instanceof com.monolith.f35b.entity.MonolithVehicle && !(e instanceof DroneEntity k && k.flying());
            if (e == t || e == mc.player || com.monolith.f35b.entity.Sides.hidden(e) || e.getVehicle() != null || !e.isAlive() || !car && (!(e instanceof net.minecraft.world.entity.LivingEntity) || com.monolith.f35b.entity.Sides.mob(e)) || e.distanceTo(t) > 350) continue;
            double cos = RigClient.middle(e).subtract(eye).normalize().dot(look) - (car ? 0 : 0.0008);
            if (cos > bestCos && clear(mc, eye, RigClient.middle(e))) { bestCos = cos; prey = e; }
        }
        if (prey != null) kept = 12;                                                    // a glimpse is enough, the picture shakes
        else if (was != null && was.isAlive() && --kept > 0 && RigClient.middle(was).subtract(eye).normalize().dot(look) > Math.cos(Math.toRadians(8))) prey = was;
    }

    /** The interceptor's camera picks out whatever flies near the crosshair. */
    private static void seek(Minecraft mc, DroneEntity t) {
        CONTACTS.clear();
        Vec3 eye = mc.player.getEyePosition(), look = mc.player.getViewVector(1f);
        Entity best = null; double bestCos = Math.cos(Math.toRadians(Sight.zoomed ? 4 : 9));
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == t || e == mc.player || !e.isAlive() || e.distanceTo(t) > 500 || !RigClient.airborne(mc, e)) continue;
            CONTACTS.add(e);
            double cos = RigClient.middle(e).subtract(eye).normalize().dot(look);
            if (cos > bestCos) { bestCos = cos; best = e; }
        }
        if (t.auto == CHASE) { Entity e = mc.level.getEntity((int) t.ax); prey = e; lock = e == null ? 0 : LOCKED; return; }
        if (best != prey) { prey = best; lock = 0; }
        if (prey != null && lock < LOCKED && ++lock == LOCKED) RigClient.sound(t, MonolithF35B.SND_SERVO, 0.5f, 2f);
    }

    /** Runs inside the drone's own entity tick. */
    private static void fly(DroneEntity t) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1f), far = eye.add(look.scale(400));
        ShellEntity.Hit h = ShellEntity.trace(t.level(), p, eye.add(look.scale(1)), far, t);
        lookAt = h == null ? far : h.at();
        range = h == null ? -1 : lookAt.distanceTo(eye);
        if (t.spec.copter()) {
            if (t.auto == HAND) stick(t, p.getYRot()); else t.autopilot();
            t.fillVis();
            ClientPlayNetworking.send(new ModNetwork.DroneState(t.getId(), t.getX(), t.getY(), t.getZ(), -9999, t.vis.clone()));
            return;
        }
        V3 want = t.auto == HAND ? new V3(look.x, look.y, look.z) : t.guidance();
        if (want == null) want = new V3(look.x, look.y, look.z);
        if (t.auto == HAND && nudge != 0) want = want.add(new V3(0, 0.55 * nudge, 0));
        t.simulate(want, t.auto == HOME || t.auto == LOITER || t.auto == ROUTE && t.spec.plane() ? t.gas : throttle);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.DroneState(t.getId(), t.getX(), t.getY(), t.getZ(), (float) (Double.isNaN(t.ay) ? -9999 : t.ay), t.vis.clone()));
    }

    /** Copter by hand: the mouse turns it, the walking keys move it, jump and sprint lift and lower it. */
    private static void stick(DroneEntity t, float yaw) {
        Options o = Minecraft.getInstance().options;
        boolean hands = Minecraft.getInstance().screen == null;
        double f = hands ? (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0) : 0, s = hands ? (o.keyLeft.isDown() ? 1 : 0) - (o.keyRight.isDown() ? 1 : 0) : 0;
        double u = hands ? (o.keyJump.isDown() || KeyBinds.UP.isDown() ? 1 : 0) - (o.keySprint.isDown() || KeyBinds.DOWN.isDown() ? 1 : 0) : 0;
        double a = Math.toRadians(yaw), fx = -Math.sin(a), fz = Math.cos(a), n = Math.max(1, Math.hypot(f, s)), v = t.spec.vMax() * (Sight.zoomed ? 0.3 : 1) / n;
        t.hover(new V3((fx * f + fz * s) * v, u * (u > 0 ? 6 : 4) * (Sight.zoomed ? 0.4 : 1), (fz * f - fx * s) * v), Math.atan2(-fx, -fz));
    }

    /** Horizon of the nose camera leans with the airframe. */
    public static float roll(float pt) {
        return drone == null || drone.spec.civil() || !Minecraft.getInstance().options.getCameraType().isFirstPerson() || drone.st.phase != DroneModel.FLY ? 0 : (float) (drone.st.bank * 0.6);
    }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(DroneEntity t) {
        var level = t.level();
        var r = level.getRandom();
        V3 back = t.q.forward().neg();
        boolean fly = t.st.phase == DroneModel.FLY;
        if (t.spec.jet() && t.vis[PROP] > 0.5f && t.st.phase != DroneModel.CHUTE) {
            V3 e = t.st.phase == DroneModel.RAIL && !t.locallyControlled ? new V3(t.getX(), t.getY(), t.getZ()) : new V3(t.getX(), t.getY(), t.getZ());
            e = e.add(t.q.rot(t.spec.pipe()));
            for (int i = 0; i < 2; i++) level.addAlwaysVisibleParticle(Fx.FLAME, true, e.x, e.y, e.z, back.x * 0.5, back.y * 0.5, back.z * 0.5);
            if (r.nextInt(3) == 0) level.addAlwaysVisibleParticle(Fx.SMOKE, true, e.x, e.y, e.z, back.x * 0.2, back.y * 0.2, back.z * 0.2);
            if (t.vis[ARMED] > 0.5f && t.vis[PROP] > 0.9f && t.st.age < 1.6) {                   // booster
                V3 b = new V3(t.getX(), t.getY(), t.getZ()).add(t.q.rot(t.spec.boosterPipe()));
                for (int i = 0; i < 22; i++) { double s = 0.2 + r.nextDouble() * 0.9; level.addAlwaysVisibleParticle(i % 4 == 0 ? Fx.FLAME : i % 2 == 0 ? Fx.CLOUD : Fx.CAMPFIRE_COSY_SMOKE, true, b.x, b.y, b.z, back.x * s + r.nextGaussian() * 0.07, back.y * s + r.nextGaussian() * 0.07, back.z * s + r.nextGaussian() * 0.07); }
            }
        } else if (t.spec.copter()) {
            if (t.spraying()) for (int i = 0; i < 9; i++) {
                V3 e = new V3(t.getX(), t.getY(), t.getZ()).add(t.q.rot(new V3((r.nextInt(5) - 2) * 0.3, -0.48, 0)));
                level.addParticle(i == 0 && r.nextBoolean() ? Fx.CLOUD : Fx.FALLING_WATER, e.x, e.y, e.z, r.nextGaussian() * 0.05, -0.16, r.nextGaussian() * 0.05);
            }
        } else if (!t.spec.electric() && t.vis[PROP] > 0.1f && r.nextInt(fly ? 5 : 2) == 0) {
            V3 e = new V3(t.getX(), t.getY(), t.getZ()).add(t.q.rot(t.spec.civil() ? new V3(0.12, -0.07, -0.18) : new V3(0.2, 0.1, t.spec.length() * 0.3)));
            level.addAlwaysVisibleParticle(Fx.SMOKE, true, e.x, e.y, e.z, back.x * 0.1, 0.01, back.z * 0.1);
        }
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof DroneEntity d && !com.monolith.f35b.client.sound.Hum.has(d)) com.monolith.f35b.client.sound.Hum.start(new DroneSound(d));
    }

    private DroneClient() { }
}
