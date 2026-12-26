package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.Matter;
import com.monolith.f35b.entity.WreckEntity;
import com.monolith.f35b.garage.Keys;
import com.monolith.f35b.war.War;
import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

import java.util.LinkedHashMap;
import java.util.UUID;

/** Machines change hands for money. The keeper names a price, and whoever stands beside the machine and has it takes the machine over, keys, alarm and all. */
@SuppressWarnings("UnstableApiUsage")
public final class Bazaar {
    /** What it costs and who sells it: on the machine itself, so that everybody who walks past sees it. */
    public static final AttachmentType<String> TYPE = AttachmentRegistry.create(MonolithF35B.id("sale"), b -> b.persistent(Codec.STRING).syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));
    public record Offer(long price, String name) { }
    public static final long MOST = 100_000_000L;
    /** So near he has to stand, in blocks. */
    public static final double REACH = 14;

    private Bazaar() { }
    public static void init() { }
    public static Offer of(Entity e) { String s = e.getAttached(TYPE); int i = s == null ? -1 : s.indexOf('|'); if (i < 1) return null; try { return new Offer(Long.parseLong(s.substring(0, i)), s.substring(i + 1)); } catch (NumberFormatException x) { return null; } }

    private static boolean good(CompoundTag c) { return c.getLongOr("sale", 0) > 0 && !c.getBooleanOr("dead", false) && !c.getBooleanOr("lost", false) && !c.contains("thief"); }
    private static Entity find(UUID id) { Entity e = OsServer.SEEN.get(id); if (e != null && !e.isRemoved()) return e; for (var l : OsServer.server().getAllLevels()) { e = l.getEntity(id); if (e != null) return e; } return null; }
    /** Any driver makes it somebody else's until it comes back: such a machine is off the list, and so is one that is gone. */
    public static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.startsWith("sale.")) return false;
        UUID id = OsServer.uuid(t.getStringOr("id", "")); long n = t.getLongOr("n", 0);
        switch (op) {
            case "sale.list" -> list(p);
            case "sale.put" -> { if (id != null) put(p, id, n); }
            case "sale.buy" -> { if (id != null) buy(p, id, n); }
            default -> { }
        }
        return true;
    }
    private static void put(ServerPlayer p, UUID id, long price) {
        var mine = OsServer.FLEET.get(p.getUUID()); CompoundTag c = mine == null ? null : mine.get(id); if (c == null || c.getBooleanOr("dead", false) || c.getBooleanOr("lost", false) || c.contains("thief")) return;
        Entity e = find(id); if (e == null) { OsServer.note(p, "Она слишком далеко: подойди к ней", "It is too far away: go up to it"); return; }
        if (price <= 0) { c.remove("sale"); e.removeAttached(TYPE); } else { price = Math.min(MOST, price); c.putLong("sale", price); e.setAttached(TYPE, price + "|" + p.getGameProfile().name()); }
        OsServer.dirty(); OsServer.live(p); list(p);
    }
    private static void list(ServerPlayer p) {
        ListTag l = new ListTag();
        for (var f : OsServer.FLEET.entrySet()) for (CompoundTag c : f.getValue().values()) if (good(c) && l.size() < 60) { CompoundTag o = c.copy(); o.putString("who", f.getKey().toString()); o.putString("n", War.nameOfMan(f.getKey().toString())); o.remove("px"); o.remove("pz"); l.add(o); }
        CompoundTag t = new CompoundTag(); t.put("l", l); OsServer.tell(p, "sales", t);
    }
    /** {@code price}: what his screen said. If the seller has changed his mind meanwhile, nothing is sold. */
    public static boolean buy(ServerPlayer p, UUID id, long price) {
        UUID from = null; CompoundTag c = null; for (var f : OsServer.FLEET.entrySet()) if (f.getValue().get(id) instanceof CompoundTag q && good(q)) { from = f.getKey(); c = q; }
        if (c == null || from.equals(p.getUUID()) || c.getLongOr("sale", 0) != price) { OsServer.note(p, "Этого предложения уже нет", "This offer is gone"); list(p); return false; }
        Entity e = find(id);
        if (!(e instanceof Heavy h) || e instanceof WreckEntity || !e.isAlive() || e.level() != p.level() || e.distanceToSqr(p) > Math.pow(REACH + (Matter.form(h) == null ? 3 : Matter.form(h).hull.reach), 2)) { OsServer.note(p, "Подойди к машине", "Go up to the machine"); return false; }
        if (e.getDeltaMovement().lengthSqr() > .003 || e.getControllingPassenger() instanceof ServerPlayer d && d != p) { OsServer.note(p, "В ней кто-то за рулём", "Somebody is at its wheel"); return false; }
        if (!War.pay(p, price)) { OsServer.note(p, "Не хватает денег", "Not enough money"); return false; }
        War.earn(from.toString(), price); OsServer.FLEET.get(from).remove(id); c.remove("sale"); e.removeAttached(TYPE);
        var mine = OsServer.FLEET.computeIfAbsent(p.getUUID(), k -> new LinkedHashMap<>()); mine.put(id, c); while (mine.size() > 16) mine.remove(mine.keySet().iterator().next());
        Keys.sold(e, p.getUUID()); OsServer.dirty(); e.level().playSound(null, e.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, .7f, 1.4f);
        String k = "entity.monolith_f35b." + c.getStringOr("type", ""), ru = Words.name(k, true), en = Words.name(k, false), who = p.getGameProfile().name(), sum = String.format(java.util.Locale.ROOT, "%,d", price).replace(',', ' ');
        OsServer.note(p, "Куплено: " + ru + ". Ключи у тебя", "Bought: " + en + ". The keys are yours");
        ServerPlayer s = OsServer.server().getPlayerList().getPlayer(from);
        if (s != null) { OsServer.note(s, "Продано: " + ru + ", +" + sum + " кр, купил " + who, "Sold: " + en + ", +" + sum + ", to " + who); OsServer.live(s); } else Bridge.alarm(from.toString(), "Твою технику купили! " + ru + ", " + sum + " кр, забрал " + who, "Your machine is sold! " + en + ", " + sum + ", to " + who);
        OsServer.live(p); list(p); return true;
    }
}
