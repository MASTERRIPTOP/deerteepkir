package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Jammer;
import com.monolith.f35b.entity.Sides;
import com.monolith.f35b.net.ModNetwork;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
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
    public static final int CLOAK = 0, NIGHT_ON = 1, NIGHT_OFF = 2;

    public static void init() {
        for (Gear g : Gear.ALL.values()) {
            Map<ArmorType, Integer> m = new EnumMap<>(ArmorType.class);
            int d = g.helmet ? Math.max(1, Math.round(g.points * .5f)) : Math.max(3, Math.round(g.points * .42f));
            for (ArmorType t : ArmorType.values()) m.put(t, d);
            ArmorMaterial mat = new ArmorMaterial(g.rank == 0 ? 20 : g.rank == 1 ? 45 : 120, m, 12, g.rank == 0 ? SoundEvents.ARMOR_EQUIP_LEATHER : SoundEvents.ARMOR_EQUIP_NETHERITE, g.rank < 2 ? 0 : 3f, 0,
                    g.rank == 0 ? ItemTags.REPAIRS_LEATHER_ARMOR : ItemTags.REPAIRS_NETHERITE_ARMOR, ResourceKey.create(EquipmentAssets.ROOT_ID, MonolithF35B.id("suit")));
            ResourceKey<Item> k = ResourceKey.create(Registries.ITEM, MonolithF35B.id(g.id()));
            Item.Properties p = new Item.Properties().setId(k).humanoidArmor(mat, g.helmet ? ArmorType.HELMET : ArmorType.CHESTPLATE).rarity(g.rank >= 3 ? Rarity.EPIC : g.rank == 2 ? Rarity.RARE : Rarity.COMMON);
            if (g.rank >= 2) p.fireResistant();
            g.item = Registry.register(BuiltInRegistries.ITEM, k, new GearItem(p, g));
        }
        ServerTickEvents.END_SERVER_TICK.register(s -> { for (ServerPlayer p : s.getPlayerList().getPlayers()) tick(p); });
    }
    /** Suit and helmet side by side, strongest last. */
    public static List<Item> items() {
        List<Item> l = new ArrayList<>();
        for (int rank = 4; rank >= 0; rank--) for (Gear g : Gear.ALL.values()) if (g.rank == rank) l.add(g.item);
        return l;
    }

    // ================================================================== the cloak
    private static final class St { int left, cool, sent = -2; boolean on, night; }
    private static final Map<Player, St> ST = new WeakHashMap<>();
    private static St st(Player p) { return ST.computeIfAbsent(p, k -> new St()); }
    public static boolean hidden(Player p) { St s = ST.get(p); return s != null && s.on; }

    public static void act(ServerPlayer p, int what) {
        St s = st(p);
        if (what == NIGHT_ON) { s.night = Gear.vision(p); see(p, s); return; }
        if (what == NIGHT_OFF) { s.night = false; p.removeEffect(MobEffects.NIGHT_VISION); return; }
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
        l.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 24, .35, .7, .35, .15);
    }
    private static void off(ServerPlayer p, St s) {
        int used = s.left < 0 ? 0 : Math.max(0, Gear.cloak(p) * 20 - s.left);
        s.on = false; s.cool = s.left < 0 ? 0 : Math.max(20, used); s.left = 0;                // rests as long as it worked
        p.removeEffect(MobEffects.INVISIBILITY); flash(p, .8f); send(p, s);
    }
    private static void send(ServerPlayer p, St s) { s.sent = s.on ? 1 : s.cool; ServerPlayNetworking.send(p, new ModNetwork.SuitState(s.on, s.on ? s.left : s.cool)); }

    // ================================================================== every tick
    private static void tick(ServerPlayer p) {
        St s = ST.get(p);
        if (s != null) {
            if (s.night && !Gear.vision(p)) act(p, NIGHT_OFF);
            if (p.tickCount % 10 == 0) see(p, s);
            if (s.on) {
                if (Gear.cloak(p) == 0 || !p.isAlive() || s.left > 0 && --s.left == 0) off(p, s);
                else if (p.tickCount % 10 == 0) fade(p);
            } else if (s.cool > 0) s.cool--;
            if (p.tickCount % 10 == 0 && (s.on || s.cool > 0 || s.sent > 0)) send(p, s);
        }
        if (!p.isAlive()) return;
        float jam = Gear.jam(p);
        if (jam > 0 && !p.isSpectator()) Jammer.emit(p.level(), p, p.getEyePosition(), jam, null, 0, 1.6, Sides.player(p), true);
        if (p.tickCount % 10 != 0) return;
        Gear a = Gear.suit(p), h = Gear.helm(p);
        boolean fly = Gear.flies(p), strong = a != null && a.strong, seal = Gear.sealed(p);
        mod(p, Attributes.MOVEMENT_SPEED, "suit_speed", a == null ? 0 : a.speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        mod(p, Attributes.ATTACK_DAMAGE, "suit_might", strong ? 8 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.JUMP_STRENGTH, "suit_jump", strong ? .10 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, "suit_steady", strong ? .9 : 0, AttributeModifier.Operation.ADD_VALUE);
        mod(p, Attributes.SAFE_FALL_DISTANCE, "suit_fall", fly || Gear.chute(p) ? 1000 : strong ? 12 : 0, AttributeModifier.Operation.ADD_VALUE);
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
    private static void mod(ServerPlayer p, Holder<Attribute> a, String n, double v, AttributeModifier.Operation op) {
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
