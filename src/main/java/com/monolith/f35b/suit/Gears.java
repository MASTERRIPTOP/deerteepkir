package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.Jam;
import com.monolith.f35b.entity.Jammer;
import com.monolith.f35b.entity.MonolithVehicle;
import com.monolith.f35b.entity.ShellEntity;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import com.monolith.f35b.Fx;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Items of the armour and everything it does for its wearer on the server. */
public final class Gears {
    private static final AttachmentType<Boolean> WINGS = AttachmentRegistry.create(MonolithF35B.id("suit_wings"), b -> b.persistent(Codec.BOOL));
    public static final int CLOAK = 0, NIGHT_ON = 1, NIGHT_OFF = 2, PULSE = 3, PACK_OPEN = 4, DRESS = 5, ROSTER = 6, HOP = 7, SHOT = 8, HERE = 9;
    /** Which pack hangs on the back; every client in sight is told. */
    public static final AttachmentType<String> PACK = AttachmentRegistry.create(MonolithF35B.id("pack"), b -> b.syncWith(net.minecraft.network.codec.ByteBufCodecs.STRING_UTF8, net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate.all()));
    public static final List<PackItem> PACKS = new ArrayList<>();
    private static void packs() {
        String[] who = {"ru", "us", "ua", "de", "gb", "fr", "cn", "il", "med", "drone", "mono", "trek"}; int[] rows = {4, 5, 4, 5, 5, 4, 3, 3, 4, 4, 6, 6};      // those of eight armies and four of a trade
        for (int i = 0; i < who.length; i++) {
            ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id("suit_p_" + who[i]));
            PACKS.add(Registry.register(BuiltInRegistries.ITEM, k, new PackItem(new Item.Properties().setId(k).stacksTo(1).component(net.minecraft.core.component.DataComponents.CONTAINER, net.minecraft.world.item.component.ItemContainerContents.EMPTY), who[i], rows[i])));
        }
    }
    /** Ticks: a round of the active protection, the pulse. */
    private static final int ROUND = 70, PULSE_TIME = 700;

    public static Item KIT;
    private static void plates() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MonolithF35B.id("plates"), Plate.PLATES);
        for (Plate q : Plate.values()) {
            ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id("plate_" + q.key));
            Item.Properties p = new Item.Properties().setId(k).durability(q.life).rarity(q == Plate.SPECIAL ? Rarity.EPIC : q.ordinal() >= 4 ? Rarity.RARE : Rarity.COMMON);
            q.item = Registry.register(BuiltInRegistries.ITEM, k, new PlateItem(p, q));
        }
        ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id("plate_kit"));
        KIT = Registry.register(BuiltInRegistries.ITEM, k, new PlateItem(new Item.Properties().setId(k).stacksTo(16), null));
    }

    /** The plate on the side the hit comes from takes its share; returns what is left for the suit and the man in it. */
    public static float plate(Player p, DamageSource source, float d) {
        if (!(p instanceof ServerPlayer sp) || d <= 0 || source.is(DamageTypeTags.BYPASSES_ARMOR) || source.is(DamageTypeTags.IS_FALL) || source.is(DamageTypeTags.IS_FIRE) || p.hasInfiniteMaterials() || p.invulnerableTime > 10) return p instanceof ServerPlayer q ? Exos.shield(q, source, d) : d;
        d = Exos.shield(sp, source, d) * (source.is(DamageTypeTags.IS_EXPLOSION) ? Exos.blast(sp) : 1); if (d <= 0) return 0;
        ItemStack suit = p.getItemBySlot(EquipmentSlot.CHEST);
        Gear g = Gear.of(suit);
        if (g == null) return d;
        Plate.Set s = Plate.in(suit);
        boolean front = true;
        Vec3 from = source.getSourcePosition();
        if (from != null) { double a = Math.toRadians(p.yBodyRot); front = (from.x - p.getX()) * -Math.sin(a) + (from.z - p.getZ()) * Math.cos(a) >= 0; }
        Plate q = s.plate(front);
        if (q == null) return d;
        boolean blast = source.is(DamageTypeTags.IS_EXPLOSION);                                       // a blast comes from everywhere: half of it goes round the plate
        float met = blast ? d * .5f : d, held = Math.min(met, q.stops) * .9f, wear = met * (q.steel ? .7f : 1.1f);
        int now = s.wear(front) + Math.max(1, Math.round(wear));
        if (now >= q.life) {
            suit.set(Plate.PLATES, s.with(front, null, 0));
            sp.level().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 1f, .7f);
            PlateItem.say(p, front ? "plate_broken_chest" : "plate_broken_back");
        } else {
            suit.set(Plate.PLATES, s.with(front, q, now));
            sp.level().playSound(null, p.getX(), p.getY(), p.getZ(), q.steel ? SoundEvents.ANVIL_LAND : SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, q.steel ? .25f : .7f, q.steel ? 1.9f : .8f);
        }
        return d - held;
    }

    public static void init() {
        Look.init(); Livery.init(); Staff.init(); plates(); packs(); Exos.init();
        for (Gear g : Gear.ALL.values()) {
            Map<ArmorType, Integer> m = new EnumMap<>(ArmorType.class);
            int d = g.slot != EquipmentSlot.CHEST ? Math.max(1, Math.round(g.points * .5f)) : Math.max(3, Math.round(g.points * .42f));
            for (ArmorType t : ArmorType.values()) m.put(t, d);
            ArmorMaterial mat = new ArmorMaterial(g.rank == 0 ? 20 : g.rank == 1 ? 45 : 120, m, 12, g.rank == 0 ? SoundEvents.ARMOR_EQUIP_LEATHER : SoundEvents.ARMOR_EQUIP_NETHERITE, g.rank < 2 ? 0 : 3f, 0,
                    g.rank == 0 ? ItemTags.REPAIRS_LEATHER_ARMOR : ItemTags.REPAIRS_NETHERITE_ARMOR, ResourceKey.create(EquipmentAssets.ROOT_ID, MonolithF35B.id("suit")));
            ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(g.id()));
            Item.Properties p = new Item.Properties().setId(k).humanoidArmor(mat, switch (g.slot) { case HEAD -> ArmorType.HELMET; case LEGS -> ArmorType.LEGGINGS; case FEET -> ArmorType.BOOTS; default -> ArmorType.CHESTPLATE; }).rarity(g.rank >= 3 ? Rarity.EPIC : g.rank == 2 ? Rarity.RARE : Rarity.COMMON);
            if (g.rank >= 2) p.fireResistant();
            if (Plate.issue(g) != null) p.component(Plate.PLATES, Plate.Set.of(Plate.issue(g)));
            g.item = Registry.register(BuiltInRegistries.ITEM, k, new GearItem(p, g));
        }
        ServerLivingEntityEvents.ALLOW_DEATH.register((who, source, amount) -> dies(who, source, amount));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof net.minecraft.world.entity.item.ItemEntity i) PackItem.lies(i); });
        ServerTickEvents.END_SERVER_TICK.register(s -> { for (ServerPlayer p : s.getPlayerList().getPlayers()) tick(p); });
    }
    /** Suit and helmet side by side, strongest last. */
    public static List<Item> items() {
        List<Item> l = new ArrayList<>();
        for (int rank = 4; rank >= 0; rank--) for (Gear g : Gear.ALL.values()) if (g.rank == rank) l.add(g.item);
        l.addAll(PACKS);
        for (Plate q : Plate.values()) l.add(q.item);
        l.add(KIT); l.addAll(Exos.ITEMS);
        return l;
    }

    // ================================================================== the cloak
    private static final class St { int left, cool, shield, round, pulse, medic, gap; boolean on, night, told; }
    private static final Map<Player, St> ST = new WeakHashMap<>();
    private static St st(Player p) { return ST.computeIfAbsent(p, k -> new St()); }
    public static boolean hidden(Player p) { St s = ST.get(p); return s != null && s.on; }

    public static void act(ServerPlayer p, int what) {
        St s = st(p);
        if (what == NIGHT_ON) { s.night = Gear.vision(p); see(p, s); return; }
        if (what == NIGHT_OFF) { s.night = false; p.removeEffect(MobEffects.NIGHT_VISION); return; }
        if (what == HERE) { net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new com.monolith.f35b.net.ModNetwork.Heard()); return; }
        if (what == ROSTER) { Staff.roster(p); return; } if (what == HOP) { Exos.hop(p); return; } if (what == SHOT) { Exos.ask(p); return; }
        if (what == DRESS) {                                                                       // in creative the whole kit of the chosen country at once
            if (!p.hasInfiniteMaterials()) return;
            String n = p.getAttachedOrElse(Look.TYPE, Look.PLAIN).army();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Gear.ALL.get("suit_h_" + n).item)); p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Gear.ALL.get("suit_" + n).item)); p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Gear.ALL.get("suit_l_" + n).item)); p.setItemSlot(EquipmentSlot.FEET, new ItemStack(Gear.ALL.get("suit_b_" + n).item));
            if (PackItem.carried(p).isEmpty()) for (PackItem i : PACKS) if (i.nation.equals(n)) p.getInventory().add(new ItemStack(i));
            return;
        }
        if (what == PACK_OPEN) { PackItem.open(p, PackItem.carried(p)); return; }
        if (what == PULSE) { pulse(p, s); return; }
        if (what != CLOAK) return;
        int t = Gear.cloak(p);
        if (s.on) { off(p, s); return; }
        if (t == 0 || s.cool > 0 || !p.isAlive() || p.isSpectator()) return;
        s.on = true; s.left = t < 0 ? -1 : t * 20;
        fade(p); flash(p, 1.5f);
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), m -> m.getTarget() == p)) { m.setTarget(null); m.setLastHurtByMob(null); m.getNavigation().stop(); }
        send(p, s);
    }
    private static void fade(ServerPlayer p) { p.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false)); }
    private static void see(ServerPlayer p, St s) { if (s.night) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false)); }
    private static void flash(ServerPlayer p, float pitch) {
        ServerLevel l = p.level(); l.playSound(null, p.getX(), p.getY() + 1, p.getZ(), MonolithF35B.SND_EW, SoundSource.PLAYERS, .7f, pitch);
        l.sendParticles(Fx.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 24, .35, .7, .35, .15);
    }
    private static void off(ServerPlayer p, St s) {
        int used = s.left < 0 ? 0 : Math.max(0, Gear.cloak(p) * 20 - s.left);
        s.on = false; s.cool = s.left < 0 ? 0 : Math.max(20, used); s.left = 0;                // rests as long as it worked
        p.removeEffect(MobEffects.INVISIBILITY); flash(p, .8f); send(p, s);
    }
    private static void send(ServerPlayer p, St s) { ServerPlayNetworking.send(p, new ModNetwork.SuitState(s.on, s.on ? s.left : s.cool, s.shield, s.pulse, s.medic, Exos.shieldOf(p))); }

    // ================================================================== active protection, pulse, medic
    /** Whatever would hit within the next two ticks and flies slowly enough is shot down a few steps away. */
    private static void protect(ServerPlayer p, St s, Gear g) {
        if (s.shield < g.shield) { if (++s.round >= ROUND) { s.round = 0; s.shield++; } } else { s.shield = g.shield; s.round = 0; }
        if (s.gap > 0) s.gap--;
        if (s.shield <= 0 || s.gap > 0 || p.isPassenger() || p.isSpectator()) return;
        ServerLevel l = p.level(); Vec3 c = p.getBoundingBox().getCenter();
        for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(32), e -> e instanceof ShellEntity || e instanceof Projectile)) {
            Vec3 v; double near;
            if (e instanceof ShellEntity m) { if (m.vehicle() == p || !ShellEntity.stoppable(m.kind()) && m.kind() != ShellEntity.AGM || m.kind() == ShellEntity.HE || m.kind() == ShellEntity.HE152 || m.kind() == ShellEntity.HESH) continue; /* a rocket it catches, the shell of a gun it does not */ v = m.flight(); near = 5; }
            else { if (((Projectile) e).getOwner() == p || !(e instanceof AbstractArrow || e instanceof AbstractHurtingProjectile || e instanceof FireworkRocketEntity)) continue; v = e.getDeltaMovement(); near = 2.2; }
            if (v.lengthSqr() < .04) continue;
            Vec3 to = c.subtract(e.position()); double t = to.dot(v) / v.lengthSqr();
            if (t <= 0 || t > 2.5 && to.length() > 5 || e.position().add(v.scale(t)).distanceTo(c) > near) continue;
            Vec3 in = to.scale(-1), at = in.length() < 4 ? e.position() : c.add(in.normalize().scale(4));
            e.discard(); s.shield--; s.gap = 2;
            l.sendParticles(Fx.EXPLOSION, true, true, at.x, at.y, at.z, 1, .1, .1, .1, 0); l.sendParticles(Fx.SMOKE, true, true, at.x, at.y, at.z, 24, .4, .4, .4, .05); l.sendParticles(Fx.CRIT, true, true, at.x, at.y, at.z, 30, .3, .3, .3, .6);
            l.playSound(null, at.x, at.y, at.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, .8f, 1.6f);
            send(p, s);
            return;
        }
    }
    /** EMP: ten seconds without electronics for every hostile machine and every hostile drone around. Shock wave: people and monsters fly aside. */
    private static void pulse(ServerPlayer p, St s) {
        Gear g = Gear.suit(p);
        if (g == null || !(g.pulse || g.wave) || s.pulse > 0 || !p.isAlive() || p.isSpectator()) return;
        s.pulse = PULSE_TIME;
        ServerLevel l = p.level(); Vec3 c = p.position().add(0, 1, 0); String mine = Sides.player(p);
        if (g.pulse) {
            for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(60), e -> e instanceof MonolithVehicle && e != p.getVehicle() && e.distanceToSqr(p) < 60 * 60)) {
                if (mine.equals(Sides.of(e)) || e.hasPassenger(q -> q == p)) continue;
                if (e instanceof DroneEntity d) { if (!mine.equals(d.side())) d.jam(p, 3); } else Jam.hit(l, e, 200);
            }
            l.playSound(null, c.x, c.y, c.z, MonolithF35B.SND_EMP, SoundSource.PLAYERS, 1f, 1.2f); l.sendParticles(Fx.ELECTRIC_SPARK, true, true, c.x, c.y, c.z, 160, 5, 1.5, 5, .3);
        }
        if (g.wave) {
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(11), e -> e != p && e.getVehicle() == null && !(e instanceof ArmorStand))) {
                Vec3 d = e.position().subtract(p.position()); double k = 1 - Math.hypot(d.x, d.z) / 14; if (k <= 0) continue;
                Vec3 out = new Vec3(d.x, 0, d.z).normalize().scale(1.0 + 1.8 * k); e.setDeltaMovement(out.x, .4 + .5 * k, out.z); e.hurtMarked = true;
                e.hurtServer(l, l.damageSources().playerAttack(p), (float) (6 + 14 * k));
            }
            l.playSound(null, c.x, c.y, c.z, MonolithF35B.SND_TANK_HIT, SoundSource.PLAYERS, 1.2f, .6f); l.sendParticles(Fx.EXPLOSION, true, true, c.x, c.y, c.z, 6, 1.6, .3, 1.6, 0); l.sendParticles(Fx.CAMPFIRE_COSY_SMOKE, true, true, c.x, c.y - .8, c.z, 40, 3, .1, 3, .04);
        }
        send(p, s);
    }
    /** The last hit does not kill: injectors, a tourniquet, back on the feet. Against a shell that has hit him there is no medicine. */
    private static boolean dies(LivingEntity who, DamageSource source, float amount) {
        if (!(who instanceof ServerPlayer p) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(com.monolith.f35b.entity.Blow.SHELL) && amount >= com.monolith.f35b.entity.Blow.STRUCK) return true;
        Gear g = Gear.suit(p); St s = st(p);
        if (g == null || g.medic == 0 || s.medic > 0) return true;
        s.medic = g.medic * 20;
        p.setHealth(Math.min(p.getMaxHealth(), 12)); p.clearFire();
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 2, true, false, false)); p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 2, true, false, false));
        p.displayClientMessage(Component.translatable("hud.monolith_f35b.suit_saved"), true);
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), MonolithF35B.SND_SERVO, SoundSource.PLAYERS, 1f, 1.5f);
        send(p, s);
        return false;
    }

    // ================================================================== every tick
    private static void tick(ServerPlayer p) {
        Exos.tick(p);
        Gear worn = Gear.suit(p); boolean gifted = worn != null && (worn.shield > 0 || worn.pulse || worn.wave || worn.medic > 0) || Exo.of(p).has(Exo.Mod.SHIELD);
        St s = gifted ? st(p) : ST.get(p);
        if (s != null) {
            if (s.pulse > 0) s.pulse--;
            if (s.medic > 0) s.medic--;
            if (worn != null && worn.shield > 0 && p.isAlive()) protect(p, s, worn); else s.shield = 0;
            if (s.night && !Gear.vision(p)) act(p, NIGHT_OFF);
            if (p.tickCount % 10 == 0) see(p, s);
            if (s.on) {
                if (Gear.cloak(p) == 0 || !p.isAlive() || s.left > 0 && --s.left == 0) off(p, s);
                else if (p.tickCount % 10 == 0) fade(p);
            } else if (s.cool > 0) s.cool--;
            if (p.tickCount % 10 == 0) { boolean news = gifted || s.on || s.cool > 0; if (news || s.told) send(p, s); s.told = news; }
        }
        if (p.tickCount % 20 == 1) { boolean boss = Staff.commander(p); if (boss != p.getAttachedOrElse(Look.BOSS, false)) p.setAttached(Look.BOSS, boss); }
        if (p.tickCount % 10 == 3) Livery.ride(p);
        String has = p.isAlive() ? PackItem.seen(p) : null; if (!java.util.Objects.equals(has, p.getAttached(PACK))) p.setAttached(PACK, has);      // at once: thrown away means gone from the back
        if (!p.isAlive()) return;
        float jam = Gear.jam(p);
        if (jam > 0 && !p.isSpectator()) Jammer.emit(p.level(), p, p.getEyePosition(), jam, null, 0, 1.6, Sides.player(p), true);
        if (p.tickCount % 10 != 0) return;
        Gear a = Gear.suit(p), h = Gear.helm(p);
        boolean fly = Gear.flies(p), strong = a != null && a.strong, seal = Gear.sealed(p);
        mod(p, Attributes.MOVEMENT_SPEED, "suit_speed", (Gear.boots(p) == null ? 0 : Gear.boots(p).speed) + (a == null ? 0 : a.speed - (strong ? 0 : Plate.in(p.getItemBySlot(EquipmentSlot.CHEST)).weight())), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_DAMAGE, "suit_might", strong ? 8 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.JUMP_STRENGTH, "suit_jump", strong ? .10 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, "suit_steady", strong ? .9 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, "suit_fall", fly || Gear.chute(p) ? 1000 : (strong ? 12 : 0) + (Gear.boots(p) != null ? 3 : 0), AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.STEP_HEIGHT, "suit_step", strong ? .5 : 0, AttributeModifier.Operation.ADD_VALUE);
        int r = (a == null ? 0 : a.regen) + (h == null ? 0 : h.regen);
        if (r > 0 && p.getHealth() < p.getMaxHealth()) p.heal(r == 1 ? .6f : 1.25f);
        if (seal) {
            quiet(p, MobEffects.FIRE_RESISTANCE); quiet(p, MobEffects.WATER_BREATHING); p.clearFire();
            p.removeEffect(MobEffects.POISON); p.removeEffect(MobEffects.WITHER); p.removeEffect(MobEffects.BLINDNESS); p.removeEffect(MobEffects.NAUSEA);
        }
        boolean had = p.getAttachedOrElse(WINGS, false), mortal = !p.hasInfiniteMaterials() && !p.isSpectator();
        if (fly && (!had || !p.getAbilities().mayfly)) { p.setAttached(WINGS, true); p.getAbilities().mayfly = true; p.onUpdateAbilities(); }
        if (!fly && had) { p.setAttached(WINGS, false); if (mortal) { p.getAbilities().mayfly = false; p.getAbilities().flying = false; p.onUpdateAbilities(); } }
    }
    private static void quiet(ServerPlayer p, Holder<MobEffect> e) { p.addEffect(new MobEffectInstance(e, 40, 0, true, false, false)); }
    static void mod(ServerPlayer p, Holder<Attribute> a, String n, double v, AttributeModifier.Operation op) {
        var i = p.getAttribute(a);
        if (i == null) return;
        var id = MonolithF35B.id(n);
        var m = i.getModifier(id);
        if (m == null ? v == 0 : m.amount() == v) return;
        i.removeModifier(id);
        if (v != 0) i.addTransientModifier(new AttributeModifier(id, v, op));
    }
    private Gears() { }
}
