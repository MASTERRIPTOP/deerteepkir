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
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Flag and paint of a vehicle. The flag is that of whoever puts it down or first drives it, and it stays when somebody steals it, until he paints his own over it.
 * @param flag as in {@link Look}: a country, "none", "custom" (the picture lies in {@link Look#BANNER} of the vehicle)
 * @param camo as in {@link Camo}: "" for the paint of the factory
 */
public record Livery(String flag, String camo) {
    public static final Codec<Livery> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("flag").forGetter(Livery::flag), Codec.STRING.fieldOf("camo").forGetter(Livery::camo)).apply(i, Livery::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Livery> STREAM = StreamCodec.of((b, l) -> { b.writeUtf(l.flag, 16); b.writeUtf(l.camo, 40); }, b -> new Livery(b.readUtf(16), b.readUtf(40)));
    public static final AttachmentType<Livery> TYPE = AttachmentRegistry.create(MonolithF35B.id("livery"), b -> b.persistent(CODEC).syncWith(STREAM, AttachmentSyncPredicate.all()));
    /** Whose vehicle it is; and what its owner wants on every new one. Nobody else needs to know. */
    public static final AttachmentType<UUID> OWNER = AttachmentRegistry.create(MonolithF35B.id("livery_owner"), b -> b.persistent(UUIDUtil.CODEC));
    public static final AttachmentType<String> HABIT = AttachmentRegistry.create(MonolithF35B.id("livery_habit"), b -> b.persistent(Codec.STRING).copyOnDeath());
    public static final int REACH = 128;
    private static final Map<ServerPlayer, Long> LAST = new WeakHashMap<>(), LAST_ALL = new WeakHashMap<>();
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
    /** Put down by its owner: his flag, and the camouflage he has chosen for all he has. */
    public static void place(Entity v, Player p) {
        if (v == null || !takes(v) || !(p instanceof ServerPlayer)) return;
        v.setAttached(OWNER, p.getUUID()); String c = p.getAttachedOrElse(HABIT, ""); if (!c.isEmpty() && Camo.known(c) && com.monolith.f35b.war.Donors.mayWear((ServerPlayer) p, c)) v.setAttached(TYPE, new Livery("", c)); mark(v, p);
    }
    /** From the paint shop: only the one at the controls. @param all 1: this flag on everything he owns round here, 2: this camouflage, and on whatever he puts down from now on */
    public static void paint(ServerPlayer p, int id, String flag, String camo, int all) {
        Entity v = p.getVehicle(); if (v == null || v.getId() != id || !takes(v) || v.getControllingPassenger() != p) return;
        long now = p.level().getGameTime(); var last = all == 0 ? LAST : LAST_ALL; if (Math.abs(now - last.getOrDefault(p, -99L)) < (all == 0 ? 3 : 20)) return; last.put(p, now);               // every new paint is work for everybody who sees it
        if (!Camo.known(camo) || !com.monolith.f35b.war.Donors.mayWear(p, camo)) camo = "";
        byte[] own = p.getAttachedOrElse(Look.BARRED, false) ? null : p.getAttached(Look.BANNER);
        boolean keep = flag.equals(Look.CUSTOM) && own == null && v.hasAttached(Look.BANNER);                      // somebody else's own flag that is on it already
        if (!keep && !(flag.isEmpty() && v.getAttachedOrElse(TYPE, WAITS).flag.isEmpty())) mark(v, Look.PLAIN.flag(flag).clean(), own);
        v.setAttached(TYPE, new Livery(v.getAttachedOrElse(TYPE, WAITS).flag, camo)); v.setAttached(OWNER, p.getUUID());
        if (all == 2) { int n = fleet(p, camo); p.displayClientMessage(Component.translatable("look.monolith_f35b.paint_all", n), true); }
        if (all == 1) { int n = 1; String f = v.getAttached(TYPE).flag; byte[] pic = v.getAttached(Look.BANNER); for (Entity e : his(p)) if (e != v) { mark(e, Look.PLAIN.flag(f), pic); n++; } p.displayClientMessage(Component.translatable("look.monolith_f35b.flag_all", n), true); }
    }
    private static final Livery WAITS = new Livery("", "");
    /** Everything of his within reach that no other player is driving. Those from before there were owners count if they fly his flag. */
    private static List<Entity> his(ServerPlayer p) {
        Look l = p.getAttachedOrElse(Look.TYPE, Look.PLAIN);
        return p.level().getEntities(p, p.getBoundingBox().inflate(REACH, 400, REACH), e -> takes(e) && e.isAlive() && (e.getControllingPassenger() == p || !(e.getControllingPassenger() instanceof Player))
                && (e.hasAttached(OWNER) ? p.getUUID().equals(e.getAttached(OWNER)) : e.getAttached(TYPE) instanceof Livery y && !l.flag().isEmpty() && !l.flag().equals(Look.NONE) && !l.flag().equals(Look.CUSTOM) && y.flag.equals(l.flag())));
    }
    /** All that he has here, and what he puts down later. */
    static int fleet(ServerPlayer p, String camo) {
        if (!Camo.known(camo)) return 0; p.setAttached(HABIT, camo.isEmpty() ? null : camo);
        int n = 0; for (Entity e : his(p)) { e.setAttached(TYPE, new Livery(e.getAttachedOrElse(TYPE, WAITS).flag, camo)); n++; } return n;
    }
    /** From the pocket computer: what he drives, or what of his stands nearest; {@code all}: everything of his round here, and whatever he puts down later. */
    public static int dress(ServerPlayer p, String camo, boolean all) {
        if (all) return fleet(p, camo); if (!Camo.known(camo)) return 0; Entity v = p.getVehicle(); if (v == null || !takes(v) || v.getControllingPassenger() != p) v = his(p).stream().filter(e -> e.distanceToSqr(p) < 20 * 20).min(java.util.Comparator.comparingDouble(e -> e.distanceToSqr(p))).orElse(null); if (v == null) return 0;
        v.setAttached(TYPE, new Livery(v.getAttachedOrElse(TYPE, WAITS).flag, camo)); v.setAttached(OWNER, p.getUUID()); return 1;
    }
    /** A wreck looks like what it was. */
    public static void copy(Entity from, Entity to) { to.setAttached(TYPE, from.getAttached(TYPE)); to.setAttached(Look.BANNER, from.getAttached(Look.BANNER)); }
    /** Every ten ticks or so: a vehicle without a flag takes that of its driver. */
    static void ride(ServerPlayer p) {
        Entity v = p.getVehicle(); if (v == null || !takes(v) || v.getControllingPassenger() != p) return;
        Livery l = v.getAttached(TYPE); boolean free = l == null || l.flag.isEmpty(); if (free && !v.hasAttached(OWNER)) v.setAttached(OWNER, p.getUUID()); if (free) mark(v, p);
    }
    /** The commander does not want this picture anywhere. */
    static void purge(ServerPlayer who, byte[] picture) {
        for (ServerLevel l : who.level().getServer().getAllLevels()) for (Entity e : l.getAllEntities()) {
            if (e instanceof Player || !Arrays.equals(picture, e.getAttached(Look.BANNER))) continue;
            if (e instanceof GarrisonEntity g) g.paint(null); else { e.removeAttached(Look.BANNER); Livery v = e.getAttached(TYPE); if (v != null) e.setAttached(TYPE, new Livery(Look.NONE, v.camo)); }
        }
    }
}
