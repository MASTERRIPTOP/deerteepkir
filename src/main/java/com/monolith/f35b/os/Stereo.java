package com.monolith.f35b.os;

import com.monolith.f35b.MonolithF35B;
import com.monolith.f35b.entity.Heavy;
import com.monolith.f35b.entity.PickupEntity;
import com.monolith.f35b.entity.Remote;
import com.monolith.f35b.life.Life;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** The radio of a machine: one station for everybody who rides in it, and for the street outside. */
@SuppressWarnings("UnstableApiUsage")
public final class Stereo {
    /** The station and behind the last stroke how loud, in hundredths; nothing while it is off. */
    public static final AttachmentType<String> TYPE = AttachmentRegistry.create(MonolithF35B.id("stereo"), b -> b.syncWith(ByteBufCodecs.STRING_UTF8, AttachmentSyncPredicate.all()));
    public record Dial(String station, float loud) { }

    private Stereo() { }
    public static void init() { }
    /** What it is tuned to, or null. */
    public static Dial of(Entity e) {
        String s = e.getAttached(TYPE); int i = s == null ? -1 : s.lastIndexOf('|');
        if (i < 1) return null;
        try { return new Dial(s.substring(0, i), Integer.parseInt(s.substring(i + 1)) / 100f); } catch (NumberFormatException x) { return null; }
    }
    /** Has one at all: everything a man sits in. */
    public static boolean has(Entity e) { return e instanceof Heavy && !(e instanceof Remote r && r.remote()); }
    /** It plays while somebody is inside or the engine runs. */
    public static boolean awake(Entity e) { return !e.getPassengers().isEmpty() || e instanceof PickupEntity c && c.vis[PickupEntity.ENGINE] > .5f; }

    /** Anybody who rides along may turn the knob. */
    static boolean hear(ServerPlayer p, String op, CompoundTag t) {
        if (!op.equals("stereo")) return false;
        Entity e = p.getVehicle(); if (e == null || !has(e) || Life.down(p)) return true;
        String s = t.getStringOr("s", ""); float v = t.getFloatOr("v", .7f);
        if (s.isEmpty()) e.removeAttached(TYPE); else if (s.length() <= 120 && Float.isFinite(v)) e.setAttached(TYPE, s + "|" + Math.round(Math.max(.05f, Math.min(1, v)) * 100));
        return true;
    }
}
