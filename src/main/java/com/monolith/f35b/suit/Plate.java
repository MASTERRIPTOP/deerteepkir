package com.monolith.f35b.suit;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.monolith.f35b.MonolithF35B;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Hard plates by protection class. A plate takes nine tenths of every hit up to its limit; what is above the limit goes through.
 * What it has taken wears it down: ceramics crack, steel lasts and can be straightened out again.
 */
public enum Plate {
    BR1("br1", 5, 90, 0, false, 0x8C8A6A), BR2("br2", 8, 160, .01f, true, 0x9AA0A4), BR3("br3", 12, 300, .04f, true, 0x7C8488), BR4("br4", 18, 300, .02f, false, 0x8A7A58), BR5("br5", 27, 420, .025f, false, 0x5E6A52), BR6("br6", 40, 600, .03f, false, 0x4A4E54), SPECIAL("special", 70, 1200, .01f, false, 0x6FB4D0);

    public final String key;
    /** Damage of one hit that it stops; all it can take before it is gone. */
    public final int stops, life;
    /** How much slower it makes the wearer. */
    public final float weight;
    public final boolean steel;
    public final int color;
    public Item item;
    Plate(String key, int stops, int life, float weight, boolean steel, int color) { this.key = key; this.stops = stops; this.life = life; this.weight = weight; this.steel = steel; this.color = color; }

    /** What sits in the carrier: class (0 = nothing, otherwise ordinal + 1) and wear, chest and back. */
    public record Set(int chest, int chestWear, int back, int backWear) {
        public static final Set NONE = new Set(0, 0, 0, 0);
        public static final Codec<Set> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.intRange(0, 7).optionalFieldOf("chest", 0).forGetter(Set::chest), Codec.INT.optionalFieldOf("chest_wear", 0).forGetter(Set::chestWear),
                Codec.intRange(0, 7).optionalFieldOf("back", 0).forGetter(Set::back), Codec.INT.optionalFieldOf("back_wear", 0).forGetter(Set::backWear)).apply(i, Set::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, Set> WIRE = StreamCodec.composite(ByteBufCodecs.VAR_INT, Set::chest, ByteBufCodecs.VAR_INT, Set::chestWear, ByteBufCodecs.VAR_INT, Set::back, ByteBufCodecs.VAR_INT, Set::backWear, Set::new);
        public static Set of(Plate p) { return p == null ? NONE : new Set(p.ordinal() + 1, 0, p.ordinal() + 1, 0); }
        public Plate plate(boolean front) { int k = front ? chest : back; return k <= 0 || k > Plate.values().length ? null : Plate.values()[k - 1]; }
        public int wear(boolean front) { return front ? chestWear : backWear; }
        public Set with(boolean front, Plate p, int wear) { int k = p == null ? 0 : p.ordinal() + 1; return front ? new Set(k, wear, back, backWear) : new Set(chest, chestWear, k, wear); }
        /** What is left of it, percent. */
        public int left(boolean front) { Plate p = plate(front); return p == null ? 0 : Math.max(1, Math.round(100f * (p.life - wear(front)) / p.life)); }
        public float weight() { return (chest == 0 ? 0 : plate(true).weight) + (back == 0 ? 0 : plate(false).weight); }
    }
    public static final DataComponentType<Set> PLATES = DataComponentType.<Set>builder().persistent(Set.CODEC).networkSynchronized(Set.WIRE).build();
    public static Set in(ItemStack suit) { return suit.getOrDefault(PLATES, Set.NONE); }
    /** The heaviest class that fits into a carrier. */
    public static int limit(Gear g) { return g.slot != net.minecraft.world.entity.EquipmentSlot.CHEST || g == Gear.CLOTH || g == Gear.LEATHER ? 0 : g.rank == 0 ? 3 : g == Gear.TANKER || g == Gear.DELTA1 || g == Gear.REB || g == Gear.OPS1 ? 5 : 7; }
    /** What it is issued with. */
    public static Plate issue(Gear g) { return limit(g) == 0 || g.rank == 0 ? null : g.nation != null ? BR5 : g.rank == 1 ? BR4 : g.rank == 2 ? BR5 : g == Gear.SARCOPHAGUS || g == Gear.OBELISK || g == Gear.MONOLITH ? SPECIAL : BR6; }
    public net.minecraft.network.chat.Component title() { return net.minecraft.network.chat.Component.translatable("info.monolith_f35b.plate_" + key); }
}
