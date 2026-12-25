package com.monolith.f35b.suit;

import com.monolith.f35b.Fx;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Depot;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.os.OsServer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;

/** Items and work of the exoskeletons on the server: strength from a battery, modules, injections by hand and by machine. */
public final class Exos {
    public static Item EMPTY, CELL;
    public static final List<Item> ITEMS = new ArrayList<>();
    /** What the shield of a frame holds back; what things cost, of {@link Exo#FULL}. */
    public static final int SHIELD = 16; private static final int PER_POINT = 25, HOP = 90, PULL = 3, NURSE = 30, MEND = 40;

    private static <T extends Item> T item(String id, Item.Properties p, Function<Item.Properties, T> f) { ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(id)); T i = Registry.register(BuiltInRegistries.ITEM, k, f.apply(p.setId(k))); ITEMS.add(i); return i; }
    static void init() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MonolithF35B.id("exo"), Exo.TYPE);
        for (Exo.Frame f : Exo.Frame.values()) f.item = item("exo_" + f.key, new Item.Properties().stacksTo(1).rarity(f == Exo.Frame.HEAVY ? Rarity.EPIC : Rarity.RARE).component(Exo.TYPE, new Exo(f.key, Exo.FULL, "", "", Exo.USUAL)).component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.CHEST).setEquipSound(SoundEvents.ARMOR_EQUIP_NETHERITE).setAsset(ResourceKey.create(net.minecraft.world.item.equipment.EquipmentAssets.ROOT_ID, MonolithF35B.id("suit"))).build()), p -> new ExoItem(p, f));
        for (Exo.Mod m : Exo.Mod.values()) m.item = item("mod_" + m.key, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON), p -> new ExoItem.ModItem(p, m));
        CELL = item("exo_cell", new Item.Properties().stacksTo(16), ExoItem.CellItem::new);
        for (Exo.Shot s : Exo.Shot.values()) s.item = item("inj_" + s.key, new Item.Properties().stacksTo(16), p -> new ExoItem.ShotItem(p, s));
        EMPTY = item("inj_empty", new Item.Properties().stacksTo(64), Item::new);
    }

    // ================================================================== fastening
    static void say(Player p, String k, Object... a) { p.displayClientMessage(net.minecraft.network.chat.Component.translatable("hud.monolith_f35b.exo_" + k, a), true); }
    private static void noise(Player p, net.minecraft.sounds.SoundEvent e, float v, float pitch) { p.level().playSound(null, p.getX(), p.getY() + 1, p.getZ(), e, SoundSource.PLAYERS, v, pitch); }
    /** Fastens one thing to a piece of armour and takes it from the hand; null, and the reason said, when it does not go. {@code quiet}: in the inventory, on both sides at once. */
    public static ItemStack fit(ItemStack held, ItemStack chest, Player p, boolean quiet) {
        if (!Exo.takes(chest) || held.isEmpty()) return null; Exo x = Exo.of(chest); String no = null; boolean free = p.hasInfiniteMaterials() && !quiet;
        if (held.getItem() instanceof ExoItem i) {
            if (x.body() != null || chest.getItem() instanceof ExoItem) no = "had"; else { Exo y = Exo.of(held); List<String> l = y.fitted(); for (String m : x.fitted()) if (!l.contains(m) && l.size() < i.frame.slots) l.add(m); List<String> z = y.magazine(); for (String m : x.magazine()) if (z.size() < Exo.ROOM) z.add(m); new Exo(i.frame.key, y.charge(), String.join(",", l), String.join(",", z), y.set()).onto(chest); held.shrink(1); }
        } else if (held.getItem() instanceof ExoItem.ModItem i) {
            if (x.has(i.mod)) no = "same"; else if (i.mod.power && x.body() == null) no = "frameless"; else if (x.fitted().size() >= x.places()) no = "full"; else { List<String> l = x.fitted(); l.add(i.mod.key); x.mods(l).onto(chest); if (!free) held.shrink(1); }
        } else if (held.getItem() instanceof ExoItem.ShotItem i) {
            if (!x.has(Exo.Mod.AUTO)) no = "no_auto"; else if (x.magazine().size() >= Exo.ROOM) no = "loaded"; else { List<String> l = x.magazine(); l.add(i.shot.key); x.shots(l).onto(chest); if (!free) held.shrink(1); }
        } else if (held.getItem() instanceof ExoItem.CellItem) {
            if (x.body() == null) no = "frameless"; else if (x.charge() > Exo.FULL - 500) no = "charged"; else { x.charge(x.charge() + Exo.FULL / 2).onto(chest); if (!free) held.shrink(1); }
        } else return null;
        if (no != null) { if (!quiet) say(p, no); return null; } return chest;
    }
    /** From the hand into what is worn. */
    static void put(Player p, ItemStack held) { ItemStack c = Exo.chest(p); if (c.isEmpty() || !Exo.takes(c)) { say(p, "no_armour"); return; } if (fit(held, c, p, false) != null) { noise(p, MonolithF35B.SND_SERVO, .8f, 1.5f); say(p, "done"); } }
    /** The frame closes round the armour, or round the bare chest. */
    static void wear(Player p, InteractionHand hand) {
        ItemStack held = p.getItemInHand(hand), c = Exo.chest(p); if (!(held.getItem() instanceof ExoItem)) return;
        if (c.isEmpty()) { p.setItemSlot(EquipmentSlot.CHEST, held.copyWithCount(1)); held.shrink(1); }
        else if (!Exo.takes(c)) { say(p, "no_armour"); return; }
        else { if (Exo.of(c).body() != null) off(p, false); c = Exo.chest(p); if (c.isEmpty()) { p.setItemSlot(EquipmentSlot.CHEST, held.copyWithCount(1)); held.shrink(1); } else if (fit(held, c, p, false) == null) return; }
        noise(p, MonolithF35B.SND_SERVO, 1f, .8f); noise(p, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 1f, .7f); say(p, "on");
    }
    /** Opens the frame: it folds up and stands before him, with its modules and whatever is in them. */
    static void off(Player p, boolean drop) {
        ItemStack c = Exo.chest(p); Exo x = Exo.of(c); if (x.body() == null) return; ItemStack out;
        if (c.getItem() instanceof ExoItem) { out = c.copy(); p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY); }
        else { out = new ItemStack(x.body().item); out.set(Exo.TYPE, x); c.remove(Exo.TYPE); }
        if (drop) { Vec3 to = p.getLookAngle().multiply(1, 0, 1); to = to.lengthSqr() < .01 ? new Vec3(0, 0, 1) : to.normalize(); ItemEntity e = new ItemEntity(p.level(), p.getX() + to.x * .9, p.getY() + .5, p.getZ() + to.z * .9, out, to.x * .08, .05, to.z * .08); e.setPickUpDelay(30); e.setThrower(p); p.level().addFreshEntity(e); }
        else if (!p.getInventory().add(out)) p.drop(out, false);
        noise(p, MonolithF35B.SND_SERVO, 1f, .6f); noise(p, SoundEvents.ANVIL_LAND, .35f, 1.5f);
    }

    /** Requests of the pocket computer. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("x.")) return false; ItemStack c = Exo.chest(p); Exo x = Exo.of(c); if (!p.isAlive() || p.isSpectator()) return true;
        switch (op) {
            case "x.off" -> off(p, true);
            case "x.put" -> { int i = t.getIntOr("i", -1); if (i < 0 || i >= p.getInventory().getContainerSize()) return true; ItemStack s = p.getInventory().getItem(i); if (s.getItem() instanceof ExoItem) { if (c.isEmpty()) { p.setItemSlot(EquipmentSlot.CHEST, s.copyWithCount(1)); s.shrink(1); noise(p, MonolithF35B.SND_SERVO, 1f, .8f); } else if (x.body() == null) put(p, s); } else put(p, s); }
            case "x.take" -> { List<String> l = x.fitted(); Exo.Mod m = Exo.mod(t.getStringOr("m", "")); if (m == null || !l.remove(m.key)) return true; Exo y = x.mods(l); if (m == Exo.Mod.AUTO) { for (String s : x.magazine()) give(p, Exo.shot(s) == null ? ItemStack.EMPTY : new ItemStack(Exo.shot(s).item)); y = y.shots(List.of()); } y.onto(c); give(p, new ItemStack(m.item)); noise(p, MonolithF35B.SND_SERVO, .7f, 1.2f); }
            case "x.draw" -> { List<String> l = x.magazine(); int i = t.getIntOr("i", -1); if (i < 0 || i >= l.size()) return true; Exo.Shot s = Exo.shot(l.remove(i)); x.shots(l).onto(c); if (s != null) give(p, new ItemStack(s.item)); }
            case "x.set" -> { if (!x.empty()) x.set(t.getIntOr("v", Exo.USUAL) & 15).onto(c); }
            case "x.fire" -> { List<String> l = x.magazine(); int i = t.getIntOr("i", -1); if (x.has(Exo.Mod.AUTO) && i >= 0 && i < l.size()) auto(p, c, x, i); }
            default -> { return true; }
        }
        return true;
    }
    private static void give(Player p, ItemStack s) { if (!s.isEmpty() && !p.getInventory().add(s)) p.drop(s, false); }

    // ================================================================== injections
    private static final Map<LivingEntity, ArrayDeque<Long>> LATELY = new WeakHashMap<>();
    private static void add(LivingEntity e, Holder<MobEffect> f, int seconds, int level) { e.addEffect(new MobEffectInstance(f, seconds * 20, level, false, false, true)); }
    public static void inject(LivingEntity e, Exo.Shot s, LivingEntity by) { inject(e, s, by, false); }
    /** The machine measures its doses; whoever injects by hand again and again only harms himself. */
    private static void inject(LivingEntity e, Exo.Shot s, LivingEntity by, boolean machine) {
        if (!(e.level() instanceof ServerLevel l) || !e.isAlive()) return; long now = l.getGameTime();
        switch (s) {
            case HEAL -> { e.heal(6); add(e, MobEffects.REGENERATION, 8, 1); }
            case ADREN -> { add(e, MobEffects.SPEED, 20, 1); add(e, MobEffects.STRENGTH, 20, 0); add(e, MobEffects.HASTE, 20, 0); e.removeEffect(MobEffects.SLOWNESS); e.removeEffect(MobEffects.WEAKNESS); if (e instanceof Player p) st(p).crash = now + 400; }
            case GUARD -> { add(e, MobEffects.ABSORPTION, 45, 2); add(e, MobEffects.RESISTANCE, 20, 0); }
            case CURE -> { clean(e); if (e instanceof Player p) st(p).immune = now + 800; }
            case FIRE -> { e.clearFire(); add(e, MobEffects.FIRE_RESISTANCE, 90, 0); }
            case NIGHT -> { e.removeEffect(MobEffects.BLINDNESS); e.removeEffect(MobEffects.DARKNESS); add(e, MobEffects.NIGHT_VISION, 240, 0); }
            case LUNGS -> { e.setAirSupply(e.getMaxAirSupply()); add(e, MobEffects.WATER_BREATHING, 180, 0); add(e, MobEffects.DOLPHINS_GRACE, 25, 0); }
            case LIGHT -> { add(e, MobEffects.JUMP_BOOST, 25, 2); add(e, MobEffects.SLOW_FALLING, 25, 0); }
        }
        l.playSound(null, e.getX(), e.getY() + 1, e.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, .35f, 2f); l.playSound(null, e.getX(), e.getY() + 1, e.getZ(), MonolithF35B.SND_SERVO, SoundSource.PLAYERS, .5f, 1.9f);
        l.sendParticles(new net.minecraft.core.particles.DustParticleOptions(s.colour, 1f), e.getX(), e.getY() + e.getBbHeight() * .6, e.getZ(), 14, .3, .4, .3, .02);
        if (e instanceof ServerPlayer p) { if (by != e) say(p, "given", by.getName(), new ItemStack(s.item).getHoverName()); else say(p, "shot", new ItemStack(s.item).getHoverName()); }
        if (machine) return; ArrayDeque<Long> q = LATELY.computeIfAbsent(e, k -> new ArrayDeque<>()); q.addLast(now); while (!q.isEmpty() && now - q.peekFirst() > 1200) q.pollFirst();
        if (q.size() > 4) { add(e, MobEffects.NAUSEA, 10, 0); add(e, MobEffects.WEAKNESS, 15, 0); e.hurtServer(l, l.damageSources().magic(), 3); if (e instanceof ServerPlayer p) say(p, "too_much"); }
    }
    private static void clean(LivingEntity e) { for (MobEffectInstance i : List.copyOf(e.getActiveEffects())) if (i.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) e.removeEffect(i.getEffect()); }
    /** The machine gives one from its magazine. */
    private static void auto(ServerPlayer p, ItemStack c, Exo x, int i) { List<String> l = x.magazine(); Exo.Shot s = Exo.shot(l.remove(i)); x.shots(l).onto(c); St st = st(p); st.auto = 60; if (s == null) return; inject(p, s, p, true); say(p, "auto", new ItemStack(s.item).getHoverName(), l.size()); }
    private static int find(List<String> l, Exo.Shot... s) { for (Exo.Shot q : s) { int i = l.indexOf(q.key); if (i >= 0) return i; } return -1; }

    // ================================================================== work
    private static final class St { int auto, hop, calm; float shield = SHIELD, owed; double x, z; long immune, crash; boolean was; }
    private static final Map<Player, St> ST = new WeakHashMap<>();
    private static St st(Player p) { return ST.computeIfAbsent(p, k -> new St()); }
    /** The energy shield takes the blow first; returns what comes through. */
    static float shield(ServerPlayer p, DamageSource source, float d) {
        ItemStack c = Exo.chest(p); Exo x = Exo.of(c); if (d <= 0 || !x.works(Exo.Mod.SHIELD) || source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.IS_EXPLOSION) || p.hasInfiniteMaterials() || p.invulnerableTime > 10) return d;
        St s = st(p); s.calm = 0; if (s.shield < 1) return d; float held = Math.min(d, s.shield); s.shield -= held; s.owed += held * PER_POINT; ServerLevel l = p.level();
        l.playSound(null, p.getX(), p.getY() + 1, p.getZ(), MonolithF35B.SND_EW, SoundSource.PLAYERS, .8f, s.shield < 1 ? .6f : 1.7f); l.sendParticles(Fx.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 18, .45, .7, .45, .12); return d - held;
    }
    /** Seconds of heat screen, filter against gas: for whoever asks. */
    public static boolean cold(Entity e) { return e instanceof LivingEntity l && Exo.of(l).has(Exo.Mod.THERMAL); }
    /** A second jump in the air; the client has already jumped. */
    static void hop(ServerPlayer p) { Exo x = Exo.of(p); St s = st(p); if (!x.works(Exo.Mod.JUMP) || s.hop > 0 || !p.isAlive() || p.isPassenger()) return; s.hop = 8; s.owed += p.hasInfiniteMaterials() ? 0 : HOP; p.resetFallDistance(); ServerLevel l = p.level(); l.sendParticles(Fx.FLAME, p.getX(), p.getY() + .1, p.getZ(), 14, .15, .05, .15, .04); l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, p.getX(), p.getY(), p.getZ(), 5, .2, .05, .2, .02); l.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, .6f, 1.5f); }
    /** The key: whatever helps best now. */
    static void ask(ServerPlayer p) { ItemStack c = Exo.chest(p); Exo x = Exo.of(c); if (!x.has(Exo.Mod.AUTO)) { say(p, "no_auto"); return; } List<String> l = x.magazine(); if (l.isEmpty()) { say(p, "dry"); return; } if (st(p).auto > 20) return; int i = p.getHealth() < p.getMaxHealth() * .7f ? find(l, Exo.Shot.HEAL, Exo.Shot.GUARD, Exo.Shot.ADREN) : find(l, Exo.Shot.ADREN, Exo.Shot.GUARD, Exo.Shot.LIGHT, Exo.Shot.NIGHT); auto(p, c, x, i < 0 ? 0 : i); }

    static void tick(ServerPlayer p) {
        ItemStack c = Exo.chest(p); Exo x = Exo.of(c); St s = x.empty() ? ST.get(p) : st(p); if (s == null) return; ServerLevel l = p.level(); long now = l.getGameTime();
        if (s.auto > 0) s.auto--; if (s.hop > 0) s.hop--; if (s.immune > now && p.tickCount % 10 == 0) clean(p); if (s.crash != 0 && now >= s.crash) { s.crash = 0; add(p, MobEffects.SLOWNESS, 8, 0); add(p, MobEffects.HUNGER, 8, 0); }
        boolean live = x.live() && p.isAlive() && !p.isSpectator(), mortal = !p.hasInfiniteMaterials(); Exo.Frame f = x.body();
        if (p.tickCount % 10 == 0 && (f != null || s.was)) { gifts(p, f, live); s.was = f != null; }
        if (x.empty() || !p.isAlive() || p.isSpectator()) return;
        if (x.has(Exo.Mod.AUTO) && s.auto == 0 && p.tickCount % 5 == 0 && !x.shots().isEmpty()) {
            List<String> m = x.magazine(); int i = -1;
            if ((x.set() & Exo.HURT) != 0 && p.getHealth() < p.getMaxHealth() * .4f) i = find(m, Exo.Shot.HEAL, Exo.Shot.GUARD);
            if (i < 0 && (x.set() & Exo.POISON) != 0 && (p.hasEffect(MobEffects.POISON) || p.hasEffect(MobEffects.WITHER))) i = find(m, Exo.Shot.CURE);
            if (i < 0 && (x.set() & Exo.BURNING) != 0 && p.isOnFire() && !p.hasEffect(MobEffects.FIRE_RESISTANCE)) i = find(m, Exo.Shot.FIRE);
            if (i < 0 && (x.set() & Exo.CHOKING) != 0 && p.getAirSupply() < p.getMaxAirSupply() / 4 && !p.hasEffect(MobEffects.WATER_BREATHING)) i = find(m, Exo.Shot.LUNGS);
            if (i >= 0) { auto(p, c, x, i); x = Exo.of(c); }
        }
        if (x.has(Exo.Mod.FILTER) && p.tickCount % 10 == 0) { p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.NAUSEA); p.removeEffect(MobEffects.BLINDNESS); if (p.isUnderWater()) p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false)); }
        if (f == null) return;
        if (live) work(p, l, x, s);
        s.calm++; if (live && x.has(Exo.Mod.SHIELD) && s.shield < SHIELD && s.calm > 100 && p.tickCount % 10 == 0) { s.shield = Math.min(SHIELD, s.shield + 1); if (s.shield >= SHIELD) say(p, "shield_full"); }
        // the battery: walking costs, sitting in a machine fills it up
        if (p.tickCount % 20 == 0) {
            double far = Math.hypot(p.getX() - s.x, p.getZ() - s.z); s.x = p.getX(); s.z = p.getZ();
            if (p.getRootVehicle() instanceof MonolithVehicle) s.owed -= 200; else if (live && far > .4) s.owed += (float) ((p.isSprinting() ? 9 : 4) * f.thirst);
            if (!mortal) s.owed = Math.min(0, s.owed); float k = s.owed > 0 && x.has(Exo.Mod.BATTERY) ? .5f : 1; int n = Math.round(s.owed * k);
            if (Math.abs(n) >= 100 || n != 0 && p.tickCount % 400 == 0) { s.owed = 0; int had = x.charge(); Exo y = x.charge(had - n); if (y.charge() != had) { y.onto(c); if (had > 0 && y.charge() == 0) { say(p, "flat"); noise(p, MonolithF35B.SND_SERVO, 1f, .4f); } else if (had > 1500 && y.charge() <= 1500) say(p, "low"); } }
            if (c.isDamageableItem() && !(c.getItem() instanceof ExoItem) && c.getMaxDamage() - c.getDamageValue() < 4) { off(p, true); say(p, "armour_gone"); }
        }
    }
    private static boolean friend(ServerPlayer p, LivingEntity e) { if (e instanceof ServerPlayer o) { String a = com.monolith.f35b.war.War.side(p), b = com.monolith.f35b.war.War.side(o); return a.isEmpty() && b.isEmpty() ? !(p.getTeam() != null && o.getTeam() != null && p.getTeam() != o.getTeam()) : a.equals(b); } return e instanceof com.monolith.f35b.entity.SoldierEntity && !Sides.player(p).isEmpty() && Sides.player(p).equals(Sides.of(e)); }
    private static void work(ServerPlayer p, ServerLevel l, Exo x, St s) {
        boolean eng = x.body() == Exo.Frame.ENGINEER;
        if (x.has(Exo.Mod.MAGNET) && p.tickCount % 3 == 0 && !p.isShiftKeyDown()) for (ItemEntity i : l.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(7, 4, 7), i -> i.isAlive() && !i.hasPickUpDelay() && !(i.getItem().getItem() instanceof ExoItem))) { Vec3 to = p.position().add(0, .6, 0).subtract(i.position()); double d = to.length(); if (d < .8) continue; i.setDeltaMovement(to.scale(.45 / d).add(0, d > 3 ? .06 : 0, 0)); i.hurtMarked = true; s.owed += PULL * .2f; }
        if (x.has(Exo.Mod.MEDIC) && p.tickCount % 30 == 0) for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(6), e -> e.isAlive() && e.getHealth() < e.getMaxHealth() && (e == p || friend(p, e)))) { e.heal(e == p ? .5f : eng ? 1.5f : 1); s.owed += NURSE; l.sendParticles(Fx.HEART, e.getX(), e.getY() + e.getBbHeight() + .2, e.getZ(), 1, .2, .1, .2, 0); }
        if (x.has(Exo.Mod.REPAIR) && p.tickCount % 40 == 0) for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(6), e -> e instanceof MonolithVehicle && e.getDeltaMovement().lengthSqr() < .01 && !hostile(p, e))) if (Depot.mend(e, eng ? .02f : .012f)) { s.owed += MEND; l.sendParticles(Fx.ELECTRIC_SPARK, e.getX(), e.getY() + .8, e.getZ(), 10, 1.2, .5, 1.2, .1); if (p.tickCount % 80 == 0) e.playSound(SoundEvents.ANVIL_USE, .3f, 1.6f); break; }
    }
    private static boolean hostile(ServerPlayer p, Entity e) { String a = Sides.of(e), b = Sides.player(p); return a != null && !a.isEmpty() && !b.isEmpty() && !a.equals(b); }
    /** Strength of the frame; without power it is only dead weight. */
    private static void gifts(ServerPlayer p, Exo.Frame f, boolean live) {
        boolean on = f != null && live;
        Gears.mod(p, Attributes.MOVEMENT_SPEED, "exo_speed", f == null ? 0 : live ? f.speed : -.12, Operation.ADD_MULTIPLIED_BASE); Gears.mod(p, Attributes.JUMP_STRENGTH, "exo_jump", on ? f.jump : 0, Operation.ADD_VALUE); Gears.mod(p, Attributes.STEP_HEIGHT, "exo_step", on ? f.step : 0, Operation.ADD_VALUE);
        Gears.mod(p, Attributes.SAFE_FALL_DISTANCE, "exo_fall", on ? f.fall + (Exo.of(p).has(Exo.Mod.JUMP) ? 14 : 0) : 0, Operation.ADD_VALUE); Gears.mod(p, Attributes.ATTACK_DAMAGE, "exo_might", on ? f.might : 0, Operation.ADD_VALUE); Gears.mod(p, Attributes.ARMOR, "exo_armour", f == null ? 0 : f.armour, Operation.ADD_VALUE);
        Gears.mod(p, Attributes.KNOCKBACK_RESISTANCE, "exo_steady", on ? f.steady : 0, Operation.ADD_VALUE); Gears.mod(p, Attributes.BLOCK_BREAK_SPEED, "exo_dig", on ? f.dig : 0, Operation.ADD_MULTIPLIED_BASE); Gears.mod(p, Attributes.BLOCK_INTERACTION_RANGE, "exo_reach", on ? f.reach : 0, Operation.ADD_VALUE);
    }
    /** For the display of the wearer: the charge of the shield. */
    public static int shieldOf(Player p) { St s = ST.get(p); return s == null ? 0 : Math.round(s.shield); }
    /** A blast does less to a heavy frame. */
    static float blast(ServerPlayer p) { Exo x = Exo.of(p); return x.live() ? (float) (1 - x.body().blast) : 1; }
    private Exos() { }
}
