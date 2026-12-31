package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.mesh.PickupRenderer;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.Pickup;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.monolith.f35b.entity.PickupEntity.*;

/** Driving the pickups, riding in them and working their weapons. */
public final class PickupClient {
    /** The pickup this player sits in, in whatever seat, or null. */
    public static PickupEntity ride;
    public static int seat = -1;
    public static double range;
    public static Vec3 lookAt = Vec3.ZERO;

    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean engine, horn;
    private static int seated;

    public static void init() {
        EntityRendererRegistry.register(MonolithF35B.V9, PickupRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.ANGEL, PickupRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.SHAKAL, PickupRenderer::new);
        EntityRendererRegistry.register(MonolithF35B.SHERSHEN, PickupRenderer::new);
        for (var t : MonolithF35B.CONVOY) EntityRendererRegistry.register(t, PickupRenderer::new);
        PickupHud.register(); com.monolith.f35b.client.mesh.WheelClient.init(); GarageHud.init(); EntityRendererRegistry.register(MonolithF35B.CAR_LIFT, com.monolith.f35b.client.mesh.LiftRenderer::new);
        PickupEntity.clientDrive = PickupClient::drive;
        PickupEntity.clientEffects = PickupClient::effects;
        ClientTickEvents.START_CLIENT_TICK.register(PickupClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(PickupClient::after);
        // the driver and the gunner have their hands full; everybody else may shoot from the window
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> busy());
        UseItemCallback.EVENT.register((p, w, h) -> hands(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> hands(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> hands(p) ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    private static boolean hands(net.minecraft.world.entity.player.Player p) { return p.level().isClientSide() && p == Minecraft.getInstance().player && busy(); }
    public static boolean operator() { return ride != null && ride.operator() == Minecraft.getInstance().player; }
    /** True for the driver and the gunner. */
    public static boolean busy() { return ride != null && (seat == 0 || operator()); }
    public static boolean driving() { return ride != null && seat == 0; }
    public static boolean engineOn() { return engine; }
    /** Ticks since he sat down. */
    public static int since() { return seated; }

    private static void order(int what, int arg) { ClientPlayNetworking.send(new ModNetwork.PickupOrder(ride.getId(), what, arg)); }

    private static void tick(Minecraft mc) {
        PickupEntity t = mc.player != null && mc.player.getVehicle() instanceof PickupEntity k ? k : null;
        int s = t == null ? -1 : t.seatOf(mc.player);
        if (t != ride || s != seat) {
            if (ride != null) {
                ride.locallyControlled = false;
                ride.eye = 0;
                if (Sight.zoomed) mc.options.setCameraType(before);
                Sight.zoomed = false;
            }
            boolean in = t != null && t != ride;
            ride = t; seat = s; seated = 0; horn = false; range = -1;
            if (t == null) { com.monolith.f35b.client.cabin.Under.gone(mc); return; }
            if (s == 0) {
                t.locallyControlled = true; t.heard();
                engine = t.st.engine > 0.5;
                var m = t.getDeltaMovement();
                t.st.vel = new V3(m.x, m.y, m.z).mul(20); t.st.omega = V3.ZERO;
            }
            if (in || s >= 0) { mc.player.setYRot(t.st.q.mcYaw() - (s >= 0 ? (float) Math.toDegrees(t.spec.seats[s].yaw()) : 0)); mc.player.setXRot(t.spec.bike && s <= 0 ? 17 : 4); }
        }
        if (t == null || s < 0 || mc.isPaused()) return;
        seated++;
        Options o = mc.options;
        boolean hands = mc.screen == null;
        while (KeyBinds.HUD.consumeClick()) F35BClient.showHud = !F35BClient.showHud;
        while (KeyBinds.FLARES.consumeClick()) if (com.monolith.f35b.client.cabin.Under.has(t, mc.player)) { com.monolith.f35b.client.cabin.Under.flip(); sound(t, MonolithF35B.SND_SERVO, 0.5f, 0.7f); }
        while (KeyBinds.VTOL.consumeClick()) if (hands) order(O_SEAT, 0);
        while (KeyBinds.GEAR.consumeClick()) if (hands) order(O_LIGHTS, 0);
        while (KeyBinds.YAW_RIGHT.consumeClick()) if (hands) order(O_TRUNK, 0);
        while (KeyBinds.BRAKE.consumeClick()) if (hands) order(O_NPC, 0);
        while (KeyBinds.AFTERBURNER.consumeClick()) if (hands) order(O_RELOAD, 0);
        while (KeyBinds.ENGINE.consumeClick()) if (s == 0) startStop(t, !engine);
        boolean h = hands && s == 0 && KeyBinds.LIMITER.isDown();
        if (h != horn) { horn = h; order(O_HORN, h ? 1 : 0); }

        if (s == 0) {
            var c = t.in;
            c.drive = hands ? axis(o.keyUp, o.keyDown) : 0;
            c.turn = hands ? axis(o.keyLeft, o.keyRight) : 0;
            c.brake = hands && o.keyJump.isDown();
            c.trick = hands && t.spec.bike && KeyBinds.DOWN.isDown();
        t.solid().press = c.brake;
            if (c.drive != 0 && !engine && seated > 6) startStop(t, true);
            boolean jam = Jam.on(t);
            if (jam) c.drive = 0;
            c.engineOn = engine && !jam;
        }

        boolean gun = operator(), aim = gun && (t.spec.weapon == Pickup.HMG || t.spec.weapon == Pickup.ROCKETS) && hands && o.keyUse.isDown() && seated > 6;
        if (aim != Sight.zoomed) {
            if (aim) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); }
            else o.setCameraType(before);
        }
        Sight.tick(aim);
        com.monolith.f35b.client.cabin.Under.tick(mc, t);
        int e = aim ? 1 : 0;
        if (e != t.eye) { t.eye = e; if (range > 0) Sight.keepOn(mc.player, lookAt, t.eyeOf(s)); }
    }

    /** After everything has moved: where does the crosshair rest now. */
    private static void after(Minecraft mc) {
        if (ride != null && mc.player != null && operator() && !mc.isPaused()) {
            Vec3 eye = mc.player.getEyePosition(), far = eye.add(mc.player.getViewVector(1f).scale(500));
            ShellEntity.Hit h = ShellEntity.trace(ride.level(), mc.player, eye, far, ride);
            lookAt = h == null ? far : h.at();
            range = h == null ? -1 : lookAt.distanceTo(eye);
            ClientPlayNetworking.send(new ModNetwork.PickupAim(ride.getId(), lookAt.x, lookAt.y, lookAt.z, mc.screen == null && mc.options.keyAttack.isDown() && seated > 6));
        }
        lights(mc);
        sounds(mc);
    }

    private static void startStop(PickupEntity t, boolean on) {
        if (on && !engine) sound(t, MonolithF35B.SND_TANK_START, 0.4f, 1.9f);
        engine = on;
    }

    private static void drive(PickupEntity t) {
        t.simulate();
        if (t.spec.bike) stunts(t);
        t.fillVis();
        ClientPlayNetworking.send(new ModNetwork.PickupState(t.getId(), t.getX(), t.getY(), t.getZ(), (float) t.st.vel.x, (float) t.st.vel.y, (float) t.st.vel.z, t.vis.clone()));
        if (t.vis[HIT] > 6) BlastClient.shake = Math.max(BlastClient.shake, Math.min(2.5f, t.vis[HIT] * 0.12f));
    }

    // ------------------------------------------------------------------ tricks on two wheels
    /** What has just been done, for the display, and until when; the longest so far, by kind. */
    public static net.minecraft.network.chat.Component stunt;
    public static long stuntTill;
    private static final double[] BEST = {15, 12};
    private static final String[] WAY = {"stunt_back", "stunt_front"};

    private static void stunts(PickupEntity t) {
        var s = t.st;
        net.minecraft.network.chat.MutableComponent m = null; float tone = 1;
        if (s.flips != 0 || s.spins != 0) {
            int n = Math.abs(s.flips); String way = WAY[s.flips > 0 ? 0 : 1];
            m = n > 0 && s.spins > 0 ? TankHud.t("stunt_both") .copy() : n > 2 ? TankHud.t(way + "3", n).copy() : n > 0 ? TankHud.t(n == 2 ? way + "2" : way).copy() : TankHud.t("stunt_spin", s.spins * 360).copy();
            tone = 1.2f + 0.2f * Math.min(4, n + s.spins);
        } else for (int i = 0; i < 2; i++) {
            double d = i == 0 ? s.wheelie : s.leap;
            if (d < (i == 0 ? 15 : 12)) continue;
            m = TankHud.t(i == 0 ? "stunt_wheelie" : "stunt_leap", Math.round(d)).copy();
            if (d > BEST[i] + 0.5) { if (BEST[i] > 15) m.append(", ").append(TankHud.t("stunt_best")); BEST[i] = d; }
        }
        s.flips = s.spins = 0; s.wheelie = s.leap = 0;
        if (m == null) return;
        stunt = m; stuntTill = net.minecraft.util.Util.getMillis() + 2600;
        Minecraft.getInstance().getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP, tone, 0.7f));
    }

    // ------------------------------------------------------------------ headlights
    /** Light blocks that exist only in this client's copy of the world, moved along ahead of the car. Nothing is ever saved or sent. */
    private static final Map<Integer, List<BlockPos>> LIT = new HashMap<>();
    private static Level litIn;
    private static final double[] AHEAD = {4.5, 10, 17, 25};

    private static void lights(Minecraft mc) {
        if (mc.level != litIn) { LIT.clear(); litIn = mc.level; }
        if (mc.level == null || mc.player == null || mc.player.tickCount % 3 != 0) return;
        Map<Integer, List<BlockPos>> want = new HashMap<>();
        if (com.monolith.f35b.client.light.Shine.step() == 0) for (PickupEntity t : mc.level.getEntitiesOfClass(PickupEntity.class, mc.player.getBoundingBox().inflate(56))) {
            if (t.vis[LIGHTS] < 0.5f || want.size() >= 3 || (com.monolith.f35b.entity.Glass.dark(t) & 3) == 3) continue;
            List<BlockPos> l = new ArrayList<>();
            V3 a = t.at(0, Math.min(1.4, t.spec.cg + 0.3), t.spec.nose - 0.3), f = t.st.q.forward();
            for (double d : AHEAD) {
                BlockPos p = BlockPos.containing(a.x + f.x * d, a.y + f.y * d + 0.4, a.z + f.z * d);
                for (int up = 0; up < 3 && !free(mc.level, p); up++) p = p.above();
                if (!free(mc.level, p)) break;                                  // a wall stops the beam
                if (mc.level.getBrightness(LightLayer.SKY, p) - mc.level.getSkyDarken() < 11) l.add(p);
            }
            want.put(t.getId(), l);
        }
        Set<BlockPos> keep = new HashSet<>();
        want.values().forEach(keep::addAll);
        for (List<BlockPos> l : LIT.values()) for (BlockPos p : l) if (!keep.contains(p) && mc.level.getBlockState(p).is(Blocks.LIGHT)) mc.level.setBlock(p, Blocks.AIR.defaultBlockState(), 18);
        for (BlockPos p : keep) if (mc.level.getBlockState(p).isAir()) mc.level.setBlock(p, Blocks.LIGHT.defaultBlockState(), 18);
        LIT.clear();
        LIT.putAll(want);
    }
    private static boolean free(Level l, BlockPos p) { var s = l.getBlockState(p); return s.isAir() || s.is(Blocks.LIGHT) && LIT.values().stream().anyMatch(x -> x.contains(p)); }

    // ------------------------------------------------------------------ what everybody sees and hears
    private static void effects(PickupEntity t) {
        var level = t.level();
        var r = level.getRandom();
        float[] v = t.vis, w = t.visOld;
        if (t.tickCount > 5 && v[SHOTS] > w[SHOTS] && t.spec.weapon != Pickup.WATER) {
            V3 b = Pickup.bore(t.st, v[AZ], v[EL]);
            if (t.spec.weapon == Pickup.HMG) {
                V3 m = Pickup.onGun(t.spec, t.st, v[AZ], v[EL], 0, t.spec.muzzleY, t.spec.muzzleZ);
                sound(t, MonolithF35B.SND_HMG, 1f, 0.95f + r.nextFloat() * 0.1f);
                for (int i = 0; i < 4; i++) level.addParticle(Fx.FLAME, m.x + b.x * 0.15 * i, m.y + b.y * 0.15 * i, m.z + b.z * 0.15 * i, b.x * 0.10, b.y * 0.10, b.z * 0.10);
                level.addParticle(Fx.SMOKE, m.x, m.y, m.z, b.x * 0.08, 0.03, b.z * 0.08);
                if (t == ride) BlastClient.shake = Math.max(BlastClient.shake, operator() ? 0.35f : 0.15f);
            } else {
                V3 m = Pickup.onGun(t.spec, t.st, v[AZ], v[EL], 0, t.spec.hingeY, t.spec.pivotZ + 0.8);
                sound(t, MonolithF35B.SND_ROCKET, 1f, 0.95f + r.nextFloat() * 0.12f);
                for (int i = 0; i < 16; i++) { double k = 0.3 + r.nextDouble() * 0.7; level.addAlwaysVisibleParticle(i % 4 == 0 ? Fx.FLAME : i % 2 == 0 ? Fx.CLOUD : Fx.CAMPFIRE_COSY_SMOKE, true, m.x, m.y, m.z, -b.x * k + r.nextGaussian() * 0.06, -b.y * k + r.nextGaussian() * 0.06, -b.z * k + r.nextGaussian() * 0.06); }
                if (t == ride) BlastClient.shake = Math.max(BlastClient.shake, 0.5f);
            }
        }
        works(t, r);
        if (v[ENGINE] > 0.1f && r.nextFloat() < 0.10f + (v[RPM] - w[RPM] > 0.012f ? 0.5f : 0)) { V3 e = t.at(t.spec.bike ? 0.11 : -0.62, t.spec.bike ? 0.62 : 0.45, t.spec.tail + (t.spec.bike ? -0.2 : 0.05)); if (!t.spec.id.equals("motylek")) level.addParticle(Fx.SMOKE, e.x, e.y, e.z, 0, 0.02, 0); }
        float s = Math.abs(v[SPEED]);
        boolean slide = v[SKID] > 0.35f;
        int wheels = t.spec.axles.length * 2;
        if (v[AFLOAT] > 0.5f) {
            if (s > 0.6f) for (int i = 0; i < 6; i++) { V3 g = t.at((r.nextDouble() - 0.5) * 2 * t.spec.half, t.spec.draught, i < 3 ? t.spec.nose : t.spec.tail); level.addParticle(i % 2 == 0 ? Fx.SPLASH : Fx.BUBBLE_POP, g.x, g.y + 0.1, g.z, 0, 0.12, 0); }
        } else if (s > 4 || slide) for (int i = slide ? 0 : 2; i < wheels; i++) if ((slide || r.nextFloat() < s / 26f) && !(t.spec.bike && i % 2 == 0)) {
            V3 g = t.at(t.spec.bike ? 0 : (i % 2 == 0 ? -1 : 1) * t.spec.tx, 0.05, t.spec.axles[i / 2] + 0.2);
            BlockPos below = BlockPos.containing(g.x, g.y - 0.3, g.z);
            var state = level.getBlockState(below);
            if (state.isAir()) continue;
            V3 back = t.st.q.forward().mul(v[SPEED] > 0 ? -0.04 : 0.04);
            level.addParticle(new BlockParticleOption(Fx.BLOCK, state), g.x, g.y + 0.1, g.z, back.x * s, 0.12, back.z * s);
            if (slide || r.nextInt(5) == 0) level.addParticle(slide && !(t.spec.bike && r.nextInt(4) != 0) ? Fx.CAMPFIRE_COSY_SMOKE : Fx.POOF, g.x, g.y + 0.05, g.z, back.x, 0.015, back.z);
        }
        if (v[HORN] > 0.5f && (w[HORN] < 0.5f || t.tickCount % 17 == 0)) sound(t, MonolithF35B.SND_HORN, 0.9f, t.spec == Pickup.V9 ? 0.9f : (float) Math.max(0.55, Math.min(1.35, 1.75 - 0.27 * Math.log(t.spec.mass / 1000) / Math.log(2))));
    }

    /** Water in the air, chaff behind the header, the beacons. */
    private static void works(PickupEntity t, net.minecraft.util.RandomSource r) {
        float[] v = t.vis; var level = t.level();
        if (t.spec.siren && v[LIGHTS] > 1.5f && t.tickCount % 64 == 0) sound(t, MonolithF35B.SND_WAIL, 1f, t.spec.role == Pickup.COPS ? 1.12f : t.spec.role == Pickup.HEAL ? 1f : 0.86f);
        if (v[BUSY] < 0.5f) return;
        if (t.spec.weapon == Pickup.WATER) {
            V3 b = Pickup.bore(t.st, v[AZ], v[EL]), m = Pickup.onGun(t.spec, t.st, v[AZ], v[EL], 0, t.spec.muzzleY, t.spec.muzzleZ), g = b.mul(com.monolith.f35b.entity.Works.JET / 20);
            if (t.tickCount % 12 == 0) sound(t, MonolithF35B.SND_JET_WATER, 0.9f, 0.95f + r.nextFloat() * 0.1f);
            for (int i = 0; i < 9; i++) { double k = r.nextDouble(); level.addAlwaysVisibleParticle(Fx.DROP, true, m.x + g.x * k, m.y + g.y * k, m.z + g.z * k, g.x + r.nextGaussian() * 0.02, g.y + r.nextGaussian() * 0.02, g.z + r.nextGaussian() * 0.02); }
        } else if (t.spec.role == Pickup.REAP) {
            for (int i = 0; i < 3; i++) { V3 g = t.at((r.nextDouble() - 0.5) * 2, 1.4, t.spec.tail + 0.2); level.addParticle(new BlockParticleOption(Fx.BLOCK, Blocks.HAY_BLOCK.defaultBlockState()), g.x, g.y, g.z, 0, 0.05, 0); }
            if (t.tickCount % 14 == 0) sound(t, MonolithF35B.SND_TANK_TRACKS, 0.35f, 1.5f);
        } else if (t.spec.role == Pickup.TRENCH || t.spec.role == Pickup.DIG || t.spec.role == Pickup.DOZE) {
            V3 g = t.spec.role == Pickup.DIG ? null : t.at((r.nextDouble() - 0.5) * 2 * t.spec.wide, 0.3, t.spec.edge); if (g != null) level.addParticle(Fx.CLOUD, g.x, g.y, g.z, 0, 0.03, 0);
        }
    }

    private static void sounds(Minecraft mc) {
        if (mc.level == null || mc.player == null) return;
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering())
            if (e instanceof PickupEntity t && !com.monolith.f35b.client.sound.Hum.has(t)) for (boolean skid : new boolean[]{false, true}) com.monolith.f35b.client.sound.Hum.start(new PickupSound(t, skid));
    }

    static void sound(PickupEntity t, SoundEvent e, float vol, float pitch) { t.level().playLocalSound(t.getX(), t.getY() + 1, t.getZ(), e, SoundSource.NEUTRAL, vol, pitch, false); }
    private static double axis(KeyMapping a, KeyMapping b) { return (a.isDown() ? 1 : 0) - (b.isDown() ? 1 : 0); }

    private PickupClient() { }
}
