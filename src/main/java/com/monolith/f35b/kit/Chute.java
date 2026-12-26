package com.monolith.f35b.kit;

import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.suit.Gear;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The parachute as the server keeps it: what is open over each man, and the three things that decide over his life.
 * He flies the canopy himself, as he walks himself; here it is only noted how fast he comes down, and the ground is hard for whoever comes down too fast.
 * <ul>
 * <li>The main is pulled by hand. Once in fifty times it does not open: then it has to be let go, and the reserve follows by itself.</li>
 * <li>The reserve is round, cannot be flown and lands hard, but it opens at once.</li>
 * <li>The device on the rig fires the reserve when its wearer is still falling fast and the ground is near.</li>
 * </ul>
 * A pilot's helmet comes with the seat pack of his aircraft: a round canopy that opens by itself.
 */
public final class Chute {
    public static final int NONE = 0, MAIN = 1, RESERVE = 2, STREAMER = 3;
    /** Ticks a main takes to fill, a reserve, and between the main going and the reserve coming. */
    public static final int FILL = 28, FILL_RESERVE = 12, RSL = 8;
    /** Blocks above the ground under which the device acts, and the blocks a tick downward it takes for a fall. */
    public static final double AAD_HEIGHT = 85, AAD_SPEED = 1.5;
    /** Blocks a tick at which the ground no longer hurts: under a main, under a round canopy. */
    public static final double SOFT = 0.33, SOFT_ROUND = 0.36;
    /** How often a main does not open. */
    public static double malfunction = 0.02;

    static final class Fall { int canopy, age, air, brake, rsl; double lastY = Double.NaN, vy, sink; boolean seat; }
    private static final Map<UUID, Fall> FALLS = new HashMap<>();

    private Chute() { }

    static void forget(UUID id) { FALLS.remove(id); }
    private static final net.minecraft.resources.Identifier FAR = com.monolith.f35b.MonolithF35B.id("kit_canopy_view");
    /** Seen from behind, the eye stands nine blocks back instead of four while something is open over him. */
    static void far(ServerPlayer p, boolean on) {
        var a = p.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.CAMERA_DISTANCE);
        if (a == null || (a.getModifier(FAR) != null) == on) return;
        a.removeModifier(FAR);
        if (on) a.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(FAR, 5, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
    }
    /** For the tests: what is over him and how fast he was last seen coming down. */
    public static int canopy(Player p) { Fall f = FALLS.get(p.getUUID()); return f == null ? NONE : f.canopy; }
    public static double sink(Player p) { Fall f = FALLS.get(p.getUUID()); return f == null ? 0 : f.sink; }

    static boolean airborne(ServerPlayer p) {
        return !p.onGround() && !p.isInWater() && !p.isInLava() && !p.isPassenger() && !p.getAbilities().flying && !p.isFallFlying() && !p.onClimbable() && !p.isSleeping();
    }
    /** Blocks of air under his feet, 160 at most. */
    static double height(ServerPlayer p, ServerLevel l) {
        Vec3 a = p.position();
        BlockHitResult h = l.clip(new ClipContext(a, a.add(0, -160, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, p));
        return h.getType() == HitResult.Type.MISS ? 160 : a.y - h.getLocation().y;
    }

    /** @return the bits of {@link Kit#STATE} that are the rig's */
    static int tick(ServerPlayer p, ItemStack rig) {
        if (!(p.level() instanceof ServerLevel l)) return 0;
        Fall f = FALLS.computeIfAbsent(p.getUUID(), k -> new Fall());
        double y = p.getY(), dy = Double.isNaN(f.lastY) ? 0 : y - f.lastY;
        f.lastY = y;
        if (Math.abs(dy) > 8) dy = 0;                                                      // carried somewhere else, not fallen
        f.vy += (dy - f.vy) * 0.5;
        boolean air = airborne(p);
        f.air = air ? f.air + 1 : 0;
        int data = rig.isEmpty() ? 3 : rig.getOrDefault(Kit.DATA, 0);
        if (f.canopy != NONE) {
            if (!air) land(p, l, f);
            else { f.age++; f.sink += (-dy - f.sink) * 0.25; p.resetFallDistance(); }
        }
        if (!air) f.rsl = 0;
        else if (f.rsl > 0 && --f.rsl == 0 && f.canopy == NONE) reserve(p, l, f, rig);
        if (air && f.air > 20 && f.vy < -AAD_SPEED && (f.canopy == NONE || f.canopy == STREAMER) && f.rsl == 0 && (data & 2) == 0 && p.tickCount % 2 == 0 && height(p, l) < AAD_HEIGHT) {
            f.canopy = NONE;
            reserve(p, l, f, rig);
            OsServer.note(p, "ПРИБОР: запасной раскрыт сам", "THE DEVICE has fired the reserve");
        }
        if (air && f.canopy == NONE && f.rsl == 0 && (data & 3) == 3 && Gear.chute(p) && f.air > 30 && f.vy < -1.1 && p.tickCount % 2 == 0 && height(p, l) < 140) {
            f.canopy = RESERVE; f.age = 0; f.seat = true; f.sink = -f.vy;
            flap(p, l, 0.8f);
        }
        far(p, f.canopy != NONE);
        int bits = f.canopy | f.brake << 8;
        if (!rig.isEmpty()) bits |= Kit.RIG;
        if (f.seat) bits |= Kit.SEAT;
        if (air && f.canopy == NONE && f.air > 22 && f.vy < -1.0 && (!rig.isEmpty() || Gear.chute(p))) bits |= Kit.FALL;      // a dozen blocks down, not a hop off a wall
        return bits;
    }

    private static void flap(ServerPlayer p, ServerLevel l, float pitch) {
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 1.6f, pitch);
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 1.2f, pitch * 0.7f);
    }

    private static void reserve(ServerPlayer p, ServerLevel l, Fall f, ItemStack rig) {
        if (rig.isEmpty()) return;
        int data = rig.getOrDefault(Kit.DATA, 0);
        if ((data & 2) != 0) return;
        rig.set(Kit.DATA, data | 2);
        f.canopy = RESERVE; f.age = 0; f.seat = false; f.brake = 0; f.sink = -f.vy;
        flap(p, l, 1.1f);
    }

    /** The feet are on something, or he is in the water, or somebody has caught him. */
    private static void land(ServerPlayer p, ServerLevel l, Fall f) {
        double sink = f.sink; int was = f.canopy;
        f.canopy = NONE; f.age = 0; f.seat = false; f.brake = 0; f.sink = 0;
        if (!p.onGround() || p.isInWater()) return;
        double soft = was == MAIN ? SOFT : SOFT_ROUND;
        if (sink > soft && !p.hasInfiniteMaterials()) p.hurtServer(l, p.damageSources().fall(), (float) Math.min(60, (sink - soft) * 34));
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.WOOL_FALL, SoundSource.PLAYERS, 1f, 0.7f);
    }

    /** The handle: the main if it is packed, else the reserve. */
    static void pull(ServerPlayer p) {
        Fall f = FALLS.get(p.getUUID()); ItemStack rig = Kit.find(p, Kit.PARACHUTE);
        if (f == null || f.canopy != NONE || f.rsl > 0 || f.air < 6 || !airborne(p) || !(p.level() instanceof ServerLevel l)) return;
        if (rig.isEmpty()) return;
        // of several rigs the one the tick has chosen: the best packed
        net.minecraft.world.entity.player.Inventory v = p.getInventory();
        for (int i = 0, n = v.getContainerSize(); i < n; i++) { ItemStack s = v.getItem(i); if (s.is(Kit.PARACHUTE) && s.getOrDefault(Kit.DATA, 0) < rig.getOrDefault(Kit.DATA, 0)) rig = s; }
        int data = rig.getOrDefault(Kit.DATA, 0);
        if ((data & 1) == 0) {
            rig.set(Kit.DATA, data | 1);
            f.canopy = l.random.nextDouble() < malfunction ? STREAMER : MAIN; f.age = 0; f.brake = 0; f.seat = false; f.sink = -f.vy;
            flap(p, l, f.canopy == MAIN ? 1f : 1.5f);
            if (f.canopy == STREAMER) OsServer.note(p, "ОТКАЗ КУПОЛА! Присядь и прыгни: отцепка", "MALFUNCTION! Sneak and jump: cut away");
        } else if ((data & 2) == 0) reserve(p, l, f, rig);
        else Kit.say(p, "rig_empty");
    }

    /** The main is let go; the reserve follows on its line. */
    static void cut(ServerPlayer p) {
        Fall f = FALLS.get(p.getUUID());
        if (f == null || f.canopy != MAIN && f.canopy != STREAMER || !(p.level() instanceof ServerLevel l)) return;
        f.canopy = NONE; f.age = 0; f.brake = 0; f.rsl = RSL;
        l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 1f, 1.2f);
    }

    static void brake(ServerPlayer p, int n) { Fall f = FALLS.get(p.getUUID()); if (f != null && f.canopy == MAIN) f.brake = Math.max(0, Math.min(2, n)); }

    /** For the tests: a main that will not open, the next time. */
    public static void force(Player p, int canopy) { Fall f = FALLS.get(p.getUUID()); if (f != null) { f.canopy = canopy; f.age = 0; } }
}
