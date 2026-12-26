package com.monolith.f35b.garage;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Burn;
import com.monolith.f35b.entity.Depot;
import com.monolith.f35b.entity.Glass;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.TankEntity;
import com.monolith.f35b.entity.Tracks;
import com.monolith.f35b.entity.Wheels;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.physics.Tyres;
import com.monolith.f35b.physics.V3;
import com.monolith.f35b.oil.Fuel;
import com.monolith.f35b.oil.Oil;
import com.monolith.f35b.suit.Livery;
import com.monolith.f35b.war.War;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;

/**
 * Hands on a machine: another tyre, a wheel off, plugs and a pump, a kit that beats out dents, a new window. All of it is held, not clicked: the thing in the hand
 * is used for as long as the work takes, both sides look at the same spot, and the server does what is to be done when the time is up.
 */
public final class Garage {
    public enum Do { FIT, STRIP, PATCH, MEND, GLAZE, TRACK, CRACK, ALARM, DOUSE, DRAIN, NOTHING }
    /** Tyres by kind, see {@link Tyres}. */
    public static final Item[] TYRE = new Item[Tyres.KINDS];
    public static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    public static Item WRENCH, GUN, PATCH, KIT, PANE, CROW, SIREN, FOAM, HOSE, RUBBER;
    public static final double REACH = 4.7;
    private static final String[] NAMES = {"", "road", "mud", "winter", "army"};

    /** What the eye rests on and what the thing in the hand would do there. @param i wheel or window @param ticks how long it takes, 0: as long as there is something left @param no the reason why not, or null */
    public record Job(Do what, Heavy h, int i, int ticks, String no) {
        boolean same(Job o) { return o != null && o.what == what && o.h == h && o.i == i; }
    }
    /** Where each player is with his work; the client has a map of its own. */
    private static final Map<UUID, Job> SERVER = new java.util.HashMap<>(), CLIENT = new java.util.HashMap<>();
    /** Client: the share of the work that is done, -1 when nobody works. */
    public static float progress = -1;

    private Garage() { }
    private static Item add(String id, Do what, int kind, java.util.function.UnaryOperator<Item.Properties> f) {
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        Item i = Registry.register(BuiltInRegistries.ITEM, k, new Tool(f.apply(new Item.Properties().setId(k)), what, kind));
        ITEMS.put(id, i);
        return i;
    }
    public static void init() {
        for (int k = 1; k < Tyres.KINDS; k++) TYRE[k] = add("tyre_" + NAMES[k], Do.FIT, k, p -> p.stacksTo(4));
        WRENCH = add("wheel_wrench", Do.STRIP, 0, p -> p.stacksTo(1)); GUN = add("impact_wrench", Do.STRIP, 1, p -> p.stacksTo(1));
        PATCH = add("tyre_kit", Do.PATCH, 0, p -> p.durability(12)); KIT = add("repair_kit", Do.MEND, 0, p -> p.durability(40)); PANE = add("car_glass", Do.GLAZE, 0, p -> p.stacksTo(16));
        CROW = add("crowbar", Do.CRACK, 0, p -> p.durability(12)); SIREN = add("car_alarm", Do.ALARM, 0, p -> p.stacksTo(16));
        FOAM = add("extinguisher", Do.DOUSE, 0, p -> p.durability(10));
        HOSE = add("fuel_hose", Do.DRAIN, 0, p -> p.durability(60));
        RUBBER = add("rubber", Do.NOTHING, 0, p -> p);
        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            ItemStack s = p.getItemInHand(hand);
            if (!tool(s) || p.isPassenger() || p.isSpectator()) return InteractionResult.PASS;
            InteractionResult r = begin(p, s, hand);
            return r == InteractionResult.PASS && e instanceof Heavy ? InteractionResult.FAIL : r;           // with a wheel in his arms nobody gets in
        });
    }
    public static List<Item> all() { return new ArrayList<>(ITEMS.values()); }
    public static boolean tool(ItemStack s) { return s.getItem() instanceof Tool t && t.what != Do.NOTHING; }
    /** With this one can cut a tyre. */
    public static boolean blade(ItemStack s) {
        if (s.isEmpty()) return false;
        String n = BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        return s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES) || s.is(Items.TRIDENT) || s.is(Items.SHEARS) || n.contains("knife") || n.contains("bayonet") || n.contains("machete");
    }

    // ================================================================== what is there to be done
    private static boolean has(Player p, Item i) { return p.getInventory().contains(s -> s.is(i)); }
    /** Whose machine it is, or a place where nobody's things are safe. */
    private static boolean may(Player p, Heavy h) {
        Entity e = h.self();
        if (!(e.level() instanceof ServerLevel l) || p.hasInfiniteMaterials() || !War.safe(l, e.blockPosition())) return true;
        UUID o = e.getAttached(Livery.OWNER);
        return o == null || o.equals(p.getUUID());
    }

    /** The job under the crosshair for the thing in this hand; null: nothing that has to do with a machine. Up on a lift everything takes half as long. */
    public static Job look(Player p, ItemStack s) { Job j = find(p, s); return j != null && j.ticks > 0 && j.h.solid().lifted() ? new Job(j.what, j.h, j.i, j.ticks / 2, j.no) : j; }
    private static Job find(Player p, ItemStack s) {
        if (!(s.getItem() instanceof Tool k) || k.what == Do.NOTHING) return null;
        Level l = p.level();
        Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(REACH));
        var b = l.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (b.getType() != HitResult.Type.MISS) to = b.getLocation().add(to.subtract(from).normalize().scale(0.05));
        Wheels.Strike w = Wheels.first(l, from, to, e -> !(e instanceof WreckEntity), 1, null);
        Matter.Hit m = Matter.ray(l, from, to, p);
        if (m != null && m.h() instanceof WreckEntity) m = null;
        Heavy h = w != null ? w.f().h : m != null ? m.h() : null;
        if (h == null) return null;
        Do d = k.what;
        if (d == Do.MEND) {
            int side = m != null && h instanceof TankEntity v ? Tracks.wanted(v, m.where()) : -1;                  // low in the flank it is the track that is meant
            if (side >= 0) return new Job(Do.TRACK, h, side, has(p, GUN) ? 90 : has(p, WRENCH) ? 120 : 160, moving(h) ? "moving" : null);
            return new Job(d, h, 0, 0, moving(h) ? "moving" : Matter.damage(h) < 0.004 ? "whole" : null);
        }
        if (d == Do.GLAZE) return glaze(l, p, h, m, from, to);
        if (d == Do.CRACK) return new Job(d, h, 0, h instanceof PickupEntity ? 160 : 300, moving(h) ? "moving" : Keys.of(h.self()).mode() == Keys.OPEN || Keys.open(p, h.self()) ? "unlocked" : !l.isClientSide() && War.safe(l, h.self().blockPosition()) ? "guarded" : null);
        if (d == Do.DOUSE) return new Job(d, h, 0, 50, Burn.on(h) ? null : "cold");
        if (d == Do.DRAIN) {                                                        // what is left in the tank, and whether he may, only the server knows
            Entity e = h.self(); int f = Fuel.kind(e); boolean s1 = !l.isClientSide();
            return new Job(d, h, 0, 70, moving(h) ? "moving" : f == Fuel.NONE || f == Fuel.CHARGE ? "no_tank" : !has(p, Oil.can(Fuel.NONE)) ? "no_can" : s1 && !Keys.open(p, e) ? "cap" : s1 && !may(p, h) ? "guarded" : s1 && h.solid().fuel.left() < 0.9 / Fuel.cans(e) ? "dry" : null);
        }
        if (d == Do.ALARM) return new Job(d, h, 0, 60, moving(h) ? "moving" : Keys.of(h.self()).alarm() ? "alarm_has" : null);
        Tyres t = Wheels.of(h);
        if (t == null) return null;
        int i = w != null ? w.i() : -1;
        if (i < 0) i = Wheels.nearest(t, m.at(), 0.9, j -> d == Do.STRIP ? t.kind[j] != Tyres.NONE : !t.fine(j));      // a wheel that is in a bad way is meant even if the eye rests beside it
        if (i < 0) return null;
        String no = moving(h) ? "moving" : null;
        boolean gun = s.is(GUN) || has(p, GUN), key = has(p, WRENCH);
        if (d == Do.FIT) return new Job(d, h, i, gun ? 40 : key ? 90 : 140, no != null ? no : t.kind[i] == k.kind && t.air[i] > 0.9f && t.rubber[i] > 0.9f ? "same" : null);
        if (d == Do.STRIP) return new Job(d, h, i, gun ? 30 : 70, no != null ? no : t.kind[i] == Tyres.NONE ? "bare" : !may(p, h) ? "foreign" : null);
        return new Job(d, h, i, 60, no != null ? no : t.kind[i] == Tyres.NONE ? "bare" : t.rubber[i] < 0.3f ? "torn" : t.air[i] > 0.97f && t.leak[i] <= 0 ? "full" : null);
    }
    private static Job glaze(Level l, Player p, Heavy h, Matter.Hit m, Vec3 from, Vec3 to) {
        int i = Glass.broken(h, from, to, m == null ? null : m.at());
        return new Job(Do.GLAZE, h, i, 45, moving(h) ? "moving" : i < 0 ? "glass_whole" : null);
    }
    private static boolean moving(Heavy h) { return (h.self().level().isClientSide() ? h.self().getDeltaMovement().length() * 20 : h.rigid().vel.len()) > 0.7; }

    /** The key goes down. */
    private static InteractionResult begin(Player p, ItemStack s, InteractionHand hand) {
        Job j = look(p, s);
        if (j == null) return InteractionResult.PASS;
        boolean client = p.level().isClientSide();
        if (j.no != null) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.garage_" + j.no), true); return client ? InteractionResult.FAIL : InteractionResult.CONSUME; }
        (client ? CLIENT : SERVER).put(p.getUUID(), j);
        p.startUsingItem(hand);
        return InteractionResult.SUCCESS;
    }

    // ================================================================== at work
    /** Client: the hands are free. The server ends a job by itself, and what is left of it here would spoil the next one. */
    public static void idle(Player p) { CLIENT.remove(p.getUUID()); progress = -1; }
    private static void work(Level l, Player p, ItemStack s, int t) {
        boolean client = l.isClientSide();
        Map<UUID, Job> all = client ? CLIENT : SERVER;
        Job was = all.get(p.getUUID()), j = look(p, s);
        if (client && was == null && j != null && j.no == null) all.put(p.getUUID(), was = j);              // a click on the hull goes to the server alone, see Doors: this side only learns that the hands are busy
        if (was == null || j == null || !was.same(j) || j.no != null || was.h.self().isRemoved()) { stop(p, all, client); return; }
        if (client) { progress = j.what == Do.MEND ? 1 - Matter.damage(j.h) : Math.min(1, t / (float) j.ticks); return; }
        ServerLevel sl = (ServerLevel) l;
        Vec3 at = spot(p, j);
        boolean gun = s.is(GUN) || has(p, GUN);
        switch (j.what) {
            case FIT, STRIP -> {
                if (!j.h.solid().lifted()) Wheels.work(j.h, j.i);
                if (gun ? t % 13 == 2 : t % 16 == 2) sl.playSound(null, at.x, at.y, at.z, gun ? MonolithF35B.SND_IMPACT : MonolithF35B.SND_RATCHET, SoundSource.PLAYERS, 0.7f, 0.95f + sl.random.nextFloat() * 0.1f);
            }
            case PATCH -> { if (t % 14 == 2) sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_PUMP, SoundSource.PLAYERS, 0.6f, 0.9f + t * 0.004f); }
            case TRACK -> {
                if (t % 18 == 2) sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_RATCHET, SoundSource.PLAYERS, 0.8f, 0.7f); else if (t % 18 == 11) sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.35f, 1.7f);
                if (t % 9 == 2) sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 4, 0.05, 0.05, 0.05, 0.25);
            }
            case CRACK -> {
                if (t == 4) Keys.stir(j.h.self(), p);
                if (t % 16 == 2) { sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 0.4f, 1.5f + sl.random.nextFloat() * 0.3f); sl.sendParticles(Fx.CRIT, at.x, at.y, at.z, 3, 0.05, 0.05, 0.05, 0.1); }
                if (t % 23 == 9) sl.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 0.3f, 0.5f);
            }
            case DOUSE -> {
                if (t % 13 == 1) sl.playSound(null, p.getX(), p.getY() + 1, p.getZ(), MonolithF35B.SND_TYRE_HISS, SoundSource.PLAYERS, 1f, 0.55f);
                Vec3 o = p.getEyePosition().add(p.getViewVector(1).scale(0.6)).add(0, -0.35, 0); for (int i = 1; i <= 4; i++) { Vec3 q = o.lerp(at, i / 4.0); sl.sendParticles(ParticleTypes.CLOUD, true, true, q.x, q.y, q.z, 1, 0.05 * i, 0.05 * i, 0.05 * i, 0.02); }
            }
            case DRAIN -> { if (t % 17 == 2) sl.playSound(null, at.x, at.y, at.z, t < 20 ? MonolithF35B.SND_PUMP : SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 0.7f, 0.7f + t * 0.004f); }
            case ALARM -> { if (t % 15 == 2) sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_RATCHET, SoundSource.PLAYERS, 0.4f, 1.4f); }
            case GLAZE -> { if (t % 12 == 2) sl.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_HIT, SoundSource.PLAYERS, 0.5f, 1.2f); }
            case MEND -> {
                if (t % 5 == 0) sl.sendParticles(Fx.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 6, 0.06, 0.06, 0.06, 0.35);
                if (t % 22 == 2) sl.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_FACTORY, SoundSource.PLAYERS, 0.45f, 1.25f);
                if (t % (j.h.solid().lifted() ? 5 : 10) == 4) { Depot.dents(j.h.self(), 0.04f); hurt(p, s, 1); if (s.isEmpty() || Matter.damage(j.h) < 0.004) { sl.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4f, 1.6f); stop(p, all, false); } }
                return;
            }
            default -> { }
        }
        if (t < j.ticks) return;
        done(sl, p, s, j, at);
        stop(p, all, false);
        p.getCooldowns().addCooldown(s, 6);
    }
    private static void hurt(Player p, ItemStack s, int n) { if (!p.hasInfiniteMaterials()) s.hurtAndBreak(n, p, p.getUsedItemHand()); }
    private static void stop(Player p, Map<UUID, Job> all, boolean client) { all.remove(p.getUUID()); if (client) progress = -1; p.stopUsingItem(); }
    /** Where the hands are. */
    private static Vec3 spot(Player p, Job j) {
        Vec3 from = p.getEyePosition(), to = from.add(p.getViewVector(1).scale(REACH));
        Wheels.Strike w = Wheels.first(p.level(), from, to, e -> e == j.h.self(), 1, null);
        if (w != null) return from.lerp(to, w.t());
        Matter.Hit m = Matter.ray(p.level(), from, to, p);
        return m == null ? from.lerp(to, 0.4) : m.where();
    }
    private static void give(Player p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }

    private static void done(ServerLevel l, Player p, ItemStack s, Job j, Vec3 at) {
        Tyres t = Wheels.of(j.h);
        switch (j.what) {
            case FIT -> {
                int was = t.kind[j.i]; boolean good = was != Tyres.NONE && t.air[j.i] > 0.6f && t.rubber[j.i] > 0.7f;
                Wheels.fit(j.h, j.i, ((Tool) s.getItem()).kind);
                if (!p.hasInfiniteMaterials()) { s.shrink(1); if (good) give(p, new ItemStack(TYRE[was])); }
                l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_LOAD, SoundSource.PLAYERS, 0.6f, 1.5f); say(p, "fitted");
            }
            case STRIP -> {
                int was = t.kind[j.i]; boolean good = t.air[j.i] > 0.4f && t.rubber[j.i] > 0.6f;
                Wheels.fit(j.h, j.i, Tyres.NONE);
                if (good) give(p, new ItemStack(TYRE[was]));
                l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_LOAD, SoundSource.PLAYERS, 0.6f, 1.1f); say(p, good ? "stripped" : "scrap");
            }
            case CRACK -> { Keys.force(j.h.self()); hurt(p, s, 1); l.playSound(null, at.x, at.y, at.z, SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 1f, 0.8f); say(p, "cracked"); }
            case DRAIN -> {
                Entity e = j.h.self(); int f = Fuel.kind(e); ItemStack can = p.getInventory().getNonEquipmentItems().stream().filter(x -> x.is(Oil.can(Fuel.NONE))).findFirst().orElse(ItemStack.EMPTY);
                if (can.isEmpty() && !p.hasInfiniteMaterials()) return;
                if (!p.hasInfiniteMaterials()) can.shrink(1); Fuel.draw(e); give(p, new ItemStack(Oil.can(f))); hurt(p, s, 1);
                l.playSound(null, at.x, at.y, at.z, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1f, 0.7f); p.displayClientMessage(Component.translatable("hud.monolith_f35b.garage_drained", Oil.name(f), Math.round(j.h.solid().fuel.left() * 100)), true);
            }
            case DOUSE -> { Burn.douse(j.h); hurt(p, s, 1); say(p, "doused"); }
            case ALARM -> { if (!(p instanceof ServerPlayer q) || !Keys.fit(q, j.h.self())) { say(p, "alarm_foreign"); return; } if (!p.hasInfiniteMaterials()) s.shrink(1); l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_CAR_LOCK, SoundSource.PLAYERS, 0.8f, 1f); say(p, "alarm_fitted"); }
            case TRACK -> { Tracks.fit((TankEntity) j.h, j.i); hurt(p, s, 4); l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_LOAD, SoundSource.PLAYERS, 0.9f, 0.9f); say(p, "tracked"); }
            case PATCH -> { Wheels.patch(j.h, j.i); hurt(p, s, 1); l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TYRE_HISS, SoundSource.PLAYERS, 0.6f, 1.5f); say(p, "patched"); }
            case GLAZE -> {
                Glass.glaze(j.h, j.i); if (!p.hasInfiniteMaterials()) s.shrink(1);
                l.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1f, 1f); l.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), at.x, at.y, at.z, 6, 0.2, 0.2, 0.2, 0.02); say(p, "glazed");
            }
            default -> { }
        }
    }
    private static void say(Player p, String k) { p.displayClientMessage(Component.translatable("hud.monolith_f35b.garage_" + k), true); }

    /** Everything in the garage that is used on a machine. */
    public static final class Tool extends Item {
        public final Do what;
        /** Of a tyre its kind, of a wrench 1 when it is driven by a motor. */
        public final int kind;
        Tool(Properties p, Do what, int kind) { super(p); this.what = what; this.kind = kind; }
        @Override public InteractionResult use(Level l, Player p, InteractionHand hand) { return what == Do.NOTHING || p.isPassenger() ? InteractionResult.PASS : begin(p, p.getItemInHand(hand), hand); }
        @Override public int getUseDuration(ItemStack s, LivingEntity who) { return what == Do.NOTHING ? 0 : 72000; }
        @Override public ItemUseAnimation getUseAnimation(ItemStack s) { return what == Do.NOTHING ? ItemUseAnimation.NONE : ItemUseAnimation.BRUSH; }
        @Override public void onUseTick(Level l, LivingEntity who, ItemStack s, int left) { if (who instanceof Player p && (!l.isClientSide() || p.isLocalPlayer())) work(l, p, s, 72000 - left); }
        @Override public boolean releaseUsing(ItemStack s, Level l, LivingEntity who, int left) { boolean c = l.isClientSide(); (c ? CLIENT : SERVER).remove(who.getUUID()); if (c) progress = -1; return false; }
        @Override
        public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) {
            String n = BuiltInRegistries.ITEM.getKey(this).getPath();
            out.accept(Component.translatable("info.monolith_f35b." + n).withStyle(ChatFormatting.GRAY));
            if (what == Do.FIT) out.accept(Component.translatable("info.monolith_f35b.tyre_use").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
