package com.monolith.f35b.suit;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.BukovelEntity;
import com.monolith.f35b.entity.DroneEntity;
import com.monolith.f35b.entity.GarrisonEntity;
import com.monolith.f35b.entity.MonolithVehicle;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;

/**
 * Flag and paint of a vehicle. The flag is that of whoever puts it down or first drives it, and it stays when somebody steals it, until he paints his own over it.
 * @param flag as in {@link Look}: a country, "none", "custom" (the picture lies in {@link Look#BANNER} of the vehicle)
 * @param camo as in {@link Look}: "" for the paint of the factory
 */
public record Livery(String flag, String camo) {
    public static final Codec<Livery> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("flag").forGetter(Livery::flag), Codec.STRING.fieldOf("camo").forGetter(Livery::camo)).apply(i, Livery::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Livery> STREAM = StreamCodec.of((b, l) -> { b.writeUtf(l.flag, 16); b.writeUtf(l.camo, 16); }, b -> new Livery(b.readUtf(16), b.readUtf(16)));
    public static final AttachmentType<Livery> TYPE = AttachmentRegistry.create(MonolithF35B.id("livery"), b -> b.persistent(CODEC).syncWith(STREAM, AttachmentSyncPredicate.all()));
    static void init() { }

    public static boolean takes(Entity e) { return e instanceof MonolithVehicle || e instanceof DroneEntity || e instanceof BukovelEntity; }
    /** Under the flag of this look; the paint stays what it is. */
    public static void mark(Entity v, Look l, byte[] banner) {
        if (!takes(v)) return;
        Livery had = v.getAttached(TYPE); String f = l.flag().isEmpty() || l.flag().equals(Look.CUSTOM) && banner == null ? Look.NONE : l.flag();
        v.setAttached(Look.BANNER, f.equals(Look.CUSTOM) ? banner : null); v.setAttached(TYPE, new Livery(f, had == null ? "" : had.camo));
    }
    /** Nothing happens while he has not chosen a country: the vehicle waits for it. */
    public static void mark(Entity v, Player p) { Look l = p instanceof ServerPlayer ? p.getAttached(Look.TYPE) : null; if (v != null && l != null && !l.flag().isEmpty()) mark(v, l, p.getAttached(Look.BANNER)); }
    /** From the paint shop: only the one at the controls. */
    public static void paint(ServerPlayer p, int id, String flag, String camo) {
        Entity v = p.getVehicle(); if (v == null || v.getId() != id || !takes(v) || v.getControllingPassenger() != p) return;
        byte[] own = p.getAttachedOrElse(Look.BARRED, false) ? null : p.getAttached(Look.BANNER);
        boolean keep = flag.equals(Look.CUSTOM) && own == null && v.hasAttached(Look.BANNER);                      // somebody else's own flag that is on it already
        if (!keep) mark(v, Look.PLAIN.flag(flag).clean(), own);
        v.setAttached(TYPE, new Livery(v.getAttachedOrElse(TYPE, new Livery(Look.NONE, "")).flag, Look.CAMOS.contains(camo) ? camo : ""));
    }
    /** A wreck looks like what it was. */
    public static void copy(Entity from, Entity to) { to.setAttached(TYPE, from.getAttached(TYPE)); to.setAttached(Look.BANNER, from.getAttached(Look.BANNER)); }
    /** Every ten ticks or so: a vehicle without a flag takes that of its driver. */
    static void ride(ServerPlayer p) { Entity v = p.getVehicle(); if (v != null && !v.hasAttached(TYPE) && takes(v) && v.getControllingPassenger() == p) mark(v, p); }
    /** The commander does not want this picture anywhere. */
    static void purge(ServerPlayer who, byte[] picture) {
        for (ServerLevel l : who.level().getServer().getAllLevels()) for (Entity e : l.getAllEntities()) {
            if (e instanceof Player || !Arrays.equals(picture, e.getAttached(Look.BANNER))) continue;
            if (e instanceof GarrisonEntity g) g.paint(null); else { e.removeAttached(Look.BANNER); Livery v = e.getAttached(TYPE); if (v != null) e.setAttached(TYPE, new Livery(Look.NONE, v.camo)); }
        }
    }
}
