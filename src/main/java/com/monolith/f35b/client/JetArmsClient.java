package com.monolith.f35b.client;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.AircraftEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.JetArms;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Posts;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The pilot's trigger finger: chooses a weapon, finds a target, opens the bay, works out where things will land. */
public final class JetArmsClient {
    public static int weapon;
    public static Entity target;
    public static float lock;
    /** Gun: where the shells go. Bombs: where one let go now would fall. */
    public static Vec3 mark, markOld;
    public static boolean bombsight, warned;

    private static int queued;
    private static boolean fireDown;
    private static CameraType before = CameraType.FIRST_PERSON;
    private static boolean useDown;
    private static int hold, wait, slip;
    /** The cargo ramp, on the ground. */
    static boolean ramp;

    public static void init() {
        ClientPreAttackCallback.EVENT.register((mc, player, clicks) -> F35BClient.localJet != null);
        UseItemCallback.EVENT.register((p, w, h) -> p.getVehicle() instanceof AircraftEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, w, h, r) -> p.getVehicle() instanceof AircraftEntity ? InteractionResult.FAIL : InteractionResult.PASS);
        UseEntityCallback.EVENT.register((p, w, h, e, r) -> p.getVehicle() instanceof AircraftEntity ? InteractionResult.FAIL : InteractionResult.PASS);
    }

    public static JetArms.Slot slot(AircraftEntity jet) { return jet.arms()[weapon]; }

    static void enter() { ramp = false; weapon = 0; target = null; lock = 0; mark = markOld = null; hold = wait = 0; useDown = true; warned = false; }
    /** Keeps the bomb bay open while the server lets go of the missiles. */
    static void doors(int ticks) { hold = Math.max(hold, ticks); }
    static void leave(Minecraft mc) { if (bombsight) mc.options.setCameraType(before); bombsight = false; Sight.zoomed = false; Sight.tick(false); target = null; mark = null; }

    static void tick(Minecraft mc, AircraftEntity jet, int seated) {
        var o = mc.options;
        boolean hands = mc.screen == null && seated > 24, use = hands && o.keyUse.isDown();
        if (use && !useDown) { weapon = (weapon + 1) % 3; lock = 0; target = null; mark = markOld = null; sound(jet, MonolithF35B.SND_SERVO, 0.4f, 1.6f); }
        useDown = use;
        JetArms.Slot s = slot(jet);
        jet.vis[AircraftEntity.WEAPON] = weapon;

        // Alt: the camera under the belly looks at the point of impact
        boolean look = hands && s.bomb() && !jet.st.onGround && KeyBinds.COAX.isDown() && mark != null;
        if (look != bombsight) {
            if (look) { before = o.getCameraType(); o.setCameraType(CameraType.FIRST_PERSON); } else o.setCameraType(before);
            bombsight = look;
        }
        Sight.tick(look);

        boolean jam = Jam.on(jet), trigger = hands && !jam && o.keyAttack.isDown();
        if (wait > 0) wait--;
        while (KeyBinds.FLARES.consumeClick()) ClientPlayNetworking.send(new ModNetwork.TankFire(jet.getId(), AircraftEntity.FLARES));
        jet.vis[AircraftEntity.GUNFIRE] = trigger && s.gun() && jet.ammo[weapon] > 0 ? 1 : 0;

        // one click is one shot: it waits for the doors, the button need not be held
        if (!s.bay() || s.map() || use || jam || jet.st.onGround || jet.ammo[weapon] <= 0) queued = 0;
        else if (trigger && !fireDown && jet.st.bays <= 0.75) queued = 60;
        else if (queued > 0) queued--;
        if (s.map() && trigger && !fireDown && !jet.st.onGround) MapClient.open(mc);
        fireDown = trigger;
        boolean shoot = (trigger || queued > 0) && !s.map();

        // the doors open by themselves and stay open for a moment after the last bomb
        if (s.bay() && !jet.st.onGround && (shoot || look)) hold = 30;
        else if (hold > 0) hold--;
        if (!jet.st.onGround || jet.st.vel.len() > 4) ramp = false;
        jet.ctl.baysOpen = hold > 0 || ramp;

        if (s.seeker()) seek(mc, jet, s); else { target = null; lock = 0; }
        if (shoot && !s.gun() && wait == 0 && jet.ammo[weapon] > 0 && !jet.st.onGround && (!s.bay() || jet.st.bays > 0.75)
                && (s.type() != JetArms.AAM || lock >= 1) && (s.type() != JetArms.AGM || lock >= 1 || target == null)) {
            wait = s.pause(); queued = 0;
            ClientPlayNetworking.send(new ModNetwork.TankFire(jet.getId(), weapon | (target == null ? 0 : target.getId() + 1) << 4));
        }

        warned = false;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof ShellEntity m && (m.kind() == ShellEntity.SAM || m.kind() == ShellEntity.SAM4 || m.kind() == ShellEntity.AGM)) {
            Vec3 d = jet.position().subtract(m.position());
            if (d.length() < 320 && m.tickCount > 3 && m.flight().normalize().dot(d.normalize()) > 0.9) warned = true;
        }
        if (warned && jet.tickCount % 4 == 0) sound(jet, MonolithF35B.SND_LOCK, 0.6f, 1.7f);
    }

    /** After the jet has moved: the sight picture for this tick. */
    static void aim(AircraftEntity jet) {
        JetArms.Slot s = slot(jet);
        markOld = mark;
        if (s.bomb()) {
            mark = jet.st.onGround ? null : ShellEntity.impact(jet.level(), jet, jet.mount(weapon, s.max() - jet.ammo[weapon]), jet.drift(), s.shell());
        } else if (s.gun() || s.rockets()) {
            int k = s.shell();
            V3 f = jet.mount(weapon, 0), v = jet.st.q.forward().mul(ShellEntity.SPEED[k]).add(jet.drift()).mul(0.05);
            Vec3 p = new Vec3(f.x, f.y, f.z);
            for (int i = 1; i <= 30; i++) {
                Vec3 q = p.add(v.x, v.y - 9.81 / 400 * ShellEntity.DROP[k] * i, v.z);
                ShellEntity.Hit h = i % 2 == 0 && i > 6 ? null : ShellEntity.trace(jet.level(), jet, p, q, jet);
                p = h == null ? q : h.at();
                if (h != null) break;
            }
            mark = p;
        } else mark = null;
        if (markOld == null || mark == null) markOld = mark;
    }

    private static void seek(Minecraft mc, AircraftEntity jet, JetArms.Slot s) {
        boolean air = s.type() == JetArms.AAM;
        V3 n = jet.st.q.forward(), eyes = jet.st.pos.add(n.mul(9));
        Vec3 look = new Vec3(n.x, n.y, n.z), eye = new Vec3(eyes.x, eyes.y, eyes.z);
        Entity best = null;
        double bc = Math.cos(Math.toRadians(air ? 32 : 26));
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == jet || e.getVehicle() instanceof MonolithVehicle || !e.isAlive() || !(air ? Sides.air(e) : Sides.armour(e))) continue;
            Vec3 d = middle(e).subtract(eye);
            double c = d.normalize().dot(look) + (e == target ? 0.05 : 0);
            if (d.length() < 340 && d.length() > 12 && c > bc && Posts.sees(mc.level, mc.player, eye, middle(e))) { bc = c; best = e; }
        }
        if (best == null && target != null && target.isAlive() && ++slip < 12) best = target; else if (best != null) slip = 0;
        if (best != target) lock = 0;
        target = best;
        if (best == null) { lock = 0; return; }
        float was = lock;
        lock = Math.min(1, lock + 0.05f);
        if (lock >= 1 ? jet.tickCount % 3 == 0 : (int) (was * 5) != (int) (lock * 5)) sound(jet, MonolithF35B.SND_LOCK, 0.35f, lock >= 1 ? 1.35f : 0.9f);
    }

    static Vec3 middle(Entity e) { return e instanceof AircraftEntity ? e.position() : e.position().add(0, e.getBbHeight() * 0.45, 0); }

    private static void sound(AircraftEntity jet, net.minecraft.sounds.SoundEvent e, float vol, float pitch) {
        jet.level().playLocalSound(jet.getX(), jet.getY(), jet.getZ(), e, SoundSource.PLAYERS, vol, pitch, false);
    }

    private JetArmsClient() { }
}
