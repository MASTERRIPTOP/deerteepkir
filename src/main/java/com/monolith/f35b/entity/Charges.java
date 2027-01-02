package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.item.ChargeItem;
import com.monolith.f35b.item.DetonatorItem;
import com.monolith.f35b.net.ModNetwork;
import com.monolith.f35b.os.OsServer;
import com.monolith.f35b.os.Voice;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Every charge that waits for its owner's button, the button itself, and what a charge does to the thing it sits on. Server thread only. */
public final class Charges {
    /** How many one man can have out at once, and how far his signal carries. */
    public static final int MAX = 12;
    public static final double REACH = 250;
    /** Ticks from one charge to the next when several go on one press. */
    public static final int RIPPLE = 3;
    private static final Map<UUID, List<ChargeEntity>> OWN = new HashMap<>();
    private static final Set<UUID> CHANGED = new HashSet<>();
    /** Charges that went out of the loaded world with the ground they sit on: they are still there, only nobody can reach them now. */
    private static final Map<UUID, Integer> ASLEEP = new HashMap<>();
    /** What the last one did: for whoever wants to know afterwards. */
    public static String last = "";
    public static int blasts;

    private Charges() { }

    public static void init() {
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> { OWN.clear(); CHANGED.clear(); ASLEEP.clear(); last = ""; blasts = 0; });
        ServerTickEvents.END_SERVER_TICK.register(Charges::tick);
        // with a charge or the button in the hand the use key is theirs: on a machine it sticks the charge on or sets it off, it does not open the hatch
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (p.isSpectator() || e instanceof ChargeEntity) return InteractionResult.PASS;                  // a charge itself is taken off by hand
            if (DetonatorItem.asked(p, hand)) { if (p instanceof ServerPlayer sp) DetonatorItem.press(sp, p.getOffhandItem(), false); return InteractionResult.SUCCESS; }
            ItemStack s = p.getItemInHand(hand);
            if (!(s.getItem() instanceof ChargeItem) && !(s.getItem() instanceof DetonatorItem)) return InteractionResult.PASS;
            return s.getItem().use(l, p, hand);
        });
    }

    static void add(ChargeEntity c) {
        if (c.owner() == null) return;
        List<ChargeEntity> mine = OWN.computeIfAbsent(c.owner(), k -> new ArrayList<>());
        if (!mine.contains(c)) { mine.add(c); if (c.tickCount > 0) ASLEEP.computeIfPresent(c.owner(), (k, n) -> n > 1 ? n - 1 : null); }      // not new: it has come back with its ground
        boolean over = false;
        while (mine.size() > MAX) { ChargeEntity old = mine.remove(0); old.letGo(); over = true; }       // more than a man can keep track of: the oldest lets go
        if (over && c.level() instanceof ServerLevel l) { ServerPlayer p = l.getServer().getPlayerList().getPlayer(c.owner()); if (p != null) p.displayClientMessage(Component.translatable("hud.monolith_f35b.charge_old", MAX), true); }
        CHANGED.add(c.owner());
    }
    /** @param asleep it is not gone, the ground it sits on has only gone out of the loaded world */
    static void forget(ChargeEntity c, boolean asleep) {
        if (c.owner() == null) return;
        List<ChargeEntity> mine = OWN.get(c.owner());
        if (mine != null && mine.remove(c)) { CHANGED.add(c.owner()); if (mine.isEmpty()) OWN.remove(c.owner()); if (asleep) ASLEEP.merge(c.owner(), 1, Integer::sum); }
    }
    /** His charges that are in the loaded world now. */
    public static List<ChargeEntity> of(UUID owner) { return List.copyOf(OWN.getOrDefault(owner, List.of())); }

    private static boolean holds(ServerPlayer p) { return p.getMainHandItem().getItem() instanceof DetonatorItem || p.getOffhandItem().getItem() instanceof DetonatorItem || p.getMainHandItem().is(MonolithF35B.C4_ITEM); }

    private static void tick(MinecraftServer s) {
        boolean beat = s.getTickCount() % 10 == 0;
        if (!beat && CHANGED.isEmpty()) return;
        for (ServerPlayer p : s.getPlayerList().getPlayers()) if (CHANGED.contains(p.getUUID()) || beat && OWN.containsKey(p.getUUID()) && holds(p)) tell(p);
        CHANGED.clear();
    }
    /** Where his charges are, for the marks on his screen: number of the entity, place in quarters of a block, what it is. */
    private static void tell(ServerPlayer p) {
        List<ChargeEntity> mine = OWN.getOrDefault(p.getUUID(), List.of());
        int[] q = new int[mine.size() * 5]; int i = 0;
        for (ChargeEntity c : mine) {
            Vec3 at = c.center();
            q[i++] = c.getId(); q[i++] = (int) Math.round(at.x * 4); q[i++] = (int) Math.round(at.y * 4); q[i++] = (int) Math.round(at.z * 4);
            q[i++] = (c.kind() == ChargeEntity.ROUND ? 1 : 0) | (c.armed() ? 2 : 0) | (c.level() == p.level() ? 4 : 0) | (c.burning() ? 8 : 0);
        }
        CompoundTag t = new CompoundTag(); t.putIntArray("c", q); t.putInt("max", MAX); t.putInt("reach", (int) REACH);
        OsServer.tell(p, "charges", t);
    }

    // ------------------------------------------------------------------ the button
    /**
     * @param only just the one he is looking at
     * @return how many go off; -1 when the air is jammed
     */
    public static int press(ServerPlayer p, boolean only) {
        if (!(p.level() instanceof ServerLevel l)) return 0;
        l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.6f, 1.7f);
        if (Voice.jammed(p)) return fail(l, p, "det_jammed", -1);                                           // somebody's jammer covers him: the signal does not get through
        List<ChargeEntity> ready = new ArrayList<>(); int far = 0, cold = 0;
        Vec3 eye = p.getEyePosition();
        for (ChargeEntity c : OWN.getOrDefault(p.getUUID(), List.of())) {
            if (!c.isAlive() || c.level() != l || c.burning()) continue;
            if (c.center().distanceTo(eye) > REACH) { far++; continue; }
            if (!c.armed()) { cold++; continue; }
            ready.add(c);
        }
        if (only && !ready.isEmpty()) {
            Vec3 look = p.getLookAngle(); ChargeEntity best = null; double most = Math.cos(Math.toRadians(9));
            for (ChargeEntity c : ready) { double dot = c.center().subtract(eye).normalize().dot(look); if (dot > most) { most = dot; best = c; } }
            if (best == null) return fail(l, p, "det_sight", 0);
            ready.clear(); ready.add(best);
        }
        if (ready.isEmpty()) return fail(l, p, far > 0 ? "det_far" : cold > 0 ? "det_cold" : ASLEEP.containsKey(p.getUUID()) ? "det_asleep" : "det_none", 0);
        ready.sort(Comparator.comparingDouble(c -> c.center().distanceToSqr(eye)));                           // the nearest first, then on and on
        int i = 0;
        for (ChargeEntity c : ready) c.fire(1 + RIPPLE * i++, eye);
        p.displayClientMessage(Component.translatable("hud.monolith_f35b.det_fired", ready.size()), true);
        return ready.size();
    }
    private static int fail(ServerLevel l, ServerPlayer p, String why, int code) {
        p.displayClientMessage(Component.translatable("hud.monolith_f35b." + why, (int) REACH), true);
        l.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6f, 0.6f);
        return code;
    }

    // ------------------------------------------------------------------ the blast
    static void blast(ServerLevel l, ChargeEntity c) {
        Entity host = c.host();
        if (host != null && host.isRemoved()) host = null;
        boolean c4 = c.kind() == ChargeEntity.C4;
        Vec3 at = c.center(), n = c.out();
        ServerPlayer by = c.owner() == null ? null : l.getServer().getPlayerList().getPlayer(c.owner());
        Entity gunner = by != null && by.level() == l ? by : null;
        com.monolith.f35b.war.Blame.plant(c, by, c.pressedFrom, at, host, c.item().getDescriptionId());
        double did = host == null ? 0 : strike(l, host, c4, c.face(), gunner);
        int reached = 0;
        if (c4) {
            for (var p : l.players()) if (p.distanceToSqr(at) < 600 * 600) ServerPlayNetworking.send(p, new ModNetwork.Blast(at.x, at.y, at.z, 4));
            if (host == null) breach(l, c.block(), n);
            l.explode(c, l.damageSources().explosion(c, gunner), null, at.x, at.y, at.z, 3.6f, false, Level.ExplosionInteraction.TNT);       // the charge's doing, by its owner's will
            double reach = 8;
            var src = l.damageSources().explosion(null, gunner);
            for (Entity e : l.getEntities((Entity) null, new AABB(at, at).inflate(reach))) {
                if (e == host) continue;
                double k = 1 - Math.sqrt(e.distanceToSqr(at)) / reach;
                if (k <= 0) continue;
                if (e instanceof PickupEntity t) t.blast(k * 0.5); else if (e instanceof TankEntity t) t.damage += k * 0.2 / (t.spec().blast * t.cover()); else if (e instanceof TruckEntity t) t.damage += k * 0.5;
                else if (e instanceof HeliEntity t) t.damage += k * 0.5; else if (e instanceof AircraftEntity t) t.st.damage += k * 0.5; else if (e instanceof RigEntity t) t.damage += k * 0.4;
                else if (e.getVehicle() == null && (e instanceof LivingEntity || e instanceof DroneEntity)) {
                    Vec3 mid = e.position().add(0, e.getBbHeight() * 0.6, 0);
                    boolean open = l.clip(new ClipContext(at.add(n.scale(0.2)), mid, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
                    e.invulnerableTime = 0;
                    e.hurtServer(l, src, (float) (k * (open ? 40 : 14)));                                    // a wall takes most of it, not all
                    reached++;
                }
            }
        } else Strikes.grenade(l, at, GrenadeEntity.FRAG, gunner, c);
        blasts++;
        last = String.format(Locale.ROOT, "%.1f %.1f %.1f %s on %s did %.2f reached %d", at.x, at.y, at.z, c4 ? "c4" : "round", host == null ? "a wall" : net.minecraft.world.entity.EntityType.getKey(host.getType()).getPath(), did, reached);
    }

    /** What a charge does to the thing it sits on. For a tank it matters where: the roof and the stern are thin, the nose is not. */
    private static double strike(ServerLevel l, Entity host, boolean c4, int face, Entity gunner) {
        if (host instanceof TankEntity t) {
            int f = Math.max(0, Math.min(3, face));
            double d = (c4 ? new double[]{0.30, 0.55, 0.85, 0.80} : new double[]{0.07, 0.13, 0.22, 0.24})[f] / t.spec().armour[f] / t.cover();
            t.damage += d; t.playSound(MonolithF35B.SND_TANK_HIT, 1f, 0.9f);
            return d;
        }
        if (host instanceof PickupEntity t) { t.blast(c4 ? 1.2 : 0.2); return c4 ? 1.8 : 0.3; }
        if (host instanceof TruckEntity t) { double d = c4 ? 1.5 : 0.25; t.damage += d; return d; }
        if (host instanceof RigEntity t) { double d = c4 ? 1.5 : 0.2; t.damage += d; return d; }
        if (host instanceof HeliEntity t) { double d = (c4 ? 1.5 : 0.2) * t.spec().soft; t.damage += d; return d; }
        if (host instanceof AircraftEntity t) { double d = c4 ? 1.5 : 0.2; t.st.damage += d; return d; }
        if (host instanceof ShipEntity t) { double was = t.damage; t.shellHit(c4 ? ShellEntity.HE : ShellEntity.ROCKET); return t.damage - was; }
        if (host instanceof LunEntity t) { double was = t.damage; t.shellHit(c4 ? ShellEntity.HE : ShellEntity.ROCKET); return t.damage - was; }
        if (host instanceof WreckEntity) return 0;
        host.invulnerableTime = 0;
        host.hurtServer(l, l.damageSources().explosion(null, gunner), c4 ? 70 : 30);                         // a man, a beast, a drone
        return 1;
    }

    /** A charge on a wall goes through it: two blocks deep behind it, whatever they are made of short of obsidian. */
    private static void breach(ServerLevel l, BlockPos on, Vec3 n) {
        if (on == null || !l.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        int dx = -(int) Math.round(n.x), dy = -(int) Math.round(n.y), dz = -(int) Math.round(n.z);
        for (int i = 0; i < 2; i++) {
            BlockPos p = on.offset(dx * i, dy * i, dz * i);
            var s = l.getBlockState(p);
            if (s.isAir()) continue;
            if (s.getDestroySpeed(l, p) < 0 || s.getBlock().getExplosionResistance() >= 1000 || War.safe(l, p)) return;
            com.monolith.f35b.war.Heal.open(); l.destroyBlock(p, false); com.monolith.f35b.war.Heal.shut();
        }
    }
}
