package com.monolith.f35b.client.kit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.client.KeyBinds;
import com.monolith.f35b.client.os.Os;
import com.monolith.f35b.kit.Chute;
import com.monolith.f35b.kit.Kit;
import com.monolith.f35b.kit.Scuba;
import com.monolith.f35b.physics.Dynamics;
import com.monolith.f35b.physics.V3;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.CameraType;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.monolith.f35b.client.os.Os.L;

/**
 * The parachute in the hands of whoever hangs under it, and what he reads off his kit.
 * A canopy is flown like the body is walked, on this side: it turns to where he looks, the forward key lets it run, the back key brakes,
 * the jump key held is the flare before the ground. Falling with a rig on the back he lies on the air and goes where he looks; the jump key pulls.
 */
public final class KitClient {
    private static int was, age, flare, sentBrake;
    private static float heading, turn;
    private static double fwd, sink, trackX, trackZ, agl = 160;
    private static boolean jumpWas, switched, falling;
    private static CameraType before = CameraType.FIRST_PERSON;
    private static Wind sound;
    private static int air = Scuba.FULL, depth;

    private KitClient() { }

    public static void init() {
        ClientTickEvents.START_CLIENT_TICK.register(KitClient::tick);
        HudElementRegistry.addLast(MonolithF35B.id("kit_hud"), KitClient::hud);
    }

    /** For the tests. */
    public static double forward() { return fwd; }
    public static double height() { return agl; }

    private static boolean airborne(LocalPlayer p) { return !p.onGround() && !p.isInWater() && !p.isInLava() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying() && !p.onClimbable(); }
    private static double below(LocalPlayer p) {
        Vec3 a = p.position();
        BlockHitResult h = p.level().clip(new ClipContext(a, a.add(0, -160, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        return h.getType() == HitResult.Type.MISS ? 160 : a.y - h.getLocation().y;
    }
    private static void view(Minecraft mc, boolean on) {
        if (on) { if (!switched && mc.options.getCameraType().isFirstPerson()) { before = mc.options.getCameraType(); mc.options.setCameraType(CameraType.THIRD_PERSON_BACK); switched = true; } }
        else if (switched) { switched = false; if (mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK) mc.options.setCameraType(before); }
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { was = 0; falling = false; switched = false; return; }
        int st = Kit.state(p);
        while (KeyBinds.LAMP.consumeClick()) if ((st & Kit.LAMP) != 0) Os.send("kit.lamp");
        if (mc.isPaused()) return;
        if (p.tickCount % 10 == 0 && (st & Kit.SCUBA) != 0) {
            int best = -1; var v = p.getInventory();
            for (int i = 0, n = v.getContainerSize(); i < n; i++) { ItemStack s = v.getItem(i); if (s.is(Kit.AQUALUNG)) best = Math.max(best, s.getOrDefault(Kit.DATA, Scuba.FULL)); }
            air = Math.max(0, best); depth = Scuba.depth(p);
        }
        int canopy = st & Kit.CANOPY, old = was & Kit.CANOPY;
        was = st;
        boolean jump = mc.options.keyJump.isDown() && mc.screen == null, sneak = mc.options.keyShift.isDown(), pressed = jump && !jumpWas;
        jumpWas = jump;
        boolean up = airborne(p);
        if (up && p.tickCount % 2 == 0) agl = below(p);
        if (canopy != old) {
            if (canopy != 0) {
                age = 0; flare = 0; sentBrake = 0;
                if (old == 0) { heading = p.getYRot(); Vec3 v = p.getDeltaMovement(); fwd = Math.min(1.2, v.horizontalDistance()); sink = Math.max(0.2, -v.y); turn = 0; }
                view(mc, true);
            } else view(mc, false);
        }
        if (canopy == 0) {
            boolean fall = up && (st & Kit.FALL) != 0;
            if (fall && !falling) { Vec3 v = p.getDeltaMovement(); trackX = v.x; trackZ = v.z; }
            falling = fall;
            if (fall) freefall(mc, p);
            if (up && pressed && (st & Kit.RIG) != 0 && p.getDeltaMovement().y < -0.55) Os.send("kit.pull");
            return;
        }
        falling = false;
        if (!up) return;                                                                         // the server takes the canopy off in a moment
        age++;
        if (pressed && sneak && canopy != Chute.RESERVE) { Os.send("kit.cut"); return; }
        fly(mc, p, canopy, jump && !sneak);
    }

    private static V3 wind(Minecraft mc, LocalPlayer p) {
        double storm = mc.level.isThundering() ? 2 : mc.level.isRaining() ? 1 : 0;
        return Dynamics.wind(mc.level.getGameTime() / 20.0, new V3(p.getX(), p.getY(), p.getZ()), storm);
    }

    /** On the air: about fifty-five metres a second flat, faster head down, and he slides to where he looks. */
    private static void freefall(Minecraft mc, LocalPlayer p) {
        Vec3 v = p.getDeltaMovement(), look = p.getLookAngle();
        double flat = Math.sqrt(look.x * look.x + look.z * look.z), dive = Math.max(0, -look.y);
        double limit = 2.75 + 0.75 * dive * dive, track = 1.15 * flat * (1 - 0.6 * dive);
        double tx = flat < 1e-4 ? 0 : look.x / flat * track, tz = flat < 1e-4 ? 0 : look.z / flat * track;
        trackX += (tx - trackX) * 0.05; trackZ += (tz - trackZ) * 0.05;
        double vy = v.y < -limit ? v.y + (-limit - v.y) * 0.15 : v.y;
        p.setDeltaMovement(trackX, vy, trackZ);
        if (sound == null || sound.isStopped()) { sound = new Wind(p); mc.getSoundManager().play(sound); }
    }

    private static void fly(Minecraft mc, LocalPlayer p, int canopy, boolean flareKey) {
        boolean front = mc.options.keyUp.isDown(), backKey = mc.options.keyDown.isDown();
        float d = Mth.wrapDegrees(p.getYRot() - heading);
        int brake = 0;
        if (canopy == Chute.MAIN) {
            double fill = Math.min(1, age / (double) Chute.FILL), tf, ts;
            float rate = Mth.clamp(d * 0.12f, -3.4f, 3.4f) * (float) fill;
            heading += rate; turn += (rate / 3.4f - turn) * 0.2f;
            if (flareKey) flare++; else flare = Math.max(0, flare - 2);
            if (flareKey && flare <= 50) { tf = 0.12; ts = 0.05; brake = 2; }
            else if (flareKey) { tf = 0.05; ts = 0.36; brake = 2; }                              // held too long: the wing stalls and drops
            else if (backKey) { tf = 0.24; ts = 0.13; brake = 1; }
            else if (front) { tf = 0.60; ts = 0.27; }
            else { tf = 0.44; ts = 0.20; }
            ts *= 1 + 0.35 * Math.abs(turn);
            fwd += (tf - fwd) * (0.05 + 0.09 * fill);
            sink += (ts - sink) * (0.05 + 0.15 * fill);
        } else if (canopy == Chute.RESERVE) {
            double fill = Math.min(1, age / (double) Chute.FILL_RESERVE);
            heading += Mth.clamp(d * 0.04f, -0.7f, 0.7f); turn = 0;
            fwd += ((front ? 0.12 : 0.05) - fwd) * 0.1;
            sink += (0.27 - sink) * (0.08 + 0.2 * fill);
        } else {                                                                                 // it only slows him a little and spins him
            heading += 13; turn = 0; fwd *= 0.9; sink += (1.9 - sink) * 0.08;
        }
        if (brake != sentBrake) { sentBrake = brake; Os.send("kit.brake", "n", brake); }
        V3 w = wind(mc, p);
        double drift = canopy == Chute.MAIN ? 0.5 : 1;
        float h = heading * Mth.DEG_TO_RAD;
        p.setDeltaMovement(-Mth.sin(h) * fwd + w.x / 20 * drift, -sink, Mth.cos(h) * fwd + w.z / 20 * drift);
        p.resetFallDistance();
        p.setYBodyRot(heading);
        if (sound == null || sound.isStopped()) { sound = new Wind(p); mc.getSoundManager().play(sound); }
    }

    /** The air going by: loud on the way down, a murmur under the canopy. */
    private static final class Wind extends AbstractTickableSoundInstance {
        private final LocalPlayer who; private int quiet;
        Wind(LocalPlayer p) { super(SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, SoundInstance.createUnseededRandom()); who = p; looping = true; delay = 0; volume = 0.01f; relative = true; }
        @Override
        public void tick() {
            int st = Kit.state(who); boolean on = who.isAlive() && !who.onGround() && (st & (Kit.CANOPY | Kit.FALL)) != 0;
            if (!on && ++quiet > 10 || who.isRemoved()) { stop(); return; }
            if (on) quiet = 0;
            float speed = (float) who.getDeltaMovement().length(), want = on ? Mth.clamp(speed / 2.7f, 0.06f, 1f) * ((st & Kit.CANOPY) != 0 ? 0.5f : 1f) : 0;
            volume += (want - volume) * 0.2f; pitch = 0.7f + 0.5f * Mth.clamp(speed / 2.7f, 0, 1);
        }
    }

    // ------------------------------------------------------------------ what he reads
    private static final int INK = 0xFFE8F0EC, DIM = 0xFF9AA7A0, GREEN = 0xFF7CFFB4, AMBER = 0xFFFFC24A, RED = 0xFFFF5A4A, BACK = 0x90101418;

    private static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.options.hideGui || mc.screen != null) return;
        int st = Kit.state(p), w = g.guiWidth(), h = g.guiHeight();
        var font = mc.font;
        int canopy = st & Kit.CANOPY;
        boolean up = airborne(p);
        if (up && (canopy != 0 || (st & Kit.FALL) != 0 || (st & Kit.RIG) != 0 && p.getDeltaMovement().y < -0.55)) {
            double down = -p.getDeltaMovement().y * 20, along = p.getDeltaMovement().horizontalDistance() * 20;
            int x = w / 2 - 78, y = h - 92;
            g.fill(x, y, x + 156, y + 30, BACK);
            g.drawString(font, L("ВЫСОТА", "HEIGHT"), x + 6, y + 4, DIM, false);
            String m = agl >= 160 ? "160+" : Integer.toString((int) Math.round(agl));
            boolean low = canopy == 0 && agl < 140;
            g.pose().pushMatrix(); g.pose().translate(x + 6, y + 13); g.pose().scale(1.5f, 1.5f); g.drawString(font, m + L(" м", " m"), 0, 0, low && p.tickCount % 8 < 4 ? RED : INK, false); g.pose().popMatrix();
            String a = "↓ " + Math.round(down) + L(" м/с", " m/s"), b = "→ " + Math.round(along) + L(" м/с", " m/s");
            g.drawString(font, a, x + 150 - font.width(a), y + 5, down > 7 && canopy != 0 ? AMBER : INK, false);
            g.drawString(font, b, x + 150 - font.width(b), y + 17, DIM, false);
            String jumpKey = mc.options.keyJump.getTranslatedKeyMessage().getString(), sneakKey = mc.options.keyShift.getTranslatedKeyMessage().getString();
            String line; int col = INK;
            if (canopy == Chute.STREAMER) { line = L("ОТКАЗ! ", "MALFUNCTION! ") + sneakKey + " + " + jumpKey + L(": отцепка", ": cut away"); col = p.tickCount % 8 < 4 ? RED : AMBER; }
            else if (canopy == Chute.RESERVE) { line = (st & Kit.SEAT) != 0 ? L("Купол катапульты: не управляется", "Seat canopy: it cannot be flown") : L("ЗАПАСНОЙ: не управляется, садится жёстко", "RESERVE: it cannot be flown and lands hard"); col = AMBER; }
            else if (canopy == Chute.MAIN) { line = age < Chute.FILL ? L("Купол наполняется…", "The canopy is filling…") : flare > 50 ? L("СРЫВ! Отпусти ", "STALL! Let go of ") + jumpKey : agl < 14 ? jumpKey + L(": подушка перед землёй", ": flare before the ground") : L("Смотри, куда лететь. Вперёд: быстрее, назад: тормоз", "Look where to fly. Forward: faster, back: brake"); col = flare > 50 ? RED : agl < 14 ? GREEN : DIM; }
            else if ((st & Kit.RIG) != 0) { line = jumpKey + L(": раскрыть купол", ": open the canopy"); col = low ? RED : GREEN; }
            else { line = L("Купол катапульты раскроется сам", "The seat canopy opens by itself"); col = DIM; }
            g.fill(w / 2 - font.width(line) / 2 - 4, y - 13, w / 2 + font.width(line) / 2 + 4, y - 1, BACK);
            g.drawString(font, line, w / 2 - font.width(line) / 2, y - 11, col, false);
        }
        if ((st & Kit.SCUBA) != 0 && (p.isInWater() || (st & Kit.BREATH) != 0)) {
            int x = 6, y = h - 44, pct = air * 100 / Scuba.FULL, mins = air / Scuba.rate(depth) / 60;
            g.fill(x, y, x + 112, y + 34, BACK);
            g.drawString(font, L("ВОЗДУХ ", "AIR ") + pct + "%", x + 5, y + 4, pct <= 10 ? (p.tickCount % 10 < 5 ? RED : AMBER) : INK, false);
            String left = mins + L(" мин", " min"); g.drawString(font, left, x + 107 - font.width(left), y + 4, DIM, false);
            g.fill(x + 5, y + 15, x + 107, y + 19, 0xFF11181A); g.fill(x + 5, y + 15, x + 5 + 102 * Math.max(0, Math.min(100, pct)) / 100, y + 19, pct <= 10 ? RED : pct <= 25 ? AMBER : 0xFF4CC0E8);
            g.drawString(font, L("ГЛУБИНА ", "DEPTH ") + depth + L(" м", " m"), x + 5, y + 23, depth > 30 ? AMBER : DIM, false);
        }
    }
}
