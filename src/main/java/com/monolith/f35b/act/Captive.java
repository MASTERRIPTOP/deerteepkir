package com.monolith.f35b.act;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Seats;
import com.monolith.f35b.life.DragEntity;
import com.monolith.f35b.life.Life;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * A man taken alive. Cuffs or a tie on his wrists: he does nothing of his own will. He stands where he has been put, goes where he is led, also into a vehicle or
 * a boot, and comes out of it only when somebody else takes him out. No weapon, no pockets, no pocket computer, no word of command and no journey helps him, and
 * whoever leaves the game comes back into the place he has left. A sack over his head: he does not see where. A taser makes the first seconds possible.
 * What ends it: a friend who cuts the tie or brings the key, a ransom his captor has named, death, and, because a game in which one can be held for ever
 * is a game one leaves, a set time after which the lock opens by itself.
 */
public final class Captive {
    public static final int BOUND = 1, TIE = 2, STUN = 4, LED = 8, HOOD = 16;
    static final int CUFFS_ON = 1, TIE_ON = 2, TEAR = 600, RANGE = 7;

    static final class Rec { int bind; int ticks; String by = "", id = "", land = ""; long price; /* what he sits in, and where: -1 the boot, -2 nowhere */ String car = ""; int seat = -2; }
    public static final class Conf { public boolean enabled = true, search = true; public int cuffMinutes = 20, tieMinutes = 10; /** He can work at a tie until it tears. */ public boolean tear = false; /** What he may still type, besides the words of whoever guards the door of the server. */ public List<String> words = new ArrayList<>(List.of("ransom")); }
    static final class Saved { Map<String, Rec> held = new HashMap<>(); Conf conf = new Conf(); }
    private static Saved st = new Saved();
    private static final class Work { int target = -1; Item with; int since, touched; }
    private static final Map<UUID, Work> WORK = new HashMap<>();
    private static final Map<UUID, Integer> STUNNED = new HashMap<>(), TEARING = new HashMap<>();
    /** When each player last laid a hand on another: a key held down brings him here every fourth tick. */
    private static final Map<UUID, Integer> TOUCHED = new HashMap<>();
    /**
     * So many ticks without a touch make the next one a new press. A held key comes every fourth tick of the player's own game, and a game that draws few
     * pictures a second sends them in bunches with up to eight ticks between: twelve is beyond that, and still only the pause between two taps of a finger.
     */
    public static final int FRESH = 12;
    private static MinecraftServer server;
    private static boolean changed;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Identifier STILL = MonolithF35B.id("captive_still"), NO_JUMP = MonolithF35B.id("captive_jump");

    public static Item CUFFS, KEY, TIE_ITEM, HOOD_ITEM, TASER;
    private static final List<Item> ITEMS = new ArrayList<>();
    public static List<Item> items() { return ITEMS; }
    public static Conf conf() { return st.conf; }

    /** Says in grey what it is for. */
    private static class Thing extends Item {
        private final String id;
        Thing(Properties p, String id) { super(p); this.id = id; }
        @Override public void appendHoverText(ItemStack s, TooltipContext c, TooltipDisplay d, Consumer<Component> out, TooltipFlag f) { out.accept(Component.translatable("item.monolith_f35b." + id + ".tip").withStyle(ChatFormatting.GRAY)); }
    }
    /** Two darts on wires: whoever they reach stands stiff for five seconds. Twenty-four shots, a breath between two. */
    private static final class Taser extends Thing {
        Taser(Properties p) { super(p, "taser"); }
        @Override
        public InteractionResult use(Level l, Player p, InteractionHand hand) {
            ItemStack s = p.getItemInHand(hand);
            if (held(p)) return InteractionResult.FAIL;
            if (!(p instanceof ServerPlayer q)) return InteractionResult.SUCCESS;
            if (q.getCooldowns().isOnCooldown(s)) return InteractionResult.FAIL;
            Vec3 from = p.getEyePosition(), dir = p.getLookAngle(), to = from.add(dir.scale(RANGE));
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(p, from, to, p.getBoundingBox().expandTowards(dir.scale(RANGE)).inflate(1), e -> e instanceof LivingEntity v && v.isAlive() && !e.isSpectator() && e != p && !(e instanceof Player o && o.isCreative()), RANGE * RANGE);
            Vec3 end = hit == null ? to : hit.getLocation();
            boolean clear = l.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
            ServerLevel sl = q.level();
            for (int i = 1; i <= 10; i++) { Vec3 at = from.add(end.subtract(from).scale(i / 10.0)); sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y - 0.15, at.z, 2, 0.03, 0.03, 0.03, 0.02); }
            sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEE_STING, SoundSource.PLAYERS, 1f, 1.9f);
            if (hit != null && clear && hit.getEntity() instanceof LivingEntity v && st.conf.enabled) {
                stun(v, 100);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, v.getX(), v.getY() + v.getBbHeight() * 0.6, v.getZ(), 24, 0.25, 0.4, 0.25, 0.12);
                sl.playSound(null, v.getX(), v.getY(), v.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.7f, 2f);
                bar(q, "captive.monolith_f35b.did_stun", v.getDisplayName());
            } else bar(q, "captive.monolith_f35b.taser_miss");
            s.hurtAndBreak(1, p, hand); q.getCooldowns().addCooldown(s, 60);
            return InteractionResult.SUCCESS;
        }
    }

    private static Item item(String id, java.util.function.Function<Item.Properties, Item> make, java.util.function.UnaryOperator<Item.Properties> with) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id));
        Item i = Registry.register(BuiltInRegistries.ITEM, key, make.apply(with.apply(new Item.Properties().setId(key)))); ITEMS.add(i); return i;
    }

    static void init() {
        CUFFS = item("handcuffs", p -> new Thing(p, "handcuffs"), p -> p.stacksTo(1));
        KEY = item("cuff_key", p -> new Thing(p, "cuff_key"), p -> p.stacksTo(1));
        TIE_ITEM = item("zip_tie", p -> new Thing(p, "zip_tie"), p -> p.stacksTo(16));
        HOOD_ITEM = item("hood", p -> new Thing(p, "hood"), p -> p.stacksTo(1).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setCameraOverlay(MonolithF35B.id("misc/hood_blur")).setSwappable(false).setDispensable(false).build()));
        TASER = item("taser", Taser::new, p -> p.durability(24));
        ItemGroupEvents.modifyEntriesEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, MonolithF35B.id("arsenal_life"))).register(e -> { for (Item i : ITEMS) e.accept(i); });

        UseEntityCallback.EVENT.register((p, l, hand, e, hit) -> {
            if (held(p) || com.monolith.f35b.entity.Trunks.hidden(e)) return InteractionResult.FAIL;      // with his hands tied he climbs into nothing and touches nobody; and nobody is led out through a shut lid
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (e instanceof Player o) return touch(p, o);
            if (e instanceof MonolithVehicle && p instanceof ServerPlayer q) return seat(q, e);
            return InteractionResult.PASS;
        });
        AttackEntityCallback.EVENT.register((p, l, hand, e, hit) -> held(p) || com.monolith.f35b.entity.Trunks.hidden(e) ? InteractionResult.FAIL : InteractionResult.PASS);
        AttackBlockCallback.EVENT.register((p, l, hand, at, side) -> held(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseBlockCallback.EVENT.register((p, l, hand, hit) -> held(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        UseItemCallback.EVENT.register((p, l, hand) -> held(p) ? InteractionResult.FAIL : InteractionResult.PASS);
        PlayerBlockBreakEvents.BEFORE.register((l, p, at, s, be) -> !held(p));
        ServerLivingEntityEvents.AFTER_DEATH.register((who, src) -> { if (who instanceof ServerPlayer p) died(p); });
    }

    // ------------------------------------------------------------------ who is held
    /** Wrists tied, on either side of the wire. */
    public static boolean bound(Player p) {
        if (p == null) return false;
        if (p instanceof ServerPlayer) return st.held.containsKey(p.getStringUUID());
        long[] m = Acts.here(p.getId()); return m != null && (m[2] & BOUND) != 0;
    }
    public static boolean stunned(Player p) {
        if (p == null) return false;
        if (p instanceof ServerPlayer) return STUNNED.containsKey(p.getUUID());
        long[] m = Acts.here(p.getId()); return m != null && (m[2] & STUN) != 0;
    }
    /** His hands are of no use to him. */
    public static boolean held(Player p) { return bound(p) || stunned(p); }
    public static boolean hooded(Player p) { return p.getItemBySlot(EquipmentSlot.HEAD).is(HOOD_ITEM); }
    static int bits(ServerPlayer p) {
        Rec r = st.held.get(p.getStringUUID());
        return (r == null ? 0 : BOUND | (r.bind == TIE_ON ? TIE : 0)) | (STUNNED.containsKey(p.getUUID()) ? STUN : 0) | (p.getVehicle() instanceof DragEntity d && d.escorting() ? LED : 0) | (r != null && hooded(p) ? HOOD : 0);
    }
    /** Who holds him and for which country; null: he is free. */
    public static String[] captor(ServerPlayer p) { Rec r = st.held.get(p.getStringUUID()); return r == null || r.id == null || r.id.isEmpty() ? null : new String[]{r.id, r.land == null ? "" : r.land}; }
    /** What is asked for him, 0: nothing yet. */
    public static long price(ServerPlayer p) { Rec r = st.held.get(p.getStringUUID()); return r == null ? 0 : r.price; }
    public static void price(ServerPlayer p, long n) { Rec r = st.held.get(p.getStringUUID()); if (r != null) { r.price = n; changed = true; } }
    /** The staff lets somebody go: true if he was held. */
    public static boolean letGo(ServerPlayer o) { if (!st.held.containsKey(o.getStringUUID())) return false; if (o.getVehicle() instanceof MonolithVehicle) o.stopRiding(); release(o, null); return true; }
    /** For so many minutes at the most a man can be held, whatever he is tied with. */
    public static void most(int minutes) { st.conf.cuffMinutes = st.conf.tieMinutes = Math.max(1, Math.min(1440, minutes)); changed = true; }
    /** Who is held, by whom and for how long yet: a line for each who is in the game. */
    public static List<String> list(MinecraftServer s) { List<String> l = new ArrayList<>(); for (ServerPlayer p : s.getPlayerList().getPlayers()) { Rec r = st.held.get(p.getStringUUID()); if (r != null) l.add(name(p) + ": " + (r.bind == CUFFS_ON ? "наручники" : "стяжка") + ", связал " + r.by + ", ещё " + remains(p) + " мин, " + (int) p.getX() + " " + (int) p.getY() + " " + (int) p.getZ()); } return l; }
    /** How many minutes he can still be held. */
    public static int remains(ServerPlayer p) { Rec r = st.held.get(p.getStringUUID()); return r == null ? 0 : Math.max(0, (r.bind == CUFFS_ON ? st.conf.cuffMinutes : st.conf.tieMinutes) - r.ticks / 1200); }
    /** For the trials: tied by the server's word, and let go by it. */
    public static void testBind(ServerPlayer o, ServerPlayer by, int kind) { bind(o, by, kind); }
    public static void testFree(ServerPlayer o) { release(o, null); STUNNED.remove(o.getUUID()); pace(o); Acts.dirty = true; }
    /** For the trials: how he is tied, 0 not at all. */
    public static int kind(ServerPlayer p) { Rec r = st.held.get(p.getStringUUID()); return r == null ? 0 : r.bind; }

    private static void bar(ServerPlayer p, String key, Object... a) { p.displayClientMessage(Component.translatable(key, a), true); }
    private static void sound(ServerPlayer at, SoundEvent s, float pitch) { at.level().playSound(null, at.getX(), at.getY(), at.getZ(), s, SoundSource.PLAYERS, 0.9f, pitch); }
    private static String name(ServerPlayer p) { return p.getGameProfile().name(); }
    private static void give(ServerPlayer p, ItemStack s) { if (!p.getInventory().add(s)) p.drop(s, false); }
    private static boolean cuts(ItemStack s) { return s.is(Items.SHEARS) || s.is(ItemTags.SWORDS) || s.is(ItemTags.AXES); }
    /** He does not resist: stunned, wounded on the ground, or with his hands up. */
    private static boolean easy(ServerPlayer o) { return stunned(o) || Life.down(o) || Acts.handsUp(o); }

    // ------------------------------------------------------------------ hands on him
    /** Something that takes its time and is seen by both: begun again whenever the hand comes off him. True when it is done. */
    private static boolean work(ServerPlayer p, ServerPlayer o, Item with, int need, String key) {
        Work w = WORK.computeIfAbsent(p.getUUID(), k -> new Work()); int now = server.getTickCount();
        if (w.target != o.getId() || w.with != with || now - w.touched > 14) { w.target = o.getId(); w.with = with; w.since = now; }
        w.touched = now; int done = now - w.since;
        if (done < need) { bar(p, "captive.monolith_f35b." + key, name(o), done * 100 / need); bar(o, "captive.monolith_f35b." + key + "_by", name(p), done * 100 / need); return false; }
        w.target = -1; return true;
    }

    private static InteractionResult touch(Player by, Player whom) {
        ItemStack held = by.getMainHandItem(); Item it = held.getItem(); boolean tied = bound(whom);
        boolean ours = it == CUFFS || it == TIE_ITEM || it == KEY || it == HOOD_ITEM || tied && (held.isEmpty() && !Life.down(whom) || cuts(held));       // a wounded captive is dragged as any wounded man is
        if (!ours) return InteractionResult.PASS;
        if (!(by instanceof ServerPlayer p) || !(whom instanceof ServerPlayer o)) return InteractionResult.SUCCESS;          // the client: the hand moves, the server decides
        if (!st.conf.enabled || p.distanceToSqr(o) > 14 || !o.isAlive() || o.isSpectator()) return InteractionResult.PASS;
        Rec r = st.held.get(o.getStringUUID());
        // What needs holding (cuffs, a tie, the key, a blade) counts the ticks a key is held. What needs one press (lead, let go, search) must not repeat itself
        // while that same key is still down: the hand that had just put the cuffs on led him and let him go by turns until the finger was lifted.
        int now = server.getTickCount(); Integer before = TOUCHED.put(p.getUUID(), now); boolean fresh = before == null || now - before > FRESH;
        if (r == null) {
            if (it == KEY) return InteractionResult.PASS;
            if (it == HOOD_ITEM) { bar(p, "captive.monolith_f35b.need_bound"); return InteractionResult.SUCCESS; }
            if (o.isCreative()) { bar(p, "captive.monolith_f35b.no_creative"); return InteractionResult.SUCCESS; }
            boolean cuffs = it == CUFFS;
            if (work(p, o, it, easy(o) ? 30 : 80, cuffs ? "cuffing" : "tying")) { bind(o, p, cuffs ? CUFFS_ON : TIE_ON); if (!p.isCreative()) held.shrink(1); }
            return InteractionResult.SUCCESS;
        }
        if (it == CUFFS || it == TIE_ITEM) { bar(p, "captive.monolith_f35b.already"); return InteractionResult.SUCCESS; }
        if (it == KEY) {
            if (r.bind != CUFFS_ON) bar(p, "captive.monolith_f35b.need_cut");
            else if (work(p, o, it, 30, "unlocking")) { release(o, p); bar(p, "captive.monolith_f35b.did_free", name(o)); bar(o, "captive.monolith_f35b.freed_by", name(p)); }
            return InteractionResult.SUCCESS;
        }
        if (cuts(held)) {
            if (r.bind != TIE_ON) bar(p, "captive.monolith_f35b.need_key");
            else if (work(p, o, it, 24, "cutting")) { sound(o, SoundEvents.SHEEP_SHEAR, 1.3f); release(o, p); bar(p, "captive.monolith_f35b.did_free", name(o)); bar(o, "captive.monolith_f35b.freed_by", name(p)); }
            return InteractionResult.SUCCESS;
        }
        if (it == HOOD_ITEM) {
            if (hooded(o)) { bar(p, "captive.monolith_f35b.already_hood"); return InteractionResult.SUCCESS; }
            ItemStack was = o.getItemBySlot(EquipmentSlot.HEAD); if (!was.isEmpty()) give(o, was.copy());                    // his helmet goes into his pockets
            ItemStack hood = held.copyWithCount(1);
            try { Holder<net.minecraft.world.item.enchantment.Enchantment> curse = o.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.BINDING_CURSE); if (hood.getEnchantments().getLevel(curse) == 0) hood.enchant(curse, 1); } catch (RuntimeException ignored) { }       // he does not take it off himself
            o.setItemSlot(EquipmentSlot.HEAD, hood); if (!p.isCreative()) held.shrink(1);
            sound(o, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.8f); bar(p, "captive.monolith_f35b.did_hood", name(o)); bar(o, "captive.monolith_f35b.hooded"); Acts.dirty = true;
            return InteractionResult.SUCCESS;
        }
        // an empty hand on a bound man: one press, one deed
        if (!fresh) return InteractionResult.SUCCESS;
        if (p.isShiftKeyDown()) { if (st.conf.search) search(p, o); else unhood(p, o); return InteractionResult.SUCCESS; }
        if (p.isPassenger()) return InteractionResult.SUCCESS;                                                              // from the next seat he can be searched and no more
        if (o.getVehicle() instanceof MonolithVehicle) { pull(p, o); return InteractionResult.SUCCESS; }                  // through an open window or from the bed of a lorry
        if (o.getVehicle() instanceof DragEntity d && d.escorting()) { boolean mine = d.puller() == p; DragEntity.free(o); Acts.dirty = true; if (mine) { bar(p, "captive.monolith_f35b.lead_off"); return InteractionResult.SUCCESS; } }
        lead(p, o);
        return InteractionResult.SUCCESS;
    }

    private static void bind(ServerPlayer o, ServerPlayer by, int kind) {
        Rec r = new Rec(); r.bind = kind; r.by = name(by); r.id = by.getStringUUID(); r.land = com.monolith.f35b.war.War.side(by); st.held.put(o.getStringUUID(), r); changed = true;
        if (o.getVehicle() instanceof com.monolith.f35b.entity.Heavy && !com.monolith.f35b.life.Evac.stays(o)) o.stopRiding();       // from the controls and from a gun he is taken away at once
        o.closeContainer(); Acts.stop(o); TEARING.remove(o.getUUID()); o.stopUsingItem(); pace(o);
        sound(o, kind == CUFFS_ON ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : SoundEvents.ARMOR_EQUIP_LEATHER.value(), kind == CUFFS_ON ? 1.5f : 1.2f);
        bar(by, kind == CUFFS_ON ? "captive.monolith_f35b.did_cuff" : "captive.monolith_f35b.did_tie", name(o));
        bar(o, kind == CUFFS_ON ? "captive.monolith_f35b.bound_cuffs" : "captive.monolith_f35b.bound_tie", name(by));
        Acts.dirty = true;
    }
    /** Free again. {@code by} gets the cuffs and the sack back; with nobody there they lie at his feet. */
    static void release(ServerPlayer o, ServerPlayer by) {
        Rec r = st.held.remove(o.getStringUUID()); if (r == null) return;
        changed = true; TEARING.remove(o.getUUID()); DragEntity.free(o);
        if (hooded(o)) { o.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); back(o, by, new ItemStack(HOOD_ITEM)); }
        if (r.bind == CUFFS_ON) back(o, by, new ItemStack(CUFFS));
        pace(o); sound(o, r.bind == CUFFS_ON ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : SoundEvents.LEAD_BREAK, 1f); Acts.dirty = true;
    }
    private static void back(ServerPlayer o, ServerPlayer by, ItemStack s) { if (by != null) give(by, s); else o.drop(s, false); }
    private static void unhood(ServerPlayer p, ServerPlayer o) { if (hooded(o)) { o.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY); give(p, new ItemStack(HOOD_ITEM)); Acts.dirty = true; sound(o, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1f); } }

    private static void lead(ServerPlayer p, ServerPlayer o) {
        if (o.isPassenger()) o.stopRiding();
        for (Entity e : p.level().getEntitiesOfClass(DragEntity.class, p.getBoundingBox().inflate(6), d -> d.puller() == p)) e.discard();          // one at a time
        DragEntity d = new DragEntity(DragEntity.TYPE, p.level()); d.setPos(o.getX(), o.getY(), o.getZ()); d.puller(p); d.escort(); p.level().addFreshEntity(d);
        if (!o.startRiding(d, true, false)) { d.discard(); return; }
        bar(p, "captive.monolith_f35b.lead", name(o)); bar(o, "captive.monolith_f35b.led", name(p)); Acts.dirty = true;
    }
    /** Somebody from outside opens the door he sits behind, or the boot, takes him out and has him by the arm. */
    public static void pull(ServerPlayer p, ServerPlayer o) {
        Entity e = o.getVehicle(); if (e == null || !bound(o) || held(p) || Life.down(p) || p.isPassenger()) return;
        if (!com.monolith.f35b.garage.Keys.open(p, e)) { com.monolith.f35b.garage.Keys.refuse(p, e); return; }
        Rec r = st.held.get(o.getStringUUID()); if (r != null) { r.car = ""; r.seat = -2; changed = true; }
        o.stopRiding(); e.playSound(MonolithF35B.SND_CAR_DOOR, 0.9f, 1f);
        if (p.distanceToSqr(o) > 30) { Vec3 at = com.monolith.f35b.entity.Free.place(o, e, p.position()); o.teleportTo(at.x, at.y, at.z); }       // out of a big one he comes down to whoever has taken him out
        if (!Life.down(o)) lead(p, o);
        bar(p, "captive.monolith_f35b.did_pull", name(o)); bar(o, "captive.monolith_f35b.pulled", name(p)); Acts.dirty = true;
    }
    /** Which place of a machine holds a captive whom a hand on its hull means: the one he sits behind, or with a crouch anyone in there. -1: none. */
    public static int meant(com.monolith.f35b.entity.Heavy h, Player p, Vec3 where, Vec3 eye, Vec3 look) {
        if (held(p) || Life.down(p) || p.isPassenger()) return -1; boolean any = false; for (Entity q : h.self().getPassengers()) if (q instanceof Player o && o != p && bound(o)) any = true; if (!any) return -1;
        boolean low = p.isSecondaryUseActive(); if (low && !p.getMainHandItem().isEmpty()) return -1;
        int n = com.monolith.f35b.entity.Doors.places(h), best = -1, seen = -1; double near = 1e9, off = com.monolith.f35b.entity.Doors.NEAR; Vec3 l = look.normalize();
        for (int i = 0; i < n; i++) {
            com.monolith.f35b.physics.V3 s = com.monolith.f35b.entity.Doors.place(h, i); if (s == null) continue; Vec3 at = new Vec3(s.x, s.y, s.z), d = at.subtract(eye); double t = d.dot(l), to = at.distanceTo(where); boolean his = sits(h, i);
            if (to < near) { near = to; best = his ? i : -1; }
            if (his && low && seen < 0) seen = i;
            if (his && t > 0.15 && t < com.monolith.f35b.entity.Doors.REACH + 4 && d.subtract(l.scale(t)).length() < off) { off = d.subtract(l.scale(t)).length(); seen = i; }
        }
        return seen >= 0 ? seen : near < 3.4 ? best : -1;
    }
    private static boolean sits(com.monolith.f35b.entity.Heavy h, int i) { return who(h, i) instanceof Player o && bound(o); }
    public static Entity who(com.monolith.f35b.entity.Heavy h, int i) { return h instanceof Seats.Host t ? t.seats().in(i) : h instanceof com.monolith.f35b.entity.PickupEntity t ? t.in(i) : null; }

    // ------------------------------------------------------------------ no way out of his own
    /** Words the game takes for an order of his: none but the ransom, and what a server asks at its door. The staff is not held back. */
    public static boolean refuses(net.minecraft.commands.CommandSourceStack c, String typed) {
        boolean staff = net.minecraft.commands.Commands.LEVEL_GAMEMASTERS.check(c.permissions()); if (staff && server != null) ordered = server.getTickCount();
        if (staff || !(c.getEntity() instanceof ServerPlayer p) || !bound(p)) return false;
        String w = typed.startsWith("/") ? typed.substring(1) : typed; w = w.split("[ :]", 2)[0].toLowerCase(java.util.Locale.ROOT);
        if (DOOR.contains(w) || st.conf.words != null && st.conf.words.contains(w)) return false;
        p.sendSystemMessage(Component.translatable("captive.monolith_f35b.no_words").withStyle(ChatFormatting.RED)); return true;
    }
    private static final java.util.Set<String> DOOR = java.util.Set.of("login", "l", "register", "reg", "log", "auth", "2fa", "captcha", "changepassword", "cp");
    /** The tick in which somebody of the staff or the server itself has given an order last: what it does to a captive is meant. */
    private static int ordered = -100;
    /**
     * A journey he has asked for before he was tied, or a friend who calls him to his side: it does not take him away. He goes along with what he sits in and with whoever
     * leads him, also over the edge of the world, and where the staff sends him.
     */
    public static boolean stays(ServerPlayer p, ServerLevel to, Vec3 at, java.util.Set<net.minecraft.world.entity.Relative> by) {
        if (server == null || !bound(p) || !p.isAlive() || ordered == server.getTickCount() || p.hasDisconnected()) return false;
        double x = by.contains(net.minecraft.world.entity.Relative.X) ? at.x : at.x - p.getX(), z = by.contains(net.minecraft.world.entity.Relative.Z) ? at.z : at.z - p.getZ();
        if (to == p.level() && x * x + z * z < 64 * 64) return false;
        if (StackWalker.getInstance().walk(f -> f.anyMatch(q -> q.getClassName().startsWith("com.monolith.world.Wrap") || q.getClassName().startsWith("com.monolith.f35b.") && !q.getClassName().startsWith("com.monolith.f35b.mixin.") && !q.getClassName().startsWith("com.monolith.f35b.test.") && !q.getClassName().equals(Captive.class.getName())))) return false;
        bar(p, "captive.monolith_f35b.no_way"); return true;
    }

    /** The captive he leads by the arm, or null. */
    public static ServerPlayer led(ServerPlayer p) {
        ServerPlayer o = null;
        for (DragEntity d : p.level().getEntitiesOfClass(DragEntity.class, p.getBoundingBox().inflate(6), d -> d.puller() == p && d.escorting())) o = d.casualty();
        return o;
    }
    /** With a captive in hand, the use key on a vehicle puts him inside: on a place that is not at any controls. */
    private static InteractionResult seat(ServerPlayer p, Entity vehicle) {
        ServerPlayer o = led(p);
        if (o == null) return InteractionResult.PASS;
        int free = -1;
        if (vehicle instanceof Seats.Host h) {
            Seats s = h.seats();
            for (int i = s.count() - 1; i >= 1 && free < 0; i--) if (s.in(i) == null && s.role(i) == Seats.RIDER) free = i;
            for (int i = s.count() - 1; i >= 1 && free < 0; i--) if (s.in(i) == null) free = i;
        } else if (vehicle instanceof com.monolith.f35b.entity.PickupEntity c) {                      // cars, lorries and bikes keep their seats themselves
            for (int i = c.spec.seats.length - 1; i >= 1 && free < 0; i--) if (c.in(i) == null) free = i;
        } else return InteractionResult.PASS;
        if (free < 0) { bar(p, "captive.monolith_f35b.no_seat"); return InteractionResult.SUCCESS; }
        DragEntity.free(o); Seats.wish(o, vehicle, free);
        if (o.startRiding(vehicle, true, false)) { bar(p, "captive.monolith_f35b.seated", name(o)); Acts.dirty = true; }
        return InteractionResult.SUCCESS;
    }

    // ------------------------------------------------------------------ his pockets
    /** The captive's things as a chest: his 36 places, then boots, legs, chest, head and the other hand. */
    private static final class Pockets implements Container {
        private static final EquipmentSlot[] WORN = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.OFFHAND};
        private final ServerPlayer of;
        Pockets(ServerPlayer of) { this.of = of; }
        @Override public int getContainerSize() { return 45; }
        @Override public boolean isEmpty() { return false; }
        @Override public ItemStack getItem(int i) { return i < 36 ? of.getInventory().getItem(i) : i < 41 ? of.getItemBySlot(WORN[i - 36]) : ItemStack.EMPTY; }
        @Override public void setItem(int i, ItemStack s) { if (i < 36) of.getInventory().setItem(i, s); else if (i < 41) of.setItemSlot(WORN[i - 36], s); Acts.dirty = true; }
        @Override public ItemStack removeItem(int i, int n) { ItemStack s = getItem(i); if (s.isEmpty() || n <= 0) return ItemStack.EMPTY; ItemStack out = s.split(n); if (s.isEmpty()) setItem(i, ItemStack.EMPTY); else setChanged(); return out; }
        @Override public ItemStack removeItemNoUpdate(int i) { ItemStack s = getItem(i); setItem(i, ItemStack.EMPTY); return s; }
        @Override public boolean canPlaceItem(int i, ItemStack s) { return i < 41; }
        @Override public void setChanged() { of.getInventory().setChanged(); Acts.dirty = true; }
        @Override public boolean stillValid(Player p) { return of.isAlive() && !of.isRemoved() && bound(of) && p.distanceToSqr(of) < 25; }
        @Override public void clearContent() { }
    }
    private static void search(ServerPlayer p, ServerPlayer o) {
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new ChestMenu(MenuType.GENERIC_9x5, id, inv, new Pockets(o), 5), Component.translatable("captive.monolith_f35b.search", name(o))));
        bar(o, "captive.monolith_f35b.searched", name(p));
    }

    // ------------------------------------------------------------------ a shock
    /** Stands stiff for so many ticks; a beast is merely slowed. */
    public static void stun(LivingEntity v, int ticks) {
        if (v instanceof ServerPlayer p) {
            if (p.isCreative() || p.isSpectator()) return;
            STUNNED.put(p.getUUID(), server.getTickCount() + ticks); Acts.stop(p); p.stopUsingItem(); pace(p); bar(p, "captive.monolith_f35b.stunned"); Acts.dirty = true;
        } else { v.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, true, false)); v.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, 2, true, false)); }
    }

    // ------------------------------------------------------------------ every tick
    private static void mod(ServerPlayer p, Holder<Attribute> a, Identifier id, double v) {
        AttributeInstance i = p.getAttribute(a); if (i == null) return;
        if (v == 0) { if (i.hasModifier(id)) i.removeModifier(id); return; }
        AttributeModifier m = i.getModifier(id); if (m == null || m.amount() != v) i.addOrUpdateTransientModifier(new AttributeModifier(id, v, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }
    /** How fast he may go: a stunned man and a bound one not at all; whoever is bound goes only where he is led. */
    private static void pace(ServerPlayer p) {
        boolean stiff = STUNNED.containsKey(p.getUUID()), tied = st.held.containsKey(p.getStringUUID());
        mod(p, Attributes.MOVEMENT_SPEED, STILL, stiff || tied ? -1 : 0); mod(p, Attributes.JUMP_STRENGTH, NO_JUMP, stiff || tied ? -1 : 0);
    }
    static void tick(MinecraftServer s) {
        int now = s.getTickCount();
        for (Iterator<Map.Entry<UUID, Integer>> i = STUNNED.entrySet().iterator(); i.hasNext(); ) {
            Map.Entry<UUID, Integer> e = i.next(); if (now < e.getValue()) continue;
            i.remove(); ServerPlayer p = s.getPlayerList().getPlayer(e.getKey()); if (p != null) pace(p); Acts.dirty = true;
        }
        if (st.held.isEmpty()) return;
        for (ServerPlayer p : new ArrayList<>(s.getPlayerList().getPlayers())) {
            Rec r = st.held.get(p.getStringUUID()); if (r == null) continue;
            if (p.isSprinting()) p.setSprinting(false);
            if (p.isCreative() || p.isSpectator() || !st.conf.enabled) { release(p, null); continue; }
            int most = (r.bind == CUFFS_ON ? st.conf.cuffMinutes : st.conf.tieMinutes) * 1200;
            if (++r.ticks > most) { release(p, null); bar(p, "captive.monolith_f35b.timeout", most / 1200); continue; }
            if (now % 200 == 0) changed = true;
            sits(p, r, now);
            // where the owner of the server lets it: a tie tears if he works at it, crouched, on the spot, with nobody's hand on him. Thirty seconds, and it is heard
            if (r.bind == TIE_ON && st.conf.tear) {
                boolean at = p.isShiftKeyDown() && !p.isPassenger() && p.getKnownMovement().horizontalDistanceSqr() < 0.0004 && !STUNNED.containsKey(p.getUUID());
                int t = TEARING.getOrDefault(p.getUUID(), 0);
                if (at) {
                    t++; if (t % 10 == 0) bar(p, "captive.monolith_f35b.struggle", t * 100 / TEAR);
                    if (t % 40 == 0) sound(p, SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6f);
                    if (t >= TEAR) { release(p, null); bar(p, "captive.monolith_f35b.broke"); for (ServerPlayer q : s.getPlayerList().getPlayers()) if (q != p && q.level() == p.level() && q.distanceToSqr(p) < 400) bar(q, "captive.monolith_f35b.broke_near", name(p)); continue; }
                } else if (t > 0 && now % 4 == 0) t--;
                TEARING.put(p.getUUID(), t);
            }
        }
    }

    /** Where he sits is written down: he wants out and hears that he cannot, and when he has left the game and comes back he sits there again. */
    private static void sits(ServerPlayer p, Rec r, int now) {
        Entity e = p.getVehicle(); String car = e instanceof MonolithVehicle ? e.getStringUUID() : ""; Integer back = BACK.get(p.getUUID());
        if (back != null) {                                                                                                // he has just come back: the machine may still be on its way into the memory
            if (!car.isEmpty() || r.car.isEmpty() || now > back) BACK.remove(p.getUUID());
            else {
                if (now % 10 != 0 || !(p.level().getEntity(UUID.fromString(r.car)) instanceof com.monolith.f35b.entity.Heavy h) || !h.self().isAlive()) return; Entity v = h.self(); int i = r.seat; BACK.remove(p.getUUID());
                if (i == -1 && h instanceof com.monolith.f35b.entity.PickupEntity t && t.berth()) { t.stow(p); Acts.dirty = true; return; }
                if (i < 1 || who(h, i) != null) { i = -1; for (int k = com.monolith.f35b.entity.Doors.places(h) - 1; k >= 1 && i < 0; k--) if (who(h, k) == null) i = k; } if (i < 1) return;
                Seats.wish(p, v, i); p.startRiding(v, true, false); Acts.dirty = true; return;
            }
        }
        if (e instanceof MonolithVehicle && p.isShiftKeyDown() && now % 20 == 0) bar(p, "captive.monolith_f35b.no_out");
        if (now % 10 != 0) return; int seat = -2;
        if (e instanceof com.monolith.f35b.entity.PickupEntity t) seat = t.stowed(p) ? -1 : t.seatOf(p); else if (e instanceof Seats.Host t) for (int i = 0; i < t.seats().count(); i++) if (t.seats().in(i) == p) seat = i;
        if (!car.equals(r.car) || seat != r.seat) { r.car = car; r.seat = seat; changed = true; }
    }
    private static final Map<UUID, Integer> BACK = new HashMap<>();

    // ------------------------------------------------------------------ coming and going
    static void joined(ServerPlayer p) { if (st.held.containsKey(p.getStringUUID())) { pace(p); Rec r = st.held.get(p.getStringUUID()); if (r.car == null) r.car = ""; if (!r.car.isEmpty()) BACK.put(p.getUUID(), server.getTickCount() + 400); bar(p, r.bind == CUFFS_ON ? "captive.monolith_f35b.bound_cuffs" : "captive.monolith_f35b.bound_tie", r.by); } }
    static void left(ServerPlayer p) { BACK.remove(p.getUUID()); WORK.remove(p.getUUID()); TOUCHED.remove(p.getUUID()); STUNNED.remove(p.getUUID()); TEARING.remove(p.getUUID()); DragEntity.free(p); }
    private static void died(ServerPlayer p) {
        Rec r = st.held.remove(p.getStringUUID()); STUNNED.remove(p.getUUID()); TEARING.remove(p.getUUID());
        if (r != null) { changed = true; if (r.bind == CUFFS_ON) p.drop(new ItemStack(CUFFS), true); pace(p); }
        Acts.dirty = true;
    }
    static void forget() { st = new Saved(); server = null; WORK.clear(); TOUCHED.clear(); STUNNED.clear(); TEARING.clear(); }

    private static Path file(MinecraftServer s) { return s.getWorldPath(LevelResource.ROOT).resolve("monolith_os").resolve("captive.json"); }
    static void load(MinecraftServer s) {
        server = s; st = new Saved(); WORK.clear(); TOUCHED.clear(); STUNNED.clear(); TEARING.clear();
        try { Path f = file(s); if (Files.exists(f)) { Saved got = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), Saved.class); if (got != null) { if (got.held == null) got.held = new HashMap<>(); if (got.conf == null) got.conf = new Conf(); st = got; } } else changed = true; }
        catch (Exception e) { System.err.println("[monolith_f35b] captive: " + e); }
    }
    static void save() {
        if (server == null || !changed) return; changed = false;
        try { Path f = file(server); Files.createDirectories(f.getParent()); Path t = f.resolveSibling("captive.json.tmp"); Files.writeString(t, GSON.toJson(st), StandardCharsets.UTF_8); Files.move(t, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        catch (Exception e) { System.err.println("[monolith_f35b] captive: " + e); }
    }
    private Captive() { }
}
