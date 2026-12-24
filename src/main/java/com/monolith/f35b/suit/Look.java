package com.monolith.f35b.suit;

import com.monolith.f35b.MonolithF35B;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

/**
 * How a soldier wants to look: chosen once, shown on whatever he puts on.
 * @param flag  one of {@link #FLAGS}, NONE for no flag at all, "" for the flag of the piece itself
 * @param camo  one of {@link #CAMOS}, "" for the own camouflage of every piece
 * @param rank  0 none, 1 to {@link #RANKS}
 * @param band  colour of the armband, 0 none, 1 to {@link #BANDS}
 * @param places bits: 1 shoulders, 2 chest, 4 back
 */
public record Look(String flag, String camo, int rank, int band, int places) {
    /** In the order of the sheet marks.png. */
    public static final List<String> FLAGS = List.of("ru", "us", "ua", "de", "gb", "fr", "cn", "il", "by", "kz", "pl", "it", "jp", "tr", "in", "mono");
    public static final List<String> CAMOS = List.of("", "emr", "multi", "mm14", "fleck", "mtp", "cce", "xing", "autumn", "gray", "night", "black", "olive", "tan", "snow");
    public static final String NONE = "none";
    public static final int RANKS = 8, BANDS = 6, SHOULDERS = 1, CHEST = 2, BACK = 4;
    public static final Look PLAIN = new Look("", "", 3, 0, 7);

    public static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("flag").forGetter(Look::flag), Codec.STRING.fieldOf("camo").forGetter(Look::camo),
            Codec.INT.fieldOf("rank").forGetter(Look::rank), Codec.INT.fieldOf("band").forGetter(Look::band), Codec.INT.fieldOf("places").forGetter(Look::places)).apply(i, Look::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Look> STREAM = StreamCodec.of(
            (b, l) -> { b.writeUtf(l.flag, 16); b.writeUtf(l.camo, 16); b.writeVarInt(l.rank); b.writeVarInt(l.band); b.writeVarInt(l.places); },
            b -> new Look(b.readUtf(16), b.readUtf(16), b.readVarInt(), b.readVarInt(), b.readVarInt()));
    /** Kept with the player, through death too, and known to everybody who sees him. */
    public static final AttachmentType<Look> TYPE = AttachmentRegistry.create(MonolithF35B.id("look"), b -> b.persistent(CODEC).copyOnDeath().syncWith(STREAM, AttachmentSyncPredicate.all()));
    static void init() { }

    /** Whatever a client sends, only what exists is kept. */
    public Look clean() {
        return new Look(FLAGS.contains(flag) || flag.equals(NONE) ? flag : "", CAMOS.contains(camo) ? camo : "", Math.max(0, Math.min(RANKS, rank)), Math.max(0, Math.min(BANDS, band)), places & 7);
    }
    /** The army whose kit goes with this flag. */
    public String army() {
        return switch (flag) { case "us", "ua", "de", "gb", "fr", "cn", "il" -> flag; case "pl", "tr" -> "us"; case "it" -> "fr"; case "jp" -> "cn"; case "in" -> "gb"; default -> "ru"; };
    }
    public Look flag(String f) { return new Look(f, camo, rank, band, places); }
    public Look camo(String c) { return new Look(flag, c, rank, band, places); }
    public Look rank(int r) { return new Look(flag, camo, r, band, places); }
    public Look band(int b) { return new Look(flag, camo, rank, b, places); }
    public Look places(int p) { return new Look(flag, camo, rank, band, p); }
}
