package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What is fastened to a chest piece of any make: the frame of an exoskeleton, modules, the magazine of the automatic injector. It lies on the item itself and goes where the item goes.
 * @param frame  key of a {@link Frame}, "" for none
 * @param charge of {@link #FULL}
 * @param mods   keys of {@link Mod}, with commas  @param shots keys of {@link Shot}, with commas
 * @param set    what the automatic injector looks after by itself: bits {@link #HURT} to {@link #CHOKING}
 */
public record Exo(String frame, int charge, String mods, String shots, int set) {
    public static final int FULL = 10_000, ROOM = 6, HURT = 1, POISON = 2, BURNING = 4, CHOKING = 8, USUAL = 15;
    public static final Exo NONE = new Exo("", 0, "", "", USUAL);
    public static final Codec<Exo> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.optionalFieldOf("frame", "").forGetter(Exo::frame), Codec.INT.optionalFieldOf("charge", 0).forGetter(Exo::charge), Codec.STRING.optionalFieldOf("mods", "").forGetter(Exo::mods),
            Codec.STRING.optionalFieldOf("shots", "").forGetter(Exo::shots), Codec.INT.optionalFieldOf("set", USUAL).forGetter(Exo::set)).apply(i, Exo::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Exo> WIRE = StreamCodec.of((b, e) -> { b.writeUtf(e.frame, 16); b.writeVarInt(e.charge); b.writeUtf(e.mods, 128); b.writeUtf(e.shots, 128); b.writeVarInt(e.set); }, b -> new Exo(b.readUtf(16), b.readVarInt(), b.readUtf(128), b.readUtf(128), b.readVarInt()));
    public static final DataComponentType<Exo> TYPE = DataComponentType.<Exo>builder().persistent(CODEC).networkSynchronized(WIRE).build();

    public enum Frame {
        /** Fast and high. */ SCOUT("scout", 2, .22, .12, 1.0, 8, 0, 0, 0, 0, 0, 0, .8, 0x5FD0FF),
        /** A little of everything. */ ASSAULT("assault", 3, .08, .06, .5, 6, 4, 4, .4, .10, 0, 0, 1, 0xFF9A3A),
        /** Slow, and nothing moves him. */ HEAVY("heavy", 4, -.06, .02, .5, 10, 8, 8, .85, .25, 0, 0, 1.4, 0x58D888),
        /** Digs and builds, mends and heals. */ ENGINEER("engineer", 4, .05, .05, .5, 6, 2, 2, .2, 0, .5, 1.5, 1, 0xFFE08A);
        public final String key; public final int slots, armour, colour; public final double speed, jump, step, fall, might, steady, blast, dig, reach, thirst; public Item item;
        Frame(String k, int slots, double speed, double jump, double step, double fall, double might, int armour, double steady, double blast, double dig, double reach, double thirst, int colour) { key = k; this.slots = slots; this.speed = speed; this.jump = jump; this.step = step; this.fall = fall; this.might = might; this.armour = armour; this.steady = steady; this.blast = blast; this.dig = dig; this.reach = reach; this.thirst = thirst; this.colour = colour; }
    }
    public enum Mod {
        AUTO("auto", false), FILTER("filter", false), THERMAL("thermal", false), SHIELD("shield", true), JUMP("jump", true), MAGNET("magnet", true), MEDIC("medic", true), REPAIR("repair", true), BATTERY("battery", true);
        /** Whether it lives on the battery of a frame; the others go into any armour. */
        public final String key; public final boolean power; public Item item;
        Mod(String k, boolean p) { key = k; power = p; }
    }
    public enum Shot {
        HEAL("heal", 0x58D888), ADREN("adren", 0xE8483C), GUARD("guard", 0x4CA8F0), CURE("cure", 0x9A5AE0), FIRE("fire", 0xFF8A2A), NIGHT("night", 0xB8E84A), LUNGS("lungs", 0x4CD8D8), LIGHT("light", 0xF0D04A);
        public final String key; public final int colour; public Item item;
        Shot(String k, int c) { key = k; colour = c; }
    }
    public static Frame frame(String k) { for (Frame f : Frame.values()) if (f.key.equals(k)) return f; return null; }
    public static Mod mod(String k) { for (Mod f : Mod.values()) if (f.key.equals(k)) return f; return null; }
    public static Shot shot(String k) { for (Shot f : Shot.values()) if (f.key.equals(k)) return f; return null; }

    // ------------------------------------------------------------------ reading
    public static ItemStack chest(LivingEntity p) { return p.getItemBySlot(EquipmentSlot.CHEST); }
    public static Exo of(ItemStack s) { return s.getOrDefault(TYPE, NONE); }
    public static Exo of(LivingEntity p) { return of(chest(p)); }
    /** Whether something can be fastened to it: everything that is worn on the chest, but no wings. */
    public static boolean takes(ItemStack s) { var e = s.get(DataComponents.EQUIPPABLE); return e != null && e.slot() == EquipmentSlot.CHEST && !s.has(DataComponents.GLIDER); }
    public Frame body() { return frame(frame); }
    private static List<String> split(String s) { return s.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(s.split(","))); }
    public List<String> fitted() { return split(mods); }
    public List<String> magazine() { return split(shots); }
    public boolean has(Mod m) { return fitted().contains(m.key); }
    /** It is there, and there is power for it. */
    public boolean works(Mod m) { return has(m) && (!m.power || live()); }
    public boolean live() { return charge > 0 && body() != null; }
    public boolean empty() { return frame.isEmpty() && mods.isEmpty() && shots.isEmpty(); }
    /** Places for modules: one in any armour, more in a frame. */
    public int places() { Frame f = body(); return f == null ? 1 : f.slots; }
    public Exo charge(int c) { return new Exo(frame, Math.max(0, Math.min(FULL, c)), mods, shots, set); }
    public Exo frame(String f, int c) { return new Exo(f, c, mods, shots, set); }
    public Exo mods(List<String> l) { return new Exo(frame, charge, String.join(",", l), shots, set); }
    public Exo shots(List<String> l) { return new Exo(frame, charge, mods, String.join(",", l), set); }
    public Exo set(int s) { return new Exo(frame, charge, mods, shots, s); }
    public void onto(ItemStack s) { if (empty() && !(s.getItem() instanceof ExoItem)) s.remove(TYPE); else s.set(TYPE, this); }
}
