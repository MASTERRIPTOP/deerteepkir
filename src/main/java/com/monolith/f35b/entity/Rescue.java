package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.physics.Quat;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.war.OldWar;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static net.minecraft.commands.Commands.literal;

/**
 * A machine lies in the water and nobody has a helicopter and a second pilot at hand: for ten thousand a recovery helicopter comes by itself,
 * takes it on its hook and sets it down on dry land. Nobody flies it. It is moved along its way point by point, and the cable under it is the
 * cable a pilot would have: what hangs on it swings as under a pilot, and is set down as gently as the way down is slow.
 */
public final class Rescue {
    public static final int PRICE = 10_000, NEAR = 120;
    private static final double FAST = 30, SLOW = 10, UP = 3.0, DOWN = 2.4, ABOVE = 34, HOOK = 18;
    private static final int COME = 0, SINK = 1, TAKE = 2, LIFT = 3, CARRY = 4, LOWER = 5, FREE = 6, LEAVE = 7;
    private static final List<Flight> FLIGHTS = new ArrayList<>();

    public static void init() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("rescue").executes(c -> { ask(c.getSource().getPlayerOrException()); return 1; })));
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> { for (Flight f : new ArrayList<>(FLIGHTS)) { if (f.phase < FREE) f.refund(); f.end(); } FLIGHTS.clear(); });
        // The helicopter flies itself in its own tick. Far from every player it has none, and it starts far: there the server moves it.
        ServerTickEvents.END_SERVER_TICK.register(s -> { for (Flight f : new ArrayList<>(FLIGHTS)) { if (f.heli.isRemoved()) { if (f.phase < FREE) { f.refund(); say(f.who(), "failed"); } f.end(); } else f.fly(f.heli); } });
    }
    private static void say(ServerPlayer p, String key, Object... a) { if (p != null) p.displayClientMessage(Component.translatable("rescue.monolith_f35b." + key, a), false); }

    // ------------------------------------------------------------------ who pays
    /** A player on such a server has two purses: what the war mod shows on his screen, and the credits of this mod's own bank. Which of them paid. */
    private static final int WAR = 1, BANK = 2;
    private static final String[] SIGN = {"", " ₵", " кр"};

    // ------------------------------------------------------------------ asked for
    /** In water over its roof or full of it: a machine, not a ship and not a splinter of a wreck. */
    private static boolean wet(Entity e) {
        if (!(e instanceof Heavy h) || e instanceof ShipEntity || e instanceof HeliEntity && ((HeliEntity) e).script != null || e.isRemoved()) return false;
        if (e instanceof WreckEntity w && !w.hull()) return false;
        return h.rigid().flood > 0.5 || h.rigid().wet > 0.6 && !h.swimming();
    }
    /** The same with nobody in it and nothing on it: that one can be taken. */
    private static boolean sunk(Entity e) { return wet(e) && !e.isVehicle() && e instanceof Heavy h && h.solid().ropes() == 0 && !h.solid().lashed(); }
    private static double top(ServerLevel l, double x, double z) { return l.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)); }
    private static boolean dry(ServerLevel l, double x, double z) {
        double y0 = top(l, x, z);
        for (int a = -3; a <= 3; a += 3) for (int b = -3; b <= 3; b += 3) {
            double y = top(l, x + a, z + b); if (Math.abs(y - y0) > 1.01) return false;
            BlockPos at = BlockPos.containing(x + a, y - 1, z + b); var s = l.getBlockState(at);
            if (!s.getFluidState().isEmpty() || !l.getFluidState(at.above()).isEmpty() || s.is(BlockTags.LEAVES) || s.isAir()) return false;
        }
        return l.getEntities((Entity) null, new AABB(x - 4, y0 - 1, z - 4, x + 4, y0 + 5, z + 4), e -> e instanceof Heavy || e instanceof net.minecraft.world.entity.player.Player).isEmpty();
    }
    /** A level dry place of seven by seven round a point, the nearest to where the load lies. */
    private static V3 place(ServerLevel l, double cx, double cz, double from, double to, V3 load) {
        V3 best = null; double near = 1e18;
        for (double r = from; r <= to; r += 4) for (int k = 0, n = (int) Math.max(8, r * 1.2); k < n; k++) {
            double a = k * 2 * Math.PI / n, x = Math.floor(cx + Math.cos(a) * r) + 0.5, z = Math.floor(cz + Math.sin(a) * r) + 0.5;
            if (!l.hasChunkAt(BlockPos.containing(x, 0, z)) || !l.isPositionEntityTicking(BlockPos.containing(x, 0, z)) || !dry(l, x, z)) continue;
            double d = (x - load.x) * (x - load.x) + (z - load.z) * (z - load.z); if (d < near) { near = d; best = new V3(x, top(l, x, z), z); }
        }
        return best;
    }

    /** The player's word: what lies sunk near him is fetched, if he can pay for it. Says why not otherwise. */
    public static boolean ask(ServerPlayer p) {
        ServerLevel l = p.level(); Entity load = null; double near = 1e18;
        for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(NEAR, 80, NEAR), Rescue::sunk)) { double d = e.distanceToSqr(p); if (d < near) { near = d; load = e; } }
        if (load == null) {
            // A machine with somebody in it is not taken, and the man who sits in his own sunken tank must be told so, not that there is none. A machine he drives
            // is worked out on his side, so for his own the water around it is asked as well.
            Entity own = p.getRootVehicle(); boolean manned = own != p && own instanceof Heavy && !(own instanceof ShipEntity) && (wet(own) || !l.getFluidState(BlockPos.containing(own.getX(), own.getY() + 2.2, own.getZ())).isEmpty());
            if (!manned) manned = !l.getEntities(p, p.getBoundingBox().inflate(NEAR, 80, NEAR), e -> e.isVehicle() && wet(e)).isEmpty();
            say(p, manned ? "manned" : "none", NEAR); return false;
        }
        if (!l.isPositionEntityTicking(load.blockPosition())) { say(p, "closer", load.getDisplayName()); return false; }                // too far for the server to move it: it would hang on the hook like a stone
        for (Flight f : FLIGHTS) if (f.phase < FREE && (f.load == load || f.payer.equals(p.getUUID()))) { say(p, "busy"); return false; }
        V3 at = new V3(load.getX(), load.getY(), load.getZ());
        V3 drop = place(l, p.getX(), p.getZ(), 8, 48, at); if (drop == null) drop = place(l, at.x, at.z, 12, 160, at);
        if (drop == null) { say(p, "no_land"); return false; }
        long war = OldWar.money(p.getUUID()), bank = War.man(p).money;
        if (war < PRICE && bank < PRICE) { if (war >= 0) say(p, "poor2", PRICE, war, bank); else say(p, "poor", PRICE, bank); return false; }
        Entity made = BuiltInRegistries.ENTITY_TYPE.getValue(MonolithF35B.id("mi26")).create(l, EntitySpawnReason.TRIGGERED);
        if (!(made instanceof HeliEntity heli)) { say(p, "no_land"); return false; }
        // the purse on the screen pays first, the bank when that one is short
        int paid = war >= PRICE && OldWar.move(p.getUUID(), -PRICE) ? WAR : War.pay(p, PRICE) ? BANK : 0;
        if (paid == 0) { say(p, "poor", PRICE, bank); return false; }
        // it comes from the side that is away from the man who called it, high enough to clear whatever lies between the water and the land
        double high = Math.max(at.y, drop.y); int steps = (int) Math.max(2, Math.hypot(drop.x - at.x, drop.z - at.z) / 6);
        for (int i = 0; i <= steps; i++) high = Math.max(high, top(l, at.x + (drop.x - at.x) * i / steps, at.z + (drop.z - at.z) * i / steps));
        double ground = high; high += ABOVE;
        double ax = at.x - p.getX(), az = at.z - p.getZ(), al = Math.hypot(ax, az); if (al < 1) { ax = 1; az = 0; al = 1; }
        double out = Math.max(40, Math.min(110, 140 - al));                                    // it comes into sight some hundred and forty blocks from him, wherever the load lies
        V3 from = new V3(at.x + ax / al * out, high + 20, at.z + az / al * out);
        Flight f = new Flight(heli, load, p.getUUID(), drop, high, from, paid); f.ground = ground;
        heli.script = f; heli.st.pos = from; heli.st.vel = V3.ZERO; heli.st.engine = 1; heli.st.rotor = 1; heli.st.onGround = false; heli.st.settled = false; heli.setPos(from.x, from.y, from.z); f.pose(heli);
        l.addFreshEntity(heli); FLIGHTS.add(f);
        say(p, "sent_paid", load.getDisplayName(), (int) Math.round(Sling.tons((Heavy) load)), PRICE + SIGN[paid], (int) Math.floor(drop.x), (int) Math.floor(drop.z));
        return true;
    }
    /** For the trials: is one on its way for this load, and in which part of it. */
    public static int phase(Entity load) { for (Flight f : FLIGHTS) if (f.load == load) return f.phase; return -1; }

    // ------------------------------------------------------------------ the flight
    public static final class Flight {
        final HeliEntity heli; final Entity load; final UUID payer; final V3 drop, from; final int paid; double high, ground;
        int phase, ticks, wait, slack; V3 pos, vel = V3.ZERO; RopeEntity rope; float yaw; boolean repaid; long flown = Long.MIN_VALUE;
        Flight(HeliEntity heli, Entity load, UUID payer, V3 drop, double high, V3 from, int paid) { this.heli = heli; this.load = load; this.payer = payer; this.drop = drop; this.high = high; this.from = from; this.pos = from; this.paid = paid; yaw = yawTo(load.getX() - from.x, load.getZ() - from.z); }
        private static float yawTo(double dx, double dz) { return (float) Math.toDegrees(Math.atan2(-dx, dz)); }
        private ServerPlayer who() { return heli.level() instanceof ServerLevel l ? l.getServer().getPlayerList().getPlayer(payer) : null; }

        /** Towards a point, no faster than so much, with the heaviness of a big helicopter: it gathers and loses speed, it does not jump. */
        private boolean go(V3 to, double most, double pull) {
            V3 d = to.sub(pos); double far = d.len(), fast = Math.min(most, Math.min(far * 0.9 + 0.3, Math.sqrt(1.4 * pull * far)));          // no faster than it can still stop from
            V3 want = far < 0.05 ? V3.ZERO : d.mul(fast / far), dv = want.sub(vel); double m = pull * 0.05;
            vel = dv.len() <= m ? want : vel.add(dv.mul(m / dv.len())); pos = pos.add(vel.mul(0.05));
            double flat = Math.hypot(vel.x, vel.z); if (flat > 1.5) { float y = yawTo(vel.x, vel.z); yaw += net.minecraft.util.Mth.wrapDegrees(y - yaw) * 0.08f; }
            return far < 0.8 && vel.len() < 1.2;
        }
        void pose(HeliEntity h) {
            double flat = Math.hypot(vel.x, vel.z);
            h.st.pos = pos; h.st.vel = vel; h.st.omega = V3.ZERO; h.st.q = Quat.fromYawPitchRoll(yaw, Math.min(12, flat * 0.4), 0); h.st.engine = 1; h.st.rotor = 1; h.st.onGround = false; h.st.settled = false; h.st.holdingY = h.st.holdingXZ = false;
            h.applyToEntity();
        }
        private void end() { FLIGHTS.remove(this); if (rope != null && !rope.isRemoved()) rope.let(false); rope = null; }
        /** Nothing was fetched: the money goes back, once. */
        private void refund() {
            if (repaid) return; repaid = true;
            if (paid == WAR) OldWar.move(payer, PRICE); else if (paid == BANK) War.earn(payer.toString(), PRICE);
        }
        /** Home with an empty hook. */
        private void abort(String why) { say(who(), why); if (rope != null && !rope.isRemoved()) rope.let(false); rope = null; refund(); phase = LEAVE; wait = 0; }

        /** Called by the helicopter for every tick it lives: where it is now, and what it does there. */
        void fly(HeliEntity h) {
            if (!(h.level() instanceof ServerLevel l) || l.getGameTime() == flown) return;
            flown = l.getGameTime(); ticks++; Heavy cargo = (Heavy) load; V3 over = new V3(load.getX(), 0, load.getZ());
            boolean gone = load.isRemoved() || phase >= LIFT && phase <= LOWER && (rope == null || rope.isRemoved());
            if (phase < FREE && (gone || ticks > 20 * 300)) abort(gone && phase >= LIFT ? "lost" : "failed");       // the load is no more, the cable has parted, or it has taken too long: home, and the money back if nothing was fetched
            switch (phase) {
                case COME -> { if (go(new V3(over.x, high, over.z), FAST, 9)) phase = SINK; }
                case SINK -> {                                                                    // down to the load, but never into the water it lies in: over deep water the cable is the longer for it
                    double roof = RopeEntity.world(cargo, RopeEntity.ROOF).y, low = Math.max(roof + HOOK, top(l, over.x, over.z) + 9);
                    if (go(new V3(over.x, Math.min(high, low), over.z), 4.5, 5)) { phase = TAKE; wait = 0; }
                }
                case TAKE -> {
                    go(pos, 0, 5);
                    if (++wait == 6) {
                        rope = RopeEntity.link(l, h, cargo, 70, true);
                        if (rope == null) abort("failed");
                        else { rope.winch = true; high = Math.max(high, ground + rope.length() + 16); if (load instanceof WreckEntity w) w.hauler = payer; say(who(), "hooked", load.getDisplayName()); }
                    }
                    if (phase == TAKE && wait > 26 && rope != null) phase = LIFT;
                }
                case LIFT -> { if (go(new V3(pos.x, high, pos.z), UP, 3)) { phase = CARRY; wait = 0; } }
                case CARRY -> { if (go(new V3(drop.x, high, drop.z), SLOW, 2.2) && ++wait > 50) { phase = LOWER; slack = 0; } }
                case LOWER -> {
                    go(new V3(drop.x, drop.y + 3, drop.z), load.getY() - drop.y > 7 ? DOWN : 0.9, 3);       // the last metres slowly: it is set down, not dropped
                    double taut = RopeEntity.world(h, RopeEntity.BELLY).sub(RopeEntity.world(cargo, RopeEntity.ROOF)).len() - rope.length();
                    slack = taut < -0.25 && cargo.rigid().vel.len() < 1.2 ? slack + 1 : 0;                  // the cable hangs loose: what was on it stands
                    if (slack > 14 || pos.y < drop.y + 6) { rope.let(false); rope = null; phase = FREE; wait = 0; say(who(), "down", load.getDisplayName(), (int) Math.floor(load.getX()), (int) Math.floor(load.getZ())); }
                }
                case FREE -> { go(new V3(pos.x, pos.y + 2, pos.z), 2, 3); if (++wait > 30) { phase = LEAVE; wait = 0; } }
                default -> {
                    double dx = from.x - pos.x, dz = from.z - pos.z, dl = Math.max(1, Math.hypot(dx, dz));
                    go(new V3(pos.x + dx / dl * 60, high + 25, pos.z + dz / dl * 60), FAST, 7);
                    if (++wait > 20 * 14 || Math.hypot(pos.x - drop.x, pos.z - drop.z) > 170) { end(); h.script = null; h.discard(); return; }
                }
            }
            if (phase >= LIFT && phase <= LOWER && rope != null) {                                       // what hangs under it swings: it goes after the load a little, as a pilot does, and the swing dies
                V3 e = RopeEntity.world(cargo, RopeEntity.ROOF).sub(RopeEntity.world(h, RopeEntity.BELLY)); double far = Math.hypot(e.x, e.z), k = far > 6 ? 6 / far : 1;
                pos = pos.add(new V3(e.x * k, 0, e.z * k).mul(1.1 * 0.05));
            }
            pose(h);
        }
    }
    private Rescue() { }
}
