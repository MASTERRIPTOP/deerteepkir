package com.monolith.f35b.suit;

import com.monolith.f35b.MonolithF35B;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;

import java.nio.ByteBuffer;
import java.util.List;

/**
 * How a soldier wants to look: chosen once, shown on whatever he puts on.
 * @param flag  one of {@link #FLAGS}, NONE for no flag at all, CUSTOM for the own one ({@link #BANNER}), "" for the flag of the piece itself
 * @param camo  one of {@link #CAMOS}, "" for the own camouflage of every piece
 * @param band  colour of the armband, 0 none, 1 to {@link #BANDS}
 * @param places bits: 1 shoulders, 2 chest, 4 back, 8 the own chevron on the back
 */
public record Look(String flag, String camo, int band, int places) {
    /** In the order of the sheet marks.png. */
    public static final List<String> FLAGS = List.of("ru", "us", "ua", "de", "gb", "fr", "cn", "il", "by", "kz", "pl", "it", "jp", "tr", "in", "mono",
            "es", "nl", "be", "at", "ch", "se", "fi", "gr", "rs", "bg", "ro", "am", "uz", "br", "kr", "ca");
    public static final List<String> CAMOS = List.of("", "emr", "multi", "mm14", "fleck", "mtp", "cce", "xing", "autumn", "gray", "night", "black", "olive", "tan", "snow");
    public static final String NONE = "none", CUSTOM = "custom";
    public static final int RANKS = 8, BANDS = 6, SHOULDERS = 1, CHEST = 2, BACK = 4, BADGE = 8;
    public static final Look PLAIN = new Look("", "", 0, 7);
    /** The hostile garrisons: black, without a flag, a red armband. */
    public static final Look RAIDERS = new Look(NONE, "black", 2, 7);

    public static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("flag").forGetter(Look::flag), Codec.STRING.fieldOf("camo").forGetter(Look::camo),
            Codec.INT.fieldOf("band").forGetter(Look::band), Codec.INT.fieldOf("places").forGetter(Look::places)).apply(i, Look::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Look> STREAM = StreamCodec.of(
            (b, l) -> { b.writeUtf(l.flag, 16); b.writeUtf(l.camo, 16); b.writeVarInt(l.band); b.writeVarInt(l.places); },
            b -> new Look(b.readUtf(16), b.readUtf(16), b.readVarInt(), b.readVarInt()));
    /** Kept with the player, through death too, and known to everybody who sees him. */
    public static final AttachmentType<Look> TYPE = AttachmentRegistry.create(MonolithF35B.id("look"), b -> b.persistent(CODEC).copyOnDeath().syncWith(STREAM, AttachmentSyncPredicate.all()));
    /** Given by the commander, never chosen: see {@link Staff}. 0 none, 1 to {@link #RANKS}. */
    public static final AttachmentType<Integer> RANK = AttachmentRegistry.create(MonolithF35B.id("rank"), b -> b.persistent(Codec.INT).copyOnDeath().syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.all()));
    /** The own picture for the left shoulder: {@link #SIZE} by SIZE points of sixteen bits, red first. */
    public static final int SIZE = 64, BYTES = SIZE * SIZE * 2;
    public static final AttachmentType<byte[]> CHEVRON = AttachmentRegistry.create(MonolithF35B.id("chevron"), b -> b.persistent(Codec.BYTE_BUFFER.xmap(Look::bytes, ByteBuffer::wrap)).copyOnDeath().syncWith(ByteBufCodecs.byteArray(BYTES), AttachmentSyncPredicate.all()));
    /** The own flag, five by three: of a player, or what flies over a base. */
    public static final int FLAG_W = 80, FLAG_H = 48, FLAG_BYTES = FLAG_W * FLAG_H * 2;
    public static final Codec<byte[]> PICTURE = Codec.BYTE_BUFFER.xmap(Look::bytes, ByteBuffer::wrap);
    public static final AttachmentType<byte[]> BANNER = AttachmentRegistry.create(MonolithF35B.id("banner"), b -> b.persistent(PICTURE).copyOnDeath().syncWith(ByteBufCodecs.byteArray(FLAG_BYTES), AttachmentSyncPredicate.all()));
    /** Told to the player himself: he may hand out ranks; his pictures are not wanted. */
    public static final AttachmentType<Boolean> BOSS = AttachmentRegistry.create(MonolithF35B.id("boss"), b -> b.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));
    public static final AttachmentType<Boolean> BARRED = AttachmentRegistry.create(MonolithF35B.id("chevron_barred"), b -> b.persistent(Codec.BOOL).copyOnDeath().syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly()));
    static void init() { Style.init(); OwnSkin.init(); }
    private static byte[] bytes(ByteBuffer b) { byte[] a = new byte[b.remaining()]; b.duplicate().get(a); return a; }
    /** Everybody starts as a private. */
    public static int rank(Entity e) { Integer r = e.getAttached(RANK); return r == null ? 1 : Math.max(0, Math.min(RANKS, r)); }

    /** Whatever a client sends, only what exists is kept. */
    public Look clean() { return new Look(FLAGS.contains(flag) || flag.equals(NONE) || flag.equals(CUSTOM) ? flag : "", CAMOS.contains(camo) ? camo : "", Math.max(0, Math.min(BANDS, band)), places & 15); }
    /** The army whose kit goes with this flag. */
    public String army() {
        return switch (flag) { case "us", "ua", "de", "gb", "fr", "cn", "il" -> flag; case "pl", "tr", "ca", "br", "kr" -> "us"; case "it", "es", "be", "ro" -> "fr"; case "jp" -> "cn"; case "in", "nl", "gr" -> "gb"; case "at", "ch", "se", "fi", "bg" -> "de"; default -> "ru"; };
    }
    public Look flag(String f) { return new Look(f, camo, band, places); }
    public Look camo(String c) { return new Look(flag, c, band, places); }
    public Look band(int b) { return new Look(flag, camo, b, places); }
    public Look places(int p) { return new Look(flag, camo, band, p); }
}
