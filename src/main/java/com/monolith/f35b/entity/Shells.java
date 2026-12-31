package com.monolith.f35b.entity;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.ammo.Rounds;
import com.monolith.f35b.garage.Keys;
import com.monolith.f35b.physics.HeliModel;
import com.monolith.f35b.physics.Pickup;
import com.monolith.f35b.physics.Rig;
import com.monolith.f35b.physics.Ship;
import com.monolith.f35b.war.Conf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.IntConsumer;

/**
 * Nothing fires what nobody has brought. Every gun and every rail of every machine takes rounds of its own ({@link Rounds}): they are laid in by hand, a shell in the
 * hand and a hand on the hull, or by the crew itself out of an ammunition crate or a lorry with shells in its body, once the machine stands beside it. What the
 * press makes, what lies in the chests of a base and what the market sells is all there is. Whoever plays in creative mode has them without end, and so has a whole
 * server whose owner says so (finite_shells in server.json, or /monolith shells endless).
 */
public final class Shells {
    /** One kind of round aboard: how many there are, how many fit, and the way to change that. */
    public record Bay(Rounds.Round round, int have, int hold, IntConsumer to) {
        /** The better half of the next box has to find room. */
        public boolean wants() { return hold > have && (hold - have) * 2 >= Math.min(round.n(), hold); }
        void add() { to.accept(Math.min(hold, have + round.n())); }
    }
    private Shells() { }

    static String id(Entity e) { return EntityType.getKey(e.getType()).getPath(); }
    private static void bay(List<Bay> l, String machine, String slot, int have, int hold, IntConsumer to) { Rounds.Round r = hold <= 0 ? null : Rounds.of(machine, slot); if (r != null) l.add(new Bay(r, have, hold, to)); }
    private static void extra(List<Bay> l, String round, int have, int hold, IntConsumer to) { if (hold > 0) l.add(new Bay(Rounds.get(round), have, hold, to)); }

    /** Everything this machine takes. The numbers are those of this side: a player's own game knows them as well. */
    public static List<Bay> bays(Entity e) {
        List<Bay> l = new ArrayList<>(5); String id = id(e);
        if (e instanceof TankEntity t) {
            bay(l, id, "ap", t.ap, t.maxAp(), n -> t.ap = n); bay(l, id, "he", t.he, t.maxHe(), n -> t.he = n);
            if (t instanceof DestroyerEntity d && d.sprut()) bay(l, id, "gm", d.rockets, d.maxRockets(), n -> d.rockets = n);
            if (t instanceof BradleyEntity b) bay(l, id, "gm", b.tow + b.spare, b.rack() + b.spares(), n -> { b.spare = Math.min(b.spares(), n - b.tow); b.tow = Math.max(b.tow, Math.min(b.rack(), n - b.spare)); });
            if (t instanceof FleetTank f) { extra(l, "smoke_pot", f.smokes, f.kind().smoke, n -> f.smokes = n); if (!f.kind().dazzler) extra(l, "aps_charge", f.shield, f.kind().aps, n -> f.shield = n); }
        } else if (e instanceof RigEntity t) {
            if (!t.spec.jam) { bay(l, id, "shot", t.ammo + t.stock, t.spec.rounds + t.reserve(), n -> t.stock = n - t.ammo); if (t.spec.muzzles != null) bay(l, id, "belt", t.rounds() + t.cans, t.spec.belt * 2, n -> t.cans = n - t.rounds()); }
        } else if (e instanceof TruckEntity t) {
            for (int k = 0; k < 2; k++) { int i = k; bay(l, id, k == 0 ? "shot" : "big", (t.kind == k ? t.ammo : 0) + t.stock[k], TruckEntity.POD[k] * 2, n -> t.stock[i] = n - (t.kind == i ? t.ammo : 0)); }
        } else if (e instanceof HeliEntity t) {
            if (!t.spec().water) for (int k = 0; k < 3; k++) { int i = k; bay(l, id, t.spec().names[k], t.ammo[k], t.spec().max[k], n -> t.ammo[i] = n); }
            extra(l, "flares", t.flares, t.spec().flares, n -> t.flares = n);
        } else if (e instanceof AircraftEntity t) {
            for (int k = 0; k < 3; k++) { int i = k; if (!t.arms()[k].box()) bay(l, id, t.arms()[k].key(), t.ammo[k], t.arms()[k].max(), n -> t.ammo[i] = n); }
        } else if (e instanceof ShipEntity t) {
            for (int k = 0; k < t.spec().arms.length && k < 3; k++) { int i = k; if (t.spec().arms[k].what() != Ship.WATER) bay(l, id, t.spec().arms[k].key(), t.ammo[k], t.spec().arms[k].max(), n -> t.ammo[i] = n); }
        } else if (e instanceof LunEntity t) {
            bay(l, id, "moskit", t.missiles, LunEntity.MAX_MISSILES, n -> t.missiles = n); bay(l, id, "gun", t.shells, LunEntity.MAX_SHELLS, n -> t.shells = n);
        } else if (e instanceof PickupEntity t) {
            if (t.spec.weapon != Pickup.NONE) bay(l, id, "gun", (int) (t.vis[PickupEntity.AMMO] + t.vis[PickupEntity.SPARE]), t.spec.belt + t.spec.spare, n -> t.vis[PickupEntity.SPARE] = n - t.vis[PickupEntity.AMMO]);
        } else if (e instanceof MortarEntity t) bay(l, id, "mine", t.mines(), t.most(), t::mines);
        else if (e instanceof AirPostEntity t && !t.radar()) bay(l, id, "shot", t.rounds(), AirPostEntity.FULL, t::rounds);
        return l;
    }
    /** The machines that ask by the names of their slots, for the lines under a round. */
    public static void slots(BiConsumer<String, String> out) {
        for (HeliModel.Spec k : HeliModel.all()) if (!k.water) for (int i = 0; i < 3; i++) if (k.max[i] > 0) out.accept(k.id, k.names[i]);
        for (var k : Map.of("f35b", JetArms.F35B, "su57", JetArms.SU57, "su47", JetArms.SU47, "a10", JetArms.A10, "b2", JetArms.B2).entrySet()) for (JetArms.Slot s : k.getValue()) out.accept(k.getKey(), s.key());
        for (JetKind k : JetKind.ALL.values()) for (JetArms.Slot s : k.arms) out.accept(k.id, s.key());
        for (Ship.Spec k : Ship.ALL) for (Ship.Arm a : k.arms) out.accept(k.id, a.key());
    }

    // ================================================================== without end
    private static boolean rich(Entity e) { return e instanceof Player p && p.hasInfiniteMaterials(); }
    /** Until which tick of its life a machine that a creative player had in hand goes on having shells without end: a salvo ends after he has let go. */
    private static final Map<Entity, Integer> GIFT = new java.util.WeakHashMap<>();
    /** Whether its rounds come from nowhere: the owner of the server wants it so, or a creative player is at it. */
    public static boolean free(Entity e) {
        if (!Conf.main.finite_shells) return true;
        boolean gift = false; for (Entity p : e.getPassengers()) if (rich(p)) { gift = true; break; }
        if (!gift && e instanceof Remote r && r.mission() != null && e.level() instanceof ServerLevel l && rich(l.getPlayerByUUID(r.mission().by))) gift = true;
        if (gift) { GIFT.put(e, e.tickCount + 1200); return true; }
        Integer t = GIFT.get(e); return t != null && t > e.tickCount;
    }

    // ================================================================== by hand
    private static void say(Player p, Component c) { p.displayClientMessage(c, true); }
    private static Component count(Bay b, int have) { return Component.empty().append(b.round.name()).append(": " + have + " / " + b.hold); }
    private static MutableComponent list(List<Bay> l) { MutableComponent c = Component.empty(); Set<String> had = new HashSet<>(); for (Bay b : l) if (had.add(b.round.id())) { if (had.size() > 1) c.append(", "); c.append(b.round.name()); } return c; }
    /**
     * A hand with a round in it on the hull. @return true if that is what the hand meant: then nobody climbs in
     */
    public static boolean load(Entity e, Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand); Rounds.Round r = Rounds.of(held);
        if (r == null) return false;
        if (p.level().isClientSide()) return true;
        if (e instanceof Heavy && !Keys.open(p, e)) { if (p instanceof ServerPlayer s) Keys.refuse(s, e); return true; }
        List<Bay> all = bays(e); if (all.isEmpty()) return true; boolean fits = false; int put = 0; Bay last = null;
        for (int k = p.isSecondaryUseActive() ? 64 : 1; k > 0 && !held.isEmpty(); k--) {
            Bay to = null; for (Bay b : bays(e)) if (b.round == r) { fits = true; if (b.wants()) { to = b; break; } }
            if (to == null) break;
            to.add(); put++; last = to; if (!p.hasInfiniteMaterials()) held.shrink(1);
        }
        if (put > 0) { say(p, count(last, now(e, last)).copy().withStyle(ChatFormatting.GREEN)); clank(e, r); told(e); }
        else if (!fits) say(p, Component.translatable("hud.monolith_f35b.round_wrong", list(all)).withStyle(ChatFormatting.GOLD));
        else for (Bay b : all) if (b.round == r) { say(p, Component.translatable("hud.monolith_f35b.round_full", count(b, b.have)).withStyle(ChatFormatting.GRAY)); break; }
        return true;
    }
    private static int now(Entity e, Bay b) { for (Bay k : bays(e)) if (k.round == b.round && k.hold == b.hold) return k.have; return b.have; }
    private static void clank(Entity e, Rounds.Round r) { boolean small = r.tab().equals("belt"); e.playSound(MonolithF35B.SND_TANK_LOAD, small ? 0.6f : 0.9f, small ? 1.35f : r.tab().equals("shell") ? 1.05f : 0.8f); }

    // ================================================================== out of a crate
    private static final Set<String> CRATES = Set.of("ammo_crate", "weapon_crate");
    /** Crates and racks of ammunition and the bodies of lorries within reach. */
    public static List<Container> stores(ServerLevel l, Entity e, double reach) {
        List<Container> o = new ArrayList<>(); double w = e.getBbWidth() / 2 + reach; BlockPos at = e.blockPosition();
        for (int cx = (int) Math.floor((e.getX() - w) / 16); cx <= (int) Math.floor((e.getX() + w) / 16); cx++) for (int cz = (int) Math.floor((e.getZ() - w) / 16); cz <= (int) Math.floor((e.getZ() + w) / 16); cz++) {
            LevelChunk c = l.getChunkSource().getChunkNow(cx, cz); if (c == null) continue;
            for (BlockEntity b : c.getBlockEntities().values()) {
                BlockPos q = b.getBlockPos(); if (Math.abs(q.getX() - at.getX()) > w || Math.abs(q.getZ() - at.getZ()) > w || Math.abs(q.getY() - at.getY()) > 5) continue;
                var k = BuiltInRegistries.BLOCK.getKey(b.getBlockState().getBlock()); if (!k.getNamespace().equals("monolith_f35b") || !CRATES.contains(k.getPath())) continue;
                Container s = HopperBlockEntity.getContainerAt(l, q); if (s != null && !(s instanceof net.minecraft.world.RandomizableContainer r && r.getLootTable() != null)) o.add(s);
            }
        }
        for (PickupEntity t : l.getEntitiesOfClass(PickupEntity.class, e.getBoundingBox().inflate(reach), t -> t != e && !t.isRemoved() && t.trunk.getContainerSize() > 0)) o.add(t.trunk);
        return o;
    }
    /** Lays in one box of anything that is wanted. @return what went in, or null */
    static Bay fetch(Entity e, List<Container> from) {
        if (from.isEmpty()) return null;
        List<Bay> l = bays(e); l.removeIf(b -> !b.wants()); l.sort(java.util.Comparator.comparingDouble(b -> b.have / (double) b.hold));
        for (Bay b : l) for (Container c : from) for (int i = 0, n = c.getContainerSize(); i < n; i++) if (Rounds.of(c.getItem(i)) == b.round) { c.removeItem(i, 1); c.setChanged(); b.add(); clank(e, b.round); told(e); return b; }
        return null;
    }
    /** A workshop on wheels hands up what lies in its own body and in the crates about. */
    static boolean supply(PickupEntity shop, Entity e) {
        if (!(e.level() instanceof ServerLevel l)) return false; List<Container> from = stores(l, e, 6); from.add(0, shop.trunk); return fetch(e, from) != null;
    }
    /** Full to the brim, for whoever sets machines up. */
    /** @return false: it carries nothing that could be filled */
    public static boolean fill(Entity e) { List<Bay> l = bays(e); for (Bay b : l) b.to.accept(b.hold); return !l.isEmpty(); }

    // ================================================================== the crew
    /** What the crew has been told is gone. */
    private static final Map<Entity, Integer> TOLD = new java.util.WeakHashMap<>();
    private static void told(Entity e) { TOLD.remove(e); }
    public static void init() { ServerTickEvents.END_SERVER_TICK.register(Shells::tick); }
    private static boolean still(Entity e) {
        if (e instanceof AircraftEntity a) return a.st.onGround && a.st.vel.len() < 1; if (e instanceof HeliEntity h) return h.st.onGround && h.st.vel.len() < 1;
        return !(e instanceof Heavy h) || h.rigid().vel.len() < (e instanceof ShipEntity || e instanceof LunEntity ? 1.5 : 0.8);
    }
    private static void tick(MinecraftServer s) {
        int now = s.getTickCount(); if (now % 10 != 3 || !Conf.main.finite_shells) return;
        Set<Entity> seen = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
        for (ServerPlayer p : s.getPlayerList().getPlayers()) {
            if (p.isSpectator() || p.isCreative() || !p.isAlive()) continue; ServerLevel l = p.level();
            Entity in = p.getRootVehicle(); if (in != p) { if (seen.add(in)) serve(l, in, p, now); continue; }
            for (Heavy h : Solid.all(l)) { Entity e = h.self(); if (e.distanceToSqr(p) < 196 && e.getPassengers().isEmpty() && seen.add(e)) serve(l, e, p, now); }
            for (MortarEntity m : l.getEntitiesOfClass(MortarEntity.class, p.getBoundingBox().inflate(8))) if (seen.add(m)) serve(l, m, p, now);
        }
    }
    private static void serve(ServerLevel l, Entity e, ServerPlayer p, int now) {
        if (free(e)) return; List<Bay> all = bays(e); if (all.isEmpty()) return;
        boolean want = false; int none = 0; for (int i = 0; i < all.size(); i++) { if (all.get(i).wants()) want = true; if (all.get(i).have <= 0) none |= 1 << i; }
        if (want && still(e) && Keys.open(p, e)) {
            Bay b = fetch(e, stores(l, e, 7)); if (b != null) { Component c = Component.translatable("hud.monolith_f35b.round_loading", count(b, now(e, b))).withStyle(ChatFormatting.GREEN); say(p, c); for (Entity o : e.getPassengers()) if (o instanceof ServerPlayer q && q != p) say(q, c); return; }
        }
        // the last round is gone: once, to everybody aboard
        int was = TOLD.getOrDefault(e, 0); if (none == 0) { if (was != 0) TOLD.remove(e); return; } if ((none & ~was) == 0 || p.getRootVehicle() != e) return;
        List<Bay> gone = new ArrayList<>(); for (int i = 0; i < all.size(); i++) if ((none & ~was & 1 << i) != 0) gone.add(all.get(i)); TOLD.put(e, none);
        Component c = Component.translatable("hud.monolith_f35b.round_gone", list(gone)).withStyle(ChatFormatting.GOLD); for (Entity o : e.getPassengers()) if (o instanceof ServerPlayer q) q.displayClientMessage(c, false);
    }
}
